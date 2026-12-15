package com.dailemoji

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.*
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.ExistingWorkPolicy
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancel
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import androidx.work.WorkManager

class MainActivity : Activity() {
    private var page = 0
    private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val widgetRefreshLock = Mutex()
    override fun onDestroy() {
        widgetScope.cancel()
        super.onDestroy()
    }
    private fun shareText(e: Emoji) = e.symbol+" "+e.title(english)+"\n"+e.description(english)+"\n"+e.usage(english)
    private fun copyEmoji(e: Emoji) {
        (getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("DailyMoji",shareText(e)))
        Toast.makeText(this,tr("Kopyalandı","Copied"),Toast.LENGTH_SHORT).show()
    }
    private fun shareEmoji(e: Emoji) {
        startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type="text/plain"; putExtra(android.content.Intent.EXTRA_TEXT,shareText(e))
        },null))
    }
    private fun backupPicker(export: Boolean) {
        val intent=android.content.Intent(if(export) android.content.Intent.ACTION_CREATE_DOCUMENT else android.content.Intent.ACTION_OPEN_DOCUMENT)
        intent.addCategory(android.content.Intent.CATEGORY_OPENABLE)
        intent.type=if(export) "application/json" else "*/*"
        if(export) intent.putExtra(android.content.Intent.EXTRA_TITLE,"DailyMoji-backup.json")
        startActivityForResult(intent,if(export) 101 else 102)
    }
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if(resultCode!=RESULT_OK || requestCode !in 101..102) return
        val uri=data?.data ?: return
        try {
            if(requestCode==101) {
                val out=contentResolver.openOutputStream(uri,"wt") ?: error("No output")
                out.bufferedWriter().use { it.write(Backup.export(this)) }
                Toast.makeText(this,tr("Yedek kaydedildi","Backup saved"),Toast.LENGTH_SHORT).show()
            } else {
                val input=contentResolver.openInputStream(uri) ?: error("No input")
                val bytes=input.use { stream ->
                    val out=java.io.ByteArrayOutputStream()
                    val buffer=ByteArray(8192)
                    while(true) {
                        val n=stream.read(buffer)
                        if(n<0) break
                        require(out.size()+n<=2_000_000)
                        out.write(buffer,0,n)
                    }
                    out.toByteArray()
                }
                android.app.AlertDialog.Builder(this).setTitle(tr("Yedeği geri yükle","Restore backup"))
                    .setMessage(tr("Mevcut geçmiş, favoriler ve ayarlar değiştirilecek.","Current history, favorites and settings will be replaced."))
                    .setNegativeButton(tr("İptal","Cancel"),null)
                    .setPositiveButton(tr("Geri yükle","Restore")) { _,_ ->
                        try { Backup.restore(this,bytes.toString(Charsets.UTF_8)); refreshWidget(); render()
                            Toast.makeText(this,tr("Yedek geri yüklendi","Backup restored"),Toast.LENGTH_SHORT).show()
                        } catch(e: Exception) { Toast.makeText(this,tr("Geçersiz yedek","Invalid backup"),Toast.LENGTH_LONG).show() }
                    }.show()
            }
        } catch(e: Exception) { Toast.makeText(this,tr("Dosya işlemi başarısız","File operation failed"),Toast.LENGTH_LONG).show() }
    }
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
        val context = applicationContext
        widgetScope.launch {
            widgetRefreshLock.withLock {
                try {
                    WidgetPreferences.publish(context)
                    DailyMojiWidget().updateAll(context)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    WorkManager.getInstance(context).enqueueUniqueWork("daily-moji-settings-refresh",
                        ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<DailyEmojiWorker>().build())
                }
            }
        }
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
        listOf(tr("Bugün","Today"),tr("Geçmiş","History"),tr("Favori","Favorites"),tr("Ayarlar","Settings"),tr("Ara","Search"),tr("Öğren","Learn")).forEachIndexed { index, title ->
            val active = page == index
            val tab = button(title) { if(page != index) { page=index; render() } }.apply {
                isSelected = active
                textSize = 13f
                setPadding(dp(6),0,dp(6),0)
                setTextColor((if(active) p.accent else p.muted).toInt())
                setTypeface(null, if(active) Typeface.BOLD else Typeface.NORMAL)
                val shape = bg(if(active) p.surface else p.bg, 14).apply {
                    if(active) setStroke(dp(2),p.accent.toInt())
                }
                background = android.graphics.drawable.RippleDrawable(
                    android.content.res.ColorStateList.valueOf((p.accent.toInt() and 0x00FFFFFF) or 0x33000000),
                    shape, null)
            }
            nav.addView(tab, LinearLayout.LayoutParams(dp(88),dp(48)).apply { setMargins(dp(2),dp(8),dp(2),dp(8)) })
        }
        root.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled=false
            addView(nav)
            post {
                nav.getChildAt(page)?.let { tab -> smoothScrollTo((tab.left + tab.width/2 - width/2).coerceAtLeast(0),0) }
            }
        })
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
            card.addView(button(tr("Kopyala","Copy")) { copyEmoji(emoji) })
            card.addView(button(tr("Paylaş","Share")) { shareEmoji(emoji) })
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
            5 -> {
                val day=DailyRules.day(java.time.LocalDateTime.now(),Preferences.hour(this)).toString()
                val scores=Preferences.quizResults(this)
                val total=scores.size
                val correct=scores.values.count { it }
                body.addView(label(tr("Günlük mini test","Daily quiz"),24f,p.ink,true))
                body.addView(label(tr("Doğru: ","Correct: ")+correct+" / "+total,18f,p.accent))
                if(day in scores) {
                    body.addView(label(if(scores[day]==true) tr("Bugünün testi doğru tamamlandı!","Today's quiz: correct!") else tr("Bugünün testi tamamlandı. Yarın tekrar dene.","Today's quiz is complete. Try again tomorrow."),18f))
                    body.addView(label(current.symbol+" "+current.title(english),26f,p.ink,true))
                    body.addView(label(current.description(english),16f))
                } else {
                    val random=kotlin.random.Random(day.hashCode())
                    val pool=EmojiRepository.all(this).filter { it.symbol!=current.symbol && it.title(english)!=current.title(english) }.distinctBy { it.title(english) }
                    val choices=(pool.shuffled(random).take(3)+current).shuffled(random)
                    body.addView(label(current.symbol,64f))
                    body.addView(label(tr("Bu emojinin adı nedir?","What is this emoji called?"),20f))
                    choices.forEach { choice ->
                        body.addView(button(choice.title(english)) {
                            val ok=choice.symbol==current.symbol
                            Preferences.recordQuiz(this,day,ok)
                            Toast.makeText(this,if(ok) tr("Doğru!","Correct!") else tr("Doğru cevap: ","Correct answer: ")+current.title(english),Toast.LENGTH_LONG).show()
                            render()
                        })
                    }
                }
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
                val adapter = object : ArrayAdapter<Emoji>(this, android.R.layout.simple_list_item_1, mutableListOf<Emoji>()) {
                    override fun getView(position: Int, convertView: android.view.View?, parent: android.view.ViewGroup): android.view.View {
                        val v = super.getView(position,convertView,parent) as TextView
                        val e = getItem(position)!!
                        v.text = e.symbol + "  " + e.title(english)
                        v.setTextColor(p.ink.toInt())
                        return v
                    }
                }
                list.adapter = adapter
                fun filter() {
                    results = catalog.filter { (libraryCategory.isEmpty() || it.category == libraryCategory) &&
                        listOf(it.symbol,it.name,it.englishName,it.meaning,it.meaningEn).any { value -> value.contains(query,true) } }
                    count.text = results.size.toString() + tr(" emoji"," emojis")
                    adapter.setNotifyOnChange(false)
                    adapter.clear()
                    adapter.addAll(results)
                    adapter.notifyDataSetChanged()
                }
                list.setOnItemClickListener { _,_,index,_ ->
                    val e = adapter.getItem(index) ?: return@setOnItemClickListener
                    android.app.AlertDialog.Builder(this).setTitle(e.symbol+" "+e.title(english))
                        .setMessage(e.description(english)+"\n\n"+e.usage(english)+(if(e.curated) "" else tr("\n\nOtomatik örnek","\n\nGenerated example")))
                        .setPositiveButton(tr("Favori değiştir","Toggle favorite")) { _,_ -> Preferences.toggleFavorite(this,e.symbol) }
                        .setNeutralButton(tr("Paylaş","Share")) { _,_ -> shareEmoji(e) }
                        .setNegativeButton(tr("Kapat","Close"),null).show()
                }
                spinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                    override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
                    override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) { libraryCategory=categories[position]; filter() }
                }
                val searchHandler = android.os.Handler(android.os.Looper.getMainLooper())
                val pendingFilter = Runnable { filter() }
                search.addTextChangedListener(object : android.text.TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { query=s.toString(); searchHandler.removeCallbacks(pendingFilter); searchHandler.postDelayed(pendingFilter,180) }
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
                body.addView(label(tr("Widget görünümü","Widget appearance"),20f,p.ink,true))
                fun range(key: String, title: String, min: Int, max: Int, value: Int) {
                    val text=label(title+": "+value+"%",14f,p.muted)
                    body.addView(text)
                    body.addView(SeekBar(this).apply {
                        this.max=max-min; progress=value-min
                        setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener {
                            override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) { text.text=title+": "+(progress+min)+"%" }
                            override fun onStartTrackingTouch(bar: SeekBar?) {}
                            override fun onStopTrackingTouch(bar: SeekBar?) { Preferences.setInt(this@MainActivity,key,progress+min); refreshWidget() }
                        })
                    })
                }
                range("fontPercent",tr("Yazı boyutu","Font size"),85,125,Preferences.fontPercent(this))
                range("opacity",tr("Opaklık","Opacity"),0,100,Preferences.opacity(this))
                listOf(Triple("showMeaning",tr("Anlam","Meaning"),Preferences.showMeaning(this)),
                    Triple("showExample",tr("Örnek","Example"),Preferences.showExample(this)),
                    Triple("showSecondary",tr("İkinci dilde isim","Secondary name"),Preferences.showSecondary(this))).forEach { (key,title,enabled) ->
                    body.addView(Switch(this).apply { text=title; setTextColor(p.ink.toInt()); isChecked=enabled
                        setOnCheckedChangeListener { _, checked -> Preferences.setBool(this@MainActivity,key,checked); refreshWidget() } })
                }
                body.addView(label(tr("Yedekleme","Backup"),20f,p.ink,true))
                body.addView(button(tr("JSON dışa aktar","Export JSON")) { backupPicker(true) })
                body.addView(button(tr("JSON geri yükle","Restore JSON")) { backupPicker(false) })
                body.addView(button(tr("Güncellemeleri kontrol et","Check for updates")) { checkUpdates(true) })
                body.addView(label("Unicode CLDR • unicode.org",13f,p.muted))
            }
        }
        setContentView(root)
        root.requestApplyInsets()
    }
}
