# PIPELINE.md — Build dan verifikasi Android

Dokumen ini menjelaskan pipeline yang benar untuk source repository saat ini. Dokumen lama yang mengacu ke aplikasi placeholder, Gradle 8.x, SDK 34, dan path VM pribadi sudah tidak berlaku.

## 1. Pipeline resmi

Workflow: `.github/workflows/android-ci.yml` (nama: **Android CI**).

Pemicu:
- Push ke branch `main`.
- Pull request yang menargetkan `main` (termasuk setiap pembaruan commit selama PR terbuka).

Lingkungan runner:
- Ubuntu GitHub-hosted runner.
- JDK Temurin 21.
- Android SDK Platform 36, Build Tools 36.0.0.
- Gradle Wrapper 9.9.3; checksum distribusi dipin pada gradle/wrapper/gradle-wrapper.properties.
- GitHub Actions dipin ke commit SHA immutable: checkout v7.0.1, setup-java v6.3.0, setup-android v4.0.4, setup-gradle v6.5.0, dan upload-artifact v7.0.2.
- `setup-gradle` menggunakan cache provider `basic` yang open-source; workflow tidak mengaktifkan enhanced caching berlisensi terpisah.
- Dependency diambil dari Google Maven, Maven Central, dan Gradle Plugin Portal; `maven-local` tetap menjadi repositori opsional.

Urutan verifikasi:
1. Checkout source branch.
2. Siapkan JDK dan Android SDK.
3. Buat debug keystore sementara di runner (bukan release signing key).
4. Gunakan Gradle Wrapper 9.9.3; wrapper mengunduh distribusi dan memverifikasi SHA-256.
5. Jalankan unit test, build APK debug, dan Android lint:

```bash
./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

6. Jika langkah verifikasi berhasil, unggah APK debug sebagai artifact bernama `catatan-keuangan-debug`.

Output APK:
`app/build/outputs/apk/debug/app-debug.apk`.

Artifact bukan APK release dan bukan bukti uji di perangkat fisik.

## 2. Menjalankan secara lokal

Prasyarat: JDK 21, Android SDK Platform 36, dan Build Tools 36.0.0. Gradle 9.9.3 disediakan oleh wrapper.

Verifikasi tool:

```bash
java -version
./gradlew --version
```

Build dan test dari root repository:

```bash
./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

Untuk build debug saja:

```bash
./gradlew --no-daemon :app:assembleDebug
```

Gradle Wrapper dipakai agar build lokal dan CI menggunakan distribusi Gradle yang sama. Properti wrapper memverifikasi checksum SHA-256 distribusi resmi.

## 3. Dependensi dan clean clone

Konfigurasi repositori berada di `settings.gradle.kts`:
- Google Maven.
- Maven Central.
- Gradle Plugin Portal untuk plugin.
- `maven-local` sebagai cache/dependency source opsional.

Versi plugin dan library dipusatkan di `gradle/libs.versions.toml`. Build clean clone tidak boleh bergantung pada folder pribadi seperti `/home/hatch/workspace`.

Script `tools/run-gradle.sh`, `tools/run-unit-tests.sh`, dan `tools/fetch-deps.py` berasal dari lingkungan pengembangan lama dan masih mengandung asumsi path/file manifest lokal. Jangan gunakan sebagai jalur build clone baru. Wrapper dan workflow CI adalah prosedur yang didukung.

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
