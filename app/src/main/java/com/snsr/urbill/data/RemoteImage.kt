package com.snsr.urbill.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * Optional product picture from a web address.
 *
 * This is the only network path for product media and it only runs when the owner types a URL and
 * taps Fetch. HTTPS is required, the response must be a real image, and the download is capped at
 * [MAX_IMAGE_BYTES]. There is no search provider, no key and no background fetching.
 */
const val MAX_IMAGE_BYTES = 8 * 1024 * 1024

/** Null when the address is usable, otherwise the text shown under the field. */
fun imageUrlProblem(raw: String): String? {
    val value = raw.trim()
    if (value.isEmpty()) return "Enter an image address"
    if (!value.startsWith("https://", ignoreCase = true)) return "Use an https:// address"
    val host = try {
        URL(value).host
    } catch (_: Exception) {
        return "That is not a valid web address"
    }
    if (host.isNullOrBlank() || !host.contains('.')) return "That is not a valid web address"
    return null
}

sealed interface RemoteImage {
    data class Saved(val name: String) : RemoteImage
    data class Failed(val reason: String) : RemoteImage
}

/** Downloads one image into private storage. Never throws: every failure is a shop-readable note. */
fun fetchImageToStorage(context: Context, raw: String): RemoteImage {
    val problem = imageUrlProblem(raw)
    if (problem != null) return RemoteImage.Failed(problem)
    var connection: HttpURLConnection? = null
    return try {
        val url = URL(raw.trim())
        connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 12000
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("Accept", "image/*")
        }
        val code = connection.responseCode
        if (code !in 200..299) return RemoteImage.Failed("The server answered $code")
        if (connection.url.protocol != "https") return RemoteImage.Failed("The address redirected away from https")
        val type = connection.contentType.orEmpty().lowercase()
        if (!type.startsWith("image/")) return RemoteImage.Failed("That address is not an image")
        val declared = connection.contentLengthLong
        if (declared > MAX_IMAGE_BYTES) return RemoteImage.Failed("That image is larger than 8 MB")
        val bytes = ByteArrayOutputStream()
        connection.inputStream.use { input ->
            val buffer = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                total += read
                if (total > MAX_IMAGE_BYTES) return RemoteImage.Failed("That image is larger than 8 MB")
                bytes.write(buffer, 0, read)
            }
        }
        val data = bytes.toByteArray()
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return RemoteImage.Failed("The picture could not be read")
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 3200) sample *= 2
        val decoded = BitmapFactory.decodeByteArray(data, 0, data.size, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return RemoteImage.Failed("The picture could not be read")
        val longest = maxOf(decoded.width, decoded.height)
        val ready = if (longest > 1600) {
            val scale = 1600f / longest
            Bitmap.createScaledBitmap(decoded, (decoded.width * scale).toInt().coerceAtLeast(1), (decoded.height * scale).toInt().coerceAtLeast(1), true)
        } else decoded
        val output = File(context.filesDir, "img-" + UUID.randomUUID() + ".jpg")
        val ok = try {
            output.outputStream().use { ready.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        } catch (_: Exception) {
            false
        }
        if (!ok) {
            output.delete()
            RemoteImage.Failed("The picture could not be saved")
        } else {
            RemoteImage.Saved(output.name)
        }
    } catch (_: Exception) {
        RemoteImage.Failed("The picture could not be downloaded")
    } finally {
        try {
            connection?.disconnect()
        } catch (_: Exception) {
        }
    }
}
