package com.ingilizce.mikro.data

import android.content.Context
import java.util.Calendar

/** Review state of one phrase (Leitner box system). */
data class CardState(
    val box: Int = 0,
    val due: Long = 0L,
    val reviews: Int = 0,
    val wrong: Int = 0,
)

data class Stats(val learned: Int, val due: Int, val fresh: Int)

/**
 * Simple spaced repetition: a correct answer moves the card one box up
 * (longer wait), a wrong answer sends it back to box 0 (asked again soon).
 */
object SrsStore {
    private const val PREFS = "srs"
    private const val KEY_LAST = "_last_shown"
    private const val KEY_DAY = "_day"
    private const val KEY_DAY_COUNT = "_day_count"
    private const val MIN = 60_000L
    private const val HOUR = 60 * MIN
    private const val DAY = 24 * HOUR

    /** Wait time after landing in each box. */
    val INTERVALS = longArrayOf(10 * MIN, 4 * HOUR, DAY, 3 * DAY, 7 * DAY, 21 * DAY)
    val MAX_BOX = INTERVALS.size - 1

    /** From this box on a phrase counts as "learned". */
    const val LEARNED_BOX = 3

    private fun prefs(c: Context) =
        c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun get(c: Context, id: String): CardState {
        val raw = prefs(c).getString(id, null) ?: return CardState()
        val p = raw.split('|')
        return try {
            CardState(p[0].toInt(), p[1].toLong(), p[2].toInt(), p[3].toInt())
        } catch (e: Exception) {
            CardState()
        }
    }

    private fun put(c: Context, id: String, s: CardState) {
        prefs(c).edit().putString(id, "${s.box}|${s.due}|${s.reviews}|${s.wrong}").apply()
    }

    /** Today's date as a number like 20261130 (phone's local time). */
    fun today(now: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        return cal.get(Calendar.YEAR) * 10000 + (cal.get(Calendar.MONTH) + 1) * 100 + cal.get(Calendar.DAY_OF_MONTH)
    }

    /** How many cards were answered today (app, widget or notification). */
    fun todayCount(c: Context): Int {
        val p = prefs(c)
        return if (p.getInt(KEY_DAY, 0) == today()) p.getInt(KEY_DAY_COUNT, 0) else 0
    }

    fun answer(c: Context, id: String, correct: Boolean, now: Long = System.currentTimeMillis()) {
        prefs(c).edit()
            .putInt(KEY_DAY, today(now))
            .putInt(KEY_DAY_COUNT, todayCount(c) + 1)
            .apply()
        val s = get(c, id)
        val newBox = if (correct) (s.box + 1).coerceAtMost(MAX_BOX) else 0
        put(
            c, id,
            CardState(
                box = newBox,
                due = now + INTERVALS[newBox],
                reviews = s.reviews + 1,
                wrong = s.wrong + if (correct) 0 else 1,
            )
        )
    }

    /**
     * Next phrase to ask: overdue reviews first, then new phrases (easiest first,
     * file order), otherwise the one that will be due soonest. Avoids repeating
     * the phrase that was shown last.
     */
    fun pickNext(c: Context, phrases: List<Phrase>, now: Long = System.currentTimeMillis()): Phrase? {
        if (phrases.isEmpty()) return null
        val lastId = prefs(c).getString(KEY_LAST, null)
        val pool = if (phrases.size > 1) phrases.filter { it.id != lastId } else phrases
        val withState = pool.map { it to get(c, it.id) }
        val due = withState
            .filter { it.second.reviews > 0 && it.second.due <= now }
            .minByOrNull { it.second.due }
        val fresh = withState
            .filter { it.second.reviews == 0 }
            .minByOrNull { it.first.level }
        val soonest = withState.minByOrNull { it.second.due }
        return (due ?: fresh ?: soonest)?.first
    }

    fun forget(c: Context, id: String) {
        prefs(c).edit().remove(id).apply()
    }

    fun markShown(c: Context, id: String) {
        prefs(c).edit().putString(KEY_LAST, id).apply()
    }

    fun nextAndMark(c: Context, phrases: List<Phrase>): Phrase? =
        pickNext(c, phrases)?.also { markShown(c, it.id) }

    fun stats(c: Context, phrases: List<Phrase>, now: Long = System.currentTimeMillis()): Stats {
        var learned = 0
        var due = 0
        var fresh = 0
        for (p in phrases) {
            val s = get(c, p.id)
            when {
                s.reviews == 0 -> fresh++
                s.due <= now -> due++
            }
            if (s.box >= LEARNED_BOX) learned++
        }
        return Stats(learned, due, fresh)
    }
}
