package com.ingilizce.mikro.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.ingilizce.mikro.MainActivity
import com.ingilizce.mikro.R
import com.ingilizce.mikro.data.AppSettings
import com.ingilizce.mikro.data.PhraseRepository
import com.ingilizce.mikro.data.SrsStore
import com.ingilizce.mikro.data.dailyProgress
import com.ingilizce.mikro.notify.GoalReminder
import com.ingilizce.mikro.speech.OneShotSpeaker
import java.util.concurrent.Executors
import kotlin.random.Random

/** What the home-screen card is currently showing (shared by all widget instances). */
private data class WidgetCard(
    val phraseId: String?,
    val trToEn: Boolean,
    val revealed: Boolean,
    val shownAt: Long,
    /** Day (yyyymmdd) the user chose "continue" after reaching the goal; hides the trophy. */
    val continueDay: Int = 0,
)

private object WidgetStore {
    private fun prefs(c: Context) =
        c.applicationContext.getSharedPreferences("widget", Context.MODE_PRIVATE)

    fun load(c: Context): WidgetCard {
        val p = prefs(c)
        return WidgetCard(
            phraseId = p.getString("id", null),
            trToEn = p.getBoolean("trToEn", true),
            revealed = p.getBoolean("revealed", false),
            shownAt = p.getLong("shownAt", 0L),
            continueDay = p.getInt("continueDay", 0),
        )
    }

    /** True if this card was already answered in the last 3 seconds (double tap). */
    fun isDoubleTap(c: Context, id: String): Boolean {
        val p = prefs(c)
        val now = System.currentTimeMillis()
        val repeat = p.getString("answeredId", null) == id && now - p.getLong("answeredAt", 0L) < 3_000
        if (!repeat) p.edit().putString("answeredId", id).putLong("answeredAt", now).apply()
        return repeat
    }

    fun save(c: Context, w: WidgetCard) {
        prefs(c).edit()
            .putString("id", w.phraseId)
            .putBoolean("trToEn", w.trToEn)
            .putBoolean("revealed", w.revealed)
            .putLong("shownAt", w.shownAt)
            .putInt("continueDay", w.continueDay)
            .apply()
    }
}

/**
 * Home-screen flashcard: question -> "show answer" -> "knew it / didn't know" -> next card.
 * Uses the same spaced-repetition state as the app and the notifications.
 */
class LearnWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        runInBackground(context) { update(context) }
    }

    private fun update(context: Context) {
        // Periodic system update (~30 min): rotate an untouched card so the home screen stays fresh.
        val w = WidgetStore.load(context)
        val stale = !w.revealed && System.currentTimeMillis() - w.shownAt > ROTATE_AFTER_MS
        if (w.phraseId == null || PhraseRepository.byId(context, w.phraseId) == null || stale) {
            advance(context)
        }
        redraw(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        // Taps now arrive through WidgetActionActivity; this keeps taps on an old card working.
        val action = intent.action ?: return
        if (action !in OWN_ACTIONS) return
        val id = intent.getStringExtra(EXTRA_ID)
        if (action == ACTION_SPEAK) {
            handleTap(context, action, id)
            return
        }
        runInBackground(context) { handleTap(context, action, id) }
    }

    companion object {
        private const val ROTATE_AFTER_MS = 55 * 60_000L
        const val EXTRA_ID = "phrase_id"
        private const val ACTION_REVEAL = "com.ingilizce.mikro.widget.REVEAL"
        private const val ACTION_KNEW = "com.ingilizce.mikro.widget.KNEW"
        private const val ACTION_DIDNT = "com.ingilizce.mikro.widget.DIDNT"
        private const val ACTION_SPEAK = "com.ingilizce.mikro.widget.SPEAK"
        private const val ACTION_CONTINUE = "com.ingilizce.mikro.widget.CONTINUE"
        private val OWN_ACTIONS = setOf(ACTION_REVEAL, ACTION_KNEW, ACTION_DIDNT, ACTION_SPEAK, ACTION_CONTINUE)

        fun component(c: Context) = ComponentName(c, LearnWidget::class.java)

        /**
         * Handles one tap on the card the user actually saw (the id in the tap), even if the
         * stored card changed in the meantime, so a tap is never silently ignored.
         */
        fun handleTap(c: Context, action: String, id: String?) {
            guarded(c) {
                recordTap(c, action)
                val w = WidgetStore.load(c)
                val tapped = id?.let { PhraseRepository.byId(c, it) }
                when (action) {
                    ACTION_SPEAK -> {
                        if (tapped != null) OneShotSpeaker.speak(c.applicationContext, tapped.english) {}
                        return@guarded
                    }
                    ACTION_CONTINUE -> WidgetStore.save(c, w.copy(continueDay = SrsStore.today()))
                    ACTION_REVEAL -> if (tapped != null) {
                        WidgetStore.save(c, w.copy(phraseId = tapped.id, revealed = true))
                    }
                    ACTION_KNEW, ACTION_DIDNT -> {
                        if (tapped != null && !WidgetStore.isDoubleTap(c, tapped.id)) {
                            SrsStore.answer(c, tapped.id, correct = action == ACTION_KNEW)
                            GoalReminder.onAnswered(c)
                            advance(c)
                        }
                    }
                }
                redraw(c)
            }
        }

        private fun recordTap(c: Context, action: String) {
            val label = when (action) {
                ACTION_REVEAL -> "Cevabı göster"
                ACTION_KNEW -> "Bildim"
                ACTION_DIDNT -> "Bilemedim"
                ACTION_SPEAK -> "Dinle"
                else -> "Devam"
            }
            errorPrefs(c).edit()
                .putString("lastTap", label)
                .putLong("lastTapAt", System.currentTimeMillis())
                .apply()
        }

        /** "14:32 · Bildim" for the last tap that reached the app, shown in Settings. */
        fun lastTap(c: Context): String? {
            val p = errorPrefs(c)
            val label = p.getString("lastTap", null) ?: return null
            val time = java.text.SimpleDateFormat("dd.MM HH:mm", java.util.Locale.getDefault())
                .format(java.util.Date(p.getLong("lastTapAt", 0L)))
            return "$time · $label"
        }

        /** All widget work runs here, one job at a time, never on the main thread. */
        private val worker = Executors.newSingleThreadExecutor()

        /** Runs [block] in the background and keeps the broadcast alive only until it is done. */
        private fun BroadcastReceiver.runInBackground(c: Context, block: () -> Unit) {
            val pending = goAsync()
            worker.execute {
                try {
                    guarded(c, block)
                } finally {
                    pending.finish()
                }
            }
        }

        private fun errorPrefs(c: Context) =
            c.applicationContext.getSharedPreferences("widget_errors", Context.MODE_PRIVATE)

        /** Last error the widget hit on this phone, shown in Settings so it can be reported. */
        fun lastError(c: Context): String? = errorPrefs(c).getString("last", null)

        private fun describe(t: Throwable): String =
            "${t.javaClass.simpleName}: ${t.message}".take(400)

        /** Runs widget work; on failure records the error and shows a simple tap-to-open card. */
        private fun guarded(c: Context, block: () -> Unit) {
            try {
                block()
            } catch (t: Throwable) {
                errorPrefs(c).edit().putString("last", describe(t)).apply()
                showFallback(c)
            }
        }

        private fun showFallback(c: Context) {
            try {
                val mgr = AppWidgetManager.getInstance(c)
                val ids = mgr.getAppWidgetIds(component(c))
                if (ids.isEmpty()) return
                val v = RemoteViews(c.packageName, R.layout.widget_fallback)
                v.setOnClickPendingIntent(R.id.w_fallback, openApp(c))
                mgr.updateAppWidget(ids, v)
            } catch (ignored: Throwable) {
            }
        }

        /**
         * Builds the widget and draws it inside the app, the same way the home screen would.
         * Returns null when it works, otherwise the error text.
         */
        fun selfTest(c: Context): String? = try {
            var w = WidgetStore.load(c)
            if (w.phraseId == null) {
                advance(c)
                w = WidgetStore.load(c)
            }
            listOf(w.copy(revealed = false), w.copy(revealed = true)).forEach { card ->
                build(c, card).apply(c, android.widget.FrameLayout(c))
            }
            build(c, w, forceTrophy = true).apply(c, android.widget.FrameLayout(c))
            null
        } catch (t: Throwable) {
            describe(t)
        }

        fun hasWidgets(c: Context): Boolean =
            AppWidgetManager.getInstance(c).getAppWidgetIds(component(c)).isNotEmpty()

        /** Asks the launcher to place the widget on the home screen. */
        fun requestPin(c: Context): Boolean {
            val mgr = AppWidgetManager.getInstance(c)
            if (!mgr.isRequestPinAppWidgetSupported) return false
            return mgr.requestPinAppWidget(component(c), null, null)
        }

        private fun advance(c: Context) {
            val p = SrsStore.nextAndMark(c, PhraseRepository.all(c))
            WidgetStore.save(
                c,
                WidgetStore.load(c).copy(
                    phraseId = p?.id,
                    trToEn = Random.nextInt(3) != 0,
                    revealed = false,
                    shownAt = System.currentTimeMillis(),
                )
            )
        }

        /** Redraws every placed widget. Safe to call from anywhere (app, notifications). */
        fun refreshAll(c: Context) {
            val app = c.applicationContext
            worker.execute { guarded(app) { redraw(app) } }
        }

        private fun redraw(c: Context) {
            val mgr = AppWidgetManager.getInstance(c)
            val ids = mgr.getAppWidgetIds(component(c))
            if (ids.isEmpty()) return
            var w = WidgetStore.load(c)
            // Also covers a phrase that was removed in an app update.
            if (w.phraseId == null || PhraseRepository.byId(c, w.phraseId) == null) {
                advance(c)
                w = WidgetStore.load(c)
            }
            mgr.updateAppWidget(ids, build(c, w))
        }

        /** Colors and backgrounds for one widget look. */
        private class Look(
            val bg: Int, val text: Int, val secondary: Int,
            val primaryBtn: Int, val primaryText: Int, val secondaryBtn: Int,
        )

        private val LOOKS = listOf(
            // Dark glass: readable on any wallpaper, calm.
            Look(R.drawable.widget_bg_dark, 0xFFFFFFFF.toInt(), 0xFFB8BCCB.toInt(),
                R.drawable.widget_btn_primary_dark, 0xFF0E1640.toInt(), R.drawable.widget_btn_secondary),
            // Light glass: for light wallpapers.
            Look(R.drawable.widget_bg_light, 0xFF15171E.toInt(), 0xFF5A5E6E.toInt(),
                R.drawable.widget_btn_primary_light, 0xFFFFFFFF.toInt(), R.drawable.widget_btn_secondary_light),
            // Colorful: the original indigo-violet gradient.
            Look(R.drawable.widget_bg, 0xFFFFFFFF.toInt(), 0xFFD6DBFF.toInt(),
                R.drawable.widget_btn_primary, 0xFF3B5BDB.toInt(), R.drawable.widget_btn_secondary),
        )

        /** Gradient backgrounds and button-text colors of the colorful look, per app accent. */
        private val ACCENT_BG = intArrayOf(
            R.drawable.widget_bg, R.drawable.widget_bg_a1, R.drawable.widget_bg_a2,
            R.drawable.widget_bg_a3, R.drawable.widget_bg_a4, R.drawable.widget_bg_a5,
        )
        private val ACCENT_TEXT = intArrayOf(
            0xFF3B5BDB.toInt(), 0xFF2B8A3E.toInt(), 0xFFD9480F.toInt(),
            0xFFD6336C.toInt(), 0xFF0B7285.toInt(), 0xFFC92A2A.toInt(),
        )

        private fun applyLook(c: Context, v: RemoteViews) {
            val st = AppSettings.load(c)
            var look = LOOKS.getOrElse(st.widgetTheme) { LOOKS[0] }
            if (st.widgetTheme == 2) {
                val i = st.accent.coerceIn(0, ACCENT_BG.lastIndex)
                look = Look(
                    ACCENT_BG[i], look.text, if (i == 0) look.secondary else 0xFFF3F3F8.toInt(),
                    look.primaryBtn, ACCENT_TEXT[i], look.secondaryBtn,
                )
            }
            v.setInt(R.id.w_root, "setBackgroundResource", look.bg)
            listOf(R.id.w_header, R.id.w_main, R.id.w_done_title, R.id.w_wrong).forEach {
                v.setTextColor(it, look.text)
            }
            listOf(R.id.w_progress, R.id.w_prompt, R.id.w_sub, R.id.w_done_sub).forEach {
                v.setTextColor(it, look.secondary)
            }
            listOf(R.id.w_reveal, R.id.w_right).forEach {
                v.setInt(it, "setBackgroundResource", look.primaryBtn)
                v.setTextColor(it, look.primaryText)
            }
            v.setInt(R.id.w_wrong, "setBackgroundResource", look.secondaryBtn)
        }

        private fun build(c: Context, w: WidgetCard, forceTrophy: Boolean = false): RemoteViews {
            val v = RemoteViews(c.packageName, R.layout.widget_card)
            applyLook(c, v)
            val phrases = PhraseRepository.all(c)
            val p = w.phraseId?.let { id -> phrases.firstOrNull { it.id == id } }
            val today = dailyProgress(c)

            v.setOnClickPendingIntent(R.id.w_header, openApp(c))
            v.setTextViewText(R.id.w_progress, "Bugün ${today.done}/${today.goal}")

            // Daily goal reached: show the trophy until the user taps "continue".
            if (forceTrophy || (today.reached && w.continueDay != SrsStore.today())) {
                v.setTextViewText(R.id.w_header, "Günün hedefi")
                v.setViewVisibility(R.id.w_done, View.VISIBLE)
                v.setTextViewText(R.id.w_done_title, "Günün kalıpları tamam!")
                v.setTextViewText(R.id.w_done_sub, "${today.done} kalıp çalıştın. Yarın yeni kalıplar seni bekliyor.")
                v.setViewVisibility(R.id.w_prompt, View.GONE)
                v.setViewVisibility(R.id.w_main, View.GONE)
                v.setViewVisibility(R.id.w_sub, View.GONE)
                v.setViewVisibility(R.id.w_speak, View.GONE)
                v.setViewVisibility(R.id.w_answer_row, View.GONE)
                v.setViewVisibility(R.id.w_reveal, View.VISIBLE)
                v.setTextViewText(R.id.w_reveal, "Devam etmek istiyorum")
                v.setOnClickPendingIntent(R.id.w_reveal, action(c, ACTION_CONTINUE, w.phraseId ?: "", 16))
                v.setOnClickPendingIntent(R.id.w_done, openApp(c))
                return v
            }
            v.setViewVisibility(R.id.w_done, View.GONE)
            v.setViewVisibility(R.id.w_main, View.VISIBLE)
            v.setTextViewText(R.id.w_reveal, "Cevabı göster")
            if (p == null) {
                v.setTextViewText(R.id.w_header, "İngilizce Mikro")
                v.setTextViewText(R.id.w_main, "Kalıp bulunamadı")
                v.setViewVisibility(R.id.w_prompt, View.GONE)
                v.setViewVisibility(R.id.w_reveal, View.GONE)
                return v
            }

            v.setTextViewText(R.id.w_header, p.category)

            if (!w.revealed) {
                v.setViewVisibility(R.id.w_prompt, View.VISIBLE)
                v.setTextViewText(R.id.w_prompt, if (w.trToEn) "İngilizcesi ne?" else "Türkçesi ne?")
                v.setTextViewText(R.id.w_main, if (w.trToEn) p.turkish else p.english)
                if (w.trToEn) {
                    v.setViewVisibility(R.id.w_sub, View.GONE)
                    v.setViewVisibility(R.id.w_speak, View.GONE)
                } else {
                    v.setViewVisibility(R.id.w_sub, View.VISIBLE)
                    v.setTextViewText(R.id.w_sub, p.pronunciation)
                    v.setViewVisibility(R.id.w_speak, View.VISIBLE)
                }
                v.setViewVisibility(R.id.w_reveal, View.VISIBLE)
                v.setViewVisibility(R.id.w_answer_row, View.GONE)
            } else {
                v.setViewVisibility(R.id.w_prompt, View.GONE)
                v.setTextViewText(R.id.w_main, p.english)
                v.setViewVisibility(R.id.w_sub, View.VISIBLE)
                v.setTextViewText(
                    R.id.w_sub,
                    when {
                        p.pattern.isNotBlank() -> "${p.turkish}\nKalıp: ${p.pattern}"
                        p.pronunciation.isBlank() -> p.turkish
                        else -> "${p.turkish}\n${p.pronunciation}"
                    },
                )
                v.setViewVisibility(R.id.w_speak, View.VISIBLE)
                v.setViewVisibility(R.id.w_reveal, View.GONE)
                v.setViewVisibility(R.id.w_answer_row, View.VISIBLE)
            }

            v.setOnClickPendingIntent(R.id.w_reveal, action(c, ACTION_REVEAL, p.id, 11))
            v.setOnClickPendingIntent(R.id.w_main, action(c, ACTION_REVEAL, p.id, 12))
            v.setOnClickPendingIntent(R.id.w_right, action(c, ACTION_KNEW, p.id, 13))
            v.setOnClickPendingIntent(R.id.w_wrong, action(c, ACTION_DIDNT, p.id, 14))
            v.setOnClickPendingIntent(R.id.w_speak, action(c, ACTION_SPEAK, p.id, 15))
            return v
        }

        private fun action(c: Context, action: String, id: String, requestCode: Int): PendingIntent {
            // An invisible activity instead of a broadcast: some phones (Xiaomi, Huawei, Oppo...)
            // drop broadcasts to apps that are not running, but never block an activity the user taps.
            val i = Intent(c, WidgetActionActivity::class.java)
                .setAction(action)
                .putExtra(EXTRA_ID, id)
                .addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                )
            return PendingIntent.getActivity(
                c, requestCode, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }

        private fun openApp(c: Context): PendingIntent {
            val i = Intent(c, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            return PendingIntent.getActivity(
                c, 20, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }
    }
}
