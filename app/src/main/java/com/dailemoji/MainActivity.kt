package com.dailemoji

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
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

class MainActivity : ComponentActivity() {
    private var page = 0
    private var openedWidgetId: Int? = null
    private fun readWidgetIntent(intent: android.content.Intent?) {
        openedWidgetId = intent?.getIntExtra("openedWidgetId",-1)?.takeIf { id -> id > 0 && android.appwidget.AppWidgetManager.getInstance(this).getAppWidgetInfo(id)?.provider?.packageName == packageName }
    }
    private var revision by mutableStateOf(0)
    private var screenInstalled = false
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
        readWidgetIntent(intent)
        DailyEmojiWorker.schedule(this)
        render()
        checkUpdates(false)
    }
    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readWidgetIntent(intent)
        page = 0
        render()
    }
    override fun onResume() { super.onResume(); render() }
    private fun render() {
        revision++
        if(screenInstalled) return
        screenInstalled=true
        setContent {
            val generation=revision
            DailyMojiScreen(this, generation, page, openedWidgetId=openedWidgetId,
                onPage={ page=it; render() },
                onChange={ refreshWidget(); render() },
                onCopy={ copyEmoji(it) }, onShare={ shareEmoji(it) },
                onBackup={ backupPicker(it) }, onUpdates={ checkUpdates(true) },
                onNotifications={ enabled ->
                    Preferences.setBool(this,"notifications",enabled)
                    if(enabled && android.os.Build.VERSION.SDK_INT>=33 &&
                        checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED) {
                        requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),200)
                    }
                    if(!enabled) getSystemService(android.app.NotificationManager::class.java).cancel(101)
                    refreshWidget(); render()
                })
        }
    }
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode,permissions,grantResults)
        if(requestCode==200) {
            if(grantResults.firstOrNull()!=android.content.pm.PackageManager.PERMISSION_GRANTED) Preferences.setBool(this,"notifications",false)
            refreshWidget(); render()
        }
    }
}
