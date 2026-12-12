package id.catatan.keuangan.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

/**
 * Migrasi 1 → 2 (code 6, AMAN — tanpa hapus data):
 * - tambah kolom parentId di categories (sub-kategori Opsi B);
 * - ganti warna ungu seed: kategori Tagihan #7C5CBF → #0F766E (P0-1);
 * - preset tagihan ungu #7C3AED → warna pengganti per brand (P0-1);
 * - preset disney-hotstar → disney-plus (Disney+ sejak 9 Okt 2025);
 * - kategori 2 "Transport & Bensin" → "Bensin", anak dari Motor (23);
 * - sisipkan kategori bawaan baru Motor (23) + Oli (24) + Servis (25) +
 *   Pajak & STNK (26) + Parkir & Tol (27) + Perawatan Diri (28) bila
 *   id-nya masih kosong (INSERT OR IGNORE — kategori buatan pengguna
 *   yang kebetulan memakai id itu tidak tertimpa; backfill Kotlin di
 *   Repository.ensureSeeded melengkapi sisanya).
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE categories ADD COLUMN parentId INTEGER")
        db.execSQL("UPDATE categories SET color = '#0F766E' WHERE id = 5 AND color = '#7C5CBF'")
        db.execSQL("UPDATE bills SET color = '#1D4ED8' WHERE presetKey = 'biznet' AND color = '#7C3AED'")
        db.execSQL("UPDATE bills SET color = '#BE185D' WHERE presetKey = 'myrepublic' AND color = '#7C3AED'")
        db.execSQL("UPDATE bills SET color = '#0EA5E9' WHERE presetKey = 'vidio' AND color = '#7C3AED'")
        db.execSQL("UPDATE bills SET color = '#00C4CC' WHERE presetKey = 'canva' AND color = '#7C3AED'")
        db.execSQL("UPDATE bills SET presetKey = 'disney-plus' WHERE presetKey = 'disney-hotstar'")

        // Allocate a free ID when a legacy custom category already occupies a seed ID.
        // Do not let INSERT OR IGNORE silently skip the parent or create orphaned children.
        db.execSQL(
            "INSERT OR IGNORE INTO categories (id, name, kind, icon, color, isCustom, createdAt, parentId) " +
                "SELECT CASE WHEN NOT EXISTS (SELECT 1 FROM categories WHERE id = 23) THEN 23 " +
                "ELSE COALESCE((SELECT MAX(id) FROM categories), 28) + 1 END, " +
                "'Motor', 'keluar', 'bike', '#1D4ED8', 0, 0, NULL " +
                "WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Motor' AND kind = 'keluar')"
        )

        fun insertBuiltinChild(preferredId: Long, name: String, icon: String, color: String, belongsToMotor: Boolean = true) {
            val parentSql = if (belongsToMotor) {
                "(SELECT id FROM categories WHERE name = 'Motor' AND kind = 'keluar' LIMIT 1)"
            } else {
                "NULL"
            }
            db.execSQL(
                "INSERT OR IGNORE INTO categories (id, name, kind, icon, color, isCustom, createdAt, parentId) " +
                    "SELECT CASE WHEN NOT EXISTS (SELECT 1 FROM categories WHERE id = $preferredId) THEN $preferredId " +
                    "ELSE COALESCE((SELECT MAX(id) FROM categories), 28) + 1 END, " +
                    "'$name', 'keluar', '$icon', '$color', 0, 0, $parentSql " +
                    "WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = '$name' AND kind = 'keluar')"
            )
        }

        insertBuiltinChild(24L, "Oli", "oil-barrel", "#92400E")
        insertBuiltinChild(25L, "Servis", "wrench", "#6B5B45")
        insertBuiltinChild(26L, "Pajak & STNK", "description", "#0E7490")
        insertBuiltinChild(27L, "Parkir & Tol", "local-parking", "#365314")
        insertBuiltinChild(28L, "Perawatan Diri", "spa", "#DB2777", belongsToMotor = false)

        val motorIdSql = "(SELECT id FROM categories WHERE name = 'Motor' AND kind = 'keluar' LIMIT 1)"
        db.execSQL(
            "UPDATE categories SET name = 'Bensin', parentId = $motorIdSql " +
                "WHERE id = 2 AND name = 'Transport & Bensin'"
        )
        db.execSQL(
            "UPDATE categories SET parentId = $motorIdSql " +
                "WHERE id = 2 AND name = 'Bensin' AND parentId IS NULL"
        )
        // Repair rows produced by older builds where a conflicting seed ID left children orphaned.
        db.execSQL(
            "UPDATE categories SET parentId = $motorIdSql " +
                "WHERE name IN ('Oli', 'Servis', 'Pajak & STNK', 'Parkir & Tol') " +
                "AND kind = 'keluar' AND isCustom = 0 AND parentId IS NULL"
        )
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `restore_journal` (" +
                "`id` INTEGER NOT NULL, " +
                "`mode` TEXT NOT NULL, " +
                "`bersamaActive` INTEGER NOT NULL, " +
                "`activeSpace` TEXT NOT NULL, " +
                "`loggedInProfileId` INTEGER, " +
                "`portfolioName` TEXT NOT NULL, " +
                "`lastActiveAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))"
        )
    }
}

// Uang selalu Long integer Rupiah. Jangan float.

@Entity(tableName = "profiles")
data class Profile(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val role: String, // suami | istri
    val email: String? = null,
    val passwordHash: String? = null, // PBKDF2-HMAC-SHA256 + salt; legacy salted SHA-256 auto-upgrades. Format "salt:hash".
    val pinHash: String? = null, // Same credential format and backward-compatible upgrade path.
    val color: String = "#0B5D43",
    val space: String = "pribadi",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "wallets")
data class Wallet(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nickname: String,
    val bankKey: String,
    val bankName: String,
    val owner: String, // suami | istri | bersama
    val space: String, // bersama | pribadi_suami | pribadi_istri
    val balance: Long = 0,
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey val id: Long,
    val name: String,
    val kind: String, // masuk | keluar
    val icon: String,
    val color: String,
    val isCustom: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    /** Induk sub-kategori (null = kategori tingkat atas). Code 6: Motor (23) membawahi Bensin (2), Oli (24), Servis (25), Pajak & STNK (26), Parkir & Tol (27). */
    val parentId: Long? = null
)

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String, // masuk | keluar
    val amount: Long,
    val date: String, // YYYY-MM-DD
    val categoryId: Long,
    val walletId: Long,
    val note: String = "",
    val priceItemName: String? = null,
    val priceItemQuantity: Int? = null,
    val priceItemUnitPrice: Long? = null,
    val priceItemVariant: String? = null,
    val priceItemSource: String? = null, // struk | manual
    val enteredBy: String, // suami | istri
    val space: String, // bersama | pribadi_suami | pribadi_istri
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "transfers")
data class Transfer(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String, // tarik_tunai | setor_tunai | topup | pindah
    val amount: Long,
    val date: String,
    val fromWalletId: Long,
    val toWalletId: Long,
    val note: String = "",
    val enteredBy: String,
    val space: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "budgets")
data class Budget(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    val month: String, // YYYY-MM
    val limitAmount: Long,
    val owner: String, // suami | istri | bersama
    val rollover: Boolean = true,
    val space: String
)

@Entity(tableName = "bills")
data class Bill(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val amount: Long,
    val dueDay: Int,
    val space: String,
    val categoryId: Long? = null,
    val color: String = "#78716C",
    val icon: String = "receipt",
    val isSubscription: Boolean = false,
    val presetKey: String = "lainnya",
    val reminderDays: Int = 3,
    val walletId: Long? = null,
    val active: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "bill_payments", primaryKeys = ["billId", "month"])
data class BillPayment(
    val billId: Long,
    val month: String, // YYYY-MM
    val paidAt: Long = System.currentTimeMillis(),
    val transactionId: Long? = null
)

@Entity(tableName = "debts")
data class Debt(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String, // utang | piutang
    val personName: String,
    val amount: Long,
    val paidAmount: Long = 0,
    val dueDate: String? = null,
    val note: String = "",
    val space: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "debt_payments")
data class DebtPayment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val debtId: Long,
    val amount: Long,
    val date: String,
    val transactionId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "wishes")
data class Wish(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String = "star",
    val color: String = "#14532D",
    val targetAmount: Long,
    val deadline: String? = null,
    val owner: String,
    val space: String,
    val achieved: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "wish_deposits")
data class WishDeposit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val wishId: Long,
    val walletId: Long,
    val amount: Long,
    val date: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "price_entries")
data class PriceEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemKey: String, // nama lowercase + "|" + variant
    val itemName: String,
    val variant: String? = null,
    val quantity: Int = 1,
    val unitPrice: Long,
    val date: String,
    val source: String, // struk | manual
    val space: String,
    val enteredBy: String,
    val transactionId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

// ---------------------------------------------------------------------------
// DAO
// ---------------------------------------------------------------------------

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles ORDER BY id") fun allFlow(): Flow<List<Profile>>
    @Query("SELECT * FROM profiles ORDER BY id") suspend fun all(): List<Profile>
    @Query("SELECT * FROM profiles WHERE id = :id") suspend fun byId(id: Long): Profile?
    @Query("SELECT * FROM profiles WHERE email = :email LIMIT 1") suspend fun byEmail(email: String): Profile?
    @Insert suspend fun insert(p: Profile): Long
    @Update suspend fun update(p: Profile)
    @Query("DELETE FROM profiles WHERE id = :id") suspend fun deleteById(id: Long)
    @Query("DELETE FROM profiles") suspend fun deleteAll()
}

@Dao
interface WalletDao {
    @Query("SELECT * FROM wallets WHERE archived = 0 ORDER BY id") fun allFlow(): Flow<List<Wallet>>
    @Query("SELECT * FROM wallets ORDER BY id") suspend fun all(): List<Wallet>
    @Query("SELECT * FROM wallets WHERE id = :id") suspend fun byId(id: Long): Wallet?
    @Query("SELECT * FROM wallets WHERE space = :space AND archived = 0 ORDER BY id") suspend fun bySpace(space: String): List<Wallet>
    @Insert suspend fun insert(w: Wallet): Long
    @Update suspend fun update(w: Wallet)
    /**
     * Pemasukan saldo atomik. Menolak nilai <= 0, saldo awal negatif, dan overflow Long.
     * Rupiah disimpan sebagai integer 64-bit; SQLite tidak boleh mengubahnya menjadi REAL.
     */
    @Query(
        "UPDATE wallets SET balance = balance + :amount " +
            "WHERE id = :id AND :amount > 0 AND balance >= 0 " +
            "AND balance <= 9223372036854775807 - :amount"
    )
    suspend fun increaseBalanceIfSafe(id: Long, amount: Long): Int

    /** Penarikan atomik: saldo tidak boleh menjadi negatif. */
    @Query("UPDATE wallets SET balance = balance - :amount WHERE id = :id AND :amount > 0 AND balance >= :amount") suspend fun withdrawIfEnough(id: Long, amount: Long): Int
    @Query("DELETE FROM wallets") suspend fun deleteAll()
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY id") fun allFlow(): Flow<List<Category>>
    @Query("SELECT * FROM categories ORDER BY id") suspend fun all(): List<Category>
    @Query("SELECT * FROM categories WHERE id = :id") suspend fun byId(id: Long): Category?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insert(c: Category)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(list: List<Category>)
    @Update suspend fun update(c: Category)
    @Query("SELECT COALESCE(MAX(id),0) FROM categories") suspend fun maxId(): Long
    @Query("DELETE FROM categories WHERE id = :id") suspend fun deleteById(id: Long)
    @Query("SELECT COUNT(*) FROM transactions WHERE categoryId = :id") suspend fun countTransactions(id: Long): Long
    @Query("SELECT COUNT(*) FROM budgets WHERE categoryId = :id") suspend fun countBudgets(id: Long): Long
    @Query("SELECT COUNT(*) FROM bills WHERE categoryId = :id") suspend fun countBills(id: Long): Long
    @Query("SELECT COUNT(*) FROM categories WHERE parentId = :id") suspend fun countChildren(id: Long): Long
    @Query("DELETE FROM categories") suspend fun deleteAll()
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC") fun allFlow(): Flow<List<Transaction>>
    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC") suspend fun all(): List<Transaction>
    @Query("SELECT * FROM transactions WHERE space = :space ORDER BY date DESC, id DESC") fun bySpaceFlow(space: String): Flow<List<Transaction>>
    @Query("SELECT * FROM transactions WHERE id = :id") suspend fun byId(id: Long): Transaction?
    @Query("SELECT * FROM transactions WHERE date LIKE :monthPrefix || '%' ORDER BY date DESC, id DESC") suspend fun byMonth(monthPrefix: String): List<Transaction>
    @Query("SELECT COALESCE(SUM(amount),0) FROM transactions WHERE kind = :kind AND date LIKE :monthPrefix || '%' AND space = :space")
    suspend fun sumByKindMonth(kind: String, monthPrefix: String, space: String): Long
    @Query("SELECT COALESCE(SUM(amount),0) FROM transactions WHERE kind = 'keluar' AND categoryId = :catId AND date LIKE :monthPrefix || '%' AND space = :space")
    suspend fun spentByCategoryMonth(catId: Long, monthPrefix: String, space: String): Long
    @Query("SELECT COALESCE(SUM(amount),0) FROM transactions WHERE kind = 'keluar' AND categoryId IN (:catIds) AND date LIKE :monthPrefix || '%' AND space = :space")
    suspend fun spentByCategoryIdsMonth(catIds: List<Long>, monthPrefix: String, space: String): Long
    @Query("SELECT COALESCE(SUM(amount),0) FROM transactions WHERE kind = 'keluar' AND categoryId IN (:catIds) AND date LIKE :monthPrefix || '%'")
    suspend fun spentByCategoryIdsMonthAllSpaces(catIds: List<Long>, monthPrefix: String): Long
    @Query("SELECT * FROM transactions WHERE date = :date AND space = :space ORDER BY id DESC") suspend fun byDate(date: String, space: String): List<Transaction>
    @Insert suspend fun insert(t: Transaction): Long
    @Update suspend fun update(t: Transaction)
    @Query("DELETE FROM transactions WHERE id = :id") suspend fun deleteById(id: Long)
    @Query("DELETE FROM transactions") suspend fun deleteAll()
}

@Dao
interface TransferDao {
    @Query("SELECT * FROM transfers ORDER BY date DESC, id DESC") suspend fun all(): List<Transfer>
    @Insert suspend fun insert(t: Transfer): Long
    @Query("DELETE FROM transfers") suspend fun deleteAll()
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets WHERE month = :month ORDER BY categoryId, owner, space") suspend fun byMonth(month: String): List<Budget>
    @Query("SELECT * FROM budgets ORDER BY month, categoryId") fun allFlow(): Flow<List<Budget>>
    @Query("SELECT * FROM budgets") suspend fun all(): List<Budget>
    @Query("SELECT * FROM budgets WHERE categoryId = :catId AND month = :month AND (:space IS NULL OR space = :space) AND (:owner IS NULL OR owner = :owner) ORDER BY id DESC LIMIT 1")
    suspend fun one(catId: Long, month: String, space: String? = null, owner: String? = null): Budget?
    @Query("SELECT * FROM budgets WHERE categoryId = :catId AND month = :month AND owner = :owner AND space = :space ORDER BY id DESC")
    suspend fun byScope(catId: Long, month: String, owner: String, space: String): List<Budget>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insert(b: Budget): Long
    @Query("DELETE FROM budgets WHERE categoryId = :catId AND month = :month AND owner = :owner AND space = :space")
    suspend fun deleteByScope(catId: Long, month: String, owner: String, space: String)
    @Query("DELETE FROM budgets WHERE id = :id") suspend fun deleteById(id: Long)
    @Query("DELETE FROM budgets") suspend fun deleteAll()
}

@Dao
interface BillDao {
    @Query("SELECT * FROM bills ORDER BY dueDay") fun allFlow(): Flow<List<Bill>>
    @Query("SELECT * FROM bills ORDER BY dueDay") suspend fun all(): List<Bill>
    @Query("SELECT * FROM bills WHERE id = :id") suspend fun byId(id: Long): Bill?
    @Insert suspend fun insert(b: Bill): Long
    @Update suspend fun update(b: Bill)
    @Query("DELETE FROM bills WHERE id = :id") suspend fun deleteById(id: Long)
    @Query("DELETE FROM bills") suspend fun deleteAll()
    @Query("SELECT * FROM bill_payments WHERE month = :month") suspend fun paymentsForMonth(month: String): List<BillPayment>
    @Query("SELECT * FROM bill_payments WHERE billId = :billId AND month = :month LIMIT 1") suspend fun paymentByMonth(billId: Long, month: String): BillPayment?
    @Query("SELECT * FROM bill_payments WHERE transactionId = :transactionId LIMIT 1") suspend fun paymentByTransactionId(transactionId: Long): BillPayment?
    @Query("SELECT * FROM bill_payments") suspend fun allPayments(): List<BillPayment>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun markPaid(p: BillPayment)
    @Query("DELETE FROM bill_payments WHERE billId = :billId AND month = :month") suspend fun unmarkPaid(billId: Long, month: String)
    @Query("DELETE FROM bill_payments") suspend fun deleteAllPayments()
}

@Dao
interface DebtDao {
    @Query("SELECT * FROM debts ORDER BY createdAt DESC") fun allFlow(): Flow<List<Debt>>
    @Query("SELECT * FROM debts") suspend fun all(): List<Debt>
    @Query("SELECT * FROM debts WHERE id = :id") suspend fun byId(id: Long): Debt?
    @Insert suspend fun insert(d: Debt): Long
    @Update suspend fun update(d: Debt)
    @Query("DELETE FROM debts WHERE id = :id") suspend fun deleteById(id: Long)
    @Query("DELETE FROM debt_payments WHERE debtId = :debtId") suspend fun deletePaymentsForDebt(debtId: Long)
    @Query("DELETE FROM debts") suspend fun deleteAll()
    @Insert suspend fun insertPayment(p: DebtPayment): Long
    @Query("SELECT * FROM debt_payments ORDER BY date, id") suspend fun allPayments(): List<DebtPayment>
    @Query("SELECT * FROM debt_payments WHERE transactionId = :transactionId LIMIT 1") suspend fun paymentByTransactionId(transactionId: Long): DebtPayment?
    @Query("DELETE FROM debt_payments WHERE id = :id") suspend fun deletePaymentById(id: Long)
    @Query("DELETE FROM debt_payments") suspend fun deleteAllPayments()
}

@Dao
interface WishDao {
    @Query("SELECT * FROM wishes ORDER BY createdAt DESC") fun allFlow(): Flow<List<Wish>>
    @Query("SELECT * FROM wishes") suspend fun all(): List<Wish>
    @Query("SELECT * FROM wish_deposits") suspend fun allDeposits(): List<WishDeposit>
    @Query("SELECT * FROM wishes WHERE id = :id") suspend fun byId(id: Long): Wish?
    @Insert suspend fun insert(w: Wish): Long
    @Update suspend fun update(w: Wish)
    @Query("DELETE FROM wishes WHERE id = :id") suspend fun deleteById(id: Long)
    @Query("SELECT * FROM wish_deposits WHERE wishId = :wishId ORDER BY id") suspend fun depositsForWish(wishId: Long): List<WishDeposit>
    @Query("DELETE FROM wish_deposits WHERE wishId = :wishId") suspend fun deleteDepositsForWish(wishId: Long)
    @Query("DELETE FROM wishes") suspend fun deleteAll()
    @Query("SELECT COALESCE(SUM(amount),0) FROM wish_deposits WHERE wishId = :wishId") suspend fun savedFor(wishId: Long): Long
    @Insert suspend fun insertDeposit(d: WishDeposit): Long
    @Query("DELETE FROM wish_deposits") suspend fun deleteAllDeposits()
}

@Dao
interface PriceDao {
    @Query("SELECT * FROM price_entries ORDER BY date DESC, id DESC") suspend fun all(): List<PriceEntry>
    @Query("SELECT * FROM price_entries WHERE itemKey = :itemKey ORDER BY date ASC") suspend fun historyFor(itemKey: String): List<PriceEntry>
    @Query("UPDATE price_entries SET itemKey = :newKey, itemName = :newName WHERE itemKey = :oldKey") suspend fun renameItem(oldKey: String, newKey: String, newName: String)
    @Insert suspend fun insert(p: PriceEntry): Long
    @Query("DELETE FROM price_entries WHERE transactionId = :transactionId") suspend fun deleteByTransactionId(transactionId: Long)
    @Query("DELETE FROM price_entries") suspend fun deleteAll()
}

@Entity(tableName = "restore_journal")
data class RestoreJournal(
    @PrimaryKey val id: Int = 1,
    val mode: String,
    val bersamaActive: Boolean,
    val activeSpace: String,
    val loggedInProfileId: Long?,
    val portfolioName: String,
    val lastActiveAt: Long
)

@Dao
interface RestoreJournalDao {
    @Query("SELECT * FROM restore_journal WHERE id = 1 LIMIT 1")
    suspend fun pending(): RestoreJournal?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(journal: RestoreJournal)

    @Query("DELETE FROM restore_journal")
    suspend fun deleteAll()
}

@Database(
    entities = [
        Profile::class, Wallet::class, Category::class, Transaction::class,
        Transfer::class, Budget::class, Bill::class, BillPayment::class,
        Debt::class, DebtPayment::class, Wish::class, WishDeposit::class, PriceEntry::class,
        RestoreJournal::class
    ],
    version = 3, exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun profiles(): ProfileDao
    abstract fun wallets(): WalletDao
    abstract fun categories(): CategoryDao
    abstract fun transactions(): TransactionDao
    abstract fun transfers(): TransferDao
    abstract fun budgets(): BudgetDao
    abstract fun bills(): BillDao
    abstract fun debts(): DebtDao
    abstract fun wishes(): WishDao
    abstract fun prices(): PriceDao
    abstract fun restoreJournal(): RestoreJournalDao
}
