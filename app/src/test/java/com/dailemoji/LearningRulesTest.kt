package com.dailemoji
import org.junit.Test
import org.junit.Assert.*
class LearningRulesTest{
    private val catalog=(1..12).map{Emoji("$it","Name $it","English $it","Meaning","Example","Meaning","Example","Other",true)}
    @Test fun excludesDailyAndNoDuplicateQuestions(){val q=LearningRules.questions(catalog,"1",false,42);assertEquals(5,q.size);assertFalse(q.any{it.symbol=="1"});assertEquals(5,q.map{it.symbol}.distinct().size)}
    @Test fun choicesContainExactlyOneCorrect(){val q=catalog.first();val options=LearningRules.choices(catalog,q,true,42);assertEquals(4,options.size);assertEquals(1,options.count{it.symbol==q.symbol});assertEquals(4,options.map{it.title(true)}.distinct().size)}
    @Test fun pointsAndRepeatability(){assertEquals(50,LearningRules.points(5));assertEquals(LearningRules.questions(catalog,"1",true,42),LearningRules.questions(catalog,"1",true,42))}
}
