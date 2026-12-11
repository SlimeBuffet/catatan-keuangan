# VERIFICATION.md — Catatan Keuangan Android

Tanggal pembaruan: 12 Desember 2026.
Repository: `SlimeBuffet/catatan-keuangan`.
Branch kerja: `fix/financial-core-hardening`.
Pull request: [#1](https://github.com/SlimeBuffet/catatan-keuangan/pull/1).

## 1. Status verifikasi

**Belum dinyatakan lulus produksi.** Unit test, APK debug dan lint harus lulus pada HEAD terbaru. Pengujian perangkat fisik, TalkBack, upgrade database nyata, restore end-to-end dan pengukuran performa juga belum dilakukan.

Jangan memakai hasil run dari SHA lama yang dibatalkan atau diganti untuk menyatakan HEAD terbaru lulus. Link CI yang terpasang pada status PR adalah acuan terkini.

## 2. Perbaikan pada siklus audit

- Default category test untuk OCR struk memakai kategori seeded yang valid; negative cases memeriksa pesan penolakan spesifik.
- Navigasi dikembalikan ke drawer kiri sesuai keputusan terkunci dalam `PRODUCT.md`; bottom navigation dan rail tidak dipertahankan.
- Beranda memakai “Sisa bulan ini” untuk Masuk bulan berjalan dikurangi Keluar bulan berjalan; itu bukan proyeksi dan bukan total saldo dompet.
- Ekspor backup baru memakai envelope `.ckbackup` AES-256-GCM dengan kunci PBKDF2-HMAC-SHA256. JSON v1–v4 lama tetap dapat diimpor.
- Restore mempertahankan kredensial akun lokal yang sedang login dan memasangkannya dengan profil hasil restore yang cocok; password/PIN tidak pernah diekspor.
- Pembacaan file backup dibatasi 32 MiB. File yang terlalu besar atau lokasi output yang tidak dapat dibuka harus menghasilkan error.
- Room schema export diaktifkan melalui KSP dan snapshot schema dikumpulkan sebagai artifact CI. Database version tidak dinaikkan.
- Workflow PR berjalan melalui event `pull_request`; push verification tetap pada `main` agar tidak ada dua run pada branch PR.

## 3. Bukti yang wajib sebelum release

| Area | Bukti wajib |
|---|---|
| Unit test | GitHub Actions unit tests PASS pada HEAD |
| Build | `:app:assembleDebug` PASS pada HEAD |
| Lint | `:app:lintDebug` PASS pada HEAD; temuan tersisa ditinjau |
| Backup encryption | Tes round-trip, wrong password, ciphertext tampering PASS |
| Backup restore | Room integration test untuk sesi, kredensial dan ruang aktif PASS |
| Room schema | Artifact berisi `app/schemas/id.catatan.keuangan.data.AppDatabase/2.json` |
| Database migration | Snapshot v1/v2 terversi di repository dan migration test lulus sebelum versi DB dinaikkan |
| UI | Screenshot 360dp, 393–412dp, 600–840dp dan 840dp+ |
| Accessibility | TalkBack, font scale 1.0/1.3/1.5, target sentuh dan kontras |
| Device | Kamera/OCR, restore backup, upgrade dari instalasi lama pada perangkat |
| Performance | Cold start, navigasi, daftar transaksi panjang; Macrobenchmark/Baseline Profile |

## 4. Risiko yang tetap terbuka

- **Database Room belum dienkripsi khusus saat tersimpan.** Hash password/PIN dan enkripsi file backup tidak melindungi file SQLite aktif. Jangan mengaktifkan SQLCipher tanpa migrasi DB yang diuji dan jalur rollback.
- Room tetap versi 2 dengan migrasi 1→2. Schema export kini aktif, tetapi snapshot v1/v2 dan migration tests harus dikomit sebelum versi DB dinaikkan.
- Profil keluarga masih memakai nilai suami/istri, belum stable member IDs dan permission model generik.
- Tidak ada cloud sync atau sinkronisasi antar-HP; Mode Bersama hanya mengelompokkan data pada perangkat yang sama.
- Backup v4 menambah `debtPayments`; versi 1–3 tidak memilikinya sehingga histori lama yang tidak ada tidak dapat direkonstruksi.
- File `.ckbackup` tidak dapat dipulihkan tanpa kata sandi yang dipilih pengguna. File JSON lama tidak terenkripsi dan harus diperlakukan sebagai data finansial sensitif.
- CI menghasilkan APK debug, bukan APK release. Release keystore harus dikelola di luar Git.
- Uji upgrade database dan restore end-to-end dari instalasi lama tetap wajib dilakukan pada perangkat.

## 5. Perintah verifikasi

```bash
./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

Output APK debug: `app/build/outputs/apk/debug/app-debug.apk`.