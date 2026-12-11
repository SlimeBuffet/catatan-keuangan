# VERIFICATION.md — Catatan Keuangan Android

Tanggal: 2026-12-11.
Repository: `SlimeBuffet/catatan-keuangan`.
Branch: `fix/financial-core-hardening`.

## 1. Status verifikasi

**Belum dinyatakan lulus produksi.** Source, aset, dokumentasi, test suite, Gradle Wrapper, dan GitHub Actions sudah berada di branch kerja. Perbaikan kode sudah masuk Pull Request #1. Namun, CI untuk commit kode terbaru masih berjalan saat pemeriksaan terakhir dan belum ada hasil PASS yang dapat diklaim. Uji pada perangkat Android fisik juga belum dilakukan.

Commit kode terbaru saat pemeriksaan:
`88193dc1ec75cfe350e431a1180467354112903a`.

GitHub Actions yang memeriksa commit tersebut:
- [Push run #48750029542](https://github.com/SlimeBuffet/catatan-keuangan/actions/runs/48750029542) — `in_progress`.
- [PR run #48750039086](https://github.com/SlimeBuffet/catatan-keuangan/actions/runs/48750039086) — `in_progress`.

Hasil harus diperiksa lagi pada HEAD setelah semua commit selesai. Run dari SHA lama yang dibatalkan atau gagal tidak membuktikan hasil commit terbaru.

## 2. Perubahan yang sudah diimplementasikan

- Snapshot source upstream disalin beserta resource, font, aset brand, dokumentasi, dan tes.
- Pembayaran tagihan, pembayaran utang/piutang, mutasi saldo, dan setoran tabungan berjalan dalam transaksi Room yang atomik.
- Pembayaran tagihan ganda ditolak; pembatalan pembayaran memulihkan saldo, catatan transaksi, dan status tagihan.
- Pembayaran utang dibatasi sampai sisa kewajiban; ruang/dompet divalidasi.
- Menghapus target tabungan mengembalikan setoran ke dompet asal.
- Batas belanja disimpan dan dihapus dengan lingkup kategori/bulan/pemilik/ruang yang benar. Pengeluaran, rollover, dan saran dihitung per record batas/ruang agar kategori sama di ruang berbeda tidak saling menimpa.
- PBKDF2-HMAC-SHA256 dipakai untuk hash password/PIN baru; hash salted SHA-256 lama masih bisa diverifikasi untuk migrasi.
- Android Auto Backup dinonaktifkan dan izin jaringan aplikasi dihapus dari manifest.
- Backup JSON v4 mempertahankan histori pembayaran utang; password/PIN tidak diekspor.
- Gradle Wrapper 9.9.3 tersedia untuk Windows dan Linux/macOS, dengan checksum SHA-256 distribusi resmi.
- GitHub Actions memeriksa unit test, build APK debug, dan Android lint.

## 3. Inventaris tes

Inspeksi statis source menemukan 12 file test Kotlin dengan **110 deklarasi `@Test`**. Angka ini adalah jumlah tes yang dideklarasikan, bukan jumlah tes yang sudah lulus.

| Test file | Jumlah |
|---|---:|
| BackupTest | 18 |
| BudgetScopeTest | 2 |
| CategoryTest | 26 |
| FontFallbackTest | 3 |
| JollyLogoCrashTest | 5 |
| JollyLogoResourceTest | 2 |
| MoneyTest | 13 |
| ReceiptTest | 8 |
| RobolectricSmokeTest | 3 |
| RoborazziSmokeTest | 1 |
| SubcategoryTest | 14 |
| ThemeTokensTest | 15 |
| **Total** | **110** |

`BudgetScopeTest` menguji DAO Room in-memory untuk lookup budget yang terpisah berdasarkan pemilik/ruang dan memastikan penghapusan satu scope tidak menghapus scope lainnya.

## 4. Riwayat kegagalan build pada revisi lama

- Pada SHA `e1ef760`, kompilasi test gagal karena `MoneyTest.kt` belum mengimpor `assertTrue` dan `assertFalse`. Import sudah ditambahkan.
- Pada SHA `082ea648`, kompilasi gagal karena pemanggil `BudgetDao.one` lama tidak mengirim parameter `space` dan `owner`. Nilai default null sudah ditambahkan untuk kompatibilitas pemanggil tersebut.
- Run pada revisi antara beberapa kali dibatalkan karena ada commit baru masuk sebelum pipeline selesai.

Kegagalan pada revisi lama tidak boleh dianggap sebagai hasil untuk HEAD terbaru. Perbaikan baru boleh dianggap tervalidasi setelah workflow pada SHA terkini selesai sukses.

## 5. Risiko yang masih terbuka

- **Database Room belum dienkripsi khusus saat tersimpan.** PBKDF2 melindungi hash password/PIN; itu tidak mengenkripsi isi database.
- Tidak ada cloud sync atau sinkronisasi antar-HP. Mode Bersama adalah pengelompokan data lokal pada perangkat yang sama.
- Backup JSON mengandung data finansial sensitif; simpan file backup secara aman. Kredensial tidak ikut diekspor dan perlu dibuat kembali setelah restore.
- Backup v4 menambahkan `debtPayments`. Backup versi 1–3 tidak memiliki histori tersebut sehingga histori yang tidak ada tidak dapat direkonstruksi. Kompatibilitas ekspor v4 dengan aplikasi web lama belum dibuktikan.
- Workflow CI menghasilkan APK debug, bukan APK release. Release keystore harus dikelola di luar Git.
- Uji kamera/OCR, upgrade database dari instalasi lama, backup/restore nyata, dan usability tetap perlu dilakukan pada perangkat Android fisik.

## 6. Perintah verifikasi

Linux/macOS:

```bash
./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

Windows:

```powershell
gradlew.bat --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

Jika seluruh langkah sukses, APK debug ada pada `app/build/outputs/apk/debug/app-debug.apk` dan workflow mengunggah artifact `catatan-keuangan-debug`.

## 7. Putusan

Perbaikan inti sudah diimplementasikan dan disiapkan untuk ditinjau lewat Draft PR #1. Status build/test untuk HEAD terbaru, uji perangkat fisik, keamanan enkripsi data lokal, dan kompatibilitas backup lintas aplikasi belum dinyatakan lulus. **Jangan distribusikan ke pengguna sebagai aplikasi produksi hanya berdasarkan status source atau jumlah test.**
