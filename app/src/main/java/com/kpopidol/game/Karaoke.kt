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
// Traitement après l'enregistrement : voix volontairement transformée, pas
// seulement embellie. Autotune dur sur la tonalité, montée de hauteur façon
// idol, harmonies de groupe tierce/quinte/octave, doubles chorus désaccordés,
// présence brillante, écho au tempo et grande réverbération de refrain.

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

    // mode : 0 = Naturel, 1 = K-pop FORT (+3 demi-tons), 2 = K-pop MAX (+5)
    fun process(raw: FloatArray, sr: Int, rootPc: Int, mode: Int): FloatArray {
        if (raw.isEmpty()) return raw
        val n = raw.size
        val x = FloatArray(n)

        // 1) Retrait du continu + passe-haut doux (souffle, bruits de manipulation)
        var lp = 0f
        val a = 0.012f
        for (i in 0 until n) {
            lp += a * (raw[i] - lp)
            x[i] = raw[i] - lp
        }
        // Petit fondu d'entrée / sortie pour éviter les clics
        val fade = min(sr / 20, n / 4)
        for (i in 0 until fade) {
            val g = i.toFloat() / fade
            x[i] *= g
            x[n - 1 - i] *= g
        }

        // 2) Normalisation douce sur le niveau moyen des passages chantés
        var sumSq = 0.0
        var peak = 0f
        for (v in x) { sumSq += v * v; if (abs(v) > peak) peak = abs(v) }
        val rms = sqrt(sumSq / n).toFloat()
        if (rms > 0.0005f) {
            val gain = min(0.38f / rms, 3.4f / max(peak, 0.001f)).coerceIn(0.4f, 7f)
            for (i in 0 until n) x[i] *= gain
        }

        // 3) Transformation franche : autotune dur + voix montée façon idol.
        // Même si la prise était déjà juste, +3/+5 demi-tons s'entendent tout de suite.
        val strength = when (mode) { 0 -> 0.0; 1 -> 1.0; else -> 1.0 }
        val transpose = when (mode) { 0 -> 0.0; 1 -> 3.0; else -> 5.0 }
        val tuned = if (strength > 0.0) autotune(x, sr, rootPc, strength, transpose) else x.copyOf()
        val lead = if (mode == 0) tuned else idolize(tuned, sr, mode)

        // 4) Groupe K-pop complet : tierce, quinte, octave, sous-octave et
        // deux doubles chorus désaccordés/retardés. Aucun chant sec ne reste devant.
        val out = FloatArray(n)
        for (i in 0 until n) out[i] = lead[i] * if (mode == 0) 1.0f else 0.92f
        if (mode > 0) {
            val third = pitchShift(lead, 2.0.pow(3.0 / 12.0))
            val fifth = pitchShift(lead, 2.0.pow(7.0 / 12.0))
            val octave = pitchShift(lead, 2.0)
            val sub = pitchShift(lead, 0.5)
            val chorusUp = pitchShift(lead, 2.0.pow(0.38 / 12.0))
            val chorusDown = pitchShift(lead, 2.0.pow(-0.38 / 12.0))
            val thirdGain = if (mode == 1) 0.25f else 0.36f
            val fifthGain = if (mode == 1) 0.36f else 0.48f
            val octaveGain = if (mode == 1) 0.25f else 0.36f
            val subGain = if (mode == 1) 0.10f else 0.15f
            val chorusGain = if (mode == 1) 0.30f else 0.42f
            val delayUp = sr * 11 / 1000
            val delayDown = sr * 23 / 1000
            for (i in 0 until n) {
                var v = out[i] + third[i] * thirdGain + fifth[i] * fifthGain +
                    octave[i] * octaveGain + sub[i] * subGain
                if (i >= delayUp) v += chorusUp[i - delayUp] * chorusGain
                if (i >= delayDown) v += chorusDown[i - delayDown] * chorusGain
                out[i] = v
            }
        }

        // 5) Écho et réverbération de grand refrain, nettement audibles.
        val wet = when (mode) { 0 -> 0.12f; 1 -> 0.36f; else -> 0.48f }
        addReverb(out, sr, wet)

        // 6) Compression pop forte : la voix transformée passe devant l'instrumental.
        val drive = when (mode) { 0 -> 1.25f; 1 -> 1.85f; else -> 2.25f }
        for (i in 0 until n) out[i] = (tanh(out[i] * drive) * 0.96f)
        return out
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

    // Présence brillante et saturation pop : timbre plus jeune, plus « idol ».
    private fun idolize(x: FloatArray, sr: Int, mode: Int): FloatArray {
        val out = FloatArray(x.size)
        var low = 0f
        val alpha = 0.30f // sépare approximativement les aigus vers 2,5 kHz
        val exciterGain = if (mode == 1) 0.55f else 0.78f
        for (i in x.indices) {
            low += alpha * (x[i] - low)
            val high = x[i] - low
            val sparkle = tanh(high * 3.2f) * exciterGain
            out[i] = tanh((x[i] * 0.86f + sparkle) * 1.35f)
        }
        return out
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

    private fun autotune(x: FloatArray, sr: Int, rootPc: Int, strength: Double, transposeSemitones: Double): FloatArray {
        val pitches = detectPitches(x, sr)
        if (pitches.isEmpty()) return x.copyOf()
        // Ratio de correction par trame, lissé pour rester musical
        val hopSamples = 128 * 4
        val ratios = DoubleArray(pitches.size) { 1.0 }
        var lastRatio = 1.0
        for (i in pitches.indices) {
            val midi = pitches[i]
            val target = if (midi > 0.0) {
                val snapped = nearestScaleMidi(midi, rootPc)
                val corrected = midi + (snapped + transposeSemitones - midi) * strength
                2.0.pow((corrected - midi) / 12.0)
            } else lastRatio
            lastRatio = target
            ratios[i] = target
        }
        // Autotune dur : presque aucun lissage, les notes se calent nettement.
        val smooth = DoubleArray(ratios.size)
        for (i in ratios.indices) {
            var s = 0.0; var c = 0
            for (k in -1..1) {
                val j = i + k
                if (j in ratios.indices) { s += ratios[j]; c++ }
            }
            smooth[i] = s / c
        }
        return pitchShiftVariable(x) { samplePos ->
            val idx = (samplePos / hopSamples).coerceIn(0, smooth.size - 1)
            smooth[idx]
        }
    }

    private fun pitchShift(x: FloatArray, ratio: Double): FloatArray =
        pitchShiftVariable(x) { ratio }

    // Décalage de hauteur granulaire : grains de Hann recollés en recouvrement.
    private fun pitchShiftVariable(x: FloatArray, ratioAt: (Int) -> Double): FloatArray {
        val n = x.size
        val out = FloatArray(n)
        val norm = FloatArray(n)
        val grain = 2048
        val hop = 512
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
                val v0 = if (s0 in 0 until n) x[s0] else 0f
                val v1 = if (s0 + 1 in 0 until n) x[s0 + 1] else 0f
                val w = window[i]
                out[outIdx] += (v0 + (v1 - v0) * frac) * w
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
                x[i] += delayed * wet * 0.42f
                idx++
                if (idx >= delay) idx = 0
            }
        }
        // Écho rythmique discret, comme sur un refrain pop
        val echoDelay = sr * 340 / 1000
        for (i in echoDelay until x.size) {
            x[i] += dry[i - echoDelay] * wet * 0.52f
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
