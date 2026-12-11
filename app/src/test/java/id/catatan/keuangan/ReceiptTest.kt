package id.catatan.keuangan

import id.catatan.keuangan.util.guessCategoryId
import id.catatan.keuangan.util.guessReceiptDate
import id.catatan.keuangan.util.guessReceiptTotal
import id.catatan.keuangan.util.parseReceiptDateText
import id.catatan.keuangan.util.parseReceiptTotalLine
import id.catatan.keuangan.util.safeReceiptLineSum
import id.catatan.keuangan.util.mergeReceiptStrips
import id.catatan.keuangan.util.mergeReceiptStripsAll
import id.catatan.keuangan.util.parseReceiptLine
import id.catatan.keuangan.util.receiptTotalDiff
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReceiptTest {

    @Test
    fun mergeStrips_removesOverlapDuplicate() {
        val a = listOf("TOKO MAJU", "BERAS 5KG 52.000", "GULA 1KG 17.500", "MINYAK 1L 38.000")
        val b = listOf("GULA 1KG 17.500", "MINYAK 1L 38.000", "TELUR 1KG 28.000", "TOTAL 135.500")
        val merged = mergeReceiptStrips(a, b)
        assertEquals(
            listOf("TOKO MAJU", "BERAS 5KG 52.000", "GULA 1KG 17.500", "MINYAK 1L 38.000", "TELUR 1KG 28.000", "TOTAL 135.500"),
            merged
        )
    }

    @Test
    fun mergeStrips_noOverlapJustConcatenates() {
        val a = listOf("BERAS 52.000")
        val b = listOf("GULA 17.500")
        assertEquals(listOf("BERAS 52.000", "GULA 17.500"), mergeReceiptStrips(a, b))
    }

    @Test
    fun mergeStripsAll_threeStrips() {
        val strips = listOf(
            listOf("A 10.000", "B 20.000", "C 30.000"),
            listOf("B 20.000", "C 30.000", "D 40.000"),
            listOf("D 40.000", "E 50.000")
        )
        assertEquals(
            listOf("A 10.000", "B 20.000", "C 30.000", "D 40.000", "E 50.000"),
            mergeReceiptStripsAll(strips)
        )
    }

    @Test
    fun parseReceiptLine_simple() {
        val line = parseReceiptLine("BERAS 5KG 52.000")
        assertEquals("BERAS 5KG", line?.name)
        assertEquals(1, line?.quantity)
        assertEquals(52000L, line?.unitPrice)
        assertEquals(52000L, line?.lineTotal)
    }

    @Test
    fun parseReceiptLine_withQuantity() {
        val line = parseReceiptLine("GULA PASIR 2x 17.500")
        assertEquals("GULA PASIR", line?.name)
        assertEquals(2, line?.quantity)
        assertEquals(17500L, line?.unitPrice)
        assertEquals(35000L, line?.lineTotal)
    }

    @Test
    fun parseReceiptLine_skipsNonItems() {
        assertNull(parseReceiptLine("TOTAL 135.500"))
        assertNull(parseReceiptLine("TUNAI 150.000"))
        assertNull(parseReceiptLine("KEMBALI 14.500"))
        assertNull(parseReceiptLine("TERIMA KASIH"))
        assertNull(parseReceiptLine("TOKO MAJU JAYA"))
    }

    @Test
    fun parseReceiptLine_overflowQuantityTimesUnitPriceIsRejected() {
        assertNull(parseReceiptLine("BULK ITEM 2147483647x 1000000000000"))
    }

    @Test
    fun receiptTotal_ignoresSubtotalTaxAndDiscountAndUsesLastGrandTotal() {
        assertNull(parseReceiptTotalLine("SUBTOTAL 100.000"))
        assertNull(parseReceiptTotalLine("SUB TOTAL 100.000"))
        assertNull(parseReceiptTotalLine("TOTAL PPN 11.000"))
        assertNull(parseReceiptTotalLine("TOTAL DISKON 5.000"))
        assertEquals(
            95_000L,
            guessReceiptTotal(listOf("SUBTOTAL 100.000", "TOTAL 100.000", "GRAND TOTAL Rp 95.000"))
        )
    }

    @Test
    fun receiptLineSum_isOverflowSafe() {
        assertEquals(5_000L, safeReceiptLineSum(listOf(1 to 2_000L, 2 to 1_500L)))
        assertNull(safeReceiptLineSum(listOf(Int.MAX_VALUE to 1_000_000_000_000L)))
    }

    @Test
    fun receiptDate_supportsIndonesianDayFirstAndIsoFormats() {
        assertEquals("2026-12-11", parseReceiptDateText("Tanggal 11/12/2026 14:55"))
        assertEquals("2026-12-11", parseReceiptDateText("2026-12-11"))
        assertEquals("2026-12-11", parseReceiptDateText("11 Desember 2026"))
        assertEquals("2026-12-11", parseReceiptDateText("11-12-26"))
        assertNull(parseReceiptDateText("Tanggal 31/02/2026"))
        assertEquals("2026-12-11", guessReceiptDate(listOf("TOKO MAJU", "11/12/2026 14:55")))
    }

    @Test
    fun guessCategory_basics() {
        assertEquals(16, guessCategoryId("GAS LPG 3KG"))
        assertEquals(17, guessCategoryId("AQUA GALON"))
        assertEquals(1, guessCategoryId("BERAS 5KG"))
        assertEquals(23, guessCategoryId("PERTALITE"))
        assertEquals(19, guessCategoryId("ROKOK KRETEK"))
        assertEquals(-1300, guessCategoryId("GUDANG GARAM"))
        assertEquals(1, guessCategoryId("UDANG SEGAR"))
        // "SABUN MANDI" sekarang ditebak ke Perawatan Diri (28), bukan
        // Rumah Tangga — resolusi keluhan Vaseline 2026-12-06. Sabun CUCI
        // tetap Rumah Tangga (6).
        assertEquals(28, guessCategoryId("SABUN MANDI"))
        assertEquals(6, guessCategoryId("SABUN CUCI PIRING"))
        assertEquals(1, guessCategoryId("WORTEL SEGAR"))
        assertEquals(1, guessCategoryId("AYAM POTONG"))
        assertEquals(1, guessCategoryId("GOFOOD MAKAN SIANG"))
        assertEquals(5, guessCategoryId("TOKEN LISTRIK"))
        assertEquals(5, guessCategoryId("TAGIHAN INDIHOME"))
        assertEquals(-1120, guessCategoryId("POPOK BAYI"))
        assertEquals(-1160, guessCategoryId("MAKANAN KUCING"))
        assertEquals(-1300, guessCategoryId("XYZ ITEM TIDAK DIKENALI"))

    }

    @Test
    fun receiptTotalDiff() {
        assertEquals(0L, receiptTotalDiff(135500, 135500))
        assertEquals(5000L, receiptTotalDiff(140500, 135500))
        assertEquals(-2000L, receiptTotalDiff(133500, 135500))
    }
}
