package com.dailemoji
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.random.Random

object DailyRules {
    fun day(now: LocalDateTime, hour: Int): LocalDate = now.minusHours(hour.coerceIn(0,23).toLong()).toLocalDate()
    fun choose(symbols: List<String>, history: Map<String,String>, day: LocalDate): String {
        require(symbols.isNotEmpty())
        history[day.toString()]?.takeIf { it in symbols }?.let { return it }
        val used = history.values.toSet()
        val previous = history.filterKeys { it < day.toString() }.maxByOrNull { it.key }?.value
        val available = symbols.filterNot { it in used }.ifEmpty { symbols.filterNot { it == previous }.ifEmpty { symbols } }
        return available.random(Random(day.toEpochDay()))
    }
}
