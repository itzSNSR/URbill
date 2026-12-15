package com.snsr.urbill.model

import kotlin.math.max
import kotlin.math.min

/*
 * Geometry for the signature crop window.
 *
 * This lived inside the Compose file, where a float rounding error could not be tested. The owner
 * hit a real crash on a tall phone screenshot:
 *
 *   java.lang.IllegalArgumentException: Cannot coerce value to an empty range:
 *   maximum 377.00998 is less than minimum 377.01
 *       at com.snsr.urbill.screens.ReceiptsKt.cropWindow(Receipts.kt:1054)
 *
 * The upper bound was computed as `top + height - window`, and float addition can round that a
 * hair below `top` even when the window fits exactly. `coerceIn` throws when its range is empty,
 * so the draw pass crashed. Every bound here is built with `coerceAtLeast` and every size is
 * clamped, so an empty range is impossible. The functions are pure, so the JVM tests can cover
 * extreme aspect ratios without a phone.
 */
object CropMath {

    /** Width to height of the printed signature box. */
    const val RATIO = 2.6f

    /** Smallest crop window, in pixels of the preview box. */
    private const val MIN_SIDE = 1f

    /**
     * The picture fitted inside a box, centred: left, top, width, height in pixels.
     *
     * A zero or non-finite input returns a zero rectangle instead of NaN, so the canvas never
     * receives an invalid destination.
     */
    fun fittedRect(boxWidth: Float, boxHeight: Float, imageWidth: Float, imageHeight: Float): FloatArray {
        if (!finite(boxWidth) || !finite(boxHeight) || !finite(imageWidth) || !finite(imageHeight)) {
            return floatArrayOf(0f, 0f, 0f, 0f)
        }
        if (boxWidth <= 0f || boxHeight <= 0f || imageWidth <= 0f || imageHeight <= 0f) {
            return floatArrayOf(0f, 0f, 0f, 0f)
        }
        val scale = min(boxWidth / imageWidth, boxHeight / imageHeight)
        val width = imageWidth * scale
        val height = imageHeight * scale
        return floatArrayOf((boxWidth - width) / 2f, (boxHeight - height) / 2f, width, height)
    }

    /**
     * The 2.6:1 crop window inside [fit]: left, top, width, height in pixels.
     *
     * [centreX] and [centreY] are fractions of the picture, and [widthFraction] is how wide the
     * window is (1 = the whole fitted picture). The window is always inside the picture, even for
     * a very tall screenshot where the fitted picture is only a few pixels wide.
     */
    fun cropWindow(fit: FloatArray, centreX: Float, centreY: Float, widthFraction: Float): FloatArray {
        if (fit.size < 4) return floatArrayOf(0f, 0f, 0f, 0f)
        val left0 = fit[0]
        val top0 = fit[1]
        val boxWidth = fit[2]
        val boxHeight = fit[3]
        if (!finite(left0) || !finite(top0) || !finite(boxWidth) || !finite(boxHeight)) {
            return floatArrayOf(0f, 0f, 0f, 0f)
        }
        if (boxWidth < MIN_SIDE || boxHeight < MIN_SIDE) {
            return floatArrayOf(left0, top0, 0f, 0f)
        }

        val fraction = if (finite(widthFraction)) widthFraction.coerceIn(0.04f, 1f) else 1f
        var width = (boxWidth * fraction).coerceIn(MIN_SIDE, boxWidth)
        var height = (width / RATIO).coerceIn(MIN_SIDE, boxHeight)
        // A tall picture gives a narrow fitted box, so the letterbox is limited by the height.
        width = (height * RATIO).coerceIn(MIN_SIDE, boxWidth)

        val cx = if (finite(centreX)) centreX.coerceIn(0f, 1f) else 0.5f
        val cy = if (finite(centreY)) centreY.coerceIn(0f, 1f) else 0.5f

        // The upper bound is never below the lower bound, which is what crashed before.
        val maxLeft = max(left0, left0 + boxWidth - width)
        val maxTop = max(top0, top0 + boxHeight - height)
        val left = (left0 + boxWidth * cx - width / 2f).coerceIn(left0, maxLeft)
        val top = (top0 + boxHeight * cy - height / 2f).coerceIn(top0, maxTop)
        return floatArrayOf(left, top, width, height)
    }

    private fun finite(value: Float): Boolean = !value.isNaN() && !value.isInfinite()
}
