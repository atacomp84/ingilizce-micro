package com.ingilizce.mikro.data

import android.content.Context

data class Settings(
    val enabled: Boolean = false,
    /** First hour notifications may arrive (0-23). */
    val startHour: Int = 9,
    /** Hour notifications stop (1-24, exclusive). */
    val endHour: Int = 22,
    /** How many cards to send across the active hours. */
    val perDay: Int = 8,
    /** "Mute for today": no notifications before this time. */
    val pausedUntil: Long = 0L,
    /** Cards to answer per day; the widget shows a trophy once reached. */
    val dailyGoal: Int = 10,
    /** 12:00 and 20:00 reminder when the daily goal is not reached yet. */
    val goalReminder: Boolean = true,
    /** Widget look: 0 = dark glass (default), 1 = light glass, 2 = colorful gradient. */
    val widgetTheme: Int = 0,
    /** App look: 0 = follow the system, 1 = light, 2 = dark. */
    val themeMode: Int = 0,
    /** App accent color (index into the palette list in Theme.kt). */
    val accent: Int = 0,
)

object AppSettings {
    private fun prefs(c: Context) =
        c.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun load(c: Context): Settings {
        val p = prefs(c)
        val d = Settings()
        return Settings(
            enabled = p.getBoolean("enabled", d.enabled),
            startHour = p.getInt("startHour", d.startHour),
            endHour = p.getInt("endHour", d.endHour),
            perDay = p.getInt("perDay", d.perDay),
            pausedUntil = p.getLong("pausedUntil", d.pausedUntil),
            dailyGoal = p.getInt("dailyGoal", d.dailyGoal),
            goalReminder = p.getBoolean("goalReminder", d.goalReminder),
            widgetTheme = p.getInt("widgetTheme", d.widgetTheme),
            themeMode = p.getInt("themeMode", d.themeMode),
            accent = p.getInt("accent", d.accent),
        )
    }

    fun save(c: Context, s: Settings) {
        prefs(c).edit()
            .putBoolean("enabled", s.enabled)
            .putInt("startHour", s.startHour)
            .putInt("endHour", s.endHour)
            .putInt("perDay", s.perDay)
            .putLong("pausedUntil", s.pausedUntil)
            .putInt("dailyGoal", s.dailyGoal)
            .putBoolean("goalReminder", s.goalReminder)
            .putInt("widgetTheme", s.widgetTheme)
            .putInt("themeMode", s.themeMode)
            .putInt("accent", s.accent)
            .apply()
    }

    fun lastSent(c: Context): Long = prefs(c).getLong("lastSent", 0L)

    fun setLastSent(c: Context, time: Long) {
        prefs(c).edit().putLong("lastSent", time).apply()
    }
}

/** Today's progress towards the daily goal. */
data class DailyProgress(val done: Int, val goal: Int) {
    val reached: Boolean get() = done >= goal
    val left: Int get() = (goal - done).coerceAtLeast(0)
}

fun dailyProgress(c: Context): DailyProgress =
    DailyProgress(SrsStore.todayCount(c), AppSettings.load(c).dailyGoal.coerceAtLeast(1))
