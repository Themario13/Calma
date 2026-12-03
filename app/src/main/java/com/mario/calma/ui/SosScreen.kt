package com.mario.calma.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val grounding = listOf(
    Triple("👀", "5 cosas que puedes VER", "Míralas con calma. Nómbralas en voz baja: su color, su forma."),
    Triple("✋", "4 cosas que puedes TOCAR", "La ropa, la silla, tu piel, el suelo bajo tus pies."),
    Triple("👂", "3 cosas que puedes OÍR", "Sonidos cerca y lejos. Tu propia respiración."),
    Triple("👃", "2 cosas que puedes OLER", "Si no notas ninguna, recuerda un olor que te guste."),
    Triple("👅", "1 cosa que puedes SABOREAR", "O una cosa buena que puedas decirte a ti."),
)

@Composable
fun SosScreen(onClose: () -> Unit, onSafe: () -> Unit, onQuick: () -> Unit) {
    var mode by remember { mutableIntStateOf(0) }
    BackHandler(onBack = onClose)
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        TopBar("Ansiedad ahora", onBack = onClose)
        Row(
            Modifier.padding(horizontal = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Pill("🌬️ Respirar", mode == 0, C.Rose) { mode = 0 }
            Pill("🖐️ 5-4-3-2-1", mode == 1, C.Rose) { mode = 1 }
        }
        AnimatedContent(mode, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "sos", modifier = Modifier.weight(1f)) { m ->
            if (m == 0) BreatheSos() else GroundingSos()
        }
        Column(
            Modifier.padding(horizontal = 22.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton("⚡ Apuntarlo", Modifier.weight(1f), onClick = onQuick)
                GradientButton("🕊️ Espacio seguro", Modifier.weight(1f), colors = listOf(C.Teal, C.Sky), onClick = onSafe)
            }
            Text(
                "Si sientes que no puedes más o piensas en hacerte daño, llama al 024 (gratuito, 24 h) o al 112.",
                color = C.TextDim.copy(alpha = 0.75f), fontSize = 12.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun BreatheSos() {
    val view = LocalView.current
    var elapsed by remember { mutableLongStateOf(0L) }
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    LaunchedEffect(Unit) {
        var last = withFrameMillis { it }
        while (true) {
            withFrameMillis { now ->
                elapsed += now - last
                last = now
            }
        }
    }
    val (scale, label) = breathPhase(elapsed, 4, 4, 6, 2)
    val cycles = (elapsed / 16000L).toInt()
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "La ansiedad sube, llega a un pico y baja.\nVa a pasar.",
            color = C.Text, fontFamily = Serif, fontSize = 20.sp, lineHeight = 28.sp, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        BreathingOrb(scale, null, label, listOf(C.Rose, Color(0xFFFFF0F6)))
        Spacer(Modifier.height(16.dp))
        Text(
            "Inhala 4 · Mantén 4 · Suelta 6 por la boca",
            color = C.TextDim, fontSize = 14.sp
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (cycles == 0) " " else "$cycles ${if (cycles == 1) "respiración" else "respiraciones"} completas",
            color = C.Rose, fontSize = 14.sp, fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun GroundingSos() {
    var i by remember { mutableIntStateOf(0) }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Title("Ancla tus sentidos")
        Label("Trae tu atención al presente, paso a paso. Tómate tu tiempo con cada uno.")
        AnimatedContent(i, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "g") { idx ->
            if (idx < grounding.size) {
                val (e, t, d) = grounding[idx]
                GlassCard(Modifier.fillMaxWidth(), tint = C.Rose) {
                    Text(e, fontSize = 48.sp)
                    Spacer(Modifier.height(10.dp))
                    Text(t, color = C.Text, fontSize = 22.sp, fontFamily = Serif)
                    Spacer(Modifier.height(8.dp))
                    Label(d)
                }
            } else {
                GlassCard(Modifier.fillMaxWidth(), tint = C.Teal) {
                    Text("💚", fontSize = 48.sp)
                    Spacer(Modifier.height(10.dp))
                    Text("Estás aquí. Estás a salvo.", color = C.Text, fontSize = 22.sp, fontFamily = Serif)
                    Spacer(Modifier.height(8.dp))
                    Label("Nota cómo está tu cuerpo ahora. Si lo necesitas, repite o ve a tu espacio seguro.")
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.align(Alignment.CenterHorizontally)) {
            repeat(grounding.size) { k -> Dot(if (k <= i) C.Rose else Color.White.copy(alpha = 0.15f), 8.dp) }
        }
        if (i < grounding.size) {
            GradientButton("Hecho", Modifier.fillMaxWidth(), colors = listOf(C.Rose, C.Peach)) { i++ }
        } else {
            GhostButton("Repetir", Modifier.fillMaxWidth()) { i = 0 }
        }
    }
}
