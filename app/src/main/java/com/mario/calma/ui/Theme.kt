package com.mario.calma.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object C {
    val Bg1 = Color(0xFF0B0D21)
    val Bg2 = Color(0xFF16143D)
    val Bg3 = Color(0xFF2A1C55)
    val Lavender = Color(0xFFB4A0FF)
    val Teal = Color(0xFF6EE7D2)
    val Peach = Color(0xFFFFB38A)
    val Rose = Color(0xFFFF9EC7)
    val Sky = Color(0xFF8EC5FF)
    val Gold = Color(0xFFFFD98A)
    val Text = Color(0xFFF4F2FF)
    val TextDim = Color(0xFFB9B4D6)
    val Ink = Color(0xFF15122E)
}

val Serif = FontFamily.Serif

data class Mood(val value: Int, val emoji: String, val label: String, val color: Color)

val Moods = listOf(
    Mood(1, "😣", "Muy mal", Color(0xFFFF8A8A)),
    Mood(2, "😔", "Mal", Color(0xFFFFB38A)),
    Mood(3, "😐", "Regular", Color(0xFFFFD98A)),
    Mood(4, "🙂", "Bien", Color(0xFF9BE8A8)),
    Mood(5, "😄", "Genial", Color(0xFF6EE7D2)),
)

fun moodOf(v: Int): Mood = Moods.firstOrNull { it.value == v } ?: Moods[2]

fun anxietyColor(v: Int): Color {
    val f = (v.coerceIn(0, 10)) / 10f
    return if (f < 0.5f) lerp(C.Teal, C.Gold, f * 2) else lerp(C.Gold, Color(0xFFFF7A90), (f - 0.5f) * 2)
}

fun anxietyLabel(v: Int): String = when (v) {
    0 -> "Nada"
    in 1..3 -> "Leve"
    in 4..6 -> "Moderada"
    in 7..8 -> "Alta"
    else -> "Muy alta"
}

@Composable
fun CalmaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = C.Lavender,
            onPrimary = C.Ink,
            secondary = C.Teal,
            background = C.Bg1,
            surface = C.Bg2,
            onBackground = C.Text,
            onSurface = C.Text,
            surfaceVariant = Color(0xFF2A2752),
            onSurfaceVariant = C.TextDim,
        ),
        content = content,
    )
}

@Composable
fun CalmaBackground(content: @Composable BoxScope.() -> Unit) {
    val t = rememberInfiniteTransition(label = "bg")
    val a by t.animateFloat(
        0f, 1f, infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Reverse), label = "a"
    )
    val b by t.animateFloat(
        0f, 1f, infiniteRepeatable(tween(23000, easing = LinearEasing), RepeatMode.Reverse), label = "b"
    )
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(C.Bg1, C.Bg2, C.Bg3)))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            fun blob(cx: Float, cy: Float, r: Float, col: Color) {
                drawCircle(
                    Brush.radialGradient(
                        listOf(col.copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(cx, cy), radius = r
                    ),
                    radius = r, center = Offset(cx, cy)
                )
            }
            blob(w * (0.1f + 0.35f * a), h * (0.10f + 0.10f * b), w * 0.75f, C.Lavender)
            blob(w * (0.95f - 0.3f * b), h * (0.45f + 0.15f * a), w * 0.65f, C.Teal)
            blob(w * (0.25f + 0.45f * b), h * (0.92f - 0.10f * a), w * 0.75f, C.Rose)
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 20.dp,
    tint: Color = Color.White,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier
            .clip(shape)
            .background(Brush.linearGradient(listOf(tint.copy(alpha = 0.11f), tint.copy(alpha = 0.04f))))
            .border(
                1.dp,
                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f))),
                shape
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content
    )
}

@Composable
fun GradientButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: List<Color> = listOf(C.Lavender, C.Rose),
    onClick: () -> Unit,
) {
    Box(
        modifier
            .height(56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.horizontalGradient(
                    if (enabled) colors else listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.12f))
                )
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        FitText(text, if (enabled) C.Ink else C.TextDim, FontWeight.SemiBold)
    }
}

/** Texto de botón en una sola línea: si no cabe, reduce la letra. */
@Composable
fun FitText(text: String, color: Color, weight: FontWeight) {
    var size by remember(text) { mutableFloatStateOf(16f) }
    var ready by remember(text) { mutableStateOf(false) }
    Text(
        text,
        color = color,
        fontWeight = weight,
        fontSize = size.sp,
        maxLines = 1,
        softWrap = false,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        modifier = Modifier.drawWithContent { if (ready) drawContent() },
        onTextLayout = { r ->
            if (r.hasVisualOverflow && size > 11f) size -= 1f else ready = true
        }
    )
}

@Composable
fun GhostButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(56.dp)
            .clip(RoundedCornerShape(28.dp))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(28.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        FitText(text, C.Text, FontWeight.Medium)
    }
}

@Composable
fun Pill(text: String, selected: Boolean, accent: Color = C.Lavender, onClick: () -> Unit) {
    val bg by animateColorAsState(
        if (selected) accent.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.07f), label = "pill"
    )
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(
                1.dp,
                if (selected) Color.Transparent else Color.White.copy(alpha = 0.14f),
                RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Text(
            text,
            color = if (selected) C.Ink else C.Text,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PillGroup(
    options: List<String>,
    selected: Set<String>,
    accent: Color = C.Lavender,
    onToggle: (String) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { opt -> Pill(opt, opt in selected, accent) { onToggle(opt) } }
    }
}

@Composable
fun CalmaField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    minLines: Int = 3,
    singleLine: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = { Text(placeholder, color = C.TextDim.copy(alpha = 0.6f)) },
        minLines = if (singleLine) 1 else minLines,
        singleLine = singleLine,
        shape = RoundedCornerShape(18.dp),
        textStyle = TextStyle(fontSize = 16.sp, color = C.Text),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = C.Lavender,
            unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
            focusedTextColor = C.Text,
            unfocusedTextColor = C.Text,
            cursorColor = C.Lavender,
            focusedContainerColor = Color.White.copy(alpha = 0.05f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.03f),
        )
    )
}

@Composable
fun CalmaSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    color: Color,
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = range,
        steps = steps,
        colors = SliderDefaults.colors(
            thumbColor = color,
            activeTrackColor = color,
            inactiveTrackColor = Color.White.copy(alpha = 0.12f),
            activeTickColor = Color.Transparent,
            inactiveTickColor = Color.Transparent,
        )
    )
}

@Composable
fun Title(
    text: String,
    modifier: Modifier = Modifier,
    size: Int = 28,
    textAlign: androidx.compose.ui.text.style.TextAlign? = null,
) {
    Text(
        text,
        modifier = modifier,
        textAlign = textAlign,
        fontFamily = Serif,
        fontSize = size.sp,
        lineHeight = (size + 6).sp,
        color = C.Text,
        fontWeight = FontWeight.Medium
    )
}

@Composable
fun Label(text: String, modifier: Modifier = Modifier, color: Color = C.TextDim) {
    Text(text, modifier = modifier, color = color, fontSize = 14.sp, lineHeight = 20.sp)
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        color = C.TextDim,
        fontSize = 12.sp,
        letterSpacing = 1.5.sp,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
fun TopBar(title: String, onBack: () -> Unit, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás", tint = C.Text)
        }
        Text(
            title,
            color = C.Text,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        trailing()
    }
}

@Composable
fun Dot(color: Color, size: Dp = 10.dp) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
    )
}
