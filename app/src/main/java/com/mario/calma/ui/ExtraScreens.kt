package com.mario.calma.ui

import android.app.TimePickerDialog
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mario.calma.data.Prefs
import com.mario.calma.data.QuickLog
import com.mario.calma.data.RoutineItem
import com.mario.calma.data.Store
import com.mario.calma.data.inRange
import com.mario.calma.data.insights
import com.mario.calma.data.topCounts
import com.mario.calma.data.groupStats
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.roundToInt

// ------------------------------------------------------------------
// Registro rápido de ansiedad
// ------------------------------------------------------------------
@Composable
fun QuickLogScreen(onClose: () -> Unit, onSos: () -> Unit) {
    var intensity by remember { mutableFloatStateOf(5f) }
    var doing by remember { mutableStateOf(setOf<String>()) }
    var place by remember { mutableStateOf("") }
    var emotions by remember { mutableStateOf(setOf<String>()) }
    var note by remember { mutableStateOf("") }
    var thought by remember { mutableStateOf("") }
    var belief by remember { mutableFloatStateOf(7f) }
    var saved by remember { mutableStateOf(false) }
    val now = remember { LocalTime.now() }
    val placeOptions = remember { (Options.places + Store.knownPlaces).distinct() }

    BackHandler(onBack = onClose)
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        TopBar("Apuntar ahora · ${hhmm(now.hour, now.minute)}", onBack = onClose)
        if (saved) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("⚡", fontSize = 64.sp)
                Spacer(Modifier.height(12.dp))
                Title("Apuntado", textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Ponerle nombre ya es una forma de cuidarte. Esta noche lo verás en tu diario.",
                    color = C.TextDim, fontSize = 16.sp, textAlign = TextAlign.Center, lineHeight = 22.sp
                )
                Spacer(Modifier.height(28.dp))
                if (intensity >= 5f) {
                    GradientButton("🌬️ Respirar ahora", Modifier.fillMaxWidth(), colors = listOf(C.Rose, C.Peach), onClick = onSos)
                    Spacer(Modifier.height(12.dp))
                }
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
            Title("¿Cuánta ansiedad notas ahora?")
            GlassCard(tint = anxietyColor(intensity.roundToInt())) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("${intensity.roundToInt()}", color = anxietyColor(intensity.roundToInt()), fontSize = 52.sp, fontFamily = Serif)
                    Text("/10", color = C.TextDim, fontSize = 20.sp, modifier = Modifier.padding(bottom = 12.dp, start = 4.dp))
                    Spacer(Modifier.weight(1f))
                    Text(anxietyLabel(intensity.roundToInt()), color = C.Text, fontSize = 18.sp, modifier = Modifier.padding(bottom = 14.dp))
                }
                CalmaSlider(intensity, { intensity = it }, 0f..10f, 9, anxietyColor(intensity.roundToInt()))
            }
            ThoughtBlock(thought, { thought = it }, belief, { belief = it }, now = true)
            SectionLabel("¿Qué estabas haciendo?")
            PillGroup(Options.doingNow, doing, C.Peach) { doing = if (it in doing) doing - it else doing + it }
            SectionLabel("¿Dónde estás?")
            PillGroup(placeOptions, setOf(place), C.Sky) { place = if (place == it) "" else it }
            SectionLabel("¿Qué sientes?")
            PillGroup(
                listOf("Nervios", "Miedo", "Agobio", "Tristeza", "Irritabilidad", "Culpa", "Vergüenza", "Inquietud"),
                emotions, C.Rose
            ) { emotions = if (it in emotions) emotions - it else emotions + it }
            CalmaField(note, { note = it }, "¿Algo más? Qué ha pasado… (opcional)", minLines = 2)
            Spacer(Modifier.height(8.dp))
        }
        GradientButton("Guardar", Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 12.dp), colors = listOf(C.Peach, C.Rose)) {
            val t = LocalTime.now()
            Store.addQuickLog(
                QuickLog(
                    timestamp = System.currentTimeMillis(),
                    date = Store.diaryDate().toString(),
                    time = hhmm(t.hour, t.minute),
                    intensity = intensity.roundToInt(),
                    doing = doing.toList(),
                    place = place,
                    emotions = emotions.toList(),
                    note = note.trim(),
                    thought = thought.trim(),
                    belief = if (thought.isBlank()) -1 else belief.roundToInt(),
                )
            )
            saved = true
        }
        }
    }
}

// ------------------------------------------------------------------
// Mi semana (horario)
// ------------------------------------------------------------------
private val dayLetters = listOf("L", "M", "X", "J", "V", "S", "D")

private val templates = listOf(
    Triple("🧠", "Psicóloga", listOf<Int>()),
    Triple("🏋️", "Crossfit", listOf(1, 3, 5)),
    Triple("🏢", "Trabajo presencial", listOf(1, 2, 3)),
    Triple("🏠", "Teletrabajo", listOf(4, 5)),
    Triple("📚", "Clase", listOf<Int>()),
    Triple("🧘", "Yoga / meditación", listOf<Int>()),
)

@Composable
fun RoutineScreen(onClose: () -> Unit) {
    val ctx = LocalContext.current
    var editing by remember { mutableStateOf<RoutineItem?>(null) }
    BackHandler { if (editing != null) editing = null else onClose() }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        TopBar(if (editing != null) "Editar" else "Mi semana", onBack = { if (editing != null) editing = null else onClose() })
        val e = editing
        if (e != null) {
            RoutineEditor(e, ctx, onDone = { editing = null })
        } else {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Title("Tu horario semanal")
            Label("Lo que haces cada semana. Aparecerá en tu diario («hoy he tenido…») y te ayudará a ver patrones: por ejemplo, cómo estás los días de crossfit o después de la psicóloga.")
            for (dow in 1..7) {
                val items = Store.routine.filter { dow in it.days }.sortedBy { it.time.ifEmpty { "99" } }
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        java.time.DayOfWeek.of(dow).getDisplayName(java.time.format.TextStyle.SHORT, ES).replaceFirstChar { it.uppercase() },
                        color = if (dow == LocalDate.now().dayOfWeek.value) C.Lavender else C.TextDim,
                        fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .width(52.dp)
                            .padding(top = 10.dp)
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (items.isEmpty()) Text("—", color = C.TextDim.copy(alpha = 0.4f), modifier = Modifier.padding(top = 10.dp))
                        items.forEach { r ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .clickable { editing = r }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(r.emoji, fontSize = 16.sp)
                                Spacer(Modifier.width(8.dp))
                                Text(r.name, color = C.Text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                                if (r.time.isNotBlank()) Text(r.time, color = C.Teal, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
            SectionLabel("Añadir")
            PillGroup(templates.map { "${it.first} ${it.second}" } + "➕ Otro", emptySet(), C.Teal) { label ->
                val t = templates.firstOrNull { "${it.first} ${it.second}" == label }
                editing = RoutineItem(
                    id = 0L,
                    name = t?.second ?: "",
                    emoji = t?.first ?: "📌",
                    days = t?.third ?: emptyList(),
                    time = ""
                )
            }
            Spacer(Modifier.height(10.dp))
        }
        }
    }
}

@Composable
private fun RoutineEditor(item: RoutineItem, ctx: Context, onDone: () -> Unit) {
    var name by remember { mutableStateOf(item.name) }
    var emoji by remember { mutableStateOf(item.emoji) }
    var days by remember { mutableStateOf(item.days.toSet()) }
    var time by remember { mutableStateOf(item.time) }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionLabel("Nombre")
        CalmaField(name, { name = it }, "Psicóloga, crossfit, inglés…", singleLine = true)
        SectionLabel("Icono")
        PillGroup(listOf("🧠", "🏋️", "🏢", "🏠", "📚", "🧘", "⚽", "🎸", "👨‍👩‍👧", "💊", "🍽️", "📌"), setOf(emoji), C.Lavender) { emoji = it }
        SectionLabel("Qué días")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            dayLetters.forEachIndexed { i, l ->
                val d = i + 1
                val sel = d in days
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (sel) C.Teal else Color.White.copy(alpha = 0.07f))
                        .clickable { days = if (sel) days - d else days + d },
                    contentAlignment = Alignment.Center
                ) { Text(l, color = if (sel) C.Ink else C.Text, fontWeight = FontWeight.SemiBold) }
            }
        }
        SectionLabel("Hora (opcional)")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton(if (time.isBlank()) "Elegir hora" else time) {
                val h = time.substringBefore(":").toIntOrNull() ?: 18
                val m = time.substringAfter(":", "0").toIntOrNull() ?: 0
                TimePickerDialog(ctx, { _, hh, mm -> time = hhmm(hh, mm) }, h, m, true).show()
            }
            if (time.isNotBlank()) Text("Quitar", color = C.TextDim, modifier = Modifier.clickable { time = "" })
        }
        Spacer(Modifier.height(8.dp))
        GradientButton("Guardar", Modifier.fillMaxWidth(), enabled = name.isNotBlank() && days.isNotEmpty(), colors = listOf(C.Teal, C.Sky)) {
            Store.saveRoutine(
                RoutineItem(
                    if (item.id == 0L) System.currentTimeMillis() else item.id,
                    name.trim(), emoji, days.sorted(), time
                )
            )
            onDone()
        }
        if (item.id != 0L) {
            GhostButton("Eliminar", Modifier.fillMaxWidth()) {
                Store.deleteRoutine(item.id); onDone()
            }
        }
    }
}

// ------------------------------------------------------------------
// Mi lugar seguro
// ------------------------------------------------------------------
@Composable
fun SafePlaceScreen(prefs: Prefs, onClose: () -> Unit) {
    var where by remember { mutableStateOf(prefs.placeWhere) }
    var see by remember { mutableStateOf(prefs.placeSee) }
    var hear by remember { mutableStateOf(prefs.placeHear) }
    var feel by remember { mutableStateOf(prefs.placeFeel) }
    var smell by remember { mutableStateOf(prefs.placeSmell) }
    var sign by remember { mutableStateOf(prefs.sign) }
    BackHandler(onBack = onClose)
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        TopBar("Mi lugar seguro", onBack = onClose)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Title("Descríbelo con tus palabras")
            Label("La sesión de espacio seguro usará estas frases para guiarte. Escribe como si estuvieras allí ahora.")
            PlaceField("🏝️ ¿Dónde es?", where, "una cala tranquila al atardecer, mi habitación de niño…") { where = it }
            PlaceField("👀 ¿Qué ves?", see, "el mar en calma, la luz naranja, las rocas…") { see = it }
            PlaceField("👂 ¿Qué oyes?", hear, "las olas, el viento suave, gaviotas a lo lejos…") { hear = it }
            PlaceField("✋ ¿Qué sientes en el cuerpo?", feel, "la arena templada, el sol en la cara, los hombros sueltos…") { feel = it }
            PlaceField("👃 ¿A qué huele? (opcional)", smell, "a sal, a crema solar…") { smell = it }
            PlaceField("🤲 Tu seña", sign, "junto las yemas del pulgar y el índice…") { sign = it }
            Spacer(Modifier.height(8.dp))
        }
        GradientButton("Guardar", Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 12.dp), colors = listOf(C.Teal, C.Sky)) {
            prefs.placeWhere = where.trim(); prefs.placeSee = see.trim(); prefs.placeHear = hear.trim()
            prefs.placeFeel = feel.trim(); prefs.placeSmell = smell.trim(); prefs.sign = sign.trim()
            onClose()
        }
    }
}

@Composable
private fun PlaceField(label: String, value: String, hint: String, onChange: (String) -> Unit) {
    GlassCard(Modifier.fillMaxWidth(), tint = C.Teal, padding = 16.dp) {
        Text(label, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        CalmaField(value, onChange, hint, minLines = 2)
    }
}

// ------------------------------------------------------------------
// Resumen semanal
// ------------------------------------------------------------------
@Composable
fun WeeklyScreen(onClose: () -> Unit, onOpen: (String) -> Unit) {
    BackHandler(onBack = onClose)
    val wctx = LocalContext.current
    LaunchedEffect(Unit) { com.mario.calma.notif.Reminders.cancel(wctx, 3) }
    val to = Store.diaryDate()
    val from = to.minusDays(6)
    val prevFrom = from.minusDays(7)
    val prevTo = from.minusDays(1)
    val es = Store.entries.filter { inRange(it.date, from, to) }.sortedBy { it.date }
    val prev = Store.entries.filter { inRange(it.date, prevFrom, prevTo) }
    val ss = Store.sessions.filter { inRange(it.date, from, to) }
    val qls = Store.quickLogs.filter { inRange(it.date, from, to) }
    val tasksDone = Store.tasks.count { it.done }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        TopBar("Tu semana", onBack = onClose)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Title("${fmtShort(from)} – ${fmtShort(to)}", size = 24)
            if (es.isEmpty()) {
                GlassCard {
                    Text("🌱", fontSize = 30.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("Esta semana aún no has escrito", color = C.Text, fontSize = 16.sp)
                    Label("Cuando tengas algunos días, aquí verás cómo ha ido tu semana.")
                }
            } else {
                val m = es.map { it.mood }.average()
                val a = es.map { it.anxiety }.average()
                val pm = prev.map { it.mood }.average()
                val pa = prev.map { it.anxiety }.average()
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatChip("Ánimo", moodOf(m.roundToInt()).emoji + " " + "%.1f".format(ES, m) + trend(m, pm, true), moodOf(m.roundToInt()).color, Modifier.weight(1f))
                    StatChip("Ansiedad", "%.1f".format(ES, a) + trend(a, pa, false), anxietyColor(a.roundToInt()), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatChip("Días escritos", "${es.size}/7", C.Lavender, Modifier.weight(1f))
                    StatChip("Esp. seguro", "🕊️ ${ss.size}", C.Teal, Modifier.weight(1f))
                    StatChip("Apuntes", "⚡ ${qls.size}", C.Peach, Modifier.weight(1f))
                }
                if (prev.isNotEmpty()) {
                    val msg = when {
                        m - pm >= 0.4 && a <= pa -> "Esta semana ha ido mejor que la anterior. Fíjate en qué ha sido diferente 💜"
                        a - pa >= 1.0 -> "La ansiedad ha subido respecto a la semana pasada. Puede ser buen tema para terapia, y para cuidarte un poco más estos días."
                        m < pm - 0.4 -> "El ánimo ha estado algo más bajo que la semana pasada. Sé amable contigo."
                        else -> "Una semana parecida a la anterior. La constancia también es avance."
                    }
                    GlassCard(tint = C.Lavender) { Text(msg, color = C.Text, fontSize = 15.sp, lineHeight = 22.sp) }
                }
                val best = es.maxByOrNull { it.mood * 10 - it.anxiety }
                val hard = es.maxByOrNull { it.anxiety * 10 - it.mood }
                if (best != null) DayLink("🌟 Tu mejor día", best.date, best.mood, onOpen)
                if (hard != null && hard.date != best?.date && hard.anxiety > 0) DayLink("🌧️ El día más difícil", hard.date, hard.mood, onOpen)

                val ppl = groupStats(es, { it.people }, "person:").take(4)
                if (ppl.isNotEmpty()) {
                    GlassCard {
                        SectionLabel("Con quién has estado")
                        ppl.forEach { p ->
                            Spacer(Modifier.height(8.dp))
                            Row {
                                Text("👤 ${p.name}", color = C.Text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                                Text("${moodOf(p.mood.roundToInt()).emoji} ${p.days}d", color = C.TextDim, fontSize = 14.sp)
                            }
                        }
                    }
                }
                val tr = topCounts(es.map { it.triggers }, 3)
                if (tr.isNotEmpty()) {
                    GlassCard {
                        SectionLabel("Lo que más te ha removido")
                        Spacer(Modifier.height(8.dp))
                        Text(tr.joinToString(" · ") { it.first }, color = C.Text, fontSize = 15.sp)
                    }
                }
                val good = es.flatMap { it.gratitude }.filter { it.isNotBlank() }.take(5)
                if (good.isNotEmpty()) {
                    GlassCard(tint = C.Gold) {
                        SectionLabel("Cosas buenas de la semana")
                        good.forEach {
                            Spacer(Modifier.height(6.dp))
                            Text("✨ $it", color = C.Text, fontSize = 15.sp)
                        }
                    }
                }
                val ins = insights(Store.entries.filter { inRange(it.date, to.minusDays(29), to) }, Store.sessions.toList(), Store.quickLogs.toList()).take(3)
                if (ins.isNotEmpty()) {
                    GlassCard(tint = C.Teal) {
                        SectionLabel("Patrones (últimos 30 días)")
                        ins.forEach {
                            Spacer(Modifier.height(8.dp))
                            Text(it, color = C.Text, fontSize = 14.sp, lineHeight = 20.sp)
                        }
                    }
                }
                if (tasksDone > 0) Label("✅ Llevas $tasksDone ${if (tasksDone == 1) "tarea de terapia completada" else "tareas de terapia completadas"}.", color = C.Gold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun trend(now: Double, prev: Double, higherIsBetter: Boolean): String {
    if (prev.isNaN()) return ""
    val d = now - prev
    if (kotlin.math.abs(d) < 0.3) return " ="
    val up = d > 0
    return if (up) " ↑" else " ↓"
}

@Composable
private fun DayLink(label: String, date: String, mood: Int, onOpen: (String) -> Unit) {
    GlassCard(Modifier.fillMaxWidth(), onClick = { onOpen(date) }, padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Label(label)
                Text(fmtLong(LocalDate.parse(date)), color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            Text(moodOf(mood).emoji, fontSize = 28.sp)
        }
    }
}

// ------------------------------------------------------------------
// Bloqueo
// ------------------------------------------------------------------
fun biometricAvailable(ctx: Context): Boolean {
    if (Build.VERSION.SDK_INT < 30) return false
    return runCatching {
        ctx.getSystemService(BiometricManager::class.java)
            .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
    }.getOrDefault(false)
}

fun askBiometric(ctx: Context, onOk: () -> Unit) {
    if (Build.VERSION.SDK_INT < 30) return
    runCatching {
        val prompt = BiometricPrompt.Builder(ctx)
            .setTitle("Desbloquear Calma")
            .setSubtitle("Tu diario es solo tuyo")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            .setNegativeButton("Usar PIN", ctx.mainExecutor) { _, _ -> }
            .build()
        prompt.authenticate(CancellationSignal(), ctx.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                onOk()
            }
        })
    }
}

@Composable
fun LockScreen(prefs: Prefs, onUnlock: () -> Unit) {
    val ctx = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    val bio = remember { prefs.bioOn && biometricAvailable(ctx) }
    LaunchedEffect(Unit) { if (bio) askBiometric(ctx, onUnlock) }

    fun press(d: String) {
        error = false
        if (pin.length < 6) pin += d
        if (pin.length >= 4 && prefs.checkPin(pin)) onUnlock()
        else if (pin.length == 6) {
            error = true; pin = ""
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("🌙", fontSize = 52.sp)
        Spacer(Modifier.height(10.dp))
        Title("Calma", textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Label(if (error) "PIN incorrecto, prueba otra vez" else "Introduce tu PIN", color = if (error) C.Peach else C.TextDim)
        Spacer(Modifier.height(22.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(maxOf(4, pin.length)) { i ->
                Box(
                    Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(if (i < pin.length) C.Lavender else Color.White.copy(alpha = 0.12f))
                )
            }
        }
        Spacer(Modifier.height(30.dp))
        val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf(if (bio) "👆" else "", "0", "⌫"))
        rows.forEach { r ->
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                r.forEach { k ->
                    Box(
                        Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(if (k.isEmpty()) Color.Transparent else Color.White.copy(alpha = 0.07f))
                            .then(if (k.isEmpty()) Modifier else Modifier.border(1.dp, Color.White.copy(alpha = 0.1f), CircleShape))
                            .clickable(enabled = k.isNotEmpty()) {
                                when (k) {
                                    "⌫" -> pin = pin.dropLast(1)
                                    "👆" -> askBiometric(ctx, onUnlock)
                                    else -> press(k)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) { Text(k, color = C.Text, fontSize = 26.sp) }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

/** Registro del pensamiento que acompañó a la ansiedad (lo que pidió tu psicóloga). */
@Composable
fun ThoughtBlock(thought: String, onThought: (String) -> Unit, belief: Float, onBelief: (Float) -> Unit, now: Boolean) {
    GlassCard(Modifier.fillMaxWidth(), tint = C.Lavender, padding = 16.dp) {
        Text(
            if (now) "💭 ¿Qué pensamiento has tenido?" else "💭 ¿Qué pensamiento tuviste en ese momento?",
            color = C.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(4.dp))
        Label("Escríbelo tal cual te pasó por la cabeza, aunque suene exagerado.")
        Spacer(Modifier.height(10.dp))
        CalmaField(thought, onThought, "«Voy a quedar fatal», «No voy a poder», «Algo malo va a pasar»…", minLines = 2)
        if (thought.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (now) "¿Cuánto te lo crees ahora mismo?" else "¿Cuánto te lo creías?",
                    color = C.Text, fontSize = 15.sp, modifier = Modifier.weight(1f)
                )
                Text("${belief.roundToInt()}/10", color = C.Lavender, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
            CalmaSlider(belief, onBelief, 0f..10f, 9, C.Lavender)
        }
    }
}
