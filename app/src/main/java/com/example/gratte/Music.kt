package com.example.gratte

import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToInt

/** Petite boîte à outils de théorie musicale. */
object Music {
    val SHARP = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    /** Noms utilisés à l'affichage des accords (convention la plus courante à la guitare). */
    val DISPLAY = listOf("C", "C#", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B")
    /** Noms des notes de basse (« D/F# », « E/G# », « C/Bb »). */
    val BASS = listOf("C", "C#", "D", "Eb", "E", "F", "F#", "G", "G#", "A", "Bb", "B")
    private val LATIN = listOf("Do", "Do#", "Ré", "Mib", "Mi", "Fa", "Fa#", "Sol", "Lab", "La", "Sib", "Si")

    /** Cordes à vide en MIDI, de la 6e (grave) à la 1re (aiguë). */
    val OPEN_STRINGS = intArrayOf(40, 45, 50, 55, 59, 64)

    fun latin(pc: Int) = LATIN[((pc % 12) + 12) % 12]

    fun pitchClass(name: String): Int? {
        if (name.isEmpty()) return null
        val base = when (name[0].uppercaseChar()) {
            'C' -> 0; 'D' -> 2; 'E' -> 4; 'F' -> 5; 'G' -> 7; 'A' -> 9; 'B' -> 11
            else -> return null
        }
        var pc = base
        for (c in name.drop(1)) when (c) {
            '#', '♯' -> pc++
            'b', '♭' -> pc--
            else -> return null
        }
        return ((pc % 12) + 12) % 12
    }

    fun midiToFreq(midi: Double, a4: Double = 440.0) = a4 * 2.0.pow((midi - 69) / 12.0)
    fun freqToMidi(freq: Double, a4: Double = 440.0) = 69 + 12 * log2(freq / a4)
    fun noteName(midi: Int) = SHARP[((midi % 12) + 12) % 12]
    fun octave(midi: Int) = midi / 12 - 1

    // ---------- Accordages ----------

    data class Tuning(val name: String, val notes: IntArray, val group: String = "Classiques") {
        fun label() = notes.joinToString(" ") { noteName(it) }
    }

    /** Les noms déjà utilisés restent identiques : l'accordage choisi est mémorisé par sa position. */
    val TUNINGS = listOf(
        Tuning("Standard", intArrayOf(40, 45, 50, 55, 59, 64)),
        Tuning("Drop D", intArrayOf(38, 45, 50, 55, 59, 64)),
        Tuning("½ ton plus bas", intArrayOf(39, 44, 49, 54, 58, 63)),
        Tuning("1 ton plus bas", intArrayOf(38, 43, 48, 53, 57, 62)),
        Tuning("Drop C", intArrayOf(36, 43, 48, 53, 57, 62), "Metal"),
        Tuning("Open G", intArrayOf(38, 43, 50, 55, 59, 62), "Open et folk"),
        Tuning("Open D", intArrayOf(38, 45, 50, 54, 57, 62), "Open et folk"),
        Tuning("Open E", intArrayOf(40, 47, 52, 56, 59, 64), "Open et folk"),
        Tuning("DADGAD", intArrayOf(38, 45, 50, 55, 57, 62), "Open et folk"),
        // Metal et nu metal
        Tuning("Drop C#", intArrayOf(37, 44, 49, 54, 58, 63), "Metal"),
        Tuning("Drop B", intArrayOf(35, 42, 47, 52, 56, 61), "Metal"),
        Tuning("Drop A", intArrayOf(33, 40, 45, 50, 54, 59), "Metal"),
        Tuning("Do standard (C)", intArrayOf(36, 41, 46, 51, 55, 60), "Metal"),
        Tuning("Si standard (B)", intArrayOf(35, 40, 45, 50, 54, 59), "Metal"),
        Tuning("Double drop D", intArrayOf(38, 45, 50, 55, 59, 62), "Open et folk"),
        // Open tunings
        Tuning("Open A", intArrayOf(40, 45, 52, 57, 61, 64), "Open et folk"),
        Tuning("Open C", intArrayOf(36, 43, 48, 55, 60, 64), "Open et folk"),
        Tuning("Open D mineur", intArrayOf(38, 45, 50, 53, 57, 62), "Open et folk"),
        Tuning("Open C6", intArrayOf(36, 45, 48, 55, 60, 64), "Open et folk"),
        // 7 cordes
        Tuning("7 cordes", intArrayOf(35, 40, 45, 50, 55, 59, 64), "7 cordes"),
        Tuning("7 cordes Drop A", intArrayOf(33, 40, 45, 50, 55, 59, 64), "7 cordes"),
    )

    // ---------- Accords ----------

    data class Chord(val root: Int, val quality: String, val bass: Int?) {
        fun name(): String = DISPLAY[root] + quality + (bass?.let { "/" + BASS[it] } ?: "")
    }

    private val CHORD_RE = Regex("^([A-G][#b♯♭]?)([^/\\s]*)(?:/([A-G][#b♯♭]?))?$")

    fun parseChord(token: String): Chord? {
        val m = CHORD_RE.matchEntire(token.trim()) ?: return null
        val root = pitchClass(m.groupValues[1]) ?: return null
        val q = m.groupValues[2]
        if (q.isNotEmpty() && !QUALITY_RE.matches(q)) return null
        val bass = m.groupValues[3].takeIf { it.isNotEmpty() }?.let { pitchClass(it) ?: return null }
        return Chord(root, q, bass)
    }

    /** Ce qui peut suivre la fondamentale pour qu'un mot soit reconnu comme accord. */
    private val QUALITY_RE = Regex("^(m|min|maj|M|dim|aug|sus|add|°|ø|\\+|-|[0-9]|b|#|\\(|\\))*$")

    fun isChord(token: String) = parseChord(token) != null

    fun transpose(token: String, semis: Int): String {
        if (semis == 0) return token
        val c = parseChord(token) ?: return token
        return Chord((c.root + semis + 120) % 12, c.quality, c.bass?.let { (it + semis + 120) % 12 }).name()
    }

    /** Ramène les variantes d'écriture vers les qualités connues du dictionnaire. */
    fun normalizeQuality(q: String): String = when (q) {
        "", "maj", "M" -> ""
        "m", "min", "-" -> "m"
        "M7", "maj7", "Maj7", "Δ", "Δ7" -> "maj7"
        "m7", "min7", "-7" -> "m7"
        "sus" -> "sus4"
        "°", "dim" -> "dim"
        "°7", "dim7" -> "dim7"
        "+", "aug", "+5" -> "aug"
        "ø", "m7b5", "ø7" -> "m7b5"
        "add2" -> "add9"
        "6add9", "6/9", "69" -> "6"
        "maj9", "add11" -> "maj7"
        "m9", "m11" -> "m7"
        "11", "13" -> "9"
        else -> q
    }

    /** Fréquence en Hz d'une note MIDI (accordée à 440). */
    fun freq(midi: Int) = midiToFreq(midi.toDouble())

    fun cents(freq: Double, targetMidi: Int, a4: Double) =
        ((freqToMidi(freq, a4) - targetMidi) * 100).roundToInt()

    fun tempoName(bpm: Int) = when {
        bpm < 45 -> "Grave"
        bpm < 60 -> "Largo"
        bpm < 76 -> "Adagio"
        bpm < 108 -> "Andante"
        bpm < 120 -> "Moderato"
        bpm < 156 -> "Allegro"
        bpm < 176 -> "Vivace"
        bpm < 200 -> "Presto"
        else -> "Prestissimo"
    }
}
