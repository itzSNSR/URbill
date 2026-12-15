package com.snsr.urbill.data

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.core.graphics.PathParser

/*
 * The URbill mark as real vector paths, for the PDF.
 *
 * The screen uses `R.drawable.urbill_brand_logo`. A PDF cannot draw an Android vector drawable
 * directly, and turning the mark into a bitmap would blur it and break the selectable text around
 * it. These are the exact same path commands from the approved vector, drawn on the PDF canvas, so
 * the printed mark matches the app mark and needs no asset, no file and no network.
 */
object BrandArt {
    /** The official owner site, used by the optional receipt mark. */
    const val SITE_URL = "https://urbill.ai.studio/"

    /** Text of the optional receipt mark. */
    const val MARK_TEXT = "Made with URbill"

    /** Green squircle of the launcher and intro artwork. */
    private const val GREEN = 0xFF21664E.toInt()

    /** Mint paper of the receipt inside the mark. */
    private const val MINT = 0xFFD8F4E4.toInt()

    private val squircle: Path = PathParser.createPathFromPathData(
        "M-23,-50 H23 A27,27 0 0 1 50,-23 V23 A27,27 0 0 1 23,50 H-23 " +
            "A27,27 0 0 1 -50,23 V-23 A27,27 0 0 1 -23,-50 Z"
    ) ?: Path()

    private val receipt: Path = PathParser.createPathFromPathData(
        "M-25 -29 C-25 -29 25 -29 25 -29 C25 -29 25 28 25 28 C25 28 16 22 16 22 " +
            "C16 22 8 28 8 28 C8 28 0 22 0 22 C0 22 -8 28 -8 28 C-8 28 -16 22 -16 22 " +
            "C-16 22 -25 28 -25 28 C-25 28 -25 -29 -25 -29 Z"
    ) ?: Path()

    private val u: Path = PathParser.createPathFromPathData(
        "M-13 -15 C-13 -15 -13 -10 -13 -3 C-13 4 -7 10 0 10 C7 10 13 4 13 -3 C13 -10 13 -15 13 -15"
    ) ?: Path()

    private val lid: Path = PathParser.createPathFromPathData("M-7 17 C-7 17 7 17 7 17") ?: Path()

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    /**
     * Draws the complete mark with its top-left corner at [left]/[top].
     *
     * [size] is the width and height of the square mark. The internal coordinates are a 100 unit
     * box centred on the origin, exactly like the approved vector.
     */
    fun drawMark(canvas: Canvas, left: Float, top: Float, size: Float) {
        if (size <= 0f) return
        canvas.save()
        canvas.translate(left + size / 2f, top + size / 2f)
        canvas.scale(size / 100f, size / 100f)

        fill.color = GREEN
        canvas.drawPath(squircle, fill)

        fill.color = MINT
        canvas.drawPath(receipt, fill)

        stroke.color = GREEN
        stroke.strokeWidth = 5.8f
        canvas.drawPath(u, stroke)
        stroke.strokeWidth = 2.8f
        canvas.drawPath(lid, stroke)

        canvas.restore()
    }
}
