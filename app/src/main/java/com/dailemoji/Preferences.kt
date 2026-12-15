package com.dailemoji

import android.content.Context

object Preferences {
    internal fun prefs(c: Context) = c.getSharedPreferences("daily_moji", Context.MODE_PRIVATE)
    fun fontPercent(c: Context) = prefs(c).getInt("fontPercent",100).coerceIn(85,125)
    fun opacity(c: Context) = prefs(c).getInt("opacity",100).coerceIn(0,100)
    fun showMeaning(c: Context) = prefs(c).getBoolean("showMeaning",true)
    fun showExample(c: Context) = prefs(c).getBoolean("showExample",true)
    fun showSecondary(c: Context) = prefs(c).getBoolean("showSecondary",true)
    fun setInt(c: Context, key: String, value: Int) { prefs(c).edit().putInt(key,value).apply() }
    fun setBool(c: Context, key: String, value: Boolean) { prefs(c).edit().putBoolean(key,value).apply() }
    fun quizResults(c: Context): Map<String,Boolean> = prefs(c).all.mapNotNull { (k,v) ->
        if(k.startsWith("quiz:") && v is Boolean) k.removePrefix("quiz:") to v else null
    }.toMap()
    fun recordQuiz(c: Context, day: String, correct: Boolean) {
        if(!prefs(c).contains("quiz:$day")) prefs(c).edit().putBoolean("quiz:$day",correct).apply()
    }
    fun category(c: Context) = prefs(c).getString("category", "") ?: ""
    fun setCategory(c: Context, value: String) { prefs(c).edit().putString("category", value).apply() }
    fun hour(c: Context) = prefs(c).getInt("hour", 0)
    fun setHour(c: Context, value: Int) { prefs(c).edit().putInt("hour", value).apply() }
    fun english(c: Context) = prefs(c).getBoolean("english", false)
    fun setEnglish(c: Context, value: Boolean) { prefs(c).edit().putBoolean("english", value).apply() }
    fun theme(c: Context) = prefs(c).getString("theme", "dark") ?: "dark"
    fun setTheme(c: Context, value: String) { prefs(c).edit().putString("theme", value).apply() }
    fun favorites(c: Context): Set<String> = prefs(c).getStringSet("favorites", emptySet())?.toSet() ?: emptySet()
    fun toggleFavorite(c: Context, symbol: String) {
        val set = favorites(c).toMutableSet()
        if (!set.add(symbol)) set.remove(symbol)
        prefs(c).edit().putStringSet("favorites", set).apply()
    }
    fun history(c: Context): Map<String, String> = prefs(c).all.mapNotNull { (k,v) ->
        if (k.startsWith("day:") && v is String) k.removePrefix("day:") to v else null
    }.toMap()
    fun remember(c: Context, day: String, symbol: String) {
        prefs(c).edit().putString("day:$day", symbol).apply()
    }
}

data class Palette(val bg: Long, val surface: Long, val ink: Long, val muted: Long, val accent: Long)
fun palette(theme: String): Palette = when(theme) {
    "amoled" -> Palette(0xFF000000, 0xFF191919, 0xFFFFFFFF, 0xFFCCCCCC, 0xFFD4C2FF)
    "pastel" -> Palette(0xFFF2E4FF, 0xFFE4D1F3, 0xFF332340, 0xFF59476B, 0xFF65418C)
    "light" -> Palette(0xFFF8F7FC, 0xFFEAE7F0, 0xFF24212D, 0xFF555060, 0xFF6344A0)
    "transparent" -> Palette(0x00000000, 0xB030293D, 0xFFFFFFFF, 0xFFE4DDF2, 0xFFE3D4FF)
    else -> Palette(0xFF201D2B, 0xFF30293D, 0xFFF4F2FF, 0xFFC1BCD1, 0xFFD4C2FF)
}
