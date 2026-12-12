# VERIFICATION.md — Catatan Keuangan Android

Tanggal pembaruan: 12 Desember 2026.
Repository: `SlimeBuffet/catatan-keuangan`.
Branch kerja: `fix/financial-core-hardening`.
Pull request: [#1](https://github.com/SlimeBuffet/catatan-keuangan/pull/1).

## 1. Status verifikasi

**Belum dinyatakan lulus produksi.** Semua klaim PASS harus merujuk pada GitHub Actions untuk HEAD terbaru. Pengujian perangkat fisik, TalkBack, upgrade database nyata, restore end-to-end dan pengukuran performa belum dilakukan.

## 2. Perbaikan yang tersedia pada branch

- Default category test untuk OCR struk memakai kategori seeded yang valid; negative cases memeriksa alasan penolakan yang benar.
- Navigasi memakai drawer kiri sesuai keputusan `PRODUCT.md`; bottom navigation dan rail tidak dipakai.
- Beranda memakai “Sisa bulan ini” untuk Masuk bulan berjalan dikurangi Keluar bulan berjalan; itu bukan proyeksi dan bukan total saldo dompet.
- Ekspor backup baru memakai envelope `.ckbackup` AES-256-GCM dengan kunci PBKDF2-HMAC-SHA256; JSON v1–v4 lama tetap dapat diimpor.
- Restore mempertahankan kredensial akun lokal yang sedang login dan memasangkannya dengan profil hasil restore yang cocok; password/PIN tidak pernah diekspor.
- Pembacaan file backup dibatasi 32 MiB.
- Room schema export aktif melalui KSP. Snapshot schema versi 2 tersimpan di repository dalam bentuk gzip pada `app/schemas/id.catatan.keuangan.data.AppDatabase/2.json.gz`. CI membukanya sebelum build dan membandingkan hasil KSP byte-per-byte terhadap snapshot terversi.
- `Migration1To2Test` memeriksa penambahan `parentId`, rename kategori, perubahan preset tagihan, pembuatan kategori bawaan, serta tidak tertimpanya kategori custom pada ID bawaan yang berbenturan.
- Workflow PR berjalan melalui event `pull_request`; push verification dijalankan pada `main`.

## 3. Status database dan migrasi

- Database Room tetap pada versi 2. Migrasi yang terdaftar adalah `MIGRATION_1_2`.
- SQL migration test menguji statement migrasi terhadap skema minimal v1 untuk tabel yang disentuh. Tes mencakup database normal dan benturan ID kategori pengguna; tetap **bukan** pengganti uji migrasi Room end-to-end dari database rilis v1.
- Snapshot Room v2 terversi dalam bentuk gzip. CI mengembangkan snapshot tersebut menjadi JSON sebelum Gradle berjalan, lalu membandingkan byte file hasil build dengan sumber komit.
- Snapshot Room v1 historis asli belum ada dalam repository maupun artifact yang tersedia. Snapshot v1 tidak boleh direka dari v2. Sebelum menambah versi DB baru, temukan snapshot historis yang benar atau bangun fixture database v1 dari aplikasi rilis sebelumnya dan lakukan test upgrade penuh.
- Jangan menambahkan `fallbackToDestructiveMigration`; database pengguna tidak boleh dihapus diam-diam.

## 4. Bukti yang wajib sebelum release

| Area | Bukti wajib |
|---|---|
| Unit test | GitHub Actions unit tests PASS pada HEAD |
| Build | `:app:assembleDebug` PASS pada HEAD |
| Lint | `:app:lintDebug` PASS pada HEAD; temuan tersisa ditinjau |
| Backup encryption | Round-trip, wrong password, ciphertext tampering PASS |
| Backup restore | Room integration test untuk sesi, kredensial dan ruang aktif PASS |
| Room schema | Snapshot v2 terversi dan hasil KSP sama byte-per-byte |
| Migration SQL | Tes statement 1→2 lulus untuk tabel yang diubah |
| Room upgrade end-to-end | Fixture DB v1 asli + buka dengan Room v2 + periksa seluruh baris/indeks/foreign key |
| UI | Screenshot 360dp, 393–412dp, 600–840dp dan 840dp+ |
| Accessibility | TalkBack, font scale 1.0/1.3/1.5, target sentuh dan kontras |
| Device | Kamera/OCR, restore backup, upgrade instalasi sebelumnya |
| Performance | Cold start, navigasi, daftar transaksi panjang; Macrobenchmark/Baseline Profile |

## 5. Risiko yang masih terbuka

- **Database Room belum dienkripsi khusus di level aplikasi saat tersimpan.** Enkripsi file backup tidak mengenkripsi SQLite aktif. Jangan mengaktifkan SQLCipher tanpa migrasi DB yang diuji, backup otomatis, dan jalur rollback.
- Snapshot Room v1 historis tidak tersedia; v2 sudah terversi.
- Profil keluarga masih memakai nilai suami/istri, belum stable member IDs dan permission model generik.
- Tidak ada cloud sync atau sinkronisasi antar-HP; Mode Bersama hanya mengelompokkan data pada perangkat yang sama.
- Backup v4 menambah `debtPayments`; versi 1–3 tidak memilikinya sehingga histori pembayaran yang tidak ada tidak dapat direkonstruksi.
- File `.ckbackup` tidak dapat dipulihkan tanpa kata sandi yang dipilih pengguna. JSON lama tidak terenkripsi dan harus diperlakukan sebagai data finansial sensitif.
- CI menghasilkan APK debug, bukan APK release. Release keystore harus dikelola di luar Git.
- Uji upgrade DB dan restore end-to-end dari instalasi lama tetap wajib dilakukan pada perangkat.

## 6. Perintah verifikasi

```bash
./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

Output APK debug: `app/build/outputs/apk/debug/app-debug.apk`.
