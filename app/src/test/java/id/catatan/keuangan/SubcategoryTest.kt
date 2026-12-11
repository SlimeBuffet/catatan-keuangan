package id.catatan.keuangan

import id.catatan.keuangan.data.Category
import id.catatan.keuangan.data.SeedCategories
import id.catatan.keuangan.data.SubcategoryIds
import id.catatan.keuangan.data.broadCategoriesForPicker
import id.catatan.keuangan.data.childCategoryIds
import id.catatan.keuangan.data.computeBuiltinBackfill
import id.catatan.keuangan.data.orderedCategoriesForPicker
import id.catatan.keuangan.data.topLevelCategoryId
import id.catatan.keuangan.util.guessCategoryId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Sub-kategori (Opsi B, code 6): Motor (23) + anak Bensin (2) / Oli (24) /
 * Servis (25) / Pajak & STNK (26) / Parkir & Tol (27) + Perawatan Diri (28).
 * Semua yang diuji di sini murni (tanpa database); migrasi Room 1→2 diuji
 * lewat build + alur aplikasi (ALTER TABLE tidak menghapus data).
 */
class SubcategoryTest {

    // ---- Seed baru ----

    @Test
    fun seed_hasMotorParentAndChildren() {
        val byId = SeedCategories.all.associateBy { it.id }
        val motor = byId[SubcategoryIds.MOTOR]!!
        assertEquals("Motor", motor.name)
        assertNull(motor.parentId)
        assertEquals(SubcategoryIds.MOTOR, byId[SubcategoryIds.BENSIN]!!.parentId)
        assertEquals(SubcategoryIds.MOTOR, byId[SubcategoryIds.OLI]!!.parentId)
        assertEquals(SubcategoryIds.MOTOR, byId[SubcategoryIds.SERVIS]!!.parentId)
        assertEquals(SubcategoryIds.MOTOR, byId[SubcategoryIds.PAJAK_STNK]!!.parentId)
        assertEquals(SubcategoryIds.MOTOR, byId[SubcategoryIds.PARKIR_TOL]!!.parentId)
    }

    @Test
    fun seed_bensinIsOldId2Renamed() {
        val bensin = SeedCategories.all.first { it.id == SubcategoryIds.BENSIN }
        assertEquals("Bensin", bensin.name)
        assertEquals("keluar", bensin.kind)
    }

    @Test
    fun seed_perawatanDiri_hasNoParent() {
        val pd = SeedCategories.all.first { it.id == SubcategoryIds.PERAWATAN_DIRI }
        assertEquals("Perawatan Diri", pd.name)
        assertNull(pd.parentId)
    }

    @Test
    fun seed_ids1to22_unchanged() {
        // Id bawaan lama tidak boleh bergeser (backup v3 + data lama).
        val byId = SeedCategories.all.associateBy { it.id }
        assertEquals("Makan & Minum", byId[1L]!!.name)
        assertEquals("Rokok", byId[19L]!!.name)
        assertEquals("Servis & Pajak Motor", byId[22L]!!.name)
        assertEquals(28, SeedCategories.all.size)
    }

    // ---- Backfill pengguna lama ----

    /** Simulasi DB pengguna lama: 22 kategori code 5 (tanpa parentId). */
    private fun oldUserCategories(): List<Category> = listOf(
        Category(1, "Makan & Minum", "keluar", "restaurant", "#E8720C"),
        Category(2, "Transport & Bensin", "keluar", "bike", "#2563EB"),
        Category(3, "Belanja", "keluar", "shopping-basket", "#1E9E6A"),
        Category(4, "Kesehatan", "keluar", "local-pharmacy", "#0284C7"),
        Category(5, "Tagihan", "keluar", "receipt", "#7C5CBF"),
        Category(6, "Rumah Tangga", "keluar", "cleaning-services", "#0E7C86"),
        Category(11, "Gaji", "masuk", "work", "#0B5D43")
    )

    @Test
    fun backfill_oldUser_getsMotorChildrenAndPerawatanDiri() {
        val inserts = computeBuiltinBackfill(oldUserCategories())
        val names = inserts.map { it.name }
        assertTrue(names.contains("Motor"))
        assertTrue(names.contains("Oli"))
        assertTrue(names.contains("Servis"))
        assertTrue(names.contains("Pajak & STNK"))
        assertTrue(names.contains("Parkir & Tol"))
        assertTrue(names.contains("Perawatan Diri"))
        // Bensin TIDAK disisipkan — id 2 sudah ada (namanya diubah jadi
        // "Bensin" oleh backfillBuiltins, transaksinya tidak pindah).
        assertTrue(names.none { it == "Bensin" })
    }

    @Test
    fun backfill_oldUser_usesSeedIdsWhenFree() {
        val inserts = computeBuiltinBackfill(oldUserCategories()).associateBy { it.name }
        assertEquals(23L, inserts["Motor"]!!.id)
        assertEquals(24L, inserts["Oli"]!!.id)
        assertEquals(28L, inserts["Perawatan Diri"]!!.id)
        // Anak menunjuk ke id Motor yang sebenarnya.
        assertEquals(23L, inserts["Oli"]!!.parentId)
    }

    @Test
    fun backfill_customOccupies23_motorGetsNextFreeId() {
        // Pengguna lama yang sudah punya kategori buatan id 23: Motor tidak
        // boleh menimpa kategori buatan itu — pakai id kosong berikutnya.
        val existing = oldUserCategories() + Category(23, "Kategori Saya", "keluar", "star", "#44403C", isCustom = true)
        val inserts = computeBuiltinBackfill(existing).associateBy { it.name }
        assertEquals(24L, inserts["Motor"]!!.id)
        assertEquals(24L, inserts["Oli"]!!.parentId)
        assertTrue(inserts.values.none { it.id == 23L })
    }

    @Test
    fun backfill_freshUser_getsNothing() {
        // Pengguna baru (seed penuh) tidak perlu sisipan apa pun.
        assertTrue(computeBuiltinBackfill(SeedCategories.all).isEmpty())
    }

    // ---- Pemilih berkelompok + roll-up ----

    @Test
    fun picker_parentFollowedByChildren() {
        val ordered = orderedCategoriesForPicker(SeedCategories.all, "keluar")
        val names = ordered.map { it.name }
        val motorIdx = names.indexOf("Motor")
        assertTrue(motorIdx >= 0)
        assertEquals("Bensin", names[motorIdx + 1])
        assertEquals("Oli", names[motorIdx + 2])
        assertEquals("Servis", names[motorIdx + 3])
        assertEquals("Pajak & STNK", names[motorIdx + 4])
        assertEquals("Parkir & Tol", names[motorIdx + 5])
    }

    @Test
    fun broadPickerShowsOnlyTopLevelGroups() {
        val all = SeedCategories.all + CompleteCategoryTaxonomy.additions
        val options = broadCategoriesForPicker(all, "keluar")
        assertTrue(options.any { it.name == "Makan & Minum" })
        assertTrue(options.any { it.name == "Rokok" })
        assertTrue(options.any { it.name == "Anak & Keluarga" })
        assertTrue(options.none { it.name == "Oli" || it.name == "Servis" || it.name == "Bahan Pokok" })
        assertTrue(options.all { it.parentId == null })
    }

    @Test
    fun topLevel_childResolvesToParent() {
        val byId = SeedCategories.all.associateBy { it.id }
        val oli = byId[SubcategoryIds.OLI]!!
        assertEquals(SubcategoryIds.MOTOR, topLevelCategoryId(oli, byId))
        assertEquals(SubcategoryIds.MOTOR, topLevelCategoryId(byId[SubcategoryIds.MOTOR]!!, byId))
    }

    @Test
    fun children_motorHasFive() {
        val children = childCategoryIds(SubcategoryIds.MOTOR, SeedCategories.all)
        assertEquals(listOf(2L, 24L, 25L, 26L, 27L), children)
    }

    // ---- Tebakan kategori struk ----

    @Test
    fun guess_vehicleCostsUseOneBroadGroup() {
        assertEquals(23, guessCategoryId("Oli Mesin 10W-40"))
        assertEquals(23, guessCategoryId("Bengkel Motor Jaya"))
        assertEquals(23, guessCategoryId("Servis Rutin"))
        assertEquals(23, guessCategoryId("Pajak STNK Tahunan"))
        assertEquals(23, guessCategoryId("Parkir Mall"))
        assertEquals(23, guessCategoryId("Tol Jagorawi"))
        assertEquals(23, guessCategoryId("Pertalite 2L"))
        assertEquals(23, guessCategoryId("Bensin Eceran"))
    }

    @Test
    fun guess_perawatanDiri_notRumahTangga() {
        // Perawatan diri masuk satu kelompok utama; sabun cuci masuk Rumah Tangga.
        assertEquals(28, guessCategoryId("Vaseline Body Lotion 400ml"))
        assertEquals(28, guessCategoryId("Sampo Clear 170ml"))
        assertEquals(28, guessCategoryId("Sabun Mandi Lifebuoy"))
        assertEquals(28, guessCategoryId("Pasta Gigi Pepsodent"))
        // Sabun CUCI tetap Rumah Tangga.
        assertEquals(6, guessCategoryId("Sabun Cuci Piring"))
        assertEquals(6, guessCategoryId("Deterjen Rinso"))
    }

    @Test
    fun guess_basicsStillWork() {
        assertEquals(16, guessCategoryId("Gas LPG 3kg"))
        assertEquals(17, guessCategoryId("Aqua Galon"))
        assertEquals(1, guessCategoryId("Beras 5kg"))
        assertEquals(19, guessCategoryId("Rokok Gudang Garam"))
        assertEquals(-1300, guessCategoryId("Gudang Garam"))
        assertEquals(1, guessCategoryId("Udang Segar"))
        assertEquals(-1002, guessCategoryId("Udang Segar"))
        assertEquals(-1300, guessCategoryId("Barang Tidak Dikenal Xyz"))
    }
}
