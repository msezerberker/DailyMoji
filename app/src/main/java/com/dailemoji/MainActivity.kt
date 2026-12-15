package com.dailemoji

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.*
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

class MainActivity : Activity() {
    private var page = 0
    private val english get() = Preferences.english(this)
    private fun tr(t: String, e: String) = if (english) e else t
    private fun dp(value: Int) = (value * resources.displayMetrics.density + 0.5f).toInt()
    private fun refreshWidget() {
        WorkManager.getInstance(this).enqueue(OneTimeWorkRequestBuilder<DailyEmojiWorker>().build())
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DailyEmojiWorker.schedule(this)
        render()
    }
    override fun onResume() { super.onResume(); render() }
    private fun render() {
        val theme = Preferences.theme(this)
        val p = palette(if (theme == "transparent") "dark" else theme)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(p.bg.toInt())
            setPadding(dp(16),dp(16),dp(16),dp(12))
        }
        // Keep content inside system insets, including Android 15 edge-to-edge.
        root.setOnApplyWindowInsetsListener { v, insets ->
            @Suppress("DEPRECATION")
            v.setPadding(dp(16)+insets.systemWindowInsetLeft,dp(16)+insets.systemWindowInsetTop,
                dp(16)+insets.systemWindowInsetRight,dp(12)+insets.systemWindowInsetBottom)
            insets
        }
        fun label(value: String, size: Float, color: Long = p.ink, bold: Boolean = false) =
            TextView(this).apply { text = value; textSize = size; setTextColor(color.toInt()); if(bold) setTypeface(null, Typeface.BOLD) }
        fun bg(color: Long, radius: Int = 20) = GradientDrawable().apply { setColor(color.toInt()); cornerRadius = dp(radius).toFloat() }
        fun button(value: String, action: () -> Unit) = Button(this).apply {
            text = value; isAllCaps = false; setTextColor(p.ink.toInt()); background = bg(p.surface, 12)
            setOnClickListener { action() }
        }
        root.addView(label("DailyMoji", 30f, p.ink, true))
        root.addView(label(tr("Her gün yeni bir anlam", "One day. One emoji. One meaning."), 14f, p.muted))
        val nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(tr("Bugün","Today"),tr("Geçmiş","History"),tr("Favori","Favorites"),tr("Ayarlar","Settings")).forEachIndexed { index, title ->
            nav.addView(button(title) { page=index; render() }, LinearLayout.LayoutParams(0,dp(48),1f).apply { setMargins(dp(2),dp(8),dp(2),dp(8)) })
        }
        root.addView(nav)
        val scroll = ScrollView(this)
        val body = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1,0,1f))
        val current = EmojiRepository.today(this)
        fun card(emoji: Emoji, date: String? = null) {
            val card = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; background=bg(p.surface); setPadding(dp(16),dp(16),dp(16),dp(16)) }
            date?.let { card.addView(label(it,12f,p.accent)) }
            card.addView(label(emoji.symbol,if(page==0) 58f else 32f))
            card.addView(label(emoji.title(english),22f,p.ink,true))
            card.addView(label(emoji.description(english),16f))
            card.addView(label(emoji.usage(english),15f,p.muted))
            val saved=emoji.symbol in Preferences.favorites(this)
            card.addView(button(if(saved) tr("★ Favoriden çıkar","★ Remove favorite") else tr("☆ Favoriye ekle","☆ Add favorite")) {
                Preferences.toggleFavorite(this,emoji.symbol); render()
            })
            body.addView(card, LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(12) })
        }
        when(page) {
            0 -> { card(current); body.addView(label(tr("Ana ekrandan DailyMoji widget'ını ekleyebilirsin.","Add DailyMoji from your home screen widget picker."),14f,p.muted)) }
            1 -> {
                val catalog=EmojiRepository.all(this).associateBy { it.symbol }
                Preferences.history(this).toSortedMap(reverseOrder()).forEach { (date,symbol) -> catalog[symbol]?.let { card(it,date) } }
            }
            2 -> {
                val favorites=Preferences.favorites(this)
                if(favorites.isEmpty()) body.addView(label(tr("Henüz favori yok.","No favorites yet."),16f,p.muted))
                EmojiRepository.all(this).filter { it.symbol in favorites }.forEach { card(it) }
            }
            3 -> {
                body.addView(label(tr("Dil","Language"),20f,p.ink,true))
                body.addView(button(if(english) "English  •  Türkçeye geç" else "Türkçe  •  Switch to English") {
                    Preferences.setEnglish(this,!english); refreshWidget(); render()
                })
                body.addView(label(tr("Widget teması","Widget theme"),20f,p.ink,true))
                listOf("dark" to tr("Koyu","Dark"),"amoled" to "AMOLED","pastel" to "Pastel","light" to tr("Açık","Light"),"transparent" to tr("Şeffaf","Transparent")).forEach { (id,title) ->
                    body.addView(button((if(theme==id) "✓ " else "")+title) { Preferences.setTheme(this,id); refreshWidget(); render() })
                }
                body.addView(label(tr("Emoji sayısı: ","Emoji count: ")+EmojiRepository.all(this).size,14f,p.muted))
                body.addView(label("Unicode CLDR • unicode.org",13f,p.muted))
            }
        }
        setContentView(root)
        root.requestApplyInsets()
    }
}
