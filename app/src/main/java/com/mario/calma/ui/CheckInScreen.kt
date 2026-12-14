package com.mario.calma.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mario.calma.data.Analyzer
import com.mario.calma.data.Entry
import com.mario.calma.data.QA
import com.mario.calma.data.Question
import com.mario.calma.data.Questions
import com.mario.calma.data.Store
import java.time.LocalDate
import kotlin.math.roundToInt

private const val S_MOOD = 0
private const val S_DAY = 1
private const val S_EMO = 2
private const val S_ANX = 3
private const val S_ASK = 4
private const val S_BODY = 5
private const val S_GOOD = 6

private const val K_PERSON = "person"
private const val K_PLACE = "place"
private const val K_IGNORE = "ignore"

private fun stepsFor(hasQuestions: Boolean): List<Int> = buildList {
    add(S_MOOD); add(S_DAY); add(S_EMO); add(S_ANX)
    if (hasQuestions) add(S_ASK)
    add(S_BODY); add(S_GOOD)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CheckInScreen(date: String, onClose: () -> Unit, onSafe: () -> Unit) {
    val existing = remember(date) { Store.entryFor(date) }
    val localDate = remember(date) { LocalDate.parse(date) }
    val todaysLogs = remember(date) { Store.quickLogsFor(date) }

    var stepIdx by remember { mutableIntStateOf(0) }
    var saved by remember { mutableStateOf(false) }

    var mood by remember { mutableIntStateOf(existing?.mood ?: 0) }
    var emotions by remember { mutableStateOf(existing?.emotions?.toSet() ?: emptySet()) }
    var anxiety by remember {
        mutableFloatStateOf((existing?.anxiety ?: (todaysLogs.maxOfOrNull { it.intensity } ?: 0)).toFloat())
    }
    var anxietyWhen by remember { mutableStateOf(existing?.anxietyWhen?.toSet() ?: emptySet()) }
    var anxietyDoing by remember { mutableStateOf(existing?.anxietyDoing ?: "") }
    var anxietyThought by remember {
        mutableStateOf(existing?.anxietyThought ?: todaysLogs.map { it.thought }.filter { it.isNotBlank() }.joinToString(" / "))
    }
    var thoughtBelief by remember {
        mutableFloatStateOf(
            (existing?.thoughtBelief?.takeIf { it >= 0 } ?: todaysLogs.map { it.belief }.filter { it >= 0 }.maxOrNull() ?: 7).toFloat()
        )
    }
    var triggers by remember { mutableStateOf(existing?.triggers?.toSet() ?: emptySet()) }
    var body by remember { mutableStateOf(existing?.body?.toSet() ?: emptySet()) }
    var coping by remember { mutableStateOf(existing?.coping?.toSet() ?: emptySet()) }
    var copingText by remember { mutableStateOf(existing?.copingText ?: "") }
    var dayText by remember { mutableStateOf(existing?.dayText ?: "") }
    var activities by remember { mutableStateOf(existing?.activities?.toSet() ?: emptySet()) }
    var autoAdded by remember {
        mutableStateOf(
            existing?.let { it.activities + it.emotions + it.body + it.triggers + it.coping }?.toSet() ?: emptySet()
        )
    }
    var justSuggested by remember { mutableStateOf(setOf<String>()) }
    var events by remember {
        mutableStateOf(existing?.events?.toSet() ?: Store.routineFor(localDate).map { it.label }.toSet())
    }
    var noticed by remember { mutableStateOf(existing?.noticed ?: "") }
    val morning = remember(date) { Store.morningFor(date) }
    var sleep by remember { mutableFloatStateOf(existing?.sleep ?: morning?.sleep ?: 7f) }
    var sleepQuality by remember { mutableIntStateOf(existing?.sleepQuality?.takeIf { it > 0 } ?: morning?.quality ?: 0) }
    var energy by remember { mutableIntStateOf(existing?.energy ?: 3) }
    var safeSpace by remember { mutableStateOf(existing?.safeSpace ?: Store.safeDoneOn(date)) }
    var g1 by remember { mutableStateOf(existing?.gratitude?.getOrNull(0) ?: "") }
    var g2 by remember { mutableStateOf(existing?.gratitude?.getOrNull(1) ?: "") }
    var g3 by remember { mutableStateOf(existing?.gratitude?.getOrNull(2) ?: "") }
    var selfCare by remember { mutableStateOf(existing?.selfCare ?: "") }
    var therapyNote by remember { mutableStateOf(existing?.therapyNote ?: "") }

    // Personas / lugares
    var overrides by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var manualPeople by remember { mutableStateOf(existing?.people?.toSet() ?: emptySet()) }
    var manualPlaces by remember { mutableStateOf(existing?.places?.toSet() ?: emptySet()) }
    var addText by remember { mutableStateOf("") }
    var newActivity by remember { mutableStateOf("") }
    val detected = remember(dayText, noticed) { Analyzer.analyze(dayText + ". " + noticed) }

    fun kindOf(word: String, default: String) = overrides[word] ?: default
    val allCandidates: List<Pair<String, String>> =
        (detected.people.map { it to K_PERSON } + detected.places.map { it to K_PLACE } +
            manualPeople.map { it to K_PERSON } + manualPlaces.map { it to K_PLACE })
            .distinctBy { it.first.lowercase() }
    val finalPeople = allCandidates.filter { kindOf(it.first, it.second) == K_PERSON }.map { it.first }
    val finalPlaces = allCandidates.filter { kindOf(it.first, it.second) == K_PLACE }.map { it.first }

    // Preguntas
    var questions by remember { mutableStateOf<List<Question>>(emptyList()) }
    var asked by remember { mutableStateOf(false) }
    var answers by remember {
        mutableStateOf<Map<String, String>>(
            (existing?.qas?.associate { it.tag to it.a } ?: emptyMap()) +
                listOfNotNull(existing?.therapyWork?.takeIf { it.isNotBlank() }?.let { "therapy" to it })
        )
    }
    var ratings by remember { mutableStateOf<Map<String, Int>>(existing?.qas?.associate { it.tag to it.rating } ?: emptyMap()) }

    val steps = stepsFor(questions.isNotEmpty())
    val step = steps.getOrElse(stepIdx) { S_GOOD }

    fun toggle(set: Set<String>, v: String) = if (v in set) set - v else set + v

    // Al salir de "tu día": marca lo que ha entendido del texto (solo lo nuevo, puedes desmarcarlo)
    fun leaveDay() {
        fun fresh(items: List<String>) = items.toSet() - autoAdded
        val nAct = fresh(detected.activities)
        val nEmo = fresh(detected.emotions)
        val nBody = fresh(detected.body)
        val nTrig = fresh(detected.triggers)
        val nCop = fresh(detected.coping)
        activities = activities + nAct
        emotions = emotions + nEmo
        body = body + nBody
        triggers = triggers + nTrig
        coping = coping + nCop
        autoAdded = autoAdded + nAct + nEmo + nBody + nTrig + nCop
        justSuggested = nEmo + nBody + nTrig + nCop
        if (anxiety == 0f && detected.anxietyHint > 0 && existing == null) anxiety = detected.anxietyHint.toFloat()
        detected.personFeel.forEach { (p, r) ->
            val tag = "person:$p"
            if (ratings[tag] == null || ratings[tag] == 0) ratings = ratings + (tag to r)
        }
    }

    // Al salir de la ansiedad: prepara las preguntas, conservando las que ya contestaste
    fun prepareQuestions() {
        val gen = Questions.generate(
            date, finalPeople, finalPlaces, activities, events, anxiety.roundToInt(), anxietyDoing
        )
        val old = (existing?.qas ?: emptyList()).filter { qa -> gen.none { it.tag == qa.tag } }.map { qa ->
            Question("old:" + qa.tag, qa.q, qa.tag, qa.rating > 0 || qa.tag.startsWith("person:") || qa.tag.startsWith("activity:") || qa.tag.startsWith("place:"), "")
        }
        val oldTherapy = if (gen.none { it.tag == "therapy" } && !existing?.therapyWork.isNullOrBlank())
            listOf(Question("therapy", "¿Qué habéis trabajado hoy en terapia?", "therapy", false, "")) else emptyList()
        questions = gen + oldTherapy + old
        if (questions.any { it.tag == "task" } && answers["task"].isNullOrBlank()) {
            val sameDay = Store.tasks.filter { it.created == date }.joinToString("\n") { it.text }
            if (sameDay.isNotBlank()) answers = answers + ("task" to sameDay)
        }
        asked = true
    }

    fun next() {
        val current = step
        if (current == S_DAY) leaveDay()
        if (current == S_ANX) prepareQuestions()
        val newSteps = stepsFor(questions.isNotEmpty())
        stepIdx = (newSteps.indexOf(current) + 1).coerceAtMost(newSteps.size - 1)
    }

    fun save() {
        val qaList = if (asked) {
            questions.filter { it.tag != "therapy" && it.tag != "task" }.mapNotNull { q ->
                val a = (answers[q.tag] ?: "").trim()
                val r = ratings[q.tag] ?: 0
                if (a.isEmpty() && r == 0) null else QA(q.text, a, r, q.tag)
            }
        } else existing?.qas ?: emptyList()
        val tw = (answers["therapy"] ?: "").trim()
        if (asked) {
            (answers["task"] ?: "").lines().map { it.trim().trimStart('-', '•', '*').trim() }.filter { it.isNotEmpty() }
                .forEach { t -> if (Store.tasks.none { it.text.equals(t, true) }) Store.addTask(t) }
        }
        Store.learn(
            people = finalPeople,
            places = finalPlaces,
            ignored = overrides.filter { it.value == K_IGNORE }.keys
        )
        Store.upsert(
            Entry(
                date = date,
                updatedAt = System.currentTimeMillis(),
                mood = mood,
                emotions = emotions.toList(),
                anxiety = anxiety.roundToInt(),
                anxietyWhen = if (anxiety >= 1f) anxietyWhen.toList() else emptyList(),
                anxietyDoing = if (anxiety >= 1f) anxietyDoing.trim() else "",
                anxietyThought = if (anxiety >= 1f) anxietyThought.trim() else "",
                thoughtBelief = if (anxiety >= 1f && anxietyThought.isNotBlank()) thoughtBelief.roundToInt() else -1,
                triggers = if (anxiety >= 1f) triggers.toList() else emptyList(),
                body = body.toList(),
                coping = if (anxiety >= 1f) coping.toList() else emptyList(),
                copingText = if (anxiety >= 1f) copingText.trim() else "",
                dayText = dayText.trim(),
                activities = activities.toList(),
                noticed = noticed.trim(),
                sleep = sleep,
                sleepQuality = sleepQuality,
                sleepNotes = existing?.sleepNotes?.takeIf { it.isNotEmpty() } ?: morning?.notes ?: emptyList(),
                energy = energy,
                safeSpace = safeSpace,
                gratitude = listOf(g1.trim(), g2.trim(), g3.trim()).filter { it.isNotEmpty() },
                selfCare = selfCare.trim(),
                therapyNote = therapyNote.trim(),
                people = finalPeople,
                places = finalPlaces,
                events = events.toList(),
                qas = qaList,
                therapyWork = if (asked) tw else existing?.therapyWork ?: "",
            )
        )
        saved = true
    }

    val back: () -> Unit = { if (stepIdx > 0 && !saved) stepIdx-- else onClose() }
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
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(steps.size) { i ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (i <= stepIdx) C.Lavender else Color.White.copy(alpha = 0.12f))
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
                    S_MOOD -> {
                        Title("¿Cómo te has sentido hoy en general?")
                        Label("Sin pensarlo demasiado. La primera respuesta suele ser la buena.")
                        Spacer(Modifier.height(8.dp))
                        Moods.reversed().forEach { m ->
                            MoodRow(m, mood == m.value) { mood = m.value }
                        }
                    }

                    S_EMO -> {
                        Title("¿Qué emociones han aparecido?")
                        Label("Elige todas las que reconozcas. Pueden convivir emociones opuestas.")
                        if (justSuggested.any { it in allEmotions || it in Store.customEmotions }) SuggestedNote()
                        EmotionPicker(emotions) { emotions = it }
                    }

                    S_ANX -> {
                        Title("¿Has tenido ansiedad?")
                        if (justSuggested.any { it !in allEmotions && it !in Store.customEmotions } || (existing == null && detected.anxietyHint > 0)) SuggestedNote()
                        if (todaysLogs.isNotEmpty()) {
                            GlassCard(Modifier.fillMaxWidth(), tint = C.Peach, padding = 14.dp) {
                                SectionLabel("Lo que apuntaste hoy")
                                todaysLogs.forEach { q ->
                                    Spacer(Modifier.height(6.dp))
                                    val extra = (q.doing + listOfNotNull(q.place.ifBlank { null })).joinToString(", ")
                                    Text(
                                        "⚡ ${q.time} · ${q.intensity}/10" + (if (extra.isNotBlank()) " · $extra" else ""),
                                        color = C.Text, fontSize = 14.sp
                                    )
                                    if (q.thought.isNotBlank()) Text("💭 «${q.thought}»", color = C.TextDim, fontSize = 13.sp)
                                }
                            }
                        }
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
                                ThoughtBlock(anxietyThought, { anxietyThought = it }, thoughtBelief, { thoughtBelief = it }, now = false)
                                SectionLabel("¿Qué estabas haciendo?")
                                CalmaField(anxietyDoing, { anxietyDoing = it }, "Estaba en… / Acababa de…")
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

                    S_DAY -> {
                        Title("¿Qué ha pasado en tu día?")
                        if (Store.routine.isNotEmpty()) {
                            SectionLabel("Hoy he tenido")
                            val labels = (Store.routine.map { it.label } + events).distinct()
                            PillGroup(labels, events, C.Teal) { events = toggle(events, it) }
                        }
                        WriteTip()
                        CalmaField(
                            dayText, { dayText = it },
                            "Hoy he trabajado en casa. Por la tarde he tenido psicóloga y luego he ido a tomar algo con Nerea y Pablo; con Nerea muy a gusto…",
                            minLines = 5
                        )

                        if (allCandidates.isNotEmpty() || detected.activities.isNotEmpty() || detected.emotions.isNotEmpty() || detected.body.isNotEmpty()) {
                            GlassCard(Modifier.fillMaxWidth(), tint = C.Lavender, padding = 14.dp) {
                                SectionLabel("✨ He entendido")
                                Spacer(Modifier.height(4.dp))
                                Label(
                                    "Toca para corregir: 👤 persona → 📍 lugar → quitar. 🧠 = lo he aprendido de tus días anteriores. Cuanto más escribes y corriges, más acierto.",
                                    color = C.TextDim.copy(alpha = 0.8f)
                                )
                                Spacer(Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    allCandidates.forEach { (w, def) ->
                                        val k = kindOf(w, def)
                                        EntityChip(w, k) {
                                            val nextK = when (k) {
                                                K_PERSON -> K_PLACE
                                                K_PLACE -> K_IGNORE
                                                else -> K_PERSON
                                            }
                                            overrides = overrides + (w to nextK)
                                        }
                                    }
                                    detected.activities.forEach { a -> EntityChip(if (a in detected.learnedLabels) "🧠 $a" else a, "activity") {} }
                                    (detected.emotions + detected.body).forEach { a -> EntityChip(if (a in detected.learnedLabels) "🧠 $a" else a, "feeling") {} }
                                    detected.personFeel.forEach { (p, r) -> EntityChip("$p ${if (r == 3) "😊" else "😣"}", "feel") {} }
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CalmaField(addText, { addText = it }, "Añadir persona o lugar", Modifier.weight(1f), singleLine = true)
                            Spacer(Modifier.width(8.dp))
                            SmallRound("👤", addText.isNotBlank()) {
                                val w = addText.trim().replaceFirstChar { it.uppercase() }
                                manualPeople = manualPeople + w
                                overrides = overrides - w
                                addText = ""
                            }
                            Spacer(Modifier.width(6.dp))
                            SmallRound("📍", addText.isNotBlank()) {
                                val w = addText.trim().replaceFirstChar { it.uppercase() }
                                manualPlaces = manualPlaces + w
                                overrides = overrides - w
                                addText = ""
                            }
                        }

                        SectionLabel("¿Qué has hecho hoy?")
                        PillGroup(
                            (Options.activities + Store.customActivities + activities.filter { it !in Options.activities }).distinct(),
                            activities, C.Lavender
                        ) { activities = toggle(activities, it) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CalmaField(newActivity, { newActivity = it }, "Otra actividad (inglés, guitarra…)", Modifier.weight(1f), singleLine = true)
                            Spacer(Modifier.width(8.dp))
                            SmallRound("+", newActivity.isNotBlank()) {
                                val v = newActivity.trim().replaceFirstChar { it.uppercase() }
                                Store.addCustomActivity(v)
                                activities = activities + v
                                newActivity = ""
                            }
                        }
                        SectionLabel("¿Qué has notado en ti?")
                        Label("Pensamientos que se repiten, reacciones, patrones, algo que te ha sorprendido…")
                        CalmaField(noticed, { noticed = it }, "He notado que…", minLines = 3)
                    }

                    S_ASK -> {
                        Title("Un par de preguntas")
                        Label("A partir de lo que me has contado. Contesta solo lo que te apetezca o sáltalo.")
                        questions.forEach { q ->
                            GlassCard(
                                Modifier.fillMaxWidth(),
                                tint = if (q.tag == "therapy" || q.tag == "task") C.Gold else C.Lavender
                            ) {
                                Text(q.text, color = C.Text, fontSize = 17.sp, lineHeight = 24.sp, fontFamily = Serif)
                                if (q.withRating) {
                                    Spacer(Modifier.height(12.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(1 to "😣 Mal", 2 to "😐 Normal", 3 to "😊 Bien").forEach { (v, l) ->
                                            val col = when (v) {
                                                1 -> C.Peach
                                                2 -> C.Gold
                                                else -> C.Teal
                                            }
                                            Pill(l, ratings[q.tag] == v, col) {
                                                ratings = ratings + (q.tag to if (ratings[q.tag] == v) 0 else v)
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                CalmaField(
                                    answers[q.tag] ?: "", { answers = answers + (q.tag to it) },
                                    q.hint.ifBlank { "Si quieres, añade algo…" },
                                    minLines = if (q.tag == "task") 2 else 1
                                )
                            }
                        }
                    }

                    S_BODY -> {
                        Title("Cuerpo y descanso")
                        if (morning != null) {
                            Text(
                                "☀️ Lo apuntaste esta mañana. Puedes cambiarlo si quieres.",
                                color = C.Gold, fontSize = 13.sp, lineHeight = 18.sp
                            )
                        }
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
                            Spacer(Modifier.height(6.dp))
                            Label("¿Cómo descansaste?")
                            Spacer(Modifier.height(8.dp))
                            SleepQualityRow(sleepQuality) { sleepQuality = it }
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

                    else -> {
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
            if (step == S_ASK) {
                GhostButton("Saltar") { next() }
            } else if (stepIdx > 0) {
                GhostButton("Atrás") { stepIdx-- }
            }
            val last = step == S_GOOD
            GradientButton(
                text = if (last) "Guardar ✨" else "Siguiente",
                modifier = Modifier.weight(1f),
                enabled = step != S_MOOD || mood > 0,
            ) {
                if (last) save() else next()
            }
        }
    }
}

@Composable
private fun EntityChip(text: String, kind: String, onClick: () -> Unit) {
    val emoji = when (kind) {
        K_PERSON -> "👤"
        K_PLACE -> "📍"
        "activity" -> "✨"
        "feeling" -> "💭"
        "feel" -> "💞"
        else -> "✕"
    }
    val color = when (kind) {
        K_PERSON -> C.Rose
        K_PLACE -> C.Sky
        "activity" -> C.Lavender
        "feeling", "feel" -> C.Gold
        else -> Color.White
    }
    val ignored = kind == K_IGNORE
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (ignored) Color.White.copy(alpha = 0.04f) else color.copy(alpha = 0.22f))
            .border(1.dp, if (ignored) Color.White.copy(alpha = 0.1f) else color.copy(alpha = 0.6f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            "$emoji $text",
            color = if (ignored) C.TextDim.copy(alpha = 0.5f) else C.Text,
            fontSize = 14.sp,
            textDecoration = if (ignored) TextDecoration.LineThrough else null
        )
    }
}

@Composable
fun SmallRound(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (enabled) C.Lavender.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.07f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(text, fontSize = 18.sp) }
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
    val s = remember { Animatable(0.4f) }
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

@Composable
private fun SuggestedNote() {
    Text(
        "✨ He marcado lo que he entendido de lo que has escrito. Cámbialo si no encaja.",
        color = C.Gold, fontSize = 13.sp, lineHeight = 18.sp
    )
}

@Composable
private fun WriteTip() {
    var open by remember { mutableStateOf(false) }
    Column {
        Label("Cuéntalo como te salga. Cuanto más concreto, más aprendo de ti.")
        Text(
            if (open) "Ocultar consejos" else "💡 ¿Cómo escribirlo?",
            color = C.Lavender, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clickable { open = !open }
                .padding(vertical = 6.dp)
        )
        AnimatedVisibility(open) {
            GlassCard(Modifier.fillMaxWidth(), tint = C.Lavender, padding = 14.dp) {
                listOf(
                    "👤 Nombra a las personas: «con Nerea, Pablo y Laura» mejor que «con amigos».",
                    "📍 Di dónde: «en casa», «en el bar», «en la oficina».",
                    "💭 Di cómo te sentiste con cada cosa: «con Nerea muy a gusto», «en la reunión agobiado».",
                    "⚡ Si hubo ansiedad, cuándo y qué estabas haciendo o pensando.",
                    "✍️ No hace falta escribir mucho: 3 o 4 frases bastan.",
                ).forEach {
                    Text(it, color = C.Text, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(vertical = 3.dp))
                }
            }
        }
    }
}
