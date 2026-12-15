package com.dailemoji
import org.junit.Test
import org.junit.Assert.*
import java.time.LocalDate
import java.time.LocalDateTime

class DailyRulesTest {
    @Test fun beforeRefreshUsesPreviousDay() {
        assertEquals(LocalDate.of(2026,12,14),DailyRules.day(LocalDateTime.of(2026,12,15,7,59),8))
        assertEquals(LocalDate.of(2026,12,15),DailyRules.day(LocalDateTime.of(2026,12,15,8,0),8))
    }
    @Test fun stableAndUnused() {
        val date=LocalDate.of(2026,12,15)
        val pool=listOf("a","b","c")
        val history=mapOf("2026-12-14" to "a","2026-12-13" to "b")
        assertEquals("c",DailyRules.choose(pool,history,date))
        assertEquals("b",DailyRules.choose(pool,history+("2026-12-15" to "b"),date))
    }
    @Test fun exhaustedPoolAvoidsPrevious() {
        assertEquals("a",DailyRules.choose(listOf("a","b"),mapOf("2026-12-13" to "a","2026-12-14" to "b"),LocalDate.of(2026,12,15)))
    }
    @Test fun singletonWorks() { assertEquals("a",DailyRules.choose(listOf("a"),emptyMap(),LocalDate.of(2026,12,15))) }
}
