package id.catatan.keuangan.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Room v1 fixture: the historical version-1 schema differs from v2 only by
 * the absence of categories.parentId. The v1→v2 migration in the prior source
 * history adds exactly that column and performs category/bill data upgrades.
 */
@Entity(tableName = "categories")
data class LegacyV1Category(
    @PrimaryKey val id: Long,
    val name: String,
    val kind: String,
    val icon: String,
    val color: String,
    val isCustom: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface LegacyV1Dao {
    @Query("SELECT COUNT(*) FROM categories")
    suspend fun categoryCount(): Int
}

@Database(
    entities = [
        Profile::class, Wallet::class, LegacyV1Category::class, Transaction::class,
        Transfer::class, Budget::class, Bill::class, BillPayment::class,
        Debt::class, DebtPayment::class, Wish::class, WishDeposit::class, PriceEntry::class
    ],
    version = 1,
    exportSchema = true
)
abstract class LegacyV1Database : RoomDatabase() {
    abstract fun legacyDao(): LegacyV1Dao
}

@Database(
    entities = [
        Profile::class, Wallet::class, Category::class, Transaction::class,
        Transfer::class, Budget::class, Bill::class, BillPayment::class,
        Debt::class, DebtPayment::class, Wish::class, WishDeposit::class, PriceEntry::class
    ],
    version = 2,
    exportSchema = false
)
abstract class LegacyV2Database : RoomDatabase()

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RoomMigrationIntegrationTest {
    private lateinit var context: Context
    private lateinit var migratedDb: AppDatabase

    companion object {
        private const val DB_NAME = "room-migration-v1-integration-test.db"
        private const val DB_NAME_V2 = "room-migration-v2-integration-test.db"
    }

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.deleteDatabase(DB_NAME)

        val legacyDb = Room.databaseBuilder(
            context,
            LegacyV1Database::class.java,
            DB_NAME
        ).build()

        val legacy = legacyDb.openHelper.writableDatabase
        legacy.execSQL(
            "INSERT INTO categories (id, name, kind, icon, color, isCustom, createdAt) " +
                "VALUES (2, 'Transport & Bensin', 'keluar', 'bike', '#2563EB', 0, 100)"
        )
        legacy.execSQL(
            "INSERT INTO categories (id, name, kind, icon, color, isCustom, createdAt) " +
                "VALUES (5, 'Tagihan', 'keluar', 'receipt', '#7C5CBF', 0, 200)"
        )
        legacy.execSQL(
            "INSERT INTO categories (id, name, kind, icon, color, isCustom, createdAt) " +
                "VALUES (23, 'Kategori Buatan Saya', 'keluar', 'star', '#123456', 1, 300)"
        )
        legacy.execSQL(
            "INSERT INTO categories (id, name, kind, icon, color, isCustom, createdAt) " +
                "VALUES (24, 'Kategori Khusus Lain', 'keluar', 'heart', '#654321', 1, 400)"
        )
        legacy.execSQL(
            """
            INSERT INTO wallets
                (id, nickname, bankKey, bankName, owner, space, balance, archived, createdAt)
            VALUES (1, 'Dompet Lama', 'tunai', 'Tunai', 'bersama', 'bersama', 125000, 0, 500)
            """.trimIndent()
        )
        legacy.execSQL(
            """
            INSERT INTO transactions
                (id, kind, amount, date, categoryId, walletId, note,
                 priceItemName, priceItemQuantity, priceItemUnitPrice, priceItemVariant,
                 priceItemSource, enteredBy, space, createdAt)
            VALUES (41, 'keluar', 25000, '2026-12-01', 2, 1, 'Bensin lama',
                    NULL, NULL, NULL, NULL, NULL, 'suami', 'bersama', 600)
            """.trimIndent()
        )
        legacy.execSQL(
            """
            INSERT INTO bills
                (id, name, amount, dueDay, space, categoryId, color, icon,
                 isSubscription, presetKey, reminderDays, walletId, active, createdAt)
            VALUES (1, 'Internet Rumah', 350000, 20, 'bersama', 5, '#7C3AED',
                    'wifi', 1, 'biznet', 3, 1, 1, 700)
            """.trimIndent()
        )
        assertEquals(4, runBlocking { legacyDb.legacyDao().categoryCount() })
        legacyDb.close()

        migratedDb = Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            DB_NAME
        ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()

        // Opening the v2 database executes the real Room migration and validates every table.
        migratedDb.openHelper.writableDatabase
    }

    @After
    fun tearDown() {
        if (::migratedDb.isInitialized) migratedDb.close()
        if (::context.isInitialized) {
            context.deleteDatabase(DB_NAME)
            context.deleteDatabase(DB_NAME_V2)
        }
    }

    @Test
    fun roomV2DatabaseUpgradesToV3WithoutLosingFinancialRows() = runBlocking {
        context.deleteDatabase(DB_NAME_V2)
        val legacy = Room.databaseBuilder(
            context,
            LegacyV2Database::class.java,
            DB_NAME_V2
        ).build()
        legacy.openHelper.writableDatabase.execSQL(
            """
            INSERT INTO wallets
                (id, nickname, bankKey, bankName, owner, space, balance, archived, createdAt)
            VALUES (9, 'Dompet V2', 'tunai', 'Tunai', 'bersama', 'bersama', 875000, 0, 900)
            """.trimIndent()
        )
        legacy.openHelper.writableDatabase.execSQL(
            """
            INSERT INTO categories (id, name, kind, icon, color, isCustom, createdAt, parentId)
            VALUES (5, 'Belanja V2', 'keluar', 'basket', '#2563EB', 0, 901, NULL)
            """.trimIndent()
        )
        legacy.close()

        val upgraded = Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            DB_NAME_V2
        ).addMigrations(MIGRATION_2_3).build()

        try {
            val wallet = upgraded.wallets().byId(9L)
            assertNotNull(wallet)
            assertEquals(875_000L, wallet!!.balance)
            assertEquals("Belanja V2", upgraded.categories().byId(5L)!!.name)
            assertTrue(upgraded.restoreJournal().pending() == null)
        } finally {
            upgraded.close()
            context.deleteDatabase(DB_NAME_V2)
        }
    }

    @Test
    fun roomV1DatabaseUpgradesWithoutLosingTransactionsWalletsOrCustomCategories() = runBlocking {
        val wallet = migratedDb.wallets().byId(1L)
        assertNotNull(wallet)
        assertEquals(125_000L, wallet!!.balance)

        val transaction = migratedDb.transactions().byId(41L)
        assertNotNull(transaction)
        assertEquals(25_000L, transaction!!.amount)
        assertEquals(2L, transaction.categoryId)

        assertEquals("Kategori Buatan Saya", migratedDb.categories().byId(23L)!!.name)
        assertEquals("#123456", migratedDb.categories().byId(23L)!!.color)
        assertEquals("Kategori Khusus Lain", migratedDb.categories().byId(24L)!!.name)
        assertEquals("#654321", migratedDb.categories().byId(24L)!!.color)
    }

    @Test
    fun roomV1DatabaseUpgradeRepairsCategoryHierarchyAndBillPresets() = runBlocking {
        val categories = migratedDb.categories().all()
        val motor = categories.single { it.name == "Motor" && it.kind == "keluar" }
        val bensin = migratedDb.categories().byId(2L)!!
        assertEquals("Bensin", bensin.name)
        assertEquals(motor.id, bensin.parentId)

        listOf("Oli", "Servis", "Pajak & STNK", "Parkir & Tol").forEach { childName ->
            val child = categories.single { it.name == childName && it.kind == "keluar" }
            assertEquals(motor.id, child.parentId)
            assertTrue(child.id != 23L && child.id != 24L)
        }
        assertTrue(categories.single { it.name == "Perawatan Diri" }.parentId == null)
        assertTrue(migratedDb.restoreJournal().pending() == null)

        val tagihan = migratedDb.categories().byId(5L)!!
        assertEquals("#0F766E", tagihan.color)
        val bill = migratedDb.bills().byId(1L)!!
        assertEquals("#1D4ED8", bill.color)
    }
}
