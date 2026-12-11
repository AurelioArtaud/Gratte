package com.example.gratte

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.log2
import kotlin.math.sin
import kotlin.random.Random

class PitchTest {
    /** Signal proche d'une corde : fondamentale faible, harmoniques fortes, bruit. */
    private fun guitar(f: Double): FloatArray {
        val r = Random(1)
        val amps = doubleArrayOf(0.5, 1.0, 0.8, 0.5, 0.3, 0.2)
        return FloatArray(4096) { i ->
            val t = i / 44100.0
            var v = 0.0
            amps.forEachIndexed { h, a -> v += a * sin(2 * PI * f * (h + 1) * t + h) }
            (v * 0.15 * exp(-t * 2) + (r.nextDouble() - 0.5) * 0.02).toFloat()
        }
    }

    @Test
    fun detectsEveryStringWithinTwoCents() {
        val report = StringBuilder()
        var ok = true
        for (tuning in Music.TUNINGS) for (midi in tuning.notes) for (detune in listOf(-30.0, 0.0, 17.0)) {
            val f = Music.midiToFreq(midi + detune / 100)
            val got = Tuner.yin(guitar(f))
            val err = if (got == null) 999.0 else 1200 * log2(got / f)
            if (abs(err) > 2) { ok = false; report.append("${tuning.name} ${Music.noteName(midi)} ${"%.1f".format(f)}Hz -> $got (${"%.1f".format(err)} c)\n") }
        }
        assertTrue(report.toString(), ok)
    }

    @Test
    fun silenceGivesNothing() {
        val r = Random(2)
        assertTrue(Tuner.yin(FloatArray(4096) { ((r.nextDouble() - 0.5) * 0.01).toFloat() }) == null)
    }
}
