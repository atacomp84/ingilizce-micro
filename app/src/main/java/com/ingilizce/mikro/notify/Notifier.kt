package com.ingilizce.mikro.notify

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.ingilizce.mikro.MainActivity
import com.ingilizce.mikro.R
import com.ingilizce.mikro.data.AppSettings
import com.ingilizce.mikro.data.Phrase
import com.ingilizce.mikro.data.PhraseRepository
import com.ingilizce.mikro.data.SrsStore
import kotlin.random.Random

/**
 * Silent, interactive flashcard notifications: question -> "show answer" ->
 * "knew it / didn't know". Everything is answered without opening the app.
 */
object Notifier {
    const val CHANNEL_ID = "learn"
    private const val NOTIF_ID = 1001

    const val EXTRA_ID = "phrase_id"
    const val ACTION_REVEAL = "com.ingilizce.mikro.REVEAL"
    const val ACTION_KNEW = "com.ingilizce.mikro.KNEW"
    const val ACTION_DIDNT = "com.ingilizce.mikro.DIDNT"
    const val ACTION_LATER = "com.ingilizce.mikro.LATER"
    const val ACTION_SPEAK = "com.ingilizce.mikro.SPEAK"

    fun ensureChannel(c: Context) {
        val ch = NotificationChannel(
            CHANNEL_ID, "Öğrenme kartları", NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Gün içinde gelen kısa İngilizce kalıp soruları (sessiz)"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }
        c.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    fun canNotify(c: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(c).areNotificationsEnabled()
    }

    /** Sends the next question card. Returns false if nothing was sent. */
    @SuppressLint("MissingPermission")
    fun showQuestion(c: Context): Boolean {
        if (!canNotify(c)) return false
        ensureChannel(c)
        val p = SrsStore.nextAndMark(c, PhraseRepository.all(c)) ?: return false
        AppSettings.setLastSent(c, System.currentTimeMillis())

        // Mostly Turkish -> English (producing English is the harder, more useful skill).
        val trToEn = Random.nextInt(3) != 0
        val title = if (trToEn) "İngilizcesi ne?" else "Türkçesi ne?"
        val body = if (trToEn) p.turkish else "${p.english}\n🗣 ${p.pronunciation}"

        val n = base(c, p)
            .setContentTitle(title)
            .setContentText(body.lineSequence().first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .addAction(0, "Cevabı göster", action(c, ACTION_REVEAL, p.id, 1))
            .addAction(0, "Sonra", action(c, ACTION_LATER, p.id, 2))
            .build()
        NotificationManagerCompat.from(c).notify(NOTIF_ID, n)
        return true
    }

    @SuppressLint("MissingPermission")
    fun showAnswer(c: Context, p: Phrase) {
        if (!canNotify(c)) return
        val body = "${p.turkish}\n🗣 ${p.pronunciation}"
        val n = base(c, p)
            .setContentTitle(p.english)
            .setContentText(p.turkish)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .addAction(0, "✓ Bildim", action(c, ACTION_KNEW, p.id, 3))
            .addAction(0, "✗ Bilemedim", action(c, ACTION_DIDNT, p.id, 4))
            .addAction(0, "🔊 Dinle", action(c, ACTION_SPEAK, p.id, 5))
            .build()
        NotificationManagerCompat.from(c).notify(NOTIF_ID, n)
    }

    fun cancel(c: Context) {
        NotificationManagerCompat.from(c).cancel(NOTIF_ID)
    }

    private fun base(c: Context, p: Phrase) =
        NotificationCompat.Builder(c, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_learn)
            .setSubText(p.category)
            .setContentIntent(openApp(c))
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

    private fun openApp(c: Context): PendingIntent {
        val i = Intent(c, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            c, 0, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun action(c: Context, action: String, id: String, requestCode: Int): PendingIntent {
        val i = Intent(c, NotificationActionReceiver::class.java)
            .setAction(action)
            .putExtra(EXTRA_ID, id)
            .addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
        return PendingIntent.getBroadcast(
            c, requestCode, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }
}
