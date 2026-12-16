package com.dailemoji

import android.content.Context
import org.json.JSONObject
import org.json.JSONArray
import java.time.LocalDate

object Backup {
    private val ints = mapOf("hour" to 0..23, "fontPercent" to 85..125, "opacity" to 0..100)
    private val bools = setOf("english","showMeaning","showExample","showSecondary","notifications")
    private val themes = setOf("dark","light","pastel","amoled","transparent")
    fun export(context: Context): String {
        val data = JSONObject()
        Preferences.prefs(context).all.forEach { (key,value) ->
            when(value) {
                is Set<*> -> data.put(key,JSONArray(value.toList()))
                is String, is Boolean, is Int -> data.put(key,value)
            }
        }
        return JSONObject().put("format","DailyMoji").put("schema",1).put("data",data).toString(2)
    }
    fun restore(context: Context, text: String) {
        require(text.length <= 2_000_000)
        val root = JSONObject(text)
        require(root.getString("format") == "DailyMoji" && root.getInt("schema") == 1)
        val data = root.getJSONObject("data")
        val catalog = EmojiRepository.all(context)
        val symbols = catalog.map { it.symbol }.toSet()
        val categories = catalog.map { it.category }.toSet() + ""
        val editor = Preferences.prefs(context).edit().clear()
        for(key in data.keys()) {
            val value = data.get(key)
            when {
                key in ints -> { require(value is Int && value in ints.getValue(key)); editor.putInt(key,value) }
                key in bools -> { require(value is Boolean); editor.putBoolean(key,value) }
                key == "theme" -> { require(value is String && value in themes); editor.putString(key,value) }
                key == "category" -> { require(value is String && value in categories); editor.putString(key,value) }
                key == "favorites" -> {
                    require(value is JSONArray && value.length() <= 10000)
                    editor.putStringSet(key,(0 until value.length()).map { value.getString(it) }.filter { it in symbols }.toSet())
                }
                key.startsWith("day:") -> {
                    LocalDate.parse(key.removePrefix("day:"))
                    require(value is String)
                    if(value in symbols) editor.putString(key,value)
                }
                key.startsWith("quiz:") -> {
                    LocalDate.parse(key.removePrefix("quiz:"))
                    require(value is Boolean)
                    editor.putBoolean(key,value)
                }
            }
        }
        check(editor.commit())
    }
}
