package com.mario.calma.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mario.calma.data.Prefs
import com.mario.calma.data.Store
import java.time.LocalTime

@Composable
fun HomeScreen(prefs: Prefs, open: (Overlay) -> Unit) {
    val ctx = LocalContext.current
    val today = Store.diaryDate()
    val todayStr = today.toString()
    val todayEntry = Store.entryFor(todayStr)
    val safeToday = Store.safeDoneOn(todayStr)
    val name = prefs.name.trim()
    val hour = LocalTime.now().hour
    val greeting = when (hour) {
        in 5..12 -> "Buenos días"
        in 13..20 -> "Buenas tardes"
        else -> "Buenas noches"
    }
    val streak = Store.streak()
    val routineToday = Store.routineFor(today)
    val pendingTasks = Store.tasks.filter { !it.done }
    val doneTasks = Store.tasks.filter { it.done }.take(3)
    val qlToday = Store.quickLogsFor(todayStr)
    var newTask by remember { mutableStateOf("") }

    fun pickOtherDay() {
        val d = android.app.DatePickerDialog(
            ctx,
            { _, y, m, dd -> open(Overlay.CheckIn(java.time.LocalDate.of(y, m + 1, dd).toString())) },
            today.year, today.monthValue - 1, today.dayOfMonth
        )
        d.datePicker.maxDate = System.currentTimeMillis()
        d.show()
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Label(fmtLong(java.time.LocalDate.now()))
            Spacer(Modifier.height(4.dp))
            Title(if (name.isNotEmpty()) "$greeting,\n$name" else greeting, size = 34)
        }

        // Por la mañana: cómo has dormido
        val morningLog = Store.morningFor(todayStr)
        if (morningLog == null && hour in 5..15) {
            GlassCard(tint = C.Gold, onClick = { open(Overlay.Morning) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("☀️", fontSize = 30.sp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("¿Cómo has dormido?", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Label("Apúntalo ahora, 10 segundos")
                    }
                    Text("→", color = C.Gold, fontSize = 20.sp)
                }
            }
        } else if (morningLog != null) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { open(Overlay.Morning) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val h = morningLog.sleep
                Text(
                    "😴 Anoche: " + (if (h % 1f == 0f) "${h.toInt()} h" else "${h.toInt()},5 h") +
                        (if (morningLog.quality > 0) " · " + sleepQualityLabel(morningLog.quality) else ""),
                    color = C.TextDim, fontSize = 14.sp
                )
            }
        }

        // Tarjeta principal: diario de hoy
        GlassCard(tint = C.Lavender, onClick = { open(Overlay.CheckIn(todayStr)) }) {
            if (todayEntry == null) {
                Text("🌙", fontSize = 34.sp)
                Spacer(Modifier.height(8.dp))
                Title("¿Cómo ha ido tu día?", size = 24)
                Spacer(Modifier.height(6.dp))
                Label("Ánimo, ansiedad, lo que ha pasado y lo que has notado. Unos minutos para ti.")
                Spacer(Modifier.height(16.dp))
                GradientButton("Escribir mi diario", Modifier.fillMaxWidth()) { open(Overlay.CheckIn(todayStr)) }
            } else {
                val m = moodOf(todayEntry.mood)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(m.color.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) { Text(m.emoji, fontSize = 30.sp) }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Hoy ya has escrito ✨", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Label("Ánimo: ${m.label} · Ansiedad: ${todayEntry.anxiety}/10")
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GhostButton("Ver", Modifier.weight(1f)) { open(Overlay.Detail(todayStr)) }
                    GhostButton("Editar", Modifier.weight(1f)) { open(Overlay.CheckIn(todayStr)) }
                }
            }
        }

        // Accesos
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            QuickCard("🕊️", "Espacio seguro", if (safeToday) "Hecho hoy 💚" else "${prefs.safeMinutes} min con tu seña", C.Teal, Modifier.weight(1f)) { open(Overlay.Safe()) }
            QuickCard("🌬️", "Ansiedad ahora", "Respira y ancla", C.Rose, Modifier.weight(1f)) { open(Overlay.Sos) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            QuickCard(
                "⚡", "Apuntar ahora",
                if (qlToday.isEmpty()) "Ansiedad en el momento" else "${qlToday.size} hoy · última ${qlToday.last().time}",
                C.Peach, Modifier.weight(1f)
            ) { open(Overlay.Quick) }
            QuickCard("📅", "Otro día", "Escribe o completa un día pasado", C.Sky, Modifier.weight(1f)) { pickOtherDay() }
        }

        // Hoy en tu semana
        GlassCard(onClick = { open(Overlay.Routine) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("Hoy en tu semana")
                Spacer(Modifier.weight(1f))
                Text("Editar", color = C.Lavender, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(10.dp))
            if (Store.routine.isEmpty()) {
                Label("Añade lo que haces cada semana (psicóloga, crossfit, trabajo…) y lo tendré en cuenta en tu diario y en tus patrones.")
            } else if (routineToday.isEmpty()) {
                Label("Hoy no tienes nada en tu horario. Día libre 🌿")
            } else {
                routineToday.forEach { r ->
                    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(r.emoji, fontSize = 18.sp)
                        Spacer(Modifier.width(10.dp))
                        Text(r.name, color = C.Text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        if (r.time.isNotBlank()) Text(r.time, color = C.Teal, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Tareas de terapia
        GlassCard(tint = C.Gold) {
            SectionLabel("Tareas de terapia")
            Spacer(Modifier.height(8.dp))
            if (pendingTasks.isEmpty() && doneTasks.isEmpty()) {
                Label("Lo que te proponga tu psicóloga para la semana. También se añaden al contarlo en el diario.")
            }
            (pendingTasks + doneTasks).forEach { t ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { Store.toggleTask(t.id) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (t.done) C.Gold else Color.White.copy(alpha = 0.08f))
                            .border(1.dp, C.Gold.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) { if (t.done) Text("✓", color = C.Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        t.text, color = if (t.done) C.TextDim.copy(alpha = 0.6f) else C.Text, fontSize = 15.sp,
                        textDecoration = if (t.done) TextDecoration.LineThrough else null,
                        modifier = Modifier.weight(1f)
                    )
                    if (t.done) {
                        Text("✕", color = C.TextDim.copy(alpha = 0.5f), fontSize = 14.sp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { Store.deleteTask(t.id) }
                                .padding(6.dp))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CalmaField(newTask, { newTask = it }, "Nueva tarea…", Modifier.weight(1f), singleLine = true)
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (newTask.isNotBlank()) C.Gold else Color.White.copy(alpha = 0.08f))
                        .clickable(enabled = newTask.isNotBlank()) { Store.addTask(newTask); newTask = "" },
                    contentAlignment = Alignment.Center
                ) { Text("+", color = C.Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
            }
        }

        // Semana
        GlassCard(onClick = { open(Overlay.Weekly) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("Tu semana")
                Spacer(Modifier.weight(1f))
                Text(
                    if (streak > 0) "🔥 $streak ${if (streak == 1) "día" else "días"} seguidos" else "Empieza tu racha",
                    color = C.Peach, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (i in 6 downTo 0) {
                    val d = today.minusDays(i.toLong())
                    val e = Store.entryFor(d.toString())
                    val isToday = i == 0
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            d.dayOfWeek.getDisplayName(java.time.format.TextStyle.NARROW, ES).uppercase(),
                            color = if (isToday) C.Text else C.TextDim, fontSize = 12.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Box(
                            Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (e != null) moodOf(e.mood).color.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.06f))
                                .then(if (isToday) Modifier.border(1.5.dp, C.Lavender, CircleShape) else Modifier),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(e?.let { moodOf(it.mood).emoji } ?: "·", fontSize = if (e != null) 18.sp else 14.sp, color = C.TextDim)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Ver resumen semanal →", color = C.Lavender, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }

        // Frase del día
        GlassCard(tint = C.Gold) {
            SectionLabel("Para hoy")
            Spacer(Modifier.height(10.dp))
            Text(
                "“${affirmationOfDay()}”",
                color = C.Text, fontFamily = Serif, fontStyle = FontStyle.Italic,
                fontSize = 20.sp, lineHeight = 28.sp
            )
        }

        // Recordatorios
        GlassCard {
            SectionLabel("Tus recordatorios")
            Spacer(Modifier.height(10.dp))
            ReminderLine("☀️", "Cómo has dormido", prefs.morningOn, hhmm(prefs.morningHour, prefs.morningMin))
            Spacer(Modifier.height(6.dp))
            ReminderLine("🕊️", "Espacio seguro", prefs.safeOn, hhmm(prefs.safeHour, prefs.safeMin))
            Spacer(Modifier.height(6.dp))
            ReminderLine("📝", "Diario", prefs.diaryOn, hhmm(prefs.diaryHour, prefs.diaryMin))
            Store.customReminders.filter { it.on }.sortedBy { it.hour * 60 + it.min }.forEach { r ->
                Spacer(Modifier.height(6.dp))
                ReminderLine(if (r.kind == "mood") "🌤️" else "🤲", if (r.kind == "mood") "¿Cómo estás ahora?" else "Momento para tu seña", true, hhmm(r.hour, r.min))
            }
            Spacer(Modifier.height(6.dp))
            Label("Puedes cambiarlos en Ajustes.", color = C.TextDim.copy(alpha = 0.7f))
        }
    }
}

@Composable
private fun QuickCard(emoji: String, title: String, sub: String, tint: Color, modifier: Modifier, onClick: () -> Unit) {
    GlassCard(modifier.heightIn(min = 128.dp), tint = tint, onClick = onClick) {
        Text(emoji, fontSize = 28.sp)
        Spacer(Modifier.height(10.dp))
        Text(title, color = C.Text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Spacer(Modifier.height(2.dp))
        Label(sub)
    }
}

@Composable
private fun ReminderLine(emoji: String, label: String, on: Boolean, time: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(emoji, fontSize = 16.sp)
        Spacer(Modifier.width(10.dp))
        Text(label, color = C.Text, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(if (on) time else "Desactivado", color = if (on) C.Teal else C.TextDim, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun OnboardingScreen(prefs: Prefs, onDone: () -> Unit) {
    var name by remember { mutableStateOf(prefs.name) }
    var sign by remember { mutableStateOf(prefs.sign) }
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Spacer(Modifier.height(30.dp))
        Text("🌙", fontSize = 56.sp)
        Title("Bienvenido a Calma", size = 36)
        Label(
            "Tu diario emocional de cada noche. Aquí podrás registrar cómo te sientes, tu ansiedad, " +
                "lo que ha pasado en tu día y volver a tu espacio seguro. Todo se guarda solo en tu móvil."
        )
        GlassCard {
            SectionLabel("¿Cómo te llamas?")
            Spacer(Modifier.height(10.dp))
            CalmaField(name, { name = it }, "Tu nombre", singleLine = true)
        }
        GlassCard(tint = C.Teal) {
            SectionLabel("Tu seña")
            Spacer(Modifier.height(6.dp))
            Label("Describe la seña con las manos que te recomendó tu psicóloga, para recordártela en cada sesión (opcional).")
            Spacer(Modifier.height(10.dp))
            CalmaField(sign, { sign = it }, "Ej.: junto las yemas del pulgar y el índice de cada mano…", minLines = 2)
        }
        Label(
            "Te avisaré a las 22:45 para tu espacio seguro y a las 23:00 para tu diario. Puedes cambiarlo cuando quieras.",
            color = C.TextDim.copy(alpha = 0.8f)
        )
        GradientButton("Empezar", Modifier.fillMaxWidth()) {
            prefs.name = name.trim()
            prefs.sign = sign.trim()
            onDone()
        }
        Text(
            "Esta app acompaña tu terapia, no la sustituye.",
            color = C.TextDim.copy(alpha = 0.6f), fontSize = 12.sp,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
        )
    }
}
