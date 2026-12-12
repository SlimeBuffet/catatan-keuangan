# tools/roots-test.json — catatan

Root dependensi TEST (Gelombang 1: Robolectric + MockK + Roborazzi).
Versi pin eksak sesuai `version-dependency-governance.md` §1
(Robolectric 4.18.1, MockK 1.14.13, Roborazzi 1.81.0). Toolchain proyek
TIDAK berubah: Kotlin 2.0.20 / AGP 8.5.2 / Gradle 8.11.1 / SDK 35 —
upgrade toolchain adalah tugas agen revisi paralel (code 6), bukan di sini.

Dijalankan terpisah dari `roots-stage2.json` agar closure runtime aplikasi
tidak tercampur closure test:

```
python3 tools/fetch-deps.py --roots tools/roots-test.json
```

Flag `--include-test-scope` (opt-in di `fetch-deps.py`) TIDAK dipakai
untuk run ini: ketiga POM root mendeklarasikan dep nyatanya di scope
compile/runtime, dan Gradle sendiri tidak mentransitifkan scope=test —
filter default fetch-deps.py sudah berperilaku sama dengan Gradle.

`android-all-instrumented` adalah JAR runtime yang diunduh Robolectric
saat test jalan (bukan dep Gradle); dicantumkan di sini sebagai root agar
masuk maven-local, lalu disalin ke `tools/robolectric-deps/` dengan nama
datar untuk `LocalDependencyResolver` (`robolectric.dependency.dir`).
Koordinatnya BUKAN tebakan: `DefaultSdkProvider` Robolectric 4.18.1
(tag `robolectric-4.18.1`) memetakan SDK 35 (VANILLA_ICE_CREAM) ke
androidVersion "15" + robolectricVersion "14663667-2" +
PREINSTRUMENTED_VERSION 7 => `15-robolectric-14663667-2-i7`
(terverifikasi ada di maven-metadata.xml android-all-instrumented).

`androidx.compose.ui:ui-test-junit4:1.7.0` ditambahkan eksplisit karena
POM/.module Roborazzi TIDAK mendeklarasikannya (Roborazzi berasumsi
proyek sudah punya Compose testing deps) — padahal `createComposeRule()`
yang dipakai test screenshot tinggal di artefak itu. Versi 1.7.0 =
versi Compose BOM proyek (2024.09.00), bukan versi terbaru Roborazzi;
closure transitifnya (ui-test, ui-test-manifest, androidx.test:core)
ikut terunduh oleh fetch.

`com.google.guava:guava:33.7.2-android` ditambahkan eksplisit karena
`.module` guava `33.7.2-jre` mendeklarasikan varian Android
(`androidApiElements`/`androidRuntimeElements`) yang filenya tinggal di
direktori modul SAUDARA (`../33.7.2-android/guava-33.7.2-android.jar`)
— versi itu tidak pernah dideklarasikan di POM mana pun, jadi closure
tidak pernah mengunduhnya, sementara AGP meminta varian Android itu
untuk `debugUnitTestCompileClasspath` (Robolectric 4.18.1 sendiri yang
mendeklarasikan `guava:33.7.2-jre`). Pola yang sama dengan root eksplisit
di PIPELINE.md §4.4. Bila build gagal lagi dengan pola yang sama
(varian `.module` menunjuk ke direktori saudara), tambahkan root
eksplisit yang sama.

`io.github.takahirom.roborazzi:roborazzi-compose:1.81.0` ditambahkan
eksplisit (root + `testImplementation`) karena overload `captureRoboImage()`
untuk konten Compose tinggal di artefak itu, BUKAN di `roborazzi` inti
(yang hanya punya overload View/Bitmap/SemanticsNodeInteraction).
Koreksi yang sama berlaku untuk `ui-test-junit4:1.7.0`: ia harus ada di
`testImplementation` juga, bukan hanya sebagai root fetch — root fetch
saja tidak membuat Gradle memasukkannya ke classpath kompilasi.
