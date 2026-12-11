package id.catatan.keuangan

import id.catatan.keuangan.data.Category
import id.catatan.keuangan.data.CategoryCatalog
import id.catatan.keuangan.data.CompleteCategoryTaxonomy
import id.catatan.keuangan.data.SeedCategories
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryTaxonomyTest {

    @Test
    fun additionalIds_areUniqueAndDoNotOverlapLegacyOrCustomRange() {
        val additions = CompleteCategoryTaxonomy.additions
        val ids = additions.map { it.id }

        assertEquals("ID taksonomi harus unik", ids.size, ids.toSet().size)
        assertTrue("ID tambahan harus negatif agar tidak menabrak ID lama/custom", ids.all { it < 0L })
        assertTrue("ID tambahan tidak boleh berulang dengan seed", ids.none { id -> SeedCategories.all.any { it.id == id } })
    }

    @Test
    fun everyAdditionalCategoryUsesKnownIconKey() {
        val unknown = CompleteCategoryTaxonomy.additions
            .filterNot { it.icon in CategoryCatalog.iconKeys }
            .map { "${it.name}:${it.icon}" }

        assertTrue("Ikon kategori belum dipetakan di Theme.kt: $unknown", unknown.isEmpty())
    }

    @Test
    fun additionsAreBroadTopLevelGroups_notProductDetails() {
        assertTrue(CompleteCategoryTaxonomy.additions.size <= 10)
        assertTrue(CompleteCategoryTaxonomy.additions.all { it.parentId == null })
        val labels = CompleteCategoryTaxonomy.additions.map { it.name }
        assertTrue(labels.contains("Anak & Keluarga"))
        assertTrue(labels.contains("Perjalanan & Liburan"))
        assertTrue(labels.none { it.contains("Udang", ignoreCase = true) || it.contains("Rokok Gudang", ignoreCase = true) })
    }

    @Test
    fun everyParentExistsInSeedOrAdditionalTaxonomy() {
        val allIds = (SeedCategories.all + CompleteCategoryTaxonomy.additions)
            .map { it.id }
            .toSet()
        val broken = CompleteCategoryTaxonomy.additions
            .filter { it.parentId != null && it.parentId !in allIds }
            .map { "${it.name} -> ${it.parentId}" }

        assertTrue("Induk kategori tidak ada: $broken", broken.isEmpty())
    }

    @Test
    fun missingFrom_isIdempotentForFreshInstall() {
        val firstInsert = CompleteCategoryTaxonomy.missingFrom(SeedCategories.all)
        val secondInsert = CompleteCategoryTaxonomy.missingFrom(SeedCategories.all + firstInsert)

        assertTrue("Seeding kedua tidak boleh menambah kategori duplikat", secondInsert.isEmpty())
    }

    @Test
    fun missingFrom_preservesUserCategoryWithSameName() {
        val userCategory = Category(
            id = 900L,
            name = "Skincare",
            kind = "keluar",
            icon = "spa",
            color = "#DB2777",
            isCustom = true
        )
        val existing = SeedCategories.all + userCategory
        val missing = CompleteCategoryTaxonomy.missingFrom(existing)

        assertTrue(
            "Nama kategori milik pengguna tidak boleh diduplikasi",
            missing.none { it.kind == "keluar" && it.name == "Skincare" }
        )
    }

    @Test
    fun existingCustomPositiveIdsAreNeverReassigned() {
        val existing = SeedCategories.all + Category(
            id = 29L,
            name = "Kategori Pengguna",
            kind = "keluar",
            icon = "layout-grid",
            color = "#78716C",
            isCustom = true
        )
        val inserted = CompleteCategoryTaxonomy.missingFrom(existing)

        assertTrue(inserted.none { it.id == 29L })
        assertEquals(29L, existing.last().id)
    }

    @Test
    fun allTaxonomyNamesAreUniqueWithinTheirKind() {
        val categories = SeedCategories.all + CompleteCategoryTaxonomy.additions
        val duplicateNames = categories
            .groupBy { it.kind to it.name.trim().lowercase() }
            .filterValues { it.size > 1 }
            .keys

        assertTrue("Nama kategori ganda: $duplicateNames", duplicateNames.isEmpty())
    }
}
