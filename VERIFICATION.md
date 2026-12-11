# VERIFICATION.md — Catatan Keuangan (APK Android native)

Verifikasi independen oleh subagent verifikasi. Tanggal: 2026-12-06 (14:35–14:45 WIB).
APK yang diperiksa: `~/workspace/apk/catatan-keuangan-v1-debug.apk`.
Kode diperiksa: `~/workspace/apk-catatan-keuangan/` (tidak ada kode yang diubah).

## Ringkasan putusan

**BELUM layak diserahkan apa adanya — ada 1 bug nyata (test gagal) + 1 gerbang yang
tidak bisa lolos di VM ini.** Setelah 2 perbaikan di bawah, APK bisa diserahkan
untuk uji di HP (dengan catatan "belum teruji di perangkat" tetap berlaku).

1. **BUG NYATA — `parseReceiptLine` salah baca format struk "BARANG 2x HARGA"**
   (1 dari 25 unit test gagal; lihat §1). Dampak: Foto Struk menyimpan nama barang
   "GULA PASIR 2x", jumlah 1, total Rp 17.500 padahal seharusnya "GULA PASIR",
   jumlah 2, total Rp 35.000. Pengguna masih bisa mengoreksi di layar review
   sebelum simpan, tapi parser salah untuk format struk yang umum.
2. **Gerbang `testDebugUnitTest` via Gradle GAGAL di VM ini (infrastruktur, bukan
   kode test)** — 2x percobaan, 0 test berjalan, 0 file XML hasil. Penyebab:
   worker JVM Gradle mati sebelum test jalan (NPE `resultProcessor is null`).
   Test-test itu sendiri DIBUKTIKAN lolos lewat jalan lain (JUnit langsung, §1).

Temuan kecil lain (tidak menghalangi serah terima, tapi sebaiknya dibereskan):
- APK mendeklarasikan izin `INTERNET` + `ACCESS_NETWORK_STATE` (dari dependensi
  transitif ML Kit `datatransport`), padahal aplikasi mengklaim offline total dan
  kode tidak pernah memakai jaringan.
- `DESIGN.md` tidak mencatat tanggal commit terakhir per library (aturannya sendiri
  mewajibkan itu).
- `validateRaw` cadangan hanya memeriksa pecahan/negatif pada `transactions.amount`
  dan `wallets.balance`, bukan pada transfers/budgets/wishes/debts/bills/priceEntries.

---

## 1. Unit test

### 1a. Jalur resmi Gradle — GAGAL (infrastruktur)

Perintah: `cd ~/workspace/apk-catatan-keuangan && ./tools/run-gradle.sh testDebugUnitTest`

| Percobaan | Hasil | Durasi |
|---|---|---|
| 1 | `BUILD FAILED` — `:app:testDebugUnitTest FAILED` | 1m 23s |
| 2 (retry) | `BUILD FAILED` — identik | 40s |

Log (`/tmp/test-run.log`, `/tmp/test-run2.log`): ketiga worker mati dengan
`java.lang.NullPointerException: Cannot invoke "…TestResultProcessor.completed(…)"
because "this.resultProcessor" is null` di `SuiteTestClassProcessor.stop`
(`Gradle Test Executor 1/2/3 finished with non-zero exit value 1`).
Kompilasi test BERHASIL (`compileDebugUnitTestKotlin` executed, tanpa error) —
worker mati SETELAH kompilasi, SEBELUM test apa pun berjalan.
Bukti: `app/build/test-results/testDebugUnitTest/` hanya berisi `binary/output.bin`
(0 byte) — **tidak ada satu pun file XML hasil test**.

Penilaian: ini kegagalan infrastruktur lingkungan, bukan kegagalan assertion.
Konsisten dengan `PIPELINE.md §6.2`: semua koneksi TCP dari proses Java dicegat
sandbox VM ini, dan worker test Gradle adalah proses JVM terpisah yang berkomunikasi
balik lewat IPC loopback. Penyebab soket ini belum dibuktikan dari log (log hanya
menunjukkan NPE-nya), tapi pola "mati sebelum test jalan, deterministik 2x" cocok
dengan itu, bukan dengan bug kode test.

### 1b. Verifikasi pengganti — JUnit langsung (tanpa worker Gradle)

Karena gerbang resmi tidak bisa jalan, test dijalankan langsung dengan JUnitCore
terhadap kelas hasil kompilasi Gradle yang sama
(`app/build/tmp/kotlin-classes/debug` + `debugUnitTest`, junit 4.13.2,
kotlin-stdlib 2.0.20, kotlinx-serialization-json/core-jvm 1.7.3 dari `maven-local`).
Tidak ada kode aplikasi yang diubah; hanya classpath yang dirakit.

```
JUnit version 4.13.2
................E.........
Tests run: 25,  Failures: 1
```

| Kelas | Lolos | Gagal |
|---|---|---|
| MoneyTest (9 test: format Rupiah bertitik, parse, ketik, status 75%, sisa/hari, rollover, saran batas, sisa hari) | 9 | 0 |
| ReceiptTest (8 test: gabung pita, parse baris, tebak kategori, selisih total) | 7 | **1** |
| BackupTest (8 test: sintetis v3, round-trip, tolak file asing, versi salah, pecahan, negatif, kunci hilang, v2→bersama) | 8 | 0 |
| **Total** | **24** | **1** |

**Test yang gagal:**

```
1) parseReceiptLine_withQuantity(id.catatan.keuangan.ReceiptTest)
org.junit.ComparisonFailure: expected:<GULA PASIR[]> but was:<GULA PASIR[ 2x]>
    at id.catatan.keuangan.ReceiptTest.parseReceiptLine_withQuantity(ReceiptTest.kt:57)
```

Input: `"GULA PASIR 2x 17.500"`. Harapan test: nama `"GULA PASIR"`, qty 2,
harga satuan 17.500, total baris 35.000. Aktual: nama `"GULA PASIR 2x"`,
qty 1, total 17.500.

Akar masalah (`app/src/main/java/id/catatan/keuangan/util/Money.kt`,
`parseReceiptLine`, baris ~201–228): `LINE_PRICE_REGEX` lebih dulu memotong harga
di ujung baris sehingga `namePart = "GULA PASIR 2x"`, lalu `QTY_REGEX`
`(\d+)\s*[xX]\s*(\d{1,3}(?:[.,]\d{3})+|\d+)` mensyaratkan ADA angka SETELAH "x"
— di `namePart` tidak ada angka setelah "x", jadi tidak cocok dan kode jatuh ke
cabang else (qty 1, nama apa adanya). Format `"ITEM Nx HARGA"` (qty sebelum harga
akhir) tidak pernah ditangani; hanya format `"ITEM NxHARGA"` menempel yang cocok.

---

## 2. Verifikasi APK final

File: `~/workspace/apk/catatan-keuangan-v1-debug.apk`

| Item | Klaim agen implementasi | Hasil hitung ulang | Status |
|---|---|---|---|
| Ukuran | 62.801.979 byte | **62.801.979 byte** | COCOK |
| SHA-256 | `0b4526263288…cebece2b0` | **`0b4526263288fceeecf5762d4ba408f2745d2057934fc1a40522dc1cebece2b0`** | COCOK |
| Identik dengan build output | — | Byte-identik dengan `app/build/outputs/apk/debug/app-debug.apk` (dibangun 07:33, disalin 07:35) | COCOK |

`aapt dump badging`:

| Field | Nilai |
|---|---|
| package | `id.catatan.keuangan` |
| versionCode / versionName | 1 / **1.0.0** (catatan: PIPELINE.md tahap 2 menulis 0.1.0 — sudah dinaikkan ke 1.0.0) |
| compileSdk / targetSdk / minSdk | 34 / 34 / 26 |
| platformBuildVersionName | 14 |
| label | `Catatan Keuangan` |
| launchable-activity | `id.catatan.keuangan.MainActivity` |
| uses-permission | `CAMERA` (dideklarasikan di manifest aplikasi), `INTERNET`, `ACCESS_NETWORK_STATE`, `id.catatan.keuangan.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` |

`apksigner verify --verbose`: **Verifies**. v1 false, **v2 true**, v3 false, v3.1 false,
v4 false. **Number of signers: 1** (debug).

### Isi APK (dex + native)

- 577 file, total tak-terkompresi 107.611.458 byte; APK terkompresi 62.801.979 byte.
- **8 dex** (`classes.dex`–`classes8.dex`): 32.380 class defs total; `classes.dex`
  40.997.260 byte, `classes7.dex` 13.723.296 byte, `classes8.dex` 6.943.072 byte.
- Terkonfirmasi di dex (via `dexdump`): `AppDatabase_Impl` + 10 DAO `_Impl`
  (`BillDao`, `BudgetDao`, `CategoryDao`, `DebtDao`, `PriceDao`, `ProfileDao`,
  `TransactionDao`, `TransferDao`, `WalletDao`, `WishDao`), `TextRecognition` /
  `TextRecognizerOptions` (ML Kit), `CameraX`, `NavController`/`NavHostController`,
  DataStore (569 referensi), `kotlinx/serialization/json/Json` (53),
  `MainActivity` (52), `Holidays` (4).
- KSP ter-generate: `app/build/generated/ksp/debug/kotlin/id/catatan/keuangan/data/AppDatabase_Impl.kt`
  + 10 file DAO `_Impl` — klaim Room ter-generate TERBUKTI.
- **Penyebab ukuran ~60 MB**: native `.so` total 41.226.160 byte tak-terkompresi —
  `libmlkit_google_ocr_pipeline.so` ~11 MB × **4 ABI** (arm64-v8a 11.064.544,
  armeabi-v7a 6.781.940, x86 11.561.048, x86_64 11.626.128) ≈ 41 MB — plus
  `classes.dex` 41 MB (Compose/Material 3 + ML Kit + CameraX). 4 ABI adalah
  pendorong utama; split per-ABI (mis. hanya arm64-v8a) akan memangkas ~30 MB.

### Izin jaringan — temuan

`INTERNET` + `ACCESS_NETWORK_STATE` TIDAK dideklarasikan di
`app/src/main/AndroidManifest.xml`. Menurut
`app/build/outputs/logs/manifest-merger-debug-report.txt`, keduanya masuk dari
`com.google.android.datatransport:transport-backend-cct:2.3.3` (transitif ML Kit),
beserta service `TransportBackendDiscovery`. Kode aplikasi tidak pernah memakai
jaringan (grep §3h). Dampak praktis: tidak ada data yang dikirim oleh kode
aplikasi; tapi klaim "offline total" tidak sepenuhnya tercermin di manifest.
Perbaikan mudah: `tools:node="remove"` untuk kedua izin di manifest aplikasi.

---

## 3. Checklist kepatuhan

| # | Item | Hasil | Bukti |
|---|---|---|---|
| (a) | `PnL`/`ROI` kosong di `app/src/main` + `res` | **LOLOS** | `grep -rn 'PnL\|ROI'` dan `grep -rniw 'pnl\|roi'`: kosong. (Grep kasar `pnl\|roi` sempat cocok palsu pada kata "android"/"Theme" — diabaikan setelah grep berbatas kata.) |
| (b) | Seed 22 kategori id 1–22 sesuai SCHEMA.md | **LOLOS** | `Seed.kt`: 22 entri, nama/jenis/ikon/warna dicek satu per satu vs tabel SCHEMA.md — semua cocok, termasuk Gas/LPG id 16 (`cylinder`, #B45309) dan Air Minum/Galon id 17 (`glass-water`, #0284C7). |
| (c) | Tanpa bottom navigation | **LOLOS** | `grep BottomNavigation\|NavigationBar`: tidak ada. Navigasi memakai `ModalNavigationDrawer` (`MainActivity.kt:180`). |
| (d) | Backup.kt: tolak file asing sebelum data disentuh; v1/v2→bersama; konfirmasi+ringkasan; tolak pecahan/negatif; kunci ekspor = SCHEMA.md | **LOLOS dengan catatan** | `validateRaw` menolak versi ∉ 1–3, kunci `transactions`/`wallets`/`categories` hilang, amount pecahan/negatif — sebelum `parse`/impor. `parse` memetakan v1/v2 semua space → `"bersama"`. `SettingsScreens.kt:404` dialog "Pulihkan Data?" menampilkan jumlah catatan/dompet/kategori/profil + mode + versi, tombol "Ya, Ganti Semua Data". `BackupDto` memuat ke-14 kunci top-level SCHEMA.md. **Catatan:** pemeriksaan pecahan/negatif hanya untuk `transactions.amount` dan `wallets.balance` — tidak untuk transfers/budgets/wishes/debts/bills/priceEntries; `amount == quantity × unitPrice` pada `priceItem` tidak divalidasi saat impor (SCHEMA.md mensyaratkan); saldo dompet negatif tidak ditolak; `importBackup` mengatur settings setelah `replaceAllData`, di luar transaksi DB yang sama. |
| (e) | Foto Struk: foto TIDAK PERNAH disimpan | **LOLOS dengan nuansa** | Galeri: `loadBitmap` decode stream ke memori saja, tanpa tulis file (`Receipt.kt:454`). Kamera: file sementara `cacheDir/struk-<ts>.jpg` lalu `file.delete()` segera setelah decode, sebelum OCR (`Receipt.kt:204,215`). ML Kit hanya `InputImage.fromBitmap`. **Nuansa:** file `.jpg` sementara sempat ada di cacheDir; bila aplikasi crash tepat di antara simpan dan hapus, file basi bisa tertinggal di cache (bisa dibersihkan sistem). Bukan penyimpanan permanen; klaim berlaku secara substansi. |
| (f) | DESIGN.md: library (nama+versi+alasan+tanggal+lisensi) + sumber & tanggal akses libur SKB | **SEBAGIAN** | Tabel library ada (11 library + font Plus Jakarta Sans OFL, versi + alasan + lisensi, header "dicek 2026-12-06") — **tapi tanpa tanggal commit terakhir per library**, padahal aturan di DESIGN.md sendiri mewajibkan "tanggal pengecekan, commit terakhir, lisensi". Sumber libur lengkap: nomor SKB 2025/2026/2027 + URL Kemenko PMK + "diakses 2026-12-06". Data libur terverifikasi: 2025 = 17 LIBUR + 11 CUTI_BERSAMA; 2026 = 17 + 8; 2027 = 18 + 8 (total 79 entri) — cocok persis dengan DESIGN.md. |
| (g) | Tanpa kredensial mentah (hanya hash+salt) | **LOLOS** | `Entities.kt:23-24`: hanya `passwordHash`/`pinHash` (`"salt:hash"`). `Money.kt:79-90`: `sha256Hex`, `newSalt` (16-byte `SecureRandom`), `hashSecret = SHA-256("$salt:$secret")`. `Repository.kt:42-44,54,71,79,89-90`: buat/verifikasi/ubah kata sandi & PIN selalu lewat hash+salt. `SettingsStore.kt`: tidak ada field kata sandi/PIN. Profil impor dari cadangan dibuat tanpa kredensial (pengguna buat baru di HP). |
| (h) | Tanpa kode jaringan/server | **LOLOS dengan catatan** | `grep http://\|https://\|OkHttp\|Retrofit` di `app/src/main/java`: hanya 1 hasil — komentar sumber SKB di `Holidays.kt:10` (bukan kode jaringan). Skema deep link `catatankeuangan://undang` sah (invite). **Catatan:** izin INTERNET + ACCESS_NETWORK_STATE tetap ada di APK hasil merge (lihat §2). |

### Pemeriksaan tambahan (di luar checklist, dari klaim implementasi)

- **Semua layar selesai:** LOLOS di tingkat rute — 12 rute di `NavHost`
  (`MainActivity.kt:234-260`): beranda, riwayat, kalender, batas, dompet, tagihan,
  citacita, utang, laporan, struk, pengaturan, catat. Isi tiap layar TIDAK diuji
  di perangkat (lihat §4).
- **Login email + kata sandi; PIN kunci 5 menit:** LOLOS di tingkat kode —
  `AppViewModel.kt:92-98` mengunci bila `idleMs > 5 * 60 * 1000` setelah kembali
  ke depan; tidak ada kartu pilih profil / tombol Ganti Profil (grep bersih).
- **Invite tautan:** LOLOS di tingkat kode — `Repository.kt:358-376`: token 32-byte
  `SecureRandom`, hanya hash SHA-256 disimpan, kedaluwarsa 7 hari, status
  `pending` dicek (1x pakai). Teks jujur "tautan dibuka di HP yang sama karena
  aplikasi masih offline" ada di `SettingsScreens.kt:162,754`.
- **Rupiah bertitik:** LOLOS (unit test `MoneyTest` 9/9, termasuk
  `Rp 1.250.000`, `Rp 999.999.999`, format saat mengetik).
- **Plus Jakarta Sans dibundel (OFL):** LOLOS sebagian — `res/font/plus_jakarta_sans_var.ttf`
  (176.288 byte) ada DI DALAM APK (`res/font/plus_jakarta_sans_var.ttf`); tapi
  **tidak ada file teks lisensi OFL** di dalam APK.
- **Build `assembleDebug`:** TIDAK dijalankan ulang dari clean oleh verifikator
  (APK sudah byte-identik dengan output build 07:33); kompilasi kode terverifikasi
  lewat jalan test (§1a: `compileDebugKotlin` + `compileDebugUnitTestKotlin` sukses).

---

## 4. Uji impor cadangan sintetis (poin 5)

**Sudah dicakup oleh `BackupTest` yang ada — dan lolos.** File sintetis di
`BackupTest.kt` mengikuti SCHEMA.md (data palsu, bukan data pengguna): mode
`bersama`, 2 transaksi (Gaji Rp 5.000.000 masuk + Beras Rp 52.000 keluar dengan
`priceItem`), 2 dompet, 1 profil, budget, priceEntry. Test yang lolos:
`validateSyntheticV3_ok` (ringkasan: versi 3, mode bersama, 2 transaksi, 2 dompet),
`parseSyntheticV3_roundTrip` (encode → parse ulang, struktur sama),
`validate_rejectsForeignFile`, `validate_rejectsWrongVersion`,
`validate_rejectsFractionalAmount`, `validate_rejectsNegativeAmount`,
`validate_rejectsMissingKeys`, `parseV2_mapsAllToBersama`.
Tidak dibuat file cadangan sintetis terpisah — test yang ditulis implementasi
sudah persis mencakup kasus yang diminta, dan hasilnya diverifikasi lewat
eksekusi JUnit langsung (§1b).

---

## 5. Yang BELUM teruji (jujur)

- **Install + jalan di HP:** tidak ada emulator/KVM di VM ini — belum teruji sama sekali.
- **Foto Struk end-to-end di perangkat:** OCR ML Kit pada struk sungguhan, akurasi
  baca, dan alur review → simpan belum teruji. (Parser `parseReceiptLine` justru
  terbukti salah pada satu format umum — lihat §1b.)
- **Alur invite di perangkat:** pembuatan tautan → buka deep link → Setuju/Tolak
  belum teruji di perangkat (hanya kode).
- **Seluruh alur UI di layar kecil (360dp):** drawer, kalender grid, angka uang
  tidak terpotong, dialog over-budget — belum teruji.
- **Impor cadangan dari aplikasi web sungguhan** (file ekspor web asli) — hanya
  file sintetis yang diuji.
- **`assembleDebug` dari clean** tidak dijalankan ulang oleh verifikator.
- **Gerbang `testDebugUnitTest` via Gradle** belum pernah lolos di VM ini
  (2x gagal di infrastruktur worker).

---

## 6. Rekomendasi

**Jangan serahkan dulu; perbaiki 2 hal ini, lalu serahkan untuk uji HP:**

1. **Perbaiki `parseReceiptLine`** (`util/Money.kt`): tangani pola `"NAMA Nx HARGA"`
   — qty `N` sebelum harga akhir harus dikenali, nama dibersihkan dari `"Nx"`,
   total baris = qty × harga satuan. Test `parseReceiptLine_withQuantity` harus
   lolos. Ini bug yang terlihat pengguna di Foto Struk.
2. **Selesaikan gerbang test:** selidiki/dokumentasikan kegagalan worker Gradle
   `testDebugUnitTest` di VM ini (kemungkinan IPC loopback yang diblokir sandbox —
   sama seperti daemon Gradle), ATAU tetapkan eksekusi JUnit langsung sebagai
   gerbang pengganti yang sah dan catat di `DESIGN.md`/`PIPELINE.md`. Sampai salah
   satunya beres, klaim "unit test lolos" tidak bisa didasarkan pada perintah resmi.

**Opsional sebelum serah terima (usaha kecil, layak dipertimbangkan):**
- Hapus izin `INTERNET`/`ACCESS_NETWORK_STATE` dari manifest (`tools:node="remove"`)
  agar klaim offline total juga benar di tingkat izin.
- Lengkapi `DESIGN.md` dengan tanggal commit terakhir per library (sesuai aturan
  di file itu sendiri).
- Pertimbangkan split APK per-ABI (arm64-v8a saja) untuk memangkas 62,8 MB → ~30 MB.
- Sertakan teks lisensi OFL untuk Plus Jakarta Sans di dalam APK/repo.
  (Code 8: sudah tidak berlaku — font kini Outfit + Work Sans; teks OFL
  keduanya ada di APK sebagai `assets/OFL-Outfit.txt` +
  `assets/OFL-Work-Sans.txt`.)

## Code 8 — Arah C "Kontemporer" (2026-12-07, TDD evidence)

**Tugas:** selaraskan APK ke arah desain C (keputusan pengguna 08:18 WIB).
Routing via ecc-router → `ui-ux-pro-max` + `apk_release_custody` +
`tdd-workflow`. Token: MASTER.md Kontemporer (navy `#0F172A`, slate
`#334155`, biru `#0369A1`, latar `#F8FAFC`, kartu putih, garis `#E2E8F0`,
teks `#020617`/`#475569`, destruktif `#DC2626`; Outfit judul + Work Sans isi).

**RED (diberikan sebelum implementasi):**
- `compileDebugUnitTestKotlin` GAGAL — `ThemeTokensTest.kt` merujuk token
  baru yang belum ada (`Latar`, `BiruMuda`, `Merah`, `MerahTeks`, `Garis`,
  `AbuMuda` — unresolved reference). Bukti compile-time RED yang dimaksud
  skill (test baru merujuk API baru yang belum ada).
- Catatan lingkungan: percobaan pertama gagal karena runner memakai Gradle
  8.11.1 (AGP 9.5.3 butuh ≥9.6.0) — diatasi dengan
  `GRADLE_HOME=.../gradle-9.9.3`; bukan kegagalan test.

**GREEN:**
- `compileDebugUnitTestKotlin` BUILD SUCCESSFUL (3m 21s; warning
  deprecation lama saja: `Locale`, `DirectionsBike`/`TrendingUp`,
  compose rule v1 — bukan dari perubahan ini).
- `tools/run-unit-tests.sh` → **OK (104 tests)** — 101 lama + 3 test baru
  (`contrastRatio_directionC_allPairsPass`,
  `contrastRatio_merahTeksNeededOnLightRed`, `noOldDirectionTokens_remain`).
  `testDebugUnitTest` tetap mati (JUnit-direct tetap gerbangnya).

**Yang dijamin test yang lolos:**
| # | Jaminan | Test | Hasil |
|---|---|---|---|
| 1 | Semua slot M3 = token arah C, tanpa ungu default | `ThemeTokensTest.colorScheme_directionC_noPurpleDefaults` | PASS |
| 2 | Semua pasangan teks/latar arah C ≥4,5:1 | `ThemeTokensTest.contrastRatio_directionC_allPairsPass` | PASS |
| 3 | Merah `#DC2626` di MerahMuda gagal (3,95:1) → MerahTeks `#B91C1C` (5,30:1) dipakai di 2 titik | `ThemeTokensTest.contrastRatio_merahTeksNeededOnLightRed` | PASS |
| 4 | Tidak ada nama token/huruf lama di kode (`HijauTua`, `HijauMuda`, `MerahBata`, `Krem`, `AbuHangat`, `PlusJakartaSans`, `plus_jakarta`) | `ThemeTokensTest.noOldDirectionTokens_remain` | PASS |
| 5 | Outfit judul + Work Sans isi; fallback huruf sistem bila brand gagal | `FontFallbackTest` (3 test) | PASS |
| 6 | Crash fix code 7 tetap (jolly_logo bitmap, 0 `R.mipmap`) | `JollyLogoCrashTest` + `JollyLogoResourceTest` | PASS |
| 7 | Warna kategori/brand tanpa ungu (tidak diubah) | `ThemeTokensTest.seedColors/billPresetColors/brandColors_haveNoPurple` | PASS |

**Verifikasi APK (apk_release_custody):** `~/workspace/apk/Keuangan.apk` —
46.324.888 byte; SHA-256
`ca9aecd05986db8f63a4b33aabf3396ef55653329cb8c4e41dbeb0059e3a71aa`
(beda dari code 7 `961b8ca9…`; build pertama code 8 `e9108f32…` diganti
setelah 4 pembersihan hex hardcoded terakhir — isi sama, hanya nilai warna
di Reports/Common/SettingsScreens yang dipindah ke token); versionCode 8,
versionName 1.0.0;
apksigner Verifies, v2, 1 signer CN=Android Debug, cert `c3bb1d32…`
(sama dengan code 5/6/7 → pasang langsung di atas code 7); font
`outfit_regular/bold.ttf` + `work_sans_regular/bold.ttf` ada, 0
`plus_jakarta` di APK; 8 file `logo_` + `jolly_logo.png` ada;
`assets/OFL-Outfit.txt` + `assets/OFL-Work-Sans.txt` ada.

**Belum terverifikasi:** dibuka di HP POCO pengguna (setup → login →
drawer); tampilan visual nyata 15 layar (hanya render test + hitung
kontras, tanpa device/emulator); dark mode N/A (APK light-only).
- Perluas `validateRaw` ke semua field amount (transfers, budgets, bills, dll.)
  dan validasi `amount == quantity × unitPrice` pada `priceItem` saat impor.
