package com.example.gratte

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Recherche et lecture de tablatures sur Ultimate Guitar, affichées directement dans l'appli.
 * Rien n'est embarqué dans l'APK : chaque page est chargée à la demande, comme le ferait un navigateur.
 */
object Ug {
    data class Result(
        val title: String, val artist: String, val type: String,
        val votes: Int, val stars: Int, val url: String,
    ) {
        val id get() = "ug-" + url.substringAfterLast('-')
        val typeLabel get() = when (type) { "CRD" -> "Accords"; "TAB" -> "Tablature"; "BASS" -> "Basse"; "UKE" -> "Ukulélé"; else -> type }
    }

    private const val UA = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Mobile Safari/537.36"
    /** Seuls ces formats sont du texte lisible (les « PRO », « OFFICIAL », vidéos… ne le sont pas). */
    private val TEXT_TYPES = setOf("CRD", "TAB", "BASS", "UKE")

    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.setRequestProperty("User-Agent", UA)
        c.setRequestProperty("Accept-Language", "fr-FR,fr;q=0.9,en;q=0.8")
        c.connectTimeout = 10_000
        c.readTimeout = 15_000
        try {
            if (c.responseCode !in 200..299) throw java.io.IOException("Le site a répondu ${c.responseCode}")
            return c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    private val cache = java.util.concurrent.ConcurrentHashMap<String, List<Result>>()

    fun cached(query: String) = cache[query.lowercase()]

    /** Résultats texte, les mieux notés d'abord. */
    fun search(query: String): List<Result> = cache.getOrPut(query.lowercase()) {
        parseSearch(get("https://www.ultimate-guitar.com/search.php?search_type=title&value=" + URLEncoder.encode(query, "UTF-8")))
            .sortedByDescending { it.votes }.take(40)
    }

    fun fetch(r: Result): Song = parseTab(get(r.url), r)

    // ------------------------------------------------------------------
    //  Catalogue (sans recherche) : les plus consultés, par catégorie
    // ------------------------------------------------------------------
    data class Category(val label: String, val params: String)

    val CATEGORIES = listOf(
        Category("Populaires", ""),
        Category("Metal", "&genres[]=8"),
        Category("Nu metal", "&subgenres[]=25"),
        Category("Heavy metal", "&subgenres[]=6"),
        Category("Metal alternatif", "&subgenres[]=26"),
        Category("Rock", "&genres[]=4"),
        Category("Hard rock", "&subgenres[]=7"),
        Category("Débutant", "&difficulty[]=1&difficulty[]=2"),
        Category("Films et jeux", "&genres[]=680"),
        Category("Blues", "&genres[]=99"),
        Category("Folk", "&genres[]=666"),
        Category("Pop", "&genres[]=14"),
        Category("Chanson", "&subgenres[]=140"),
    )

    private val exploreCache = java.util.concurrent.ConcurrentHashMap<String, List<Result>>()

    fun cachedExplore(c: Category, page: Int) = exploreCache["${c.params}|$page"]

    /** page commence à 1 ; 50 morceaux par page, 20 pages au maximum. */
    fun explore(c: Category, page: Int): List<Result> = exploreCache.getOrPut("${c.params}|$page") {
        parseExplore(get("https://www.ultimate-guitar.com/explore?type[]=Chords&type[]=Tabs&order=hitstotal_desc${c.params}&page=$page"))
    }

    fun parseExplore(html: String): List<Result> {
        val raw = Regex("class=\"js-store\"\\s+data-content=\"([^\"]*)\"").find(html)?.groupValues?.get(1)
            ?: throw IllegalStateException("Format de page inattendu")
        val tabs = JSONObject(unescape(raw)).getJSONObject("store").getJSONObject("page").getJSONObject("data")
            .optJSONObject("data")?.optJSONArray("tabs") ?: return emptyList()
        val out = mutableListOf<Result>()
        for (i in 0 until tabs.length()) {
            val t = tabs.getJSONObject(i)
            if (t.optString("tab_access_type", "public") != "public") continue
            val type = when (t.optString("type")) { "Chords" -> "CRD"; "Tabs" -> "TAB"; else -> continue }
            val url = t.optString("tab_url").takeIf { it.startsWith("https://tabs.ultimate-guitar.com/") } ?: continue
            out += Result(
                title = t.optString("song_name"), artist = t.optString("artist_name"), type = type,
                votes = t.optInt("votes"), stars = Math.round(t.optDouble("rating", 0.0)).toInt(), url = url,
            )
        }
        return out
    }

    // ------------------------------------------------------------------
    //  Analyse (fonctions pures, testées hors appareil)
    // ------------------------------------------------------------------
    fun unescape(s: String): String = Regex("&(#x?[0-9a-fA-F]+|quot|amp|lt|gt|apos|nbsp);").replace(s) { m ->
        when (val e = m.groupValues[1]) {
            "quot" -> "\""; "amp" -> "&"; "lt" -> "<"; "gt" -> ">"; "apos" -> "'"; "nbsp" -> " "
            else -> {
                val code = if (e.startsWith("#x") || e.startsWith("#X")) e.substring(2).toIntOrNull(16) else e.substring(1).toIntOrNull()
                code?.let { String(Character.toChars(it)) } ?: m.value
            }
        }
    }

    private fun clean(html: String) = unescape(html.replace(Regex("<[^>]+>"), "")).replace(Regex("\\s+"), " ").trim()

    fun parseSearch(html: String): List<Result> {
        val out = mutableListOf<Result>()
        for (a in html.split(Regex("<article class=\"[^\"]*ugm-list--link")).drop(1)) {
            val url = Regex("href=\"(https://tabs\\.ultimate-guitar\\.com/tab/[^\"]+)\"").find(a)?.groupValues?.get(1) ?: continue
            val title = Regex("class=\"js-link-song\">(.*?)</a>", RegexOption.DOT_MATCHES_ALL).find(a)?.groupValues?.get(1)?.let(::clean) ?: continue
            val artist = Regex("class=\"link-secondary[^\"]*\"\\s+href=\"[^\"]*\"\\s*>(.*?)</a>", RegexOption.DOT_MATCHES_ALL)
                .find(a)?.groupValues?.get(1)?.let(::clean) ?: ""
            val type = Regex("ugm-list--type\">(.*?)</div>", RegexOption.DOT_MATCHES_ALL).find(a)?.groupValues?.get(1)?.let(::clean) ?: ""
            if (type !in TEXT_TYPES) continue
            val votes = Regex("ig-list--rating[^>]*>([\\d,. ]+)<").find(a)?.groupValues?.get(1)?.filter(Char::isDigit)?.toIntOrNull() ?: 0
            val stars = Regex("ugm-icon__star active").findAll(a).count()
            out += Result(title, artist, type, votes, stars, url)
        }
        return out.distinctBy { it.url }
    }

    private val TUNINGS_FR = mapOf(
        "standard" to "", "half step down" to "½ ton plus bas", "full step down" to "1 ton plus bas",
        "drop d" to "Drop D", "drop c" to "Drop C", "open g" to "Open G", "open d" to "Open D", "open e" to "Open E", "dadgad" to "DADGAD",
    )

    fun parseTab(html: String, r: Result): Song {
        val raw = Regex("class=\"js-store\"\\s+data-content=\"([^\"]*)\"").find(html)?.groupValues?.get(1)
            ?: throw IllegalStateException("Format de page inattendu")
        val data = JSONObject(unescape(raw)).getJSONObject("store").getJSONObject("page").getJSONObject("data")
        val tab = data.optJSONObject("tab") ?: JSONObject()
        val view = data.optJSONObject("tab_view") ?: JSONObject()
        val content = view.optJSONObject("wiki_tab")?.optString("content").orEmpty()
        if (content.isBlank()) throw IllegalStateException("Cette version n'a pas de texte lisible")
        val meta = view.optJSONObject("meta")
        val tuningName = meta?.optJSONObject("tuning")?.optString("name").orEmpty()
        val tuningValue = meta?.optJSONObject("tuning")?.optString("value").orEmpty()
        val tuning = TUNINGS_FR[tuningName.lowercase()] ?: tuningValue.ifEmpty { tuningName }
        val capo = (if (tab.isNull("capo")) 0 else tab.optInt("capo", 0)).takeIf { it > 0 }
            ?: meta?.optInt("capo", 0)?.takeIf { it in 1..12 }
            ?: Regex("(?i)capo\\s*:?\\s*(?:on\\s*)?(\\d{1,2})").find(content)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 1..12 }
            ?: 0
        val key = tab.optString("tonality_name").takeIf { it.isNotEmpty() && it != "null" && Music.isChord(it) } ?: ""
        return Song(
            id = r.id,
            title = tab.optString("song_name").ifEmpty { r.title },
            artist = tab.optString("artist_name").ifEmpty { r.artist },
            kind = if (r.type == "CRD") Song.Kind.GRID else Song.Kind.TAB,
            level = 2, key = key, capo = capo,
            body = toBody(content), tuning = tuning,
            focus = "", source = r.url,
            strums = runCatching { Strum.fromUg(view.optJSONArray("strummings")) }.getOrDefault(emptyList()),
        )
    }

    private val SECTIONS = listOf(
        "pre-chorus" to "Pré-refrain", "chorus" to "Refrain", "verse" to "Couplet", "bridge" to "Pont",
        "outro" to "Final", "interlude" to "Interlude", "instrumental" to "Instrumental", "intro" to "Intro",
        "riff" to "Riff", "solo" to "Solo", "hook" to "Refrain", "break" to "Pause",
    )

    private fun french(section: String): String {
        val low = section.lowercase()
        val hit = SECTIONS.firstOrNull { low.startsWith(it.first) } ?: return section
        return hit.second + section.substring(hit.first.length)
    }

    /** Convertit le balisage du site ([ch]G[/ch], [tab], [Verse]) vers le format de l'appli. */
    fun toBody(content: String): String {
        val s = content.replace("\r\n", "\n").replace("[tab]", "").replace("[/tab]", "")
            .replace(Regex("\\[ch](.*?)\\[/ch]")) { it.groupValues[1] }
        return s.lines().joinToString("\n") { line ->
            val t = line.trim()
            val section = Regex("^\\[([^\\]]{1,40})]$").matchEntire(t)?.groupValues?.get(1)
            when {
                section != null && !Music.isChord(section) -> "# " + french(section)
                // Évite qu'une ligne du site soit prise pour une remarque ou un titre de l'appli.
                line.startsWith(">") || line.startsWith("#") -> " $line"
                else -> line
            }
        }.trim()
    }
}
