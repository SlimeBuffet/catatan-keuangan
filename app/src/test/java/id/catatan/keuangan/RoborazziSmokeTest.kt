package id.catatan.keuangan

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// Smoke test Gelombang 1 — Roborazzi 1.81.0 (screenshot minimal).
// API 1.81.0: captureRoboImage { konten Compose } — tanpa Compose rule,
// Roborazzi sendiri yang meluncurkan activity scenario + me-render konten.
// Komponennya dibuat DI DALAM file test ini (bukan di src/main) supaya
// tidak menyentuh source aplikasi: satu Box berisi teks Sisa Bulan Ini.
// Dijalankan LANGSUNG via JUnitCore (tools/run-unit-tests.sh).
// Golden image direkam saat run pertama:
//   ROBORAZZI_RECORD=1 ./tools/run-unit-tests.sh
// (melewatkan -Droborazzi.test.record=true ke JVM), lalu run berikutnya
// tanpa flag itu MEMVERIFIKASI gambar terhadap golden yang terekam.
// Butuh Robolectric Native Graphics (@GraphicsMode NATIVE) + artefak
// org.robolectric:nativeruntime (dep compile shadows-framework 4.18.1)
// + nativeruntime-dist-compat (berisi .so linux-x86_64).
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class RoborazziSmokeTest {

    @Test
    fun kartu_sisa_uang_sederhana() {
        captureRoboImage {
            Box(modifier = Modifier.padding(16.dp)) {
                Text("Sisa Bulan Ini: Rp 1.250.000")
            }
        }
    }
}
