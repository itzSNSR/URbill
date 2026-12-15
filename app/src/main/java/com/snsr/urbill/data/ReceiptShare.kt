package com.snsr.urbill.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import java.io.File

/**
 * Real hand-off of a generated receipt PDF to other apps.
 *
 * Everything here fails softly: when a phone has no app that can handle an action, the
 * caller receives [ShareResult.Unavailable] instead of the activity stack throwing
 * `ActivityNotFoundException`. Nothing in this file pretends an action happened.
 */
object ReceiptShare {

    /** Outcome of an attempt to hand a receipt to another app. */
    sealed interface ShareResult {
        /** The other app accepted the request. */
        data object Opened : ShareResult

        /** No installed app can handle this action. */
        data class Unavailable(val message: String) : ShareResult

        /** The PDF or the file handle was not usable. */
        data class Failed(val message: String) : ShareResult
    }

    /**
     * Content URI for a generated PDF, granted to the receiving app.
     *
     * The authority matches the `FileProvider` declared in the manifest
     * (`${applicationId}.files`), so this works for both the release and `.debug` builds.
     */
    fun uriFor(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.files", file)

    /** Copies a PDF to a location the user picked through the system file picker. */
    fun copyTo(context: Context, file: File, target: Uri): ShareResult = try {
        val output = context.contentResolver.openOutputStream(target)
            ?: return ShareResult.Failed("Could not open the chosen folder.")
        output.use { stream ->
            file.inputStream().use { input -> input.copyTo(stream) }
            stream.flush()
        }
        ShareResult.Opened
    } catch (e: Exception) {
        // Never surface a raw exception message; the owner cannot act on it.
        ShareResult.Failed("Could not save the receipt to that folder.")
    }

    /**
     * Opens the finished PDF in a real viewer, with zoom, scroll and multipage support.
     *
     * The file is handed over as a content URI with a read grant, so no `file://` path leaks and
     * the viewer can follow the link annotation on the receipt mark. The file stays in the app's
     * private receipts folder, so it is not deleted while the viewer still has it open.
     */
    fun viewPdf(context: Context, file: File): ShareResult = try {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uriFor(context, file), "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        ShareResult.Opened
    } catch (e: ActivityNotFoundException) {
        ShareResult.Unavailable("No app on this phone can open a PDF. Install a PDF viewer or use Save PDF.")
    } catch (e: Exception) {
        ShareResult.Failed("Could not open the receipt PDF.")
    }

    /** Opens the system share sheet with the PDF attached. */
    fun sharePdf(context: Context, file: File, title: String): ShareResult = try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uriFor(context, file))
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        ShareResult.Opened
    } catch (e: ActivityNotFoundException) {
        ShareResult.Unavailable("No app on this phone can share a PDF.")
    } catch (e: Exception) {
        ShareResult.Failed("Could not prepare the receipt for sharing.")
    }

    /** Sends the receipt as plain text through the system share sheet. */
    fun shareText(context: Context, text: String, title: String): ShareResult = try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            putExtra(Intent.EXTRA_SUBJECT, title)
        }
        context.startActivity(
            Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        ShareResult.Opened
    } catch (e: ActivityNotFoundException) {
        ShareResult.Unavailable("No app on this phone can share text.")
    } catch (e: Exception) {
        ShareResult.Failed("Could not prepare the receipt text.")
    }

    /**
     * Hands the PDF straight to WhatsApp when it is installed.
     *
     * WhatsApp is addressed by package so the receipt does not go to an unrelated app that
     * also registers for `application/pdf`. When WhatsApp is absent the caller is told so
     * and offered the normal share sheet instead.
     */
    fun shareToWhatsApp(context: Context, file: File, text: String): ShareResult = try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uriFor(context, file))
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            setPackage("com.whatsapp")
        }
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        ShareResult.Opened
    } catch (e: ActivityNotFoundException) {
        ShareResult.Unavailable("WhatsApp is not installed on this phone.")
    } catch (e: Exception) {
        ShareResult.Failed("Could not prepare the receipt for WhatsApp.")
    }

    /** True when a package is installed, so the UI can label the button truthfully. */
    fun isInstalled(context: Context, packageName: String): Boolean = try {
        context.packageManager.getPackageInfo(packageName, 0) != null
    } catch (e: Exception) {
        false
    }

    /**
     * True when the phone has at least one print service installed.
     *
     * A phone without one cannot print anything, so the Print action must say so instead of
     * opening a dialog that will never appear. Print services are ordinary installed packages
     * that declare the system print-service intent, so this check is a real capability test.
     */
    fun hasPrintService(context: Context): Boolean = try {
        val intent = Intent("android.printservice.PrintService")
        context.packageManager.queryIntentServices(intent, 0).isNotEmpty()
    } catch (e: Exception) {
        false
    }

    /**
     * Sends the PDF to the Android print service.
     *
     * The system print dialog is the real one: it lists installed print services and any
     * printer the phone can already reach. Returning false means the job never started,
     * which happens when the phone has no print service installed.
     */
    fun print(context: Context, file: File, jobName: String): Boolean {
        if (!hasPrintService(context)) return false
        val manager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
        return try {
            manager.print(
                jobName,
                PdfFileAdapter(file),
                PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                    .build()
            )
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Print adapter that streams an already-rendered PDF to the print service.
     *
     * The document is finished before printing starts, so this only has to copy bytes; it
     * never re-renders the receipt and cannot drift from the file the owner sees.
     */
    private class PdfFileAdapter(private val file: File) : PrintDocumentAdapter() {

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes?,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder(file.name)
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                .build()
            callback.onLayoutFinished(info, oldAttributes != newAttributes)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onWriteCancelled()
                return
            }
            try {
                java.io.FileOutputStream(destination.fileDescriptor).use { output ->
                    file.inputStream().use { input -> input.copyTo(output) }
                    output.flush()
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback.onWriteFailed(e.message)
            }
        }
    }
}
