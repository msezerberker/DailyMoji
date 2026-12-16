package com.dailemoji

import android.content.Context
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.GlanceAppWidgetManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import kotlin.random.Random

@Composable
fun DailyMojiScreen(c: Context, revision: Int, page: Int, onPage:(Int)->Unit, onChange:()->Unit,
                    onCopy:(Emoji)->Unit,onShare:(Emoji)->Unit,onBackup:(Boolean)->Unit,onUpdates:()->Unit,
                    onNotifications:(Boolean)->Unit, openedWidgetId:Int?=null) {
    val english=remember(revision){Preferences.english(c)}
    fun tr(t:String,e:String)=if(english)e else t
    val theme=remember(revision){Preferences.theme(c)}
    val p=palette(if(theme=="transparent") "dark" else theme)
    val scheme=if(theme=="light" || theme=="pastel") lightColorScheme(primary=Color(p.accent),background=Color(p.bg),surface=Color(p.surface),onSurface=Color(p.ink),onBackground=Color(p.ink),onPrimary=Color.White)
    else darkColorScheme(primary=Color(p.accent),background=Color(p.bg),surface=Color(p.surface),onSurface=Color(p.ink),onBackground=Color(p.ink),onPrimary=Color(p.bg))
    var previewFont by remember(revision){mutableStateOf(Preferences.fontPercent(c))}
    var previewOpacity by remember(revision){mutableStateOf(Preferences.opacity(c))}
    val catalog=remember { EmojiRepository.all(c) }
    val current=remember(revision){EmojiRepository.today(c)}
    val widgetCurrent=remember(revision,openedWidgetId){openedWidgetId?.let{EmojiRepository.forCategory(c,WidgetOverrides.get(c,it).category)} ?: current}
    val categories=remember(revision) { listOf("")+catalog.map{it.category}.distinct().sorted() }
    val sources=remember(revision){categories+EmojiSource.options(Collections.read(c))}
    fun categoryName(v:String)=if(EmojiSource.isCollection(v)) EmojiSource.label(v,english) else if(english) v.ifEmpty{"All"} else when(v){
        ""->"Tümü"; "Smileys & Emotion"->"Yüzler ve duygular"; "People & Body"->"İnsanlar ve beden"; "Animals & Nature"->"Hayvanlar ve doğa"; "Food & Drink"->"Yiyecek ve içecek"; "Travel & Places"->"Seyahat ve yerler"; "Activities"->"Etkinlikler"; "Objects"->"Nesneler"; "Symbols"->"Semboller"; "Flags"->"Bayraklar"; else->v
    }
    val tabs=listOf(tr("Bugün","Today"),tr("Geçmiş","History"),tr("Favori","Favorites"),tr("Ayarlar","Settings"),tr("Ara","Search"),tr("Öğren","Learn"))
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<Emoji?>(null) }
    val index=remember(catalog){EmojiSearch.index(catalog)}
    var searchResults by remember { mutableStateOf(catalog) }
    LaunchedEffect(query,filter) {
        delay(150)
        searchResults=withContext(Dispatchers.Default){EmojiSearch.rank(index,query,filter)}
    }
    MaterialTheme(colorScheme=scheme) {
        Surface(modifier=Modifier.fillMaxSize(),color=scheme.background) {
            Column(Modifier.fillMaxSize().systemBarsPadding().imePadding().padding(horizontal=16.dp)) {
                Text("DailyMoji",style=MaterialTheme.typography.headlineLarge)
                Text(tr("Her gün yeni bir anlam","One day. One emoji. One meaning."),style=MaterialTheme.typography.bodyMedium)
                ScrollableTabRow(selectedTabIndex=page,edgePadding=0.dp,containerColor=scheme.background) {
                    tabs.forEachIndexed { i,t -> Tab(selected=page==i,onClick={onPage(i)},text={Text(t)}) }
                }
                when(page) {
                    0 -> LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(vertical=16.dp)) {
                        item { EmojiDetail(widgetCurrent,english,widgetCurrent.symbol in Preferences.favorites(c),{Preferences.toggleFavorite(c,widgetCurrent.symbol);onChange()},{onCopy(widgetCurrent)},{onShare(widgetCurrent)}) }
                        item { Text(tr("Ana ekrandan DailyMoji widget'ını ekleyebilirsin.","Add DailyMoji from your home screen widget picker.")) }
                    }
                    1,2 -> {
                        val bySymbol=remember(catalog){catalog.associateBy{it.symbol}}
                        val entries=remember(revision,page){if(page==1) Preferences.history(c).toSortedMap(reverseOrder()).mapNotNull{(d,s)->bySymbol[s]?.let{d to it}} else catalog.filter{it.symbol in Preferences.favorites(c)}.map{"" to it}}
                        LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(vertical=12.dp)){
                            if(entries.isEmpty()) item{Text(tr("Henüz kayıt yok.","No entries yet."))}
                            items(entries){(date,e)->Card(Modifier.fillMaxWidth().clickable{Collections.discover(c,e.symbol);selected=e}){Column(Modifier.padding(16.dp)){if(date.isNotEmpty())Text(date);Text(e.symbol+" "+e.title(english),fontSize=22.sp);Text(e.description(english),maxLines=2)}}}
                        }
                    }
                    3 -> Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                        SettingsSection("⚙",tr("Genel","General"),tr("Dil, tema, emoji kaynağı ve saat","Language, theme, source and hour")) {
                        Choice(tr("Dil","Language"),if(english)"English" else "Türkçe",listOf("Türkçe","English"),{it}){Preferences.setEnglish(c,it=="English");onChange()}
                        Choice(tr("Tema","Theme"),theme,listOf("dark","amoled","pastel","light","transparent"),{it}){Preferences.setTheme(c,it);onChange()}
                        Choice(tr("Günlük emoji kaynağı","Daily emoji source"),Preferences.category(c),sources,::categoryName){Preferences.setCategory(c,it);onChange()}
                        Choice(tr("Değişim saati","Refresh hour"),Preferences.hour(c).toString(),(0..23).map{it.toString()},{it.padStart(2,'0')+":00"}){Preferences.setHour(c,it.toInt());onChange()}
                        }
                        SettingsSection("🎨",tr("Widget görünümü","Widget appearance"),tr("Ön izleme, renkler ve içerik","Preview, colors and content")) {
                        WidgetPreview(current,english,theme,previewFont,previewOpacity,Preferences.showMeaning(c),Preferences.showExample(c),Preferences.showSecondary(c),WidgetOverrides.look(c,0))
                        SettingSlider(tr("Yazı boyutu","Font size"),Preferences.fontPercent(c),85..125,{previewFont=it}){Preferences.setInt(c,"fontPercent",it);onChange()}
                        SettingSlider(tr("Opaklık","Opacity"),Preferences.opacity(c),0..100,{previewOpacity=it}){Preferences.setInt(c,"opacity",it);onChange()}
                        Toggle(tr("Anlam","Meaning"),Preferences.showMeaning(c)){Preferences.setBool(c,"showMeaning",it);onChange()}
                        Toggle(tr("Kullanım örneği","Example"),Preferences.showExample(c)){Preferences.setBool(c,"showExample",it);onChange()}
                        Toggle(tr("İkinci dilde isim","Secondary name"),Preferences.showSecondary(c)){Preferences.setBool(c,"showSecondary",it);onChange()}
                        LookSettings(c,0,revision,onChange)
                        }
                        SettingsSection("✨","Emoji Rain",tr("Efekt, hız, yoğunluk ve izin","Effects, speed, density and permission")) { RainSettings(c,revision,onChange) }
                        SettingsSection("📁",tr("Koleksiyonlar","Collections"),tr("Kişisel emoji kaynakları","Personal emoji sources")) { CollectionSettings(c,revision,catalog,onChange) }
                        SettingsSection("▦",tr("Bağımsız widgetlar","Individual widgets"),tr("Her widget için ayrı ayarlar","Separate settings per widget")) { IndividualWidgets(c,revision,sources,::categoryName,onChange) }
                        SettingsSection("🔔",tr("Bildirimler","Notifications"),tr("Günlük hatırlatma","Daily reminder")) {
                        Toggle(tr("Günün emojisi bildirimi","Daily emoji notification"),DailyNotification.enabled(c),onNotifications)
                        Text(tr("Android pil yönetimi güncellemeyi geciktirebilir.","Android battery management may delay refreshes."))
                        }
                        SettingsSection("↻",tr("Yedekleme ve güncelleme","Backup and updates"),tr("JSON, sürüm ve veri seti","JSON, version and catalog")) {
                        OutlinedButton(onClick={onBackup(true)}){Text(tr("JSON dışa aktar","Export JSON"))}
                        OutlinedButton(onClick={onBackup(false)}){Text(tr("JSON geri yükle","Restore JSON"))}
                        OutlinedButton(onClick=onUpdates){Text(tr("Güncellemeleri kontrol et","Check for updates"))}
                        Text(tr("Emoji sayısı: ","Emoji count: ")+catalog.size)
                        Text("Unicode CLDR • unicode.org")
                        }
                    }
                    4 -> Column(Modifier.weight(1f).padding(top=12.dp)) {
                        OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),singleLine=true,label={Text(tr("Emoji veya kelime ara","Search emoji or keyword"))})
                        Choice(tr("Kategori","Category"),filter,categories,::categoryName){filter=it}
                        Text(searchResults.size.toString()+tr(" emoji"," emojis"))
                        LazyColumn(Modifier.weight(1f)){items(searchResults,key={it.symbol}){e->
                            ListItem(headlineContent={Text(e.title(english))},leadingContent={Text(e.symbol,fontSize=28.sp)},modifier=Modifier.clickable{selected=e})
                        }}
                    }
                    5 -> {
                        val day=DailyRules.day(LocalDateTime.now(),Preferences.hour(c)).toString()
                        val scores=remember(revision){Preferences.quizResults(c)}
                        val choices=remember(day,current,english){val random=Random(day.hashCode());(catalog.filter{it.symbol!=current.symbol&&it.title(english)!=current.title(english)}.distinctBy{it.title(english)}.shuffled(random).take(3)+current).shuffled(random)}
                        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                            Text(tr("Günlük mini test","Daily quiz"),style=MaterialTheme.typography.headlineSmall)
                            Text(tr("Doğru: ","Correct: ")+scores.values.count{it}+" / "+scores.size)
                            DiscoveryStats(c,catalog,revision)
                            Text(current.symbol,fontSize=64.sp)
                            if(day in scores){Text(if(scores[day]==true)tr("Doğru!","Correct!") else tr("Bugünün testi tamamlandı.","Today's quiz is complete."));Text(current.title(english));Text(current.description(english))}
                            else {Text(tr("Bu emojinin adı nedir?","What is this emoji called?"));choices.forEach{e->OutlinedButton(onClick={Preferences.recordQuiz(c,day,e.symbol==current.symbol);onChange()},modifier=Modifier.fillMaxWidth()){Text(e.title(english))}}}
                        }
                    }
                }
            }
        }
        selected?.let { e -> AlertDialog(onDismissRequest={selected=null},title={Text(e.symbol+" "+e.title(english))},text={Column(Modifier.verticalScroll(rememberScrollState())){Text(e.description(english));Text(e.usage(english));if(!e.curated)Text(tr("Otomatik örnek","Generated example"));TextButton(onClick={onCopy(e)}){Text(tr("Kopyala","Copy"))};TextButton(onClick={onShare(e)}){Text(tr("Paylaş","Share"))};TextButton(onClick={Preferences.toggleFavorite(c,e.symbol);onChange();selected=null}){Text(tr("Favori değiştir","Toggle favorite"))}}},confirmButton={TextButton(onClick={selected=null}){Text(tr("Kapat","Close"))}}) }
    }
}

@Composable internal fun Choice(label:String,value:String,options:List<String>,display:(String)->String,onSelect:(String)->Unit) {
    var open by remember{mutableStateOf(false)}
    Box { OutlinedButton(onClick={open=true},modifier=Modifier.fillMaxWidth()){Text(label+": "+display(value))}
        DropdownMenu(expanded=open,onDismissRequest={open=false}){options.forEach{v->DropdownMenuItem(text={Text(display(v))},onClick={open=false;onSelect(v)})}}
    }
}
@Composable internal fun Toggle(title:String,value:Boolean,onChange:(Boolean)->Unit){Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(title,Modifier.weight(1f));Switch(checked=value,onCheckedChange=onChange)}}
@Composable internal fun SettingSlider(title:String,value:Int,range:IntRange,onPreview:(Int)->Unit,onChange:(Int)->Unit){
    var draft by remember(value){mutableStateOf(value.toFloat())}
    Text(title+": "+draft.toInt()+"%")
    Slider(value=draft,onValueChange={draft=it;onPreview(it.toInt())},valueRange=range.first.toFloat()..range.last.toFloat(),onValueChangeFinished={onChange(draft.toInt())})
}
@Composable private fun EmojiDetail(e:Emoji,english:Boolean,saved:Boolean,onFavorite:()->Unit,onCopy:()->Unit,onShare:()->Unit){
    Card(Modifier.fillMaxWidth()){Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        Text(e.symbol,fontSize=64.sp);Text(e.title(english),style=MaterialTheme.typography.headlineSmall)
        Text(if(english)e.name else e.englishName);Text(e.description(english));Text(e.usage(english))
        if(!e.curated)Text(if(english)"Generated example • CLDR" else "Otomatik örnek • CLDR")
        Button(onClick=onFavorite){Text(if(saved)if(english)"Remove favorite" else "Favoriden çıkar" else if(english)"Add favorite" else "Favoriye ekle")}
        Row { TextButton(onClick=onCopy){Text(if(english)"Copy" else "Kopyala")};TextButton(onClick=onShare){Text(if(english)"Share" else "Paylaş")} }
    }}
}
@Composable private fun WidgetPreview(e:Emoji,english:Boolean,theme:String,font:Int,opacity:Int,meaning:Boolean,example:Boolean,secondary:Boolean,look:WidgetLook?=null){
    val p=if(look==null)palette(theme) else WidgetOverrides.colors(theme,look);val f=font/100f
    Box(Modifier.fillMaxWidth().background(Color(0xFF8794A5),RoundedCornerShape(24.dp)).padding(12.dp)){
        Column(Modifier.fillMaxWidth().background(Color(p.bg).let{it.copy(alpha=it.alpha*opacity/100f)},RoundedCornerShape((look?.radius?:24).dp)).then(if(look?.border==true)Modifier.border(2.dp,Color(p.accent),RoundedCornerShape(look.radius.dp)) else Modifier).padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text(if(english)"DAILYMOJI • TODAY" else "DAILYMOJI • BUGÜN",color=Color(p.accent),fontSize=(10*f).sp)
            Row(verticalAlignment=Alignment.CenterVertically){Text(e.symbol,fontSize=(36*f).sp);Spacer(Modifier.width(10.dp));Column{Text(e.title(english),color=Color(p.ink),fontSize=(18*f).sp);if(secondary)Text(if(english)e.name else e.englishName,color=Color(p.muted),fontSize=(12*f).sp)}}
            if(meaning)Text(e.description(english),color=Color(p.ink),fontSize=(14*f).sp)
            if(example)Text(e.usage(english),color=Color(p.muted),fontSize=(12*f).sp)
        }
    }
}
@Composable private fun IndividualWidgets(c:Context,revision:Int,categories:List<String>,categoryName:(String)->String,onChange:()->Unit){
    var ids by remember{mutableStateOf(emptyList<Int>())}
    LaunchedEffect(revision){val manager=GlanceAppWidgetManager(c);ids=manager.getGlanceIds(DailyMojiWidget::class.java).map{manager.getAppWidgetId(it)}}
    val english=Preferences.english(c)
    if(ids.isEmpty())Text(if(english)"Add a home screen widget first." else "Önce ana ekrana widget ekle.")
    ids.forEachIndexed{i,id->
        val cfg=remember(id,revision){WidgetOverrides.get(c,id)}
        Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp)){
            Text("Widget "+(i+1)+" (#"+id+")")
            val look=remember(id,revision){WidgetOverrides.look(c,id)}
            WidgetPreview(EmojiRepository.forCategory(c,cfg.category),cfg.english,cfg.theme,look.font,look.opacity,look.meaning,look.example,look.secondary,look)
            LookSettings(c,id,revision,onChange)
            Choice(if(english)"Theme" else "Tema",cfg.theme,listOf("dark","amoled","pastel","light","transparent"),{it}){WidgetOverrides.set(c,id,cfg.copy(theme=it));onChange()}
            Choice(if(english)"Language" else "Dil",if(cfg.english)"English" else "Türkçe",listOf("Türkçe","English"),{it}){WidgetOverrides.set(c,id,cfg.copy(english=it=="English"));onChange()}
            Choice(if(english)"Emoji source" else "Emoji kaynağı",cfg.category,categories,categoryName){WidgetOverrides.set(c,id,cfg.copy(category=it));onChange()}
            TextButton(onClick={WidgetOverrides.reset(c,id);onChange()}){Text(if(english)"Use global defaults" else "Genel ayarlara dön")}
        }}
    }
}
