package com.kpopidol.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Vraie 3D logicielle, sans moteur externe (v3.2).
 *
 * L'idol est un maillage de polygones construit dans le jeu : ellipsoïdes
 * (tête, cheveux, torse), tubes coniques (bras, jambes, mèches), troncs de
 * cône (jupes), boîtes (chaussures, sac). Chaque triangle est tourné
 * (lacet + tangage), projeté en perspective, éclairé selon sa normale et
 * dessiné du plus loin au plus près (tri en profondeur). On peut donc la
 * faire tourner au doigt et la voir de dos, de profil ou de trois quarts.
 * Ce n'est pas un modèle inZOI importé : c'est une idol 3D stylisée,
 * légère, qui reprend les couleurs et options du studio de création.
 */
data class Idol3DParams(
    val hairColor: Int,
    val hairColor2: Int,
    val hairStyle: Int,
    val hairLength: Int,
    val fringe: Int,
    val accessory: Int,
    val skin: Int,
    val faceShape: Int,
    val eyeColor: Int,
    val lipColor: Int,
    val blush: Int,
    val top: Int,
    val skirt: Int,
    val accent: Int,
    val topStyle: Int,
    val bottomStyle: Int,
    val shoeStyle: Int,
    val jewelry: Int,
    val micColor: Int,
    val bagStyle: Int,
    val expression: Int,
    val pose: Int
)

private data class V3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: V3) = V3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: V3) = V3(x - o.x, y - o.y, z - o.z)
    operator fun times(k: Float) = V3(x * k, y * k, z * k)
    fun dot(o: V3) = x * o.x + y * o.y + z * o.z
    fun cross(o: V3) = V3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
    fun len() = sqrt(x * x + y * y + z * z)
    fun norm(): V3 { val l = len(); return if (l < 0.0001f) V3(0f, 1f, 0f) else V3(x / l, y / l, z / l) }
}

private class Tri(val a: V3, val b: V3, val c: V3, val color: Int)

class Idol3DRenderer {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val tris = ArrayList<Tri>(2200)

    private fun shade(color: Int, factor: Float): Int {
        fun ch(v: Int) = (v * factor).toInt().coerceIn(0, 255)
        return Color.argb(Color.alpha(color), ch(Color.red(color)), ch(Color.green(color)), ch(Color.blue(color)))
    }
    private fun blend(a: Int, b: Int, t: Float): Int {
        fun ch(x: Int, y: Int) = (x + (y - x) * t).toInt().coerceIn(0, 255)
        return Color.argb(255, ch(Color.red(a), Color.red(b)), ch(Color.green(a), Color.green(b)), ch(Color.blue(a), Color.blue(b)))
    }

    private fun tri(a: V3, b: V3, c: V3, color: Int) { tris.add(Tri(a, b, c, color)) }
    private fun quad(a: V3, b: V3, c: V3, d: V3, color: Int) { tri(a, b, c, color); tri(a, c, d, color) }

    /** Ellipsoïde maillé. [skip] reçoit la direction unitaire moyenne d'une face. */
    private fun ellipsoid(
        center: V3, rx: Float, ry: Float, rz: Float, color: Int,
        lon: Int, lat: Int, skip: ((V3) -> Boolean)? = null, color2: Int = color
    ) {
        fun point(iLat: Int, iLon: Int): Pair<V3, V3> {
            val phi = -PI / 2 + PI * iLat / lat
            val theta = 2 * PI * iLon / lon
            val dir = V3(
                (cos(phi) * sin(theta)).toFloat(),
                sin(phi).toFloat(),
                (cos(phi) * cos(theta)).toFloat()
            )
            return Pair(V3(center.x + dir.x * rx, center.y + dir.y * ry, center.z + dir.z * rz), dir)
        }
        for (iLat in 0 until lat) {
            for (iLon in 0 until lon) {
                val p00 = point(iLat, iLon); val p01 = point(iLat, iLon + 1)
                val p10 = point(iLat + 1, iLon); val p11 = point(iLat + 1, iLon + 1)
                if (skip != null) {
                    val avg = (p00.second + p01.second + p10.second + p11.second).norm()
                    if (skip(avg)) continue
                }
                // Dégradé doux du haut (couleur claire) vers le bas.
                val t = iLat.toFloat() / max(1, lat - 1)
                val col = if (color2 == color) color else blend(color2, color, 0.25f + 0.75f * t)
                quad(p00.first, p01.first, p11.first, p10.first, col)
            }
        }
    }

    private fun sphere(center: V3, r: Float, color: Int, lon: Int = 10, lat: Int = 8) =
        ellipsoid(center, r, r, r, color, lon, lat)

    /** Tube conique entre deux points (membre, mèche, micro…). */
    private fun tube(a: V3, b: V3, ra: Float, rb: Float, color: Int, seg: Int = 9, colorB: Int = color) {
        val axis = (b - a).norm()
        val helper = if (abs(axis.y) < 0.9f) V3(0f, 1f, 0f) else V3(1f, 0f, 0f)
        val u = axis.cross(helper).norm()
        val v = axis.cross(u).norm()
        fun ring(center: V3, r: Float, i: Int): V3 {
            val t = 2 * PI * i / seg
            return center + u * (cos(t).toFloat() * r) + v * (sin(t).toFloat() * r)
        }
        for (i in 0 until seg) {
            quad(ring(a, ra, i), ring(a, ra, i + 1), ring(b, rb, i + 1), ring(b, rb, i),
                if (i % 2 == 0) color else colorB)
        }
    }

    /** Tronc de cône vertical à section elliptique (jupe, ceinture, socle). */
    private fun frustumY(
        cx: Float, cz: Float, yBottom: Float, yTop: Float,
        rBottomX: Float, rBottomZ: Float, rTopX: Float, rTopZ: Float,
        color: Int, seg: Int = 18, pleats: Boolean = false
    ) {
        fun ring(y: Float, rx: Float, rz: Float, i: Int): V3 {
            val t = 2 * PI * i / seg
            val wave = if (pleats) 1f + 0.07f * sin(t * seg / 2).toFloat() else 1f
            return V3(cx + (sin(t) * rx * wave).toFloat(), y, cz + (cos(t) * rz * wave).toFloat())
        }
        for (i in 0 until seg) {
            val col = if (pleats && i % 2 == 1) shade(color, 0.82f) else color
            quad(ring(yBottom, rBottomX, rBottomZ, i), ring(yBottom, rBottomX, rBottomZ, i + 1),
                ring(yTop, rTopX, rTopZ, i + 1), ring(yTop, rTopX, rTopZ, i), col)
        }
    }

    private fun box(center: V3, sx: Float, sy: Float, sz: Float, color: Int) {
        val x0 = center.x - sx / 2; val x1 = center.x + sx / 2
        val y0 = center.y - sy / 2; val y1 = center.y + sy / 2
        val z0 = center.z - sz / 2; val z1 = center.z + sz / 2
        val p = arrayOf(
            V3(x0, y0, z0), V3(x1, y0, z0), V3(x1, y1, z0), V3(x0, y1, z0),
            V3(x0, y0, z1), V3(x1, y0, z1), V3(x1, y1, z1), V3(x0, y1, z1)
        )
        quad(p[4], p[5], p[6], p[7], color)                 // avant
        quad(p[1], p[0], p[3], p[2], shade(color, 0.8f))    // arrière
        quad(p[0], p[4], p[7], p[3], shade(color, 0.9f))    // gauche
        quad(p[5], p[1], p[2], p[6], shade(color, 0.94f))   // droite
        quad(p[7], p[6], p[2], p[3], blend(color, Color.WHITE, 0.18f)) // dessus
        quad(p[0], p[1], p[5], p[4], shade(color, 0.7f))    // dessous
    }

    private fun arcTube(points: List<V3>, r: Float, color: Int) {
        for (i in 0 until points.size - 1) tube(points[i], points[i + 1], r, r, color, 6)
        for (p in points) sphere(p, r, color, 6, 5)
    }

    private fun star3D(center: V3, size: Float, color: Int) {
        sphere(center, size * 0.42f, color, 8, 6)
        for (i in 0 until 5) {
            val ang = -PI / 2 + i * 2 * PI / 5
            val tip = V3(center.x + (cos(ang) * size).toFloat(), center.y - (sin(ang) * size).toFloat(), center.z)
            tube(center, tip, size * 0.30f, size * 0.05f, color, 6)
        }
    }

    private fun heart3D(center: V3, size: Float, color: Int) {
        sphere(V3(center.x - size * 0.42f, center.y + size * 0.30f, center.z), size * 0.48f, color, 9, 7)
        sphere(V3(center.x + size * 0.42f, center.y + size * 0.30f, center.z), size * 0.48f, color, 9, 7)
        tube(V3(center.x, center.y + size * 0.35f, center.z),
            V3(center.x, center.y - size * 0.95f, center.z), size * 0.72f, size * 0.06f, color, 9)
    }

    private fun build(p: Idol3DParams, timeSec: Float, dancing: Boolean, quality: Int) {
        tris.clear()
        val lon = if (quality >= 2) 18 else if (quality == 1) 14 else 11
        val lat = if (quality >= 2) 13 else if (quality == 1) 10 else 8
        val seg = if (quality >= 1) 10 else 8
        val phase = timeSec * 2.6f
        val bounce = if (dancing) abs(sin(phase.toDouble())).toFloat() * 0.075f else sin(timeSec * 1.7).toFloat() * 0.015f
        val sway = if (dancing) sin(phase.toDouble()).toFloat() * 0.045f else sin(timeSec * 1.1).toFloat() * 0.012f
        val by = bounce
        val skinLight = blend(p.skin, Color.WHITE, 0.30f)
        val skinShadow = shade(p.skin, 0.84f)
        val hairDark = shade(p.hairColor, 0.72f)
        val hairLight = blend(p.hairColor2, Color.WHITE, 0.22f)

        // Socle de scène
        frustumY(0f, 0f, -0.045f, 0.0f, 0.82f, 0.62f, 0.76f, 0.57f, Color.argb(120, 255, 255, 255), 22)
        frustumY(0f, 0f, 0.0f, 0.035f, 0.76f, 0.57f, 0.72f, 0.54f, Color.argb(90, 255, 183, 213), 22)

        // ----- Jambes et chaussures -----
        val step = if (dancing) sin(phase.toDouble()).toFloat() else 0f
        for (side in floatArrayOf(-1f, 1f)) {
            val sStep = if (side < 0) step else -step
            val hip = V3(side * 0.17f + sway * 0.4f, 1.34f + by, 0f)
            val knee = V3(side * 0.20f + sway * 0.2f, 0.80f + by * 0.55f, 0.05f + sStep * 0.07f)
            val ankle = V3(side * 0.21f, 0.20f + max(0f, sStep) * 0.05f, sStep * 0.13f)
            when (p.bottomStyle) {
                3 -> { // pantalon large
                    tube(hip, knee, 0.185f, 0.165f, p.skirt, seg, shade(p.skirt, 0.88f))
                    tube(knee, ankle, 0.165f, 0.145f, p.skirt, seg, shade(p.skirt, 0.88f))
                }
                2 -> { // short puis jambes
                    tube(hip, V3(knee.x, 0.98f + by * 0.6f, knee.z), 0.175f, 0.155f, p.skirt, seg, shade(p.skirt, 0.88f))
                    tube(V3(knee.x, 1.02f + by * 0.6f, knee.z), knee, 0.115f, 0.10f, p.skin, seg, skinShadow)
                    tube(knee, ankle, 0.10f, 0.082f, p.skin, seg, skinShadow)
                }
                else -> {
                    tube(hip, knee, 0.125f, 0.105f, p.skin, seg, skinShadow)
                    tube(knee, ankle, 0.105f, 0.082f, p.skin, seg, skinShadow)
                }
            }
            sphere(knee, 0.105f, skinLight, 8, 6)
            if (p.shoeStyle == 0 || p.shoeStyle == 3) {
                tube(V3(ankle.x, ankle.y + 0.16f, ankle.z), ankle, 0.095f, 0.09f, Color.WHITE, seg)
                tube(V3(ankle.x, ankle.y + 0.15f, ankle.z), V3(ankle.x, ankle.y + 0.10f, ankle.z), 0.098f, 0.098f, p.top, seg)
            }
            if (p.shoeStyle == 1 || p.shoeStyle == 5) {
                tube(V3(ankle.x, ankle.y + 0.34f, ankle.z), ankle, 0.115f, 0.105f,
                    if (p.shoeStyle == 1) Color.rgb(70, 48, 80) else Color.rgb(45, 38, 70), seg)
            }
            val shoeColor = when (p.shoeStyle) {
                1 -> Color.rgb(70, 48, 80); 2 -> Color.rgb(255, 150, 190)
                3 -> Color.WHITE; 4 -> p.top; 5 -> Color.rgb(45, 38, 70)
                else -> p.accent
            }
            val shoeY = ankle.y - 0.10f
            ellipsoid(V3(ankle.x, shoeY, ankle.z + 0.07f), 0.135f, 0.095f, 0.25f, shoeColor, 11, 8,
                color2 = blend(shoeColor, Color.WHITE, 0.35f))
            box(V3(ankle.x, shoeY - 0.075f, ankle.z + 0.07f), 0.27f, 0.055f, 0.50f, Color.WHITE)
            if (p.shoeStyle == 3) box(V3(ankle.x, shoeY - 0.13f, ankle.z + 0.07f), 0.28f, 0.07f, 0.52f, p.accent)
            star3D(V3(ankle.x + side * 0.10f, shoeY + 0.02f, ankle.z + 0.20f), 0.045f, Color.WHITE)
        }

        // ----- Bas de tenue -----
        val waistY = 1.58f + by
        when (p.bottomStyle) {
            1 -> for (layer in 0..2) { // tulle en couches
                val topY = waistY - layer * 0.13f
                frustumY(sway * 0.4f, 0f, topY - 0.24f, topY,
                    0.46f + layer * 0.075f, 0.38f + layer * 0.06f, 0.30f, 0.24f,
                    blend(p.skirt, Color.WHITE, 0.42f - layer * 0.13f), 20, pleats = true)
            }
            2, 3 -> frustumY(sway * 0.4f, 0f, waistY - 0.16f, waistY + 0.05f, 0.34f, 0.27f, 0.31f, 0.25f, p.skirt, 18)
            4 -> frustumY(sway * 0.4f, 0f, 0.34f + by * 0.4f, waistY,
                0.50f, 0.41f, 0.30f, 0.24f, p.skirt, 20, pleats = true)
            5 -> frustumY(sway * 0.4f, 0f, waistY - 0.48f, waistY,
                0.58f, 0.47f, 0.30f, 0.24f, p.skirt, 20, pleats = true)
            else -> frustumY(sway * 0.4f, 0f, waistY - 0.46f, waistY,
                0.53f, 0.43f, 0.30f, 0.24f, p.skirt, 20, pleats = true)
        }
        if (p.bottomStyle != 2 && p.bottomStyle != 3) {
            val hemY = when (p.bottomStyle) { 1 -> waistY - 0.50f; 4 -> 0.36f + by * 0.4f; 5 -> waistY - 0.48f; else -> waistY - 0.46f }
            val hemR = when (p.bottomStyle) { 1 -> 0.61f; 4 -> 0.50f; 5 -> 0.58f; else -> 0.53f }
            frustumY(sway * 0.4f, 0f, hemY, hemY + 0.055f, hemR, hemR * 0.81f, hemR * 0.985f, hemR * 0.80f, p.accent, 20)
        }

        // ----- Torse -----
        val torsoC = V3(sway * 0.55f, 1.84f + by, 0f)
        ellipsoid(torsoC, 0.355f, 0.44f, 0.255f, p.top, lon, lat,
            color2 = blend(p.top, Color.WHITE, 0.38f))
        frustumY(sway * 0.45f, 0f, waistY - 0.02f, waistY + 0.09f, 0.325f, 0.26f, 0.335f, 0.27f, p.accent, 18)
        when (p.topStyle) {
            1 -> { // cardigan ouvert
                ellipsoid(V3(torsoC.x, torsoC.y - 0.02f, 0.20f), 0.16f, 0.34f, 0.10f, Color.WHITE, 10, 8)
                for (side in floatArrayOf(-1f, 1f))
                    tube(V3(torsoC.x + side * 0.15f, torsoC.y + 0.34f, 0.24f),
                        V3(torsoC.x + side * 0.20f, torsoC.y - 0.34f, 0.20f), 0.035f, 0.035f, p.accent, 6)
            }
            2 -> for (side in floatArrayOf(-1f, 1f)) // veste
                ellipsoid(V3(torsoC.x + side * 0.24f, torsoC.y, 0.13f), 0.16f, 0.38f, 0.16f,
                    shade(p.top, 0.78f), 10, 8)
            3 -> { // blouse + col
                val pts = (0..8).map { i ->
                    val t = PI * i / 8
                    V3(torsoC.x + (cos(t) * 0.20).toFloat(), torsoC.y + 0.34f - (sin(t) * 0.10).toFloat(), 0.22f)
                }
                arcTube(pts, 0.035f, Color.WHITE)
            }
            4 -> box(V3(torsoC.x, torsoC.y - 0.24f, 0.24f), 0.34f, 0.20f, 0.07f, shade(p.top, 0.86f)) // poche hoodie
            5 -> for (i in 0 until 14) { // paillettes
                val a = i * 2.399f
                val px = torsoC.x + cos(a.toDouble()).toFloat() * 0.24f
                val py = torsoC.y + sin(a * 1.7).toFloat() * 0.30f
                sphere(V3(px, py, 0.245f), 0.028f, if (i % 2 == 0) Color.rgb(255, 217, 61) else Color.WHITE, 6, 5)
            }
            else -> star3D(V3(torsoC.x, torsoC.y + 0.08f, 0.27f), 0.13f, p.accent)
        }

        // ----- Bras selon la pose -----
        val armSwing = if (dancing) sin(phase.toDouble()).toFloat() else 0f
        fun arm(side: Float): Pair<V3, V3> {
            val shoulder = V3(sway * 0.55f + side * 0.37f, 2.06f + by, 0f)
            val (elbow, hand) = when (p.pose) {
                4 -> Pair(V3(side * 0.52f, 2.18f + by, 0.18f), V3(side * 0.13f, 2.52f + by, 0.42f)) // cœur
                5 -> if (side > 0) Pair(V3(0.58f, 2.34f + by, 0.10f), V3(0.34f, 2.78f + by, 0.30f)) // salut
                     else Pair(V3(-0.54f, 1.78f + by, 0.06f), V3(-0.58f, 1.42f + by, 0.16f))
                6 -> if (side > 0) Pair(V3(0.56f, 1.86f + by, 0.16f), V3(0.30f, 2.38f + by, 0.40f)) // micro
                     else Pair(V3(-0.56f, 1.96f + by, 0.10f), V3(-0.72f, 2.28f + by, 0.22f))
                7 -> Pair(V3(side * 0.56f, 1.76f + by, 0.10f), V3(side * 0.34f, 1.52f + by, 0.26f)) // confiance
                8 -> Pair(V3(side * 0.50f, 1.74f + by, 0.04f), V3(side * 0.54f, 1.38f + by, 0.14f)) // repos
                else -> { // danse : bras opposés qui montent et descendent
                    val lift = if (side < 0) armSwing else -armSwing
                    val variant = (p.pose % 4) * 0.12f
                    Pair(
                        V3(side * (0.56f + variant * 0.2f), 1.98f + by + lift * 0.18f, 0.10f),
                        V3(side * (0.66f - variant * 0.3f), 2.30f + by + lift * 0.42f, 0.24f)
                    )
                }
            }
            tube(shoulder, elbow, 0.135f, 0.105f, p.top, seg, shade(p.top, 0.88f))
            sphere(elbow, 0.10f, p.skin, 8, 6)
            tube(elbow, hand, 0.092f, 0.078f, p.skin, seg, skinShadow)
            sphere(hand, 0.095f, skinLight, 9, 7)
            if ((p.jewelry == 3 || p.jewelry == 5) && side > 0) {
                val wrist = elbow + (hand - elbow) * 0.78f
                sphere(wrist, 0.105f, Color.rgb(255, 217, 61), 8, 6)
            }
            return Pair(elbow, hand)
        }
        arm(-1f)
        val rightArm = arm(1f)
        if (p.pose == 4) heart3D(V3(0f, 2.58f + by, 0.50f), 0.17f, Color.rgb(255, 105, 160))
        if (p.pose == 6) {
            val hand = rightArm.second
            tube(hand, V3(hand.x - 0.10f, hand.y + 0.20f, hand.z + 0.06f), 0.045f, 0.045f, Color.rgb(55, 45, 75), 8)
            sphere(V3(hand.x - 0.12f, hand.y + 0.27f, hand.z + 0.07f), 0.105f, p.micColor, 10, 8)
            sphere(V3(hand.x - 0.15f, hand.y + 0.32f, hand.z + 0.13f), 0.035f, Color.WHITE, 6, 5)
        }
        if (p.bagStyle > 0) {
            val bagColors = intArrayOf(Color.rgb(255, 150, 200), Color.rgb(126, 200, 255),
                Color.rgb(255, 217, 61), Color.rgb(179, 136, 255))
            val bc = bagColors[(p.bagStyle - 1).coerceIn(0, 3)]
            tube(V3(sway * 0.55f + 0.30f, 2.12f + by, 0.16f), V3(-0.48f, 1.48f + by, 0.20f), 0.028f, 0.028f, bc, 6)
            box(V3(-0.50f, 1.32f + by, 0.20f), 0.30f, 0.26f, 0.13f, bc)
            star3D(V3(-0.50f, 1.34f + by, 0.28f), 0.07f, Color.WHITE)
        }

        // ----- Cou et tête -----
        tube(V3(sway * 0.6f, 2.14f + by, 0f), V3(sway * 0.65f, 2.36f + by, 0f), 0.115f, 0.105f, p.skin, seg, skinShadow)
        val headRx = when (p.faceShape) { 1 -> 0.47f; 2 -> 0.55f; 3 -> 0.45f; 4 -> 0.53f; else -> 0.50f }
        val headRy = when (p.faceShape) { 1 -> 0.58f; 2 -> 0.52f; 3 -> 0.60f; 4 -> 0.54f; else -> 0.57f }
        val headC = V3(sway * 0.7f, 2.78f + by, 0f)
        for (side in floatArrayOf(-1f, 1f)) {
            ellipsoid(V3(headC.x + side * (headRx - 0.01f), headC.y - 0.02f, 0f), 0.07f, 0.11f, 0.06f, p.skin, 8, 7)
            if (p.jewelry == 1 || p.jewelry == 4 || p.jewelry == 5)
                sphere(V3(headC.x + side * (headRx + 0.02f), headC.y - 0.16f, 0.03f), 0.045f, Color.rgb(255, 217, 61), 7, 6)
        }
        ellipsoid(headC, headRx, headRy, 0.45f, p.skin, lon, lat, color2 = skinLight)
        // Menton doux
        ellipsoid(V3(headC.x, headC.y - headRy * 0.72f, 0.16f), headRx * 0.62f, headRy * 0.42f, 0.30f, p.skin, 12, 9,
            color2 = skinLight)

        // Visage (sur la surface avant de la tête, tourne avec elle)
        val faceZ = 0.435f
        if (p.blush != 3) {
            val blushColor = when (p.blush) {
                1 -> Color.rgb(255, 190, 150); 4 -> Color.rgb(255, 150, 130)
                5 -> Color.rgb(255, 205, 130); else -> Color.rgb(255, 165, 200)
            }
            for (side in floatArrayOf(-1f, 1f))
                ellipsoid(V3(headC.x + side * 0.29f, headC.y - 0.16f, faceZ - 0.045f),
                    0.115f, 0.065f, 0.030f, blushColor, 9, 7)
        }
        val blink = (timeSec % 3.7f) > 3.55f
        for (side in floatArrayOf(-1f, 1f)) {
            val ex = headC.x + side * 0.185f
            val ey = headC.y + 0.03f
            if (blink || p.expression == 1) {
                val pts = (0..6).map { i ->
                    val t = PI * i / 6
                    V3(ex - 0.085f + i * 0.028f, ey - (sin(t) * 0.045).toFloat(), faceZ + 0.015f)
                }
                arcTube(pts, 0.016f, Color.rgb(55, 35, 65))
            } else {
                ellipsoid(V3(ex, ey, faceZ - 0.01f), 0.088f, 0.115f, 0.035f, Color.WHITE, 10, 8)
                ellipsoid(V3(ex, ey - 0.005f, faceZ + 0.018f), 0.052f, 0.075f, 0.028f, p.eyeColor, 9, 7)
                ellipsoid(V3(ex, ey - 0.005f, faceZ + 0.040f), 0.027f, 0.045f, 0.020f, Color.rgb(35, 22, 50), 8, 6)
                sphere(V3(ex - 0.022f, ey + 0.035f, faceZ + 0.058f), 0.018f, Color.WHITE, 6, 5)
                sphere(V3(ex + 0.025f, ey - 0.035f, faceZ + 0.055f), 0.011f, Color.WHITE, 6, 5)
                // Eyeliner et cils
                val linerPts = (0..6).map { i ->
                    val t = PI * i / 6
                    V3(ex - 0.095f + i * 0.032f, ey + 0.085f + (sin(t) * 0.045).toFloat(), faceZ + 0.020f)
                }
                arcTube(linerPts, 0.015f, Color.rgb(55, 35, 65))
                tube(V3(ex + side * 0.09f, ey + 0.10f, faceZ + 0.02f),
                    V3(ex + side * 0.14f, ey + 0.15f, faceZ), 0.014f, 0.006f, Color.rgb(55, 35, 65), 5)
            }
            // Sourcil
            val browPts = (0..5).map { i ->
                val t = PI * i / 5
                V3(ex - 0.085f + i * 0.034f, ey + 0.205f + (sin(t) * 0.035).toFloat(), faceZ + 0.005f)
            }
            arcTube(browPts, 0.017f, shade(p.hairColor, 0.75f))
        }
        sphere(V3(headC.x, headC.y - 0.13f, faceZ + 0.035f), 0.034f, skinShadow, 7, 6)
        when (p.expression) {
            3 -> ellipsoid(V3(headC.x, headC.y - 0.30f, faceZ + 0.01f), 0.055f, 0.075f, 0.03f, p.lipColor, 9, 7)
            2, 4 -> {
                val pts = (0..6).map { i ->
                    val t = PI * i / 6
                    V3(headC.x - 0.09f + i * 0.03f, headC.y - 0.27f - (sin(t) * 0.055).toFloat(), faceZ + 0.02f)
                }
                arcTube(pts, 0.022f, p.lipColor)
            }
            else -> {
                ellipsoid(V3(headC.x, headC.y - 0.285f, faceZ + 0.005f), 0.085f, 0.042f, 0.032f, p.lipColor, 10, 7)
                ellipsoid(V3(headC.x, headC.y - 0.265f, faceZ + 0.025f), 0.045f, 0.016f, 0.018f,
                    blend(p.lipColor, Color.WHITE, 0.45f), 8, 6)
            }
        }
        if (p.jewelry == 2 || p.jewelry == 4 || p.jewelry == 5) {
            val pts = (0..10).map { i ->
                val t = PI * i / 10
                V3(sway * 0.6f + (cos(t) * 0.21).toFloat(), 2.22f + by - (sin(t) * 0.17).toFloat(), 0.24f)
            }
            arcTube(pts, 0.016f, Color.rgb(255, 217, 61))
            star3D(V3(sway * 0.6f, 2.02f + by, 0.30f), 0.055f, Color.rgb(255, 217, 61))
        }

        // ----- Cheveux -----
        val hairSway = sway * 1.15f + if (dancing) sin(phase - 0.7).toFloat() * 0.03f else 0f
        val lenK = floatArrayOf(0.45f, 0.75f, 1.05f, 1.35f)[p.hairLength.coerceIn(0, 3)]
        // Masse arrière
        when (p.hairStyle) {
            1 -> for (side in floatArrayOf(-1f, 1f)) { // couettes
                ellipsoid(V3(headC.x + side * 0.63f + hairSway * 0.4f, headC.y - 0.42f * lenK, -0.08f),
                    0.25f, 0.62f * lenK + 0.18f, 0.25f, p.hairColor, lon, lat, color2 = hairLight)
                sphere(V3(headC.x + side * 0.52f, headC.y + 0.34f, 0.10f), 0.085f, p.accent, 8, 6)
            }
            3 -> { // chignon
                ellipsoid(V3(headC.x + hairSway * 0.3f, headC.y - 0.28f, -0.20f),
                    headRx + 0.08f, 0.52f, 0.38f, p.hairColor, lon, lat, color2 = hairLight)
                sphere(V3(headC.x, headC.y + headRy + 0.16f, -0.10f), 0.24f, p.hairColor, 12, 9)
                sphere(V3(headC.x - 0.08f, headC.y + headRy + 0.28f, 0.02f), 0.07f, hairLight, 7, 6)
            }
            4 -> { // queue haute courbée
                ellipsoid(V3(headC.x + hairSway * 0.3f, headC.y - 0.22f, -0.20f),
                    headRx + 0.07f, 0.48f, 0.37f, p.hairColor, lon, lat, color2 = hairLight)
                var prev = V3(headC.x + 0.10f, headC.y + headRy + 0.10f, -0.12f)
                for (i in 1..5) {
                    val t = i / 5f
                    val next = V3(
                        headC.x + 0.10f + sin(t * 2.2).toFloat() * 0.34f + hairSway * t,
                        headC.y + headRy + 0.10f - t * (0.75f + lenK * 0.75f),
                        -0.12f - sin(t * PI).toFloat() * 0.18f
                    )
                    tube(prev, next, 0.17f - t * 0.07f, 0.15f - t * 0.07f, p.hairColor, seg, hairDark)
                    sphere(next, 0.15f - t * 0.06f, p.hairColor, 9, 7)
                    prev = next
                }
                sphere(V3(headC.x + 0.10f, headC.y + headRy + 0.12f, -0.06f), 0.09f, p.accent, 8, 6)
            }
            5 -> { // tresses devant
                ellipsoid(V3(headC.x + hairSway * 0.3f, headC.y - 0.30f, -0.20f),
                    headRx + 0.08f, 0.55f, 0.38f, p.hairColor, lon, lat, color2 = hairLight)
                for (side in floatArrayOf(-1f, 1f)) {
                    var yy = headC.y - 0.18f
                    var i = 0
                    while (yy > headC.y - 0.55f - lenK * 0.75f) {
                        sphere(V3(headC.x + side * (0.50f + if (i % 2 == 0) 0.035f else -0.035f) + hairSway * 0.3f,
                            yy, 0.24f), 0.125f, if (i % 2 == 0) p.hairColor else shade(p.hairColor, 0.88f), 9, 7)
                        yy -= 0.17f; i++
                    }
                    sphere(V3(headC.x + side * 0.50f + hairSway * 0.3f, yy, 0.24f), 0.07f, p.accent, 7, 6)
                }
            }
            6 -> { // ondulations
                ellipsoid(V3(headC.x + hairSway * 0.4f, headC.y - 0.48f * lenK, -0.18f),
                    headRx + 0.13f, 0.55f + lenK * 0.42f, 0.40f, p.hairColor, lon, lat, color2 = hairLight)
                for (side in floatArrayOf(-1f, 1f)) {
                    var yy = headC.y + 0.18f
                    while (yy > headC.y - 0.45f - lenK * 0.72f) {
                        sphere(V3(headC.x + side * (headRx + 0.10f) + hairSway * 0.4f, yy, 0.10f),
                            0.16f, p.hairColor, 9, 7)
                        yy -= 0.24f
                    }
                }
            }
            2 -> ellipsoid(V3(headC.x + hairSway * 0.3f, headC.y - 0.34f, -0.16f), // carré
                headRx + 0.11f, 0.62f, 0.42f, p.hairColor, lon, lat, color2 = hairLight)
            7 -> ellipsoid(V3(headC.x + hairSway * 0.2f, headC.y - 0.10f, -0.18f), // court doux
                headRx + 0.08f, 0.50f, 0.40f, p.hairColor, lon, lat, color2 = hairLight)
            else -> ellipsoid(V3(headC.x + hairSway * 0.45f, headC.y - 0.52f * lenK, -0.18f), // longs
                headRx + 0.12f, 0.58f + lenK * 0.45f, 0.41f, p.hairColor, lon, lat, color2 = hairLight)
        }
        // Calotte : coquille ouverte sur le visage
        val fringeThreshold = when (p.fringe) { 3 -> 0.52f; 1 -> 0.34f; 2 -> 0.30f; 4 -> 0.24f; else -> 0.28f }
        ellipsoid(V3(headC.x, headC.y + 0.07f, -0.035f), headRx + 0.075f, headRy + 0.075f, 0.50f,
            p.hairColor, lon, lat,
            skip = { dir -> dir.z > 0.22f && dir.y < fringeThreshold },
            color2 = hairLight)
        // Frange avant
        if (p.fringe != 3) {
            ellipsoid(V3(headC.x, headC.y + 0.10f, -0.02f), headRx + 0.085f, headRy + 0.085f, 0.51f,
                p.hairColor, lon, lat,
                skip = { dir ->
                    val sideCut = p.fringe == 2 && dir.x < -0.15f
                    !(dir.z > 0.30f && dir.y > fringeThreshold - 0.34f && dir.y < fringeThreshold + 0.22f) || sideCut
                },
                color2 = hairLight)
        }
        // Mèches latérales devant les épaules
        if (p.hairStyle != 1 && p.hairStyle != 7) {
            for (side in floatArrayOf(-1f, 1f)) {
                val top = V3(headC.x + side * (headRx + 0.02f), headC.y + 0.28f, 0.20f)
                val bottom = V3(headC.x + side * (headRx + 0.06f) + hairSway * 0.5f,
                    headC.y - 0.45f - lenK * 0.55f, 0.24f)
                tube(top, bottom, 0.145f, 0.085f, p.hairColor, seg, hairDark)
                sphere(bottom, 0.085f, p.hairColor, 8, 6)
                tube(V3(top.x - side * 0.05f, top.y - 0.05f, top.z + 0.10f),
                    V3(bottom.x - side * 0.03f, bottom.y + 0.10f, bottom.z + 0.06f),
                    0.035f, 0.020f, hairLight, 6)
            }
        }
        // Reflets de mèches sur la calotte
        for (i in -2..2) {
            if (i == 0) continue
            val sx = headC.x + i * 0.17f
            tube(V3(sx, headC.y + headRy + 0.02f, 0.16f),
                V3(sx + i * 0.05f + hairSway * 0.3f, headC.y + 0.18f, 0.34f),
                0.026f, 0.016f, Color.argb(150, 255, 255, 255), 5)
        }

        // ----- Accessoire de cheveux -----
        val accY = headC.y + headRy + 0.10f
        when (p.accessory) {
            1 -> { // nœud
                for (side in floatArrayOf(-1f, 1f))
                    ellipsoid(V3(headC.x + side * 0.20f, accY, 0.24f), 0.20f, 0.11f, 0.07f, p.accent, 10, 7)
                sphere(V3(headC.x, accY, 0.30f), 0.085f, shade(p.accent, 0.85f), 8, 6)
            }
            2 -> { // couronne
                frustumY(headC.x, 0.02f, accY - 0.04f, accY + 0.10f, 0.34f, 0.30f, 0.36f, 0.32f,
                    Color.rgb(255, 217, 61), 14)
                for (i in 0 until 6) {
                    val t = 2 * PI * i / 6
                    val px = headC.x + (sin(t) * 0.35).toFloat()
                    val pz = 0.02f + (cos(t) * 0.31).toFloat()
                    tube(V3(px, accY + 0.08f, pz), V3(px, accY + 0.30f, pz), 0.065f, 0.012f,
                        Color.rgb(255, 217, 61), 6)
                    sphere(V3(px, accY + 0.32f, pz), 0.035f, Color.rgb(255, 126, 182), 6, 5)
                }
            }
            3 -> { star3D(V3(headC.x - 0.34f, accY - 0.02f, 0.28f), 0.13f, Color.rgb(255, 217, 61))
                   star3D(V3(headC.x + 0.36f, accY + 0.06f, 0.24f), 0.10f, Color.rgb(255, 217, 61)) }
            4 -> for (i in 0..10) { // perles
                val t = PI * i / 10
                sphere(V3(headC.x + (cos(t) * (headRx + 0.05f)).toFloat(),
                    headC.y + 0.22f + (sin(t) * (headRy - 0.05f)).toFloat(), 0.30f),
                    0.042f, Color.WHITE, 7, 6)
            }
            5 -> { // serre-tête
                val pts = (0..12).map { i ->
                    val t = PI * i / 12
                    V3(headC.x + (cos(t) * (headRx + 0.06f)).toFloat(),
                        headC.y + 0.10f + (sin(t) * (headRy + 0.03f)).toFloat(), 0.18f)
                }
                arcTube(pts, 0.040f, p.accent)
            }
            6 -> for (i in 0 until 3) { // fleurs
                val fx = headC.x - 0.30f + i * 0.28f
                for (k in 0 until 5) {
                    val t = 2 * PI * k / 5
                    sphere(V3(fx + (cos(t) * 0.075).toFloat(), accY + (sin(t) * 0.075).toFloat(), 0.30f),
                        0.055f, Color.rgb(255, 183, 213), 7, 6)
                }
                sphere(V3(fx, accY, 0.34f), 0.045f, Color.rgb(255, 217, 61), 7, 6)
            }
            7 -> heart3D(V3(headC.x + 0.34f, accY, 0.28f), 0.13f, Color.rgb(255, 105, 160))
            else -> { }
        }
    }

    /**
     * Dessine l'idol 3D. [cx] centre horizontal, [groundY] sol en pixels,
     * [heightPx] hauteur totale souhaitée, [yaw]/[pitch] rotation en radians.
     */
    fun draw(
        c: Canvas, cx: Float, groundY: Float, heightPx: Float,
        yaw: Float, pitch: Float, timeSec: Float, dancing: Boolean,
        params: Idol3DParams, quality: Int = 1
    ) {
        if (heightPx < 30f) return
        build(params, timeSec, dancing, quality)
        // Ombre au sol
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(58, 40, 10, 70)
        c.drawOval(RectF(cx - heightPx * 0.24f, groundY - heightPx * 0.035f,
            cx + heightPx * 0.24f, groundY + heightPx * 0.035f), paint)

        val scale = heightPx / 3.72f
        val focal = 6.8f
        val cosY = cos(yaw.toDouble()).toFloat(); val sinY = sin(yaw.toDouble()).toFloat()
        val cosX = cos(pitch.toDouble()).toFloat(); val sinX = sin(pitch.toDouble()).toFloat()
        fun rotate(v: V3): V3 {
            val x1 = v.x * cosY + v.z * sinY
            val z1 = -v.x * sinY + v.z * cosY
            val cy = v.y - 1.72f
            val y2 = cy * cosX - z1 * sinX + 1.72f
            val z2 = cy * sinX + z1 * cosX
            return V3(x1, y2, z2)
        }
        class Proj(val x: Float, val y: Float, val z: Float)
        fun project(v: V3): Proj {
            val r = rotate(v)
            val f = focal / max(2.5f, focal - r.z)
            return Proj(cx + r.x * scale * f, groundY - r.y * scale * f, r.z)
        }
        val light = V3(-0.45f, 0.72f, 0.85f).norm()
        val ordered = tris.map { t ->
            val ra = rotate(t.a); val rb = rotate(t.b); val rc = rotate(t.c)
            Triple(t, (ra.z + rb.z + rc.z) / 3f, Triple(ra, rb, rc))
        }.sortedBy { it.second }
        paint.style = Paint.Style.FILL
        val strokeW = max(0.55f, heightPx / 1100f)
        for ((t, _, rot) in ordered) {
            val normal = (rot.second - rot.first).cross(rot.third - rot.first).norm()
            val diffuse = max(0f, normal.dot(light))
            val facing = abs(normal.z)
            val factor = 0.60f + 0.50f * diffuse + 0.10f * facing
            val pa = project(t.a); val pb = project(t.b); val pc = project(t.c)
            path.reset()
            path.moveTo(pa.x, pa.y); path.lineTo(pb.x, pb.y); path.lineTo(pc.x, pc.y); path.close()
            paint.color = shade(t.color, min(1.22f, factor))
            c.drawPath(path, paint)
            // Facettes visibles : le maillage 3D se lit comme un modèle low-poly doux.
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = strokeW
            paint.color = Color.argb(26, 60, 25, 90)
            c.drawPath(path, paint)
            paint.style = Paint.Style.FILL
        }
    }
}
