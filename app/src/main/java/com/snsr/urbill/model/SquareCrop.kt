package com.snsr.urbill.model

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Geometry for the 1:1 product photo crop editor.
 *
 * The image always covers the square viewport at zoom = 1 (base scale), so a crop never includes
 * blank bars. Zoom multiplies that scale and pan offsets are clamped so the image edges never
 * enter the viewport. Rotation can be any angle; the inverse-rotated viewport decides the cover
 * scale. All functions are pure and safe for zero, negative, NaN or infinite input, so the JVM
 * tests cover extreme values without a phone.
 */
object SquareCrop {
    const val MIN_ZOOM = 1f
    const val MAX_ZOOM = 6f
    const val OUTPUT_MAX_PX = 1024

    private fun finite(value: Float): Boolean = !value.isNaN() && !value.isInfinite()

    /** Rotation wrapped to 0..360. Invalid input becomes 0. */
    fun normalizeRotation(degrees: Float): Float {
        if (!finite(degrees)) return 0f
        val wrapped = degrees % 360f
        return if (wrapped < 0f) wrapped + 360f else wrapped
    }

    /** Zoom clamped to the allowed range. Invalid input becomes 1. */
    fun zoomOf(zoom: Float): Float = if (finite(zoom)) zoom.coerceIn(MIN_ZOOM, MAX_ZOOM) else MIN_ZOOM

    /** Size of the rotated image bounding box, in source pixels. */
    fun rotatedBounds(width: Float, height: Float, rotationDeg: Float): FloatArray {
        if (!finite(width) || !finite(height) || !finite(rotationDeg) || width <= 0f || height <= 0f) {
            return floatArrayOf(0f, 0f)
        }
        val rad = Math.toRadians(normalizeRotation(rotationDeg).toDouble())
        val c = abs(cos(rad)).toFloat()
        val s = abs(sin(rad)).toFloat()
        return floatArrayOf(width * c + height * s, width * s + height * c)
    }

    /**
     * Scale from source pixels to view pixels at zoom 1 that makes the rotated image cover a
     * [viewSize] square. A bad input returns 1 instead of NaN.
     */
    fun baseScale(width: Float, height: Float, rotationDeg: Float, viewSize: Float): Float {
        if (!finite(viewSize) || viewSize <= 0f) return 1f
        val bounds = rotatedBounds(width, height, rotationDeg)
        if (bounds[0] <= 0f || bounds[1] <= 0f) return 1f
        // Cover every corner, not just the bounding box of the rotated photo.
        val span = rotatedBounds(viewSize, viewSize, rotationDeg)[0]
        val scale = span / min(width, height)
        return if (finite(scale) && scale > 0f) scale else 1f
    }

    /** Scale from source pixels to view pixels with zoom applied. */
    fun totalScale(width: Float, height: Float, rotationDeg: Float, viewSize: Float, zoom: Float): Float =
        baseScale(width, height, rotationDeg, viewSize) * zoomOf(zoom)

    /** Largest pan offset (in view pixels) on each axis before an image edge enters the viewport. */
    fun maxOffset(width: Float, height: Float, rotationDeg: Float, viewSize: Float, zoom: Float): FloatArray {
        if (!finite(viewSize) || viewSize <= 0f) return floatArrayOf(0f, 0f)
        val bounds = rotatedBounds(width, height, rotationDeg)
        if (bounds[0] <= 0f || bounds[1] <= 0f) return floatArrayOf(0f, 0f)
        val scale = totalScale(width, height, rotationDeg, viewSize, zoom)
        val maxX = max(0f, (bounds[0] * scale - viewSize) / 2f)
        val maxY = max(0f, (bounds[1] * scale - viewSize) / 2f)
        return floatArrayOf(if (finite(maxX)) maxX else 0f, if (finite(maxY)) maxY else 0f)
    }

    /** Constrain in image axes, where the legal pan region is rectangular even during a twist. */
    fun clampPan(width: Float, height: Float, rotation: Float, side: Float, zoom: Float,
                 x: Float, y: Float): FloatArray {
        val angle = Math.toRadians(normalizeRotation(rotation).toDouble())
        val c = cos(angle).toFloat()
        val s = sin(angle).toFloat()
        val scale = totalScale(width, height, rotation, side, zoom)
        val span = side * (abs(c) + abs(s))
        val local = clampOffset(x * c + y * s, y * c - x * s,
            (width * scale - span) / 2f, (height * scale - span) / 2f)
        return floatArrayOf(local[0] * c - local[1] * s, local[1] * c + local[0] * s)
    }

    /** Clamps a pan offset so the image still covers the square viewport. */
    fun clampOffset(x: Float, y: Float, maxX: Float, maxY: Float): FloatArray {
        val mx = if (finite(maxX)) max(0f, maxX) else 0f
        val my = if (finite(maxY)) max(0f, maxY) else 0f
        val cx = if (finite(x)) x.coerceIn(-mx, mx) else 0f
        val cy = if (finite(y)) y.coerceIn(-my, my) else 0f
        return floatArrayOf(cx, cy)
    }

    /**
     * Side length of the saved square image: the cropped square's source side at [zoom], never
     * larger than [maxPx]. This avoids upscaling a zoomed crop or a small photo.
     */
    fun outputSide(width: Float, height: Float, maxPx: Int = OUTPUT_MAX_PX, zoom: Float = 1f): Int {
        if (!finite(width) || !finite(height) || width <= 0f || height <= 0f) return 1
        val shortest = min(width, height)
        val cap = if (maxPx <= 0) OUTPUT_MAX_PX else maxPx.coerceAtMost(2048)
        val side = (shortest / zoomOf(zoom)).toInt().coerceAtLeast(1)
        return min(side, cap)
    }
}
