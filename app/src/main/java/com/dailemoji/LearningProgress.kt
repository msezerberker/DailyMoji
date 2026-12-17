package com.dailemoji

import android.content.Context
import java.time.LocalDate

data class LearningScore(val correct:Int,val total:Int,val rounds:Int){
    val points:Int get()=LearningRules.points(correct)
}
object LearningProgress {
    fun read(c:Context):Map<String,LearningScore> = Preferences.prefs(c).all.mapNotNull{(k,v)->
        if(!k.startsWith("learning:")||v !is String) null else {
            val p=v.split(",").mapNotNull{it.toIntOrNull()}
            if(p.size==3&&p[0] in 0..p[1]&&p[2]>0) k.removePrefix("learning:") to LearningScore(p[0],p[1],p[2]) else null
        }
    }.toMap()
    @Synchronized fun finish(c:Context,day:LocalDate,correct:Int,total:Int){
        require(total in 1..LearningRules.ROUND_SIZE&&correct in 0..total)
        val old=read(c)[day.toString()]?:LearningScore(0,0,0)
        Preferences.prefs(c).edit().putString("learning:$day","${old.correct+correct},${old.total+total},${old.rounds+1}").apply()
    }
}
