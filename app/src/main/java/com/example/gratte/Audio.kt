package com.example.gratte

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private const val SR = 44100

private fun attrs() = AudioAttributes.Builder()
    .setUsage(AudioAttributes.USAGE_MEDIA)
    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
    .build()

private fun monoFormat() = AudioFormat.Builder()
    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
    .setSampleRate(SR)
    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
    .build()

// ======================================================================
//  Synthé de corde pincée (Karplus-Strong) : notes de référence + accords
// ======================================================================
object Synth {
    private val exec = Executors.newSingleThreadExecutor()
    private var current: AudioTrack? = null

    private fun pluck(freq: Double, seconds: Double, out: FloatArray, offset: Int, gain: Float) {
        val n = (SR / freq).toInt().coerceAtLeast(2)
        val buf = FloatArray(n) { Random.nextFloat() * 2f - 1f }
        // Adoucit l'attaque (moins métallique).
        for (k in 1 until n) buf[k] = 0.5f * (buf[k] + buf[k - 1])
        val total = (seconds * SR).toInt()
        val decay = if (freq < 120) 0.998f else 0.996f
        var idx = 0
        for (i in 0 until total) {
            val o = offset + i
            if (o >= out.size) break
            val next = (idx + 1) % n
            val v = buf[idx]
            out[o] += v * gain
            buf[idx] = decay * 0.5f * (v + buf[next])
            idx = next
        }
    }

    private fun play(samples: FloatArray) {
        exec.execute {
            var peak = 0.0001f
            for (s in samples) peak = maxOf(peak, abs(s))
            val scale = 0.85f / peak
            val pcm = ShortArray(samples.size) { (samples[it] * scale * Short.MAX_VALUE).toInt().toShort() }
            // Petit fondu de sortie pour éviter le clic final.
            val fade = minOf(2000, pcm.size)
            for (i in 0 until fade) {
                val j = pcm.size - 1 - i
                pcm[j] = (pcm[j] * (i / fade.toFloat())).toInt().toShort()
            }
            try {
                current?.let { runCatching { it.stop(); it.release() } }
                val t = AudioTrack.Builder()
                    .setAudioAttributes(attrs())
                    .setAudioFormat(monoFormat())
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .build()
                t.write(pcm, 0, pcm.size)
                t.play()
                current = t
            } catch (_: Exception) {
            }
        }
    }

    fun note(midi: Int, a4: Double = 440.0, seconds: Double = 2.5) {
        val out = FloatArray((seconds * SR).toInt())
        pluck(Music.midiToFreq(midi.toDouble(), a4), seconds, out, 0, 1f)
        play(out)
    }

    /** Gratte un accord : frets de la 6e à la 1re corde, null = corde étouffée. */
    fun strum(frets: List<Int?>, capo: Int = 0) {
        val seconds = 2.6
        val out = FloatArray((seconds * SR).toInt())
        var k = 0
        frets.forEachIndexed { s, f ->
            if (f != null) {
                val midi = Music.OPEN_STRINGS[s] + f + capo
                pluck(Music.freq(midi), seconds, out, (k * 0.028 * SR).toInt(), 0.8f)
                k++
            }
        }
        if (k > 0) play(out)
    }

    fun stop() {
        exec.execute { current?.let { runCatching { it.stop(); it.release() } }; current = null }
    }

    /**
     * Joue une rythmique complète (codes d'Ultimate Guitar, voir Strum) en un seul tampon,
     * pour un tempo parfaitement régulier. Chaque coup coupe le précédent, comme une vraie main droite.
     * Renvoie la durée totale en secondes.
     */
    fun pattern(frets: List<Int?>, capo: Int, codes: List<Int>, slotSec: Double, loops: Int): Double {
        val total = codes.size * loops
        val seconds = total * slotSec + 1.5
        val out = FloatArray((seconds * SR).toInt())
        val strings = frets.withIndex().filter { it.value != null }.map { Music.OPEN_STRINGS[it.index] + it.value!! + capo }
        if (strings.isEmpty()) return 0.0
        for (n in 0 until total) {
            val c = codes[n % codes.size]
            val start = (n * slotSec * SR).toInt()
            // Le son dure jusqu'au prochain coup ou silence ; les pauses (202) laissent sonner.
            var len = 1
            while (n + len < total && codes[(n + len) % codes.size] == 202) len++
            val ring = if (n + len >= total) 1.4 else len * slotSec
            val up = c in 101..103
            val muted = c == 2 || c == 102
            val pm = c == 201
            if (c == 202 || c == 203) continue
            val gain = when { c == 3 || c == 103 -> 1f; muted -> 0.5f; pm -> 0.6f; up -> 0.45f; else -> 0.6f }
            val dur = when { muted -> 0.05; pm -> minOf(ring, 0.16); else -> ring }
            val used = when { up -> strings.takeLast(minOf(4, strings.size)).reversed(); pm -> strings.take(3); else -> strings }
            used.forEachIndexed { k, midi ->
                val o = start + (k * 0.009 * SR).toInt()
                val tmp = FloatArray((dur * SR).toInt().coerceAtLeast(1))
                pluck(Music.freq(midi), dur, tmp, 0, gain)
                // fondu de 6 ms pour que la coupure ne claque pas
                val f = minOf(260, tmp.size)
                for (i in 0 until f) tmp[tmp.size - 1 - i] *= i / f.toFloat()
                for (i in tmp.indices) { val j = o + i; if (j < out.size) out[j] += tmp[i] else break }
            }
            if (muted) { // le « tchak » : petit bruit sec
                for (i in 0 until (0.03 * SR).toInt()) { val j = start + i; if (j < out.size) out[j] += (Random.nextFloat() * 2f - 1f) * 0.5f * (1f - i / (0.03f * SR)) }
            }
        }
        play(out)
        return total * slotSec
    }
}

// ======================================================================
//  Accordeur : micro + détection de hauteur (algorithme YIN)
// ======================================================================
object Tuner {
    /** Fréquence détectée (Hz) ou null si silence / pas de note claire. */
    val freq = MutableStateFlow<Double?>(null)
    val level = MutableStateFlow(0f)

    @Volatile private var running = false
    @Volatile var wanted = false
    private var thread: Thread? = null

    @SuppressLint("MissingPermission")
    fun start(): Boolean {
        if (running) return true
        val minBuf = AudioRecord.getMinBufferSize(SR, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val rec = try {
            AudioRecord(MediaRecorder.AudioSource.MIC, SR, AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuf, 8192 * 2))
        } catch (_: Exception) { return false }
        if (rec.state != AudioRecord.STATE_INITIALIZED) { rec.release(); return false }
        running = true
        thread = Thread {
            val win = 4096
            val hop = 1536
            val window = FloatArray(win)
            val chunk = ShortArray(hop)
            val history = ArrayDeque<Double>()
            try {
                rec.startRecording()
                while (running) {
                    var got = 0
                    while (got < hop && running) {
                        val r = rec.read(chunk, got, hop - got)
                        if (r <= 0) break
                        got += r
                    }
                    if (got < hop) continue
                    System.arraycopy(window, hop, window, 0, win - hop)
                    for (i in 0 until hop) window[win - hop + i] = chunk[i] / 32768f
                    var sum = 0.0
                    for (v in window) sum += v * v
                    val rms = sqrt(sum / win).toFloat()
                    level.value = rms
                    val f = if (rms > 0.006f) yin(window) else null
                    if (f == null) {
                        history.clear(); freq.value = null; continue
                    }
                    // Lissage : médiane des dernières lectures, remise à zéro si la note change.
                    val med = history.sorted().let { if (it.isEmpty()) f else it[it.size / 2] }
                    if (abs(Music.freqToMidi(f) - Music.freqToMidi(med)) > 0.8) history.clear()
                    history.addLast(f)
                    if (history.size > 5) history.removeFirst()
                    val s = history.sorted()
                    freq.value = s[s.size / 2]
                }
            } catch (_: Exception) {
            } finally {
                runCatching { rec.stop() }
                rec.release()
                freq.value = null
                level.value = 0f
            }
        }.apply { name = "tuner"; start() }
        return true
    }

    fun stop() {
        running = false
        thread?.join(500)
        thread = null
    }

    private val diff = FloatArray(1500)

    /** YIN (de Cheveigné & Kawahara) : renvoie la fréquence fondamentale ou null. */
    internal fun yin(x: FloatArray): Double? {
        val tauMin = SR / 1200          // ~1200 Hz max
        val tauMax = SR / 48            // ~48 Hz min (couvre le Drop A, La grave à 55 Hz)
        val w = minOf(2048, x.size - tauMax - 2)
        for (tau in 1..tauMax) {
            var s = 0f
            for (j in 0 until w) {
                val d = x[j] - x[j + tau]
                s += d * d
            }
            diff[tau] = s
        }
        // Différence moyenne cumulée normalisée
        diff[0] = 1f
        var cum = 0f
        for (tau in 1..tauMax) {
            cum += diff[tau]
            diff[tau] = if (cum == 0f) 1f else diff[tau] * tau / cum
        }
        var tau = -1
        var t = tauMin
        while (t < tauMax) {
            if (diff[t] < 0.12f) {
                while (t + 1 < tauMax && diff[t + 1] < diff[t]) t++
                tau = t; break
            }
            t++
        }
        if (tau < 0) {
            var best = tauMin
            for (i in tauMin until tauMax) if (diff[i] < diff[best]) best = i
            if (diff[best] > 0.25f) return null
            tau = best
        }
        // Interpolation parabolique pour la précision au centième
        val better = if (tau in 1 until tauMax) {
            val a = diff[tau - 1]; val b = diff[tau]; val c = diff[tau + 1]
            val den = a + c - 2 * b
            if (den != 0f) tau + (a - c) / (2 * den) else tau.toFloat()
        } else tau.toFloat()
        return SR / better.toDouble()
    }
}

// ======================================================================
//  Métronome : flux audio continu, timing calé à l'échantillon près
// ======================================================================
object Metronome {
    @Volatile var bpm = 100
    @Volatile var beatsPerBar = 4
    @Volatile var subdiv = 1
    @Volatile var accent = true

    /** Temps en cours dans la mesure (0..beatsPerBar-1), -1 à l'arrêt. */
    val beat = MutableStateFlow(-1)
    /** Numéro de mesure jouée depuis le départ. */
    val bar = MutableStateFlow(0)
    val playing = MutableStateFlow(false)

    @Volatile private var running = false
    private var thread: Thread? = null
    private var poller: Thread? = null
    @Volatile private var resetCount = false

    private fun click(freq: Double, ms: Int, vol: Float) = ShortArray(SR * ms / 1000) { i ->
        val t = i.toDouble() / SR
        val env = exp(-t * 90) * (1 - exp(-t * 3000))
        (sin(2 * PI * freq * t) * env * vol * Short.MAX_VALUE).toInt().toShort()
    }

    private val hi by lazy { click(1760.0, 45, 0.95f) }
    private val mid by lazy { click(1100.0, 40, 0.8f) }
    private val lo by lazy { click(800.0, 30, 0.45f) }

    fun restartBar() { resetCount = true }

    fun start() {
        if (running) return
        running = true
        playing.value = true
        val minBuf = AudioTrack.getMinBufferSize(SR, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val track = AudioTrack.Builder()
            .setAudioAttributes(attrs())
            .setAudioFormat(monoFormat())
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(maxOf(minBuf, 4096))
            .build()
        val marks = ConcurrentLinkedQueue<LongArray>() // [frame, beat, bar]
        thread = Thread {
            var written = 0L
            var tick = 0
            var barNo = 0
            var frac = 0.0
            val chunk = 1024
            try {
                track.play()
                while (running) {
                    if (resetCount) { tick = 0; resetCount = false }
                    val sub = subdiv
                    val beats = beatsPerBar
                    val perBar = beats * sub
                    if (tick >= perBar) { tick = 0; barNo++ }
                    val beatIdx = tick / sub
                    val isBeat = tick % sub == 0
                    val sound = when {
                        !isBeat -> lo
                        beatIdx == 0 && accent -> hi
                        else -> mid
                    }
                    val exact = SR * 60.0 / (bpm * sub) + frac
                    val len = exact.toInt()
                    frac = exact - len
                    val buf = ShortArray(len)
                    System.arraycopy(sound, 0, buf, 0, minOf(sound.size, len))
                    if (isBeat) marks.add(longArrayOf(written, beatIdx.toLong(), barNo.toLong()))
                    var off = 0
                    while (off < len && running) {
                        val n = track.write(buf, off, minOf(chunk, len - off))
                        if (n <= 0) break
                        off += n
                    }
                    written += len
                    tick++
                }
            } catch (_: Exception) {
            } finally {
                runCatching { track.pause(); track.flush(); track.stop() }
                track.release()
            }
        }.apply { name = "metronome"; priority = Thread.MAX_PRIORITY; start() }
        // Synchronise l'affichage avec ce qui sort réellement du haut-parleur.
        poller = Thread {
            while (running) {
                val head = runCatching { track.playbackHeadPosition.toLong() and 0xFFFFFFFFL }.getOrDefault(0L)
                while (true) {
                    val m = marks.peek() ?: break
                    if (m[0] > head) break
                    marks.poll()
                    beat.value = m[1].toInt()
                    bar.value = m[2].toInt()
                }
                try { Thread.sleep(5) } catch (_: InterruptedException) { break }
            }
        }.apply { name = "metro-ui"; start() }
    }

    fun stop() {
        running = false
        thread?.join(600)
        poller?.join(100)
        thread = null; poller = null
        beat.value = -1
        bar.value = 0
        playing.value = false
    }

    fun toggle() = if (running) stop() else start()
}
