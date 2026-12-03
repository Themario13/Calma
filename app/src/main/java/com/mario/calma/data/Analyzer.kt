package com.mario.calma.data

import java.text.Normalizer

/**
 * Analiza lo que cuentas de tu día (en el propio móvil, sin internet) para detectar
 * personas, lugares y actividades. Aprende de tus correcciones (Store.knownPeople, etc.).
 */
object Analyzer {

    data class Result(
        val people: List<String>,
        val places: List<String>,
        val activities: List<String>,
        val emotions: List<String> = emptyList(),
        val body: List<String> = emptyList(),
        val triggers: List<String> = emptyList(),
        val coping: List<String> = emptyList(),
        val anxietyHint: Int = 0,
        /** Cómo parece que te sentiste con cada persona: 1 mal, 3 bien. */
        val personFeel: Map<String, Int> = emptyMap(),
    )

    private val emotionKeys = linkedMapOf(
        "Tranquilidad" to listOf("tranquil", "relajad", "en paz", "a gusto", "agusto"),
        "Alegría" to listOf("feliz", "contento", "contenta", "alegr", "genial", "me he reido", "nos hemos reido", "risas", "me lo he pasado bien", "pasado genial"),
        "Gratitud" to listOf("agradecid", "gracias a"),
        "Ilusión" to listOf("ilusion", "emocionad", "con ganas de"),
        "Orgullo" to listOf("orgullos"),
        "Esperanza" to listOf("esperanz", "optimista"),
        "Amor" to listOf("querid", "carino", "abrazo", "te quiero"),
        "Cansancio" to listOf("cansad", "agotad", "reventad", "sin energia", "hecho polvo"),
        "Tristeza" to listOf("triste", "llorar", "llorado", "llorando", "bajon", "de bajon", "deprimid"),
        "Nervios" to listOf("nervios", "nerviosa", "inquiet"),
        "Miedo" to listOf("miedo", "asustad", "pánico", "panico"),
        "Irritabilidad" to listOf("irritab", "de mala leche", "borde", "saltaba por todo"),
        "Frustración" to listOf("frustr", "impotencia"),
        "Soledad" to listOf("sentido solo", "sentido sola", "siento solo", "siento sola", "soledad", "muy solo", "muy sola"),
        "Agobio" to listOf("agobi", "abrumad", "saturad", "desbordad"),
        "Culpa" to listOf("culpa", "culpable"),
        "Vergüenza" to listOf("verguenza", "avergonzad", "ridiculo"),
        "Confusión" to listOf("confus", "no se que me pasa", "perdido", "perdida"),
        "Apatía" to listOf("apatia", "sin ganas", "desganad", "me da igual todo"),
        "Rabia" to listOf("rabia", "enfad", "cabread", "furioso", "furiosa"),
    )

    private val bodyKeys = linkedMapOf(
        "Pecho oprimido" to listOf("pecho", "opresion"),
        "Palpitaciones" to listOf("palpitac", "taquicardia", "corazon a mil", "el corazon"),
        "Respiración rápida" to listOf("me costaba respirar", "no podia respirar", "ahogo", "ahogaba", "hiperventil", "respiracion rapida"),
        "Tensión muscular" to listOf("tension", "tenso", "tensa", "contractur", "espalda cargada", "mandibula"),
        "Nudo en el estómago" to listOf("estomago", "nudo en la tripa", "tripa", "barriga"),
        "Sudor" to listOf("sudor", "sudando", "sudaba"),
        "Temblor" to listOf("tembl"),
        "Mareo" to listOf("mare"),
        "Dolor de cabeza" to listOf("dolor de cabeza", "migrana", "jaqueca", "me duele la cabeza"),
        "Inquietud" to listOf("inquiet", "no podia parar", "no paraba quiet"),
        "Nudo en la garganta" to listOf("garganta"),
        "Cansancio físico" to listOf("agotad", "sin fuerzas", "cuerpo cansado"),
    )

    private val anxietyWords = listOf("ansiedad", "ansios", "agobi", "nervios", "angustia", "panico", "ataque", "crisis", "inquiet", "estres", "estresad", "preocupad", "rayad", "rayando")

    private val triggerKeys = linkedMapOf(
        "Trabajo / estudios" to listOf("trabajo", "curro", "examen", "jefe", "jefa", "reunion", "entrega", "clase", "proyecto"),
        "Relaciones" to listOf("amigos", "amiga", "amigo"),
        "Familia" to listOf("madre", "padre", "mama", "papa", "familia", "hermano", "hermana"),
        "Pareja" to listOf("novia", "novio", "pareja"),
        "Salud" to listOf("medico", "enfermo", "enferma", "salud", "dolor", "hospital"),
        "Dinero" to listOf("dinero", "pagar", "factura", "alquiler", "hipoteca", "gastos"),
        "Redes sociales" to listOf("instagram", "tiktok", "redes", "movil", "twitter"),
        "El futuro" to listOf("futuro", "que voy a hacer", "incertidumbre"),
        "Pensamientos repetitivos" to listOf("dar vueltas", "dando vueltas", "rumiar", "no paraba de pensar", "en bucle", "rayad", "rayando", "comiendo la cabeza"),
        "Sitios con gente" to listOf("mucha gente", "multitud", "lleno de gente", "centro comercial", "concierto"),
        "Un conflicto" to listOf("discut", "pelea", "bronca", "conflicto", "me han gritado", "enfadado conmigo"),
        "Estar solo/a" to listOf("sentido solo", "sentido sola", "soledad"),
        "Falta de sueño" to listOf("dormido poco", "dormido mal", "insomnio", "no he dormido", "sin dormir"),
        "Cafeína" to listOf("cafeina", "mucho cafe", "tres cafes", "red bull", "monster"),
    )

    private val copingKeys = linkedMapOf(
        "Respirar" to listOf("respir"),
        "Mi seña / espacio seguro" to listOf("sena", "espacio seguro", "lugar seguro"),
        "Hablar con alguien" to listOf("desahog", "lo he hablado", "le he contado", "me ha escuchado"),
        "Caminar" to listOf("paseo", "pasear", "caminar", "caminado"),
        "Música" to listOf("musica", "cancion"),
        "Escribir" to listOf("escrib"),
        "Ducha" to listOf("ducha"),
        "Meditar" to listOf("medit"),
    )

    private val posWords = listOf(" bien", "genial", "a gusto", "agusto", "reido", "risas", "feliz", "content", "apoyo", "me ha ayudado", "desahog", "carino", "tranquil", "divertid", "guay", "me encanta", "buen rato", "muy bien")
    private val negWords = listOf("discut", "pelea", "bronca", " mal ", "fatal", "agobi", "ansiedad", "triste", "enfad", "incomod", "nervios", "tension", "me ha sentado mal", "borde", "frio", "distante", "poco")

    fun norm(s: String): String =
        Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

    private val stopwords = setOf(
        "hoy", "ayer", "manana", "he", "ha", "has", "hemos", "me", "mi", "mis", "y", "pero", "luego", "despues",
        "por", "la", "el", "los", "las", "un", "una", "unos", "unas", "en", "con", "que", "cuando", "al", "del",
        "de", "lo", "se", "le", "les", "no", "si", "muy", "bien", "mal", "todo", "toda", "nada", "esta", "este",
        "eso", "esto", "esa", "ese", "habia", "estaba", "estoy", "era", "fue", "fui", "tengo", "tenia", "creo",
        "siento", "nos", "yo", "el", "ella", "ellos", "ellas", "tambien", "casi", "o", "ni", "asi", "entonces",
        "porque", "aunque", "mientras", "antes", "ahora", "primero", "hasta", "sin", "sobre", "para", "segun",
        "lunes", "martes", "miercoles", "jueves", "viernes", "sabado", "domingo", "enero", "febrero", "marzo",
        "abril", "mayo", "junio", "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre",
        "netflix", "instagram", "whatsapp", "tiktok", "youtube", "spotify", "dios", "vale", "jaja", "jajaja",
        "buenos", "buenas", "tarde", "noche", "dia", "semana", "otra", "otro", "vez", "algo", "mucho", "poco",
        "estado", "sido", "hecho", "ido", "tomado", "hablado", "visto", "quedado", "pues", "bueno", "mas", "menos",
        "crossfit", "gym", "covid", "uber", "glovo", "amazon", "google", "zara", "mercadona", "lidl", "ikea",
        "navidad", "feliz", "nochevieja", "semana santa", "ok", "tal", "aqui", "alli", "ya", "solo", "sola",
        "cada", "tanto", "tan", "otra", "mismo", "misma", "nunca", "siempre", "quizas", "igual", "tras", "uno",
    )

    // Grupos y familia ("mi madre", "mis amigos"…) → nombre a mostrar
    private val relations = linkedMapOf(
        "mis padres" to "Mis padres", "mi madre" to "Mi madre", "mi mama" to "Mi madre",
        "mi padre" to "Mi padre", "mi papa" to "Mi padre", "mi hermana" to "Mi hermana",
        "mi hermano" to "Mi hermano", "mis hermanos" to "Mis hermanos", "mi novia" to "Mi pareja",
        "mi novio" to "Mi pareja", "mi pareja" to "Mi pareja", "mi jefe" to "Mi jefe/a", "mi jefa" to "Mi jefe/a",
        "mi abuela" to "Mi abuela", "mi abuelo" to "Mi abuelo", "mis abuelos" to "Mis abuelos",
        "mis amigos" to "Amigos", "mis amigas" to "Amigos", "los amigos" to "Amigos", "las amigas" to "Amigos",
        "con amigos" to "Amigos", "mis companeros" to "Compañeros", "los companeros" to "Compañeros",
        "mi psicologa" to "Mi psicóloga", "la psicologa" to "Mi psicóloga", "mi psicologo" to "Mi psicólogo",
        "mi prima" to "Mi prima", "mi primo" to "Mi primo", "mi tia" to "Mi tía", "mi tio" to "Mi tío",
        "mi compi" to "Compañeros", "mi companera" to "Compañeros", "mi companero" to "Compañeros",
    )

    private val placeKeys = linkedMapOf(
        "Casa" to listOf("en casa", "a casa", "mi casa", "desde casa", "en el sofa"),
        "Trabajo" to listOf("oficina", "en el trabajo", "al trabajo", "en el curro"),
        "Gimnasio" to listOf("gimnasio", "gym", "el box", "crossfit"),
        "Bar / terraza" to listOf(" bar", "terraza", "cerveceria", " pub", "tomar algo", "canas"),
        "Cafetería" to listOf("cafeteria", "un cafe", "starbucks"),
        "Restaurante" to listOf("restaurante", "cenar fuera", "comer fuera", "a cenar", "a comer"),
        "Playa" to listOf("playa"),
        "Parque" to listOf("parque"),
        "Montaña" to listOf("montana", "monte", "senderismo", "ruta"),
        "Universidad" to listOf("universidad", "facultad", "la uni", "en clase"),
        "Consulta" to listOf("psicolog", "consulta", "medico", "hospital", "centro de salud"),
        "Transporte" to listOf("metro", "autobus", " bus", " tren", "en coche", "atasco", "conduciendo"),
        "Tiendas" to listOf("centro comercial", "de compras", "supermercado", " super", "tienda"),
        "Calle" to listOf("por la calle", "paseando"),
        "Casa de alguien" to listOf("casa de mi", "casa de los", "casa de las", "en casa de"),
    )

    private val activityKeys = linkedMapOf(
        "Teletrabajo" to listOf("trabajado en casa", "trabajar en casa", "teletrabaj", "home office", "trabajando desde casa", "trabajado desde casa"),
        "Trabajo" to listOf("trabaj", "currad", "curro", "oficina", "reunion", "jefe", "jefa", "cliente"),
        "Deporte" to listOf("crossfit", "gimnasio", "gym", "entren", "correr", "corrido", "padel", "futbol", "yoga", "pilates", "nadar", "natacion", "bici", "boxeo", "deporte", "wod"),
        "Tomar algo" to listOf("tomar algo", "tomado algo", "canas", "cana ", "cerveza", "birra", "vermut", "copas", "una copa", "tomar un cafe", "un cafe con"),
        "Amigos" to listOf("amigos", "amigas", "amigo", "amiga", "colegas", "quedado con"),
        "Terapia" to listOf("psicolog", "terapia", "sesion con"),
        "Familia" to listOf("madre", "padre", "mama", "papa", "hermano", "hermana", "abuel", "familia", "primo", "prima", "tio ", "tia "),
        "Pareja" to listOf("novia", "novio", "pareja"),
        "Pantallas" to listOf("netflix", "serie", "movil", "instagram", "tiktok", "youtube", "redes", "videojuego", "la play", "hbo", "pelicula"),
        "Descanso" to listOf("siesta", "descans", "tumbad", "dormir un rato", "relajad"),
        "Estudio" to listOf("estudi", "examen", "apuntes", "clase", "universidad", "facultad"),
        "Paseo" to listOf("pase", "caminar", "caminad", "andar", "andando"),
        "Aire libre" to listOf("playa", "montana", "parque", "campo", "senderismo", "al sol", "al aire libre"),
        "Lectura" to listOf("leer", "leido", "leyendo", "libro"),
        "Cocinar" to listOf("cocin", "receta"),
        "Tareas de casa" to listOf("limpi", "lavadora", "hacer la compra", "ordenar", "plancha", "fregar"),
    )

    fun analyze(text: String): Result {
        if (text.isBlank()) return Result(emptyList(), emptyList(), emptyList())
        val n = " " + norm(text).replace(Regex("[^a-z0-9ñ ]"), " ").replace(Regex("\\s+"), " ") + " "
        val ignored = Store.ignoredWords.map { norm(it) }.toSet()
        val people = linkedSetOf<String>()
        val places = linkedSetOf<String>()

        // 1) Lo que ya conoces
        Store.knownPeople.forEach { p -> if (Regex("\\b${Regex.escape(norm(p))}\\b").containsMatchIn(n)) people += p }
        Store.knownPlaces.forEach { p -> if (Regex("\\b${Regex.escape(norm(p))}\\b").containsMatchIn(n)) places += p }

        // 2) Familia / grupos
        relations.forEach { (k, v) -> if (n.contains(" $k ")) people += v }

        // 3) Nombres propios: palabras en mayúscula que no empiezan frase
        text.split(Regex("[.!?¡¿\\n]+")).forEach { sentence ->
            val words = Regex("[\\p{L}]+").findAll(sentence).map { it.value }.toList()
            words.forEachIndexed { i, w ->
                if (i == 0) return@forEachIndexed
                if (w.length < 3 || !w[0].isUpperCase()) return@forEachIndexed
                val nw = norm(w)
                if (nw in stopwords || nw in ignored) return@forEachIndexed
                if (people.any { norm(it) == nw } || places.any { norm(it) == nw }) return@forEachIndexed
                people += w.replaceFirstChar { it.uppercase() }
            }
            // "con nerea" en minúscula al principio también: solo si ya es conocido (ya cubierto)
        }

        // 4) Lugares típicos
        placeKeys.forEach { (label, keys) -> if (keys.any { n.contains(norm(it)) }) places += label }

        // 5) Actividades
        val acts = linkedSetOf<String>()
        activityKeys.forEach { (label, keys) -> if (keys.any { n.contains(norm(it)) }) acts += label }
        if ("Teletrabajo" in acts) acts -= "Trabajo"
        if (people.any { it.startsWith("Mi madre") || it.startsWith("Mi padre") || it.startsWith("Mis padres") || it.startsWith("Mi herman") || it.startsWith("Mi abuel") }) acts += "Familia"
        if ("Mi pareja" in people) acts += "Pareja"
        if ("Amigos" in people) acts += "Amigos"

        fun match(keys: Map<String, List<String>>) = keys.filter { (_, ks) -> ks.any { n.contains(norm(it)) } }.keys.toList()
        val anxious = anxietyWords.any { n.contains(it) }
        val anxietyHint = when {
            n.contains("ataque de ansiedad") || n.contains("crisis de ansiedad") || n.contains("ataque de panico") -> 8
            n.contains("mucha ansiedad") || n.contains("muy agobiad") || n.contains("fatal") -> 6
            anxious -> 4
            else -> 0
        }
        val finalPeople = people.filter { norm(it) !in ignored }.take(8)

        // Cómo te sentiste con cada persona: mira las frases donde aparece
        val sentences = norm(text).split(Regex("[.!?\\n;]+")).map { " " + it.replace(Regex("[^a-z0-9 ]"), " ") + " " }
        val feel = mutableMapOf<String, Int>()
        finalPeople.forEach { p ->
            val key = norm(p).removePrefix("mi ").removePrefix("mis ")
            val ss = sentences.filter { it.contains(key) }
            if (ss.isNotEmpty()) {
                val pos = ss.sumOf { s -> posWords.count { s.contains(it) } }
                val neg = ss.sumOf { s -> negWords.count { s.contains(it) } }
                if (pos > neg) feel[p] = 3 else if (neg > pos) feel[p] = 1
            }
        }

        return Result(
            finalPeople,
            places.filter { norm(it) !in ignored }.take(6),
            acts.toList(),
            emotions = match(emotionKeys),
            body = match(bodyKeys),
            triggers = if (anxious) match(triggerKeys) else emptyList(),
            coping = match(copingKeys),
            anxietyHint = anxietyHint,
            personFeel = feel,
        )
    }
}

data class Question(
    val id: String,
    val text: String,
    val tag: String,
    val withRating: Boolean,
    val hint: String,
)

object Questions {
    private fun personAvgMood(name: String, exclude: String): Pair<Int, Double>? {
        val days = Store.entries.filter { it.date != exclude && it.people.any { p -> p.equals(name, true) } }
        if (days.size < 3) return null
        return days.size to days.map { it.mood }.average()
    }

    /** Como mucho 3 preguntas cortas, según lo que has contado hoy. */
    fun generate(
        date: String,
        people: List<String>,
        places: List<String>,
        activities: Set<String>,
        events: Set<String>,
        anxiety: Int,
        anxietyDoing: String,
    ): List<Question> {
        val out = mutableListOf<Question>()
        val overall = Store.entries.filter { it.date != date }.map { it.mood }.average().takeIf { !it.isNaN() } ?: 3.0
        val evNorm = events.joinToString(" ") { Analyzer.norm(it) }

        // Terapia
        if ("Terapia" in activities || evNorm.contains("psicolog") || evNorm.contains("terapia")) {
            out += Question("therapy", "¿Qué habéis trabajado hoy en terapia?", "therapy", false, "Lo que te llevas de la sesión…")
            out += Question("task", "¿Te ha puesto alguna tarea para esta semana?", "task", false, "Una por línea. Te la recordaré en Inicio.")
        }

        // Registro rápido de hoy
        val ql = Store.quickLogsFor(date).maxByOrNull { it.intensity }
        if (ql != null && ql.intensity >= 4) {
            val what = (ql.doing + listOfNotNull(ql.place.ifBlank { null })).joinToString(", ").lowercase()
            out += Question(
                "ql", "A las ${ql.time} apuntaste ansiedad ${ql.intensity}/10${if (what.isNotBlank()) " ($what)" else ""}. ¿Cómo terminó?",
                "quicklog", false, "Qué hiciste, cuánto duró…"
            )
        } else if (anxiety >= 5 && anxietyDoing.isBlank()) {
            out += Question("anx", "¿Recuerdas qué pasó justo antes de que subiera la ansiedad?", "anxiety", false, "Un pensamiento, una conversación, un sitio…")
        }

        // Personas (con lo aprendido de días anteriores)
        people.take(2).forEach { p ->
            val hist = personAvgMood(p, date)
            val text = when {
                hist != null && hist.second <= overall - 0.6 ->
                    "Las últimas veces que estuviste con $p tu ánimo fue algo más bajo. ¿Cómo te has sentido hoy?"
                hist != null && hist.second >= overall + 0.6 ->
                    "Los días con $p sueles estar mejor 💜. ¿Qué tal hoy?"
                p == "Amigos" -> "¿Cómo te sentiste con tus amigos? ¿Estabas presente o con la cabeza en otra parte?"
                p.startsWith("Mi ") || p.startsWith("Mis ") -> "¿Cómo te sentiste con ${p.replaceFirstChar { it.lowercase() }}?"
                else -> "¿Cómo te sentiste con $p?"
            }
            out += Question("person:$p", text, "person:$p", true, "Si quieres, añade algo…")
        }

        // Actividades
        if ("Teletrabajo" in activities) {
            out += Question("act:Teletrabajo", "¿Cómo llevaste trabajar desde casa hoy? ¿Tranquilidad, aislamiento…?", "activity:Teletrabajo", true, "")
        } else if ("Trabajo" in activities && anxiety >= 4) {
            out += Question("act:Trabajo", "¿Algo del trabajo te removió hoy?", "activity:Trabajo", true, "")
        }
        if ("Deporte" in activities || evNorm.contains("crossfit") || evNorm.contains("gym")) {
            out += Question("act:Deporte", "¿Cómo te sentiste después de entrenar?", "activity:Deporte", true, "")
        }
        if ("Tomar algo" in activities && "Amigos" !in people) {
            out += Question("act:Tomar algo", "¿Qué tal el plan de tomar algo? ¿Disfrutaste o te costó?", "activity:Tomar algo", true, "")
        }
        places.firstOrNull { it != "Casa" && it != "Trabajo" && it != "Consulta" && it != "Transporte" }?.let { pl ->
            if (out.size < 3) out += Question("place:$pl", "¿Cómo te sentiste en $pl?", "place:$pl", true, "")
        }

        return out.distinctBy { it.id }.let { list ->
            // terapia + tarea cuentan como un bloque; máximo 3 preguntas en total (+ tarea)
            val core = list.filter { it.id != "task" }.take(3)
            val withTask = if (list.any { it.id == "task" } && core.any { it.id == "therapy" }) {
                val i = core.indexOfFirst { it.id == "therapy" }
                core.toMutableList().apply { add(i + 1, list.first { it.id == "task" }) }
            } else core
            withTask
        }
    }
}
