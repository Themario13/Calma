package com.mario.calma.ui

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

val ES: Locale = Locale.forLanguageTag("es-ES")

fun fmtLong(d: LocalDate): String =
    d.format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", ES)).replaceFirstChar { it.uppercase() }

fun fmtShort(d: LocalDate): String =
    d.format(DateTimeFormatter.ofPattern("EEE d MMM", ES)).replaceFirstChar { it.uppercase() }

fun fmtMonth(d: LocalDate): String =
    d.format(DateTimeFormatter.ofPattern("MMMM yyyy", ES)).replaceFirstChar { it.uppercase() }

fun hhmm(h: Int, m: Int) = "%02d:%02d".format(h, m)

object Options {
    val emotions = listOf(
        "Tranquilidad", "Alegría", "Gratitud", "Ilusión", "Orgullo", "Esperanza", "Amor",
        "Cansancio", "Tristeza", "Nervios", "Miedo", "Irritabilidad", "Frustración",
        "Soledad", "Agobio", "Culpa", "Vergüenza", "Confusión", "Apatía", "Rabia"
    )
    val anxietyWhen = listOf("Al despertar", "Por la mañana", "Mediodía", "Por la tarde", "Por la noche", "Al acostarme", "Todo el día")
    val triggers = listOf(
        "Trabajo / estudios", "Relaciones", "Familia", "Pareja", "Salud", "Dinero", "Redes sociales",
        "El futuro", "Pensamientos repetitivos", "Sitios con gente", "Un conflicto", "Estar solo/a",
        "Falta de sueño", "Cafeína", "Sin motivo claro"
    )
    val body = listOf(
        "Pecho oprimido", "Palpitaciones", "Respiración rápida", "Tensión muscular", "Nudo en el estómago",
        "Sudor", "Temblor", "Mareo", "Dolor de cabeza", "Inquietud", "Nudo en la garganta", "Cansancio físico"
    )
    val coping = listOf(
        "Respirar", "Mi seña / espacio seguro", "Hablar con alguien", "Caminar", "Música",
        "Escribir", "Ducha", "Distraerme", "Meditar", "Nada, lo dejé pasar"
    )
    val activities = listOf(
        "Trabajo", "Teletrabajo", "Estudio", "Deporte", "Paseo", "Aire libre", "Amigos", "Tomar algo",
        "Familia", "Pareja", "Descanso", "Pantallas", "Hobby", "Lectura", "Cocinar", "Tareas de casa", "Terapia",
        "Ocio", "Fiesta", "Médico", "Viaje", "Compras", "Música", "Mascota"
    )
    val places = listOf(
        "Casa", "Trabajo", "Calle", "Transporte", "Bar / terraza", "Cafetería", "Gimnasio", "Tiendas", "Casa de alguien", "Consulta"
    )
    val doingNow = listOf(
        "Trabajando", "En una reunión", "Hablando con alguien", "Con el móvil", "Pensando", "En la cama",
        "Comiendo", "Conduciendo / transporte", "Con gente", "Sin hacer nada", "Entrenando"
    )
}

val affirmations = listOf(
    "No tienes que tenerlo todo resuelto hoy.",
    "Sentir ansiedad no significa que algo vaya mal contigo.",
    "Respira. Este momento también pasará.",
    "Ser amable contigo es parte del camino.",
    "Los pequeños pasos también cuentan.",
    "Tus emociones son información, no órdenes.",
    "Hoy basta con hacerlo lo mejor que puedas.",
    "Tu espacio seguro siempre está a una seña de distancia.",
    "Está bien pedir ayuda. Está bien descansar.",
    "No eres tus pensamientos; eres quien los observa.",
    "La ansiedad sube, llega a un pico y baja. Siempre baja.",
    "Mereces la misma paciencia que le das a los demás.",
    "Escucharte es una forma de cuidarte.",
    "Lo que sientes es válido, aunque no lo entiendas todavía.",
    "Cada noche que escribes, te conoces un poco más.",
    "Puedes ir despacio y aun así avanzar.",
    "Tu cuerpo hace lo que puede para protegerte. Agradéceselo.",
    "Hoy has llegado hasta aquí. Eso ya es mucho.",
    "Suelta los hombros. Afloja la mandíbula. Respira.",
    "Lo que hoy pesa, mañana puede pesar menos.",
)

fun affirmationOfDay(d: LocalDate = LocalDate.now()): String =
    affirmations[(d.toEpochDay() % affirmations.size).toInt()]

// ---------- Emociones por familias ----------
data class EmotionFamily(val name: String, val emoji: String, val positive: Boolean, val subs: List<String>)

val emotionFamilies = listOf(
    EmotionFamily("Alegría", "😊", true, listOf("Felicidad", "Ilusión", "Entusiasmo", "Motivación", "Orgullo", "Diversión", "Satisfacción", "Optimismo", "Disfrute", "Euforia")),
    EmotionFamily("Calma", "🌿", true, listOf("Tranquilidad", "Paz", "Alivio", "Relajación", "Seguridad", "Esperanza", "Aceptación", "Equilibrio", "Serenidad")),
    EmotionFamily("Amor", "💗", true, listOf("Cariño", "Gratitud", "Conexión", "Ternura", "Admiración", "Confianza", "Compasión", "Sentirme querido/a", "Sentirme valorado/a", "Pertenencia")),
    EmotionFamily("Sorpresa", "😮", true, listOf("Asombro", "Curiosidad", "Confusión", "Desconcierto", "Impacto")),
    EmotionFamily("Tristeza", "😢", false, listOf("Pena", "Melancolía", "Nostalgia", "Añoranza", "Soledad", "Decepción", "Desánimo", "Vacío", "Desesperanza", "Dolor", "Abandono")),
    EmotionFamily("Miedo", "😨", false, listOf("Nervios", "Inquietud", "Preocupación", "Inseguridad", "Angustia", "Agobio", "Pánico", "Bloqueo", "Indefensión", "Desconfianza")),
    EmotionFamily("Enfado", "😠", false, listOf("Irritabilidad", "Frustración", "Rabia", "Impotencia", "Impaciencia", "Indignación", "Resentimiento", "Celos", "Envidia")),
    EmotionFamily("Vergüenza y culpa", "😳", false, listOf("Vergüenza", "Culpa", "Arrepentimiento", "Ridículo", "Inferioridad", "Sentirme juzgado/a", "Autoexigencia")),
    EmotionFamily("Cansancio", "🥱", false, listOf("Agotamiento", "Apatía", "Desmotivación", "Aburrimiento", "Saturación", "Desgana", "Embotamiento")),
    EmotionFamily("Rechazo", "😖", false, listOf("Incomodidad", "Hartazgo", "Asco", "Aversión", "Desprecio")),
)

val allEmotions: Set<String> = emotionFamilies.flatMap { listOf(it.name) + it.subs }.toSet()

fun familyOf(emotion: String): EmotionFamily? =
    emotionFamilies.firstOrNull { it.name == emotion || emotion in it.subs }
