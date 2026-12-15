package com.snsr.urbill.data

import com.snsr.urbill.model.CartLine
import android.content.Context
import com.snsr.urbill.model.Bill
import com.snsr.urbill.model.Currencies
import com.snsr.urbill.model.Currency
import com.snsr.urbill.model.Category
import com.snsr.urbill.model.Charge
import com.snsr.urbill.model.LedgerKind
import com.snsr.urbill.model.Money
import com.snsr.urbill.model.Product
import com.snsr.urbill.model.Qty
import com.snsr.urbill.model.nowMs
import com.snsr.urbill.state.AppState
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Versioned, portable full backup.
 *
 * The file is an ordinary ZIP: `manifest.json` describes the payload and every picture,
 * `data.json` holds all records, settings, counters and the draft, and `media/<name>` holds the
 * actual logo, signature and product pictures. Nothing is uploaded anywhere; the owner chooses the
 * destination with the system file picker.
 *
 * Integrity is checked before anything is applied: format, version, SHA-256 of the payload, the
 * size and SHA-256 of every picture, safe entry names, and structural record validation. A file
 * that fails any check leaves the current shop untouched.
 */
object BackupCodec {

    const val FORMAT = "urbill-backup"
    // Version 1 readers assume every amount is INR. Refuse downgrade rather than relabel prices.
    const val VERSION = 2

    private const val MAX_TOTAL = 256L * 1024 * 1024
    private const val MAX_PAYLOAD = 64L * 1024 * 1024
    private const val MAX_MEDIA = 20L * 1024 * 1024
    private const val MAX_ENTRIES = 2000

    private val mediaName = Regex("[A-Za-z0-9][A-Za-z0-9._-]{0,120}")

    fun sha256(bytes: ByteArray): String = sha256Hex(bytes)

    /** True for a flat file name that cannot escape the app's private folder. */
    fun safeMediaName(name: String): Boolean =
        name.isNotEmpty() && name == File(name).name && name != "." && name != ".." && mediaName.matches(name)

    /**
     * Builds the portable ZIP. Media are passed as plain bytes keyed by their stored flat name.
     * A missing file is an error, so a backup never silently drops the owner's pictures.
     */
    fun encode(
        payload: BackupPayload,
        media: Map<String, ByteArray>,
        appVersionCode: Int,
        appVersionName: String,
        createdAtMs: Long = nowMs()
    ): ByteArray {
        validateBackupPayload(payload)
        val cleanMedia = LinkedHashMap<String, ByteArray>()
        for ((name, bytes) in media) {
            require(safeMediaName(name)) { "A picture has an unsafe name" }
            require(bytes.size <= MAX_MEDIA) { "A picture is too large for a backup" }
            cleanMedia[name] = bytes
        }
        val data = TransferJson.json.encodeToString(payload).toByteArray(Charsets.UTF_8)
        require(data.size <= MAX_PAYLOAD) { "The backup data is too large" }
        val manifest = BackupManifest(
            format = FORMAT,
            version = VERSION,
            appVersionCode = appVersionCode,
            appVersionName = appVersionName,
            createdAtMs = createdAtMs,
            payloadSha256 = sha256(data),
            payloadBytes = data.size.toLong(),
            media = cleanMedia.map { (name, bytes) ->
                BackupMediaInfo(name, bytes.size.toLong(), sha256(bytes))
            },
            productCount = payload.products.size,
            billCount = payload.bills.size,
            chargeCount = payload.charges.size,
            tombstoneCount = payload.tombstones.size,
            totals = currencyTotals(payload.bills)
        )
        val manifestBytes = TransferJson.json.encodeToString(manifest).toByteArray(Charsets.UTF_8)
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            fun put(name: String, bytes: ByteArray) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
            put("manifest.json", manifestBytes)
            put("data.json", data)
            for ((name, bytes) in cleanMedia) put("media/$name", bytes)
        }
        return out.toByteArray()
    }

    /** Reads and verifies a backup. Throws [BackupException] with an owner-readable message. */
    fun decode(bytes: ByteArray): BackupFile {
        if (bytes.isEmpty()) throw BackupException("The backup file is empty.")
        if (bytes.size > MAX_TOTAL) throw BackupException("This backup is too large to open.")
        val entries = LinkedHashMap<String, ByteArray>()
        var total = 0L
        try {
            ZipInputStream(bytes.inputStream()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (entries.size >= MAX_ENTRIES) throw BackupException("This backup has too many files.")
                    val name = entry.name
                    if (entry.isDirectory) {
                        zip.closeEntry()
                        continue
                    }
                    if (name != "manifest.json" && name != "data.json" && !name.startsWith("media/"))
                        throw BackupException("This backup contains an unexpected file.")
                    if (name.startsWith("/") || name.contains("..") || name.contains('\\'))
                        throw BackupException("This backup contains an unsafe path.")
                    if (entries.containsKey(name)) throw BackupException("This backup repeats a file.")
                    val buffer = ByteArrayOutputStream()
                    val chunk = ByteArray(32 * 1024)
                    while (true) {
                        val read = zip.read(chunk)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_TOTAL) throw BackupException("This backup is too large to open.")
                        buffer.write(chunk, 0, read)
                    }
                    entries[name] = buffer.toByteArray()
                    zip.closeEntry()
                }
            }
        } catch (error: BackupException) {
            throw error
        } catch (_: Exception) {
            throw BackupException("This file is not a readable URbill backup.")
        }

        val manifestBytes = entries["manifest.json"] ?: throw BackupException("The backup manifest is missing.")
        val data = entries["data.json"] ?: throw BackupException("The backup data is missing.")
        if (data.size > MAX_PAYLOAD) throw BackupException("The backup data is too large.")
        val manifest = try {
            TransferJson.json.decodeFromString<BackupManifest>(manifestBytes.toString(Charsets.UTF_8))
        } catch (_: Exception) {
            throw BackupException("The backup manifest is unreadable.")
        }
        if (manifest.format != FORMAT) throw BackupException("This is not a URbill backup.")
        if (manifest.version !in 1..VERSION) throw BackupException("This backup was made by a newer URbill version.")
        if (manifest.payloadBytes != data.size.toLong() || !manifest.payloadSha256.equals(sha256(data), true))
            throw BackupException("The backup data is damaged. Nothing was restored.")
        val payload = try {
            TransferJson.json.decodeFromString<BackupPayload>(data.toString(Charsets.UTF_8))
        } catch (_: Exception) {
            throw BackupException("The backup records are unreadable.")
        }
        try {
            validateBackupPayload(payload)
        } catch (error: Exception) {
            throw BackupException(error.message ?: "The backup records are invalid.")
        }
        if (manifest.productCount != payload.products.size || manifest.billCount != payload.bills.size ||
            manifest.chargeCount != payload.charges.size || manifest.tombstoneCount != payload.tombstones.size
        ) throw BackupException("The backup counts do not match its records.")

        val media = LinkedHashMap<String, ByteArray>()
        for (info in manifest.media) {
            if (!safeMediaName(info.name)) throw BackupException("The backup has an unsafe picture name.")
            if (media.containsKey(info.name)) throw BackupException("The backup lists a picture twice.")
            val picture = entries["media/${info.name}"]
                ?: throw BackupException("A picture is missing from the backup.")
            if (picture.size.toLong() != info.bytes || !info.sha256.equals(sha256(picture), true))
                throw BackupException("A picture in the backup is damaged.")
            media[info.name] = picture
        }
        val listed = manifest.media.map { it.name }.toSet()
        entries.keys.filter { it.startsWith("media/") }.forEach {
            if (it.removePrefix("media/") !in listed) throw BackupException("The backup has an undeclared picture.")
        }
        return BackupFile(manifest, payload, media)
    }

    fun preview(file: BackupFile, current: AppState): RestorePreview {
        val productIds = current.products.mapTo(hashSetOf()) { it.id }
        val codes = current.products.flatMapTo(hashSetOf()) { it.barcodes }
        val billIds = current.bills.mapTo(hashSetOf()) { it.id }
        val billNumbers = (current.bills.map { it.no } + current.deletedSales.map { it.no }).toHashSet()
        val categoryIds = current.categories.mapTo(hashSetOf()) { it.id }
        val chargeIds = current.charges.mapTo(hashSetOf()) { it.id }
        val productConflicts = file.payload.products.count { it.id in productIds || it.barcodes.any { code -> code in codes } }
        val billDuplicates = file.payload.bills.count { it.id in billIds || it.no in billNumbers }
        val dates = file.payload.bills.map { it.localDate }.filter { it.isNotBlank() }.sorted()
        return RestorePreview(
            appVersionName = file.manifest.appVersionName,
            appVersionCode = file.manifest.appVersionCode,
            createdAtMs = file.manifest.createdAtMs,
            productsNew = file.payload.products.count { it.id !in productIds && it.barcodes.none { code -> code in codes } },
            productConflicts = productConflicts,
            billsNew = file.payload.bills.count { it.id !in billIds && it.no !in billNumbers },
            billDuplicates = billDuplicates,
            categoriesNew = file.payload.categories.count { it.id !in categoryIds && it.id != "all" },
            chargesNew = file.payload.charges.count { it.id !in chargeIds },
            mediaCount = file.media.size,
            totals = currencyTotals(file.payload.bills),
            firstDate = dates.firstOrNull().orEmpty(),
            lastDate = dates.lastOrNull().orEmpty()
        )
    }
}

@Serializable
data class BackupTotal(val currency: Currency, val minor: Long)

private fun currencyTotals(bills: List<Bill>) = bills.groupBy { it.currency }.map { (currency, group) ->
    BackupTotal(currency, Money.sum(group.map { it.totalPaise }))
}

@Serializable
data class BackupMediaInfo(val name: String, val bytes: Long, val sha256: String)

@Serializable
data class BackupManifest(
    val format: String = BackupCodec.FORMAT,
    val version: Int = BackupCodec.VERSION,
    val appVersionCode: Int = 0,
    val appVersionName: String = "",
    val createdAtMs: Long = 0L,
    val payloadSha256: String = "",
    val payloadBytes: Long = 0L,
    val media: List<BackupMediaInfo> = emptyList(),
    val productCount: Int = 0,
    val billCount: Int = 0,
    val chargeCount: Int = 0,
    val tombstoneCount: Int = 0,
    val totals: List<BackupTotal> = emptyList()
)

@Serializable
data class BackupPayload(
    val settings: AppState = AppState(),
    val counterBill: Long = 1L,
    val draft: Draft = Draft(),
    val products: List<Product> = emptyList(),
    val categories: List<Category> = emptyList(),
    val bills: List<Bill> = emptyList(),
    val charges: List<Charge> = emptyList(),
    val tombstones: List<Tombstone> = emptyList()
)

data class BackupFile(
    val manifest: BackupManifest,
    val payload: BackupPayload,
    val media: Map<String, ByteArray>
)

data class RestorePreview(
    val appVersionName: String,
    val appVersionCode: Int,
    val createdAtMs: Long,
    val productsNew: Int,
    val productConflicts: Int,
    val billsNew: Int,
    val billDuplicates: Int,
    val categoriesNew: Int,
    val chargesNew: Int,
    val mediaCount: Int,
    val totals: List<BackupTotal>,
    val firstDate: String,
    val lastDate: String
)

class BackupException(message: String) : Exception(message)

enum class RestoreMode { MERGE, REPLACE }

data class RestoreResult(
    val mode: RestoreMode,
    val productsAdded: Int,
    val productsSkipped: Int,
    val billsAdded: Int,
    val billsSkipped: Int,
    val mediaWritten: Int
)

/** Outcome of importing bill or product rows into the live shop. */
data class MergeResult(val added: Int, val skipped: Int)

fun validateBackupPayload(payload: BackupPayload) {
    payload.settings.country
    payload.draft.applyTo(payload.settings)
    val productsById = payload.products.associateBy { it.id }
    require(payload.draft.cart.all { it.isTemporary || productsById[it.productId]?.currency == payload.settings.currency }) {
        "Draft product currency mismatch"
    }
    require(payload.counterBill >= 1) { "The bill counter is invalid." }
    val productIds = hashSetOf<String>()
    val codes = hashSetOf<String>()
    for (product in payload.products) {
        Currencies.resolve(product.currency.code, product.currency)
        require(product.id.isNotBlank() && productIds.add(product.id)) { "A product id is missing or repeated." }
        require(product.name.isNotBlank()) { "A product name is missing." }
        require(Money.isValid(product.pricePaise)) { "A product price is invalid." }
        require(product.costPaise == null || Money.isValid(product.costPaise)) { "A product cost is invalid." }
        require(product.stockMilli in -Qty.MAX_MILLI..Qty.MAX_MILLI) { "A stock amount is invalid." }
        require(product.barcodes.all { it.isNotBlank() && codes.add(it) }) { "A barcode is empty or repeated." }
        require(product.cats.all { it.isNotBlank() }) { "A product category link is invalid." }
        require(product.visual.kind != "image" || BackupCodec.safeMediaName(product.visual.value)) {
            "A product picture name is unsafe."
        }
    }
    val categoryIds = hashSetOf<String>()
    for (category in payload.categories) {
        require(category.id.isNotBlank() && category.id != "all" && categoryIds.add(category.id)) {
            "A category id is missing or repeated."
        }
        require(category.name.isNotBlank()) { "A category name is missing." }
    }
    val chargeIds = hashSetOf<String>()
    for (charge in payload.charges) {
        Currencies.resolve(charge.currency.code, charge.currency)
        require(charge.id.isNotBlank() && chargeIds.add(charge.id)) { "A charge id is missing or repeated." }
        require(charge.name.isNotBlank() && charge.method in listOf("pct", "fixed", "manual")) {
            "A charge is invalid."
        }
        require(charge.method != "pct" || charge.value in 0..Money.MAX_BP) { "A tax percentage is invalid." }
    }
    val billIds = hashSetOf<String>()
    val billNumbers = hashSetOf<String>()
    for (bill in payload.bills) {
        bill.currency
        require(bill.id.isNotBlank() && billIds.add(bill.id)) { "A bill id is missing or repeated." }
        require(bill.no.isNotBlank() && billNumbers.add(bill.no)) { "A bill number is missing or repeated." }
        require(Money.isValid(bill.totalPaise) && Money.isValid(bill.subtotalPaise) && Money.isValid(bill.discountPaise)) {
            "A bill amount is invalid."
        }
        require(bill.items.all { it.qtyMilli in 1..Qty.MAX_MILLI && Money.isValid(it.ratePaise) }) {
            "A bill line is invalid."
        }
        require(bill.payments.all {
            (it.kind == LedgerKind.CORRECTION && it.amountPaise == 0L) || it.amountPaise in 1..Money.MAX_PAISE
        }) { "A payment amount is invalid." }
        require(bill.payments.map { it.id }.distinct().size == bill.payments.size) { "A payment id is repeated." }
        require(bill.payments.map { it.seq }.distinct().size == bill.payments.size) { "A payment order is repeated." }
        val signature = bill.details?.signatureImage
        require(signature.isNullOrBlank() || BackupCodec.safeMediaName(signature)) { "A signature name is unsafe." }
    }
    val tombstoneIds = hashSetOf<String>()
    val tombstoneNumbers = hashSetOf<String>()
    val auditBills = payload.bills.associateBy { it.id }
    for (tombstone in payload.tombstones) {
        require(tombstone.billId.isNotBlank() && tombstoneIds.add(tombstone.billId)) { "An audit record is repeated." }
        require(tombstone.no.isNotBlank() && tombstoneNumbers.add(tombstone.no)) { "An audit bill number is repeated." }
        // The retained sale is the authoritative currency and ledger for its tombstone.
        val original = auditBills[tombstone.billId]
        require(if (original != null) original.archived && original.no == tombstone.no &&
            original.totalPaise == tombstone.totalPaise else tombstone.no !in billNumbers) {
            "A deleted bill conflicts with its audit record."
        }
    }
    require(payload.draft.cart.all { line -> line.qtyMilli in 1..Qty.MAX_MILLI && Money.isValid(line.ratePaise) }) {
        "The saved draft is invalid."
    }
}

/** Pictures that belong to the current data, so a backup can include every referenced file. */
fun mediaNamesOf(payload: BackupPayload, includeLines: Boolean = true): Set<String> {
    fun MutableSet<String>.addLines(lines: List<CartLine>) {
        if (includeLines) lines.forEach {
            if (it.visual.kind == "image" && BackupCodec.safeMediaName(it.visual.value)) add(it.visual.value)
        }
    }
    val names = LinkedHashSet<String>()
    payload.settings.store.logoPath?.takeIf { BackupCodec.safeMediaName(it) }?.let { names.add(it) }
    payload.settings.signatureImage?.takeIf { BackupCodec.safeMediaName(it) }?.let { names.add(it) }
    payload.products.filter { it.visual.kind == "image" }.forEach {
        if (BackupCodec.safeMediaName(it.visual.value)) names.add(it.visual.value)
    }
    names.addLines(payload.draft.cart)
    payload.bills.forEach { bill ->
        names.addLines(bill.items)
        bill.details?.signatureImage?.takeIf { BackupCodec.safeMediaName(it) }?.let { names.add(it) }
        // A bill keeps its own logo snapshot, so that file must travel in the backup too.
        bill.details?.store?.logoPath?.takeIf { BackupCodec.safeMediaName(it) }?.let { names.add(it) }
    }
    return names
}

object BackupFiles {

    private const val MAX_MEDIA = 20L * 1024 * 1024

    /** Reads every referenced picture. A missing file is reported, never silently ignored. */
    fun collect(context: Context, payload: BackupPayload): Map<String, ByteArray> {
        val names = mediaNamesOf(payload).toMutableSet()
        // Legacy imports can contain historical line snapshots without their photos. Preserve
        // available line art without making such a shop impossible to back up.
        val required = mediaNamesOf(payload, includeLines = false)
        // v1.2 kept these two fixed names; include them when they still exist.
        for (legacy in listOf("store_logo.png", "signature.png")) {
            if (File(context.filesDir, legacy).isFile) names.add(legacy)
        }
        val files = LinkedHashMap<String, ByteArray>()
        for (name in names) {
            val file = File(context.filesDir, name)
            if (!file.isFile && name !in required) continue
            if (!file.isFile) throw BackupException("A saved picture is missing: $name")
            if (file.length() > MAX_MEDIA) throw BackupException("A saved picture is too large for a backup.")
            files[name] = file.readBytes()
        }
        return files
    }

    /**
     * Writes the pictures before the records are applied. Each file lands through a synced
     * temporary file and a rename, so a half-written picture is never left behind.
     */
    fun install(context: Context, media: Map<String, ByteArray>): Int {
        var written = 0
        for ((name, bytes) in media) {
            require(BackupCodec.safeMediaName(name)) { "Unsafe picture name" }
            val target = File(context.filesDir, name)
            if (target.isFile && target.length() == bytes.size.toLong() &&
                BackupCodec.sha256(target.readBytes()).equals(BackupCodec.sha256(bytes), true)
            ) continue
            val temp = File.createTempFile("restore-", ".tmp", context.filesDir)
            try {
                temp.outputStream().use { stream ->
                    stream.write(bytes)
                    stream.flush()
                    stream.fd.sync()
                }
                if (target.exists()) target.delete()
                check(temp.renameTo(target)) { "Could not install a picture" }
                written++
            } finally {
                if (temp.exists()) temp.delete()
            }
        }
        return written
    }
}

private fun sha256Hex(bytes: ByteArray): String {
    val digest = java.security.MessageDigest.getInstance("SHA-256").digest(bytes)
    val out = StringBuilder(digest.size * 2)
    for (byte in digest) out.append(String.format(Locale.US, "%02x", byte.toInt() and 0xFF))
    return out.toString()
}
