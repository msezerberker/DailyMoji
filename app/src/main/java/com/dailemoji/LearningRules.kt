package com.dailemoji

import kotlin.random.Random

object LearningRules {
    const val ROUND_SIZE=5
    fun questions(catalog:List<Emoji>,excluded:String,english:Boolean,seed:Long,preferred:Set<String> = emptySet()):List<Emoji> {
        val random=Random(seed)
        val eligible=catalog.filter{it.symbol!=excluded}.distinctBy{it.title(english)}
        val familiar=eligible.filter{it.symbol in preferred}.shuffled(random)
        val other=eligible.filterNot{it.symbol in preferred}.shuffled(random)
        return (familiar+other).take(ROUND_SIZE).shuffled(random)
    }
    fun choices(catalog:List<Emoji>,question:Emoji,english:Boolean,seed:Long):List<Emoji>{
        val random=Random(seed)
        val candidates=catalog.filter{it.symbol!=question.symbol&&it.title(english)!=question.title(english)}.distinctBy{it.title(english)}
        return (candidates.shuffled(random).take(3)+question).shuffled(random)
    }
    fun points(correct:Int)=correct*10
}
