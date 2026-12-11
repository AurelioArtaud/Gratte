package com.example.gratte

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private val SIGNATURES = listOf("2/4" to 2, "3/4" to 3, "4/4" to 4, "5/4" to 5, "6/8" to 6, "7/8" to 7, "12/8" to 12)
private val SUBDIVS = listOf("Noires" to 1, "Croches" to 2, "Triolets" to 3, "Doubles" to 4)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MetronomeScreen() {
    var bpm by remember { mutableIntStateOf(Store.getInt("bpm", 100)) }
    var beats by remember { mutableIntStateOf(Store.getInt("beats", 4)) }
    var sub by remember { mutableIntStateOf(Store.getInt("sub", 1)) }
    var accent by remember { mutableStateOf(Store.getInt("accent", 1) == 1) }
    var trainer by remember { mutableStateOf(false) }
    var taps by remember { mutableStateOf(listOf<Long>()) }
    val playing by Metronome.playing.collectAsState()
    val beat by Metronome.beat.collectAsState()
    val bar by Metronome.bar.collectAsState()

    // Le métronome a pu être lancé depuis un morceau : on se resynchronise.
    LaunchedEffect(playing) { if (playing) { bpm = Metronome.bpm; beats = Metronome.beatsPerBar } }
    LaunchedEffect(bpm, beats, sub, accent) {
        Metronome.bpm = bpm; Metronome.beatsPerBar = beats; Metronome.subdiv = sub; Metronome.accent = accent
        Store.putInt("bpm", bpm); Store.putInt("beats", beats); Store.putInt("sub", sub); Store.putInt("accent", if (accent) 1 else 0)
    }
    // Mode entraînement : +2 BPM toutes les 4 mesures, jusqu'à 240.
    LaunchedEffect(bar) { if (trainer && playing && bar > 0 && bar % 4 == 0) bpm = (bpm + 2).coerceAtMost(240) }

    fun setBpm(v: Int) { bpm = v.coerceIn(30, 250) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        ScreenTitle("Métronome", Music.tempoName(bpm) + if (playing) " · mesure ${bar + 1}" else "")

        // ---- Les temps : l'image principale ----
        val pulse by animateFloatAsState(if (beat >= 0) 1f else 0.92f, tween(80), label = "p")
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Pal.card).padding(vertical = 22.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("$bpm", fontSize = 96.sp, fontWeight = FontWeight.Black, color = Pal.ink, lineHeight = 96.sp)
            Text("BPM", color = Pal.muted, fontSize = 15.sp)
            Spacer(Modifier.height(18.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(beats) { i ->
                    val on = i == beat
                    val first = i == 0 && accent
                    val col by animateColorAsState(
                        when { on && first -> Pal.accent; on -> Pal.ink; else -> Pal.line }, tween(60), label = "b$i"
                    )
                    val sz = if (beats > 7) 26.dp else 38.dp
                    Box(
                        Modifier.size(sz).scale(if (on) pulse * 1.15f else 1f).clip(CircleShape).background(col)
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Slider(
            value = bpm.toFloat(), onValueChange = { setBpm(it.roundToInt()) }, valueRange = 30f..250f,
            colors = SliderDefaults.colors(thumbColor = Pal.accent, activeTrackColor = Pal.accent, inactiveTrackColor = Pal.line)
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            RoundButton("−5", 48) { setBpm(bpm - 5) }
            RoundButton("−1", 48) { setBpm(bpm - 1) }
            Box(
                Modifier.size(76.dp).clip(CircleShape).background(Pal.accent).clickable { Metronome.toggle() },
                contentAlignment = Alignment.Center
            ) {
                Icon(if (playing) Icons.Filled.Stop else Icons.Filled.PlayArrow, if (playing) "Arrêter" else "Lancer", tint = Pal.onAccent, modifier = Modifier.size(40.dp))
            }
            RoundButton("+1", 48) { setBpm(bpm + 1) }
            RoundButton("+5", 48) { setBpm(bpm + 5) }
        }

        Spacer(Modifier.height(14.dp))
        // ---- Tap tempo ----
        Box(
            Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(16.dp)).background(Pal.accentSoft).clickable {
                val now = System.currentTimeMillis()
                val recent = (taps + now).filter { now - it < 3000 }.takeLast(6)
                taps = recent
                if (recent.size >= 2) {
                    val avg = (recent.last() - recent.first()).toDouble() / (recent.size - 1)
                    setBpm((60000 / avg).roundToInt())
                }
            },
            contentAlignment = Alignment.Center
        ) {
            Text(if (taps.size >= 2) "Tape en rythme (${taps.size} tapes)" else "Tape ici en rythme pour trouver le tempo", color = Pal.ink, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        }

        Spacer(Modifier.height(18.dp))
        Text("Mesure", color = Pal.muted, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SIGNATURES.forEach { (label, n) -> Pill(label, n == beats) { beats = n; Metronome.restartBar() } }
        }
        Spacer(Modifier.height(14.dp))
        Text("Subdivision", color = Pal.muted, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SUBDIVS.forEach { (label, n) -> Pill(label, n == sub) { sub = n } }
        }
        Spacer(Modifier.height(14.dp))
        SwitchRow("Accent sur le premier temps", "Un clic plus aigu marque le début de chaque mesure.", accent) { accent = it }
        SwitchRow("Entraînement progressif", "+2 BPM toutes les 4 mesures pour gagner en vitesse.", trainer) { trainer = it }

        Spacer(Modifier.height(14.dp))
        Text("Tempos de référence", color = Pal.muted, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(60 to "Ballade", 80 to "Folk", 100 to "Pop", 120 to "Rock", 140 to "Punk", 170 to "Metal").forEach { (v, l) ->
                Pill("$l $v", bpm == v) { setBpm(v) }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun SwitchRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Pal.ink, fontWeight = FontWeight.SemiBold)
            Text(sub, color = Pal.muted, fontSize = 13.sp)
        }
        Switch(checked, onChange, colors = SwitchDefaults.colors(checkedTrackColor = Pal.accent, checkedThumbColor = Pal.onAccent))
    }
}
