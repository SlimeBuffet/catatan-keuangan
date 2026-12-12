# VERIFICATION.md — Catatan Keuangan Android

Tanggal pembaruan: 12 Desember 2026.
Repository: `SlimeBuffet/catatan-keuangan`.
Branch kerja: `fix/financial-core-hardening`.
Pull request: [#1](https://github.com/SlimeBuffet/catatan-keuangan/pull/1).

## 1. Status verifikasi

**Belum dinyatakan production-ready.** Pemeriksaan terbaru yang terverifikasi adalah [Android CI #187](https://github.com/SlimeBuffet/catatan-keuangan/actions/runs/48944436470) pada HEAD `eab4b329` (12 Desember 2026): **153/153 unit tests lulus**, 0 failure, 0 error, 0 skipped; verifikasi schema Room v1/v2 lulus; APK debug berhasil dibuat; dan `lintDebug` lulus dengan `abortOnError=true`. Saya membuka artifact XML secara langsung: ada **20 lint warning, 0 lint error, 0 lint fatal**. Warning meliputi target/compile SDK dan dependency yang lebih baru, ABI ChromeOS, serta asset launcher. Run #187 menggunakan workflow sebelum pembaruan versi GitHub Actions yang sedang diaudit pada commit berikutnya; CI setelah pembaruan tetap wajib lulus sebelum baseline baru dinyatakan bersih. Pengujian perangkat fisik, kamera/OCR fisik, TalkBack, font scaling, restore di perangkat, dan performance benchmark belum dilakukan.



### CI #187 — artefak yang diperiksa langsung

- Run: `48944436470`, commit `eab4b329da802b2fa451383b65c2a56287d20ed6`.
- XML test report: **153 tests, 0 failures, 0 errors, 0 skipped**.
- XML lint report: **20 Warning issues**, tidak ada severity Error/Fatal.
- Artifact tersedia sampai **12 Maret 2027**: `catatan-keuangan-debug`, `catatan-keuangan-unit-test-reports`, `catatan-keuangan-lint-reports`, dan `catatan-keuangan-room-schemas`.
- Tahap `preDebugAndroidTestBuild` berstatus SKIPPED karena pipeline hanya menjalankan unit test; bukan bagian dari 153 test yang dihitung. Ini bukan bukti instrumented UI test berjalan di perangkat.

## 2. Perbaikan yang tersedia pada branch

- Default category test untuk OCR struk memakai kategori seeded yang valid; negative cases memeriksa alasan penolakan yang benar.
- Navigasi memakai drawer kiri sesuai keputusan `PRODUCT.md`; bottom navigation dan rail tidak dipakai.
- Beranda memakai “Sisa bulan ini” untuk Masuk bulan berjalan dikurangi Keluar bulan berjalan; itu bukan proyeksi dan bukan total saldo dompet.
- Ekspor backup baru memakai envelope `.ckbackup` AES-256-GCM dengan kunci PBKDF2-HMAC-SHA256; JSON v1–v4 lama tetap dapat diimpor.
- Restore mempertahankan kredensial akun lokal yang sedang login dan memasangkannya dengan profil hasil restore yang cocok; password/PIN tidak pernah diekspor.
- Ekspor backup membaca seluruh tabel Room di dalam satu transaksi baca agar snapshot tidak mencampur data dari waktu berbeda ketika pengguna masih melakukan perubahan.
- Pembacaan file backup dibatasi 32 MiB.
- Password/PIN profil lama yang masih memakai salted SHA-256 di-upgrade ke PBKDF2 setelah autentikasi sukses; salah password tidak mengubah hash.
- Penghapusan/edit Uang Masuk ditolak saat saldo dompet tidak cukup untuk membalikkan transaksi; saldo tidak dibuat negatif.
- Penghapusan target tabungan mengelompokkan refund per dompet, memeriksa batas saldo terlebih dahulu, dan membatalkan seluruh operasi bila refund tidak aman; UI menampilkan pesan error dan data target/setoran tetap tersimpan.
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
- CI #180–#182 masing-masing menjalankan 152 unit tests. CI #186 membuktikan kode `3787af3` dengan 153 tes lulus. Verifikasi lebih baru adalah [CI #187](https://github.com/SlimeBuffet/catatan-keuangan/actions/runs/48944436470) pada HEAD `eab4b329`: **153 unit tests, 0 failures, 0 errors, 0 skipped**. Angka tersebut dikonfirmasi dari XML test report artifact #187, bukan hanya ringkasan status job.
- Dalam CI #186, `RoomMigrationIntegrationTest` serta `Migration1To2Test` lulus; dua integration cases memeriksa pembukaan database fixture v1 oleh Room v2, preservasi data, dan perbaikan hirarki/preset.
- Snapshot v1 adalah fixture tes `LegacyV1Database` yang dibangun dari model entitas v1: 13 tabel sama seperti Room v2 dan tabel kategori tanpa `parentId`. Uji integrasi benar-benar membuka database fixture itu menggunakan Room v2 dan migrasi produksi. Fixture ini **bukan salinan database produksi milik pengguna**; variasi schema dari rilis lama yang pernah terpasang di perangkat nyata tetap perlu diuji saat upgrade.
- Snapshot v2 adalah schema produksi `AppDatabase`. Keduanya memiliki 13 tabel/entity yang sama; perbedaan schema yang diharapkan hanya kolom nullable `categories.parentId`.
- Jangan menambah versi database baru sebelum fixture ini tetap lulus dan jika ada perubahan schema selanjutnya, tambahkan migrasi dan fixture berikutnya.
- Jangan menambahkan `fallbackToDestructiveMigration`; database pengguna tidak boleh dihapus diam-diam.

## 4. Bukti yang wajib sebelum release

| Area | Bukti wajib |
|---|---|
| Unit test | **153/153 PASS pada CI #187** (HEAD `eab4b329`); 0 failure/error/skipped, dikonfirmasi dari XML report |
| Room migration | Database Room v1 fixture dibuka dengan Room v2; 2 integration cases PASS |
| Room schema | Snapshot v1/v2 terversi dan output KSP cocok byte-per-byte |
| Build | `:app:assembleDebug` PASS pada CI #187; artifact `catatan-keuangan-debug` tersedia pada run #187 (artifact ZIP 35.506.113 bytes; ukuran ZIP bukan ukuran APK) |
| Lint | CI #187: `lintDebug` PASS; XML report memuat **20 warning, 0 error, 0 fatal**. Kategori: target/compile SDK/dependency advisories, ChromeOS ABI, launcher XML+PNG, padding launcher, dan file ikon duplikat. Evaluasi upgrade dependency/SDK dilakukan terpisah. |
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
