package com.ingilizce.mikro.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

/** One learning item. Built-in ones come from assets/phrases.json, custom ones from the user. */
data class Phrase(
    val id: String,
    val english: String,
    val turkish: String,
    val category: String,
    val level: Int,
    val pronunciation: String,
    val custom: Boolean = false,
    /** For pattern drills: the reusable pattern, e.g. "Can I have ___, please?". */
    val pattern: String = "",
)

/** A phrase the user wants to add (not saved yet). */
data class NewPhrase(
    val english: String,
    val turkish: String,
    val category: String = PhraseRepository.DEFAULT_CATEGORY,
    val level: Int = 1,
    val pronunciation: String = "",
)

data class AddResult(val added: Int, val duplicates: Int)

/** Result of reading a pasted list, before saving. */
data class BulkPreview(
    val fresh: List<NewPhrase>,
    val duplicates: List<String>,
    val invalid: List<String>,
)

object PhraseRepository {
    const val DEFAULT_CATEGORY = "Benim kalıplarım"
    const val PATTERN_CATEGORY = "Kalıp alıştırması"
    private val TURKISH = Locale.forLanguageTag("tr")
    private const val USER_FILE = "user_phrases.json"

    @Volatile
    private var builtIn: List<Phrase>? = null

    @Volatile
    private var custom: List<Phrase>? = null

    /**
     * Built-in phrases plus the user's own. A custom phrase that a later app update also
     * ships as built-in is hidden, so the same phrase never shows up twice.
     */
    fun all(context: Context): List<Phrase> = index(context).list

    fun byId(context: Context, id: String): Phrase? = index(context).byId[id]

    /** Comparison keys of every phrase, for duplicate checks. */
    private fun keys(context: Context): Set<String> = index(context).keys

    /** Everything derived from the phrase list, computed once and reused (the list has ~1000 items). */
    private class Index(val list: List<Phrase>, val byId: Map<String, Phrase>, val keys: Set<String>)

    @Volatile
    private var cachedIndex: Index? = null

    private fun index(context: Context): Index {
        cachedIndex?.let { return it }
        synchronized(this) {
            cachedIndex?.let { return it }
            val base = builtIn(context)
            val keys = base.mapTo(HashSet()) { normalize(it.english) }
            val extra = custom(context).filter { keys.add(normalize(it.english)) }
            val list = base + extra
            return Index(list, list.associateBy { it.id }, keys).also { cachedIndex = it }
        }
    }

    // ---------------------------------------------------------------- duplicates

    /**
     * Comparison key for the English text: case, punctuation and extra spaces are ignored,
     * so "What does this word mean?" and "what does this word mean" count as the same phrase.
     * Locale.ROOT matters: with a Turkish locale "I" would lowercase to "ı".
     */
    private val NON_WORD = Regex("[^a-z0-9']+")
    private val PLEASE = Regex("\\bplease\\b")
    private val SPACES = Regex("\\s+")

    fun normalize(text: String): String =
        text.lowercase(Locale.ROOT)
            .replace('’', '\'')
            .replace('‘', '\'')
            .replace(NON_WORD, " ")
            // "Can I have a towel, please?" is the same phrase as "Can I have a towel?"
            .replace(PLEASE, " ")
            .replace(SPACES, " ")
            .trim()

    fun isDuplicate(context: Context, english: String): Boolean {
        val key = normalize(english)
        return key.isNotEmpty() && key in keys(context)
    }

    // ---------------------------------------------------------------- adding / deleting

    /** Saves new phrases, silently skipping any whose English text already exists. */
    fun addAll(context: Context, items: List<NewPhrase>): AddResult = synchronized(this) {
        val keys = keys(context).toMutableSet()
        val updated = custom(context).toMutableList()
        val base = System.currentTimeMillis()
        var added = 0
        var duplicates = 0
        items.forEachIndexed { i, n ->
            val key = normalize(n.english)
            if (key.isEmpty() || n.turkish.isBlank()) return@forEachIndexed
            if (!keys.add(key)) {
                duplicates++
            } else {
                updated += Phrase(
                    id = "x${base}_$i",
                    english = n.english.trim(),
                    turkish = n.turkish.trim(),
                    category = n.category.trim().ifBlank { DEFAULT_CATEGORY },
                    level = n.level.coerceIn(1, 3),
                    pronunciation = n.pronunciation.trim(),
                    custom = true,
                )
                added++
            }
        }
        if (added > 0) saveCustom(context, updated)
        AddResult(added, duplicates)
    }

    fun deleteCustom(context: Context, id: String) {
        synchronized(this) {
            saveCustom(context, custom(context).filterNot { it.id == id })
        }
        SrsStore.forget(context, id)
    }

    // ---------------------------------------------------------------- bulk paste

    /** "English – Türkçe", "English - Türkçe", tab, "=", "|" ... optional third part = pronunciation. */
    private val SEPARATOR = Regex("\\t|\\s*[–—|=]\\s*|\\s+-\\s+")
    private val LIST_PREFIX = Regex("^(?:\\d+[.)]\\s*|[•*·-]\\s+)")

    fun parseBulk(context: Context, text: String): BulkPreview {
        val keys = keys(context).toMutableSet()
        val fresh = mutableListOf<NewPhrase>()
        val duplicates = mutableListOf<String>()
        val invalid = mutableListOf<String>()
        text.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach { raw ->
            val line = raw.replace(LIST_PREFIX, "")
            val parts = line.split(SEPARATOR, limit = 3).map { it.trim() }
            if (parts.size < 2 || parts[0].isEmpty() || parts[1].isEmpty()) {
                invalid += raw
                return@forEach
            }
            val key = normalize(parts[0])
            when {
                key.isEmpty() -> invalid += raw
                !keys.add(key) -> duplicates += parts[0]
                else -> fresh += NewPhrase(
                    english = parts[0],
                    turkish = parts[1],
                    pronunciation = parts.getOrElse(2) { "" },
                )
            }
        }
        return BulkPreview(fresh, duplicates, invalid)
    }

    // ---------------------------------------------------------------- storage

    private fun builtIn(context: Context): List<Phrase> {
        builtIn?.let { return it }
        val text = context.applicationContext.assets.open("phrases.json")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val phrases = parse(text, isCustom = false)
        return (phrases + patternDrills(context, phrases)).also { builtIn = it }
    }

    /**
     * Expands assets/patterns.json: every pattern x word becomes one card, e.g.
     * "Can I have ___, please?" + "the menu" -> "Can I have the menu, please?".
     * Sentences that already exist as normal phrases are skipped.
     */
    private fun patternDrills(context: Context, existing: List<Phrase>): List<Phrase> {
        val text = try {
            context.applicationContext.assets.open("patterns.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
        } catch (e: Exception) {
            return emptyList()
        }
        val keys = existing.mapTo(HashSet()) { normalize(it.english) }
        val result = mutableListOf<Phrase>()
        val arr = JSONArray(text)
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val pattern = o.getString("pattern")
            val patternTr = o.getString("turkish")
            val patternPron = o.optString("pronunciation", "")
            val fills = o.getJSONArray("fills")
            for (j in 0 until fills.length()) {
                val f = fills.getJSONObject(j)
                val english = pattern.replace("___", f.getString("english"))
                if (!keys.add(normalize(english))) continue
                val turkish = patternTr.replace("___", f.getString("turkish"))
                    .replaceFirstChar { it.titlecase(TURKISH) }
                result += Phrase(
                    id = "${o.getString("id")}_${j + 1}",
                    english = english,
                    turkish = turkish,
                    category = PATTERN_CATEGORY,
                    level = 2,
                    pronunciation = if (patternPron.isBlank()) "" else
                        patternPron.replace("___", f.optString("pronunciation", "")),
                    pattern = pattern,
                )
            }
        }
        return result
    }

    private fun custom(context: Context): List<Phrase> {
        custom?.let { return it }
        val file = File(context.applicationContext.filesDir, USER_FILE)
        val list = if (file.exists()) {
            runCatching { parse(file.readText(Charsets.UTF_8), isCustom = true) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        return list.also { custom = it }
    }

    private fun saveCustom(context: Context, list: List<Phrase>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("english", p.english)
                    .put("turkish", p.turkish)
                    .put("category", p.category)
                    .put("level", p.level)
                    .put("pronunciation", p.pronunciation)
            )
        }
        File(context.applicationContext.filesDir, USER_FILE).writeText(arr.toString(2), Charsets.UTF_8)
        custom = list
        cachedIndex = null
    }

    private fun parse(text: String, isCustom: Boolean): List<Phrase> {
        val arr = JSONArray(text)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Phrase(
                id = o.getString("id"),
                english = o.getString("english"),
                turkish = o.getString("turkish"),
                category = o.optString("category", DEFAULT_CATEGORY),
                level = o.optInt("level", 1),
                pronunciation = o.optString("pronunciation", ""),
                custom = isCustom,
            )
        }
    }
}
