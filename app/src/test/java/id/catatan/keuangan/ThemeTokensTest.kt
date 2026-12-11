package id.catatan.keuangan

import androidx.compose.ui.graphics.Color
import id.catatan.keuangan.data.BillPresets
import id.catatan.keuangan.data.SeedCategories
import id.catatan.keuangan.data.isPurpleHex
import id.catatan.keuangan.ui.AbuMuda
import id.catatan.keuangan.ui.AbuTeks
import id.catatan.keuangan.ui.BiruAksen
import id.catatan.keuangan.ui.BiruMuda
import id.catatan.keuangan.ui.Garis
import id.catatan.keuangan.ui.Latar
import id.catatan.keuangan.ui.LightColors
import id.catatan.keuangan.ui.Merah
import id.catatan.keuangan.ui.MerahTeks
import id.catatan.keuangan.ui.Navy
import id.catatan.keuangan.ui.Slate
import id.catatan.keuangan.ui.Tinta
import id.catatan.keuangan.ui.adaptiveMoneyFontSize
import id.catatan.keuangan.ui.brandColor
import id.catatan.keuangan.ui.contrastRatio
import id.catatan.keuangan.ui.initialTextColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Token warna arah C "Kontemporer" (code 8, 2026-12-07, keputusan pengguna):
 * Minimalism & Swiss Style light — navy #0F172A, slate #334155, biru
 * #0369A1, latar #F8FAFC, kartu putih, garis #E2E8F0, teks #020617/#475569,
 * destruktif #DC2626. Menggantikan palet lama "Buku kas" (Krem #FAF7F2,
 * HijauTua #14532D, Plus Jakarta Sans).
 *
 * Seperti sebelumnya: default lightColorScheme() mengandung ungu
 * (secondaryContainer #E8DEF8, surfaceContainerLow #F7F2FA,
 * surfaceContainerHigh #ECE6F0, inverseSurface #322F35) — test ini
 * mengunci bahwa semua token turunan di-override ke palet arah C.
 * Aturan sentuh: NATIVE 48dp (preceden code 7) — pengecualian 36px
 * DESIGN.md adalah untuk aplikasi WEB dan TIDAK berlaku di APK.
 */
class ThemeTokensTest {

    @Test
    fun colorScheme_directionC_noPurpleDefaults() {
        assertEquals(Navy, LightColors.primary)
        assertEquals(Color.White, LightColors.onPrimary)
        assertEquals(BiruMuda, LightColors.primaryContainer)
        assertEquals(Navy, LightColors.onPrimaryContainer)
        assertEquals(Slate, LightColors.secondary)
        assertEquals(BiruMuda, LightColors.secondaryContainer)
        assertEquals(Navy, LightColors.onSecondaryContainer)
        assertEquals(Navy, LightColors.tertiary)
        assertEquals(BiruMuda, LightColors.tertiaryContainer)
        assertEquals(Navy, LightColors.onTertiaryContainer)
        assertEquals(Latar, LightColors.background)
        assertEquals(Tinta, LightColors.onBackground)
        assertEquals(Color.White, LightColors.surface)
        assertEquals(AbuMuda, LightColors.surfaceVariant)
        assertEquals(AbuTeks, LightColors.onSurfaceVariant)
        assertEquals(Navy, LightColors.surfaceTint)
        assertEquals(Tinta, LightColors.inverseSurface)
        assertEquals(Latar, LightColors.inverseOnSurface)
        assertEquals(BiruMuda, LightColors.inversePrimary)
        assertEquals(Merah, LightColors.error)
        assertEquals(Color.White, LightColors.onError)
        assertEquals(MerahTeks, LightColors.onErrorContainer)
        assertEquals(Garis, LightColors.outline)
        assertEquals(AbuMuda, LightColors.outlineVariant)
        assertEquals(AbuMuda, LightColors.surfaceDim)
        assertEquals(Color.White, LightColors.surfaceContainerLow)
        assertEquals(AbuMuda, LightColors.surfaceContainer)
        assertEquals(Color.White, LightColors.surfaceContainerHigh)
    }

    // ---- Arah C: semua pasangan teks/latar lolos 4,5:1 (dihitung WCAG 2.2) ----

    @Test
    fun contrastRatio_directionC_allPairsPass() {
        // Teks utama/sekunder di latar.
        assertTrue(contrastRatio("#020617", "#F8FAFC") >= 4.5) // Tinta di Latar 19,28:1
        assertTrue(contrastRatio("#475569", "#F8FAFC") >= 4.5) // AbuTeks di Latar 7,24:1
        assertTrue(contrastRatio("#0F172A", "#F8FAFC") >= 4.5) // Navy di Latar 17,06:1
        assertTrue(contrastRatio("#334155", "#F8FAFC") >= 4.5) // Slate di Latar 9,90:1
        // Masuk (biru aksen) di putih/latar.
        assertTrue(contrastRatio("#0369A1", "#FFFFFF") >= 4.5) // BiruAksen di putih 5,93:1
        assertTrue(contrastRatio("#0369A1", "#F8FAFC") >= 4.5) // BiruAksen di Latar 5,67:1
        // Keluar (merah) di putih — 4,83:1, lolos.
        assertTrue(contrastRatio("#DC2626", "#FFFFFF") >= 4.5)
        // Putih di atas tombol primer/aksen.
        assertTrue(contrastRatio("#FFFFFF", "#0F172A") >= 4.5) // putih di Navy 17,85:1
        assertTrue(contrastRatio("#FFFFFF", "#0369A1") >= 4.5) // putih di BiruAksen 5,93:1
        // Drawer aktif: Navy di BiruMuda 15,56:1.
        assertTrue(contrastRatio("#0F172A", "#E0F2FE") >= 4.5)
    }

    @Test
    fun contrastRatio_merahTeksNeededOnLightRed() {
        // #DC2626 di atas MerahMuda hanya 3,95:1 — GAGAL sebagai teks kecil.
        // Itulah alasan MerahTeks #B91C1C (5,30:1) dipakai untuk teks di
        // atas kartu MerahMuda (peringatan Beranda, izin kamera ditolak).
        assertTrue(contrastRatio("#DC2626", "#FEE2E2") < 4.5)
        assertTrue(contrastRatio("#B91C1C", "#FEE2E2") >= 4.5)
    }

    // ---- Guard: tidak ada lagi nama token / huruf arah lama di kode ----

    @Test
    fun noOldDirectionTokens_remain() {
        val srcRoot = findMainSourceRoot()
        val forbidden = listOf(
            "HijauTua", "HijauMuda", "MerahBata", "Krem", "AbuHangat",
            "PlusJakartaSans", "plus_jakarta"
        )
        val hits = srcRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .flatMap { file ->
                file.readLines().mapIndexed { index, line -> Triple(file.name, index + 1, line) }
            }
            .filter { (_, _, line) -> forbidden.any { name -> name in line } }
            .toList()
        assertTrue("nama token/huruf arah lama masih ada: $hits", hits.isEmpty())
    }

    @Test
    fun noOldPaletteHex_inXmlResources() {
        // Koreksi code 8 (2026-12-07): guard lama hanya memindai file Kotlin,
        // sehingga themes.xml lolos dengan palet lama (#14532D, #FAF7F2).
        // windowBackground itulah yang tampil saat cold start — pengguna
        // melihat kilasan krem lama sebelum UI arah C digambar.
        // Pengecualian: icon_colors.xml — ic_launcher_background #14532D
        // adalah latar HIJAU KARTU ikon launcher (brand Jolly), bukan warna
        // tema UI; ikon launcher memang tetap hijau tua.
        val valuesRoot = findResValuesRoot()
        val forbiddenHex = listOf("#14532D", "#FAF7F2")
        val excluded = setOf("icon_colors.xml")
        val hits = valuesRoot.listFiles()
            ?.filter { it.isFile && it.extension == "xml" && it.name !in excluded }
            .orEmpty()
            .flatMap { file ->
                file.readLines().mapIndexed { index, line -> Triple(file.name, index + 1, line) }
            }
            .filter { (_, _, line) ->
                forbiddenHex.any { hex -> hex in line.uppercase() }
            }
            .toList()
        assertTrue("hex palet lama masih ada di XML resource: $hits", hits.isEmpty())
    }

    @Test
    fun themeXml_usesDirectionC() {
        // themes.xml harus memakai token arah C — ini yang dibaca sistem
        // untuk jendela launch sebelum Compose sempat menggambar.
        val themes = File(findResValuesRoot(), "themes.xml")
        assertTrue("themes.xml tidak ada", themes.isFile)
        val text = themes.readText()
        assertTrue("colorPrimary themes.xml harus #0F172A (Navy)", "#0F172A" in text)
        assertTrue("windowBackground themes.xml harus #F8FAFC (Latar)", "#F8FAFC" in text)
    }

    private fun findResValuesRoot(): File {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (dir != null) {
            val candidate = File(dir, "app/src/main/res/values")
            if (candidate.isDirectory) return candidate
            dir = dir.parentFile
        }
        throw AssertionError(
            "tidak menemukan app/src/main/res/values dari user.dir=${System.getProperty("user.dir")}"
        )
    }

    private fun findMainSourceRoot(): File {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (dir != null) {
            val candidate = File(dir, "app/src/main/java")
            if (candidate.isDirectory) return candidate
            dir = dir.parentFile
        }
        throw AssertionError(
            "tidak menemukan app/src/main/java dari user.dir=${System.getProperty("user.dir")}"
        )
    }

    // ---- P0-1: ungu tidak boleh bocor lewat data (seed / preset / brand) ----

    @Test
    fun seedColors_haveNoPurple() {
        for (cat in SeedCategories.all) {
            assertFalse("kategori ${cat.name} warnanya ungu: ${cat.color}", isPurpleHex(cat.color))
        }
    }

    @Test
    fun billPresetColors_haveNoPurple() {
        for (p in BillPresets.all) {
            assertFalse("preset ${p.label} warnanya ungu: ${p.color}", isPurpleHex(p.color))
        }
    }

    @Test
    fun brandColors_haveNoPurple() {
        // Semua kunci bank/e-wallet yang dikenal — OVO sengaja diganti Tinta
        // (keputusan audit §4 no. 2), jadi tidak ada lagi ungu di sini.
        val keys = listOf(
            "bca", "bri", "mandiri", "bni", "btn", "cimb", "danamon", "permata",
            "bsi", "jago", "seabank", "gopay", "dana", "ovo", "shopeepay",
            "linkaja", "tunai"
        )
        for (key in keys) {
            assertFalse("brand $key warnanya ungu: ${brandColor(key)}", isPurpleHex(brandColor(key)))
        }
    }

    @Test
    fun isPurpleHex_detectsKnownPurples() {
        assertTrue(isPurpleHex("#7C5CBF")) // Tagihan lama
        assertTrue(isPurpleHex("#7C3AED")) // preset lama Biznet dkk
        assertTrue(isPurpleHex("#4C3494")) // OVO asli
        assertFalse(isPurpleHex("#0F766E")) // pengganti Tagihan (teal tua)
        assertFalse(isPurpleHex("#1D4ED8")) // biru Motor/Disney+
        assertFalse(isPurpleHex("#DB2777")) // pink Perawatan Diri
    }

    // ---- P0-7: huruf chip brand terbaca di brand terang ----

    @Test
    fun initialTextColor_brightBrands_useTinta() {
        // Kontras putih di bawah 4,5:1 — huruf harus Tinta.
        assertEquals(Tinta, initialTextColor("#FFD100")) // Jago 1,46:1
        assertEquals(Tinta, initialTextColor("#FACC15")) // PLN 1,53:1
        assertEquals(Tinta, initialTextColor("#00AED6")) // GoPay 2,62:1
        assertEquals(Tinta, initialTextColor("#FF6B00")) // SeaBank 2,86:1
        assertEquals(Tinta, initialTextColor("#00A651")) // Permata 3,19:1
        assertEquals(Tinta, initialTextColor("#F15A23")) // BNI 3,37:1
        assertEquals(Tinta, initialTextColor("#108EE9")) // DANA 3,46:1
        assertEquals(Tinta, initialTextColor("#EE4D2D")) // ShopeePay 3,66:1
        assertEquals(Tinta, initialTextColor("#009444")) // Danamon 3,95:1
        assertEquals(Tinta, initialTextColor("#ED1C24")) // CIMB 4,38:1
    }

    @Test
    fun initialTextColor_darkBrands_useWhite() {
        assertEquals(Color.White, initialTextColor("#0060AF")) // BCA
        assertEquals(Color.White, initialTextColor("#00529C")) // BRI
        assertEquals(Color.White, initialTextColor("#003D79")) // Mandiri
        assertEquals(Color.White, initialTextColor("#1C1917")) // OVO (chip Tinta)
    }

    @Test
    fun contrastRatio_sanity() {
        // Putih vs hitam = 21:1; putih vs putih = 1:1.
        assertTrue(contrastRatio("#FFFFFF", "#000000") > 20.0)
        assertTrue(contrastRatio("#FFFFFF", "#FFFFFF") < 1.01)
        // KuningTeks lolos, KuningCuti sebagai teks tidak.
        assertTrue(contrastRatio("#854D0E", "#FFFFFF") >= 4.5)
        assertTrue(contrastRatio("#CA8A04", "#FFFFFF") < 4.5)
    }

    // ---- P1-10: ukuran huruf adaptif angka uang ----

    @Test
    fun adaptiveMoneyFontSize_shortStays34() {
        assertEquals(34, adaptiveMoneyFontSize("Rp 1.250.000"))
        assertEquals(34, adaptiveMoneyFontSize("Rp 999.999.999"))
    }

    @Test
    fun adaptiveMoneyFontSize_longShrinks() {
        assertEquals(28, adaptiveMoneyFontSize("Rp 1.250.000.000")) // 16 huruf
        assertEquals(24, adaptiveMoneyFontSize("Rp 123.500.000.000")) // 18 huruf
    }
}
