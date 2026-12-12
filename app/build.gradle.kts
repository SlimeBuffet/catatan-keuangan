// Android application module for Catatan Keuangan.
// Dependency versions are pinned centrally in gradle/libs.versions.toml.
// Plugin and library resolution uses public repositories in settings.gradle.kts;
// maven-local is retained as an optional cache for the offline developer pipeline.
// Reproducible CI build: .github/workflows/android-ci.yml (JDK 21, Gradle 9.9.3,
// Android SDK 36 / Build Tools 36.0.0). See README.md and PIPELINE.md.
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.process.CommandLineArgumentProvider
import java.io.File
import org.gradle.api.tasks.testing.Test

plugins {
    alias(libs.plugins.android.application)
    // AGP 9.0+ SUDAH mengandung dukungan Kotlin bawaan (kotl.in/gradle/agp-built-in-kotlin):
    // plugin 'org.jetbrains.kotlin.android' DILARANG dipakai lagi — AGP menolak
    // build bila plugin itu masih diterapkan. Plugin compiler compose +
    // serialization + KSP tetap diterapkan sendiri di bawah.
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "id.catatan.keuangan"
    // Baseline CI-proven saat ini: compileSdk 36 + Build Tools 36.0.0.
    // Android 17/API 37 sekarang tersedia sebagai SDK preview dan dapat diakses
    // dengan AGP yang sesuai; ini belum alasan otomatis menaikkan toolchain.
    // Pertahankan targetSdk 36 sampai perilaku runtime Android 17 diuji pada
    // perangkat. Kandidat toolchain dan dependency dicatat di UPGRADE-PREP.md.
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "id.catatan.keuangan"
        minSdk = 26
        targetSdk = 36
        versionCode = 8 // Arah C "Kontemporer" (code 8)
        versionName = "1.0.0"
        // Hanya dua ABI ARM yang dipakai HP Android modern (POCO arm64).
        // x86/x86_64 dibuang: ML Kit membawa ~11 MB native lib per ABI.
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    // Signing release — kredensial HANYA dari environment, tidak pernah
    // ditulis di file. Keystore: ~/workspace/apk-catatan-keuangan/release.keystore
    // (alias "keuangan"). Build release dijalankan dengan:
    //   KEYSTORE_PASSWORD=<redacted>
    //       ./tools/run-gradle.sh assembleRelease bundleRelease
    // Tanpa keystore yang sama + password yang sama, aplikasi TIDAK BISA
    // di-update di Play Store nanti. Simpan keduanya baik-baik.
    signingConfigs {
        create("release") {
            // file() di sini relatif ke direktori modul app/, jadi keystore
            // di root proyek ditulis "../release.keystore".
            storeFile = file("../release.keystore")
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS") ?: "keuangan"
            keyPassword = System.getenv("KEY_PASSWORD")
        }
        // Debug dipasangkan ke keystore proyek (debug.keystore) — BUKAN ke
        // ~/.android/debug.keystore bawaan Android. Alasannya (2026-12-06):
        // kunci debug bawaan tinggal di /root/.android yang TIDAK persisten
        // (hilang saat VM di-reset), sehingga build code 5 memakai kunci
        // debug yang BERBEDA dengan code 4 — update langsung dari code 4
        // ke code 5 ditolak Android ("signatures do not match") dan
        // pengguna harus hapus dulu + pulihkan dari cadangan. Dengan
        // keystore proyek ini (tersimpan di ~/workspace yang persisten),
        // code 6+ memakai kunci yang SAMA dengan code 5 dan bisa ditimpa
        // langsung. Ini kunci DEBUG bawaan Android (alias androiddebugkey,
        // password "android" — kredensial default publik, bukan rahasia),
        // BUKAN keystore release: Play Store tetap butuh keystore release
        // + password pilihan pengguna nanti.
        getByName("debug") {
            storeFile = file("../debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            // Kecilkan: R8 buang kode tak terpakai + hapus resource tak terpakai.
            // Keep rules: app/proguard-rules.pro (+ aturan bawaan tiap pustaka).
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }

    testOptions {
        // Robolectric needs the merged app manifest and compiled Android
        // resources on the local unit-test runtime classpath.
        unitTests.isIncludeAndroidResources = true
    }

    // Lint (code 6): lint-gradle 32.5.3 SUDAH ada di repo Maven lokal
    // (diunduh via fetch-deps.py 2026-12-07) dan `lintDebug` jalan —
    // Lint error harus memblokir gerbang; warning/hint tetap dilaporkan
    // sebagai artifact untuk triage dan tidak dihapus secara massal.
    // checkReleaseBuilds tetap false; jalankan lintDebug manual di CI.
    lint {
        checkReleaseBuilds = false
        abortOnError = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    // AGP 9 (Kotlin bawaan): kotlinOptions{} sudah tidak ada — target JVM
    // diatur lewat ekstensi kotlin/compilerOptions.
    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.material3)
    implementation(libs.material.icons.extended)
    implementation(libs.activity.compose)
    implementation(libs.core.ktx)
    implementation(libs.startup.runtime)
    implementation(libs.exifinterface)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    kspTest(libs.room.compiler)
    implementation(libs.navigation.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.mlkit.text.recognition)
    implementation(libs.camera.core)
    implementation(libs.camera.camera2)
    implementation(libs.camera.lifecycle)
    implementation(libs.camera.view)
    implementation(libs.datastore.preferences)

    testImplementation(libs.junit)

    // Gelombang 1 (2026-12-07): Robolectric + MockK + Roborazzi — pin eksak
    // di gradle/libs.versions.toml. Code 6: flag -Xskip-metadata-version-check
    // DIHAPUS (Kotlin 2.3.21 sudah membaca metadata 2.2/2.3) dan constraint
    // runtime 1.8.0 DIHAPUS (BOM 2026.06.01 sudah membawa runtime 1.11.x).
    testImplementation(libs.robolectric)
    testImplementation(libs.mockk)
    testImplementation(libs.roborazzi)
    // Artefak Compose untuk test screenshot: ui-test-junit4 = createComposeRule();
    // roborazzi-compose = overload captureRoboImage() untuk konten Compose.
    testImplementation(libs.ui.test.junit4)
    testImplementation(libs.roborazzi.compose)
}

// Room: hasilkan kode Kotlin (bukan Java) agar tidak ada javac fork.
class RoomSchemaArgProvider(
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    val schemaDir: File
) : CommandLineArgumentProvider {
    override fun asArguments(): Iterable<String> =
        listOf("room.schemaLocation=${schemaDir.path}")
}

ksp {
    arg("room.generateKotlin", "true")
    arg(RoomSchemaArgProvider(File(projectDir, "schemas")))
}

// javac in-process: jangan fork Gradle Worker Daemon (butuh soket TCP).
afterEvaluate {
    tasks.withType<JavaCompile>().configureEach {
        options.isFork = false
    }
}

// Gelombang 1 — classpath runtime test ter-resolve untuk gerbang JUnitCore.
// tools/run-unit-tests.sh TIDAK boleh menebak daftar jar: task ini menulis
// file-file ter-resolve Gradle (jar + AAR, satu path per baris) ke
// app/build/tmp/junit-classpath.txt, lalu run-unit-tests.sh membacanya
// (AAR diekstrak classes.jar-nya, seperti pola lama di script itu).
// Dijalankan otomatis oleh run-unit-tests.sh bila berkasnya belum ada /
// lebih tua dari app/build.gradle.kts. --offline, dari maven-local.
// CATATAN code 6 (AGP 9.5.3): resolve langsung
// configurations.debugUnitTestRuntimeClasspath.files GAGAL — ambiguitas
// varian project ':app' (android-classes-jar vs apk vs bundle-apks vs
// android-packaged-dependencies; tidak ada yang mendeklarasikan
// category=library / kotlin.platform.type yang diminta consumer KGP 2.3).
// Classpath task Test sendiri lolos karena AGP mengonfigurasi artifact view
// task itu dengan atribut yang tepat — jadi ambil dari task testDebugUnitTest.
tasks.register("printDebugUnitTestRuntimeClasspath") {
    val testTask = tasks.named<Test>("testDebugUnitTest")
    doLast {
        val cp = testTask.get().classpath
        val out = layout.buildDirectory.file("tmp/junit-classpath.txt").get().asFile
        out.parentFile.mkdirs()
        out.writeText(cp.files.joinToString("\n") { it.absolutePath } + "\n")
        println("[printDebugUnitTestRuntimeClasspath] ${cp.files.size} berkas -> $out")
    }
}

// Upaya perbaikan gerbang testDebugUnitTest (lihat PIPELINE.md §6.4):
// worker test Gradle mati sebelum test jalan (NPE resultProcessor null);
// satu worker + forkEvery=1 dipaksa agar tidak ada worker paralel yang
// berebut IPC loopback. Bila tetap gagal, gerbang pengganti yang sah adalah
// eksekusi JUnit langsung lewat tools/run-unit-tests.sh.
tasks.withType<Test>().configureEach {
    // Robolectric + native runtime/Compose tests need a larger test JVM than
    // Gradle's small default. Keep a single fork to avoid IPC contention.
    maxHeapSize = "2g"
    maxParallelForks = 1
    forkEvery = 1
    testLogging {
        events("passed", "failed", "skipped")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        showExceptions = true
        showCauses = true
        showStackTraces = true
        showStandardStreams = false
    }
}
