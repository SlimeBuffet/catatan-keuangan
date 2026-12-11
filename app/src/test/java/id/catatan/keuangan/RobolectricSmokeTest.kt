package id.catatan.keuangan

import android.app.Application
import android.content.Context
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

// Smoke test Gelombang 1 — Robolectric 4.18.1 + MockK 1.14.13.
// Dijalankan LANGSUNG via JUnitCore (tools/run-unit-tests.sh), BUKAN via
// Gradle testDebugUnitTest (worker-nya mati di sandbox ini — lihat
// PIPELINE.md §6.4). Robolectric jalan mode offline:
//   -Drobolectric.offline=true
//   -Drobolectric.dependency.dir=<proyek>/tools/robolectric-deps
// (android-all-instrumented 15-robolectric-14663667-2-i7 sudah diunduh
// via curl; lihat tools/roots-test.README.md).
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RobolectricSmokeTest {

    /** Layanan kecil untuk membuktikan MockK: mock + stub + verify. */
    interface SalamService {
        fun sapa(nama: String): String
    }

    @Test
    fun application_tersedia_danResourceAppTerbaca() {
        val app: Application = RuntimeEnvironment.getApplication()
        assertNotNull(app)
        assertTrue("Package name dari manifest tidak boleh kosong", app.packageName.isNotBlank())
        assertEquals(app.getString(R.string.app_name), app.resources.getString(R.string.app_name))
        assertTrue("Resource logo app harus tersedia", R.drawable.jolly_logo != 0)
    }

    @Test
    fun application_context_dan_resources_tersedia() {
        val ctx: Context = RuntimeEnvironment.getApplication().applicationContext
        assertNotNull(ctx)
        assertNotNull(ctx.resources)
        assertTrue(ctx.resources.displayMetrics.density > 0f)
    }

    @Test
    fun mockk_mock_stub_dan_verify() {
        val salam = mockk<SalamService>()
        every { salam.sapa("Mbem") } returns "Halo, Mbem"
        assertEquals("Halo, Mbem", salam.sapa("Mbem"))
        verify(exactly = 1) { salam.sapa("Mbem") }
    }
}
