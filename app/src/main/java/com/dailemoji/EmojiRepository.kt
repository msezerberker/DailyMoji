package com.dailemoji
import android.content.Context
import org.json.JSONArray
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.random.Random

data class Emoji(val symbol: String, val name: String, val englishName: String, val meaning: String, val example: String, val meaningEn: String, val exampleEn: String, val category: String, val curated: Boolean) {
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
                    e.optString("meaningEn", en), e.optString("exampleEn", "Today's theme: $en $symbol"), e.optString("category", "Other"), !e.optBoolean("generated", true))
            }.also { cache = it }
        }
    }
    fun forCategory(context: Context, category: String, date: LocalDate = DailyRules.day(LocalDateTime.now(),Preferences.hour(context))): Emoji {
        val current=today(context,date)
        val groups=if(EmojiSource.isCollection(category)) Collections.read(context) else emptyMap()
        if(category.isEmpty() || EmojiSource.matches(category,current.category,current.symbol,groups)) return current
        val pool=all(context).filter { EmojiSource.matches(category,it.category,it.symbol,groups) }
        if(pool.isEmpty()) return current
        return pool[ Math.floorMod(date.toEpochDay(),pool.size.toLong()).toInt() ]
    }
    @Synchronized fun today(context: Context, date: LocalDate = DailyRules.day(LocalDateTime.now(), Preferences.hour(context))): Emoji {
        val full = all(context)
        val category = Preferences.category(context)
        val groups=if(EmojiSource.isCollection(category)) Collections.read(context) else emptyMap()
        val catalog = full.filter { EmojiSource.matches(category,it.category,it.symbol,groups) }.ifEmpty { full }
        val day = date.toString()
        val history = Preferences.history(context)
        history[day]?.let { symbol -> full.find { it.symbol == symbol }?.let { if(!EmojiSource.isCollection(category) || it in catalog) return it } }
        val selected = DailyRules.choose(catalog.map { it.symbol }, history, date)
        val emoji = catalog.first { it.symbol == selected }
        Preferences.remember(context, day, emoji.symbol)
        return emoji
    }
}
