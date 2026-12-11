# TOOLCHAIN.md — Catatan Keuangan Android

Panduan toolchain aktif untuk clone baru. Konfigurasi dependency berada di `gradle/libs.versions.toml`; Gradle Wrapper mengunci distribusi build.

## 1. Versi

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

Library lain dipin di `gradle/libs.versions.toml`. Perubahan versi plugin harus diuji sebagai satu kombinasi: Gradle, AGP, Kotlin, KSP, Compose, dan Room.

## 2. Menyiapkan Windows

1. Instal JDK 21.
2. Instal Android SDK Command-line Tools.
3. Pasang platform dan build tools:

```powershell
sdkmanager "platforms;android-36" "build-tools;36.0.0" "platform-tools"
sdkmanager --licenses
```

4. Atur `ANDROID_HOME` ke folder Android SDK. `ANDROID_SDK_ROOT` dapat menunjuk ke folder yang sama.
5. Tidak perlu memasang Gradle terpisah. `gradlew.bat` mengunduh Gradle 9.9.3 dan memverifikasi SHA-256 distribusinya.

Contoh pemeriksaan:

```powershell
java -version
gradlew.bat --version
sdkmanager --list_installed
```

## 3. Build dan test di Windows

Dari root repository:

```powershell
gradlew.bat --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

Untuk build APK debug saja:

```powershell
gradlew.bat --no-daemon :app:assembleDebug
```

APK debug berada di `app/build/outputs/apk/debug/app-debug.apk`.

Di Linux/macOS gunakan `./gradlew` dengan task Gradle yang sama.

## 4. CI

Workflow resmi: `.github/workflows/android-ci.yml`.

- Ubuntu runner.
- JDK Temurin 21.
- Android SDK Platform 36 dan Build Tools 36.0.0.
- Gradle Wrapper 9.9.3.
- Unit test, debug APK build, dan lint.

Workflow menjalankan `./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:lintDebug`. Jika seluruh langkah berhasil, artifact `catatan-keuangan-debug` diunggah melalui GitHub Actions → run sukses → Artifacts.

## 5. Signing

CI membuat debug keystore sementara. Artifact CI adalah APK debug untuk pengujian/sideload, bukan APK release. Release signing memerlukan keystore pemilik aplikasi yang disimpan di luar repository dan secrets environment. Jangan commit keystore atau password signing.

## 6. Batas verifikasi

CI memeriksa unit test, kompilasi, pembuatan APK debug, dan lint. Keberhasilan CI belum menggantikan:
- instalasi dan smoke test di perangkat fisik;
- uji OCR dengan beragam struk;
- uji backup/restore dengan file nyata;
- uji upgrade dari database versi sebelumnya;
- audit enkripsi database lokal dan keamanan saat perangkat hilang.
