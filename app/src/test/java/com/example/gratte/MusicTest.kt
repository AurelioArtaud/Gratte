package com.example.gratte

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicTest {
    @Test
    fun youtubeSearchForOriginals() {
        val byId = Library.songs.associateBy { it.id }
        assertEquals("Behind Blue Eyes The Who", ytQuery(byId.getValue("behindblue")))
        assertEquals("Numb Linkin Park", ytQuery(byId.getValue("numb")))
        assertEquals(null, ytQuery(byId.getValue("penta")))
        assertEquals(null, ytQuery(byId.getValue("ex-dropd")))
        assertEquals(null, ytQuery(byId.getValue("blues12")))
        assertTrue(ytUrl("Numb Linkin Park").endsWith("search_query=Numb+Linkin+Park"))
        val page = """{"videoRenderer":{"videoId":"kXYiU_JCYtU","x":1},{"videoRenderer":{"videoId":"8qJcbeO3Ajs"},""" +
            """{"videoRenderer":{"videoId":"kXYiU_JCYtU"},{"playlistRenderer":{"videoId":"zzzzzzzzzzz"}"""
        assertEquals(listOf("kXYiU_JCYtU", "8qJcbeO3Ajs"), Yt.parseIds(page))
    }

    @Test
    fun everyVoicingOnlyUsesChordTones() {
        val bad = mutableListOf<String>()
        for (root in 0..11) for ((q, _) in ChordBook.QUALITIES) {
            val name = Music.Chord(root, q, null).name()
            val tones = ChordBook.notesOf(name).toSet()
            val vs = ChordBook.voicings(name)
            if (vs.isEmpty()) bad += "$name: aucune position"
            for (v in vs) {
                val pcs = v.frets.mapIndexedNotNull { s, f -> f?.let { (Music.OPEN_STRINGS[s] + it) % 12 } }
                if (!tones.containsAll(pcs)) bad += "$name ${v.frets}: notes ${pcs.map { Music.SHARP[it] }}"
                if (name != "Bm" && pcs.first() != Music.parseChord(name)!!.root) bad += "$name ${v.frets}: basse ≠ fondamentale"
            }
        }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }

    @Test
    fun everyLibraryChordHasADiagram() {
        val missing = mutableSetOf<String>()
        for (s in Library.songs) for (line in s.body.lines()) if (line.trim().startsWith("|"))
            line.split(Regex("[|\\s]+")).filter { it.isNotEmpty() }.forEach { tok ->
                if (!Music.isChord(tok)) missing += "${s.title}: '$tok' non reconnu"
                else for (k in 0..11) if (ChordBook.voicings(Music.transpose(tok, k)).isEmpty()) missing += Music.transpose(tok, k)
            }
        assertTrue(missing.joinToString("\n"), missing.isEmpty())
    }

    @Test
    fun transposeAndParse() {
        assertEquals("A", Music.transpose("G", 2))
        assertEquals("F#m7", Music.transpose("Em7", 2))
        assertEquals("E/G#", Music.transpose("D/F#", 2))
        assertTrue(!Music.isChord("Couplet"))
        assertTrue(Music.isChord("A7sus4"))
    }

    @Test
    fun commonChordsHaveAnOpenShapeFirst() {
        val open = listOf("C", "D", "E", "G", "A", "Am", "Em", "Dm", "D7", "E7", "A7", "G7", "C7", "Dsus4", "Dsus2", "Asus2",
            "Asus4", "Cadd9", "Dmaj7", "Cmaj7", "Am7", "Em7", "Dm7", "D6", "B7", "F")
        val bad = open.filter { ChordBook.voicings(it).first().maxFret > 3 }
        assertTrue("Pas de forme ouverte en premier : $bad", bad.isEmpty())
    }
}
