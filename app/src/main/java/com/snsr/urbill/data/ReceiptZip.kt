package com.snsr.urbill.data

import android.content.Context
import com.snsr.urbill.model.Bill
import com.snsr.urbill.state.AppState
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Real ZIP of real receipt PDFs. Each page is rendered by [ReceiptPdf] from the saved bill, so the
 * archive agrees with the receipt the owner sees. Files are written to a synced temporary archive
 * and renamed only when complete.
 */
object ReceiptZip {

    fun build(context: Context, state: AppState, bills: List<Bill>): File {
        require(bills.isNotEmpty()) { "Choose at least one bill" }
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val name = "URbill-receipts-${System.currentTimeMillis()}.zip"
        val temp = File(dir, "$name.tmp")
        val used = hashSetOf<String>()
        try {
            val fileStream = FileOutputStream(temp)
            val zip = ZipOutputStream(BufferedOutputStream(fileStream))
            for (bill in bills) {
                val pdf = ReceiptPdf.build(context, state, bill)
                val base = pdf.name.removeSuffix(".pdf")
                var entry = "$base.pdf"
                var copy = 2
                while (!used.add(entry)) {
                    entry = "$base-$copy.pdf"
                    copy++
                }
                zip.putNextEntry(ZipEntry(entry))
                pdf.inputStream().use { input -> input.copyTo(zip) }
                zip.closeEntry()
            }
            zip.finish()
            zip.flush()
            fileStream.fd.sync()
            zip.close()
            val out = File(dir, name)
            check(temp.renameTo(out)) { "Could not finish the receipt archive" }
            return out
        } catch (error: Exception) {
            if (temp.exists()) temp.delete()
            throw error
        }
    }

    fun fileName(): String =
        "URbill-receipts-" + java.text.SimpleDateFormat("yyyyMMdd-HHmm", Locale.US)
            .format(java.util.Date()) + ".zip"
}
