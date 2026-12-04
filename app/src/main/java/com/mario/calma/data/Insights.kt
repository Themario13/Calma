package com.mario.calma.data

import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private val ES: Locale = Locale.forLanguageTag("es-ES")
private fun Double.f1(): String = "%.1f".format(ES, this)

fun topCounts(lists: List<List<String>>, n: Int = 6): List<Pair<String, Int>> =
    lists.flatten().groupingBy { it }.eachCount().entries
        .sortedByDescending { it.value }.take(n).map { it.key to it.value }

data class GroupStat(val name: String, val days: Int, val mood: Double, val anxiety: Double, val feeling: Double?)

/** Estadísticas por persona, lugar o evento: ánimo y ansiedad medios los días en que aparecen. */
fun groupStats(es: List<Entry>, keyOf: (Entry) -> List<String>, tagPrefix: String? = null): List<GroupStat> {
    val names = es.flatMap(keyOf).distinct()
    return names.map { name ->
        val days = es.filter { e -> keyOf(e).any { it == name } }
        val ratings = if (tagPrefix != null) es.flatMap { it.qas }
            .filter { it.tag == "$tagPrefix$name" && it.rating > 0 }.map { it.rating.toDouble() } else emptyList()
        GroupStat(
            name, days.size, days.map { it.mood }.average(), days.map { it.anxiety }.average(),
            ratings.takeIf { it.isNotEmpty() }?.average()
        )
    }.sortedByDescending { it.days }
}

fun hourBand(h: Int): String = when (h) {
    in 5..11 -> "por la mañana"
    in 12..15 -> "a mediodía"
    in 16..20 -> "por la tarde"
    else -> "por la noche"
}

/** Frases con patrones detectados en tus datos. Solo aparecen cuando hay datos suficientes. */
fun insights(es: List<Entry>, ss: List<SafeSession>, qls: List<QuickLog>): List<String> {
    val out = mutableListOf<String>()
    if (es.isEmpty()) return out
    val avgMood = es.map { it.mood }.average()
    val avgAnx = es.map { it.anxiety }.average()

    // Personas
    val ppl = groupStats(es, { it.people }, "person:").filter { it.days >= 2 }
    ppl.maxByOrNull { it.mood }?.let { p ->
        if (p.mood - avgMood >= 0.5) out += "💜 Los días que ves a ${p.name} tu ánimo medio es ${p.mood.f1()} (tu media: ${avgMood.f1()})."
    }
    ppl.maxByOrNull { it.anxiety }?.let { p ->
        if (p.anxiety - avgAnx >= 1.5) out += "🔎 Los días con ${p.name} tu ansiedad tiende a ser más alta (${p.anxiety.f1()} vs ${avgAnx.f1()}). Puede ser algo para hablar en terapia."
    }

    // Eventos de tu semana
    val evs = groupStats(es, { it.events }).filter { it.days >= 2 }
    evs.maxByOrNull { it.mood }?.let { e ->
        if (e.mood - avgMood >= 0.4) out += "📅 Los días de «${e.name}» tu ánimo sube a ${e.mood.f1()}."
    }

    // Actividades
    val acts = groupStats(es, { it.activities }).filter { it.days >= 2 }
    acts.maxByOrNull { it.mood }?.let { a ->
        if (a.mood - avgMood >= 0.4) out += "🌱 Con «${a.name}» tu ánimo medio es ${a.mood.f1()} (media ${avgMood.f1()})."
    }
    acts.maxByOrNull { it.anxiety }?.let { a ->
        if (a.anxiety - avgAnx >= 1.0) out += "⚠️ Los días de «${a.name}» la ansiedad suele ser mayor (${a.anxiety.f1()} vs ${avgAnx.f1()})."
    }

    // Lugares
    val pls = groupStats(es, { it.places }).filter { it.days >= 2 }
    pls.maxByOrNull { it.anxiety }?.let { p ->
        if (p.anxiety - avgAnx >= 1.2) out += "📍 Cuando pasas por «${p.name}» tu ansiedad media es ${p.anxiety.f1()}."
    }

    // Sueño
    val low = es.filter { it.sleep < 7f }
    val high = es.filter { it.sleep >= 7f }
    if (low.size >= 2 && high.size >= 2) {
        val a = low.map { it.anxiety }.average()
        val b = high.map { it.anxiety }.average()
        if (a - b >= 1.0) out += "😴 Durmiendo menos de 7 h tu ansiedad media es ${a.f1()}, frente a ${b.f1()} cuando descansas más."
    }

    // Calidad del sueño
    val badQ = es.filter { it.sleepQuality in 1..2 }
    val goodQ = es.filter { it.sleepQuality >= 4 }
    if (badQ.size >= 2 && goodQ.size >= 2) {
        val a = badQ.map { it.anxiety }.average()
        val b = goodQ.map { it.anxiety }.average()
        if (a - b >= 1.0) out += "🌙 Después de una mala noche tu ansiedad media es ${a.f1()}, frente a ${b.f1()} cuando descansas bien."
        val ma = badQ.map { it.mood }.average()
        val mb = goodQ.map { it.mood }.average()
        if (mb - ma >= 0.6) out += "☀️ Cuando descansas bien tu ánimo sube a ${mb.f1()} (con mala noche: ${ma.f1()})."
    }

    // Día de la semana
    if (es.size >= 10) {
        val byDow = es.groupBy { it.localDate.dayOfWeek }.filter { it.value.size >= 2 }
        byDow.maxByOrNull { d -> d.value.map { it.anxiety }.average() }?.let { (dow, list) ->
            val a = list.map { it.anxiety }.average()
            if (a - avgAnx >= 1.0) out += "🗓️ Los ${dow.getDisplayName(TextStyle.FULL, ES)} suelen ser tus días con más ansiedad (${a.f1()})."
        }
    }

    // Registros rápidos
    if (qls.size >= 3) {
        val band = qls.groupingBy { hourBand(it.hour) }.eachCount().maxByOrNull { it.value }
        if (band != null && band.value >= 2) out += "🕐 La ansiedad que apuntas en el momento aparece sobre todo ${band.key}."
        val doing = topCounts(qls.map { it.doing }, 1).firstOrNull()
        if (doing != null && doing.second >= 2) out += "⚡ Muchas veces te llega la ansiedad «${doing.first.lowercase()}»."
    }

    // Espacio seguro
    val withSafe = es.filter { it.safeSpace || Store.safeDoneOn(it.date) }
    val withoutSafe = es.filter { !(it.safeSpace || Store.safeDoneOn(it.date)) }
    if (withSafe.size >= 2 && withoutSafe.size >= 2) {
        val a = withSafe.map { it.mood }.average()
        val b = withoutSafe.map { it.mood }.average()
        if (a > b + 0.2) out += "🕊️ Los días que vas a tu espacio seguro tu ánimo medio es ${a.f1()} frente a ${b.f1()}."
    }
    val valid = ss.filter { it.before >= 0 && it.after >= 0 }
    if (valid.size >= 2) {
        val d = valid.map { it.before - it.after }.average()
        if (d > 0.3) out += "💚 De media, tu tensión baja ${d.f1()} puntos en cada sesión de espacio seguro."
    }

    // Lo que te ayuda
    val helped = es.filter { it.anxiety >= 4 && it.coping.isNotEmpty() }
    val help = topCounts(helped.map { it.coping }, 1).firstOrNull()
    if (help != null && help.second >= 2) out += "🧰 Cuando tienes ansiedad, lo que más usas es «${help.first}». ¿Te funciona? Coméntalo en terapia."

    return out
}

fun inRange(date: String, from: LocalDate, to: LocalDate): Boolean = runCatching {
    val d = LocalDate.parse(date); !d.isBefore(from) && !d.isAfter(to)
}.getOrDefault(false)
