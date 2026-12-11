# PIPELINE.md — Build dan verifikasi Android

Dokumen ini menjelaskan pipeline yang benar untuk source repository saat ini. Dokumen lama yang mengacu ke aplikasi placeholder, Gradle 8.x, SDK 34, dan path VM pribadi sudah tidak berlaku.

## 1. Pipeline resmi

Workflow: `.github/workflows/android-ci.yml` (nama: **Android CI**).

Pemicu:
- Setiap push ke branch apa pun.
- Pull request yang menargetkan `main`.

Lingkungan runner:
- Ubuntu GitHub-hosted runner.
- JDK Temurin 21.
- Android SDK Platform 36, Build Tools 36.0.0.
- Gradle 9.9.3.
- Dependency diambil dari Google Maven, Maven Central, dan Gradle Plugin Portal; `maven-local` tetap menjadi repositori opsional.

Urutan verifikasi:
1. Checkout source branch.
2. Siapkan JDK dan Android SDK.
3. Buat debug keystore sementara di runner (bukan release signing key).
4. Pasang Gradle 9.9.3.
5. Jalankan unit test, build APK debug, dan Android lint:

```bash
gradle --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

6. Jika langkah verifikasi berhasil, unggah APK debug sebagai artifact bernama `catatan-keuangan-debug`.

Output APK:
`app/build/outputs/apk/debug/app-debug.apk`.

Artifact bukan APK release dan bukan bukti uji di perangkat fisik.

## 2. Menjalankan secara lokal

Prasyarat: JDK 21, Gradle 9.9.3, Android SDK Platform 36, dan Build Tools 36.0.0.

Verifikasi tool:

```bash
java -version
gradle --version
```

Build dan test dari root repository:

```bash
gradle --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

Untuk build debug saja:

```bash
gradle --no-daemon :app:assembleDebug
```

Repository belum menyediakan Gradle Wrapper. Karena itu, gunakan instalasi Gradle 9.9.3 pada PATH atau workflow GitHub Actions yang memasang versi tersebut.

## 3. Dependensi dan clean clone

Konfigurasi repositori berada di `settings.gradle.kts`:
- Google Maven.
- Maven Central.
- Gradle Plugin Portal untuk plugin.
- `maven-local` sebagai cache/dependency source opsional.

Versi plugin dan library dipusatkan di `gradle/libs.versions.toml`. Build clean clone tidak boleh bergantung pada folder pribadi seperti `/home/hatch/workspace`.

Script `tools/run-gradle.sh`, `tools/run-unit-tests.sh`, dan `tools/fetch-deps.py` berasal dari lingkungan pengembangan lama. Script tersebut masih mengandung asumsi path dan file manifest dependency lokal; jangan jadikan itu prosedur build untuk clone baru. Workflow CI dan perintah Gradle di atas adalah jalur yang didukung saat ini.

## 4. Signing

- CI hanya membuat debug keystore sementara untuk membuat APK debug.
- Tidak ada release keystore atau password signing di repository.
- Build release memerlukan keystore milik pemilik aplikasi dan secrets environment yang sesuai.
- Jangan pernah mengunggah atau commit release keystore.
- APK debug tidak boleh diperlakukan sebagai artefak distribusi Play Store.

## 5. Batas verifikasi

CI memeriksa kompilasi, unit test, pembuatan APK debug, dan lint. CI tidak menggantikan:
- instalasi dan smoke test pada perangkat fisik;
- pengujian kamera/OCR dengan beragam struk nyata;
- pengujian alur backup dan restore dengan data pengguna;
- uji migrasi database dari versi aplikasi yang telah dipakai;
- audit enkripsi database dan threat model perangkat hilang.

Status hasil terbaru harus dicatat dengan SHA commit dan tautan run di `VERIFICATION.md`. Jangan menulis status PASS sebelum run terkait berstatus sukses.
