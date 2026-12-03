package com.mario.calma

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.mario.calma.data.Store
import com.mario.calma.notif.Reminders
import com.mario.calma.ui.CalmaApp
import com.mario.calma.ui.CalmaTheme

class MainActivity : ComponentActivity() {
    private val openRequest = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        Store.init(this)
        Reminders.createChannels(this)
        Reminders.scheduleAll(this)
        if (savedInstanceState == null) openRequest.value = intent?.getStringExtra("open")
        setContent {
            CalmaTheme {
                CalmaApp(openRequest)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openRequest.value = intent.getStringExtra("open")
    }

    override fun onResume() {
        super.onResume()
        Reminders.scheduleAll(this)
    }
}
