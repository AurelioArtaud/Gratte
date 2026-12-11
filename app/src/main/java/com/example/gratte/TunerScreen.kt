package com.example.gratte

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun TunerScreen() {
    val ctx = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    var tuningIdx by remember { mutableIntStateOf(Store.getInt("tuning", 0).coerceIn(0, Music.TUNINGS.lastIndex)) }
    var a4 by remember { mutableIntStateOf(Store.getInt("a4", 440)) }
    var locked by remember { mutableStateOf<Int?>(null) }
    var chromatic by remember { mutableStateOf(false) }
    val tuned = remember(tuningIdx) { mutableStateListOf<Int>() }
    var streak by remember { mutableIntStateOf(0) }
    val tuning = Music.TUNINGS[tuningIdx]

    DisposableEffect(granted) {
        Tuner.wanted = true
        if (granted) Tuner.start()
        onDispose { Tuner.wanted = false; Tuner.stop() }
    }

    val freq by Tuner.freq.collectAsState()
    val f = freq
    val midiExact = f?.let { Music.freqToMidi(it, a4.toDouble()) }
    val nearest = midiExact?.roundToInt()
    val target: Int? = when {
        midiExact == null -> null
        chromatic -> nearest
        locked != null -> tuning.notes[locked!!]
        else -> tuning.notes.minByOrNull { abs(it - midiExact) }
    }
    val stringIdx = if (chromatic || target == null) null else locked ?: tuning.notes.indexOf(target)
    val cents = if (midiExact != null && target != null) ((midiExact - target) * 100).roundToInt() else null
    val inTune = cents != null && abs(cents) <= 5

    // Une corde est marquée « accordée » après quelques lectures justes d'affilée.
    LaunchedEffect(freq) {
        if (inTune && stringIdx != null) {
            streak++
            if (streak >= 8 && stringIdx !in tuned) tuned += stringIdx
        } else streak = 0
    }

    val needle by animateFloatAsState((cents ?: 0).coerceIn(-50, 50).toFloat(), spring(dampingRatio = 0.7f, stiffness = 120f), label = "needle")
    val needleColor by animateColorAsState(
        when { cents == null -> Pal.muted; inTune -> Pal.good; abs(cents) < 20 -> Pal.accent; else -> Pal.bad }, label = "col"
    )

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        ScreenTitle("Accordeur", if (chromatic) "Mode chromatique" else tuning.label())

        // Choix de l'accordage : menu déroulant vertical, classé par familles
        var menu by remember { mutableStateOf(false) }
        var anchorW by remember { mutableIntStateOf(0) }
        val density = androidx.compose.ui.platform.LocalDensity.current
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).onSizeChanged { anchorW = it.width }) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Pal.card)
                        .clickable { menu = true }.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Accordage", color = Pal.muted, fontSize = 12.sp)
                        Text(if (chromatic) "Chromatique (toutes les notes)" else tuning.name, color = Pal.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    Icon(Icons.Filled.ArrowDropDown, "Choisir l'accordage", tint = Pal.ink)
                }
                DropdownMenu(menu, { menu = false }, Modifier.width(with(density) { anchorW.toDp() }).heightIn(max = 460.dp).background(Pal.card)) {
                    DropdownMenuItem(
                        text = { Text("Chromatique (toutes les notes)", color = if (chromatic) Pal.accent else Pal.ink, fontWeight = if (chromatic) FontWeight.Bold else FontWeight.Normal) },
                        onClick = { chromatic = true; locked = null; menu = false }
                    )
                    Music.TUNINGS.withIndex().groupBy { it.value.group }.forEach { (group, items) ->
                        HorizontalDivider(color = Pal.line)
                        Text(group, color = Pal.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 2.dp))
                        items.forEach { (i, t) ->
                            val sel = !chromatic && i == tuningIdx
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(t.name, color = if (sel) Pal.accent else Pal.ink, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f).padding(end = 12.dp))
                                        Text(t.label(), color = Pal.muted, fontSize = 13.sp)
                                    }
                                },
                                onClick = { tuningIdx = i; chromatic = false; locked = null; Store.putInt("tuning", i); menu = false }
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        // ---- Jauge ----
        Box(Modifier.fillMaxWidth().aspectRatio(1.45f), contentAlignment = Alignment.BottomCenter) {
            Canvas(Modifier.fillMaxSize()) {
                val cx = size.width / 2
                val cy = size.height * 0.92f
                val rad = minOf(size.width * 0.46f, size.height * 0.86f)
                val arcTop = Offset(cx - rad, cy - rad)
                drawArc(Pal.line, 200f, 140f, false, arcTop, Size(rad * 2, rad * 2), style = Stroke(rad * 0.05f, cap = StrokeCap.Round))
                // zone juste (±5 cents)
                drawArc(Pal.good, 270f - 7f, 14f, false, arcTop, Size(rad * 2, rad * 2), style = Stroke(rad * 0.05f, cap = StrokeCap.Round))
                for (c in -50..50 step 5) {
                    val a = Math.toRadians((270 + c * 1.4).toDouble())
                    val big = c % 25 == 0
                    val r1 = rad * (if (big) 0.80f else 0.86f)
                    val r2 = rad * 0.92f
                    drawLine(
                        if (c == 0) Pal.ink else Pal.muted,
                        Offset(cx + r1 * cos(a).toFloat(), cy + r1 * sin(a).toFloat()),
                        Offset(cx + r2 * cos(a).toFloat(), cy + r2 * sin(a).toFloat()),
                        if (big) 4f else 2f, cap = StrokeCap.Round
                    )
                }
                // Repère qui glisse sur l'arc : le centre reste libre pour la note.
                val a = Math.toRadians((270 + needle * 1.4).toDouble())
                val ca = cos(a).toFloat(); val sa = sin(a).toFloat()
                drawLine(
                    needleColor, Offset(cx + rad * 0.66f * ca, cy + rad * 0.66f * sa),
                    Offset(cx + rad * 1.04f * ca, cy + rad * 1.04f * sa),
                    rad * 0.035f, cap = StrokeCap.Round
                )
                drawCircle(needleColor, rad * 0.045f, Offset(cx + rad * ca, cy + rad * sa))
            }
            Column(Modifier.padding(bottom = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                val shown = target ?: (locked?.let { tuning.notes[it] })
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(shown?.let { Music.noteName(it) } ?: "–", fontSize = 76.sp, fontWeight = FontWeight.Black, color = if (inTune) Pal.good else Pal.ink, lineHeight = 76.sp)
                    if (shown != null) Text("${Music.octave(shown)}", fontSize = 22.sp, color = Pal.muted, modifier = Modifier.padding(bottom = 12.dp))
                }
                Text(shown?.let { Music.latin(it) } ?: "Joue une corde", color = Pal.muted, fontSize = 16.sp)
            }
        }
        Text(
            when {
                !granted -> "Le micro est nécessaire pour écouter ta guitare."
                cents == null -> "En écoute…"
                inTune -> "Juste !"
                cents < -50 -> "Beaucoup trop bas : serre la corde"
                cents > 50 -> "Beaucoup trop haut : desserre la corde"
                cents < 0 -> "Trop bas de ${-cents} cents : serre un peu"
                else -> "Trop haut de $cents cents : desserre un peu"
            },
            Modifier.fillMaxWidth(), color = needleColor, fontWeight = FontWeight.Bold, fontSize = 18.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Text(
            f?.let { "%.1f Hz".format(it) + (nearest?.let { n -> " · note entendue : ${Music.noteName(n)}${Music.octave(n)}" } ?: "") } ?: " ",
            Modifier.fillMaxWidth(), color = Pal.muted, fontSize = 13.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        if (!granted) {
            Spacer(Modifier.height(12.dp))
            Button({ launcher.launch(Manifest.permission.RECORD_AUDIO) }, Modifier.fillMaxWidth().height(52.dp), colors = accentButton()) {
                Icon(Icons.Filled.Mic, null); Text("  Autoriser le micro")
            }
        }

        // ---- Cordes ----
        if (!chromatic) {
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                tuning.notes.forEachIndexed { i, midi ->
                    val active = stringIdx == i
                    val done = i in tuned
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.size(if (tuning.notes.size > 6) 44.dp else 50.dp).clip(CircleShape)
                                .background(if (active) (if (inTune) Pal.good else Pal.accent) else Pal.card)
                                .border(2.dp, if (locked == i) Pal.ink else if (done) Pal.good else Pal.card, CircleShape)
                                .clickable {
                                    locked = if (locked == i) null else i
                                    Synth.note(midi, a4.toDouble())
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(Music.noteName(midi), fontWeight = FontWeight.Bold, fontSize = 17.sp, color = if (active) Pal.onAccent else Pal.ink)
                        }
                        Text("${tuning.notes.size - i}", color = if (done) Pal.good else Pal.muted, fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                if (locked == null) "Détection automatique de la corde. Touche une corde pour entendre la note et la verrouiller."
                else "Corde ${tuning.notes.size - locked!!} verrouillée. Touche-la à nouveau pour revenir en automatique.",
                color = Pal.muted, fontSize = 13.sp
            )
        }

        // ---- Diapason ----
        Spacer(Modifier.height(18.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Pal.card).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Diapason", color = Pal.ink, fontWeight = FontWeight.SemiBold)
                Text("La de référence", color = Pal.muted, fontSize = 13.sp)
            }
            RoundButton("−") { a4 = (a4 - 1).coerceAtLeast(415); Store.putInt("a4", a4) }
            Text("$a4 Hz", Modifier.width(76.dp), color = Pal.ink, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            RoundButton("+") { a4 = (a4 + 1).coerceAtMost(466); Store.putInt("a4", a4) }
        }
        Spacer(Modifier.height(24.dp))
    }
}
