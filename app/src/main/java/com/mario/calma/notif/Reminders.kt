package com.mario.calma.notif

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.mario.calma.MainActivity
import com.mario.calma.R
import com.mario.calma.data.Prefs
import com.mario.calma.data.Store
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

object Reminders {
    const val KIND_DIARY = "diary"
    const val KIND_SAFE = "safe"
    const val KIND_WEEKLY = "weekly"
    const val KIND_MORNING = "morning"
    const val KIND_SIGN = "sign"
    const val KIND_MOOD = "mood"
    const val OPEN_QUICK = "quick"
    const val OPEN_SOS = "sos"

    private const val CH_DIARY = "diario"
    private const val CH_SAFE = "espacio_seguro"
    private const val CH_OTHER = "otros"
    private const val MAX_CUSTOM = 30

    fun createChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_DIARY, "Diario de la noche", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Recordatorio para escribir cómo ha ido tu día"
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_SAFE, "Espacio seguro", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Recordatorio para tus minutos en tu espacio seguro"
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_OTHER, "Recordatorios extra y resumen", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Momentos para tu seña, cómo estás ahora y resumen semanal"
            }
        )
    }

    fun canExact(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < 31) return true
        return ctx.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    }

    fun notificationsAllowed(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < 33) return NotificationManagerCompat.from(ctx).areNotificationsEnabled()
        return ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun scheduleAll(ctx: Context) {
        Store.init(ctx)
        val p = Prefs(ctx)
        val now = LocalDateTime.now()
        schedule(ctx, pending(ctx, KIND_DIARY, 101), p.diaryOn, nextDaily(now, p.diaryHour, p.diaryMin))
        schedule(ctx, pending(ctx, KIND_SAFE, 102), p.safeOn, nextDaily(now, p.safeHour, p.safeMin))
        schedule(ctx, pending(ctx, KIND_WEEKLY, 103), p.weeklyOn, nextSunday(now, 20, 30))
        schedule(ctx, pending(ctx, KIND_MORNING, 104), p.morningOn, nextDaily(now, p.morningHour, p.morningMin))
        val byId = Store.customReminders.associateBy { it.id }
        for (i in 0 until MAX_CUSTOM) {
            val r = byId[i]
            val kind = r?.kind ?: KIND_SIGN
            val pi = pending(ctx, kind, 1000 + i, i)
            if (r == null) {
                ctx.getSystemService(AlarmManager::class.java).cancel(pi)
            } else {
                schedule(ctx, pi, r.on, nextDaily(now, r.hour, r.min))
            }
        }
    }

    private fun nextDaily(now: LocalDateTime, h: Int, m: Int): LocalDateTime {
        var t = now.toLocalDate().atTime(h, m)
        if (!t.isAfter(now.plusSeconds(5))) t = t.plusDays(1)
        return t
    }

    private fun nextSunday(now: LocalDateTime, h: Int, m: Int): LocalDateTime {
        var t = now.toLocalDate().with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)).atTime(h, m)
        if (!t.isAfter(now.plusSeconds(5))) t = t.plusWeeks(1)
        return t
    }

    private fun pending(ctx: Context, kind: String, code: Int, customId: Int = -1): PendingIntent {
        val i = Intent(ctx, ReminderReceiver::class.java)
            .setAction("com.mario.calma.REMIND.$code")
            .putExtra("kind", kind)
            .putExtra("customId", customId)
        return PendingIntent.getBroadcast(
            ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    @SuppressLint("MissingPermission")
    private fun schedule(ctx: Context, pi: PendingIntent, on: Boolean, at: LocalDateTime) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        am.cancel(pi)
        if (!on) return
        val ms = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        try {
            if (canExact(ctx)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
        }
    }

    private val texts = mapOf(
        KIND_DIARY to listOf(
            "Tu momento del día 🌙" to "¿Cómo te has sentido hoy? Tómate unos minutos para escribirlo.",
            "Cierra el día con calma ✨" to "Cuéntale a tu diario qué ha pasado hoy y qué has notado.",
            "Un ratito para ti 💜" to "Escribir lo que sientes ayuda a entenderlo. Tu diario te espera.",
            "¿Qué tal ha ido hoy? 🌌" to "Ánimo, ansiedad, lo bueno del día… todo cuenta.",
        ),
        KIND_SAFE to listOf(
            "Vuelve a tu espacio seguro 🕊️" to "Cinco minutos, tu seña y tu respiración. Te está esperando.",
            "Pausa para ti 🌿" to "Haz tu seña con las manos y regresa a tu lugar seguro.",
            "Tu refugio te espera 🌙" to "Unos minutos de calma antes de cerrar el día.",
        ),
        KIND_SIGN to listOf(
            "Un momento para tu seña 🤲" to "Aunque sea un minuto: haz tu seña, respira y vuelve a tu lugar seguro.",
            "Pausa de un minuto 🌿" to "Suelta los hombros, haz tu seña y respira tres veces.",
        ),
        KIND_MOOD to listOf(
            "¿Cómo estás ahora? 🌤️" to "Apunta en 10 segundos cómo te sientes en este momento.",
            "Chequeo rápido 💭" to "¿Hay algo de ansiedad ahora mismo? Regístralo en un toque.",
        ),
        KIND_MORNING to listOf(
            "Buenos días ☀️" to "¿Cómo has dormido? Apúntalo ahora, que luego se olvida.",
            "¿Qué tal la noche? 🌅" to "10 segundos: horas de sueño y cómo has descansado.",
        ),
        KIND_WEEKLY to listOf(
            "Tu resumen de la semana ✨" to "Mira cómo ha ido tu semana y qué patrones aparecen.",
        ),
    )

    /** Quita los avisos de cosas que ya has hecho (diario escrito, espacio seguro hecho, sueño apuntado…). */
    fun clearDone(ctx: Context) {
        runCatching {
            val nm = ctx.getSystemService(NotificationManager::class.java)
            nm.activeNotifications.forEach { sbn ->
                val posted = java.time.Instant.ofEpochMilli(sbn.postTime).atZone(ZoneId.systemDefault()).toLocalDateTime()
                val d = Store.diaryDate(posted).toString()
                val done = when (sbn.id) {
                    1 -> Store.entryFor(d) != null
                    2, 4 -> Store.safeDoneOn(d)
                    5 -> Store.quickLogs.any { it.timestamp >= sbn.postTime } || Store.entryFor(d) != null
                    6 -> Store.morningFor(d) != null
                    else -> false
                }
                if (done) nm.cancel(sbn.id)
            }
        }
    }

    fun cancel(ctx: Context, id: Int) {
        runCatching { NotificationManagerCompat.from(ctx).cancel(id) }
    }

    @SuppressLint("MissingPermission")
    fun show(ctx: Context, kind: String) {
        if (!notificationsAllowed(ctx)) return
        val name = Prefs(ctx).name.trim()
        val (title, text) = (texts[kind] ?: texts.getValue(KIND_DIARY)).random()
        val fullText = if (name.isNotEmpty() && kind != KIND_WEEKLY) "$name, ${text.replaceFirstChar { it.lowercase() }}" else text
        val open = when (kind) {
            KIND_MOOD -> OPEN_QUICK
            else -> kind
        }
        val intent = Intent(ctx, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra("open", open)
        val notifId = when (kind) {
            KIND_DIARY -> 1; KIND_SAFE -> 2; KIND_WEEKLY -> 3; KIND_SIGN -> 4; KIND_MORNING -> 6; else -> 5
        }
        val contentPi = PendingIntent.getActivity(
            ctx, 200 + notifId, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val channel = when (kind) {
            KIND_DIARY -> CH_DIARY; KIND_SAFE -> CH_SAFE; else -> CH_OTHER
        }
        val n = NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(R.drawable.ic_notif)
            .setColor(0xFFB4A0FF.toInt())
            .setContentTitle(title)
            .setContentText(fullText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(fullText))
            .setPriority(if (channel == CH_OTHER) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(contentPi)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(ctx).notify(notifId, n)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = intent.getStringExtra("kind") ?: return
        Store.init(context)
        Reminders.createChannels(context)
        val today = Store.diaryDate().toString()
        val skip = when (kind) {
            Reminders.KIND_DIARY -> Store.entryFor(today) != null
            Reminders.KIND_SAFE -> Store.safeDoneOn(today)
            Reminders.KIND_MORNING -> Store.morningFor(today) != null
            Reminders.KIND_WEEKLY -> Store.entries.none { !it.localDate.isBefore(LocalDate.now().minusDays(7)) }
            else -> false
        }
        if (!skip) Reminders.show(context, kind)
        Reminders.scheduleAll(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminders.createChannels(context)
        Reminders.scheduleAll(context)
    }
}
