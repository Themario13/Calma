package com.mario.calma.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.mario.calma.data.Entry
import com.mario.calma.data.Store
import com.mario.calma.data.groupStats
import com.mario.calma.data.inRange
import com.mario.calma.data.insights
import com.mario.calma.data.topCounts
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Informe en PDF para llevar a terapia. */
object PdfExport {
    private val ES = Locale.forLanguageTag("es-ES")
    private const val W = 595
    private const val H = 842
    private const val M = 40f

    private const val PURPLE = 0xFF4B2F8F.toInt()
    private const val INK = 0xFF1E1A33.toInt()
    private const val GRAY = 0xFF6B6680.toInt()
    private const val TEAL = 0xFF17A58C.toInt()
    private const val ROSE = 0xFFE0567F.toInt()
    private const val LIGHT = 0xFFF3F0FB.toInt()

    private val moodNames = mapOf(1 to "Muy mal", 2 to "Mal", 3 to "Regular", 4 to "Bien", 5 to "Genial")

    private fun f1(d: Double) = "%.1f".format(ES, d)
    private fun short(d: LocalDate) = d.format(DateTimeFormatter.ofPattern("EEE d MMM", ES)).replaceFirstChar { it.uppercase() }
    private fun long(d: LocalDate) = d.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", ES)).replaceFirstChar { it.uppercase() }

    fun shareReport(ctx: Context, days: Int, name: String) {
        val file = create(ctx, days, name)
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", file)
        val i = Intent(Intent.ACTION_SEND)
            .setType("application/pdf")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_SUBJECT, "Resumen de mi diario emocional")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(i, "Compartir informe").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }

    fun create(ctx: Context, days: Int, name: String): File {
        val to = Store.diaryDate()
        val from = to.minusDays(days - 1L)
        val es = Store.entries.filter { !it.localDate.isBefore(from) && !it.localDate.isAfter(to) }.sortedBy { it.date }
        val ss = Store.sessions.filter { inRange(it.date, from, to) }
        val qls = Store.quickLogs.filter { inRange(it.date, from, to) }

        val doc = PdfDocument()
        val w = Writer(doc)
        w.newPage()

        // Cabecera
        val header = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, W.toFloat(), 110f, 0xFF1A1745.toInt(), 0xFF7A4BB8.toInt(), Shader.TileMode.CLAMP)
        }
        w.c.drawRect(0f, 0f, W.toFloat(), 110f, header)
        w.c.drawText("Resumen de mi diario emocional", M, 52f, paint(22f, Color.WHITE, true))
        w.c.drawText(
            (if (name.isNotBlank()) "$name  ·  " else "") + "${short(from)} – ${short(to)}",
            M, 80f, paint(12f, 0xFFDCD5F5.toInt())
        )
        w.y = 135f

        if (es.isEmpty()) {
            w.text("No hay entradas en este periodo.", 13f, INK)
            return w.finish(ctx)
        }

        // Resumen numérico
        val avgMood = es.map { it.mood }.average()
        val avgAnx = es.map { it.anxiety }.average()
        val boxes = listOf(
            "Días escritos" to "${es.size} de $days",
            "Ánimo medio" to "${f1(avgMood)} / 5",
            "Ansiedad media" to "${f1(avgAnx)} / 10",
            "Espacio seguro" to "${ss.size} sesiones",
        )
        val bw = (W - 2 * M - 3 * 10f) / 4
        boxes.forEachIndexed { i, (label, value) ->
            val x = M + i * (bw + 10f)
            w.c.drawRoundRect(RectF(x, w.y, x + bw, w.y + 58f), 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = LIGHT })
            w.c.drawText(label, x + 10f, w.y + 20f, paint(9.5f, GRAY))
            w.c.drawText(value, x + 10f, w.y + 44f, paint(15f, PURPLE, true))
        }
        w.y += 76f

        // Gráfica
        w.title("Ánimo y ansiedad")
        drawChart(w.c, es, from, days, M, w.y, W - 2 * M, 130f)
        w.y += 140f
        w.c.drawRect(M, w.y, M + 14f, w.y + 3f, Paint().apply { color = TEAL })
        w.c.drawText("Ánimo (1–5)", M + 20f, w.y + 5f, paint(9.5f, GRAY))
        w.c.drawRect(M + 100f, w.y - 4f, M + 108f, w.y + 6f, Paint().apply { color = ROSE; alpha = 150 })
        w.c.drawText("Ansiedad (0–10)", M + 114f, w.y + 5f, paint(9.5f, GRAY))
        w.y += 24f

        // Patrones
        val ins = insights(es, ss, qls)
        if (ins.isNotEmpty()) {
            w.title("Lo que muestran los datos")
            ins.forEach { w.bullet(stripEmoji(it)) }
            w.y += 6f
        }

        fun list(title: String, items: List<Pair<String, Int>>) {
            if (items.isEmpty()) return
            w.title(title)
            w.text(items.joinToString("   ·   ") { "${it.first} (${it.second})" }, 11f, INK)
            w.y += 6f
        }
        list("Emociones más frecuentes", topCounts(es.map { it.emotions }))
        list("Desencadenantes de la ansiedad", topCounts(es.map { it.triggers }))
        list("Sensaciones en el cuerpo", topCounts(es.map { it.body }, 5))
        list("Lo que hago para gestionarla", topCounts(es.map { it.coping }, 5))

        val ppl = groupStats(es, { it.people }, "person:").take(8)
        if (ppl.isNotEmpty()) {
            w.title("Personas que aparecen")
            ppl.forEach { p ->
                w.bullet("${p.name}: ${p.days} ${if (p.days == 1) "día" else "días"} · ánimo medio ${f1(p.mood)} · ansiedad ${f1(p.anxiety)}")
            }
            w.y += 6f
        }

        if (qls.isNotEmpty()) {
            w.title("Momentos de ansiedad apuntados al momento (${qls.size})")
            qls.sortedBy { it.timestamp }.takeLast(12).forEach { q ->
                val extra = (q.doing + listOfNotNull(q.place.ifBlank { null })).joinToString(", ")
                w.bullet("${short(LocalDate.parse(q.date))} ${q.time} · ${q.intensity}/10" +
                    (if (extra.isNotBlank()) " · $extra" else "") +
                    (if (q.thought.isNotBlank()) " · pensamiento: «${q.thought}»" else "") +
                    (if (q.note.isNotBlank()) " · ${q.note}" else ""))
            }
            w.y += 6f
        }

        // Pensamientos en momentos de ansiedad (registro de pensamientos)
        val thoughts = (es.filter { it.anxietyThought.isNotBlank() }.map { Triple(it.localDate, "${it.anxiety}/10", it.anxietyThought to it.thoughtBelief) } +
            qls.filter { it.thought.isNotBlank() }.map { Triple(LocalDate.parse(it.date), "${it.time} · ${it.intensity}/10", it.thought to it.belief) })
            .sortedBy { it.first }
        if (thoughts.isNotEmpty()) {
            w.title("Pensamientos en momentos de ansiedad")
            thoughts.forEach { (d, info, tb) ->
                w.bullet("${short(d)} (${info}): «${tb.first}»" + (if (tb.second >= 0) " — me lo creía ${tb.second}/10" else ""))
            }
            w.y += 6f
        }

        val notes = es.filter { it.therapyNote.isNotBlank() }
        val work = es.filter { it.therapyWork.isNotBlank() }
        val pending = Store.tasks.filter { !it.done }
        if (notes.isNotEmpty() || work.isNotEmpty() || pending.isNotEmpty()) {
            w.title("Para hablar en terapia")
            notes.forEach { w.bullet("${short(it.localDate)}: ${it.therapyNote}") }
            work.forEach { w.bullet("Trabajado en sesión (${short(it.localDate)}): ${it.therapyWork}") }
            if (pending.isNotEmpty()) w.bullet("Tareas pendientes: " + pending.joinToString("; ") { it.text })
            w.y += 6f
        }

        // Día a día
        w.title("Día a día")
        es.forEach { e -> entry(w, e) }

        return w.finish(ctx)
    }

    private fun entry(w: Writer, e: Entry) {
        w.ensure(60f)
        w.y += 4f
        w.text(long(e.localDate), 12.5f, PURPLE, bold = true, after = 2f)
        w.text(
            "Ánimo: ${moodNames[e.mood] ?: "-"}  ·  Ansiedad: ${e.anxiety}/10  ·  Sueño: ${f1(e.sleep.toDouble())} h  ·  Energía: ${e.energy}/5",
            10f, GRAY, after = 4f
        )
        fun line(label: String, v: String) {
            if (v.isNotBlank()) w.text("$label: $v", 10.5f, INK, indent = 8f, after = 3f)
        }
        line("Emociones", e.emotions.joinToString(", "))
        if (e.anxiety > 0) {
            line("Cuándo", e.anxietyWhen.joinToString(", "))
            line("Pensamiento", if (e.anxietyThought.isNotBlank()) "«${e.anxietyThought}»" + (if (e.thoughtBelief >= 0) " (me lo creía ${e.thoughtBelief}/10)" else "") else "")
            line("Qué hacía", e.anxietyDoing)
            line("Desencadenantes", e.triggers.joinToString(", "))
            line("Qué hice", (e.coping + listOfNotNull(e.copingText.ifBlank { null })).joinToString(" · "))
        }
        line("Cuerpo", e.body.joinToString(", "))
        line("Hoy he tenido", e.events.joinToString(", ") { stripEmoji(it) })
        line("Mi día", e.dayText)
        line("Personas", e.people.joinToString(", "))
        line("He notado", e.noticed)
        e.qas.filter { it.a.isNotBlank() || it.rating > 0 }.forEach { qa ->
            val r = when (qa.rating) { 1 -> " (mal)"; 2 -> " (normal)"; 3 -> " (bien)"; else -> "" }
            line(stripEmoji(qa.q).trim(), qa.a + r)
        }
        line("Lo bueno del día", e.gratitude.joinToString(" · "))
        line("Algo por mí", e.selfCare)
        w.y += 6f
        w.c.drawLine(M, w.y, W - M, w.y, Paint().apply { color = 0xFFE6E1F2.toInt(); strokeWidth = 1f })
        w.y += 6f
    }

    private fun drawChart(c: Canvas, es: List<Entry>, from: LocalDate, days: Int, x: Float, y: Float, cw: Float, ch: Float) {
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = LIGHT }
        c.drawRoundRect(RectF(x, y, x + cw, y + ch), 10f, 10f, bg)
        val grid = Paint().apply { color = 0xFFE2DCF0.toInt(); strokeWidth = 1f }
        for (k in 1..3) c.drawLine(x, y + ch * k / 4, x + cw, y + ch * k / 4, grid)
        val pad = 10f
        val step = if (days > 1) (cw - 2 * pad) / (days - 1) else 0f
        fun xOf(e: Entry) = x + pad + ChronoUnit.DAYS.between(from, e.localDate).toFloat() * step
        val barW = (step * 0.55f).coerceIn(2f, 12f)
        val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ROSE; alpha = 120 }
        es.forEach { e ->
            if (e.anxiety > 0) {
                val bh = (ch - 2 * pad) * e.anxiety / 10f
                c.drawRoundRect(RectF(xOf(e) - barW / 2, y + ch - pad - bh, xOf(e) + barW / 2, y + ch - pad), 3f, 3f, bar)
            }
        }
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TEAL; strokeWidth = 2.5f; style = Paint.Style.STROKE }
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TEAL }
        val path = Path()
        es.forEachIndexed { i, e ->
            val px = xOf(e)
            val py = y + pad + (ch - 2 * pad) * (1f - (e.mood - 1) / 4f)
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        if (es.size > 1) c.drawPath(path, line)
        es.forEach { e ->
            c.drawCircle(xOf(e), y + pad + (ch - 2 * pad) * (1f - (e.mood - 1) / 4f), 3f, dot)
        }
    }

    private fun stripEmoji(s: String): String =
        s.replace(Regex("[\\p{So}\\p{Cn}\\uFE0F\\u200D]|[\\uD800-\\uDBFF][\\uDC00-\\uDFFF]"), "").trim()

    private fun paint(size: Float, color: Int, bold: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    private class Writer(val doc: PdfDocument) {
        var page: PdfDocument.Page? = null
        lateinit var c: Canvas
        var y = M
        var n = 0

        fun newPage() {
            page?.let { doc.finishPage(it) }
            n++
            val p = doc.startPage(PdfDocument.PageInfo.Builder(W, H, n).create())
            page = p
            c = p.canvas
            c.drawColor(Color.WHITE)
            c.drawText("Calma · diario emocional · página $n", M, H - 20f, paint(8.5f, 0xFFA09AB5.toInt()))
            y = M
        }

        fun ensure(h: Float) {
            if (y + h > H - M - 10f) newPage()
        }

        fun title(t: String) {
            ensure(40f)
            y += 6f
            text(t, 14f, INK, bold = true, after = 6f)
        }

        fun bullet(t: String) {
            text("•  $t", 10.5f, INK, indent = 4f, after = 3f)
        }

        fun text(str: String, size: Float, color: Int, bold: Boolean = false, indent: Float = 0f, after: Float = 6f) {
            if (str.isEmpty()) return
            val tp = paint(size, color, bold)
            val width = (W - 2 * M - indent).toInt()
            val layout = StaticLayout.Builder.obtain(str, 0, str.length, tp, width)
                .setLineSpacing(2f, 1f)
                .build()
            for (i in 0 until layout.lineCount) {
                val top = layout.getLineTop(i)
                val lh = (layout.getLineBottom(i) - top).toFloat()
                ensure(lh)
                val start = layout.getLineStart(i)
                val end = layout.getLineEnd(i)
                val lineStr = str.substring(start, end).trimEnd('\n', ' ')
                c.drawText(lineStr, M + indent, y + (layout.getLineBaseline(i) - top), tp)
                y += lh
            }
            y += after
        }

        fun finish(ctx: Context): File {
            page?.let { doc.finishPage(it) }
            page = null
            val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val f = File(dir, "Calma-resumen-${Store.diaryDate()}.pdf")
            FileOutputStream(f).use { doc.writeTo(it) }
            doc.close()
            return f
        }
    }
}
