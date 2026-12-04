package com.mario.calma.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mario.calma.data.Prefs
import com.mario.calma.data.Store
import com.mario.calma.notif.Reminders

enum class Tab(val emoji: String, val label: String) {
    Home("🌙", "Inicio"),
    History("📖", "Diario"),
    Stats("✨", "Patrones"),
    Settings("⚙️", "Ajustes"),
}

sealed interface Overlay {
    data class CheckIn(val date: String) : Overlay
    data class Safe(val minutes: Int = 0) : Overlay
    data object Sos : Overlay
    data class Detail(val date: String) : Overlay
    data object Quick : Overlay
    data object Routine : Overlay
    data object SafePlace : Overlay
    data object Weekly : Overlay
    data object Morning : Overlay
}

@Composable
fun CalmaApp(openRequest: MutableState<String?>, locked: MutableState<Boolean>) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var onboarded by remember { mutableStateOf(prefs.onboarded) }
    var tab by remember { mutableStateOf(Tab.Home) }
    var overlay by remember { mutableStateOf<Overlay?>(null) }
    var permTick by remember { mutableIntStateOf(0) }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permTick++
        Reminders.scheduleAll(ctx)
    }
    val askNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    val req = openRequest.value
    LaunchedEffect(req) {
        when (req) {
            Reminders.KIND_DIARY -> overlay = Overlay.CheckIn(Store.diaryDate().toString())
            Reminders.KIND_SAFE -> overlay = Overlay.Safe()
            Reminders.KIND_SIGN -> overlay = Overlay.Safe(1)
            Reminders.KIND_WEEKLY -> overlay = Overlay.Weekly
            Reminders.KIND_MORNING -> overlay = Overlay.Morning
            Reminders.OPEN_QUICK -> overlay = Overlay.Quick
            Reminders.OPEN_SOS -> overlay = Overlay.Sos
        }
        if (req != null) openRequest.value = null
    }

    CalmaBackground {
        if (!onboarded) {
            OnboardingScreen(prefs) {
                prefs.onboarded = true
                onboarded = true
                askNotifications()
            }
        } else if (locked.value) {
            LockScreen(prefs) { locked.value = false }
        } else {
            BackHandler(enabled = overlay == null && tab != Tab.Home) { tab = Tab.Home }
            BackHandler(enabled = overlay != null) { overlay = null }

            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    AnimatedContent(
                        targetState = tab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "tab"
                    ) { t ->
                        when (t) {
                            Tab.Home -> HomeScreen(prefs = prefs, open = { overlay = it })
                            Tab.History -> HistoryScreen(
                                onOpen = { overlay = Overlay.Detail(it) },
                                onCheckIn = { overlay = Overlay.CheckIn(it) },
                            )
                            Tab.Stats -> StatsScreen(onWeekly = { overlay = Overlay.Weekly })
                            Tab.Settings -> SettingsScreen(prefs, permTick, askNotifications, open = { overlay = it })
                        }
                    }
                }
                BottomBar(
                    tab,
                    Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 10.dp)
                ) { tab = it }

                AnimatedContent(
                    targetState = overlay,
                    transitionSpec = {
                        (slideInVertically { it / 6 } + fadeIn() + scaleIn(initialScale = 0.98f)) togetherWith
                            (slideOutVertically { it / 6 } + fadeOut())
                    },
                    label = "overlay"
                ) { o ->
                    if (o != null) {
                        CalmaBackground {
                            val close = { overlay = null }
                            when (o) {
                                is Overlay.CheckIn -> CheckInScreen(
                                    date = o.date,
                                    onClose = close,
                                    onSafe = { overlay = Overlay.Safe() },
                                )
                                is Overlay.Safe -> SafeSpaceScreen(
                                    prefs, initialMinutes = o.minutes, onClose = close,
                                    onEditPlace = { overlay = Overlay.SafePlace }
                                )
                                Overlay.Sos -> SosScreen(
                                    onClose = close,
                                    onSafe = { overlay = Overlay.Safe() },
                                    onQuick = { overlay = Overlay.Quick }
                                )
                                is Overlay.Detail -> DetailScreen(
                                    date = o.date,
                                    onClose = close,
                                    onEdit = { overlay = Overlay.CheckIn(o.date) },
                                )
                                Overlay.Quick -> QuickLogScreen(onClose = close, onSos = { overlay = Overlay.Sos })
                                Overlay.Routine -> RoutineScreen(onClose = close)
                                Overlay.SafePlace -> SafePlaceScreen(prefs, onClose = close)
                                Overlay.Morning -> MorningScreen(onClose = close)
                                Overlay.Weekly -> WeeklyScreen(onClose = close, onOpen = { overlay = Overlay.Detail(it) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomBar(current: Tab, modifier: Modifier, onSelect: (Tab) -> Unit) {
    Row(
        modifier
            .clip(RoundedCornerShape(32.dp))
            .background(Color(0xE61A1745))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(32.dp))
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Tab.entries.forEach { t ->
            val sel = t == current
            Row(
                Modifier
                    .clip(RoundedCornerShape(26.dp))
                    .background(if (sel) C.Lavender.copy(alpha = 0.22f) else Color.Transparent)
                    .clickable { onSelect(t) }
                    .padding(horizontal = if (sel) 16.dp else 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(t.emoji, fontSize = 18.sp)
                if (sel) {
                    Spacer(Modifier.width(6.dp))
                    Text(t.label, color = C.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
