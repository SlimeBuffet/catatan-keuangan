# DESIGN.md — Catatan Keuangan (Android native)

> **Catatan status dokumen (2026-12-11):** dokumen desain ini adalah snapshot arsitektur awal (6 Desember 2026), bukan laporan keadaan build terbaru. Sejumlah detail teknis telah berubah: backup APK kini JSON v4, hash kredensial baru PBKDF2-HMAC-SHA256 (hash SHA-256 lama masih dapat diverifikasi), dan toolchain aktif tercatat di gradle/libs.versions.toml. Untuk fakta aktif gunakan README.md, PRODUCT.md, SCHEMA.md, TOOLCHAIN.md, dan VERIFICATION.md.

Arah: **"Buku kas rumah yang rapi dan tenang"** (sama dengan aplikasi web).

## 1. Kasus pakai, batasan, asumsi (system-design-primer langkah 1)

- 2 pengguna, 1 HP bersama (utama). ~100 transaksi/bulan, ~1.200/tahun.
  Rasio baca:tulis tinggi di Beranda/Laporan, tulis kecil (beberapa transaksi/hari).
- Offline total: tidak ada jaringan sama sekali saat mencatat. Satu-satunya jalan
  data keluar/masuk HP adalah file cadangan JSON v4 (lihat SCHEMA.md).
- Data sensitif (uang keluarga) — tidak ada telemetri, tidak ada foto yang disimpan,
  tidak ada data yang dikirim ke server mana pun. OCR Foto Struk on-device (ML Kit).
- Bahasa Indonesia, Rupiah, tanggal Indonesia, libur nasional SKB 3 Menteri 2025–2027.

## 2. Desain tingkat tinggi

```
UI (Compose + Material 3, NavigationDrawer)
  → ViewModel per layar (StateFlow)
  → Repository (satu pintu ke data; semua tulis uang dalam satu transaksi DB)
  → Room (SQLite, satu database, satu file) + DataStore (pengaturan kecil: mode, space aktif, kunci otomatis)
  → File cadangan JSON v4 (impor/ekspor, via Storage Access Framework)
  → ML Kit Text Recognition on-device (Foto Struk) + parser baris lokal
```

- Tidak ada server, tidak ada sync queue ke cloud. "Antrean" tidak diperlukan:
  tulis langsung ke Room dan langsung terlihat.
- Satu-satunya integrasi luar: berbagi tautan undangan via share sheet sistem,
  dan buka file cadangan via SAF. Keduanya tanpa server.

## 3. Komponen inti — skema Room (uang = Long integer Rupiah, JANGAN float)

- `profiles`: id, name, role (suami/istri), email (nullable), passwordHash (PBKDF2-HMAC-SHA256 + salt untuk hash baru; verifikasi hash SHA-256 legacy),
  pinHash (PBKDF2-HMAC-SHA256 + salt untuk hash baru; verifikasi hash SHA-256 legacy), color, space ("pribadi"), createdAt (epoch ms).
  Catatan: kata sandi/PIN hanya hash + salt yang disimpan; tidak ada PIN/kata sandi mentah.
- `wallets`: id, nickname, bankKey, bankName, owner (suami/istri/bersama),
  space (bersama/pribadi_suami/pribadi_istri), balance (Long), archived, createdAt.
- `categories`: id, name, kind (masuk/keluar), icon (nama Lucide), color (hex),
  isCustom, createdAt. Seed 22 kategori dari SCHEMA.md (id 1–22 dipertahankan agar
  cadangan v3 cocok).
- `transactions`: id, kind, amount (Long), date (YYYY-MM-DD), categoryId, walletId,
  note, priceItemName?, priceItemQuantity?, priceItemUnitPrice?, priceItemVariant?,
  priceItemSource? (struk/manual), enteredBy, space, createdAt.
- `transfers`: id, kind (tarik_tunai/setor_tunai/topup/pindah), amount, date,
  fromWalletId, toWalletId, note, enteredBy, space, createdAt.
- `budgets`: id, categoryId, month (YYYY-MM), limitAmount (Long), owner, rollover, space.
- `bills`: id, name, amount (Long), dueDay (1–31), space, categoryId?, color, icon,
  isSubscription, presetKey, reminderDays, walletId?, active, createdAt.
  `bill_payments`: billId, month (YYYY-MM), paidAt, transactionId? (tandai lunas per bulan).
- `debts`: id, kind (utang/piutang), personName, amount (Long), paidAmount (Long),
  dueDate?, note, space, createdAt. `debt_payments`: debtId, amount, date, transactionId?.
- `wishes`: id, name, icon, color, targetAmount (Long), deadline?, owner, space,
  achieved, createdAt. `wish_deposits`: wishId, walletId, amount, date, createdAt.
- `price_entries`: id, itemKey (nama lowercase + "|" + variant), itemName, variant?,
  quantity, unitPrice (Long), date, source, space, enteredBy, transactionId, createdAt.
- `settings` (DataStore, bukan Room): mode (bersama/pribadi), bersamaActive,
  activeSpace, inviteTokenHash?, inviteExpiresAt?, inviteStatus, portfolioName,
  lastActiveAt (untuk kunci otomatis 5 menit).

Aturan tulis uang (wajib, dalam satu transaksi Room):
- Tambah transaksi Masuk/Keluar: sisipkan transaksi (+ price entry bila ada) DAN
  sesuaikan saldo dompet dalam transaksi DB yang sama. Gagal = tidak ada yang berubah.
- Transfer antar dompet: kurangi dompet asal + tambah dompet tujuan + catat transfer,
  satu transaksi DB. TIDAK PERNAH mengubah total Masuk/Keluar.
- Setor ke Cita-cita: kurangi dompet + tambah simpanan cita-cita, satu transaksi DB.
  Bukan Keluar.
- Hapus transaksi: balikkan efek ke saldo dompet (kembalikan), lalu hapus.
- Transaksi TIDAK BOLEH masuk kategori arah berlawanan (Masuk ke kategori Keluar
  dan sebaliknya) — tolak dengan bahasa biasa.
- Tagihan pribadi tidak boleh dibayar dari space orang lain.

## 4. Skala (anti-over-engineering, aturan 2 pengguna)

- 10.000 transaksi ≈ < 5 MB SQLite. Semua kueri per bulan (indeks pada date + space).
  Tidak ada microservice, sharding, atau load balancer.
- Back-of-the-envelope: 2 orang × ~5 transaksi/hari × 365 ≈ 3.650 baris/tahun —
  remeh untuk SQLite di HP mana pun.

## CAP, konsistensi, cache (ditulis eksplisit)

- CAP: satu perangkat, satu database → konsistensi kuat lokal (transaksi DB).
  Tidak ada partisi jaringan yang perlu ditoleransi di dalam aplikasi.
- Pola tulis: write-through ke Room; ringkasan (Sisa Bulan Ini, per-hari, Laporan)
  dihitung dari Room saat layar dibuka (cache-aside tidak diperlukan — data kecil).
- JANGAN PERNAH write-behind untuk data uang.

## Token desain (satu sumber — file ini)

- Warna: Krem kertas `#FAF7F2` (latar), Hijau daun tua `#14532D` (primer),
  Hijau muda `#DCFCE7` (latar aktif), Merah bata `#B91C1C` (bahaya/keluar),
  Merah muda `#FEE2E2` (latar bahaya), Tinta `#1C1917` (teks), Abu hangat `#78716C`
  (teks sekunder — HANYA di latar putih, 4,80:1; di latar Krem pakai AbuTeks
  `#57534E`, 7,14:1). 60/30/10. TANPA gradient, TANPA ungu-biru (#7C3AED dilarang).
- **Tema: terang saja di v1 (keputusan audit §4 no. 6, code 6).** Tidak ada
  mode gelap — `darkColorScheme` sengaja tidak dipakai. Alasan: kontras mode
  gelap belum pernah diukur, dan semua token/komponen dirancang untuk latar
  krem terang. Bila mode gelap diminta nanti, ukur dulu kontrasnya per layar.
- **Token baru code 6:** `AmberGelap #B45309` (status "Hampir habis"),
  `AbuNonTeks #A8A29E` (dekorasi/disabled saja, bukan teks), `AbuGelap #44403C`,
  `KuningTeks #854D0E` (teks nama libur/cuti — KuningCuti `#CA8A04` hanya
  untuk titik 6dp, bukan teks, karena sebagai teks hanya 2,94:1).
  Radius tombol 8dp (`ButtonShape`), radius dialog 16dp (`DialogShape`).
- Tipografi: Plus Jakarta Sans (judul + angka uang; bundel font TTF berlisensi OFL
  di `res/font`, tanpa unduhan saat jalan) + system sans untuk isi.
- Jarak: 4 / 8 / 12 / 16 / 24 / 32 / 48 / 64 / 96. Skala tipe rasio ≥ 1,25.
- **Aturan token (2026-12-06, pelajaran dari keluhan "UI jelek"):** SEMUA token
  turunan `lightColorScheme()` WAJIB di-override eksplisit di `Theme.kt`.
  Default Material 3 mengandung ungu — `secondaryContainer` #E8DEF8,
  `surfaceContainerLow` #F7F2FA, `surfaceContainerHigh` #ECE6F0,
  `inverseSurface` #322F35 — dan komponen yang memakai default itu (menu
  drawer aktif, semua `AlertDialog`, `DatePickerDialog`) tampil keunguan,
  menyimpang dari palet ini. `LightColors` bersifat `internal` supaya
  `ThemeTokensTest` mengunci token-token itu. Komponen yang warnanya
  penting (drawer, judul TopAppBar) juga diberi warna eksplisit di
  pemanggilnya, bukan hanya mengandalkan token.

## Alur pertama — first open (2026-12-06)

Standar onboarding aplikasi keuangan (Android Developers: Authentication &
Onboarding; panduan sign-up): satu layar sambutan yang jelas → form Daftar
minimal → pilihan mode → undang pasangan. Akun di awal SAH untuk aplikasi
ini (data per rumah tangga, offline), tapi Daftar vs Masuk harus langsung
terlihat dan formnya minimal.

- **Sambutan:** mark aplikasi (ikon dompet di kotak hijau tua) + nama +
  satu kalimat manfaat ("berapa sisa bulan ini, langsung kelihatan") +
  jaminan offline ("tersimpan di HP ini saja"). Tombol utama **Daftar**,
  tautan **"Sudah punya akun? Masuk"**. Tanpa dinding izin, tanpa tur panjang.
- **Daftar (minimal):** Nama + peran Suami/Istri (satu ketuk — wajib karena
  tiap catatan diberi nama siapa yang mencatat) + Email + Kata sandi
  (tombol lihat/sembunyikan, TANPA kolom "ulangi kata sandi"). TIDAK ada
  PIN di sini — PIN hanya untuk buka kunci setelah kunci otomatis 5 menit,
  dibuat nanti di Pengaturan → "Buat PIN". Email ganda ditolak dengan pesan
  yang menyuruh masuk. Pesan salah tampil INLINE di layar (bukan snackbar:
  layar ini di luar Scaffold sehingga snackbar tidak terlihat).
- **Mode — SESUDAH daftar, bukan sebelum:** kartu pilihan "Bersama Suami
  Istri" / "Pribadi Saja" (yang dipilih hijau muda + garis hijau tua).
- **Undang pasangan (hanya bila Bersama):** kartu tautan + Bagikan /
  "Nanti Saja" — langkah ini HANYA tampil bila `setupDone` belum di-set.
  Dulu `setupDone=true` di-set sebelum tautan dibuat, sehingga
  `SetupScreen` langsung tertutup dan kartu undangannya TIDAK PERNAH
  terlihat (bug, terbukti dari pembacaan kode 2026-12-06).
- **Masuk di awal:** dari sambutan/daftar, "Sudah punya akun? Masuk"
  membuka `LoginScreen` (dengan tautan "Belum punya akun? Daftar" kembali).
  Profil tanpa PIN tidak pernah dikunci otomatis (`checkLockOnResume`
  memeriksa `hasPin`); PIN dibuat lewat `setPin` di Pengaturan.
- Radius: 12dp kartu, 8dp tombol/chip. Satu CTA utama per layar.
- Material 3: `MaterialTheme` dengan skema warna dari token di atas; `ModalNavigationDrawer`
  untuk navigasi kiri; tidak ada bottom navigation.
- Aksesibilitas (WCAG 2.2 AA): kontras teks ≥ 4,5:1; semua kontrol punya focus ring
  yang jelas; angka uang tidak boleh terpotong (gunakan `maxLines=1` + ukuran yang muat,
  jangan `ellipsize` pada angka uang tanpa tooltip); target sentuh ≥ 48dp;
  status jangan hanya dari warna (tambah teks/ikon: Aman / Hampir habis / Lewat batas).
- Ikon: Material Icons (Compose) + pemetaan ikon Lucide kategori → padanan Material
  terdekat; JANGAN emoji sebagai ikon. Logo bank/e-wallet: logo asli bila tersedia
  (aset berlisensi), bila tidak tersedia pakai chip inisial warna brand (fallback yang
  sudah disepakati) — JANGAN meniru/menggambar ulang logo.
- Hards (kasus tepi): jumlah sangat besar (Rp 999.999.999), nama kategori panjang,
  saldo negatif, state kosong (belum ada transaksi), mode offline.

## Trade-off (ditulis, bukan diam-diam)

| Keputusan | Yang didapat | Yang dikorbankan |
|---|---|---|
| Native Room, tanpa server | Offline penuh, data di HP, tanpa biaya | Tidak ada sinkron 2 HP; pindah HP = file cadangan |
| Invite tautan di 1 HP | Sederhana, tanpa email/server | Pasangan harus buka tautan di HP yang sama |
| ML Kit on-device untuk Foto Struk | Gratis, offline, foto tidak keluar HP | Akurasi tergantung kualitas foto; struk kusut/panjang bisa gagal — review per barang wajib |
| Grafik digambar sendiri (Compose Canvas) bila memungkinkan | Tanpa dependensi berat | Waktu implementasi lebih lama daripada memakai library grafik |
| Debug-signed APK | Langsung dipasang dari file | Bukan Play Store; update = pasang file baru |

## Library yang diadopsi (catat SETELAH verifikasi di repo masing-masing)

Aturan seleksi (wajib): Compose-first; masih dirawat (cek tanggal commit terakhir +
status arsip di repo-nya); lisensi Apache-2.0/MIT; satu library per kebutuhan.
Kandidat awal (verifikasi dulu, jangan langsung adopsi):
- Grafik: Vico (Compose, Apache-2.0) atau WilliamChart — buka repo-nya, cek commit terakhir.
  Bila keduanya tidak memenuhi syarat, gambar dengan Compose Canvas (donut + batang).
- Kamera: CameraX (resmi, Apache-2.0) untuk Foto Struk; galeri via ActivityResultContracts.
- OCR: ML Kit Text Recognition on-device (`com.google.mlkit:text-recognition`,
  `com.google.mlkit:text-recognition-devanagari` TIDAK perlu; yang Latin saja).
- Navigasi: Navigation Compose (resmi). Penyimpanan: Room + DataStore Preferences.
  JSON: kotlinx.serialization. Gambar: tidak perlu Coil (tanpa gambar jaringan).
- Kalender: JANGAN pakai library kalender View-era (MaterialDateTimePicker /
  CompactCalendarView) bila tidak ada padanan Compose yang dirawat — grid kalender
  digambar sendiri dengan Compose (LazyVerticalGrid), dan pemilih tanggal memakai
  `DatePicker` Material 3.
- Dialog: Material 3 `AlertDialog` bawaan (bukan material-dialogs View-era).

Setiap library yang akhirnya dipakai WAJIB dicatat di sini dengan: nama + versi,
alasan, tanggal pengecekan, commit terakhir, lisensi.

## Data libur nasional (SKB 3 Menteri 2025–2027)

Tabel libur nasional + cuti bersama 2025, 2026, 2027 disematkan sebagai data statis
di aplikasi (`data/Holidays.kt`). Minggu + libur merah; cuti bersama titik
kuning + nama libur tampil di ringkasan hari. Di luar 2025–2027 hanya Minggu yang merah.

Sumber (diakses 2026-12-06):
- 2025: SKB Menteri Agama No. 1017/2024, Menteri Ketenagakerjaan No. 2/2024,
  Menteri PANRB No. 2/2024 (14 Okt 2024); diubah SKB No. 933/2025, No. 1/2025,
  No. 3/2025 (7 Agu 2025, tambah cuti bersama 18 Agu 2025). 17 libur + 11 cuti bersama.
  Pengumuman Kemenko PMK: https://www2.kemenkopmk.go.id/pemerintah-tetapkan-hari-libur-nasional-dan-cuti-bersama-tahun-2025
- 2026: SKB Menteri Agama No. 1497/2025, Menteri Ketenagakerjaan No. 2/2025,
  Menteri PANRB No. 5/2025 (19 Sep 2025). 17 libur + 8 cuti bersama.
- 2027: SKB Menteri Agama No. 1205/2026, Menteri Ketenagakerjaan No. 3/2026,
  Menteri PANRB No. 2/2026 (15 Sep 2026). 18 libur + 8 cuti bersama.
Tanggal Idul Fitri / Idul Adha mengikuti sidang isbat Menteri Agama; 2025–2026
cocok dengan SKB, 2027 masih rencana.

## Library yang akhirnya dipakai (dicek 2026-12-06)

Tanggal di bawah adalah tanggal **rilis versi yang di-pin** (sumber dicatat per
baris). Library Google/AndroidX tidak punya repo commit publik per versi, jadi
tanggal rilis + sumbernya yang dicatat, sesuai aturan file ini. Plus Jakarta
Sans memakai tanggal commit terakhir di repo GitHub-nya. KSP dicatat juga
karena dipakai build (bukan runtime). ML Kit: tanggal rilis 16.0.1 **tidak
dapat diverifikasi pada 2026-12-06** — halaman rilis ML Kit Google tidak
mencantumkan tanggal per versi dan artefaknya tidak ada di Maven Central
(hanya di Google Maven tanpa tanggal); ditulis jujur di sini, bukan dikosongkan.

| Library | Versi | Rilis versi yang di-pin | Alasan | Lisensi |
|---|---|---|---|---|
| Compose BOM + material3 | 2024.09.00 / 1.3.0 | 4 Sep 2024 (pengumuman Compose 1.7 stabil, developer.android.com/jetpack/androidx/releases/compose; material3 1.3.0 juga 4 Sep 2024, mvnrepository.com) | UI Material 3 | Apache-2.0 |
| androidx.activity:activity-compose | 1.9.2 | 4 Sep 2024 (developer.android.com/jetpack/androidx/releases/activity; whatsnew.fyi) | Compose di Activity | Apache-2.0 |
| androidx.core:core-ktx | 1.13.1 | 1 Mei 2024 (mvnrepository.com/artifact/androidx.core/core-ktx) | Ekstensi Kotlin AndroidX | Apache-2.0 |
| androidx.room (runtime/ktx/compiler via KSP) | 2.6.1 | 29 Nov 2023 (developer.android.com/jetpack/androidx/releases/room) | Database lokal offline | Apache-2.0 |
| androidx.navigation:navigation-compose | 2.7.7 | 7 Feb 2024 (developer.android.com/jetpack/androidx/releases/navigation) | Navigasi antar layar | Apache-2.0 |
| androidx.lifecycle (runtime-compose, viewmodel-compose) | 2.8.7 | 30 Okt 2024 (mvnrepository.com — lifecycle-runtime-ktx / lifecycle-viewmodel-compose 2.8.7) | ViewModel + StateFlow | Apache-2.0 |
| kotlinx-serialization-json | 1.7.3 | 19 Sep 2024 (mvnrepository.com/artifact/org.jetbrains.kotlinx/kotlinx-serialization-json) | Cadangan JSON v4 | Apache-2.0 |
| ML Kit text-recognition (on-device) | 16.0.1 | tidak dapat diverifikasi pada 2026-12-06 (lihat catatan di atas tabel) | OCR Foto Struk, tanpa server | Apache-2.0 |
| CameraX (core/camera2/lifecycle/view) | 1.3.4 | 12 Jun 2024 (mvnrepository.com/artifact/androidx.camera/camera-video 1.3.4 — semua artefak camera-* 1.3.4 satu rilis yang sama) | Kamera Foto Struk | Apache-2.0 |
| DataStore Preferences | 1.1.1 | 1 Mei 2024 (developer.android.com/jetpack/androidx/releases/datastore) | Pengaturan kecil + kunci otomatis | Apache-2.0 |
| KSP (com.google.devtools.ksp, plugin build) | 2.0.20-1.0.24 | 22 Agu 2024 (rilis GitHub google/ksp, tag 2.0.20-1.0.24; mengikuti Kotlin 2.0.20 yang rilis 22 Agu 2024) | Prosesor anotasi Room | Apache-2.0 |
| Plus Jakarta Sans (font, dibundel) | — (Google Fonts) | Commit terakhir 18 Jan 2024 (repo GitHub tokotype/PlusJakartaSans, commit 18d1cd2f, "merged Plus Jakarta Sans Cyrillic"); teks lisensi OFL 1.1 disertakan di APK sebagai `assets/OFL-Plus-Jakarta-Sans.txt` dan disebut di layar Pengaturan → Tentang | Judul + angka uang | OFL 1.1 |
| junit (test saja) | 4.13.2 | 13 Feb 2021 (rilis GitHub junit-team/junit4, tag r4.13.2) | Unit test | EPL-1.0 |

Grafik TIDAK memakai library: Vico/WilliamChart tidak diadopsi — batang dan donut
digambar sendiri dengan Compose Canvas (sesuai trade-off di atas).
Kalender TIDAK memakai library: grid digambar sendiri dengan Compose.
Ikon kategori memakai Material Icons (Compose) sebagai padanan terdekat nama ikon
Lucide; logo bank/e-wallet memakai chip inisial warna brand bila logo asli tidak
tersedia (fallback yang sudah disepakati).

## Pre-ship gate (Android — impeccable web-only, jadi gate-nya native)

- `./gradlew assembleDebug` lolos + unit test lolos (`./gradlew testDebugUnitTest`).
  **Catatan 2026-12-06:** `testDebugUnitTest` via Gradle GAGAL deterministik 3x
  di VM ini (worker JVM mati NPE `resultProcessor is null` sebelum test jalan;
  lihat PIPELINE.md §6.4). Gerbang pengganti yang sah dan ditetapkan:
  `./tools/run-gradle.sh compileDebugUnitTestKotlin` lalu
  `./tools/run-unit-tests.sh` (JUnitCore langsung) — harus hijau dengan angka
  (terakhir: OK 41 tests, 2026-12-06 — 34 lama + 3 FontFallbackTest + 3
  formatRupiahCompact + 1 ThemeTokensTest).
- Unit test wajib: parsing impor JSON v4 (file uji buatan sendiri), format Rupiah
  bertitik (termasuk saat mengetik), matematika Batas Belanja (sisa per hari,
  status 75%, rollover), penggabungan pita Foto Struk.
- `validateRaw` cadangan (Backup.kt) wajib menolak SEBELUM data disentuh:
  amount pecahan/negatif di SEMUA field uang (transaksi, saldo dompet — saldo
  negatif ditolak, transfer, batas belanja, target cita-cita, setoran, utang/
  piutang + yang sudah dibayar, tagihan, harga satuan daftar harga, priceItem),
  dan `amount == quantity × unitPrice` bila `priceItem` ada.
- Izin jaringan: `INTERNET` + `ACCESS_NETWORK_STATE` dihapus dari manifest
  (`tools:node="remove"`, masuk dari datatransport transitif ML Kit) —
  dibuktikan hilang lewat `aapt dump badging` pada APK final.
- Lisensi font: teks OFL 1.1 Plus Jakarta Sans disertakan di APK sebagai
  `assets/OFL-Plus-Jakarta-Sans.txt` (dibuktikan lewat `unzip -l`) dan disebut
  di layar Pengaturan → Tentang.
- Verifikasi APK: `aapt dump badging` (package `id.catatan.keuangan`, label
  "Catatan Keuangan", versionCode/versionName) + ukuran file + SHA-256.
- Cek manual: semua layar di lebar kecil (360dp), angka uang tidak terpotong,
  drawer berisi semua menu + Keluar di bawah, tidak ada istilah PnL/ROI di string mana pun
  (grep `PnL|ROI` pada `res/` dan `src/` harus kosong).
- Uji install di emulator HANYA bila memungkinkan tanpa KVM; bila tidak, nyatakan
  jujur "install di HP belum teruji" — jangan klaim sudah teruji.
- Hapus semua data uji dari APK sebelum diserahkan (database awal kosong; seed hanya
  22 kategori + pengaturan awal; BUKAN data pengguna asli).
