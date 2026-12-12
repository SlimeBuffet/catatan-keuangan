# VERIFICATION.md — Catatan Keuangan Android

Tanggal pembaruan: 12 Desember 2026 (pascaverifikasi CI #188).
Repository: `SlimeBuffet/catatan-keuangan`.
Branch kerja: `fix/financial-core-hardening`.
Pull request: [#1](https://github.com/SlimeBuffet/catatan-keuangan/pull/1).

## 1. Status verifikasi

**Belum dinyatakan production-ready.** Verifikasi penuh terbaru adalah [Android CI #188](https://github.com/SlimeBuffet/catatan-keuangan/actions/runs/48948241170) pada HEAD `79b75df108f603125dab4ab1270ef2123af7a685` (12 Desember 2026): **153/153 unit tests lulus**, 0 failure, 0 error, 0 skipped; pemeriksaan Room schema v1/v2 lulus; `:app:assembleDebug` berhasil; dan `lintDebug` lulus dengan `abortOnError=true`. XML report artifact #188 diperiksa langsung: **20 lint warning, 0 lint error, 0 lint fatal**. APK debug berukuran **46.303.077 bytes**, SHA-256 `cd36d39113888e49b32eee1366ad1590fa2467806ce1b01ebf4ae0fa233a3b5c`. Workflow juga lulus setelah GitHub Actions dipin ke commit SHA penuh dan Gradle setup memakai cache provider `basic`. Pengujian perangkat fisik, kamera/OCR fisik, TalkBack, font scaling, restore di perangkat, dan performance benchmark belum dilakukan.



### CI #188 — artefak yang diperiksa langsung

- Run: `48948241170`, commit `79b75df108f603125dab4ab1270ef2123af7a685`.
- XML test report: **153 tests, 0 failures, 0 errors, 0 skipped**.
- XML lint report: **20 Warning issues**, tidak ada severity Error/Fatal.
- APK dari artifact: **46.303.077 bytes**, SHA-256
  `cd36d39113888e49b32eee1366ad1590fa2467806ce1b01ebf4ae0fa233a3b5c`.
- Artifact ZIP debug: 35.506.116 bytes; ini ukuran arsip artifact, bukan ukuran APK.
- Room schema v1/v2 check, debug APK build, lint, dan keempat tahap upload artifact semuanya sukses.
- Artifact IDs: debug `16605353664`, lint `16605533451`, unit tests `16605927165`, Room schemas `16605832647`.
- `preDebugAndroidTestBuild` bukan bagian dari 153 unit tests; CI tidak menjalankan instrumented UI tests di HP/emulator.
- Workflow yang diuji pada #188 mem-pin GitHub Actions ke SHA penuh: checkout v7.0.1, setup-java v6.3.0, setup-android v4.0.4, setup-gradle v6.5.0, upload-artifact v7.0.2. Gradle memakai cache provider `basic` (open source).

## 2. Perbaikan yang tersedia pada branch

- Default category test untuk OCR struk memakai kategori seeded yang valid; negative cases memeriksa alasan penolakan yang benar.
- Navigasi memakai drawer kiri sesuai keputusan `PRODUCT.md`; bottom navigation dan rail tidak dipakai.
- Beranda memakai “Sisa bulan ini” untuk Masuk bulan berjalan dikurangi Keluar bulan berjalan; itu bukan proyeksi dan bukan total saldo dompet.
- Ekspor backup baru memakai envelope `.ckbackup` AES-256-GCM dengan kunci PBKDF2-HMAC-SHA256; JSON v1–v4 lama tetap dapat diimpor.
- Restore mempertahankan kredensial akun lokal yang sedang login dan memasangkannya dengan profil hasil restore yang cocok; password/PIN tidak pernah diekspor.
- Restore menyimpan `restore_journal` dalam transaksi penggantian Room, memperbarui seluruh preferensi DataStore melalui satu `edit { }`, lalu menghapus journal setelah berhasil. AppViewModel menahan layar finansial sampai startup recovery selesai; kegagalan recovery menampilkan opsi coba lagi.
- Ekspor backup membaca seluruh tabel Room di dalam satu transaksi baca agar snapshot tidak mencampur data dari waktu berbeda ketika pengguna masih melakukan perubahan.
- Pembacaan file backup dibatasi 32 MiB.
- Password/PIN profil lama yang masih memakai salted SHA-256 di-upgrade ke PBKDF2 setelah autentikasi sukses; salah password tidak mengubah hash.
- Penghapusan/edit Uang Masuk ditolak saat saldo dompet tidak cukup untuk membalikkan transaksi; saldo tidak dibuat negatif.
- Penghapusan target tabungan mengelompokkan refund per dompet, memeriksa batas saldo terlebih dahulu, dan membatalkan seluruh operasi bila refund tidak aman; UI menampilkan pesan error dan data target/setoran tetap tersimpan.
- Penambahan saldo dilindungi query DAO atomik dari overflow `Long.MAX_VALUE`. Transfer, pembayaran piutang, pembatalan transaksi, serta pengembalian setoran juga memakai operasi tambah saldo yang memeriksa batas maksimum.
- Perubahan transaksi barang memperbarui histori harga dalam satu transaksi Room. Transaksi baru dan duplikasi item menyimpan histori terkait bersama transaksi.
- Pembatalan status lunas tagihan hanya mengubah status setelah transaksi kas terkait berhasil dibalikkan.
- Room schema export aktif melalui KSP. Snapshot historis v2 dan fixture v1 disimpan gzip; schema v3 diverifikasi struktural dan artifact run bootstrap pertama harus dikomit sebagai `3.json.gz` sebelum release.
- CI membandingkan fixture v1 dengan output KSP byte-per-byte, membaca snapshot historis v2, lalu memastikan schema v3 mempertahankan 13 tabel v2 dan hanya menambah `restore_journal`.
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

- Database Room produksi dinaikkan dari versi 2 ke versi 3 melalui `MIGRATION_2_3`; tabel finansial lama tidak diubah.
- CI #180–#182 masing-masing menjalankan 152 unit tests. CI #186 membuktikan kode `3787af3` dengan 153 tes lulus. Verifikasi lebih baru adalah [CI #187](https://github.com/SlimeBuffet/catatan-keuangan/actions/runs/48944436470) pada HEAD `eab4b329`: **153 unit tests, 0 failures, 0 errors, 0 skipped**. Angka tersebut dikonfirmasi dari XML test report artifact #187, bukan hanya ringkasan status job.
- `RoomMigrationIntegrationTest` menyiapkan database Room v1 dan membukanya dengan Room v3 melalui migrasi 1→2→3; test tambahan menyiapkan database v2 dan membukanya dengan Room v3.
- Snapshot v1 adalah fixture `LegacyV1Database` (13 tabel, kategori tanpa `parentId`). Test membukanya dengan Room v3 melalui rantai migrasi produksi 1→2→3. Fixture ini **bukan salinan database produksi milik pengguna**; instalasi lama nyata tetap perlu diuji pada perangkat.
- Snapshot v2 adalah schema historis produksi sebelum `restore_journal`. Room v3 mempertahankan seluruh 13 tabel dan field v2 tanpa perubahan, lalu menambahkan satu tabel `restore_journal`.
- Jangan menambah versi database baru sebelum fixture ini tetap lulus dan jika ada perubahan schema selanjutnya, tambahkan migrasi dan fixture berikutnya.
- Jangan menambahkan `fallbackToDestructiveMigration`; database pengguna tidak boleh dihapus diam-diam.

## 4. Bukti yang wajib sebelum release

| Area | Bukti wajib |
|---|---|
| Unit test | **153/153 PASS pada CI #188** (HEAD `79b75df`); 0 failure/error/skipped, dikonfirmasi dari XML report |
| Room migration | Database Room v1 fixture dibuka dengan Room v2; 2 integration cases PASS |
| Room schema | Snapshot v1/v2 terversi dan output KSP cocok byte-per-byte |
| Build | `:app:assembleDebug` PASS pada CI #188; APK 46.303.077 bytes, SHA-256 `cd36d39113888e49b32eee1366ad1590fa2467806ce1b01ebf4ae0fa233a3b5c` |
| Lint | CI #188: `lintDebug` PASS; XML report memuat **20 warning, 0 error, 0 fatal**. Kategori: target/compile SDK/dependency advisories, ChromeOS ABI, launcher XML+PNG, padding launcher, dan file ikon duplikat. Evaluasi upgrade dependency/SDK dilakukan terpisah. |
| Backup encryption | Round-trip, wrong password, ciphertext tampering PASS |
| Backup restore | Test journal recovery setelah simulasi process death + test sesi/kredensial/ruang aktif; migrasi v2→v3 diuji langsung |
| UI | Screenshot 360dp, 393–412dp, 600–840dp dan 840dp+ |
| Accessibility | TalkBack, font scale 1.0/1.3/1.5, target sentuh dan kontras |
| Device | Kamera/OCR, restore backup, upgrade instalasi sebelumnya pada HP nyata |
| Performance | Cold start, navigasi, daftar transaksi panjang; Macrobenchmark/Baseline Profile |

## 5. Risiko yang masih terbuka

- **Database Room aktif belum memakai enkripsi tambahan di tingkat SQLite/aplikasi.** Android app-private storage tetap mengandalkan sandbox dan enkripsi perangkat Android; backup file terenkripsi tidak sama dengan enkripsi database aktif. SQLCipher belum diaktifkan karena memerlukan migrasi data lama, backup otomatis, recovery dan rollback yang diuji.
- Room dan DataStore tetap dua storage engine, bukan satu ACID transaction. Durable Room journal + atomic DataStore edit + startup replay membuat proses pulih idempotently setelah process death; uji process kill di perangkat nyata masih diperlukan.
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
