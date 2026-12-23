package com.ingilizce.mikro.data

import android.content.Context
import java.util.Calendar
import kotlin.random.Random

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
    private const val KEY_RECENT = "_recent"

    /** How many recently shown phrases are kept out of the next picks. */
    private const val RECENT_SIZE = 60

    /** Cards whose category is avoided for the next pick. */
    private const val RECENT_CATEGORIES = 2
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
     * Picks the next phrase so practice feels varied and focuses on weak spots:
     * - the last [RECENT_SIZE] shown phrases are skipped, so the same cards don't keep coming back;
     * - a card is only asked again once its wait time is over (a missed card after 10 minutes,
     *   a learned one after days), so a handful of weak cards can't fill the whole session;
     * - one group is drawn at random: missed phrases 35%, new phrases 40%, due reviews 25%.
     *   Empty groups are skipped and the remaining chances are rescaled;
     * - inside a group, a phrase from a different category than the last few cards is preferred,
     *   and new phrases are drawn at random among the easiest ones left, not in list order.
     * If nothing is waiting, a new phrase is shown; only when all are learned and none is due
     * does the one due soonest come back.
     */
    fun pickNext(
        c: Context,
        phrases: List<Phrase>,
        now: Long = System.currentTimeMillis(),
        random: Random = Random.Default,
    ): Phrase? {
        if (phrases.isEmpty()) return null
        val recentIds = recent(c)
        var pool = phrases.filter { it.id !in recentIds }
        if (pool.isEmpty()) {
            val last = prefs(c).getString(KEY_LAST, null)
            pool = phrases.filter { it.id != last }.ifEmpty { phrases }
        }
        val states = pool.map { it to get(c, it.id) }

        val weak = states.filter { (_, st) ->
            st.reviews > 0 && st.box < LEARNED_BOX && st.due <= now && (st.box == 0 || st.wrong >= 2)
        }
        val weakIds = weak.mapTo(HashSet()) { it.first.id }
        val fresh = states.filter { it.second.reviews == 0 }
        val due = states.filter { (p, st) ->
            st.reviews > 0 && st.box > 0 && st.due <= now && p.id !in weakIds
        }

        val groups = listOf(
            Group.WEAK to weak, Group.FRESH to fresh, Group.DUE to due,
        ).filter { it.second.isNotEmpty() }
        if (groups.isEmpty()) return states.minByOrNull { it.second.due }?.first

        var roll = random.nextInt(groups.sumOf { it.first.weight })
        val (group, all) = groups.first { roll -= it.first.weight; roll < 0 }
        // Prefer another topic than the last cards, so the deck doesn't feel like one long list.
        val recentCats = recentCategories(c, phrases)
        val items = all.filter { it.first.category !in recentCats }.ifEmpty { all }
        val chosen = when (group) {
            // Most-missed first, with some randomness among them.
            Group.WEAK -> items.sortedByDescending { it.second.wrong }
                .take(maxOf(5, items.size / 2))
                .random(random)
            // Easiest level first, random within it. Every few cards one level up, for variety.
            Group.FRESH -> {
                val minLevel = items.minOf { it.first.level }
                val maxLevel = if (random.nextInt(4) == 0) minLevel + 1 else minLevel
                items.filter { it.first.level <= maxLevel }.random(random)
            }
            // Longest overdue first, a little randomness among the oldest.
            Group.DUE -> items.sortedBy { it.second.due }.take(5).random(random)
        }
        return chosen.first
    }

    private enum class Group(val weight: Int) { WEAK(35), FRESH(40), DUE(25) }

    /** Categories of the last few shown cards. */
    private fun recentCategories(c: Context, phrases: List<Phrase>): Set<String> {
        val ids = prefs(c).getString(KEY_RECENT, "").orEmpty().split(',')
            .filter { it.isNotEmpty() }.takeLast(RECENT_CATEGORIES)
        if (ids.isEmpty()) return emptySet()
        val wanted = ids.toHashSet()
        return phrases.filter { it.id in wanted }.mapTo(HashSet()) { it.category }
    }

    private fun recent(c: Context): Set<String> =
        prefs(c).getString(KEY_RECENT, "").orEmpty().split(',').filterTo(HashSet()) { it.isNotEmpty() }

    fun forget(c: Context, id: String) {
        prefs(c).edit().remove(id).apply()
    }

    fun markShown(c: Context, id: String) {
        val list = prefs(c).getString(KEY_RECENT, "").orEmpty().split(',')
            .filter { it.isNotEmpty() && it != id } + id
        prefs(c).edit()
            .putString(KEY_LAST, id)
            .putString(KEY_RECENT, list.takeLast(RECENT_SIZE).joinToString(","))
            .apply()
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
