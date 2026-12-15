package com.snsr.urbill.data

import android.content.Context
import android.net.Uri
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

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
fun fetchImageToStorage(
    context: Context,
    raw: String,
    prefix: String = "img-",
    connect: (URL) -> HttpURLConnection = { it.openConnection() as HttpURLConnection }
): RemoteImage {
    val problem = imageUrlProblem(raw)
    if (problem != null) return RemoteImage.Failed(problem)
    var connection: HttpURLConnection? = null
    var download: File? = null
    return try {
        val url = URL(raw.trim())
        connection = connect(url).apply {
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
        val file = File.createTempFile("download", ".tmp", context.cacheDir)
        download = file
        connection.inputStream.use { input ->
            file.outputStream().use { output ->
                val buffer = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_IMAGE_BYTES) return RemoteImage.Failed("That image is larger than 8 MB")
                    output.write(buffer, 0, read)
                }
            }
        }
        // Use the same EXIF handling, allocation bounds and atomic writer as the photo picker.
        importProductImage(context, Uri.fromFile(file), prefix)?.let { RemoteImage.Saved(it) }
            ?: RemoteImage.Failed("The picture could not be read")
    } catch (_: Exception) {
        RemoteImage.Failed("The picture could not be downloaded")
    } finally {
        download?.delete()
        connection?.disconnect()
    }
}
