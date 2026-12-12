package id.catatan.keuangan

import androidx.compose.ui.text.font.FontFamily
import id.catatan.keuangan.ui.Outfit
import id.catatan.keuangan.ui.WorkSans
import id.catatan.keuangan.ui.appTypography
import id.catatan.keuangan.ui.chooseBodyFontFamily
import id.catatan.keuangan.ui.chooseFontFamily
import id.catatan.keuangan.ui.useBrandFont
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * Pengaman huruf brand (crash 2026-12-06): bila huruf brand gagal
 * dimuat, aplikasi harus jatuh ke huruf sistem, bukan menutup.
 * Test ini memakai fungsi murni chooseFontFamily/appTypography — tanpa
 * Resources Android — jadi jalan di gerbang JUnit langsung.
 *
 * Arah C (code 8, 2026-12-07): huruf brand kini DUA keluarga — Outfit
 * (judul + angka uang) dan Work Sans (isi) — menggantikan Plus Jakarta
 * Sans. Keduanya berkas TTF statis (Regular 400 + Bold 700), OFL,
 * self-hosted, dilindungi keep.xml, dengan probe di MainActivity.onCreate
 * dan fallback huruf sistem.
 */
class FontFallbackTest {

    @Test
    fun chooseFontFamily_brandAvailable_returnsBrand() {
        assertEquals(Outfit, chooseFontFamily(true))
        assertEquals(WorkSans, chooseBodyFontFamily(true))
    }

    @Test
    fun chooseFontFamily_brandMissing_returnsSystemFont() {
        assertEquals(FontFamily.Default, chooseFontFamily(false))
        assertNotEquals(Outfit, chooseFontFamily(false))
        assertEquals(FontFamily.Default, chooseBodyFontFamily(false))
        assertNotEquals(WorkSans, chooseBodyFontFamily(false))
    }

    @Test
    fun typography_followsBrandFlag() {
        useBrandFont = true
        val withBrand = appTypography()
        assertEquals(Outfit, withBrand.headlineSmall.fontFamily)
        assertEquals(Outfit, withBrand.titleLarge.fontFamily)
        assertEquals(Outfit, withBrand.labelLarge.fontFamily)
        assertEquals(WorkSans, withBrand.bodyLarge.fontFamily)
        assertEquals(WorkSans, withBrand.bodyMedium.fontFamily)
        assertEquals(WorkSans, withBrand.bodySmall.fontFamily)

        useBrandFont = false
        val fallback = appTypography()
        assertEquals(FontFamily.Default, fallback.headlineSmall.fontFamily)
        assertEquals(FontFamily.Default, fallback.titleLarge.fontFamily)
        assertEquals(FontFamily.Default, fallback.labelLarge.fontFamily)
        assertEquals(FontFamily.Default, fallback.bodyLarge.fontFamily)
        assertEquals(FontFamily.Default, fallback.bodyMedium.fontFamily)
        assertEquals(FontFamily.Default, fallback.bodySmall.fontFamily)

        // Kembalikan default supaya test lain tidak terpengaruh.
        useBrandFont = true
    }
}
