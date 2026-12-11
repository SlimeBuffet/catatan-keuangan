# VERIFICATION.md — Catatan Keuangan Android

Tanggal pembaruan: 2026-12-11.
Repository: `SlimeBuffet/catatan-keuangan`.
Branch kerja: `fix/financial-core-hardening`.

## 1. Status terkini

**Belum dinyatakan lulus produksi.** Repository sudah disalin dari snapshot upstream, sejumlah bug integritas keuangan dan keamanan kredensial telah diperbaiki, serta build/test diotomatisasi lewat GitHub Actions. Namun, run CI untuk source branch terbaru belum memberikan hasil akhir saat dokumen ini ditulis. Pengujian pada perangkat Android fisik juga belum dilakukan.

Commit implementasi yang terakhir diverifikasi secara struktural sebelum pembaruan dokumen:
`05082902bb6dc658c9d5383652d2031517efe274`.

GitHub Actions untuk commit tersebut:
- Run: [48749186585](https://github.com/SlimeBuffet/catatan-keuangan/actions/runs/48749186585)
- Status pada pemeriksaan terakhir: `in_progress` (belum ada conclusion).
- Run untuk commit pembaruan dokumen setelahnya akan menjalankan workflow yang sama.

Jangan menandai build, unit test, APK, atau lint sebagai PASS sampai run yang menunjuk tepat ke HEAD branch berstatus `success`.

## 2. Cakupan perubahan yang sudah masuk branch

- Salinan source, dokumentasi, aset, font, resource Android, dan tes dari repository upstream.
- Perbaikan operasi transaksi, pembayaran tagihan, pembayaran utang/piutang, dan setoran tabungan agar mutasi saldo dan catatan terkait berjalan atomik.
- Pembatalan pembayaran tagihan menghapus transaksi kas yang terkait dan memulihkan saldo serta status pembayaran.
- Penghapusan target tabungan mengembalikan setoran ke dompet asal dalam transaksi database.
- Validasi pembayaran utang agar tidak melebihi sisa kewajiban dan tidak mencampur ruang data.
- Perbaikan pengelolaan batas belanja berdasarkan kategori, bulan, pemilik, dan ruang; penghapusan memakai ID record terpilih.
- PBKDF2-HMAC-SHA256 untuk hash kredensial baru, dengan dukungan verifikasi hash salted SHA-256 lama.
- Android Auto Backup dinonaktifkan dan izin jaringan dikeluarkan dari manifest.
- Backup JSON v4 mengekspor/mengimpor histori pembayaran utang; kredensial tidak ikut diekspor.
- Gradle Wrapper 9.9.3 tersedia untuk Windows dan Linux/macOS; checksum SHA-256 distribusi dipin.
- GitHub Actions memeriksa unit test, build APK debug, dan Android lint.

## 3. Inventaris pengujian

Inspeksi statis pada source branch menemukan 12 file test Kotlin dengan **110 deklarasi `@Test`**:

| Test file | Jumlah test |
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

Jumlah deklarasi ini adalah inventaris test dari source, **bukan** hasil eksekusi. Hasil lulus/gagal hanya boleh diambil dari GitHub Actions run yang selesai pada commit branch yang sama.

Tes tambahan `BudgetScopeTest` menguji DAO Room in-memory untuk pencarian, penghapusan, dan kompatibilitas lookup batas belanja yang dibatasi oleh pemilik/ruang. Pelaksanaan test tersebut tetap menunggu hasil CI terbaru.

## 4. Riwayat masalah CI yang ditemukan dan diperbaiki

| Revision | Temuan saat CI | Tindakan |
|---|---|---|
| `e1ef760` | Kompilasi unit test gagal: `MoneyTest.kt` belum mengimpor `assertTrue` dan `assertFalse`. | Import ditambahkan pada `MoneyTest.kt`. |
| `082ea648` | Kompilasi Kotlin gagal karena pemanggil lama `BudgetDao.one` tidak mengirim parameter `space` dan `owner`. | Parameter DAO diberi nilai default null agar lookup lama tetap kompatibel. |

Run berikutnya yang relevan sempat dibatalkan oleh update branch berikutnya sebelum mendapat hasil akhir. Karena itu, perbaikan tersebut belum dianggap tervalidasi sampai workflow pada HEAD terbaru selesai.

## 5. Batasan dan risiko yang belum ditutup

- **Belum ada pengujian pada perangkat fisik.** Kamera, OCR, ukuran layar, lifecycle aplikasi, dan upgrade database harus diperiksa di HP Android.
- **Database Room belum dienkripsi khusus saat tersimpan.** PBKDF2 melindungi hash password/PIN; ini tidak berarti isi database terenkripsi.
- **Tidak ada cloud sync atau sinkronisasi antar-HP.** Mode Bersama mengelompokkan data lokal pada perangkat ini.
- **Backup JSON berisi data finansial pribadi.** Simpan file cadangan di tempat aman. Password/PIN tidak disertakan dan perlu dibuat kembali setelah restore.
- **Backup v4 menambah `debtPayments`.** File v1–v3 tidak mempunyai histori tersebut sehingga riwayat historis yang tidak ada tidak dapat direkonstruksi. Kompatibilitas ekspor v4 dengan aplikasi web lama belum dibuktikan.
- **APK CI adalah debug APK**, bukan release build. Release keystore tidak disimpan di repository.
- Migrasi database versi sebelumnya harus diuji dengan database nyata dari versi yang sudah dipakai sebelum distribusi luas.

## 6. Cara verifikasi

GitHub Actions menjalankan dari repository root:

```bash
./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

Pada Windows gunakan:

```powershell
gradlew.bat --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

Jika sukses, output APK debug ada di:

```
app/build/outputs/apk/debug/app-debug.apk
```

Workflow mengunggah artifact bernama `catatan-keuangan-debug` hanya bila semua langkah sukses.

## 7. Putusan

Repository sudah memiliki perbaikan yang bermakna untuk konsistensi ledger, password hashing, backup, budget scoping, dan reproduktibilitas build. Akan tetapi, status akhir untuk CI pada HEAD branch, pengujian perangkat nyata, keamanan enkripsi data lokal, dan kompatibilitas backup v4/web masih perlu dibuktikan. **Jangan distribusikan sebagai aplikasi produksi hanya berdasarkan keberhasilan kompilasi atau deklarasi test.**
