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
    private const val USER_FILE = "user_phrases.json"

    @Volatile
    private var builtIn: List<Phrase>? = null

    @Volatile
    private var custom: List<Phrase>? = null

    /**
     * Built-in phrases plus the user's own. A custom phrase that a later app update also
     * ships as built-in is hidden, so the same phrase never shows up twice.
     */
    fun all(context: Context): List<Phrase> {
        val base = builtIn(context)
        val keys = base.mapTo(HashSet()) { normalize(it.english) }
        return base + custom(context).filter { normalize(it.english) !in keys }
    }

    fun byId(context: Context, id: String): Phrase? = all(context).firstOrNull { it.id == id }

    // ---------------------------------------------------------------- duplicates

    /**
     * Comparison key for the English text: case, punctuation and extra spaces are ignored,
     * so "What does this word mean?" and "what does this word mean" count as the same phrase.
     * Locale.ROOT matters: with a Turkish locale "I" would lowercase to "ı".
     */
    fun normalize(text: String): String =
        text.lowercase(Locale.ROOT)
            .replace('’', '\'')
            .replace('‘', '\'')
            .replace(Regex("[^a-z0-9']+"), " ")
            .trim()

    fun isDuplicate(context: Context, english: String): Boolean {
        val key = normalize(english)
        return key.isNotEmpty() && all(context).any { normalize(it.english) == key }
    }

    // ---------------------------------------------------------------- adding / deleting

    /** Saves new phrases, silently skipping any whose English text already exists. */
    fun addAll(context: Context, items: List<NewPhrase>): AddResult = synchronized(this) {
        val keys = all(context).map { normalize(it.english) }.toMutableSet()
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
        val keys = all(context).map { normalize(it.english) }.toMutableSet()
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
        return parse(text, isCustom = false).also { builtIn = it }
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
