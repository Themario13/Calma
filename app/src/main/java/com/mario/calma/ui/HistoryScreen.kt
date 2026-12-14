package com.mario.calma.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mario.calma.data.Entry
import com.mario.calma.data.Store
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun HistoryScreen(onOpen: (String) -> Unit, onCheckIn: (String) -> Unit) {
    var month by remember { mutableStateOf(YearMonth.from(Store.diaryDate())) }
    val today = Store.diaryDate()
    val monthEntries = Store.entries.filter { YearMonth.from(it.localDate) == month }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Title("Tu diario", size = 34)

        GlassCard(padding = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { month = month.minusMonths(1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Mes anterior", tint = C.Text)
                }
                Text(
                    fmtMonth(month.atDay(1)), color = C.Text, fontSize = 18.sp, fontFamily = Serif,
                    modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                IconButton(onClick = { month = month.plusMonths(1) }, enabled = month < YearMonth.from(today)) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight, "Mes siguiente",
                        tint = if (month < YearMonth.from(today)) C.Text else C.TextDim.copy(alpha = 0.3f)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth()) {
                listOf("L", "M", "X", "J", "V", "S", "D").forEach {
                    Text(
                        it, color = C.TextDim, fontSize = 12.sp, modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            val first = month.atDay(1)
            val offset = first.dayOfWeek.value - 1
            val days = month.lengthOfMonth()
            val cells = offset + days
            val rows = (cells + 6) / 7
            for (r in 0 until rows) {
                Row(Modifier.fillMaxWidth()) {
                    for (c in 0 until 7) {
                        val idx = r * 7 + c
                        val dayNum = idx - offset + 1
                        Box(
                            Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (dayNum in 1..days) {
                                val d = month.atDay(dayNum)
                                val e = Store.entryFor(d.toString())
                                val future = d.isAfter(today)
                                val safe = Store.safeDoneOn(d.toString())
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                e != null -> moodOf(e.mood).color.copy(alpha = 0.85f)
                                                future -> Color.Transparent
                                                else -> Color.White.copy(alpha = 0.05f)
                                            }
                                        )
                                        .then(if (d == today) Modifier.border(1.5.dp, C.Lavender, CircleShape) else Modifier)
                                        .clickable(enabled = !future) {
                                            if (e != null) onOpen(d.toString()) else onCheckIn(d.toString())
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "$dayNum",
                                        color = when {
                                            e != null -> C.Ink
                                            future -> C.TextDim.copy(alpha = 0.3f)
                                            else -> C.TextDim
                                        },
                                        fontSize = 13.sp,
                                        fontWeight = if (e != null) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                    if (safe) {
                                        Box(
                                            Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(bottom = 3.dp)
                                        ) { Dot(if (e != null) C.Ink.copy(alpha = 0.6f) else C.Teal, 4.dp) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Moods.forEach { m -> Dot(m.color, 9.dp) }
                Spacer(Modifier.width(4.dp))
                Label("ánimo  ·  • espacio seguro", color = C.TextDim.copy(alpha = 0.7f))
            }
        }

        if (monthEntries.isEmpty()) {
            GlassCard {
                Text("📖", fontSize = 30.sp)
                Spacer(Modifier.height(8.dp))
                Text("Aún no hay entradas este mes", color = C.Text, fontSize = 16.sp)
                Label("Toca un día pasado del calendario para rellenarlo.")
            }
        } else {
            monthEntries.forEach { e -> EntryCard(e) { onOpen(e.date) } }
        }
    }
}

@Composable
fun EntryCard(e: Entry, onClick: () -> Unit) {
    val m = moodOf(e.mood)
    GlassCard(onClick = onClick, padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(m.color.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) { Text(m.emoji, fontSize = 24.sp) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(fmtShort(e.localDate), color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                val sub = buildString {
                    append(m.label)
                    if (e.emotions.isNotEmpty()) append(" · " + e.emotions.take(3).joinToString(", "))
                }
                Text(sub, color = C.TextDim, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(anxietyColor(e.anxiety).copy(alpha = 0.2f))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("Ansiedad ${e.anxiety}/10", color = anxietyColor(e.anxiety), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        if (e.dayText.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(e.dayText, color = C.TextDim, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 20.sp)
        }
    }
}

@Composable
fun DetailScreen(date: String, onClose: () -> Unit, onEdit: () -> Unit) {
    val e = Store.entryFor(date)
    var confirm by remember { mutableStateOf(false) }
    BackHandler(onBack = onClose)
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        TopBar(fmtShort(LocalDate.parse(date)), onBack = onClose) {
            if (e != null) {
                TextButton(onClick = onEdit) { Text("Editar", color = C.Lavender) }
            }
        }
        if (e == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Label("Entrada no encontrada") }
        } else {
            DetailBody(e) { confirm = true }
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("¿Borrar esta entrada?") },
            text = { Text("No se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    Store.delete(date)
                    onClose()
                }) { Text("Borrar", color = Color(0xFFFF8A8A)) }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancelar") } },
            containerColor = C.Bg2,
        )
    }
}

@Composable
private fun DetailBody(e: Entry, onDelete: () -> Unit) {
        val m = moodOf(e.mood)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(m.emoji, fontSize = 52.sp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Title(m.label, size = 30)
                    Label(fmtLong(e.localDate))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatChip("Ansiedad", "${e.anxiety}/10", anxietyColor(e.anxiety), Modifier.weight(1f))
                StatChip("Sueño", "${e.sleep} h".replace(".0 h", " h").replace(".", ","), C.Sky, Modifier.weight(1f))
                StatChip("Energía", "${e.energy}/5", C.Gold, Modifier.weight(1f))
            }
            if (e.sleepQuality > 0 || e.sleepNotes.isNotEmpty()) {
                DetailBlock(
                    "Descanso",
                    text = listOfNotNull(
                        if (e.sleepQuality > 0) sleepQualityLabel(e.sleepQuality) else null,
                        e.sleepNotes.joinToString(", ").ifBlank { null }
                    ).joinToString(" · ")
                )
            }
            if (e.emotions.isNotEmpty()) DetailBlock("Emociones", chips = e.emotions, accent = C.Rose)
            if (e.anxiety > 0) {
                GlassCard(Modifier.fillMaxWidth(), tint = anxietyColor(e.anxiety)) {
                    SectionLabel("Ansiedad · ${anxietyLabel(e.anxiety)}")
                    if (e.anxietyWhen.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp)); Label("Cuándo: " + e.anxietyWhen.joinToString(", "), color = C.Text)
                    }
                    if (e.anxietyThought.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Label(
                            "💭 Pensamiento: «${e.anxietyThought}»" + (if (e.thoughtBelief >= 0) " (me lo creía ${e.thoughtBelief}/10)" else ""),
                            color = C.Text
                        )
                    }
                    if (e.anxietyDoing.isNotBlank()) {
                        Spacer(Modifier.height(8.dp)); Label("Qué hacía: " + e.anxietyDoing, color = C.Text)
                    }
                    if (e.triggers.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp)); Label("Desencadenantes: " + e.triggers.joinToString(", "), color = C.Text)
                    }
                    if (e.coping.isNotEmpty() || e.copingText.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Label("Lo que hice: " + (e.coping + listOfNotNull(e.copingText.ifBlank { null })).joinToString(" · "), color = C.Text)
                    }
                }
            }
            if (e.body.isNotEmpty()) DetailBlock("En mi cuerpo", chips = e.body, accent = C.Sky)
            if (e.events.isNotEmpty()) DetailBlock("Hoy he tenido", chips = e.events, accent = C.Teal)
            if (e.dayText.isNotBlank()) DetailBlock("Mi día", text = e.dayText)
            if (e.people.isNotEmpty()) DetailBlock("Personas", chips = e.people.map { "👤 $it" }, accent = C.Rose)
            if (e.places.isNotEmpty()) DetailBlock("Lugares", chips = e.places.map { "📍 $it" }, accent = C.Sky)
            if (e.qas.isNotEmpty()) {
                GlassCard(Modifier.fillMaxWidth(), tint = C.Lavender) {
                    SectionLabel("Preguntas")
                    e.qas.forEach { qa ->
                        Spacer(Modifier.height(10.dp))
                        Text(qa.q, color = C.TextDim, fontSize = 14.sp, lineHeight = 19.sp)
                        val r = when (qa.rating) { 1 -> "😣 "; 2 -> "😐 "; 3 -> "😊 "; else -> "" }
                        if (r.isNotEmpty() || qa.a.isNotBlank()) Text(r + qa.a, color = C.Text, fontSize = 15.sp, lineHeight = 21.sp)
                    }
                }
            }
            if (e.therapyWork.isNotBlank()) DetailBlock("🧠 Trabajado en terapia", text = e.therapyWork, tint = C.Gold)
            val logs = Store.quickLogsFor(e.date)
            if (logs.isNotEmpty()) {
                GlassCard(Modifier.fillMaxWidth(), tint = C.Peach) {
                    SectionLabel("Apuntado en el momento")
                    logs.forEach { q ->
                        Spacer(Modifier.height(8.dp))
                        val extra = (q.doing + listOfNotNull(q.place.ifBlank { null }) + q.emotions).joinToString(", ")
                        Text("⚡ ${q.time} · ${q.intensity}/10" + (if (extra.isNotBlank()) " · $extra" else ""), color = C.Text, fontSize = 14.sp)
                        if (q.thought.isNotBlank()) Text(
                            "💭 «${q.thought}»" + (if (q.belief >= 0) " (${q.belief}/10)" else ""),
                            color = C.Lavender, fontSize = 13.sp
                        )
                        if (q.note.isNotBlank()) Text(q.note, color = C.TextDim, fontSize = 13.sp)
                    }
                }
            }
            if (e.activities.isNotEmpty()) DetailBlock("Lo que hice", chips = e.activities, accent = C.Lavender)
            if (e.noticed.isNotBlank()) DetailBlock("Lo que he notado", text = e.noticed)
            if (e.gratitude.isNotEmpty()) DetailBlock("Lo bueno del día", text = e.gratitude.joinToString("\n") { "✨ $it" })
            if (e.selfCare.isNotBlank()) DetailBlock("Algo por mí", text = e.selfCare)
            if (e.therapyNote.isNotBlank()) DetailBlock("📌 Para terapia", text = e.therapyNote, tint = C.Gold)
            if (e.safeSpace || Store.safeDoneOn(e.date)) {
                Label("🕊️ Este día volviste a tu espacio seguro", color = C.Teal)
            }
            Spacer(Modifier.height(6.dp))
            TextButton(onClick = onDelete, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Borrar entrada", color = Color(0xFFFF8A8A))
            }
            Spacer(Modifier.height(20.dp))
        }
}

@Composable
fun StatChip(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    GlassCard(modifier, padding = 14.dp) {
        Label(label)
        Spacer(Modifier.height(4.dp))
        Text(value, color = color, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailBlock(
    title: String,
    text: String? = null,
    chips: List<String>? = null,
    accent: Color = C.Lavender,
    tint: Color = Color.White,
) {
    GlassCard(Modifier.fillMaxWidth(), tint = tint) {
        SectionLabel(title)
        Spacer(Modifier.height(10.dp))
        if (text != null) Text(text, color = C.Text, fontSize = 16.sp, lineHeight = 23.sp)
        if (chips != null) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                chips.forEach { Pill(it, true, accent) {} }
            }
        }
    }
}
