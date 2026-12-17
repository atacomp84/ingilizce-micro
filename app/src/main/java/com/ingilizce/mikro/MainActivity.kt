package com.ingilizce.mikro

import android.Manifest
import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.ingilizce.mikro.data.AppSettings
import com.ingilizce.mikro.notify.GoalReminder
import com.ingilizce.mikro.notify.Notifier
import com.ingilizce.mikro.notify.Reminder
import com.ingilizce.mikro.ui.AppRoot
import com.ingilizce.mikro.ui.AppTheme
import com.ingilizce.mikro.ui.ThemeState
import com.ingilizce.mikro.widget.LearnWidget

class MainActivity : ComponentActivity() {

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        Notifier.ensureChannel(this)
        Reminder.ensureScheduled(this)
        GoalReminder.schedule(this)
        askNotificationPermissionOnce()

        ThemeState.load(this)

        setContent {
            AppTheme {
                AppRoot()
            }
        }
    }

    /** The 12:00 / 20:00 goal reminder needs notifications; ask once, never nag. */
    private fun askNotificationPermissionOnce() {
        if (Build.VERSION.SDK_INT < 33) return
        if (!AppSettings.load(this).goalReminder || Notifier.canNotify(this)) return
        val prefs = getSharedPreferences("app", Context.MODE_PRIVATE)
        if (prefs.getBoolean("askedNotifications", false)) return
        prefs.edit().putBoolean("askedNotifications", true).apply()
        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun onStop() {
        super.onStop()
        // Progress made in the app shows up on the home-screen widget right away.
        LearnWidget.refreshAll(this)
    }
}
