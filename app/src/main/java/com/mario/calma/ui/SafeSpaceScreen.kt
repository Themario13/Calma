package com.mario.calma.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mario.calma.audio.Ambient
import com.mario.calma.audio.Voice
import com.mario.calma.data.Prefs
import com.mario.calma.data.SafeSession
import com.mario.calma.data.Store
import kotlin.math.roundToInt

fun vibrate(ctx: Context, ms: Long = 350) {
    try {
        val v: Vibrator = if (Build.VERSION.SDK_INT >= 31) {
            ctx.getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
    } catch (_: Exception) {
    }
}

/** Fase de respiración: devuelve (escala 0..1, texto). */
fun breathPhase(ms: Long, inhale: Int, hold1: Int, exhale: Int, hold2: Int): Pair<Float, String> {
    val cycle = (inhale + hold1 + exhale + hold2) * 1000L
    val t = (ms % cycle).toFloat() / 1000f
    return when {
        t < inhale -> ease(t / inhale) to "Inhala"
        t < inhale + hold1 -> 1f to "Mantén"
        t < inhale + hold1 + exhale -> (1f - ease((t - inhale - hold1) / exhale)) to "Suelta"
        else -> 0f to "Pausa"
    }
}

private fun ease(x: Float): Float = (0.5f - 0.5f * kotlin.math.cos(Math.PI * x).toFloat())

@Composable
fun BreathingOrb(scale: Float, progress: Float?, label: String, colors: List<Color>, modifier: Modifier = Modifier) {
    Box(modifier.size(300.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2, size.height / 2)
            val maxR = size.minDimension / 2 * 0.78f
            val r = maxR * (0.55f + 0.45f * scale)
            // halo
            drawCircle(
                Brush.radialGradient(listOf(colors[0].copy(alpha = 0.35f), Color.Transparent), c, r * 1.45f),
                r * 1.45f, c
            )
            // orbe
            drawCircle(
                Brush.radialGradient(
                    listOf(colors[1].copy(alpha = 0.95f), colors[0].copy(alpha = 0.75f), colors[0].copy(alpha = 0.25f)),
                    Offset(c.x - r * 0.3f, c.y - r * 0.35f), r * 1.4f
                ),
                r, c
            )
            drawCircle(Color.White.copy(alpha = 0.25f), r, c, style = Stroke(1.5.dp.toPx()))
            // anillo de progreso
            if (progress != null) {
                val ringR = size.minDimension / 2 - 6.dp.toPx()
                val tl = Offset(c.x - ringR, c.y - ringR)
                drawArc(
                    Color.White.copy(alpha = 0.08f), 0f, 360f, false, tl, Size(ringR * 2, ringR * 2),
                    style = Stroke(5.dp.toPx())
                )
                drawArc(
                    Brush.sweepGradient(listOf(colors[0], colors[1], colors[0]), c),
                    -90f, 360f * progress, false, tl, Size(ringR * 2, ringR * 2),
                    style = Stroke(5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        Text(label, color = C.Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
    }
}

fun safePrompts(p: Prefs, minutes: Int): List<Pair<Float, String>> {
    val where = p.placeWhere.trim()
    val see = p.placeSee.trim()
    val hear = p.placeHear.trim()
    val feel = p.placeFeel.trim()
    val smell = p.placeSmell.trim()
    if (minutes <= 1) {
        return listOf(
            0.00f to "Haz tu seña con las manos.",
            0.15f to "Inhala cuando el círculo crece, suelta cuando se hace pequeño.",
            0.45f to (if (where.isNotEmpty()) "Vuelve un momento a $where." else "Vuelve un momento a tu lugar seguro."),
            0.75f to "Aquí estás a salvo. Tu seña te trae de vuelta.",
        )
    }
    val list = mutableListOf(
        0.00f to "Busca una postura cómoda y haz tu seña con las manos.",
        0.07f to "Sigue el círculo: inhala cuando crece, suelta cuando se hace pequeño.",
        0.18f to (if (where.isNotEmpty()) "Si quieres, cierra los ojos. Estás en $where." else "Si quieres, cierra los ojos. Deja que aparezca tu espacio seguro."),
        0.32f to (if (see.isNotEmpty()) "Mira a tu alrededor: $see." else "¿Qué ves allí? Colores, luz, formas…"),
        0.45f to (if (hear.isNotEmpty()) "Escucha: $hear." else "¿Qué escuchas? Deja que esos sonidos te envuelvan."),
        0.58f to (if (feel.isNotEmpty()) "Nota en tu cuerpo: $feel." else "¿Qué sientes en la piel? La temperatura, el aire, las texturas."),
    )
    if (smell.isNotEmpty()) list += 0.66f to "Respira ese olor: $smell."
    list += 0.74f to "Nota tu seña entre las manos. Aquí estás a salvo."
    list += 0.85f to "Guarda esta sensación. Tu seña te traerá de vuelta cuando la necesites."
    list += 0.94f to "Poco a poco vuelve al presente. Mueve los dedos. Respira."
    return list
}

private enum class SafePhase { Setup, Running, Done }

@Composable
fun SafeSpaceScreen(prefs: Prefs, initialMinutes: Int, onClose: () -> Unit, onEditPlace: () -> Unit) {
    val ctx = LocalContext.current
    val view = LocalView.current
    var phase by remember { mutableStateOf(SafePhase.Setup) }
    var minutes by remember { mutableIntStateOf(if (initialMinutes > 0) initialMinutes else prefs.safeMinutes) }
    var voiceOn by remember { mutableStateOf(prefs.voiceOn) }
    var sound by remember { mutableStateOf(prefs.sound) }
    val prompts = remember(minutes) { safePrompts(prefs, minutes) }
    val voice = remember { Voice(ctx) }
    DisposableEffect(Unit) { onDispose { voice.shutdown() } }
    var before by remember { mutableFloatStateOf(5f) }
    var after by remember { mutableFloatStateOf(3f) }
    var elapsed by remember { mutableLongStateOf(0L) }
    var paused by remember { mutableStateOf(false) }
    var savedSession by remember { mutableStateOf(false) }
    val total = minutes * 60_000L
    val sign = prefs.sign.trim()

    BackHandler(onBack = onClose)

    DisposableEffect(phase) {
        view.keepScreenOn = phase == SafePhase.Running
        onDispose { view.keepScreenOn = false }
    }

    DisposableEffect(phase, paused, sound) {
        val amb = Ambient(sound)
        if (phase == SafePhase.Running && !paused) amb.start()
        onDispose { amb.stop() }
    }

    LaunchedEffect(phase, paused) {
        if (phase != SafePhase.Running || paused) return@LaunchedEffect
        var last = withFrameMillis { it }
        var lastPrompt = -1
        while (elapsed < total) {
            withFrameMillis { now ->
                elapsed += (now - last)
                last = now
            }
            val idx = prompts.indexOfLast { elapsed.toFloat() / total >= it.first }
            if (idx != lastPrompt) {
                if (lastPrompt != -1) vibrate(ctx, 60)
                lastPrompt = idx
                if (voiceOn && idx >= 0) voice.say(prompts[idx].second)
            }
        }
        vibrate(ctx, 500)
        if (voiceOn) voice.say("Has vuelto. Bien hecho.")
        phase = SafePhase.Done
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        TopBar("Espacio seguro", onBack = onClose)
        AnimatedContent(phase, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "safe") { ph ->
            when (ph) {
                SafePhase.Setup -> Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Title("Vuelve a tu lugar seguro")
                    Label("Unos minutos para ti: tu seña, tu respiración y ese lugar donde te sientes a salvo.")
                    GlassCard(tint = C.Teal) {
                        Text("🤲  Tu seña", color = C.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (sign.isNotEmpty()) sign else "Haz la seña con las manos que te enseñó tu psicóloga. Puedes describirla en Ajustes para verla aquí.",
                            color = if (sign.isNotEmpty()) C.Text else C.TextDim,
                            fontSize = 15.sp, lineHeight = 21.sp,
                            fontStyle = if (sign.isNotEmpty()) FontStyle.Italic else FontStyle.Normal
                        )
                    }
                    GlassCard {
                        SectionLabel("Duración")
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1, 3, 5, 10).forEach { m ->
                                Pill("$m min", minutes == m, C.Teal) { minutes = m }
                            }
                        }
                    }
                    GlassCard(onClick = onEditPlace) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("🏝️", fontSize = 22.sp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Mi lugar seguro", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                Label(
                                    if (prefs.placeWhere.isNotBlank()) prefs.placeWhere
                                    else "Descríbelo y la sesión te lo recordará con tus palabras"
                                )
                            }
                            Text("Editar", color = C.Lavender, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    GlassCard {
                        SectionLabel("Durante la sesión")
                        Spacer(Modifier.height(10.dp))
                        Pill(if (voiceOn) "🔈 Voz guía: sí" else "🔇 Voz guía: no", voiceOn, C.Teal) {
                            voiceOn = !voiceOn; prefs.voiceOn = voiceOn
                        }
                        Spacer(Modifier.height(12.dp))
                        Label("Sonido de fondo")
                        Spacer(Modifier.height(8.dp))
                        PillGroup(
                            listOf("Silencio", "🌧️ Lluvia", "🌊 Mar", "🌫️ Profundo"),
                            setOf(soundLabel(sound)), C.Teal
                        ) { l ->
                            sound = soundKey(l); prefs.sound = sound
                        }
                    }
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("¿Cuánta tensión notas ahora?", color = C.Text, fontSize = 16.sp, modifier = Modifier.weight(1f))
                            Text("${before.roundToInt()}/10", color = anxietyColor(before.roundToInt()), fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        }
                        CalmaSlider(before, { before = it }, 0f..10f, 9, anxietyColor(before.roundToInt()))
                    }
                    GradientButton("Empezar", Modifier.fillMaxWidth(), colors = listOf(C.Teal, C.Sky)) {
                        if (minutes > 1) prefs.safeMinutes = minutes
                        elapsed = 0L
                        paused = false
                        phase = SafePhase.Running
                    }
                    Spacer(Modifier.height(12.dp))
                }

                SafePhase.Running -> {
                    val (scale, label) = breathPhase(elapsed, 4, 2, 6, 0)
                    val prompt = prompts.lastOrNull { elapsed.toFloat() / total >= it.first }?.second ?: ""
                    val remaining = ((total - elapsed).coerceAtLeast(0) / 1000).toInt()
                    Column(
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(Modifier.weight(0.6f))
                        AnimatedContent(prompt, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "prompt") { p ->
                            Text(
                                p, color = C.Text, fontFamily = Serif, fontSize = 21.sp, lineHeight = 29.sp,
                                textAlign = TextAlign.Center, modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 90.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        BreathingOrb(
                            scale = scale,
                            progress = elapsed.toFloat() / total,
                            label = if (paused) "Pausa" else label,
                            colors = listOf(C.Teal, Color(0xFFE8FFF9)),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text("%d:%02d".format(remaining / 60, remaining % 60), color = C.TextDim, fontSize = 18.sp)
                        if (sign.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text("🤲 $sign", color = C.TextDim.copy(alpha = 0.8f), fontSize = 13.sp, textAlign = TextAlign.Center, maxLines = 2)
                        }
                        Spacer(Modifier.weight(1f))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            GhostButton(if (paused) "Seguir" else "Pausar", Modifier.weight(1f)) { paused = !paused }
                            GhostButton("Terminar", Modifier.weight(1f)) { phase = SafePhase.Done }
                        }
                    }
                }

                SafePhase.Done -> Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(20.dp))
                    Text("🕊️", fontSize = 64.sp)
                    Title(if (savedSession) "Bien hecho" else "Has vuelto", textAlign = TextAlign.Center)
                    if (!savedSession) {
                        Label("Antes de irte… ¿cuánta tensión notas ahora?")
                        GlassCard(Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Ahora", color = C.Text, fontSize = 16.sp, modifier = Modifier.weight(1f))
                                Text("${after.roundToInt()}/10", color = anxietyColor(after.roundToInt()), fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                            }
                            CalmaSlider(after, { after = it }, 0f..10f, 9, anxietyColor(after.roundToInt()))
                        }
                        GradientButton("Guardar sesión", Modifier.fillMaxWidth(), colors = listOf(C.Teal, C.Sky)) {
                            val mins = ((elapsed / 60_000.0).roundToInt()).coerceAtLeast(1)
                            Store.addSession(
                                SafeSession(
                                    timestamp = System.currentTimeMillis(),
                                    date = Store.diaryDate().toString(),
                                    minutes = mins,
                                    before = before.roundToInt(),
                                    after = after.roundToInt()
                                )
                            )
                            savedSession = true
                        }
                    } else {
                        val diff = before.roundToInt() - after.roundToInt()
                        Text(
                            when {
                                diff > 0 -> "Tu tensión ha bajado $diff ${if (diff == 1) "punto" else "puntos"}. Tu cuerpo sabe volver a la calma. 💚"
                                diff == 0 -> "A veces la calma llega despacio. Lo importante es que te has dado este momento. 💚"
                                else -> "Hoy está costando, y está bien. Si lo necesitas, prueba el SOS de ansiedad o habla con alguien de confianza. 💚"
                            },
                            color = C.TextDim, fontSize = 16.sp, lineHeight = 23.sp, textAlign = TextAlign.Center
                        )
                        GhostButton("Volver", Modifier.fillMaxWidth(), onClick = onClose)
                    }
                }
            }
        }
    }
}

private fun soundLabel(k: String) = when (k) {
    "rain" -> "🌧️ Lluvia"
    "sea" -> "🌊 Mar"
    "deep" -> "🌫️ Profundo"
    else -> "Silencio"
}

private fun soundKey(l: String) = when (l) {
    "🌧️ Lluvia" -> "rain"
    "🌊 Mar" -> "sea"
    "🌫️ Profundo" -> "deep"
    else -> "none"
}
