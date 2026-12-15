package com.dailemoji
import android.content.Context
import org.json.JSONArray
import java.time.LocalDate
import kotlin.random.Random

data class Emoji(val symbol: String, val name: String, val englishName: String, val meaning: String, val example: String)

object EmojiRepository {
    fun today(context: Context, date: LocalDate = LocalDate.now()): Emoji {
        val json = JSONArray(context.assets.open("emojis.json").bufferedReader().use { it.readText() })
        val day = date.toEpochDay()
        val size = json.length()
        val cycle = Math.floorDiv(day, size.toLong())
        // One deterministic shuffled deck per cycle; stable within a day.
        val index = (0 until size).shuffled(Random(cycle))[Math.floorMod(day, size.toLong()).toInt()]
        val e = json.getJSONObject(index)
        return Emoji(e.getString("emoji"), e.getString("name"), e.getString("englishName"), e.getString("meaning"), e.getString("example"))
    }
}
