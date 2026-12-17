package com.dailemoji

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDateTime
import kotlin.random.Random

@Composable internal fun LearningScreen(c:Context,catalog:List<Emoji>,dailySymbol:String,english:Boolean,revision:Int,modifier:Modifier=Modifier){
    fun tr(t:String,e:String)=if(english)e else t
    var section by rememberSaveable{mutableStateOf(0)}
    var seed by rememberSaveable{mutableStateOf(Random.nextLong())}
    var index by rememberSaveable{mutableStateOf(0)}
    var correct by rememberSaveable{mutableStateOf(0)}
    var answer by rememberSaveable{mutableStateOf<String?>(null)}
    var finished by rememberSaveable{mutableStateOf(false)}
    var scoreRevision by remember{mutableStateOf(0)}
    var mode by rememberSaveable{mutableStateOf("review")}
    // Keep the question set stable throughout the round; source changes restart it.
    val questions=remember(seed,dailySymbol,english){
        LearningRules.questions(catalog,dailySymbol,english,seed,if(mode=="review") Collections.discovered(c) else emptySet())
    }
    fun restart(newMode:String=mode){mode=newMode;seed=Random.nextLong();index=0;correct=0;answer=null;finished=false}
    LaunchedEffect(dailySymbol,english){if(index>=questions.size&&!finished)restart()}
    val day=DailyRules.day(LocalDateTime.now(),Preferences.hour(c))
    Column(modifier.padding(vertical=12.dp)){
        TabRow(selectedTabIndex=section){Tab(selected=section==0,onClick={section=0},text={Text(tr("Alıştırma","Practice"))});Tab(selected=section==1,onClick={section=1},text={Text(tr("Puanlar","Scores"))})}
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            if(section==0){
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    FilterChip(selected=mode=="review",onClick={if(mode!="review")restart("review")},label={Text(tr("Tekrar","Review"))})
                    FilterChip(selected=mode=="random",onClick={if(mode!="random")restart("random")},label={Text(tr("Rastgele","Random"))})
                }
                if(questions.isEmpty())Text(tr("Soru bulunamadı.","No questions available."))
                else if(finished){
                    Card(Modifier.fillMaxWidth()){Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                        Text(tr("Tur tamamlandı!","Round complete!"),style=MaterialTheme.typography.headlineSmall)
                        Text("$correct / ${questions.size}",style=MaterialTheme.typography.headlineLarge)
                        Text("+${LearningRules.points(correct)} "+tr("puan","points"))
                        Button(onClick={restart()},modifier=Modifier.fillMaxWidth()){Text(tr("Yeni tur","New round"))}
                        OutlinedButton(onClick={section=1},modifier=Modifier.fillMaxWidth()){Text(tr("Puanlarımı gör","View scores"))}
                    }}
                }else{
                    val q=questions[index.coerceIn(0,questions.lastIndex)]
                    val options=remember(seed,index,q,english){LearningRules.choices(catalog,q,english,seed xor index.toLong())}
                    Text(tr("Soru","Question")+" ${index+1} / ${questions.size}")
                    LinearProgressIndicator(progress=(index+1).toFloat()/questions.size,modifier=Modifier.fillMaxWidth())
                    Card(Modifier.fillMaxWidth()){Column(Modifier.fillMaxWidth().padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally){
                        Text(q.symbol,fontSize=76.sp);Text(tr("Bu emojinin adı nedir?","What is this emoji called?"))
                    }}
                    options.forEach{option->
                        OutlinedButton(enabled=answer==null,onClick={if(answer==null){answer=option.symbol;if(option.symbol==q.symbol)correct++;Collections.discover(c,q.symbol)}},modifier=Modifier.fillMaxWidth()){Text(option.title(english))}
                    }
                    if(answer!=null){
                        Card(Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                            Text(if(answer==q.symbol)tr("Doğru!","Correct!") else tr("Yanlış. Doğru cevap:","Incorrect. Correct answer:"),color=if(answer==q.symbol)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                            Text(q.title(english),style=MaterialTheme.typography.titleMedium);Text(q.description(english));Text(q.usage(english))
                        }}
                        Button(onClick={
                            if(!finished && answer!=null){
                                if(index+1>=questions.size){finished=true;LearningProgress.finish(c,day,correct,questions.size);scoreRevision++}
                                else{index++;answer=null}
                            }
                        },modifier=Modifier.fillMaxWidth()){Text(if(index+1>=questions.size)tr("Turu bitir","Finish round") else tr("Sonraki soru","Next question"))}
                    }
                }
            }else{
                val scores=remember(revision,scoreRevision,section){LearningProgress.read(c)}
                val legacy=remember(revision){Preferences.quizResults(c)}
                val total=scores.values.sumOf{it.total}+legacy.size
                val wins=scores.values.sumOf{it.correct}+legacy.values.count{it}
                val rounds=scores.values.sumOf{it.rounds}
                Card(Modifier.fillMaxWidth()){Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                    Text(tr("Toplam puan","Total points"),style=MaterialTheme.typography.titleMedium)
                    Text(LearningRules.points(wins).toString(),style=MaterialTheme.typography.headlineLarge)
                    Text(tr("Doğru / toplam: ","Correct / total: ")+"$wins / $total")
                    Text(tr("Başarı oranı: ","Accuracy: ")+(if(total==0)0 else wins*100/total).toString()+"%")
                    Text(tr("Tamamlanan yeni turlar: ","Completed new rounds: ")+rounds)
                    Text(tr("Öğrenme serisi: ","Learning streak: ")+Collections.streak(scores.keys+legacy.keys,day)+tr(" gün"," days"))
                }}
                Text(tr("Keşif ve kategori ilerlemesi","Discovery and category progress"),style=MaterialTheme.typography.titleMedium)
                val seen=remember(revision,scoreRevision,section){Collections.discovered(c)}
                Text(tr("Keşfedilen: ","Discovered: ")+catalog.count{it.symbol in seen}+" / "+catalog.size)
                catalog.groupBy{it.category}.toSortedMap().forEach{(category,items)->
                    val n=items.count{it.symbol in seen};Text("$category • $n/${items.size}");LinearProgressIndicator(progress=n.toFloat()/items.size,modifier=Modifier.fillMaxWidth())
                }
                Text(tr("Son sonuçlar","Recent results"),style=MaterialTheme.typography.titleMedium)
                (scores.keys+legacy.keys).sortedDescending().take(30).forEach{date->
                    val v=scores[date];val old=legacy[date];val n=(v?.total?:0)+(if(old!=null)1 else 0);val right=(v?.correct?:0)+(if(old==true)1 else 0)
                    Text("$date • $right/$n • ${LearningRules.points(right)} "+tr("puan","points"))
                }
            }
        }
    }
}
