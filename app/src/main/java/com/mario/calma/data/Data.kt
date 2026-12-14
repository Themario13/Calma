package com.mario.calma.data

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import com.mario.calma.widget.CalmaWidget
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.time.LocalDate
import java.time.LocalDateTime

// ---------- utilidades JSON ----------
fun JSONObject.strList(key: String): List<String> {
    val arr = optJSONArray(key) ?: return emptyList()
    return (0 until arr.length()).map { arr.optString(it) }
}

fun JSONObject.intList(key: String): List<Int> {
    val arr = optJSONArray(key) ?: return emptyList()
    return (0 until arr.length()).map { arr.optInt(it) }
}

fun <T> JSONArray.mapObjects(f: (JSONObject) -> T): List<T> =
    (0 until length()).mapNotNull { i -> runCatching { f(getJSONObject(i)) }.getOrNull() }

fun <T> List<T>.toJsonArray(f: (T) -> JSONObject): JSONArray = JSONArray().also { a -> forEach { a.put(f(it)) } }

// ---------- modelos ----------

/** Pregunta de seguimiento contestada. rating: 0 sin valorar, 1 mal, 2 normal, 3 bien. */
data class QA(val q: String, val a: String, val rating: Int, val tag: String) {
    fun toJson(): JSONObject = JSONObject().put("q", q).put("a", a).put("rating", rating).put("tag", tag)

    companion object {
        fun fromJson(o: JSONObject) = QA(o.optString("q"), o.optString("a"), o.optInt("rating"), o.optString("tag"))
    }
}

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
    val people: List<String> = emptyList(),
    val places: List<String> = emptyList(),
    val events: List<String> = emptyList(),
    val qas: List<QA> = emptyList(),
    val therapyWork: String = "",
    val sleepQuality: Int = 0,
    val sleepNotes: List<String> = emptyList(),
    /** Pensamiento que tuviste cuando apareció la ansiedad, y cuánto te lo creías (0–10, -1 sin dato). */
    val anxietyThought: String = "",
    val thoughtBelief: Int = -1,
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
        put("people", JSONArray(people))
        put("places", JSONArray(places))
        put("events", JSONArray(events))
        put("qas", qas.toJsonArray { it.toJson() })
        put("therapyWork", therapyWork)
        put("sleepQuality", sleepQuality)
        put("sleepNotes", JSONArray(sleepNotes))
        put("anxietyThought", anxietyThought)
        put("thoughtBelief", thoughtBelief)
    }

    companion object {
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
            people = o.strList("people"),
            places = o.strList("places"),
            events = o.strList("events"),
            qas = o.optJSONArray("qas")?.mapObjects { QA.fromJson(it) } ?: emptyList(),
            therapyWork = o.optString("therapyWork"),
            sleepQuality = o.optInt("sleepQuality", 0),
            sleepNotes = o.strList("sleepNotes"),
            anxietyThought = o.optString("anxietyThought"),
            thoughtBelief = o.optInt("thoughtBelief", -1),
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

/** Cómo has dormido, apuntado por la mañana. quality: 1 fatal … 5 genial. */
data class MorningLog(
    val date: String,
    val sleep: Float,
    val quality: Int,
    val notes: List<String>,
    val text: String,
) {
    fun toJson(): JSONObject = JSONObject().put("date", date).put("sleep", sleep.toDouble()).put("quality", quality)
        .put("notes", JSONArray(notes)).put("text", text)

    companion object {
        fun fromJson(o: JSONObject) = MorningLog(
            o.optString("date"), o.optDouble("sleep", 7.0).toFloat(), o.optInt("quality", 3), o.strList("notes"), o.optString("text")
        )
    }
}

/** Registro rápido de ansiedad en el momento. */
data class QuickLog(
    val timestamp: Long,
    val date: String,
    val time: String,
    val intensity: Int,
    val doing: List<String>,
    val place: String,
    val emotions: List<String>,
    val note: String,
    val thought: String = "",
    val belief: Int = -1,
) {
    val hour: Int get() = time.substringBefore(":").toIntOrNull() ?: 12

    fun toJson(): JSONObject = JSONObject().apply {
        put("timestamp", timestamp)
        put("date", date)
        put("time", time)
        put("intensity", intensity)
        put("doing", JSONArray(doing))
        put("place", place)
        put("emotions", JSONArray(emotions))
        put("note", note)
        put("thought", thought)
        put("belief", belief)
    }

    companion object {
        fun fromJson(o: JSONObject) = QuickLog(
            timestamp = o.optLong("timestamp"),
            date = o.optString("date"),
            time = o.optString("time"),
            intensity = o.optInt("intensity"),
            doing = o.strList("doing"),
            place = o.optString("place"),
            emotions = o.strList("emotions"),
            note = o.optString("note"),
            thought = o.optString("thought"),
            belief = o.optInt("belief", -1),
        )
    }
}

/** Elemento de tu semana: psicóloga, crossfit… days: 1 = lunes … 7 = domingo. */
data class RoutineItem(val id: Long, val name: String, val emoji: String, val days: List<Int>, val time: String) {
    fun toJson(): JSONObject = JSONObject().put("id", id).put("name", name).put("emoji", emoji)
        .put("days", JSONArray(days)).put("time", time)

    val label: String get() = "$emoji $name"

    companion object {
        fun fromJson(o: JSONObject) = RoutineItem(
            o.optLong("id"), o.optString("name"), o.optString("emoji", "📌"), o.intList("days"), o.optString("time")
        )
    }
}

data class TherapyTask(val id: Long, val text: String, val created: String, val done: Boolean) {
    fun toJson(): JSONObject = JSONObject().put("id", id).put("text", text).put("created", created).put("done", done)

    companion object {
        fun fromJson(o: JSONObject) =
            TherapyTask(o.optLong("id"), o.optString("text"), o.optString("created"), o.optBoolean("done"))
    }
}

/** kind: "sign" (momento para tu seña) o "mood" (¿cómo estás ahora?). */
data class CustomReminder(val id: Int, val hour: Int, val min: Int, val kind: String, val on: Boolean) {
    fun toJson(): JSONObject = JSONObject().put("id", id).put("hour", hour).put("min", min).put("kind", kind).put("on", on)

    companion object {
        fun fromJson(o: JSONObject) =
            CustomReminder(o.optInt("id"), o.optInt("hour", 17), o.optInt("min"), o.optString("kind", "sign"), o.optBoolean("on", true))
    }
}

/** Almacenamiento local (solo en el móvil). */
object Store {
    val entries = mutableStateListOf<Entry>()
    val sessions = mutableStateListOf<SafeSession>()
    val quickLogs = mutableStateListOf<QuickLog>()
    val mornings = mutableStateListOf<MorningLog>()
    val routine = mutableStateListOf<RoutineItem>()
    val tasks = mutableStateListOf<TherapyTask>()
    val customReminders = mutableStateListOf<CustomReminder>()
    val knownPeople = mutableStateListOf<String>()
    val knownPlaces = mutableStateListOf<String>()
    val ignoredWords = mutableStateListOf<String>()
    val customEmotions = mutableStateListOf<String>()
    val customActivities = mutableStateListOf<String>()

    /** Sube cada vez que se guarda algo (para recalcular lo aprendido). */
    var revision = 0
        private set

    fun addCustomEmotion(v: String) {
        if (v.isNotBlank() && customEmotions.none { it.equals(v, true) }) {
            customEmotions.add(v); save()
        }
    }

    fun addCustomActivity(v: String) {
        if (v.isNotBlank() && customActivities.none { it.equals(v, true) }) {
            customActivities.add(v); save()
        }
    }

    private var dir: File? = null
    private var appCtx: Context? = null

    fun init(ctx: Context) {
        if (dir != null) return
        appCtx = ctx.applicationContext
        dir = ctx.applicationContext.filesDir
        load()
    }

    /** Antes de las 4:00 cuenta como el día anterior (por si escribes pasada la medianoche). */
    fun diaryDate(now: LocalDateTime = LocalDateTime.now()): LocalDate =
        if (now.hour < 4) now.toLocalDate().minusDays(1) else now.toLocalDate()

    fun entryFor(date: String): Entry? = entries.firstOrNull { it.date == date }
    fun morningFor(date: String): MorningLog? = mornings.firstOrNull { it.date == date }

    /** Guarda cómo has dormido y lo pasa también al diario de ese día si ya existe. */
    fun saveMorning(m: MorningLog) {
        mornings.removeAll { it.date == m.date }
        mornings.add(0, m)
        val i = entries.indexOfFirst { it.date == m.date }
        if (i >= 0) entries[i] = entries[i].copy(sleep = m.sleep, sleepQuality = m.quality, sleepNotes = m.notes)
        save()
    }

    fun quickLogsFor(date: String): List<QuickLog> = quickLogs.filter { it.date == date }.sortedBy { it.time }
    fun routineFor(d: LocalDate): List<RoutineItem> =
        routine.filter { d.dayOfWeek.value in it.days }.sortedBy { it.time.ifEmpty { "99" } }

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
        sessions.add(0, s); save()
    }

    fun addQuickLog(q: QuickLog) {
        quickLogs.add(0, q); save()
    }

    fun deleteQuickLog(ts: Long) {
        quickLogs.removeAll { it.timestamp == ts }; save()
    }

    fun saveRoutine(item: RoutineItem) {
        val i = routine.indexOfFirst { it.id == item.id }
        if (i >= 0) routine[i] = item else routine.add(item)
        save()
    }

    fun deleteRoutine(id: Long) {
        routine.removeAll { it.id == id }; save()
    }

    fun addTask(text: String) {
        if (text.isBlank()) return
        tasks.add(0, TherapyTask(System.nanoTime(), text.trim(), diaryDate().toString(), false)); save()
    }

    fun toggleTask(id: Long) {
        val i = tasks.indexOfFirst { it.id == id }
        if (i >= 0) {
            tasks[i] = tasks[i].copy(done = !tasks[i].done); save()
        }
    }

    fun deleteTask(id: Long) {
        tasks.removeAll { it.id == id }; save()
    }

    fun setReminders(list: List<CustomReminder>) {
        customReminders.clear(); customReminders.addAll(list); save()
    }

    /** Aprende de tus correcciones: quién es persona, qué es lugar y qué ignorar. */
    fun learn(people: Collection<String>, places: Collection<String>, ignored: Collection<String>) {
        fun MutableList<String>.addNew(items: Collection<String>) {
            items.forEach { w -> if (none { it.equals(w, true) }) add(w) }
        }
        knownPeople.removeAll { p -> places.any { it.equals(p, true) } || ignored.any { it.equals(p, true) } }
        knownPlaces.removeAll { p -> people.any { it.equals(p, true) } || ignored.any { it.equals(p, true) } }
        ignoredWords.removeAll { p -> people.any { it.equals(p, true) } || places.any { it.equals(p, true) } }
        knownPeople.addNew(people)
        knownPlaces.addNew(places)
        ignoredWords.addNew(ignored)
        save()
    }

    fun forget(word: String) {
        knownPeople.removeAll { it.equals(word, true) }
        knownPlaces.removeAll { it.equals(word, true) }
        ignoredWords.removeAll { it.equals(word, true) }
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

    private fun readArr(name: String): JSONArray? = try {
        val f = file(name)
        if (f.exists()) JSONArray(f.readText()) else null
    } catch (_: Exception) {
        null
    }

    private fun load() {
        readArr("entries.json")?.let { a ->
            entries.clear(); entries.addAll(a.mapObjects { Entry.fromJson(it) }.sortedByDescending { it.date })
        }
        readArr("sessions.json")?.let { a ->
            sessions.clear(); sessions.addAll(a.mapObjects { SafeSession.fromJson(it) }.sortedByDescending { it.timestamp })
        }
        try {
            val f = file("extras.json")
            if (f.exists()) loadExtras(JSONObject(f.readText()))
        } catch (_: Exception) {
        }
    }

    private fun loadExtras(o: JSONObject) {
        quickLogs.clear(); quickLogs.addAll(
            (o.optJSONArray("quickLogs") ?: JSONArray()).mapObjects { QuickLog.fromJson(it) }.sortedByDescending { it.timestamp }
        )
        mornings.clear(); mornings.addAll((o.optJSONArray("mornings") ?: JSONArray()).mapObjects { MorningLog.fromJson(it) })
        routine.clear(); routine.addAll((o.optJSONArray("routine") ?: JSONArray()).mapObjects { RoutineItem.fromJson(it) })
        tasks.clear(); tasks.addAll((o.optJSONArray("tasks") ?: JSONArray()).mapObjects { TherapyTask.fromJson(it) })
        customReminders.clear(); customReminders.addAll(
            (o.optJSONArray("customReminders") ?: JSONArray()).mapObjects { CustomReminder.fromJson(it) }
        )
        knownPeople.clear(); knownPeople.addAll(o.strList("knownPeople"))
        knownPlaces.clear(); knownPlaces.addAll(o.strList("knownPlaces"))
        ignoredWords.clear(); ignoredWords.addAll(o.strList("ignoredWords"))
        customEmotions.clear(); customEmotions.addAll(o.strList("customEmotions"))
        customActivities.clear(); customActivities.addAll(o.strList("customActivities"))
    }

    private fun extrasJson(): JSONObject = JSONObject().apply {
        put("quickLogs", quickLogs.toJsonArray { it.toJson() })
        put("routine", routine.toJsonArray { it.toJson() })
        put("mornings", mornings.toList().toJsonArray { it.toJson() })
        put("tasks", tasks.toJsonArray { it.toJson() })
        put("customReminders", customReminders.toJsonArray { it.toJson() })
        put("knownPeople", JSONArray(knownPeople.toList()))
        put("knownPlaces", JSONArray(knownPlaces.toList()))
        put("ignoredWords", JSONArray(ignoredWords.toList()))
        put("customEmotions", JSONArray(customEmotions.toList()))
        put("customActivities", JSONArray(customActivities.toList()))
    }

    private fun writeAtomic(name: String, text: String) {
        val tmp = file("$name.tmp")
        tmp.writeText(text)
        tmp.renameTo(file(name))
    }

    private fun save() {
        revision++
        if (dir == null) return
        writeAtomic("entries.json", entries.toList().toJsonArray { it.toJson() }.toString())
        writeAtomic("sessions.json", sessions.toList().toJsonArray { it.toJson() }.toString())
        writeAtomic("extras.json", extrasJson().toString())
        appCtx?.let {
            runCatching { CalmaWidget.updateAll(it) }
            com.mario.calma.notif.Reminders.clearDone(it)
        }
    }

    // ---------- copia de seguridad ----------
    fun exportJson(): String = JSONObject().apply {
        put("app", "Calma")
        put("version", 2)
        put("exportedAt", System.currentTimeMillis())
        put("entries", entries.toList().toJsonArray { it.toJson() })
        put("sessions", sessions.toList().toJsonArray { it.toJson() })
        put("extras", extrasJson())
    }.toString(2)

    /** Devuelve el número de entradas importadas o lanza excepción si el archivo no es válido. */
    fun importJson(text: String): Int {
        val o = JSONObject(text)
        require(o.has("entries")) { "No es una copia de Calma" }
        val es = o.getJSONArray("entries").mapObjects { Entry.fromJson(it) }
        val ss = (o.optJSONArray("sessions") ?: JSONArray()).mapObjects { SafeSession.fromJson(it) }
        entries.clear(); entries.addAll(es.sortedByDescending { it.date })
        sessions.clear(); sessions.addAll(ss.sortedByDescending { it.timestamp })
        o.optJSONObject("extras")?.let { loadExtras(it) }
        save()
        return es.size
    }
}

class Prefs(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("calma", Context.MODE_PRIVATE)

    private fun bool(k: String, d: Boolean) = sp.getBoolean(k, d)
    private fun setB(k: String, v: Boolean) = sp.edit().putBoolean(k, v).apply()
    private fun int(k: String, d: Int) = sp.getInt(k, d)
    private fun setI(k: String, v: Int) = sp.edit().putInt(k, v).apply()
    private fun str(k: String) = sp.getString(k, "") ?: ""
    private fun setS(k: String, v: String) = sp.edit().putString(k, v).apply()

    var onboarded: Boolean get() = bool("onboarded", false); set(v) = setB("onboarded", v)
    var name: String get() = str("name"); set(v) = setS("name", v)
    var sign: String get() = str("sign"); set(v) = setS("sign", v)

    var diaryOn: Boolean get() = bool("diaryOn", true); set(v) = setB("diaryOn", v)
    var diaryHour: Int get() = int("diaryHour", 23); set(v) = setI("diaryHour", v)
    var diaryMin: Int get() = int("diaryMin", 0); set(v) = setI("diaryMin", v)

    var safeOn: Boolean get() = bool("safeOn", true); set(v) = setB("safeOn", v)
    var safeHour: Int get() = int("safeHour", 22); set(v) = setI("safeHour", v)
    var safeMin: Int get() = int("safeMin", 45); set(v) = setI("safeMin", v)
    var safeMinutes: Int get() = int("safeMinutes", 5); set(v) = setI("safeMinutes", v)

    var weeklyOn: Boolean get() = bool("weeklyOn", true); set(v) = setB("weeklyOn", v)

    var morningOn: Boolean get() = bool("morningOn", true); set(v) = setB("morningOn", v)
    var morningHour: Int get() = int("morningHour", 9); set(v) = setI("morningHour", v)
    var morningMin: Int get() = int("morningMin", 30); set(v) = setI("morningMin", v)

    // Lugar seguro
    var placeWhere: String get() = str("placeWhere"); set(v) = setS("placeWhere", v)
    var placeSee: String get() = str("placeSee"); set(v) = setS("placeSee", v)
    var placeHear: String get() = str("placeHear"); set(v) = setS("placeHear", v)
    var placeFeel: String get() = str("placeFeel"); set(v) = setS("placeFeel", v)
    var placeSmell: String get() = str("placeSmell"); set(v) = setS("placeSmell", v)

    // Sesión
    var voiceOn: Boolean get() = bool("voiceOn", false); set(v) = setB("voiceOn", v)
    var sound: String get() = sp.getString("sound", "none") ?: "none"; set(v) = setS("sound", v)

    // Seguridad
    var lockOn: Boolean get() = bool("lockOn", false); set(v) = setB("lockOn", v)
    var bioOn: Boolean get() = bool("bioOn", true); set(v) = setB("bioOn", v)
    var pinHash: String get() = str("pinHash"); set(v) = setS("pinHash", v)

    fun setPin(pin: String) {
        pinHash = hash(pin)
    }

    fun checkPin(pin: String): Boolean = pinHash.isNotEmpty() && hash(pin) == pinHash

    private fun hash(pin: String): String {
        val d = MessageDigest.getInstance("SHA-256").digest("calma::$pin".toByteArray())
        return d.joinToString("") { "%02x".format(it) }
    }
}
