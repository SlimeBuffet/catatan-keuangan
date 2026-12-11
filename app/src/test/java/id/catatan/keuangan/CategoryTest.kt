package id.catatan.keuangan

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.OilBarrel
import androidx.compose.material.icons.filled.PropaneTank
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.SmokingRooms
import id.catatan.keuangan.data.Category
import id.catatan.keuangan.data.CategoryCatalog
import id.catatan.keuangan.data.SeedCategories
import id.catatan.keuangan.data.categoryDeleteBlockReason
import id.catatan.keuangan.data.isValidHexColor
import id.catatan.keuangan.data.nextCustomCategoryId
import id.catatan.keuangan.data.validateCategoryName
import id.catatan.keuangan.ui.categoryIcon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Aturan "Tambah Kategori Sendiri" + pemetaan ikon yang sesuai.
 * Semua fungsi yang diuji di sini murni (tanpa database) supaya bisa jalan
 * di JVM biasa; tambah/hapus lewat Repository diuji lewat build + alur UI.
 */
class CategoryTest {

    // ---- Nama kategori ----

    @Test
    fun validateName_blank_rejected() {
        assertNotNull(validateCategoryName(""))
        assertNotNull(validateCategoryName("   "))
    }

    @Test
    fun validateName_tooLong_rejected() {
        assertNotNull(validateCategoryName("a".repeat(31)))
    }

    @Test
    fun validateName_exactly30_ok() {
        assertNull(validateCategoryName("a".repeat(30)))
    }

    @Test
    fun validateName_normal_ok() {
        assertNull(validateCategoryName("Oli Motor"))
    }

    // ---- Id kategori buatan ----

    @Test
    fun nextId_empty_is29() {
        assertEquals(29L, nextCustomCategoryId(emptyList()))
    }

    @Test
    fun nextId_seedOnly_is29() {
        assertEquals(29L, nextCustomCategoryId((1L..28L).toList()))
    }

    @Test
    fun nextId_afterCustom_isMaxPlusOne() {
        assertEquals(31L, nextCustomCategoryId(listOf(1L, 28L, 29L, 30L)))
    }

    @Test
    fun nextId_neverReusesBuiltin() {
        assertTrue(nextCustomCategoryId(listOf(5L)) > CategoryCatalog.BUILTIN_MAX_ID)
    }

    // ---- Aturan hapus ----

    private fun builtin() = Category(2, "Bensin", "keluar", "bike", "#2563EB", isCustom = false)
    private fun custom(id: Long = 29L) = Category(id, "Hobi Saya", "keluar", "star", "#44403C", isCustom = true)

    @Test
    fun deleteBlock_builtin_rejected() {
        val reason = categoryDeleteBlockReason(builtin(), 0, 0, 0)
        assertNotNull(reason)
        assertTrue(reason!!.contains("bawaan"))
    }

    @Test
    fun deleteBlock_customUnused_allowed() {
        assertNull(categoryDeleteBlockReason(custom(), 0, 0, 0))
    }

    @Test
    fun deleteBlock_customUsedByTx_rejected() {
        val reason = categoryDeleteBlockReason(custom(), 3, 0, 0)
        assertNotNull(reason)
        assertTrue(reason!!.contains("catatan"))
    }

    @Test
    fun deleteBlock_customWithBudget_rejected() {
        val reason = categoryDeleteBlockReason(custom(), 0, 1, 0)
        assertNotNull(reason)
        assertTrue(reason!!.contains("batas"))
    }

    @Test
    fun deleteBlock_customWithBill_rejected() {
        val reason = categoryDeleteBlockReason(custom(), 0, 0, 1)
        assertNotNull(reason)
        assertTrue(reason!!.contains("tagihan"))
    }

    @Test
    fun deleteBlock_customWithChildren_rejected() {
        val reason = categoryDeleteBlockReason(custom(), 0, 0, 0, childCount = 2)
        assertNotNull(reason)
        assertTrue(reason!!.contains("sub-kategori"))
    }

    @Test
    fun deleteBlock_builtinWithChildren_stillBuiltinReason() {
        // Bawaan tetap ditolak sebagai bawaan — alasan anak tidak menutupi.
        val reason = categoryDeleteBlockReason(builtin(), 0, 0, 0, childCount = 3)
        assertNotNull(reason)
        assertTrue(reason!!.contains("bawaan"))
    }

    @Test
    fun icon_oilBarrel_resolvesToRealIcon() {
        assertEquals(Icons.Filled.OilBarrel, categoryIcon("oil-barrel"))
        assertNotEquals(Icons.Filled.Receipt, categoryIcon("oil-barrel"))
    }

    @Test
    fun icon_description_resolvesToRealIcon() {
        assertEquals(Icons.Filled.Description, categoryIcon("description"))
        assertNotEquals(Icons.Filled.Receipt, categoryIcon("description"))
    }

    // ---- Warna ----

    @Test
    fun hexColor_valid() {
        assertTrue(isValidHexColor("#E8720C"))
        assertTrue(isValidHexColor("#0b5d43"))
    }

    @Test
    fun hexColor_invalid() {
        assertTrue(!isValidHexColor("E8720C"))
        assertTrue(!isValidHexColor("#ZZZZZZ"))
        assertTrue(!isValidHexColor("#12345"))
        assertTrue(!isValidHexColor(""))
    }

    // ---- Ikon harus sesuai (bukan generik / bukan salah benda) ----

    @Test
    fun icon_cigarette_isSmokingRooms_notGasStation() {
        // Regresi bug 2026-12-06: Rokok dulu memakai ikon pom bensin yang
        // sama dengan Gas/LPG. Kini harus ikon rokok yang benar.
        assertEquals(Icons.Filled.SmokingRooms, categoryIcon("cigarette"))
        assertNotEquals(Icons.Filled.LocalGasStation, categoryIcon("cigarette"))
    }

    @Test
    fun icon_cylinder_isPropaneTank_notGasStation() {
        // Gas/LPG itu tabung gas, bukan pom bensin.
        assertEquals(Icons.Filled.PropaneTank, categoryIcon("cylinder"))
        assertNotEquals(Icons.Filled.LocalGasStation, categoryIcon("cylinder"))
    }

    @Test
    fun icon_cigaretteDiffersFromCylinder() {
        assertNotEquals(categoryIcon("cigarette"), categoryIcon("cylinder"))
    }

    @Test
    fun icon_everySeedKeyResolves() {
        // Semua ikon bawaan 22 kategori harus ada di pemilih ikon, supaya
        // pengguna bisa memilih ulang ikon yang sama saat menambah kategori.
        for (cat in SeedCategories.all) {
            assertTrue("ikon bawaan ${cat.icon} tidak ada di pemilih", CategoryCatalog.iconKeys.contains(cat.icon))
        }
    }

    @Test
    fun icon_everyOptionKeyResolvesToRealIcon() {
        // Tidak ada kunci pemilih yang jatuh ke ikon struk generik —
        // kecuali "receipt" itu sendiri.
        for (opt in CategoryCatalog.iconOptions) {
            val icon = categoryIcon(opt.key)
            if (opt.key != "receipt") {
                assertNotEquals("ikon ${opt.key} jatuh ke generik", Icons.Filled.Receipt, icon)
            }
        }
    }

    @Test
    fun icon_noDuplicateVectors() {
        // Dua kunci berbeda tidak boleh memakai gambar yang sama —
        // tiap pilihan ikon harus terlihat beda di pemilih.
        val vectors = CategoryCatalog.iconOptions.map { categoryIcon(it.key) }
        assertEquals(vectors.size, vectors.toSet().size)
    }

    @Test
    fun icon_noDuplicateKeys() {
        assertEquals(CategoryCatalog.iconOptions.size, CategoryCatalog.iconOptions.map { it.key }.toSet().size)
    }
}
