package com.dailemoji

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.background
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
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
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val emoji = EmojiRepository.today(context)
        val english = Preferences.english(context)
        val colors = palette(Preferences.theme(context))
        provideContent { EmojiCard(emoji, english, colors) }
    }
}

@Composable
private fun EmojiCard(emoji: Emoji, english: Boolean, colors: Palette) {
    val ink = ColorProvider(Color(colors.ink))
    val muted = ColorProvider(Color(colors.muted))
    val accent = ColorProvider(Color(colors.accent))
    val size = LocalSize.current
    val narrow = size.width < 220.dp
    val short = size.height < 130.dp
    val expanded = size.height >= 210.dp && !narrow
    Column(
        modifier = GlanceModifier.fillMaxSize().background(Color(colors.bg))
            .cornerRadius(24.dp).clickable(actionStartActivity<MainActivity>()).padding(if (short) 10.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(if (english) "DAILYMOJI  •  TODAY" else "DAILYMOJI  •  BUGÜN", style = TextStyle(color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold), maxLines = 1)
        Spacer(GlanceModifier.height(6.dp))
        if (narrow) {
            Text(emoji.symbol, style = TextStyle(fontSize = if (short) 30.sp else 42.sp))
            Text(emoji.title(english), style = TextStyle(color = ink, fontSize = 14.sp, fontWeight = FontWeight.Bold), maxLines = 2)
            if (!short) {
                Spacer(GlanceModifier.height(4.dp))
                Text(emoji.description(english), style = TextStyle(color = muted, fontSize = 12.sp), maxLines = 3)
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = GlanceModifier.size(if (expanded) 64.dp else 42.dp)
                        .background(Color(colors.surface)).cornerRadius(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(emoji.symbol, style = TextStyle(fontSize = if (expanded) 42.sp else 28.sp))
                }
                Spacer(GlanceModifier.width(10.dp))
                Column(GlanceModifier.defaultWeight()) {
                    Text(emoji.title(english), style = TextStyle(color = ink, fontSize = if (expanded) 19.sp else 15.sp, fontWeight = FontWeight.Bold), maxLines = 2)
                    if (!short || size.height >= 115.dp) Text(if (english) emoji.name else emoji.englishName, style = TextStyle(color = muted, fontSize = 11.sp), maxLines = 1)
                }
            }
            Spacer(GlanceModifier.height(6.dp))
            Text(emoji.description(english), style = TextStyle(color = ink, fontSize = if (expanded) 16.sp else 12.sp), maxLines = if (expanded) 4 else 2)
            if (size.height >= 140.dp) {
                Spacer(GlanceModifier.height(8.dp))
                Column(GlanceModifier.fillMaxWidth().background(Color(colors.surface)).cornerRadius(12.dp).padding(8.dp)) {
                    if (expanded) Text(if (english) "USAGE EXAMPLE" else "KULLANIM ÖRNEĞİ", style = TextStyle(color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold))
                    Text(emoji.usage(english), style = TextStyle(color = muted, fontSize = if (expanded) 15.sp else 12.sp), maxLines = if (expanded) 4 else 2)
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
