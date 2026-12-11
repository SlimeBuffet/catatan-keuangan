package id.catatan.keuangan

import android.content.Context
import id.catatan.keuangan.data.AppRepository
import id.catatan.keuangan.data.PriceEntry
import id.catatan.keuangan.data.Transaction
import id.catatan.keuangan.data.Wallet
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Room integration tests for Foto Struk all-or-nothing persistence.
 * Test the real repository/database, not only the pure OCR parser.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReceiptRepositoryTest {

    private lateinit var context: Context
    private lateinit var repo: AppRepository
    private var walletId: Long = 0L

    @Before
    fun setUp() = runBlocking {
        context = RuntimeEnvironment.getApplication()
        context.deleteDatabase("catatan-keuangan.db")
        repo = AppRepository(context)
        repo.ensureSeeded()
        walletId = repo.db.wallets().insert(
            Wallet(
                nickname = "Dompet Uji Struk",
                bankKey = "tunai",
                bankName = "Tunai",
                owner = "bersama",
                space = "bersama",
                balance = 15_000L
            )
        )
    }

    @After
    fun tearDown() {
        if (::repo.isInitialized) repo.db.close()
        if (::context.isInitialized) context.deleteDatabase("catatan-keuangan.db")
    }

    private fun entry(
        name: String,
        amount: Long,
        unitPrice: Long,
        quantity: Int = 1,
        categoryId: Long = 1L
    ): Pair<Transaction, PriceEntry> {
        val date = "2026-12-11"
        val transaction = Transaction(
            kind = "keluar",
            amount = amount,
            date = date,
            categoryId = categoryId,
            walletId = walletId,
            note = "Tes struk",
            priceItemName = name,
            priceItemQuantity = quantity,
            priceItemUnitPrice = unitPrice,
            priceItemSource = "struk",
            enteredBy = "suami",
            space = "bersama"
        )
        val priceEntry = PriceEntry(
            itemKey = name.lowercase() + "|",
            itemName = name,
            quantity = quantity,
            unitPrice = unitPrice,
            date = date,
            source = "struk",
            space = "bersama",
            enteredBy = "suami"
        )
        return transaction to priceEntry
    }

    private fun assertReceiptError(
        result: AppRepository.AddResult,
        expectedMessagePart: String
    ) {
        val error = result as? AppRepository.AddResult.Error
            ?: throw AssertionError("Expected a receipt error containing '$expectedMessagePart', got: $result")
        assertTrue(
            "Unexpected receipt error: ${error.message}",
            error.message.contains(expectedMessagePart)
        )
    }

    @Test
    fun insufficientBalance_rejectsWholeReceiptWithoutPartialWrites() = runBlocking {
        val result = repo.addReceiptTransactionsAtomically(
            listOf(
                entry("Beras", 10_000L, 10_000L),
                entry("Minyak Goreng", 8_000L, 8_000L)
            )
        )

        assertReceiptError(result, "Saldo dompet tidak cukup untuk menyimpan seluruh struk")
        assertEquals(15_000L, repo.db.wallets().byId(walletId)?.balance ?: -1L)
        assertTrue(repo.db.transactions().all().isEmpty())
        assertTrue(repo.db.prices().all().isEmpty())
    }

    @Test
    fun successfulReceipt_updatesWalletAndPersistsEveryLineAndPrice() = runBlocking {
        val result = repo.addReceiptTransactionsAtomically(
            listOf(
                entry("Beras", 2_000L, 2_000L),
                entry("Telur", 3_000L, 1_500L, quantity = 2)
            )
        )

        assertTrue("Expected a successful receipt, got: $result", result is AppRepository.AddResult.Ok)
        assertEquals(10_000L, repo.db.wallets().byId(walletId)?.balance ?: -1L)
        val transactions = repo.db.transactions().all()
        val prices = repo.db.prices().all()
        assertEquals(2, transactions.size)
        assertEquals(2, prices.size)
        assertEquals(5_000L, transactions.sumOf { it.amount })
        val transactionIds = transactions.map { it.id }.toSet()
        assertTrue(prices.all { price -> price.transactionId != null && price.transactionId in transactionIds })
    }

    @Test
    fun inconsistentSecondLine_rejectsWholeReceiptBeforeAnyBalanceChange() = runBlocking {
        val valid = entry("Beras", 2_000L, 2_000L)
        val invalid = entry("Telur", 6_000L, 3_000L)
        val result = repo.addReceiptTransactionsAtomically(listOf(valid, invalid))

        assertReceiptError(result, "Data harga barang")
        assertEquals(15_000L, repo.db.wallets().byId(walletId)?.balance ?: -1L)
        assertTrue(repo.db.transactions().all().isEmpty())
        assertTrue(repo.db.prices().all().isEmpty())
    }

    @Test
    fun invalidCategory_rejectsWholeReceiptWithoutPartialWrites() = runBlocking {
        val result = repo.addReceiptTransactionsAtomically(
            listOf(
                entry("Beras", 2_000L, 2_000L),
                entry("Barang Salah", 3_000L, 3_000L, categoryId = -100_000L)
            )
        )

        assertReceiptError(result, "Kategori untuk barang")
        assertEquals(15_000L, repo.db.wallets().byId(walletId)?.balance ?: -1L)
        assertTrue(repo.db.transactions().all().isEmpty())
        assertTrue(repo.db.prices().all().isEmpty())
    }
}
