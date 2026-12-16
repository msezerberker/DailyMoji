package com.dailemoji
import org.junit.Test
import org.junit.Assert.*
class EmojiSearchTest {
    private val a=Emoji("☕","Türk kahvesi","Coffee","İçecek","", "Drink","","Food & Drink",true)
    private val b=Emoji("🍵","Çay","Tea","Kahve yanında","", "Drink","","Food & Drink",true)
    private val index=EmojiSearch.index(listOf(b,a))
    @Test fun turkishCharacters() { assertEquals("isik",EmojiSearch.normalize("IŞIK")); assertEquals("cagri",EmojiSearch.normalize("Çağrı")) }
    @Test fun nameBeforeMeaning() { assertEquals(a,EmojiSearch.rank(index,"kahve","").first()) }
    @Test fun exactSymbol() { assertEquals(listOf(a),EmojiSearch.rank(index,"☕","")) }
    @Test fun categoryFilter() { assertTrue(EmojiSearch.rank(index,"","Flags").isEmpty()) }
}
