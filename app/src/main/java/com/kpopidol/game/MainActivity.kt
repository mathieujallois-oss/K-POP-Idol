package com.kpopidol.game

import android.Manifest
import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.ExifInterface
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.media.AudioTrack
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

// ---------- Données du jeu (tout est fictif et original) ----------

data class Song(
    val title: String,
    val subtitle: String,
    val bpm: Int,
    val bars: Int,
    val difficulty: String,
    val unlockFans: Int,
    val melody: IntArray,      // notes MIDI par croche, 0 = silence
    val chords: IntArray,      // fondamentale MIDI par mesure
    val color: Int,
    val chordKinds: IntArray = intArrayOf() // par mesure : 0 = mineur, 1 = majeur
)

object Songs {
    // Compositions 100 % originales : aucun sample, aucune mélodie ni parole reprise.
    // L'esprit recherché est seulement celui d'une pop héroïque moderne :
    // refrains chantés en groupe, harmonies, groove dansant, basse EDM,
    // guitare synthétique et montées de scène.
    val list = listOf(
        Song(
            "Lumière dans la nuit", "Un refrain héroïne pop, doux mais déterminé", 124, 24, "Facile ★", 0,
            intArrayOf(
                74,0,77,81, 84,81,77,74, 70,74,77,74, 81,77,74,70,
                72,77,81,84, 81,77,74,72, 74,0,81,79, 77,74,72,0,
                86,86,0,86, 84,0,81,84, 82,82,0,82, 81,0,77,81,
                86,86,0,86, 88,86,84,81, 79,77,74,72, 74,0,0,0
            ),
            intArrayOf(38,46,41,48, 38,46,41,48, 38,46,41,48, 38,46,41,48, 38,46,41,48, 38,46,41,48),
            Color.rgb(255,126,182),
            intArrayOf(0,1,1,1, 0,1,1,1, 0,1,1,1, 0,1,1,1, 0,1,1,1, 0,1,1,1)
        ),
        Song(
            "Néon et poussière d'étoiles", "Groove chanté, rap doux et montée de scène", 132, 28, "Normal ★★", 600,
            intArrayOf(
                69,69,0,72, 74,72,69,0, 65,69,72,69, 76,72,69,65,
                67,72,76,79, 76,72,67,64, 69,0,76,74, 72,69,0,0,
                81,81,0,81, 79,0,76,79, 77,77,0,77, 76,0,72,76,
                81,81,0,81, 83,81,79,76, 74,72,69,0, 69,0,0,0
            ),
            intArrayOf(45,41,48,43, 45,41,48,43, 45,41,48,43, 45,41,48,43, 45,41,48,43, 45,41,48,43, 45,41,48,43),
            Color.rgb(126,200,255),
            intArrayOf(0,1,1,1, 0,1,1,1, 0,1,1,1, 0,1,1,1, 0,1,1,1, 0,1,1,1, 0,1,1,1)
        ),
        Song(
            "Cœur de cristal", "Drop EDM scintillant, esprit chasseuse de lumière", 140, 30, "Difficile ★★★", 3500,
            intArrayOf(
                76,0,79,83, 86,83,79,76, 72,76,79,76, 83,79,76,72,
                74,79,83,86, 83,79,74,71, 74,76,79,83, 86,0,83,0,
                88,88,0,88, 86,0,83,86, 84,84,0,84, 83,0,79,83,
                88,88,0,88, 91,88,86,83, 81,79,76,0, 76,0,0,0
            ),
            intArrayOf(40,48,43,50, 40,48,43,50, 40,48,43,50, 40,48,43,50, 40,48,43,50, 40,48,43,50, 40,48,43,50, 40,48),
            Color.rgb(179,136,255),
            intArrayOf(0,1,1,1, 0,1,1,1, 0,1,1,1, 0,1,1,1, 0,1,1,1, 0,1,1,1, 0,1,1,1, 0,1)
        ),
        Song(
            "Brille plus fort", "Le grand final pop-rock, toutes voix ensemble", 148, 32, "Légende ★★★★", 15000,
            intArrayOf(
                78,81,85,81, 88,85,81,78, 74,78,81,78, 85,81,78,74,
                76,81,85,88, 85,81,76,73, 76,78,81,85, 88,0,85,0,
                90,90,0,90, 88,0,85,88, 86,86,0,86, 85,0,81,85,
                90,90,0,90, 93,90,88,85, 83,81,78,0, 78,0,0,0
            ),
            intArrayOf(42,50,45,40, 42,50,45,40, 42,50,45,40, 42,50,45,40, 42,50,45,40, 42,50,45,40, 42,50,45,40, 42,50,45,40),
            Color.rgb(255,193,7),
            intArrayOf(0,1,1,1, 0,1,1,1, 0,1,1,1, 0,1,1,1, 0,1,1,1, 0,1,1,1, 0,1,1,1, 0,1,1,1)
        )
    )
}

data class Outfit(val name: String, val top: Int, val skirt: Int, val accent: Int, val price: Int)
val OUTFITS = listOf(
    Outfit("Bonbon rose", Color.rgb(255,126,182), Color.rgb(255,183,213), Color.WHITE, 0),
    Outfit("Ciel pastel", Color.rgb(126,200,255), Color.rgb(186,225,255), Color.WHITE, 0),
    Outfit("Menthe pop", Color.rgb(94,234,190), Color.rgb(190,255,230), Color.rgb(20,120,90), 150),
    Outfit("Lavande rêve", Color.rgb(179,136,255), Color.rgb(216,196,255), Color.WHITE, 250),
    Outfit("Soleil joyeux", Color.rgb(255,193,7), Color.rgb(255,224,130), Color.rgb(160,90,0), 400),
    Outfit("Nuit étoilée", Color.rgb(45,40,110), Color.rgb(90,80,200), Color.rgb(255,217,61), 650),
    Outfit("Arc-en-ciel", Color.rgb(255,105,135), Color.rgb(126,200,255), Color.rgb(255,217,61), 1000),
    Outfit("Reine dorée", Color.rgb(255,215,64), Color.rgb(255,240,180), Color.rgb(255,126,182), 1800)
)

val HAIR_COLORS = intArrayOf(
    Color.rgb(60,40,45), Color.rgb(140,85,50), Color.rgb(255,183,213), Color.rgb(179,136,255),
    Color.rgb(126,200,255), Color.rgb(255,120,90), Color.rgb(94,234,190), Color.rgb(255,217,61),
    Color.rgb(255,150,205), Color.rgb(110,150,255), Color.rgb(255,180,150), Color.rgb(215,205,235)
)
val HAIR_NAMES = listOf("Noir", "Chocolat", "Rose bonbon", "Lavande", "Bleu ciel", "Corail", "Menthe", "Blond soleil",
    "Rose-violet", "Bleu-violet", "Pêche-rose", "Argent lavande")
val HAIR_STYLES = listOf("Longs", "Couettes", "Carré", "Chignon", "Queue haute", "Tresses", "Ondulations", "Court doux")
val SKINS = intArrayOf(Color.rgb(255,224,196), Color.rgb(255,205,170), Color.rgb(232,170,130), Color.rgb(190,130,90), Color.rgb(140,95,65),
    Color.rgb(255,235,220), Color.rgb(245,190,155), Color.rgb(105,70,50))
val STAGE_NAMES = listOf("Lumi", "Nova", "Miel", "Suki", "Hana", "Rin", "Vivi", "Aya", "Momo", "Lila")
val GROUP_NAMES = listOf("STARLIGHT", "BONBON★POP", "LUNA GIRLS", "NEON PAPILLON", "CŒUR POP")
val CONCEPTS = listOf("Cute & pétillante", "Girl crush douce", "Rêveuse étoilée", "Rétro joyeuse")
val EYE_STYLES = listOf("Brillants", "Sourire ^^", "Étoiles", "Clin d'œil", "Doux", "Chat", "Grands ronds")
val EYE_COLORS = intArrayOf(Color.rgb(45,30,55), Color.rgb(120,72,40), Color.rgb(60,130,220), Color.rgb(150,90,220), Color.rgb(40,170,120), Color.rgb(235,90,150),
    Color.rgb(130,140,160), Color.rgb(190,130,50), Color.rgb(50,190,190), Color.rgb(190,160,255))
val EYE_COLOR_NAMES = listOf("Noir", "Marron", "Bleu", "Violet", "Vert", "Rose", "Gris", "Ambre", "Turquoise", "Lavande")
val BLUSH_STYLES = listOf("Rose", "Pêche", "Paillettes", "Aucun", "Corail", "Soleil", "Cœurs")
val MOUTH_STYLES = listOf("Lèvres douces", "Sourire", "Grand sourire", "Cœur", "Brillant", "Chat", "Émerveillée")
val FACE_MARKS = listOf("Aucune", "Rousseur", "Grain de beauté", "Étoile joue", "Étoiles joues", "Perles", "Soleil joue")
// Création détaillée esprit studio inZOI (v3.0) : beaucoup d'options, adaptées à 13 ans.
val FACE_SHAPES = listOf("Ovale", "Cœur", "Rond doux", "Fin", "Carré doux")
val SKIN_FINISH = listOf("Naturel", "Éclat", "Rosé", "Paillettes")
val BROW_STYLES = listOf("Doux", "Épais", "Confiant", "Fin", "Rond")
val LASH_STYLES = listOf("Aucun", "Naturels", "Doux", "Scène", "Aile")
val LINER_STYLES = listOf("Fin", "Aile douce", "Aile scène", "Rose", "Violet")
val SHADOW_NAMES = listOf("Aucun", "Rose", "Pêche", "Lavande", "Ciel", "Menthe", "Doré", "Argent")
val SHADOW_COLORS = intArrayOf(Color.WHITE, Color.rgb(255,150,200), Color.rgb(255,190,150), Color.rgb(190,160,255),
    Color.rgb(150,210,255), Color.rgb(150,240,205), Color.rgb(255,215,110), Color.rgb(210,215,235))
val LIP_NAMES = listOf("Rose bonbon", "Naturel", "Corail", "Framboise", "Pêche", "Lavande", "Rouge doux", "Brillant clair")
val LIP_COLORS = intArrayOf(Color.rgb(240,110,160), Color.rgb(225,150,140), Color.rgb(255,130,110), Color.rgb(215,70,120),
    Color.rgb(255,170,140), Color.rgb(190,140,220), Color.rgb(220,70,85), Color.rgb(255,185,205))
val NOSE_STYLES = listOf("Petit", "Fin", "Rond", "Droit")
val HAIR_LENGTHS = listOf("Court", "Mi-long", "Long", "Très long")
val HAIR_TEXTURES = listOf("Lisse", "Ondulé", "Bouclé", "Mèches")
val FRINGES = listOf("Droite douce", "Rideau", "Côté", "Sans frange", "Pointes")
val HAIR_ACCESSORIES = listOf("Aucun", "Nœud", "Couronne", "Étoiles", "Perles", "Serre-tête", "Fleurs", "Cœur")
val HAIR_SHINES = listOf("Mat", "Doux", "Brillant", "Miroir")
val EXPRESSIONS = listOf("Joyeuse", "Sourire fermé", "Confiante", "Surprise", "Concentrée", "Clin d'œil")
val POSE_STYLES = listOf("Danse auto", "Danse", "Cœur", "Salut", "Micro", "Confiance")
val AURA_STYLES = listOf("Aucune", "Rose", "Dorée", "Ciel", "Lavande")
val TOP_STYLES = listOf("Étoile", "Cardigan", "Veste", "Blouse", "Hoodie", "Paillettes")
val BOTTOM_STYLES = listOf("Jupe plissée", "Tulle", "Short", "Pantalon", "Jupe longue", "Patineuse")
val SHOE_STYLES = listOf("Sneakers", "Bottines", "Ballerines", "Plateformes", "Scène", "Bottes")
val JEWELRY_STYLES = listOf("Aucun", "Boucles", "Collier", "Bracelet", "Boucles+collier", "Tout")
val MIC_NAMES = listOf("Violet", "Rose", "Ciel", "Doré", "Menthe", "Noir")
val MIC_COLORS = intArrayOf(Color.rgb(120,95,200), Color.rgb(255,120,175), Color.rgb(110,190,255),
    Color.rgb(255,205,70), Color.rgb(90,220,180), Color.rgb(55,45,75))
val BAG_STYLES = listOf("Aucun", "Rose", "Ciel", "Soleil", "Lavande")
val STUDIO_BGS = listOf("Rose studio", "Scène néon", "Studio blanc", "Jardin pastel", "Nuit étoilée", "Ville néon", "Arc-en-ciel")
val STUDIO_LIGHTS = listOf("Douce", "Dorée", "Ciel", "Rose scène", "Aucune")
val STUDIO_CAMERAS = listOf("Plein pied", "Plan américain", "Portrait")
val STUDIO_FRAMES = listOf("Aucun", "Photocard", "Étoiles", "Cœurs", "Néon")
val STUDIO_MOODS = listOf("Calme", "Fête", "Rêve", "Concert")
val STUDIO_PARTICLES = listOf("Quelques", "Beaucoup", "Cœurs", "Étoiles", "Aucune")
val LOOK_PRESETS = listOf("Bonbon star", "Néon douce", "Cristal rêveuse", "Soleil rétro", "Lavande douce",
    "Menthe pop", "Nuit dorée", "Arc-en-ciel", "Personnel")
val PHOTO_FILTERS = listOf("Bonbon", "Néon", "Cristal", "Star")
val PHOTO_ACCESSORIES = listOf("Couronne", "Nœud", "Étoiles", "Micro")
val PHOTO_BGS = listOf("Scène rose", "Néon violet", "Ciel bonbon", "Nuit dorée")

data class CardDef(val member: String, val role: String, val rarity: String, val hair: Int, val style: Int, val outfit: Int, val skin: Int)
val CARDS = listOf(
    CardDef("Lumi", "Leader", "Commune", 2, 0, 0, 0),
    CardDef("Nova", "Danseuse", "Commune", 4, 1, 1, 1),
    CardDef("Miel", "Chanteuse", "Commune", 7, 0, 4, 0),
    CardDef("Suki", "Rap douce", "Rare", 3, 3, 3, 2),
    CardDef("Hana", "Visuelle", "Rare", 0, 0, 5, 0),
    CardDef("Rin", "Danseuse", "Rare", 5, 2, 2, 1),
    CardDef("Vivi", "Chanteuse", "Épique", 6, 1, 6, 3),
    CardDef("Aya", "Leader", "Épique", 1, 3, 3, 2),
    CardDef("Momo", "Mascotte", "Épique", 2, 1, 0, 0),
    CardDef("Lila", "Visuelle", "Légendaire", 3, 0, 7, 1),
    CardDef("Sora", "Chanteuse", "Légendaire", 4, 0, 5, 4),
    CardDef("Étoile", "Carte secrète", "Légendaire", 7, 3, 7, 0)
)

// ---------- Moteur musical : chansons originales synthétisées en flux ----------

class MusicEngine {
    @Volatile var playing = false
    @Volatile var volume = 0.9f
    @Volatile var backing = false // karaoké : instrumental sans la voix synthétique
    private var thread: Thread? = null
    private var track: AudioTrack? = null

    fun start(song: Song, startAtMs: Long, loop: Boolean, startOffsetSec: Double = 0.0, backingMode: Boolean = false) {
        stop()
        backing = backingMode
        playing = true
        thread = Thread {
            try {
                val sr = 44100
                val minBuf = AudioTrack.getMinBufferSize(sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
                val at = AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                    .setAudioFormat(AudioFormat.Builder().setSampleRate(sr)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                    .setBufferSizeInBytes(max(minBuf, sr / 2))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                track = at
                at.play()
                val wait = startAtMs - SystemClock.elapsedRealtime()
                if (wait > 0) Thread.sleep(wait)
                val durationSec = song.bars * 4.0 * 60.0 / song.bpm
                var sample = (startOffsetSec * sr).toLong()
                val buf = ShortArray(2048)
                while (playing) {
                    for (i in buf.indices) {
                        var t = sample.toDouble() / sr
                        if (loop) t %= durationSec else if (t > durationSec + 0.5) { playing = false; break }
                        val v = sampleAt(t, song) * volume
                        buf[i] = (v.coerceIn(-1.0, 1.0) * 30000).toInt().toShort()
                        sample++
                    }
                    if (!playing) break
                    at.write(buf, 0, buf.size)
                }
                try { at.stop() } catch (e: Exception) { }
                at.release()
            } catch (e: Exception) { }
        }
        thread?.isDaemon = true
        thread?.start()
    }

    fun stop() {
        playing = false
        try { track?.pause(); track?.flush() } catch (e: Exception) { }
        thread = null
        track = null
    }

    private fun freq(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    // Petits oscillateurs sans allocation : sampleAt est appelé 44 100 fois par seconde.
    private fun saw(cycles: Double): Double = 2.0 * (cycles - floor(cycles + 0.5))
    private fun pulse(cycles: Double, width: Double): Double =
        if (cycles - floor(cycles) < width) 1.0 else -1.0
    private fun noise(t: Double, seed: Double): Double =
        sin(t * seed) * sin(t * (seed * 0.731 + 977.0)) * sin(t * (seed * 1.317 + 431.0))

    // Voix synthétique originale : fondamentale chantée, harmoniques douces et vibrato.
    private fun voice(t: Double, midi: Int, env: Double, brightness: Double): Double {
        val f = freq(midi)
        val vibrato = 0.018 * sin(2 * PI * 5.4 * t)
        val ph = 2 * PI * f * t + vibrato
        return (sin(ph) * 0.62 + pulse(f * t, 0.36) * 0.20 * brightness +
            sin(ph * 2) * 0.18 * brightness + sin(ph * 3) * 0.07 * brightness) * env
    }

    private fun sampleAt(t: Double, song: Song): Double {
        val beat = t * song.bpm / 60.0
        val beatIndex = floor(beat).toInt()
        val beatT = beat - beatIndex
        val step = floor(beat * 2).toInt()              // croches
        val stepT = beat * 2 - step                     // 0..1 dans la croche
        val sixteenth = floor(beat * 4).toInt()
        val sixteenthT = beat * 4 - sixteenth           // 0..1 dans la double-croche
        val barIndex = floor(beat / 4).toInt()
        val bar = barIndex % song.chords.size
        val root = song.chords[bar]
        val third = if (bar < song.chordKinds.size && song.chordKinds[bar] == 1) 4 else 3
        val barInLoop = barIndex % 8

        // Forme pop : couplet, montée, refrain. La mélodie fait 8 mesures.
        val chorus = barInLoop >= 4
        val build = barInLoop == 2 || barInLoop == 3
        val intensity = when {
            chorus -> 1.0
            build -> 0.90
            else -> 0.76
        }
        // Pompage EDM léger après chaque grosse caisse.
        val duck = 1.0 - 0.28 * (1.0 - beatT) * (1.0 - beatT)
        var v = 0.0

        // Mélodie principale chantée. Au refrain, une quinte et une octave
        // donnent l'effet « toutes les voix ensemble », sans paroles reprises.
        val note = song.melody[step % song.melody.size]
        if (note > 0 && !backing) {
            val env = min(1.0, stepT * 10.0) * (1.0 - stepT * 0.38)
            v += voice(t, note, env, if (chorus) 1.0 else 0.85) * 0.36
            if (chorus) {
                v += voice(t, note + 7, env, 0.75) * 0.15
                v += voice(t, note + 12, env, 0.55) * 0.08
            } else if (build) {
                v += voice(t, note + 7, env, 0.5) * 0.07
            }
        }

        // Réponses chantées très courtes dans les respirations du refrain :
        // une voyelle synthétique, aucun mot ni hook existant.
        if (!backing && chorus && note == 0 && step % 2 == 0) {
            val env = min(1.0, stepT * 12.0) * (1.0 - stepT)
            v += voice(t, root + 24, env, 0.85) * 0.10
            v += voice(t, root + 31, env, 0.6) * 0.05
        }

        // Cris de groupe synthétiques « hey ! » sur les temps 2 et 4 du refrain :
        // aucun mot repris, juste une voyelle courte en chœur, très identifiable.
        if (!backing && chorus && beatIndex % 2 == 1 && beatT < 0.22) {
            val env = min(1.0, beatT * 30.0) * (1.0 - beatT / 0.22)
            v += voice(t, root + 24, env, 1.0) * 0.16
            v += voice(t, root + 31, env, 0.8) * 0.11
            v += noise(t, 14521.0) * 0.07 * env
        }

        // Basse EDM syncopée : sub sinusoïdal + dent de scie feutrée.
        val bassStep = sixteenth % 16
        val bassGate = bassStep == 0 || bassStep == 3 || bassStep == 6 ||
            bassStep == 8 || bassStep == 11 || bassStep == 14
        if (bassGate) {
            val bassRoot = if (root > 46) root - 12 else root
            val bassNote = when (bassStep) {
                6, 14 -> bassRoot + 12
                11 -> bassRoot + 7
                else -> bassRoot
            }
            val env = min(1.0, sixteenthT * 18.0) * (1.0 - sixteenthT * 0.72) * intensity
            val cycles = freq(bassNote) * t
            v += sin(2 * PI * cycles) * 0.24 * env
            v += saw(cycles) * 0.040 * env
            v += saw(cycles * 2.0) * 0.018 * env
            v += sin(2 * PI * cycles * 2.0) * 0.11 * env
            v += saw(cycles * 2.0) * 0.035 * env
        }

        // Accords pop-rock en stabs, surtout au refrain : fondamentale,
        // tierce et quinte en dents de scie adoucies.
        val stab = beatT < 0.34 && (beatIndex % 2 == 0 || chorus)
        if (stab) {
            val env = min(1.0, beatT * 24.0) * (1.0 - beatT / 0.34) * intensity * duck
            v += saw(freq(root + 12) * t) * 0.090 * env
            v += saw(freq(root + 12 + third) * t) * 0.072 * env
            v += saw(freq(root + 19) * t) * 0.084 * env
            v += pulse(freq(root + 24) * t, 0.32) * 0.036 * env
        }

        // Arpège scintillant en doubles-croches pendant la montée et le refrain.
        if (build || chorus) {
            val arpNote = when (sixteenth % 4) {
                0 -> root + 24
                1 -> root + 24 + third
                2 -> root + 31
                else -> root + 36
            }
            val env = min(1.0, sixteenthT * 16.0) * (1.0 - sixteenthT) * (if (chorus) 0.072 else 0.052) * duck
            v += sin(2 * PI * freq(arpNote) * t) * env
            v += sin(2 * PI * freq(arpNote + 12) * t) * env * 0.35
        }

        // Batterie dansante : quatre temps au refrain, plus aérée au couplet.
        val kick = chorus || build || beatIndex % 2 == 0
        if (kick && beatT < 0.20) {
            val p = beatT / 0.20
            val kickCycles = (132.0 * beatT - 180.0 * beatT * beatT) * 60.0 / song.bpm
            v += sin(2 * PI * kickCycles) * 0.44 * (1.0 - p)
        }
        if (beatIndex % 2 == 1 && beatT < 0.16) {
            val p = beatT / 0.16
            v += noise(t, 17123.0) * 0.24 * (1.0 - p)
            v += sin(2 * PI * 196.0 * t) * 0.055 * (1.0 - p)
        }
        // Charleston en doubles-croches, accent sur les contretemps.
        if (sixteenthT < 0.10) {
            val accent = if (sixteenth % 2 == 1) 1.0 else 0.48
            v += noise(t, 28931.0) * 0.085 * accent * intensity * (1.0 - sixteenthT / 0.10)
        }
        // Petit roulement avant le refrain.
        if (barInLoop == 3 && beat % 4.0 >= 3.0 && sixteenthT < 0.12) {
            v += noise(t, 21947.0) * 0.10 * (1.0 - sixteenthT / 0.12)
        }

        // Montée de bruit et impact d'entrée du refrain, très dosés pour une jeune joueuse.
        if (barInLoop == 3) {
            val p = (beat % 4.0) / 4.0
            v += noise(t, 12437.0 + p * 9000.0) * 0.035 * p * p
        }
        if (barInLoop == 4 && beat % 4.0 < 0.45) {
            val p = (beat % 4.0) / 0.45
            v += sin(2 * PI * 58.0 * t) * 0.20 * (1.0 - p)
            v += noise(t, 9871.0) * 0.045 * (1.0 - p)
        }

        // Saturation douce : plus de présence sur haut-parleur, sans écrêtage dur.
        return tanh(v * 1.38) * 0.97
    }

}

object Sfx {
    @Volatile var soundEnabled = true
    private val active = java.util.concurrent.atomic.AtomicInteger(0)
    fun blip(freqHz: Double, durMs: Int, vol: Float = 0.5f) {
        if (!soundEnabled) return
        if (active.incrementAndGet() > 4) { active.decrementAndGet(); return }
        Thread {
            try {
                val sr = 44100
                val n = sr * durMs / 1000
                val buf = ShortArray(n)
                for (i in 0 until n) {
                    val t = i.toDouble() / sr
                    val env = 1.0 - i.toDouble() / n
                    val f = freqHz * (1.0 + t * 0.6)
                    buf[i] = (sin(2 * PI * f * t) * env * vol * 26000).toInt().toShort()
                }
                val at = AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    .setAudioFormat(AudioFormat.Builder().setSampleRate(sr)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                    .setBufferSizeInBytes(max(n * 2, 4096))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                at.write(buf, 0, n)
                at.play()
                Thread.sleep(durMs.toLong() + 60)
                at.release()
            } catch (e: Exception) { } finally { active.decrementAndGet() }
        }.start()
    }
    fun sparkle() { blip(1320.0, 120, 0.4f); blip(1760.0, 160, 0.35f) }
    fun good() = blip(880.0, 110, 0.45f)
    fun perfect() = blip(1568.0, 140, 0.5f)
    fun miss() = blip(220.0, 160, 0.35f)
    fun coin() { blip(1046.0, 90, 0.4f); blip(1568.0, 140, 0.4f) }
}

class MainActivity : Activity() {
    private lateinit var game: GameView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        volumeControlStream = AudioManager.STREAM_MUSIC
        game = GameView(this)
        setContentView(game)
    }
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 77) {
            game.onMicPermission(grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED)
        }
        if (requestCode == 83) {
            game.onPhotoSavePermission(grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED)
        }
    }
    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        when (requestCode) {
            81 -> data?.data?.let { game.onPhotoUri(it) }
            82 -> (data?.extras?.get("data") as? Bitmap)?.let { game.onPhotoBitmap(it) }
        }
    }
    override fun onResume() { super.onResume(); game.onResume() }
    override fun onPause() { super.onPause(); game.onPause() }
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { if (!game.onBack()) super.onBackPressed() }
}

// ---------- Jeu ----------

enum class Screen { TITLE, CREATE, HUB, STAGE_SELECT, RHYTHM, RESULT, WARDROBE, CARDS, QUESTS, JUKEBOX, HELP, MINIGAMES, MINI_PLAY, KARAOKE, PHOTO, IDOL3D }

data class Btn(val id: String, val r: RectF)
data class RNote(val time: Double, val lane: Int, var judged: Boolean = false, var hit: Boolean = false)
data class Particle(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val color: Int, val heart: Boolean)

class GameView(ctx: Context) : View(ctx) {
    private val prefs = ctx.getSharedPreferences("kpopidol", Context.MODE_PRIVATE)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val handler = Handler(Looper.getMainLooper())
    private val music = MusicEngine()
    private var screen = Screen.TITLE
    private var buttons = mutableListOf<Btn>()
    private val particles = mutableListOf<Particle>()
    private val sparkles = List(70) { Triple(Random.nextFloat(), Random.nextFloat(), Random.nextFloat()) }
    private var lastFrame = SystemClock.elapsedRealtime()

    // Idol
    private var created = false
    private var nameIdx = 0; private var groupIdx = 0; private var conceptIdx = 0
    private var hairColor = 2; private var hairStyle = 0; private var skin = 0; private var outfitIdx = 0
    private var eyeStyle = 0; private var eyeColor = 0; private var blushStyle = 0
    private var mouthStyle = 0; private var faceMark = 0
    // Look détaillé v3.0
    private var faceShape = 0; private var skinFinish = 0; private var browStyle = 0
    private var lashStyle = 2; private var linerStyle = 1; private var shadowStyle = 1
    private var lipColor = 0; private var noseStyle = 0
    private var hairLength = 1; private var hairTexture = 0; private var fringeStyle = 0
    private var hairAccessory = 1; private var hairShine = 2
    private var expression = 0; private var poseStyle = 0; private var auraStyle = 0
    private var topStyle = 0; private var bottomStyle = 0; private var shoeStyle = 0
    private var jewelryStyle = 1; private var micStyle = 0; private var bagStyle = 0
    private var studioBg = 0; private var studioLight = 0; private var studioCamera = 0
    private var studioFrame = 0; private var studioMood = 0; private var studioParticles = 0
    private var presetIdx = 8
    private var createTab = 0
    private var createReturn = Screen.TITLE
    private var insetTop = 0f; private var insetBottom = 0f
    // Carrière
    private var day = 1; private var energy = 5; private var coins = 200; private var fans = 0
    private var xp = 0; private var mood = 80
    private var vocal = 10; private var dance = 10; private var charisma = 10; private var style = 10
    private var ownedOutfits = mutableSetOf(0, 1)
    private var cardCounts = IntArray(CARDS.size)
    private var bestScores = IntArray(Songs.list.size)
    private var plays = 0; private var pulls = 0; private var activities = 0
    private var claimedQuests = mutableSetOf<Int>()
    private var soundOn = true
    private var popup: String? = null
    private var popupCard = -1
    private var pendingEvent = -1
    private var jukeboxSong = -1
    private var pressedId: String? = null
    private var pressedAt = 0L
    private var resetOnStart = false
    // Mini-jeux
    private var miniPlays = 0; private var miniWins = 0; private var idolPoints = 0
    private var miniStreak = 0; private var miniBestStreak = 0; private var groupBond = 0
    private var miniChallenges = 0; private var challengeDoneDay = 0
    private var miniReaction = ""; private var miniReactionAt = 0L; private var miniCheered = false
    private var bestMini = IntArray(10)
    private var miniIdx = 0; private var miniScore = 0; private var miniRound = 0
    private var miniDone = false; private var miniMessage = ""
    private var miniStart = 0L; private var miniTarget = 0; private var miniTargetAt = 0L
    private var memCards = listOf<Int>(); private var memMatched = mutableSetOf<Int>()
    private var memFirst = -1; private var memSecond = -1; private var memLockUntil = 0L; private var memMoves = 0
    private var simonSeq = mutableListOf<Int>(); private var simonInput = 0; private var simonShowStart = 0L
    private var quizOrder = listOf<Int>(); private var quizPos = 0
    private var bubbleRecipe = listOf<Int>(); private var bubbleInput = 0; private var bubbleShowUntil = 0L
    private var starAttempts = 0; private var starHint = ""
    private var rhythmTry = 0; private var rhythmZone = 0.5f; private var rhythmStart = 0L
    // Maths des stars : calcul éducatif, progression sauvegardée.
    private var mathRightTotal = 0; private var mathAnsweredTotal = 0
    private var mathMode = -1; private var mathOp = 0; private var mathA = 0; private var mathB = 0
    private var mathAnswer = 0; private var mathChoices = listOf<Int>()
    private var mathPos = 0; private var mathRight = 0; private var mathStreak = 0; private var mathBestStreak = 0
    private var mathFeedbackUntil = 0L; private var mathFeedback = ""; private var mathPicked = -1
    private var mathQuestion = ""; private var mathChoiceLabels = listOf<String>(); private var mathExplain = ""
    private var cultureOrder = listOf<Int>()
    // Tournée mondiale : capitales vues sur la carte, puis cachées, à retrouver.
    private var tourRightTotal = 0; private var tourAnsweredTotal = 0
    private var tourOrder = listOf<Int>(); private var tourPins = listOf<Int>()
    private var tourPhase = 0; private var tourPhaseUntil = 0L; private var tourPicked = -1
    private var tourRight = 0; private var tourStreak = 0; private var tourBestStreak = 0

    // Rythme
    private var songIdx = 0
    private var notes = mutableListOf<RNote>()
    private var songStartMs = 0L
    private var score = 0; private var combo = 0; private var maxCombo = 0
    private var perfects = 0; private var goods = 0; private var misses = 0
    private var fever = 0f; private var feverOn = false
    private var judgeText = ""; private var judgeAt = 0L; private var judgeColor = Color.WHITE
    private var poseLane = -1; private var poseAt = 0L
    private var resultDone = false
    private var resultCoins = 0; private var resultFans = 0; private var resultGrade = "C"
    private var laneFlash = LongArray(4)

    // Studio karaoké : chanter sur l'instrumental, filtre K-pop local.
    // Paroles faciles et 100 % originales, écrites pour le jeu.
    private val karaLyrics = listOf(
        listOf(
            "Je brille, je brille dans la nuit ♪",
            "Mon cœur danse, il me dit oui ♪",
            "La la la, on chante ensemble ♪",
            "Nos étoiles brillent, ça nous ressemble ♪"
        ),
        listOf(
            "Néon rose, pas de danse, on y va ♪",
            "Ton sourire fait battre mon cœur, la la ♪",
            "On tourne, on saute, on ne s'arrête pas ♪",
            "Poussière d'étoiles, regarde-moi ♪"
        ),
        listOf(
            "Cœur de cristal, je suis ta lumière ♪",
            "Je chante fort, plus rien ne me fait peur ♪",
            "La la la, la nuit devient claire ♪",
            "Main dans la main, on brille en chœur ♪"
        ),
        listOf(
            "Brille plus fort, c'est notre moment ♪",
            "Toutes ensemble, on chante en dansant ♪",
            "La la la, le public nous appelle ♪",
            "On est des étoiles, on est éternelles ♪"
        )
    )
    private var karaSong = 0
    private var karaMode = 2 // 0 naturel, 1 K-pop Doux, 2 K-pop Star (défaut : juste et beau)
    private var karaState = 0 // 0 prêt, 1 décompte, 2 enregistrement, 3 traitement, 4 prêt, 5 lecture, 6 verdict de Muse
    private var karaToken = 0
    private var karaCountEnd = 0L
    private var karaStartAt = 0L
    private var karaDurationMs = 0L
    @Volatile private var karaLevel = 0f
    @Volatile private var karaStopFlag = false
    private var karaRaw: FloatArray? = null
    private var karaProcessed: FloatArray? = null
    private var karaStars = 0
    private var karaJudge: VoiceJudge? = null
    private var karaRewarded = false
    private val voicePlayer = VoicePlayer()
    // Studio photo idol : transformation locale, aucune photo envoyée ni sauvegardée automatiquement.
    private var photoBitmap: Bitmap? = null
    private var photoFilter = 0; private var photoAccessory = 0; private var photoBg = 0
    private var photoMessage = ""
    // Idol 3D logicielle (v3.2) : maillage polygonal, rotation au doigt.
    private val idol3d = Idol3DRenderer()
    private var preview3d = true
    private var idol3dYaw = 0.35f; private var idol3dPitch = 0.06f
    private var idol3dAuto = true; private var idol3dDance = true; private var idol3dGroup = false
    private var idol3dPoseIdx = 0; private var idol3dZoom = 1f
    private var idol3dReturn = Screen.HUB
    private var drag3d = false; private var dragStartX = 0f; private var dragStartY = 0f
    private var dragStartYaw = 0f; private var dragStartPitch = 0f

    private val events = listOf(
        Triple("Ta copine du groupe a le trac avant le cours de danse.", "L'encourager ♥", "Danser avec elle"),
        Triple("Un fan t'a dessiné un superbe portrait !", "Le remercier", "L'accrocher au mur"),
        Triple("La prof de chant propose un solo à la fête de l'école.", "J'y vais !", "Répéter encore"),
        Triple("Il pleut, le cours de danse est annulé.", "Chanter à la maison", "Créer une choré"),
        Triple("Une émission de musique invite les stagiaires.", "Sourire aux caméras", "Observer les pros")
    )

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        if (Build.VERSION.SDK_INT >= 30) {
            val bars = insets.getInsets(WindowInsets.Type.systemBars())
            insetTop = bars.top.toFloat(); insetBottom = bars.bottom.toFloat()
        } else {
            @Suppress("DEPRECATION")
            insetTop = insets.systemWindowInsetTop.toFloat()
            @Suppress("DEPRECATION")
            insetBottom = insets.systemWindowInsetBottom.toFloat()
        }
        return super.onApplyWindowInsets(insets)
    }

    init {
        load()
        Sfx.soundEnabled = soundOn
        handler.post(object : Runnable {
            override fun run() { invalidate(); handler.postDelayed(this, 16) }
        })
    }

    fun onResume() { if (soundOn && screen != Screen.RHYTHM && screen != Screen.KARAOKE) startMenuMusic() }
    fun onPause() { cancelKaraoke(); music.stop(); save() }
    fun onBack(): Boolean {
        if (popup != null) { popup = null; popupCard = -1; return true }
        if (pendingEvent >= 0) return true // choisir une option pour fermer l'événement
        return when (screen) {
            Screen.HUB, Screen.TITLE -> false
            Screen.CREATE -> { screen = createReturn; true }
            Screen.RHYTHM -> { music.stop(); screen = Screen.STAGE_SELECT; startMenuMusic(); true }
            Screen.MINI_PLAY -> { screen = Screen.MINIGAMES; true }
            Screen.KARAOKE -> { closeKaraoke(); true }
            Screen.PHOTO -> { screen = Screen.HUB; true }
            Screen.IDOL3D -> { screen = idol3dReturn; true }
            else -> { screen = if (created) Screen.HUB else Screen.TITLE; true }
        }
    }

    private fun startMenuMusic() {
        if (!soundOn) return
        music.volume = 0.92f
        val s = Songs.list[0]
        // Démarrage direct au refrain (mesure 5) : le nouveau son s'entend tout de suite.
        music.start(s, SystemClock.elapsedRealtime(), true, 16.0 * 60.0 / s.bpm)
    }

    // ----- Sauvegarde tolérante -----
    private fun load() {
        try {
            created = prefs.getBoolean("created", false)
            nameIdx = prefs.getInt("nameIdx", 0).coerceIn(0, STAGE_NAMES.size - 1)
            groupIdx = prefs.getInt("groupIdx", 0).coerceIn(0, GROUP_NAMES.size - 1)
            conceptIdx = prefs.getInt("conceptIdx", 0).coerceIn(0, CONCEPTS.size - 1)
            hairColor = prefs.getInt("hairColor", 2).coerceIn(0, HAIR_COLORS.size - 1)
            hairStyle = prefs.getInt("hairStyle", 0).coerceIn(0, HAIR_STYLES.size - 1)
            skin = prefs.getInt("skin", 0).coerceIn(0, SKINS.size - 1)
            outfitIdx = prefs.getInt("outfit", 0).coerceIn(0, OUTFITS.size - 1)
            eyeStyle = prefs.getInt("eyeStyle", 0).coerceIn(0, EYE_STYLES.size - 1)
            eyeColor = prefs.getInt("eyeColor", 0).coerceIn(0, EYE_COLORS.size - 1)
            blushStyle = prefs.getInt("blush", 0).coerceIn(0, BLUSH_STYLES.size - 1)
            mouthStyle = prefs.getInt("mouth", 0).coerceIn(0, MOUTH_STYLES.size - 1)
            faceMark = prefs.getInt("faceMark", 0).coerceIn(0, FACE_MARKS.size - 1)
            faceShape = prefs.getInt("faceShape", 0).coerceIn(0, FACE_SHAPES.size - 1)
            skinFinish = prefs.getInt("skinFinish", 0).coerceIn(0, SKIN_FINISH.size - 1)
            browStyle = prefs.getInt("browStyle", 0).coerceIn(0, BROW_STYLES.size - 1)
            lashStyle = prefs.getInt("lashStyle", 2).coerceIn(0, LASH_STYLES.size - 1)
            linerStyle = prefs.getInt("linerStyle", 1).coerceIn(0, LINER_STYLES.size - 1)
            shadowStyle = prefs.getInt("shadowStyle", 1).coerceIn(0, SHADOW_NAMES.size - 1)
            lipColor = prefs.getInt("lipColor", 0).coerceIn(0, LIP_NAMES.size - 1)
            noseStyle = prefs.getInt("noseStyle", 0).coerceIn(0, NOSE_STYLES.size - 1)
            hairLength = prefs.getInt("hairLength", 1).coerceIn(0, HAIR_LENGTHS.size - 1)
            hairTexture = prefs.getInt("hairTexture", 0).coerceIn(0, HAIR_TEXTURES.size - 1)
            fringeStyle = prefs.getInt("fringeStyle", 0).coerceIn(0, FRINGES.size - 1)
            hairAccessory = prefs.getInt("hairAccessory", 1).coerceIn(0, HAIR_ACCESSORIES.size - 1)
            hairShine = prefs.getInt("hairShine", 2).coerceIn(0, HAIR_SHINES.size - 1)
            expression = prefs.getInt("expression", 0).coerceIn(0, EXPRESSIONS.size - 1)
            poseStyle = prefs.getInt("poseStyle", 0).coerceIn(0, POSE_STYLES.size - 1)
            auraStyle = prefs.getInt("auraStyle", 0).coerceIn(0, AURA_STYLES.size - 1)
            topStyle = prefs.getInt("topStyle", 0).coerceIn(0, TOP_STYLES.size - 1)
            bottomStyle = prefs.getInt("bottomStyle", 0).coerceIn(0, BOTTOM_STYLES.size - 1)
            shoeStyle = prefs.getInt("shoeStyle", 0).coerceIn(0, SHOE_STYLES.size - 1)
            jewelryStyle = prefs.getInt("jewelryStyle", 1).coerceIn(0, JEWELRY_STYLES.size - 1)
            micStyle = prefs.getInt("micStyle", 0).coerceIn(0, MIC_NAMES.size - 1)
            bagStyle = prefs.getInt("bagStyle", 0).coerceIn(0, BAG_STYLES.size - 1)
            studioBg = prefs.getInt("studioBg", 0).coerceIn(0, STUDIO_BGS.size - 1)
            studioLight = prefs.getInt("studioLight", 0).coerceIn(0, STUDIO_LIGHTS.size - 1)
            studioCamera = prefs.getInt("studioCamera", 0).coerceIn(0, STUDIO_CAMERAS.size - 1)
            studioFrame = prefs.getInt("studioFrame", 0).coerceIn(0, STUDIO_FRAMES.size - 1)
            studioMood = prefs.getInt("studioMood", 0).coerceIn(0, STUDIO_MOODS.size - 1)
            studioParticles = prefs.getInt("studioParticles", 0).coerceIn(0, STUDIO_PARTICLES.size - 1)
            presetIdx = prefs.getInt("presetIdx", 8).coerceIn(0, LOOK_PRESETS.size - 1)
            day = prefs.getInt("day", 1); energy = prefs.getInt("energy", 5).coerceIn(0, 5)
            coins = prefs.getInt("coins", 200); fans = prefs.getInt("fans", 0)
            xp = prefs.getInt("xp", 0); mood = prefs.getInt("mood", 80).coerceIn(0, 100)
            vocal = prefs.getInt("vocal", 10); dance = prefs.getInt("dance", 10)
            charisma = prefs.getInt("charisma", 10); style = prefs.getInt("style", 10)
            plays = prefs.getInt("plays", 0); pulls = prefs.getInt("pulls", 0); activities = prefs.getInt("activities", 0)
            miniPlays = prefs.getInt("miniPlays", 0); miniWins = prefs.getInt("miniWins", 0); idolPoints = prefs.getInt("idolPoints", 0)
            miniStreak = prefs.getInt("miniStreak", 0); miniBestStreak = prefs.getInt("miniBestStreak", 0)
            groupBond = prefs.getInt("groupBond", 0); miniChallenges = prefs.getInt("miniChallenges", 0)
            challengeDoneDay = prefs.getInt("challengeDoneDay", 0)
            mathRightTotal = prefs.getInt("mathRight", 0); mathAnsweredTotal = prefs.getInt("mathAnswered", 0)
            tourRightTotal = prefs.getInt("tourRight", 0); tourAnsweredTotal = prefs.getInt("tourAnswered", 0)
            prefs.getString("bestMini", "")?.split(",")?.forEachIndexed { i, v -> if (i < bestMini.size) bestMini[i] = v.toIntOrNull() ?: 0 }
            soundOn = prefs.getBoolean("sound", true)
            preview3d = prefs.getBoolean("preview3d", true)
            idol3dAuto = prefs.getBoolean("idol3dAuto", true)
            idol3dDance = prefs.getBoolean("idol3dDance", true)
            idol3dGroup = prefs.getBoolean("idol3dGroup", false)
            prefs.getString("owned", "0,1")?.split(",")?.forEach { it.toIntOrNull()?.let { v -> ownedOutfits.add(v) } }
            prefs.getString("cards", "")?.split(",")?.forEachIndexed { i, s -> if (i < cardCounts.size) cardCounts[i] = s.toIntOrNull() ?: 0 }
            prefs.getString("best", "")?.split(",")?.forEachIndexed { i, s -> if (i < bestScores.size) bestScores[i] = s.toIntOrNull() ?: 0 }
            prefs.getString("quests", "")?.split(",")?.forEach { it.toIntOrNull()?.let { v -> claimedQuests.add(v) } }
        } catch (e: Exception) { }
    }

    private fun save() {
        try {
            prefs.edit()
                .putBoolean("created", created).putInt("nameIdx", nameIdx).putInt("groupIdx", groupIdx)
                .putInt("conceptIdx", conceptIdx).putInt("hairColor", hairColor).putInt("hairStyle", hairStyle)
                .putInt("eyeStyle", eyeStyle).putInt("eyeColor", eyeColor).putInt("blush", blushStyle)
                .putInt("mouth", mouthStyle).putInt("faceMark", faceMark)
                .putInt("faceShape", faceShape).putInt("skinFinish", skinFinish).putInt("browStyle", browStyle)
                .putInt("lashStyle", lashStyle).putInt("linerStyle", linerStyle).putInt("shadowStyle", shadowStyle)
                .putInt("lipColor", lipColor).putInt("noseStyle", noseStyle)
                .putInt("hairLength", hairLength).putInt("hairTexture", hairTexture).putInt("fringeStyle", fringeStyle)
                .putInt("hairAccessory", hairAccessory).putInt("hairShine", hairShine)
                .putInt("expression", expression).putInt("poseStyle", poseStyle).putInt("auraStyle", auraStyle)
                .putInt("topStyle", topStyle).putInt("bottomStyle", bottomStyle).putInt("shoeStyle", shoeStyle)
                .putInt("jewelryStyle", jewelryStyle).putInt("micStyle", micStyle).putInt("bagStyle", bagStyle)
                .putInt("studioBg", studioBg).putInt("studioLight", studioLight).putInt("studioCamera", studioCamera)
                .putInt("studioFrame", studioFrame).putInt("studioMood", studioMood).putInt("studioParticles", studioParticles)
                .putInt("presetIdx", presetIdx)
                .putBoolean("preview3d", preview3d).putBoolean("idol3dAuto", idol3dAuto)
                .putBoolean("idol3dDance", idol3dDance).putBoolean("idol3dGroup", idol3dGroup)
                .putInt("skin", skin).putInt("outfit", outfitIdx).putInt("day", day).putInt("energy", energy)
                .putInt("coins", coins).putInt("fans", fans).putInt("xp", xp).putInt("mood", mood)
                .putInt("vocal", vocal).putInt("dance", dance).putInt("charisma", charisma).putInt("style", style)
                .putInt("plays", plays).putInt("pulls", pulls).putInt("activities", activities)
                .putInt("miniPlays", miniPlays).putInt("miniWins", miniWins).putInt("idolPoints", idolPoints)
                .putInt("miniStreak", miniStreak).putInt("miniBestStreak", miniBestStreak)
                .putInt("groupBond", groupBond).putInt("miniChallenges", miniChallenges)
                .putInt("challengeDoneDay", challengeDoneDay)
                .putInt("mathRight", mathRightTotal).putInt("mathAnswered", mathAnsweredTotal)
                .putInt("tourRight", tourRightTotal).putInt("tourAnswered", tourAnsweredTotal)
                .putString("bestMini", bestMini.joinToString(","))
                .putBoolean("sound", soundOn)
                .putString("owned", ownedOutfits.joinToString(","))
                .putString("cards", cardCounts.joinToString(","))
                .putString("best", bestScores.joinToString(","))
                .putString("quests", claimedQuests.joinToString(","))
                .apply()
        } catch (e: Exception) { }
    }

    private fun level() = 1 + xp / 120
    private fun rank(): String = when {
        fans >= 100000 -> "Légende mondiale 👑"
        fans >= 50000 -> "Superstar 🌟"
        fans >= 15000 -> "Star des émissions 📺"
        fans >= 3500 -> "Idol confirmée ✨"
        fans >= 600 -> "Débuts réussis 🎤"
        fans >= 100 -> "Stagiaire prometteuse 🌱"
        else -> "Stagiaire 🌱"
    }

    // ----- Helpers de dessin -----
    private fun u() = width / 400f
    private fun rr(c: Canvas, x: Float, y: Float, w: Float, h: Float, rad: Float, color: Int) {
        paint.style = Paint.Style.FILL; paint.color = color
        c.drawRoundRect(RectF(x, y, x + w, y + h), rad, rad, paint)
    }
    private fun text(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT) {
        paint.style = Paint.Style.FILL; paint.color = color; paint.textSize = size
        paint.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        paint.textAlign = align
        c.drawText(s, x, y, paint)
    }
    private fun textFit(c: Canvas, s: String, cx: Float, y: Float, maxW: Float, size: Float, color: Int, bold: Boolean = true) {
        var sz = size
        paint.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        paint.textSize = sz
        while (paint.measureText(s) > maxW && sz > 8f) { sz -= 1f; paint.textSize = sz }
        text(c, s, cx, y, sz, color, bold, Paint.Align.CENTER)
    }
    private fun wrapLines(s: String, maxW: Float, size: Float): List<String> {
        paint.textSize = size; paint.typeface = Typeface.DEFAULT
        val lines = mutableListOf<String>(); var line = ""
        for (word in s.split(" ")) {
            val test = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(test) > maxW && line.isNotEmpty()) { lines.add(line); line = word }
            else line = test
        }
        if (line.isNotEmpty()) lines.add(line)
        return if (lines.isEmpty()) listOf("") else lines
    }
    private fun drawLines(c: Canvas, lines: List<String>, cx: Float, y0: Float, size: Float, color: Int): Float {
        var y = y0
        for (line in lines) { text(c, line, cx, y, size, color, false, Paint.Align.CENTER); y += size * 1.35f }
        return y
    }
    private fun wrap(c: Canvas, s: String, cx: Float, y0: Float, maxW: Float, size: Float, color: Int): Float {
        return drawLines(c, wrapLines(s, maxW, size), cx, y0, size, color)
    }
    private fun btn(c: Canvas, id: String, x: Float, y: Float, w: Float, h: Float, label: String, fill: Int, txt: Int = Color.WHITE, sub: String? = null) {
        val r = RectF(x, y, x + w, y + h)
        buttons.add(Btn(id, r))
        paint.style = Paint.Style.FILL; paint.color = Color.argb(70, 60, 20, 90)
        c.drawRoundRect(RectF(x, y + 4 * u(), x + w, y + h + 4 * u()), h / 2, h / 2, paint)
        paint.color = fill
        c.drawRoundRect(r, h / 2, h / 2, paint)
        if (id == pressedId && SystemClock.elapsedRealtime() - pressedAt < 220) {
            paint.color = Color.argb(110, 255, 255, 255)
            c.drawRoundRect(r, h / 2, h / 2, paint)
        }
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 2f * u(); paint.color = Color.argb(160, 255, 255, 255)
        c.drawRoundRect(r, h / 2, h / 2, paint)
        paint.style = Paint.Style.FILL
        if (sub == null) {
            textFit(c, label, x + w / 2, y + h / 2 + 7 * u(), w - 16 * u(), 19 * u(), txt)
        } else {
            textFit(c, label, x + w / 2, y + h / 2 - 2 * u(), w - 16 * u(), 18 * u(), txt)
            textFit(c, sub, x + w / 2, y + h / 2 + 18 * u(), w - 16 * u(), 13 * u(), txt, false)
        }
    }
    private fun heart(c: Canvas, cx: Float, cy: Float, s: Float, color: Int) {
        val p = Path()
        p.moveTo(cx, cy + s * 0.9f)
        p.cubicTo(cx - s * 1.4f, cy - s * 0.1f, cx - s * 0.7f, cy - s * 1.1f, cx, cy - s * 0.35f)
        p.cubicTo(cx + s * 0.7f, cy - s * 1.1f, cx + s * 1.4f, cy - s * 0.1f, cx, cy + s * 0.9f)
        paint.style = Paint.Style.FILL; paint.color = color
        c.drawPath(p, paint)
    }
    private fun star(c: Canvas, cx: Float, cy: Float, s: Float, color: Int) {
        val p = Path()
        for (i in 0 until 10) {
            val ang = -PI / 2 + i * PI / 5
            val rad = if (i % 2 == 0) s else s * 0.45f
            val px = cx + (cos(ang) * rad).toFloat(); val py = cy + (sin(ang) * rad).toFloat()
            if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
        }
        p.close()
        paint.style = Paint.Style.FILL; paint.color = color
        c.drawPath(p, paint)
    }

    private fun background(c: Canvas, top: Int, bottom: Int) {
        val g = LinearGradient(0f, 0f, 0f, height.toFloat(), top, bottom, Shader.TileMode.CLAMP)
        paint.style = Paint.Style.FILL; paint.shader = g
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = null
        val now = SystemClock.elapsedRealtime()
        for ((fx, fy, ph) in sparkles) {
            val tw = 0.35f + 0.65f * abs(sin(now / 700.0 + ph * 6.28)).toFloat()
            paint.color = Color.argb((140 * tw).toInt(), 255, 255, 255)
            val s = (2 + ph * 3) * u()
            star(c, fx * width, fy * height, s, paint.color)
        }
        // halos pastel
        paint.color = Color.argb(45, 255, 126, 182)
        c.drawCircle(width * 0.12f, height * 0.16f, width * 0.34f, paint)
        paint.color = Color.argb(40, 126, 200, 255)
        c.drawCircle(width * 0.92f, height * 0.38f, width * 0.30f, paint)
        paint.color = Color.argb(35, 255, 217, 61)
        c.drawCircle(width * 0.5f, height * 0.95f, width * 0.42f, paint)
    }

    // ----- Idol détaillée semi-réaliste, dessinée en vectoriel -----
    // Proportions plus naturelles, dégradés, ombres, reflets, cheveux en mèches,
    // maquillage, vêtements et accessoires. Aucun modèle 3D : tout est dessiné
    // dans le jeu, donc léger et fluide sur le téléphone.
    private fun shade(color: Int, factor: Float): Int {
        fun ch(v: Int) = (v * factor).toInt().coerceIn(0, 255)
        return Color.argb(Color.alpha(color), ch(Color.red(color)), ch(Color.green(color)), ch(Color.blue(color)))
    }
    private fun blend(a: Int, b: Int, t: Float): Int {
        fun ch(x: Int, y: Int) = (x + (y - x) * t).toInt().coerceIn(0, 255)
        return Color.argb(255, ch(Color.red(a), Color.red(b)), ch(Color.green(a), Color.green(b)), ch(Color.blue(a), Color.blue(b)))
    }
    private fun grad(c: Canvas, path: Path, x0: Float, y0: Float, x1: Float, y1: Float, colors: IntArray) {
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(x0, y0, x1, y1, colors, null, Shader.TileMode.CLAMP)
        c.drawPath(path, paint)
        paint.shader = null
    }
    private fun gradRect(c: Canvas, r: RectF, rad: Float, colors: IntArray, horizontal: Boolean = false) {
        paint.style = Paint.Style.FILL
        paint.shader = if (horizontal) LinearGradient(r.left, r.top, r.right, r.top, colors, null, Shader.TileMode.CLAMP)
            else LinearGradient(r.left, r.top, r.left, r.bottom, colors, null, Shader.TileMode.CLAMP)
        c.drawRoundRect(r, rad, rad, paint)
        paint.shader = null
    }
    private fun gradCircle(c: Canvas, cx: Float, cy: Float, rad: Float, colors: IntArray) {
        paint.style = Paint.Style.FILL
        paint.shader = RadialGradient(cx - rad * 0.35f, cy - rad * 0.4f, rad * 1.25f, colors, null, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, rad, paint)
        paint.shader = null
    }

    private fun drawIdol(c: Canvas, cx: Float, cy: Float, s: Float, hair: Int, hStyle: Int, outfit: Int, skinIdx: Int, pose: Int, bounce: Float, eStyle: Int = 0, eColor: Int = 0, blush: Int = 0, mouth: Int = 0, mark: Int = 0, look: Int = -1) {
        val o = OUTFITS[outfit.coerceIn(0, OUTFITS.size - 1)]
        val hairC = HAIR_COLORS[hair.coerceIn(0, HAIR_COLORS.size - 1)]
        val hairC2 = when (hair) {
            8 -> Color.rgb(179, 136, 255); 9 -> Color.rgb(255, 126, 182)
            10 -> Color.rgb(255, 105, 135); 11 -> Color.rgb(216, 196, 255)
            else -> blend(hairC, Color.WHITE, 0.28f)
        }
        val skinC = SKINS[skinIdx.coerceIn(0, SKINS.size - 1)]
        val skinLight = blend(skinC, Color.WHITE, 0.34f)
        val skinShadow = shade(skinC, 0.82f)
        val y = cy + bounce
        // Options détaillées : celles de la joueuse, ou une variante stable
        // pour les copines et les photocards (look >= 0).
        val fShape = if (look < 0) faceShape else look % FACE_SHAPES.size
        val finish = if (look < 0) skinFinish else look % SKIN_FINISH.size
        val brows = if (look < 0) browStyle else (look + 1) % BROW_STYLES.size
        val lashes = if (look < 0) lashStyle else (look + 2) % LASH_STYLES.size
        val liner = if (look < 0) linerStyle else look % LINER_STYLES.size
        val shadow = if (look < 0) shadowStyle else look % SHADOW_NAMES.size
        val lip = if (look < 0) lipColor else look % LIP_NAMES.size
        val nose = if (look < 0) noseStyle else look % NOSE_STYLES.size
        val hLength = if (look < 0) hairLength else (look + 1) % HAIR_LENGTHS.size
        val hTexture = if (look < 0) hairTexture else look % HAIR_TEXTURES.size
        val fringe = if (look < 0) fringeStyle else (look + 2) % FRINGES.size
        val accessory = if (look < 0) hairAccessory else look % HAIR_ACCESSORIES.size
        val shine = if (look < 0) hairShine else (look + 1) % HAIR_SHINES.size
        val expr = if (look < 0) expression else look % EXPRESSIONS.size
        val aura = if (look < 0) auraStyle else 0
        val topSt = if (look < 0) topStyle else look % TOP_STYLES.size
        val bottomSt = if (look < 0) bottomStyle else (look + 1) % BOTTOM_STYLES.size
        val shoeSt = if (look < 0) shoeStyle else look % SHOE_STYLES.size
        val jewel = if (look < 0) jewelryStyle else look % JEWELRY_STYLES.size
        val micSt = if (look < 0) micStyle else look % MIC_NAMES.size
        val bagSt = if (look < 0) bagStyle else 0
        val light = if (look < 0) studioLight else 0

        paint.style = Paint.Style.FILL; paint.shader = null
        // Aura de scène
        if (aura > 0) {
            val auraColors = intArrayOf(Color.rgb(255, 183, 213), Color.rgb(255, 217, 61), Color.rgb(126, 200, 255), Color.rgb(216, 196, 255))
            val ac = auraColors[(aura - 1).coerceIn(0, 3)]
            paint.color = Color.argb(42, Color.red(ac), Color.green(ac), Color.blue(ac))
            c.drawOval(RectF(cx - 58 * s, y - 82 * s, cx + 58 * s, y + 104 * s), paint)
            paint.color = Color.argb(34, Color.red(ac), Color.green(ac), Color.blue(ac))
            c.drawOval(RectF(cx - 46 * s, y - 74 * s, cx + 46 * s, y + 100 * s), paint)
            for (i in 0 until 8) {
                val ang = i * PI / 4 + SystemClock.elapsedRealtime() / 1400.0
                star(c, cx + (cos(ang) * 50 * s).toFloat(), y + 8 * s + (sin(ang) * 82 * s).toFloat(), 3.6f * s,
                    Color.argb(190, Color.red(ac), Color.green(ac), Color.blue(ac)))
            }
        }
        // Ombre au sol
        paint.color = Color.argb(66, 40, 10, 70)
        c.drawOval(RectF(cx - 36 * s, y + 94 * s, cx + 36 * s, y + 106 * s), paint)
        paint.color = Color.argb(38, 40, 10, 70)
        c.drawOval(RectF(cx - 48 * s, y + 97 * s, cx + 48 * s, y + 108 * s), paint)

        // ---------- Cheveux arrière ----------
        val hairBottom = when (hStyle) {
            2 -> y + (4 + hLength * 7) * s
            7 -> y - 14 * s
            3 -> y + (10 + hLength * 5) * s
            else -> y + floatArrayOf(24f, 42f, 60f, 76f)[hLength.coerceIn(0, 3)] * s
        }
        fun hairPath(left: Float, right: Float, top: Float, bottom: Float): Path {
            val p = Path()
            p.moveTo(cx + left * s, bottom)
            p.cubicTo(cx + (left - 3) * s, y - 20 * s, cx + (left + 2) * s, top + 8 * s, cx, top)
            p.cubicTo(cx + (right - 2) * s, top + 8 * s, cx + (right + 3) * s, y - 20 * s, cx + right * s, bottom)
            // pointes en mèches
            val steps = 6
            for (i in steps downTo 0) {
                val fx = right + (left - right) * i / steps
                p.lineTo(cx + fx * s, bottom + (if (i % 2 == 0) 5f else -2f) * s)
            }
            p.close()
            return p
        }
        fun drawHairMass(p: Path, top: Float, bottom: Float) {
            grad(c, p, cx - 34 * s, top, cx + 34 * s, bottom,
                intArrayOf(shade(hairC, 0.72f), hairC, hairC2, shade(hairC, 0.8f)))
        }
        when (hStyle) {
            1 -> { // couettes
                drawHairMass(hairPath(-46f, -19f, y - 58 * s, hairBottom), y - 58 * s, hairBottom)
                drawHairMass(hairPath(19f, 46f, y - 58 * s, hairBottom), y - 58 * s, hairBottom)
                gradCircle(c, cx, y - 40 * s, 27 * s, intArrayOf(blend(hairC, Color.WHITE, 0.3f), hairC, shade(hairC, 0.75f)))
                paint.color = o.accent
                c.drawCircle(cx - 25 * s, y - 52 * s, 5 * s, paint); c.drawCircle(cx + 25 * s, y - 52 * s, 5 * s, paint)
            }
            3 -> { // chignon
                drawHairMass(hairPath(-28f, 28f, y - 60 * s, hairBottom), y - 60 * s, hairBottom)
                gradCircle(c, cx, y - 68 * s, 15 * s, intArrayOf(blend(hairC, Color.WHITE, 0.35f), hairC, shade(hairC, 0.72f)))
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 2f * s; paint.color = Color.argb(120, 255, 255, 255)
                c.drawArc(RectF(cx - 11 * s, y - 78 * s, cx + 11 * s, y - 58 * s), 200f, 120f, false, paint)
                paint.style = Paint.Style.FILL
            }
            4 -> { // queue haute
                val tail = Path()
                tail.moveTo(cx + 8 * s, y - 66 * s)
                tail.cubicTo(cx + 42 * s, y - 58 * s, cx + 44 * s, y - 6 * s, cx + 34 * s, hairBottom)
                tail.cubicTo(cx + 28 * s, hairBottom + 8 * s, cx + 20 * s, hairBottom - 4 * s, cx + 22 * s, y - 18 * s)
                tail.cubicTo(cx + 23 * s, y - 44 * s, cx + 16 * s, y - 58 * s, cx + 8 * s, y - 66 * s)
                tail.close()
                drawHairMass(tail, y - 66 * s, hairBottom)
                drawHairMass(hairPath(-28f, 28f, y - 62 * s, y + 6 * s), y - 62 * s, y + 6 * s)
                paint.color = o.accent; c.drawCircle(cx + 10 * s, y - 64 * s, 5.5f * s, paint)
            }
            5 -> { // tresses
                drawHairMass(hairPath(-29f, 29f, y - 62 * s, y + 8 * s), y - 62 * s, y + 8 * s)
                for (side in intArrayOf(-1, 1)) {
                    var by = y - 34 * s
                    var i = 0
                    while (by < hairBottom) {
                        val bx = cx + side * (27 + if (i % 2 == 0) 2 else -2) * s
                        gradCircle(c, bx, by, 8.5f * s, intArrayOf(blend(hairC, Color.WHITE, 0.3f), hairC, shade(hairC, 0.74f)))
                        by += 11 * s; i++
                    }
                    paint.color = o.accent
                    c.drawCircle(cx + side * 27 * s, hairBottom + 4 * s, 4.5f * s, paint)
                }
            }
            6 -> { // ondulations : bord en vagues
                drawHairMass(hairPath(-32f, 32f, y - 62 * s, hairBottom), y - 62 * s, hairBottom)
                for (side in intArrayOf(-1, 1)) {
                    var wy = y - 42 * s
                    while (wy < hairBottom - 4 * s) {
                        gradCircle(c, cx + side * 30 * s, wy, 9 * s, intArrayOf(blend(hairC, Color.WHITE, 0.28f), hairC, shade(hairC, 0.76f)))
                        wy += 15 * s
                    }
                }
            }
            7 -> drawHairMass(hairPath(-29f, 29f, y - 64 * s, hairBottom), y - 64 * s, hairBottom)
            else -> drawHairMass(hairPath(-31f, 31f, y - 63 * s, hairBottom), y - 63 * s, hairBottom)
        }
        // Mèches et brillance
        paint.style = Paint.Style.STROKE; paint.strokeCap = Paint.Cap.ROUND
        val strandAlpha = intArrayOf(70, 120, 180, 230)[shine.coerceIn(0, 3)]
        for (i in -3..3) {
            if (i == 0) continue
            paint.strokeWidth = (if (i % 2 == 0) 2.4f else 1.5f) * s
            paint.color = if (i % 2 == 0) Color.argb(strandAlpha, 255, 255, 255)
                else Color.argb(110, Color.red(shade(hairC, 0.55f)), Color.green(shade(hairC, 0.55f)), Color.blue(shade(hairC, 0.55f)))
            val sx = cx + i * 8 * s
            val p = Path(); p.moveTo(sx, y - 58 * s)
            when (hTexture) {
                1 -> p.cubicTo(sx + 7 * s, y - 34 * s, sx - 7 * s, y - 8 * s, sx + 3 * s, min(hairBottom, y + 34 * s))
                2 -> { p.cubicTo(sx + 9 * s, y - 44 * s, sx - 9 * s, y - 30 * s, sx, y - 18 * s)
                       p.cubicTo(sx + 9 * s, y - 6 * s, sx - 9 * s, y + 8 * s, sx, min(hairBottom, y + 26 * s)) }
                else -> p.cubicTo(sx + i * 1.5f * s, y - 30 * s, sx + i * 2.5f * s, y, sx + i * 3 * s, min(hairBottom, y + 36 * s))
            }
            c.drawPath(p, paint)
        }
        paint.style = Paint.Style.FILL

        // ---------- Jambes ----------
        val step = if (pose in 0..3) (if (pose % 2 == 0) 5f else -5f) else 0f
        fun leg(side: Float, footShift: Float) {
            val hipX = cx + side * 9 * s
            val kneeX = cx + side * 10 * s + footShift * 0.4f * s
            val ankleX = cx + side * 10 * s + footShift * s
            val p = Path()
            p.moveTo(hipX - 7 * s, y + 42 * s)
            p.cubicTo(kneeX - 6 * s, y + 62 * s, ankleX - 4.5f * s, y + 78 * s, ankleX - 4 * s, y + 90 * s)
            p.lineTo(ankleX + 4 * s, y + 90 * s)
            p.cubicTo(ankleX + 4.5f * s, y + 76 * s, kneeX + 6 * s, y + 62 * s, hipX + 7 * s, y + 42 * s)
            p.close()
            grad(c, p, hipX - 7 * s, y + 42 * s, hipX + 7 * s, y + 90 * s,
                intArrayOf(skinShadow, skinC, skinLight))
            // genou doux
            paint.color = Color.argb(52, 210, 130, 130)
            c.drawOval(RectF(kneeX - 4 * s, y + 64 * s, kneeX + 4 * s, y + 71 * s), paint)
        }
        leg(-1f, step); leg(1f, -step)
        // Chaussettes selon chaussures
        if (shoeSt == 0 || shoeSt == 3) {
            paint.color = Color.WHITE
            c.drawRoundRect(RectF(cx - 15 * s + step * s, y + 80 * s, cx - 5 * s + step * s, y + 91 * s), 3 * s, 3 * s, paint)
            c.drawRoundRect(RectF(cx + 5 * s - step * s, y + 80 * s, cx + 15 * s - step * s, y + 91 * s), 3 * s, 3 * s, paint)
            paint.color = o.top
            c.drawRect(RectF(cx - 15 * s + step * s, y + 82 * s, cx - 5 * s + step * s, y + 85 * s), paint)
            c.drawRect(RectF(cx + 5 * s - step * s, y + 82 * s, cx + 15 * s - step * s, y + 85 * s), paint)
        }
        // Chaussures
        fun shoe(side: Float, footShift: Float) {
            val fx = cx + side * 10 * s + footShift * s
            val shoeColor = when (shoeSt) {
                1 -> Color.rgb(70, 48, 80); 2 -> Color.rgb(255, 150, 190)
                3 -> Color.WHITE; 4 -> o.top; 5 -> Color.rgb(45, 38, 70)
                else -> o.accent
            }
            val p = Path()
            p.moveTo(fx - 6 * s, y + 88 * s)
            p.cubicTo(fx - 7 * s, y + 96 * s, fx - 4 * s, y + 99 * s, fx + 2 * s, y + 99 * s)
            p.lineTo(fx + side * 13 * s, y + 99 * s)
            p.cubicTo(fx + side * 16 * s, y + 99 * s, fx + side * 15 * s, y + 92 * s, fx + side * 8 * s, y + 90 * s)
            p.cubicTo(fx + 4 * s, y + 88 * s, fx - 2 * s, y + 87 * s, fx - 6 * s, y + 88 * s)
            p.close()
            grad(c, p, fx - 7 * s, y + 87 * s, fx + 15 * s, y + 100 * s,
                intArrayOf(blend(shoeColor, Color.WHITE, 0.35f), shoeColor, shade(shoeColor, 0.72f)))
            paint.color = Color.WHITE
            c.drawRoundRect(RectF(min(fx - 7 * s, fx + side * 15 * s), y + 97 * s, max(fx - 7 * s, fx + side * 15 * s), y + 101 * s), 2 * s, 2 * s, paint)
            if (shoeSt == 1 || shoeSt == 5) { // bottines / bottes
                gradRect(c, RectF(fx - 6 * s, y + 72 * s, fx + 6 * s, y + 92 * s), 4 * s,
                    intArrayOf(blend(shoeColor, Color.WHITE, 0.25f), shoeColor, shade(shoeColor, 0.7f)), true)
            }
            if (shoeSt == 0) { // lacets
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 1.6f * s; paint.color = Color.WHITE
                c.drawLine(fx - 3 * s, y + 91 * s, fx + 4 * s, y + 94 * s, paint)
                c.drawLine(fx + 4 * s, y + 91 * s, fx - 3 * s, y + 94 * s, paint)
                paint.style = Paint.Style.FILL
            }
            star(c, fx + side * 7 * s, y + 93 * s, 2.6f * s, Color.argb(220, 255, 255, 255))
        }
        shoe(-1f, step); shoe(1f, -step)

        // ---------- Bas de tenue ----------
        when (bottomSt) {
            1 -> { // jupe tulle en couches
                for (layer in 0..2) {
                    val topY = y + (30 + layer * 9) * s
                    val half = (24 + layer * 5) * s
                    val p = Path()
                    p.moveTo(cx - 16 * s, topY); p.lineTo(cx + 16 * s, topY)
                    p.cubicTo(cx + half, topY + 8 * s, cx + half - 4 * s, topY + 18 * s, cx, topY + 20 * s)
                    p.cubicTo(cx - half + 4 * s, topY + 18 * s, cx - half, topY + 8 * s, cx - 16 * s, topY)
                    p.close()
                    grad(c, p, cx - half, topY, cx + half, topY + 20 * s,
                        intArrayOf(blend(o.skirt, Color.WHITE, 0.45f - layer * 0.12f), o.skirt, shade(o.skirt, 0.82f)))
                }
            }
            2 -> { // short de scène
                for (side in intArrayOf(-1, 1)) {
                    val p = Path()
                    p.moveTo(cx + side * 2 * s, y + 30 * s); p.lineTo(cx + side * 18 * s, y + 30 * s)
                    p.lineTo(cx + side * 19 * s, y + 52 * s); p.lineTo(cx + side * 3 * s, y + 52 * s); p.close()
                    grad(c, p, cx, y + 30 * s, cx + side * 19 * s, y + 52 * s,
                        intArrayOf(blend(o.skirt, Color.WHITE, 0.3f), o.skirt, shade(o.skirt, 0.78f)))
                    paint.color = o.accent
                    c.drawRect(RectF(min(cx + side * 3 * s, cx + side * 19 * s), y + 48 * s, max(cx + side * 3 * s, cx + side * 19 * s), y + 52 * s), paint)
                }
            }
            3 -> { // pantalon large
                for (side in intArrayOf(-1, 1)) {
                    val p = Path()
                    p.moveTo(cx + side * 2 * s, y + 30 * s); p.lineTo(cx + side * 17 * s, y + 30 * s)
                    p.lineTo(cx + side * 20 * s, y + 88 * s); p.lineTo(cx + side * 3 * s, y + 88 * s); p.close()
                    grad(c, p, cx, y + 30 * s, cx + side * 20 * s, y + 88 * s,
                        intArrayOf(blend(o.skirt, Color.WHITE, 0.32f), o.skirt, shade(o.skirt, 0.76f)))
                }
                paint.color = o.accent
                c.drawRoundRect(RectF(cx - 17 * s, y + 29 * s, cx + 17 * s, y + 35 * s), 3 * s, 3 * s, paint)
            }
            4 -> { // jupe longue fluide
                val p = Path()
                p.moveTo(cx - 16 * s, y + 30 * s); p.lineTo(cx + 16 * s, y + 30 * s)
                p.cubicTo(cx + 30 * s, y + 58 * s, cx + 32 * s, y + 80 * s, cx + 24 * s, y + 88 * s)
                p.cubicTo(cx + 8 * s, y + 94 * s, cx - 8 * s, y + 94 * s, cx - 24 * s, y + 88 * s)
                p.cubicTo(cx - 32 * s, y + 80 * s, cx - 30 * s, y + 58 * s, cx - 16 * s, y + 30 * s)
                p.close()
                grad(c, p, cx - 30 * s, y + 30 * s, cx + 30 * s, y + 92 * s,
                    intArrayOf(blend(o.skirt, Color.WHITE, 0.4f), o.skirt, shade(o.skirt, 0.8f)))
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 1.6f * s
                paint.color = Color.argb(90, 255, 255, 255)
                for (i in -2..2) c.drawLine(cx + i * 6 * s, y + 38 * s, cx + i * 10 * s, y + 86 * s, paint)
                paint.style = Paint.Style.FILL
            }
            5 -> { // jupe patineuse à plis
                val p = Path()
                p.moveTo(cx - 16 * s, y + 30 * s); p.lineTo(cx + 16 * s, y + 30 * s)
                p.lineTo(cx + 34 * s, y + 62 * s); p.lineTo(cx - 34 * s, y + 62 * s); p.close()
                grad(c, p, cx - 34 * s, y + 30 * s, cx + 34 * s, y + 62 * s,
                    intArrayOf(blend(o.skirt, Color.WHITE, 0.42f), o.skirt, shade(o.skirt, 0.8f)))
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 1.8f * s
                paint.color = Color.argb(100, 90, 40, 110)
                for (i in -3..3) c.drawLine(cx + i * 4 * s, y + 34 * s, cx + i * 9 * s, y + 60 * s, paint)
                paint.style = Paint.Style.FILL
                paint.color = o.accent
                c.drawRoundRect(RectF(cx - 34 * s, y + 58 * s, cx + 34 * s, y + 63 * s), 3 * s, 3 * s, paint)
            }
            else -> { // jupe plissée classique
                val p = Path()
                p.moveTo(cx - 16 * s, y + 30 * s); p.lineTo(cx + 16 * s, y + 30 * s)
                p.lineTo(cx + 31 * s, y + 60 * s); p.lineTo(cx - 31 * s, y + 60 * s); p.close()
                grad(c, p, cx - 31 * s, y + 30 * s, cx + 31 * s, y + 60 * s,
                    intArrayOf(blend(o.skirt, Color.WHITE, 0.45f), o.skirt, shade(o.skirt, 0.82f)))
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 1.7f * s
                paint.color = Color.argb(90, 90, 40, 110)
                for (i in -3..3) c.drawLine(cx + i * 4.5f * s, y + 34 * s, cx + i * 8.5f * s, y + 58 * s, paint)
                paint.style = Paint.Style.FILL
                paint.color = o.accent
                c.drawRoundRect(RectF(cx - 31 * s, y + 56 * s, cx + 31 * s, y + 61 * s), 3 * s, 3 * s, paint)
            }
        }

        // ---------- Torse / haut ----------
        val torso = Path()
        torso.moveTo(cx - 18 * s, y - 6 * s)
        torso.cubicTo(cx - 19 * s, y + 10 * s, cx - 15 * s, y + 24 * s, cx - 14 * s, y + 34 * s)
        torso.lineTo(cx + 14 * s, y + 34 * s)
        torso.cubicTo(cx + 15 * s, y + 24 * s, cx + 19 * s, y + 10 * s, cx + 18 * s, y - 6 * s)
        torso.cubicTo(cx + 8 * s, y - 11 * s, cx - 8 * s, y - 11 * s, cx - 18 * s, y - 6 * s)
        torso.close()
        grad(c, torso, cx - 19 * s, y - 10 * s, cx + 19 * s, y + 34 * s,
            intArrayOf(blend(o.top, Color.WHITE, 0.42f), o.top, shade(o.top, 0.78f)))
        when (topSt) {
            1 -> { // cardigan ouvert
                paint.color = Color.argb(235, 255, 255, 255)
                val inner = Path()
                inner.moveTo(cx - 7 * s, y - 8 * s); inner.lineTo(cx + 7 * s, y - 8 * s)
                inner.lineTo(cx + 10 * s, y + 34 * s); inner.lineTo(cx - 10 * s, y + 34 * s); inner.close()
                c.drawPath(inner, paint)
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 2.4f * s; paint.color = o.accent
                c.drawLine(cx - 7 * s, y - 8 * s, cx - 10 * s, y + 34 * s, paint)
                c.drawLine(cx + 7 * s, y - 8 * s, cx + 10 * s, y + 34 * s, paint)
                paint.style = Paint.Style.FILL
                star(c, cx, y + 12 * s, 6 * s, o.top)
            }
            2 -> { // veste de scène
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 2.6f * s; paint.color = o.accent
                c.drawLine(cx, y - 8 * s, cx, y + 34 * s, paint)
                c.drawLine(cx - 12 * s, y - 7 * s, cx, y + 8 * s, paint)
                c.drawLine(cx + 12 * s, y - 7 * s, cx, y + 8 * s, paint)
                paint.style = Paint.Style.FILL
                paint.color = o.accent
                c.drawRoundRect(RectF(cx - 15 * s, y + 28 * s, cx + 15 * s, y + 34 * s), 3 * s, 3 * s, paint)
                star(c, cx - 10 * s, y + 16 * s, 4 * s, Color.WHITE)
            }
            3 -> { // blouse col rond et nœud
                paint.color = Color.WHITE
                c.drawOval(RectF(cx - 10 * s, y - 12 * s, cx + 10 * s, y - 1 * s), paint)
                heart(c, cx, y + 3 * s, 5 * s, o.accent)
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 1.6f * s
                paint.color = Color.argb(110, 255, 255, 255)
                for (i in -2..2) c.drawLine(cx + i * 6 * s, y + 8 * s, cx + i * 6 * s, y + 32 * s, paint)
                paint.style = Paint.Style.FILL
            }
            4 -> { // hoodie doux
                paint.color = blend(o.top, Color.WHITE, 0.25f)
                c.drawOval(RectF(cx - 13 * s, y - 14 * s, cx + 13 * s, y + 2 * s), paint)
                gradRect(c, RectF(cx - 11 * s, y + 18 * s, cx + 11 * s, y + 32 * s), 5 * s,
                    intArrayOf(blend(o.top, Color.WHITE, 0.3f), shade(o.top, 0.85f)))
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 2f * s; paint.color = Color.WHITE
                c.drawLine(cx - 4 * s, y - 4 * s, cx - 5 * s, y + 8 * s, paint)
                c.drawLine(cx + 4 * s, y - 4 * s, cx + 5 * s, y + 8 * s, paint)
                paint.style = Paint.Style.FILL
                heart(c, cx, y + 10 * s, 5.5f * s, Color.WHITE)
            }
            5 -> { // haut paillettes
                for (i in 0 until 14) {
                    val px = cx + ((i * 37) % 29 - 14) * s
                    val py = y + ((i * 23) % 36 - 4) * s
                    star(c, px, py, (2 + i % 3) * s, Color.argb(220, 255, 255, 255))
                }
                paint.color = o.accent
                c.drawRoundRect(RectF(cx - 15 * s, y + 28 * s, cx + 15 * s, y + 34 * s), 3 * s, 3 * s, paint)
            }
            else -> {
                star(c, cx, y + 10 * s, 7.5f * s, o.accent)
                paint.color = Color.argb(200, 255, 255, 255)
                c.drawRoundRect(RectF(cx - 14 * s, y + 27 * s, cx + 14 * s, y + 32 * s), 3 * s, 3 * s, paint)
            }
        }

        // ---------- Bras, mains, micro, sac ----------
        val armL = when (pose) { 0 -> -52f; 1 -> 28f; 2 -> -14f; 3 -> 58f; 4 -> 118f; 5 -> -18f; 6 -> -24f; 7 -> -38f; else -> 16f }
        val armR = when (pose) { 0 -> 58f; 1 -> -38f; 2 -> 52f; 3 -> -58f; 4 -> 118f; 5 -> 128f; 6 -> 96f; 7 -> -38f; else -> -16f }
        fun arm(side: Float, angle: Float): Pair<Float, Float> {
            val shoulderX = cx + side * 17 * s; val shoulderY = y + 1 * s
            val rad = angle * PI / 180.0
            val elbowX = shoulderX + side * (cos(rad) * 17 * s).toFloat()
            val elbowY = shoulderY - (sin(rad) * 17 * s).toFloat() + 5 * s
            val handX = if (pose == 4) cx + side * 7 * s else elbowX + side * (cos(rad + side * 0.35) * 16 * s).toFloat()
            val handY = if (pose == 4) y - 48 * s else elbowY - (sin(rad + side * 0.35) * 16 * s).toFloat()
            // manche
            paint.style = Paint.Style.STROKE; paint.strokeCap = Paint.Cap.ROUND
            paint.strokeWidth = 11 * s; paint.color = shade(o.top, 0.92f)
            c.drawLine(shoulderX, shoulderY, elbowX, elbowY, paint)
            paint.strokeWidth = 8 * s; paint.color = skinC
            c.drawLine(elbowX, elbowY, handX, handY, paint)
            paint.style = Paint.Style.FILL
            gradCircle(c, handX, handY, 5.2f * s, intArrayOf(skinLight, skinC, skinShadow))
            // doigts doux
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 1.4f * s; paint.color = skinShadow
            c.drawLine(handX - 2 * s, handY + 3 * s, handX - 3 * s, handY + 6 * s, paint)
            c.drawLine(handX + 2 * s, handY + 3 * s, handX + 3 * s, handY + 6 * s, paint)
            paint.style = Paint.Style.FILL
            return Pair(handX, handY)
        }
        val handL = arm(-1f, armL)
        val handR = arm(1f, armR)
        if (pose == 4) heart(c, cx, y - 56 * s, 8 * s, Color.rgb(255, 105, 160))
        // bracelet
        if (jewel == 3 || jewel == 5) {
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 2.4f * s; paint.color = Color.rgb(255, 205, 70)
            c.drawCircle(handL.first, handL.second - 5 * s, 5 * s, paint)
            paint.style = Paint.Style.FILL
        }
        // sac bandoulière
        if (bagSt > 0) {
            val bagColors = intArrayOf(Color.rgb(255, 150, 190), Color.rgb(150, 200, 255), Color.rgb(255, 217, 100), Color.rgb(190, 160, 255))
            val bc = bagColors[(bagSt - 1).coerceIn(0, 3)]
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 3 * s; paint.color = shade(bc, 0.75f)
            c.drawLine(cx - 14 * s, y - 4 * s, cx + 24 * s, y + 38 * s, paint)
            paint.style = Paint.Style.FILL
            gradRect(c, RectF(cx + 13 * s, y + 34 * s, cx + 36 * s, y + 54 * s), 7 * s,
                intArrayOf(blend(bc, Color.WHITE, 0.4f), bc, shade(bc, 0.78f)))
            heart(c, cx + 24.5f * s, y + 44 * s, 5 * s, Color.WHITE)
        }
        // micro
        val micColor = MIC_COLORS[micSt.coerceIn(0, MIC_COLORS.size - 1)]
        val mx = handR.first; val my = handR.second
        paint.style = Paint.Style.STROKE; paint.strokeCap = Paint.Cap.ROUND
        paint.strokeWidth = 4.5f * s; paint.color = shade(micColor, 0.72f)
        c.drawLine(mx, my + 2 * s, mx - 4 * s, my + 14 * s, paint)
        paint.style = Paint.Style.FILL
        gradCircle(c, mx + 1 * s, my - 5 * s, 7 * s, intArrayOf(blend(micColor, Color.WHITE, 0.55f), micColor, shade(micColor, 0.62f)))
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 1.2f * s
        paint.color = Color.argb(130, 255, 255, 255)
        c.drawArc(RectF(mx - 5 * s, my - 11 * s, mx + 7 * s, my + 1 * s), 200f, 130f, false, paint)
        c.drawLine(mx - 4 * s, my - 8 * s, mx + 6 * s, my - 8 * s, paint)
        paint.style = Paint.Style.FILL
        star(c, mx + 8 * s, my - 13 * s, 3 * s, Color.argb(220, 255, 230, 120))

        // ---------- Cou, oreilles, visage ----------
        gradRect(c, RectF(cx - 6.5f * s, y - 22 * s, cx + 6.5f * s, y - 2 * s), 5 * s,
            intArrayOf(skinShadow, skinC, skinLight), true)
        paint.color = Color.argb(70, 160, 90, 80)
        c.drawOval(RectF(cx - 7 * s, y - 20 * s, cx + 7 * s, y - 11 * s), paint)
        val faceW = floatArrayOf(23f, 24.5f, 25.5f, 21.5f, 23.5f)[fShape.coerceIn(0, 4)]
        val faceH = floatArrayOf(29f, 28f, 26f, 30f, 27f)[fShape.coerceIn(0, 4)]
        val headCy = y - 39 * s
        for (side in intArrayOf(-1, 1)) {
            gradCircle(c, cx + side * faceW * s, headCy + 2 * s, 5.5f * s, intArrayOf(skinLight, skinC, skinShadow))
            paint.color = Color.argb(90, 210, 130, 130)
            c.drawOval(RectF(cx + side * faceW * s - 2.5f * s, headCy, cx + side * faceW * s + 2.5f * s, headCy + 5 * s), paint)
            if (jewel == 1 || jewel == 4 || jewel == 5) {
                paint.color = Color.rgb(255, 205, 70)
                c.drawCircle(cx + side * faceW * s, headCy + 8 * s, 2.2f * s, paint)
                if (jewel != 1) star(c, cx + side * faceW * s, headCy + 13 * s, 3.2f * s, Color.rgb(255, 190, 60))
            }
        }
        val face = Path()
        val chin = when (fShape) { 1 -> 0.42f; 2 -> 0.72f; 3 -> 0.36f; 4 -> 0.66f; else -> 0.52f }
        face.moveTo(cx - faceW * s, headCy - 6 * s)
        face.cubicTo(cx - faceW * s, headCy - faceH * s, cx - faceW * 0.45f * s, headCy - (faceH + 3) * s, cx, headCy - (faceH + 3) * s)
        face.cubicTo(cx + faceW * 0.45f * s, headCy - (faceH + 3) * s, cx + faceW * s, headCy - faceH * s, cx + faceW * s, headCy - 6 * s)
        face.cubicTo(cx + faceW * s, headCy + faceH * 0.45f * s, cx + faceW * chin * s, headCy + faceH * 0.92f * s, cx, headCy + faceH * s)
        face.cubicTo(cx - faceW * chin * s, headCy + faceH * 0.92f * s, cx - faceW * s, headCy + faceH * 0.45f * s, cx - faceW * s, headCy - 6 * s)
        face.close()
        grad(c, face, cx - faceW * s, headCy - faceH * s, cx + faceW * s, headCy + faceH * s,
            intArrayOf(skinLight, skinC, blend(skinC, skinShadow, 0.55f)))
        // contour / lumière du visage
        paint.color = Color.argb(if (finish == 1) 92 else 48, 255, 255, 255)
        c.drawOval(RectF(cx - 13 * s, headCy - 22 * s, cx + 3 * s, headCy - 6 * s), paint)
        c.drawOval(RectF(cx - 3 * s, headCy - 8 * s, cx + 3 * s, headCy + 10 * s), paint)
        paint.color = Color.argb(34, 190, 110, 100)
        c.drawOval(RectF(cx + faceW * 0.55f * s, headCy - 4 * s, cx + faceW * s, headCy + 18 * s), paint)
        c.drawOval(RectF(cx - faceW * s, headCy - 4 * s, cx - faceW * 0.55f * s, headCy + 18 * s), paint)
        if (finish == 3) { // paillettes
            star(c, cx - 16 * s, headCy + 4 * s, 3 * s, Color.argb(220, 255, 210, 90))
            star(c, cx + 15 * s, headCy + 1 * s, 2.6f * s, Color.argb(220, 255, 160, 210))
            star(c, cx + 9 * s, headCy - 17 * s, 2.2f * s, Color.argb(200, 255, 255, 255))
        }
        if (finish == 2) { // rosé
            paint.color = Color.argb(42, 255, 140, 175)
            c.drawOval(RectF(cx - 20 * s, headCy - 2 * s, cx + 20 * s, headCy + 16 * s), paint)
        }
        // collier
        if (jewel == 2 || jewel == 4 || jewel == 5) {
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 2f * s; paint.color = Color.rgb(255, 205, 70)
            c.drawArc(RectF(cx - 11 * s, y - 17 * s, cx + 11 * s, y + 3 * s), 15f, 150f, false, paint)
            paint.style = Paint.Style.FILL
            heart(c, cx, y - 4 * s, 4 * s, Color.rgb(255, 150, 190))
        }

        // ---------- Cheveux devant / frange ----------
        val fringePath = Path()
        when (fringe) {
            1 -> { // rideau
                fringePath.moveTo(cx - faceW * s - 3 * s, headCy - 2 * s)
                fringePath.cubicTo(cx - faceW * s - 4 * s, headCy - (faceH + 8) * s, cx + faceW * s + 4 * s, headCy - (faceH + 8) * s, cx + faceW * s + 3 * s, headCy - 2 * s)
                fringePath.cubicTo(cx + 15 * s, headCy - 22 * s, cx + 7 * s, headCy - 25 * s, cx + 2 * s, headCy - 18 * s)
                fringePath.cubicTo(cx - 2 * s, headCy - 25 * s, cx - 15 * s, headCy - 22 * s, cx - faceW * s - 3 * s, headCy - 2 * s)
            }
            2 -> { // côté
                fringePath.moveTo(cx - faceW * s - 3 * s, headCy - 4 * s)
                fringePath.cubicTo(cx - faceW * s - 4 * s, headCy - (faceH + 8) * s, cx + faceW * s + 4 * s, headCy - (faceH + 8) * s, cx + faceW * s + 3 * s, headCy - 8 * s)
                fringePath.cubicTo(cx + 10 * s, headCy - 13 * s, cx - 8 * s, headCy - 24 * s, cx - faceW * s - 3 * s, headCy - 4 * s)
            }
            3 -> { // sans frange, raie au milieu
                fringePath.moveTo(cx - faceW * s - 3 * s, headCy + 2 * s)
                fringePath.cubicTo(cx - faceW * s - 5 * s, headCy - (faceH + 9) * s, cx - 8 * s, headCy - (faceH + 7) * s, cx, headCy - (faceH + 2) * s)
                fringePath.cubicTo(cx + 8 * s, headCy - (faceH + 7) * s, cx + faceW * s + 5 * s, headCy - (faceH + 9) * s, cx + faceW * s + 3 * s, headCy + 2 * s)
                fringePath.cubicTo(cx + 18 * s, headCy - 20 * s, cx + 8 * s, headCy - 27 * s, cx, headCy - 27 * s)
                fringePath.cubicTo(cx - 8 * s, headCy - 27 * s, cx - 18 * s, headCy - 20 * s, cx - faceW * s - 3 * s, headCy + 2 * s)
            }
            4 -> { // frange cœur / pointes
                fringePath.moveTo(cx - faceW * s - 3 * s, headCy - 6 * s)
                fringePath.cubicTo(cx - faceW * s - 4 * s, headCy - (faceH + 8) * s, cx + faceW * s + 4 * s, headCy - (faceH + 8) * s, cx + faceW * s + 3 * s, headCy - 6 * s)
                fringePath.lineTo(cx + 14 * s, headCy - 18 * s); fringePath.lineTo(cx + 7 * s, headCy - 10 * s)
                fringePath.lineTo(cx, headCy - 19 * s); fringePath.lineTo(cx - 7 * s, headCy - 10 * s)
                fringePath.lineTo(cx - 14 * s, headCy - 18 * s); fringePath.close()
            }
            else -> { // droite douce
                fringePath.moveTo(cx - faceW * s - 3 * s, headCy - 5 * s)
                fringePath.cubicTo(cx - faceW * s - 4 * s, headCy - (faceH + 8) * s, cx + faceW * s + 4 * s, headCy - (faceH + 8) * s, cx + faceW * s + 3 * s, headCy - 5 * s)
                fringePath.cubicTo(cx + 14 * s, headCy - 16 * s, cx + 6 * s, headCy - 13 * s, cx, headCy - 16 * s)
                fringePath.cubicTo(cx - 7 * s, headCy - 13 * s, cx - 15 * s, headCy - 16 * s, cx - faceW * s - 3 * s, headCy - 5 * s)
            }
        }
        fringePath.close()
        grad(c, fringePath, cx - faceW * s, headCy - (faceH + 8) * s, cx + faceW * s, headCy,
            intArrayOf(shade(hairC, 0.78f), hairC, hairC2, shade(hairC, 0.82f)))
        // mèches de devant
        paint.style = Paint.Style.STROKE; paint.strokeCap = Paint.Cap.ROUND
        for (i in -3..3) {
            paint.strokeWidth = 1.5f * s
            paint.color = if (i % 2 == 0) Color.argb(strandAlpha, 255, 255, 255) else Color.argb(100, 60, 30, 60)
            val sx = cx + i * 6.5f * s
            c.drawLine(sx, headCy - (faceH + 4) * s, sx + i * 1.2f * s, headCy - 15 * s, paint)
        }
        paint.style = Paint.Style.FILL
        // accessoire cheveux
        when (accessory) {
            1 -> { // nœud
                paint.color = Color.rgb(255, 105, 160)
                c.drawOval(RectF(cx + 10 * s, headCy - (faceH + 9) * s, cx + 24 * s, headCy - (faceH - 1) * s), paint)
                c.drawOval(RectF(cx + 20 * s, headCy - (faceH + 9) * s, cx + 34 * s, headCy - (faceH - 1) * s), paint)
                gradCircle(c, cx + 22 * s, headCy - (faceH + 4) * s, 4.5f * s, intArrayOf(Color.WHITE, Color.rgb(255, 150, 190), Color.rgb(220, 80, 140)))
            }
            2 -> { // couronne
                val p = Path()
                p.moveTo(cx - 13 * s, headCy - (faceH + 3) * s)
                p.lineTo(cx - 13 * s, headCy - (faceH + 14) * s); p.lineTo(cx - 6 * s, headCy - (faceH + 7) * s)
                p.lineTo(cx, headCy - (faceH + 16) * s); p.lineTo(cx + 6 * s, headCy - (faceH + 7) * s)
                p.lineTo(cx + 13 * s, headCy - (faceH + 14) * s); p.lineTo(cx + 13 * s, headCy - (faceH + 3) * s)
                p.close()
                grad(c, p, cx - 13 * s, headCy - (faceH + 16) * s, cx + 13 * s, headCy - (faceH + 3) * s,
                    intArrayOf(Color.rgb(255, 240, 160), Color.rgb(255, 205, 70), Color.rgb(220, 150, 30)))
                heart(c, cx, headCy - (faceH + 7) * s, 3.5f * s, Color.rgb(255, 105, 160))
            }
            3 -> { star(c, cx + 19 * s, headCy - (faceH + 2) * s, 6 * s, Color.rgb(255, 205, 70))
                   star(c, cx - 19 * s, headCy - (faceH + 1) * s, 4.5f * s, Color.rgb(255, 150, 210)) }
            4 -> { // perles
                paint.color = Color.WHITE
                for (i in -3..3) c.drawCircle(cx + i * 6 * s, headCy - (faceH + 5 - abs(i)) * s, 2.4f * s, paint)
            }
            5 -> { // serre-tête
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 4.5f * s; paint.color = o.accent
                c.drawArc(RectF(cx - (faceW + 2) * s, headCy - (faceH + 10) * s, cx + (faceW + 2) * s, headCy + 8 * s), 185f, 170f, false, paint)
                paint.style = Paint.Style.FILL
                heart(c, cx + 18 * s, headCy - (faceH + 4) * s, 4.5f * s, o.accent)
            }
            6 -> { // fleurs
                for (fx in floatArrayOf(-18f, 18f)) {
                    for (i in 0 until 5) {
                        val ang = i * PI * 2 / 5
                        paint.color = Color.rgb(255, 170, 210)
                        c.drawCircle(cx + fx * s + (cos(ang) * 4 * s).toFloat(), headCy - (faceH + 3) * s + (sin(ang) * 4 * s).toFloat(), 3.4f * s, paint)
                    }
                    paint.color = Color.rgb(255, 220, 90)
                    c.drawCircle(cx + fx * s, headCy - (faceH + 3) * s, 2.8f * s, paint)
                }
            }
            7 -> heart(c, cx + 20 * s, headCy - (faceH + 4) * s, 6.5f * s, Color.rgb(255, 105, 160))
            else -> { }
        }

        // ---------- Maquillage et visage ----------
        val eyeY = headCy - 3 * s
        val eyeDx = faceW * 0.46f * s
        val shadowC = SHADOW_COLORS[shadow.coerceIn(0, SHADOW_COLORS.size - 1)]
        if (shadow > 0) {
            for (side in intArrayOf(-1, 1)) {
                paint.color = Color.argb(105, Color.red(shadowC), Color.green(shadowC), Color.blue(shadowC))
                c.drawOval(RectF(cx + side * eyeDx - 8 * s, eyeY - 10 * s, cx + side * eyeDx + 8 * s, eyeY + 1 * s), paint)
                paint.color = Color.argb(70, 255, 255, 255)
                c.drawOval(RectF(cx + side * eyeDx - 5 * s, eyeY - 9 * s, cx + side * eyeDx + 2 * s, eyeY - 4 * s), paint)
            }
        }
        // sourcils
        val browLift = when (expr) { 3 -> -3f; 4 -> 1.5f; else -> 0f }
        paint.style = Paint.Style.STROKE; paint.strokeCap = Paint.Cap.ROUND
        paint.strokeWidth = when (brows) { 1 -> 3.4f; 3 -> 2f; else -> 2.7f } * s
        paint.color = Color.argb(205, Color.red(shade(hairC, 0.62f)), Color.green(shade(hairC, 0.62f)), Color.blue(shade(hairC, 0.62f)))
        for (side in intArrayOf(-1, 1)) {
            val bx = cx + side * eyeDx
            val p = Path()
            when (brows) {
                1 -> { p.moveTo(bx - 7 * s, eyeY - 11 * s + browLift * s); p.cubicTo(bx - 2 * s, eyeY - 14 * s + browLift * s, bx + 4 * s, eyeY - 14 * s + browLift * s, bx + 7 * s, eyeY - 11 * s + browLift * s) }
                2 -> { p.moveTo(bx - 7 * s, eyeY - 9 * s + browLift * s); p.lineTo(bx + 7 * s, eyeY - (if (side < 0) 13 else 10) * s + browLift * s) }
                3 -> { p.moveTo(bx - 6 * s, eyeY - 12 * s + browLift * s); p.cubicTo(bx, eyeY - 15 * s + browLift * s, bx + 4 * s, eyeY - 14 * s + browLift * s, bx + 7 * s, eyeY - 10 * s + browLift * s) }
                4 -> { p.moveTo(bx - 7 * s, eyeY - 13 * s + browLift * s); p.cubicTo(bx - 1 * s, eyeY - 10 * s + browLift * s, bx + 4 * s, eyeY - 10 * s + browLift * s, bx + 7 * s, eyeY - 13 * s + browLift * s) }
                else -> { p.moveTo(bx - 7 * s, eyeY - 10 * s + browLift * s); p.cubicTo(bx - 2 * s, eyeY - 13.5f * s + browLift * s, bx + 4 * s, eyeY - 13.5f * s + browLift * s, bx + 7 * s, eyeY - 10.5f * s + browLift * s) }
            }
            c.drawPath(p, paint)
        }
        paint.style = Paint.Style.FILL
        // yeux détaillés
        val iris = EYE_COLORS[eColor.coerceIn(0, EYE_COLORS.size - 1)]
        fun detailedEye(ex: Float, side: Int) {
            val ew = when (eStyle) { 4 -> 5.6f; 5 -> 6.4f; 6 -> 6.8f; else -> 6.1f } * s
            val eh = when (eStyle) { 4 -> 4.6f; 5 -> 5.2f; 6 -> 7f; else -> 6.2f } * s
            // blanc de l'œil en amande
            val white = Path()
            white.moveTo(ex - ew, eyeY)
            white.cubicTo(ex - ew * 0.45f, eyeY - eh, ex + ew * 0.45f, eyeY - eh, ex + ew, eyeY)
            white.cubicTo(ex + ew * 0.45f, eyeY + eh * 0.72f, ex - ew * 0.45f, eyeY + eh * 0.72f, ex - ew, eyeY)
            white.close()
            grad(c, white, ex - ew, eyeY - eh, ex + ew, eyeY + eh,
                intArrayOf(Color.WHITE, Color.rgb(255, 248, 250), Color.rgb(238, 220, 232)))
            // iris
            c.save(); c.clipPath(white)
            gradCircle(c, ex, eyeY - 0.5f * s, 4.6f * s,
                intArrayOf(blend(iris, Color.WHITE, 0.55f), iris, shade(iris, 0.5f)))
            paint.color = Color.rgb(28, 18, 38)
            c.drawCircle(ex, eyeY - 0.5f * s, 2.15f * s, paint)
            paint.color = Color.WHITE
            c.drawCircle(ex - 1.5f * s, eyeY - 2.6f * s, 1.45f * s, paint)
            c.drawCircle(ex + 1.7f * s, eyeY + 1.2f * s, 0.85f * s, paint)
            paint.color = Color.argb(150, 255, 190, 220)
            c.drawOval(RectF(ex - 3.6f * s, eyeY + 1.6f * s, ex + 3.6f * s, eyeY + 4.2f * s), paint)
            c.restore()
            // paupière supérieure et liner
            paint.style = Paint.Style.STROKE; paint.strokeCap = Paint.Cap.ROUND
            paint.strokeWidth = when (liner) { 0 -> 1.5f; 2 -> 3f; 3 -> 2.5f; else -> 2.1f } * s
            paint.color = when (liner) { 3 -> Color.rgb(190, 90, 170); 4 -> Color.rgb(90, 70, 160); else -> Color.rgb(48, 30, 55) }
            val lid = Path()
            lid.moveTo(ex - ew, eyeY)
            lid.cubicTo(ex - ew * 0.45f, eyeY - eh - 0.8f * s, ex + ew * 0.45f, eyeY - eh - 0.8f * s, ex + ew, eyeY)
            if (liner == 1 || liner == 2 || eStyle == 5) lid.lineTo(ex + side * (ew + 4 * s), eyeY - 3.5f * s)
            c.drawPath(lid, paint)
            // pli de paupière
            paint.strokeWidth = 1.1f * s; paint.color = Color.argb(90, 170, 110, 120)
            c.drawArc(RectF(ex - ew, eyeY - eh - 4 * s, ex + ew, eyeY + 2 * s), 205f, 130f, false, paint)
            // cils
            val lashCount = when (lashes) { 0 -> 0; 1 -> 3; 2 -> 5; 3 -> 7; else -> 5 }
            val lashLen = when (lashes) { 1 -> 2.6f; 2 -> 4f; 3 -> 5.4f; 4 -> 4.6f; else -> 0f } * s
            paint.strokeWidth = 1.5f * s; paint.color = Color.rgb(45, 28, 52)
            for (i in 0 until lashCount) {
                val t = if (lashCount == 1) 0.5f else i.toFloat() / (lashCount - 1)
                val lx = ex - ew + t * ew * 2
                val ly = eyeY - eh * (0.55f + 0.45f * sin(t * PI).toFloat())
                c.drawLine(lx, ly, lx + (t - 0.5f) * 4 * s + side * if (lashes == 4) 1.5f * s else 0f, ly - lashLen, paint)
            }
            paint.style = Paint.Style.FILL
        }
        fun happyEye(ex: Float) {
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 3.2f * s; paint.strokeCap = Paint.Cap.ROUND
            paint.color = Color.rgb(55, 34, 62)
            c.drawArc(RectF(ex - 6 * s, eyeY - 6 * s, ex + 6 * s, eyeY + 5 * s), 185f, 170f, false, paint)
            paint.style = Paint.Style.FILL
        }
        when {
            expr == 1 -> { happyEye(cx - eyeDx); happyEye(cx + eyeDx) }
            eStyle == 1 -> { happyEye(cx - eyeDx); happyEye(cx + eyeDx) }
            eStyle == 2 -> { star(c, cx - eyeDx, eyeY, 6.5f * s, iris); star(c, cx + eyeDx, eyeY, 6.5f * s, iris) }
            eStyle == 3 || expr == 5 -> { detailedEye(cx - eyeDx, -1); happyEye(cx + eyeDx) }
            else -> { detailedEye(cx - eyeDx, -1); detailedEye(cx + eyeDx, 1) }
        }
        // nez
        paint.style = Paint.Style.STROKE; paint.strokeCap = Paint.Cap.ROUND
        paint.strokeWidth = 1.6f * s; paint.color = Color.argb(150, 190, 120, 110)
        when (nose) {
            1 -> c.drawLine(cx + 1 * s, eyeY + 5 * s, cx - 1.5f * s, eyeY + 12 * s, paint)
            2 -> { c.drawArc(RectF(cx - 3.5f * s, eyeY + 7 * s, cx + 3.5f * s, eyeY + 14 * s), 20f, 140f, false, paint) }
            3 -> { c.drawLine(cx, eyeY + 4 * s, cx, eyeY + 11 * s, paint)
                   c.drawArc(RectF(cx - 3 * s, eyeY + 8 * s, cx + 3 * s, eyeY + 14 * s), 25f, 130f, false, paint) }
            else -> c.drawArc(RectF(cx - 2.5f * s, eyeY + 8 * s, cx + 3 * s, eyeY + 13.5f * s), 35f, 110f, false, paint)
        }
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(70, 255, 255, 255)
        c.drawOval(RectF(cx - 1.8f * s, eyeY + 3 * s, cx + 1.2f * s, eyeY + 11 * s), paint)
        // blush
        val blushColor = when (blush) {
            1 -> Color.argb(125, 255, 170, 130); 4 -> Color.argb(130, 255, 130, 110)
            5 -> Color.argb(115, 255, 190, 110); else -> Color.argb(140, 255, 140, 175)
        }
        when (blush) {
            3 -> { }
            2 -> { star(c, cx - 16 * s, eyeY + 10 * s, 4.2f * s, Color.rgb(255, 190, 70))
                   star(c, cx + 16 * s, eyeY + 10 * s, 4.2f * s, Color.rgb(255, 190, 70))
                   star(c, cx - 11 * s, eyeY + 14 * s, 2.6f * s, Color.rgb(255, 140, 200))
                   star(c, cx + 11 * s, eyeY + 14 * s, 2.6f * s, Color.rgb(255, 140, 200)) }
            6 -> { heart(c, cx - 16 * s, eyeY + 10 * s, 4.2f * s, Color.argb(190, 255, 120, 170))
                   heart(c, cx + 16 * s, eyeY + 10 * s, 4.2f * s, Color.argb(190, 255, 120, 170)) }
            else -> {
                paint.color = blushColor
                c.drawOval(RectF(cx - 21 * s, eyeY + 6 * s, cx - 9 * s, eyeY + 14 * s), paint)
                c.drawOval(RectF(cx + 9 * s, eyeY + 6 * s, cx + 21 * s, eyeY + 14 * s), paint)
                paint.color = Color.argb(65, 255, 255, 255)
                c.drawOval(RectF(cx - 18 * s, eyeY + 7 * s, cx - 12 * s, eyeY + 10 * s), paint)
                c.drawOval(RectF(cx + 12 * s, eyeY + 7 * s, cx + 18 * s, eyeY + 10 * s), paint)
            }
        }
        // marques
        when (mark) {
            1 -> { paint.color = Color.argb(190, 190, 120, 80)
                for (dx in floatArrayOf(-9f, -5f, -1f, 3f, 7f)) c.drawCircle(cx + dx * s, eyeY + 10 * s, 1.05f * s, paint)
                for (dx in floatArrayOf(-7f, 0f, 6f)) c.drawCircle(cx + dx * s, eyeY + 13 * s, 0.95f * s, paint) }
            2 -> { paint.color = Color.rgb(90, 55, 45); c.drawCircle(cx + 8 * s, eyeY + 16 * s, 1.5f * s, paint) }
            3 -> star(c, cx - 18 * s, eyeY + 4 * s, 3.8f * s, Color.rgb(255, 190, 40))
            4 -> { star(c, cx - 17 * s, eyeY + 5 * s, 3.4f * s, Color.rgb(255, 190, 40))
                   star(c, cx + 17 * s, eyeY + 5 * s, 3.4f * s, Color.rgb(255, 150, 210)) }
            5 -> { paint.color = Color.WHITE
                   c.drawCircle(cx - 15 * s, eyeY + 13 * s, 1.8f * s, paint)
                   c.drawCircle(cx + 15 * s, eyeY + 13 * s, 1.8f * s, paint)
                   c.drawCircle(cx, eyeY + 15 * s, 1.5f * s, paint) }
            6 -> { paint.color = Color.argb(190, 255, 170, 80)
                   c.drawCircle(cx - 16 * s, eyeY + 10 * s, 3.4f * s, paint)
                   paint.style = Paint.Style.STROKE; paint.strokeWidth = 1.4f * s
                   for (i in 0 until 8) {
                       val ang = i * PI / 4
                       c.drawLine(cx - 16 * s + (cos(ang) * 4.5f * s).toFloat(), eyeY + 10 * s + (sin(ang) * 4.5f * s).toFloat(),
                           cx - 16 * s + (cos(ang) * 6.5f * s).toFloat(), eyeY + 10 * s + (sin(ang) * 6.5f * s).toFloat(), paint)
                   }
                   paint.style = Paint.Style.FILL }
            else -> { }
        }
        // bouche / lèvres
        val lipC = LIP_COLORS[lip.coerceIn(0, LIP_COLORS.size - 1)]
        val mouthY = headCy + 19 * s
        val effectiveMouth = when (expr) { 1 -> 2; 3 -> 6; 4 -> 1; else -> mouth }
        when (effectiveMouth) {
            1 -> { paint.style = Paint.Style.STROKE; paint.strokeWidth = 3f * s; paint.strokeCap = Paint.Cap.ROUND
                paint.color = lipC
                c.drawArc(RectF(cx - 7 * s, mouthY - 7 * s, cx + 7 * s, mouthY + 5 * s), 18f, 144f, false, paint)
                paint.style = Paint.Style.FILL }
            2 -> { // grand sourire dents
                val p = Path()
                p.moveTo(cx - 8 * s, mouthY - 3 * s)
                p.cubicTo(cx - 4 * s, mouthY + 7 * s, cx + 4 * s, mouthY + 7 * s, cx + 8 * s, mouthY - 3 * s)
                p.cubicTo(cx + 3 * s, mouthY - 1 * s, cx - 3 * s, mouthY - 1 * s, cx - 8 * s, mouthY - 3 * s)
                p.close()
                grad(c, p, cx - 8 * s, mouthY - 3 * s, cx + 8 * s, mouthY + 7 * s,
                    intArrayOf(shade(lipC, 0.75f), lipC, blend(lipC, Color.WHITE, 0.25f)))
                paint.color = Color.WHITE
                c.drawRoundRect(RectF(cx - 5.5f * s, mouthY - 2.2f * s, cx + 5.5f * s, mouthY + 1.2f * s), 1.5f * s, 1.5f * s, paint)
            }
            3 -> heart(c, cx, mouthY, 5 * s, lipC)
            4 -> { // lèvres brillantes
                val p = Path()
                p.moveTo(cx - 8 * s, mouthY)
                p.cubicTo(cx - 4 * s, mouthY - 5 * s, cx - 1 * s, mouthY - 2 * s, cx, mouthY - 3.5f * s)
                p.cubicTo(cx + 1 * s, mouthY - 2 * s, cx + 4 * s, mouthY - 5 * s, cx + 8 * s, mouthY)
                p.cubicTo(cx + 4 * s, mouthY + 6 * s, cx - 4 * s, mouthY + 6 * s, cx - 8 * s, mouthY)
                p.close()
                grad(c, p, cx - 8 * s, mouthY - 5 * s, cx + 8 * s, mouthY + 6 * s,
                    intArrayOf(blend(lipC, Color.WHITE, 0.45f), lipC, shade(lipC, 0.78f)))
                paint.color = Color.argb(210, 255, 255, 255)
                c.drawOval(RectF(cx - 4 * s, mouthY + 1 * s, cx + 1 * s, mouthY + 3.4f * s), paint)
            }
            5 -> { // bouche chat
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 2.6f * s; paint.strokeCap = Paint.Cap.ROUND
                paint.color = lipC
                c.drawArc(RectF(cx - 7 * s, mouthY - 5 * s, cx, mouthY + 4 * s), 15f, 140f, false, paint)
                c.drawArc(RectF(cx, mouthY - 5 * s, cx + 7 * s, mouthY + 4 * s), 25f, 140f, false, paint)
                paint.style = Paint.Style.FILL
            }
            6 -> { gradCircle(c, cx, mouthY, 4.6f * s, intArrayOf(blend(lipC, Color.WHITE, 0.4f), lipC, shade(lipC, 0.65f))) }
            else -> { // petit o / lèvres douces
                val p = Path()
                p.moveTo(cx - 6.5f * s, mouthY)
                p.cubicTo(cx - 3 * s, mouthY - 4.5f * s, cx - 1 * s, mouthY - 1.5f * s, cx, mouthY - 3 * s)
                p.cubicTo(cx + 1 * s, mouthY - 1.5f * s, cx + 3 * s, mouthY - 4.5f * s, cx + 6.5f * s, mouthY)
                p.cubicTo(cx + 3 * s, mouthY + 5 * s, cx - 3 * s, mouthY + 5 * s, cx - 6.5f * s, mouthY)
                p.close()
                grad(c, p, cx - 6.5f * s, mouthY - 4.5f * s, cx + 6.5f * s, mouthY + 5 * s,
                    intArrayOf(blend(lipC, Color.WHITE, 0.4f), lipC, shade(lipC, 0.8f)))
                paint.color = Color.argb(190, 255, 255, 255)
                c.drawOval(RectF(cx - 3 * s, mouthY + 1.2f * s, cx + 0.5f * s, mouthY + 3.2f * s), paint)
            }
        }
        // Lumière de studio : reflet latéral doux
        if (light != 4) {
            val lc = when (light) { 1 -> Color.rgb(255, 220, 170); 2 -> Color.rgb(170, 220, 255); 3 -> Color.rgb(255, 170, 220); else -> Color.WHITE }
            paint.color = Color.argb(if (light == 0) 22 else 38, Color.red(lc), Color.green(lc), Color.blue(lc))
            c.drawOval(RectF(cx - 52 * s, y - 78 * s, cx + 6 * s, y + 96 * s), paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 2.2f * s
            paint.color = Color.argb(120, Color.red(lc), Color.green(lc), Color.blue(lc))
            c.drawArc(RectF(cx - faceW * s - 3 * s, headCy - (faceH + 6) * s, cx + faceW * s + 3 * s, headCy + faceH * s), 150f, 95f, false, paint)
            paint.style = Paint.Style.FILL
        }
        paint.shader = null
    }


    // ----- Idol 3D : paramètres du studio vers le maillage polygonal -----
    private fun idol3DParams(hair: Int, hStyle: Int, outfit: Int, skinIdx: Int, pose: Int, look: Int = -1): Idol3DParams {
        val o = OUTFITS[outfit.coerceIn(0, OUTFITS.size - 1)]
        val hairC = HAIR_COLORS[hair.coerceIn(0, HAIR_COLORS.size - 1)]
        val hairC2 = when (hair) {
            8 -> Color.rgb(179, 136, 255); 9 -> Color.rgb(255, 126, 182)
            10 -> Color.rgb(255, 105, 135); 11 -> Color.rgb(216, 196, 255)
            else -> blend(hairC, Color.WHITE, 0.28f)
        }
        fun pick(current: Int, size: Int, offset: Int = 0) =
            if (look < 0) current else (look + offset) % size
        return Idol3DParams(
            hairColor = hairC, hairColor2 = hairC2, hairStyle = hStyle,
            hairLength = pick(hairLength, HAIR_LENGTHS.size, 1),
            fringe = pick(fringeStyle, FRINGES.size, 2),
            accessory = pick(hairAccessory, HAIR_ACCESSORIES.size),
            skin = SKINS[skinIdx.coerceIn(0, SKINS.size - 1)],
            faceShape = pick(faceShape, FACE_SHAPES.size),
            eyeColor = EYE_COLORS[pick(eyeColor, EYE_COLORS.size)],
            lipColor = LIP_COLORS[pick(lipColor, LIP_NAMES.size)],
            blush = pick(blushStyle, BLUSH_STYLES.size),
            top = o.top, skirt = o.skirt, accent = o.accent,
            topStyle = pick(topStyle, TOP_STYLES.size),
            bottomStyle = pick(bottomStyle, BOTTOM_STYLES.size, 1),
            shoeStyle = pick(shoeStyle, SHOE_STYLES.size),
            jewelry = pick(jewelryStyle, JEWELRY_STYLES.size),
            micColor = MIC_COLORS[pick(micStyle, MIC_NAMES.size)],
            bagStyle = if (look < 0) bagStyle else 0,
            expression = pick(expression, EXPRESSIONS.size),
            pose = pose
        )
    }

    private fun drawPlayer3D(
        c: Canvas, cx: Float, groundY: Float, heightPx: Float, yaw: Float, pitch: Float,
        pose: Int, dancing: Boolean, hair: Int = hairColor, hStyle: Int = hairStyle,
        outfit: Int = outfitIdx, skinIdx: Int = skin, look: Int = -1, quality: Int = 1
    ) {
        val now = SystemClock.elapsedRealtime()
        idol3d.draw(c, cx, groundY, heightPx, yaw, pitch, now / 1000f, dancing,
            idol3DParams(hair, hStyle, outfit, skinIdx, pose, look), quality)
    }

    private fun currentIdol3DYaw(): Float {
        val now = SystemClock.elapsedRealtime()
        return idol3dYaw + if (idol3dAuto && !drag3d) (now % 360000) / 1400f else 0f
    }

    private fun burst(x: Float, y: Float, color: Int) {
        repeat(10) {
            particles.add(Particle(x, y, (Random.nextFloat() - 0.5f) * 7 * u(), -Random.nextFloat() * 6 * u() - 2 * u(), 1f, color, Random.nextBoolean()))
        }
    }
    private fun drawParticles(c: Canvas, dt: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.x += p.vx; p.y += p.vy; p.vy += 0.12f * u(); p.life -= dt * 1.4f
            if (p.life <= 0) { it.remove(); continue }
            val col = Color.argb((255 * p.life).toInt().coerceIn(0, 255), Color.red(p.color), Color.green(p.color), Color.blue(p.color))
            if (p.heart) heart(c, p.x, p.y, 7 * u() * p.life, col) else star(c, p.x, p.y, 8 * u() * p.life, col)
        }
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val now = SystemClock.elapsedRealtime()
        val dt = min(0.05f, (now - lastFrame) / 1000f)
        lastFrame = now
        buttons.clear()
        // Zone sûre : rien sous la barre de statut ni la barre de navigation
        val scaleY = if (height > 0) (height - insetTop - insetBottom) / height.toFloat() else 1f
        c.save()
        c.translate(0f, insetTop)
        c.scale(1f, scaleY.coerceIn(0.7f, 1f))
        try {
        when (screen) {
            Screen.TITLE -> drawTitle(c)
            Screen.CREATE -> drawCreate(c)
            Screen.HUB -> drawHub(c)
            Screen.STAGE_SELECT -> drawStageSelect(c)
            Screen.RHYTHM -> drawRhythm(c)
            Screen.RESULT -> drawResult(c)
            Screen.WARDROBE -> drawWardrobe(c)
            Screen.CARDS -> drawCards(c)
            Screen.QUESTS -> drawQuests(c)
            Screen.JUKEBOX -> drawJukebox(c)
            Screen.HELP -> drawHelp(c)
            Screen.MINIGAMES -> drawMinigames(c)
            Screen.MINI_PLAY -> drawMiniPlay(c)
            Screen.KARAOKE -> drawKaraoke(c)
            Screen.PHOTO -> drawPhoto(c)
            Screen.IDOL3D -> drawIdol3DStudio(c)
        }
        drawParticles(c, dt)
        // File d'attente : le message d'abord (OK), puis l'événement.
        // Avant, les deux ensemble bloquaient toute validation.
        if (popup != null) drawPopup(c)
        else if (pendingEvent >= 0) drawEvent(c)
        } catch (e: Exception) {
            // Ne jamais planter l'affichage : fond + message de secours
            try {
                background(c, Color.rgb(255, 183, 213), Color.rgb(179, 136, 255))
                textFit(c, "Oups, petit souci d'affichage 💗", width / 2f, height * 0.45f, width - 40 * u(), 20 * u(), Color.WHITE)
                btn(c, "back", width * 0.24f, height * 0.52f, width * 0.52f, 54 * u(), "Retour", Color.rgb(255, 105, 160))
            } catch (e2: Exception) { }
        }
        c.restore()
    }

    private fun header(c: Canvas, title: String, back: Boolean = true) {
        val w = width.toFloat()
        if (back) btn(c, "back", 14 * u(), 14 * u(), 52 * u(), 44 * u(), "‹", Color.WHITE, Color.rgb(62, 24, 92))
        textFit(c, title, w / 2 - 22 * u(), 46 * u(), w - 238 * u(), 25 * u(), Color.WHITE)
        // portefeuille
        rr(c, w - 128 * u(), 14 * u(), 114 * u(), 44 * u(), 22 * u(), Color.WHITE)
        textFit(c, "🪙 $coins", w - 71 * u(), 43 * u(), 104 * u(), 17 * u(), Color.rgb(120, 70, 0))
    }

    private fun drawTitle(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        background(c, Color.rgb(43, 16, 74), Color.rgb(122, 42, 110))
        val now = SystemClock.elapsedRealtime()
        val bounce = (sin(now / 280.0) * 6 * u()).toFloat()
        // scène
        paint.color = Color.argb(90, 255, 255, 255)
        c.drawOval(RectF(w * 0.08f, h * 0.52f, w * 0.92f, h * 0.66f), paint)
        drawIdol(c, w * 0.24f, h * 0.40f, u() * 0.85f, 4, 1, 1, 1, (now / 420 % 4).toInt(), -bounce, 0, 2, 0, 1, 0, 10)
        drawIdol(c, w * 0.76f, h * 0.40f, u() * 0.85f, 3, 3, 3, 2, ((now / 420 + 2) % 4).toInt(), bounce, 0, 3, 1, 1, 0, 11)
        drawPlayer3D(c, w * 0.50f, h * 0.635f, min(h * 0.36f, 258 * u()),
            (sin(now / 1600.0) * 0.55).toFloat(), 0.05f, (now / 420 % 4).toInt(), true,
            if (created) hairColor else 2, if (created) hairStyle else 0,
            if (created) outfitIdx else 0, if (created) skin else 0, quality = 2)
        textFit(c, "K-POP IDOL", w / 2, h * 0.13f, w - 30 * u(), 54 * u(), Color.WHITE)
        textFit(c, "★ Starlight Début ★", w / 2, h * 0.13f + 38 * u(), w - 40 * u(), 24 * u(), Color.rgb(255, 217, 61))
        textFit(c, "Crée ton idol, chante, danse, deviens une star !", w / 2, h * 0.13f + 68 * u(), w - 30 * u(), 16 * u(), Color.rgb(255, 220, 240), false)
        if (created) {
            btn(c, "continue", w * 0.16f, h * 0.68f, w * 0.68f, 62 * u(), "▶  CONTINUER", Color.rgb(255, 105, 160), Color.WHITE, "${STAGE_NAMES[nameIdx]} · Jour $day · $fans fans")
            btn(c, "newgame", w * 0.24f, h * 0.68f + 78 * u(), w * 0.52f, 50 * u(), "Nouvelle idol", Color.argb(140, 255, 255, 255), Color.rgb(110, 40, 120))
        } else {
            btn(c, "create", w * 0.16f, h * 0.68f, w * 0.68f, 62 * u(), "✨ CRÉER MON IDOL", Color.rgb(255, 105, 160))
        }
        btn(c, "help", w * 0.24f, h * 0.68f + 142 * u(), w * 0.52f, 50 * u(), "? Comment jouer", Color.argb(140, 255, 255, 255), Color.rgb(110, 40, 120))
        btn(c, "sound", w - 86 * u(), 16 * u(), 70 * u(), 44 * u(), if (soundOn) "♪ OUI" else "♪ NON", Color.argb(120, 255, 255, 255), Color.rgb(90, 40, 120))
        textFit(c, "🧊 v3.2.1 IDOLS 3D · tourne ton idol au doigt dans le studio · sans pub", w / 2, h - 18 * u(), w - 20 * u(), 13 * u(), Color.argb(200, 255, 255, 255), false)
    }

    private fun optionRow(c: Canvas, id: String, label: String, value: String, y: Float) {
        val w = width.toFloat()
        // Carte opaque : le fond étoilé ne traverse plus le texte (v3.1, lisibilité).
        paint.style = Paint.Style.FILL; paint.color = Color.argb(80, 40, 10, 70)
        c.drawRoundRect(RectF(16 * u(), y + 3 * u(), w - 16 * u(), y + 47 * u()), 15 * u(), 15 * u(), paint)
        rr(c, 16 * u(), y, w - 32 * u(), 44 * u(), 15 * u(), Color.WHITE)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 1.5f * u(); paint.color = Color.rgb(255, 190, 220)
        c.drawRoundRect(RectF(16 * u(), y, w - 16 * u(), y + 44 * u()), 15 * u(), 15 * u(), paint)
        paint.style = Paint.Style.FILL
        // Icône du réglage, dans une pastille colorée à gauche.
        val icon = when (id) {
            "name" -> "🎤"; "group" -> "👯"; "concept" -> "💡"; "preset" -> "👗"
            "expression" -> "😊"; "pose" -> "💃"; "aura" -> "✨"
            "faceshape" -> "🙂"; "skin" -> "🎨"; "finish" -> "✨"; "eyes" -> "👁"
            "eyec" -> "🌈"; "nose" -> "👃"; "mouth" -> "👄"
            "brows" -> "✏️"; "lashes" -> "👁"; "liner" -> "🖊️"; "shadow" -> "🎨"
            "blush" -> "🌸"; "lip" -> "💄"; "mark" -> "⭐"
            "hairc" -> "🎨"; "hairstyle" -> "💇"; "hairlen" -> "📏"; "hairtex" -> "🌀"
            "fringe" -> "✂️"; "hairacc" -> "🎀"; "hairshine" -> "✨"
            "outfit" -> "👗"; "top" -> "👚"; "bottom" -> "👖"; "shoes" -> "👠"
            "jewel" -> "💎"; "mic" -> "🎤"; "bag" -> "👜"
            "studiobg" -> "🖼️"; "studiolight" -> "💡"; "studiocam" -> "📷"
            "studioframe" -> "🔲"; "studiomood" -> "🎭"; "studiopart" -> "✨"
            "randomlook" -> "🎲"
            else -> "⭐"
        }
        val chipColors = intArrayOf(
            Color.rgb(255, 214, 232), Color.rgb(214, 230, 255), Color.rgb(220, 245, 220),
            Color.rgb(255, 240, 200), Color.rgb(235, 220, 255), Color.rgb(255, 225, 205)
        )
        paint.color = chipColors[(id.length + label.length) % chipColors.size]
        c.drawCircle(40 * u(), y + 22 * u(), 17 * u(), paint)
        textFit(c, icon, 40 * u(), y + 29 * u(), 30 * u(), 19 * u(), Color.rgb(70, 30, 100))
        // Libellé foncé et plus grand, à côté de l'icône.
        paint.typeface = Typeface.DEFAULT_BOLD; paint.textSize = 16 * u()
        var labelSize = 16 * u()
        while (paint.measureText(label) > w - 262 * u() && labelSize > 11 * u()) { labelSize -= 1f; paint.textSize = labelSize }
        text(c, label, 64 * u(), y + 28 * u(), labelSize, Color.rgb(62, 24, 92), true)
        btn(c, id + "-", w - 188 * u(), y + 5 * u(), 36 * u(), 34 * u(), "‹", Color.rgb(255, 105, 160))
        // Valeur dans une pastille rose pâle, texte foncé bien lisible.
        rr(c, w - 148 * u(), y + 6 * u(), 92 * u(), 32 * u(), 16 * u(), Color.rgb(255, 230, 242))
        textFit(c, value, w - 102 * u(), y + 28 * u(), 86 * u(), 15 * u(), Color.rgb(120, 25, 85))
        btn(c, id + "+", w - 52 * u(), y + 5 * u(), 36 * u(), 34 * u(), "›", Color.rgb(255, 105, 160))
    }

    private fun allowedOutfit(desired: Int): Int =
        if (desired in ownedOutfits) desired else ownedOutfits.minOrNull() ?: 0

    private fun applyPreset(idx: Int) {
        presetIdx = idx.coerceIn(0, 7)
        when (presetIdx) {
            0 -> { // Bonbon star
                hairColor = 2; hairStyle = 0; hairLength = 2; hairTexture = 1; fringeStyle = 0; hairAccessory = 1; hairShine = 2
                skin = 0; faceShape = 1; skinFinish = 1; eyeStyle = 0; eyeColor = 5; browStyle = 0; lashStyle = 2; linerStyle = 1
                shadowStyle = 1; blushStyle = 0; lipColor = 0; mouthStyle = 4; faceMark = 3; noseStyle = 0
                outfitIdx = allowedOutfit(0); topStyle = 0; bottomStyle = 1; shoeStyle = 0; jewelryStyle = 4; micStyle = 1; bagStyle = 1
                expression = 0; auraStyle = 1; studioBg = 0; studioLight = 3
            }
            1 -> { // Néon douce
                hairColor = 9; hairStyle = 4; hairLength = 2; hairTexture = 0; fringeStyle = 2; hairAccessory = 3; hairShine = 3
                skin = 1; faceShape = 3; skinFinish = 1; eyeStyle = 5; eyeColor = 2; browStyle = 2; lashStyle = 3; linerStyle = 2
                shadowStyle = 4; blushStyle = 4; lipColor = 3; mouthStyle = 1; faceMark = 0; noseStyle = 1
                outfitIdx = allowedOutfit(1); topStyle = 2; bottomStyle = 2; shoeStyle = 3; jewelryStyle = 5; micStyle = 2; bagStyle = 2
                expression = 2; auraStyle = 3; studioBg = 1; studioLight = 2
            }
            2 -> { // Cristal rêveuse
                hairColor = 11; hairStyle = 6; hairLength = 3; hairTexture = 1; fringeStyle = 1; hairAccessory = 4; hairShine = 3
                skin = 5; faceShape = 0; skinFinish = 3; eyeStyle = 6; eyeColor = 9; browStyle = 3; lashStyle = 2; linerStyle = 4
                shadowStyle = 3; blushStyle = 2; lipColor = 7; mouthStyle = 0; faceMark = 5; noseStyle = 0
                outfitIdx = allowedOutfit(1); topStyle = 3; bottomStyle = 4; shoeStyle = 2; jewelryStyle = 4; micStyle = 0; bagStyle = 4
                expression = 0; auraStyle = 4; studioBg = 4; studioLight = 0
            }
            3 -> { // Soleil rétro
                hairColor = 7; hairStyle = 2; hairLength = 1; hairTexture = 1; fringeStyle = 0; hairAccessory = 6; hairShine = 2
                skin = 2; faceShape = 2; skinFinish = 2; eyeStyle = 0; eyeColor = 7; browStyle = 1; lashStyle = 1; linerStyle = 0
                shadowStyle = 6; blushStyle = 5; lipColor = 2; mouthStyle = 2; faceMark = 1; noseStyle = 2
                outfitIdx = allowedOutfit(0); topStyle = 1; bottomStyle = 5; shoeStyle = 2; jewelryStyle = 1; micStyle = 3; bagStyle = 3
                expression = 1; auraStyle = 2; studioBg = 3; studioLight = 1
            }
            4 -> { // Lavande douce
                hairColor = 3; hairStyle = 3; hairLength = 1; hairTexture = 0; fringeStyle = 3; hairAccessory = 5; hairShine = 2
                skin = 0; faceShape = 0; skinFinish = 0; eyeStyle = 4; eyeColor = 3; browStyle = 4; lashStyle = 2; linerStyle = 3
                shadowStyle = 3; blushStyle = 1; lipColor = 5; mouthStyle = 5; faceMark = 2; noseStyle = 3
                outfitIdx = allowedOutfit(1); topStyle = 4; bottomStyle = 3; shoeStyle = 0; jewelryStyle = 2; micStyle = 0; bagStyle = 4
                expression = 0; auraStyle = 4; studioBg = 0; studioLight = 0
            }
            5 -> { // Menthe pop
                hairColor = 6; hairStyle = 1; hairLength = 2; hairTexture = 2; fringeStyle = 4; hairAccessory = 7; hairShine = 2
                skin = 3; faceShape = 1; skinFinish = 1; eyeStyle = 0; eyeColor = 4; browStyle = 0; lashStyle = 4; linerStyle = 1
                shadowStyle = 5; blushStyle = 6; lipColor = 4; mouthStyle = 2; faceMark = 4; noseStyle = 0
                outfitIdx = allowedOutfit(0); topStyle = 5; bottomStyle = 0; shoeStyle = 0; jewelryStyle = 3; micStyle = 4; bagStyle = 1
                expression = 5; auraStyle = 3; studioBg = 6; studioLight = 3
            }
            6 -> { // Nuit dorée
                hairColor = 0; hairStyle = 0; hairLength = 3; hairTexture = 0; fringeStyle = 1; hairAccessory = 2; hairShine = 3
                skin = 4; faceShape = 3; skinFinish = 1; eyeStyle = 5; eyeColor = 7; browStyle = 2; lashStyle = 3; linerStyle = 2
                shadowStyle = 6; blushStyle = 4; lipColor = 6; mouthStyle = 4; faceMark = 3; noseStyle = 1
                outfitIdx = allowedOutfit(1); topStyle = 2; bottomStyle = 4; shoeStyle = 5; jewelryStyle = 5; micStyle = 3; bagStyle = 0
                expression = 2; auraStyle = 2; studioBg = 4; studioLight = 1
            }
            else -> { // Arc-en-ciel
                hairColor = 8; hairStyle = 5; hairLength = 2; hairTexture = 1; fringeStyle = 4; hairAccessory = 3; hairShine = 3
                skin = 6; faceShape = 2; skinFinish = 3; eyeStyle = 6; eyeColor = 8; browStyle = 0; lashStyle = 3; linerStyle = 3
                shadowStyle = 7; blushStyle = 2; lipColor = 0; mouthStyle = 2; faceMark = 6; noseStyle = 2
                outfitIdx = allowedOutfit(0); topStyle = 5; bottomStyle = 1; shoeStyle = 3; jewelryStyle = 5; micStyle = 1; bagStyle = 2
                expression = 0; auraStyle = 1; studioBg = 6; studioLight = 3
            }
        }
        Sfx.sparkle()
    }

    private fun randomizeLook() {
        presetIdx = 8
        hairColor = Random.nextInt(HAIR_COLORS.size); hairStyle = Random.nextInt(HAIR_STYLES.size)
        hairLength = Random.nextInt(HAIR_LENGTHS.size); hairTexture = Random.nextInt(HAIR_TEXTURES.size)
        fringeStyle = Random.nextInt(FRINGES.size); hairAccessory = Random.nextInt(HAIR_ACCESSORIES.size)
        hairShine = Random.nextInt(HAIR_SHINES.size)
        skin = Random.nextInt(SKINS.size); faceShape = Random.nextInt(FACE_SHAPES.size)
        skinFinish = Random.nextInt(SKIN_FINISH.size); eyeStyle = Random.nextInt(EYE_STYLES.size)
        eyeColor = Random.nextInt(EYE_COLORS.size); browStyle = Random.nextInt(BROW_STYLES.size)
        lashStyle = Random.nextInt(LASH_STYLES.size); linerStyle = Random.nextInt(LINER_STYLES.size)
        shadowStyle = Random.nextInt(SHADOW_NAMES.size); blushStyle = Random.nextInt(BLUSH_STYLES.size)
        lipColor = Random.nextInt(LIP_NAMES.size); mouthStyle = Random.nextInt(MOUTH_STYLES.size)
        faceMark = Random.nextInt(FACE_MARKS.size); noseStyle = Random.nextInt(NOSE_STYLES.size)
        outfitIdx = allowedOutfit(ownedOutfits.randomOrNull() ?: 0)
        topStyle = Random.nextInt(TOP_STYLES.size); bottomStyle = Random.nextInt(BOTTOM_STYLES.size)
        shoeStyle = Random.nextInt(SHOE_STYLES.size); jewelryStyle = Random.nextInt(JEWELRY_STYLES.size)
        micStyle = Random.nextInt(MIC_NAMES.size); bagStyle = Random.nextInt(BAG_STYLES.size)
        expression = Random.nextInt(EXPRESSIONS.size); auraStyle = Random.nextInt(AURA_STYLES.size)
        studioBg = Random.nextInt(STUDIO_BGS.size); studioLight = Random.nextInt(STUDIO_LIGHTS.size)
        Sfx.sparkle()
    }

    private fun resetLook() {
        presetIdx = 8
        hairColor = 2; hairStyle = 0; hairLength = 1; hairTexture = 0; fringeStyle = 0; hairAccessory = 1; hairShine = 2
        skin = 0; faceShape = 0; skinFinish = 0; eyeStyle = 0; eyeColor = 0; browStyle = 0
        lashStyle = 2; linerStyle = 1; shadowStyle = 1; blushStyle = 0; lipColor = 0
        mouthStyle = 0; faceMark = 0; noseStyle = 0
        outfitIdx = allowedOutfit(0); topStyle = 0; bottomStyle = 0; shoeStyle = 0
        jewelryStyle = 1; micStyle = 0; bagStyle = 0; expression = 0; poseStyle = 0; auraStyle = 0
        studioBg = 0; studioLight = 0; studioCamera = 0; studioFrame = 0; studioMood = 0; studioParticles = 0
        Sfx.sparkle()
    }

    private fun drawCreate(c: Canvas) {
        val w = width.toFloat()
        // Fond du studio choisi
        val bgPair = when (studioBg) {
            1 -> Pair(Color.rgb(35, 18, 80), Color.rgb(120, 35, 130))
            2 -> Pair(Color.rgb(250, 248, 252), Color.rgb(225, 215, 240))
            3 -> Pair(Color.rgb(190, 240, 205), Color.rgb(255, 225, 190))
            4 -> Pair(Color.rgb(25, 25, 75), Color.rgb(90, 60, 150))
            5 -> Pair(Color.rgb(45, 30, 95), Color.rgb(180, 60, 140))
            6 -> Pair(Color.rgb(255, 190, 215), Color.rgb(170, 220, 255))
            else -> Pair(Color.rgb(255, 183, 213), Color.rgb(179, 136, 255))
        }
        background(c, bgPair.first, bgPair.second)
        val titles = listOf("Crée ton idol ✨", "Visage détaillé 🙂", "Maquillage 💄", "Cheveux 💇", "Style de scène 👗", "Studio photo 🎬")
        header(c, titles[createTab.coerceIn(0, 5)], true)
        val now = SystemClock.elapsedRealtime()
        // Panneau d'aperçu du studio
        val panel = RectF(16 * u(), 66 * u(), w - 16 * u(), 262 * u())
        gradRect(c, panel, 26 * u(), intArrayOf(Color.argb(215, 255, 255, 255), Color.argb(150, 255, 235, 248), Color.argb(185, 225, 205, 255)))
        c.save(); c.clipRect(panel)
        // décor selon le fond
        when (studioBg) {
            1, 5 -> { // néon : cercles et faisceaux
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 3 * u()
                paint.color = Color.argb(150, 255, 120, 200)
                c.drawCircle(w / 2, 170 * u(), 92 * u(), paint)
                paint.color = Color.argb(130, 120, 220, 255)
                c.drawCircle(w / 2, 170 * u(), 112 * u(), paint)
                paint.style = Paint.Style.FILL
                paint.color = Color.argb(42, 255, 255, 255)
                val beam = Path(); beam.moveTo(40 * u(), 66 * u()); beam.lineTo(110 * u(), 66 * u()); beam.lineTo(w / 2, 262 * u()); beam.close(); c.drawPath(beam, paint)
                val beam2 = Path(); beam2.moveTo(w - 110 * u(), 66 * u()); beam2.lineTo(w - 40 * u(), 66 * u()); beam2.lineTo(w / 2, 262 * u()); beam2.close(); c.drawPath(beam2, paint)
            }
            3 -> { // jardin pastel
                paint.color = Color.argb(120, 255, 255, 255)
                c.drawCircle(70 * u(), 105 * u(), 34 * u(), paint); c.drawCircle(w - 70 * u(), 95 * u(), 28 * u(), paint)
                for (i in 0 until 10) {
                    val fx = (36 + i * 36) * u(); val fy = 252 * u() + (i % 3) * 7 * u()
                    paint.color = if (i % 2 == 0) Color.rgb(255, 150, 200) else Color.rgb(255, 210, 90)
                    c.drawCircle(fx, fy, 6 * u(), paint)
                    paint.color = Color.WHITE; c.drawCircle(fx, fy, 2.5f * u(), paint)
                }
            }
            4 -> { // nuit étoilée
                paint.color = Color.argb(230, 255, 240, 190)
                c.drawCircle(w - 72 * u(), 104 * u(), 24 * u(), paint)
                paint.color = Color.argb(200, 90, 70, 160)
                c.drawCircle(w - 84 * u(), 96 * u(), 21 * u(), paint)
                for (i in 0 until 16) star(c, (34 + (i * 53) % 330) * u(), (82 + (i * 37) % 150) * u(), 3.5f * u(), Color.argb(210, 255, 255, 255))
            }
            6 -> { // arc-en-ciel
                val cols = intArrayOf(Color.rgb(255, 140, 170), Color.rgb(255, 200, 110), Color.rgb(255, 240, 140),
                    Color.rgb(150, 235, 180), Color.rgb(140, 210, 255), Color.rgb(200, 170, 255))
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 13 * u()
                for (i in cols.indices) {
                    paint.color = Color.argb(150, Color.red(cols[i]), Color.green(cols[i]), Color.blue(cols[i]))
                    c.drawArc(RectF(w / 2 - (128 - i * 13) * u(), 66 * u(), w / 2 + (128 - i * 13) * u(), 300 * u()), 180f, 180f, false, paint)
                }
                paint.style = Paint.Style.FILL
            }
            2 -> { // studio blanc : fond cyclo
                paint.color = Color.argb(90, 210, 200, 230)
                c.drawOval(RectF(30 * u(), 228 * u(), w - 30 * u(), 286 * u()), paint)
            }
            else -> {
                paint.color = Color.argb(80, 255, 255, 255)
                c.drawCircle(74 * u(), 112 * u(), 42 * u(), paint); c.drawCircle(w - 74 * u(), 112 * u(), 42 * u(), paint)
            }
        }
        // ambiance + particules
        if (studioMood == 1 || studioMood == 3) {
            for (i in 0 until 7) {
                val fx = (44 + i * 52) * u()
                paint.color = if (i % 2 == 0) Color.argb(170, 255, 150, 200) else Color.argb(170, 150, 220, 255)
                c.drawCircle(fx, 82 * u() + (i % 2) * 10 * u(), 5 * u(), paint)
            }
        }
        val particleCount = when (studioParticles) { 1 -> 22; 4 -> 0; else -> 10 }
        for (i in 0 until particleCount) {
            val px = (34 + (i * 67 + (now / 28).toInt()) % 332) * u()
            val py = (82 + (i * 43) % 176) * u()
            when (studioParticles) {
                2 -> heart(c, px, py, 5 * u(), Color.argb(150, 255, 120, 180))
                3 -> star(c, px, py, 5 * u(), Color.argb(170, 255, 215, 90))
                else -> star(c, px, py, 4 * u(), Color.argb(140, 255, 255, 255))
            }
        }
        // sol
        paint.color = Color.argb(105, 255, 255, 255)
        c.drawOval(RectF(w * 0.24f, 222 * u(), w * 0.76f, 260 * u()), paint)
        // caméra : plein pied, plan américain, portrait
        val idolScale = when (studioCamera) { 1 -> u() * 1.22f; 2 -> u() * 1.72f; else -> u() * 0.94f }
        val idolCy = when (studioCamera) { 1 -> 150 * u(); 2 -> 188 * u(); else -> 138 * u() }
        val previewPose = when (poseStyle) {
            2 -> 4; 3 -> 5; 4 -> 6; 5 -> 7
            else -> (now / 450 % 4).toInt()
        }
        if (preview3d) {
            val height3d = when (studioCamera) { 1 -> 226 * u(); 2 -> 318 * u(); else -> 190 * u() }
            val ground3d = when (studioCamera) { 1 -> 268 * u(); 2 -> 292 * u(); else -> 256 * u() }
            drawPlayer3D(c, w / 2, ground3d, height3d,
                idol3dYaw + (sin(now / 1800.0) * 0.38).toFloat(), idol3dPitch,
                previewPose, poseStyle == 0 || poseStyle == 1, quality = 2)
        } else {
            drawIdol(c, w / 2, idolCy, idolScale, hairColor, hairStyle, outfitIdx, skin, previewPose,
                (sin(now / 300.0) * 4 * u()).toFloat(), eyeStyle, eyeColor, blushStyle, mouthStyle, faceMark)
        }
        c.restore()
        btn(c, "preview3d", w - 104 * u(), 72 * u(), 80 * u(), 28 * u(),
            if (preview3d) "🧊 3D ⇄" else "🎨 2D ⇄", Color.rgb(122, 82, 200))
        if (preview3d && studioFrame != 1) textFit(c, "↔ glisse sur l'idol pour la tourner en 3D", w / 2, 254 * u(), w - 120 * u(), 12 * u(), Color.rgb(120, 60, 140), false)
        // cadre photocard
        if (studioFrame > 0) {
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 4 * u()
            paint.color = when (studioFrame) {
                2 -> Color.rgb(255, 205, 70); 3 -> Color.rgb(255, 120, 180); 4 -> Color.rgb(120, 220, 255)
                else -> Color.WHITE
            }
            c.drawRoundRect(panel, 26 * u(), 26 * u(), paint)
            paint.style = Paint.Style.FILL
            when (studioFrame) {
                2 -> { star(c, 34 * u(), 84 * u(), 9 * u(), Color.rgb(255, 205, 70)); star(c, w - 34 * u(), 84 * u(), 9 * u(), Color.rgb(255, 205, 70)) }
                3 -> { heart(c, 34 * u(), 84 * u(), 9 * u(), Color.rgb(255, 120, 180)); heart(c, w - 34 * u(), 84 * u(), 9 * u(), Color.rgb(255, 120, 180)) }
                1 -> textFit(c, "${STAGE_NAMES[nameIdx]} · ${GROUP_NAMES[groupIdx]}", w / 2, 252 * u(), w - 90 * u(), 15 * u(), Color.rgb(150, 40, 110))
                else -> { }
            }
        }
        rr(c, 24 * u(), 72 * u(), 112 * u(), 26 * u(), 13 * u(), Color.WHITE)
        textFit(c, "👗 " + LOOK_PRESETS[presetIdx], 80 * u(), 90 * u(), 104 * u(), 13 * u(), Color.rgb(120, 25, 85))
        // Onglets de création détaillée
        val tabIcons = listOf("👗", "🙂", "💄", "💇", "✨", "🎬")
        val tabLabels = listOf("Idol", "Visage", "Makeup", "Cheveux", "Style", "Studio")
        val tabW = (w - 32 * u() - 5 * 6 * u()) / 6
        for (i in tabLabels.indices) {
            val tx = 16 * u() + i * (tabW + 6 * u()); val ty = 268 * u()
            val tr = RectF(tx, ty, tx + tabW, ty + 42 * u())
            buttons.add(Btn("tab$i", tr))
            paint.style = Paint.Style.FILL
            paint.color = if (createTab == i) Color.rgb(255, 105, 160) else Color.WHITE
            c.drawRoundRect(tr, 14 * u(), 14 * u(), paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 1.5f * u()
            paint.color = if (createTab == i) Color.WHITE else Color.rgb(255, 190, 220)
            c.drawRoundRect(tr, 14 * u(), 14 * u(), paint)
            paint.style = Paint.Style.FILL
            textFit(c, tabIcons[i], tx + tabW / 2, ty + 20 * u(), tabW - 6 * u(), 17 * u(), Color.rgb(70, 30, 100))
            textFit(c, tabLabels[i], tx + tabW / 2, ty + 37 * u(), tabW - 4 * u(), 12 * u(),
                if (createTab == i) Color.WHITE else Color.rgb(62, 24, 92))
        }
        var y = 316 * u()
        fun row(id: String, label: String, value: String) { optionRow(c, id, label, value, y); y += 46 * u() }
        when (createTab) {
            1 -> {
                row("faceshape", "Forme du visage", FACE_SHAPES[faceShape])
                row("skin", "Peau", "Teinte ${skin + 1}")
                row("finish", "Finition peau", SKIN_FINISH[skinFinish])
                row("eyes", "Yeux", EYE_STYLES[eyeStyle])
                row("eyec", "Couleur des yeux", EYE_COLOR_NAMES[eyeColor])
                row("nose", "Nez", NOSE_STYLES[noseStyle])
                row("mouth", "Bouche", MOUTH_STYLES[mouthStyle])
            }
            2 -> {
                row("brows", "Sourcils", BROW_STYLES[browStyle])
                row("lashes", "Cils", LASH_STYLES[lashStyle])
                row("liner", "Eyeliner", LINER_STYLES[linerStyle])
                row("shadow", "Fard à paupières", SHADOW_NAMES[shadowStyle])
                row("blush", "Blush", BLUSH_STYLES[blushStyle])
                row("lip", "Lèvres", LIP_NAMES[lipColor])
                row("mark", "Marque", FACE_MARKS[faceMark])
            }
            3 -> {
                row("hairc", "Couleur", HAIR_NAMES[hairColor])
                row("hairstyle", "Coiffure", HAIR_STYLES[hairStyle])
                row("hairlen", "Longueur", HAIR_LENGTHS[hairLength])
                row("hairtex", "Texture", HAIR_TEXTURES[hairTexture])
                row("fringe", "Frange", FRINGES[fringeStyle])
                row("hairacc", "Accessoire", HAIR_ACCESSORIES[hairAccessory])
                row("hairshine", "Brillance", HAIR_SHINES[hairShine])
            }
            4 -> {
                row("outfit", "Tenue", OUTFITS[outfitIdx].name)
                row("top", "Haut", TOP_STYLES[topStyle])
                row("bottom", "Bas", BOTTOM_STYLES[bottomStyle])
                row("shoes", "Chaussures", SHOE_STYLES[shoeStyle])
                row("jewel", "Bijoux", JEWELRY_STYLES[jewelryStyle])
                row("mic", "Micro", MIC_NAMES[micStyle])
                row("bag", "Sac", BAG_STYLES[bagStyle])
            }
            5 -> {
                row("studiobg", "Fond", STUDIO_BGS[studioBg])
                row("studiolight", "Lumière", STUDIO_LIGHTS[studioLight])
                row("studiocam", "Caméra", STUDIO_CAMERAS[studioCamera])
                row("studioframe", "Cadre", STUDIO_FRAMES[studioFrame])
                row("studiomood", "Ambiance", STUDIO_MOODS[studioMood])
                row("studiopart", "Particules", STUDIO_PARTICLES[studioParticles])
                row("randomlook", "Look surprise", "🎲 Aléatoire")
            }
            else -> {
                row("name", "Nom de scène", STAGE_NAMES[nameIdx])
                row("group", "Groupe", GROUP_NAMES[groupIdx])
                row("concept", "Concept", CONCEPTS[conceptIdx])
                row("preset", "Look prêt", LOOK_PRESETS[presetIdx])
                row("expression", "Expression", EXPRESSIONS[expression])
                row("pose", "Pose aperçu", POSE_STYLES[poseStyle])
                row("aura", "Aura de scène", AURA_STYLES[auraStyle])
            }
        }
        val editing = (createReturn == Screen.WARDROBE || createReturn == Screen.IDOL3D) && created
        btn(c, "start", w * 0.16f, y + 2 * u(), w * 0.68f, 54 * u(), if (editing) "✓ VALIDER MON LOOK" else "🌟 COMMENCER L'AVENTURE", Color.rgb(255, 105, 160))
    }

    private fun statBar(c: Canvas, label: String, value: Int, x: Float, y: Float, w: Float, color: Int) {
        text(c, label, x, y + 13 * u(), 14 * u(), Color.rgb(90, 45, 120), true)
        rr(c, x + 78 * u(), y, w - 118 * u(), 14 * u(), 7 * u(), Color.argb(90, 160, 130, 200))
        rr(c, x + 78 * u(), y, (w - 118 * u()) * min(1f, value / 200f), 14 * u(), 7 * u(), color)
        text(c, "$value", x + w - 34 * u(), y + 13 * u(), 14 * u(), Color.rgb(90, 45, 120), true)
    }

    private fun drawHub(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        background(c, Color.rgb(255, 214, 232), Color.rgb(196, 181, 255))
        // carte idol
        rr(c, 16 * u(), 14 * u(), w - 32 * u(), 196 * u(), 24 * u(), Color.argb(215, 255, 255, 255))
        val now = SystemClock.elapsedRealtime()
        drawPlayer3D(c, 86 * u(), 162 * u(), 146 * u(), (sin(now / 1700.0) * 0.5).toFloat(), 0.04f,
            (now / 500 % 4).toInt(), true)
        btn(c, "idol3d", 24 * u(), 166 * u(), 124 * u(), 34 * u(), "🧊 IDOL 3D", Color.rgb(122, 82, 200))
        textFit(c, "${STAGE_NAMES[nameIdx]}  ·  ${GROUP_NAMES[groupIdx]}", w / 2 + 42 * u(), 44 * u(), w - 190 * u(), 21 * u(), Color.rgb(150, 40, 110))
        textFit(c, "${rank()} · Niv. ${level()}", w / 2 + 42 * u(), 70 * u(), w - 190 * u(), 15 * u(), Color.rgb(120, 80, 160), false)
        textFit(c, "Jour $day · ❤ $fans · 🪙 $coins · ⭐ $idolPoints pts", w / 2 + 42 * u(), 94 * u(), w - 190 * u(), 15 * u(), Color.rgb(120, 80, 160), false)
        // énergie + humeur
        text(c, "Énergie", 164 * u(), 122 * u(), 14 * u(), Color.rgb(90, 45, 120), true)
        for (i in 0 until 5) {
            heart(c, 238 * u() + i * 26 * u(), 116 * u(), 9 * u(), if (i < energy) Color.rgb(255, 105, 160) else Color.argb(70, 160, 130, 180))
        }
        text(c, "Humeur", 164 * u(), 148 * u(), 14 * u(), Color.rgb(90, 45, 120), true)
        rr(c, 238 * u(), 136 * u(), 110 * u(), 13 * u(), 7 * u(), Color.argb(90, 160, 130, 200))
        rr(c, 238 * u(), 136 * u(), 110 * u() * mood / 100f, 13 * u(), 7 * u(), Color.rgb(255, 193, 7))
        statBar(c, "🎤 Chant", vocal, 164 * u(), 158 * u(), w - 196 * u(), Color.rgb(255, 126, 182))
        statBar(c, "💃 Danse", dance, 164 * u(), 178 * u(), w - 196 * u(), Color.rgb(126, 200, 255))
        // les deux autres stats sous la carte, en ligne
        rr(c, 16 * u(), 218 * u(), w - 32 * u(), 44 * u(), 16 * u(), Color.argb(170, 255, 255, 255))
        statBar(c, "✨ Charme", charisma, 28 * u(), 226 * u(), w / 2 - 36 * u(), Color.rgb(179, 136, 255))
        statBar(c, "👗 Style", style, w / 2 + 8 * u(), 226 * u(), w / 2 - 36 * u(), Color.rgb(94, 234, 190))

        // grande scène
        btn(c, "stage", 16 * u(), 272 * u(), w - 32 * u(), 66 * u(), "🎤  MONTER SUR SCÈNE", Color.rgb(255, 105, 160), Color.WHITE, "Danse en rythme · 1 énergie")

        // activités du jour
        text(c, "Aujourd'hui, je m'entraîne…", 20 * u(), 368 * u(), 17 * u(), Color.rgb(90, 40, 120), true)
        val acts = listOf(
            Triple("act_vocal", "🎤 Chant", "+Chant"),
            Triple("act_dance", "💃 Danse", "+Danse"),
            Triple("act_style", "👗 Mode", "+Style"),
            Triple("act_fans", "💌 Fans", "+Charme"),
            Triple("act_social", "📱 Réseaux", "+Fans"),
            Triple("act_rest", "🧋 Pause", "+Humeur")
        )
        val bw = (w - 48 * u()) / 3
        acts.forEachIndexed { i, a ->
            val x = 16 * u() + (i % 3) * (bw + 8 * u())
            val y = 380 * u() + (i / 3) * 72 * u()
            btn(c, a.first, x, y, bw, 62 * u(), a.second, Color.argb(220, 255, 255, 255), Color.rgb(130, 50, 130), a.third)
        }
        // menu bas
        val menu = listOf(
            "wardrobe" to "👗 Tenues", "cards" to "🃏 Cartes", "quests" to "🎯 Missions",
            "jukebox" to "♪ Musiques", "sleep" to "🌙 Dormir", "title" to "⌂ Menu"
        )
        val mw = (w - 48 * u()) / 3
        menu.forEachIndexed { i, m ->
            val x = 16 * u() + (i % 3) * (mw + 8 * u())
            val y = 536 * u() + (i / 3) * 62 * u()
            btn(c, m.first, x, y, mw, 52 * u(), m.second, Color.rgb(122, 82, 200))
        }
        val thirdW = (w - 48 * u()) / 3
        val challenge = miniDefs()[dailyChallengeIdx()]
        btn(c, "minigames", 16 * u(), 662 * u(), thirdW, 56 * u(), "🎮 MINI-JEUX", Color.rgb(255, 170, 40), Color.WHITE,
            if (challengeDoneDay == day) "Défi du jour ✓ · série 🔥$miniStreak" else "Défi : ${challenge.icon} ${challenge.title}")
        btn(c, "karaoke", 24 * u() + thirdW, 662 * u(), thirdW, 56 * u(), "🎤 CHANTER", Color.rgb(255, 105, 160), Color.WHITE, "Filtre K-pop")
        btn(c, "photo", 32 * u() + thirdW * 2, 662 * u(), thirdW, 56 * u(), "📸 PHOTO IDOL", Color.rgb(122, 82, 200), Color.WHITE, "Selfie en star")
        if (energy == 0) {
            textFit(c, "Fatiguée ? Dors pour passer au jour suivant 🌙", w / 2, h - 14 * u(), w - 24 * u(), 14 * u(), Color.rgb(90, 40, 120))
        }
    }


    private fun drawIdol3DStudio(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        background(c, Color.rgb(43, 16, 74), Color.rgb(122, 42, 110))
        header(c, "Idol 3D 🧊")
        val now = SystemClock.elapsedRealtime()
        // Scène : anneaux néon et sol
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 3 * u()
        paint.color = Color.argb(150, 255, 120, 200)
        c.drawCircle(w / 2, h * 0.43f, w * 0.36f, paint)
        paint.color = Color.argb(120, 120, 220, 255)
        c.drawCircle(w / 2, h * 0.43f, w * 0.42f, paint)
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(70, 255, 255, 255)
        c.drawOval(RectF(w * 0.06f, h * 0.68f, w * 0.94f, h * 0.82f), paint)
        textFit(c, "${STAGE_NAMES[nameIdx]} · ${GROUP_NAMES[groupIdx]}", w / 2, 92 * u(), w - 60 * u(), 24 * u(), Color.WHITE)
        textFit(c, "Vraie 3D : glisse pour tourner, de face, de profil et de dos !", w / 2, 120 * u(), w - 36 * u(), 15 * u(), Color.rgb(255, 220, 240), false)
        val poses = intArrayOf(0, 4, 5, 6, 7, 8)
        val pose = poses[idol3dPoseIdx.coerceIn(0, poses.size - 1)]
        val ground = h * 0.775f
        if (idol3dGroup) {
            drawPlayer3D(c, w * 0.20f, ground, h * 0.40f * idol3dZoom, currentIdol3DYaw() + 0.45f, idol3dPitch,
                (now / 460 % 4).toInt(), idol3dDance, hair = 4, hStyle = 1, outfit = 1, skinIdx = 1, look = 10, quality = 1)
            drawPlayer3D(c, w * 0.80f, ground, h * 0.40f * idol3dZoom, currentIdol3DYaw() - 0.45f, idol3dPitch,
                ((now / 460 + 2) % 4).toInt(), idol3dDance, hair = 3, hStyle = 3, outfit = 3, skinIdx = 2, look = 11, quality = 1)
        }
        drawPlayer3D(c, w / 2, ground, h * 0.565f * idol3dZoom, currentIdol3DYaw(), idol3dPitch,
            pose, idol3dDance, quality = 2)
        val bw = (w - 48 * u()) / 3
        val poseLabels = listOf("Danse", "Cœur", "Salut", "Micro", "Confiance", "Repos")
        btn(c, "idol3d_auto", 16 * u(), h - 132 * u(), bw, 52 * u(),
            if (idol3dAuto) "↻ Tourne : OUI" else "↻ Tourne : NON", Color.rgb(122, 82, 200))
        btn(c, "idol3d_dance", 24 * u() + bw, h - 132 * u(), bw, 52 * u(),
            if (idol3dDance) "💃 Danse : OUI" else "💃 Danse : NON", Color.rgb(255, 105, 160))
        btn(c, "idol3d_pose", 32 * u() + bw * 2, h - 132 * u(), bw, 52 * u(),
            "Pose : ${poseLabels[idol3dPoseIdx.coerceIn(0, 5)]}", Color.rgb(255, 170, 40))
        btn(c, "idol3d_group", 16 * u(), h - 70 * u(), bw, 52 * u(),
            if (idol3dGroup) "👯 Groupe : OUI" else "👯 Groupe : NON", Color.rgb(94, 190, 160))
        btn(c, "idol3d_zoom-", 24 * u() + bw, h - 70 * u(), bw / 2 - 4 * u(), 52 * u(), "− Zoom", Color.WHITE, Color.rgb(90, 40, 120))
        btn(c, "idol3d_zoom+", 28 * u() + bw + bw / 2, h - 70 * u(), bw / 2 - 4 * u(), 52 * u(), "+ Zoom", Color.WHITE, Color.rgb(90, 40, 120))
        btn(c, "idol3d_look", 32 * u() + bw * 2, h - 70 * u(), bw, 52 * u(), "✨ Modifier look", Color.rgb(255, 126, 182))
    }

    private fun drawStageSelect(c: Canvas) {
        val w = width.toFloat()
        background(c, Color.rgb(43, 16, 74), Color.rgb(90, 30, 110))
        header(c, "Choisis ta chanson 🎵")
        var y = 84 * u()
        Songs.list.forEachIndexed { i, s ->
            val locked = fans < s.unlockFans
            rr(c, 16 * u(), y, w - 32 * u(), 108 * u(), 22 * u(), Color.argb(225, 255, 255, 255))
            paint.color = s.color
            c.drawCircle(58 * u(), y + 54 * u(), 34 * u(), paint)
            paint.color = Color.rgb(40, 25, 70)
            c.drawCircle(58 * u(), y + 54 * u(), 13 * u(), paint)
            paint.color = Color.WHITE
            c.drawCircle(58 * u(), y + 54 * u(), 5 * u(), paint)
            text(c, s.title, 108 * u(), y + 40 * u(), 21 * u(), Color.rgb(90, 35, 120), true)
            textFit(c, s.subtitle, 108 * u() + (w - 240 * u()) / 2, y + 64 * u(), w - 240 * u(), 14 * u(), Color.rgb(130, 100, 160), false)
            text(c, "${s.difficulty} · ${s.bpm} BPM" + if (bestScores[i] > 0) " · Record ${bestScores[i]}" else "", 108 * u(), y + 88 * u(), 14 * u(), Color.rgb(160, 90, 170), true)
            if (locked) {
                btn(c, "locked$i", w - 118 * u(), y + 30 * u(), 92 * u(), 48 * u(), "🔒 ${s.unlockFans}", Color.rgb(170, 160, 190))
            } else {
                btn(c, "play$i", w - 118 * u(), y + 30 * u(), 92 * u(), 48 * u(), "▶ GO", s.color)
            }
            y += 122 * u()
        }
        textFit(c, "Touche les notes quand elles arrivent sur les cœurs !", w / 2, y + 24 * u(), w - 30 * u(), 16 * u(), Color.rgb(255, 220, 240), false)
        textFit(c, "Énergie : $energy ❤ · une scène coûte 1 énergie", w / 2, y + 50 * u(), w - 30 * u(), 15 * u(), Color.rgb(255, 220, 240), false)
    }

    private fun startSong(i: Int) {
        if (energy <= 0) { popup = "Tu n'as plus d'énergie aujourd'hui. Dors pour récupérer 🌙"; return }
        energy -= 1
        songIdx = i
        val s = Songs.list[i]
        notes.clear()
        val secPerBeat = 60.0 / s.bpm
        val totalSteps = s.bars * 8
        var lastLane = -1
        for (step in 4 until totalSteps - 2) {
            val note = s.melody[step % s.melody.size]
            val density = when (i) { 0 -> step % 2 == 0; 1 -> step % 4 != 3; else -> true }
            if (note > 0 && density) {
                var lane = (note + step / 8) % 4
                if (lane == lastLane) lane = (lane + 1 + step % 3) % 4
                lastLane = lane
                notes.add(RNote(step * 0.5 * secPerBeat, lane))
            }
        }
        score = 0; combo = 0; maxCombo = 0; perfects = 0; goods = 0; misses = 0
        fever = 0f; feverOn = false; judgeText = ""; resultDone = false; poseLane = -1
        songStartMs = SystemClock.elapsedRealtime() + 1900
        music.volume = 1.0f
        if (soundOn) music.start(s, songStartMs, false)
        screen = Screen.RHYTHM
        save()
    }

    private fun songTime(): Double = (SystemClock.elapsedRealtime() - songStartMs) / 1000.0

    private fun tapLane(lane: Int) {
        if (screen != Screen.RHYTHM) return
        laneFlash[lane] = SystemClock.elapsedRealtime()
        val t = songTime()
        var best: RNote? = null; var bestDt = 1e9
        for (n in notes) {
            if (!n.judged && n.lane == lane) {
                val dt = abs(n.time - t)
                if (dt < bestDt) { bestDt = dt; best = n }
            }
        }
        val n = best
        if (n != null && bestDt <= 0.16) {
            n.judged = true; n.hit = true
            combo++; maxCombo = max(maxCombo, combo)
            poseLane = lane; poseAt = SystemClock.elapsedRealtime()
            val mult = if (feverOn) 2 else 1
            if (bestDt <= 0.075) {
                perfects++; score += 300 * mult; judgeText = "PARFAIT ✨"; judgeColor = Color.rgb(255, 217, 61)
                fever = min(1f, fever + 0.045f); Sfx.perfect()
            } else {
                goods++; score += 120 * mult; judgeText = "BIEN 💗"; judgeColor = Color.rgb(255, 150, 200)
                fever = min(1f, fever + 0.025f); Sfx.good()
            }
            judgeAt = SystemClock.elapsedRealtime()
            if (fever >= 1f && !feverOn) { feverOn = true; judgeText = "FIÈVRE x2 🔥"; Sfx.sparkle() }
            val laneW = width / 4f
            burst(laneW * lane + laneW / 2, height * 0.80f, Songs.list[songIdx].color)
            try {
                val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                vib.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE))
            } catch (e: Exception) { }
        }
    }

    private fun drawRhythm(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val s = Songs.list[songIdx]
        background(c, Color.rgb(30, 12, 58), Color.rgb(84, 26, 96))
        val t = songTime()
        val duration = s.bars * 4.0 * 60.0 / s.bpm
        // faisceaux de scène
        val now = SystemClock.elapsedRealtime()
        for (i in 0 until 5) {
            val ang = sin(now / 600.0 + i * 1.7) * 0.35
            val col = intArrayOf(Color.rgb(255,126,182), Color.rgb(126,200,255), Color.rgb(255,217,61), Color.rgb(179,136,255), Color.rgb(94,234,190))[i]
            paint.color = Color.argb(if (feverOn) 70 else 38, Color.red(col), Color.green(col), Color.blue(col))
            val p = Path()
            val sx = w * (0.1f + i * 0.2f)
            p.moveTo(sx, 0f)
            p.lineTo(sx + (ang * h).toFloat() - 40 * u(), h * 0.62f)
            p.lineTo(sx + (ang * h).toFloat() + 40 * u(), h * 0.62f)
            p.close(); c.drawPath(p, paint)
        }
        // idol qui danse + copines
        val beatPhase = if (t > 0) abs(sin(t * s.bpm / 60.0 * PI)).toFloat() else 0f
        val pose = if (now - poseAt < 260) poseLane else (now / 380 % 4).toInt()
        drawIdol(c, w * 0.16f, h * 0.13f, u() * 0.62f, 4, 1, 1, 1, (pose + 1) % 4, -beatPhase * 7 * u(), 0, 2, 0, 1, 0, 10)
        drawIdol(c, w * 0.84f, h * 0.13f, u() * 0.62f, 3, 3, 3, 2, (pose + 3) % 4, -beatPhase * 7 * u(), 0, 3, 1, 1, 0, 11)
        drawPlayer3D(c, w * 0.50f, h * 0.392f, min(h * 0.31f, 205 * u()),
            (sin(now / 900.0) * 0.42).toFloat(), 0.04f, pose, true, quality = 1)
        // public lightsticks
        for (i in 0 until 14) {
            val lx = w * (0.04f + i * 0.07f)
            val ly = h * 0.965f + (sin(now / 240.0 + i * 1.3) * 5 * u()).toFloat()
            paint.strokeWidth = 3 * u(); paint.style = Paint.Style.STROKE; paint.color = Color.argb(180, 255, 255, 255)
            c.drawLine(lx, ly + 22 * u(), lx, ly, paint)
            paint.style = Paint.Style.FILL
            star(c, lx, ly - 6 * u(), 8 * u(), intArrayOf(Color.rgb(255,126,182), Color.rgb(126,200,255), Color.rgb(255,217,61))[i % 3])
        }
        // HUD
        textFit(c, s.title, w / 2, 30 * u(), w - 120 * u(), 19 * u(), Color.WHITE)
        text(c, "Score $score", 16 * u(), 30 * u(), 17 * u(), Color.rgb(255, 217, 61), true)
        if (combo >= 2) textFit(c, "$combo COMBO", w / 2, h * 0.335f, w - 60 * u(), 30 * u(), if (feverOn) Color.rgb(255, 170, 60) else Color.WHITE)
        if (now - judgeAt < 650 && judgeText.isNotEmpty()) {
            textFit(c, judgeText, w / 2, h * 0.375f, w - 60 * u(), 24 * u(), judgeColor)
        }
        // jauge fièvre
        rr(c, 16 * u(), 42 * u(), w - 32 * u(), 10 * u(), 5 * u(), Color.argb(80, 255, 255, 255))
        rr(c, 16 * u(), 42 * u(), (w - 32 * u()) * fever, 10 * u(), 5 * u(), if (feverOn) Color.rgb(255, 140, 40) else Color.rgb(255, 126, 182))
        btn(c, "quitstage", w - 64 * u(), 58 * u(), 50 * u(), 40 * u(), "✕", Color.argb(110, 255, 255, 255), Color.rgb(90, 40, 120))

        // pistes
        val laneTop = h * 0.40f; val targetY = h * 0.80f; val laneW = w / 4f
        val laneColors = intArrayOf(Color.rgb(255,126,182), Color.rgb(126,200,255), Color.rgb(94,234,190), Color.rgb(255,217,61))
        for (lane in 0 until 4) {
            val x = lane * laneW
            paint.color = Color.argb(if (now - laneFlash[lane] < 140) 90 else 34, Color.red(laneColors[lane]), Color.green(laneColors[lane]), Color.blue(laneColors[lane]))
            c.drawRect(x + 3 * u(), laneTop, x + laneW - 3 * u(), h * 0.93f, paint)
            // cible cœur
            val pulse = 1f + beatPhase * 0.15f
            heart(c, x + laneW / 2, targetY, 20 * u() * pulse, laneColors[lane])
            heart(c, x + laneW / 2, targetY, 11 * u() * pulse, Color.WHITE)
            buttons.add(Btn("lane$lane", RectF(x, laneTop, x + laneW, h * 0.95f)))
        }
        // notes
        val approach = 1.55
        for (n in notes) {
            if (n.judged) continue
            val dtNote = n.time - t
            if (dtNote < -0.16) {
                n.judged = true; misses++; combo = 0; fever = max(0f, fever - 0.12f)
                if (fever < 0.35f) feverOn = false
                judgeText = "Raté…"; judgeColor = Color.rgb(200, 190, 220); judgeAt = now
                continue
            }
            if (dtNote > approach) continue
            val frac = 1f - (dtNote / approach).toFloat()
            val y = laneTop + frac * (targetY - laneTop)
            val x = n.lane * laneW + laneW / 2
            val sz = (13 + frac * 11) * u()
            paint.color = Color.argb(90, 255, 255, 255)
            c.drawCircle(x, y, sz * 1.25f, paint)
            heart(c, x, y, sz, laneColors[n.lane])
            star(c, x, y - sz * 0.1f, sz * 0.42f, Color.WHITE)
        }
        // compte à rebours / progression
        if (t < 0) {
            val count = ceilCount(-t)
            textFit(c, count, w / 2, h * 0.60f, w - 80 * u(), 64 * u(), Color.WHITE)
        } else {
            rr(c, 16 * u(), h * 0.935f, w - 32 * u(), 7 * u(), 4 * u(), Color.argb(70, 255, 255, 255))
            rr(c, 16 * u(), h * 0.935f, (w - 32 * u()) * min(1f, (t / duration).toFloat()), 7 * u(), 4 * u(), s.color)
        }
        if (t > duration + 0.8 && !resultDone) finishSong()
    }

    private fun ceilCount(v: Double): String = when {
        v > 1.2 -> "3"
        v > 0.6 -> "2"
        v > 0.05 -> "1"
        else -> "GO !"
    }

    private fun finishSong() {
        resultDone = true
        music.stop()
        plays++
        val total = max(1, perfects + goods + misses)
        val ratio = (perfects * 1.0 + goods * 0.55) / total
        resultGrade = when {
            ratio >= 0.92 -> "S 👑"; ratio >= 0.80 -> "A 🌟"; ratio >= 0.62 -> "B ✨"; ratio >= 0.42 -> "C 💗"; else -> "D 🌱"
        }
        val statBonus = (vocal + dance + charisma + style) / 8
        resultCoins = 40 + (ratio * 160).toInt() + songIdx * 30
        resultFans = ((ratio * ratio) * (220 + songIdx * 260) + statBonus * ratio).toInt().coerceAtLeast(5)
        coins += resultCoins; fans += resultFans; xp += 25 + songIdx * 15
        mood = min(100, mood + 8)
        if (score > bestScores[songIdx]) bestScores[songIdx] = score
        screen = Screen.RESULT
        Sfx.sparkle(); Sfx.coin()
        save()
    }

    private fun drawResult(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        background(c, Color.rgb(255, 183, 213), Color.rgb(150, 110, 230))
        val now = SystemClock.elapsedRealtime()
        if (now % 900 < 30) burst(w * (0.2f + Random.nextFloat() * 0.6f), h * 0.30f, Color.rgb(255, 217, 61))
        rr(c, 24 * u(), 60 * u(), w - 48 * u(), h * 0.62f, 28 * u(), Color.argb(232, 255, 255, 255))
        textFit(c, "Bravo ${STAGE_NAMES[nameIdx]} ! 🎉", w / 2, 112 * u(), w - 80 * u(), 30 * u(), Color.rgb(200, 60, 140))
        drawPlayer3D(c, w / 2, 288 * u(), 202 * u(), (sin(now / 1200.0) * 0.65).toFloat(), 0.04f,
            (now / 400 % 4).toInt(), true, quality = 2)
        textFit(c, "Note : $resultGrade", w / 2, 300 * u(), w - 80 * u(), 34 * u(), Color.rgb(255, 150, 30))
        textFit(c, "Score $score · Combo max $maxCombo", w / 2, 340 * u(), w - 70 * u(), 19 * u(), Color.rgb(90, 45, 120))
        textFit(c, "Parfaits $perfects · Biens $goods · Ratés $misses", w / 2, 368 * u(), w - 70 * u(), 16 * u(), Color.rgb(130, 90, 160), false)
        textFit(c, "+$resultFans fans ❤    +$resultCoins pièces 🪙", w / 2, 404 * u(), w - 70 * u(), 20 * u(), Color.rgb(200, 60, 140))
        textFit(c, rank(), w / 2, 436 * u(), w - 70 * u(), 17 * u(), Color.rgb(120, 80, 160), false)
        btn(c, "again", w * 0.16f, h * 0.72f, w * 0.68f, 58 * u(), "↻ REJOUER", Color.rgb(255, 105, 160))
        btn(c, "hub", w * 0.16f, h * 0.72f + 72 * u(), w * 0.68f, 54 * u(), "Retour au studio", Color.rgb(122, 82, 200))
    }

    private fun drawWardrobe(c: Canvas) {
        val w = width.toFloat()
        background(c, Color.rgb(255, 214, 232), Color.rgb(186, 200, 255))
        header(c, "Garde-robe 👗")
        val now = SystemClock.elapsedRealtime()
        rr(c, 16 * u(), 72 * u(), w - 32 * u(), 178 * u(), 24 * u(), Color.argb(220, 255, 255, 255))
        drawPlayer3D(c, w / 2, 230 * u(), 152 * u(), (sin(now / 1500.0) * 0.55).toFloat(), 0.04f,
            (now / 500 % 4).toInt(), true)
        btn(c, "idol3d", w - 104 * u(), 80 * u(), 80 * u(), 30 * u(), "🧊 3D", Color.rgb(122, 82, 200))
        textFit(c, OUTFITS[outfitIdx].name, w / 2, 238 * u(), w - 80 * u(), 18 * u(), Color.rgb(150, 40, 110))
        // couleurs de cheveux
        text(c, "Cheveux", 20 * u(), 282 * u(), 16 * u(), Color.rgb(90, 40, 120), true)
        HAIR_COLORS.forEachIndexed { i, col ->
            val slot = (w - 40 * u()) / HAIR_COLORS.size
            val x = 20 * u() + i * slot
            paint.color = col
            c.drawCircle(x + slot / 2, 312 * u(), 12.5f * u(), paint)
            if (i == hairColor) {
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 3.5f * u(); paint.color = Color.WHITE
                c.drawCircle(x + slot / 2, 312 * u(), 15.5f * u(), paint)
                paint.style = Paint.Style.FILL
            }
            buttons.add(Btn("hair$i", RectF(x, 288 * u(), x + slot, 336 * u())))
        }
        btn(c, "hairstyle+", 20 * u(), 344 * u(), (w - 48 * u()) / 2, 48 * u(), "Coiffure : ${HAIR_STYLES[hairStyle]}  ›", Color.rgb(179, 136, 255))
        btn(c, "face", 28 * u() + (w - 48 * u()) / 2, 344 * u(), (w - 48 * u()) / 2, 48 * u(), "✨ Studio look  ›", Color.rgb(255, 126, 182))
        // tenues
        val bw = (w - 48 * u()) / 2
        OUTFITS.forEachIndexed { i, o ->
            val x = 16 * u() + (i % 2) * (bw + 16 * u())
            val y = 406 * u() + (i / 2) * 66 * u()
            val owned = ownedOutfits.contains(i)
            val label = when {
                i == outfitIdx -> "✓ ${o.name}"
                owned -> o.name
                else -> "${o.name} · 🪙${o.price}"
            }
            val lum = 0.299 * Color.red(o.top) + 0.587 * Color.green(o.top) + 0.114 * Color.blue(o.top)
            btn(c, "outfit$i", x, y, bw, 56 * u(), label, if (i == outfitIdx) Color.rgb(255, 105, 160) else o.top, if (i == outfitIdx || lum < 110) Color.WHITE else Color.rgb(70, 35, 100))
        }
    }

    private fun rarityColor(r: String): Int = when (r) {
        "Légendaire" -> Color.rgb(255, 180, 20)
        "Épique" -> Color.rgb(179, 136, 255)
        "Rare" -> Color.rgb(90, 170, 255)
        else -> Color.rgb(255, 150, 200)
    }

    private fun drawPhotocard(c: Canvas, x: Float, y: Float, w: Float, h: Float, idx: Int, owned: Boolean) {
        val def = CARDS[idx]
        rr(c, x, y, w, h, 14 * u(), Color.WHITE)
        rr(c, x + 4 * u(), y + 4 * u(), w - 8 * u(), h - 8 * u(), 11 * u(), if (owned) Color.rgb(255, 235, 246) else Color.rgb(225, 220, 235))
        if (owned) {
            drawIdol(c, x + w / 2, y + h * 0.30f, u() * (w / 150f), def.hair, def.style, def.outfit, def.skin, idx % 4, 0f, idx % EYE_STYLES.size, idx % EYE_COLORS.size, idx % BLUSH_STYLES.size, idx % MOUTH_STYLES.size, idx % FACE_MARKS.size, idx)
            textFit(c, def.member, x + w / 2, y + h - 30 * u(), w - 10 * u(), 16 * u(), Color.rgb(120, 45, 120))
            textFit(c, def.role, x + w / 2, y + h - 12 * u(), w - 10 * u(), 12 * u(), Color.rgb(150, 110, 170), false)
            star(c, x + w - 14 * u(), y + 16 * u(), 9 * u(), rarityColor(def.rarity))
            if (cardCounts[idx] > 1) text(c, "x${cardCounts[idx]}", x + 8 * u(), y + 20 * u(), 14 * u(), Color.rgb(200, 60, 140), true)
        } else {
            textFit(c, "?", x + w / 2, y + h * 0.55f, w - 16 * u(), 44 * u(), Color.rgb(170, 155, 195))
            textFit(c, def.rarity, x + w / 2, y + h - 14 * u(), w - 10 * u(), 12 * u(), rarityColor(def.rarity))
        }
    }

    private fun drawCards(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        background(c, Color.rgb(64, 28, 96), Color.rgb(140, 60, 130))
        header(c, "Photocards 🃏")
        val ownedCount = cardCounts.count { it > 0 }
        textFit(c, "Collection : $ownedCount / ${CARDS.size} cartes", w / 2, 84 * u(), w - 40 * u(), 17 * u(), Color.rgb(255, 220, 240))
        val cols = 4
        val cw = (w - 68 * u()) / cols
        val ch = cw * 1.42f
        CARDS.forEachIndexed { i, _ ->
            val x = 16 * u() + (i % cols) * (cw + 12 * u())
            val y = 98 * u() + (i / cols) * (ch + 12 * u())
            drawPhotocard(c, x, y, cw, ch, i, cardCounts[i] > 0)
        }
        btn(c, "pull", w * 0.14f, h - 92 * u(), w * 0.72f, 60 * u(), "✨ OUVRIR UN PAQUET · 🪙80", Color.rgb(255, 105, 160))
    }

    private data class Quest(val label: String, val target: Int, val reward: Int, val progress: () -> Int)
    private fun quests(): List<Quest> = listOf(
        Quest("Monter sur scène 1 fois", 1, 80) { plays },
        Quest("Monter sur scène 10 fois", 10, 300) { plays },
        Quest("Atteindre 600 fans (débuts !)", 600, 200) { fans },
        Quest("Atteindre 3 500 fans", 3500, 600) { fans },
        Quest("Atteindre 15 000 fans", 15000, 1500) { fans },
        Quest("S'entraîner 15 fois", 15, 250) { activities },
        Quest("Ouvrir 5 paquets de cartes", 5, 250) { pulls },
        Quest("Collectionner 8 photocards", 8, 800) { cardCounts.count { it > 0 } },
        Quest("Posséder 4 tenues", 4, 500) { ownedOutfits.size },
        Quest("Jouer jusqu'au jour 7", 7, 400) { day },
        Quest("Jouer 10 mini-jeux", 10, 250) { miniPlays },
        Quest("Gagner 3 mini-jeux", 3, 400) { miniWins },
        Quest("Réussir 30 questions 🎓", 30, 350) { mathRightTotal },
        Quest("Trouver 20 capitales 🌍", 20, 350) { tourRightTotal },
        Quest("Gagner 500 points d'idol ⭐", 500, 400) { idolPoints },
        Quest("Enchaîner 3 victoires mini-jeux 🔥", 3, 450) { miniBestStreak },
        Quest("Réussir 3 défis du jour 🎮", 3, 600) { miniChallenges },
        Quest("Amitié du groupe niveau 30 💗", 30, 500) { groupBond }
    )

    private fun drawQuests(c: Canvas) {
        val w = width.toFloat()
        background(c, Color.rgb(255, 232, 214), Color.rgb(196, 181, 255))
        header(c, "Missions 🎯")
        var y = 78 * u()
        quests().forEachIndexed { i, q ->
            val prog = min(q.progress(), q.target)
            val done = q.progress() >= q.target
            val claimed = claimedQuests.contains(i)
            rr(c, 16 * u(), y, w - 32 * u(), 36 * u(), 15 * u(), Color.argb(225, 255, 255, 255))
            textFit(c, q.label, 28 * u() + (w - 190 * u()) / 2, y + 16 * u(), w - 190 * u(), 14 * u(), Color.rgb(90, 45, 120))
            rr(c, 28 * u(), y + 22 * u(), w - 190 * u(), 7 * u(), 4 * u(), Color.argb(80, 160, 130, 200))
            rr(c, 28 * u(), y + 22 * u(), (w - 190 * u()) * prog / q.target.toFloat(), 7 * u(), 4 * u(), Color.rgb(255, 126, 182))
            when {
                claimed -> textFit(c, "✓ Fait", w - 70 * u(), y + 24 * u(), 96 * u(), 15 * u(), Color.rgb(90, 170, 110))
                done -> btn(c, "quest$i", w - 122 * u(), y + 2 * u(), 96 * u(), 32 * u(), "🪙${q.reward}", Color.rgb(255, 170, 40))
                else -> textFit(c, "🪙${q.reward}", w - 70 * u(), y + 24 * u(), 96 * u(), 15 * u(), Color.rgb(170, 140, 190))
            }
            y += 39 * u()
        }
    }

    private fun drawJukebox(c: Canvas) {
        val w = width.toFloat()
        background(c, Color.rgb(30, 20, 70), Color.rgb(100, 40, 110))
        header(c, "Mes musiques ♪")
        textFit(c, "Des chansons originales, rien que pour toi", w / 2, 84 * u(), w - 40 * u(), 15 * u(), Color.rgb(255, 220, 240), false)
        var y = 104 * u()
        Songs.list.forEachIndexed { i, s ->
            val locked = fans < s.unlockFans
            rr(c, 16 * u(), y, w - 32 * u(), 96 * u(), 20 * u(), Color.argb(225, 255, 255, 255))
            paint.color = s.color
            c.drawCircle(56 * u(), y + 48 * u(), 30 * u(), paint)
            textFit(c, if (jukeboxSong == i) "⏸" else "▶", 56 * u(), y + 57 * u(), 44 * u(), 24 * u(), Color.WHITE)
            buttons.add(Btn("juke$i", RectF(20 * u(), y + 8 * u(), 96 * u(), y + 88 * u())))
            text(c, s.title, 102 * u(), y + 38 * u(), 20 * u(), Color.rgb(90, 35, 120), true)
            textFit(c, if (locked) "🔒 Débloquée à ${s.unlockFans} fans" else s.subtitle, 102 * u() + (w - 220 * u()) / 2, y + 64 * u(), w - 220 * u(), 14 * u(), Color.rgb(130, 100, 160), false)
            y += 110 * u()
        }
        btn(c, "sound", w * 0.24f, y + 8 * u(), w * 0.52f, 52 * u(), if (soundOn) "♪ Son : OUI" else "♪ Son : NON", Color.rgb(122, 82, 200))
    }

    private fun drawHelp(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        background(c, Color.rgb(255, 214, 232), Color.rgb(196, 181, 255))
        header(c, "Comment jouer ?")
        rr(c, 20 * u(), 80 * u(), w - 40 * u(), h - 190 * u(), 24 * u(), Color.argb(235, 255, 255, 255))
        var y = 126 * u()
        val lines = listOf(
            "🌱 Tu commences stagiaire dans une agence K-pop.",
            "🎤 Chaque jour, utilise ton énergie : cours de chant, danse, mode, fans… tes stats montent !",
            "🎵 Sur scène, touche les cœurs quand les notes arrivent dessus. Enchaîne les combos pour la FIÈVRE x2 !",
            "❤ Plus tu chantes bien, plus tu gagnes de fans. Débloque de nouvelles chansons et deviens une star.",
            "👗 Achète des tenues, collectionne les photocards de tes copines du groupe.",
            "🌙 Quand tu es fatiguée, dors : un nouveau jour commence, avec parfois une surprise !",
            "🎮 Mini-jeux connectés : 10 jeux gratuits avec une copine qui t'encourage (touche-la !). Chaque partie donne points d'idol, pièces, fans, XP, une stat (Chant, Danse, Charme ou Style) et de l'amitié du groupe 💗. Enchaîne les victoires pour la série 🔥, relève le défi du jour 🏆 pour un gros bonus, puis passe au jeu suivant avec Suivant ▶.",
            "🎓 École des stars (maths ×+−÷, culture générale) et 🌍 Tournée mondiale (capitales vues puis cachées) rendent ton idol intelligente et voyageuse, avec astuces et anecdotes.",
            "🎤 Dans Chanter, chante les paroles faciles sur l'instrumental : le filtre K-pop Star garde ta vraie voix, la recale juste sur la chanson et ajoute les harmonies du groupe. Écoute la chanson jusqu'au bout : Muse juge alors ton niveau. Ta voix reste dans le téléphone. Casque conseillé !",
            "📸 Dans Photo Idol, prends ou choisis un selfie : filtre beauté, fond de scène, accessoire et photocard, tout reste dans le téléphone.",
            "💗 Ici, pas de méchants : que de la musique, de l'amitié et des paillettes."
        )
        for (line in lines) {
            y = wrap(c, line, w / 2, y, w - 84 * u(), 17 * u(), Color.rgb(90, 45, 120)) + 16 * u()
        }
        btn(c, "back", w * 0.24f, h - 88 * u(), w * 0.52f, 54 * u(), "J'ai compris !", Color.rgb(255, 105, 160))
    }

    private fun drawPopup(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        paint.color = Color.argb(150, 40, 15, 70)
        c.drawRect(0f, 0f, w, h, paint)
        if (popupCard >= 0) {
            // Hauteur calculée depuis le texte réel : rien ne chevauche le bouton.
            val textW = w - 64 * u()
            var size = 17 * u()
            var lines = wrapLines(popup ?: "", textW, size)
            while (lines.size > 4 && size > 13 * u()) { size -= 1 * u(); lines = wrapLines(popup ?: "", textW, size) }
            val textH = lines.size * size * 1.35f
            val btnH = 58 * u()
            val fixed = 44 * u() + textH + 20 * u() + btnH + 36 * u()
            var cw = w * 0.52f
            var ch = cw * 1.42f
            val maxCh = (h - fixed - 32 * u()).coerceAtLeast(150 * u())
            if (ch > maxCh) { ch = maxCh; cw = ch / 1.42f }
            val total = ch + fixed
            var y = ((h - total) / 2).coerceAtLeast(16 * u())
            drawPhotocard(c, w / 2 - cw / 2, y, cw, ch, popupCard, true)
            y += ch + 38 * u()
            textFit(c, "${CARDS[popupCard].rarity} !", w / 2, y, w - 60 * u(), 26 * u(), rarityColor(CARDS[popupCard].rarity))
            y = drawLines(c, lines, w / 2, y + 34 * u(), size, Color.WHITE)
            btn(c, "popok", w * 0.24f, y + 14 * u(), w * 0.52f, btnH, "Super ! 💗", Color.rgb(255, 105, 160))
        } else {
            val cardW = w - 52 * u()
            val textW = cardW - 52 * u()
            var size = 18 * u()
            var lines = wrapLines(popup ?: "", textW, size)
            while (lines.size > 6 && size > 14 * u()) { size -= 1 * u(); lines = wrapLines(popup ?: "", textW, size) }
            val btnH = 58 * u()
            val cardH = 76 * u() + lines.size * size * 1.35f + 18 * u() + btnH + 26 * u()
            val top = ((h - cardH) / 2).coerceIn(20 * u(), (h - cardH - 20 * u()).coerceAtLeast(20 * u()))
            rr(c, 26 * u(), top, cardW, cardH, 26 * u(), Color.WHITE)
            star(c, w / 2, top + 40 * u(), 20 * u(), Color.rgb(255, 193, 7))
            val afterText = drawLines(c, lines, w / 2, top + 88 * u(), size, Color.rgb(90, 45, 120))
            btn(c, "popok", w * 0.24f, afterText + 12 * u(), w * 0.52f, btnH, "OK 💗", Color.rgb(255, 105, 160))
        }
    }

    private fun drawEvent(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val ev = events[pendingEvent]
        paint.color = Color.argb(150, 40, 15, 70)
        c.drawRect(0f, 0f, w, h, paint)
        val cardW = w - 44 * u()
        val textW = cardW - 52 * u()
        var size = 18 * u()
        var lines = wrapLines(ev.first, textW, size)
        while (lines.size > 5 && size > 14 * u()) { size -= 1 * u(); lines = wrapLines(ev.first, textW, size) }
        val btnH = 58 * u()
        val cardH = 66 * u() + lines.size * size * 1.35f + 18 * u() + btnH * 2 + 14 * u() + 26 * u()
        val top = ((h - cardH) / 2).coerceIn(20 * u(), (h - cardH - 20 * u()).coerceAtLeast(20 * u()))
        rr(c, 22 * u(), top, cardW, cardH, 26 * u(), Color.WHITE)
        textFit(c, "✨ Petit événement ✨", w / 2, top + 42 * u(), cardW - 40 * u(), 20 * u(), Color.rgb(200, 60, 140))
        val afterText = drawLines(c, lines, w / 2, top + 80 * u(), size, Color.rgb(90, 45, 120))
        btn(c, "event0", 44 * u(), afterText + 12 * u(), w - 88 * u(), btnH, ev.second, Color.rgb(255, 105, 160))
        btn(c, "event1", 44 * u(), afterText + 12 * u() + btnH + 14 * u(), w - 88 * u(), btnH, ev.third, Color.rgb(126, 170, 255))
    }


    // ----- Studio karaoké : chanter, filtre K-pop, se réentendre -----
    private fun karaokeDurationMs(song: Song): Long = (32.0 * 60.0 / song.bpm * 1000).toLong() // refrain : 8 mesures

    private fun openKaraoke() {
        music.stop(); jukeboxSong = -1
        karaState = 0; karaRaw = null; karaProcessed = null; karaStars = 0; karaJudge = null; karaRewarded = false
        if (fans < Songs.list[karaSong].unlockFans) karaSong = 0
        screen = Screen.KARAOKE
    }

    private fun cancelKaraoke() {
        karaToken++
        karaStopFlag = true
        voicePlayer.stop()
        if (karaState == 2 || karaState == 5) music.stop()
        if (karaState != 4) karaState = 0
    }

    private fun closeKaraoke() {
        cancelKaraoke()
        karaRaw = null; karaProcessed = null; karaJudge = null; karaState = 0 // la voix n'est jamais conservée
        screen = Screen.HUB
        startMenuMusic()
    }

    fun onMicPermission(granted: Boolean) {
        if (screen != Screen.KARAOKE) return
        if (granted) beginCountIn()
        else popup = "Pour chanter, le jeu a besoin du micro 🎤 Ta voix reste dans le téléphone : rien n'est envoyé, rien n'est sauvegardé. Tu peux autoriser le micro dans les réglages Android de l'application."
    }

    private fun askRecord() {
        if (!soundOn) { soundOn = true; Sfx.soundEnabled = true; save() }
        val granted = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (granted) beginCountIn()
        else (context as? Activity)?.requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 77)
    }

    private fun beginCountIn() {
        music.stop(); voicePlayer.stop()
        karaRaw = null; karaProcessed = null; karaStars = 0; karaJudge = null; karaRewarded = false
        val song = Songs.list[karaSong]
        val beatMs = (60.0 / song.bpm * 1000).toLong()
        karaState = 1
        karaCountEnd = SystemClock.elapsedRealtime() + beatMs * 4
        val token = ++karaToken
        for (i in 0 until 4) {
            handler.postDelayed({
                if (token == karaToken && karaState == 1) Sfx.blip(if (i == 3) 1568.0 else 1046.0, 110, 0.45f)
            }, beatMs * i)
        }
        handler.postDelayed({
            if (token == karaToken && karaState == 1) beginRecording()
        }, beatMs * 4)
    }

    private fun beginRecording() {
        val song = Songs.list[karaSong]
        val sr = 44100
        karaDurationMs = karaokeDurationMs(song)
        karaStopFlag = false
        karaLevel = 0f
        val token = karaToken
        val trimSamples = sr / 4 // le temps que l'instrumental démarre, pour rester synchro
        val wanted = trimSamples + (karaDurationMs * sr / 1000).toInt()
        karaState = 2
        karaStartAt = SystemClock.elapsedRealtime() + 250
        // Instrumental du refrain, sans la voix synthétique : c'est elle la chanteuse !
        music.volume = 0.72f
        music.start(song, karaStartAt, false, 16.0 * 60.0 / song.bpm, backingMode = true)
        Thread {
            var recorder: AudioRecord? = null
            val collected = ArrayList<Float>(wanted)
            try {
                val minBuf = AudioRecord.getMinBufferSize(sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
                recorder = AudioRecord.Builder()
                    .setAudioSource(MediaRecorder.AudioSource.VOICE_RECOGNITION)
                    .setAudioFormat(
                        AudioFormat.Builder().setSampleRate(sr)
                            .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build()
                    )
                    .setBufferSizeInBytes(max(minBuf, sr))
                    .build()
                if (recorder.state != AudioRecord.STATE_INITIALIZED) throw IllegalStateException("micro")
                // Nettoyage du téléphone : écho de l'instrumental, bruit, niveau auto
                try {
                    if (AcousticEchoCanceler.isAvailable()) AcousticEchoCanceler.create(recorder.audioSessionId)?.setEnabled(true)
                    if (NoiseSuppressor.isAvailable()) NoiseSuppressor.create(recorder.audioSessionId)?.setEnabled(true)
                    if (AutomaticGainControl.isAvailable()) AutomaticGainControl.create(recorder.audioSessionId)?.setEnabled(true)
                } catch (e: Exception) { }
                recorder.startRecording()
                val buf = ShortArray(2048)
                while (!karaStopFlag && collected.size < wanted) {
                    val read = recorder.read(buf, 0, buf.size)
                    if (read <= 0) break
                    var sumSq = 0.0
                    for (i in 0 until read) {
                        val v = buf[i] / 32768f
                        collected.add(v)
                        sumSq += v * v
                    }
                    karaLevel = kotlin.math.sqrt(sumSq / read).toFloat()
                }
            } catch (e: Exception) {
                handler.post {
                    if (token == karaToken) {
                        karaState = 0; music.stop()
                        popup = "Le micro n'a pas démarré 🎤 Vérifie l'autorisation du micro, puis réessaie."
                    }
                }
                return@Thread
            } finally {
                try { recorder?.stop() } catch (e: Exception) { }
                try { recorder?.release() } catch (e: Exception) { }
            }
            val startIdx = min(trimSamples, collected.size)
            val raw = FloatArray(collected.size - startIdx) { collected[startIdx + it] }
            handler.post { if (token == karaToken) finishRecording(raw) }
        }.start()
    }

    private fun finishRecording(raw: FloatArray) {
        music.stop()
        karaLevel = 0f
        if (raw.size < 44100) { // moins d'une seconde : trop court
            karaState = 0
            popup = "Trop court ! Chante au moins quelques secondes, jusqu'au bout du refrain si tu peux 🎤"
            return
        }
        karaRaw = raw
        processTake(reward = true)
    }

    private fun processTake(reward: Boolean) {
        val raw = karaRaw ?: return
        val song = Songs.list[karaSong]
        val mode = karaMode
        val token = karaToken
        karaState = 3
        Thread {
            val rootPc = ((song.chords[0] % 12) + 12) % 12
            val judge = VoiceFx.judge(raw, 44100, rootPc, karaokeDurationMs(song))
            val processed = VoiceFx.process(raw, 44100, rootPc, mode)
            handler.post {
                if (token != karaToken) return@post
                karaProcessed = processed
                karaJudge = judge
                karaState = 4
                karaStars = when {
                    judge.presence < 0.12f -> 0
                    judge.score >= 78 -> 3
                    judge.score >= 55 -> 2
                    judge.score >= 30 -> 1
                    else -> 0
                }
                if (reward && !karaRewarded && karaStars > 0) {
                    karaRewarded = true
                    coins += 10 + karaStars * 10
                    fans += karaStars * 5
                    vocal += 2
                    mood = min(100, mood + 8)
                    xp += 15
                    save()
                    burst(width / 2f, height * 0.35f, Color.rgb(255, 105, 160))
                }
                Sfx.sparkle()
            }
        }.start()
    }

    private fun playTake() {
        val processed = karaProcessed ?: return
        if (!soundOn) { soundOn = true; Sfx.soundEnabled = true; save() }
        val song = Songs.list[karaSong]
        karaDurationMs = (processed.size * 1000L / 44100).coerceAtLeast(1000)
        karaStartAt = SystemClock.elapsedRealtime() + 300
        karaState = 5
        val token = karaToken
        music.volume = 0.62f
        music.start(song, karaStartAt, false, 16.0 * 60.0 / song.bpm, backingMode = true)
        voicePlayer.play(processed, 44100, karaStartAt) {
            handler.post {
                if (token == karaToken && karaState == 5) {
                    // Fin de la chanson filtrée : Muse rend son verdict.
                    karaState = 6
                    music.stop()
                    Sfx.sparkle()
                    burst(width / 2f, height * 0.30f, Color.rgb(255, 193, 7))
                }
            }
        }
    }


    // ----- Studio Photo Idol (100 % local) -----
    private fun launchGallery() {
        try {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE); type = "image/*"
            }
            (context as? Activity)?.startActivityForResult(intent, 81)
        } catch (e: Exception) { photoMessage = "Galerie introuvable sur ce téléphone" }
    }
    private fun launchCamera() {
        try {
            (context as? Activity)?.startActivityForResult(Intent(MediaStore.ACTION_IMAGE_CAPTURE), 82)
        } catch (e: Exception) { photoMessage = "Appareil photo introuvable sur ce téléphone" }
    }
    fun onPhotoBitmap(bmp: Bitmap) {
        photoBitmap = bmp; photoMessage = "Te voilà en idol ! Choisis ton style ✨"; Sfx.sparkle(); invalidate()
    }
    fun onPhotoUri(uri: Uri) {
        try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / sample > 1024 || bounds.outHeight / sample > 1024) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            var bmp = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            if (bmp != null) {
                val orientation = try {
                    resolver.openInputStream(uri)?.use {
                        ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                    } ?: ExifInterface.ORIENTATION_NORMAL
                } catch (e: Exception) { ExifInterface.ORIENTATION_NORMAL }
                val degrees = when (orientation) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
                if (degrees != 0f) {
                    val matrix = Matrix().apply { postRotate(degrees) }
                    bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
                }
                onPhotoBitmap(bmp)
            } else photoMessage = "Je n'ai pas pu lire cette photo"
        } catch (e: Exception) { photoMessage = "Je n'ai pas pu lire cette photo" }
        invalidate()
    }
    fun onPhotoSavePermission(granted: Boolean) {
        if (granted) savePhotoCard() else photoMessage = "Enregistrement refusé : la photocard reste dans le studio"
        invalidate()
    }
    private fun photoPalette(): Pair<Int, Int> = when (photoBg) {
        1 -> Color.rgb(43, 16, 74) to Color.rgb(190, 60, 200)
        2 -> Color.rgb(126, 200, 255) to Color.rgb(255, 183, 213)
        3 -> Color.rgb(25, 20, 70) to Color.rgb(255, 180, 40)
        else -> Color.rgb(255, 126, 182) to Color.rgb(179, 136, 255)
    }
    private fun photoColorFilter(): ColorMatrixColorFilter {
        val sat = when (photoFilter) { 1 -> 1.45f; 2 -> 0.92f; 3 -> 1.28f; else -> 1.16f }
        val bright = when (photoFilter) { 1 -> 6f; 2 -> 20f; 3 -> 14f; else -> 10f }
        val matrix = ColorMatrix().apply { setSaturation(sat) }
        val lift = ColorMatrix(floatArrayOf(
            1.06f, 0f, 0f, 0f, bright,
            0f, 1.03f, 0f, 0f, bright * 0.7f,
            0f, 0f, 1.08f, 0f, bright,
            0f, 0f, 0f, 1f, 0f
        ))
        matrix.postConcat(lift)
        return ColorMatrixColorFilter(matrix)
    }
    private fun drawPhotoCard(c: Canvas, x: Float, y: Float, w: Float, h: Float) {
        val uu = w / 340f
        val (top, bottom) = photoPalette()
        val card = RectF(x, y, x + w, y + h)
        val clip = Path().apply { addRoundRect(card, 28 * uu, 28 * uu, Path.Direction.CW) }
        c.save(); c.clipPath(clip)
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(x, y, x, y + h, top, bottom, Shader.TileMode.CLAMP)
        c.drawRect(card, paint); paint.shader = null
        // faisceaux de scène
        paint.color = Color.argb(55, 255, 255, 255)
        for (i in 0..3) {
            val beam = Path()
            beam.moveTo(x + w * (0.12f + i * 0.25f), y)
            beam.lineTo(x + w * (0.02f + i * 0.28f), y + h * 0.78f)
            beam.lineTo(x + w * (0.30f + i * 0.28f), y + h * 0.78f)
            beam.close(); c.drawPath(beam, paint)
        }
        val bmp = photoBitmap
        if (bmp != null) {
            val dst = RectF(x + 18 * uu, y + 18 * uu, x + w - 18 * uu, y + h - 86 * uu)
            val scale = max(dst.width() / bmp.width, dst.height() / bmp.height)
            val sw = dst.width() / scale; val sh = dst.height() / scale
            val sx = ((bmp.width - sw) / 2f).coerceAtLeast(0f)
            val sy = ((bmp.height - sh) * 0.28f).coerceAtLeast(0f)
            val src = Rect(sx.toInt(), sy.toInt(), min(bmp.width, (sx + sw).toInt()), min(bmp.height, (sy + sh).toInt()))
            val photoClip = Path().apply { addRoundRect(dst, 22 * uu, 22 * uu, Path.Direction.CW) }
            c.save(); c.clipPath(photoClip)
            paint.colorFilter = photoColorFilter(); paint.isFilterBitmap = true
            c.drawBitmap(bmp, src, dst, paint)
            paint.colorFilter = null
            // voile beauté pastel + éclat doux
            paint.color = when (photoFilter) {
                1 -> Color.argb(42, 190, 80, 255)
                2 -> Color.argb(52, 210, 240, 255)
                3 -> Color.argb(38, 255, 210, 80)
                else -> Color.argb(46, 255, 150, 200)
            }
            c.drawRect(dst, paint)
            paint.color = Color.argb(70, 255, 255, 255)
            c.drawOval(RectF(dst.left - dst.width() * 0.25f, dst.top - dst.height() * 0.35f, dst.right, dst.top + dst.height() * 0.45f), paint)
            c.restore()
        } else {
            paint.color = Color.argb(210, 255, 255, 255)
            c.drawRoundRect(RectF(x + 18 * uu, y + 18 * uu, x + w - 18 * uu, y + h - 86 * uu), 22 * uu, 22 * uu, paint)
            drawIdol(c, x + w / 2, y + h * 0.34f, uu * 1.05f, hairColor, hairStyle, outfitIdx, skin, 0, 0f, eyeStyle, eyeColor, blushStyle, mouthStyle, faceMark)
            textFit(c, "Ton selfie de star ici 📸", x + w / 2, y + h - 118 * uu, w - 50 * uu, 19 * uu, Color.rgb(150, 40, 110))
        }
        // paillettes, cœurs et accessoire
        val deco = listOf(0.10f to 0.10f, 0.88f to 0.14f, 0.14f to 0.62f, 0.90f to 0.58f, 0.78f to 0.34f)
        deco.forEachIndexed { i, pos ->
            if (i % 2 == 0) star(c, x + w * pos.first, y + h * pos.second, 13 * uu, Color.rgb(255, 217, 61))
            else heart(c, x + w * pos.first, y + h * pos.second, 11 * uu, Color.rgb(255, 105, 160))
        }
        when (photoAccessory) {
            0 -> textFit(c, "👑", x + w / 2, y + 58 * uu, 90 * uu, 52 * uu, Color.WHITE)
            1 -> textFit(c, "🎀", x + w - 48 * uu, y + 62 * uu, 90 * uu, 52 * uu, Color.WHITE)
            2 -> { star(c, x + 48 * uu, y + 52 * uu, 24 * uu, Color.rgb(255, 217, 61)); star(c, x + w - 48 * uu, y + 52 * uu, 24 * uu, Color.rgb(255, 217, 61)) }
            else -> textFit(c, "🎤", x + w - 48 * uu, y + h - 104 * uu, 90 * uu, 52 * uu, Color.WHITE)
        }
        // bandeau photocard
        paint.color = Color.argb(235, 255, 255, 255)
        c.drawRect(RectF(x, y + h - 72 * uu, x + w, y + h), paint)
        textFit(c, "${STAGE_NAMES[nameIdx]} · ${GROUP_NAMES[groupIdx]}", x + w / 2, y + h - 42 * uu, w - 36 * uu, 24 * uu, Color.rgb(150, 40, 110))
        textFit(c, "★ ${CONCEPTS[conceptIdx]} · ${PHOTO_FILTERS[photoFilter]} ★", x + w / 2, y + h - 16 * uu, w - 36 * uu, 15 * uu, Color.rgb(120, 80, 160), false)
        c.restore()
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 4 * uu; paint.color = Color.WHITE
        c.drawRoundRect(card, 28 * uu, 28 * uu, paint); paint.style = Paint.Style.FILL
    }
    private fun drawPhoto(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        background(c, Color.rgb(64, 28, 96), Color.rgb(190, 70, 150))
        header(c, "Photo Idol 📸")
        drawPhotoCard(c, 36 * u(), 72 * u(), w - 72 * u(), 392 * u())
        val bw = (w - 48 * u()) / 2
        btn(c, "photo_camera", 16 * u(), 478 * u(), bw, 52 * u(), "📷 Prendre un selfie", Color.rgb(255, 105, 160))
        btn(c, "photo_gallery", 32 * u() + bw, 478 * u(), bw, 52 * u(), "🖼 Choisir une photo", Color.rgb(122, 82, 200))
        val tw = (w - 56 * u()) / 3
        btn(c, "photo_filter", 16 * u(), 542 * u(), tw, 50 * u(), "✨ ${PHOTO_FILTERS[photoFilter]}", Color.rgb(255, 170, 40), Color.WHITE, "Filtre beauté")
        btn(c, "photo_accessory", 28 * u() + tw, 542 * u(), tw, 50 * u(), "💎 ${PHOTO_ACCESSORIES[photoAccessory]}", Color.rgb(94, 200, 170), Color.WHITE, "Accessoire")
        btn(c, "photo_bg", 40 * u() + tw * 2, 542 * u(), tw, 50 * u(), "🌈 ${PHOTO_BGS[photoBg]}", Color.rgb(126, 200, 255), Color.WHITE, "Fond de scène")
        if (photoBitmap != null) {
            btn(c, "photo_save", 16 * u(), 604 * u(), bw, 54 * u(), "💾 Enregistrer ma photocard", Color.rgb(255, 105, 160))
            btn(c, "photo_delete", 32 * u() + bw, 604 * u(), bw, 54 * u(), "🗑 Retirer la photo", Color.argb(220, 255, 255, 255), Color.rgb(130, 50, 130))
        }
        textFit(c, if (photoMessage.isNotEmpty()) photoMessage else "Ta photo reste dans le téléphone : rien n'est envoyé 💗",
            w / 2, 690 * u(), w - 32 * u(), 15 * u(), Color.rgb(255, 230, 245), false)
        textFit(c, "Astuce : selfie de face, lumière douce, sourire de star !", w / 2, 716 * u(), w - 32 * u(), 14 * u(), Color.argb(210, 255, 255, 255), false)
        if (h < 740 * u()) textFit(c, "", w / 2, h - 8 * u(), 10 * u(), 10 * u(), Color.WHITE)
    }
    private fun savePhotoCard() {
        if (photoBitmap == null) { photoMessage = "Choisis d'abord un selfie 📸"; return }
        if (Build.VERSION.SDK_INT < 29 && context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            (context as? Activity)?.requestPermissions(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), 83)
            return
        }
        try {
            val out = Bitmap.createBitmap(900, 1080, Bitmap.Config.ARGB_8888)
            drawPhotoCard(Canvas(out), 0f, 0f, 900f, 1080f)
            val name = "KPopIdol-${STAGE_NAMES[nameIdx]}-${System.currentTimeMillis()}.jpg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= 29) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/K-POP Idol")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("insert")
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                if (!out.compress(Bitmap.CompressFormat.JPEG, 92, stream)) throw IllegalStateException("compress")
            } ?: throw IllegalStateException("stream")
            if (Build.VERSION.SDK_INT >= 29) {
                values.clear(); values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
            }
            photoMessage = "Photocard enregistrée dans Images/K-POP Idol 💾✨"
            Sfx.coin(); burst(width / 2f, height * 0.35f, Color.rgb(255, 217, 61))
        } catch (e: Exception) {
            photoMessage = "Enregistrement impossible sur ce téléphone"
        }
        invalidate()
    }

    private fun drawKaraoke(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        background(c, Color.rgb(43, 16, 74), Color.rgb(122, 42, 110))
        header(c, "Studio karaoké 🎤")
        val song = Songs.list[karaSong]
        val now = SystemClock.elapsedRealtime()
        drawIdol(c, w * 0.16f, 128 * u(), u() * 0.72f, hairColor, hairStyle, outfitIdx, skin, (now / 420 % 4).toInt(), (sin(now / 300.0) * 5 * u()).toFloat(), eyeStyle, eyeColor, blushStyle, mouthStyle, faceMark)
        // Choix de la chanson (débloquées comme dans le jukebox)
        btn(c, "kara_prev", w * 0.30f, 88 * u(), 44 * u(), 44 * u(), "‹", Color.rgb(255, 126, 182))
        textFit(c, song.title, w * 0.62f, 108 * u(), w * 0.42f, 19 * u(), Color.WHITE)
        textFit(c, "${song.bpm} BPM · refrain ${karaokeDurationMs(song) / 1000} s", w * 0.62f, 132 * u(), w * 0.42f, 13 * u(), Color.rgb(255, 220, 240), false)
        btn(c, "kara_next", w - 58 * u(), 88 * u(), 44 * u(), 44 * u(), "›", Color.rgb(255, 126, 182))

        // Paroles faciles, la ligne en cours s'allume
        val progress = when (karaState) {
            2, 5 -> ((now - karaStartAt).toFloat() / max(1L, karaDurationMs)).coerceIn(0f, 1f)
            4, 6 -> 1f
            else -> 0f
        }
        val currentLine = if (karaState == 2 || karaState == 5) min(3, (progress * 4).toInt()) else -1
        rr(c, 16 * u(), 176 * u(), w - 32 * u(), 176 * u(), 24 * u(), Color.argb(225, 255, 255, 255))
        textFit(c, "🎵 Chante ces paroles faciles (ou invente les tiennes !)", w / 2, 206 * u(), w - 56 * u(), 14 * u(), Color.rgb(150, 40, 110))
        karaLyrics[karaSong].forEachIndexed { i, line ->
            val y = 244 * u() + i * 30 * u()
            if (i == currentLine) rr(c, 28 * u(), y - 21 * u(), w - 56 * u(), 28 * u(), 14 * u(), Color.rgb(255, 214, 232))
            textFit(c, line, w / 2, y, w - 64 * u(), if (i == currentLine) 17 * u() else 15 * u(),
                if (i == currentLine) Color.rgb(190, 30, 110) else Color.rgb(110, 70, 140), i == currentLine)
        }

        // État + niveau / progression
        val status = when (karaState) {
            1 -> {
                val beatMs = (60.0 / song.bpm * 1000).toLong()
                val left = ((karaCountEnd - now + beatMs - 1) / beatMs).coerceIn(1, 4)
                "Prépare-toi… $left"
            }
            2 -> "🔴 À toi de chanter ! ${max(0L, (karaStartAt + karaDurationMs - now) / 1000)} s"
            3 -> "✨ Le studio prépare ta voix K-pop…"
            4 -> "Écoute jusqu'au bout : Muse juge ton niveau à la fin 👑"
            5 -> "▶ Ta voix transformée sur l'instrumental ♪ Muse juge à la fin…"
            6 -> "👑 Verdict de Muse : ${karaJudge?.score ?: 0}/100 · note ${karaJudge?.grade ?: "-"}"
            else -> "Casque conseillé 🎧 Filtre Star par défaut : ta voix, juste et embellie"
        }
        textFit(c, status, w / 2, 386 * u(), w - 36 * u(), 16 * u(), Color.WHITE)
        rr(c, 24 * u(), 400 * u(), w - 48 * u(), 14 * u(), 7 * u(), Color.argb(90, 255, 255, 255))
        val barFrac = when (karaState) {
            2 -> max(progress, min(1f, karaLevel * 3.2f))
            5 -> progress
            4, 6 -> 1f
            else -> 0f
        }
        rr(c, 24 * u(), 400 * u(), (w - 48 * u()) * barFrac, 14 * u(), 7 * u(), Color.rgb(255, 105, 160))

        // Filtre
        text(c, "Filtre voix", 20 * u(), 448 * u(), 15 * u(), Color.rgb(255, 220, 240), true)
        val modes = listOf("Naturel", "K-pop Doux", "K-pop Star ★")
        val mw = (w - 48 * u()) / 3
        modes.forEachIndexed { i, label ->
            btn(c, "kara_mode$i", 16 * u() + i * (mw + 8 * u()), 458 * u(), mw, 50 * u(), label,
                if (karaMode == i) Color.rgb(255, 105, 160) else Color.argb(150, 255, 255, 255),
                if (karaMode == i) Color.WHITE else Color.rgb(110, 40, 120))
        }
        textFit(c, when (karaMode) {
            0 -> "Ta voix presque telle quelle, juste propre et avec de l'espace"
            2 -> "Star : ta voix recalée juste, harmonies du groupe et beau refrain"
            else -> "Doux : recalage léger, harmonies discrètes, voix très naturelle"
        }, w / 2, 534 * u(), w - 36 * u(), 13 * u(), Color.rgb(255, 220, 240), false)

        // Action principale selon l'état
        when (karaState) {
            1 -> btn(c, "kara_cancel", w * 0.24f, 556 * u(), w * 0.52f, 60 * u(), "✕ Annuler", Color.argb(170, 255, 255, 255), Color.rgb(110, 40, 120))
            2 -> btn(c, "kara_stop", w * 0.24f, 556 * u(), w * 0.52f, 60 * u(), "■ J'ai fini", Color.rgb(230, 60, 90))
            3 -> btn(c, "kara_wait", w * 0.24f, 556 * u(), w * 0.52f, 60 * u(), "✨ Un instant…", Color.rgb(150, 130, 190))
            4 -> {
                btn(c, "kara_play", 16 * u(), 556 * u(), (w - 40 * u()) / 2, 60 * u(), "▶ M'ÉCOUTER", Color.rgb(255, 105, 160), Color.WHITE, "ma voix K-pop ♪")
                btn(c, "kara_record", 24 * u() + (w - 40 * u()) / 2, 556 * u(), (w - 40 * u()) / 2, 60 * u(), "↺ RECHANTER", Color.rgb(122, 82, 200))
            }
            5 -> btn(c, "kara_stopplay", w * 0.24f, 556 * u(), w * 0.52f, 60 * u(), "■ Arrêter", Color.rgb(230, 60, 90))
            else -> btn(c, "kara_record", w * 0.16f, 556 * u(), w * 0.68f, 64 * u(), "🎤 ENREGISTRER MA VOIX", Color.rgb(255, 105, 160), Color.WHITE, "décompte, puis chante le refrain")
        }
        textFit(c, "🔒 Ta voix reste dans le téléphone : rien n'est envoyé ni sauvegardé.", w / 2, 652 * u(), w - 32 * u(), 13 * u(), Color.argb(220, 255, 255, 255), false)
        textFit(c, "À la fin de l'écoute, Muse juge présence, justesse, stabilité et énergie 👑", w / 2, 676 * u(), w - 32 * u(), 13 * u(), Color.argb(190, 255, 255, 255), false)
        if (h > 720 * u()) {
            textFit(c, "Astuce : sans casque, éloigne un peu le téléphone pour éviter l'écho.", w / 2, 700 * u(), w - 32 * u(), 13 * u(), Color.argb(170, 255, 255, 255), false)
        }
        if (karaState == 6) drawKaraVerdict(c)
    }

    // Verdict de Muse, affiché seulement après l'écoute complète du filtre.
    private fun drawKaraVerdict(c: Canvas) {
        val judge = karaJudge ?: return
        val w = width.toFloat(); val h = height.toFloat()
        paint.color = Color.argb(178, 35, 10, 65)
        c.drawRect(0f, 0f, w, h, paint)
        val cardX = 20 * u(); val cardW = w - 40 * u()
        val cardY = max(76 * u(), h * 0.075f)
        val cardH = min(640 * u(), h - cardY - 22 * u())
        rr(c, cardX, cardY, cardW, cardH, 28 * u(), Color.WHITE)
        star(c, w / 2, cardY + 38 * u(), 19 * u(), Color.rgb(255, 193, 7))
        textFit(c, "👑 VERDICT DE MUSE", w / 2, cardY + 76 * u(), cardW - 36 * u(), 24 * u(), Color.rgb(190, 30, 110))
        textFit(c, "${judge.score} / 100", w / 2, cardY + 126 * u(), cardW - 40 * u(), 46 * u(), Color.rgb(90, 35, 140))
        textFit(c, "Note ${judge.grade} · ${judge.level}", w / 2, cardY + 158 * u(), cardW - 36 * u(), 19 * u(), Color.rgb(200, 60, 140))
        textFit(c, "★".repeat(karaStars) + "☆".repeat(3 - karaStars), w / 2, cardY + 188 * u(), cardW - 60 * u(), 24 * u(), Color.rgb(255, 170, 20))

        val metrics = listOf(
            "Présence" to judge.presence,
            "Justesse" to judge.accuracy,
            "Stabilité" to judge.stability,
            "Phrases" to judge.phrases,
            "Énergie" to judge.energy
        )
        var y = cardY + 218 * u()
        for ((label, value) in metrics) {
            text(c, label, cardX + 24 * u(), y + 15 * u(), 15 * u(), Color.rgb(90, 45, 120), true)
            rr(c, cardX + 118 * u(), y, cardW - 178 * u(), 16 * u(), 8 * u(), Color.rgb(240, 225, 245))
            rr(c, cardX + 118 * u(), y, (cardW - 178 * u()) * value.coerceIn(0f, 1f), 16 * u(), 8 * u(), Color.rgb(255, 105, 160))
            textFit(c, "${(value * 100).toInt()}%", cardX + cardW - 30 * u(), y + 15 * u(), 48 * u(), 14 * u(), Color.rgb(120, 50, 140))
            y += 34 * u()
        }
        y += 8 * u()
        y = wrap(c, judge.verdict, w / 2, y + 18 * u(), cardW - 48 * u(), 17 * u(), Color.rgb(90, 45, 120)) + 8 * u()
        y = wrap(c, judge.advice, w / 2, y + 16 * u(), cardW - 48 * u(), 15 * u(), Color.rgb(150, 60, 140)) + 12 * u()
        val btnY = max(y, cardY + cardH - 76 * u())
        btn(c, "kara_play", cardX + 18 * u(), btnY, (cardW - 48 * u()) / 2, 58 * u(), "▶ RÉÉCOUTER", Color.rgb(255, 105, 160))
        btn(c, "kara_record", cardX + 30 * u() + (cardW - 48 * u()) / 2, btnY, (cardW - 48 * u()) / 2, 58 * u(), "↺ RECHANTER", Color.rgb(122, 82, 200))
    }


    // ----- Mini-jeux -----
    private data class MiniDef(
        val title: String, val icon: String, val desc: String, val color: Int, val winScore: Int,
        val stat: String, val coach: String, val intro: String
    )
    private fun miniDefs() = listOf(
        MiniDef("Cœurs en folie", "💗", "Touche le cœur, 20 secondes", Color.rgb(255,105,160), 12, "Charme", "Mina", "Les fans t'envoient plein de cœurs, attrape-les !"),
        MiniDef("Mémoire photocards", "🃏", "Retrouve les 6 paires", Color.rgb(179,136,255), 6, "Style", "Yuna", "Je connais toutes nos photocards par cœur !"),
        MiniDef("Danse Simon", "💃", "Reproduis la choré", Color.rgb(126,200,255), 5, "Danse", "Rin", "Regarde bien mes pas, puis danse avec moi !"),
        MiniDef("Quiz K-pop", "❓", "5 questions tout douces", Color.rgb(255,170,40), 4, "Charme", "Sora", "Une vraie idol connaît son univers !"),
        MiniDef("Notes surprises", "🎵", "Attrape les notes, 20 secondes", Color.rgb(94,200,170), 12, "Chant", "Hana", "Écoute, les notes arrivent en chantant !"),
        MiniDef("Bubble tea", "🧋", "Prépare 3 recettes dans l'ordre", Color.rgb(255,150,110), 3, "Charme", "Mina", "Un bubble tea pour chaque copine du groupe !"),
        MiniDef("Étoile cachée", "⭐", "Trouve l'étoile en 5 manches", Color.rgb(255,193,7), 300, "Style", "Yuna", "L'étoile du prochain concert est cachée…"),
        MiniDef("Rythme éclair", "⚡", "Touche dans la zone rose, 10 fois", Color.rgb(240,110,200), 500, "Danse", "Rin", "Sens le rythme, comme sur scène !"),
        MiniDef("École des stars", "🎓", "Maths ×+−÷ et culture G !", Color.rgb(80,170,255), 70, "Charme", "Sora", "Une idol intelligente brille encore plus !"),
        MiniDef("Tournée mondiale", "🌍", "Capitales vues puis cachées !", Color.rgb(60,190,170), 80, "Charme", "Hana", "Notre tournée passe par toutes ces capitales !")
    )
    private fun dailyChallengeIdx(): Int = ((day * 7 + groupIdx * 3 + 2) % miniDefs().size + miniDefs().size) % miniDefs().size
    private fun miniStatGain(stat: String, gain: Int) {
        when (stat) {
            "Chant" -> vocal += gain
            "Danse" -> dance += gain
            "Style" -> style += gain
            else -> charisma += gain
        }
    }
    private fun drawMinigames(c: Canvas) {
        val w = width.toFloat()
        background(c, Color.rgb(255,214,232), Color.rgb(179,181,255))
        header(c, "Mini-jeux 🎮")
        textFit(c, "⭐ $idolPoints pts · 🔥 série $miniStreak · 💗 amitié $groupBond · $miniWins victoire(s)", w / 2, 80 * u(), w - 28 * u(), 15 * u(), Color.rgb(110,50,130))
        val defs = miniDefs()
        val chIdx = dailyChallengeIdx(); val ch = defs[chIdx]; val chDone = challengeDoneDay == day
        // Défi du jour : un mini-jeu différent chaque jour de carrière, gros bonus à la clé.
        rr(c, 16 * u(), 92 * u(), w - 32 * u(), 52 * u(), 20 * u(), if (chDone) Color.rgb(120, 205, 150) else Color.rgb(255, 170, 40))
        textFit(c, if (chDone) "🏆 Défi du jour réussi : ${ch.icon} ${ch.title} ✓"
                   else "🏆 DÉFI DU JOUR : ${ch.icon} ${ch.title} · bonus +50 🪙 +30 fans",
            w / 2, 116 * u(), w - 48 * u(), 16 * u(), Color.WHITE)
        textFit(c, if (chDone) "Reviens demain pour un nouveau défi 🌙" else "Touche ici pour relever le défi avec ${ch.coach} !",
            w / 2, 136 * u(), w - 48 * u(), 13 * u(), Color.WHITE, false)
        if (!chDone) buttons.add(Btn("minichallenge", RectF(16 * u(), 92 * u(), w - 16 * u(), 144 * u())))
        val bw = (w - 56 * u()) / 3
        defs.forEachIndexed { i, d ->
            val x = 16 * u() + (i % 3) * (bw + 12 * u()); val y = 154 * u() + (i / 3) * 112 * u()
            rr(c, x, y, bw, 104 * u(), 22 * u(), Color.argb(235,255,255,255))
            if (i == chIdx && !chDone) {
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 3 * u(); paint.color = Color.rgb(255, 170, 40)
                c.drawRoundRect(RectF(x, y, x + bw, y + 104 * u()), 22 * u(), 22 * u(), paint)
                paint.style = Paint.Style.FILL
                textFit(c, "🏆 DÉFI", x + bw - 30 * u(), y + 18 * u(), 56 * u(), 11 * u(), Color.rgb(230, 130, 20))
            }
            paint.color = d.color; c.drawCircle(x + bw/2, y + 24*u(), 19*u(), paint)
            textFit(c, d.icon, x + bw/2, y + 32*u(), 36*u(), 20*u(), Color.WHITE)
            textFit(c, d.title, x + bw/2, y + 58*u(), bw - 10*u(), 14*u(), Color.rgb(90,35,120))
            textFit(c, "avec ${d.coach} · +${d.stat}", x + bw/2, y + 76*u(), bw - 10*u(), 11*u(), Color.rgb(190,90,150), false)
            textFit(c, if (bestMini[i] > 0) "Record : ${bestMini[i]}" else "▶ JOUER", x + bw/2, y + 95*u(), bw - 10*u(), 12*u(), d.color)
            buttons.add(Btn("mini$i", RectF(x, y, x+bw, y+104*u())))
        }
        textFit(c, "🎓 École : $mathRightTotal/$mathAnsweredTotal · 🌍 Capitales : $tourRightTotal/$tourAnsweredTotal · 🏆 Défis : $miniChallenges", w / 2, 620 * u(), w - 28 * u(), 14 * u(), Color.rgb(60,110,180))
        textFit(c, "Chaque jeu fait progresser ta carrière et l'amitié du groupe 💗", w / 2, 644 * u(), w - 28 * u(), 13 * u(), Color.rgb(130,100,160), false)
    }
    private fun startMini(i: Int) {
        if (i !in 0..9) return
        miniIdx = i; miniScore = 0; miniRound = 0; miniDone = false; miniMessage = ""
        miniReaction = miniDefs()[i].intro; miniReactionAt = SystemClock.elapsedRealtime(); miniCheered = false
        miniStart = SystemClock.elapsedRealtime(); miniTarget = Random.nextInt(12); miniTargetAt = miniStart
        miniPlays++
        when (i) {
            1 -> { memCards = (listOf(0,1,2,3,4,5,0,1,2,3,4,5)).shuffled(); memMatched.clear(); memFirst=-1; memSecond=-1; memMoves=0; memLockUntil=0 }
            2 -> { simonSeq = mutableListOf(Random.nextInt(4)); simonInput=0; simonShowStart=miniStart+500 }
            3 -> { quizOrder = quizBank.indices.shuffled().take(5); quizPos=0 }
            5 -> newBubble()
            6 -> { miniTarget = Random.nextInt(9); starAttempts=0; starHint="Cherche l'étoile ⭐" }
            7 -> { rhythmTry=0; rhythmZone=0.25f+Random.nextFloat()*0.5f; rhythmStart=miniStart }
            8 -> { mathMode=-1; mathPos=0; mathRight=0; mathStreak=0; mathBestStreak=0; mathFeedbackUntil=0; mathFeedback=""; mathPicked=-1 }
            9 -> { tourOrder = tourBank.indices.shuffled().take(8); tourRight=0; tourStreak=0; tourBestStreak=0; newTourRound() }
        }
        screen = Screen.MINI_PLAY; save()
    }
    private fun newBubble() {
        bubbleRecipe = List(4 + miniRound) { Random.nextInt(6) }; bubbleInput = 0
        bubbleShowUntil = SystemClock.elapsedRealtime() + 2600
    }
    private fun finishMini() {
        if (miniDone) return
        miniDone = true
        val def = miniDefs()[miniIdx]
        val won = miniScore >= def.winScore
        if (won) {
            miniWins++; miniStreak++
            if (miniStreak > miniBestStreak) miniBestStreak = miniStreak
        } else miniStreak = 0
        if (miniScore > bestMini[miniIdx]) bestMini[miniIdx] = miniScore
        var coinGain = (15 + miniScore * 2).coerceAtMost(90)
        var fanGain = if (won) 20 + miniScore else 5
        var pointGain = 10 + miniScore.coerceAtMost(200) / 2 + if (won) 25 else 0
        // Interaction carrière : le mini-jeu entraîne la stat liée et soude le groupe.
        val statGain = if (won) 4 else 2
        miniStatGain(def.stat, statGain)
        val bondGain = if (won) 3 else 1
        groupBond += bondGain
        // Interaction défi du jour : bonus une fois par jour de carrière.
        val challengeBonus = miniIdx == dailyChallengeIdx() && challengeDoneDay != day
        if (challengeBonus) {
            challengeDoneDay = day; miniChallenges++
            coinGain += 50; fanGain += 30; pointGain += 20
        }
        idolPoints += pointGain
        coins += coinGain; fans += fanGain; mood = min(100, mood + 5); xp += 8 + pointGain / 10
        val fanNote = when {
            won && miniStreak >= 3 -> "Les fans crient ton nom, série de $miniStreak victoires ! 🔥"
            won -> "${def.coach} te serre dans ses bras : « On a gagné ensemble ! » 💗"
            else -> "${def.coach} sourit : « On réessaie, je crois en toi ! » 🌱"
        }
        val gains = "+$pointGain pts ⭐ · +$coinGain 🪙 · +$fanGain fans · ${def.stat} +$statGain · Amitié +$bondGain" +
            if (challengeBonus) " · 🏆 DÉFI DU JOUR RÉUSSI !" else ""
        miniMessage = if (miniIdx == 9) {
            val verdict = when { tourRight >= 7 -> "Reine de la tournée mondiale ! 👑"; tourRight >= 5 -> "Super voyageuse de star ! ✈"; tourRight >= 3 -> "Beau voyage, continue ! 🌍"; else -> "La carte va devenir ton amie ! 🌱" }
            "$verdict $tourRight/8 capitales · série max $tourBestStreak. $fanNote $gains"
        } else if (miniIdx == 8) {
            val verdict = when { mathRight >= 9 -> "Idol très intelligente ! 👑"; mathRight >= 7 -> "Super cerveau de star ! 🌟"; mathRight >= 5 -> "Beau progrès ! 💗"; else -> "Continue, tu vas y arriver ! 🌱" }
            "$verdict $mathRight/10 réponses · série max $mathBestStreak. $fanNote $gains"
        } else if (won) "Bravo, victoire ! 🏆 $fanNote $gains"
        else "Bien joué ! $fanNote $gains"
        miniReaction = if (won) "On a gagné, ${STAGE_NAMES[nameIdx]} ! 🎉" else "Ce n'est que partie remise 💗"
        miniReactionAt = SystemClock.elapsedRealtime()
        burst(width/2f, height*0.35f, def.color); Sfx.coin(); save()
    }
    private fun cheerMini() {
        // Toucher la copine qui encourage : interaction douce, un coup de cœur par partie.
        val def = miniDefs()[miniIdx]
        val phrases = listOf(
            "${def.coach} : « Tu es la meilleure, ${STAGE_NAMES[nameIdx]} ! » 💗",
            "${def.coach} : « Respire, souris, et brille ! ✨ »",
            "${def.coach} : « Les fans t'adorent, continue ! ❤ »",
            "${def.coach} : « Ensemble, on est invincibles ! 🌟 »"
        )
        miniReaction = phrases[(miniPlays + miniScore) % phrases.size]
        miniReactionAt = SystemClock.elapsedRealtime()
        if (!miniCheered && !miniDone) {
            miniCheered = true
            mood = min(100, mood + 2)
            burst(54 * u(), height - 92 * u(), Color.rgb(255, 105, 160))
            Sfx.sparkle(); save()
        }
    }
    private fun miniHeader(c: Canvas, info: String) {
        val def = miniDefs()[miniIdx]
        background(c, Color.rgb(255,224,238), Color.rgb(196,181,255))
        header(c, "${def.icon} ${def.title}")
        textFit(c, info, width/2f, 84*u(), width-32*u(), 16*u(), Color.rgb(110,50,130))
        if (miniDone) {
            val cardY = height * 0.52f
            rr(c, 24*u(), cardY, width-48*u(), 232*u(), 24*u(), Color.WHITE)
            textFit(c, "Score : $miniScore", width/2f, cardY+38*u(), width-70*u(), 26*u(), Color.rgb(200,60,140))
            wrap(c, miniMessage, width/2f, cardY+66*u(), width-80*u(), 14*u(), Color.rgb(90,45,120))
            val bw3 = (width - 96*u()) / 3
            btn(c, "miniagain", 24*u(), cardY+174*u(), bw3, 46*u(), "↻ Rejouer", Color.rgb(255,105,160))
            btn(c, "mininext", 36*u()+bw3, cardY+174*u(), bw3, 46*u(), "Suivant ▶", Color.rgb(255,170,40))
            btn(c, "minilist", 48*u()+bw3*2, cardY+174*u(), bw3, 46*u(), "🎮 Jeux", Color.rgb(122,82,200))
        } else {
            // Copine du groupe qui encourage pendant la partie : touche-la !
            val now = SystemClock.elapsedRealtime()
            val ratio = if (def.winScore > 0) miniScore.toFloat() / def.winScore else 0f
            val speech = when {
                now - miniReactionAt < 4200 && miniReaction.isNotEmpty() -> miniReaction
                ratio >= 1f -> "${def.coach} : « Victoire en vue, fonce ! 🏆 »"
                ratio >= 0.55f -> "${def.coach} : « Tu y es presque, continue ! ✨ »"
                ratio > 0f -> "${def.coach} : « Beau début, je te regarde ! 💗 »"
                else -> "${def.coach} : « ${def.intro} »"
            }
            val ribbonY = height - 86*u()
            rr(c, 16*u(), ribbonY, width-32*u(), 70*u(), 22*u(), Color.argb(232,255,255,255))
            val coachHair = (miniIdx * 3 + 1) % HAIR_COLORS.size
            val coachOutfit = miniIdx % OUTFITS.size
            drawIdol(c, 52*u(), ribbonY + 30*u(), u()*0.34f, coachHair, miniIdx % HAIR_STYLES.size, coachOutfit, miniIdx % SKINS.size,
                (now / 450 % 4).toInt(), (sin(now / 300.0) * 3 * u()).toFloat(), 0, miniIdx % EYE_COLORS.size, 0, 1, 0, miniIdx + 3)
            wrap(c, speech, width/2f + 34*u(), ribbonY + 25*u(), width - 132*u(), 13*u(), Color.rgb(90,45,120))
            textFit(c, "+${def.stat} à gagner · touche ${def.coach} 💗", width/2f + 34*u(), ribbonY + 62*u(), width - 132*u(), 12*u(), Color.rgb(190,90,150), false)
            buttons.add(Btn("miniidol", RectF(16*u(), ribbonY, width-16*u(), ribbonY+70*u())))
        }
    }
    private fun gridButtons(c: Canvas, cols: Int, rows: Int, top: Float, cellH: Float, labels: List<String>, colors: List<Int>) {
        val bw = (width - 32*u() - (cols-1)*10*u()) / cols
        labels.forEachIndexed { i, label ->
            val x = 16*u() + (i%cols)*(bw+10*u()); val y = top + (i/cols)*(cellH+10*u())
            btn(c, "mgcell$i", x, y, bw, cellH, label, colors[i % colors.size], Color.rgb(90,35,120))
        }
    }

    // ----- Tournée mondiale : carte, capitales vues puis cachées -----
    private data class TourCity(val capital: String, val country: String, val x: Float, val y: Float, val fact: String)
    private val tourBank = listOf(
        TourCity("Séoul", "Corée du Sud", 0.835f, 0.38f, "Séoul, capitale de la K-pop, brille de palais anciens et de néons."),
        TourCity("Tokyo", "Japon", 0.88f, 0.35f, "Tokyo est l'une des plus grandes villes du monde."),
        TourCity("Paris", "France", 0.475f, 0.30f, "Paris est surnommée la Ville Lumière."),
        TourCity("Londres", "Royaume-Uni", 0.458f, 0.252f, "À Londres, on roule à gauche !"),
        TourCity("Madrid", "Espagne", 0.452f, 0.348f, "Madrid est presque au centre de l'Espagne."),
        TourCity("Rome", "Italie", 0.505f, 0.35f, "Rome a plus de 2 700 ans d'histoire."),
        TourCity("Berlin", "Allemagne", 0.497f, 0.278f, "Le mur de Berlin est tombé en 1989."),
        TourCity("Le Caire", "Égypte", 0.548f, 0.425f, "Près du Caire se dressent les pyramides de Gizeh."),
        TourCity("Nairobi", "Kenya", 0.558f, 0.58f, "Nairobi est la porte des safaris du Kenya."),
        TourCity("Washington", "États-Unis", 0.205f, 0.36f, "Washington, pas New York, est la capitale des États-Unis."),
        TourCity("Ottawa", "Canada", 0.21f, 0.265f, "Ottawa, pas Toronto, est la capitale du Canada."),
        TourCity("Mexico", "Mexique", 0.148f, 0.47f, "Mexico est bâtie sur l'ancienne cité aztèque Tenochtitlan."),
        TourCity("Brasilia", "Brésil", 0.302f, 0.66f, "Brasilia, pas Rio, est la capitale du Brésil."),
        TourCity("Buenos Aires", "Argentine", 0.265f, 0.80f, "Buenos Aires est la ville du tango."),
        TourCity("Canberra", "Australie", 0.862f, 0.78f, "Canberra, pas Sydney, est la capitale de l'Australie."),
        TourCity("New Delhi", "Inde", 0.685f, 0.44f, "New Delhi est la capitale de l'Inde, pays le plus peuplé."),
        TourCity("Bangkok", "Thaïlande", 0.748f, 0.505f, "Bangkok est célèbre pour ses temples dorés."),
        TourCity("Jakarta", "Indonésie", 0.782f, 0.625f, "Jakarta est sur l'île de Java, en Indonésie."),
        TourCity("Reykjavik", "Islande", 0.402f, 0.195f, "Reykjavik est la capitale la plus au nord du monde."),
        TourCity("Stockholm", "Suède", 0.502f, 0.20f, "Stockholm est construite sur 14 îles."),
        TourCity("Athènes", "Grèce", 0.53f, 0.372f, "Athènes abrite l'Acropole et le Parthénon."),
        TourCity("Ankara", "Turquie", 0.556f, 0.358f, "Ankara, pas Istanbul, est la capitale de la Turquie."),
        TourCity("Pékin", "Chine", 0.792f, 0.355f, "Pékin abrite la Cité interdite."),
        TourCity("Hanoï", "Vietnam", 0.762f, 0.475f, "Hanoï est la capitale du Vietnam, au nord du pays."),
        TourCity("Lima", "Pérou", 0.198f, 0.68f, "Lima est sur la côte Pacifique du Pérou."),
        TourCity("Santiago", "Chili", 0.222f, 0.825f, "Santiago est au pied de la cordillère des Andes."),
        TourCity("Pretoria", "Afrique du Sud", 0.53f, 0.762f, "Pretoria est la capitale administrative de l'Afrique du Sud."),
        TourCity("Wellington", "Nouvelle-Zélande", 0.925f, 0.852f, "Wellington est la capitale la plus au sud du monde."),
        TourCity("Moscou", "Russie", 0.588f, 0.218f, "Moscou est célèbre pour la place Rouge."),
        TourCity("Varsovie", "Pologne", 0.522f, 0.268f, "Varsovie est traversée par la Vistule.")
    )
    private fun newTourRound() {
        if (miniRound >= tourOrder.size) return
        val target = tourOrder[miniRound]
        val picked = mutableListOf(target)
        for (cand in tourBank.indices.shuffled()) {
            if (picked.size >= 4) break
            if (cand == target) continue
            val far = picked.all { o ->
                val dx = tourBank[cand].x - tourBank[o].x; val dy = tourBank[cand].y - tourBank[o].y
                dx * dx + dy * dy > 0.016f
            }
            if (far) picked.add(cand)
        }
        for (cand in tourBank.indices.shuffled()) { if (picked.size >= 4) break; if (cand !in picked) picked.add(cand) }
        tourPins = picked.shuffled(); tourPicked = -1; tourPhase = 0
        tourPhaseUntil = SystemClock.elapsedRealtime() + 3600
    }
    private fun drawWorldMap(c: Canvas, mx: Float, my: Float, mw: Float, mh: Float) {
        rr(c, mx, my, mw, mh, 24 * u(), Color.rgb(168, 216, 255))
        // Continents stylisés, pastel, lisibles pour une jeune idol.
        fun land(pts: List<Pair<Float, Float>>, color: Int) {
            val path = Path()
            pts.forEachIndexed { i, pt ->
                val px = mx + pt.first * mw; val py = my + pt.second * mh
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close(); paint.style = Paint.Style.FILL; paint.color = color; c.drawPath(path, paint)
        }
        land(listOf(0.03f to 0.28f, 0.10f to 0.14f, 0.24f to 0.10f, 0.33f to 0.20f, 0.30f to 0.34f, 0.24f to 0.42f, 0.17f to 0.52f, 0.12f to 0.44f, 0.05f to 0.38f), Color.rgb(168, 230, 180))
        land(listOf(0.20f to 0.56f, 0.30f to 0.54f, 0.36f to 0.66f, 0.31f to 0.84f, 0.25f to 0.94f, 0.21f to 0.78f, 0.17f to 0.64f), Color.rgb(255, 205, 150))
        land(listOf(0.42f to 0.24f, 0.47f to 0.14f, 0.55f to 0.16f, 0.57f to 0.30f, 0.52f to 0.40f, 0.46f to 0.40f, 0.43f to 0.32f), Color.rgb(255, 190, 220))
        land(listOf(0.46f to 0.44f, 0.56f to 0.42f, 0.62f to 0.54f, 0.58f to 0.76f, 0.52f to 0.84f, 0.47f to 0.66f, 0.44f to 0.52f), Color.rgb(255, 224, 140))
        land(listOf(0.57f to 0.16f, 0.76f to 0.10f, 0.92f to 0.18f, 0.90f to 0.34f, 0.82f to 0.48f, 0.76f to 0.66f, 0.72f to 0.52f, 0.66f to 0.56f, 0.62f to 0.42f, 0.57f to 0.30f), Color.rgb(190, 205, 255))
        land(listOf(0.80f to 0.70f, 0.90f to 0.68f, 0.93f to 0.80f, 0.86f to 0.88f, 0.80f to 0.82f), Color.rgb(255, 180, 180))
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 2 * u(); paint.color = Color.argb(150, 255, 255, 255)
        c.drawRoundRect(RectF(mx, my, mx + mw, my + mh), 24 * u(), 24 * u(), paint)
        paint.style = Paint.Style.FILL
    }
    private fun drawTour(c: Canvas, now: Long) {
        val w = width.toFloat()
        if (!miniDone && tourPhase == 0 && now >= tourPhaseUntil) tourPhase = 1
        if (!miniDone && tourPhase == 2 && now >= tourPhaseUntil) {
            miniRound++
            if (miniRound >= tourOrder.size) finishMini() else newTourRound()
        }
        val target = tourBank[tourOrder[min(miniRound, tourOrder.size - 1)]]
        miniHeader(c, when {
            miniDone -> "Tournée terminée ✈"
            tourPhase == 0 -> "Concert ${miniRound + 1}/8 · 👀 mémorise les capitales !"
            tourPhase == 1 -> "Concert ${miniRound + 1}/8 · $miniScore pts · série 🔥$tourStreak"
            else -> "Concert ${miniRound + 1}/8 · $miniScore pts"
        })
        if (miniDone) return
        val mx = 14 * u(); val my = 112 * u(); val mw = w - 28 * u(); val mh = 302 * u()
        drawWorldMap(c, mx, my, mw, mh)
        // Itinéraire de tournée : un point par concert, l'avion avance.
        for (i in 0 until 8) {
            val dx = w / 2 - 84 * u() + i * 24 * u()
            paint.color = if (i < miniRound) Color.rgb(80, 200, 130) else if (i == miniRound) Color.rgb(255, 105, 160) else Color.argb(120, 255, 255, 255)
            c.drawCircle(dx, my + mh + 18 * u(), if (i == miniRound) 8 * u() else 6 * u(), paint)
        }
        textFit(c, "✈", w / 2 - 84 * u() + miniRound * 24 * u(), my + mh + 12 * u(), 24 * u(), 15 * u(), Color.rgb(90, 35, 120))
        tourPins.forEachIndexed { i, cityIdx ->
            val city = tourBank[cityIdx]
            val px = mx + city.x * mw; val py = my + city.y * mh
            val isTarget = cityIdx == tourOrder[miniRound]
            val col = when {
                tourPhase == 2 && isTarget -> Color.rgb(60, 190, 110)
                tourPhase == 2 && i == tourPicked -> Color.rgb(240, 90, 110)
                else -> Color.rgb(255, 105, 160)
            }
            paint.color = Color.argb(90, 255, 255, 255); c.drawCircle(px, py, 17 * u(), paint)
            paint.color = col; c.drawCircle(px, py, 13 * u(), paint)
            textFit(c, "★", px, py + 6 * u(), 24 * u(), 16 * u(), Color.WHITE)
            if (tourPhase == 1) buttons.add(Btn("mgcell$i", RectF(px - 30 * u(), py - 30 * u(), px + 30 * u(), py + 30 * u())))
            if (tourPhase != 1) {
                val label = "${city.capital} · ${city.country}"
                paint.textSize = 12 * u(); paint.typeface = Typeface.DEFAULT_BOLD
                val lw = min(paint.measureText(label) + 16 * u(), 150 * u())
                val lx = (px - lw / 2).coerceIn(mx + 4 * u(), mx + mw - lw - 4 * u())
                val ly = if (py > my + mh - 52 * u()) py - 40 * u() else py + 16 * u()
                rr(c, lx, ly, lw, 24 * u(), 12 * u(), Color.argb(238, 255, 255, 255))
                textFit(c, label, lx + lw / 2, ly + 17 * u(), lw - 10 * u(), 12 * u(), Color.rgb(90, 35, 120))
            }
        }
        val cardY = my + mh + 34 * u()
        rr(c, 16 * u(), cardY, w - 32 * u(), 104 * u(), 22 * u(), Color.argb(240, 255, 255, 255))
        when (tourPhase) {
            0 -> {
                textFit(c, "👀 Regarde bien : les capitales vont disparaître…", w / 2, cardY + 36 * u(), w - 60 * u(), 17 * u(), Color.rgb(90, 35, 120))
                val frac = ((tourPhaseUntil - now).toFloat() / 3600f).coerceIn(0f, 1f)
                rr(c, 36 * u(), cardY + 56 * u(), w - 72 * u(), 14 * u(), 7 * u(), Color.argb(70, 160, 130, 200))
                rr(c, 36 * u(), cardY + 56 * u(), (w - 72 * u()) * frac, 14 * u(), 7 * u(), Color.rgb(60, 190, 170))
                textFit(c, "Ensuite, retrouve ${target.capital} de mémoire !", w / 2, cardY + 92 * u(), w - 60 * u(), 15 * u(), Color.rgb(110, 50, 130), false)
            }
            1 -> {
                textFit(c, "🎤 Où est ${target.capital} ?", w / 2, cardY + 40 * u(), w - 60 * u(), 24 * u(), Color.rgb(200, 60, 140))
                textFit(c, "Capitale : ${target.country} · touche la bonne étoile ★", w / 2, cardY + 72 * u(), w - 60 * u(), 16 * u(), Color.rgb(110, 50, 130), false)
                textFit(c, "Bonne capitale : +15 pts, plus bonus de série 🔥", w / 2, cardY + 94 * u(), w - 60 * u(), 14 * u(), Color.rgb(130, 100, 160), false)
            }
            else -> {
                val good = tourPins.getOrNull(tourPicked) == tourOrder[miniRound]
                textFit(c, if (good) "🎉 Bravo, concert à ${target.capital} !" else "C'était ${target.capital} (${target.country})", w / 2, cardY + 34 * u(), w - 60 * u(), 19 * u(), if (good) Color.rgb(50, 160, 100) else Color.rgb(200, 60, 110))
                wrap(c, target.fact, w / 2, cardY + 62 * u(), w - 76 * u(), 15 * u(), Color.rgb(90, 45, 120))
            }
        }
    }

    private fun drawMiniPlay(c: Canvas) {
        val now = SystemClock.elapsedRealtime(); val w = width.toFloat()
        when (miniIdx) {
            0, 4 -> {
                val remain = ((20000 - (now-miniStart)) / 1000).coerceAtLeast(0)
                if (!miniDone && now-miniStart >= 20000) finishMini()
                if (!miniDone && now-miniTargetAt > if (miniIdx==0) 950 else 750) { miniTarget = Random.nextInt(12); miniTargetAt = now }
                miniHeader(c, "Score $miniScore · encore $remain s")
                val labels = List(12) { if (it==miniTarget && !miniDone) (if (miniIdx==0) "💗" else "🎵") else "·" }
                gridButtons(c, 3, 4, 110*u(), 92*u(), labels, listOf(Color.argb(220,255,255,255)))
            }
            1 -> {
                if (memSecond >= 0 && now > memLockUntil) { memFirst=-1; memSecond=-1 }
                miniHeader(c, "Paires ${memMatched.size/2}/6 · coups $memMoves")
                val icons = listOf("💗","⭐","🎤","👗","🧋","🌙")
                val labels = memCards.mapIndexed { i, v -> if (i in memMatched || i==memFirst || i==memSecond) icons[v] else "?" }
                gridButtons(c, 3, 4, 110*u(), 92*u(), labels, listOf(Color.argb(235,255,255,255), Color.rgb(255,220,240), Color.rgb(225,235,255)))
            }
            2 -> {
                val arrows = listOf("⬅","⬆","⬇","➡"); val names = listOf("Gauche","Haut","Bas","Droite")
                val showIdx = ((now - simonShowStart) / 650).toInt()
                val showing = now >= simonShowStart && showIdx < simonSeq.size
                val waiting = now < simonShowStart
                miniHeader(c, when { miniDone -> "Choré terminée"; waiting -> "Prépare-toi…"; showing -> "Regarde : ${names[simonSeq[showIdx]]} ${arrows[simonSeq[showIdx]]}"; else -> "À toi ! ${simonInput}/${simonSeq.size} · manche ${simonSeq.size}" })
                drawIdol(c, w/2, 190*u(), u()*0.95f, hairColor, hairStyle, outfitIdx, skin, if (showing) simonSeq[showIdx] else 0, (sin(now/300.0)*5*u()).toFloat(), eyeStyle, eyeColor, blushStyle, mouthStyle, faceMark)
                val cols = listOf(Color.rgb(255,183,213), Color.rgb(186,225,255), Color.rgb(190,255,230), Color.rgb(255,224,130))
                arrows.forEachIndexed { i, a ->
                    val x = 16*u() + (i%2)*((w-42*u())/2+10*u()); val y = 330*u() + (i/2)*104*u()
                    btn(c, "mgcell$i", x, y, (w-42*u())/2, 92*u(), "$a ${names[i]}", if (showing && simonSeq[showIdx]==i) Color.rgb(255,105,160) else cols[i], if (showing && simonSeq[showIdx]==i) Color.WHITE else Color.rgb(90,35,120))
                }
            }
            3 -> {
                if (quizPos >= quizOrder.size) { if (!miniDone) finishMini(); miniHeader(c, "Quiz terminé"); return }
                val q = quizBank[quizOrder[quizPos]]
                miniHeader(c, "Question ${quizPos+1}/5 · score $miniScore")
                rr(c, 20*u(), 112*u(), w-40*u(), 150*u(), 24*u(), Color.WHITE)
                wrap(c, q.first, w/2, 168*u(), w-84*u(), 21*u(), Color.rgb(90,35,120))
                val order = listOf(0,1,2).sortedBy { (it*7 + quizOrder[quizPos]*3) % 5 }
                order.forEachIndexed { i, choiceIdx -> val choice = q.second[choiceIdx]
                    btn(c, "mgchoice$i", 28*u(), 292*u()+i*84*u(), w-56*u(), 68*u(), choice, listOf(Color.rgb(255,126,182), Color.rgb(126,200,255), Color.rgb(179,136,255))[i])
                }
                if (miniMessage.isNotEmpty()) textFit(c, miniMessage, w/2, 570*u(), w-40*u(), 16*u(), Color.rgb(110,50,130))
            }
            5 -> {
                val ings = listOf("🧋 Thé","🥛 Lait","🍓 Fraise","🫐 Myrtille","🍯 Miel","🧊 Glace")
                val showing = now < bubbleShowUntil
                miniHeader(c, if (miniDone) "Bubble teas prêts !" else if (showing) "Mémorise la recette ${miniRound+1}/3" else "Recette ${miniRound+1}/3 · ${bubbleInput}/${bubbleRecipe.size}")
                rr(c, 20*u(), 108*u(), w-40*u(), 92*u(), 22*u(), Color.WHITE)
                textFit(c, if (showing) bubbleRecipe.joinToString("  ") { ings[it].substringBefore(" ") } else "À toi, dans le même ordre !", w/2, 162*u(), w-60*u(), 30*u(), Color.rgb(90,35,120))
                ings.forEachIndexed { i, label ->
                    val bw=(w-42*u())/2; val x=16*u()+(i%2)*(bw+10*u()); val y=226*u()+(i/2)*96*u()
                    btn(c, "mgcell$i", x, y, bw, 82*u(), label, listOf(Color.rgb(255,220,240),Color.rgb(225,235,255),Color.rgb(220,255,240))[i%3], Color.rgb(90,35,120))
                }
            }
            6 -> {
                miniHeader(c, "Manche ${miniRound+1}/5 · score $miniScore · $starHint")
                gridButtons(c, 3, 3, 122*u(), 118*u(), List(9){"☁"}, listOf(Color.argb(235,255,255,255), Color.rgb(255,232,245), Color.rgb(228,238,255)))
            }
            8 -> {
                if (!miniDone && mathMode >= 0 && mathFeedbackUntil > 0 && now >= mathFeedbackUntil) {
                    mathFeedbackUntil = 0; mathPicked = -1; mathFeedback = ""
                    if (mathPos >= 10) finishMini() else newMathQuestion()
                }
                miniHeader(c, when {
                    miniDone -> "École terminée 🎓"
                    mathMode < 0 -> "Choisis ta matière, future idol intelligente !"
                    else -> "Question ${min(mathPos + 1, 10)}/10 · $miniScore pts · série 🔥$mathStreak"
                })
                if (mathMode < 0 && !miniDone) {
                    drawIdol(c, w/2, 168*u(), u()*0.82f, hairColor, hairStyle, outfitIdx, skin, 0, (sin(now/320.0)*4*u()).toFloat(), eyeStyle, eyeColor, blushStyle, mouthStyle, faceMark)
                    textFit(c, "Une idol intelligente brille encore plus ✨", w/2, 248*u(), w-40*u(), 17*u(), Color.rgb(90,35,120))
                    val modes = listOf("✖ Multiplication", "➕ Addition", "➖ Soustraction", "➗ Division", "🌈 Mélange maths", "🎓 Culture générale")
                    val modeCols = listOf(Color.rgb(255,126,182), Color.rgb(94,200,170), Color.rgb(255,170,40), Color.rgb(126,200,255), Color.rgb(179,136,255), Color.rgb(80,170,255))
                    modes.forEachIndexed { i, label ->
                        val bw = (w - 42*u()) / 2; val x = 16*u() + (i % 2) * (bw + 10*u()); val y = 282*u() + (i / 2) * 92*u()
                        btn(c, "mgmode$i", x, y, bw, 78*u(), label, modeCols[i])
                    }
                    textFit(c, "10 questions · points, pièces et fans à gagner", w/2, 574*u(), w-40*u(), 15*u(), Color.rgb(110,50,130), false)
                } else if (!miniDone) {
                    rr(c, 20*u(), 112*u(), w-40*u(), 138*u(), 24*u(), Color.WHITE)
                    textFit(c, when (mathOp) { 0 -> "✖ Table de multiplication"; 1 -> "➕ Addition"; 2 -> "➖ Soustraction"; 3 -> "➗ Division"; else -> "🎓 Culture générale" },
                        w/2, 140*u(), w-70*u(), 15*u(), Color.rgb(130,100,160), false)
                    if (mathOp == 4) wrap(c, mathQuestion, w/2, 184*u(), w-76*u(), 21*u(), Color.rgb(90,35,120))
                    else textFit(c, mathQuestion, w/2, 198*u(), w-70*u(), 42*u(), Color.rgb(90,35,120))
                    val cols = listOf(Color.rgb(255,183,213), Color.rgb(186,225,255), Color.rgb(190,255,230), Color.rgb(255,224,130))
                    mathChoiceLabels.forEachIndexed { i, label ->
                        val bw = (w - 42*u()) / 2; val x = 16*u() + (i % 2) * (bw + 10*u()); val y = 276*u() + (i / 2) * 92*u()
                        val col = when {
                            mathFeedbackUntil > 0 && mathOp != 4 && i == mathChoices.indexOf(mathAnswer) -> Color.rgb(80,200,130)
                            mathFeedbackUntil > 0 && mathOp == 4 && i == mathAnswer -> Color.rgb(80,200,130)
                            mathFeedbackUntil > 0 && i == mathPicked -> Color.rgb(240,90,110)
                            else -> cols[i % cols.size]
                        }
                        btn(c, "mgchoice$i", x, y, bw, 78*u(), label, col, if (mathFeedbackUntil > 0 && (i == mathPicked || (mathOp == 4 && i == mathAnswer) || (mathOp != 4 && i == mathChoices.indexOf(mathAnswer)))) Color.WHITE else Color.rgb(90,35,120))
                    }
                    if (mathFeedback.isNotEmpty()) {
                        rr(c, 20*u(), 472*u(), w-40*u(), 104*u(), 20*u(), Color.argb(238,255,255,255))
                        wrap(c, mathFeedback, w/2, 508*u(), w-72*u(), 16*u(), Color.rgb(90,45,120))
                    } else {
                        textFit(c, "Bonne réponse : +10 pts, plus bonus de série 🔥", w/2, 508*u(), w-40*u(), 15*u(), Color.rgb(110,50,130), false)
                        textFit(c, "Total école : $mathRightTotal bonne(s) réponse(s)", w/2, 538*u(), w-40*u(), 14*u(), Color.rgb(130,100,160), false)
                    }
                }
            }
            9 -> drawTour(c, now)
            else -> {
                val pos = ((now-rhythmStart) % 1600) / 1600f
                val needle = if (pos < 0.5f) pos*2 else (1-pos)*2
                miniHeader(c, "Essai ${min(rhythmTry+1,10)}/10 · score $miniScore")
                rr(c, 24*u(), 250*u(), w-48*u(), 64*u(), 32*u(), Color.WHITE)
                rr(c, 24*u()+(w-48*u())*(rhythmZone-0.09f), 250*u(), (w-48*u())*0.18f, 64*u(), 20*u(), Color.rgb(255,105,160))
                paint.color=Color.rgb(90,35,120); paint.style=Paint.Style.FILL
                c.drawCircle(24*u()+(w-48*u())*needle, 282*u(), 18*u(), paint)
                textFit(c, "Touche quand le point est dans le rose !", w/2, 372*u(), w-40*u(), 17*u(), Color.rgb(110,50,130))
                if (miniMessage.isNotEmpty()) textFit(c, miniMessage, w/2, 410*u(), w-40*u(), 18*u(), Color.rgb(200,60,140))
                if (!miniDone) btn(c, "mgtap", w*0.18f, 450*u(), w*0.64f, 76*u(), "⚡ TOUCHE !", Color.rgb(255,105,160))
            }
        }
    }
    private val quizBank = listOf(
        Triple("Que crie le public avec des lightsticks ?", listOf("Le fanchant","Le silence","La météo"), 0),
        Triple("Un comeback, c'est…", listOf("Un nouveau retour musical","Un repas","Un examen"), 0),
        Triple("La photocard se glisse souvent dans…", listOf("Un album","Un frigo","Une chaussure"), 0),
        Triple("Le bias, c'est…", listOf("Ton membre préféré","Un instrument","Une danse"), 0),
        Triple("Avant de monter sur scène, on fait…", listOf("Des répétitions","Un marathon","La sieste géante"), 0),
        Triple("Un lightstick sert à…", listOf("Briller en concert","Cuisiner","Écrire"), 0),
        Triple("Le refrain est la partie…", listOf("Qu'on retient le mieux","Sans musique","Toujours chuchotée"), 0),
        Triple("Une chorégraphie, ce sont…", listOf("Les pas de danse","Les paroles","Les costumes seuls"), 0),
        Triple("Un fan meeting permet de…", listOf("Rencontrer les fans","Dormir","Faire les courses"), 0),
        Triple("Le concept d'un groupe, c'est…", listOf("Son univers et son style","Son âge","Son adresse"), 0)
    )

    private data class CultureQ(val q: String, val choices: List<String>, val good: Int, val explain: String)
    private val cultureBank = listOf(
        CultureQ("Quelle est la capitale de la Corée du Sud ?", listOf("Séoul", "Tokyo", "Pékin", "Bangkok"), 0, "Séoul est la capitale de la Corée du Sud, le pays de la K-pop !"),
        CultureQ("Quelle planète est surnommée la planète rouge ?", listOf("Vénus", "Mars", "Jupiter", "Mercure"), 1, "Mars paraît rouge à cause de la rouille de son sol."),
        CultureQ("Combien de côtés a un hexagone ?", listOf("5", "6", "7", "8"), 1, "Hexa veut dire six en grec : un hexagone a 6 côtés."),
        CultureQ("Quel océan borde l'ouest de la France ?", listOf("Pacifique", "Indien", "Atlantique", "Arctique"), 2, "La Bretagne et la côte ouest donnent sur l'océan Atlantique."),
        CultureQ("Qui a peint la Joconde ?", listOf("Picasso", "Monet", "Van Gogh", "Léonard de Vinci"), 3, "La Joconde est l'œuvre de Léonard de Vinci, artiste de la Renaissance."),
        CultureQ("Quel gaz les plantes absorbent-elles pour grandir ?", listOf("Dioxyde de carbone", "Hélium", "Azote pur", "Hydrogène"), 0, "Les plantes absorbent le CO₂ et rejettent de l'oxygène : la photosynthèse."),
        CultureQ("Combien de minutes y a-t-il dans 2 heures et demie ?", listOf("120", "140", "150", "180"), 2, "2 h = 120 min, plus 30 min : 150 minutes."),
        CultureQ("Quel est le plus long fleuve de France ?", listOf("La Seine", "La Loire", "Le Rhône", "La Garonne"), 1, "La Loire mesure environ 1 006 km, c'est le plus long fleuve français."),
        CultureQ("Dans quel pays se trouvent les pyramides de Gizeh ?", listOf("Mexique", "Grèce", "Égypte", "Turquie"), 2, "Les pyramides de Gizeh sont en Égypte, près du Caire."),
        CultureQ("Quel instrument mesure la température ?", listOf("Baromètre", "Thermomètre", "Compas", "Balance"), 1, "Le thermomètre mesure la température, en degrés Celsius."),
        CultureQ("Combien de joueurs d'une équipe de football sont sur le terrain ?", listOf("9", "10", "11", "12"), 2, "Une équipe de football joue à 11 contre 11."),
        CultureQ("Quel est le symbole chimique de l'eau ?", listOf("CO₂", "O₂", "H₂O", "NaCl"), 2, "H₂O : deux atomes d'hydrogène et un d'oxygène."),
        CultureQ("Quelle langue parle-t-on au Brésil ?", listOf("Espagnol", "Portugais", "Français", "Italien"), 1, "Au Brésil, la langue officielle est le portugais."),
        CultureQ("Qui a écrit « Le Petit Prince » ?", listOf("Victor Hugo", "Jules Verne", "Antoine de Saint-Exupéry", "Molière"), 2, "Antoine de Saint-Exupéry a écrit et dessiné Le Petit Prince."),
        CultureQ("Quel animal est le plus grand mammifère du monde ?", listOf("Éléphant", "Baleine bleue", "Girafe", "Hippopotame"), 1, "La baleine bleue peut mesurer plus de 25 mètres !"),
        CultureQ("En quelle année l'homme a-t-il marché sur la Lune ?", listOf("1959", "1969", "1979", "1989"), 1, "Le 20 juillet 1969, Apollo 11 se pose sur la Lune."),
        CultureQ("Quelle est la capitale du Japon ?", listOf("Kyoto", "Osaka", "Tokyo", "Nagoya"), 2, "Tokyo est la capitale du Japon."),
        CultureQ("Combien de continents compte-t-on le plus souvent ?", listOf("5", "6", "7", "8"), 2, "On compte le plus souvent 7 continents, dont l'Antarctique."),
        CultureQ("Quel organe pompe le sang dans le corps ?", listOf("Le foie", "Le cœur", "Le poumon", "Le rein"), 1, "Le cœur pompe le sang vers tout le corps."),
        CultureQ("Quelle note vient après le sol dans la gamme ?", listOf("Fa", "La", "Si", "Do"), 1, "Do, ré, mi, fa, sol, la, si : après le sol vient le la."),
        CultureQ("Quel pays a la plus grande population du monde ?", listOf("Chine", "États-Unis", "Inde", "Indonésie"), 2, "L'Inde a dépassé la Chine et compte plus de 1,4 milliard d'habitants."),
        CultureQ("Combien de faces a un cube ?", listOf("4", "6", "8", "12"), 1, "Un cube a 6 faces carrées, comme un dé."),
        CultureQ("Quel scientifique a formulé la loi de la gravitation ?", listOf("Einstein", "Newton", "Pasteur", "Galilée"), 1, "Isaac Newton a formulé la gravitation universelle au XVIIe siècle."),
        CultureQ("Quelle mer sépare la France de l'Angleterre ?", listOf("Mer du Nord", "Manche", "Méditerranée", "Mer Baltique"), 1, "La Manche sépare la côte nord de la France de l'Angleterre."),
        CultureQ("Quelle est la capitale de l'Espagne ?", listOf("Barcelone", "Madrid", "Séville", "Valence"), 1, "Madrid, au centre du pays, est la capitale de l'Espagne."),
        CultureQ("Quelle est la capitale de l'Italie ?", listOf("Venise", "Milan", "Rome", "Naples"), 2, "Rome, la ville éternelle, est la capitale de l'Italie."),
        CultureQ("Quelle est la capitale de l'Allemagne ?", listOf("Munich", "Berlin", "Hambourg", "Cologne"), 1, "Berlin est la capitale de l'Allemagne, réunifiée en 1990."),
        CultureQ("Quelle est la capitale du Canada ?", listOf("Toronto", "Montréal", "Vancouver", "Ottawa"), 3, "Piège classique : la capitale du Canada est Ottawa, pas Toronto !"),
        CultureQ("Quelle est la capitale de l'Australie ?", listOf("Sydney", "Canberra", "Melbourne", "Perth"), 1, "Autre piège : la capitale de l'Australie est Canberra."),
        CultureQ("Quelle est la capitale de l'Égypte ?", listOf("Alexandrie", "Le Caire", "Louxor", "Assouan"), 1, "Le Caire, au bord du Nil, est la capitale de l'Égypte."),
        CultureQ("En quelle année commence la Révolution française ?", listOf("1689", "1789", "1889", "1989"), 1, "1789 : la prise de la Bastille a lieu le 14 juillet 1789."),
        CultureQ("En quelle année se termine la Seconde Guerre mondiale ?", listOf("1918", "1939", "1945", "1953"), 2, "La Seconde Guerre mondiale se termine en 1945."),
        CultureQ("En quelle année tombe le mur de Berlin ?", listOf("1979", "1989", "1999", "2009"), 1, "Le mur de Berlin tombe le 9 novembre 1989."),
        CultureQ("Quelle est la plus haute montagne du monde ?", listOf("Mont Blanc", "Kilimandjaro", "Everest", "Fuji"), 2, "L'Everest, dans l'Himalaya, culmine à 8 849 mètres."),
        CultureQ("Quel est le plus grand désert chaud du monde ?", listOf("Gobi", "Sahara", "Kalahari", "Atacama"), 1, "Le Sahara, en Afrique du Nord, est le plus grand désert chaud."),
        CultureQ("Qui a écrit les fables du Corbeau et du Renard ?", listOf("Molière", "La Fontaine", "Perrault", "Voltaire"), 1, "Jean de La Fontaine a écrit ces fables célèbres au XVIIe siècle."),
        CultureQ("Combien de secondes y a-t-il dans une heure ?", listOf("600", "3 000", "3 600", "6 000"), 2, "60 minutes × 60 secondes = 3 600 secondes."),
        CultureQ("Quel pays a inventé les Jeux olympiques antiques ?", listOf("Italie", "Grèce", "Égypte", "France"), 1, "Les Jeux olympiques sont nés en Grèce antique, à Olympie.")
    )
    private fun startMathMode(mode: Int) {
        if (miniIdx != 8 || miniDone) return
        mathMode = mode; mathPos = 0; mathRight = 0; mathStreak = 0; mathBestStreak = 0
        miniScore = 0; mathFeedback = ""; mathPicked = -1; mathFeedbackUntil = 0
        if (mode == 5) cultureOrder = cultureBank.indices.shuffled().take(10)
        newMathQuestion(); Sfx.sparkle()
    }
    private fun newMathQuestion() {
        mathPicked = -1; mathFeedback = ""
        if (mathMode == 5) {
            val q = cultureBank[cultureOrder[mathPos]]
            mathOp = 4; mathQuestion = q.q; mathChoiceLabels = q.choices; mathAnswer = q.good; mathExplain = q.explain
            mathChoices = q.choices.indices.toList(); return
        }
        mathOp = if (mathMode == 4) Random.nextInt(4) else mathMode
        val level = (when { mathPos < 3 -> 0; mathPos < 7 -> 1; else -> 2 } + if (mathStreak >= 4) 1 else 0).coerceAtMost(2)
        when (mathOp) {
            0 -> { // Multiplication : tables
                mathA = when (level) { 0 -> Random.nextInt(2, 6); 1 -> Random.nextInt(3, 10); else -> listOf(6,7,8,9,11,12).random() }
                mathB = when (level) { 0 -> Random.nextInt(2, 10); 1 -> Random.nextInt(3, 10); else -> Random.nextInt(4, 10) }
                mathAnswer = mathA * mathB
                mathQuestion = "$mathA × $mathB = ?"
                mathExplain = "Astuce : $mathA × $mathB, c'est $mathA × ${mathB - 1} + $mathA = ${mathA * (mathB - 1)} + $mathA = $mathAnswer."
            }
            1 -> { // Addition
                mathA = when (level) { 0 -> Random.nextInt(7, 50); 1 -> Random.nextInt(25, 90); else -> Random.nextInt(57, 190) }
                mathB = when (level) { 0 -> Random.nextInt(6, 40); 1 -> Random.nextInt(18, 80); else -> Random.nextInt(38, 150) }
                mathAnswer = mathA + mathB
                mathQuestion = "$mathA + $mathB = ?"
                val tens = (mathB / 10) * 10; val units = mathB % 10
                mathExplain = "Astuce : $mathA + $tens = ${mathA + tens}, puis + $units = $mathAnswer."
            }
            2 -> { // Soustraction, résultat toujours positif
                mathA = when (level) { 0 -> Random.nextInt(15, 61); 1 -> Random.nextInt(42, 121); else -> Random.nextInt(85, 221) }
                mathB = Random.nextInt(6, mathA - 3)
                mathAnswer = mathA - mathB
                mathQuestion = "$mathA − $mathB = ?"
                mathExplain = "Astuce : compte de $mathB jusqu'à $mathA, l'écart est $mathAnswer. Vérifie : $mathAnswer + $mathB = $mathA."
            }
            else -> { // Division exacte, inverse de la multiplication
                mathB = when (level) { 0 -> Random.nextInt(2, 7); 1 -> Random.nextInt(3, 10); else -> Random.nextInt(4, 13) }
                val quotient = when (level) { 0 -> Random.nextInt(2, 10); 1 -> Random.nextInt(3, 11); else -> Random.nextInt(6, 13) }
                mathA = mathB * quotient; mathAnswer = quotient
                mathQuestion = "$mathA ÷ $mathB = ?"
                mathExplain = "Astuce : cherche la table de $mathB. $quotient × $mathB = $mathA, donc $mathA ÷ $mathB = $quotient."
            }
        }
        val wrong = linkedSetOf<Int>()
        val offsets = listOf(1, -1, 2, -2, 10, -10, mathA, mathB, 5, -5, 3, -3).shuffled()
        for (o in offsets) { val v = mathAnswer + o; if (v >= 0 && v != mathAnswer) wrong.add(v); if (wrong.size >= 3) break }
        var extra = 4
        while (wrong.size < 3) { val v = mathAnswer + extra; if (v != mathAnswer) wrong.add(v); extra += 3 }
        mathChoices = (wrong.toList() + mathAnswer).shuffled()
        mathChoiceLabels = mathChoices.map { it.toString() }
    }
    private fun mathChoice(i: Int) {
        if (miniIdx != 8 || miniDone || mathMode < 0 || mathFeedbackUntil > 0 || i !in mathChoiceLabels.indices) return
        mathPicked = i; mathAnsweredTotal++
        val good = if (mathOp == 4) i == mathAnswer else mathChoices.getOrNull(i) == mathAnswer
        if (good) {
            mathRight++; mathRightTotal++; mathStreak++; mathBestStreak = max(mathBestStreak, mathStreak)
            val gain = 10 + min(10, (mathStreak - 1) * 2)
            miniScore += gain; Sfx.perfect(); burst(width/2f, 240*u(), Color.rgb(80,170,255))
            mathFeedback = "Bravo ! +$gain pts ${if (mathStreak >= 2) "· série 🔥$mathStreak " else ""}· $mathExplain"
        } else {
            mathStreak = 0; Sfx.miss()
            val rightLabel = if (mathOp == 4) mathChoiceLabels[mathAnswer] else mathAnswer.toString()
            mathFeedback = "Pas grave, on apprend ! La bonne réponse : $rightLabel. $mathExplain"
        }
        mathPos++; mathFeedbackUntil = SystemClock.elapsedRealtime() + 2100; save()
    }
    private fun miniCell(i: Int) {
        if (miniDone || i < 0) return
        val now = SystemClock.elapsedRealtime()
        when (miniIdx) {
            0, 4 -> if (i == miniTarget) { miniScore++; miniTarget = Random.nextInt(12); miniTargetAt = now; Sfx.good(); burst(width/2f, 260*u(), Color.rgb(255,105,160)) } else Sfx.miss()
            1 -> {
                if (i in memMatched || i==memFirst || memSecond>=0 || i>=memCards.size) return
                if (memFirst < 0) { memFirst=i; Sfx.good() } else {
                    memMoves++
                    if (memCards[memFirst]==memCards[i]) { memMatched.add(memFirst); memMatched.add(i); memFirst=-1; miniScore=memMatched.size/2; Sfx.perfect(); if (memMatched.size==12) finishMini() }
                    else { memSecond=i; memLockUntil=now+750; Sfx.miss() }
                }
            }
            2 -> {
                if (now < simonShowStart + simonSeq.size*650L) return
                if (i == simonSeq[simonInput]) { simonInput++; Sfx.good()
                    if (simonInput >= simonSeq.size) { miniScore=simonSeq.size; if (simonSeq.size>=7) finishMini() else { simonSeq.add(Random.nextInt(4)); simonInput=0; simonShowStart=now+700; Sfx.sparkle() } }
                } else { miniScore=max(0,simonSeq.size-1); Sfx.miss(); finishMini() }
            }
            5 -> {
                if (now < bubbleShowUntil) return
                if (i == bubbleRecipe[bubbleInput]) { bubbleInput++; Sfx.good()
                    if (bubbleInput>=bubbleRecipe.size) { miniRound++; miniScore=miniRound; if (miniRound>=3) finishMini() else newBubble() }
                } else { Sfx.miss(); bubbleInput=0; bubbleShowUntil=now+1800 }
            }
            9 -> {
                if (tourPhase != 1 || i !in tourPins.indices) return
                tourPicked = i; tourPhase = 2; tourPhaseUntil = now + 2800; tourAnsweredTotal++
                if (tourPins[i] == tourOrder[miniRound]) {
                    tourRight++; tourRightTotal++; tourStreak++; tourBestStreak = max(tourBestStreak, tourStreak)
                    miniScore += 15 + min(tourStreak - 1, 4) * 2
                    Sfx.perfect(); burst(width / 2f, 260 * u(), Color.rgb(60, 190, 170))
                } else { tourStreak = 0; Sfx.miss() }
                save()
            }
            6 -> {
                starAttempts++
                if (i == miniTarget) { miniScore += max(20, 110-starAttempts*15); Sfx.perfect(); miniRound++; starAttempts=0; miniTarget=Random.nextInt(9); starHint="Trouvée ! ⭐"; if (miniRound>=5) finishMini() }
                else { val d=abs(i%3-miniTarget%3)+abs(i/3-miniTarget/3); starHint=if(d<=1)"Très chaud 🔥" else if(d==2)"Tiède 🌤" else "Froid ❄"; Sfx.miss() }
            }
        }
    }
    private fun miniChoice(i: Int) {
        if (miniIdx == 8) { mathChoice(i); return }
        if (miniIdx != 3 || miniDone || quizPos >= quizOrder.size) return
        val q = quizBank[quizOrder[quizPos]]
        // Mélange stable par question : la bonne réponse n'est pas toujours en premier.
        val order = listOf(0,1,2).sortedBy { (it*7 + quizOrder[quizPos]*3) % 5 }
        if (order.getOrNull(i) == q.third) { miniScore++; miniMessage="Bonne réponse ! 💗"; Sfx.perfect() } else { miniMessage="La bonne réponse : ${q.second[q.third]}"; Sfx.miss() }
        quizPos++
        if (quizPos>=quizOrder.size) finishMini()
    }
    private fun miniTap() {
        if (miniIdx != 7 || miniDone) return
        val now=SystemClock.elapsedRealtime(); val pos=((now-rhythmStart)%1600)/1600f; val needle=if(pos<0.5f)pos*2 else (1-pos)*2
        val dist=abs(needle-rhythmZone)
        val gain=when { dist<0.035f->100; dist<0.09f->70; dist<0.16f->35; else->5 }
        miniScore+=gain; miniMessage=when { gain==100->"PARFAIT ! ⚡ +100"; gain==70->"Super ! +70"; gain==35->"Bien ! +35"; else->"Presque ! +5" }
        if (gain>=70) Sfx.perfect() else Sfx.good()
        rhythmTry++; rhythmZone=0.2f+Random.nextFloat()*0.6f; rhythmStart=now
        if (rhythmTry>=10) finishMini()
    }

    // ----- Actions -----
    private fun cycle(cur: Int, delta: Int, size: Int): Int = ((cur + delta) % size + size) % size

    private fun activity(id: String) {
        if (id == "act_rest") {
            if (mood >= 100) { popup = "Tu es déjà en pleine forme ! 🌞"; return }
            mood = min(100, mood + 25); activities++
            popup = "Un bubble tea, un câlin au chat, et ça repart ! 🧋 Humeur +25"
            Sfx.sparkle(); save(); return
        }
        if (energy <= 0) { popup = "Tu n'as plus d'énergie aujourd'hui. Dors pour récupérer 🌙"; return }
        energy -= 1; activities++; xp += 12
        val gain = 3 + Random.nextInt(4) + if (mood >= 70) 2 else 0
        popup = when (id) {
            "act_vocal" -> { vocal += gain; "Cours de chant : ta voix devient plus claire ! 🎤 Chant +$gain" }
            "act_dance" -> { dance += gain; "Chorégraphie répétée jusqu'à la perfection ! 💃 Danse +$gain" }
            "act_style" -> { style += gain; "Essayage de tenues avec la styliste ! 👗 Style +$gain" }
            "act_fans" -> { charisma += gain; val f = 10 + charisma / 4; fans += f; "Fan meeting tout doux : +$f fans ❤ Charme +$gain" }
            else -> { val f = 18 + charisma / 3; fans += f; val cn = 15 + Random.nextInt(25); coins += cn; "Ta vidéo danse devient virale ! 📱 +$f fans, +$cn pièces" }
        }
        mood = max(0, mood - 4)
        Sfx.good()
        save()
        if (Random.nextFloat() < 0.28f) pendingEvent = Random.nextInt(events.size)
    }

    private fun resolveEvent(choice: Int) {
        val idx = pendingEvent
        pendingEvent = -1
        popup = when (idx) {
            0 -> if (choice == 0) { charisma += 3; mood = min(100, mood + 10); "Elle te serre fort dans ses bras. Charme +3, Humeur +10 💗" }
                 else { dance += 3; mood = min(100, mood + 10); "Vous dansez en riant toutes les deux ! Danse +3 💃" }
            1 -> if (choice == 0) { fans += 25; "Le fan est ravi, il montre ta réponse à tout le monde ! +25 fans ❤" }
                 else { mood = min(100, mood + 15); "Le portrait te donne le sourire chaque matin. Humeur +15 🌞" }
            2 -> if (choice == 0) { vocal += 4; fans += 40; "Solo réussi, toute l'école applaudit ! Chant +4, +40 fans 🎤" }
                 else { vocal += 6; "La répétition paie : ta voix progresse fort. Chant +6 🎵" }
            3 -> if (choice == 0) { vocal += 3; mood = min(100, mood + 8); "Concert improvisé dans le salon ! Chant +3 🎤" }
                 else { dance += 4; "Nouvelle choré inventée sous la pluie ! Danse +4 💃" }
            else -> if (choice == 0) { charisma += 4; fans += 35; "Ton sourire passe à la télé ! Charme +4, +35 fans 📺" }
                    else { style += 3; charisma += 2; "Tu apprends plein de secrets de pro. Style +3, Charme +2 ✨" }
        }
        xp += 10
        Sfx.sparkle()
        save()
    }

    private fun handle(id: String) {
        if (id.startsWith("lane")) { id.removePrefix("lane").toIntOrNull()?.let { tapLane(it) }; return }
        Sfx.blip(990.0, 70, 0.3f)
        when {
            id == "popok" -> { popup = null; popupCard = -1 }
            id == "event0" -> resolveEvent(0)
            id == "event1" -> resolveEvent(1)
            id == "sound" -> {
                soundOn = !soundOn; Sfx.soundEnabled = soundOn; save()
                if (soundOn) startMenuMusic() else { music.stop(); jukeboxSong = -1 }
            }
            id == "help" -> screen = Screen.HELP
            id == "create" -> { outfitIdx = 0; resetOnStart = false; createTab = 0; createReturn = Screen.TITLE; screen = Screen.CREATE }
            id == "newgame" -> { resetOnStart = true; createTab = 0; createReturn = Screen.TITLE; screen = Screen.CREATE }
            id == "continue" -> screen = Screen.HUB
            id.startsWith("tab") && id.removePrefix("tab").toIntOrNull() != null ->
                createTab = id.removePrefix("tab").toInt().coerceIn(0, 5)
            id == "face" -> { createTab = 0; createReturn = Screen.WARDROBE; screen = Screen.CREATE }
            id == "start" -> {
                if ((createReturn == Screen.WARDROBE || createReturn == Screen.IDOL3D) && created) {
                    ownedOutfits.add(outfitIdx); screen = createReturn; Sfx.sparkle(); save()
                } else {
                val fresh = !created || resetOnStart
                created = true; resetOnStart = false
                if (fresh) {
                    day = 1; energy = 5; coins = 200; fans = 0; xp = 0; mood = 80
                    vocal = 10; dance = 10; charisma = 10; style = 10
                    ownedOutfits = mutableSetOf(0, 1); cardCounts = IntArray(CARDS.size)
                    bestScores = IntArray(Songs.list.size); plays = 0; pulls = 0; activities = 0
                    claimedQuests = mutableSetOf(); miniPlays = 0; miniWins = 0; idolPoints = 0; bestMini = IntArray(10); mathRightTotal = 0; mathAnsweredTotal = 0; tourRightTotal = 0; tourAnsweredTotal = 0
                    miniStreak = 0; miniBestStreak = 0; groupBond = 0; miniChallenges = 0; challengeDoneDay = 0
                }
                ownedOutfits.add(outfitIdx)
                screen = Screen.HUB
                popup = "Bienvenue chez ${GROUP_NAMES[groupIdx]}, ${STAGE_NAMES[nameIdx]} ! Entraîne-toi chaque jour et monte sur scène pour gagner des fans 🌟"
                Sfx.sparkle(); save()
                }
            }
            id == "back" && screen == Screen.KARAOKE -> closeKaraoke()
            id == "back" -> {
                screen = when (screen) {
                    Screen.CREATE -> createReturn
                    Screen.HELP -> if (created) Screen.HUB else Screen.TITLE
                    Screen.MINI_PLAY -> Screen.MINIGAMES
                    else -> Screen.HUB
                }
                if (screen == Screen.HUB && jukeboxSong >= 0) { jukeboxSong = -1; startMenuMusic() }
            }
            id == "title" -> screen = Screen.TITLE
            id == "hub" -> { screen = Screen.HUB; startMenuMusic() }
            id == "stage" -> screen = Screen.STAGE_SELECT
            id == "quitstage" -> { music.stop(); screen = Screen.STAGE_SELECT; startMenuMusic() }
            id == "again" -> startSong(songIdx)
            id == "wardrobe" -> screen = Screen.WARDROBE
            id == "cards" -> screen = Screen.CARDS
            id == "quests" -> screen = Screen.QUESTS
            id == "jukebox" -> screen = Screen.JUKEBOX
            id == "sleep" -> {
                day++; energy = 5; mood = min(100, mood + 30)
                val bonus = 30 + fans / 200
                coins += bonus
                popup = "Jour $day 🌞 Tu te réveilles en forme ! Bonus du matin : +$bonus pièces. ${rank()}"
                Sfx.sparkle(); save()
            }
            id == "minigames" -> screen = Screen.MINIGAMES
            id == "karaoke" -> openKaraoke()
            id == "photo" -> { screen = Screen.PHOTO; photoMessage = "" }
            id == "idol3d" -> { idol3dReturn = screen; screen = Screen.IDOL3D; Sfx.sparkle() }
            id == "preview3d" -> { preview3d = !preview3d; save(); Sfx.sparkle() }
            id == "idol3d_auto" -> {
                val nowMs = SystemClock.elapsedRealtime()
                if (idol3dAuto) idol3dYaw = currentIdol3DYaw() else idol3dYaw -= (nowMs % 360000) / 1400f
                idol3dAuto = !idol3dAuto; save()
            }
            id == "idol3d_dance" -> { idol3dDance = !idol3dDance; save() }
            id == "idol3d_pose" -> idol3dPoseIdx = cycle(idol3dPoseIdx, 1, 6)
            id == "idol3d_group" -> { idol3dGroup = !idol3dGroup; save() }
            id == "idol3d_zoom-" -> idol3dZoom = max(0.72f, idol3dZoom - 0.12f)
            id == "idol3d_zoom+" -> idol3dZoom = min(1.30f, idol3dZoom + 0.12f)
            id == "idol3d_look" -> { createTab = 0; createReturn = Screen.IDOL3D; screen = Screen.CREATE }
            id == "photo_camera" -> launchCamera()
            id == "photo_gallery" -> launchGallery()
            id == "photo_filter" -> { photoFilter = cycle(photoFilter, 1, PHOTO_FILTERS.size); Sfx.sparkle() }
            id == "photo_accessory" -> { photoAccessory = cycle(photoAccessory, 1, PHOTO_ACCESSORIES.size); Sfx.sparkle() }
            id == "photo_bg" -> { photoBg = cycle(photoBg, 1, PHOTO_BGS.size); Sfx.sparkle() }
            id == "photo_save" -> savePhotoCard()
            id == "photo_delete" -> { photoBitmap = null; photoMessage = "Photo retirée du studio 💗"; Sfx.sparkle() }
            id == "kara_prev" || id == "kara_next" -> {
                if (karaState == 0 || karaState == 4) {
                    val unlocked = Songs.list.indices.filter { fans >= Songs.list[it].unlockFans }
                    val pos = unlocked.indexOf(karaSong).coerceAtLeast(0)
                    val next = cycle(pos, if (id == "kara_next") 1 else -1, unlocked.size)
                    karaSong = unlocked[next]
                    karaRaw = null; karaProcessed = null; karaState = 0; karaStars = 0; karaJudge = null
                    if (unlocked.size == 1) popup = "Les autres chansons se débloquent en gagnant des fans sur scène ❤"
                }
            }
            id.startsWith("kara_mode") -> {
                val m = id.removePrefix("kara_mode").toIntOrNull() ?: 1
                if (m != karaMode && karaState != 2 && karaState != 3 && karaState != 5 && karaState != 6) {
                    karaMode = m
                    if (karaRaw != null) processTake(reward = false)
                }
            }
            id == "kara_record" -> if (karaState == 0 || karaState == 4 || karaState == 6) askRecord()
            id == "kara_stop" -> karaStopFlag = true
            id == "kara_cancel" -> { karaToken++; karaState = 0 }
            id == "kara_play" -> if (karaState == 4 || karaState == 6) playTake()
            id == "kara_stopplay" -> { voicePlayer.stop(); music.stop(); karaState = 4 }
            id == "kara_wait" -> { }
            id == "minichallenge" -> startMini(dailyChallengeIdx())
            id == "miniidol" -> cheerMini()
            id == "miniagain" -> startMini(miniIdx)
            id == "mininext" -> startMini((miniIdx + 1) % miniDefs().size)
            id == "minilist" -> screen = Screen.MINIGAMES
            id.startsWith("mini") && id.removePrefix("mini").toIntOrNull() != null -> startMini(id.removePrefix("mini").toInt())
            id.startsWith("mgcell") -> miniCell(id.removePrefix("mgcell").toIntOrNull() ?: -1)
            id.startsWith("mgchoice") -> miniChoice(id.removePrefix("mgchoice").toIntOrNull() ?: -1)
            id.startsWith("mgmode") -> startMathMode(id.removePrefix("mgmode").toIntOrNull() ?: -1)
            id == "mgtap" -> miniTap()
            id.startsWith("act_") -> activity(id)
            id.startsWith("play") && id.removePrefix("play").toIntOrNull() != null -> startSong(id.removePrefix("play").toInt())
            id.startsWith("locked") && id.removePrefix("locked").toIntOrNull() != null -> {
                val i = id.removePrefix("locked").toInt()
                popup = "« ${Songs.list[i].title} » se débloque à ${Songs.list[i].unlockFans} fans. Encore ${Songs.list[i].unlockFans - fans} fans à gagner ❤"
            }
            id.startsWith("juke") && id.removePrefix("juke").toIntOrNull() != null -> {
                val i = id.removePrefix("juke").toInt()
                if (fans < Songs.list[i].unlockFans) {
                    popup = "Cette chanson se débloque à ${Songs.list[i].unlockFans} fans ❤"
                } else if (jukeboxSong == i) {
                    jukeboxSong = -1; startMenuMusic()
                } else {
                    jukeboxSong = i
                    if (soundOn) { music.volume = 1.0f; music.start(Songs.list[i], SystemClock.elapsedRealtime(), true, 16.0 * 60.0 / Songs.list[i].bpm) }
                }
            }
            id.startsWith("outfit") && id.length == 7 && id[6].isDigit() -> {
                val i = id.removePrefix("outfit").toInt()
                if (ownedOutfits.contains(i)) { outfitIdx = i; Sfx.sparkle() }
                else if (coins >= OUTFITS[i].price) {
                    coins -= OUTFITS[i].price; ownedOutfits.add(i); outfitIdx = i; style += 2
                    popup = "Nouvelle tenue « ${OUTFITS[i].name} » ! Tu es magnifique 👗 Style +2"
                    Sfx.coin()
                } else popup = "Il te faut ${OUTFITS[i].price} pièces pour « ${OUTFITS[i].name} ». Monte sur scène pour en gagner 🪙"
                save()
            }
            id.startsWith("hair") && id.removePrefix("hair").toIntOrNull() != null -> { hairColor = id.removePrefix("hair").toInt().coerceIn(0, HAIR_COLORS.size - 1); presetIdx = 8; save() }
            id == "hairstyle+" -> { hairStyle = cycle(hairStyle, 1, HAIR_STYLES.size); save() }
            id == "pull" -> {
                if (coins < 80) { popup = "Un paquet coûte 80 pièces. Monte sur scène pour en gagner 🪙" }
                else {
                    coins -= 80; pulls++
                    val roll = Random.nextFloat()
                    val pool = when {
                        roll < 0.06f -> CARDS.indices.filter { CARDS[it].rarity == "Légendaire" }
                        roll < 0.22f -> CARDS.indices.filter { CARDS[it].rarity == "Épique" }
                        roll < 0.50f -> CARDS.indices.filter { CARDS[it].rarity == "Rare" }
                        else -> CARDS.indices.filter { CARDS[it].rarity == "Commune" }
                    }
                    val idx = pool[Random.nextInt(pool.size)]
                    val dup = cardCounts[idx] > 0
                    cardCounts[idx]++
                    if (dup) coins += 30
                    popupCard = idx
                    popup = if (dup) "Tu avais déjà ${CARDS[idx].member} : +30 pièces en échange 🪙"
                            else "Nouvelle photocard de ${CARDS[idx].member}, ${CARDS[idx].role} du groupe ! 💗"
                    Sfx.sparkle(); save()
                }
            }
            id.startsWith("quest") && id.removePrefix("quest").toIntOrNull() != null -> {
                val i = id.removePrefix("quest").toInt()
                val q = quests()[i]
                if (!claimedQuests.contains(i) && q.progress() >= q.target) {
                    claimedQuests.add(i); coins += q.reward
                    popup = "Mission accomplie ! +${q.reward} pièces 🎯"
                    Sfx.coin(); save()
                }
            }
            // options création
            id == "name+" -> nameIdx = cycle(nameIdx, 1, STAGE_NAMES.size)
            id == "name-" -> nameIdx = cycle(nameIdx, -1, STAGE_NAMES.size)
            id == "group+" -> groupIdx = cycle(groupIdx, 1, GROUP_NAMES.size)
            id == "group-" -> groupIdx = cycle(groupIdx, -1, GROUP_NAMES.size)
            id == "concept+" -> conceptIdx = cycle(conceptIdx, 1, CONCEPTS.size)
            id == "concept-" -> conceptIdx = cycle(conceptIdx, -1, CONCEPTS.size)
            id == "hairc+" -> hairColor = cycle(hairColor, 1, HAIR_COLORS.size)
            id == "hairc-" -> hairColor = cycle(hairColor, -1, HAIR_COLORS.size)
            id == "hairstyle-" -> hairStyle = cycle(hairStyle, -1, HAIR_STYLES.size)
            id == "skin+" -> skin = cycle(skin, 1, SKINS.size)
            id == "skin-" -> skin = cycle(skin, -1, SKINS.size)
            id == "outfit+" || id == "outfit-" -> {
                val owned = ownedOutfits.sorted().ifEmpty { listOf(0) }
                val pos = owned.indexOf(outfitIdx).coerceAtLeast(0)
                outfitIdx = owned[cycle(pos, if (id == "outfit+") 1 else -1, owned.size)]
            }
            id == "eyes+" -> eyeStyle = cycle(eyeStyle, 1, EYE_STYLES.size)
            id == "eyes-" -> eyeStyle = cycle(eyeStyle, -1, EYE_STYLES.size)
            id == "eyec+" -> eyeColor = cycle(eyeColor, 1, EYE_COLORS.size)
            id == "eyec-" -> eyeColor = cycle(eyeColor, -1, EYE_COLORS.size)
            id == "blush+" -> blushStyle = cycle(blushStyle, 1, BLUSH_STYLES.size)
            id == "blush-" -> blushStyle = cycle(blushStyle, -1, BLUSH_STYLES.size)
            id == "mouth+" -> mouthStyle = cycle(mouthStyle, 1, MOUTH_STYLES.size)
            id == "mouth-" -> mouthStyle = cycle(mouthStyle, -1, MOUTH_STYLES.size)
            id == "mark+" -> faceMark = cycle(faceMark, 1, FACE_MARKS.size)
            id == "mark-" -> faceMark = cycle(faceMark, -1, FACE_MARKS.size)
            id == "faceshape+" -> faceShape = cycle(faceShape, 1, FACE_SHAPES.size)
            id == "faceshape-" -> faceShape = cycle(faceShape, -1, FACE_SHAPES.size)
            id == "finish+" -> skinFinish = cycle(skinFinish, 1, SKIN_FINISH.size)
            id == "finish-" -> skinFinish = cycle(skinFinish, -1, SKIN_FINISH.size)
            id == "brows+" -> browStyle = cycle(browStyle, 1, BROW_STYLES.size)
            id == "brows-" -> browStyle = cycle(browStyle, -1, BROW_STYLES.size)
            id == "lashes+" -> lashStyle = cycle(lashStyle, 1, LASH_STYLES.size)
            id == "lashes-" -> lashStyle = cycle(lashStyle, -1, LASH_STYLES.size)
            id == "liner+" -> linerStyle = cycle(linerStyle, 1, LINER_STYLES.size)
            id == "liner-" -> linerStyle = cycle(linerStyle, -1, LINER_STYLES.size)
            id == "shadow+" -> shadowStyle = cycle(shadowStyle, 1, SHADOW_NAMES.size)
            id == "shadow-" -> shadowStyle = cycle(shadowStyle, -1, SHADOW_NAMES.size)
            id == "lip+" -> lipColor = cycle(lipColor, 1, LIP_NAMES.size)
            id == "lip-" -> lipColor = cycle(lipColor, -1, LIP_NAMES.size)
            id == "nose+" -> noseStyle = cycle(noseStyle, 1, NOSE_STYLES.size)
            id == "nose-" -> noseStyle = cycle(noseStyle, -1, NOSE_STYLES.size)
            id == "hairlen+" -> hairLength = cycle(hairLength, 1, HAIR_LENGTHS.size)
            id == "hairlen-" -> hairLength = cycle(hairLength, -1, HAIR_LENGTHS.size)
            id == "hairtex+" -> hairTexture = cycle(hairTexture, 1, HAIR_TEXTURES.size)
            id == "hairtex-" -> hairTexture = cycle(hairTexture, -1, HAIR_TEXTURES.size)
            id == "fringe+" -> fringeStyle = cycle(fringeStyle, 1, FRINGES.size)
            id == "fringe-" -> fringeStyle = cycle(fringeStyle, -1, FRINGES.size)
            id == "hairacc+" -> hairAccessory = cycle(hairAccessory, 1, HAIR_ACCESSORIES.size)
            id == "hairacc-" -> hairAccessory = cycle(hairAccessory, -1, HAIR_ACCESSORIES.size)
            id == "hairshine+" -> hairShine = cycle(hairShine, 1, HAIR_SHINES.size)
            id == "hairshine-" -> hairShine = cycle(hairShine, -1, HAIR_SHINES.size)
            id == "expression+" -> expression = cycle(expression, 1, EXPRESSIONS.size)
            id == "expression-" -> expression = cycle(expression, -1, EXPRESSIONS.size)
            id == "pose+" -> poseStyle = cycle(poseStyle, 1, POSE_STYLES.size)
            id == "pose-" -> poseStyle = cycle(poseStyle, -1, POSE_STYLES.size)
            id == "aura+" -> auraStyle = cycle(auraStyle, 1, AURA_STYLES.size)
            id == "aura-" -> auraStyle = cycle(auraStyle, -1, AURA_STYLES.size)
            id == "top+" -> topStyle = cycle(topStyle, 1, TOP_STYLES.size)
            id == "top-" -> topStyle = cycle(topStyle, -1, TOP_STYLES.size)
            id == "bottom+" -> bottomStyle = cycle(bottomStyle, 1, BOTTOM_STYLES.size)
            id == "bottom-" -> bottomStyle = cycle(bottomStyle, -1, BOTTOM_STYLES.size)
            id == "shoes+" -> shoeStyle = cycle(shoeStyle, 1, SHOE_STYLES.size)
            id == "shoes-" -> shoeStyle = cycle(shoeStyle, -1, SHOE_STYLES.size)
            id == "jewel+" -> jewelryStyle = cycle(jewelryStyle, 1, JEWELRY_STYLES.size)
            id == "jewel-" -> jewelryStyle = cycle(jewelryStyle, -1, JEWELRY_STYLES.size)
            id == "mic+" -> micStyle = cycle(micStyle, 1, MIC_NAMES.size)
            id == "mic-" -> micStyle = cycle(micStyle, -1, MIC_NAMES.size)
            id == "bag+" -> bagStyle = cycle(bagStyle, 1, BAG_STYLES.size)
            id == "bag-" -> bagStyle = cycle(bagStyle, -1, BAG_STYLES.size)
            id == "studiobg+" -> studioBg = cycle(studioBg, 1, STUDIO_BGS.size)
            id == "studiobg-" -> studioBg = cycle(studioBg, -1, STUDIO_BGS.size)
            id == "studiolight+" -> studioLight = cycle(studioLight, 1, STUDIO_LIGHTS.size)
            id == "studiolight-" -> studioLight = cycle(studioLight, -1, STUDIO_LIGHTS.size)
            id == "studiocam+" -> studioCamera = cycle(studioCamera, 1, STUDIO_CAMERAS.size)
            id == "studiocam-" -> studioCamera = cycle(studioCamera, -1, STUDIO_CAMERAS.size)
            id == "studioframe+" -> studioFrame = cycle(studioFrame, 1, STUDIO_FRAMES.size)
            id == "studioframe-" -> studioFrame = cycle(studioFrame, -1, STUDIO_FRAMES.size)
            id == "studiomood+" -> studioMood = cycle(studioMood, 1, STUDIO_MOODS.size)
            id == "studiomood-" -> studioMood = cycle(studioMood, -1, STUDIO_MOODS.size)
            id == "studiopart+" -> studioParticles = cycle(studioParticles, 1, STUDIO_PARTICLES.size)
            id == "studiopart-" -> studioParticles = cycle(studioParticles, -1, STUDIO_PARTICLES.size)
            id == "preset+" -> applyPreset(if (presetIdx >= 8) 0 else cycle(presetIdx, 1, 8))
            id == "preset-" -> applyPreset(if (presetIdx >= 8) 7 else cycle(presetIdx, -1, 8))
            id == "randomlook+" || id == "randomlook-" -> randomizeLook()
        }
        if (screen == Screen.CREATE && (id.endsWith("+") || id.endsWith("-")) &&
            !id.startsWith("preset") && !id.startsWith("name") && !id.startsWith("group") &&
            !id.startsWith("concept") && !id.startsWith("studio") && !id.startsWith("randomlook")) presetIdx = 8
        if (screen == Screen.CREATE && created) save()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val action = event.actionMasked
        val scaleY = if (height > 0) ((height - insetTop - insetBottom) / height.toFloat()).coerceIn(0.7f, 1f) else 1f
        fun touchY(idx: Int) = (event.getY(idx) - insetTop) / scaleY
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            val idx = event.actionIndex
            val x = event.getX(idx)
            val y = touchY(idx)
            val modal = popup != null || pendingEvent >= 0
            // Cibles élargies dans les fenêtres : valider doit être facile au doigt.
            val pad = if (modal) 16 * u() else 4 * u()
            var hitButton = false
            for (b in buttons.reversed()) {
                if (popup != null && b.id != "popok") continue
                if (screen == Screen.KARAOKE && karaState == 6 && b.id !in listOf("kara_play", "kara_record", "back")) continue
                if (screen == Screen.MINI_PLAY && miniDone && b.id !in listOf("miniagain", "mininext", "minilist", "back")) continue
                if (popup == null && pendingEvent >= 0 && !b.id.startsWith("event")) continue
                val hit = RectF(b.r.left - pad, b.r.top - pad, b.r.right + pad, b.r.bottom + pad)
                if (hit.contains(x, y)) {
                    pressedId = b.id; pressedAt = SystemClock.elapsedRealtime()
                    try { handle(b.id) } catch (e: Exception) { }
                    hitButton = true
                    break
                }
            }
            // Rotation 3D au doigt : studio 3D et aperçu de création.
            if (!hitButton && !modal) {
                val inCreatePreview = screen == Screen.CREATE && preview3d &&
                    x > 16 * u() && x < width - 16 * u() && y > 66 * u() && y < 262 * u()
                val inStudio3d = screen == Screen.IDOL3D && y > 130 * u() && y < height - 145 * u()
                if (inCreatePreview || inStudio3d) {
                    drag3d = true; dragStartX = x; dragStartY = y
                    dragStartYaw = if (screen == Screen.IDOL3D) currentIdol3DYaw() else idol3dYaw; dragStartPitch = idol3dPitch
                }
            }
            invalidate()
        } else if (action == MotionEvent.ACTION_MOVE && drag3d) {
            val x = event.getX(0); val y = touchY(0)
            idol3dYaw = dragStartYaw + (x - dragStartX) / (130 * u())
            idol3dPitch = (dragStartPitch + (y - dragStartY) / (260 * u())).coerceIn(-0.38f, 0.38f)
            invalidate()
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            if (drag3d) {
                // Reprendre la rotation auto depuis l'angle choisi, sans saut.
                val now = SystemClock.elapsedRealtime()
                if (idol3dAuto && screen == Screen.IDOL3D) idol3dYaw -= (now % 360000) / 1400f
                drag3d = false
            }
            invalidate()
        }
        return true
    }
}
