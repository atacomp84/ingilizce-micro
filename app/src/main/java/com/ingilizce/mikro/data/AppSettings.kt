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
        )
    }

    fun save(c: Context, s: Settings) {
        prefs(c).edit()
            .putBoolean("enabled", s.enabled)
            .putInt("startHour", s.startHour)
            .putInt("endHour", s.endHour)
            .putInt("perDay", s.perDay)
            .putLong("pausedUntil", s.pausedUntil)
            .apply()
    }

    fun lastSent(c: Context): Long = prefs(c).getLong("lastSent", 0L)

    fun setLastSent(c: Context, time: Long) {
        prefs(c).edit().putLong("lastSent", time).apply()
    }
}
