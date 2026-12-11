package com.example.gratte

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

class OnlineTest {
    /** Pages réelles enregistrées pendant le développement (le test est ignoré si elles manquent). */
    private val dir = File(System.getProperty("ugPages") ?: "/tmp/claude-1000/s/144592553962/scratchpad/ug")

    @Test
    fun convertsMarkup() {
        val body = Ug.toBody("[Verse 1]\n[tab][ch]Em[/ch]      [ch]A[/ch]\n   Listen[/tab]\n[Chorus]\n[ch]Am[/ch]")
        assertEquals("# Couplet 1\nEm      A\n   Listen\n# Refrain\nAm", body)
        assertEquals("a \"b\" & é", Ug.unescape("a &quot;b&quot; &amp; &#233;"))
    }

    @Test
    fun parsesRealPages() {
        val search = File(dir, "search.html"); val tab = File(dir, "tab.html")
        assumeTrue(search.exists() && tab.exists())
        val results = Ug.parseSearch(search.readText())
        assertTrue(results.size > 10)
        assertTrue(results.all { it.type in setOf("CRD", "TAB", "BASS", "UKE") })
        val r = results.first { it.url.endsWith("1054619") }
        assertEquals("The Chain (ver 2)", r.title)
        assertEquals(3238, r.votes)
        val song = Ug.parseTab(tab.readText(), r)
        assertEquals("The Chain", song.title)
        assertEquals("Em", song.key)
        assertTrue(song.body.contains("# Couplet 1"))
        assertTrue(!song.body.contains("[ch]"))
        println(song.body.take(600))
    }

    @Test
    fun parsesExplorePage() {
        val f = File(dir, "metal.html")
        assumeTrue(f.exists())
        val list = Ug.parseExplore(f.readText())
        assertTrue(list.size >= 40)
        assertEquals("Metallica", list.first().artist)
        assertTrue(list.all { it.type == "CRD" || it.type == "TAB" })
        assertTrue(list.all { it.stars in 0..5 })
    }

    @Test
    fun parsesStrummings() {
        val f = File(dir, "numb.html")
        assumeTrue(f.exists())
        val song = Ug.parseTab(f.readText(), Ug.Result("Numb", "Linkin Park", "CRD", 0, 0, "https://tabs.ultimate-guitar.com/tab/linkin-park/numb-chords-90873"))
        assertEquals(1, song.strums.size)
        val st = song.strums[0]
        assertEquals("Couplet / Refrain", st.part)
        assertEquals(16, st.codes.size)
        assertEquals(4, st.perBeat)
        assertEquals(listOf(1, 202, 202, 101), st.codes.take(4))
        assertEquals(110, st.bpm)
    }

    @Test
    fun strumShorthandAndJson() {
        val st = Strum.of("x", "d-DU xXp.", group = 3)
        assertEquals(listOf(3, 202, 1, 101, 2, 102, 201, 203), st.codes)
        assertEquals(st, Strum.fromJson(st.toJson()))
        assertEquals(3, Strums.BUILTIN.getValue("perfect")[0].perBeat)
        assertTrue(Library.songs.first { it.id == "horse" }.strums.isNotEmpty())
    }
}
