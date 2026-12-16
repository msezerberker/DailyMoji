package com.dailemoji
import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast

class EmojiRainActivity : Activity() {
    private var requested=false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requested=savedInstanceState?.getBoolean("requested") ?: false
    }
    override fun onSaveInstanceState(outState:Bundle) {
        outState.putBoolean("requested",requested)
        super.onSaveInstanceState(outState)
    }
    override fun onResume() {
        super.onResume()
        if(Settings.canDrawOverlays(this)) {
            val symbol=intent.getStringExtra("symbol")?.takeIf{it.length in 1..64} ?: EmojiRepository.today(this).symbol
            try {
                EmojiRainOverlay.show(applicationContext,symbol)
            } catch(e:Exception) {
                Toast.makeText(this,if(Preferences.english(this)) "Could not start emoji rain" else "Emoji yağmuru başlatılamadı",Toast.LENGTH_SHORT).show()
            }
            finish()
            overridePendingTransition(0,0)
        } else if(!requested) {
            requested=true
            Toast.makeText(this,if(Preferences.english(this)) "Allow display over other apps for Emoji Rain" else "Emoji yağmuru için diğer uygulamaların üzerinde gösterme iznini aç",Toast.LENGTH_LONG).show()
            try { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+packageName))) }
            catch(e:Exception) { finish() }
        } else {
            finish()
        }
    }
}
