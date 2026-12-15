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
        provideContent { EmojiCard(emoji) }
    }
}

private val ink = ColorProvider(Color(0xFFF4F2FF))
private val muted = ColorProvider(Color(0xFFC1BCD1))
private val accent = ColorProvider(Color(0xFFD4C2FF))

@Composable
private fun EmojiCard(emoji: Emoji) {
    val size = LocalSize.current
    val narrow = size.width < 220.dp
    val short = size.height < 130.dp
    val expanded = size.height >= 210.dp && !narrow
    Column(
        modifier = GlanceModifier.fillMaxSize().background(Color(0xFF201D2B))
            .cornerRadius(24.dp).padding(if (short) 10.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("DAILYMOJI  •  BUGÜN", style = TextStyle(color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold), maxLines = 1)
        Spacer(GlanceModifier.height(6.dp))
        if (narrow) {
            Text(emoji.symbol, style = TextStyle(fontSize = if (short) 30.sp else 42.sp))
            Text(emoji.name, style = TextStyle(color = ink, fontSize = 14.sp, fontWeight = FontWeight.Bold), maxLines = 2)
            if (!short) {
                Spacer(GlanceModifier.height(4.dp))
                Text(emoji.meaning, style = TextStyle(color = muted, fontSize = 12.sp), maxLines = 3)
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = GlanceModifier.size(if (expanded) 64.dp else 42.dp)
                        .background(Color(0xFF39314B)).cornerRadius(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(emoji.symbol, style = TextStyle(fontSize = if (expanded) 42.sp else 28.sp))
                }
                Spacer(GlanceModifier.width(10.dp))
                Column(GlanceModifier.defaultWeight()) {
                    Text(emoji.name, style = TextStyle(color = ink, fontSize = if (expanded) 19.sp else 15.sp, fontWeight = FontWeight.Bold), maxLines = 2)
                    if (!short || size.height >= 115.dp) Text(emoji.englishName, style = TextStyle(color = muted, fontSize = 11.sp), maxLines = 1)
                }
            }
            Spacer(GlanceModifier.height(6.dp))
            Text(emoji.meaning, style = TextStyle(color = ink, fontSize = if (expanded) 16.sp else 12.sp), maxLines = if (expanded) 4 else 2)
            if (size.height >= 140.dp) {
                Spacer(GlanceModifier.height(8.dp))
                Column(GlanceModifier.fillMaxWidth().background(Color(0xFF30293D)).cornerRadius(12.dp).padding(8.dp)) {
                    if (expanded) Text("KULLANIM ÖRNEĞİ", style = TextStyle(color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold))
                    Text(emoji.example, style = TextStyle(color = muted, fontSize = if (expanded) 15.sp else 12.sp), maxLines = if (expanded) 4 else 2)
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
