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

    @Test fun customRegionDraftSaleRefundAndRestoreKeepPrecision() = runBlocking {
        val unit = requireNotNull(Currencies.entry("qaz", "Qz", 3))
        val fresh = repo.load()
        repo.save(fresh, fresh.copy(countryIso = "", customCountry = "Test Islands", callingCode = "999",
            currencyCode = unit.code, currencySnapshot = unit))
        val shop = repo.load()
        assertEquals("Test Islands", shop.country.name)
        assertEquals("999", shop.country.dial)
        val line = temporaryLine("Loose tea", 1500, SellUnit.KG, null, 1234, 1800)
        val stock = product().copy(currency = unit, costPaise = 567, rules = listOf(PriceRule(2000, 2300)))
        repo.save(shop, shop.copy(products = listOf(stock), cart = listOf(line),
            charges = listOf(Charge("old", "Old flat", method = "fixed", value = 400, enabled = true),
                Charge("vat", "VAT", value = 500, enabled = true),
                Charge("add", "Bag", method = "manual", enabled = true)),
            discount = Discount("pct", 1000), manualCharges = mapOf("add" to "0.009"),
            customer = Customer("Ben", "07700900123", dial = "44"), creditPaid = "1.001"))
        val draft = repo.load()
        assertEquals(1710L, draft.total)
        assertEquals(line, draft.cart.single())
        assertEquals(stock, draft.products.single())
        assertTrue(runCatching { repo.save(draft, draft.copy(currencyCode = "JPY", currencySnapshot = null)) }.isFailure)
        assertTrue(runCatching { repo.recordSale(draft, PayMethod.UPI, true) }.isFailure)
        val savedDraft = repo.backupPayload(draft)
        val restored = BackupCodec.decode(BackupCodec.encode(savedDraft, emptyMap(), 7, "1.5", 1000L)).payload
        repo.restore(draft, restored, RestoreMode.REPLACE)
        assertEquals(line, repo.load().cart.single())
        repo.recordSale(repo.load(), PayMethod.CREDIT)
        val sale = repo.load()
        val bill = sale.bills.single()
        assertEquals(unit, bill.currency)
        assertEquals("+447700900123", bill.fullPhone())
        assertEquals(1001L, bill.paid)
        assertEquals(709L, bill.outstanding)
        assertTrue(bill.items.single().isTemporary)
        assertFalse(bill.items.single().stockDeducted)
        assertNull(bill.items.single().costPaise)
        assertEquals(listOf(stock), sale.products)
        repo.save(sale, sale.copy(currencyCode = "JPY", currencySnapshot = null))
        val yen = repo.load()
        assertEquals(unit, yen.products.single().currency)
        assertTrue(runCatching { repo.addPayment(yen, bill, 709L, PayMethod.UPI) }.isFailure)
        repo.addPayment(yen, bill, 709L)
        val paid = repo.load()
        repo.addLedger(paid, paid.bills.single(), LedgerKind.REFUND, 105L, PayMethod.CASH)
        val partial = repo.load()
        val snapshot = partial.bills.single()
        assertEquals(105L, snapshot.refunded)
        assertEquals(1605L, snapshot.netSale)
        val text = ReceiptPdf.plainText(partial, snapshot)
        assertTrue(text, text.contains("Qz1.710") && text.contains("Qz0.105") && text.contains("VAT 5%"))
        assertEquals("Qz1.234/kg", ReceiptPdf.rateLabel(snapshot, snapshot.items.single()))
        val backup = BackupCodec.decode(BackupCodec.encode(repo.backupPayload(partial), emptyMap(), 7, "1.5", 2000L))
        repo.restore(partial, backup.payload, RestoreMode.REPLACE)
        val read = repo.load()
        assertEquals(snapshot, read.bills.single())
        assertEquals(stock, read.products.single())
        repo.cancelBill(read, read.bills.single(), returnStock = true)
        assertEquals(listOf(stock), repo.load().products)
        assertEquals(1710L, repo.load().bills.single().refunded)
    }

    @Test fun foreignCatalogueCannotEnterSaleEvenWithStaleCart() = runBlocking {
        val fresh = repo.load()
        val legacy = product().copy(costPaise = 2500)
        repo.save(fresh, fresh.copy(products = listOf(legacy)))
        val old = repo.load()
        repo.save(old, old.copy(currencyCode = "USD"))
        val usd = repo.load()
        assertEquals(legacy, usd.products.single())
        assertTrue(runCatching {
            repo.save(usd, usd.copy(cart = listOf(lineFrom(legacy, 1000))))
            repo.recordSale(repo.load(), PayMethod.CASH)
        }.isFailure)
        assertTrue(repo.load().bills.isEmpty())
        assertEquals(legacy, repo.load().products.single())
    }

    @Test fun transfersAndReportSeparateEvenCustomCodesWithDifferentScales() {
        val contexts = listOf(Currencies.INR, Currencies.of("JPY"), Currencies.of("EUR"),
            Currencies.of("KWD"), Currencies.entry("QAZ", "Q", 1)!!, Currencies.entry("QAZ", "Q", 3)!!)
        val products = contexts.mapIndexed { i, c -> product("p$i", code = "00$i").copy(
            pricePaise = 1234L, costPaise = 123L, mrpPaise = 2000L, currency = c,
            rules = listOf(PriceRule(2000, 2200))) }
        val bills = products.mapIndexed { i, p ->
            val line = temporaryLine("Wrapping", 1000, SellUnit.CUSTOM, "wrap", 1234)
            Bill("B-$i", "b$i", items = listOf(line), subtotalPaise = 1234,
                discountKind = "pct", discountValue = 500, discountPaise = 62, totalPaise = 1172,
                phone = "02079460018", details = SaleDetails(PayMethod.CASH, dial = "44"),
                currencyCode = p.currency.code, currencySnapshot = p.currency,
                payments = listOf(LedgerEntry("p$i", 1, LedgerKind.PAYMENT, 1172, atEpochMs = 1),
                    LedgerEntry("c$i", 2, LedgerKind.CORRECTION, 0, PayMethod.CARD, ref = "p$i", atEpochMs = 2)))
        }
        val pages = ReportPdf.pagesFor(bills, Currencies.INR)
        assertEquals(contexts, pages.map { it.currency })
        assertTrue(pages.all { it.count == 1 && it.total == 1172L && it.paid == 1172L })
        assertEquals(listOf(34, 1), ReportPdf.pagesFor(List(35) { bills.first() }, Currencies.INR).map { it.rows.size })
        for (format in listOf("csv", "xlsx", "json")) {
            val files = when (format) {
                "csv" -> BillTransfer.csv(bills) to ProductTransfer.csv(products, emptyList())
                "xlsx" -> BillTransfer.xlsx(bills) to ProductTransfer.xlsx(products, emptyList())
                else -> BillTransfer.json(bills) to ProductTransfer.json(products, emptyList())
            }
            val b = BillTransfer.parse(format, files.first)
            assertTrue(b.invalid.toString(), b.ok)
            assertEquals(format, bills, b.items)
            val p = ProductTransfer.parse(format, files.second, setOf("c1"))
            assertTrue(p.invalid.toString(), p.invalid.isEmpty())
            assertEquals(format, products, p.products)
        }
    }

    @Test fun legacyAndInconsistentMoneyMetadataAreDistinguished() {
        val legacy = TransferJson.json.decodeFromString<BackupPayload>("""{"counterBill":7,"products":[{"id":"p","name":"Pen","pricePaise":500}]}""")
        validateBackupPayload(legacy)
        assertEquals(Currencies.INR, legacy.products.single().currency)
        assertEquals(Currencies.INR, legacy.settings.currency)
        val bad = bill().copy(currencyCode = "USD", currencySnapshot = Currencies.of("USD").copy(decimals = 0))
        assertThrows(IllegalArgumentException::class.java) { validateBackupPayload(payload().copy(bills = listOf(bad))) }
        assertFalse(BillTransfer.parse("json", BillTransfer.json(listOf(bad))).ok)
        assertThrows(IllegalArgumentException::class.java) {
            validateBackupPayload(payload().copy(draft = Draft(cart = listOf(lineFrom(product(), 1000)),
                currency = Currencies.of("KWD"))))
        }
    }

    @Test fun oldZipAndMixedCurrencyAuditBackupsRemainReadable() = runBlocking {
        val data = """{"counterBill":9,"products":[{"id":"p","name":"Tea","pricePaise":2500}]}""".toByteArray()
        val digest = java.security.MessageDigest.getInstance("SHA-256").digest(data)
            .joinToString("") { "%02x".format(it) }
        val manifest = """{"format":"${BackupCodec.FORMAT}","version":1,"payloadBytes":${data.size},"payloadSha256":"$digest","productCount":1}"""
        val v1 = BackupCodec.decode(zipOf(mapOf("manifest.json" to manifest.toByteArray(), "data.json" to data)))
        assertEquals(Currencies.INR, v1.payload.products.single().currency)
        val audit = bill().copy(archived = true)
        val yen = bill().copy(id = "j", no = "J-1", currencyCode = "JPY",
            payments = listOf(bill().payments.single().copy(id = "p-yen")))
        val payload = payload().copy(bills = listOf(audit, yen),
            tombstones = listOf(Tombstone(audit.id, audit.no, audit.totalPaise, 1234L, items = audit.items)))
        val file = BackupCodec.decode(BackupCodec.encode(payload, emptyMap(), 7, "1.5"))
        val totals = BackupCodec.preview(file, repo.load()).totals
        assertEquals(2, file.manifest.version)
        assertEquals(listOf("INR", "JPY"), totals.map { it.currency.code })
        assertEquals(totals, file.manifest.totals)
        repo.restore(repo.load(), file.payload, RestoreMode.MERGE)
        assertEquals("j", repo.load().bills.single().id)
        assertEquals(audit.payments, repo.load().deletedSales.single().payments)
    }
}
