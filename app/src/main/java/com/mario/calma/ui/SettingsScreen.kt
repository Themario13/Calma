package com.mario.calma.ui

import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mario.calma.data.CustomReminder
import com.mario.calma.data.Entry
import com.mario.calma.data.Prefs
import com.mario.calma.data.Store
import com.mario.calma.data.inRange
import com.mario.calma.data.topCounts
import com.mario.calma.export.PdfExport
import com.mario.calma.notif.Reminders

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(prefs: Prefs, permTick: Int, askNotifications: () -> Unit, open: (Overlay) -> Unit) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf(prefs.name) }
    var diaryOn by remember { mutableStateOf(prefs.diaryOn) }
    var diaryH by remember { mutableIntStateOf(prefs.diaryHour) }
    var diaryM by remember { mutableIntStateOf(prefs.diaryMin) }
    var safeOn by remember { mutableStateOf(prefs.safeOn) }
    var safeH by remember { mutableIntStateOf(prefs.safeHour) }
    var safeM by remember { mutableIntStateOf(prefs.safeMin) }
    var weeklyOn by remember { mutableStateOf(prefs.weeklyOn) }
    var morningOn by remember { mutableStateOf(prefs.morningOn) }
    var morningH by remember { mutableIntStateOf(prefs.morningHour) }
    var morningM by remember { mutableIntStateOf(prefs.morningMin) }
    var lockOn by remember { mutableStateOf(prefs.lockOn && prefs.pinHash.isNotEmpty()) }
    var bioOn by remember { mutableStateOf(prefs.bioOn) }
    var pinDialog by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<Uri?>(null) }
    val bioAvailable = remember { biometricAvailable(ctx) }

    var resumeTick by remember { mutableIntStateOf(0) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, ev -> if (ev == Lifecycle.Event.ON_RESUME) resumeTick++ }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    val notifOk = remember(permTick, resumeTick) { Reminders.notificationsAllowed(ctx) }
    val exactOk = remember(permTick, resumeTick) { Reminders.canExact(ctx) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val ok = runCatching {
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(Store.exportJson().toByteArray()) }
            }.isSuccess
            toast(ctx, if (ok) "Copia guardada ✅" else "No se pudo guardar la copia")
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingImport = uri
    }

    fun pickTime(h: Int, m: Int, onPick: (Int, Int) -> Unit) {
        TimePickerDialog(ctx, { _, hh, mm -> onPick(hh, mm) }, h, m, true).show()
    }

    fun saveCustom(list: List<CustomReminder>) {
        Store.setReminders(list)
        Reminders.scheduleAll(ctx)
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Title("Ajustes", size = 34)

        if (!notifOk) {
            GlassCard(tint = C.Peach, onClick = {
                if (Build.VERSION.SDK_INT >= 33) askNotifications()
                openNotificationSettings(ctx)
            }) {
                Text("🔔 Activa las notificaciones", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Label("Sin ellas no podré recordarte tu diario ni tu espacio seguro. Toca aquí.")
            }
        }
        if (!exactOk && Build.VERSION.SDK_INT >= 31) {
            GlassCard(tint = C.Peach, onClick = {
                runCatching {
                    ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + ctx.packageName)))
                }
            }) {
                Text("⏰ Permite alarmas exactas", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Label("Para que el aviso llegue a la hora exacta. Toca aquí.")
            }
        }

        // Recordatorios
        GlassCard {
            SectionLabel("Recordatorios")
            Spacer(Modifier.height(12.dp))
            ReminderRow("☀️", "Cómo has dormido (mañana)", morningOn, hhmm(morningH, morningM),
                onToggle = {
                    morningOn = it; prefs.morningOn = it; Reminders.scheduleAll(ctx)
                    if (it && !notifOk) askNotifications()
                },
                onTime = {
                    pickTime(morningH, morningM) { h, m ->
                        morningH = h; morningM = m; prefs.morningHour = h; prefs.morningMin = m; Reminders.scheduleAll(ctx)
                    }
                })
            Spacer(Modifier.height(14.dp))
            ReminderRow("📝", "Diario de la noche", diaryOn, hhmm(diaryH, diaryM),
                onToggle = {
                    diaryOn = it; prefs.diaryOn = it; Reminders.scheduleAll(ctx)
                    if (it && !notifOk) askNotifications()
                },
                onTime = {
                    pickTime(diaryH, diaryM) { h, m ->
                        diaryH = h; diaryM = m; prefs.diaryHour = h; prefs.diaryMin = m; Reminders.scheduleAll(ctx)
                    }
                })
            Spacer(Modifier.height(14.dp))
            ReminderRow("🕊️", "Espacio seguro", safeOn, hhmm(safeH, safeM),
                onToggle = {
                    safeOn = it; prefs.safeOn = it; Reminders.scheduleAll(ctx)
                    if (it && !notifOk) askNotifications()
                },
                onTime = {
                    pickTime(safeH, safeM) { h, m ->
                        safeH = h; safeM = m; prefs.safeHour = h; prefs.safeMin = m; Reminders.scheduleAll(ctx)
                    }
                })
            Spacer(Modifier.height(14.dp))
            ReminderRow("🗓️", "Resumen semanal", weeklyOn, "Dom 20:30",
                onToggle = { weeklyOn = it; prefs.weeklyOn = it; Reminders.scheduleAll(ctx) },
                onTime = {})

            Store.customReminders.sortedBy { it.hour * 60 + it.min }.forEach { r ->
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (r.kind == "mood") "🌤️" else "🤲", fontSize = 20.sp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (r.kind == "mood") "¿Cómo estás ahora? ⇄" else "Momento para tu seña ⇄",
                            color = C.Text, fontSize = 16.sp,
                            modifier = Modifier.clickable {
                                saveCustom(Store.customReminders.map {
                                    if (it.id == r.id) it.copy(kind = if (r.kind == "mood") "sign" else "mood") else it
                                })
                            }
                        )
                        Text(
                            hhmm(r.hour, r.min),
                            color = if (r.on) C.Teal else C.TextDim.copy(alpha = 0.5f),
                            fontSize = 22.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    pickTime(r.hour, r.min) { h, m ->
                                        saveCustom(Store.customReminders.map { if (it.id == r.id) it.copy(hour = h, min = m) else it })
                                    }
                                }
                                .padding(vertical = 2.dp)
                        )
                    }
                    CalmaSwitch(r.on) { on ->
                        saveCustom(Store.customReminders.map { if (it.id == r.id) it.copy(on = on) else it })
                    }
                    Text(
                        "✕", color = C.TextDim, fontSize = 16.sp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { saveCustom(Store.customReminders.filter { it.id != r.id }) }
                            .padding(10.dp)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton("➕ Añadir aviso", Modifier.weight(1f)) {
                    val used = Store.customReminders.map { it.id }.toSet()
                    val id = (0 until 30).firstOrNull { it !in used }
                    if (id != null) {
                        pickTime(17, 0) { h, m ->
                            saveCustom(Store.customReminders + CustomReminder(id, h, m, "sign", true))
                            if (!notifOk) askNotifications()
                        }
                    }
                }
                GhostButton("Probar", Modifier.weight(0.6f)) {
                    if (!notifOk) askNotifications() else Reminders.show(ctx, Reminders.KIND_DIARY)
                }
            }
            Spacer(Modifier.height(10.dp))
            Label(
                "Los avisos extra pueden ser un momento para tu seña o un «¿cómo estás ahora?». Toca el nombre para cambiar el tipo. " +
                    "Si ya has escrito o hecho tu espacio seguro ese día, no te molesto.",
                color = C.TextDim.copy(alpha = 0.7f)
            )
        }

        // Accesos a pantallas
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            GlassCard(Modifier.weight(1f), tint = C.Teal, onClick = { open(Overlay.Routine) }) {
                Text("📅", fontSize = 24.sp)
                Spacer(Modifier.height(8.dp))
                Text("Mi semana", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Label("Psicóloga, crossfit…")
            }
            GlassCard(Modifier.weight(1f), tint = C.Sky, onClick = { open(Overlay.SafePlace) }) {
                Text("🏝️", fontSize = 24.sp)
                Spacer(Modifier.height(8.dp))
                Text("Lugar seguro", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Label("Y tu seña")
            }
        }

        GlassCard {
            SectionLabel("Tu nombre")
            Spacer(Modifier.height(10.dp))
            CalmaField(name, { name = it; prefs.name = it.trim() }, "Tu nombre", singleLine = true)
        }

        // Seguridad
        GlassCard(tint = C.Lavender) {
            SectionLabel("Privacidad y bloqueo")
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🔒", fontSize = 20.sp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Bloquear con PIN", color = C.Text, fontSize = 16.sp)
                    Label("Al abrir la app y tras 30 s fuera")
                }
                CalmaSwitch(lockOn) { on ->
                    if (on) {
                        pinDialog = true
                    } else {
                        lockOn = false; prefs.lockOn = false
                    }
                }
            }
            if (lockOn) {
                if (bioAvailable) {
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("👆", fontSize = 20.sp)
                        Spacer(Modifier.width(10.dp))
                        Text("Desbloquear con huella", color = C.Text, fontSize = 16.sp, modifier = Modifier.weight(1f))
                        CalmaSwitch(bioOn) { bioOn = it; prefs.bioOn = it }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Cambiar PIN", color = C.Lavender, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clickable { pinDialog = true }
                        .padding(vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Label("Todo lo que escribes se guarda solo en tu móvil. No hay cuentas ni servidores.")
        }

        // Para la psicóloga
        GlassCard(tint = C.Gold) {
            SectionLabel("Para tu psicóloga")
            Spacer(Modifier.height(6.dp))
            Label("Un informe en PDF con gráficas, patrones, notas para terapia y el día a día.")
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GradientButton("PDF 14 días", Modifier.weight(1f), colors = listOf(C.Gold, C.Peach)) {
                    runCatching { PdfExport.shareReport(ctx, 14, prefs.name) }.onFailure { toast(ctx, "No se pudo crear el PDF") }
                }
                GradientButton("PDF 1 mes", Modifier.weight(1f), colors = listOf(C.Gold, C.Peach)) {
                    runCatching { PdfExport.shareReport(ctx, 31, prefs.name) }.onFailure { toast(ctx, "No se pudo crear el PDF") }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "O compartir como texto →", color = C.Gold, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clickable { share(ctx, buildExport(14)) }
                    .padding(vertical = 4.dp)
            )
        }

        // Copia de seguridad
        GlassCard {
            SectionLabel("Copia de seguridad")
            Spacer(Modifier.height(6.dp))
            Label("Guarda tus datos en un archivo (por ejemplo en Google Drive) para no perderlos si cambias de móvil.")
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton("Guardar copia", Modifier.weight(1f)) {
                    runCatching { exportLauncher.launch("Calma-copia-${Store.diaryDate()}.json") }
                }
                GhostButton("Restaurar", Modifier.weight(1f)) {
                    runCatching { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                }
            }
        }

        // Palabras aprendidas
        val learned = remember(Store.revision) { com.mario.calma.data.Analyzer.learnedAll() }
        GlassCard(tint = C.Lavender) {
            SectionLabel("🧠 Lo que voy aprendiendo")
            Spacer(Modifier.height(6.dp))
            if (learned.isEmpty()) {
                Label("Cuando uses las mismas palabras varios días al marcar algo (por ejemplo «box» y Deporte), lo aprenderé y lo marcaré solo.")
            } else {
                Label("Palabras tuyas que ya reconozco:")
                learned.forEach { l ->
                    Spacer(Modifier.height(6.dp))
                    val cat = when (l.cat) {
                        "act" -> "actividad"
                        "emo" -> "emoción"
                        "place" -> "lugar"
                        "trig" -> "causa de ansiedad"
                        else -> "cuerpo"
                    }
                    Text("«${l.word}» → ${l.label} ($cat, ${l.times} veces)", color = C.Text, fontSize = 14.sp)
                }
            }
        }

        // Lo aprendido
        if (Store.knownPeople.isNotEmpty() || Store.knownPlaces.isNotEmpty()) {
            GlassCard {
                SectionLabel("Lo que he aprendido de tus días")
                Spacer(Modifier.height(6.dp))
                Label("Personas y lugares que reconozco al leer tu diario. Toca para olvidar.")
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Store.knownPeople.toList().forEach { p -> Pill("👤 $p  ✕", false) { Store.forget(p) } }
                    Store.knownPlaces.toList().forEach { p -> Pill("📍 $p  ✕", false) { Store.forget(p) } }
                }
            }
        }

        GlassCard {
            SectionLabel("Si los avisos no llegan")
            Spacer(Modifier.height(8.dp))
            Label("En algunos móviles (Xiaomi, Huawei, Samsung…) el ahorro de batería bloquea los avisos. Desactiva la optimización de batería para Calma.")
            Spacer(Modifier.height(10.dp))
            Text(
                "Abrir ajustes de batería →",
                color = C.Lavender, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { runCatching { ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) } }
                    .padding(vertical = 4.dp)
            )
            Spacer(Modifier.height(10.dp))
            Label("Widget: mantén pulsado el escritorio → Widgets → Calma.", color = C.TextDim.copy(alpha = 0.8f))
        }
        Text(
            "Calma acompaña tu terapia, no la sustituye. 💜",
            color = C.TextDim.copy(alpha = 0.6f), fontSize = 12.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }

    if (pinDialog) {
        PinDialog(
            onDismiss = { pinDialog = false },
            onSet = { pin ->
                prefs.setPin(pin); prefs.lockOn = true; lockOn = true; pinDialog = false
                toast(ctx, "PIN guardado 🔒")
            }
        )
    }

    val imp = pendingImport
    if (imp != null) {
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("¿Restaurar copia?") },
            text = { Text("Se reemplazarán los datos actuales por los de la copia.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingImport = null
                    val r = runCatching {
                        val text = ctx.contentResolver.openInputStream(imp)?.bufferedReader()?.use { it.readText() } ?: ""
                        Store.importJson(text)
                    }
                    toast(ctx, r.fold({ "Restauradas $it entradas ✅" }, { "Ese archivo no es una copia válida" }))
                    Reminders.scheduleAll(ctx)
                }) { Text("Restaurar") }
            },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text("Cancelar") } },
            containerColor = C.Bg2,
        )
    }
}

@Composable
private fun PinDialog(onDismiss: () -> Unit, onSet: (String) -> Unit) {
    var p1 by remember { mutableStateOf("") }
    var p2 by remember { mutableStateOf("") }
    val valid = p1.length in 4..6 && p1 == p2
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Elige un PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("De 4 a 6 números.", color = C.TextDim)
                PinField(p1, "PIN") { p1 = it }
                PinField(p2, "Repite el PIN") { p2 = it }
                if (p2.length >= 4 && p1 != p2) Text("No coinciden", color = C.Peach, fontSize = 13.sp)
            }
        },
        confirmButton = { TextButton(onClick = { onSet(p1) }, enabled = valid) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
        containerColor = C.Bg2,
    )
}

@Composable
private fun PinField(value: String, label: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> onChange(v.filter { it.isDigit() }.take(6)) },
        label = { Text(label) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = C.Lavender,
            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
            focusedTextColor = C.Text,
            unfocusedTextColor = C.Text,
        )
    )
}

@Composable
fun CalmaSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    Switch(
        checked = checked, onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = C.Ink, checkedTrackColor = C.Lavender,
            uncheckedThumbColor = C.TextDim, uncheckedTrackColor = Color.White.copy(alpha = 0.08f),
            uncheckedBorderColor = Color.White.copy(alpha = 0.2f)
        )
    )
}

@Composable
private fun ReminderRow(
    emoji: String,
    label: String,
    on: Boolean,
    time: String,
    onToggle: (Boolean) -> Unit,
    onTime: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(emoji, fontSize = 20.sp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = C.Text, fontSize = 16.sp)
            Text(
                time,
                color = if (on) C.Teal else C.TextDim.copy(alpha = 0.5f),
                fontSize = 22.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = on, onClick = onTime)
                    .padding(vertical = 2.dp)
            )
        }
        CalmaSwitch(on, onToggle)
    }
}

fun toast(ctx: Context, msg: String) {
    Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
}

private fun openNotificationSettings(ctx: Context) {
    runCatching {
        ctx.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
        )
    }
}

fun share(ctx: Context, text: String) {
    val i = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_SUBJECT, "Resumen de mi diario emocional")
        .putExtra(Intent.EXTRA_TEXT, text)
    ctx.startActivity(Intent.createChooser(i, "Compartir resumen"))
}

fun buildExport(days: Int): String {
    val to = Store.diaryDate()
    val from = to.minusDays(days - 1L)
    val es = Store.entries.filter { !it.localDate.isBefore(from) }.sortedBy { it.date }
    val ss = Store.sessions.filter { inRange(it.date, from, to) }
    val sb = StringBuilder()
    sb.appendLine("🌙 RESUMEN DE MI DIARIO EMOCIONAL")
    sb.appendLine("Del ${fmtShort(from)} al ${fmtShort(to)}")
    sb.appendLine()
    if (es.isEmpty()) {
        sb.appendLine("No hay entradas en este periodo.")
        return sb.toString()
    }
    val avgMood = es.map { it.mood }.average()
    val avgAnx = es.map { it.anxiety }.average()
    sb.appendLine("• Días registrados: ${es.size} de $days")
    sb.appendLine("• Ánimo medio: ${"%.1f".format(ES, avgMood)}/5")
    sb.appendLine("• Ansiedad media: ${"%.1f".format(ES, avgAnx)}/10 (días con ansiedad ≥5: ${es.count { it.anxiety >= 5 }})")
    sb.appendLine("• Sesiones de espacio seguro: ${ss.size}")
    val topEm = topCounts(es.map { it.emotions }, 5)
    if (topEm.isNotEmpty()) sb.appendLine("• Emociones frecuentes: " + topEm.joinToString(", ") { "${it.first} (${it.second})" })
    val topTr = topCounts(es.map { it.triggers }, 5)
    if (topTr.isNotEmpty()) sb.appendLine("• Desencadenantes: " + topTr.joinToString(", ") { "${it.first} (${it.second})" })
    val topP = topCounts(es.map { it.people }, 5)
    if (topP.isNotEmpty()) sb.appendLine("• Personas: " + topP.joinToString(", ") { "${it.first} (${it.second})" })

    val notes = es.filter { it.therapyNote.isNotBlank() }
    if (notes.isNotEmpty()) {
        sb.appendLine()
        sb.appendLine("📌 PARA HABLAR EN TERAPIA")
        notes.forEach { sb.appendLine("– ${fmtShort(it.localDate)}: ${it.therapyNote}") }
    }
    sb.appendLine()
    sb.appendLine("──────── DÍA A DÍA ────────")
    es.forEach { e -> sb.append(entryText(e)) }
    return sb.toString()
}

private fun entryText(e: Entry): String {
    val m = moodOf(e.mood)
    val sb = StringBuilder()
    sb.appendLine()
    sb.appendLine("${m.emoji} ${fmtLong(e.localDate)}")
    sb.appendLine("Ánimo: ${m.label} · Ansiedad: ${e.anxiety}/10 · Sueño: ${e.sleep} h" + (if (e.sleepQuality > 0) " (${sleepQualities[e.sleepQuality - 1].third.lowercase()})" else "") + " · Energía: ${e.energy}/5")
    if (e.sleepNotes.isNotEmpty()) sb.appendLine("La noche: ${e.sleepNotes.joinToString(", ")}")
    if (e.emotions.isNotEmpty()) sb.appendLine("Emociones: ${e.emotions.joinToString(", ")}")
    if (e.anxiety > 0) {
        if (e.anxietyWhen.isNotEmpty()) sb.appendLine("Ansiedad – cuándo: ${e.anxietyWhen.joinToString(", ")}")
        if (e.anxietyThought.isNotBlank()) sb.appendLine("Ansiedad – pensamiento: «${e.anxietyThought}»" + (if (e.thoughtBelief >= 0) " (me lo creía ${e.thoughtBelief}/10)" else ""))
        if (e.anxietyDoing.isNotBlank()) sb.appendLine("Ansiedad – qué hacía: ${e.anxietyDoing}")
        if (e.triggers.isNotEmpty()) sb.appendLine("Ansiedad – desencadenantes: ${e.triggers.joinToString(", ")}")
        if (e.coping.isNotEmpty() || e.copingText.isNotBlank()) {
            sb.appendLine("Ansiedad – qué hice: ${(e.coping + listOfNotNull(e.copingText.ifBlank { null })).joinToString(" · ")}")
        }
    }
    if (e.body.isNotEmpty()) sb.appendLine("Cuerpo: ${e.body.joinToString(", ")}")
    if (e.events.isNotEmpty()) sb.appendLine("Hoy he tenido: ${e.events.joinToString(", ")}")
    if (e.dayText.isNotBlank()) sb.appendLine("Mi día: ${e.dayText}")
    if (e.people.isNotEmpty()) sb.appendLine("Personas: ${e.people.joinToString(", ")}")
    if (e.noticed.isNotBlank()) sb.appendLine("He notado: ${e.noticed}")
    e.qas.forEach { qa ->
        val r = when (qa.rating) {
            1 -> " (mal)"
            2 -> " (normal)"
            3 -> " (bien)"
            else -> ""
        }
        sb.appendLine("${qa.q} → ${qa.a}$r")
    }
    if (e.therapyWork.isNotBlank()) sb.appendLine("Trabajado en terapia: ${e.therapyWork}")
    if (e.gratitude.isNotEmpty()) sb.appendLine("Lo bueno: ${e.gratitude.joinToString(" · ")}")
    if (e.selfCare.isNotBlank()) sb.appendLine("Por mí: ${e.selfCare}")
    if (e.safeSpace || Store.safeDoneOn(e.date)) sb.appendLine("🕊️ Espacio seguro: sí")
    return sb.toString()
}
