package com.snsr.urbill.model

/** Layout and validation timing rules for the Temporary Item sheet. */
object TempItemRules {
    /**
     * The six Sell By groups sit in a balanced 3 x 2 grid when the sheet is at least 300 dp wide
     * and the font scale is normal. Narrow screens and large text use a wrapping chip flow.
     */
    fun balancedGrid(maxWidthDp: Float, fontScale: Float): Boolean =
        maxWidthDp >= 300f && fontScale <= 1.2f

    /** A field error stays hidden on a fresh sheet and appears after editing or submission. */
    fun error(problem: String?, touched: Boolean, submitted: Boolean): String? =
        if (problem != null && (touched || submitted)) problem else null
}
