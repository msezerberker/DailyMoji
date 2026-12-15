package com.dailemoji
import android.app.Activity
import android.os.Bundle
import android.widget.TextView
import android.view.Gravity

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DailyEmojiWorker.schedule(this)
        val emoji = EmojiRepository.today(this)
        setContentView(TextView(this).apply {
            gravity = Gravity.CENTER
            textSize = 20f
            setPadding(32,32,32,32)
            text = "DailyMoji\n\n"+emoji.symbol+"\n"+emoji.name+"\n"+emoji.englishName+"\n\n"+emoji.meaning+"\n\n"+emoji.example+"\n\nAna ekrana widget eklemek için boş bir alana uzun bas ve DailyMoji'yi seç."
        })
    }
}
