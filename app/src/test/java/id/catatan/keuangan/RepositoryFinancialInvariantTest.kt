package id.catatan.keuangan

import android.content.Context
import id.catatan.keuangan.data.AppRepository
import id.catatan.keuangan.data.PriceEntry
import id.catatan.keuangan.data.Transaction
import id.catatan.keuangan.data.Wallet
import id.catatan.keuangan.data.Wish
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RepositoryFinancialInvariantTest {
    private lateinit var context: Context
    private lateinit var repo: AppRepository
    private var walletId: Long = 0L

    @Before
    fun setUp() = runBlocking {
        context = RuntimeEnvironment.getApplication()
        context.deleteDatabase("catatan-keuangan.db")
        repo = AppRepository(context)
        repo.ensureSeeded()
        walletId = repo.addWallet(
            Wallet(
                nickname = "Dompet Uji",
                bankKey = "tunai",
                bankName = "Tunai",
                owner = "bersama",
                space = "bersama",
                balance = 0L
            )
        )
    }

    @After
    fun tearDown() {
        if (::repo.isInitialized) repo.db.close()
        if (::context.isInitialized) context.deleteDatabase("catatan-keuangan.db")
    }

    @Test
    fun deletingIncomeAfterItsMoneyWasSpentIsRejectedAndKeepsBothRows() = runBlocking {
        val incomeId = addIncome(100_000L)
        val expenseId = addExpense(80_000L)

        val result = repo.deleteTransaction(incomeId)

        assertTrue(result is AppRepository.AddResult.Error)
        assertEquals(20_000L, repo.db.wallets().byId(walletId)!!.balance)
        assertNotNull(repo.db.transactions().byId(incomeId))
        assertNotNull(repo.db.transactions().byId(expenseId))
    }

    @Test
    fun editingIncomeBelowAlreadySpentFundsIsRejectedWithoutChangingLedger() = runBlocking {
        val incomeId = addIncome(100_000L)
        addExpense(80_000L)
        val persisted = repo.db.transactions().byId(incomeId)!!

        val result = repo.updateTransaction(persisted, persisted.copy(amount = 50_000L))

        assertTrue(result is AppRepository.AddResult.Error)
        assertEquals(20_000L, repo.db.wallets().byId(walletId)!!.balance)
        assertEquals(100_000L, repo.db.transactions().byId(incomeId)!!.amount)
    }

    @Test
    fun deletingExpenseRestoresWalletAndRemovesTransaction() = runBlocking {
        addIncome(100_000L)
        val expenseId = addExpense(80_000L)

        val result = repo.deleteTransaction(expenseId)

        assertTrue(result is AppRepository.AddResult.Ok)
        assertEquals(100_000L, repo.db.wallets().byId(walletId)!!.balance)
        assertEquals(null, repo.db.transactions().byId(expenseId))
    }

    @Test
    fun incomingTransactionThatWouldOverflowIsRejectedWithoutLedgerMutation() = runBlocking {
        addIncome(Long.MAX_VALUE)

        val result = repo.addTransaction(
            Transaction(
                kind = "masuk",
                amount = 1L,
                date = "2026-12-03",
                categoryId = 11L,
                walletId = walletId,
                note = "Pemasukan overflow",
                enteredBy = "suami",
                space = "bersama"
            )
        )

        assertTrue(result is AppRepository.AddResult.Error)
        assertEquals(Long.MAX_VALUE, repo.db.wallets().byId(walletId)!!.balance)
        assertEquals(1, repo.db.transactions().all().count { it.kind == "masuk" })
    }

    @Test
    fun deletingExpenseThatWouldOverflowWalletIsRejectedAndPreservesLedger() = runBlocking {
        repo.updateWallet(repo.db.wallets().byId(walletId)!!.copy(balance = Long.MAX_VALUE))
        val expenseId = addExpense(1L)
        addIncome(1L)

        val result = repo.deleteTransaction(expenseId)

        assertTrue(result is AppRepository.AddResult.Error)
        assertEquals(Long.MAX_VALUE, repo.db.wallets().byId(walletId)!!.balance)
        assertNotNull(repo.db.transactions().byId(expenseId))
    }

    @Test
    fun transferIntoFullWalletIsRejectedAndBothBalancesRemainUnchanged() = runBlocking {
        repo.updateWallet(repo.db.wallets().byId(walletId)!!.copy(balance = 10L))
        val destinationId = repo.addWallet(
            Wallet(
                nickname = "Dompet Penuh",
                bankKey = "tunai",
                bankName = "Tunai",
                owner = "bersama",
                space = "bersama",
                balance = Long.MAX_VALUE
            )
        )

        val result = repo.addTransfer(
            id.catatan.keuangan.data.Transfer(
                kind = "pindah",
                amount = 1L,
                date = "2026-12-03",
                fromWalletId = walletId,
                toWalletId = destinationId,
                note = "Tes overflow",
                enteredBy = "suami",
                space = "bersama"
            )
        )

        assertTrue(result is AppRepository.AddResult.Error)
        assertEquals(10L, repo.db.wallets().byId(walletId)!!.balance)
        assertEquals(Long.MAX_VALUE, repo.db.wallets().byId(destinationId)!!.balance)
        assertTrue(repo.db.transfers().all().isEmpty())
    }

    @Test
    fun piutangReceiptThatWouldOverflowDoesNotCreatePaymentOrTransaction() = runBlocking {
        repo.updateWallet(repo.db.wallets().byId(walletId)!!.copy(balance = Long.MAX_VALUE))
        val debtId = repo.addDebt(
            id.catatan.keuangan.data.Debt(
                kind = "piutang",
                personName = "Teman Uji",
                amount = 100L,
                paidAmount = 0L,
                space = "bersama"
            )
        )

        val result = repo.payDebt(
            debtId = debtId,
            amount = 1L,
            walletId = walletId,
            enteredBy = "suami",
            space = "bersama"
        )

        assertTrue(result is AppRepository.AddResult.Error)
        assertEquals(Long.MAX_VALUE, repo.db.wallets().byId(walletId)!!.balance)
        assertEquals(0L, repo.db.debts().byId(debtId)!!.paidAmount)
        assertTrue(repo.db.debts().allPayments().isEmpty())
        assertTrue(repo.db.transactions().all().isEmpty())
    }

    @Test
    fun deletingWishWithMultipleRefundsThatWouldOverflowIsRejectedAtomically() = runBlocking {
        addIncome(200L)
        val wishId = repo.addWish(
            Wish(
                name = "Tabungan Uji",
                targetAmount = 1_000L,
                owner = "bersama",
                space = "bersama"
            )
        )
        assertTrue(repo.depositToWish(wishId, walletId, 40L) is AppRepository.AddResult.Ok)
        assertTrue(repo.depositToWish(wishId, walletId, 60L) is AppRepository.AddResult.Ok)

        // Simulate other wallet activity after both deposits; refund would exceed Long.MAX_VALUE.
        repo.updateWallet(repo.db.wallets().byId(walletId)!!.copy(balance = Long.MAX_VALUE - 50L))

        val result = repo.deleteWish(wishId)

        assertTrue(result is AppRepository.AddResult.Error)
        assertEquals(Long.MAX_VALUE - 50L, repo.db.wallets().byId(walletId)!!.balance)
        assertNotNull(repo.db.wishes().byId(wishId))
        assertEquals(2, repo.db.wishes().depositsForWish(wishId).size)
    }

    @Test
    fun editingItemTransactionReplacesItsPriceHistoryAtomically() = runBlocking {
        addIncome(100_000L)
        val original = Transaction(
            kind = "keluar",
            amount = 50_000L,
            date = "2026-12-01",
            categoryId = 1L,
            walletId = walletId,
            note = "Belanja beras",
            priceItemName = "Beras",
            priceItemQuantity = 1,
            priceItemUnitPrice = 50_000L,
            priceItemSource = "manual",
            enteredBy = "suami",
            space = "bersama"
        )
        val inserted = repo.addTransaction(original, priceEntry("Beras", 50_000L, "2026-12-01"))
        assertTrue(inserted is AppRepository.AddResult.Ok)
        val transactionId = (inserted as AppRepository.AddResult.Ok).id

        val updated = original.copy(
            id = transactionId,
            amount = 60_000L,
            note = "Belanja beras premium",
            priceItemName = "Beras Premium",
            priceItemUnitPrice = 60_000L
        )
        val result = repo.updateTransaction(
            original.copy(id = transactionId),
            updated,
            priceEntry("Beras Premium", 60_000L, "2026-12-01")
        )

        assertTrue(result is AppRepository.AddResult.Ok)
        assertEquals(40_000L, repo.db.wallets().byId(walletId)!!.balance)
        val linkedHistory = repo.db.prices().all().filter { it.transactionId == transactionId }
        assertEquals(1, linkedHistory.size)
        assertEquals("Beras Premium", linkedHistory.single().itemName)
        assertEquals(60_000L, linkedHistory.single().unitPrice)
    }

    private suspend fun addIncome(amount: Long): Long {
        val result = repo.addTransaction(
            Transaction(
                kind = "masuk",
                amount = amount,
                date = "2026-12-01",
                categoryId = 11L,
                walletId = walletId,
                note = "Pemasukan uji",
                enteredBy = "suami",
                space = "bersama"
            )
        )
        check(result is AppRepository.AddResult.Ok) { "Income could not be inserted: $result" }
        return result.id
    }

    private suspend fun addExpense(amount: Long): Long {
        val result = repo.addTransaction(
            Transaction(
                kind = "keluar",
                amount = amount,
                date = "2026-12-02",
                categoryId = 1L,
                walletId = walletId,
                note = "Pengeluaran uji",
                enteredBy = "suami",
                space = "bersama"
            )
        )
        check(result is AppRepository.AddResult.Ok) { "Expense could not be inserted: $result" }
        return result.id
    }

    private fun priceEntry(name: String, amount: Long, date: String) =
        PriceEntry(
            itemKey = name.lowercase() + "|",
            itemName = name,
            quantity = 1,
            unitPrice = amount,
            date = date,
            source = "manual",
            space = "bersama",
            enteredBy = "suami"
        )
}
