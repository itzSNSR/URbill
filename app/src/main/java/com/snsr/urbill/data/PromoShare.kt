package com.snsr.urbill.data

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Shares URbill itself: the owner-created promotional poster and its caption.
 *
 * Nothing here touches shop data. The poster is copied byte-for-byte out of the APK into the app's
 * cache folder once per install, then handed to other apps through the scoped FileProvider with a
 * read grant and ClipData. Nothing is deleted here, so a receiving app can keep reading the
 * picture after the sheet closes.
 *
 * The caption has two forms. [CAPTION] keeps the owner's exact text with WhatsApp `*bold*` markers.
 * [CAPTION_PLAIN] is the same text with those markers removed, for apps that show plain text.
 * Paragraph breaks and blank lines are identical in both.
 */
object PromoShare {
    /** Owner's caption with WhatsApp-compatible bold markers. Keep every paragraph and blank line. */
    const val CAPTION = "*URbill — Your Business. Your Bill.*\n" +
        "\n" +
        "A free, open-source, offline-first billing app designed for businesses of all sizes.\n" +
        "\n" +
        "✨ *Everything your business needs:*\n" +
        "\n" +
        "• Offline billing\n" +
        "• Professional PDF receipts\n" +
        "• Barcode scanning\n" +
        "• Inventory management\n" +
        "• Custom units and flexible pricing\n" +
        "• Multiple currencies\n" +
        "• UPI payment QR codes\n" +
        "• Sales analytics\n" +
        "\n" +
        "*100% Free. Open Source. No Subscriptions.*\n" +
        "\n" +
        "🌐 *Explore & Download:*\n" +
        "https://urbill.ai.studio/\n" +
        "\n" +
        "💻 *Source Code:*\n" +
        "https://github.com/itzSNSR/URbill\n" +
        "\n" +
        "Developed by SNSR."

    /** The same caption with no `*` markup, for apps that do not render WhatsApp bold. */
    const val CAPTION_PLAIN = "URbill — Your Business. Your Bill.\n" +
        "\n" +
        "A free, open-source, offline-first billing app designed for businesses of all sizes.\n" +
        "\n" +
        "✨ Everything your business needs:\n" +
        "\n" +
        "• Offline billing\n" +
        "• Professional PDF receipts\n" +
        "• Barcode scanning\n" +
        "• Inventory management\n" +
        "• Custom units and flexible pricing\n" +
        "• Multiple currencies\n" +
        "• UPI payment QR codes\n" +
        "• Sales analytics\n" +
        "\n" +
        "100% Free. Open Source. No Subscriptions.\n" +
        "\n" +
        "🌐 Explore & Download:\n" +
        "https://urbill.ai.studio/\n" +
        "\n" +
        "💻 Source Code:\n" +
        "https://github.com/itzSNSR/URbill\n" +
        "\n" +
        "Developed by SNSR."

    const val TITLE = "URbill — Your Business. Your Bill."
    const val MIME_PNG = "image/png"
    const val MIME_TEXT = "text/plain"
    const val CACHE_DIR = "shared"
    const val FILE_NAME = "urbill_share_poster.png"

    /** The caption for a target app. WhatsApp renders `*bold*`; generic apps get plain text. */
    fun captionFor(packageName: String?): String =
        if (packageName != null && packageName.contains("whatsapp", ignoreCase = true)) CAPTION
        else CAPTION_PLAIN

    /**
     * Copies the original poster (never re-encoded, cropped or compressed) into the shareable
     * cache folder. An app update replaces the cached copy on the next share.
     */
    fun preparePoster(context: Context): File {
        val dir = File(context.cacheDir, CACHE_DIR).apply { mkdirs() }
        val out = File(dir, FILE_NAME)
        val installed = try {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
        } catch (_: Exception) {
            0L
        }
        if (out.exists() && out.length() > 0L && out.lastModified() >= installed) return out
        val temp = File(dir, "$FILE_NAME.${System.nanoTime()}.tmp")
        try {
            context.resources.openRawResource(com.snsr.urbill.R.drawable.urbill_share_poster).use { input ->
                temp.outputStream().use { output -> input.copyTo(output) }
            }
            if (out.exists()) out.delete()
            if (!temp.renameTo(out)) {
                temp.copyTo(out, overwrite = true)
                temp.delete()
            }
            out.setLastModified(System.currentTimeMillis().coerceAtLeast(installed))
        } catch (e: Exception) {
            temp.delete()
            throw e
        }
        return out
    }

    /** Content URI under the manifest FileProvider (`${applicationId}.files`). */
    fun uriFor(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.files", file)

    /** The ACTION_SEND intent for the poster and caption, before the chooser wraps it. */
    fun posterSendIntent(context: Context, file: File): Intent {
        val uri = uriFor(context, file)
        return Intent(Intent.ACTION_SEND).apply {
            type = MIME_PNG
            putExtra(Intent.EXTRA_STREAM, uri)
            // WhatsApp renders the asterisks as bold. Apps that ignore EXTRA_TEXT on image shares
            // can still take the caption through Copy caption or Share text only.
            putExtra(Intent.EXTRA_TEXT, CAPTION)
            putExtra(Intent.EXTRA_SUBJECT, TITLE)
            clipData = ClipData.newUri(context.contentResolver, "URbill poster", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    /** Chooser around [posterSendIntent], carrying the read grant to every target. */
    fun posterChooser(context: Context, file: File): Intent {
        val send = posterSendIntent(context, file)
        return Intent.createChooser(send, "Share URbill").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = send.clipData
        }
    }

    /** Text-only fallback for apps that ignore the caption or cannot take an image. */
    fun textSendIntent(): Intent = Intent(Intent.ACTION_SEND).apply {
        type = MIME_TEXT
        putExtra(Intent.EXTRA_SUBJECT, TITLE)
        putExtra(Intent.EXTRA_TEXT, CAPTION_PLAIN)
    }

    fun textChooser(): Intent = Intent.createChooser(textSendIntent(), "Share URbill")

    /** Opens the poster chooser. False means no app accepted it. */
    fun sharePoster(context: Context, file: File): Boolean = try {
        context.startActivity(posterChooser(context, file))
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: Exception) {
        false
    }

    fun shareText(context: Context): Boolean = try {
        context.startActivity(textChooser())
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: Exception) {
        false
    }

    /** Copies the clean plain-text caption (no WhatsApp asterisks). */
    fun copyCaption(context: Context): Boolean = try {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
        cm.setPrimaryClip(ClipData.newPlainText("URbill caption", CAPTION_PLAIN))
        true
    } catch (_: Exception) {
        false
    }
}
