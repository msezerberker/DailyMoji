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
            updateAppWidgetState(context,id) { state ->
                state[english] = Preferences.english(context)
                state[theme] = Preferences.theme(context)
                state[font] = Preferences.fontPercent(context)
                state[opacity] = Preferences.opacity(context)
                state[meaning] = Preferences.showMeaning(context)
                state[example] = Preferences.showExample(context)
                state[secondary] = Preferences.showSecondary(context)
                state[revision] = (state[revision] ?: 0L) + 1L
            }
        }
    }
}
