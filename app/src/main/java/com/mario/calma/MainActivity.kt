package com.mario.calma

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.mario.calma.data.Prefs
import com.mario.calma.data.Store
import com.mario.calma.notif.Reminders
import com.mario.calma.ui.CalmaApp
import com.mario.calma.ui.CalmaTheme

class MainActivity : ComponentActivity() {
    private val openRequest = mutableStateOf<String?>(null)
    private val locked = mutableStateOf(false)
    private var stoppedAt = 0L

    private fun lockEnabled(): Boolean {
        val p = Prefs(this)
        return p.lockOn && p.pinHash.isNotEmpty()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        Store.init(this)
        Reminders.createChannels(this)
        Reminders.scheduleAll(this)
        if (savedInstanceState == null) {
            openRequest.value = intent?.getStringExtra("open")
            locked.value = lockEnabled()
        }
        setContent {
            CalmaTheme {
                CalmaApp(openRequest, locked)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openRequest.value = intent.getStringExtra("open")
    }

    override fun onStart() {
        super.onStart()
        if (stoppedAt > 0 && SystemClock.elapsedRealtime() - stoppedAt > 30_000 && lockEnabled()) {
            locked.value = true
        }
    }

    override fun onStop() {
        super.onStop()
        stoppedAt = SystemClock.elapsedRealtime()
    }

    override fun onResume() {
        super.onResume()
        Reminders.scheduleAll(this)
        Reminders.clearDone(this)
    }
}
