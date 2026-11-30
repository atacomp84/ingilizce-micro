package com.ingilizce.mikro.notify

import android.app.NotificationManager
import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.ingilizce.mikro.data.AppSettings
import com.ingilizce.mikro.data.Settings
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Wakes up every ~15 minutes and decides whether it is a good moment for a card.
 * The "don't interrupt me" rules all live in [shouldSendNow].
 */
object Reminder {
    private const val WORK_NAME = "learn-reminder"

    fun ensureScheduled(c: Context) {
        val req = PeriodicWorkRequestBuilder<LearnWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(c).enqueueUniquePeriodicWork(
            WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, req
        )
    }

    fun shouldSendNow(c: Context, now: Long = System.currentTimeMillis()): Boolean {
        val s = AppSettings.load(c)
        if (!s.enabled || now < s.pausedUntil) return false
        if (!Notifier.canNotify(c)) return false

        val hour = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY)
        if (!inWindow(hour, s.startHour, s.endHour)) return false

        // Do Not Disturb (meetings, focus mode, sleep) -> stay quiet.
        val nm = c.getSystemService(NotificationManager::class.java)
        val filter = nm.currentInterruptionFilter
        if (filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        ) return false

        val interval = intervalMinutes(s) * 60_000L
        return now - AppSettings.lastSent(c) >= (interval * 0.9).toLong()
    }

    fun inWindow(hour: Int, start: Int, end: Int): Boolean = when {
        start < end -> hour in start until end
        start > end -> hour >= start || hour < end
        else -> true
    }

    fun activeMinutes(s: Settings): Int = when {
        s.startHour < s.endHour -> (s.endHour - s.startHour) * 60
        s.startHour > s.endHour -> (24 - s.startHour + s.endHour) * 60
        else -> 24 * 60
    }

    fun intervalMinutes(s: Settings): Int =
        (activeMinutes(s) / s.perDay.coerceAtLeast(1)).coerceAtLeast(15)

    /** Midnight tonight, used by "mute for today". */
    fun endOfToday(): Long = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

class LearnWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        GoalReminder.schedule(applicationContext)
        if (Reminder.shouldSendNow(applicationContext)) {
            Notifier.showQuestion(applicationContext)
        }
        return Result.success()
    }
}
