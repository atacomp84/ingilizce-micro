package com.ingilizce.mikro.data

import android.content.Context
import org.json.JSONArray

/** One learning item. Fields mirror assets/phrases.json. */
data class Phrase(
    val id: String,
    val english: String,
    val turkish: String,
    val category: String,
    val level: Int,
    val pronunciation: String,
)

object PhraseRepository {
    @Volatile
    private var cache: List<Phrase>? = null

    fun all(context: Context): List<Phrase> {
        cache?.let { return it }
        val text = context.applicationContext.assets.open("phrases.json")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val arr = JSONArray(text)
        val list = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Phrase(
                id = o.getString("id"),
                english = o.getString("english"),
                turkish = o.getString("turkish"),
                category = o.optString("category", "Genel"),
                level = o.optInt("level", 1),
                pronunciation = o.optString("pronunciation", ""),
            )
        }
        cache = list
        return list
    }

    fun byId(context: Context, id: String): Phrase? = all(context).firstOrNull { it.id == id }
}
