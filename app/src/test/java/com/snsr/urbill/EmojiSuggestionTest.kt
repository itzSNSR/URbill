package com.snsr.urbill

import com.snsr.urbill.model.initialsMark
import com.snsr.urbill.model.suggestEmojis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Suggestions must be relevant.
 *
 * The old matcher used `contains`, so "Car" also found card, carrot, cart and parking, and a long
 * name collected unrelated marks. These tests pin the exact-word behaviour the owner asked for.
 */
class EmojiSuggestionTest {

    @Test
    fun carReturnsOnlyCars() {
        assertEquals(listOf("🚗", "🚙", "🚘", "🏎️"), suggestEmojis("Car"))
    }

    @Test
    fun carDoesNotReturnCardCarrotOrParking() {
        val marks = suggestEmojis("Car")
        assertFalse(marks.contains("💳"))
        assertFalse(marks.contains("🥕"))
        assertFalse(marks.contains("🅿️"))
        assertFalse(marks.contains("🛒"))
    }

    @Test
    fun bookMoonDancerAndDevilMatchTheirMeaning() {
        assertTrue(suggestEmojis("Book").contains("📚"))
        assertTrue(suggestEmojis("Moon").contains("🌙"))
        assertTrue(suggestEmojis("Dancer").contains("💃"))
        assertTrue(suggestEmojis("Devil").contains("😈"))
    }

    @Test
    fun noParkingKeepsThePhrase() {
        assertEquals(listOf("🅿️", "🚫"), suggestEmojis("No parking"))
    }

    @Test
    fun chickenWithAQuantityStillLeadsWithChicken() {
        assertEquals("🐔", suggestEmojis("Chicken 65").first())
    }

    @Test
    fun shopWordsInOtherLanguagesWork() {
        assertTrue(suggestEmojis("kozhi").contains("🐔"))
        assertTrue(suggestEmojis("paal").contains("🥛"))
    }

    @Test
    fun unknownNameReturnsNothingSoInitialsAreUsed() {
        assertTrue(suggestEmojis("Zzzqx").isEmpty())
        assertEquals("ZZ", initialsMark("Zzzqx"))
    }

    @Test
    fun suggestionsStayShort() {
        assertTrue(suggestEmojis("Chicken").size <= 6)
        assertTrue(suggestEmojis("Shop").size <= 6)
    }

    @Test
    fun cardIsNotACar() {
        val marks = suggestEmojis("Card")
        assertTrue(marks.contains("💳"))
        assertFalse(marks.contains("🚗"))
    }
}
