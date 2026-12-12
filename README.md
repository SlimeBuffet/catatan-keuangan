# Catatan Keuangan

Aplikasi pencatatan keuangan rumah tangga **offline-first** untuk penggunaan lokal di satu perangkat Android. Mendukung profil Suami/Istri, ruang uang Bersama dan Pribadi, dompet manual, serta pencatatan transaksi tanpa koneksi ke bank.

## Fitur

- Beranda, riwayat transaksi, kalender, dan laporan.
- Catat uang masuk/keluar dengan nominal Rupiah bilangan bulat.
- Dompet bank dan e-wallet dengan saldo yang dikelola manual.
- Batas belanja per kategori, pemilik, bulan, dan ruang.
- Tagihan bulanan, target tabungan, utang/piutang, serta histori pembayaran.
- Foto struk dengan OCR di perangkat.
- Kategori dan subkategori, daftar perubahan harga, serta backup/pulihkan data terenkripsi.
- Mode Bersama dan Pribadi dalam satu instalasi aplikasi.

## Batasan produk yang perlu diketahui

- Aplikasi tidak terhubung ke bank dan tidak mengambil saldo otomatis.
- Tidak ada backend/cloud sync atau sinkronisasi multi-perangkat. Mode Bersama adalah pengelompokan data lokal pada perangkat ini.
- Data Room/SQLite disimpan lokal. Kredensial baru di-hash menggunakan PBKDF2-HMAC-SHA256 dan Android Auto Backup dinonaktifkan, tetapi database **belum dienkripsi secara khusus saat tersimpan**.
- Ekspor baru menggunakan file `.ckbackup` AES-256-GCM dengan kunci turunan PBKDF2-HMAC-SHA256. Password backup hanya diingat pengguna, tidak disimpan aplikasi. File JSON v1–v4 lama tetap bisa diimpor.
- Password dan PIN tidak dimasukkan ke backup. Saat restore, kredensial akun yang sedang login di perangkat dipertahankan pada profil yang cocok; profil pasangan perlu membuat kredensial sendiri.

## Backup

Payload data tetap memakai **JSON v4**, tetapi ekspor disimpan sebagai file `.ckbackup` terenkripsi AES-256-GCM. Gunakan kata sandi minimal 8 karakter dan simpan terpisah dari file; tanpa kata sandi itu file tidak dapat dibuka. Import tetap mendukung JSON lama v1–v4. File JSON lama tidak terenkripsi dan harus diperlakukan sebagai data finansial sensitif.

## Teknologi

- Kotlin, Jetpack Compose, Material 3.
- Room / SQLite, DataStore.
- CameraX dan ML Kit Text Recognition.
- Min SDK 26, target/compile SDK 36.

Versi toolchain dan dependency tunggal ada di `gradle/libs.versions.toml`.

## Build dan pengujian

Kebutuhan lokal:

- JDK 21.
- Android SDK Platform 36 dan Build Tools 36.0.0.
- Gradle Wrapper mengunduh Gradle 9.9.3 dan memverifikasi checksum SHA-256 secara otomatis.

Jalankan dari root repository:

```bash
./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

Output APK debug:

```
app/build/outputs/apk/debug/app-debug.apk
```

Gradle Wrapper (`gradlew` / `gradlew.bat`) mengunci Gradle 9.9.3 dan memverifikasi checksum distribusi sebelum dipakai. Gunakan `./gradlew` di Linux/macOS atau `gradlew.bat` di Windows. GitHub Actions memakai wrapper yang sama pada push dan pull request. Artefak APK debug hanya diunggah bila seluruh langkah verifikasi berhasil.

Lihat `TOOLCHAIN.md`, `PIPELINE.md`, `RELEASE.md`, `VERSIONING.md`, dan `VERIFICATION.md` untuk detail build, dry-run release, produksi, dan versioning.

## Keamanan repository

- Jangan commit password, token, file `*.keystore`, atau kunci signing.
- Keystore release harus disimpan terpisah dan hanya diberikan lewat environment secret saat build release.
- APK debug CI memakai kunci debug sementara; jangan gunakan untuk jalur distribusi update produksi.

## Dokumentasi

- `PRODUCT.md`: spesifikasi dan batasan produk.
- `DESIGN.md` dan `DESIGN-REVISION.md`: arahan visual dan revisi UI.
- `SCHEMA.md`: model data lokal.
- `TOOLCHAIN.md` dan `PIPELINE.md`: build dan CI.
- `VERIFICATION.md`: bukti verifikasi terbaru.
- `LOGO-RESMI.md`: dokumentasi aset logo.
