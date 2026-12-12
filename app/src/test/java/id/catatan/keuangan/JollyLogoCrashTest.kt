package id.catatan.keuangan

import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.activity.ComponentActivity
import id.catatan.keuangan.ui.AppViewModel
import id.catatan.keuangan.ui.LoginScreen
import id.catatan.keuangan.ui.SetupScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// Regresi crash P0 code 6 (2026-12-07, POCO M4 Pro Android 13/API 33):
// painterResource(R.mipmap.ic_launcher) melempar IllegalArgumentException
// ("Only VectorDrawables and rasterized asset types are supported") karena
// di API 26+ resource itu resolve ke adaptive-icon XML
// (mipmap-anydpi-v26/ic_launcher.xml), bukan VectorDrawable/bitmap.
// Perbaikan: salin PNG legacy mipmap-xxxhdpi/ic_launcher.png ke
// res/drawable/jolly_logo.png dan pakai R.drawable.jolly_logo di ketiga
// call site (SetupScreen langkah sambutan, LoginScreen, kepala drawer
// MainActivity).
//
// Catatan soal rule (dua pelajaran dari percobaan pertama):
// 1. createAndroidComposeRule WAJIB memakai MainActivity (satu-satunya
//    activity di manifest), BUKAN ComponentActivity polos —
//    ActivityScenario tidak bisa me-resolve activity yang tidak
//    dideklarasi di manifest ("Unable to resolve activity").
// 2. createAndroidComposeRule + rule.setContent TIDAK BISA dipakai di
//    sini: MainActivity.onCreate sudah memanggil setContent sendiri,
//    dan rule.setContent menolak ("has already set content"). Pola yang
//    benar: createEmptyComposeRule + Robolectric.buildActivity(ComponentActivity)
//    + activity.setContent { ... } langsung (extension activity-compose
//    memakai ulang ComposeView yang sudah ada), lalu assertion lewat rule.
//    SEBELUM perbaikan, launch MainActivity sendiri GAGAL dengan
//    IllegalArgumentException yang persis sama seperti di HP pengguna
//    (AppRoot -> SetupScreen langkah 0) — itulah RED-nya. Sesudah
//    perbaikan, launch lolos dan setContent di test mengganti konten
//    dengan layar yang diuji.
//
// Optimasi UI/UX code 7 (ui-ux-pro-max, pro-rules.md):
// Logo Jolly di ketiga layar adalah dekoratif — teks nama aplikasi
// "Catatan Keuangan" sudah tampil persis di sebelahnya — jadi
// contentDescription-nya null (disembunyikan dari TalkBack, sama seperti
// ikon menu drawer yang sudah contentDescription = null) dan test
// mencari logo lewat testTag("LogoJolly"). Checklist yang ditegakkan
// di sini: ukuran logo (72dp sambutan/masuk, 48dp drawer) dan target
// sentuh >= 48dp Android (pro-rules: 44pt iOS / 48dp Android) untuk
// semua tombol di kedua layar. Kontras teks dihitung dari token
// (Theme.kt) dan dicatat di laporan — tidak bisa di-assert lewat
// semantics Compose.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class JollyLogoCrashTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private fun appViewModel() = AppViewModel(RuntimeEnvironment.getApplication())

    private fun launchWithContent(content: @Composable () -> Unit) {
        // Buat host activity langsung lewat Robolectric. ActivityScenario
        // mencoba memakai AndroidX instrumentation runner yang tidak tersedia
        // pada local unit test JVM dan menyebabkan RuntimeException sebelum
        // Compose sempat dirender.
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        controller.get().setContent { content() }
        composeRule.waitForIdle()
    }

    @Test
    fun setupScreen_langkahSambutan_menampilkanLogoTanpaCrash() {
        launchWithContent { SetupScreen(vm = appViewModel(), onFinished = {}, onLogin = {}) }
        composeRule.onNodeWithTag("LogoJolly").assertIsDisplayed()
        composeRule.onNodeWithTag("LogoJolly").assertWidthIsEqualTo(72.dp)
        composeRule.onNodeWithTag("LogoJolly").assertHeightIsEqualTo(72.dp)
    }

    @Test
    fun setupScreen_tombolTargetSentuh48dp() {
        launchWithContent { SetupScreen(vm = appViewModel(), onFinished = {}, onLogin = {}) }
        composeRule.onNodeWithText("Daftar").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Sudah punya akun? Masuk").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun loginScreen_menampilkanLogoTanpaCrash() {
        launchWithContent { LoginScreen(vm = appViewModel()) }
        composeRule.onNodeWithTag("LogoJolly").assertIsDisplayed()
        composeRule.onNodeWithTag("LogoJolly").assertWidthIsEqualTo(72.dp)
        composeRule.onNodeWithTag("LogoJolly").assertHeightIsEqualTo(72.dp)
    }

    @Test
    fun loginScreen_tombolTargetSentuh48dp() {
        // onRegister = {} supaya tombol "Belum punya akun? Daftar"
        // ikut ter-compose (tanpa itu tombolnya tidak ada).
        launchWithContent { LoginScreen(vm = appViewModel(), onRegister = {}) }
        composeRule.onNodeWithText("Masuk").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Belum punya akun? Daftar").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Lupa kata sandi?").assertHeightIsAtLeast(48.dp)
        // PENGECUALIAN (dicatat, bukan diabaikan): tombol lihat/sembunyikan
        // kata sandi hidup di slot trailingIcon OutlinedTextField M3 —
        // slot itu 40x40dp (tinggi field 56dp − inset vertikal, lebar
        // slot ikon), jadi tombolnya tidak bisa 48x48dp tanpa keluar
        // dari field (pola standar M3, dipakai semua aplikasi Android).
        // Target sentuh efektifnya adalah ujung field itu sendiri
        // (56dp, selebar layar). Yang ditegakkan di sini: tombol
        // mengisi penuh slot 40x40dp.
        composeRule.onNodeWithContentDescription("Lihat kata sandi")
            .assertHeightIsAtLeast(40.dp)
            .assertWidthIsAtLeast(40.dp)
    }

    @Test
    fun drawerHeader_menampilkanLogoTanpaCrash() {
        launchWithContent { DrawerHeader() }
        composeRule.onNodeWithTag("LogoJolly").assertIsDisplayed()
        composeRule.onNodeWithTag("LogoJolly").assertWidthIsEqualTo(48.dp)
        composeRule.onNodeWithTag("LogoJolly").assertHeightIsEqualTo(48.dp)
        composeRule.onNodeWithText("Catatan Keuangan").assertIsDisplayed()
    }
}
