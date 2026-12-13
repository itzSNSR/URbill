package com.snsr.urbill

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.snsr.urbill.data.*
import com.snsr.urbill.model.*
import com.snsr.urbill.state.AppState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class BackupTest {

    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var db: UrbillDatabase
    private lateinit var repo: Repository

    @Before
    fun setUp() {
        runBlocking(Dispatchers.IO) {
            AppPreferences(context).putString(AppPreferences.Keys.settings, null)
        }
        db = Room.inMemoryDatabaseBuilder(context, UrbillDatabase::class.java).build()
        repo = Repository(context, db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun product(id: String = "p1", name: String = "Tea", code: String = "00123") = Product(
        id = id, name = name, pricePaise = 10_000, unit = SellUnit.PC,
        barcodes = listOf(code), cats = listOf("c1"), trackStock = true, stockMilli = 5000
    )

    private fun bill(product: Product = product()): Bill {
        val line = lineFrom(product, 1000)
        return Bill(
            no = "MS-1049", id = "b1", seq = 1049, createdAtMs = 1_765_000_000_000,
            localDate = "2025-12-12", items = listOf(line), subtotalPaise = 10_000,
            charges = emptyList(), chargesPaise = 0, totalPaise = 10_000,
            status = BillStatus.PAID, customer = "Asha", phone = "0091",
            note = "=SUM(A1)",
            details = SaleDetails(PayMethod.CASH, receivedPaise = 10_000),
            payments = listOf(
                LedgerEntry("l1", 1, LedgerKind.PAYMENT, 10_000, PayMethod.CASH, atEpochMs = 1_765_000_001_000)
            )
        )
    }

    private fun payload(settings: AppState = AppState(setupDone = true, store = Store(name = "Restored Shop"))): BackupPayload {
        val p = product()
        return BackupPayload(
            settings = settings,
            counterBill = 5,
            draft = Draft(),
            products = listOf(p),
            categories = listOf(Category("c1", "Tea")),
            bills = listOf(bill(p)),
            charges = emptyList(),
            tombstones = listOf(Tombstone("gone", "MS-9", 100, 1))
        )
    }

    /* ---------------- codecs ---------------- */

    @Test
    fun csvQuotesFormulaAndKeepsLeadingZeros() {
        val rows = listOf(
            listOf(Cell.text("Name"), Cell.text("Code"), Cell.text("Stock")),
            listOf(Cell.text("=SUM(A1)"), Cell.text("00123"), Cell.number(-5))
        )
        val csv = Csv.encode(rows)
        assertTrue(csv.contains("'=SUM(A1)"))
        val back = Csv.parse(csv)
        assertEquals("'=SUM(A1)", back[1][0])
        assertEquals("00123", back[1][1])
        assertEquals("-5", back[1][2])
        assertEquals("=SUM(A1)", Csv.unguard(back[1][0]))
        assertEquals("a,\"b\"", Csv.parse("x,\"a,\"\"b\"\"\"")[0][1])
    }

    @Test
    fun xlsxRoundTripKeepsTextAndNumbers() {
        val rows = listOf(
            listOf(Cell.text("Name"), Cell.text("Code"), Cell.text("Stock")),
            listOf(Cell.text("=SUM(A1)"), Cell.text("00123"), Cell.number("-5"))
        )
        val bytes = Xlsx.encode("Products", rows)
        val back = Xlsx.parse(bytes)
        assertEquals("'=SUM(A1)", back[1][0])
        assertEquals("00123", back[1][1])
        assertEquals("-5", back[1][2])
    }

    @Test
    fun billAndProductFilesRoundTrip() {
        val p = product()
        val products = ProductTransfer.csv(listOf(p), listOf(Category("c1", "Tea")))
        val productImport = ProductTransfer.parse("csv", products, setOf("c1"))
        assertEquals(1, productImport.products.size)
        assertEquals("00123", productImport.products.single().barcodes.single())
        assertEquals(listOf("c1"), productImport.products.single().cats)

        val b = bill(p)
        for (format in listOf("json", "csv", "xlsx")) {
            val bytes = when (format) {
                "json" -> BillTransfer.json(listOf(b))
                "csv" -> BillTransfer.csv(listOf(b))
                else -> BillTransfer.xlsx(listOf(b))
            }
            val parsed = BillTransfer.parse(format, bytes)
            assertTrue(format, parsed.ok)
            val copy = parsed.items.single()
            assertEquals(b.no, copy.no)
            assertEquals(b.totalPaise, copy.totalPaise)
            assertEquals(b.payments, copy.payments)
            assertEquals("Asha", copy.customer)
            assertEquals("=SUM(A1)", copy.note)
        }
    }

    /* ---------------- backup container ---------------- */

    @Test
    fun backupRoundTripIncludesMediaAndChecksums() {
        val media = mapOf("img-a.jpg" to byteArrayOf(1, 2, 3, 4), "logo-b.png" to byteArrayOf(9, 8))
        val bytes = BackupCodec.encode(payload(), media, 4, "1.3", 1_765_000_000_000)
        val file = BackupCodec.decode(bytes)
        assertEquals(BackupCodec.FORMAT, file.manifest.format)
        assertEquals(1, file.payload.products.size)
        assertEquals(1, file.payload.bills.size)
        assertEquals("00123", file.payload.products.single().barcodes.single())
        assertEquals(media.keys, file.media.keys)
        assertArrayEquals(media.getValue("img-a.jpg"), file.media.getValue("img-a.jpg"))

        val preview = BackupCodec.preview(file, AppState())
        assertEquals(1, preview.productsNew)
        assertEquals(1, preview.billsNew)
        assertEquals(2, preview.mediaCount)
    }

    @Test
    fun corruptedPayloadIsRejected() {
        val bytes = BackupCodec.encode(payload(), emptyMap(), 4, "1.3")
        val damaged = rezip(bytes) { name, data ->
            if (name == "data.json") data.copyOf().also { it[it.size / 2] = (it[it.size / 2] + 1).toByte() }
            else data
        }
        val error = runCatching { BackupCodec.decode(damaged) }.exceptionOrNull()
        assertTrue(error is BackupException)
        assertTrue(error!!.message!!.contains("damaged", true))
    }

    @Test
    fun unsafeEntryAndEmptyFileAreRejected() {
        val unsafe = zipOf(
            mapOf(
                "manifest.json" to "{}".toByteArray(),
                "data.json" to ByteArray(0),
                "media/../escape.jpg" to byteArrayOf(1)
            )
        )
        assertTrue(runCatching { BackupCodec.decode(unsafe) }.exceptionOrNull() is BackupException)
        assertTrue(runCatching { BackupCodec.decode(ByteArray(0)) }.exceptionOrNull() is BackupException)
    }

    private fun rezip(source: ByteArray, transform: (String, ByteArray) -> ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        ZipInputStream(source.inputStream()).use { zip ->
            ZipOutputStream(out).use { target ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val body = ByteArrayOutputStream()
                    zip.copyTo(body)
                    target.putNextEntry(ZipEntry(entry.name))
                    target.write(transform(entry.name, body.toByteArray()))
                    target.closeEntry()
                }
            }
        }
        return out.toByteArray()
    }

    private fun zipOf(entries: Map<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            for ((name, body) in entries) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(body)
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    /* ---------------- restore and merge ---------------- */

    @Test
    fun replaceRestoresRecordsSettingsAndCounter() = runBlocking {
        val initial = repo.load()
        val result = repo.restore(initial, payload(), RestoreMode.REPLACE)
        assertEquals(1, result.billsAdded)
        val loaded = repo.load()
        assertTrue(loaded.setupDone)
        assertEquals("Restored Shop", loaded.store.name)
        assertEquals(1, loaded.bills.size)
        assertEquals(10_000L, loaded.bills.single().totalPaise)
        assertEquals(10_000L, loaded.bills.single().paid)
        assertEquals(1, loaded.products.size)
        assertTrue(loaded.billSeq >= Repository.FIRST_BILL)
    }

    @Test
    fun repeatedMergeDoesNotDuplicate() = runBlocking {
        val first = repo.restore(repo.load(), payload(), RestoreMode.MERGE)
        val second = repo.restore(repo.load(), payload(), RestoreMode.MERGE)
        assertEquals(1, first.billsAdded)
        assertEquals(1, first.productsAdded)
        assertEquals(0, second.billsAdded)
        assertEquals(0, second.productsAdded)
        assertEquals(1, repo.load().bills.size)
        assertEquals(1, repo.load().products.size)
    }

    @Test
    fun invalidBackupLeavesCurrentDataUntouched() = runBlocking {
        val initial = repo.load()
        val bad = payload().let { it.copy(products = listOf(product(), product(name = "Copy"))) }
        val error = runCatching { repo.restore(initial, bad, RestoreMode.REPLACE) }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
        val loaded = repo.load()
        assertEquals(0, loaded.bills.size)
        assertEquals(0, loaded.products.size)
        assertEquals("", loaded.store.name)
    }

    @Test
    fun repeatedBillAndProductImportSkipsDuplicates() = runBlocking {
        val p = product()
        val firstBill = repo.mergeBills(repo.load(), listOf(bill(p)))
        val secondBill = repo.mergeBills(repo.load(), listOf(bill(p)))
        assertEquals(1, firstBill.added)
        assertEquals(0, secondBill.added)
        assertEquals(1, repo.load().bills.size)

        val firstProduct = repo.mergeProducts(repo.load(), listOf(p), listOf(Category("c1", "Tea")))
        val secondProduct = repo.mergeProducts(repo.load(), listOf(p), listOf(Category("c1", "Tea")))
        assertEquals(1, firstProduct.added)
        assertEquals(0, secondProduct.added)
        assertEquals(1, repo.load().products.size)
    }
}
