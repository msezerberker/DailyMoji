package com.dailemoji
import org.junit.Test
import org.junit.Assert.*
import java.time.LocalDate
class CollectionStreakTest {
    @Test fun consecutiveDays(){assertEquals(3,Collections.streak(setOf("2026-12-14","2026-12-15","2026-12-16"),LocalDate.parse("2026-12-16")))}
    @Test fun yesterdayCounts(){assertEquals(1,Collections.streak(setOf("2026-12-15"),LocalDate.parse("2026-12-16")))}
    @Test fun missingDayBreaks(){assertEquals(0,Collections.streak(setOf("2026-12-14"),LocalDate.parse("2026-12-16")))}
}
