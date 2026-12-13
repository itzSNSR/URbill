package com.snsr.urbill.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import android.content.Context

/* ------------------------------------------------------------------ */
/* Entities                                                           */
/* ------------------------------------------------------------------ */

/*
 * Lists inside a row are stored as JSON text. They are never queried individually at scale:
 * a shop has hundreds, not millions, of products, so all reads are full-table and the JSON
 * keeps the schema small and the migration honest.
 */

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "price_paise") val pricePaise: Long,
    val unit: String,
    @ColumnInfo(name = "custom_unit") val customUnit: String?,
    @ColumnInfo(name = "visual_kind") val visualKind: String,
    @ColumnInfo(name = "visual_value") val visualValue: String,
    val color: String,
    @ColumnInfo(name = "cats_json") val catsJson: String,
    @ColumnInfo(name = "mrp_paise") val mrpPaise: Long?,
    @ColumnInfo(name = "cost_paise") val costPaise: Long?,
    @ColumnInfo(name = "rules_json") val rulesJson: String,
    @ColumnInfo(name = "special_pricing") val specialPricing: Boolean,
    @ColumnInfo(name = "barcodes_json") val barcodesJson: String,
    val archived: Boolean,
    @ColumnInfo(name = "track_stock") val trackStock: Boolean,
    @ColumnInfo(name = "stock_milli") val stockMilli: Long,
    @ColumnInfo(name = "low_stock_milli") val lowStockMilli: Long?,
    @ColumnInfo(name = "sort_index") val sortIndex: Int,
    @ColumnInfo(name = "currency_json") val currencyJson: String? = null
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "sort_index") val sortIndex: Int
)

@Entity(tableName = "bills", indices = [Index(value = ["no"], unique = true), Index(value = ["local_date"])])
data class BillEntity(
    @PrimaryKey val id: String,
    val no: String,
    val seq: Long,
    @ColumnInfo(name = "created_at") val createdAtMs: Long,
    @ColumnInfo(name = "local_date") val localDate: String,
    @ColumnInfo(name = "items_json") val itemsJson: String,
    @ColumnInfo(name = "subtotal_paise") val subtotalPaise: Long,
    @ColumnInfo(name = "discount_paise") val discountPaise: Long,
    @ColumnInfo(name = "discount_kind") val discountKind: String?,
    @ColumnInfo(name = "discount_value") val discountValue: Long,
    @ColumnInfo(name = "charges_json") val chargesJson: String,
    @ColumnInfo(name = "charges_paise") val chargesPaise: Long,
    @ColumnInfo(name = "total_paise") val totalPaise: Long,
    val customer: String?,
    val phone: String?,
    /** Persisted lifecycle marker. Payment state is always derived from the ledger. */
    val status: String,
    @ColumnInfo(name = "cancelled_at") val cancelledAtMs: Long?,
    @ColumnInfo(name = "cancel_reason") val cancelReason: String?,
    val demo: Boolean,
    val note: String?,
    /** Hidden from the live history list. Archiving never touches stock or the ledger. */
    @ColumnInfo(name = "details_json") val detailsJson: String? = null,
    val archived: Boolean = false,
    /**
     * ISO 4217 code this bill was priced in. NULL means a bill saved before currency support,
     * which can only have been in rupees: readers treat NULL as INR and never convert.
     */
    @ColumnInfo(name = "currency_code") val currencyCode: String? = null,
    @ColumnInfo(name = "currency_json") val currencyJson: String? = null
)

/**
 * A deletion receipt. The bill and its ledger stay available for audit.
 */
@Entity(tableName = "tombstones")
data class TombstoneEntity(
    @PrimaryKey @ColumnInfo(name = "bill_id") val billId: String,
    val no: String,
    @ColumnInfo(name = "total_paise") val totalPaise: Long,
    @ColumnInfo(name = "deleted_at") val deletedAtMs: Long,
    @ColumnInfo(name = "deleted_by") val deletedBy: String = "owner",
    val reason: String?,
    @ColumnInfo(name = "items_json") val itemsJson: String
)

@Entity(
    tableName = "ledger",
    foreignKeys = [ForeignKey(
        entity = BillEntity::class,
        parentColumns = ["id"],
        childColumns = ["bill_id"],
        onDelete = ForeignKey.RESTRICT
    )],
    indices = [Index("bill_id"), Index(value = ["bill_id", "seq"], unique = true)]
)
data class LedgerEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "bill_id") val billId: String,
    val seq: Long,
    val kind: String,
    @ColumnInfo(name = "amount_paise") val amountPaise: Long,
    val method: String,
    @ColumnInfo(name = "method_name") val methodName: String?,
    val ref: String?,
    val note: String?,
    @ColumnInfo(name = "at_epoch") val atEpochMs: Long,
    val manual: Boolean
)

@Entity(tableName = "charges")
data class ChargeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val kind: String,
    val method: String,
    val value: Long,
    val enabled: Boolean,
    @ColumnInfo(name = "reg_name") val regName: String,
    @ColumnInfo(name = "reg_number") val regNumber: String,
    @ColumnInfo(name = "show_reg") val showRegOnReceipt: Boolean,
    @ColumnInfo(name = "sort_index") val sortIndex: Int,
    @ColumnInfo(name = "currency_json") val currencyJson: String? = null
)

/** Small key/value store for counters and one-time migration claims. */
@Entity(tableName = "meta")
data class MetaEntity(
    @PrimaryKey val key: String,
    val value: String
)

/* ------------------------------------------------------------------ */
/* DAO                                                                */
/* ------------------------------------------------------------------ */

@Dao
interface UrbillDao {

    /* products */
    @Query("SELECT * FROM products ORDER BY sort_index, name")
    suspend fun products(): List<ProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putProduct(product: ProductEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putProducts(products: List<ProductEntity>)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProduct(id: String)

    @Query("DELETE FROM products")
    suspend fun clearProducts()

    /* categories */
    @Query("SELECT * FROM categories ORDER BY sort_index, name")
    suspend fun categories(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putCategory(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putCategories(categories: List<CategoryEntity>)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategory(id: String)

    @Query("DELETE FROM categories")
    suspend fun clearCategories()

    /* bills */
    @Query("SELECT * FROM bills ORDER BY seq DESC")
    suspend fun bills(): List<BillEntity>

    @Query("SELECT * FROM bills WHERE id = :id")
    suspend fun bill(id: String): BillEntity?

    @Query("SELECT * FROM bills WHERE demo = :demo ORDER BY seq DESC")
    suspend fun billsByDemo(demo: Boolean): List<BillEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBill(bill: BillEntity)

    @Update
    suspend fun updateBill(bill: BillEntity)

    @Query("DELETE FROM bills WHERE id = :id")
    suspend fun deleteBill(id: String)

    @Query("DELETE FROM bills WHERE demo = 1")
    suspend fun deleteDemoBills()

    /* ledger */
    @Query("SELECT * FROM ledger ORDER BY bill_id, seq")
    suspend fun ledger(): List<LedgerEntity>

    @Query("SELECT * FROM ledger WHERE bill_id = :billId ORDER BY seq")
    suspend fun ledgerFor(billId: String): List<LedgerEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLedger(entry: LedgerEntity)

    @Query("SELECT COALESCE(MAX(seq), 0) FROM ledger WHERE bill_id = :billId")
    suspend fun maxLedgerSeq(billId: String): Long

    @Query("DELETE FROM ledger WHERE bill_id = :billId")
    suspend fun deleteLedgerFor(billId: String)

    /* charges */
    @Query("SELECT * FROM charges ORDER BY sort_index")
    suspend fun charges(): List<ChargeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putCharges(charges: List<ChargeEntity>)

    @Query("DELETE FROM charges WHERE id = :id")
    suspend fun deleteCharge(id: String)

    @Query("DELETE FROM charges")
    suspend fun clearCharges()

    /* meta */
    @Query("SELECT value FROM meta WHERE `key` = :key")
    suspend fun meta(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putMeta(entry: MetaEntity)

    @Query("DELETE FROM meta WHERE `key` = :key")
    suspend fun removeMeta(key: String)

    /** Atomic counter: returns the next value to use, inside the caller's transaction. */
    @Transaction
    suspend fun nextCounter(key: String, startAt: Long = 1L): Long {
        val current = meta(key)?.toLong() ?: startAt
        check(current >= startAt)
        putMeta(MetaEntity(key, (Math.incrementExact(current)).toString()))
        return current
    }

    /* Whole-store replacement for validated imports. */
    @Transaction
    suspend fun replaceAll(
        products: List<ProductEntity>,
        categories: List<CategoryEntity>,
        bills: List<BillEntity>,
        ledger: List<LedgerEntity>,
        charges: List<ChargeEntity>
    ) {
        clearProducts(); clearCategories(); clearLedger(); clearBills(); clearCharges()
        putProducts(products)
        putCategories(categories)
        putBills(bills)
        putLedger(ledger)
        putCharges(charges)
    }

    @Query("DELETE FROM ledger")
    suspend fun clearLedger()

    @Query("DELETE FROM bills")
    suspend fun clearBills()

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun putBills(bills: List<BillEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun putLedger(ledger: List<LedgerEntity>)

    @Query("UPDATE bills SET status = :status, cancelled_at = :cancelledAt, cancel_reason = :reason WHERE id = :id")
    suspend fun setBillStatus(id: String, status: String, cancelledAt: Long?, reason: String?)

    @Query("UPDATE bills SET archived = :archived WHERE id = :id")
    suspend fun setBillArchived(id: String, archived: Boolean)

    /* tombstones: a permanent delete leaves a receipt behind so numbers are never reused */
    @Query("SELECT * FROM tombstones ORDER BY deleted_at DESC")
    suspend fun tombstones(): List<TombstoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putTombstone(tombstone: TombstoneEntity)

    @Query("DELETE FROM tombstones")
    suspend fun clearTombstones()

}

/* ------------------------------------------------------------------ */
/* Database                                                           */
/* ------------------------------------------------------------------ */

@Database(
    entities = [
        ProductEntity::class,
        CategoryEntity::class,
        BillEntity::class,
        LedgerEntity::class,
        ChargeEntity::class,
        MetaEntity::class,
        TombstoneEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class UrbillDatabase : RoomDatabase() {
    abstract fun dao(): UrbillDao

    companion object {
        private const val NAME = "urbill.db"

        /**
         * v1 -> v2: adds `bills.archived` (default 0) and the tombstone table.
         *
         * Additive only, so every existing row keeps its bytes. Re-running the migration on a
         * database that already has the column cannot happen (Room stamps the version), but the
         * statements themselves are written to be safe: `ADD COLUMN` on an existing column would
         * throw, so the guard is the schema version, not the SQL.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE bills ADD COLUMN archived INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS tombstones (" +
                        "bill_id TEXT NOT NULL PRIMARY KEY, " +
                        "no TEXT NOT NULL, " +
                        "total_paise INTEGER NOT NULL, " +
                        "deleted_at INTEGER NOT NULL, " +
                        "deleted_by TEXT NOT NULL, " +
                        "reason TEXT, " +
                        "items_json TEXT NOT NULL)"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE bills ADD COLUMN details_json TEXT")
                db.execSQL("DROP INDEX IF EXISTS index_bills_no")
                db.execSQL("CREATE UNIQUE INDEX index_bills_no ON bills(no)")
            }
        }

        /**
         * v3 -> v4: adds `bills.currency_code`.
         *
         * Every existing bill was priced in rupees, so the column is filled with 'INR' rather than
         * left NULL. Readers treat NULL as INR too, so even a bill whose backfill was interrupted
         * still prints its original money. Nothing is converted and no amount column changes.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE bills ADD COLUMN currency_code TEXT")
                db.execSQL("ALTER TABLE bills ADD COLUMN currency_json TEXT")
                db.execSQL("ALTER TABLE products ADD COLUMN currency_json TEXT")
                db.execSQL("ALTER TABLE charges ADD COLUMN currency_json TEXT")
                db.execSQL("UPDATE bills SET currency_code = 'INR' WHERE currency_code IS NULL")
            }
        }

        @Volatile private var instance: UrbillDatabase? = null

        fun get(context: Context): UrbillDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context.applicationContext, UrbillDatabase::class.java, NAME)
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    // No destructive fallback: user records are never silently dropped.
                    .build()
                    .also { instance = it }
            }
    }
}
