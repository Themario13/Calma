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
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

object Reminders {
    const val KIND_DIARY = "diary"
    const val KIND_SAFE = "safe"
    private const val CH_DIARY = "diario"
    private const val CH_SAFE = "espacio_seguro"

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
        val p = Prefs(ctx)
        schedule(ctx, KIND_DIARY, p.diaryOn, p.diaryHour, p.diaryMin)
        schedule(ctx, KIND_SAFE, p.safeOn, p.safeHour, p.safeMin)
    }

    private fun pending(ctx: Context, kind: String): PendingIntent {
        val i = Intent(ctx, ReminderReceiver::class.java)
            .setAction("com.mario.calma.REMIND.$kind")
            .putExtra("kind", kind)
        val code = if (kind == KIND_DIARY) 101 else 102
        return PendingIntent.getBroadcast(
            ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    @SuppressLint("MissingPermission")
    private fun schedule(ctx: Context, kind: String, on: Boolean, hour: Int, min: Int) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = pending(ctx, kind)
        am.cancel(pi)
        if (!on) return
        val now = LocalDateTime.now()
        var t = LocalDate.now().atTime(hour, min)
        if (!t.isAfter(now.plusSeconds(5))) t = t.plusDays(1)
        val ms = t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        try {
            if (canExact(ctx)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
        }
    }

    private val diaryTexts = listOf(
        "Tu momento del día 🌙" to "¿Cómo te has sentido hoy? Tómate unos minutos para escribirlo.",
        "Cierra el día con calma ✨" to "Cuéntale a tu diario qué ha pasado hoy y qué has notado.",
        "Un ratito para ti 💜" to "Escribir lo que sientes ayuda a entenderlo. Tu diario te espera.",
        "¿Qué tal ha ido hoy? 🌌" to "Ánimo, ansiedad, lo bueno del día… todo cuenta.",
    )
    private val safeTexts = listOf(
        "Vuelve a tu espacio seguro 🕊️" to "Cinco minutos, tu seña y tu respiración. Te está esperando.",
        "Pausa para ti 🌿" to "Haz tu seña con las manos y regresa a tu lugar seguro.",
        "Tu refugio te espera 🌙" to "Unos minutos de calma antes de cerrar el día.",
    )

    @SuppressLint("MissingPermission")
    fun show(ctx: Context, kind: String) {
        if (!notificationsAllowed(ctx)) return
        val name = Prefs(ctx).name.trim()
        val (title, text) = (if (kind == KIND_DIARY) diaryTexts else safeTexts).random()
        val fullText = if (name.isNotEmpty()) "$name, ${text.replaceFirstChar { it.lowercase() }}" else text
        val open = Intent(ctx, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra("open", kind)
        val contentPi = PendingIntent.getActivity(
            ctx, if (kind == KIND_DIARY) 201 else 202, open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(ctx, if (kind == KIND_DIARY) CH_DIARY else CH_SAFE)
            .setSmallIcon(R.drawable.ic_notif)
            .setColor(0xFFB4A0FF.toInt())
            .setContentTitle(title)
            .setContentText(fullText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(fullText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(contentPi)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(ctx).notify(if (kind == KIND_DIARY) 1 else 2, n)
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
