package com.dailemoji
import java.text.Normalizer
import java.util.Locale
object EmojiSearch {
    fun normalize(value: String): String = Normalizer.normalize(value.lowercase(Locale.ROOT).replace('ı','i'), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").trim()
    data class Entry(val emoji: Emoji, val names: List<String>, val text: String)
    fun index(catalog: List<Emoji>) = catalog.map { e -> Entry(e,listOf(normalize(e.name),normalize(e.englishName)),normalize(e.meaning+" "+e.meaningEn)) }
    fun rank(index: List<Entry>, query: String, category: String): List<Emoji> {
        val q=normalize(query)
        return index.asSequence().filter { category.isEmpty() || it.emoji.category==category }.mapNotNull { e ->
            val score=when {
                q.isEmpty() -> 0
                normalize(e.emoji.symbol)==q -> 100
                e.names.any { it==q } -> 90
                e.names.any { it.startsWith(q) } -> 70
                e.names.any { it.contains(q) } -> 50
                q.split(Regex("\\s+")).all { e.text.contains(it) || e.names.any { n -> n.contains(it) } } -> 20
                else -> -1
            }
            if(score<0) null else e.emoji to score
        }.sortedByDescending { it.second }.map { it.first }.toList()
    }
}
