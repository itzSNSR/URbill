package com.snsr.urbill.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.util.UUID

/*
 * Local media storage.
 *
 * Every picture the owner picks is copied into app-private storage under a fresh name, so a later
 * gallery change can never rewrite a bill that already printed it. Nothing here uploads a file or
 * asks for a storage permission: the system photo picker and the storage access framework give the
 * app a single readable URI instead.
 */

/** Decode a picked URI with a bounded sample size so a 12 MP photo never lands in memory whole. */
private fun decodePicked(context: Context, uri: Uri, maxPx: Int): Bitmap? {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxPx * 2) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val full = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return null
    val longest = maxOf(full.width, full.height)
    if (longest <= maxPx) return full
    val scale = maxPx.toFloat() / longest
    val scaled = Bitmap.createScaledBitmap(
        full,
        (full.width * scale).toInt().coerceAtLeast(1),
        (full.height * scale).toInt().coerceAtLeast(1),
        true
    )
    if (scaled !== full) full.recycle()
    return scaled
}

/**
 * Writes a bitmap to a new private file. The temporary file is synced and renamed before the name
 * is returned, so a half-written picture is never referenced by the state.
 */
private fun writePrivate(context: Context, prefix: String, bitmap: Bitmap, png: Boolean): String? = try {
    val output = File(context.filesDir, prefix + UUID.randomUUID() + if (png) ".png" else ".jpg")
    val temp = File.createTempFile("media", ".tmp", context.filesDir)
    try {
        temp.outputStream().use {
            check(bitmap.compress(if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, if (png) 100 else 88, it))
            it.fd.sync()
        }
        check(temp.renameTo(output))
        output.name
    } finally {
        if (temp.exists()) temp.delete()
    }
} catch (_: Exception) {
    null
}

/** Store logo or signature image. [logo] keeps a centred square, the signature keeps its shape. */
fun saveBrandImage(context: Context, uri: Uri, logo: Boolean): String? = try {
    val source = decodePicked(context, uri, if (logo) 512 else 900) ?: throw IllegalArgumentException("unreadable")
    val ready = if (logo) {
        val side = minOf(source.width, source.height)
        val square = Bitmap.createBitmap(source, (source.width - side) / 2, (source.height - side) / 2, side, side)
        Bitmap.createScaledBitmap(square, 512, 512, true)
    } else {
        source
    }
    writePrivate(context, if (logo) "logo-" else "signature-", ready, png = true)
} catch (_: Exception) {
    null
}

/**
 * Signature copy of a stored picture.
 *
 * A signature is wide, so this crops a 2.6:1 letterbox rather than the square used for product
 * photos. [centreX]/[centreY] place the window as fractions of the picture and [widthFraction] is
 * how wide the window is (1 = the whole picture). The copy is a PNG, so a signature drawn on a
 * transparent background keeps its transparency; a JPEG would flood it with black or white.
 */
fun saveSignatureImage(
    context: Context,
    source: String?,
    centreX: Float,
    centreY: Float,
    widthFraction: Float,
    maxPx: Int = 1200
): String? = try {
    val bitmap = loadStoredImage(context, source, 2400) ?: throw IllegalArgumentException("missing")
    val ratio = 2.6f
    // coerceAtLeast then coerceAtMost: coerceIn throws on a one-pixel picture, these never do.
    val width = (bitmap.width * widthFraction.coerceIn(0.04f, 1f)).toInt()
        .coerceAtLeast(1).coerceAtMost(bitmap.width)
    val height = (width / ratio).toInt()
        .coerceAtLeast(1).coerceAtMost(bitmap.height)
    // Keep the window fully inside the picture: a drag near an edge slides it back in.
    val left = ((bitmap.width * centreX.coerceIn(0f, 1f)) - width / 2f).toInt().coerceIn(0, bitmap.width - width)
    val top = ((bitmap.height * centreY.coerceIn(0f, 1f)) - height / 2f).toInt().coerceIn(0, bitmap.height - height)
    val cropped = Bitmap.createBitmap(bitmap, left, top, width, height)
    val scaled = if (width > maxPx) {
        Bitmap.createScaledBitmap(cropped, maxPx, (maxPx / ratio).toInt().coerceAtLeast(8), true)
    } else {
        cropped
    }
    writePrivate(context, "signature-", scaled, png = true)
} catch (_: Exception) {
    null
}

/** Local product picture as picked by the owner, already downsampled. */
fun importProductImage(context: Context, uri: Uri): String? = try {
    val source = decodePicked(context, uri, 1600) ?: throw IllegalArgumentException("unreadable")
    writePrivate(context, "img-", source, png = false)
} catch (_: Exception) {
    null
}

/** Reads a stored private image (product photo, logo, signature) at a bounded size. */
fun loadStoredImage(context: Context, name: String?, maxPx: Int = 1024): Bitmap? {
    if (name.isNullOrBlank() || File(name).name != name) return null
    val file = File(context.filesDir, name)
    if (!file.isFile) return null
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxPx) sample *= 2
        BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
    } catch (_: Exception) {
        null
    }
}

/** Removes a private image that a product or the store no longer uses. */
fun deleteStoredImage(context: Context, name: String?) {
    if (name.isNullOrBlank() || File(name).name != name) return
    try {
        File(context.filesDir, name).delete()
    } catch (_: Exception) {
    }
}

/**
 * Square crop of a stored picture. [cx] and [cy] are the centre of the crop window as fractions of
 * the image, and [zoom] is how far in the window is (1 = the full shorter side).
 */
fun cropStoredImage(
    context: Context,
    source: String?,
    cx: Float,
    cy: Float,
    zoom: Float,
    maxPx: Int = 1200,
    prefix: String = "img-"
): String? = try {
    val bitmap = loadStoredImage(context, source, 2048) ?: throw IllegalArgumentException("missing")
    val side = (minOf(bitmap.width, bitmap.height) / zoom.coerceIn(1f, 8f)).toInt().coerceAtLeast(8)
    val left = ((bitmap.width * cx.coerceIn(0f, 1f)) - side / 2f).toInt().coerceIn(0, bitmap.width - side)
    val top = ((bitmap.height * cy.coerceIn(0f, 1f)) - side / 2f).toInt().coerceIn(0, bitmap.height - side)
    val square = Bitmap.createBitmap(bitmap, left, top, side, side)
    val scaled = if (side > maxPx) Bitmap.createScaledBitmap(square, maxPx, maxPx, true) else square
    writePrivate(context, prefix, scaled, png = false)
} catch (_: Exception) {
    null
}
