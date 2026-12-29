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
// Traitement après l'enregistrement : nettoyage, recalage doux sur la tonalité
// de la chanson (pas un robot), harmonies quinte + octave, écho au tempo,
// réverbération et compression douce, comme un petit studio pop.

object VoiceFx {

    // mode : 0 = Naturel, 1 = K-pop doux, 2 = K-pop star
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
            val gain = min(0.30f / rms, 3.2f / max(peak, 0.001f)).coerceIn(0.4f, 6f)
            for (i in 0 until n) x[i] *= gain
        }

        // 3) Recalage de hauteur vers la gamme de la chanson
        val strength = when (mode) { 0 -> 0.0; 1 -> 0.55; else -> 0.85 }
        val lead = if (strength > 0.0) autotune(x, sr, rootPc, strength) else x.copyOf()

        // 4) Harmonies de groupe : quinte et octave, plus discrètes en mode doux
        val fifthGain = when (mode) { 0 -> 0.0f; 1 -> 0.14f; else -> 0.22f }
        val octaveGain = when (mode) { 0 -> 0.0f; 1 -> 0.07f; else -> 0.12f }
        val out = FloatArray(n)
        for (i in 0 until n) out[i] = lead[i]
        if (fifthGain > 0f) {
            val fifth = pitchShift(lead, 2.0.pow(7.0 / 12.0))
            val octave = pitchShift(lead, 2.0)
            // Doublage très légèrement désaccordé et retardé : effet « plusieurs voix »
            val delay = sr * 16 / 1000
            for (i in 0 until n) {
                var v = out[i] + fifth[i] * fifthGain + octave[i] * octaveGain
                if (i >= delay) v += lead[i - delay] * 0.16f
                out[i] = v
            }
        }

        // 5) Écho discret + réverbération de salle de concert
        val wet = when (mode) { 0 -> 0.10f; 1 -> 0.20f; else -> 0.28f }
        addReverb(out, sr, wet)

        // 6) Compression douce et niveau final
        for (i in 0 until n) out[i] = (tanh(out[i] * 1.25f) * 0.92f)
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

    private fun autotune(x: FloatArray, sr: Int, rootPc: Int, strength: Double): FloatArray {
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
                val corrected = midi + (snapped - midi) * strength
                2.0.pow((corrected - midi) / 12.0)
            } else lastRatio
            lastRatio = target
            ratios[i] = target
        }
        // Lissage (moyenne glissante) : la voix glisse au lieu de sauter
        val smooth = DoubleArray(ratios.size)
        for (i in ratios.indices) {
            var s = 0.0; var c = 0
            for (k in -4..4) {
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
            x[i] += dry[i - echoDelay] * wet * 0.35f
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
