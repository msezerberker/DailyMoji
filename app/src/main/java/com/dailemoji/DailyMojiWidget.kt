package com.dailemoji
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.background
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.*
import androidx.glance.text.*
import androidx.glance.unit.ColorProvider

class DailyMojiWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val emoji = EmojiRepository.today(context)
        provideContent { EmojiCard(emoji) }
    }
}

@Composable
private fun EmojiCard(emoji: Emoji) {
    val white = ColorProvider(Color(0xFFF5F5F5))
    val muted = ColorProvider(Color(0xFFBBC1CF))
    Column(GlanceModifier.fillMaxSize().background(Color(0xFF171923)).padding(12.dp)) {
        Text("GÜNÜN EMOJİSİ", style = TextStyle(color = muted, fontSize = 11.sp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(emoji.symbol, style = TextStyle(fontSize = 36.sp))
            Spacer(GlanceModifier.width(10.dp))
            Column {
                Text(emoji.name, style = TextStyle(color = white, fontSize = 16.sp, fontWeight = FontWeight.Bold))
                Text(emoji.englishName, style = TextStyle(color = muted, fontSize = 11.sp))
            }
        }
        Spacer(GlanceModifier.height(6.dp))
        Text(emoji.meaning, style = TextStyle(color = white, fontSize = 13.sp))
        Spacer(GlanceModifier.height(6.dp))
        Text(emoji.example, style = TextStyle(color = muted, fontSize = 12.sp))
    }
}

class DailyMojiReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = DailyMojiWidget()
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        DailyEmojiWorker.schedule(context)
    }
}
