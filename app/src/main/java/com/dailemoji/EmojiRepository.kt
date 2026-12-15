package com.dailemoji
import android.content.Context
import org.json.JSONArray
import java.time.LocalDate
import kotlin.random.Random

data class Emoji(val symbol: String, val name: String, val englishName: String, val meaning: String, val example: String, val meaningEn: String, val exampleEn: String) {
    fun title(english: Boolean) = if (english) englishName else name
    fun description(english: Boolean) = if (english) meaningEn else meaning
    fun usage(english: Boolean) = if (english) exampleEn else example
}
object EmojiRepository {
    @Volatile private var cache: List<Emoji>? = null
    fun all(context: Context): List<Emoji> = cache ?: synchronized(this) {
        cache ?: run {
            val file = if (context.assets.list("")?.contains("catalog.json") == true) "catalog.json" else "emojis.json"
            val json = JSONArray(context.assets.open(file).bufferedReader().use { it.readText() })
            (0 until json.length()).map { i ->
                val e = json.getJSONObject(i)
                val en = e.getString("englishName")
                val symbol = e.getString("emoji")
                Emoji(symbol, e.getString("name"), en, e.getString("meaning"), e.getString("example"),
                    e.optString("meaningEn", en), e.optString("exampleEn", "Today's theme: $en $symbol"))
            }.also { cache = it }
        }
    }
    @Synchronized fun today(context: Context, date: LocalDate = LocalDate.now()): Emoji {
        val catalog = all(context)
        val day = date.toString()
        val history = Preferences.history(context)
        history[day]?.let { symbol -> catalog.find { it.symbol == symbol }?.let { return it } }
        val used = history.values.toSet()
        val remaining = catalog.filterNot { it.symbol in used }.ifEmpty { catalog.filterNot { it.symbol == history.maxByOrNull { it.key }?.value }.ifEmpty { catalog } }
        val emoji = remaining.random(Random(date.toEpochDay()))
        Preferences.remember(context, day, emoji.symbol)
        return emoji
    }
}
