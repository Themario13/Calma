package com.mario.calma.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
fun HomeScreen(
    prefs: Prefs,
    onCheckIn: (String) -> Unit,
    onSafe: () -> Unit,
    onSos: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val today = Store.diaryDate()
    val todayEntry = Store.entryFor(today.toString())
    val safeToday = Store.safeDoneOn(today.toString())
    val name = prefs.name.trim()
    val hour = LocalTime.now().hour
    val greeting = when (hour) {
        in 5..12 -> "Buenos días"
        in 13..20 -> "Buenas tardes"
        else -> "Buenas noches"
    }
    val streak = Store.streak()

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

        // Tarjeta principal: diario de hoy
        GlassCard(tint = C.Lavender, onClick = { onCheckIn(today.toString()) }) {
            if (todayEntry == null) {
                Text("🌙", fontSize = 34.sp)
                Spacer(Modifier.height(8.dp))
                Title("¿Cómo ha ido tu día?", size = 24)
                Spacer(Modifier.height(6.dp))
                Label("Ánimo, ansiedad, lo que ha pasado y lo que has notado. Unos minutos para ti.")
                Spacer(Modifier.height(16.dp))
                GradientButton("Escribir mi diario", Modifier.fillMaxWidth()) { onCheckIn(today.toString()) }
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
                    GhostButton("Ver", Modifier.weight(1f)) { onOpen(today.toString()) }
                    GhostButton("Editar", Modifier.weight(1f)) { onCheckIn(today.toString()) }
                }
            }
        }

        // Espacio seguro + SOS
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            GlassCard(Modifier.weight(1f), tint = C.Teal, onClick = onSafe) {
                Text("🕊️", fontSize = 28.sp)
                Spacer(Modifier.height(10.dp))
                Text("Espacio seguro", color = C.Text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Spacer(Modifier.height(2.dp))
                Label(if (safeToday) "Hecho hoy 💚" else "${prefs.safeMinutes} min con tu seña")
            }
            GlassCard(Modifier.weight(1f), tint = C.Rose, onClick = onSos) {
                Text("🌬️", fontSize = 28.sp)
                Spacer(Modifier.height(10.dp))
                Text("Ansiedad ahora", color = C.Text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Spacer(Modifier.height(2.dp))
                Label("Respira y ancla")
            }
        }

        // Semana
        GlassCard {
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
            ReminderLine("🕊️", "Espacio seguro", prefs.safeOn, hhmm(prefs.safeHour, prefs.safeMin))
            Spacer(Modifier.height(6.dp))
            ReminderLine("📝", "Diario", prefs.diaryOn, hhmm(prefs.diaryHour, prefs.diaryMin))
            Spacer(Modifier.height(6.dp))
            Label("Puedes cambiar las horas en Ajustes.", color = C.TextDim.copy(alpha = 0.7f))
        }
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
