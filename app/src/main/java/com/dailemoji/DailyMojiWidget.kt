package com.dailemoji

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.LocalContext
import androidx.glance.currentState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.datastore.preferences.core.Preferences as GlancePreferences
import androidx.glance.background
import androidx.glance.action.clickable
import android.content.Intent
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.action.actionSendBroadcast
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.*
import androidx.glance.text.*
import androidx.glance.unit.ColorProvider

class DailyMojiWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact
    override val stateDefinition = PreferencesGlanceStateDefinition
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val widgetId = androidx.glance.appwidget.GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent {
            val state = currentState<GlancePreferences>()
            val local = LocalContext.current
            val config = WidgetOverrides.get(local,widgetId)
            val emoji = EmojiRepository.forCategory(local,state[WidgetPreferences.category] ?: config.category)
            val english = state[WidgetPreferences.english] ?: config.english
            val look = WidgetOverrides.look(local,widgetId)
            val colors = WidgetOverrides.colors(state[WidgetPreferences.theme] ?: config.theme,look)
            val font = (state[WidgetPreferences.font] ?: look.font) / 100f
            val opacity = state[WidgetPreferences.opacity] ?: look.opacity
            val meaning = state[WidgetPreferences.meaning] ?: look.meaning
            val example = state[WidgetPreferences.example] ?: look.example
            val secondary = state[WidgetPreferences.secondary] ?: look.secondary
            // Read the revision in composition so daily and settings updates invalidate live sessions.
            androidx.compose.runtime.key(state[WidgetPreferences.revision]) {
                EmojiCard(emoji, english, colors, font, opacity, meaning, example, secondary, look, Intent(local, MainActivity::class.java).apply { putExtra("openedWidgetId",widgetId); data=android.net.Uri.parse("dailymoji://widget/"+widgetId) }, Intent(local, EmojiRainReceiver::class.java).apply { putExtra("symbol",emoji.symbol); putExtra("english",english); data=android.net.Uri.parse("dailymoji://rain/"+widgetId) })
            }
        }
    }
}

@Composable
private fun EmojiCard(emoji: Emoji, english: Boolean, colors: Palette, font: Float, opacity: Int, meaning: Boolean, example: Boolean, secondary: Boolean, look: WidgetLook, appIntent: Intent, rainIntent: Intent) {
    val ink = ColorProvider(Color(colors.ink))
    val muted = ColorProvider(Color(colors.muted))
    val accent = ColorProvider(Color(colors.accent))
    val size = LocalSize.current
    val narrow = size.width < 220.dp || look.layout == "vertical"
    val short = size.height < 130.dp
    val expanded = size.height >= 210.dp && !narrow
    Box(GlanceModifier.fillMaxSize().clickable(actionStartActivity(appIntent)).background(if(look.border) Color(colors.accent) else Color.Transparent).cornerRadius(look.radius.dp).padding(if(look.border) 2.dp else 0.dp)) {
    Column(
        modifier = GlanceModifier.fillMaxSize().background(Color(colors.bg).let { it.copy(alpha = it.alpha * opacity / 100f) })
            .cornerRadius(look.radius.dp).padding(if (short) 10.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(if (english) "DAILYMOJI • TODAY" else "DAILYMOJI • BUGÜN", modifier = GlanceModifier.defaultWeight(), style = TextStyle(color = accent, fontSize = (10 * font).sp, fontWeight = FontWeight.Bold), maxLines = 1)
            Box(GlanceModifier.size(32.dp).background(Color(colors.surface)).cornerRadius(12.dp).clickable(actionSendBroadcast(rainIntent)), contentAlignment = Alignment.Center) {
                Text("✨", style = TextStyle(fontSize = 17.sp))
            }
        }
        Spacer(GlanceModifier.height(if (short) 2.dp else 6.dp))
        if (narrow) {
            Text(emoji.symbol, style = TextStyle(fontSize = ((if (short) 30 else 42) * font).sp))
            Text(emoji.title(english), style = TextStyle(color = ink, fontSize = (14 * font).sp, fontWeight = FontWeight.Bold), maxLines = 2)
            if (!short && meaning) {
                Spacer(GlanceModifier.height(4.dp))
                Text(emoji.description(english), style = TextStyle(color = muted, fontSize = (12 * font).sp), maxLines = 3)
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = GlanceModifier.size(if (expanded) 64.dp else 42.dp)
                        .background(Color(colors.surface).let { it.copy(alpha = it.alpha * opacity / 100f) }).cornerRadius(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(emoji.symbol, style = TextStyle(fontSize = ((if (expanded) 42 else 28) * font).sp))
                }
                Spacer(GlanceModifier.width(10.dp))
                Column(GlanceModifier.defaultWeight()) {
                    Text(emoji.title(english), style = TextStyle(color = ink, fontSize = ((if (expanded) 19 else 15) * font).sp, fontWeight = FontWeight.Bold), maxLines = 2)
                    if (secondary && (!short || size.height >= 115.dp)) Text(if (english) emoji.name else emoji.englishName, style = TextStyle(color = muted, fontSize = (11 * font).sp), maxLines = 1)
                }
            }
            Spacer(GlanceModifier.height(6.dp))
            if (meaning) Text(emoji.description(english), style = TextStyle(color = ink, fontSize = ((if (expanded) 16 else 12) * font).sp), maxLines = if (expanded) 4 else 2)
            if (example && size.height >= 140.dp) {
                Spacer(GlanceModifier.height(8.dp))
                Column(GlanceModifier.fillMaxWidth().background(Color(colors.surface).let { it.copy(alpha = it.alpha * opacity / 100f) }).cornerRadius(12.dp).padding(8.dp)) {
                    if (expanded) Text(if (english) "USAGE EXAMPLE" else "KULLANIM ÖRNEĞİ", style = TextStyle(color = accent, fontSize = (10 * font).sp, fontWeight = FontWeight.Bold))
                    Text(emoji.usage(english), style = TextStyle(color = muted, fontSize = ((if (expanded) 15 else 12) * font).sp), maxLines = if (expanded) 4 else 2)
                }
            }
        }
    }
    }
}

class DailyMojiReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = DailyMojiWidget()
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        DailyEmojiWorker.schedule(context)
    }
}
