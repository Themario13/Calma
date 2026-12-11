package com.mario.calma.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mario.calma.data.Store

private fun familyColor(f: EmotionFamily): Color = when (f.name) {
    "Alegría" -> C.Gold
    "Calma" -> C.Teal
    "Amor" -> C.Rose
    "Sorpresa" -> C.Lavender
    "Tristeza" -> C.Sky
    "Miedo" -> Color(0xFFC3A6FF)
    "Enfado" -> Color(0xFFFF8A8A)
    "Vergüenza y culpa" -> C.Peach
    "Cansancio" -> Color(0xFFB8B3CF)
    else -> Color(0xFF9FD6A8)
}

/** Selector de emociones por familias: toca una familia y se despliegan las que van dentro. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmotionPicker(selected: Set<String>, onChange: (Set<String>) -> Unit) {
    var expanded by remember {
        mutableStateOf(emotionFamilies.filter { f -> selected.any { familyOf(it) == f } }.map { it.name }.toSet())
    }
    var custom by remember { mutableStateOf("") }

    fun toggle(v: String) = onChange(if (v in selected) selected - v else selected + v)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        listOf(true to "🌤️ Agradables", false to "🌧️ Difíciles").forEach { (pos, title) ->
            SectionLabel(title)
            emotionFamilies.filter { it.positive == pos }.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { f ->
                        val col = familyColor(f)
                        val count = selected.count { familyOf(it) == f }
                        val open = f.name in expanded
                        Row(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (count > 0) col.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.05f))
                                .border(1.dp, if (open || count > 0) col.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.1f), RoundedCornerShape(18.dp))
                                .clickable { expanded = if (open) expanded - f.name else expanded + f.name }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(f.emoji, fontSize = 22.sp)
                            Spacer(Modifier.width(8.dp))
                            Text(f.name, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), maxLines = 1)
                            if (count > 0) {
                                Box(
                                    Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(col),
                                    contentAlignment = Alignment.Center
                                ) { Text("$count", color = C.Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                            } else {
                                Text(if (open) "▴" else "▾", color = C.TextDim, fontSize = 14.sp)
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
                pair.forEach { f ->
                    AnimatedVisibility(
                        visible = f.name in expanded,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        val col = familyColor(f)
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(col.copy(alpha = 0.08f))
                                .padding(12.dp)
                        ) {
                            Text("${f.emoji} ${f.name}: ¿cuál exactamente?", color = C.TextDim, fontSize = 13.sp)
                            Spacer(Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Pill("${f.name} en general", f.name in selected, col) { toggle(f.name) }
                                f.subs.forEach { s -> Pill(s, s in selected, col) { toggle(s) } }
                            }
                        }
                    }
                }
            }
        }

        // Emociones propias
        val customs = (Store.customEmotions + selected.filter { it !in allEmotions }).distinct()
        SectionLabel("✍️ Con tus palabras")
        if (customs.isNotEmpty()) {
            PillGroup(customs, selected, C.Lavender) { toggle(it) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            CalmaField(custom, { custom = it }, "Otra emoción o sentimiento…", Modifier.weight(1f), singleLine = true)
            Spacer(Modifier.width(8.dp))
            SmallRound("+", custom.isNotBlank()) {
                val v = custom.trim().replaceFirstChar { it.uppercase() }
                Store.addCustomEmotion(v)
                onChange(selected + v)
                custom = ""
            }
        }
    }
}
