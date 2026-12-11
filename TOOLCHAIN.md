# TOOLCHAIN.md — Catatan Keuangan Android

Dokumen ini mencatat toolchain proyek yang dikonfigurasi untuk branch saat ini. Versi dependency aplikasi dipusatkan di `gradle/libs.versions.toml`.

## 1. Versi toolchain

| Komponen | Versi |
|---|---:|
| JDK CI | Temurin 21 |
| Gradle Wrapper | 9.9.3 |
| Android Gradle Plugin | 9.5.3 |
| Kotlin (built-in AGP) | 2.3.21 |
| KSP | 2.3.15 |
| Compose BOM | 2026.06.01 |
| Room | 2.8.5 |
| compileSdk / targetSdk | 36 / 36 |
| Android Build Tools | 36.0.0 |
| minSdk | 26 |

Detail library lain ada di `gradle/libs.versions.toml`. Jangan memperbarui satu versi secara terpisah tanpa menjalankan workflow CI dan memeriksa kompatibilitas AGP/Kotlin/KSP/Gradle.

## 2. Menyiapkan Windows

1. Instal JDK 21 dan pastikan `java -version` menunjuk ke JDK 21.
2. Instal Android SDK Command-line Tools.
3. Pasang paket SDK:

```powershell
sdkmanager "platforms;android-36" "build-tools;36.0.0" "platform-tools"
sdkmanager --licenses
```

4. Pastikan variabel `ANDROID_HOME` menunjuk ke folder Android SDK. `ANDROID_SDK_ROOT` boleh menunjuk ke lokasi yang sama. Gradle 9.9.3 akan diunduh oleh wrapper saat pertama kali dijalankan.

Contoh pemeriksaan:

```powershell
java -version
gradlew.bat --version
sdkmanager --list_installed
```

## 3. Build dan test

Dari root repository:

```powershell
gradlew.bat --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

APK debug akan berada di:

```
app/build/outputs/apk/debug/app-debug.apk
```

Untuk build tanpa menjalankan semua tes dan lint:

```powershell
gradlew.bat --no-daemon :app:assembleDebug
```

Catatan: repository belum menyertakan `gradlew` atau `gradlew.bat`; Gradle 9.9.3 perlu tersedia pada PATH. GitHub Actions memasang Gradle secara otomatis sehingga kontributor tidak perlu memasangnya pada runner.

## 4. CI

Workflow resmi ada di `.github/workflows/android-ci.yml`. Ia menggunakan:
- Ubuntu runner.
- JDK Temurin 21.
- Android SDK 36 dan Build Tools 36.0.0.
- Gradle 9.9.3.
- Unit test, debug APK build, dan lint.

Jika seluruh langkah berhasil, workflow mengunggah artifact `catatan-keuangan-debug`. Unduh melalui GitHub → Actions → pilih run sukses → Artifacts.

## 5. Signing dan distribusi

CI menggunakan debug keystore sementara dan hanya menghasilkan APK debug. Release signing harus dilakukan terpisah menggunakan keystore milik pemilik aplikasi dan environment secrets. Keystore, password, alias sensitif, dan APK release tidak boleh disimpan di Git.

## 6. Lingkup pengujian

Toolchain ini dapat membangun serta menjalankan unit test Robolectric/Compose yang dikonfigurasi. Keberhasilan CI tidak membuktikan kompatibilitas di semua perangkat. Uji perangkat fisik tetap diperlukan, terutama untuk izin kamera, OCR struk, ukuran layar, backup/restore, dan upgrade database.
