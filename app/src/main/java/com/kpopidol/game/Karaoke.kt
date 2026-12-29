package com.kpopidol.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.SystemClock
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

// ---------- Studio karaoké : filtre K-pop 100 % local ----------
// La voix ne quitte jamais le téléphone : aucun envoi, aucun fichier sauvegardé.
// Traitement après l'enregistrement, refait en v2.0 pour sonner juste et
// beau : hauteur naturelle conservée, recalage doux sur la gamme, gate
// anti-bruit, harmonies diatoniques tierce/quinte, octave douce, double
// chorus léger, présence dosée et réverbération de refrain contenue.

data class VoiceJudge(
    val score: Int,
    val grade: String,
    val level: String,
    val presence: Float,
    val accuracy: Float,
    val stability: Float,
    val phrases: Float,
    val energy: Float,
    val verdict: String,
    val advice: String
)

object VoiceFx {

    // mode : 0 = Naturel propre, 1 = K-pop Doux, 2 = K-pop Star (défaut).
    // Objectif v2.0 : sonner JUSTE et beau. La voix garde sa vraie hauteur
    // (fini la montée de 3/5 demi-tons qui rendait l'effet « écureuil »),
    // elle est recalée en douceur sur la gamme de la chanson, nettoyée
    // (gate anti-bruit de pièce), puis entourée d'harmonies DIATONIQUES
    // (tierce et quinte prises dans la gamme, donc jamais fausses),
    // d'un double chorus léger et d'une réverbération dosée.
    fun process(raw: FloatArray, sr: Int, rootPc: Int, mode: Int): FloatArray {
        if (raw.isEmpty()) return raw
        val n = raw.size
        val x = FloatArray(n)

        // 1) Passe-haut doux (souffle, bruits de manipulation, ronflement)
        var lp = 0f
        val a = 0.012f
        for (i in 0 until n) {
            lp += a * (raw[i] - lp)
            x[i] = raw[i] - lp
        }
        val fade = min(sr / 20, n / 4)
        for (i in 0 until fade) {
            val g = i.toFloat() / fade
            x[i] *= g
            x[n - 1 - i] *= g
        }

        // 2) Gate doux : le silence et le bruit de la pièce entre les phrases
        //    sont baissés au lieu d'être amplifiés avec la voix.
        applySoftGate(x, sr)

        // 3) Niveau régulier, sans écraser la dynamique
        var sumSq = 0.0
        var peak = 0f
        var voicedCount = 0
        for (v in x) {
            sumSq += v * v
            if (abs(v) > peak) peak = abs(v)
            if (abs(v) > 0.02f) voicedCount++
        }
        val rms = sqrt(sumSq / max(1, voicedCount)).toFloat()
        if (rms > 0.0005f) {
            val gain = min(0.24f / rms, 0.92f / max(peak, 0.001f)).coerceIn(0.4f, 6f)
            for (i in 0 until n) x[i] *= gain
        }

        // 4) Hauteur lissée (médiane) puis recalage juste, en glissant
        //    d'une note à l'autre comme une vraie voix, sans warble robot.
        val pitches = smoothedPitches(x, sr)
        val strength = when (mode) { 0 -> 0.0; 1 -> 0.82; else -> 1.0 }
        val lead = if (strength > 0.0 && pitches.isNotEmpty())
            autotune(x, pitches, rootPc, strength) else x.copyOf()
        polish(lead, mode)

        // 5) Harmonies du groupe, dans la gamme : tierce diatonique,
        //    quinte diatonique, octave douce, un double chorus léger.
        val out = FloatArray(n)
        for (i in 0 until n) out[i] = lead[i] * if (mode == 0) 1.0f else 0.94f
        if (mode > 0 && pitches.isNotEmpty()) {
            val third = diatonicShift(lead, pitches, rootPc, 2)
            val fifth = diatonicShift(lead, pitches, rootPc, 4)
            val octave = pitchShift(lead, 2.0)
            val thirdGain = if (mode == 1) 0.16f else 0.24f
            val fifthGain = if (mode == 1) 0.20f else 0.28f
            val octaveGain = if (mode == 1) 0.08f else 0.13f
            val delay = sr * 13 / 1000
            val chorusGain = if (mode == 1) 0.14f else 0.20f
            for (i in 0 until n) {
                var v = out[i] + third[i] * thirdGain + fifth[i] * fifthGain +
                    octave[i] * octaveGain
                if (i >= delay) v += lead[i - delay] * chorusGain
                out[i] = v
            }
        }

        // 6) Espace dosé : la voix reste devant, la salle derrière.
        val wet = when (mode) { 0 -> 0.10f; 1 -> 0.20f; else -> 0.30f }
        addReverb(out, sr, wet)

        // 7) Limiteur doux + niveau final propre, sans saturation.
        var outPeak = 0f
        for (i in 0 until n) {
            out[i] = tanh(out[i] * 1.15f) / tanh(1.15f)
            if (abs(out[i]) > outPeak) outPeak = abs(out[i])
        }
        if (outPeak > 0.001f) {
            val g = 0.92f / outPeak
            if (g < 1.6f) for (i in 0 until n) out[i] *= g
        }
        return out
    }

    // Gate doux par trames : plancher de bruit estimé, gain lissé.
    private fun applySoftGate(x: FloatArray, sr: Int) {
        val frame = 1024
        val hop = 512
        val frames = max(1, (x.size - frame) / hop + 1)
        val rmsArr = FloatArray(frames)
        for (f in 0 until frames) {
            var s = 0.0
            val start = f * hop
            for (i in 0 until frame) {
                val idx = start + i
                if (idx < x.size) { val v = x[idx]; s += v * v }
            }
            rmsArr[f] = sqrt(s / frame).toFloat()
        }
        val sorted = rmsArr.copyOf().also { it.sort() }
        val floor = sorted[frames / 4]
        val threshold = max(0.006f, floor * 2.2f)
        var gain = 1f
        for (i in x.indices) {
            val f = min(frames - 1, i / hop)
            val target = if (rmsArr[f] > threshold) 1f else 0.10f
            gain += (if (target > gain) 0.002f else 0.0002f) * (target - gain)
            gain = gain.coerceIn(0.05f, 1f)
            x[i] *= gain
        }
    }

    // Présence douce et retrait des duretés, sans exciter les sifflantes.
    private fun polish(x: FloatArray, mode: Int) {
        if (mode == 0) return
        var low = 0f
        var harsh = 0f
        val presence = if (mode == 1) 0.16f else 0.24f
        for (i in x.indices) {
            low += 0.10f * (x[i] - low)
            harsh += 0.55f * (x[i] - harsh)
            val air = x[i] - low
            val softened = x[i] - (x[i] - harsh) * 0.18f
            x[i] = softened + air * presence
        }
    }

    // Hauteur par trame, médiane sur 5 trames et petits trous comblés :
    // fini les sauts de détection qui faisaient trembler l'autotune.
    private fun smoothedPitches(x: FloatArray, sr: Int): DoubleArray {
        val raw = detectPitches(x, sr)
        if (raw.isEmpty()) return raw
        val med = DoubleArray(raw.size)
        for (i in raw.indices) {
            val vals = ArrayList<Double>(5)
            for (k in -2..2) {
                val j = i + k
                if (j in raw.indices && raw[j] > 0.0) vals.add(raw[j])
            }
            med[i] = if (vals.isEmpty() || raw[i] <= 0.0) 0.0 else {
                vals.sort()
                vals[vals.size / 2]
            }
        }
        // Comble les silences très courts (consonnes) par interpolation
        var i = 0
        while (i < med.size) {
            if (med[i] <= 0.0) {
                var j = i
                while (j < med.size && med[j] <= 0.0) j++
                val before = if (i > 0) med[i - 1] else 0.0
                val after = if (j < med.size) med[j] else 0.0
                if (before > 0.0 && after > 0.0 && j - i <= 4) {
                    for (k in i until j) {
                        med[k] = before + (after - before) * (k - i + 1) / (j - i + 1)
                    }
                }
                i = j
            } else i++
        }
        return med
    }

    // Note de la gamme située `steps` degrés au-dessus de la note donnée.
    private fun scaleNoteAbove(midi: Double, rootPc: Int, steps: Int): Double {
        val scale = intArrayOf(0, 2, 3, 5, 7, 8, 10)
        val snapped = nearestScaleMidi(midi, rootPc).toInt()
        val pc = ((snapped - rootPc) % 12 + 12) % 12
        var degree = scale.indexOf(pc)
        if (degree < 0) degree = 0
        val octave = (snapped - rootPc - pc) / 12
        val total = degree + steps
        val newOctave = octave + total / 7
        val newPc = scale[((total % 7) + 7) % 7]
        return (rootPc + newOctave * 12 + newPc).toDouble()
    }

    // Harmonie qui suit la mélodie dans la gamme (jamais fausse).
    private fun diatonicShift(
        x: FloatArray, pitches: DoubleArray, rootPc: Int, steps: Int
    ): FloatArray {
        val hopSamples = 128 * 4
        val ratios = DoubleArray(pitches.size) { 1.0 }
        var last = 1.0
        for (i in pitches.indices) {
            if (pitches[i] > 0.0) {
                val target = scaleNoteAbove(pitches[i], rootPc, steps)
                last = 2.0.pow((target - pitches[i]) / 12.0)
            }
            ratios[i] = last
        }
        val smooth = glide(ratios)
        return pitchShiftVariable(x) { pos ->
            smooth[(pos / hopSamples).coerceIn(0, smooth.size - 1)]
        }
    }

    // Lissage aller-retour du ratio : transitions chantées, pas de warble.
    private fun glide(ratios: DoubleArray): DoubleArray {
        if (ratios.isEmpty()) return ratios
        val log = DoubleArray(ratios.size) { ln(max(0.25, ratios[it])) }
        var cur = log[0]
        for (i in log.indices) { cur += 0.30 * (log[i] - cur); log[i] = cur }
        cur = log[log.size - 1]
        for (i in log.indices.reversed()) { cur += 0.30 * (log[i] - cur); log[i] = cur }
        return DoubleArray(ratios.size) { kotlin.math.exp(log[it]) }
    }

    // Part des passages chantés et justesse moyenne, pour les étoiles du studio.
    fun singingStats(raw: FloatArray, sr: Int, rootPc: Int): Pair<Float, Float> {
        val pitches = detectPitches(raw, sr)
        if (pitches.isEmpty()) return 0f to 0f
        var voiced = 0
        var errorSum = 0.0
        for (midi in pitches) {
            if (midi > 0.0) {
                voiced++
                errorSum += abs(midi - nearestScaleMidi(midi, rootPc))
            }
        }
        if (voiced == 0) return 0f to 0f
        val presence = voiced.toFloat() / pitches.size
        val accuracy = (1.0 - (errorSum / voiced) / 1.5).coerceIn(0.0, 1.0).toFloat()
        return presence to accuracy
    }

    // Verdict de Muse après l'écoute complète de la version filtrée.
    // Analyse 100 % locale : présence, justesse, stabilité, phrases et énergie.
    fun judge(raw: FloatArray, sr: Int, rootPc: Int, expectedMs: Long): VoiceJudge {
        val pitches = detectPitches(raw, sr)
        if (pitches.isEmpty()) {
            return VoiceJudge(0, "E", "Première prise", 0f, 0f, 0f, 0f, 0f,
                "Je n'ai presque pas entendu ta voix.", "Rapproche-toi du micro et chante jusqu'au bout du refrain.")
        }
        var voiced = 0
        var errorSum = 0.0
        var stablePairs = 0
        var stableScoreSum = 0.0
        val quarterVoiced = IntArray(4)
        val quarterTotal = IntArray(4)
        for (i in pitches.indices) {
            val q = min(3, i * 4 / max(1, pitches.size))
            quarterTotal[q]++
            val midi = pitches[i]
            if (midi > 0.0) {
                voiced++
                quarterVoiced[q]++
                errorSum += abs(midi - nearestScaleMidi(midi, rootPc))
                if (i > 0 && pitches[i - 1] > 0.0) {
                    val jump = abs(midi - pitches[i - 1])
                    // Une note tenue ou un petit pas musical sont stables ;
                    // les tremblements de détection très rapides le sont moins.
                    stableScoreSum += when {
                        jump <= 0.35 -> 1.0
                        jump <= 1.2 -> 0.82
                        jump <= 2.5 -> 0.62
                        else -> 0.38
                    }
                    stablePairs++
                }
            }
        }
        val presence = voiced.toFloat() / pitches.size
        val accuracy = if (voiced == 0) 0f else
            (1.0 - (errorSum / voiced) / 1.25).coerceIn(0.0, 1.0).toFloat()
        val stability = if (stablePairs == 0) 0f else (stableScoreSum / stablePairs).toFloat()
        var phraseSum = 0f
        for (q in 0 until 4) {
            val ratio = if (quarterTotal[q] == 0) 0f else quarterVoiced[q].toFloat() / quarterTotal[q]
            phraseSum += min(1f, ratio / 0.48f)
        }
        val phrases = phraseSum / 4f

        var sumSq = 0.0
        var clipped = 0
        for (v in raw) {
            sumSq += v * v
            if (abs(v) > 0.98f) clipped++
        }
        val rms = sqrt(sumSq / max(1, raw.size)).toFloat()
        val clipRatio = clipped.toFloat() / max(1, raw.size)
        val levelScore = when {
            rms < 0.008f -> 0.15f
            rms < 0.025f -> 0.55f
            rms <= 0.30f -> 1f
            rms <= 0.45f -> 0.78f
            else -> 0.55f
        }
        val energy = (levelScore - min(0.45f, clipRatio * 8f)).coerceIn(0f, 1f)
        val durationMs = raw.size * 1000L / max(1, sr)
        val completion = if (expectedMs <= 0) 1f else
            (durationMs.toFloat() / expectedMs.toFloat()).coerceIn(0f, 1f)
        val base = presence * 0.28f + accuracy * 0.30f + stability * 0.14f +
            phrases * 0.16f + energy * 0.12f
        val score = (base * (0.52f + 0.48f * completion) * 100f).toInt().coerceIn(0, 100)
        val grade: String
        val level: String
        when {
            score >= 90 -> { grade = "S"; level = "Idol confirmée 👑" }
            score >= 80 -> { grade = "A"; level = "Star en devenir 🌟" }
            score >= 68 -> { grade = "B"; level = "Très prometteuse ✨" }
            score >= 52 -> { grade = "C"; level = "Stagiaire prometteuse 🌱" }
            score >= 35 -> { grade = "D"; level = "Débuts courageux 🎤" }
            else -> { grade = "E"; level = "Première prise 💗" }
        }
        val verdict = when {
            presence < 0.18f -> "Je te juge avec douceur : on t'entend trop peu pour montrer ton vrai niveau."
            score >= 88 -> "Je te juge prête pour la grande scène : présence, justesse et assurance sont là !"
            score >= 76 -> "Je te juge très convaincante : on croirait déjà entendre une vraie idol."
            score >= 62 -> "Je te juge prometteuse : le refrain tient bien et ton énergie passe."
            score >= 45 -> "Je te juge en progrès : la base est là, encore un peu de régularité et ça brillera."
            else -> "Je te juge courageuse pour cette prise : recommence sans stress, chaque idol débute ainsi."
        }
        val advice = when {
            completion < 0.82f -> "Mon conseil : va jusqu'au bout du refrain, ton score grimpera."
            presence < 0.38f -> "Mon conseil : chante plus près du micro et ose remplir chaque phrase."
            accuracy < 0.58f -> "Mon conseil : écoute la première note, puis vise-la avant de lancer la phrase."
            stability < 0.62f -> "Mon conseil : tiens les notes longues sans trembler, comme un fil de lumière."
            phrases < 0.72f -> "Mon conseil : respire entre les lignes pour attaquer chaque phrase en rythme."
            energy < 0.65f -> "Mon conseil : garde une voix régulière, ni trop loin ni collée au micro."
            else -> "Mon conseil : garde cette assurance et tente la chanson suivante !"
        }
        return VoiceJudge(score, grade, level, presence, accuracy, stability, phrases, energy, verdict, advice)
    }

    private fun nearestScaleMidi(midi: Double, rootPc: Int): Double {
        // Gamme mineure naturelle de la chanson (les 4 chansons sont en mineur)
        val scale = intArrayOf(0, 2, 3, 5, 7, 8, 10)
        var best = midi
        var bestDist = 99.0
        val base = floor(midi).toInt()
        for (cand in base - 2..base + 2) {
            val pc = ((cand - rootPc) % 12 + 12) % 12
            if (scale.contains(pc)) {
                val d = abs(midi - cand)
                if (d < bestDist) { bestDist = d; best = cand.toDouble() }
            }
        }
        return best
    }

    // Hauteur par trame (0 = pas de voix), autocorrélation sur signal décimé x4.
    private fun detectPitches(x: FloatArray, sr: Int): DoubleArray {
        val dec = 4
        val dsr = sr / dec
        val m = x.size / dec
        if (m < 1024) return DoubleArray(0)
        val d = FloatArray(m)
        for (i in 0 until m) {
            var s = 0f
            for (k in 0 until dec) s += x[i * dec + k]
            d[i] = s / dec
        }
        val frame = 512
        val hop = 128
        val frames = max(0, (m - frame) / hop + 1)
        val result = DoubleArray(frames)
        val minLag = dsr / 900          // voix aiguë
        val maxLag = dsr / 110          // voix grave
        var prevMidi = 0.0
        for (f in 0 until frames) {
            val start = f * hop
            var energy = 0.0
            for (i in 0 until frame) { val v = d[start + i]; energy += v * v }
            val frameRms = sqrt(energy / frame)
            if (frameRms < 0.012) { result[f] = 0.0; continue }
            var bestLag = -1
            var bestCorr = 0.0
            for (lag in minLag..maxLag) {
                var corr = 0.0
                var e1 = 0.0
                var e2 = 0.0
                val len = frame - lag
                for (i in 0 until len) {
                    val a = d[start + i].toDouble()
                    val b = d[start + i + lag].toDouble()
                    corr += a * b; e1 += a * a; e2 += b * b
                }
                val norm = if (e1 > 0 && e2 > 0) corr / sqrt(e1 * e2) else 0.0
                if (norm > bestCorr) { bestCorr = norm; bestLag = lag }
            }
            if (bestLag > 0 && bestCorr > 0.55) {
                val freq = dsr.toDouble() / bestLag
                var midi = 69.0 + 12.0 * (ln(freq / 440.0) / ln(2.0))
                // Évite les sauts d'octave d'une trame à l'autre
                if (prevMidi > 0.0) {
                    while (midi - prevMidi > 7.0) midi -= 12.0
                    while (prevMidi - midi > 7.0) midi += 12.0
                }
                result[f] = midi
                prevMidi = midi
            } else {
                result[f] = 0.0
            }
        }
        return result
    }

    // Recalage juste : chaque note chantée est ramenée sur la note de la
    // gamme la plus proche, correction limitée à 2,5 demi-tons et glissée
    // en douceur. La hauteur naturelle de la voix est conservée.
    private fun autotune(
        x: FloatArray, pitches: DoubleArray, rootPc: Int, strength: Double
    ): FloatArray {
        val hopSamples = 128 * 4
        val ratios = DoubleArray(pitches.size) { 1.0 }
        var last = 1.0
        for (i in pitches.indices) {
            val midi = pitches[i]
            if (midi > 0.0) {
                val snapped = nearestScaleMidi(midi, rootPc)
                val correction = ((snapped - midi) * strength).coerceIn(-2.5, 2.5)
                last = 2.0.pow(correction / 12.0)
            }
            ratios[i] = last
        }
        val smooth = glide(ratios)
        return pitchShiftVariable(x) { pos ->
            smooth[(pos / hopSamples).coerceIn(0, smooth.size - 1)]
        }
    }

    private fun pitchShift(x: FloatArray, ratio: Double): FloatArray =
        pitchShiftVariable(x) { ratio }

    // Décalage de hauteur granulaire : grains de Hann recollés en recouvrement.
    private fun pitchShiftVariable(x: FloatArray, ratioAt: (Int) -> Double): FloatArray {
        val n = x.size
        val out = FloatArray(n)
        val norm = FloatArray(n)
        val grain = 1024
        val hop = 256
        val window = FloatArray(grain) { i ->
            (0.5 - 0.5 * cos(2 * PI * i / (grain - 1))).toFloat()
        }
        var pos = 0
        while (pos < n) {
            val ratio = ratioAt(pos).coerceIn(0.5, 2.05)
            val center = pos + grain / 2
            val srcLen = grain * ratio
            val srcStart = center - srcLen / 2
            for (i in 0 until grain) {
                val outIdx = pos + i
                if (outIdx >= n) break
                val srcPos = srcStart + i * ratio
                val s0 = floor(srcPos).toInt()
                val frac = (srcPos - s0).toFloat()
                fun at(k: Int): Float = if (k in 0 until n) x[k] else 0f
                val vm = at(s0 - 1); val v0 = at(s0); val v1 = at(s0 + 1); val v2 = at(s0 + 2)
                val f = frac
                val interp = v0 + 0.5f * f * (v1 - vm + f * (2f * vm - 5f * v0 + 4f * v1 - v2 +
                    f * (3f * (v0 - v1) + v2 - vm)))
                val w = window[i]
                out[outIdx] += interp * w
                norm[outIdx] += w
            }
            pos += hop
        }
        for (i in 0 until n) {
            if (norm[i] > 0.001f) out[i] /= norm[i]
        }
        return out
    }

    private fun addReverb(x: FloatArray, sr: Int, wet: Float) {
        // Peignes parallèles adoucis par un passe-bas dans la boucle (salle chaude)
        val delaysMs = intArrayOf(47, 59, 71, 83)
        val gains = floatArrayOf(0.62f, 0.58f, 0.54f, 0.50f)
        val dry = x.copyOf()
        for (c in delaysMs.indices) {
            val delay = sr * delaysMs[c] / 1000
            val buf = FloatArray(delay)
            var idx = 0
            var lpState = 0f
            for (i in x.indices) {
                val delayed = buf[idx]
                lpState += 0.28f * (delayed - lpState)
                buf[idx] = dry[i] * 0.5f + lpState * gains[c]
                x[i] += delayed * wet * 0.30f
                idx++
                if (idx >= delay) idx = 0
            }
        }
        // Écho rythmique discret, comme sur un refrain pop
        val echoDelay = sr * 340 / 1000
        for (i in echoDelay until x.size) {
            x[i] += dry[i - echoDelay] * wet * 0.30f
        }
    }
}

// Lecture de la voix traitée, synchronisée avec l'instrumental.
class VoicePlayer {
    @Volatile var playing = false
    private var track: AudioTrack? = null

    fun play(samples: FloatArray, sr: Int, startAtMs: Long, onDone: () -> Unit) {
        stop()
        playing = true
        val t = Thread {
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
                )
                val at = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder().setSampleRate(sr)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build()
                    )
                    .setBufferSizeInBytes(max(minBuf, sr / 2))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                track = at
                at.play()
                val wait = startAtMs - SystemClock.elapsedRealtime()
                if (wait > 0) Thread.sleep(wait)
                val buf = ShortArray(2048)
                var pos = 0
                while (playing && pos < samples.size) {
                    val count = min(buf.size, samples.size - pos)
                    for (i in 0 until count) {
                        buf[i] = (samples[pos + i].coerceIn(-1f, 1f) * 30000f).toInt().toShort()
                    }
                    at.write(buf, 0, count)
                    pos += count
                }
                // Laisser la fin sonner avant de fermer
                if (playing) Thread.sleep(350)
                try { at.stop() } catch (e: Exception) { }
                at.release()
            } catch (e: Exception) {
            } finally {
                val wasPlaying = playing
                playing = false
                track = null
                if (wasPlaying) onDone()
            }
        }
        t.isDaemon = true
        t.start()
    }

    fun stop() {
        playing = false
        try { track?.pause(); track?.flush() } catch (e: Exception) { }
        track = null
    }
}
