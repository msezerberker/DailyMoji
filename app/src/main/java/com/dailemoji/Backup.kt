package com.dailemoji

import android.content.Context
import org.json.JSONObject
import org.json.JSONArray
import java.time.LocalDate

object Backup {
    private val ints = mapOf("hour" to 0..23, "fontPercent" to 85..125, "opacity" to 0..100, "rainSeconds" to 1..10,"rainDensity" to 5..35,"rainSize" to 20..70,"rainSpeed" to 50..200)
    private val bools = setOf("english","showMeaning","showExample","showSecondary","notifications","rainVibration")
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
        val savedGroups=JSONObject(data.optString("collections","{}"))
        val categories = catalog.map { it.category }.toSet() + "" + savedGroups.keys().asSequence().filter{n->val a=savedGroups.getJSONArray(n);(0 until a.length()).any{a.getString(it) in symbols}}.map(EmojiSource::collection).toList()
        val editor = Preferences.prefs(context).edit().clear()
        for(key in data.keys()) {
            val value = data.get(key)
            when {
                key in ints -> { require(value is Int && value in ints.getValue(key)); editor.putInt(key,value) }
                key in bools -> { require(value is Boolean); editor.putBoolean(key,value) }
                key == "theme" -> { require(value is String && value in themes); editor.putString(key,value) }
                key == "category" -> { require(value is String && value in categories); editor.putString(key,value) }
                key == "favorites" || key == "discovered" -> {
                    require(value is JSONArray && value.length() <= 10000)
                    editor.putStringSet(key,(0 until value.length()).map { value.getString(it) }.filter { it in symbols }.toSet())
                }
                key == "rainEffect" -> {require(value is String && value in RainConfig.effects);editor.putString(key,value)}
                key == "rainDirection" -> {require(value is String && value in RainConfig.directions);editor.putString(key,value)}
                key == "collections" -> {
                    require(value is String);val obj=JSONObject(value);require(obj.length()<=100)
                    val clean=JSONObject()
                    for(n in obj.keys()){require(n.length in 1..60);val a=obj.getJSONArray(n);require(a.length()<=10000);clean.put(n,JSONArray((0 until a.length()).map{a.getString(it)}.filter{it in symbols}.distinct()))}
                    editor.putString(key,clean.toString())
                }
                key.startsWith("widget:") || key.startsWith("look:") -> {
                    val parts=key.split(":")
                    require((parts.size==3 && parts[0]=="widget" && (parts[1].toIntOrNull()?:-1)>0)||(parts.size==2&&parts[0]=="look"))
                    val field=parts.last()
                    when(field){
                        "theme"->{require(value is String&&value in themes);editor.putString(key,value)}
                        "category"->{require(value is String&&value in categories);editor.putString(key,value)}
                        "english","meaning","example","secondary","border"->{require(value is Boolean);editor.putBoolean(key,value)}
                        "font","opacity","radius"->{val range=when(field){"font"->85..125;"opacity"->0..100;else->0..32};require(value is Int&&value in range);editor.putInt(key,value)}
                        "background","ink"->{require(value is String&&(value.isEmpty()||value.matches(Regex("#[0-9a-fA-F]{6}"))));editor.putString(key,value)}
                        "layout"->{require(value is String&&value in listOf("auto","vertical"));editor.putString(key,value)}
                    }
                }
                key.startsWith("day:") -> {
                    LocalDate.parse(key.removePrefix("day:"))
                    require(value is String)
                    if(value in symbols) editor.putString(key,value)
                }
                key.startsWith("learning:") -> {
                    LocalDate.parse(key.removePrefix("learning:"))
                    require(value is String)
                    val parts=value.split(",").map{it.toIntOrNull()?:error("Invalid learning score")}
                    require(parts.size==3&&parts[1] in 1..1000000&&parts[0] in 0..parts[1]&&parts[2] in 1..parts[1]&&parts[1].toLong()<=parts[2].toLong()*LearningRules.ROUND_SIZE)
                    editor.putString(key,value)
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
