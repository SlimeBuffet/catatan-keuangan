package id.catatan.keuangan

import androidx.room.Room
import id.catatan.keuangan.data.AppDatabase
import id.catatan.keuangan.data.Budget
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BudgetScopeTest {

    private lateinit var db: AppDatabase

    @Before
    fun createDatabase() {
        db = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
    }

    @After
    fun closeDatabase() {
        if (::db.isInitialized) db.close()
    }

    @Test
    fun budgetLookupAndDelete_areScopedByOwnerAndSpace() = runBlocking {
        val sharedId = db.budgets().insert(
            Budget(
                categoryId = 1L,
                month = "2026-12",
                limitAmount = 1_000_000L,
                owner = "suami",
                space = "bersama"
            )
        )
        val personalId = db.budgets().insert(
            Budget(
                categoryId = 1L,
                month = "2026-12",
                limitAmount = 500_000L,
                owner = "suami",
                space = "pribadi_suami"
            )
        )
        val spouseId = db.budgets().insert(
            Budget(
                categoryId = 1L,
                month = "2026-12",
                limitAmount = 250_000L,
                owner = "istri",
                space = "pribadi_istri"
            )
        )

        assertEquals(
            sharedId,
            db.budgets().one(1L, "2026-12", "bersama", "suami")?.id
        )
        assertEquals(
            personalId,
            db.budgets().one(1L, "2026-12", "pribadi_suami", "suami")?.id
        )
        assertEquals(1, db.budgets().byScope(1L, "2026-12", "suami", "bersama").size)

        db.budgets().deleteByScope(1L, "2026-12", "suami", "bersama")

        val remainingIds = db.budgets().all().map { it.id }.toSet()
        assertEquals(setOf(personalId, spouseId), remainingIds)
        assertNotNull(db.budgets().one(1L, "2026-12", "pribadi_suami", "suami"))
    }

    @Test
    fun legacyUnscopedLookup_remainsAvailable() = runBlocking {
        db.budgets().insert(
            Budget(
                categoryId = 2L,
                month = "2026-11",
                limitAmount = 100_000L,
                owner = "suami",
                space = "bersama"
            )
        )
        val budget = db.budgets().one(2L, "2026-11")
        assertNotNull(budget)
        assertEquals(100_000L, budget?.limitAmount)
    }
}
