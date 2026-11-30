package com.ingilizce.mikro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ingilizce.mikro.notify.Notifier
import com.ingilizce.mikro.notify.Reminder
import com.ingilizce.mikro.ui.AppRoot
import com.ingilizce.mikro.ui.AppTheme
import com.ingilizce.mikro.widget.LearnWidget

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        Notifier.ensureChannel(this)
        Reminder.ensureScheduled(this)

        setContent {
            AppTheme {
                AppRoot()
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Progress made in the app shows up on the home-screen widget right away.
        LearnWidget.refreshAll(this)
    }
}
