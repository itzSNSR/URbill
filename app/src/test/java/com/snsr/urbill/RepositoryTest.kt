package com.snsr.urbill

import android.content.Context
import org.json.JSONObject
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.snsr.urbill.data.*
import com.snsr.urbill.model.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class RepositoryTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private fun database() = Room.databaseBuilder(context, UrbillDatabase::class.java, "integration.db").build()

    private inline fun UrbillDatabase.withDatabase(block: (UrbillDatabase) -> Unit) {
        try { block(this) } finally { close() }
    }

    /**
     * Every test starts from an empty shop.
     *
     * `UrbillDatabase` and the DataStore are process-wide singletons, so a test that ran earlier
     * can leave a setup-done shop behind. `Repository` then restores that state instead of
     * starting fresh, and the assertions below see another test's products and bills. The wipe
     * clears the shared database, the queued settings blob and the legacy JSON file, and runs on
     * the IO dispatcher because Room refuses `clearAllTables()` from the main thread.
     */
    @Before
    fun clearAppStorage() {
        runBlocking(Dispatchers.IO) {
            UrbillDatabase.get(context).clearAllTables()
            AppPreferences(context).putString(AppPreferences.Keys.settings, null)
            java.io.File(context.filesDir, "urbill_state.json").delete()
        }
    }

    @Test fun viewModelSerializesRapidEditsAndCheckout() {
        val store = com.snsr.urbill.state.AppStore(ApplicationProvider.getApplicationContext())
        fun waitForStore() {
            val main = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
            val deadline = System.nanoTime() + 15_000_000_000L
            while ((store.loading || store.saving) && System.nanoTime() < deadline) {
                main.idle()
                Thread.sleep(10)
            }
            assertNull(store.storageError)
            assertFalse(store.loading || store.saving)
        }
        waitForStore()
        store.finishSetup("Shop", "", "", "", null)
        store.startRealBilling(false, false)
        waitForStore()
        val p = Product("a", "Rice", 1234, trackStock = true)
        store.saveProduct(p)
        store.addToCart(p)
        store.addToCart(p)
        store.set { it.copy(cashReceived = "30.00", language = "ml") }
        store.complete(PayMethod.CASH)
        store.complete(PayMethod.CASH)
        waitForStore()
        val bill = store.state.bills.single()
        assertEquals(2468L, bill.paid)
        assertEquals(3000L, bill.details?.receivedPaise)
        assertEquals(-2000L, store.state.products.single().stockMilli)
        store.reload()
        waitForStore()
        assertEquals(bill, store.state.bills.single())
        assertEquals("ml", store.state.language)
        assertTrue(store.state.cart.isEmpty())
    }

    @Test fun migrationAndRecovery() = runBlocking {
        val file = LegacyReader.file(context.filesDir)
        file.writeText("broken")
        database().withDatabase { db ->
            val repo = Repository(context, db)
            assertTrue(runCatching { repo.load() }.isFailure)
            assertNull(db.dao().meta("storage.initialized"))
            assertEquals("broken", file.readText())
            file.writeText(legacyFixture)
            val state = repo.load()
            assertEquals("list", state.layout)
            assertTrue(state.barcode.enabled)
            assertEquals("store_logo.png", state.store.logoPath)
            assertEquals(625L, state.bills.single().outstanding)
            assertEquals(2052L, state.billSeq)
            assertEquals(1592L, state.total)
            assertTrue(context.filesDir.listFiles()!!.any { it.name.startsWith("urbill_state_recovery_") && it.readText() == legacyFixture })
            assertEquals(legacyFixture, file.readText())
            repo.clearDemo(state)
        }
        database().withDatabase { db ->
            val restored = Repository(context, db).load()
            assertEquals(1, restored.bills.size)
            assertEquals(1, restored.cart.size)
            assertEquals(1, db.dao().ledger().size)
            assertEquals("empty", restored.categories.last().id)
            assertFalse(restored.sampleMode)
        }
    }

    @Test fun checkoutRestartAndLedger() = runBlocking {
        val p = Product("p", "Tea", 1000, trackStock = true, stockMilli = 500)
        val other = Product("other", "Cake", 1000, stockMilli = 4000)
        database().withDatabase { db ->
            val repo = Repository(context, db)
            val fresh = repo.load()
            assertFalse(fresh.setupDone)
            assertTrue(fresh.products.isEmpty() && fresh.bills.isEmpty())
            repo.save(fresh, fresh.copy(products = listOf(p, other), setupDone = true,
                cart = listOf(lineFrom(p, 1000), lineFrom(other, 1000)), customer = Customer("A"),
                discount = Discount("pct", 500), creditPaid = "4.25", layout = "list"))
        }
        database().withDatabase { db ->
            val repo = Repository(context, db)
            val draft = repo.load()
            assertEquals("list", draft.layout)
            assertEquals(1900L, draft.total)
            repo.recordSale(draft, PayMethod.CREDIT)
            assertTrue(runCatching { repo.recordSale(draft, PayMethod.CREDIT) }.isFailure)
        }
        database().withDatabase { db ->
            val repo = Repository(context, db)
            val sold = repo.load()
            val bill = sold.bills.single()
            assertEquals(1050L, sold.billSeq)
            assertTrue(sold.cart.isEmpty() && sold.discount == null && sold.creditPaid.isBlank())
            assertEquals(-500L, sold.products.first().stockMilli)
            assertEquals(4000L, sold.products.last().stockMilli)
            assertEquals(1475L, bill.outstanding)
            assertEquals(BillStatus.PARTIAL, bill.status)
            assertTrue(runCatching { repo.addPayment(sold, bill, 1476) }.isFailure)
            repo.addPayment(sold, bill, 100)
            assertTrue(runCatching { repo.addPayment(sold, bill, 100) }.isFailure)
            val partial = repo.load()
            repo.addPayment(partial, partial.bills.single(), 1375)
            val settled = repo.load()
            assertEquals(BillStatus.PAID, settled.bills.single().status)
            assertEquals(1900L, settled.bills.single().paid)
            repo.archive(settled, settled.bills.single(), true)
            val archived = repo.load()
            assertTrue(archived.bills.single().liveSale)
            repo.cancelBill(archived, archived.bills.single())
            val cancelled = repo.load()
            repo.cancelBill(cancelled, cancelled.bills.single())
            val retry = repo.load()
            assertEquals(500L, retry.products.first().stockMilli)
            assertEquals(0L, retry.bills.single().paid)
            assertEquals(4, retry.bills.single().payments.size)
            repo.deleteArchived(retry, retry.bills)
            val deleted = repo.load()
            assertTrue(deleted.bills.isEmpty())
            assertEquals(1050L, deleted.billSeq)
            assertEquals(4, db.dao().ledger().size)
            assertEquals("MS-1049", db.dao().tombstones().single().no)
        }
    }

    @Test fun transactionRollsBackOnDatabaseFailure() = runBlocking {
        database().withDatabase { db ->
            val repo = Repository(context, db)
            val p = Product("p", "Tea", 1000, trackStock = true)
            val state = repo.load()
            repo.save(state, state.copy(products = listOf(p), cart = listOf(lineFrom(p, 1000))))
            val draft = repo.load()
            db.openHelper.writableDatabase.execSQL(
                "CREATE TRIGGER stop_payment BEFORE INSERT ON ledger BEGIN SELECT RAISE(ABORT, 'test rollback'); END")
            assertTrue(runCatching { repo.recordSale(draft, PayMethod.CASH) }.isFailure)
            assertEquals(draft, repo.load())
            db.openHelper.writableDatabase.execSQL("DROP TRIGGER stop_payment")
            repo.recordSale(draft, PayMethod.CASH)
            assertEquals("MS-1049", repo.load().bills.single().no)
        }
    }

    @Test fun exportedSchemasUpgradeWithExistingBills() = runBlocking {
        // Every exported schema must reach the live version, so v1 and v2 users still upgrade.
        for (version in 1..3) {
            val name = "upgrade-$version.db"
            val schema = context.assets.open("com.snsr.urbill.data.UrbillDatabase/$version.json")
                .bufferedReader().use { JSONObject(it.readText()) }.getJSONObject("database")
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { sql ->
                val entities = schema.getJSONArray("entities")
                for (i in 0 until entities.length()) {
                    val table = entities.getJSONObject(i)
                    fun create(statement: String) = sql.execSQL(statement.replace(
                        "\$" + "{TABLE_NAME}", table.getString("tableName")))
                    create(table.getString("createSql"))
                    val indices = table.optJSONArray("indices") ?: continue
                    for (j in 0 until indices.length()) create(indices.getJSONObject(j).getString("createSql"))
                }
                val extra = if (version >= 2) ", archived" else ""
                val flag = if (version >= 2) ", 1" else ""
                sql.execSQL("INSERT INTO bills (id,no,seq,created_at,local_date,items_json,subtotal_paise," +
                    "discount_paise,discount_value,charges_json,charges_paise,total_paise,status,demo$extra) " +
                    "VALUES ('a','OR-2000',1,1234,'1970-01-01','[]',100,0,0,'[]',0,100,'UNPAID',0$flag)")
                sql.version = version
            }
            Room.databaseBuilder(context, UrbillDatabase::class.java, name)
                .addMigrations(
                    UrbillDatabase.MIGRATION_1_2,
                    UrbillDatabase.MIGRATION_2_3,
                    UrbillDatabase.MIGRATION_3_4
                )
                .build().withDatabase { db ->
                    val restored = Repository(context, db).load()
                    assertEquals(2001L, restored.billSeq)
                    assertEquals(version >= 2, restored.bills.single().archived)
                    assertEquals(100L, restored.bills.single().outstanding)
                    // Every bill that predates currency support is a rupee bill, never relabelled.
                    assertEquals("INR", restored.bills.single().currencyCode)
                }
        }
    }

    @Test fun paymentTransitionsCorrectionsAndRefundBounds() = runBlocking {
        val p = Product("p", "Tea", 10000, trackStock = true, stockMilli = 5000)
        database().withDatabase { db ->
            val repo = Repository(context, db)
            val fresh = repo.load()
            repo.save(fresh, fresh.copy(products = listOf(p), setupDone = true,
                cart = listOf(lineFrom(p, 2000))))
            repo.recordSale(repo.load(), PayMethod.CREDIT)

            var state = repo.load()
            var bill = state.bills.single()
            assertEquals(BillStatus.UNPAID, bill.status)
            assertEquals(20000L, bill.outstanding)
            assertTrue(runCatching { repo.addPayment(state, bill, 20001) }.isFailure)

            repo.addPayment(state, bill, 5000, PayMethod.UPI)
            // The same stale snapshot cannot be replayed; the ledger equality check stops it.
            assertTrue(runCatching { repo.addPayment(state, bill, 5000, PayMethod.UPI) }.isFailure)
            state = repo.load()
            bill = state.bills.single()
            assertEquals(BillStatus.PARTIAL, bill.status)
            assertEquals(15000L, bill.outstanding)
            assertEquals(5000L, bill.paid)
            assertEquals(PayMethod.UPI, bill.settledMethod)
            assertEquals(PayMethod.CREDIT, bill.method)

            // A correction reattributes the method and keeps the amount and totals untouched.
            val paymentId = bill.payments.single().id
            repo.correctPayment(state, bill, paymentId, PayMethod.CARD)
            state = repo.load()
            bill = state.bills.single()
            assertEquals(PayMethod.CARD, bill.settledMethod)
            assertEquals(PayMethod.CREDIT, bill.method)
            assertEquals(5000L, bill.paid)
            assertEquals(15000L, bill.outstanding)
            assertEquals(2, bill.payments.size)
            assertEquals(LedgerKind.CORRECTION, bill.payments.last().kind)
            assertEquals(0L, bill.payments.last().amountPaise)
            assertEquals(paymentId, bill.payments.last().ref)
            assertTrue(runCatching { repo.correctPayment(state, bill, paymentId, PayMethod.CARD) }.isFailure)

            repo.addPayment(state, bill, 15000, PayMethod.CASH)
            state = repo.load()
            bill = state.bills.single()
            assertEquals(BillStatus.PAID, bill.status)
            assertEquals(0L, bill.outstanding)

            repo.addLedger(state, bill, LedgerKind.REFUND, 4000, PayMethod.CARD)
            state = repo.load()
            bill = state.bills.single()
            assertEquals(16000L, bill.paid)
            assertEquals(4000L, bill.refunded)
            assertEquals(16000L, bill.netSale)
            assertEquals(BillStatus.PAID, bill.status)
            assertTrue(runCatching { repo.addLedger(state, bill, LedgerKind.REFUND, 16001, PayMethod.CARD) }.isFailure)

            repo.addLedger(state, bill, LedgerKind.REFUND, 16000, PayMethod.CARD)
            state = repo.load()
            bill = state.bills.single()
            assertEquals(BillStatus.REFUNDED, bill.status)
            assertEquals(0L, bill.paid)
            assertEquals(0L, bill.netSale)
            assertEquals(5, bill.payments.size)
            assertTrue(runCatching { repo.addLedger(state, bill, LedgerKind.REFUND, 1, PayMethod.CASH) }.isFailure)
            assertTrue(runCatching { repo.correctPayment(state, bill, paymentId, PayMethod.CASH) }.isFailure)
            assertEquals(5, db.dao().ledger().size)
        }
    }

    @Test fun cancellationChoosesStockAndRepeatsSafely() = runBlocking {
        val p = Product("p", "Tea", 10000, trackStock = true, stockMilli = 5000)
        database().withDatabase { db ->
            val repo = Repository(context, db)
            val fresh = repo.load()
            repo.save(fresh, fresh.copy(products = listOf(p), setupDone = true,
                cart = listOf(lineFrom(p, 2000))))
            repo.recordSale(repo.load(), PayMethod.CASH)

            var state = repo.load()
            var bill = state.bills.single()
            assertEquals(BillStatus.PAID, bill.status)
            assertEquals(3000L, state.products.single().stockMilli)

            // Goods were not returned: the paid amount is refunded, stock stays deducted.
            repo.cancelBill(state, bill, returnStock = false)
            state = repo.load()
            bill = state.bills.single()
            assertEquals(BillStatus.CANCELLED, bill.status)
            assertEquals(0L, bill.paid)
            assertEquals(20000L, bill.refunded)
            assertEquals(3000L, state.products.single().stockMilli)
            assertEquals(2, bill.payments.size)

            // Repeating the confirmation must not refund again or change stock.
            repo.cancelBill(state, bill, returnStock = true)
            state = repo.load()
            bill = state.bills.single()
            assertEquals(2, bill.payments.size)
            assertEquals(0L, bill.paid)
            assertEquals(3000L, state.products.single().stockMilli)

            // A new paid bill cancelled with confirmed goods return puts the stock back.
            repo.save(state, state.copy(cart = listOf(lineFrom(state.products.single(), 2000))))
            repo.recordSale(repo.load(), PayMethod.CASH)
            state = repo.load()
            assertEquals(1000L, state.products.single().stockMilli)
            bill = state.bills.first { it.status == BillStatus.PAID }
            repo.cancelBill(state, bill, returnStock = true)
            state = repo.load()
            assertEquals(3000L, state.products.single().stockMilli)
            assertEquals(BillStatus.CANCELLED, state.bills.first { it.no == bill.no }.status)
        }
    }

    @Test fun bulkArchiveKeepsRecordsAndCanBeUndone() = runBlocking {
        val p = Product("p", "Tea", 1000)
        database().withDatabase { db ->
            val repo = Repository(context, db)
            val fresh = repo.load()
            repo.save(fresh, fresh.copy(products = listOf(p), setupDone = true,
                cart = listOf(lineFrom(p, 1000))))
            repo.recordSale(repo.load(), PayMethod.CASH)
            var state = repo.load()
            repo.archiveAll(state, state.bills, true)
            state = repo.load()
            assertTrue(state.bills.single().archived)
            assertEquals(1000L, state.bills.single().paid)
            assertEquals(1, db.dao().ledger().size)
            repo.archiveAll(state, state.bills, false)
            state = repo.load()
            assertFalse(state.bills.single().archived)
            assertEquals(1000L, state.bills.single().paid)
        }
    }

    @Test fun demoAndLiveDataStaySeparate() = runBlocking {
        database().withDatabase { db ->
            val repo = Repository(context, db)
            repo.finishSetup(repo.load(), true, true)
            val demo = repo.load()
            assertTrue(demo.bills.isNotEmpty())
            assertTrue(demo.sales.isEmpty())
            val real = Product("real", "Cake", 750)
            val cart = listOf(lineFrom(real, 1000))
            assertTrue(runCatching {
                repo.save(demo, demo.copy(products = demo.products + real,
                    cart = cart + lineFrom(demo.products.first(), 1000)))
            }.isFailure)
            repo.save(demo, demo.copy(products = demo.products + real, cart = cart,
                charges = listOf(Charge("tax", "Tax", value = 500, enabled = true)),
                excludedCharges = setOf("tax")))
            val draft = repo.load()
            assertEquals(750L, draft.total)
            repo.recordSale(draft, PayMethod.CASH)
            repo.clearDemo(repo.load())
            val live = repo.load()
            assertEquals(listOf(real), live.products)
            assertFalse(live.bills.single().demo)
            assertTrue(live.excludedCharges.isEmpty())
            val bill = live.bills.single()
            assertTrue(runCatching { repo.addLedger(live, bill, LedgerKind.REFUND, 751L, PayMethod.CASH) }.isFailure)
            repo.addLedger(live, bill, LedgerKind.REFUND, 250L, PayMethod.CASH)
            val refunded = repo.load().bills.single()
            assertEquals(500L, refunded.netSale)
            assertEquals(0L, refunded.outstanding)
            assertEquals(500L, refunded.paid)
        }
    }
}
