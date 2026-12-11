package com.example.gratte

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.URLEncoder

private enum class Filter(val label: String) { ALL("Tous"), WEB("Internet"), METAL("Metal"), EX("Exercices"), FAV("Favoris"), ROCK("Rock & film"), TAB("Tablatures"), GRID("Grilles"), MINE("Mes morceaux") }

fun openUrl(ctx: Context, url: String) {
    try {
        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
    }
}

private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
fun ugUrl(q: String) = "https://www.ultimate-guitar.com/search.php?search_type=title&value=${enc(q)}"
fun songsterrUrl(q: String) = "https://www.songsterr.com/?pattern=${enc(q)}"

/**
 * Recherche YouTube du morceau original, ou null quand il n'y a rien à écouter (exercices).
 * Les précisions entre parenthèses de l'artiste (« repris par… ») sont retirées, comme « Moi » des morceaux perso.
 */
fun ytQuery(s: Song): String? {
    if (s.kind == Song.Kind.EXERCISE || s.artist.startsWith("Exercice") || s.artist == "Grille standard") return null
    val artist = s.artist.replace(Regex("\\s*\\(.*?\\)"), "").trim().takeUnless { it == "Moi" }.orEmpty()
    return "${s.title} $artist".trim().ifEmpty { null }
}

fun ytUrl(q: String) = "https://www.youtube.com/results?search_query=${enc(q)}"

@Composable
fun SongsScreen() {
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<Song?>(null) }
    var creating by remember { mutableStateOf(false) }
    var version by remember { mutableIntStateOf(0) } // force le rechargement après une modif
    val all = remember(version) { Store.userSongs() + Library.songs }
    val query = rememberSaveable { mutableStateOf("") }
    val filter = rememberSaveable { mutableStateOf(Filter.ALL) }
    val webCat = rememberSaveable { mutableIntStateOf(0) }
    val webPages = rememberSaveable { mutableIntStateOf(1) }
    // Morceau du web : résultat choisi, puis contenu chargé
    var pending by remember { mutableStateOf<Ug.Result?>(null) }
    var online by remember { mutableStateOf<Song?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }

    LaunchedEffect(pending, attempt) {
        val r = pending ?: return@LaunchedEffect
        loadError = null
        try {
            online = withContext(Dispatchers.IO) { Ug.fetch(r) }
            pending = null
        } catch (e: Exception) {
            loadError = e.message ?: "Connexion impossible"
        }
    }

    val open = all.firstOrNull { it.id == openId }
    when {
        pending != null -> OnlineLoading(pending!!, loadError, onRetry = { attempt++ }, onBack = { pending = null })
        online != null -> {
            val o = online!!
            BackHandler { online = null }
            val isSaved = all.any { it.id == o.id }
            SongView(o, onBack = { online = null }, onEdit = {}, onDelete = {}, saved = isSaved, onToggleSave = {
                if (isSaved) Store.deleteUserSong(o.id) else Store.saveUserSong(o.copy(user = true))
                version++
            })
        }
        creating || editing != null -> SongEditor(editing, onClose = { creating = false; editing = null }) { saved ->
            Store.saveUserSong(saved); version++; creating = false; editing = null; openId = saved.id
        }
        open != null -> {
            BackHandler { openId = null }
            SongView(open, onBack = { openId = null }, onEdit = { editing = open }, onDelete = {
                Store.deleteUserSong(open.id); version++; openId = null
            }, saved = if (open.source.isNotEmpty()) true else null, onToggleSave = {
                // Retirer un morceau du web : on reste sur la page, avec « Enregistrer » de nouveau disponible.
                Store.deleteUserSong(open.id); version++; online = open.copy(user = false); openId = null
            })
        }
        else -> SongList(all, query, filter, webCat, webPages, onOpen = { s -> if (s.source.isNotEmpty() && !s.user) online = s else openId = s.id }, onNew = { creating = true }, onOnline = { r ->
            if (all.any { it.id == r.id }) openId = r.id else pending = r
        })
    }
}

@Composable
private fun SongList(
    all: List<Song>, queryState: MutableState<String>, filterState: MutableState<Filter>,
    webCatState: MutableIntState, webPagesState: MutableIntState,
    onOpen: (Song) -> Unit, onNew: () -> Unit, onOnline: (Ug.Result) -> Unit,
) {
    val ctx = LocalContext.current
    var query by queryState
    var filter by filterState
    var results by remember { mutableStateOf<List<Ug.Result>?>(null) }
    var searching by remember { mutableStateOf(false) }
    var netError by remember { mutableStateOf<String?>(null) }
    var favs by remember { mutableStateOf(Store.favorites()) }
    val q = query.trim().lowercase()

    // ---- Catalogue Internet (sans recherche) ----
    var webCat by webCatState
    var webPages by webPagesState
    val cat = Ug.CATEGORIES[webCat.coerceIn(0, Ug.CATEGORIES.lastIndex)]
    val webItems = remember(cat) { mutableStateListOf<Ug.Result>() }
    var webLoading by remember { mutableStateOf(false) }
    var webError by remember { mutableStateOf<String?>(null) }
    var webRetry by remember { mutableIntStateOf(0) }
    var loadedPages by remember(cat) { mutableIntStateOf(0) }
    val browsing = filter == Filter.WEB && q.isEmpty()
    LaunchedEffect(cat, webPages, browsing, webRetry) {
        if (!browsing) return@LaunchedEffect
        webError = null
        if (loadedPages >= webPages) return@LaunchedEffect
        webLoading = true
        try {
            for (pg in (loadedPages + 1)..webPages.coerceAtMost(20)) {
                val items = Ug.cachedExplore(cat, pg) ?: withContext(Dispatchers.IO) { Ug.explore(cat, pg) }
                webItems.addAll(items.filter { n -> webItems.none { it.url == n.url } })
                loadedPages = pg
            }
        } catch (e: Exception) {
            webError = "Impossible de charger le catalogue : vérifie ta connexion."
        }
        webLoading = false
    }
    LaunchedEffect(q) {
        netError = null
        if (q.length < 2) { results = null; searching = false; return@LaunchedEffect }
        Ug.cached(q)?.let { results = it; searching = false; return@LaunchedEffect }
        delay(700) // attend la fin de la frappe
        searching = true
        try {
            results = withContext(Dispatchers.IO) { Ug.search(q) }
        } catch (e: Exception) {
            netError = "Recherche en ligne impossible : vérifie ta connexion."
            results = null
        }
        searching = false
    }
    val list = all.filter { s ->
        (q.isEmpty() || "${s.title} ${s.artist} ${s.focus}".lowercase().let { hay -> q.split(Regex("\\s+")).all { hay.contains(it) } }) && when (filter) {
            Filter.ALL -> true
            Filter.WEB -> false
            Filter.METAL -> s.genre == "Metal"
            Filter.ROCK -> s.genre == "Rock" || s.genre == "Film"
            Filter.FAV -> s.id in favs
            Filter.MINE -> s.user
            Filter.TAB -> s.kind == Song.Kind.TAB
            Filter.GRID -> s.kind == Song.Kind.GRID
            Filter.EX -> s.kind == Song.Kind.EXERCISE
        }
    }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp)) {
            item { ScreenTitle("Morceaux", "${Library.songs.size} intégrés · des millions en ligne") }
            item {
                OutlinedTextField(
                    query, { query = it }, Modifier.fillMaxWidth(),
                    placeholder = { Text("Titre ou artiste") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    trailingIcon = { if (query.isNotEmpty()) IconButton({ query = "" }) { Icon(Icons.Filled.Close, "Effacer") } },
                    singleLine = true, shape = RoundedCornerShape(14.dp), colors = fieldColors(),
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(Filter.entries) { f -> Pill(f.label, f == filter) { filter = f } }
                }
                Spacer(Modifier.height(12.dp))
            }
            if (browsing) {
                item {
                    Text("Les plus joués sur Ultimate Guitar", color = Pal.accent, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(Ug.CATEGORIES) { i, c -> Pill(c.label, i == webCat) { if (i != webCat) { webCat = i; webPages = 1 } } }
                    }
                    Spacer(Modifier.height(6.dp))
                    if (webError != null) Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(webError!!, color = Pal.bad, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        TextButton({ webRetry++ }) { Text("Réessayer", color = Pal.accent) }
                    }
                }
                items(webItems, key = { "web:" + it.url }) { r -> OnlineRow(r, saved = all.any { it.id == r.id }) { onOnline(r) } }
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                        when {
                            webLoading -> CircularProgressIndicator(Modifier.size(28.dp), color = Pal.accent, strokeWidth = 3.dp)
                            webItems.isNotEmpty() && webPages < 20 && webError == null ->
                                OutlinedButton({ webPages++ }) { Text("Voir 50 morceaux de plus", color = Pal.ink) }
                        }
                    }
                }
            }
            if (list.isEmpty() && q.isEmpty() && filter != Filter.WEB) item {
                Text(
                    when (filter) {
                        Filter.FAV -> "Aucun favori. Touche l'étoile d'un morceau pour le retrouver ici."
                        Filter.MINE -> "Tu n'as pas encore ajouté de morceau. Touche « Ajouter » en bas."
                        else -> "Rien dans la bibliothèque pour cette recherche. Essaie la recherche en ligne ci-dessus."
                    },
                    color = Pal.muted, modifier = Modifier.padding(vertical = 24.dp)
                )
            }
            items(list, key = { it.id }) { s ->
                SongRow(s, s.id in favs, onClick = { onOpen(s) }) {
                    Store.toggleFavorite(s.id); favs = Store.favorites()
                }
            }
            if (filter == Filter.ALL && q.isEmpty()) item {
                Row(
                    Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(16.dp)).background(Pal.accentSoft)
                        .clickable { filter = Filter.WEB }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Public, null, tint = Pal.accent)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text("Des milliers d'autres morceaux", color = Pal.ink, fontWeight = FontWeight.Bold)
                        Text("Parcours les plus joués sur Internet : metal, nu metal, rock, débutant…", color = Pal.muted, fontSize = 13.sp)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Pal.accent)
                }
            }
            if (q.isNotEmpty()) {
                item {
                    if (list.isEmpty() && filter != Filter.WEB) Text("Pas dans la bibliothèque de l'appli.", color = Pal.muted, modifier = Modifier.padding(vertical = 8.dp))
                    Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Sur Ultimate Guitar", color = Pal.accent, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                        if (searching) CircularProgressIndicator(Modifier.size(20.dp), color = Pal.accent, strokeWidth = 2.dp)
                    }
                    when {
                        q.length < 2 -> Text("Tape au moins deux lettres.", color = Pal.muted, fontSize = 13.sp)
                        netError != null -> Text(netError!!, color = Pal.bad, fontSize = 14.sp)
                        results?.isEmpty() == true -> Text("Aucun résultat lisible pour cette recherche.", color = Pal.muted, fontSize = 14.sp)
                        results == null && !searching -> Text("Recherche…", color = Pal.muted, fontSize = 14.sp)
                    }
                }
                items(results.orEmpty(), key = { "ug:" + it.url }) { r -> OnlineRow(r, saved = all.any { it.id == r.id }) { onOnline(r) } }
                item {
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton({ openUrl(ctx, ugUrl(query.trim())) }) { Text("Ouvrir le site", color = Pal.ink) }
                        OutlinedButton({ openUrl(ctx, songsterrUrl(query.trim())) }) { Text("Songsterr", color = Pal.ink) }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = onNew, containerColor = Pal.accent, contentColor = Pal.onAccent,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            icon = { Icon(Icons.Filled.Add, null) }, text = { Text("Ajouter") }
        )
    }
}

@Composable
private fun SongRow(s: Song, fav: Boolean, onClick: () -> Unit, onFav: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(Pal.card),
            contentAlignment = Alignment.Center
        ) {
            Text(
                s.key.ifEmpty { "–" }, fontWeight = FontWeight.Bold,
                color = when (s.kind) { Song.Kind.TAB -> Pal.accent; Song.Kind.GRID -> Pal.ink; Song.Kind.EXERCISE -> Pal.good }
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(s.title, fontWeight = FontWeight.SemiBold, color = Pal.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                s.artist + " · " + (if (s.user) "Perso" else s.kind.label) + (if (s.capo > 0) " · capo ${s.capo}" else "") +
                    (if (s.tuning.isNotEmpty()) " · ${s.tuning}" else ""),
                color = Pal.muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        LevelDots(s.level)
        IconButton(onFav) {
            Icon(if (fav) Icons.Filled.Star else Icons.Outlined.StarBorder, "Favori", tint = if (fav) Pal.accent else Pal.muted)
        }
    }
}

@Composable
private fun LevelDots(level: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(3) { i ->
            Box(Modifier.size(7.dp).clip(CircleShape).background(if (i < level) Pal.ink else Pal.line))
        }
    }
}

// ----------------------------------------------------------------------
//  Lecture d'un morceau
// ----------------------------------------------------------------------
private val TAB_LINE = Regex("^[A-Ga-g][#b]?\\s?\\|.*")
private val INLINE = Regex("\\[([^\\]]+)]")
private val FILLER = setOf("|", "||", "-", "/", "x2", "x3", "x4", "(x2)", "(x3)", "(x4)", "N.C.", "NC", "%")

private fun isChordLine(line: String): Boolean {
    val toks = line.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return toks.isNotEmpty() && toks.all { it in FILLER || Music.isChord(it) } && toks.any { Music.isChord(it) }
}

/** Transpose une ligne d'accords en gardant l'alignement avec les paroles en dessous. */
private fun transposeLine(line: String, semis: Int): String {
    if (semis == 0) return line
    val sb = StringBuilder()
    var debt = 0
    Regex("\\S+|\\s+").findAll(line).forEach { m ->
        val t = m.value
        if (t.isBlank()) {
            val keep = (t.length - debt).coerceAtLeast(1)
            debt = (debt - (t.length - 1)).coerceAtLeast(0)
            sb.append(" ".repeat(keep))
        } else {
            val n = Music.transpose(t, semis)
            debt += n.length - t.length
            if (debt < 0) { sb.append(n).append(" ".repeat(-debt)); debt = 0 } else sb.append(n)
        }
    }
    return sb.toString()
}

private sealed interface Block {
    data class Header(val text: String) : Block
    data class Note(val text: String) : Block
    data class Grid(val bars: List<List<String>>) : Block
    data class Mono(val lines: List<String>, val tab: Boolean) : Block
    data object Gap : Block
}

/** Convertit le texte en blocs affichables (avec support ChordPro [G]paroles). */
private fun parse(body: String, semis: Int): List<Block> {
    val out = mutableListOf<Block>()
    val mono = mutableListOf<String>()
    var monoTab = false
    fun flush() { if (mono.isNotEmpty()) { out += Block.Mono(mono.toList(), monoTab); mono.clear() } }
    for (raw in body.lines()) {
        val line = raw.trimEnd()
        val tab = TAB_LINE.matches(line.trimStart())
        when {
            line.isBlank() -> { flush(); if (out.lastOrNull() !is Block.Gap) out += Block.Gap }
            tab -> { if (mono.isNotEmpty() && !monoTab) flush(); monoTab = true; mono += line.trimStart() }
            line.startsWith("#") -> { flush(); out += Block.Header(line.trimStart('#', ' ')) }
            line.startsWith(">") -> { flush(); out += Block.Note(line.removePrefix(">").trim()) }
            line.trimStart().startsWith("|") && isChordLine(line) -> {
                flush()
                val bars = line.split("|").map { it.trim() }.filter { it.isNotEmpty() }
                    .map { bar -> bar.split(Regex("\\s+")).map { Music.transpose(it, semis) } }
                val last = out.lastOrNull()
                if (last is Block.Grid) out[out.size - 1] = Block.Grid(last.bars + listOf(emptyList()) + bars)
                else out += Block.Grid(bars)
            }
            INLINE.containsMatchIn(line) && INLINE.findAll(line).all { Music.isChord(it.groupValues[1]) } -> {
                if (monoTab) flush(); monoTab = false
                val chords = StringBuilder(); val words = StringBuilder()
                var i = 0
                for (m in INLINE.findAll(line)) {
                    words.append(line, i, m.range.first)
                    while (chords.length < words.length) chords.append(' ')
                    if (chords.isNotEmpty() && chords.last() != ' ') chords.append(' ')
                    while (words.length < chords.length) words.append(' ')
                    chords.append(Music.transpose(m.groupValues[1], semis))
                    i = m.range.last + 1
                }
                words.append(line.substring(i))
                mono += chords.toString(); mono += words.toString()
            }
            else -> {
                if (monoTab) flush(); monoTab = false
                mono += if (isChordLine(line)) transposeLine(line, semis) else line
            }
        }
    }
    flush()
    return out
}

private fun chordsIn(blocks: List<Block>): List<String> {
    val set = LinkedHashSet<String>()
    for (b in blocks) when (b) {
        is Block.Grid -> b.bars.flatten().filter { Music.isChord(it) }.forEach { set += it }
        is Block.Mono -> if (!b.tab) b.lines.filter { isChordLine(it) }
            .forEach { l -> l.trim().split(Regex("\\s+")).filter { Music.isChord(it) }.forEach { set += it } }
        else -> {}
    }
    return set.toList()
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SongView(
    s: Song, onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit,
    /** null = pas un morceau du web ; sinon indique s'il est enregistré dans « Mes morceaux ». */
    saved: Boolean? = null, onToggleSave: () -> Unit = {},
) {
    val ctx = LocalContext.current
    var semis by remember(s.id) { mutableIntStateOf(0) }
    var fav by remember(s.id, saved) { mutableStateOf(s.id in Store.favorites()) }
    var auto by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(1f) }
    var sheet by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var clip by remember(s.id) { mutableStateOf(false) }
    val yt = remember(s) { ytQuery(s) }
    val metroOn by Metronome.playing.collectAsState()
    val scroll = rememberScrollState()
    val blocks = remember(s, semis) { parse(s.body, semis) }
    val chords = remember(blocks) { chordsIn(blocks) }
    val density = LocalDensity.current
    var fs by remember { mutableIntStateOf(Store.getInt("fontsize", 14)) }
    fun setFs(v: Int) { fs = v.coerceIn(10, 22); Store.putInt("fontsize", fs) }

    LaunchedEffect(auto, speed) {
        val px = with(density) { 0.6.dp.toPx() } * speed
        while (auto) {
            if (scroll.value >= scroll.maxValue) { auto = false; break }
            scroll.scrollBy(px)
            delay(16)
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour", tint = Pal.ink) }
                Spacer(Modifier.weight(1f))
                if (s.user) IconButton(onEdit) { Icon(Icons.Filled.Edit, "Modifier", tint = Pal.ink) }
                if (s.user && saved == null) IconButton({ confirmDelete = true }) { Icon(Icons.Filled.Delete, "Supprimer", tint = Pal.ink) }
                IconButton({ setFs(fs - 1) }) { Icon(Icons.Filled.TextDecrease, "Texte plus petit", tint = Pal.ink) }
                IconButton({ setFs(fs + 1) }) { Icon(Icons.Filled.TextIncrease, "Texte plus grand", tint = Pal.ink) }
                IconButton({ openUrl(ctx, s.source.ifEmpty { ugUrl("${s.title} ${s.artist}") }) }) { Icon(Icons.Filled.Public, "Voir en ligne", tint = Pal.ink) }
                if (saved != false) IconButton({ Store.toggleFavorite(s.id); fav = !fav }) {
                    Icon(if (fav) Icons.Filled.Star else Icons.Outlined.StarBorder, "Favori", tint = if (fav) Pal.accent else Pal.ink)
                }
            }
            Box(Modifier.fillMaxWidth().weight(1f)) {
                Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 16.dp)) {
                    Text(s.title, fontSize = 30.sp, lineHeight = 32.sp, fontWeight = FontWeight.Black, color = Pal.ink)
                    Text(s.artist, color = Pal.muted, fontSize = 16.sp)
                    yt?.let { q ->
                        Spacer(Modifier.height(8.dp))
                        Row(
                            Modifier.clip(RoundedCornerShape(50)).background(Pal.accentSoft)
                                .clickable { clip = !clip }.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.PlayCircle, null, Modifier.size(20.dp), tint = Pal.accent)
                            Text(if (clip) "Masquer le clip" else "Écouter l'original", Modifier.padding(start = 6.dp), color = Pal.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                    if (saved != null) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .background(if (saved) Pal.accentSoft else Pal.accent)
                                .clickable(onClick = onToggleSave).padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(if (saved) Icons.Filled.CheckCircle else Icons.Filled.Download, null, tint = if (saved) Pal.good else Pal.onAccent)
                            Column(Modifier.padding(start = 10.dp)) {
                                Text(
                                    if (saved) "Enregistré dans Mes morceaux" else "Enregistrer dans Mes morceaux",
                                    color = if (saved) Pal.ink else Pal.onAccent, fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (saved) "Disponible hors ligne. Touche pour le retirer." else "Pour le retrouver sans connexion.",
                                    color = if (saved) Pal.muted else Pal.onAccent, fontSize = 13.sp
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (s.key.isNotEmpty()) Fact("Tonalité", Music.transpose(s.key, semis))
                        Fact("Capo", if (s.capo > 0) "case ${s.capo}" else "sans")
                        Fact("Mesure", s.sig)
                        if (s.bpm > 0) Fact("Tempo", "${s.bpm} BPM")
                        if (s.tuning.isNotEmpty()) Fact("Accordage", s.tuning)
                    }
                    if (s.focus.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Pal.accentSoft).padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.FitnessCenter, null, tint = Pal.accent, modifier = Modifier.size(18.dp))
                            Text("  À travailler : " + s.focus, color = Pal.ink, fontSize = 14.sp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Transposer", color = Pal.muted, fontSize = 14.sp)
                        Spacer(Modifier.width(8.dp))
                        RoundButton("−") { semis = (semis - 1 + 12) % 12 }
                        Text(
                            if (semis == 0) "0" else if (semis <= 6) "+$semis" else "${semis - 12}",
                            Modifier.width(40.dp), color = Pal.ink, fontWeight = FontWeight.Bold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        RoundButton("+") { semis = (semis + 1) % 12 }
                        Spacer(Modifier.weight(1f))
                        if (s.bpm > 0) TextButton({
                            if (metroOn) Metronome.stop() else {
                                Metronome.bpm = s.bpm; Metronome.beatsPerBar = s.sig.substringBefore('/').toIntOrNull() ?: 4
                                Store.putInt("bpm", s.bpm); Metronome.start()
                            }
                        }) {
                            Icon(if (metroOn) Icons.Filled.Stop else Icons.Filled.Timer, null, tint = Pal.accent)
                            Text(if (metroOn) " Stop" else " Métronome", color = Pal.accent)
                        }
                    }
                    if (chords.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(chords) { c -> ChordCard(c, ChordBook.voicings(c).firstOrNull(), width = 78.dp, capo = s.capo) }
                        }
                    }
                    if (s.strums.isNotEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        Text(if (s.strums.size > 1) "Rythmiques" else "Rythmique", color = Pal.accent, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Spacer(Modifier.height(6.dp))
                        val first = chords.firstOrNull()?.let { ChordBook.voicings(it).firstOrNull() }
                        s.strums.forEach { st ->
                            StrumCard(st, s.bpm, first, s.capo)
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    blocks.forEach { b -> RenderBlock(b, fs) { sheet = it } }
                    Spacer(Modifier.height(120.dp))
                }
            // Défilement automatique
            Row(
                Modifier.align(Alignment.BottomEnd).padding(16.dp).clip(RoundedCornerShape(28.dp)).background(Pal.card).padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (auto) {
                    IconButton({ speed = (speed - 0.5f).coerceAtLeast(0.5f) }) { Icon(Icons.Filled.Remove, "Plus lent", tint = Pal.ink) }
                    Text("×${"%.1f".format(speed)}", color = Pal.ink, fontSize = 14.sp)
                    IconButton({ speed = (speed + 0.5f).coerceAtMost(5f) }) { Icon(Icons.Filled.Add, "Plus rapide", tint = Pal.ink) }
                }
                FilledIconButton({ auto = !auto }, colors = IconButtonDefaults.filledIconButtonColors(containerColor = Pal.accent)) {
                    Icon(if (auto) Icons.Filled.Pause else Icons.Filled.KeyboardDoubleArrowDown, "Défilement auto", tint = Pal.onAccent)
                }
            }
            }
            // Clip original, calé en bas pendant qu'on lit la partition
            if (clip && yt != null) YtPlayer(yt) { clip = false }
        }
    }

    sheet?.let { name ->
        ModalBottomSheet(onDismissRequest = { sheet = null }, containerColor = Pal.bg) {
            val vs = ChordBook.voicings(name)
            Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
                Text(name, fontSize = 32.sp, fontWeight = FontWeight.Black, color = Pal.ink)
                Text(ChordBook.notesOf(name).joinToString(" · ") { Music.latin(it) }, color = Pal.muted)
                Spacer(Modifier.height(12.dp))
                if (vs.isEmpty()) Text("Forme inconnue pour cet accord.", color = Pal.muted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(vs) { v -> ChordCard(name, v, "case ${maxOf(v.minFret, 1)}", width = 130.dp, capo = s.capo) }
                }
            }
        }
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Supprimer « ${s.title} » ?") },
        text = { Text("Ce morceau perso sera effacé de ton téléphone.") },
        confirmButton = { TextButton({ confirmDelete = false; onDelete() }) { Text("Supprimer") } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Annuler") } },
    )
}

@Composable
private fun Fact(label: String, value: String) {
    Column(Modifier.clip(RoundedCornerShape(12.dp)).background(Pal.card).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text(label, color = Pal.muted, fontSize = 12.sp)
        Text(value, color = Pal.ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

@Composable
fun RoundButton(label: String, size: Int = 40, onClick: () -> Unit) {
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(Pal.card).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(label, color = Pal.ink, fontSize = (size * 0.5).sp, fontWeight = FontWeight.Bold) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RenderBlock(b: Block, fs: Int, onChord: (String) -> Unit) {
    when (b) {
        is Block.Header -> Text(b.text, color = Pal.accent, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
        is Block.Note -> Text(b.text, color = Pal.muted, fontStyle = FontStyle.Italic, fontSize = 14.sp, modifier = Modifier.padding(vertical = 4.dp))
        Block.Gap -> Spacer(Modifier.height(6.dp))
        is Block.Grid -> {
            FlowRow(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                b.bars.forEach { bar ->
                    if (bar.isEmpty()) {
                        Spacer(Modifier.fillMaxWidth())
                    } else Row(
                        Modifier.padding(end = 6.dp).height(48.dp).border(1.dp, Pal.line, RoundedCornerShape(10.dp)).padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        bar.forEach { c ->
                            if (Music.isChord(c)) Text(
                                c, color = Pal.ink, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onChord(c) }.padding(horizontal = 8.dp, vertical = 6.dp)
                            ) else Text(c, color = Pal.muted, modifier = Modifier.padding(horizontal = 6.dp))
                        }
                    }
                }
            }
        }
        is Block.Mono -> {
            val text = buildAnnotatedString {
                b.lines.forEachIndexed { i, l ->
                    if (i > 0) append('\n')
                    if (!b.tab && isChordLine(l)) {
                        // Chaque accord au-dessus des paroles est cliquable : aperçu du diagramme.
                        Regex("\\S+|\\s+").findAll(l).forEach { m ->
                            val t = m.value
                            if (Music.isChord(t)) withLink(
                                LinkAnnotation.Clickable(
                                    tag = t,
                                    styles = TextLinkStyles(SpanStyle(color = Pal.accent, fontWeight = FontWeight.Bold)),
                                    linkInteractionListener = { onChord(t) }
                                )
                            ) { append(t) }
                            else withStyle(SpanStyle(color = Pal.accent, fontWeight = FontWeight.Bold)) { append(t) }
                        }
                    } else append(l)
                }
            }
            Box(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .then(if (b.tab) Modifier.clip(RoundedCornerShape(12.dp)).background(Pal.card).padding(12.dp) else Modifier)
            ) {
                Text(text, fontFamily = FontFamily.Monospace, fontSize = fs.sp, lineHeight = (fs * 1.36f).sp, color = Pal.ink, softWrap = false)
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

// ----------------------------------------------------------------------
//  Ajout / modification d'un morceau perso
// ----------------------------------------------------------------------
@Composable
private fun SongEditor(initial: Song?, onClose: () -> Unit, onSave: (Song) -> Unit) {
    BackHandler(onBack = onClose)
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var artist by remember { mutableStateOf(initial?.artist ?: "") }
    var key by remember { mutableStateOf(initial?.key ?: "") }
    var capo by remember { mutableStateOf(initial?.capo?.takeIf { it > 0 }?.toString() ?: "") }
    var bpm by remember { mutableStateOf(initial?.bpm?.takeIf { it > 0 }?.toString() ?: "") }
    var body by remember {
        mutableStateOf(initial?.body ?: "# Couplet\n| G | D | Em | C |\n\n# Refrain\n[C]Les accords entre [G]crochets se [D]placent au-dessus des paroles")
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClose) { Icon(Icons.Filled.Close, "Annuler", tint = Pal.ink) }
            Text(if (initial == null) "Nouveau morceau" else "Modifier", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Pal.ink, modifier = Modifier.weight(1f))
            Button(
                {
                    onSave(
                        Song(
                            id = initial?.id ?: "user-${System.currentTimeMillis()}",
                            title = title.trim().ifEmpty { "Sans titre" }, artist = artist.trim().ifEmpty { "Moi" },
                            kind = if (body.lines().any { TAB_LINE.matches(it.trim()) }) Song.Kind.TAB else Song.Kind.GRID,
                            level = 1, key = key.trim(), capo = capo.toIntOrNull() ?: 0, bpm = bpm.toIntOrNull() ?: 0,
                            body = body, user = true,
                        )
                    )
                },
                enabled = title.isNotBlank() || body.isNotBlank(), colors = accentButton()
            ) { Text("Enregistrer") }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Titre") }, singleLine = true, colors = fieldColors())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(artist, { artist = it }, Modifier.fillMaxWidth(), label = { Text("Artiste") }, singleLine = true, colors = fieldColors())
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(key, { key = it }, Modifier.weight(1f), label = { Text("Tonalité") }, singleLine = true, colors = fieldColors())
            OutlinedTextField(capo, { capo = it.filter(Char::isDigit).take(2) }, Modifier.weight(1f), label = { Text("Capo") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = fieldColors())
            OutlinedTextField(bpm, { bpm = it.filter(Char::isDigit).take(3) }, Modifier.weight(1f), label = { Text("BPM") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = fieldColors())
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            body, { body = it }, Modifier.fillMaxWidth().heightIn(min = 260.dp), label = { Text("Accords, paroles ou tablature") },
            textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 14.sp), colors = fieldColors()
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "Tu peux coller une tab copiée d'un site, des accords au-dessus des paroles, ou écrire au format [G]paroles. " +
                "« # » crée une section, « | G | D | » une grille, « > » une remarque. Les accords sont détectés, transposables et cliquables.",
            color = Pal.muted, fontSize = 13.sp
        )
    }
}

// ----------------------------------------------------------------------
//  Morceaux du web
// ----------------------------------------------------------------------
@Composable
private fun OnlineRow(r: Ug.Result, saved: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(Pal.accentSoft), contentAlignment = Alignment.Center) {
            Icon(if (r.type == "CRD") Icons.Filled.QueueMusic else Icons.Filled.Notes, null, tint = Pal.accent)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(r.title, fontWeight = FontWeight.SemiBold, color = Pal.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                r.artist + " · " + r.typeLabel + if (saved) " · enregistré" else "",
                color = Pal.muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        if (r.votes > 0) Column(horizontalAlignment = Alignment.End) {
            Row { repeat(5) { i -> Icon(Icons.Filled.Star, null, tint = if (i < r.stars) Pal.accent else Pal.line, modifier = Modifier.size(12.dp)) } }
            Text("${r.votes} votes", color = Pal.muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun OnlineLoading(r: Ug.Result, error: String?, onRetry: () -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour", tint = Pal.ink) }
        Spacer(Modifier.height(24.dp))
        Text(r.title, fontSize = 30.sp, fontWeight = FontWeight.Black, color = Pal.ink, lineHeight = 32.sp)
        Text(r.artist + " · " + r.typeLabel, color = Pal.muted)
        Spacer(Modifier.height(32.dp))
        if (error == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(24.dp), color = Pal.accent, strokeWidth = 3.dp)
                Text("   Chargement de la partition…", color = Pal.ink)
            }
        } else {
            Text(error, color = Pal.bad, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onRetry, colors = accentButton()) { Text("Réessayer") }
                OutlinedButton({ openUrl(ctx, r.url) }) { Text("Ouvrir sur le site", color = Pal.ink) }
            }
        }
    }
}
