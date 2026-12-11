package id.catatan.keuangan

import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

// Pendamping JollyLogoCrashTest (tanpa compose rule — sengaja dipisah:
// rule MainActivity di kelas compose akan gagal saat launch sebelum
// perbaikan, dan kegagalan itu tidak boleh menutupi RED test-test ini,
// yang masing-masing harus gagal karena alasannya sendiri).
//
// - jollyLogo_adalahBitmapRaster: SEBELUM perbaikan getIdentifier
//   mengembalikan 0 (resource belum ada) -> RED; sesudah perbaikan
//   resource ada dan terbukti BitmapDrawable -> GREEN.
// - tidakAdaPainterResourceYangMemakaiMipmap: SEBELUM perbaikan ada 3
//   hit (ketiga call site, termasuk kepala drawer MainActivity.kt:264
//   yang tidak di-render di test compose) -> RED; sesudah perbaikan
//   0 hit -> GREEN. Drawer memakai pola Image + painterResource yang
//   persis sama dengan kedua layar yang di-render, dan mekanisme crash
//   ini murni soal tipe resource — jadi dua render test (membuktikan
//   resource baru aman di painterResource) + guard ini (membuktikan
//   tidak ada lagi painterResource(R.mipmap...)) bersama-sama membuktikan
//   ketiga call site tidak lagi crash. Render AppRoot utuh tidak dipakai:
//   butuh state login + navigasi penuh, dan tidak menambah bukti soal
//   mekanisme crash ini.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class JollyLogoResourceTest {

    @Test
    fun jollyLogo_adalahBitmapRaster_bukanAdaptiveIcon() {
        val ctx = RuntimeEnvironment.getApplication().applicationContext
        // Gunakan resource ID yang dihasilkan saat compile, bukan
        // getIdentifier(packageName) karena Robolectric dapat memberi test
        // context package suffix .test walaupun resource app tetap ada.
        val drawable = ctx.resources.getDrawable(R.drawable.jolly_logo, null)
        assertTrue("jolly_logo harus bitmap raster (PNG)", drawable is BitmapDrawable)
        assertFalse("jolly_logo tidak boleh adaptive icon", drawable is AdaptiveIconDrawable)
    }

    @Test
    fun tidakAdaPainterResourceYangMemakaiMipmap() {
        val srcRoot = findMainSourceRoot()
        val hits = srcRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .flatMap { file ->
                file.readLines().mapIndexed { index, line -> Triple(file.name, index + 1, line) }
            }
            .filter { (_, _, line) -> "painterResource" in line && "R.mipmap" in line }
            .toList()
        assertTrue("painterResource(R.mipmap...) masih ada: $hits", hits.isEmpty())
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
}
