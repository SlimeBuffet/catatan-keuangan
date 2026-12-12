# VERIFICATION.md — Catatan Keuangan Android

Tanggal pembaruan: 12 Desember 2026.
Repository: `SlimeBuffet/catatan-keuangan`.
Branch kerja: `fix/financial-core-hardening`.
Pull request: [#1](https://github.com/SlimeBuffet/catatan-keuangan/pull/1).

## 1. Status verifikasi

**Belum dinyatakan production-ready.** CI #180 pada HEAD `7ef8813` lulus penuh: 152 unit test, Room schema v1/v2 parity, debug APK, dan lint dengan `abortOnError=true`. Laporan lint #180 berisi 0 error, 28 warning, 19 hint. Sebagian warning adalah dependency/SDK/ABI yang sengaja dipin; warning resource/icon dan hint Compose sedang ditangani bertahap. Pengujian perangkat fisik, kamera/OCR fisik, TalkBack, font scaling, restore di perangkat dan performance benchmark belum dilakukan.

## 2. Perbaikan yang tersedia pada branch

- Default category test untuk OCR struk memakai kategori seeded yang valid; negative cases memeriksa alasan penolakan yang benar.
- Navigasi memakai drawer kiri sesuai keputusan `PRODUCT.md`; bottom navigation dan rail tidak dipakai.
- Beranda memakai “Sisa bulan ini” untuk Masuk bulan berjalan dikurangi Keluar bulan berjalan; itu bukan proyeksi dan bukan total saldo dompet.
- Ekspor backup baru memakai envelope `.ckbackup` AES-256-GCM dengan kunci PBKDF2-HMAC-SHA256; JSON v1–v4 lama tetap dapat diimpor.
- Restore mempertahankan kredensial akun lokal yang sedang login dan memasangkannya dengan profil hasil restore yang cocok; password/PIN tidak pernah diekspor.
- Pembacaan file backup dibatasi 32 MiB.
- Password/PIN profil lama yang masih memakai salted SHA-256 di-upgrade ke PBKDF2 setelah autentikasi sukses; salah password tidak mengubah hash.
- Penghapusan/edit Uang Masuk ditolak saat saldo dompet tidak cukup untuk membalikkan transaksi; saldo tidak dibuat negatif.
- Penambahan saldo dilindungi query DAO atomik dari overflow `Long.MAX_VALUE`. Transfer, pembayaran piutang, pembatalan transaksi, serta pengembalian setoran juga memakai operasi tambah saldo yang memeriksa batas maksimum.
- Perubahan transaksi barang memperbarui histori harga dalam satu transaksi Room. Transaksi baru dan duplikasi item menyimpan histori terkait bersama transaksi.
- Pembatalan status lunas tagihan hanya mengubah status setelah transaksi kas terkait berhasil dibalikkan.
- Room schema export aktif melalui KSP. Snapshot schema Room v2 dan fixture schema v1 terversi dalam bentuk gzip.
- CI membuka kedua snapshot, membandingkannya byte-per-byte dengan output KSP, lalu memastikan schema v1/v2 memiliki 13 tabel yang sama dan satu-satunya penambahan field adalah `categories.parentId`.
- `Migration1To2Test` menguji SQL migrasi termasuk benturan ID kategori custom 23/24.
- `RoomMigrationIntegrationTest` membuat database Room v1 dari fixture historis, membuka database itu dengan Room v2 + migrasi produksi, dan memeriksa preservasi transaksi/dompet/kategori custom serta hierarchy kategori dan preset tagihan.
- Workflow PR memakai event `pull_request`; push verification dijalankan pada `main`.
- Workflow mengunggah laporan Android lint (HTML/XML) agar error/warning dapat ditinjau, bukan hanya mengandalkan exit code task.
- AndroidX Startup Runtime dideklarasikan eksplisit agar `InitializationProvider` dapat diresolusikan; provider ditandai `exported=false` dan metadata EmojiCompat tetap dihapus.
- Pemformatan persentase laporan memakai `LocalConfiguration` yang observable, bukan `Locale.getDefault()` non-observable.
- Pembacaan EXIF beralih ke AndroidX ExifInterface stable 1.4.2.
- `android:dataExtractionRules` mengecualikan semua domain data lokal dari cloud backup dan device-to-device transfer; `allowBackup=false` tetap dipertahankan.
- Lint diubah menjadi `abortOnError=true`; warning/hint tetap diarsipkan untuk triage.

## 3. Bukti database dan migrasi

- Database Room produksi tetap pada versi 2; migrasi terdaftar adalah `MIGRATION_1_2`.
- CI #180 dan #181 menjalankan **152 unit tests, 0 failures, 0 errors, 0 skipped**.
- Dalam run #174, `RoomMigrationIntegrationTest` lulus pada kedua kasus: preservasi data versi 1 dan perbaikan hirarki/preset.
- Snapshot v1 adalah schema fixture dari `LegacyV1Database` di source test, dengan entitas historis yang sama dan tabel kategori tanpa `parentId`. Ini bukan klaim bahwa JSON fixture tersebut diekstrak dari database milik pengguna.
- Snapshot v2 adalah schema produksi `AppDatabase`. Keduanya memiliki 13 tabel/entity yang sama; perbedaan schema yang diharapkan hanya kolom nullable `categories.parentId`.
- Jangan menambah versi database baru sebelum fixture ini tetap lulus dan jika ada perubahan schema selanjutnya, tambahkan migrasi dan fixture berikutnya.
- Jangan menambahkan `fallbackToDestructiveMigration`; database pengguna tidak boleh dihapus diam-diam.

## 4. Bukti yang wajib sebelum release

| Area | Bukti wajib |
|---|---|
| Unit test | 152/152 PASS pada CI #180; jalankan kembali untuk setiap HEAD baru |
| Room migration | Database Room v1 fixture dibuka dengan Room v2; 2 integration cases PASS |
| Room schema | Snapshot v1/v2 terversi dan output KSP cocok byte-per-byte |
| Build | `:app:assembleDebug` PASS pada HEAD terbaru |
| Lint | CI #181: 0 error, 0 hint, 24 warning. Lima warning logo bitmap location sedang dibersihkan dengan `drawable-nodpi`; warning launcher art/dependency/ABI tetap ditinjau tanpa perubahan perilaku |
| Backup encryption | Round-trip, wrong password, ciphertext tampering PASS |
| Backup restore | Room integration test untuk sesi, kredensial dan ruang aktif PASS |
| UI | Screenshot 360dp, 393–412dp, 600–840dp dan 840dp+ |
| Accessibility | TalkBack, font scale 1.0/1.3/1.5, target sentuh dan kontras |
| Device | Kamera/OCR, restore backup, upgrade instalasi sebelumnya pada HP nyata |
| Performance | Cold start, navigasi, daftar transaksi panjang; Macrobenchmark/Baseline Profile |

## 5. Risiko yang masih terbuka

- **Database Room aktif belum memakai enkripsi tambahan di tingkat SQLite/aplikasi.** Android app-private storage tetap mengandalkan sandbox dan enkripsi perangkat Android; backup file terenkripsi tidak sama dengan enkripsi database aktif. SQLCipher belum diaktifkan karena memerlukan migrasi data lama, backup otomatis, recovery dan rollback yang diuji.
- Profil keluarga masih memakai role Suami/Istri, belum stable member IDs dan permission model generik.
- Tidak ada cloud sync atau sinkronisasi antar-HP; Mode Bersama masih satu perangkat.
- Draft transaksi/OCR belum tahan process death; crop/rotate/perspective, confidence dan idempotency OCR masih terbuka.
- Sebagian layar masih perlu pemisahan state holder/use-case dari akses repository.
- Backup v4 menambah `debtPayments`; versi 1–3 tidak memilikinya sehingga histori pembayaran yang tidak ada tidak dapat direkonstruksi.
- File `.ckbackup` tidak dapat dipulihkan tanpa kata sandi yang dipilih pengguna. JSON lama tidak terenkripsi dan harus diperlakukan sebagai data finansial sensitif.
- CI menghasilkan APK debug, bukan APK release. Signing release harus dikelola di luar Git.
- Izin distribusi beberapa logo pihak ketiga belum terverifikasi; sumber resmi tidak otomatis memberi hak redistribusi.
- Uji upgrade/restore dari instalasi produksi dan accessibility/performance di perangkat nyata tetap wajib sebelum rilis publik.

## 6. Perintah verifikasi

```bash
./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

Output APK debug: `app/build/outputs/apk/debug/app-debug.apk`.
