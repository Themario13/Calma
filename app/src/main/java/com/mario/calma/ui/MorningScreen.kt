package com.mario.calma.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mario.calma.data.MorningLog
import com.mario.calma.data.Store
import kotlin.math.roundToInt

val sleepQualities = listOf(
    Triple(1, "😫", "Fatal"),
    Triple(2, "😕", "Mal"),
    Triple(3, "😐", "Regular"),
    Triple(4, "🙂", "Bien"),
    Triple(5, "😌", "Genial"),
)

fun sleepQualityLabel(q: Int): String = sleepQualities.firstOrNull { it.first == q }?.let { "${it.second} ${it.third}" } ?: ""

val sleepNoteOptions = listOf(
    "Me costó dormirme", "Me desperté varias veces", "Pesadillas", "Me desperté muy pronto",
    "Dormí del tirón", "Con ansiedad al acostarme", "Pantallas hasta tarde", "Siesta larga ayer",
)

@Composable
fun SleepQualityRow(selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        sleepQualities.forEach { (v, e, l) ->
            val sel = selected == v
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (sel) C.Sky.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.05f))
                    .border(1.dp, if (sel) C.Sky else Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                    .clickable { onSelect(if (sel) 0 else v) }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(e, fontSize = 24.sp)
                Spacer(Modifier.height(4.dp))
                Text(l, color = if (sel) C.Text else C.TextDim, fontSize = 11.sp, maxLines = 1)
            }
        }
    }
}

@Composable
fun MorningScreen(onClose: () -> Unit) {
    val date = remember { Store.diaryDate().toString() }
    val prev = remember { Store.morningFor(date) }
    var sleep by remember { mutableFloatStateOf(prev?.sleep ?: Store.entryFor(date)?.sleep ?: 7f) }
    var quality by remember { mutableIntStateOf(prev?.quality ?: 0) }
    var notes by remember { mutableStateOf(prev?.notes?.toSet() ?: emptySet()) }
    var text by remember { mutableStateOf(prev?.text ?: "") }
    var saved by remember { mutableStateOf(false) }
    BackHandler(onBack = onClose)

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        TopBar("Buenos días ☀️", onBack = onClose)
        if (saved) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("🌅", fontSize = 64.sp)
                Spacer(Modifier.height(12.dp))
                Title("Apuntado", textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(
                    when {
                        quality in 1..2 || sleep < 6f -> "Hoy puede costar un poco más. Ve con calma y date algún descanso. 💜"
                        quality >= 4 -> "¡Buen descanso! Que tengas un buen día. 💜"
                        else -> "Esta noche lo verás ya puesto en tu diario. Que tengas un buen día. 💜"
                    },
                    color = C.TextDim, fontSize = 16.sp, textAlign = TextAlign.Center, lineHeight = 22.sp
                )
                Spacer(Modifier.height(28.dp))
                GhostButton("Cerrar", Modifier.fillMaxWidth(), onClick = onClose)
            }
        } else {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Title("¿Cómo has dormido?")
                Label("Apúntalo ahora, que por la noche ya no te acuerdas. Pasará solo a tu diario de hoy.")
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("😴", fontSize = 22.sp)
                        Spacer(Modifier.width(10.dp))
                        Text("Horas de sueño", color = C.Text, fontSize = 16.sp, modifier = Modifier.weight(1f))
                        Text(
                            if (sleep % 1f == 0f) "${sleep.toInt()} h" else "${sleep.toInt()},5 h",
                            color = C.Sky, fontSize = 22.sp, fontWeight = FontWeight.SemiBold
                        )
                    }
                    CalmaSlider(sleep, { sleep = (it * 2).roundToInt() / 2f }, 0f..12f, 23, C.Sky)
                }
                SectionLabel("¿Cómo has descansado?")
                SleepQualityRow(quality) { quality = it }
                SectionLabel("¿Algo de la noche?")
                PillGroup(sleepNoteOptions, notes, C.Sky) { notes = if (it in notes) notes - it else notes + it }
                CalmaField(text, { text = it }, "Un sueño, cómo te has levantado… (opcional)", minLines = 2)
                Spacer(Modifier.height(8.dp))
            }
            GradientButton(
                "Guardar",
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 12.dp),
                colors = listOf(C.Gold, C.Sky)
            ) {
                Store.saveMorning(MorningLog(date, sleep, quality, notes.toList(), text.trim()))
                saved = true
            }
        }
    }
}
