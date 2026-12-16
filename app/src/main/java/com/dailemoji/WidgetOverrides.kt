package com.dailemoji
import android.content.Context
data class WidgetConfig(val theme: String, val english: Boolean, val category: String)
object WidgetOverrides {
    fun get(c: Context,id: Int): WidgetConfig {
        val p=Preferences.prefs(c)
        return WidgetConfig(p.getString("widget:$id:theme",null) ?: Preferences.theme(c),
            p.getBoolean("widget:$id:english",Preferences.english(c)),
            p.getString("widget:$id:category",null) ?: Preferences.category(c))
    }
    fun set(c: Context,id: Int,config: WidgetConfig) {
        Preferences.prefs(c).edit().putString("widget:$id:theme",config.theme).putBoolean("widget:$id:english",config.english)
            .putString("widget:$id:category",config.category).apply()
    }
    fun reset(c: Context,id: Int) {
        val p=Preferences.prefs(c)
        val editor=p.edit()
        p.all.keys.filter { it.startsWith("widget:$id:") }.forEach { editor.remove(it) }
        editor.apply()
    }
}
