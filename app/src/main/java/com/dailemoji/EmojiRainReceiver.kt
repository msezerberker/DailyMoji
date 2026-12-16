package com.dailemoji

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast

/** Explicit, private widget action. Never starts an Activity when permission is granted. */
class EmojiRainReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val c=context.applicationContext
        val english=intent.getBooleanExtra("english",Preferences.english(c))
        val symbol=intent.getStringExtra("symbol")?.takeIf{it.length in 1..64} ?: return
        if(!Settings.canDrawOverlays(c)) {
            Toast.makeText(c,if(english) "Enable Emoji Rain permission in DailyMoji settings" else "DailyMoji ayarlarından Emoji Rain iznini etkinleştir",Toast.LENGTH_LONG).show()
            return
        }
        try {
            EmojiRainOverlay.show(c,symbol)
        } catch(e:Exception) {
            Toast.makeText(c,if(english) "Could not start emoji rain" else "Emoji yağmuru başlatılamadı",Toast.LENGTH_SHORT).show()
        }
    }
}
