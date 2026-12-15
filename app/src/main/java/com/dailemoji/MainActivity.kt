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
    private var libraryCategory = ""
    private var query = ""
    private fun categoryName(value: String): String = if (english) value.ifEmpty { "All" } else when(value) {
        "" -> "Tümü"
        "Smileys & Emotion" -> "Yüzler ve duygular"
        "People & Body" -> "İnsanlar ve beden"
        "Animals & Nature" -> "Hayvanlar ve doğa"
        "Food & Drink" -> "Yiyecek ve içecek"
        "Travel & Places" -> "Seyahat ve yerler"
        "Activities" -> "Etkinlikler"
        "Objects" -> "Nesneler"
        "Symbols" -> "Semboller"
        "Flags" -> "Bayraklar"
        else -> value
    }
    private fun checkUpdates(showResult: Boolean) {
        Thread {
            try {
                val url = java.net.URL("https://api.github.com/repos/msezerberker/DailyMoji/releases/latest")
                val connection = url.openConnection() as java.net.HttpURLConnection
                connection.connectTimeout = 8000
                connection.readTimeout = 8000
                connection.setRequestProperty("Accept", "application/vnd.github+json")
                val release = try {
                    if (connection.responseCode == 404) null else org.json.JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                } finally { connection.disconnect() }
                val tag = release?.optString("tag_name", "") ?: ""
                @Suppress("DEPRECATION")
                val version = packageManager.getPackageInfo(packageName, 0).versionCode
                val remote = tag.removePrefix("build-").toIntOrNull() ?: 0
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    if (remote > version) android.app.AlertDialog.Builder(this).setTitle(tr("Yeni sürüm var", "Update available"))
                        .setMessage(tag).setPositiveButton(tr("İndir", "Download")) { _,_ ->
                            startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/msezerberker/DailyMoji/releases/latest")))
                        }.setNegativeButton(tr("Sonra", "Later"),null).show()
                    else if(showResult) Toast.makeText(this,tr("Yeni sürüm bulunamadı.","No newer release found."),Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                if(showResult) runOnUiThread { Toast.makeText(this,tr("Güncelleme kontrolü başarısız.","Update check failed."),Toast.LENGTH_SHORT).show() }
            }
        }.start()
    }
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
        checkUpdates(false)
    }
    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        page = 0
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
        listOf(tr("Bugün","Today"),tr("Geçmiş","History"),tr("Favori","Favorites"),tr("Ayarlar","Settings"),tr("Ara","Search")).forEachIndexed { index, title ->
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
            if(!emoji.curated) card.addView(label(tr("Otomatik örnek • CLDR", "Generated example • CLDR"),11f,p.muted))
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
            4 -> {
                val catalog = EmojiRepository.all(this)
                val categories = listOf("") + catalog.map { it.category }.distinct().sorted()
                val spinner = Spinner(this)
                spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, categories.map { categoryName(it) })
                spinner.setSelection(categories.indexOf(libraryCategory).coerceAtLeast(0))
                body.addView(spinner)
                val search = EditText(this).apply { hint = tr("Emoji veya kelime ara", "Search emoji or keyword"); setSingleLine(true); setText(query); setTextColor(p.ink.toInt()); setHintTextColor(p.muted.toInt()) }
                body.addView(search)
                val count = label("",13f,p.muted)
                body.addView(count)
                val list = ListView(this)
                body.addView(list, LinearLayout.LayoutParams(-1, dp(380)))
                var results = emptyList<Emoji>()
                fun filter() {
                    results = catalog.filter { (libraryCategory.isEmpty() || it.category == libraryCategory) &&
                        listOf(it.symbol,it.name,it.englishName,it.meaning,it.meaningEn).any { value -> value.contains(query,true) } }
                    count.text = results.size.toString() + tr(" emoji"," emojis")
                    list.adapter = object : ArrayAdapter<Emoji>(this, android.R.layout.simple_list_item_1, results) {
                        override fun getView(position: Int, convertView: android.view.View?, parent: android.view.ViewGroup): android.view.View {
                            val v = super.getView(position,convertView,parent) as TextView
                            v.text = results[position].symbol + "  " + results[position].title(english)
                            v.setTextColor(p.ink.toInt())
                            return v
                        }
                    }
                }
                list.setOnItemClickListener { _,_,index,_ ->
                    val e = results[index]
                    android.app.AlertDialog.Builder(this).setTitle(e.symbol+" "+e.title(english))
                        .setMessage(e.description(english)+"\n\n"+e.usage(english)+(if(e.curated) "" else tr("\n\nOtomatik örnek","\n\nGenerated example")))
                        .setPositiveButton(tr("Favori değiştir","Toggle favorite")) { _,_ -> Preferences.toggleFavorite(this,e.symbol) }
                        .setNegativeButton(tr("Kapat","Close"),null).show()
                }
                spinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                    override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
                    override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) { libraryCategory=categories[position]; filter() }
                }
                search.addTextChangedListener(object : android.text.TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { query=s.toString(); filter() }
                    override fun afterTextChanged(s: android.text.Editable?) {}
                })
                filter()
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
                body.addView(label(tr("Günlük kategori","Daily category"),20f,p.ink,true))
                body.addView(button(categoryName(Preferences.category(this))) {
                    val options=listOf("")+EmojiRepository.all(this).map { it.category }.distinct().sorted()
                    android.app.AlertDialog.Builder(this).setTitle(tr("Kategori seç","Choose category"))
                        .setItems(options.map { categoryName(it) }.toTypedArray()) { _,i -> Preferences.setCategory(this,options[i]); render() }.show()
                })
                body.addView(button(tr("Değişim saati: ","Refresh hour: ")+String.format("%02d:00",Preferences.hour(this))) {
                    val hours=(0..23).map { String.format("%02d:00",it) }
                    android.app.AlertDialog.Builder(this).setTitle(tr("Değişim saati","Refresh hour"))
                        .setItems(hours.toTypedArray()) { _,i -> Preferences.setHour(this,i); refreshWidget(); render() }.show()
                })
                body.addView(label(tr("Android pil yönetimi güncellemeyi geciktirebilir.","Android battery management may delay refreshes."),12f,p.muted))
                body.addView(button(tr("Güncellemeleri kontrol et","Check for updates")) { checkUpdates(true) })
                body.addView(label("Unicode CLDR • unicode.org",13f,p.muted))
            }
        }
        setContentView(root)
        root.requestApplyInsets()
    }
}
