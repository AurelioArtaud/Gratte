package com.example.gratte

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class Barre(val fret: Int, val from: Int, val to: Int)

/** frets : de la 6e corde (Mi grave) à la 1re (Mi aigu). null = corde étouffée. */
data class Voicing(val frets: List<Int?>, val barre: Barre? = null) {
    val minFret get() = frets.filterNotNull().filter { it > 0 }.minOrNull() ?: 0
    val maxFret get() = frets.filterNotNull().maxOrNull() ?: 0
}

object ChordBook {
    private const val X = -99

    /** Qualités proposées dans le dictionnaire, avec leur nom en français. */
    val QUALITIES = listOf(
        "" to "Majeur", "m" to "Mineur", "7" to "7", "maj7" to "maj7", "m7" to "m7",
        "sus2" to "sus2", "sus4" to "sus4", "7sus4" to "7sus4", "add9" to "add9",
        "6" to "6", "m6" to "m6", "9" to "9", "5" to "5 (power)",
        "dim" to "dim", "dim7" to "dim7", "aug" to "aug", "m7b5" to "m7♭5",
    )

    val INTERVALS = mapOf(
        "" to listOf(0, 4, 7), "m" to listOf(0, 3, 7), "7" to listOf(0, 4, 7, 10),
        "maj7" to listOf(0, 4, 7, 11), "m7" to listOf(0, 3, 7, 10), "sus2" to listOf(0, 2, 7),
        "sus4" to listOf(0, 5, 7), "7sus4" to listOf(0, 5, 7, 10), "add9" to listOf(0, 4, 7, 2),
        "6" to listOf(0, 4, 7, 9), "m6" to listOf(0, 3, 7, 9), "9" to listOf(0, 4, 7, 10, 2),
        "5" to listOf(0, 7), "dim" to listOf(0, 3, 6), "dim7" to listOf(0, 3, 6, 9),
        "aug" to listOf(0, 4, 8), "m7b5" to listOf(0, 3, 6, 10),
    )

    /** Forme « Mi » : fondamentale sur la 6e corde, décalages depuis la case de la fondamentale. */
    private val E_FORM = mapOf(
        "" to listOf(0, 2, 2, 1, 0, 0), "m" to listOf(0, 2, 2, 0, 0, 0),
        "7" to listOf(0, 2, 0, 1, 0, 0), "maj7" to listOf(0, X, 1, 1, 0, X),
        "m7" to listOf(0, 2, 0, 0, 0, 0), "sus4" to listOf(0, 2, 2, 2, 0, 0),
        "7sus4" to listOf(0, 2, 0, 2, 0, 0), "add9" to listOf(0, 2, 2, 1, 0, 2),
        "6" to listOf(0, X, 2, 1, 2, 0), "m6" to listOf(0, X, 2, 0, 2, 0),
        "9" to listOf(0, X, 0, 1, 0, 2), "5" to listOf(0, 2, 2, X, X, X),
        "dim7" to listOf(0, X, -1, 0, -1, X), "m7b5" to listOf(0, X, 0, 0, -1, X),
    )

    /** Forme « La » : fondamentale sur la 5e corde. */
    private val A_FORM = mapOf(
        "" to listOf(X, 0, 2, 2, 2, 0), "m" to listOf(X, 0, 2, 2, 1, 0),
        "7" to listOf(X, 0, 2, 0, 2, 0), "maj7" to listOf(X, 0, 2, 1, 2, 0),
        "m7" to listOf(X, 0, 2, 0, 1, 0), "sus2" to listOf(X, 0, 2, 2, 0, 0),
        "sus4" to listOf(X, 0, 2, 2, 3, 0), "7sus4" to listOf(X, 0, 2, 0, 3, 0),
        "add9" to listOf(X, 0, 2, 4, 2, 0), "6" to listOf(X, 0, 2, 2, 2, 2),
        "m6" to listOf(X, 0, 2, 2, 1, 2), "9" to listOf(X, 0, -1, 0, 0, 0),
        "5" to listOf(X, 0, 2, 2, X, X), "dim" to listOf(X, 0, 1, 2, 1, X),
        "dim7" to listOf(X, 0, 1, 2, 1, 2), "aug" to listOf(X, 0, 3, 2, 2, 1),
        "m7b5" to listOf(X, 0, 1, 0, 1, X),
    )

    /** Forme « Ré » : fondamentale sur la 4e corde (positions aiguës). */
    private val D_FORM = mapOf(
        "" to listOf(X, X, 0, 2, 3, 2), "m" to listOf(X, X, 0, 2, 3, 1),
        "7" to listOf(X, X, 0, 2, 1, 2), "maj7" to listOf(X, X, 0, 2, 2, 2),
        "m7" to listOf(X, X, 0, 2, 1, 1), "sus2" to listOf(X, X, 0, 2, 3, 0),
        "sus4" to listOf(X, X, 0, 2, 3, 3), "dim" to listOf(X, X, 0, 1, 3, 1),
        "aug" to listOf(X, X, 0, 3, 3, 2), "6" to listOf(X, X, 0, 2, 0, 2),
        "m6" to listOf(X, X, 0, 2, 0, 1), "7sus4" to listOf(X, X, 0, 2, 1, 3),
    )

    /** Accords ouverts « classiques » qui ne découlent pas des formes mobiles. */
    private val OPEN = mapOf(
        "C" to listOf(listOf(X, 3, 2, 0, 1, 0)),
        "C7" to listOf(listOf(X, 3, 2, 3, 1, 0)),
        "Cmaj7" to listOf(listOf(X, 3, 2, 0, 0, 0)),
        "Cadd9" to listOf(listOf(X, 3, 2, 0, 3, 0), listOf(X, 3, 2, 0, 3, 3)),
        "Csus4" to listOf(listOf(X, 3, 3, 0, 1, 1)),
        "C6" to listOf(listOf(X, 3, 2, 2, 1, 0)),
        "G" to listOf(listOf(3, 2, 0, 0, 0, 3), listOf(3, 2, 0, 0, 3, 3)),
        "G7" to listOf(listOf(3, 2, 0, 0, 0, 1)),
        "Gmaj7" to listOf(listOf(3, X, 0, 0, 0, 2)),
        "G6" to listOf(listOf(3, 2, 0, 0, 0, 0)),
        "Gsus4" to listOf(listOf(3, X, 0, 0, 1, 3)),
        "Em7" to listOf(listOf(0, 2, 2, 0, 3, 3), listOf(0, 2, 2, 0, 3, 0)),
        "E7" to listOf(listOf(0, 2, 2, 1, 3, 0)),
        "A7sus4" to listOf(listOf(X, 0, 2, 0, 3, 3)),
        "Fmaj7" to listOf(listOf(X, X, 3, 2, 1, 0)),
        "F" to listOf(listOf(X, X, 3, 2, 1, 1)),
        "B7" to listOf(listOf(X, 2, 1, 2, 0, 2)),
        "Bm" to listOf(listOf(X, X, 4, 4, 3, 2)),
        "D/F#" to listOf(listOf(2, X, 0, 2, 3, 2)),
        "G/B" to listOf(listOf(X, 2, 0, 0, 3, 3)),
        "C/G" to listOf(listOf(3, 3, 2, 0, 1, 0)),
        "C/B" to listOf(listOf(X, 2, 2, 0, 1, 0)),
        "Am/G" to listOf(listOf(3, 0, 2, 2, 1, 0)),
        "Am/E" to listOf(listOf(0, 0, 2, 2, 1, 0)),
        "D6add9/F#" to listOf(listOf(2, 0, 0, 2, 0, 0)),
    )

    private fun movable(form: Map<String, List<Int>>, q: String, rootFret: Int): Voicing? {
        val shape = form[q] ?: return null
        val frets = shape.map { if (it == X) null else it + rootFret }
        if (frets.any { it != null && it < 0 }) return null
        var barre: Barre? = null
        if (rootFret > 0) {
            val zeros = shape.indices.filter { shape[it] == 0 }
            val from = zeros.firstOrNull() ?: 0; val to = zeros.lastOrNull() ?: 0
            if (zeros.size >= 2 && to - from >= 2) {
                if ((from..to).none { shape[it] == X }) barre = Barre(rootFret, from, to)
            }
        }
        return Voicing(frets, barre)
    }

    /** Toutes les positions connues pour un nom d'accord (« F#m7 », « D/F# »…). */
    fun voicings(name: String): List<Voicing> {
        val chord = Music.parseChord(name) ?: return emptyList()
        val q = Music.normalizeQuality(chord.quality)
        val out = mutableListOf<Voicing>()
        // Forme spécifique pour l'accord avec basse, si on la connaît.
        if (chord.bass != null) OPEN[Music.Chord(chord.root, chord.quality, chord.bass).name()]?.forEach { out += Voicing(it.map { f -> f.takeIf { v -> v != X } }) }
        val key = Music.Chord(chord.root, q, null).name()
        OPEN[key]?.forEach { out += Voicing(it.map { f -> f.takeIf { v -> v != X } }) }
        val eFret = (chord.root - 4 + 12) % 12
        val aFret = (chord.root - 9 + 12) % 12
        val dFret = (chord.root - 2 + 12) % 12
        listOfNotNull(
            movable(E_FORM, q, eFret), movable(A_FORM, q, aFret),
            movable(E_FORM, q, eFret + 12).takeIf { eFret < 3 },
            movable(A_FORM, q, aFret + 12).takeIf { aFret < 3 },
            movable(D_FORM, q, dFret),
        ).sortedBy { it.minFret }.forEach { out += it }
        return out.distinctBy { it.frets }.filter { it.maxFret <= 17 }
    }

    fun notesOf(name: String): List<Int> {
        val c = Music.parseChord(name) ?: return emptyList()
        val iv = INTERVALS[Music.normalizeQuality(c.quality)] ?: INTERVALS[""]!!
        return iv.map { (c.root + it) % 12 }
    }
}

// ----------------------------------------------------------------------
//  Diagramme d'accord dessiné à la main
// ----------------------------------------------------------------------
@Composable
fun ChordDiagram(v: Voicing, modifier: Modifier = Modifier, width: Dp = 140.dp, compact: Boolean = false) {
    val ink = Pal.ink
    val dot = Pal.accent
    val muted = Pal.muted
    val frets = 5
    val base = if (v.maxFret <= 4) 1 else v.minFret
    Canvas(modifier.size(width, width * 1.18f)) {
        val padL = size.width * 0.18f
        val padR = size.width * 0.08f
        val top = size.height * 0.16f
        val bottom = size.height * 0.04f
        val gw = size.width - padL - padR
        val gh = size.height - top - bottom
        val sx = gw / 5f
        val fy = gh / frets
        val line = if (compact) 1.4f else 2f
        for (s in 0..5) drawLine(muted, Offset(padL + s * sx, top), Offset(padL + s * sx, top + gh), line)
        for (f in 0..frets) drawLine(muted, Offset(padL, top + f * fy), Offset(padL + gw, top + f * fy), line)
        if (base == 1) drawRect(ink, Offset(padL - line, top - fy * 0.16f), Size(gw + line * 2, fy * 0.16f))
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = sx * 0.62f
            color = ink.toArgb()
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        if (base > 1) {
            paint.textAlign = android.graphics.Paint.Align.RIGHT
            paint.textSize = sx * 0.55f
            drawContext.canvas.nativeCanvas.drawText("${base}fr", padL - sx * 0.25f, top + fy * 0.68f, paint)
            paint.textAlign = android.graphics.Paint.Align.CENTER
            paint.textSize = sx * 0.62f
        }
        val r = minOf(sx, fy) * 0.36f
        v.barre?.let { b ->
            val y = top + (b.fret - base + 0.5f) * fy
            drawRoundRect(dot, Offset(padL + b.from * sx - r, y - r), Size((b.to - b.from) * sx + 2 * r, 2 * r), CornerRadius(r, r))
        }
        v.frets.forEachIndexed { s, f ->
            val x = padL + s * sx
            when {
                f == null -> {
                    val c = top - fy * 0.55f; val k = r * 0.7f
                    drawLine(ink, Offset(x - k, c - k), Offset(x + k, c + k), line * 1.2f)
                    drawLine(ink, Offset(x - k, c + k), Offset(x + k, c - k), line * 1.2f)
                }
                f == 0 -> drawCircle(ink, r * 0.75f, Offset(x, top - fy * 0.55f), style = Stroke(line * 1.2f))
                else -> {
                    val y = top + (f - base + 0.5f) * fy
                    if (y < top + gh) drawCircle(dot, r, Offset(x, y))
                }
            }
        }
    }
}

/** Carte « diagramme + nom », jouée au toucher. */
@Composable
fun ChordCard(name: String, v: Voicing?, label: String? = null, width: Dp = 120.dp, capo: Int = 0) {
    Column(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Pal.card)
            .clickable(enabled = v != null) { v?.let { Synth.strum(it.frets, capo) } }
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(name, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Pal.ink)
        if (label != null) Text(label, fontSize = 12.sp, color = Pal.muted)
        Spacer(Modifier.height(4.dp))
        if (v != null) ChordDiagram(v, width = width, compact = width < 100.dp)
        else Box(Modifier.size(width, width * 1.18f), contentAlignment = Alignment.Center) {
            Text("Forme\ninconnue", color = Pal.muted, fontSize = 13.sp)
        }
    }
}

// ----------------------------------------------------------------------
//  Écran « Accords »
// ----------------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChordsScreen() {
    var root by remember { mutableIntStateOf(0) }
    var quality by remember { mutableStateOf("") }
    val name = Music.Chord(root, quality, null).name()
    val voicings = remember(name) { ChordBook.voicings(name) }
    val notes = ChordBook.notesOf(name)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        ScreenTitle("Accords", "${ChordBook.QUALITIES.size * 12} accords, plusieurs positions chacun")

        Text("Fondamentale", color = Pal.muted, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Music.DISPLAY.forEachIndexed { i, n ->
                val sel = i == root
                Column(
                    Modifier
                        .size(width = 50.dp, height = 50.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (sel) Pal.accent else Pal.card)
                        .clickable { root = i },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(n, fontWeight = FontWeight.Bold, color = if (sel) Pal.onAccent else Pal.ink, fontSize = 16.sp)
                    Text(Music.latin(i), fontSize = 11.sp, color = if (sel) Pal.onAccent else Pal.muted)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("Type", color = Pal.muted, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ChordBook.QUALITIES.forEach { (q, label) ->
                Pill(label, q == quality) { quality = q }
            }
        }

        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(name, fontSize = 44.sp, fontWeight = FontWeight.Black, color = Pal.ink)
            Spacer(Modifier.width(12.dp))
            Text(
                Music.latin(root) + " " + (ChordBook.QUALITIES.first { it.first == quality }.second.lowercase()),
                color = Pal.muted, fontSize = 16.sp, modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        Text("Notes : " + notes.joinToString(" · ") { Music.latin(it) }, color = Pal.ink, fontSize = 15.sp)
        Spacer(Modifier.height(12.dp))
        if (voicings.isEmpty()) {
            Text("Pas de position enregistrée pour cet accord.", color = Pal.muted)
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(end = 16.dp)) {
                itemsIndexed(voicings) { i, v ->
                    ChordCard(name, v, if (v.minFret <= 1 && v.maxFret <= 4) "Position ${i + 1} · ouvert" else "Position ${i + 1} · case ${v.minFret}", width = 150.dp)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.PlayArrow, null, tint = Pal.muted, modifier = Modifier.size(16.dp))
                Text(" Touche un diagramme pour l'entendre. Fais défiler pour les autres positions.", color = Pal.muted, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        Legend()
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Legend() {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).border(1.dp, Pal.line, RoundedCornerShape(14.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("Lire un diagramme", fontWeight = FontWeight.Bold, color = Pal.ink)
        Text("Les lignes verticales sont les cordes, du Mi grave (à gauche) au Mi aigu (à droite).", color = Pal.muted, fontSize = 14.sp)
        Text("○ corde jouée à vide   ✕ corde à ne pas jouer   barre = un doigt couche toutes les cordes.", color = Pal.muted, fontSize = 14.sp)
        Text("« 5fr » indique la case de départ quand l'accord est plus haut sur le manche.", color = Pal.muted, fontSize = 14.sp)
    }
}
