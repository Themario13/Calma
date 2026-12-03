package com.mario.calma.ui

import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.mario.calma.data.Entry
import com.mario.calma.data.Prefs
import com.mario.calma.data.Store
import com.mario.calma.notif.Reminders

@Composable
fun SettingsScreen(prefs: Prefs, permTick: Int, askNotifications: () -> Unit) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf(prefs.name) }
    var sign by remember { mutableStateOf(prefs.sign) }
    var diaryOn by remember { mutableStateOf(prefs.diaryOn) }
    var diaryH by remember { mutableIntStateOf(prefs.diaryHour) }
    var diaryM by remember { mutableIntStateOf(prefs.diaryMin) }
    var safeOn by remember { mutableStateOf(prefs.safeOn) }
    var safeH by remember { mutableIntStateOf(prefs.safeHour) }
    var safeM by remember { mutableIntStateOf(prefs.safeMin) }

    var resumeTick by remember { mutableIntStateOf(0) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, ev -> if (ev == Lifecycle.Event.ON_RESUME) resumeTick++ }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    val notifOk = remember(permTick, resumeTick) { Reminders.notificationsAllowed(ctx) }
    val exactOk = remember(permTick, resumeTick) { Reminders.canExact(ctx) }

    fun pickTime(h: Int, m: Int, onPick: (Int, Int) -> Unit) {
        TimePickerDialog(ctx, { _, hh, mm -> onPick(hh, mm) }, h, m, true).show()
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
                    ctx.startActivity(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + ctx.packageName))
                    )
                }
            }) {
                Text("⏰ Permite alarmas exactas", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Label("Para que el aviso llegue a la hora exacta. Toca aquí.")
            }
        }

        GlassCard {
            SectionLabel("Recordatorios")
            Spacer(Modifier.height(12.dp))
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
            Spacer(Modifier.height(12.dp))
            Label("Si ya has escrito o hecho tu espacio seguro ese día, no te molestaré con el aviso.", color = C.TextDim.copy(alpha = 0.7f))
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton("Probar aviso", Modifier.weight(1f)) {
                    if (!notifOk) askNotifications() else Reminders.show(ctx, Reminders.KIND_DIARY)
                }
            }
        }

        GlassCard {
            SectionLabel("Tu nombre")
            Spacer(Modifier.height(10.dp))
            CalmaField(name, { name = it; prefs.name = it.trim() }, "Tu nombre", singleLine = true)
        }

        GlassCard(tint = C.Teal) {
            SectionLabel("Tu seña")
            Spacer(Modifier.height(6.dp))
            Label("Descríbela para que te la recuerde en cada sesión de espacio seguro.")
            Spacer(Modifier.height(10.dp))
            CalmaField(sign, { sign = it; prefs.sign = it.trim() }, "Ej.: junto las yemas del pulgar y el índice…", minLines = 2)
        }

        GlassCard(tint = C.Gold) {
            SectionLabel("Para tu psicóloga")
            Spacer(Modifier.height(6.dp))
            Label("Comparte un resumen de tu diario (por WhatsApp, email…) para llevarlo a la sesión.")
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton("Últimos 14 días", Modifier.weight(1f)) { share(ctx, buildExport(14)) }
                GhostButton("Último mes", Modifier.weight(1f)) { share(ctx, buildExport(31)) }
            }
        }

        GlassCard {
            SectionLabel("Privacidad")
            Spacer(Modifier.height(8.dp))
            Label("Todo lo que escribes se guarda solo en tu móvil. No hay cuentas ni servidores.")
            Spacer(Modifier.height(12.dp))
            SectionLabel("Si los avisos no llegan")
            Spacer(Modifier.height(8.dp))
            Label("En algunos móviles (Xiaomi, Huawei, Samsung…) el ahorro de batería bloquea los avisos. Desactiva la optimización de batería para Calma.")
            Spacer(Modifier.height(10.dp))
            Text(
                "Abrir ajustes de batería →",
                color = C.Lavender, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        runCatching { ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
                    }
                    .padding(vertical = 4.dp)
            )
        }
        Text(
            "Calma acompaña tu terapia, no la sustituye. 💜",
            color = C.TextDim.copy(alpha = 0.6f), fontSize = 12.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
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
        Switch(
            checked = on, onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = C.Ink, checkedTrackColor = C.Lavender,
                uncheckedThumbColor = C.TextDim, uncheckedTrackColor = Color.White.copy(alpha = 0.08f),
                uncheckedBorderColor = Color.White.copy(alpha = 0.2f)
            )
        )
    }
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
    val ss = Store.sessions.filter { s -> runCatching { !java.time.LocalDate.parse(s.date).isBefore(from) }.getOrDefault(false) }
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
    val topBody = topCounts(es.map { it.body }, 5)
    if (topBody.isNotEmpty()) sb.appendLine("• En el cuerpo: " + topBody.joinToString(", ") { "${it.first} (${it.second})" })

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
    sb.appendLine("Ánimo: ${m.label} · Ansiedad: ${e.anxiety}/10 · Sueño: ${e.sleep} h · Energía: ${e.energy}/5")
    if (e.emotions.isNotEmpty()) sb.appendLine("Emociones: ${e.emotions.joinToString(", ")}")
    if (e.anxiety > 0) {
        if (e.anxietyWhen.isNotEmpty()) sb.appendLine("Ansiedad – cuándo: ${e.anxietyWhen.joinToString(", ")}")
        if (e.anxietyDoing.isNotBlank()) sb.appendLine("Ansiedad – qué hacía/pensaba: ${e.anxietyDoing}")
        if (e.triggers.isNotEmpty()) sb.appendLine("Ansiedad – desencadenantes: ${e.triggers.joinToString(", ")}")
        if (e.coping.isNotEmpty() || e.copingText.isNotBlank()) {
            sb.appendLine("Ansiedad – qué hice: ${(e.coping + listOfNotNull(e.copingText.ifBlank { null })).joinToString(" · ")}")
        }
    }
    if (e.body.isNotEmpty()) sb.appendLine("Cuerpo: ${e.body.joinToString(", ")}")
    if (e.dayText.isNotBlank()) sb.appendLine("Mi día: ${e.dayText}")
    if (e.activities.isNotEmpty()) sb.appendLine("Actividades: ${e.activities.joinToString(", ")}")
    if (e.noticed.isNotBlank()) sb.appendLine("He notado: ${e.noticed}")
    if (e.gratitude.isNotEmpty()) sb.appendLine("Lo bueno: ${e.gratitude.joinToString(" · ")}")
    if (e.selfCare.isNotBlank()) sb.appendLine("Por mí: ${e.selfCare}")
    if (e.safeSpace || Store.safeDoneOn(e.date)) sb.appendLine("🕊️ Espacio seguro: sí")
    return sb.toString()
}
