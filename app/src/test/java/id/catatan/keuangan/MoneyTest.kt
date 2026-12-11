package id.catatan.keuangan

import id.catatan.keuangan.util.budgetPerDay
import id.catatan.keuangan.util.budgetRemaining
import id.catatan.keuangan.util.budgetStatus
import id.catatan.keuangan.util.BudgetStatus
import id.catatan.keuangan.util.daysLeftInMonth
import id.catatan.keuangan.util.formatRupiah
import id.catatan.keuangan.util.formatRupiahCompact
import id.catatan.keuangan.util.formatRupiahTyping
import id.catatan.keuangan.util.parseRupiah
import id.catatan.keuangan.util.rolloverFrom
import id.catatan.keuangan.util.suggestBudget
import id.catatan.keuangan.util.hashSecret
import id.catatan.keuangan.util.sha256Hex
import id.catatan.keuangan.util.verifySecret
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MoneyTest {

    @Test
    fun credentialHash_usesSlowKdfAndVerifiesLegacyHashes() {
        val salt = "test-salt"
        val encoded = hashSecret("rahasia-kuat", salt)
        assertEquals(64, encoded.length)
        assertTrue(verifySecret("rahasia-kuat", salt, encoded))
        assertFalse(verifySecret("password-salah", salt, encoded))

        // Existing installs store SHA-256(salt:secret); those credentials remain valid.
        val legacy = sha256Hex("$salt:rahasia-lama")
        assertTrue(verifySecret("rahasia-lama", salt, legacy))
        assertFalse(verifySecret("password-salah", salt, legacy))
    }

    @Test
    fun formatRupiah_dotted() {
        assertEquals("Rp 1.250.000", formatRupiah(1250000))
        assertEquals("Rp 0", formatRupiah(0))
        assertEquals("Rp 59.150", formatRupiah(59150))
        assertEquals("Rp 999.999.999", formatRupiah(999999999))
        assertEquals("-Rp 5.000", formatRupiah(-5000))
    }

    @Test
    fun parseRupiah_ignoresFormatting() {
        assertEquals(1250000L, parseRupiah("Rp 1.250.000"))
        assertEquals(59150L, parseRupiah("59.150"))
        assertEquals(0L, parseRupiah(""))
        assertEquals(0L, parseRupiah("Rp"))
    }

    @Test
    fun formatRupiahTyping_whileTyping() {
        assertEquals("1.250.000", formatRupiahTyping("1250000"))
        assertEquals("59.150", formatRupiahTyping("59150"))
        assertEquals("", formatRupiahTyping(""))
        assertEquals("5", formatRupiahTyping("5"))
        assertEquals("1.000", formatRupiahTyping("1000"))
    }

    @Test
    fun formatRupiahCompact_shortStaysFull() {
        assertEquals("999.999", formatRupiahCompact(999999))
        assertEquals("59.150", formatRupiahCompact(59150))
        assertEquals("0", formatRupiahCompact(0))
        assertEquals("-5.000", formatRupiahCompact(-5000))
    }

    @Test
    fun formatRupiahCompact_millionsAbbreviated() {
        assertEquals("1 jt", formatRupiahCompact(1_000_000))
        assertEquals("1,25 jt", formatRupiahCompact(1_250_000))
        assertEquals("2 jt", formatRupiahCompact(2_000_000))
        assertEquals("12,5 jt", formatRupiahCompact(12_500_000))
        assertEquals("1,05 jt", formatRupiahCompact(1_050_000))
        assertEquals("-1,25 jt", formatRupiahCompact(-1_250_000))
    }

    @Test
    fun formatRupiahCompact_billionsAbbreviated() {
        assertEquals("1 M", formatRupiahCompact(1_000_000_000))
        assertEquals("1,25 M", formatRupiahCompact(1_250_000_000))
    }

    @Test
    fun budgetStatus_75percent() {
        assertEquals(BudgetStatus.AMAN, budgetStatus(100, 1000))
        assertEquals(BudgetStatus.AMAN, budgetStatus(749, 1000))
        assertEquals(BudgetStatus.HAMPIR_HABIS, budgetStatus(750, 1000))
        assertEquals(BudgetStatus.HAMPIR_HABIS, budgetStatus(999, 1000))
        assertEquals(BudgetStatus.LEWAT_BATAS, budgetStatus(1000, 1000))
        assertEquals(BudgetStatus.LEWAT_BATAS, budgetStatus(1500, 1000))
    }

    @Test
    fun budgetRemaining_includesCarriedIn() {
        assertEquals(300000L, budgetRemaining(1_000_000, 800_000, 100_000))
        assertEquals(-50000L, budgetRemaining(1_000_000, 1_050_000, 0))
    }

    @Test
    fun budgetPerDay_dividesByDaysLeft() {
        assertEquals(10000L, budgetPerDay(300000, 30))
        assertEquals(300000L, budgetPerDay(300000, 0))
        assertEquals(300000L, budgetPerDay(300000, -2))
    }

    @Test
    fun rollover_onlyPositiveRemainder() {
        assertEquals(200000L, rolloverFrom(200000))
        assertEquals(0L, rolloverFrom(0))
        assertEquals(0L, rolloverFrom(-50000))
    }

    @Test
    fun suggestBudget_averageOfNonZeroMonths() {
        assertEquals(500000L, suggestBudget(listOf(400000, 600000, 500000)))
        assertEquals(500000L, suggestBudget(listOf(0, 500000, 0)))
        assertEquals(0L, suggestBudget(listOf(0, 0, 0)))
        assertEquals(0L, suggestBudget(emptyList()))
    }

    @Test
    fun daysLeftInMonth_december() {
        assertEquals(31, daysLeftInMonth(LocalDate.of(2026, 12, 1)))
        assertEquals(1, daysLeftInMonth(LocalDate.of(2026, 12, 31)))
        assertEquals(28, daysLeftInMonth(LocalDate.of(2026, 2, 1)))
    }
}
