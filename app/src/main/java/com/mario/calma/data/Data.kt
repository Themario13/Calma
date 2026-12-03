package com.mario.calma.data

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime

data class Entry(
    val date: String,
    val updatedAt: Long,
    val mood: Int,
    val emotions: List<String>,
    val anxiety: Int,
    val anxietyWhen: List<String>,
    val anxietyDoing: String,
    val triggers: List<String>,
    val body: List<String>,
    val coping: List<String>,
    val copingText: String,
    val dayText: String,
    val activities: List<String>,
    val noticed: String,
    val sleep: Float,
    val energy: Int,
    val safeSpace: Boolean,
    val gratitude: List<String>,
    val selfCare: String,
    val therapyNote: String,
) {
    val localDate: LocalDate get() = LocalDate.parse(date)

    fun toJson(): JSONObject = JSONObject().apply {
        put("date", date)
        put("updatedAt", updatedAt)
        put("mood", mood)
        put("emotions", JSONArray(emotions))
        put("anxiety", anxiety)
        put("anxietyWhen", JSONArray(anxietyWhen))
        put("anxietyDoing", anxietyDoing)
        put("triggers", JSONArray(triggers))
        put("body", JSONArray(body))
        put("coping", JSONArray(coping))
        put("copingText", copingText)
        put("dayText", dayText)
        put("activities", JSONArray(activities))
        put("noticed", noticed)
        put("sleep", sleep.toDouble())
        put("energy", energy)
        put("safeSpace", safeSpace)
        put("gratitude", JSONArray(gratitude))
        put("selfCare", selfCare)
        put("therapyNote", therapyNote)
    }

    companion object {
        private fun JSONObject.strList(key: String): List<String> {
            val arr = optJSONArray(key) ?: return emptyList()
            return (0 until arr.length()).map { arr.optString(it) }
        }

        fun fromJson(o: JSONObject) = Entry(
            date = o.getString("date"),
            updatedAt = o.optLong("updatedAt"),
            mood = o.optInt("mood", 3),
            emotions = o.strList("emotions"),
            anxiety = o.optInt("anxiety", 0),
            anxietyWhen = o.strList("anxietyWhen"),
            anxietyDoing = o.optString("anxietyDoing"),
            triggers = o.strList("triggers"),
            body = o.strList("body"),
            coping = o.strList("coping"),
            copingText = o.optString("copingText"),
            dayText = o.optString("dayText"),
            activities = o.strList("activities"),
            noticed = o.optString("noticed"),
            sleep = o.optDouble("sleep", 7.0).toFloat(),
            energy = o.optInt("energy", 3),
            safeSpace = o.optBoolean("safeSpace"),
            gratitude = o.strList("gratitude"),
            selfCare = o.optString("selfCare"),
            therapyNote = o.optString("therapyNote"),
        )
    }
}

data class SafeSession(
    val timestamp: Long,
    val date: String,
    val minutes: Int,
    val before: Int,
    val after: Int,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("timestamp", timestamp)
        put("date", date)
        put("minutes", minutes)
        put("before", before)
        put("after", after)
    }

    companion object {
        fun fromJson(o: JSONObject) = SafeSession(
            timestamp = o.optLong("timestamp"),
            date = o.optString("date"),
            minutes = o.optInt("minutes", 5),
            before = o.optInt("before", -1),
            after = o.optInt("after", -1),
        )
    }
}

/** Almacenamiento local (solo en el móvil). */
object Store {
    val entries = mutableStateListOf<Entry>()
    val sessions = mutableStateListOf<SafeSession>()
    private var dir: File? = null

    fun init(ctx: Context) {
        if (dir != null) return
        dir = ctx.applicationContext.filesDir
        load()
    }

    /** Antes de las 4:00 cuenta como el día anterior (por si escribes pasada la medianoche). */
    fun diaryDate(now: LocalDateTime = LocalDateTime.now()): LocalDate =
        if (now.hour < 4) now.toLocalDate().minusDays(1) else now.toLocalDate()

    fun entryFor(date: String): Entry? = entries.firstOrNull { it.date == date }

    fun upsert(e: Entry) {
        val list = entries.filter { it.date != e.date } + e
        entries.clear()
        entries.addAll(list.sortedByDescending { it.date })
        save()
    }

    fun delete(date: String) {
        entries.removeAll { it.date == date }
        save()
    }

    fun addSession(s: SafeSession) {
        sessions.add(0, s)
        save()
    }

    fun safeDoneOn(date: String): Boolean = sessions.any { it.date == date }

    fun streak(): Int {
        val dates = entries.map { it.date }.toSet()
        var d = diaryDate()
        if (d.toString() !in dates) d = d.minusDays(1)
        var n = 0
        while (d.toString() in dates) {
            n++
            d = d.minusDays(1)
        }
        return n
    }

    private fun file(name: String) = File(dir, name)

    private fun load() {
        try {
            val f = file("entries.json")
            if (f.exists()) {
                val arr = JSONArray(f.readText())
                val list = (0 until arr.length()).map { Entry.fromJson(arr.getJSONObject(it)) }
                entries.clear()
                entries.addAll(list.sortedByDescending { it.date })
            }
        } catch (_: Exception) {
        }
        try {
            val f = file("sessions.json")
            if (f.exists()) {
                val arr = JSONArray(f.readText())
                val list = (0 until arr.length()).map { SafeSession.fromJson(arr.getJSONObject(it)) }
                sessions.clear()
                sessions.addAll(list.sortedByDescending { it.timestamp })
            }
        } catch (_: Exception) {
        }
    }

    private fun writeAtomic(name: String, text: String) {
        val tmp = file("$name.tmp")
        tmp.writeText(text)
        tmp.renameTo(file(name))
    }

    private fun save() {
        if (dir == null) return
        val a = JSONArray()
        entries.forEach { a.put(it.toJson()) }
        writeAtomic("entries.json", a.toString())
        val s = JSONArray()
        sessions.forEach { s.put(it.toJson()) }
        writeAtomic("sessions.json", s.toString())
    }
}

class Prefs(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("calma", Context.MODE_PRIVATE)

    var onboarded: Boolean
        get() = sp.getBoolean("onboarded", false)
        set(v) = sp.edit().putBoolean("onboarded", v).apply()
    var name: String
        get() = sp.getString("name", "") ?: ""
        set(v) = sp.edit().putString("name", v).apply()
    var sign: String
        get() = sp.getString("sign", "") ?: ""
        set(v) = sp.edit().putString("sign", v).apply()

    var diaryOn: Boolean
        get() = sp.getBoolean("diaryOn", true)
        set(v) = sp.edit().putBoolean("diaryOn", v).apply()
    var diaryHour: Int
        get() = sp.getInt("diaryHour", 23)
        set(v) = sp.edit().putInt("diaryHour", v).apply()
    var diaryMin: Int
        get() = sp.getInt("diaryMin", 0)
        set(v) = sp.edit().putInt("diaryMin", v).apply()

    var safeOn: Boolean
        get() = sp.getBoolean("safeOn", true)
        set(v) = sp.edit().putBoolean("safeOn", v).apply()
    var safeHour: Int
        get() = sp.getInt("safeHour", 22)
        set(v) = sp.edit().putInt("safeHour", v).apply()
    var safeMin: Int
        get() = sp.getInt("safeMin", 45)
        set(v) = sp.edit().putInt("safeMin", v).apply()
    var safeMinutes: Int
        get() = sp.getInt("safeMinutes", 5)
        set(v) = sp.edit().putInt("safeMinutes", v).apply()
}
