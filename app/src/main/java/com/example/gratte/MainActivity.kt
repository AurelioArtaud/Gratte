package com.example.gratte

import android.Manifest
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject

/** Palette « palissandre et sunburst ». */
object Pal {
    val bg = Color(0xFF1A1210)
    val card = Color(0xFF2A1E1A)
    val line = Color(0xFF45352E)
    val ink = Color(0xFFF4E9DC)
    val muted = Color(0xFFB9A595)
    val accent = Color(0xFFE8833A)
    val onAccent = Color(0xFF1A1210)
    val accentSoft = Color(0xFF3B2519)
    val good = Color(0xFF6BCB77)
    val bad = Color(0xFFE5654B)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Pal.bg.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Pal.bg.toArgb()),
        )
        super.onCreate(savedInstanceState)
        Store.init(this)
        setContent { GratteTheme { App() } }
    }

    override fun onStop() {
        super.onStop()
        Tuner.stop() // on libère le micro dès que l'appli passe en arrière-plan
    }

    override fun onStart() {
        super.onStart()
        if (Tuner.wanted && ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) Tuner.start()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) Metronome.stop()
    }
}

@Composable
fun GratteTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Pal.accent, onPrimary = Pal.onAccent,
            secondary = Pal.accent, background = Pal.bg, surface = Pal.bg,
            surfaceContainer = Pal.card, surfaceContainerHigh = Pal.card, surfaceContainerLow = Pal.bg,
            onBackground = Pal.ink, onSurface = Pal.ink, onSurfaceVariant = Pal.muted,
            outline = Pal.line, secondaryContainer = Pal.accentSoft, onSecondaryContainer = Pal.ink,
        ),
        content = content
    )
}

private enum class Screen(val label: String, val icon: ImageVector) {
    TUNER("Accordeur", Icons.Filled.GraphicEq),
    METRO("Métronome", Icons.Filled.Timer),
    CHORDS("Accords", Icons.Filled.GridOn),
    SONGS("Morceaux", Icons.Filled.LibraryMusic),
}

@Composable
private fun App() {
    var tab by rememberSaveable { mutableStateOf(Screen.TUNER) }
    Scaffold(
        containerColor = Pal.bg,
        bottomBar = {
            NavigationBar(containerColor = Pal.card) {
                Screen.entries.forEach { t ->
                    NavigationBarItem(
                        selected = t == tab, onClick = { tab = t },
                        icon = { Icon(t.icon, null) }, label = { Text(t.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Pal.onAccent, indicatorColor = Pal.accent,
                            selectedTextColor = Pal.ink, unselectedIconColor = Pal.muted, unselectedTextColor = Pal.muted,
                        )
                    )
                }
            }
        }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize().background(Pal.bg)) {
            when (tab) {
                Screen.TUNER -> TunerScreen()
                Screen.METRO -> MetronomeScreen()
                Screen.CHORDS -> ChordsScreen()
                Screen.SONGS -> SongsScreen()
            }
        }
    }
}

// ----------------------------------------------------------------------
//  Composants partagés
// ----------------------------------------------------------------------
@Composable
fun ScreenTitle(title: String, sub: String) {
    Column(Modifier.padding(top = 18.dp, bottom = 14.dp)) {
        Text(title, fontSize = 34.sp, fontWeight = FontWeight.Black, color = Pal.ink, lineHeight = 36.sp)
        Text(sub, color = Pal.muted, fontSize = 14.sp)
    }
}

@Composable
fun Pill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(if (selected) Pal.accent else Pal.card)
            .clickable(onClick = onClick).heightIn(min = 40.dp).padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(label, color = if (selected) Pal.onAccent else Pal.ink, fontSize = 14.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Pal.accent, unfocusedBorderColor = Pal.line, cursorColor = Pal.accent,
    focusedLabelColor = Pal.accent, unfocusedLabelColor = Pal.muted,
    focusedTextColor = Pal.ink, unfocusedTextColor = Pal.ink,
)

@Composable
fun accentButton() = ButtonDefaults.buttonColors(containerColor = Pal.accent, contentColor = Pal.onAccent)

// ----------------------------------------------------------------------
//  Stockage local (réglages, favoris, morceaux perso)
// ----------------------------------------------------------------------
object Store {
    private lateinit var p: SharedPreferences

    fun init(ctx: Context) {
        p = ctx.getSharedPreferences("gratte", Context.MODE_PRIVATE)
    }

    fun getInt(k: String, def: Int) = p.getInt(k, def)
    fun putInt(k: String, v: Int) = p.edit().putInt(k, v).apply()

    fun favorites(): Set<String> = p.getStringSet("favs", emptySet())!!.toSet()
    fun toggleFavorite(id: String) {
        val f = favorites().toMutableSet()
        if (!f.add(id)) f.remove(id)
        p.edit().putStringSet("favs", f).apply()
    }

    fun userSongs(): List<Song> = try {
        val arr = JSONArray(p.getString("songs", "[]"))
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Song(
                id = o.getString("id"), title = o.getString("title"), artist = o.optString("artist"),
                kind = runCatching { Song.Kind.valueOf(o.optString("kind")) }.getOrDefault(Song.Kind.GRID),
                level = 1, key = o.optString("key"), capo = o.optInt("capo"), bpm = o.optInt("bpm"),
                body = o.optString("body"), user = true,
                tuning = o.optString("tuning"), source = o.optString("source"),
                strums = o.optJSONArray("strums")?.let { a -> (0 until a.length()).mapNotNull { runCatching { Strum.fromJson(a.getJSONObject(it)) }.getOrNull() } }.orEmpty(),
            )
        }
    } catch (_: Exception) { emptyList() }

    private fun writeSongs(list: List<Song>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().put("id", s.id).put("title", s.title).put("artist", s.artist).put("kind", s.kind.name)
                .put("key", s.key).put("capo", s.capo).put("bpm", s.bpm).put("body", s.body)
                .put("tuning", s.tuning).put("source", s.source)
                .put("strums", JSONArray().apply { s.strums.forEach { put(it.toJson()) } }))
        }
        p.edit().putString("songs", arr.toString()).apply()
    }

    fun saveUserSong(s: Song) {
        val list = userSongs().toMutableList()
        val i = list.indexOfFirst { it.id == s.id }
        if (i >= 0) list[i] = s else list.add(0, s)
        writeSongs(list)
    }

    fun deleteUserSong(id: String) {
        writeSongs(userSongs().filter { it.id != id })
        if (id in favorites()) toggleFavorite(id)
    }
}
