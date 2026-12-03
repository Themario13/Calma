package com.mario.calma.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mario.calma.data.Entry
import com.mario.calma.data.Prefs
import com.mario.calma.data.Store
import java.time.LocalDate
import kotlin.math.roundToInt

private const val STEPS = 6

@Composable
fun CheckInScreen(date: String, prefs: Prefs, onClose: () -> Unit, onSafe: () -> Unit) {
    val existing = remember(date) { Store.entryFor(date) }
    val localDate = remember(date) { LocalDate.parse(date) }

    var step by remember { mutableIntStateOf(0) }
    var saved by remember { mutableStateOf(false) }

    var mood by remember { mutableIntStateOf(existing?.mood ?: 0) }
    var emotions by remember { mutableStateOf(existing?.emotions?.toSet() ?: emptySet()) }
    var anxiety by remember { mutableFloatStateOf((existing?.anxiety ?: 0).toFloat()) }
    var anxietyWhen by remember { mutableStateOf(existing?.anxietyWhen?.toSet() ?: emptySet()) }
    var anxietyDoing by remember { mutableStateOf(existing?.anxietyDoing ?: "") }
    var triggers by remember { mutableStateOf(existing?.triggers?.toSet() ?: emptySet()) }
    var body by remember { mutableStateOf(existing?.body?.toSet() ?: emptySet()) }
    var coping by remember { mutableStateOf(existing?.coping?.toSet() ?: emptySet()) }
    var copingText by remember { mutableStateOf(existing?.copingText ?: "") }
    var dayText by remember { mutableStateOf(existing?.dayText ?: "") }
    var activities by remember { mutableStateOf(existing?.activities?.toSet() ?: emptySet()) }
    var noticed by remember { mutableStateOf(existing?.noticed ?: "") }
    var sleep by remember { mutableFloatStateOf(existing?.sleep ?: 7f) }
    var energy by remember { mutableIntStateOf(existing?.energy ?: 3) }
    var safeSpace by remember { mutableStateOf(existing?.safeSpace ?: Store.safeDoneOn(date)) }
    var g1 by remember { mutableStateOf(existing?.gratitude?.getOrNull(0) ?: "") }
    var g2 by remember { mutableStateOf(existing?.gratitude?.getOrNull(1) ?: "") }
    var g3 by remember { mutableStateOf(existing?.gratitude?.getOrNull(2) ?: "") }
    var selfCare by remember { mutableStateOf(existing?.selfCare ?: "") }
    var therapyNote by remember { mutableStateOf(existing?.therapyNote ?: "") }

    fun toggle(set: Set<String>, v: String) = if (v in set) set - v else set + v

    fun save() {
        Store.upsert(
            Entry(
                date = date,
                updatedAt = System.currentTimeMillis(),
                mood = mood,
                emotions = emotions.toList(),
                anxiety = anxiety.roundToInt(),
                anxietyWhen = if (anxiety >= 1f) anxietyWhen.toList() else emptyList(),
                anxietyDoing = if (anxiety >= 1f) anxietyDoing.trim() else "",
                triggers = if (anxiety >= 1f) triggers.toList() else emptyList(),
                body = body.toList(),
                coping = if (anxiety >= 1f) coping.toList() else emptyList(),
                copingText = if (anxiety >= 1f) copingText.trim() else "",
                dayText = dayText.trim(),
                activities = activities.toList(),
                noticed = noticed.trim(),
                sleep = sleep,
                energy = energy,
                safeSpace = safeSpace,
                gratitude = listOf(g1.trim(), g2.trim(), g3.trim()).filter { it.isNotEmpty() },
                selfCare = selfCare.trim(),
                therapyNote = therapyNote.trim(),
            )
        )
        saved = true
    }

    val back: () -> Unit = { if (step > 0 && !saved) step-- else onClose() }
    BackHandler(onBack = back)

    if (saved) {
        SavedView(
            safeDone = Store.safeDoneOn(date) || safeSpace,
            streak = Store.streak(),
            onClose = onClose,
            onSafe = onSafe,
        )
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        TopBar(
            title = if (localDate == Store.diaryDate()) "Diario de hoy" else fmtShort(localDate),
            onBack = back
        )
        // Progreso
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(STEPS) { i ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (i <= step) C.Lavender else Color.White.copy(alpha = 0.12f))
                )
            }
        }

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val fwd = targetState > initialState
                (slideInHorizontally { if (fwd) it / 3 else -it / 3 } + fadeIn()) togetherWith
                    (slideOutHorizontally { if (fwd) -it / 3 else it / 3 } + fadeOut())
            },
            modifier = Modifier.weight(1f),
            label = "step"
        ) { s ->
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (s) {
                    0 -> {
                        Title("¿Cómo te has sentido hoy en general?")
                        Label("Sin pensarlo demasiado. La primera respuesta suele ser la buena.")
                        Spacer(Modifier.height(8.dp))
                        Moods.reversed().forEach { m ->
                            MoodRow(m, mood == m.value) { mood = m.value }
                        }
                    }

                    1 -> {
                        Title("¿Qué emociones han aparecido?")
                        Label("Elige todas las que reconozcas. Pueden convivir emociones opuestas.")
                        PillGroup(Options.emotions, emotions, C.Rose) { emotions = toggle(emotions, it) }
                    }

                    2 -> {
                        Title("¿Has tenido ansiedad?")
                        GlassCard(tint = anxietyColor(anxiety.roundToInt())) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    "${anxiety.roundToInt()}",
                                    color = anxietyColor(anxiety.roundToInt()),
                                    fontSize = 56.sp, fontFamily = Serif
                                )
                                Text("/10", color = C.TextDim, fontSize = 20.sp, modifier = Modifier.padding(bottom = 12.dp, start = 4.dp))
                                Spacer(Modifier.weight(1f))
                                Text(
                                    anxietyLabel(anxiety.roundToInt()),
                                    color = C.Text, fontSize = 18.sp,
                                    modifier = Modifier.padding(bottom = 14.dp)
                                )
                            }
                            CalmaSlider(anxiety, { anxiety = it }, 0f..10f, 9, anxietyColor(anxiety.roundToInt()))
                        }
                        AnimatedVisibility(
                            visible = anxiety >= 1f,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                SectionLabel("¿Cuándo apareció?")
                                PillGroup(Options.anxietyWhen, anxietyWhen, C.Peach) { anxietyWhen = toggle(anxietyWhen, it) }
                                SectionLabel("¿Qué estabas haciendo o pensando?")
                                CalmaField(anxietyDoing, { anxietyDoing = it }, "Estaba en… / Empecé a pensar en…")
                                SectionLabel("¿Qué crees que la provocó?")
                                PillGroup(Options.triggers, triggers, C.Peach) { triggers = toggle(triggers, it) }
                                SectionLabel("¿Qué hiciste para gestionarla?")
                                PillGroup(Options.coping, coping, C.Teal) { coping = toggle(coping, it) }
                                CalmaField(copingText, { copingText = it }, "¿Te ayudó? ¿Qué notaste después?", minLines = 2)
                            }
                        }
                        SectionLabel("¿Qué has notado en tu cuerpo hoy?")
                        PillGroup(Options.body, body, C.Sky) { body = toggle(body, it) }
                    }

                    3 -> {
                        Title("¿Qué ha pasado en tu día?")
                        Label("Lo importante y lo pequeño. Lo que te ha movido por dentro.")
                        CalmaField(dayText, { dayText = it }, "Hoy…", minLines = 5)
                        SectionLabel("¿Qué has hecho hoy?")
                        PillGroup(Options.activities, activities, C.Lavender) { activities = toggle(activities, it) }
                        SectionLabel("¿Qué has notado en ti?")
                        Label("Pensamientos que se repiten, reacciones, patrones, algo que te ha sorprendido…")
                        CalmaField(noticed, { noticed = it }, "He notado que…", minLines = 3)
                    }

                    4 -> {
                        Title("Cuerpo y descanso")
                        GlassCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("😴", fontSize = 22.sp)
                                Spacer(Modifier.width(10.dp))
                                Text("Horas de sueño anoche", color = C.Text, fontSize = 16.sp, modifier = Modifier.weight(1f))
                                Text(
                                    if (sleep % 1f == 0f) "${sleep.toInt()} h" else "${sleep.toInt()},5 h",
                                    color = C.Sky, fontSize = 20.sp, fontWeight = FontWeight.SemiBold
                                )
                            }
                            CalmaSlider(sleep, { sleep = (it * 2).roundToInt() / 2f }, 0f..12f, 23, C.Sky)
                        }
                        GlassCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("⚡", fontSize = 22.sp)
                                Spacer(Modifier.width(10.dp))
                                Text("Nivel de energía", color = C.Text, fontSize = 16.sp)
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                listOf("🪫", "😮‍💨", "🙂", "💪", "⚡").forEachIndexed { i, e ->
                                    val v = i + 1
                                    val sel = energy == v
                                    Box(
                                        Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(if (sel) C.Gold.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.06f))
                                            .clickable { energy = v },
                                        contentAlignment = Alignment.Center
                                    ) { Text(e, fontSize = 22.sp) }
                                }
                            }
                        }
                        GlassCard(tint = C.Teal) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("🕊️", fontSize = 22.sp)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("He vuelto a mi espacio seguro", color = C.Text, fontSize = 16.sp)
                                    Label("Con mi seña, aunque fuera un momento")
                                }
                                Switch(
                                    checked = safeSpace, onCheckedChange = { safeSpace = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = C.Ink, checkedTrackColor = C.Teal,
                                        uncheckedThumbColor = C.TextDim, uncheckedTrackColor = Color.White.copy(alpha = 0.08f),
                                        uncheckedBorderColor = Color.White.copy(alpha = 0.2f)
                                    )
                                )
                            }
                        }
                    }

                    5 -> {
                        Title("Lo bueno del día")
                        Label("Aunque el día haya sido difícil, busca tres cosas, por pequeñas que sean.")
                        CalmaField(g1, { g1 = it }, "1. ", singleLine = true)
                        CalmaField(g2, { g2 = it }, "2. ", singleLine = true)
                        CalmaField(g3, { g3 = it }, "3. ", singleLine = true)
                        SectionLabel("Algo que he hecho por mí")
                        CalmaField(selfCare, { selfCare = it }, "Me he cuidado cuando…", minLines = 2)
                        SectionLabel("📌 Para hablar en terapia")
                        Label("Algo que quieras comentar con tu psicóloga. Lo verás destacado al exportar.")
                        CalmaField(therapyNote, { therapyNote = it }, "Quiero comentar…", minLines = 2)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (step > 0) GhostButton("Atrás") { step-- }
            GradientButton(
                text = if (step == STEPS - 1) "Guardar ✨" else "Siguiente",
                modifier = Modifier.weight(1f),
                enabled = step != 0 || mood > 0,
            ) {
                if (step == STEPS - 1) save() else step++
            }
        }
    }
}

@Composable
private fun MoodRow(m: Mood, selected: Boolean, onClick: () -> Unit) {
    val scale by animateFloatAsState(if (selected) 1.03f else 1f, spring(), label = "mood")
    Row(
        Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(22.dp))
            .background(if (selected) m.color.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.05f))
            .border(
                1.dp,
                if (selected) m.color else Color.White.copy(alpha = 0.10f),
                RoundedCornerShape(22.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(m.emoji, fontSize = 32.sp)
        Spacer(Modifier.width(16.dp))
        Text(m.label, color = C.Text, fontSize = 18.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun SavedView(safeDone: Boolean, streak: Int, onClose: () -> Unit, onSafe: () -> Unit) {
    val s = remember { androidx.compose.animation.core.Animatable(0.4f) }
    LaunchedEffect(Unit) { s.animateTo(1f, spring(dampingRatio = 0.45f)) }
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("💜", fontSize = 80.sp, modifier = Modifier.scale(s.value))
        Spacer(Modifier.height(18.dp))
        Title("Gracias por escucharte hoy", size = 30, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Text(
            if (streak > 1) "Llevas $streak días seguidos escribiendo. Eso es constancia y cuidado. 🔥"
            else "Cada noche que escribes te conoces un poco más.",
            color = C.TextDim, fontSize = 16.sp, textAlign = TextAlign.Center, lineHeight = 22.sp
        )
        Spacer(Modifier.height(32.dp))
        if (!safeDone) {
            GradientButton("🕊️ Ir a mi espacio seguro", Modifier.fillMaxWidth(), colors = listOf(C.Teal, C.Sky), onClick = onSafe)
            Spacer(Modifier.height(12.dp))
        }
        GhostButton("Volver al inicio", Modifier.fillMaxWidth(), onClick = onClose)
        Spacer(Modifier.height(18.dp))
        Text("Que descanses. 🌙", color = C.TextDim.copy(alpha = 0.7f), fontSize = 14.sp)
    }
}
