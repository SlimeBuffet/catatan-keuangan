package id.catatan.keuangan.data

import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import io.mockk.every
import io.mockk.mockk
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class Migration1To2Test {
    private lateinit var sqlite: SQLiteDatabase
    private lateinit var supportDb: SupportSQLiteDatabase

    @Before
    fun setUp() {
        sqlite = SQLiteDatabase.create(null)
        sqlite.execSQL(
            """
            CREATE TABLE categories (
                id INTEGER NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                kind TEXT NOT NULL,
                icon TEXT NOT NULL,
                color TEXT NOT NULL,
                isCustom INTEGER NOT NULL,
                createdAt INTEGER NOT NULL
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            CREATE TABLE bills (
                id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                presetKey TEXT NOT NULL,
                color TEXT NOT NULL
            )
            """.trimIndent()
        )
        supportDb = mockk()
        every { supportDb.execSQL(any<String>()) } answers {
            sqlite.execSQL(firstArg<String>())
        }
    }

    @After
    fun tearDown() {
        if (::sqlite.isInitialized) sqlite.close()
    }

    @Test
    fun migrationAddsSubcategoriesAndPreservesUnrelatedUserData() {
        sqlite.execSQL("INSERT INTO categories VALUES (2, 'Transport & Bensin', 'keluar', 'bike', '#2563EB', 0, 100)")
        sqlite.execSQL("INSERT INTO categories VALUES (5, 'Tagihan', 'keluar', 'receipt', '#7C5CBF', 0, 200)")
        sqlite.execSQL("INSERT INTO categories VALUES (9, 'Kategori Saya', 'keluar', 'star', '#7C5CBF', 1, 300)")

        sqlite.execSQL("INSERT INTO bills (presetKey, color) VALUES ('biznet', '#7C3AED')")
        sqlite.execSQL("INSERT INTO bills (presetKey, color) VALUES ('myrepublic', '#7C3AED')")
        sqlite.execSQL("INSERT INTO bills (presetKey, color) VALUES ('vidio', '#7C3AED')")
        sqlite.execSQL("INSERT INTO bills (presetKey, color) VALUES ('canva', '#7C3AED')")
        sqlite.execSQL("INSERT INTO bills (presetKey, color) VALUES ('disney-hotstar', '#111111')")
        sqlite.execSQL("INSERT INTO bills (presetKey, color) VALUES ('custom-provider', '#7C3AED')")

        MIGRATION_1_2.migrate(supportDb)

        val columns = mutableSetOf<String>()
        sqlite.rawQuery("PRAGMA table_info(categories)", null).use { cursor ->
            while (cursor.moveToNext()) columns += cursor.getString(cursor.getColumnIndexOrThrow("name"))
        }
        assertTrue(columns.contains("parentId"))

        assertEquals("Bensin", category(2).name)
        assertEquals(23L, category(2).parentId)
        assertEquals("#0F766E", category(5).color)
        assertEquals("#7C5CBF", category(9).color)

        assertEquals("Motor", category(23).name)
        assertEquals("Oli", category(24).name)
        assertEquals("Servis", category(25).name)
        assertEquals("Pajak & STNK", category(26).name)
        assertEquals("Parkir & Tol", category(27).name)
        assertEquals("Perawatan Diri", category(28).name)
        listOf(24L, 25L, 26L, 27L).forEach { assertEquals(23L, category(it).parentId) }
        assertTrue(category(28).parentId == null)

        assertEquals(
            mapOf(
                "biznet" to "#1D4ED8",
                "myrepublic" to "#BE185D",
                "vidio" to "#0EA5E9",
                "canva" to "#00C4CC",
                "disney-plus" to "#111111",
                "custom-provider" to "#7C3AED"
            ),
            billRows()
        )
    }

    @Test
    fun migrationDoesNotOverwriteUserCategoriesAndReparentsBuiltinsWhenSeedIdsCollide() {
        sqlite.execSQL("INSERT INTO categories VALUES (2, 'Transport & Bensin', 'keluar', 'bike', '#2563EB', 0, 100)")
        sqlite.execSQL("INSERT INTO categories VALUES (23, 'Kategori buatan pengguna', 'keluar', 'star', '#123456', 1, 400)")
        sqlite.execSQL("INSERT INTO categories VALUES (24, 'Kategori khusus lain', 'keluar', 'heart', '#654321', 1, 500)")

        MIGRATION_1_2.migrate(supportDb)

        assertEquals("Kategori buatan pengguna", category(23).name)
        assertEquals("#123456", category(23).color)
        assertEquals("Kategori khusus lain", category(24).name)
        assertEquals("#654321", category(24).color)

        val motorId = categoryByName("Motor").id
        assertTrue(motorId != 23L && motorId != 24L)
        assertEquals(motorId, category(2).parentId)
        listOf("Oli", "Servis", "Pajak & STNK", "Parkir & Tol").forEach { name ->
            assertEquals(motorId, categoryByName(name).parentId)
        }
        assertTrue(categoryByName("Perawatan Diri").parentId == null)
    }

    private data class CategoryRow(val id: Long, val name: String, val color: String, val parentId: Long?)

    private fun category(id: Long): CategoryRow =
        sqlite.rawQuery(
            "SELECT id, name, color, parentId FROM categories WHERE id = ?",
            arrayOf(id.toString())
        ).use { cursor ->
            check(cursor.moveToFirst()) { "Category $id was not created" }
            CategoryRow(
                id = cursor.getLong(0),
                name = cursor.getString(1),
                color = cursor.getString(2),
                parentId = if (cursor.isNull(3)) null else cursor.getLong(3)
            )
        }

    private fun categoryByName(name: String): CategoryRow =
        sqlite.rawQuery(
            "SELECT id, name, color, parentId FROM categories WHERE name = ? AND kind = 'keluar' ORDER BY id LIMIT 1",
            arrayOf(name)
        ).use { cursor ->
            check(cursor.moveToFirst()) { "Category $name was not created" }
            CategoryRow(
                id = cursor.getLong(0),
                name = cursor.getString(1),
                color = cursor.getString(2),
                parentId = if (cursor.isNull(3)) null else cursor.getLong(3)
            )
        }

    private fun billRows(): Map<String, String> =
        sqlite.rawQuery("SELECT presetKey, color FROM bills ORDER BY id", null).use { cursor ->
            buildMap {
                while (cursor.moveToNext()) put(cursor.getString(0), cursor.getString(1))
            }
        }
}
