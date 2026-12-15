package com.snsr.urbill.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsr.urbill.BuildConfig
import com.snsr.urbill.data.*
import com.snsr.urbill.model.*
import com.snsr.urbill.state.AppStore
import com.snsr.urbill.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/* ------------------------------------------------------------------ */
/* File helpers                                                       */
/* ------------------------------------------------------------------ */

private const val MAX_IMPORT_BYTES = 64L * 1024 * 1024

private fun documentName(context: Context, uri: Uri): String {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            } else null
        }
    } catch (_: Exception) {
        null
    } ?: uri.lastPathSegment?.substringAfterLast('/') ?: "import"
}

private fun readDocument(context: Context, uri: Uri): ByteArray {
    val input = context.contentResolver.openInputStream(uri)
        ?: throw IllegalArgumentException("This file cannot be opened.")
    input.use { stream ->
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(32 * 1024)
        var total = 0L
        while (true) {
            val read = stream.read(buffer)
            if (read <= 0) break
            total += read
            if (total > MAX_IMPORT_BYTES) throw IllegalArgumentException("This file is too large.")
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }
}

private fun writeDocument(context: Context, uri: Uri, bytes: ByteArray) {
    val output = context.contentResolver.openOutputStream(uri)
        ?: throw IllegalArgumentException("Could not open the chosen folder.")
    output.use { stream ->
        stream.write(bytes)
        stream.flush()
    }
}

private fun formatFromName(name: String): String? = when (name.substringAfterLast('.', "").lowercase(Locale.US)) {
    "json" -> "json"
    "csv" -> "csv"
    "xlsx" -> "xlsx"
    else -> null
}

private fun mimeFor(format: String): String = when (format) {
    "csv" -> "text/csv"
    "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    "pdf" -> "application/pdf"
    "zip" -> "application/zip"
    else -> "application/json"
}

private fun sizeText(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> String.format(Locale.US, "%.1f MB", bytes / 1024.0 / 1024.0)
    bytes >= 1024 -> "${bytes / 1024} KB"
    else -> "$bytes B"
}

private fun stamp(ms: Long): String =
    SimpleDateFormat("d MMM yyyy, h:mm a", Locale.US).format(Date(ms))

/* ------------------------------------------------------------------ */
/* Backup and restore                                                 */
/* ------------------------------------------------------------------ */

private data class PendingRestore(val file: BackupFile, val preview: RestorePreview, val name: String)

@Composable
fun BackupRestoreBlock(store: AppStore, allowBackup: Boolean = true) {
    val s = store.state
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<PendingRestore?>(null) }

    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        note = ""
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val payload = store.exportPayload()
                    val media = BackupFiles.collect(context, payload)
                    val bytes = BackupCodec.encode(
                        payload, media,
                        appVersionCode = BuildConfig.VERSION_CODE,
                        appVersionName = BuildConfig.VERSION_NAME
                    )
                    writeDocument(context, uri, bytes)
                    bytes.size
                }
            }
            busy = false
            result.onSuccess { bytes ->
                val name = documentName(context, uri)
                store.markBackupCreated(name)
                note = "Backup saved · " + sizeText(bytes.toLong())
                store.toast("Backup saved · $name")
            }.onFailure { error ->
                note = error.message ?: "Could not write the backup."
                store.toast(note)
            }
        }
    }

    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        note = ""
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val name = documentName(context, uri)
                    val file = BackupCodec.decode(readDocument(context, uri))
                    Triple(file, BackupCodec.preview(file, store.state), name)
                }
            }
            busy = false
            result.onSuccess { (file, preview, name) ->
                pending = PendingRestore(file, preview, name)
            }.onFailure { error ->
                note = error.message ?: "This file is not a readable backup."
                store.toast(note)
            }
        }
    }

    fun apply(mode: RestoreMode) {
        val chosen = pending ?: return
        if (busy) return
        busy = true
        note = ""
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) { BackupFiles.install(context, chosen.file.media) }
                store.restoreBackup(chosen.file.payload, mode)
            }
            busy = false
            pending = null
            result.onSuccess { outcome ->
                note = if (mode == RestoreMode.REPLACE) {
                    "Backup restored · ${outcome.billsAdded} bills, ${outcome.productsAdded} products"
                } else {
                    "Backup merged · ${outcome.billsAdded} new bills, ${outcome.productsAdded} new products"
                }
                store.toast(note)
            }.onFailure { error ->
                note = error.message ?: "Could not restore this backup."
                store.toast(note)
            }
        }
    }

    Column {
        CardBox {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Archive, contentDescription = null, tint = U.primary, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr("Last backup"), fontSize = 12.5.sp, color = U.ink3)
                    Text(s.lastBackup.ifBlank { "No backup yet" }, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = U.ink)
                    Text("${s.bills.size} bills · ${s.products.size} products · saved on this phone", fontSize = 12.sp, color = U.ink3)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        if (allowBackup) {
            Btn(
                if (busy) "Working…" else "Back up now",
                {
                    val name = "URbill-backup-" + SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date()) + ".zip"
                    create.launch(name)
                },
                full = true, size = BtnSize.LG, icon = Icons.Filled.Save, enabled = !busy && !store.tutorialActive
            )
            Spacer(Modifier.height(10.dp))
        }
        Btn(
            if (busy) "Working…" else "Restore from a backup",
            { open.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
            full = true, variant = BtnVariant.OUTLINE, icon = Icons.Filled.Restore, enabled = !busy && !store.tutorialActive
        )
        if (note.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            NoteBox(note, if (note.startsWith("Could") || note.contains("not ")) "amber" else "green", Icons.Filled.Info)
        }
        Spacer(Modifier.height(12.dp))
        NoteBox(
            "The backup is a real ZIP file with every bill, payment, product, setting and saved picture. " +
                "Choose any folder your phone can write to. Nothing is uploaded.",
            icon = Icons.Filled.Info
        )
    }

    val chosen = pending
    if (chosen != null) {
        val preview = chosen.preview
        UrbDialog(
            title = "Restore this backup?",
            body = buildString {
                append(chosen.name).append('\n')
                append("URbill ").append(preview.appVersionName.ifBlank { "backup" })
                append(" · ").append(stamp(preview.createdAtMs)).append("\n\n")
                append(preview.billsNew + preview.billDuplicates).append(" bills")
                if (preview.billDuplicates > 0) append(" (").append(preview.billDuplicates).append(" already here)")
                append(" · ").append(preview.productsNew + preview.productConflicts).append(" products")
                if (preview.productConflicts > 0) append(" (").append(preview.productConflicts).append(" already here)")
                append("\n").append(preview.mediaCount).append(" saved pictures")
                if (preview.firstDate.isNotBlank()) append("\nRange ").append(preview.firstDate).append(" to ").append(preview.lastDate)
                append("\n\nMerge keeps current data and adds missing records. Replace removes current records first.")
            },
            icon = Icons.Filled.Warning,
            tone = "warn",
            onDismiss = { if (!busy) pending = null },
            actions = {
                Btn("Cancel", { if (!busy) pending = null }, variant = BtnVariant.TEXT, enabled = !busy)
                Btn("Merge", { apply(RestoreMode.MERGE) }, variant = BtnVariant.OUTLINE, enabled = !busy)
                Btn("Replace", { apply(RestoreMode.REPLACE) }, variant = BtnVariant.DANGER, enabled = !busy)
            }
        )
    }
}

/* ------------------------------------------------------------------ */
/* History export                                                     */
/* ------------------------------------------------------------------ */

@Composable
fun HistoryExportScreen(store: AppStore, initialFormat: String = "json") {
    val s = store.state
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var format by remember { mutableStateOf(initialFormat) }
    var includeArchived by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    val bills = s.bills.filter { includeArchived || !it.archived }
    val formats = listOf(
        "json" to "JSON", "csv" to "CSV", "xlsx" to "XLSX",
        "pdf" to "PDF report", "zip" to "ZIP receipts"
    )
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(mimeFor(format))) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        note = ""
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val bytes = when (format) {
                        "csv" -> BillTransfer.csv(bills)
                        "xlsx" -> BillTransfer.xlsx(bills)
                        "pdf" -> ReportPdf.build(context, s, bills, "All bills").readBytes()
                        "zip" -> {
                            val archive = ReceiptZip.build(context, s, bills)
                            val data = archive.readBytes()
                            archive.delete()
                            data
                        }
                        else -> BillTransfer.json(bills)
                    }
                    writeDocument(context, uri, bytes)
                    bytes.size
                }
            }
            busy = false
            val name = documentName(context, uri)
            result.onSuccess { bytes ->
                note = "Saved ${bills.size} bills · " + sizeText(bytes.toLong())
                store.toast("Saved · $name")
            }.onFailure { error ->
                note = error.message ?: "Could not create this file."
                store.toast(note)
            }
        }
    }

    ScreenScaffold(
        title = "Export bills",
        sub = "Real files you can keep or send",
        onBack = store::pop,
        footer = {
            Btn(
                if (busy) "Creating file…" else when (format) {
                    "pdf" -> "Save PDF report"
                    "zip" -> "Save ZIP of receipts"
                    else -> "Save ${format.uppercase(Locale.US)} file"
                },
                {
                    val name = when (format) {
                        "pdf" -> "URbill-report.pdf"
                        "zip" -> ReceiptZip.fileName()
                        else -> "URbill-bills.${if (format == "xlsx") "xlsx" else format}"
                    }
                    save.launch(name)
                },
                full = true, size = BtnSize.LG, icon = Icons.Filled.Download,
                enabled = bills.isNotEmpty() && !busy
            )
        }
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            CardBox {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Download, contentDescription = null, tint = U.primary, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("${bills.size} bills", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = U.ink)
                        bills.groupBy { it.currency }.forEach { (currency, group) ->
                            val value = inr(Money.sum(group.map { it.totalPaise }), currency = currency)
                            val paid = inr(Money.sum(group.map { it.paid }), currency = currency)
                            Text("${currency.code} · $value · ${tr("Paid")} $paid", fontSize = 12.sp, color = U.ink3)
                        }
                    }
                }
            }
            SectionLabel("Format")
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                formats.forEach { (key, label) ->
                    CardBox(pad = 12.dp, modifier = Modifier.fillMaxWidth().then(Modifier)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ChoiceChip(label, format == key) { format = key }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                when (key) {
                                    "json" -> "Every field, payment and line"
                                    "csv" -> "One row per bill, formula-safe"
                                    "xlsx" -> "Excel workbook with the same rows"
                                    "pdf" -> "Printable summary report"
                                    else -> "One PDF per bill, in a ZIP"
                                },
                                fontSize = 12.sp, color = U.ink3
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            CheckRow(includeArchived, { includeArchived = it }, "Include archived bills")
            Spacer(Modifier.height(10.dp))
            if (note.isNotBlank()) {
                NoteBox(note, "green", Icons.Filled.Info)
                Spacer(Modifier.height(8.dp))
            }
            NoteBox(
                "Files are written only to the folder you choose. Nothing is uploaded. " +
                    "Barcodes, ids and phone numbers stay text, so leading zeros survive.",
                icon = Icons.Filled.Info
            )
        }
    }
}

/* ------------------------------------------------------------------ */
/* History import                                                     */
/* ------------------------------------------------------------------ */

@Composable
fun HistoryImportScreen(store: AppStore) {
    val s = store.state
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var format by remember { mutableStateOf("json") }
    var fileName by remember { mutableStateOf("") }
    var parsed by remember { mutableStateOf<TransferParse<Bill>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var imported by remember { mutableStateOf<MergeResult?>(null) }
    var note by remember { mutableStateOf("") }

    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        note = ""
        imported = null
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val name = documentName(context, uri)
                    val chosen = formatFromName(name) ?: format
                    val bytes = readDocument(context, uri)
                    Triple(name, chosen, BillTransfer.parse(chosen, bytes))
                }
            }
            busy = false
            result.onSuccess { (name, chosen, rows) ->
                fileName = name
                format = chosen
                parsed = rows
                note = if (rows.items.isEmpty()) "No valid bills in this file." else "Preview ready."
            }.onFailure { error ->
                note = error.message ?: "Could not read this file."
                store.toast(note)
            }
        }
    }

    val preview = parsed
    val duplicates = preview?.items?.count { bill ->
        s.bills.any { it.id == bill.id || it.no == bill.no }
    } ?: 0
    val fresh = (preview?.items?.size ?: 0) - duplicates

    ScreenScaffold(
        title = "Import bills",
        sub = "Real JSON, CSV or XLSX",
        onBack = store::pop,
        footer = {
            Btn(
                if (busy) "Importing…" else if (imported != null) "Import complete" else "Import $fresh new bills",
                {
                    val rows = parsed ?: return@Btn
                    if (rows.items.isEmpty()) return@Btn
                    busy = true
                    scope.launch {
                        val result = runCatching { store.importBills(rows.items) }
                        busy = false
                        result.onSuccess {
                            imported = it
                            note = "Imported ${it.added} bills · ${it.skipped} duplicates skipped"
                            store.toast(note)
                        }.onFailure { error ->
                            note = error.message ?: "Could not import these bills."
                            store.toast(note)
                        }
                    }
                },
                full = true, size = BtnSize.LG, icon = Icons.Filled.Upload,
                enabled = preview != null && preview.items.isNotEmpty() && !busy && imported == null
            )
        }
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("json" to "JSON", "csv" to "CSV", "xlsx" to "XLSX").forEach { (key, label) ->
                    ChoiceChip(label, format == key) { format = key }
                }
            }
            Spacer(Modifier.height(10.dp))
            CardBox {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Upload, contentDescription = null, tint = U.primary, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(fileName.ifBlank { "Choose a bill file" }, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = U.ink, maxLines = 1)
                        Text(
                            if (fileName.isBlank()) "JSON, CSV or XLSX from this phone" else "Tap to choose another file",
                            fontSize = 12.sp, color = U.ink3
                        )
                    }
                    Btn("Choose", { open.launch(arrayOf("application/json", "text/csv", "text/comma-separated-values", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/octet-stream", "*/*")) }, size = BtnSize.SM, variant = BtnVariant.OUTLINE, enabled = !busy)
                }
            }
            if (preview != null) {
                Spacer(Modifier.height(10.dp))
                SectionLabel("Preview")
                CardBox {
                    Text("${preview.items.size} valid bills", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = U.ink)
                    Text("$fresh new · $duplicates already in this shop", fontSize = 12.5.sp, color = U.ink3)
                    if (preview.invalid.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text("${preview.invalid.size} rows skipped", fontSize = 12.5.sp, color = U.warn)
                        preview.invalid.take(5).forEach { Text(it, fontSize = 11.5.sp, color = U.ink3) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                NoteBox("Rows are checked before they are added. Repeating this import will not duplicate a bill.", icon = Icons.Filled.Info)
            }
            if (note.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                NoteBox(note, if (imported != null) "green" else "blue", Icons.Filled.Info)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

/* ------------------------------------------------------------------ */
/* Product import and export                                          */
/* ------------------------------------------------------------------ */

@Composable
fun ProductIOScreen(store: AppStore) {
    val s = store.state
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf("export") }
    var format by remember { mutableStateOf("csv") }
    var includeArchived by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var fileName by remember { mutableStateOf("") }
    var imported by remember { mutableStateOf<ProductImport?>(null) }

    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(mimeFor(format))) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val result = runCatching {
                val products = s.products.filter { includeArchived || !it.archived }
                withContext(Dispatchers.IO) {
                    val bytes = when (format) {
                        "json" -> ProductTransfer.json(products, s.categories)
                        "xlsx" -> ProductTransfer.xlsx(products, s.categories)
                        else -> ProductTransfer.csv(products, s.categories)
                    }
                    writeDocument(context, uri, bytes)
                    bytes.size
                }
            }
            busy = false
            result.onSuccess { bytes ->
                note = "Saved ${s.products.count { includeArchived || !it.archived }} products · " + sizeText(bytes.toLong())
                store.toast("Product file saved")
            }.onFailure { error ->
                note = error.message ?: "Could not create this file."
                store.toast(note)
            }
        }
    }

    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        note = ""
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val name = documentName(context, uri)
                    val chosen = formatFromName(name) ?: format
                    val bytes = readDocument(context, uri)
                    Triple(name, chosen, ProductTransfer.parse(chosen, bytes, s.categories.map { it.id }.toSet()))
                }
            }
            busy = false
            result.onSuccess { (name, chosen, rows) ->
                fileName = name
                format = chosen
                imported = rows
                note = if (rows.products.isEmpty()) "No valid products in this file." else "Preview ready."
            }.onFailure { error ->
                note = error.message ?: "Could not read this file."
                store.toast(note)
            }
        }
    }

    ScreenScaffold(
        title = "Products",
        sub = "Real CSV, JSON and XLSX",
        onBack = store::pop,
        footer = {
            if (mode == "export") {
                Btn(
                    if (busy) "Creating file…" else "Create ${format.uppercase(Locale.US)} export",
                    {
                        val name = "URbill-products.$format"
                        export.launch(name)
                    },
                    full = true, size = BtnSize.LG, icon = Icons.Filled.Download, enabled = !busy
                )
            } else {
                Btn(
                    if (busy) "Importing…" else "Import new products",
                    {
                        val rows = imported ?: return@Btn
                        if (rows.products.isEmpty()) return@Btn
                        busy = true
                        scope.launch {
                            val result = runCatching { store.importProducts(rows.products, rows.categories) }
                            busy = false
                            result.onSuccess {
                                note = "Imported ${it.added} products · ${it.skipped} duplicates skipped"
                                store.toast(note)
                            }.onFailure { error ->
                                note = error.message ?: "Could not import these products."
                                store.toast(note)
                            }
                        }
                    },
                    full = true, size = BtnSize.LG, icon = Icons.Filled.Upload,
                    enabled = imported != null && imported!!.products.isNotEmpty() && !busy
                )
            }
        }
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Export", mode == "export") { mode = "export" }
                ChoiceChip("Import", mode == "import") { mode = "import" }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("csv" to "CSV", "json" to "JSON", "xlsx" to "XLSX").forEach { (key, label) ->
                    ChoiceChip(label, format == key) { format = key }
                }
            }
            Spacer(Modifier.height(10.dp))
            if (mode == "export") {
                CardBox {
                    Text("${s.products.count { !it.archived }} products", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = U.ink)
                    Text(tr("Names, prices, units, categories, barcodes, stock and pictures references."), fontSize = 12.5.sp, color = U.ink3)
                    Spacer(Modifier.height(10.dp))
                    CheckRow(includeArchived, { includeArchived = it }, "Include archived products")
                }
            } else {
                CardBox {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Upload, contentDescription = null, tint = U.primary, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(fileName.ifBlank { "Choose a product file" }, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = U.ink, maxLines = 1)
                            Text(tr("CSV, JSON or XLSX"), fontSize = 12.sp, color = U.ink3)
                        }
                        Btn("Choose", { open.launch(arrayOf("text/csv", "application/json", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/octet-stream", "*/*")) }, size = BtnSize.SM, variant = BtnVariant.OUTLINE, enabled = !busy)
                    }
                }
                val rows = imported
                if (rows != null) {
                    Spacer(Modifier.height(10.dp))
                    val duplicates = rows.products.count { p ->
                        s.products.any {
                            it.id == p.id || it.barcodes.any { code -> code in it.barcodes } ||
                                (it.name.equals(p.name, true) && it.unit == p.unit)
                        }
                    }
                    SectionLabel("Preview")
                    CardBox {
                        Text("${rows.products.size} valid products", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = U.ink)
                        Text("${rows.products.size - duplicates} new · $duplicates duplicates · ${rows.categories.size} new categories", fontSize = 12.5.sp, color = U.ink3)
                        if (rows.invalid.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Text("${rows.invalid.size} rows skipped", fontSize = 12.5.sp, color = U.warn)
                            rows.invalid.take(5).forEach { Text(it, fontSize = 11.5.sp, color = U.ink3) }
                        }
                    }
                }
            }
            if (note.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                NoteBox(note, if (note.startsWith("Saved") || note.startsWith("Imported")) "green" else "blue", Icons.Filled.Info)
            }
            Spacer(Modifier.height(10.dp))
            NoteBox("Barcodes are written as text, so a code like 00123 keeps its leading zeros.", icon = Icons.Filled.Info)
            Spacer(Modifier.height(20.dp))
        }
    }
}
