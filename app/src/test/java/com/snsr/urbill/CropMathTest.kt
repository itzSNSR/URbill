package com.snsr.urbill

import com.snsr.urbill.model.CropMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression tests for the signature crop window.
 *
 * The owner's phone crashed with
 * `IllegalArgumentException: Cannot coerce value to an empty range: maximum 377.00998 is less than
 * minimum 377.01` while a tall screenshot was being cropped. The old code built the upper bound as
 * `top + height - window`, and float rounding could put it a hair below `top`. These tests cover
 * the extreme shapes that triggered it.
 */
class CropMathTest {

    private fun assertInside(fit: FloatArray, win: FloatArray) {
        assertTrue("width must be positive", win[2] >= 0f)
        assertTrue("height must be positive", win[3] >= 0f)
        assertTrue("left inside", win[0] >= fit[0] - 0.01f)
        assertTrue("top inside", win[1] >= fit[1] - 0.01f)
        assertTrue("right inside", win[0] + win[2] <= fit[0] + fit[2] + 0.01f)
        assertTrue("bottom inside", win[1] + win[3] <= fit[1] + fit[3] + 0.01f)
    }

    @Test
    fun tallScreenshotDoesNotThrow() {
        // A 1080 x 24000 scrolling screenshot fitted into a 240 dp box.
        val fit = CropMath.fittedRect(240f, 240f, 1080f, 24000f)
        for (fraction in listOf(0.04f, 0.3f, 0.5f, 0.99f, 1f)) {
            val win = CropMath.cropWindow(fit, 0.5f, 0.5f, fraction)
            assertInside(fit, win)
        }
    }

    @Test
    fun exactFitDoesNotThrow() {
        // The shape of the reported crash: the window is exactly as tall as the fitted picture.
        val fit = floatArrayOf(0f, 377.01f, 300f, 100f)
        for (fraction in listOf(0.04f, 0.25f, 0.5f, 0.75f, 1f)) {
            for (cy in listOf(0f, 0.5f, 1f)) {
                val win = CropMath.cropWindow(fit, 0.5f, cy, fraction)
                assertInside(fit, win)
            }
        }
    }

    @Test
    fun veryWidePictureDoesNotThrow() {
        val fit = CropMath.fittedRect(240f, 240f, 24000f, 1080f)
        val win = CropMath.cropWindow(fit, 0.5f, 0.5f, 1f)
        assertInside(fit, win)
    }

    @Test
    fun onePixelPictureDoesNotThrow() {
        val fit = CropMath.fittedRect(240f, 240f, 1f, 1f)
        val win = CropMath.cropWindow(fit, 0.5f, 0.5f, 1f)
        assertInside(fit, win)
    }

    @Test
    fun emptyBoxReturnsZeroRectangle() {
        val fit = CropMath.fittedRect(0f, 0f, 100f, 100f)
        assertEquals(0f, fit[2], 0f)
        val win = CropMath.cropWindow(fit, 0.5f, 0.5f, 1f)
        assertEquals(0f, win[2], 0f)
        assertEquals(0f, win[3], 0f)
    }

    @Test
    fun nonFiniteInputIsIgnored() {
        val fit = CropMath.fittedRect(Float.NaN, 240f, 100f, 100f)
        assertEquals(0f, fit[2], 0f)
        val win = CropMath.cropWindow(floatArrayOf(0f, 0f, 100f, 100f), Float.NaN, Float.NaN, Float.NaN)
        assertTrue(win[2] >= 1f)
        assertTrue(win[3] >= 1f)
    }

    @Test
    fun windowKeepsThePrintedRatio() {
        val fit = CropMath.fittedRect(240f, 240f, 1200f, 800f)
        val win = CropMath.cropWindow(fit, 0.5f, 0.5f, 1f)
        assertEquals(CropMath.RATIO, win[2] / win[3], 0.05f)
    }
}
