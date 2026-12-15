package com.snsr.urbill.model

/**
 * One place for the product art sizes and mark scaling rules.
 *
 * Section 12 enlarged the product photo, emoji and text marks in the Billing grid and list and in
 * Items. Keeping the numbers here lets [ProductVisual], the tiles and the tests agree on the same
 * rules: a photo letterboxes instead of cropping, an emoji fills the tile, and a longer text mark
 * shrinks so it is never clipped.
 */
object VisualSizing {
    /** Prominent art in the Billing grid card (was 38 dp). */
    const val GRID_ART_DP = 66f

    /** Aligned thumbnail in the Billing list row (was 42 dp). */
    const val LIST_ART_DP = 58f

    /** Thumbnail in the Items list row. */
    const val ITEMS_ART_DP = 52f

    /** Coloured tile around the Items thumbnail. */
    const val ITEMS_BOX_DP = 60f

    /** Product pill in the product editor preview (was 40 dp). */
    const val PILL_ART_DP = 52f

    /** Editor mark preview (was 54 dp). */
    const val EDITOR_ART_DP = 72f

    /** Section 13 grid art: a strict 1:1 square that the photo or mark fills, with no inset. */
    const val GRID_ART_RATIO = 1f
    const val GRID_ART_PADDING_DP = 0f

    /** Larger emoji/text glyphs inside the grid square art area. */
    const val GRID_EMOJI_FRACTION = 0.76f

    /** Minimum touch target of the grid minus and plus buttons, in dp. */
    const val GRID_CONTROL_TOUCH_DP = 48f

    /** Grid quantity counter font size, bold. */
    const val GRID_COUNTER_FONT_SP = 15f

    /** Card width at which details sit left and controls right; narrower cards stack controls below. */
    const val GRID_INLINE_CONTROLS_MIN_DP = 260f

    /** Text-mark fraction of the grid art square, by visible grapheme count. */
    fun gridTextFraction(graphemes: Int): Float = when (graphemes) {
        0, 1 -> 0.62f
        2 -> 0.52f
        3 -> 0.42f
        else -> 0.34f
    }

    /** Emoji glyph fraction of the tile side. A joined sequence gets a slightly smaller glyph. */
    fun emojiFraction(joined: Boolean): Float = if (joined) 0.46f else 0.56f

    /** Text mark fraction of the tile side, by visible grapheme count. */
    fun textFraction(graphemes: Int): Float = when (graphemes) {
        0, 1 -> 0.50f
        2 -> 0.40f
        3 -> 0.31f
        else -> 0.25f
    }
}
