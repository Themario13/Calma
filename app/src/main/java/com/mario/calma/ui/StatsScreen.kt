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
import com.mario.calma.data.QuickLog
import com.mario.calma.data.Store
import com.mario.calma.data.groupStats
import com.mario.calma.data.hourBand
import com.mario.calma.data.inRange
import com.mario.calma.data.insights
import com.mario.calma.data.topCounts
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

private fun Double.f1(): String = "%.1f".format(ES, this)

@Composable
fun StatsScreen(onWeekly: () -> Unit) {
    var range by remember { mutableIntStateOf(30) }
    val today = Store.diaryDate()
    val from = today.minusDays(range - 1L)
    val es = Store.entries.filter { !it.localDate.isBefore(from) }.sortedBy { it.date }
    val ss = Store.sessions.filter { inRange(it.date, from, today) }
    val qls = Store.quickLogs.filter { inRange(it.date, from, today) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Title("Tus patrones", size = 34)
        GlassCard(tint = C.Lavender, onClick = onWeekly, padding = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🗓️", fontSize = 22.sp)
                Spacer(Modifier.width(12.dp))
                Text("Resumen de esta semana", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("→", color = C.Lavender, fontSize = 18.sp)
            }
        }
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
            StatsBody(es, ss, qls, from, range)
        }
    }
}

@Composable
private fun StatsBody(es: List<Entry>, ss: List<SafeSession>, qls: List<QuickLog>, from: LocalDate, range: Int) {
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

        val ins = insights(es, ss, qls)
        if (ins.isNotEmpty()) {
            GlassCard(tint = C.Gold) {
                SectionLabel("Lo que dicen tus datos")
                ins.forEach {
                    Spacer(Modifier.height(10.dp))
                    Text(it, color = C.Text, fontSize = 15.sp, lineHeight = 21.sp)
                }
            }
        }

        PeopleCard("Personas en tus días", groupStats(es, { it.people }, "person:").take(8), "👤")
        PeopleCard("Tu semana: cómo estás esos días", groupStats(es, { it.events }).take(6), "")
        PeopleCard("Lugares", groupStats(es, { it.places }).take(6), "📍")
        if (qls.isNotEmpty()) {
            FreqCard("Ansiedad apuntada al momento (${qls.size})", qls.groupingBy { hourBand(it.hour) }.eachCount().entries.sortedByDescending { it.value }.map { it.key.replaceFirstChar { c -> c.uppercase() } to it.value }, C.Peach)
        }
        FreqCard(
            "Familias de emociones",
            topCounts(es.map { e -> e.emotions.mapNotNull { familyOf(it)?.let { f -> "${f.emoji} ${f.name}" } }.distinct() }, 10),
            C.Lavender
        )
        FreqCard("Emociones más frecuentes", topCounts(es.map { it.emotions }, 8), C.Rose)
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

@Composable
private fun PeopleCard(title: String, items: List<com.mario.calma.data.GroupStat>, prefix: String) {
    if (items.isEmpty()) return
    GlassCard {
        SectionLabel(title)
        Spacer(Modifier.height(4.dp))
        Label("Ánimo y ansiedad medios los días en que aparece", color = C.TextDim.copy(alpha = 0.7f))
        items.forEach { g ->
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    (if (prefix.isNotEmpty()) "$prefix " else "") + g.name,
                    color = C.Text, fontSize = 15.sp, modifier = Modifier.weight(1f)
                )
                Text(moodOf(g.mood.roundToInt()).emoji, fontSize = 16.sp)
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(anxietyColor(g.anxiety.roundToInt()).copy(alpha = 0.2f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text("ans. " + "%.1f".format(ES, g.anxiety), color = anxietyColor(g.anxiety.roundToInt()), fontSize = 12.sp)
                }
                Spacer(Modifier.width(8.dp))
                Text("${g.days}d", color = C.TextDim, fontSize = 13.sp)
            }
        }
    }
}
