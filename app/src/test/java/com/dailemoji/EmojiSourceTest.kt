package com.dailemoji
import org.junit.Test
import org.junit.Assert.*
class EmojiSourceTest {
    private val groups=mapOf("Mine" to setOf("😀"),"Empty" to emptySet())
    @Test fun collectionOverridesCategory(){assertTrue(EmojiSource.matches("collection:Mine","Animals","😀",groups));assertFalse(EmojiSource.matches("collection:Mine","Animals","🐱",groups))}
    @Test fun standardCategoryUnchanged(){assertTrue(EmojiSource.matches("Animals","Animals","🐱",groups));assertFalse(EmojiSource.matches("Animals","Food","🍎",groups))}
    @Test fun onlyNonEmptyCollectionsSelectable(){assertEquals(listOf("collection:Mine"),EmojiSource.options(groups))}
}
