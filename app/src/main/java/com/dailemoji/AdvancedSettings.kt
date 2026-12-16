package com.dailemoji
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.LocalDateTime

@Composable internal fun RainSettings(c:Context,revision:Int,onChange:()->Unit){
    val cfg=remember(revision){RainConfig.read(c)}
    val en=Preferences.english(c)
    fun tr(t:String,e:String)=if(en)e else t
    fun set(k:String,v:String){Preferences.prefs(c).edit().putString(k,v).apply();onChange()}
    Text("Emoji Rain",style=MaterialTheme.typography.titleLarge)
    OutlinedButton(onClick={
        try {
            c.startActivity(android.content.Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,android.net.Uri.parse("package:"+c.packageName)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch(_:Exception) {
            android.widget.Toast.makeText(c,tr("İzin ekranı açılamadı","Could not open permission settings"),android.widget.Toast.LENGTH_SHORT).show()
        }
    }) { Text(tr("Ekran üzerinde gösterim izni","Display over other apps permission")) }
    Choice(tr("Efekt","Effect"),cfg.effect,RainConfig.effects,{v->if(en)v else mapOf("rain" to "Yağmur","burst" to "Patlama","confetti" to "Konfeti","spiral" to "Spiral","bubble" to "Baloncuk","gravity" to "Yer çekimi")[v]?:v}){set("rainEffect",it)}
    Choice(tr("Yön (yağmur)","Direction (rain)"),cfg.direction,RainConfig.directions,{v->if(en)v else mapOf("random" to "Rastgele","down" to "Aşağı","up" to "Yukarı","left" to "Sol","right" to "Sağ")[v]?:v}){set("rainDirection",it)}
    listOf(Triple("rainSeconds",tr("Süre (sn)","Duration (s)"),cfg.seconds to (1..10)),Triple("rainDensity",tr("Yoğunluk (emoji/sn)","Density (emoji/s)"),cfg.density to (5..35)),Triple("rainSize",tr("Boyut (dp)","Size (dp)"),cfg.size to (20..70)),Triple("rainSpeed",tr("Hız (%)","Speed (%)"),cfg.speed to (50..200))).forEach{(k,label,pair)->
        NumberSetting(label,pair.first,pair.second){Preferences.setInt(c,k,it);onChange()}
    }
    Toggle(tr("Titreşim","Vibration"),cfg.vibration){Preferences.setBool(c,"rainVibration",it);onChange()}
}
@Composable private fun NumberSetting(label:String,value:Int,range:IntRange,save:(Int)->Unit){
    var draft by remember(value){mutableStateOf(value.toFloat())}
    Text(label+": "+draft.toInt())
    Slider(draft,{draft=it},valueRange=range.first.toFloat()..range.last.toFloat(),onValueChangeFinished={save(draft.toInt())})
}
@Composable internal fun LookSettings(c:Context,id:Int,revision:Int,onChange:()->Unit){
    val look=remember(id,revision){WidgetOverrides.look(c,id)}
    val en=Preferences.english(c)
    fun tr(t:String,e:String)=if(en)e else t
    fun put(k:String,v:Any){WidgetOverrides.put(c,id,k,v);onChange()}
    Text(tr("Tasarım editörü","Design editor"),style=MaterialTheme.typography.titleMedium)
    if(id!=0){
        NumberSetting(tr("Yazı boyutu (%)","Font (%)"),look.font,85..125){put("font",it)}
        NumberSetting(tr("Opaklık (%)","Opacity (%)"),look.opacity,0..100){put("opacity",it)}
        Toggle(tr("Anlam","Meaning"),look.meaning){put("meaning",it)}
        Toggle(tr("Örnek","Example"),look.example){put("example",it)}
        Toggle(tr("İkinci dil","Secondary language"),look.secondary){put("secondary",it)}
    }
    NumberSetting(tr("Köşe (dp)","Corner (dp)"),look.radius,0..32){put("radius",it)}
    Toggle(tr("Kenarlık","Border"),look.border){put("border",it)}
    Choice(tr("Yerleşim","Layout"),look.layout,listOf("auto","vertical"),{if(it=="auto")tr("Otomatik","Auto") else tr("Dikey","Vertical")}){put("layout",it)}
    ColorSetting(tr("Arka plan rengi","Background color"),look.background){put("background",it)}
    ColorSetting(tr("Yazı rengi","Text color"),look.ink){put("ink",it)}
    if(id==0)TextButton(onClick={WidgetOverrides.reset(c,0);onChange()}){Text(tr("Tasarımı sıfırla","Reset design"))}
}
@Composable private fun ColorSetting(label:String,value:String,save:(String)->Unit){
    var draft by remember(value){mutableStateOf(value)}
    val valid=draft.isEmpty()||draft.matches(Regex("#[0-9a-fA-F]{6}"))
    OutlinedTextField(draft,{draft=it.take(7)},label={Text(label+" (#RRGGBB)")},singleLine=true,isError=!valid)
    Row{TextButton(onClick={save(draft)},enabled=valid){Text("OK")};TextButton(onClick={draft="";save("")}){Text("Default")}}
}
@Composable internal fun CollectionSettings(c:Context,revision:Int,catalog:List<Emoji>,onChange:()->Unit){
    val en=Preferences.english(c)
    fun tr(t:String,e:String)=if(en)e else t
    val groups=remember(revision){Collections.read(c)}
    var name by remember{mutableStateOf("")}
    var active by remember{mutableStateOf("")}
    var query by remember{mutableStateOf("")}
    Text(tr("Koleksiyonlar","Collections"),style=MaterialTheme.typography.titleLarge)
    OutlinedTextField(name,{name=it.take(60)},label={Text(tr("Yeni koleksiyon","New collection"))},singleLine=true)
    Button(onClick={Collections.create(c,name);active=name.trim();name="";onChange()},enabled=name.isNotBlank()){Text(tr("Oluştur","Create"))}
    if(groups.isNotEmpty()){
        Choice(tr("Koleksiyon","Collection"),active,groups.keys.toList(),{it}){active=it}
        groups[active]?.let{members->
            Text(members.joinToString(" ").ifEmpty{tr("Henüz boş","Empty")})
            TextButton(onClick={Collections.delete(c,active);active="";onChange()}){Text(tr("Koleksiyonu sil","Delete collection"))}
            OutlinedTextField(query,{query=it},label={Text(tr("Emoji ekle veya çıkar","Add or remove emoji"))},singleLine=true)
            val hits=remember(query,catalog){if(query.isBlank())emptyList() else EmojiSearch.rank(EmojiSearch.index(catalog),query,"").take(15)}
            hits.forEach{e->TextButton(onClick={Collections.toggle(c,active,e.symbol);onChange()}){Text((if(e.symbol in members)"− " else "+ ")+e.symbol+" "+e.title(en))}}
        }
    }
}
@Composable internal fun DiscoveryStats(c:Context,catalog:List<Emoji>,revision:Int){
    val en=Preferences.english(c)
    val seen=remember(revision){Collections.discovered(c)}
    val day=DailyRules.day(LocalDateTime.now(),Preferences.hour(c))
    val streak=Collections.streak(Preferences.quizResults(c).keys,day)
    Text((if(en)"Discovered: " else "Keşfedilen: ")+catalog.count{it.symbol in seen}+" / "+catalog.size)
    Text((if(en)"Learning streak: " else "Öğrenme serisi: ")+streak+(if(en)" days" else " gün"))
    catalog.groupBy{it.category}.toSortedMap().forEach{(category,items)->
        val n=items.count{it.symbol in seen}
        Text(category+" • "+n+"/"+items.size)
        LinearProgressIndicator(progress=n.toFloat()/items.size,modifier=Modifier.fillMaxWidth())
    }
}
