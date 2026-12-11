package com.example.gratte

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

/**
 * Une rythmique de grattage. Codes (ceux d'Ultimate Guitar) :
 * 1 bas, 2 bas étouffé, 3 bas accentué, 101 haut, 102 haut étouffé, 103 haut accentué,
 * 201 palm mute, 202 pause (la main bouge sans toucher), 203 silence (on coupe le son).
 */
data class Strum(
    val part: String, val denominator: Int, val bpm: Int, val triplet: Boolean, val codes: List<Int>,
    /** Cases par groupe affiché (0 = automatique ; 3 pour une mesure en 6/8). */
    val groupSize: Int = 0,
) {
    /** Cases par noire : croches = 2, doubles croches = 4, triolets = 3. */
    val perQuarter: Int get() = when {
        triplet -> if (denominator >= 16) 6 else 3
        denominator >= 16 -> 4
        denominator >= 8 -> 2
        else -> 1
    }

    /** Taille des groupes à l'écran : un groupe = un temps. */
    val perBeat: Int get() = when {
        groupSize > 0 -> groupSize
        codes.size % perQuarter != 0 && codes.size % 3 == 0 -> 3
        else -> perQuarter
    }

    val subdivision: String get() = when {
        triplet -> "triolets"
        denominator >= 16 -> "doubles croches"
        denominator >= 8 -> "croches"
        else -> "noires"
    }

    fun toJson(): JSONObject = JSONObject().put("part", part).put("den", denominator).put("bpm", bpm)
        .put("tri", triplet).put("codes", JSONArray(codes)).put("group", groupSize)

    companion object {
        fun fromJson(o: JSONObject): Strum {
            val c = o.optJSONArray("codes") ?: JSONArray()
            return Strum(o.optString("part"), o.optInt("den", 8), o.optInt("bpm"), o.optBoolean("tri"), (0 until c.length()).map { c.getInt(it) }, o.optInt("group"))
        }

        /**
         * Écriture rapide pour la bibliothèque intégrée :
         * D bas, U haut, d bas accentué, u haut accentué, x bas étouffé, X haut étouffé,
         * p palm mute, - pause (main qui continue), . silence.
         */
        fun of(part: String, pattern: String, denominator: Int = 8, bpm: Int = 0, triplet: Boolean = false, group: Int = 0) =
            Strum(part, denominator, bpm, triplet, pattern.filter { !it.isWhitespace() }.map {
                when (it) {
                    'D' -> 1; 'd' -> 3; 'x' -> 2; 'U' -> 101; 'u' -> 103; 'X' -> 102; 'p' -> 201; '.' -> 203; else -> 202
                }
            }, group)

        /** Lit les rythmiques d'une page Ultimate Guitar (tab_view.strummings). */
        fun fromUg(arr: JSONArray?): List<Strum> {
            if (arr == null) return emptyList()
            val known = setOf(1, 2, 3, 101, 102, 103, 201, 202, 203)
            return (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val m = o.optJSONArray("measures") ?: return@mapNotNull null
                val codes = (0 until m.length()).map { m.optJSONObject(it)?.optInt("measure") ?: 202 }.map { if (it in known) it else 202 }
                if (codes.isEmpty() || codes.all { it == 202 || it == 203 } || codes.size > 64) return@mapNotNull null
                Strum(translatePart(o.optString("part")), o.optInt("denuminator", o.optInt("denominator", 8)),
                    o.optInt("bpm"), o.optInt("is_triplet") == 1, codes)
            }
        }

        private val PARTS = listOf(
            "pre-chorus" to "Pré-refrain", "chorus" to "Refrain", "verse" to "Couplet", "bridge" to "Pont",
            "outro" to "Final", "intro" to "Intro", "main pattern" to "Rythmique principale", "main" to "Rythmique principale",
            "alternative pattern" to "Variante", "variation" to "variante", "whole song" to "Tout le morceau",
            "pattern" to "Rythmique", "interlude" to "Interlude", "solo" to "Solo",
        )

        fun translatePart(p: String): String {
            var out = p.trim()
            for ((en, fr) in PARTS) out = out.replace(Regex("(?i)\\b" + Regex.escape(en) + "\\b"), fr)
            return out
        }
    }
}

/** Rythmiques conseillées pour les morceaux intégrés (approximations pédagogiques). */
object Strums {
    val BUILTIN: Map<String, List<Strum>> = mapOf(
        "knockin" to listOf(Strum.of("Rythmique conseillée", "D-DU-UDU")),
        "zombie" to listOf(Strum.of("Rythmique conseillée", "d-D-DUDU")),
        "horse" to listOf(Strum.of("Rythmique conseillée", "D-DU-UDU")),
        "standbyme" to listOf(Strum.of("Rythmique conseillée", "D-DU-UDU")),
        "letitbe" to listOf(Strum.of("Rythmique conseillée (ballade)", "D-DU-UD-")),
        "hallelujah" to listOf(Strum.of("Rythmique conseillée en 6/8", "d-DUDU", group = 3)),
        "perfect" to listOf(Strum.of("Rythmique conseillée en 6/8", "dDDdDD", group = 3)),
        "nowoman" to listOf(Strum.of("Reggae : coups secs sur les contretemps", "-x-x-x-x")),
        "ex-rythmes" to listOf(
            Strum.of("1. Quatre noires", "D-D-D-D-"),
            Strum.of("2. Croches", "DUDUDUDU"),
            Strum.of("3. La passe-partout pop et folk", "D-DU-UDU"),
            Strum.of("4. Variante ballade", "D-DU-UD-"),
            Strum.of("5. Avec coups étouffés", "DxDU-xDU"),
        ),
        "ex-gallop" to listOf(Strum.of("Galop (doubles croches)", "D-DUD-DUD-DUD-DU", 16)),
        "ex-downpick" to listOf(Strum.of("Downpicking en palm mute", "pppppppp")),
    )
}


private fun isDown(c: Int) = c in 1..3 || c == 201
private fun isUp(c: Int) = c in 101..103
private fun isAccent(c: Int) = c == 3 || c == 103
private fun isMuted(c: Int) = c == 2 || c == 102

private fun countLabel(i: Int, perBeat: Int): String {
    val pos = i % perBeat
    val beat = i / perBeat + 1
    return when {
        pos == 0 -> "$beat"
        perBeat == 4 && pos == 2 -> "et"
        perBeat == 2 && pos == 1 -> "et"
        else -> "·"
    }
}

/** Carte d'une rythmique : flèches, comptage, légende des symboles présents, écoute. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StrumCard(s: Strum, songBpm: Int, chord: Voicing?, capo: Int) {
    val bpm = (if (s.bpm > 0) s.bpm else songBpm).takeIf { it in 30..300 } ?: 80
    var playing by remember { mutableStateOf(false) }
    var current by remember { mutableIntStateOf(-1) }
    val frets = chord?.frets ?: listOf(0, 2, 2, 0, 0, 0)

    LaunchedEffect(playing) {
        if (!playing) { current = -1; return@LaunchedEffect }
        val slot = 60.0 / bpm / s.perQuarter
        val loops = maxOf(2, (8.0 / (slot * s.codes.size)).toInt().coerceAtMost(8))
        val length = Synth.pattern(frets, capo, s.codes, slot, loops)
        val t0 = System.nanoTime() + 40_000_000L // latence de démarrage du son
        try {
            while (true) {
                val el = (System.nanoTime() - t0) / 1e9
                if (el >= length) break
                current = if (el < 0) -1 else (el / slot).toInt() % s.codes.size
                withFrameNanos { }
            }
        } finally {
            if (playing) Synth.stop()
        }
        playing = false
    }
    DisposableEffect(Unit) { onDispose { if (playing) Synth.stop() } }

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Pal.card).padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(s.part.ifEmpty { "Rythmique" }, color = Pal.ink, fontWeight = FontWeight.Bold)
                Text("En ${s.subdivision} · $bpm BPM", color = Pal.muted, fontSize = 13.sp)
            }
            FilledIconButton({ if (playing) { Synth.stop(); playing = false } else playing = true }, colors = IconButtonDefaults.filledIconButtonColors(containerColor = Pal.accent)) {
                Icon(if (playing) Icons.Filled.Stop else Icons.Filled.PlayArrow, if (playing) "Arrêter" else "Écouter", tint = Pal.onAccent)
            }
        }
        Spacer(Modifier.height(10.dp))
        // Un groupe par temps : la ligne ne se coupe jamais au milieu d'un temps.
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            s.codes.chunked(s.perBeat).forEachIndexed { b, group ->
                Row(
                    Modifier.clip(RoundedCornerShape(10.dp)).border(1.dp, Pal.line, RoundedCornerShape(10.dp)).padding(horizontal = 2.dp, vertical = 4.dp)
                ) {
                    group.forEachIndexed { k, c ->
                        val i = b * s.perBeat + k
                        StrokeCell(c, countLabel(i, s.perBeat), i == current)
                    }
                }
            }
        }
        val present = s.codes.toSet()
        val notes = buildList {
            add("Flèche vers le bas = gratter du grave vers l'aigu, vers le haut = de l'aigu vers le grave.")
            if (present.any(::isAccent)) add("Flèche en gras orange = coup accentué, plus fort.")
            if (present.any(::isMuted)) add("× = coup étouffé : relâche la main gauche ou pose la paume pour un son percussif « tchak ».")
            if (201 in present) add("P.M. = palm mute : tranche de la main posée sur les cordes près du chevalet.")
            if (202 in present) add("· = la main continue son va-et-vient sans toucher les cordes.")
            if (203 in present) add("— = silence : coupe le son avec la main.")
        }
        Spacer(Modifier.height(8.dp))
        notes.forEach { Text(it, color = Pal.muted, fontSize = 12.sp, lineHeight = 16.sp) }
    }
}

@Composable
private fun StrokeCell(c: Int, count: String, active: Boolean) {
    val accent = isAccent(c)
    val tint: Color = when {
        active -> Pal.good
        accent -> Pal.accent
        isMuted(c) -> Pal.muted
        else -> Pal.ink
    }
    Column(
        Modifier.width(30.dp).clip(RoundedCornerShape(6.dp)).background(if (active) Pal.accentSoft else Color.Transparent),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.height(14.dp), contentAlignment = Alignment.Center) {
            when {
                isMuted(c) -> Text("×", color = tint, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                c == 201 -> Text("P.M.", color = tint, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                accent -> Text(">", color = tint, fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
        }
        Box(Modifier.height(30.dp), contentAlignment = Alignment.Center) {
            when {
                isDown(c) -> Icon(Icons.Filled.ArrowDownward, "bas", tint = tint, modifier = Modifier.size(if (accent) 30.dp else 22.dp))
                isUp(c) -> Icon(Icons.Filled.ArrowUpward, "haut", tint = tint, modifier = Modifier.size(if (accent) 30.dp else 22.dp))
                c == 203 -> Text("—", color = Pal.muted, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                else -> Text("·", color = Pal.muted, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
        Text(count, color = if (count.first().isDigit()) Pal.ink else Pal.muted, fontSize = 11.sp, fontWeight = if (count.first().isDigit()) FontWeight.Bold else FontWeight.Normal)
    }
}
