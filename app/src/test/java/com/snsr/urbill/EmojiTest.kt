package com.snsr.urbill

import com.snsr.urbill.model.EMOJI_GROUPS
import com.snsr.urbill.model.allEmojiCount
import com.snsr.urbill.model.fitGraphemes
import com.snsr.urbill.model.graphemeCount
import com.snsr.urbill.model.isEmojiMark
import com.snsr.urbill.model.searchEmojis
import com.snsr.urbill.model.suggestEmojis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The bundled emoji library and the suggestion rules.
 *
 * These are the marks a shopkeeper sees while naming a product, so the examples from the owner's
 * request are asserted one by one: chicken, book, moon, dancer, devil, no parking and smiling face.
 */
class EmojiTest {

    @Test
    fun theOwnersExamplesSuggestTheExpectedMarks() {
        val chicken = suggestEmojis("Chicken")
        assertTrue("Chicken should lead with 🐔", chicken.first() == "\uD83D\uDC14")
        assertTrue("Chicken should offer 🍗", chicken.contains("\uD83C\uDF57"))

        val book = suggestEmojis("Book")
        assertTrue(book.contains("\uD83D\uDCDA"))
        assertTrue(book.contains("\uD83D\uDCD6"))
        assertTrue(book.contains("\uD83D\uDCD5"))

        val moon = suggestEmojis("Moon")
        assertTrue(moon.contains("\uD83C\uDF19"))
        assertTrue(moon.contains("\uD83C\uDF15"))

        val dancer = suggestEmojis("Dancer")
        assertTrue(dancer.contains("\uD83D\uDD7A"))
        assertTrue(dancer.contains("\uD83D\uDC83"))

        val devil = suggestEmojis("Devil")
        assertTrue(devil.contains("\uD83D\uDE08"))
        assertTrue(devil.contains("\uD83D\uDC7F"))

        val parking = suggestEmojis("No parking")
        assertTrue(parking.contains("\uD83C\uDD7F\uFE0F"))
        assertTrue(parking.contains("\uD83D\uDEAB"))

        val smile = suggestEmojis("smiling face")
        assertTrue("A smiling face should suggest 😊", smile.contains("\uD83D\uDE0A"))
    }

    @Test
    fun shopWordsInTheSupportedLanguagesAlsoFindMarks() {
        assertTrue("kozhi is chicken", suggestEmojis("kozhi").contains("\uD83D\uDC14"))
        assertTrue("meen is fish", suggestEmojis("meen").contains("\uD83D\uDC1F"))
        assertTrue("paal is milk", suggestEmojis("paal").contains("\uD83E\uDD5B"))
        assertTrue("kitab is book", suggestEmojis("kitab").contains("\uD83D\uDCDA"))
    }

    @Test
    fun aLongerNameStillMatchesTheMainWord() {
        assertTrue(suggestEmojis("Chicken 65").first() == "\uD83D\uDC14")
        assertTrue(suggestEmojis("Basmati Rice").contains("\uD83C\uDF5A"))
    }

    @Test
    fun anUnknownNameGetsNoGuessAndTheEditorUsesInitials() {
        // Section 11: a name that matches nothing must not collect unrelated marks. The editor
        // offers the product's own initials instead, which is a text mark and always relevant.
        assertTrue("No unrelated guess", suggestEmojis("Xqzv").isEmpty())
        assertEquals("XQ", com.snsr.urbill.model.initialsMark("Xqzv"))
    }

    @Test
    fun suggestionsAreCapped() {
        assertTrue(suggestEmojis("milk").size <= 8)
        assertTrue(suggestEmojis("milk", limit = 3).size <= 3)
    }

    @Test
    fun theLibraryIsCategorisedAndSearchable() {
        assertTrue("The library has several groups", EMOJI_GROUPS.size >= 6)
        assertTrue("The library is bigger than the old handful", allEmojiCount() >= 120)
        assertTrue(searchEmojis("milk").contains("\uD83E\uDD5B"))
        assertTrue(searchEmojis("", "Food").contains("\uD83D\uDC14"))
        assertFalse("A category filter must exclude other groups", searchEmojis("", "Faces").contains("\uD83D\uDC1F"))
        assertTrue(searchEmojis("zzzz").isEmpty())
    }

    @Test
    fun anyEmojiFromTheKeyboardIsAccepted() {
        assertTrue("A single emoji", isEmojiMark("\uD83D\uDE0A"))
        assertTrue("A keycap sequence", isEmojiMark("\uD83C\uDD7F\uFE0F"))
        assertTrue("A skin tone sequence", isEmojiMark("\uD83D\uDC4D\uD83C\uDFFD"))
        assertFalse("Letters are a text mark, not an emoji", isEmojiMark("AB"))
        assertFalse("Digits are a text mark", isEmojiMark("12"))
        assertFalse("Blank is not a mark", isEmojiMark("  "))
    }

    @Test
    fun aTextMarkSurvivesJsonRoundTrip() {
        val json = kotlinx.serialization.json.Json { encodeDefaults = true }
        val product = com.snsr.urbill.model.Product(
            id = "p-text", name = "Book", pricePaise = 100,
            visual = com.snsr.urbill.model.Visual("text", "AB")
        )
        val encoded = json.encodeToString(com.snsr.urbill.model.Product.serializer(), product)
        val back = json.decodeFromString(com.snsr.urbill.model.Product.serializer(), encoded)
        assertEquals("text", back.visual.kind)
        assertEquals("AB", back.visual.value)
        assertEquals("Book", back.name)
    }

    @Test
    fun marksAreBoundedByVisibleCharactersNotCodePoints() {
        assertEquals(1, graphemeCount("\uD83D\uDE0A"))
        assertEquals(2, graphemeCount("ab"))
        assertEquals("AB", fitGraphemes("ABC", 2))
        assertEquals("\uD83D\uDE0A\uD83D\uDE0A", fitGraphemes("\uD83D\uDE0A\uD83D\uDE0A\uD83D\uDE0A", 2))
        assertEquals("", fitGraphemes("ABC", 0))
        assertEquals("AB", fitGraphemes("AB", 4))
    }
}
