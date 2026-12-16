package com.dailemoji

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object WidgetPreferences {
    private val lock = Mutex()
    val english = booleanPreferencesKey("english")
    val category = stringPreferencesKey("category")
    val theme = stringPreferencesKey("theme")
    val font = intPreferencesKey("font")
    val opacity = intPreferencesKey("opacity")
    val meaning = booleanPreferencesKey("meaning")
    val example = booleanPreferencesKey("example")
    val secondary = booleanPreferencesKey("secondary")
    val revision = longPreferencesKey("revision")

    suspend fun publish(context: Context) = lock.withLock {
        val ids = GlanceAppWidgetManager(context).getGlanceIds(DailyMojiWidget::class.java)
        for (id in ids) {
            val config = WidgetOverrides.get(context,GlanceAppWidgetManager(context).getAppWidgetId(id))
            val look = WidgetOverrides.look(context,GlanceAppWidgetManager(context).getAppWidgetId(id))
            updateAppWidgetState(context,id) { state ->
                state[english] = config.english
                state[category] = config.category
                state[theme] = config.theme
                state[font] = look.font
                state[opacity] = look.opacity
                state[meaning] = look.meaning
                state[example] = look.example
                state[secondary] = look.secondary
                state[revision] = (state[revision] ?: 0L) + 1L
            }
        }
    }
}
