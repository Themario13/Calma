package com.mario.calma.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mario.calma.data.Entry
import com.mario.calma.data.SafeSession
import com.mario.calma.data.Store
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

private fun Double.f1(): String = "%.1f".format(ES, this)

fun topCounts(lists: List<List<String>>, n: Int = 6): List<Pair<String, Int>> =
    lists.flatten().groupingBy { it }.eachCount().entries
        .sortedByDescending { it.value }.take(n).map { it.key to it.value }

fun insights(es: List<Entry>, ss: List<SafeSession>): List<String> {
    val out = mutableListOf<String>()
    // Sueño vs ansiedad
    val low = es.filter { it.sleep < 7f }
    val high = es.filter { it.sleep >= 7f }
    if (low.size >= 2 && high.size >= 2) {
        val a = low.map { it.anxiety }.average()
        val b = high.map { it.anxiety }.average()
        if (a - b >= 1.0) out += "😴 Los días que duermes menos de 7 h tu ansiedad media es ${a.f1()}, frente a ${b.f1()} cuando descansas más."
        else if (b - a >= 1.0) out += "😴 Curioso: tu ansiedad es algo mayor los días que duermes más (${b.f1()} vs ${a.f1()})."
    }
    // Actividad que más sube el ánimo
    val avgMood = es.map { it.mood }.average()
    val acts = es.flatMap { it.activities }.distinct()
    val best = acts.mapNotNull { act ->
        val with = es.filter { act in it.activities }
        if (with.size >= 2) act to with.map { it.mood }.average() else null
    }.maxByOrNull { it.second }
    if (best != null && best.second - avgMood >= 0.4) {
        out += "🌱 Los días con «${best.first}» tu ánimo medio sube a ${best.second.f1()} (tu media es ${avgMood.f1()})."
    }
    val worst = acts.mapNotNull { act ->
        val with = es.filter { act in it.activities }
        if (with.size >= 2) act to with.map { it.anxiety }.average() else null
    }.maxByOrNull { it.second }
    val avgAnx = es.map { it.anxiety }.average()
    if (worst != null && worst.second - avgAnx >= 1.0) {
        out += "⚠️ Los días con «${worst.first}» tu ansiedad tiende a ser más alta (${worst.second.f1()} vs ${avgAnx.f1()})."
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
        if (d > 0.3) out += "💚 De media, tu tensión baja ${d.f1()} puntos después de cada sesión de espacio seguro."
    }
    // Momento del día
    val whenTop = topCounts(es.map { it.anxietyWhen }, 1).firstOrNull()
    if (whenTop != null && whenTop.second >= 2) out += "🕐 Tu ansiedad aparece sobre todo «${whenTop.first.lowercase()}»."
    return out
}

@Composable
fun StatsScreen() {
    var range by remember { mutableIntStateOf(30) }
    val today = Store.diaryDate()
    val from = today.minusDays(range - 1L)
    val es = Store.entries.filter { !it.localDate.isBefore(from) }.sortedBy { it.date }
    val ss = Store.sessions.filter { runCatching { !LocalDate.parse(it.date).isBefore(from) }.getOrDefault(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Title("Tus patrones", size = 34)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(7 to "7 días", 30 to "30 días", 90 to "3 meses").forEach { (d, l) ->
                Pill(l, range == d) { range = d }
            }
        }

        if (es.isEmpty()) {
            GlassCard {
                Text("✨", fontSize = 30.sp)
                Spacer(Modifier.height(8.dp))
                Text("Aún no hay datos en este periodo", color = C.Text, fontSize = 16.sp)
                Label("Cuantas más noches escribas, más cosas podrás descubrir sobre ti.")
            }
        } else {
            StatsBody(es, ss, from, range)
        }
    }
}

@Composable
private fun StatsBody(es: List<Entry>, ss: List<SafeSession>, from: LocalDate, range: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        val avgMood = es.map { it.mood }.average()
        val avgAnx = es.map { it.anxiety }.average()
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatChip("Ánimo medio", moodOf(avgMood.roundToInt()).emoji + " " + avgMood.f1(), moodOf(avgMood.roundToInt()).color, Modifier.weight(1f))
            StatChip("Ansiedad media", avgAnx.f1(), anxietyColor(avgAnx.roundToInt()), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatChip("Días escritos", "${es.size}/$range", C.Lavender, Modifier.weight(1f))
            StatChip("Racha", "🔥 ${Store.streak()}", C.Peach, Modifier.weight(1f))
            StatChip("Esp. seguro", "🕊️ ${ss.size}", C.Teal, Modifier.weight(1f))
        }

        GlassCard {
            SectionLabel("Ánimo y ansiedad")
            Spacer(Modifier.height(14.dp))
            TrendChart(es, from, range)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(14.dp, 3.dp).background(C.Teal))
                Spacer(Modifier.width(6.dp))
                Label("Ánimo")
                Spacer(Modifier.width(16.dp))
                Box(Modifier.size(8.dp, 12.dp).clip(RoundedCornerShape(3.dp)).background(C.Rose.copy(alpha = 0.6f)))
                Spacer(Modifier.width(6.dp))
                Label("Ansiedad")
            }
        }

        val ins = insights(es, ss)
        if (ins.isNotEmpty()) {
            GlassCard(tint = C.Gold) {
                SectionLabel("Lo que dicen tus datos")
                ins.forEach {
                    Spacer(Modifier.height(10.dp))
                    Text(it, color = C.Text, fontSize = 15.sp, lineHeight = 21.sp)
                }
            }
        }

        FreqCard("Emociones más frecuentes", topCounts(es.map { it.emotions }), C.Rose)
        FreqCard("Lo que más te genera ansiedad", topCounts(es.map { it.triggers }), C.Peach)
        FreqCard("Lo que notas en el cuerpo", topCounts(es.map { it.body }, 5), C.Sky)
        FreqCard("Lo que haces para gestionarla", topCounts(es.map { it.coping }, 5), C.Teal)
    }
}

@Composable
private fun FreqCard(title: String, items: List<Pair<String, Int>>, color: Color) {
    if (items.isEmpty()) return
    val max = items.maxOf { it.second }.toFloat()
    GlassCard {
        SectionLabel(title)
        items.forEach { (k, v) ->
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(k, color = C.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Text("$v", color = color, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(5.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.06f))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(v / max)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.6f), color)))
                )
            }
        }
    }
}

@Composable
private fun TrendChart(es: List<Entry>, from: LocalDate, days: Int) {
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(170.dp)
    ) {
        val w = size.width
        val h = size.height
        val padX = 8.dp.toPx()
        val padT = 8.dp.toPx()
        val plotH = h - padT
        for (k in 0..4) {
            val y = padT + plotH * k / 4f
            drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, y), Offset(w, y), 1.dp.toPx())
        }
        val step = if (days > 1) (w - 2 * padX) / (days - 1) else 0f
        fun xOf(e: Entry) = padX + ChronoUnit.DAYS.between(from, e.localDate).toFloat() * step
        val barW = (step * 0.55f).coerceIn(2.dp.toPx(), 14.dp.toPx())
        es.forEach { e ->
            if (e.anxiety > 0) {
                val bh = plotH * e.anxiety / 10f
                drawRoundRect(
                    anxietyColor(e.anxiety).copy(alpha = 0.5f),
                    topLeft = Offset(xOf(e) - barW / 2, h - bh),
                    size = Size(barW, bh),
                    cornerRadius = CornerRadius(barW / 2, barW / 2)
                )
            }
        }
        val pts = es.map { e -> Offset(xOf(e), padT + plotH * (1f - (e.mood - 1) / 4f)) }
        if (pts.size >= 2) {
            val path = Path()
            path.moveTo(pts[0].x, pts[0].y)
            for (k in 1 until pts.size) {
                val p0 = pts[k - 1]
                val p1 = pts[k]
                val cx = (p0.x + p1.x) / 2
                path.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
            drawPath(path, C.Teal, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
        }
        pts.forEach {
            drawCircle(C.Teal, 4.5.dp.toPx(), it)
            drawCircle(C.Ink, 2.dp.toPx(), it)
        }
    }
}
