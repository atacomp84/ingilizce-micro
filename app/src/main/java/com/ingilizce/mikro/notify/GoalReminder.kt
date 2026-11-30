package com.ingilizce.mikro.notify

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.ingilizce.mikro.MainActivity
import com.ingilizce.mikro.R
import com.ingilizce.mikro.data.AppSettings
import com.ingilizce.mikro.data.dailyProgress
import java.util.Calendar

/**
 * At 12:00 and 20:00, if today's goal is not reached yet, posts one reminder.
 * Uses an inexact alarm (no special permission); it may arrive a few minutes late.
 */
object GoalReminder {
    private const val CHANNEL_ID = "goal"
    private const val NOTIF_ID = 2001
    private val HOURS = intArrayOf(12, 20)

    /** Sets the alarm for the next 12:00 or 20:00. Safe to call often. */
    fun schedule(c: Context) {
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTime(), pendingIntent(c))
    }

    fun nextTime(now: Long = System.currentTimeMillis()): Long {
        val candidates = (0..1).flatMap { dayOffset ->
            HOURS.map { hour ->
                Calendar.getInstance().apply {
                    timeInMillis = now
                    add(Calendar.DAY_OF_YEAR, dayOffset)
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            }
        }
        return candidates.filter { it > now + 30_000 }.min()
    }

    private fun pendingIntent(c: Context): PendingIntent {
        val i = Intent(c, GoalReminderReceiver::class.java)
        return PendingIntent.getBroadcast(
            c, 300, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    @SuppressLint("MissingPermission")
    fun remindIfNeeded(c: Context) {
        val settings = AppSettings.load(c)
        if (!settings.goalReminder) return
        val progress = dailyProgress(c)
        if (progress.reached) return
        if (!Notifier.canNotify(c)) return

        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Günlük hedef hatırlatıcısı", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "12:00 ve 20:00'de, günün kalıpları bitmediyse"
                enableVibration(false)
                setShowBadge(false)
            }
        )
        val title = if (progress.done == 0) "Bugün henüz başlamadın" else "Günün kalıpları bitmedi"
        val text = "Bugün ${progress.done}/${progress.goal}. ${progress.left} kalıp kaldı, " +
            "widget'tan birkaç saniyede bitirebilirsin."
        val open = PendingIntent.getActivity(
            c, 301,
            Intent(c, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(c, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_learn)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        NotificationManagerCompat.from(c).notify(NOTIF_ID, n)
    }

    /** Call after every answer: clears the reminder once the goal is reached. */
    fun onAnswered(c: Context) {
        if (dailyProgress(c).reached) cancelNotification(c)
    }

    fun cancelNotification(c: Context) {
        NotificationManagerCompat.from(c).cancel(NOTIF_ID)
    }
}

/** Fires at 12:00 / 20:00, and after reboot or app update to re-arm the alarm. */
class GoalReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val rearmOnly = action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED
        if (!rearmOnly) GoalReminder.remindIfNeeded(context)
        GoalReminder.schedule(context)
    }
}
