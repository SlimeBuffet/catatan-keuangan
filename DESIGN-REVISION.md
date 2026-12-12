# DESIGN-REVISION.md — Revisi Total UI/UX APK "Catatan Keuangan" (code 6)

> **Status:** spesifikasi audit + revisi untuk build agent. **READ-ONLY terhadap kode selama audit** —
> tidak satu baris kode pun diubah; satu-satunya file yang ditulis adalah file ini.
> **Tanggal audit:** 2026-12-07. **Basis kode:** code 5 (debug keystore ter-pin, `versionCode 5`).
> **Cakupan:** 15 layar yang diminta + Utang & Pinjaman (ada di drawer, tidak ada di daftar) +
> 3 layar pendukung (Kunci PIN, Terima Undangan, Catatan Kerusakan).
>
> **Catatan ruang lingkup (MEMORY 2026-12-07 00:56 WIB):** build agent revisi ini JUGA membawa
> mandat upgrade sistem (governance v1.0: Kotlin 2.5.0 — fallback 2.4.21 bila KSP 2.5.x belum
> terverifikasi — AGP 9.5.3, Gradle 9.9.3, Compose BOM 2026.12.00, SDK 36/36/24,
> `libs.versions.toml`, lint diaktifkan lagi, gate test JUnit-direct dipertahankan).
> Spesifikasi di file ini **hanya UI/UX** dan TIDAK BOLEH dilanggar oleh upgrade itu:
> setelah upgrade, verifikasi ulang token anti-ungu (`ThemeTokensTest`), bentuk dialog,
> dan semua P0 di §4. Bila suatu upgrade merusak build, revert upgrade itu dan catat jujur —
> jangan mengorbankan spek UI demi versi baru.

## 0. Metode audit + hasil skill ui-ux-pro-max

**Yang dibaca:** `PRODUCT.md`, `DESIGN.md`, `SCHEMA.md`, `PIPELINE.md` (§3.6–3.7),
`LOGO-RESMI.md`, seluruh `app/src/main/java/id/catatan/keuangan/ui/` (11 file),
`MainActivity.kt`, `data/Seed.kt`, `data/CategoryCatalog.kt`, `data/Entities.kt`,
`util/Money.kt`, `res/values/{strings,themes,icon_colors}.xml`, `AndroidManifest.xml`,
`res/font/plus_jakarta_sans.xml`. **Yang TIDAK dibaca/dijalankan:** build Gradle, emulator,
HP sungguhan (tidak ada di VM ini).

**Skill ui-ux-pro-max dipakai** (`SKILL.md` + `references/pro-rules.md` dibaca penuh):

| Query | Hasil | Dipakai sebagai |
|---|---|---|
| `search.py "personal finance household tracker calm" --design-system -p "CatatanKeuangan" --density 6 --motion 3 --variance 3` | Style **Minimalism & Swiss Style** (clean, spacious, grid-based, kontras tinggi, light+dark didukung); pattern Product Demo + Features; motion subtle 300–400 ms; anti-pattern: pure white background | Arah desain §1: minimal, tenang, grid, hierarki tegas, motion halus 200–250 ms. **DITOLAK mentah-mentah:** palet generator (primary `#1E40AF`, background gelap `#0F172A`, aksen `#059669`) dan pasangan tipografi **Caveat/Quicksand** (handwritten) — ketiganya melanggar keputusan terkunci (primer HijauTua `#14532D` di Krem `#FAF7F2`, Plus Jakarta Sans). Generator dipakai untuk *arah*, bukan angka. |
| `search.py "finance dashboard mobile" --stack jetpack-compose` | **0 hasil** | Dicoba ulang sekali dengan `"dashboard mobile" --stack jetpack-compose` → **0 hasil lagi**. Dinyatakan eksplisit: database skill TIDAK punya panduan jetpack-compose untuk query ini. Fallback = tabel prioritas skill (§1–§3 pro-rules) + panduan Material 3 resmi, dilabeli sebagai fallback, bukan hasil database. |
| `search.py "error summary validation" --domain ux` | 3 hasil: error summary harus fokus + tautan ke field; jangan hapus input setelah gagal; jangan validasi prematur | Diterapkan di P0-5 / P1-11: error inline di dekat field, input dipertahankan, validasi saat submit/blur. |
| `search.py "touch target minimum" --domain ux` | 48dp Android, jarak antar-target ≥8dp | Diterapkan di P0-3/P0-4/P1-8. |

**Perintah skill yang TIDAK dijalankan:** `--persist`/`--preview` tidak dipakai (tugas ini
menghasilkan satu file spek, bukan `design-system/` baru). Catatan koreksi terhadap brief:
di versi skill yang terpasang, flag `--tokens`, `--preview`, `--rtl` **ADA** (`search.py --help`
menampilkannya); yang benar-benar tidak ada hanya `--dry-run`. Flag trap di `skill.yaml`
tetap berlaku untuk `--dry-run`.

**Keputusan terkunci (dijaga di seluruh spek — pelanggaran = temuan):**
sidebar kiri saja (tanpa bottom navbar); kalender grid asli 1–31 (Sen–Min, Minggu + libur merah,
cuti bersama titik kuning, nama libur SKB 3 Menteri 2025–2027); login email + kata sandi,
PIN hanya untuk kunci otomatis 5 menit; istilah hanya **Masuk / Keluar / Sisa** (tanpa PnL/ROI —
grep eksak `\bPnL\b|\bROI\b|Portofolio|Rekonsiliasi|Sinkronisasi|Autentikasi` pada
`src/` + `strings.xml`: **0 hasil, LULUS**); Rupiah bertitik (`Rp 1.250.000`);
bahasa manusia sehari-hari; offline-first; dompet manual per pemilik (Suami/Istri/Bersama) +
nickname; mode Bersama/Pribadi dengan ruang terpisah; invite lewat tautan saja; ikon Jolly;
font Plus Jakarta Sans statis + fallback huruf sistem; penangkap crash (CrashLog);
**token warna anti-ungu** (tanpa ungu Material 3 di mana pun).

**Ringkasan hasil audit (detail di §3–§4): P0 = 9, P1 = 22, P2 = 20.**
Temuan terbesar: (1) ungu MASIH bocor lewat data seed, bukan lewat tema;
(2) form edit transaksi menampilkan nilai default; (3) baris chip meluber di HP 360dp;
(4) validasi dialog lewat snackbar yang tidak terlihat; (5) Foto Struk hanya menawarkan
8 kategori; (6) tidak ada loading state di layar mana pun; (7) huruf putih tak terbaca
di chip brand terang; (8) kontras teks libur cuti bersama 2,94:1.
Yang SUDAH BENAR dan jangan dirusak: token M3 di `Theme.kt` (semua turunan di-override,
`LightColors` internal + `ThemeTokensTest`), alur setup 4 langkah + error inline,
kalender grid + titik cuti + nama libur, `formatRupiah`/`formatRupiahCompact`,
`BrandLogoOrChip` (logo resmi bila ada, chip bila belum), dialog konfirmasi Pulihkan Data,
CrashLogScreen sebelum login.

---

## 1. DESIGN.md ringkas untuk revisi ini (satu-satunya sumber token)

### 1.1 Warna — 6 warna bernama (sudah ada di `Theme.kt:91-98`, PERTAHANKAN)

| Token | Hex | Peran | Kontras terukur (WCAG) |
|---|---|---|---|
| `Krem` | `#FAF7F2` | Latar aplikasi | — |
| `HijauTua` | `#14532D` | Primer: tombol utama, teks angka Sisa positif, ikon aktif | 9,11:1 di putih; 8,30:1 di `HijauMuda`; putih di atasnya 9,11:1 |
| `HijauMuda` | `#DCFCE7` | Latar aktif/terpilih (chip terpilih, drawer aktif, kartu undangan) | Tinta di atasnya 15,92:1 |
| `MerahBata` | `#B91C1C` | Keluar / bahaya / tanggal merah | 6,47:1 di putih; putih di atasnya 6,47:1 |
| `MerahMuda` | `#FEE2E2` | Latar bahaya (kartu peringatan tagihan) | `MerahBata` di atasnya 5,30:1 |
| `Tinta` | `#1C1917` | Teks utama | 16,37:1 di Krem; 17,49:1 di putih |
| `KuningCuti` | `#CA8A04` | **DOT cuti bersama saja (bentuk, bukan teks)** | 2,94:1 di putih — **DILARANG untuk teks** (lihat P0-8) |

### 1.2 Token BARU yang wajib dibuat terpusat di `Theme.kt` (jangan hardcode lagi)

| Token baru | Hex | Menggantikan hardcode di | Alasan |
|---|---|---|---|
| `AbuTeks` | `#57534E` | `AbuHangat` (`#78716C`) untuk teks di latar Krem | `AbuHangat` di Krem = **4,49:1 (GAGAL 4,5:1)**; di `#F5EFE6` = 4,20:1. `AbuTeks` = 7,14:1 di Krem, 6,67:1 di `#F5EFE6`. `AbuHangat` BOLEH tetap dipakai hanya untuk teks di atas **putih** (4,80:1, lulus tipis) dan untuk ikon dekoratif — semua teks sekunder di latar Krem pindah ke `AbuTeks`. |
| `AmberGelap` | `#B45309` | `Color(0xFFB45309)` di `ScreensBudget.kt:185,203` | Status "Hampir habis" (5,02:1 di putih, lulus). |
| `AbuGaris` | `#D6D3D1` | `Color(0xFFD6D3D1)` di `SettingsScreens.kt:752` | = token `outline` yang sudah ada — pakai `MaterialTheme.colorScheme.outline`, jangan duplikat hex. |
| `KuningTeks` | `#854D0E` | `KuningCuti` untuk teks libur | `#854D0E` di putih ≈ 5,9:1 (wajib diuji ≥4,5:1 sebelum pakai). Nama libur/cuti di ringkasan hari + daftar libur memakai ini, bukan `#CA8A04`. |
| `TintaDiBrand` | aturan, bukan 1 hex | `BrandInitialChip` (`Theme.kt:361-380`) | Huruf chip inisial **mengikuti kecerahan warna brand**: putih hanya bila kontras ≥4,5:1; bila tidak, pakai `Tinta`. Bukti: putih di `#FFD100` (Jago) = 1,46:1; `#FACC15` (PLN) = 1,53:1; `#00AED6` (GoPay) = 2,62:1; `#FF6B00` (SeaBank) = 2,86:1; `#00A651` (Permata) = 3,19:1; `#F15A23` (BNI) = 3,37:1; `#EE4D2D` (ShopeePay) = 3,66:1 — SEMUA GAGAL. Putih lulus hanya di BCA 6,38:1; BRI 7,82:1; Mandiri 10,80:1; OVO 9,43:1. Implementasi: fungsi murni `initialTextColor(bgHex)` + unit test per brand. |
| `UnguPengganti` | lihat P0-1 | `Seed.kt` | Bukan 1 token: tiap pemakaian ungu diganti per kasus (P0-1). |

### 1.3 Abu tinted — 10 tingkat (dari Krem, hangat, tanpa biru/ungu)

| # | Hex | Nama pakai | Pemakaian |
|---|---|---|---|
| 1 | `#FFFFFF` | `surface` (sudah token M3) | Kartu — **ganti 18× `Color.White` hardcode** (§2.2) |
| 2 | `#FAF7F2` | `Krem` | Latar aplikasi |
| 3 | `#F5EFE6` | `surfaceContainer` / `surfaceDim` (sudah token M3) | Latar kartu sekunder, track progress |
| 4 | `#E7E5E4` | `outlineVariant` (sudah token M3) | Garis halus, divider |
| 5 | `#D6D3D1` | `outline` (sudah token M3) | Garis kartu tidak terpilih |
| 6 | `#A8A29E` | `AbuNonTeks` (BARU) | Placeholder/disabled/dekorasi saja — **bukan teks** |
| 7 | `#78716C` | `AbuHangat` | Teks sekunder **hanya di atas putih**; ikon non-teks |
| 8 | `#57534E` | `AbuTeks` (BARU) | Teks sekunder di Krem / `#F5EFE6` |
| 9 | `#44403C` | `AbuGelap` (BARU, = warna kategori Rokok) | Teks tersier, label chip |
| 10 | `#1C1917` | `Tinta` | Teks utama |

### 1.4 Rasio 60-30-10 (diukur per layar, bukan per komponen)

- **60** — permukaan netral: Krem + putih (latar + kartu).
- **30** — HijauTua/HijauMuda + Tinta (tombol utama, teks, ikon aktif, chip terpilih).
- **10** — semantik + warna data: MerahBata/MerahMuda (keluar/bahaya), AmberGelap
  (hampir habis), KuningCuti (dot saja), warna kategori/bank (hanya di chip kecil,
  donut, dan progress — JANGAN sebagai latar luas).
- Warna kategori (22 warna seed) adalah **data**, bukan chrome UI: tidak boleh dipakai
  untuk tombol, latar kartu, atau teks panjang.

### 1.5 Tipografi — 2 typeface (keputusan terkunci, jangan diubah)

- **Plus Jakarta Sans** (statis, hanya weight 400 + 700 — `res/font/plus_jakarta_sans.xml`):
  judul, angka uang, label tombol/chip. **JANGAN** pakai `FontWeight.SemiBold` (600) —
  dipakai 5× di kode padahal file 600 tidak ada (hasilnya sintesis tebal yang tak
  terkontrol); ganti ke `Bold` (700) atau `Normal` (400). **JANGAN** kembali ke variable
  font (penyebab crash POCO 2026-12-06). Bila butuh 600, tambah file TTF statis 600 +
  daftarkan di family XML — keputusan build agent, bukan jalan pintas.
- **System sans** (isi/body): `bodyLarge`/`bodyMedium` memang tanpa `fontFamily` —
  itu SESUAI DESIGN.md ("judul + angka brand, isi system sans"), bukan bug. Tetapkan
  eksplisit di `appTypography()` sebagai `FontFamily.Default` + komentar, supaya
  build agent tidak "memperbaiki" sembarangan.
- **Skala tipe (rasio ≥1,25, line-height ≈1,5 untuk isi):**

| Style token | Ukuran / line-height | Pakai untuk |
|---|---|---|
| `displayLarge` | 34sp / 40sp (ada) | Sisa Bulan Ini — dengan aturan anti-potong P1-10 |
| `headlineMedium` | 24sp / 30sp (ada) | Judul sambutan/login |
| `headlineSmall` | 20sp / 26sp (ada) | Judul layar form (Catat Uang, Foto Struk) |
| `titleLarge` | 18sp / 24sp (ada) | Judul drawer, judul kartu |
| `titleMedium` | 16sp / 22sp (ada) | Judul seksi, nama dompet/kategori |
| `bodyLarge` | 16sp / 24sp (ada) | Isi utama |
| `bodyMedium` | 14sp / 20sp (ada) | Isi, label field |
| `bodySmall` | 12sp / 16sp (**BARU — override M3**) | Teks sekunder, keterangan — hanya di putih atau dengan `AbuTeks` |
| `labelSmall` | 11sp / 14sp (**BARU — override M3**) | Label grafik/legenda saja; **dilarang untuk info yang hanya ada di situ** |
| `calendarNet` | 9sp / 10sp (khusus) | **HANYA** angka ringkas di sel kalender 48dp (sudah ada, `ScreensHome.kt:396`) — selalu pakai `formatRupiahCompact` + tanda `+`/`−`, tidak pernah angka penuh |

- **Aturan keras:** tidak ada teks informasi <12sp kecuali `calendarNet` (9sp) dan
  label grafik (11sp, nilainya selalu terulang di baris legenda). `bodySmall`/`labelSmall`
  M3 yang belum di-override di `appTypography()` wajib di-override (saat ini komponen M3
  internal — mis. supporting text, DatePicker — memakai default sistem).

### 1.6 Spacing, radius, elevasi

- **Spacing (skala kunci):** 4 / 8 / 12 / 16 / 24 / 32 / 48 / 64 / 96.
  Yang ditemukan di luar skala dan wajib dipetakan: `padding(10.dp)` → 12;
  `padding(2.dp)` antar-elemen → 4; tinggi tetap dialog 120/150/180/208dp →
  ganti tinggi tetap dengan `weight(1f, fill=false)` + `maxHeight` dari skala
  (mis. 320dp untuk daftar di dialog); tinggi pratinjau kamera 320dp → tetap
  (diizinkan: 320 = 64×5, masuk skala kelipatan 32).
- **Padding layar standar (sudah konsisten, PERTAHANKAN):** horizontal 16dp,
  vertikal 8dp, tiap item daftar `vertical = 4.dp`, isi kartu 12dp.
- **Radius:** kartu 12dp (default M3, sudah benar); **tombol 8dp (BARU — token
  `ButtonShape`)** — saat ini bentuk tombol tidak pernah di-set (mengandalkan
  default M3, belum diverifikasi); chip 8dp (default M3); sel kalender 8dp (ada);
  **dialog 16dp (BARU — token `DialogShape`)** — default M3 28dp terlalu bulat
  dibanding kartu 12dp; mark sambutan 16dp (ada).
- **Elevasi:** kartu 1dp (ada, `Common.kt` TransactionRow; samakan semua kartu —
  saat ini sebagian kartu tidak menyebut elevasi dan mengandalkan default);
  dialog default M3 (jangan ubah); tanpa bayangan dekoratif di luar itu.
- **Motion (dari skill, tier Subtle):** transisi navigasi 200–250 ms, ease-out;
  ripple/opacity untuk tekan (80–150 ms sampai feedback terlihat); SATU token
  durasi untuk navigasi, SATU untuk micro-interaction — jangan satu durasi
  untuk semua. Hormati reduced-motion: tanpa animasi masuk yang menggeser
  konten bila sistem memintanya (cek `AnimationScale`/preferensi sistem di
  Compose — bila tidak tersedia, minimal jangan ada animasi loop/otomatis).

---

## 2. Temuan lintas layar (berlaku global — jangan perbaiki per layar saja)

### 2.1 Ungu: tema sudah bersih, DATA yang bocor (P0-1, detail di §4)

`Theme.kt:101-142` sudah meng-override semua token M3 (secondaryContainer,
surfaceContainerLow/High, inverseSurface — diverifikasi, tidak ada
`#E8DEF8/#F7F2FA/#ECE6F0` aktif di kode; yang muncul hanya di komentar).
Kebocoran yang tersisa ada di **data seed**, bukan tema — lihat P0-1.

### 2.2 Token discipline

- `containerColor = Color.White` hardcode **18×** di semua file layar (bukan
  `MaterialTheme.colorScheme.surface`). Ganti semua ke token (P1-6).
- Hex mentah di luar `Theme.kt`/`Seed.kt`: `Color(0xFFB45309)` ×2
  (`ScreensBudget.kt:185,203`), `Color(0xFF78716C)` (`Reports.kt:93`),
  `Color(0xFFD6D3D1)` (`SettingsScreens.kt:752`) → token §1.2.
- `darkColorScheme` di-import di `Theme.kt:70` tapi **tidak pernah dipakai**:
  aplikasi selalu terang (`CatatanKeuanganTheme` memakai `LightColors` saja),
  `themes.xml` memakai `android:Theme.Material.Light`. Ini boleh jadi keputusan
  ("terang saja di v1") — tapi harus diputuskan eksplisit dan ditulis di
  DESIGN.md; saat ini statusnya "tidak sengaja" (P2-1).
- Warna kategori web vs APK **belum diverifikasi silang** dalam audit ini
  (aplikasi web tidak dibaca); yang bisa dipastikan: seed APK
  (`Seed.kt:5`) memakai Tagihan `#7C5CBF` (ungu) sementara
  `CategoryCatalog` berkomentar warna itu "sengaja tidak diubah supaya data
  lama tidak berubah" — kontradiksi dengan DESIGN.md anti-ungu yang harus
  diputuskan (P0-1).

### 2.3 State yang hilang di SEMUA layar (P0-9)

- **Loading: 0 pemakaian `CircularProgressIndicator` di seluruh `ui/`.**
  Yang ada hanya `LinearProgressIndicator` sebagai *progress bar data*
  (Batas, Cita-cita), bukan indikator loading.
- Kilas state kosong saat data dimuat: `BatasScreen` memakai
  `remember { mutableStateOf(emptyList()) }` + `LaunchedEffect` —
  frame pertama menampilkan `EmptyState("Belum ada batas belanja…")`
  walau datanya ada (`ScreensBudget.kt:70-78`). Pola sama:
  Tagihan `paid` (`ScreensBills.kt:81-84`), Cita-cita `savedMap`
  (`ScreensBills.kt:343-348`), Laporan `PriceTracker` `LaunchedEffect(Unit)`
  (`Reports.kt:343-347`).
- **Tombol tidak pernah disabled:** grep `enabled` di `ui/` hanya menemukan
  `ReviewItem.enabled` (checkbox struk). Semua tombol Simpan/Bayar/Setor
  tetap aktif saat proses berjalan → double-tap bisa menyimpan ganda
  (Login, Daftar, Simpan Catat Uang, Bayar tagihan, Setor, OCR struk).
  Foto Struk: `busy` hanya mengganti teks status (`Receipt.kt:119-130`);
  tombol Kamera/Galeri/Ambil Foto tetap bisa diketuk saat OCR berjalan.
- **Error:** hanya snackbar (`AppViewModel.message` → `SnackbarHost` di
  `MainActivity.kt`) + teks inline di Setup/Login/Invite/AddCategory.
  Semua validasi dari DALAM dialog memakai `vm.showMessage` → snackbar
  tertutup dialog (P0-5).
- **Offline:** aplikasi memang offline-total (tanpa izin INTERNET —
  `AndroidManifest.xml`), jadi tidak ada state "offline" yang perlu
  ditampilkan; yang wajib ada: pesan saat SAF/galeri/kamera gagal
  (sebagian ada di Foto Struk, tidak ada di Salin/Pulihkan Data selain
  snackbar generik).
- **Sukses:** hanya snackbar singkat tanpa aksi; hapus tanpa konfirmasi
  dan tanpa "Urungkan" (P1-3).

### 2.4 Navigasi & back

- **Tidak ada tombol Up/kembali di layar mana pun.** `TopAppBar`
  (`MainActivity.kt`) hanya punya ikon hamburger (buka drawer) di SEMUA
  rute, termasuk `catat`, `kategori`, `struk`. Pengguna di layar form
  hanya bisa kembali lewat tombol sistem atau tombol Batalkan di layar.
- **Tidak ada `popUpTo` / `navigateUp` / `BackHandler` di seluruh kode**
  (grep: 0 hasil). Navigasi drawer memakai `launchSingleTop` saja
  (`MainActivity.kt`), sehingga back-stack menumpuk:
  Beranda → Riwayat → Kalender → Beranda → …; tombol kembali sistem
  mengulang semua layar yang pernah dikunjungi, bukan keluar aplikasi.
- **"Lainnya" tidak ada.** Tidak ada rute, menu, atau layar bernama
  Lainnya di `MainActivity.kt` (grep: 0), padahal keputusan navbar
  menyebut "…Laporan Uang, Lainnya, Keluar". Drawer yang ada:
  Beranda, Riwayat Uang, Kalender, Batas Belanja, Dompet, Tagihan Bulanan,
  Cita-cita, Utang & Pinjaman, Laporan Uang, Foto Struk, Pengaturan, Keluar.
- **Badge Batas Belanja tidak ada** (grep `badge`: 0) padahal keputusan
  menyebut badge merah saat kategori Hampir habis/Lewat batas.
- **Ikon drawer ganda:** Utang & Laporan sama-sama `DateRange`
  (`MainActivity.kt:93-94`); Tagihan & Foto Struk sama-sama `Receipt`
  (`MainActivity.kt:91,95`). Ikon harus 1 makna = 1 gambar.
- **Keluar tidak menempel di bawah** drawer (tidak ada `Spacer(weight=1f)`);
  header drawer hanya teks nama aplikasi tanpa mark/logo, tanpa info
  space aktif, tanpa avatar/inisial profil login.

### 2.5 String & aksesibilitas

- **`strings.xml` hanya berisi `app_name`.** 100% string UI hardcode di
  Kotlin (ratusan literal). Bukan pelanggaran fungsional hari ini, tapi
  memblokir koreksi massal bahasa + penerjemahan; semua string baru di
  revisi ini WAJIB masuk `res/values/strings.xml` (P1-7).
- **Kontras terukur (dihitung dari hex, bukan kira-kira):**
  `AbuHangat` di Krem 4,49:1 (GAGAL tipis), di `#F5EFE6` 4,20:1 (GAGAL);
  `KuningCuti` sebagai teks 2,94:1 (GAGAL berat); putih di chip brand
  terang 1,46–3,95:1 (GAGAL, lihat §1.2); sisanya lulus
  (Tinta 16,37:1; HijauTua 9,11:1; MerahBata 6,47:1; AmberGelap 5,02:1).
- **Semantik TalkBack:** `contentDescription = null` 12× (sebagian benar:
  ikon dekoratif di samping teks). Yang hilang: sel kalender (kotak
  `clickable` tanpa role/label/keadaan terpilih), grafik Canvas
  (BarChart + Donut tanpa `semantics`/`contentDescription` sama sekali),
  `ModeOptionCard` (keadaan terpilih hanya warna+garis, tanpa semantik),
  `CategoryIconChip` (selalu `null` — benar bila di samping teks, salah
  bila berdiri sendiri). `testTag`: **0 di seluruh UI** (P2-2).
- **Teks <12sp:** 9sp (kalender, diizinkan khusus), 11sp ×4
  (log crash ×2 `CrashLog.kt:184,280`, label donut `Reports.kt:326`,
  label bulan bar chart `Reports.kt:257`, label grafik harga
  `Reports.kt:435`), 12sp ×32 (mayoritas teks sekunder — lulus ukuran,
  gagal kontras bila di Krem, lihat P1-1).


---

## 3. Per layar — temuan + perbaikan + spek 23 poin ringkas

> Format spek per layar (23 poin, ringkas): 1 tujuan · 2 entry · 3 exit & back ·
> 4 struktur layout · 5 konten + sumber data · 6 state loading · 7 state kosong ·
> 8 state error · 9 state sukses · 10 state disabled · 11 validasi · 12 aturan bisnis ·
> 13 hierarki visual · 14 token warna/tipografi · 15 spacing/radius/elevasi ·
> 16 target sentuh · 17 kontras & aksesibilitas · 18 navigasi antar-layar ·
> 19 offline · 20 bahasa · 21 edge case · 22 konsistensi antar-layar · 23 test case ID.
> Bila suatu poin sama dengan §1/§2, ditulis "ikut §x" + delta spesifik layar itu.

### 3.1 Login (`SettingsScreens.kt:757-845` — `LoginScreen`)

**Temuan.**
- L1. Tanpa mark/ikon aplikasi — hanya teks "Catatan Keuangan" (`:768-769`).
  Setup langkah 0 punya mark dompet hijau (`:563-576`); Login tidak. Inkonsisten brand.
- L2. Tanpa state loading/disabled: tombol Masuk tetap aktif saat `repo.login`
  berjalan; double-tap bisa login ganda (`:813-831`).
- L3. Tanpa "Lupa kata sandi" / pemulihan akun di mana pun. Karena offline-total
  dan tanpa server, pengguna yang lupa kata sandi TERKUNCI PERMANEN dari datanya
  (tidak ada jalan reset). Ini keputusan produk yang harus diputuskan eksplisit,
  bukan dibiarkan kosong.
- L4. Error hanya teks inline merah (`:801-804`) — bagus — tapi tanpa
  `supportingText`/ikon dan tanpa fokus ke field yang salah.
- L5. Email tidak di-trim sebelum login (`:818` memakai `email` mentah;
  bandingkan Setup yang memakai `email.trim()`).
- L6. `LazyColumn` 1 item + `SpacerH(48)` — tidak ada `imePadding`; keyboard
  bisa menutupi tombol Masuk di HP kecil (verifikasi §5).
- L7. Tautan "Belum punya akun? Daftar" hanya tampil bila `onRegister != null`
  (`:833`) — benar di alur first-open, tapi Login dari `loggedInProfileId == null`
  (`MainActivity.kt`) dipanggil tanpa `onRegister`, sehingga pengguna
  pasang-ulang yang logout TIDAK bisa ke Daftar dari Login (jalan buntu).

**Perbaikan (konkret).** Tambah mark Jolly 72dp (sama seperti Setup) + nama +
satu baris manfaat; tombol Masuk disabled + spinner saat `login` berjalan;
tampilkan "Lupa kata sandi?" yang membuka penjelasan jujur (offline: tidak ada
reset lewat server; jalan keluar = Pulihkan Data dari file cadangan — arahkan ke
Pengaturan, atau bila belum login, beri jalan impor cadangan dari layar ini);
trim + lowercase email sebelum login; `onRegister` selalu tersedia (kembali ke
Setup langkah 1, bukan jalan buntu); error inline + fokus ke field pertama yang
salah; `imePadding()` pada kolom.

**Spek 23 poin.** 1 Tujuan: masuk dengan email + kata sandi ke profil sendiri.
2 Entry: first-open (dari Setup), pasca-install ulang, sesudah logout.
3 Exit & back: sukses → Beranda (ganti root, jangan bisa back ke Login);
back sistem dari Login first-open → kembali ke Setup langkah 0; dari Login
pasca-logout → keluar aplikasi (bukan ke Setup). 4 Layout: kolom scroll,
mark 72dp, judul 24sp, 2 field, error inline, CTA 56dp, tautan Daftar.
5 Konten: email + kata sandi (dari `profiles` via `repo.login`); tanpa data
keuangan di layar ini. 6 Loading: spinner di tombol + tombol disabled +
field disabled. 7 Kosong: n/a (form kosong = keadaan awal; tanpa pesan).
8 Error: inline merah di bawah field terkait ("Email atau kata sandi salah.
Coba lagi."), input dipertahankan kecuali kata sandi boleh dikosongkan.
9 Sukses: langsung Beranda, tanpa snackbar. 10 Disabled: tombol + field saat
login berjalan; tombol Masuk disabled bila email/kata sandi kosong.
11 Validasi: email mengandung "@" + trim; kata sandi ≥1 karakter (panjang
minimal hanya saat daftar); tanpa validasi prematur saat mengetik.
12 Bisnis: 1 profil = 1 email; login salah tidak memberi tahu bagian mana
yang salah; tanpa kunci otomatis di layar ini. 13 Hierarki: mark → nama →
penjelasan 1 baris → field → CTA. 14 Token: ikut §1; error `MerahBata`.
15 Spacing: 16 horizontal, 8 vertikal, CTA 56dp, jeda 16 antar-blok.
16 Sentuh: CTA 56dp; ikon mata kata sandi 48dp (ada, `IconButton`).
17 A11y: label field terlihat; ikon mata berlabel ("Lihat/Sembunyikan kata
sandi" — sudah ada); kontras error 6,47:1; izinkan paste + password manager
(jangan blokir paste). 18 Navigasi: ke Setup/Daftar, ke Beranda.
19 Offline: seluruhnya lokal; tanpa indikator jaringan. 20 Bahasa: "Masuk",
"Kata sandi", "Sudah punya akun? Daftar" — tanpa "Autentikasi".
21 Edge: email dengan spasi/huruf besar; kata sandi salah berulang (tanpa
kunci akun — catat sebagai keputusan, bukan bug); rotasi HP (state field
harus bertahan). 22 Konsistensi: mark + judul sama dengan Setup langkah 0.
23 Test: TC-LOG-01 login benar → Beranda; TC-LOG-02 login salah → error inline,
input dipertahankan; TC-LOG-03 double-tap → 1 login; TC-LOG-04 back dari Login
first-open → Setup 0; TC-LOG-05 email "  A@B.COM " → login sebagai a@b.com;
TC-LOG-06 layar 360dp + keyboard → tombol Masuk terlihat (scroll/imePadding).

### 3.2 Setup / Daftar (`SettingsScreens.kt:508-755` — `SetupScreen`, langkah 0–3)

**Temuan.**
- S1. Sudah BAIK (perbaikan §3.6 PIPELINE): sambutan → daftar minimal → mode →
  undang; error inline; tanpa PIN di daftar; `setupDone` baru di akhir.
  Jangan dirusak — revisi hanya polish di bawah.
- S2. Langkah 3 (undang) tanpa tombol **Salin** — hanya Bagikan + "Nanti Saja"
  (`:712-730`). Bila share sheet gagal/dibatalkan, pengguna tidak bisa menyalin
  tautan. (Pengaturan punya Salin — inkonsisten.)
- S3. Tautan tampil sebagai teks mentah 12sp `AbuHangat` di kartu `HijauMuda`
  (`:718`) — kontras AbuHangat di HijauMuda ≈ 4,4:1 (gagal tipis); tautan
  panjang tanpa pemutus yang rapi; tanpa tombol salin di sampingnya.
- S4. Langkah 2: `ModeOptionCard` tanpa semantik terpilih (hanya warna+garis);
  TalkBack tidak mengumumkan "dipilih" (`:740-755`).
- S5. Tombol Daftar/Lanjut tanpa disabled/loading; double-tap cepat sebelum
  `createProfile` selesai bisa membuat profil ganda (guard `registeredId`
  baru aktif SETELAH pembuatan selesai — `:656-684`).
- S6. Validasi email hanya `contains("@")` (`:665`); nama tidak dibatasi
  panjangnya di UI (bandingkan kategori maks 30).
- S7. Langkah 0: teks jaminan offline + manfaat sudah bagus; tapi mark memakai
  ikon dompet generik, bukan Jolly (0 referensi "jolly" di `src/`+`res/`).

**Perbaikan.** Tambah "Salin Tautan" di langkah 3 (sama seperti Pengaturan);
tautan tampil 13sp `Tinta` + tombol salin; `ModeOptionCard` diberi
semantik `Role.RadioButton` + `selected` (atau ganti ke `RadioButton` M3);
tombol Daftar/Lanjut disabled + spinner saat membuat profil; validasi email
(trim + "@" + "." sesudah "@"); batasi nama maks 50 karakter dengan counter;
ganti mark langkah 0 ke Jolly begitu aset Jolly tersedia (bila belum, tetap
ikon dompet — jangan gambar tiruan Jolly).

**Spek 23 poin.** 1 Tujuan: buat profil pertama + pilih mode + (bila Bersama)
undang pasangan — sekali seumur hidup aplikasi. 2 Entry: first-open
(`setupDone=false`). 3 Exit & back: langkah 3 "Masuk ke aplikasi"/"Nanti Saja"
→ Beranda + `setupDone=true`; back sistem per langkah mundur (3→2→1→0);
tidak ada jalan keluar tanpa selesai kecuali "Sudah punya akun? Masuk".
4 Layout: kolom scroll 16dp; langkah 0 mark 72dp radius 16; langkah 1 field
berurutan; langkah 2 dua kartu pilihan; langkah 3 kartu tautan.
5 Konten: nama/peran/email/kata sandi → `createProfile`; mode → settings;
token undangan → `createInviteToken` (32-byte, hash SHA-256, 7 hari, 1×).
6 Loading: spinner di CTA saat membuat profil/membuat token; CTA disabled.
7 Kosong: n/a. 8 Error: inline merah di layar (bukan snackbar — layar di luar
`Scaffold`, sudah benar); email ganda → "Email ini sudah dipakai…".
9 Sukses: pindah langkah; akhir → Beranda. 10 Disabled: CTA saat proses;
"Lanjut" langkah 2 selalu aktif (mode selalu punya pilihan default).
11 Validasi: nama tidak kosong; email trim + "@"; kata sandi ≥6; tanpa kolom
"ulangi kata sandi"; tanpa PIN di sini. 12 Bisnis: 1 email = 1 profil; mode
dipilih SESUDAH daftar; undangan hanya bila Bersama; `setupDone` hanya di
akhir (bug lama jangan terulang — kunci dengan test).
13 Hierarki: 1 pesan utama + 1 CTA per langkah (sudah benar).
14 Token: ikut §1; kartu terpilih `HijauMuda` + garis 2dp `HijauTua`.
15 Spacing: ikut §1.6; kartu pilihan padding 16dp. 16 Sentuh: CTA 56dp;
kartu pilihan ≥56dp tinggi; chip peran 48dp. 17 A11y: kartu pilihan
semantik radio + keadaan terpilih; error diumumkan; kontras tautan ≥4,5:1.
18 Navigasi: 0→1→2→3; 1→Login; 3→Beranda. 19 Offline: penuh; tanpa izin.
20 Bahasa: "Buat akunmu", "Mau dipakai berdua atau sendiri dulu?" —
pertahankan. 21 Edge: kembali dari langkah 2 ke 1 tidak membuat profil
ganda (guard `registeredId` dipertahankan + test); rotasi (state langkah
bertahan); email ganda. 22 Konsistensi: mark/judul sama dengan Login.
23 Test: TC-SET-01 daftar lengkap → langkah 2; TC-SET-02 email ganda → error
inline; TC-SET-03 kembali 2→1→Daftar → 1 profil; TC-SET-04 Bersama → langkah
3 tampil (bug lama); TC-SET-05 Pribadi → langsung Beranda tanpa langkah 3;
TC-SET-06 double-tap Daftar → 1 profil; TC-SET-07 langkah 3 Salin → clipboard
berisi tautan.

### 3.3 Beranda (`ScreensHome.kt:75-171` — `BerandaScreen`)

**Temuan.**
- B1. Sisa Bulan Ini `displayLarge` 34sp `maxLines=1` tanpa penyusutan
  (`:104-109`). "Rp 999.999.999" muat di 360dp; "Rp 9.999.999.999" (≈15
  karakter) dan "Rp 999.999.999.999" hampir pasti terpotong (tanpa ellipsis
  pada angka — sesuai DESIGN.md, tapi tanpa solusi: tanpa auto-size, tanpa
  skala turun, tanpa tooltip). Angka adalah jawaban utama layar ini.
- B2. "Total di semua dompet" 12sp `AbuHangat` di latar Krem (`:121-124`) —
  kontras 4,49:1 (gagal tipis). Sama: "Kira-kira … per hari" 14sp lulus,
  tapi "Masuk • Keluar" 14sp tanpa warna (Tinta — lulus).
- B3. Kartu peringatan tagihan (`BillReminders`, `:174-225`): teks 13sp
  `MerahBata` di `MerahMuda` (5,30:1, lulus) — bagus; tapi kartu TIDAK BISA
  diketuk (tidak ada jalan ke Tagihan dari peringatan) dan hanya menampilkan
  TERLEWAT/JATUH_TEMPO (H-3/H-1 tidak muncul di Beranda walau PRODUCT
  menyebut pengingat H-3/H-1).
- B4. `SpaceSwitcher` meluber (P0-3) — juga dipakai di layar lain.
- B5. 5 transaksi terakhir tanpa pemisah tanggal; "Lihat semua riwayat"
  `OutlinedButton` penuh — bagus; tapi saat `txs` kosong, tombol hilang
  dan hanya ada `EmptyState` teks (`:149-166`).
- B6. Tanpa pull-to-refresh / tanpa loading — data dari `StateFlow`, jadi
  kilas kosong hanya saat pertama kali; tanpa indikator bila Room lambat.
- B7. `perHari = sisa / daysLeft` — bila `sisa` negatif, teks "Kira-kira
  −Rp X per hari" tanpa penjelasan bahwa uang tidak cukup (tanpa status
  "uang tidak cukup sampai akhir bulan" — PRODUCT menyebut perkiraan ini
  di rekomendasi, belum ada).

**Perbaikan.** Sisa memakai ukuran adaptif: 34sp → 28sp → 24sp berdasarkan
panjang string (fungsi murni + test), `maxLines=1`, tanpa ellipsis;
"Total di semua dompet" pindah ke `AbuTeks` (atau naikkan ke 13sp `AbuTeks`);
kartu peringatan bisa diketuk → Tagihan; tambah baris H-3/H-1 (maks 2 baris
tetap, prioritas Terlewat → hari ini → H-1 → H-3); `SpaceSwitcher` ganti
`LazyRow` horizontal (P0-3); EmptyState Beranda + tombol "Catat Uang Keluar"
langsung; bila `sisa < 0`, tambah baris "Uang bulan ini tidak cukup sampai
akhir bulan." dengan warna `MerahBata` + teks (bukan warna saja).

**Spek 23 poin.** 1 Tujuan: jawab "berapa sisa uang bulan ini" dalam 3 detik.
2 Entry: startDestination; sesudah login/setup; back dari layar mana pun.
3 Exit & back: ke Catat (tombol ±), ke Riwayat (baris transaksi / "Lihat
semua"), ke Tagihan (kartu peringatan); back sistem → keluar aplikasi
(startDestination — setelah perbaikan back-stack §2.4).
4 Layout: `LazyColumn` 16dp; SpaceSwitcher; Sisa besar; 1 baris Masuk•Keluar;
≈Rp/hari; Total dompet kecil; 2 tombol 56dp; peringatan maks 2; "Terakhir
dicatat" + 5 baris + tombol riwayat. 5 Konten: `visibleTransactions` +
`visibleWallets` bulan berjalan (`monthIso()`); Sisa = Masuk − Keluar.
6 Loading: tanpa spinner (data lokal sinkron); bila Room belum siap,
tampilkan skeleton 1 kartu, bukan EmptyState. 7 Kosong: "Belum ada catatan
uang…" + CTA Catat (bukan teks saja). 8 Error: n/a (tanpa jaringan); bila
DB gagal dibaca → kartu error + "Coba lagi" (bukan layar kosong).
9 Sukses: snackbar "Sudah dicatat." setelah kembali dari Catat.
10 Disabled: tombol ± selalu aktif (bila belum ada dompet, ketuk → pesan
"Tambahkan dompet dulu" + arahkan ke Dompet, bukan diam). 11 Validasi: n/a.
12 Bisnis: hanya space aktif; transfer/top-up/setor TIDAK masuk Masuk/Keluar;
sisa per hari = sisa / hari tersisa bulan ini. 13 Hierarki: Sisa → Masuk/Keluar
→ per hari → dompet → aksi → peringatan → riwayat. 14 Token: ikut §1; Sisa
negatif `MerahBata`, positif `HijauTua`. 15 Spacing: ikut §1.6; jeda 12
sebelum tombol, 8 sesudah. 16 Sentuh: tombol ± 56dp; baris transaksi ≥56dp
(kartu, `padding 12` + konten); kartu peringatan ≥48dp. 17 A11y: Sisa
dibaca TalkBack sebagai "Sisa November: Rp …" (contentDescription gabungan);
status tidak hanya warna (tambah teks "kurang"/"lebih"). 18 Navigasi:
ke Catat/Riwayat/Kalender (lewat transaksi? tidak — lewat drawer),
Tagihan, Dompet. 19 Offline: penuh. 20 Bahasa: "Sisa November",
"Kira-kira Rp … per hari sampai akhir bulan", "Terakhir dicatat".
21 Edge: sisa 0; sisa negatif besar; bulan tanpa transaksi; nama barang
panjang di baris (maxLines=1 + ellipsis pada NAMA, bukan angka).
22 Konsistensi: baris transaksi = `TransactionRow` yang sama dengan
Riwayat/Kalender/Laporan. 23 Test: TC-BER-01 sisa 34sp muat 360dp untuk
Rp 999.999.999.999; TC-BER-02 sisa negatif → teks "tidak cukup";
TC-BER-03 tanpa transaksi → EmptyState + CTA; TC-BER-04 ketuk peringatan →
Tagihan; TC-BER-05 ganti space → angka berubah; TC-BER-06 2 peringatan
maksimal.

### 3.4 Riwayat Uang (`ScreensHome.kt:232-321` — `RiwayatScreen`)

**Temuan.**
- R1. Tanpa tombol hapus pencarian/filter: bila filter menghasilkan kosong,
  pengguna harus menghapus teks/filter satu per satu (`:248-294`).
  EmptyState sama untuk "belum ada data" dan "filter tidak cocok" (`:296`).
- R2. Pencarian tanpa tombol hapus (X) di field (`:238-246`).
- R3. Header bulan "November — Masuk … • Keluar …" tanpa total Sisa
  (`:304-310`) — inkonsisten dengan bahasa Masuk/Keluar/Sisa.
- R4. `LazyColumn` di dalam `Column` tanpa `weight` — bekerja karena tinggi
  Scaffold terbatas, tapi rapuh: bila suatu hari `Column` dibungkus scroll,
  pola ini pecah. Ubah ke `LazyColumn` tunggal dengan header sebagai `item`
  (atau `Column` + `LazyColumn(weight=1f)`).
- R5. Filter chip "Siapa saja/Suami/Istri" selalu tampil walau mode Pribadi
  (hanya 1 orang yang mencatat — filter "Siapa saja" tanpa makna).
- R6. Tanpa state loading; tanpa jumlah hasil ("12 catatan").

**Perbaikan.** Tambah tombol X di field pencarian + tombol "Hapus filter"
saat ada filter aktif; bedakan empty state: tanpa data → "Belum ada catatan
uang." + CTA Catat; filter kosong → "Tidak ada yang cocok dengan …" +
tombol "Hapus filter"; header bulan tambah "• Sisa Rp …"; sembunyikan filter
"Siapa" bila mode Pribadi; tampilkan jumlah hasil; struktur `LazyColumn`
tunggal.

**Spek 23 poin.** 1 Tujuan: temukan & buka kembali catatan lama.
2 Entry: drawer; "Lihat semua riwayat" (Beranda); dari Laporan (kategori).
3 Exit & back: baris → Catat (edit); back → layar sebelumnya.
4 Layout: field cari; chip jenis; chip siapa; daftar per bulan (terbaru
dulu) + header bulan. 5 Konten: `visibleTransactions` + filter jenis/
pencatat/kata kunci (catatan/nama barang/kategori). 6 Loading: skeleton
3 baris saat pertama kali. 7 Kosong: 2 varian (tanpa data / filter kosong)
+ CTA masing-masing. 8 Error: n/a. 9 Sukses: snackbar setelah edit/hapus.
10 Disabled: chip filter selalu aktif. 11 Validasi: n/a.
12 Bisnis: hanya space aktif; urutan terbaru dulu; edit mempertahankan
tanggal asli. 13 Hierarki: cari → filter → hasil. 14 Token: ikut §1;
chip terpilih `HijauMuda`. 15 Spacing: ikut §1.6. 16 Sentuh: chip ≥48dp
tinggi (default M3 — verifikasi); baris ≥56dp. 17 A11y: field cari berlabel;
chip berstatus terpilih; jumlah hasil diumumkan. 18 Navigasi: ke Catat.
19 Offline: penuh. 20 Bahasa: "Cari catatan…", "Siapa saja".
21 Edge: 1.200 transaksi/tahun (scroll + performa — tanpa pagination
tambahan, Room cukup); kata kunci tanpa hasil; nama kategori panjang.
22 Konsistensi: `TransactionRow` sama; header bulan sama formatnya dengan
Laporan ("Masuk vs Keluar"). 23 Test: TC-RIW-01 cari "beras" → hasil tepat;
TC-RIW-02 filter tanpa hasil → empty + "Hapus filter"; TC-RIW-03 hapus
filter → semua kembali; TC-RIW-04 mode Pribadi → tanpa filter Siapa;
TC-RIW-05 header bulan menampilkan Sisa; TC-RIW-06 360dp chip tidak meluber.

### 3.5 Kalender (`ScreensHome.kt:328-497` — `KalenderScreen`)

**Temuan.**
- K1. Sudah BAIK: grid 7 kolom Sen–Min (`:352-367`), sel 48dp (`:385`),
  Minggu/libur merah, cuti dot kuning 6dp (`:408-416`), angka ringkas
  `formatRupiahCompact` 9sp (`:396`), ringkasan hari Masuk/Keluar/Sisa +
  daftar transaksi (`:445-487`), daftar libur di bawah (`:490-497`),
  "+ Catat uang di tanggal ini" memakai tanggal yang diketuk (`:462`).
- K2. Tanggal terpilih yang cuti bersama KEHILANGAN dot kuning
  (`:408`: `isCuti && !selected`) dan tidak ada penanda cuti lain di sel —
  info cuti hanya tersisa di kartu ringkasan.
- K3. Sel kalender = `Box(...clickable)` tanpa semantik: TalkBack tidak
  mengumumkan tanggal terpilih / ada transaksi / libur (`:382-402`).
- K4. Ringkasan hari menampilkan `dateDisplay` tanpa nama hari (`:449`) —
  padahal keputusan menyebut nama hari ditampilkan ("Sabtu, 5 Desember 2026").
  Nama hari hanya ada di baris transaksi (kecil).
- K5. Teks penjelas 12sp `AbuHangat` di Krem (`:429-432`) — 4,49:1 (gagal tipis).
- K6. Nama libur cuti bersama di ringkasan memakai `KuningCuti` 13sp
  (`:453-459`) — **2,94:1, P0-8**.
- K7. Pindah bulan me-reset tanggal terpilih ke tanggal 1 (`MonthStepper`
  `onMonthChange` — `KalenderScreen` memanggil `selectedDate = "$it-01"`);
  bila pengguna sedang melihat tanggal 28 lalu pindah bulan, konteks hilang.
- K8. `LazyVerticalGrid` di dalam `LazyColumn` dengan tinggi hitung manual
  (`:374-377`) — rapuh bila tinggi baris berubah; tanpa `contentDescription`
  pada grid.
- K9. Tombol "+ Catat uang di tanggal ini" selalu `openAdd("keluar", …)` —
  benar sebagai default, tapi pengguna yang mau mencatat Masuk di tanggal
  itu harus ganti jenis di form (2 ketuk ekstra). Terima sebagai kompromi
  atau tambah pilihan jenis — putuskan: tambah 2 tombol kecil
  "+ Masuk" / "− Keluar" di kartu ringkasan (lebih jelas, 1 ketuk).

**Perbaikan.** Sel terpilih + cuti: tampilkan dot kuning DI BAWAH angka
ringkas (atau garis bawah kuning) walau terpilih; sel kalender diberi
semantik (tanggal lengkap + "ada catatan"/"libur …"/"terpilih");
ringkasan hari: "Sabtu, 5 Desember 2026" + nama libur `KuningTeks`;
teks penjelas → `AbuTeks` 12sp; pindah bulan mempertahankan tanggal yang
sama bila ada (28 → 28, bila tidak ada → hari terakhir); grid diberi
`contentDescription` "Kalender November 2026"; tombol catat jadi 2 tombol
sejajar (+ Masuk / − Keluar, 48dp).

**Spek 23 poin.** 1 Tujuan: lihat Sisa per hari + buka catatan tanggal mana pun.
2 Entry: drawer. 3 Exit & back: tanggal → ringkasan hari (di layar yang sama);
"+ Catat…" → Catat (tanggal terpilih); back → layar sebelumnya.
4 Layout: SpaceSwitcher; stepper bulan; header Sen–Min; grid 7×(4–6);
penjelasan 1 baris; kartu ringkasan hari; daftar libur.
5 Konten: `visibleTransactions` per bulan; net per hari; `Holidays.forDate/
forMonth` (SKB 2025–2027; di luar itu hanya Minggu merah).
6 Loading: skeleton grid saat ganti bulan (bila perlu). 7 Kosong: hari tanpa
catatan → "Belum ada catatan di tanggal ini."; bulan tanpa libur → teks
(sudah ada). 8 Error: n/a. 9 Sukses: snackbar setelah catat dari tanggal ini.
10 Disabled: n/a (semua tanggal bisa diketuk, termasuk masa depan).
11 Validasi: n/a. 12 Bisnis: net = Masuk − Keluar hari itu; hijau = sisa,
merah = kurang; cuti bersama ≠ libur (dot kuning, bukan merah); mencatat
di tanggal ketuk, bukan hari ini. 13 Hierarki: grid → ringkasan → daftar.
14 Token: ikut §1; merah hanya Minggu/libur; dot cuti `KuningCuti` 6dp.
15 Spacing: sel 48dp, gap 2dp di dalam sel (padding 2 → jadikan 4dp token?
sel 48dp dengan padding 2dp: pertahankan karena itu ruang gambar, bukan
spacing antar-elemen — catat pengecualian). 16 Sentuh: sel 48×48dp (lulus);
stepper 48dp. 17 A11y: sel berlabel lengkap + keadaan terpilih; status
tidak hanya warna (tanda +/− pada angka + teks di ringkasan); nama libur
kontras ≥4,5:1. 18 Navigasi: ke Catat (tanggal terpilih).
19 Offline: penuh; data libur statis di aplikasi. 20 Bahasa: "Ketuk tanggal
untuk melihat catatan hari itu." (sudah ada — pertahankan).
21 Edge: bulan 6 baris (42 sel); Februari; tanggal 29–31 pindah bulan;
angka net ≥ Rp 1 jt (format ringkas "1,25 jt"); libur di luar 2025–2027.
22 Konsistensi: `TransactionRow` sama; `MonthStepper` sama dengan Batas.
23 Test: TC-KAL-01 grid 1–31 baris pertama 1–7; TC-KAL-02 Minggu merah;
TC-KAL-03 cuti dot kuning + terpilih tetap ber-dot; TC-KAL-04 ketuk tanggal
→ ringkasan + nama hari; TC-KAL-05 catat di tanggal 15 → transaksi tanggal
15; TC-KAL-06 pindah bulan dari 28 → 28; TC-KAL-07 net Rp 1.250.000 →
"+1,25 jt" 9sp muat; TC-KAL-08 TalkBack sel libur mengumumkan nama libur.

### 3.6 Batas Belanja (`ScreensBudget.kt:58-300` — `BatasScreen`)

**Temuan.**
- BB1. `overBudgetDialog` state mati — dideklarasi (`:120`) tapi tidak pernah
  dipakai (dialog over-budget yang dipakai ada di `Forms.kt`). Hapus.
- BB2. Hapus batas LANGSUNG tanpa konfirmasi (`:190-194`
  `removeBudget` di `IconButton` Delete) — bandingkan hapus kategori yang
  punya dialog konfirmasi (`Categories.kt`). Inkonsisten + berisiko.
- BB3. `LinearProgressIndicator` tanpa label persentase di sampingnya —
  status hanya teks ("Aman/Hampir habis/Lewat batas") + angka Terpakai/Sisa
  (sudah benar: status tidak hanya warna — pertahankan).
- BB4. Periode "Minggu" memakai `daysLeft = 7` tetap (`:160`) — "Sisa per
  hari (minggu ini)" dibagi 7 walau hari ini Jumat (sisa minggu tinggal 2
  hari). Salah hitung tampilan.
- BB5. Grup "Belum ada batas" mengabaikan `ownerFilter` (`:150-152`):
  filter Suami tetap menampilkan kategori tanpa batas milik Bersama/Istri.
- BB6. Dialog tambah batas (`:267-300`): validasi `limit <= 0` lewat
  snackbar (P0-5 — tak terlihat); kategori dipilih lewat `LazyRow` chip
  yang bisa memanjang tanpa label jumlah; `TextButton "Pakai saran ini"`
  di dalam kartu tanpa jarak yang cukup dari teks saran.
- BB7. `addLimit = vm.repo.let { 0L }` (`:258`) — kode aneh (memanggil
  `let` tanpa guna); bersihkan.
- BB8. Tanpa loading state (P0-9): frame pertama EmptyState palsu.

**Perbaikan.** Hapus state mati + `let` aneh; hapus batas → dialog konfirmasi
("Hapus batas Makan & Minum bulan ini? Sisa … tidak dibawa lagi." — tunggu,
rollover: jelaskan efeknya dengan bahasa biasa); "Minggu" → hari tersisa
sampai Minggu (hitung dari `LocalDate.now()`); "Belum ada batas" ikut
`ownerFilter`; validasi dialog inline (teks merah di bawah AmountField +
tombol Simpan disabled bila 0); loading = skeleton 2 kartu.

**Spek 23 poin.** 1 Tujuan: jaga belanja kategori tetap di batas.
2 Entry: drawer (dengan badge — lihat §2.4); dari Catat (dialog over-budget).
3 Exit & back: "Kelola Kategori" → Kelola Kategori; back → sebelumnya.
4 Layout: stepper bulan; chip Bulan|Minggu; chip pemilik; ringkasan bulan
lalu; kartu per kategori (ikon, nama, batas+rollover, status, hapus,
progress, Terpakai/Sisa, per hari, saran); tombol Tambah; grup Belum ada batas.
5 Konten: `budgetsForMonth`, `spentForCategory`, `carriedInFor`,
`suggestLimit`, ringkasan bulan lalu. 6 Loading: skeleton 2 kartu.
7 Kosong: "Belum ada batas belanja di bulan ini…" + CTA Tambah.
8 Error: inline di dialog (batas 0); gagal simpan → snackbar + dialog
tetap terbuka + input dipertahankan. 9 Sukses: snackbar + kartu baru
muncul; "Pakai saran ini" → batas berubah + snackbar.
10 Disabled: Simpan disabled bila batas 0/kategori belum dipilih.
11 Validasi: batas > Rp 0; kategori wajib; pemilik wajib.
12 Bisnis: status 75% (Aman <75%, Hampir habis 75–100%, Lewat >100%);
sisa dibawa ke bulan depan (rollover); saran = rata-rata 3 bulan;
over-budget TIDAK memblokir (Simpan saja / Ambil dari kategori lain /
Naikkan batas — ketiganya menyimpan, bukan membatalkan).
13 Hierarki: ringkasan → kartu batas → tambah → belum ada batas.
14 Token: ikut §1; Hampir habis `AmberGelap`, Lewat `MerahBata`.
15 Spacing: ikut §1.6; kartu padding 12dp. 16 Sentuh: hapus 48dp
(`IconButton`); "Atur batas" ≥48dp tinggi; chip ≥48dp.
17 A11y: status selalu teks + warna; progress punya label teks
("Terpakai … Sisa …"); hapus berlabel per kategori.
18 Navigasi: ke Kelola Kategori; ke Catat (lewat over-budget — tidak,
over-budget di form). 19 Offline: penuh. 20 Bahasa: "Batas Belanja",
"Sisa per hari", "Saran dari catatanmu". 21 Edge: batas 0; rollover 0;
kategori tanpa transaksi 3 bulan (tanpa saran); bulan lalu tanpa batas.
22 Konsistensi: kartu = kartu putih 12dp yang sama; chip = chip yang sama.
23 Test: TC-BAT-01 status 75% tepat; TC-BAT-02 rollover masuk batas bulan
ini; TC-BAT-03 Minggu di Jumat → /3 bukan /7; TC-BAT-04 hapus → konfirmasi
dulu; TC-BAT-05 filter Suami → "Belum ada batas" hanya Suami;
TC-BAT-06 simpan batas 0 → error inline, dialog tetap terbuka;
TC-BAT-07 frame pertama tanpa EmptyState palsu.


### 3.7 Dompet (`ScreensBudget.kt:303-627` — `DompetScreen`, `WalletFormDialog`, `TransferDialog`)

**Temuan.**
- D1. **Tombol "Top Up" 12sp di tiap baris dompet** (`:396-404`): target
  sentuh kecil (teks 12sp dalam `TextButton` di `Column` sempit) dan
  membingungkan — muncul di SEMUA dompet termasuk bank/tunai/e-wallet itu
  sendiri (top up DARI dompet itu ke e-wallet; di baris e-wallet, labelnya
  menyarankan top up e-wallet dari dirinya sendiri).
- D2. Dialog tambah dompet: chip jenis (`:453-469`) dalam `Row` tanpa scroll —
  "Bank/E-Wallet/Tunai/Lainnya" ≈ 328dp > lebar konten dialog ±264dp di HP
  360dp → **meluber (P0-4)**. Chip pemilik di dialog yang sama muat tipis.
- D3. Dialog transfer: chip jenis pindah (`:556-567`) dalam `Row` tanpa scroll —
  "Tarik Tunai/Setor Tunai/Top Up/Pindah" ≈ 364dp > 264dp → **meluber (P0-4)**.
- D4. Validasi dialog lewat snackbar (P0-5): "Pilih dompet asal dan tujuan
  dulu." (`:596-599`); tambah dompet tanpa validasi sama sekali (nama kosong
  → nickname = nama bank; saldo 0 diterima tanpa konfirmasi — saldo 0 sah
  untuk dompet baru, tapi tanpa penegasan).
- D5. Saldo dompet `formatRupiah` penuh `maxLines=1` tanpa ellipsis
  (`:392`) — saldo besar di baris sempit bisa terpotong tanpa jejak.
- D6. Subtotal grup tampil di judul seksi ("Bank — Rp …") — bagus; tapi
  grup kosong hilang total (tanpa jejak "Bank (kosong)") — pengguna baru
  tidak tahu grup apa saja yang ada.
- D7. Tanpa tombol edit/ubah saldo dompet! Satu-satunya jalan mengubah saldo
  adalah transaksi/transfer/setor. Saldo awal yang salah ketik tidak bisa
  diperbaiki dari layar Dompet (cek: tidak ada `updateWallet` di layar ini).
  Ini celah fungsional — verifikasi ke Repository: bila memang tidak ada
  edit dompet, tambahkan ("Ubah saldo/nama panggilan") sebagai P1.
- D8. `BrandLogoOrChip` sudah benar (logo resmi bila ada — saat ini 0 file,
  semua chip). Chip Jago kuning dengan huruf putih 1,46:1 (P0-7).

**Perbaikan.** "Top Up" hanya tampil bila ada ≥1 e-wallet di ruang aktif
DAN dompet ini bukan e-wallet itu sendiri; label jadi "Top Up e-wallet"
bila perlu; semua chip-row di dialog ganti `LazyRow` (atau `FlowRow` 2 baris);
validasi inline di dialog (dompet asal ≠ tujuan, jumlah > 0, jumlah ≤ saldo
asal — dengan pesan repo yang sudah ada); saldo memakai ukuran adaptif
seperti Beranda (P1-10); grup kosong tampil sebagai seksi redup
("Bank — belum ada dompet"); tambah "Ubah" per dompet (nama panggilan +
saldo, dengan konfirmasi bila saldo diubah manual — jelaskan bahwa saldo
manual tidak mengubah riwayat transaksi).

**Spek 23 poin.** 1 Tujuan: lihat & kelola semua dompet + pindah uang antar
dompet. 2 Entry: drawer; dari Catat ("Belum ada dompet…"); dari Beranda
(Total dompet — JADIKAN bisa diketuk ke sini). 3 Exit & back: dialog
tutup → Dompet; back → sebelumnya. 4 Layout: SpaceSwitcher; total;
2 tombol (Tambah Dompet / Pindah Uang) 48dp; seksi per grup + subtotal;
kartu per dompet (logo/chip, nama, pemilik, saldo, Top Up).
5 Konten: `wallets` space aktif; `WalletOptions.typeOf` untuk grup;
transfer via `addTransfer` (TIDAK masuk Masuk/Keluar).
6 Loading: skeleton 2 kartu. 7 Kosong: "Belum ada dompet di ruang ini…"
+ CTA Tambah (sudah ada). 8 Error: inline di dialog; gagal transfer →
dialog tetap terbuka + input dipertahankan. 9 Sukses: snackbar "Uang sudah
dipindah."; saldo kedua dompet langsung berubah. 10 Disabled: "Pindah Uang"
disabled bila <2 dompet; Simpan transfer disabled bila jumlah 0 / asal =
tujuan / tanpa dompet tujuan; Top Up disabled bila tanpa e-wallet.
11 Validasi: jumlah > 0; asal ≠ tujuan; jumlah ≤ saldo asal (pesan repo);
nama panggilan boleh kosong (default = nama bank). 12 Bisnis: 4 jenis
pindah (Tarik/Setor/Top Up/Pindah) — semuanya bukan Masuk/Keluar; dompet
per pemilik + nickname; saldo manual. 13 Hierarki: total → aksi → grup →
dompet. 14 Token: ikut §1; logo resmi bila ada, chip bila belum.
15 Spacing: ikut §1.6; kartu padding 12dp. 16 Sentuh: "Top Up" ≥48×48dp
(minimal sebagai tombol teks 14sp + padding); kartu ≥56dp.
17 A11y: saldo dibaca lengkap oleh TalkBack; logo punya `contentDescription`
nama brand (sudah ada di `BrandLogoOrChip`); chip inisial huruf kontras
(§1.2). 18 Navigasi: ke Catat (bila tanpa dompet, arahkan ke sini).
19 Offline: penuh. 20 Bahasa: "Tambah Dompet", "Pindah Uang",
"Top Up E-Wallet", "Saldo awal (isi manual)". 21 Edge: saldo 0; saldo
negatif dari data impor (tolak — `validateRaw`); bank/e-wallet dengan
`bankKey` tak dikenal (tetap tampil, grup Lainnya); nickname 30+ karakter.
22 Konsistensi: kartu putih 12dp; chip sama; format Rupiah sama.
23 Test: TC-DOM-01 360dp dialog tambah dompet tidak meluber; TC-DOM-02
dialog pindah tidak meluber; TC-DOM-03 pindah Rp 100rb → saldo asal −100rb,
tujuan +100rb, Masuk/Keluar tetap; TC-DOM-04 top up tanpa e-wallet →
tombol tidak ada/disabled; TC-DOM-05 ubah saldo manual → tersimpan +
riwayat tak berubah; TC-DOM-06 saldo Rp 999.999.999 tidak terpotong;
TC-DOM-07 chip Jago terbaca (kontras huruf ≥4,5:1).

### 3.8 Tagihan Bulanan (`ScreensBills.kt:60-291` — `TagihanScreen`, `BillFormDialog`)

**Temuan.**
- T1. Hapus tagihan LANGSUNG tanpa konfirmasi (`:165-169`).
- T2. Tombol "Batal lunas" 12sp (`:150-160`) + "Bayar" berdampingan dengan
  ikon hapus 48dp — target kecil + berdekatan (jarak <8dp antar-target
  dalam satu kolom sempit).
- T3. Pengingat H-3/H-1 hanya sebagai teks bila `daysLeft == 3 || == 1`
  (`:126-131`); H-2 tidak disebut; status "Akan datang" tanpa tanggal
  yang jelas di baris utama (tanggal hanya di teks pengingat).
- T4. Dialog tambah tagihan: preset dalam `LazyRow` — bagus — tapi
  `AmountField` + `dueDay` ketik bebas; `dueDay` 1–31 tanpa peringatan
  untuk bulan pendek (tagihan tanggal 31 di Februari); tanpa validasi
  inline (P0-5: jumlah 0 lewat snackbar).
- T5. Dialog bayar: daftar dompet `LazyColumn` tinggi tetap 180dp
  (`:196`) — di layar kecil/landscape bisa terpotong; tanpa saldo
  dompet yang tidak cukup (repo menolak, tapi UI tidak memberi tahu
  SEBELUM ketuk "Bayar sekarang").
- T6. Warna preset ungu (P0-1): Biznet/MyRepublic/Vidio/Canva `#7C3AED`;
  chip tampil ungu di daftar.
- T7. `disney-hotstar` masih dipakai sebagai preset (`Seed.kt:47`) padahal
  layanan berganti nama menjadi Disney+ di Indonesia per 9 Okt 2025
  (LOGO-RESMI.md) — ganti label + kunci preset (dengan migrasi data lama).
- T8. Status tagihan hanya teks + warna (sudah benar: ada teks "Terlewat/
  Jatuh tempo/Terbayar/Akan datang"); urutan mendesak sudah benar.

**Perbaikan.** Hapus → dialog konfirmasi; "Batal lunas" naikkan ke 13–14sp
+ beri jarak ≥8dp dari tombol Bayar; pengingat H-3/H-2/H-1 konsisten
("Jatuh tempo 2 hari lagi (tgl 15)"); `dueDay` beri catatan "Bila bulan
hanya 28–30 hari, tagihan jatuh tempo di hari terakhir bulan itu" +
validasi inline; dialog bayar: tampilkan peringatan "Saldo dompet tidak
cukup" SEBELUM simpan + tombol Bayar disabled; tinggi daftar dompet
fleksibel (`weight` + `maxHeight`); ganti warna preset (P0-1); preset
Disney+ Hotstar → Disney+ (migrasi kunci lama → baru).

**Spek 23 poin.** 1 Tujuan: tidak ada tagihan yang terlewat.
2 Entry: drawer; kartu peringatan Beranda. 3 Exit & back: Bayar → dialog
pilih dompet → kembali ke daftar; back → sebelumnya. 4 Layout:
SpaceSwitcher; penjelasan urutan; tombol Tambah 48dp; kartu per tagihan
(logo/chip, nama, jumlah + pengingat, status, Bayar/Batal lunas, hapus).
5 Konten: `billsFlow` + `billPaymentsForMonth` + `billStatus`; urutan
Terlewat → hari ini → terdekat → Terbayar → Nonaktif.
6 Loading: skeleton 2 kartu. 7 Kosong: "Belum ada tagihan…" + CTA.
8 Error: inline di dialog; gagal bayar (saldo kurang) → dialog tetap
terbuka + pesan inline. 9 Sukses: snackbar "…sudah dibayar." + status
jadi Terbayar. 10 Disabled: Bayar disabled bila tanpa dompet / saldo
kurang; Simpan disabled bila jumlah 0. 11 Validasi: jumlah > 0;
tanggal 1–31; nama wajib bila preset Lainnya. 12 Bisnis: bayar = transaksi
Keluar kategori Tagihan (id 5) + tandai lunas bulan itu; "Batal lunas"
membatalkan tanda + mengembalikan saldo (cek Repository — bila tidak,
tulis perilaku yang benar di spek build); pengingat H-3/H-1; tagihan
pribadi tidak dibayar dari space orang lain. 13 Hierarki: mendesak dulu.
14 Token: ikut §1; status Terlewat/Jatuh tempo `MerahBata`, Terbayar
`HijauTua`. 15 Spacing: ikut §1.6. 16 Sentuh: Bayar ≥48dp; hapus 48dp;
jarak antar-tombol ≥8dp. 17 A11y: status teks + warna; logo/chip
berlabel nama tagihan. 18 Navigasi: ke Beranda (peringatan), ke Dompet
(bila tanpa dompet). 19 Offline: penuh. 20 Bahasa: "Jatuh tempo besok",
"Sudah lewat 2 hari", "Batal lunas". 21 Edge: dueDay 29–31 di Februari;
tagihan nonaktif; bulan ganti (status dihitung ulang per bulan).
22 Konsistensi: kartu + chip + dialog sama dengan layar lain.
23 Test: TC-TAG-01 urutan Terlewat di atas; TC-TAG-02 bayar → Terbayar +
saldo berkurang; TC-TAG-03 bayar saldo kurang → tombol disabled +
pesan inline; TC-TAG-04 hapus → konfirmasi; TC-TAG-05 dueDay 31 di
Februari → jatuh tempo 28/29; TC-TAG-06 preset Disney+ tampil sebagai
"Disney+"; TC-TAG-07 tanpa ungu di daftar (semua chip bukan ungu).

### 3.9 Cita-cita (`ScreensBills.kt:299-526` — `CitaCitaScreen`)

**Temuan.**
- C1. Hapus cita-cita LANGSUNG tanpa konfirmasi (`:391-395`) — padahal
  ada setoran yang sudah terkumpul (data hilang tanpa jejak).
- C2. Tombol "Setor" + "Tandai Tercapai" 13sp berdampingan + ikon hapus
  dalam satu baris (`:381-396`) — tiga target dalam kartu sempit; label
  "Batalkan tercapai" panjang (bisa meluber di 360dp — verifikasi §5).
- C3. "Tercapai" hanya teks hijau (`:365-367`) — tanpa ikon centang;
  status tercapai tidak mengubah kartu (tanpa pembeda visual selain teks).
- C4. Dialog setor: daftar dompet `LazyColumn` tinggi tetap 150dp;
  tanpa info saldo dompet tidak cukup SEBELUM simpan (P0-5: pesan lewat
  snackbar sesudah ketuk Setor).
- C5. Tanpa tanggal target yang jelas selain teks kecil deadline;
  tanpa progress "kurang Rp X lagi" (hanya "Terkumpul … dari … (…%)").
- C6. Tanpa loading (P0-9): `savedMap` awal kosong → "Terkumpul Rp 0"
  sesaat walau sudah ada setoran.

**Perbaikan.** Hapus → dialog konfirmasi yang menyebut total terkumpul
("Hapus 'Beli Motor'? Rp 1.250.000 yang sudah terkumpul ikut hilang.");
tombol aksi jadi 2 baris (Setor penuh 48dp; baris kedua: Tandai Tercapai
+ Hapus dengan jarak ≥8dp); "Tercapai" + ikon centang + kartu beraksen
`HijauMuda` tipis; dialog setor: peringatan saldo kurang inline + tombol
Setor disabled; tambah baris "Kurang Rp … lagi" + perkiraan (bila ada
deadline: "… per bulan sampai <tanggal>"); skeleton saat `savedMap` dimuat.

**Spek 23 poin.** 1 Tujuan: kumpulkan uang untuk satu tujuan.
2 Entry: drawer. 3 Exit & back: Setor → dialog → kembali; back → sebelumnya.
4 Layout: tombol Tambah 48dp; kartu per cita-cita (ikon, nama, target +
deadline, progress 8dp, terkumpul, aksi). 5 Konten: `wishesFlow` +
`savingsForWish`; setor via `depositToWish` (kurangi dompet, BUKAN Keluar).
6 Loading: skeleton 2 kartu. 7 Kosong: "Belum ada cita-cita…" + contoh
(sudah ada). 8 Error: inline di dialog (jumlah 0, tanpa dompet, saldo
kurang). 9 Sukses: snackbar + progress langsung naik.
10 Disabled: Setor disabled bila jumlah 0 / tanpa dompet / saldo kurang;
"Tandai Tercapai" selalu aktif. 11 Validasi: nama tidak kosong; target
> 0; jumlah setor > 0. 12 Bisnis: setor ≠ Keluar; hapus cita-cita
menghapus setorannya (tulis eksplisit di dialog); "Tercapai" bisa
dibatalkan; setor dari dompet space aktif saja. 13 Hierarki: target →
progress → aksi. 14 Token: ikut §1; progress `HijauTua`.
15 Spacing: ikut §1.6. 16 Sentuh: Setor 48dp; hapus 48dp.
17 A11y: progress punya label teks (sudah ada — pertahankan); status
Tercapai = teks + ikon. 18 Navigasi: ke Dompet (bila tanpa dompet).
19 Offline: penuh. 20 Bahasa: "Terkumpul", "Kurang Rp … lagi",
"Tandai Tercapai". 21 Edge: target 0 (tolak); setor melebihi target
(izinkan + tampilkan >100%? putuskan: izinkan, tampilkan "melebihi
target"); deadline lewat. 22 Konsistensi: kartu + dialog sama.
23 Test: TC-CIT-01 setor → saldo dompet berkurang, Keluar bulan ini
tetap; TC-CIT-02 hapus → konfirmasi menyebut total terkumpul;
TC-CIT-03 setor saldo kurang → disabled + pesan inline; TC-CIT-04
tandai tercapai → kartu beraksen + ikon centang; TC-CIT-05 360dp tombol
aksi tidak meluber.

### 3.10 Laporan Uang (`Reports.kt:58-496` — `LaporanScreen`, `PriceTracker`)

**Temuan.**
- L1. **Bar chart tanpa label nilai** (`BarChart`, `:232-264`): hanya
  batang + singkatan bulan 11sp — pengguna tidak bisa membaca jumlah
  Masuk/Keluar per bulan tanpa menebak tinggi batang. Tanpa sumbu/garis
  bantu; bila semua 0, grafik kosong tanpa penjelasan.
- L2. **Donut tanpa semantik** (`DonutChart`, `:266-332`): `Canvas` +
  `pointerInput` tanpa `semantics`/`contentDescription`; TalkBack tidak
  bisa memakai donut (baris legenda yang bisa diketuk adalah jalan
  alternatif — bagus, pertahankan + jadikan jalan utama yang setara).
  Total di tengah 15sp `maxLines=1` — "Rp 125.000.000" berisiko terpotong
  di lingkaran 200dp.
- L3. **"Saldo bulan ini" tanpa saldo awal** (`:125-145`): PRODUCT/MEMORY
  menyebut Laporan berisi "opening→closing balance" (saldo awal → akhir);
  kode hanya menampilkan Masuk, Keluar, dan "Total di semua dompet
  sekarang". Saldo awal bulan tidak ditampilkan — celah konten.
- L4. Daftar transaksi kategori terpilih tanpa tombol kembali ke donut
  selain "Tutup" kecil (`:188-196`) — cukup, tapi tanpa ringkasan
  ("Total kategori ini: Rp …").
- L5. Harga Naik/Turun: kartu bisa diketuk (detail) + `IconButton` edit
  di DALAM kartu yang bisa diketuk (`:369-399`) — nested tap, verifikasi
  §5; grafik harga bulanan tanpa label sumbu/nilai (hanya garis +
  titik); tanpa state kosong grafik bila 1 entri (garis tidak tergambar
  bila `monthlyAvg.size < 2` — `:412` — tanpa penjelasan).
- L6. Tanpa perbandingan "bulan ini vs bulan lalu" di layar (PRODUCT
  menyebutnya sebagai rekomendasi, bukan spek terkunci — catat sebagai
  P2, bukan P0).
- L7. `months` di-`remember` tanpa key (`:76`) — bila aplikasi dibiarkan
  terbuka melewati pergantian bulan, daftar bulan basi (sepele, P2).

**Perbaikan.** Bar chart: label nilai ringkas di atas tiap batang
(`formatRupiahCompact`, 11sp, hanya bila batang > 0) + garis bantu
maksimum + empty state "Belum ada transaksi 6 bulan terakhir";
Donut: tambah `semantics` (deskripsi "Pengeluaran November: Makan
Rp …, total Rp …") + total tengah ukuran adaptif (15sp → 13sp bila
panjang) + baris legenda tetap sebagai jalan utama; kartu "Saldo bulan
ini" tambah "Saldo awal bulan: Rp … → Saldo akhir: Rp …" (hitung dari
total dompet sekarang − Masuk + Keluar bulan ini — tulis rumus di spek
build, jangan karang definisi lain); detail harga: bila 1 entri,
tampilkan "Baru 1 harga — belum ada grafik."; grafik harga tambah
label nilai min/maks.

**Spek 23 poin.** 1 Tujuan: ke mana uang pergi + harga barang naik/turun.
2 Entry: drawer. 3 Exit & back: iris/baris donut → daftar transaksi
kategori; "Tutup" → kembali ke donut; baris transaksi → Catat (edit).
4 Layout: SpaceSwitcher; kartu bar chart 6 bulan + legenda; kartu saldo;
donut + legenda baris; daftar transaksi terpilih; Harga Naik/Turun.
5 Konten: `visibleTransactions` 6 bulan; donut = Keluar bulan ini per
kategori (maks 7 + Lainnya); `allPriceEntries` untuk harga.
6 Loading: skeleton kartu grafik. 7 Kosong: donut kosong → EmptyState
(sudah ada); bar chart 0 → teks penjelasan; harga kosong → teks
(sudah ada). 8 Error: n/a. 9 Sukses: n/a (layar baca).
10 Disabled: n/a. 11 Validasi: n/a. 12 Bisnis: transfer/setor tidak
masuk grafik; donut hanya Keluar bulan berjalan; "Lainnya" = gabungan
kategori ke-8+; harga: varian/ukuran berbeda = barang berbeda.
13 Hierarki: batang → saldo → donut → harga. 14 Token: ikut §1; batang
Masuk `HijauTua`, Keluar `MerahBata`; warna iris = warna kategori.
15 Spacing: ikut §1.6; kartu padding 12dp. 16 Sentuh: baris legenda
≥48dp (padding vertikal 4dp saat ini — NAIKKAN ke 8dp agar ≥48dp);
iris donut ≥44dp busur (iris kecil <5% tetap bisa dipilih lewat baris).
17 A11y: grafik punya deskripsi teks setara; nilai tidak hanya dari
warna/tinggi batang; iris kecil tetap terbaca lewat legenda.
18 Navigasi: ke Catat (dari daftar kategori). 19 Offline: penuh.
20 Bahasa: "Masuk vs Keluar — 6 bulan terakhir", "Ke Mana Uang Keluar",
"Harga Naik / Turun". 21 Edge: 1 kategori saja (donut penuh); 0 transaksi
6 bulan; harga 1 entri; nama barang panjang. 22 Konsistensi: kartu putih
12dp; `TransactionRow` sama. 23 Test: TC-LAP-01 bar chart menampilkan
nilai tiap bulan; TC-LAP-02 ketuk iris → daftar kategori itu;
TC-LAP-03 TalkBack donut mengumumkan total + 3 kategori terbesar;
TC-LAP-04 saldo awal + akhir tampil dan konsisten (awal + Masuk −
Keluar = akhir); TC-LAP-05 harga 1 entri → tanpa grafik + penjelasan;
TC-LAP-06 0 transaksi → grafik kosong berpenjelasan.

### 3.11 Lainnya — LAYAR TIDAK ADA (temuan struktural)

**Temuan.** Tidak ada rute/menu/layar "Lainnya" di `MainActivity.kt`
(grep: 0). Keputusan navbar yang tercatat menyebut "…Laporan Uang,
Lainnya, Keluar". Yang ada di drawer saat ini: Pengaturan (sebagai menu
sendiri) + Kelola Kategori (hanya lewat Batas Belanja). Akibatnya:
(1) pengguna tidak punya satu tempat "lain-lain" yang dijanjikan;
(2) Kelola Kategori tersembunyi (hanya dari Batas Belanja);
(3) Pengaturan, Foto Struk, Utang berada di drawer utama sehingga
drawer berisi 11 item + Keluar (panjang, tanpa pengelompokan).

**Perbaikan (butuh keputusan pengguna — tulis sebagai opsi di laporan
akhir, jangan diputuskan sendiri oleh build agent).**
Opsi A (disarankan): drawer dipersingkat ke 9 item inti (Beranda, Riwayat,
Kalender, Batas Belanja, Dompet, Tagihan, Cita-cita, Utang & Pinjaman,
Laporan Uang) + seksi "Lainnya" berisi Foto Struk, Kelola Kategori,
Pengaturan — dengan Keluar menempel di bawah (P1-4). Opsi B: tanpa layar
Lainnya — hapus "Lainnya" dari keputusan navbar dan biarkan drawer
seperti sekarang + tambah badge Batas + perbaiki ikon ganda.
Apa pun opsinya: Kelola Kategori WAJIB bisa dijangkau dari drawer
(jangan hanya dari Batas Belanja); badge Batas WAJIB ada; ikon drawer
WAHIB unik per item.

**Spek 23 poin (untuk Opsi A — bila pengguna memilih B, hapus bagian ini).**
1 Tujuan: menampung layar sekunder tanpa memanjangkan drawer.
2 Entry: drawer, seksi "Lainnya". 3 Exit & back: tiap item → layarnya;
back → sebelumnya. 4 Layout: drawer: 9 item inti → divider → label
"Lainnya" 12sp `AbuTeks` → 3 item → spacer → Keluar di bawah.
5 Konten: Foto Struk, Kelola Kategori, Pengaturan. 6–12: ikut layar
masing-masing. 13 Hierarki: inti di atas, sekunder di bawah divider.
14 Token: ikut §1. 15 Spacing: ikut §1.6. 16 Sentuh: item drawer 48dp
(default M3 — verifikasi). 17 A11y: label seksi bukan item yang bisa
diketuk. 18 Navigasi: ke 3 layar sekunder. 19 Offline: penuh.
20 Bahasa: "Lainnya". 21 Edge: badge Batas tetap terlihat di item inti.
22 Konsistensi: 1 drawer, 1 pola. 23 Test: TC-LAI-01 Kelola Kategori
terjangkau dari drawer; TC-LAI-02 drawer ≤ layar 360dp tanpa scroll
berlebih (atau scroll rapi); TC-LAI-03 Keluar menempel bawah.

### 3.12 Pengaturan (`SettingsScreens.kt:100-506` — `PengaturanScreen` + dialog)

**Temuan.**
- P1. **"Lepas Pasangan" tanpa konfirmasi** (`:187-200`): satu ketuk
  langsung `setBersamaActive(false)` + `setMode("pribadi")` — aksi
  yang mengubah seluruh tampilan data (menyembunyikan data bersama).
  Bandingkan Pulihkan Data yang punya dialog konfirmasi + ringkasan.
- P2. Dialog ganti kata sandi memakai 3 field (lama/baru/ulangi) dengan
  validasi lewat snackbar (P0-5); tanpa indikator kekuatan; tanpa tombol
  lihat kata sandi di field lama/baru (`:330-383` — hanya Setup/Login
  yang punya tombol mata).
- P3. Dialog PIN: tanpa tombol lihat PIN; tanpa info "PIN salah 3×
  → jeda" (belum diimplementasikan di mana pun — lihat LockScreen §3.16).
- P4. Tautan undangan tampil sebagai teks mentah 12sp `AbuHangat`
  (`:231`) — panjang, tanpa pemutus; tombol Bagikan/Salin sudah ada (bagus).
- P5. "Tentang" menyebut versi "v1.0.0" hardcode (`:281`) — harus
  mengikuti `versionName` aplikasi (jangan hardcode).
- P6. Salin/Pulihkan: tanpa progres saat menulis/membaca file; tanpa
  ukuran file/isi ringkas SEBELUM ekspor; impor yang ditolak tampil
  di dialog "File Ditolak" (bagus) tapi tanpa saran ("pastikan file
  berasal dari Salin Data aplikasi ini").
- P7. Mode picker (`:306-341`): pilihan "Bersama" di confirmButton dan
  "Pribadi" di dismissButton — pola tombol dialog M3 yang benar, tapi
  tanpa penjelasan bahwa pindah ke Pribadi menyembunyikan data bersama
  (penjelasan itu hanya ada di teks dialog, 2 baris — cukup, pertahankan).
- P8. Kartu "Profil & Keamanan" menampilkan email + peran — bagus;
  tapi tidak menampilkan space aktif saat ini (pengguna tidak tahu ia
  sedang di ruang mana dari Pengaturan).

**Perbaikan.** "Lepas Pasangan" → dialog konfirmasi ("Data bersama
disembunyikan, tidak dihapus. Kamu bisa kembali lagi lewat Ganti Mode.");
validasi kata sandi/PIN inline di dialog + tombol mata di semua field
kata sandi; versi dari `BuildConfig`/PackageInfo; ekspor: tampilkan
ringkasan isi (jumlah transaksi/dompet) SEBELUM memilih lokasi file
(bila murah) atau sesudah ("Salinan berisi … sudah disimpan.");
impor ditolak: tambah saran perbaikan; tampilkan space aktif di kartu profil.

**Spek 23 poin.** 1 Tujuan: mode + pasangan + keamanan + cadangan.
2 Entry: drawer (atau Lainnya, bila Opsi A §3.11).
3 Exit & back: dialog tutup → Pengaturan; back → sebelumnya.
4 Layout: `LazyColumn` seksi: Mode & Undang Pasangan; Profil & Keamanan;
Salin/Pulihkan Data; Tentang; Catatan Kerusakan.
5 Konten: settings + `profiles` + status undangan; ekspor/impor JSON v3.
6 Loading: spinner saat ekspor/impor berjalan; tombol disabled.
7 Kosong: tanpa log kerusakan → "Tidak ada catatan kerusakan." (sudah ada).
8 Error: impor ditolak → dialog + alasan + saran; ekspor gagal → snackbar
+ tetap di layar. 9 Sukses: snackbar + (impor) ringkasan sebelum menimpa.
10 Disabled: "Buat Tautan Undangan" disabled bila undangan aktif;
tombol saat proses berjalan. 11 Validasi: kata sandi baru ≥6 + sama
dengan ulangan; PIN 4–6 angka; kata sandi/PIN lama benar.
12 Bisnis: tautan 7 hari 1× pakai; hanya hash disimpan; tolak = bunuh
token; pindah mode hanya menyembunyikan, tidak menghapus; Pulihkan
MENGGANTI semua data (konfirmasi + ringkasan dulu); PIN/kata sandi
pasangan tidak bisa diubah dari login orang lain. 13 Hierarki: Mode →
Profil → Data → Tentang → Crash. 14 Token: ikut §1.
15 Spacing: ikut §1.6; kartu padding 12dp. 16 Sentuh: semua tombol
≥48dp; tautan Salin/Bagikan ≥48dp. 17 A11y: status undangan teks +
warna; tautan bisa disalin (bukan hanya dibagikan).
18 Navigasi: ke Setup (bila keluar/masuk ulang); share sheet sistem.
19 Offline: penuh; cadangan = file. 20 Bahasa: "Salin Data /
Pulihkan Data" (bukan Export/Import — sudah benar, pertahankan);
"Lepas Pasangan". 21 Edge: undangan kedaluwarsa (tombol buat baru);
impor v1/v2 (jadi Bersama); file bukan cadangan (tolak sebelum
menyentuh data); tanpa dompet saat impor. 22 Konsistensi: kartu putih
12dp; dialog sama. 23 Test: TC-PEN-01 lepas pasangan → konfirmasi dulu;
TC-PEN-02 ganti kata sandi salah lama → error inline, dialog terbuka;
TC-PEN-03 impor file asing → ditolak, data utuh; TC-PEN-04 impor
berhasil → ringkasan dulu, baru ganti; TC-PEN-05 tautan kedaluwarsa →
tombol buat baru; TC-PEN-06 versi tampil = versionName APK.


### 3.13 Catat Uang (`Forms.kt:44-389` — `CatatUangScreen` + `DatePickerDialog` + dialog over-budget)

**Temuan.**
- F1. **BUG EDIT (P0-2):** `editingTx` dimuat async di `LaunchedEffect`
  (`:66-68`), tapi semua field diinisialisasi dari `editingTx.value`
  lewat `remember(editId)` (`:70-76`) — saat komposisi pertama
  `editingTx.value` masih `null`, sehingga form edit menampilkan nilai
  DEFAULT (jenis = `startKind`, jumlah 0, tanggal hari ini, kategori
  11/1, dompet pertama, catatan kosong), bukan nilai transaksi.
  `remember(editId)` tidak jalan ulang saat `editingTx` tiba.
  Akibat: judul berubah jadi "Ubah Catatan" (`isEditing` true) sementara
  isinya salah; bila pengguna mengisi jumlah lalu Simpan, transaksi
  tertimpa kategori/tanggal/dompet yang salah. Penyelamat sebagian:
  jumlah 0 ditolak (`doSave` — `:85-89`), jadi kerusakan penuh hanya
  terjadi bila pengguna mengisi jumlah.
- F2. Ganti jenis saat edit mempertahankan `categoryId` lama (`:141-147`:
  reset kategori hanya bila `editingTx.value == null`) — Masuk bisa
  tersimpan dengan kategori Keluar (repo mungkin menolak, tapi UI
  membiarkan keadaan tidak valid).
- F3. Validasi lewat snackbar (layar — terlihat, OK), tapi `AmountField`
  tanpa error inline: jumlah 0 baru ketahuan saat ketuk Simpan.
- F4. Field tanggal = `OutlinedButton` berisi tanggal tanpa label
  "Tanggal" dan tanpa ikon kalender (`:163-176`).
- F5. Tombol "Hapus catatan ini" LANGSUNG menghapus tanpa konfirmasi
  (`:303-312`) — padahal menghapus mengembalikan saldo (aksi uang).
- F6. Dialog over-budget: `dismissButton` berisi `Row` 2 `TextButton`
  ("Ambil dari kategori lain" + "Naikkan batas bulan ini", `:372-388`)
  — berisiko meluber di 360dp; dan "Ambil dari kategori lain" TIDAK
  memindahkan apa pun (hanya menyimpan + snackbar "bisa diubah di layar
  Batas Belanja") — label menjanjikan aksi yang tidak terjadi.
- F7. `DatePickerDialog` mengandalkan token (`LightColors`) — sudah benar
  sejak §3.6; tapi tanpa `dateValidator` (tanggal masa depan jauh
  diizinkan — terima sebagai keputusan: izinkan, jangan batasi diam-diam).
- F8. Chip kategori + chip dompet `LazyRow` — bagus; chip "+ Tambah
  Kategori" di ujung — bagus. Tapi chip kategori tanpa ikon di
  `FilterChip`? Ada `leadingIcon` (`:186-193`) — bagus, pertahankan.
- F9. Tanpa `imePadding`: keyboard menutupi tombol Simpan di HP kecil
  (verifikasi §5; `LazyColumn` bisa scroll — kemungkinan masih bisa
  dijangkau, tapi wajib dibuktikan).

**Perbaikan (P0-2 — wajib, dengan test).** Muat transaksi edit SEBELUM
form tampil (atau: tampilkan skeleton sampai `editingTx` tiba, BARU
inisialisasi field dari nilai aslinya; kunci: JANGAN `remember(editId)`
dari nilai yang belum dimuat). Pola yang benar: `val editingTx by ...`
+ `LaunchedEffect(editingTx)` yang mengisi field SEKALI saat transaksi
tiba, atau jadikan field turunan langsung dari `editingTx` (tanpa
`remember` ganda). Tambah unit/UI test: buka edit transaksi X →
field menampilkan jumlah/kategori/tanggal/dompet/catatan X.
Ganti jenis (tambah MAUPUN edit) selalu reset kategori ke pertama
dari jenis baru. AmountField: error inline "Isi dulu jumlahnya" +
tombol Simpan disabled bila 0. Tanggal: label "Tanggal" + ikon kalender
+ tombol "Hari ini". Hapus → dialog konfirmasi ("Hapus catatan ini?
Saldo dompet dikembalikan."). Dialog over-budget: susun 3 aksi vertikal
penuh (bukan 2 berdampingan) + perbaiki label "Ambil dari kategori lain"
menjadi "Simpan saja, atur batas nanti di Batas Belanja" (jujur) ATAU
implementasikan pemindahan batas yang sebenarnya (keputusan produk).
`imePadding()` pada `LazyColumn`.

**Spek 23 poin.** 1 Tujuan: catat/ubah 1 transaksi Masuk/Keluar.
2 Entry: Beranda (±), Kalender (tanggal ketuk), Riwayat/Laporan (edit),
Foto Struk (tidak — struk punya alur sendiri). 3 Exit & back: Simpan →
kembali + snackbar "Sudah dicatat."; Batalkan → kembali tanpa simpan;
back sistem = Batalkan (tanpa dialog bila belum ada perubahan; bila ada
perubahan, tanya "Buang perubahan?" — putuskan & tulis di spek build).
4 Layout: judul; chip jenis; Jumlah; tanggal (+Hari ini); Kategori
(+Tambah); Dompet; Nama barang; Catatan; Simpan 56dp; Batalkan 48dp;
(edit: Catat Lagi Seperti Ini; Hapus). 5 Konten: `categories` +
`visibleWallets` + `addKind/addDate/editTxId` dari ViewModel; edit
memuat `transactions().byId`. 6 Loading: edit → skeleton sampai
transaksi dimuat (JANGAN tampilkan form kosong/default).
7 Kosong: tanpa dompet → teks merah + arahkan ke Dompet (sudah ada).
8 Error: inline di field (jumlah 0, tanpa dompet); gagal simpan (repo)
→ snackbar + form tetap terbuka + input dipertahankan.
9 Sukses: snackbar + kembali. 10 Disabled: Simpan disabled bila jumlah
0 / tanpa dompet; Hapus disabled saat menyimpan.
11 Validasi: jumlah > 0; dompet wajib; kategori wajib sejenis dengan
jenis transaksi; nama barang opsional (bila diisi → price entry).
12 Bisnis: tambah/ubah/hapus dalam 1 transaksi DB + saldo dompet
ikut berubah; edit mempertahankan tanggal asli; "Catat Lagi Seperti
Ini" = duplikat tanggal hari ini; cek batas SEBELUM simpan (Keluar,
bukan edit) — over-budget tidak memblokir; transaksi TIDAK BOLEH
kategori arah berlawanan. 13 Hierarki: Jumlah → tanggal → kategori →
dompet → detail. 14 Token: ikut §1; Simpan `HijauTua` untuk Masuk
MAUPUN Keluar (tombol Simpan selalu hijau — yang merah hanya tombol
"− Keluar" di Beranda; jangan samakan). 15 Spacing: ikut §1.6.
16 Sentuh: Simpan 56dp; chip ≥48dp; tombol tanggal ≥48dp.
17 A11y: field berlabel; error inline diumumkan; DatePicker bisa
dipakai TalkBack; chip kategori berikon + berlabel.
18 Navigasi: kembali ke pemanggil (Beranda/Riwayat/Kalender/Laporan).
19 Offline: penuh. 20 Bahasa: "Catat Uang Masuk/Keluar",
"Ubah Catatan", "Catat Lagi Seperti Ini". 21 Edge: jumlah sangat
besar (formatRupiahTyping); dompet 0; tanggal masa depan; nama
barang panjang; edit transaksi dari space lain (tolak — tidak
terlihat di space ini). 22 Konsistensi: `AmountField` sama di semua
form; chip sama; dialog sama. 23 Test: TC-CAT-01 buka edit → field =
nilai asli (P0-2); TC-CAT-02 simpan jumlah 0 → error inline +
Simpan disabled; TC-CAT-03 ganti jenis saat edit → kategori reset;
TC-CAT-04 hapus → konfirmasi dulu; TC-CAT-05 catat di tanggal 15
dari Kalender → tanggal 15; TC-CAT-06 over-budget → dialog 3 aksi,
ketiganya menyimpan; TC-CAT-07 tanpa dompet → pesan + arah ke Dompet;
TC-CAT-08 keyboard terbuka → Simpan terlihat.

### 3.14 Foto Struk (`Receipt.kt:86-504` — `FotoStrukScreen`)

**Temuan.**
- R1. **Hanya 8 kategori pertama** di review per barang (`:347`
  `.take(8)`) — Makan, Transport, Belanja, Kesehatan, Tagihan,
  Rumah Tangga, Pendidikan, Hiburan. Gas/LPG (16), Air Minum (17),
  Jajan (18), Rokok (19), Pulsa (20), Sosial (21), Servis Motor (22)
  TIDAK BISA dipilih — pengguna harus simpan dulu lalu edit satu
  per satu. Bertentangan dengan PRODUCT ("struk campuran dipecah
  per barang") dan dengan keluhan pengguna 2026-12-05 soal barang
  dasar (gas, galon).
- R2. **Tanpa loading/spinner + tombol tetap aktif saat OCR** (`busy`
  hanya teks status, `:119-130,176-181`): ketuk Galeri 2× = 2 OCR
  berbarengan; ketuk "Ambil Foto" 2× = 2 foto.
- R3. Izin kamera ditolak → ketuk Kamera memanggil
  `permissionLauncher` lagi tanpa penjelasan; bila pengguna memilih
  "jangan tanya lagi", ketukan TIDAK menghasilkan apa pun yang terlihat
  (tanpa teks "Izin kamera ditolak — aktifkan di Pengaturan HP").
- R4. Tanggal struk ketik bebas "YYYY-MM-DD" (`:293-298`) tanpa
  validasi/pemilih tanggal; tanggal salah format bisa gagal simpan
  (atau tersimpan salah — cek Repository; UI tidak mencegah).
- R5. Harga satuan tampil angka mentah tanpa titik (`:323-337` —
  `unitPrice.toString()`), TIDAK seperti `AmountField` (bertitik) —
  inkonsisten + rawan salah baca ("1250000" vs "1.250.000").
- R6. Kategori hasil tebakan OCR (`guessCategoryId`) tanpa penanda
  "tebakan" — pengguna tidak tahu mana yang ditebak (pelajaran kasus
  Vaseline → Kesehatan, 2026-12-06: lotion ditebak Kesehatan).
  Tampilkan "Kategori ditebak dari nama barang — ketuk untuk ganti"
  (teks sudah ada `:342` "ketuk untuk ganti" — tambahkan kata "ditebak").
- R7. Tanpa jalan keluar tengah jalan: "Ulangi dari awal" menghapus
  semua (`:410-414`) tanpa konfirmasi; tanpa tombol Batalkan kembali
  ke Beranda selain back sistem.
- R8. Pratinjau kamera 320dp tetap (`:233`) tanpa tombol ganti
  kamera/flash — terima (bukan spek), tapi tanpa indikator "kamera
  aktif" selain pratinjau itu sendiri.
- R9. Status OCR gagal ("Foto tidak bisa dibaca") hanya teks — tanpa
  tombol "Coba lagi" yang jelas (pengguna harus menebak harus ketuk
  Kamera/Galeri lagi).

**Perbaikan.** Kategori review: tampilkan SEMUA kategori Keluar
(`LazyRow` + label jumlah, atau grid 2 baris + pencarian bila
>12) — hapus `take(8)`; `busy` → spinner + semua tombol aksi
disabled + teks "Membaca foto…"; izin ditolak → kartu penjelasan +
tombol "Buka Pengaturan HP" (intent Settings); tanggal struk → pemilih
tanggal M3 (sama seperti Catat Uang) + validasi; harga satuan →
`AmountField` bertitik (atau format tampilan bertitik); tandai kategori
tebakan ("Ditebak: Kesehatan — ketuk untuk ganti"); "Ulangi dari awal"
→ konfirmasi bila sudah ada barang yang diedit; tambah tombol Batalkan
di bawah "OK, Simpan Semua"; OCR gagal → tombol "Coba foto lagi".

**Spek 23 poin.** 1 Tujuan: foto struk → periksa per barang → simpan
sebagai Keluar. 2 Entry: drawer (atau Lainnya). 3 Exit & back: simpan
→ kembali + snackbar "N barang sudah disimpan…"; Batalkan/back →
kembali (bila ada hasil OCR yang belum disimpan, tanya dulu).
4 Layout: judul + penjelasan privasi; Kamera/Galeri; status; pratinjau
kamera + Ambil/Tutup; dompet; toko + tanggal; jumlah + selisih total;
kartu per barang (centang, nama, qty, harga satuan, total, kategori);
Simpan Semua 56dp; Ulangi. 5 Konten: ML Kit on-device + parser baris
+ `mergeReceiptStripsAll`; tiap barang → transaksi Keluar + price entry.
6 Loading: spinner + tombol disabled saat OCR/memotret/menyimpan.
7 Kosong: belum ada foto → status awal (sudah ada); foto tanpa baris
terbaca → EmptyState + "Coba foto lagi" (sudah ada teksnya — tambah
tombol). 8 Error: foto gagal dibaca / OCR gagal / tanggal salah /
tanpa dompet → pesan inline + tombol coba lagi; dialog tetap terbuka.
9 Sukses: snackbar jumlah barang tersimpan. 10 Disabled: semua aksi
saat `busy`; Simpan disabled bila tanpa barang tercentang / tanpa dompet.
11 Validasi: nama barang tidak kosong; qty ≥1; harga satuan > 0;
tanggal valid; dompet wajib. 12 Bisnis: FOTO TIDAK PERNAH DISIMPAN
(file cache dihapus sesudah dibaca — sudah benar); hanya baris barang
yang disimpan; selisih total = peringatan, bukan blokir; struk panjang
= pita tumpang-tindih digabung; kategori tebakan bisa diubah; barang
tidak tercentang tidak disimpan. 13 Hierarki: foto → periksa → simpan.
14 Token: ikut §1; selisih `MerahBata`, cocok `HijauTua`.
15 Spacing: ikut §1.6; kartu barang padding 12dp.
16 Sentuh: Kamera/Galeri ≥48dp; centang 48dp; Simpan 56dp.
17 A11y: status OCR diumumkan (live region); centang berlabel nama
barang; kategori tebakan ditandai teks (bukan hanya posisi).
18 Navigasi: kembali ke pemanggil. 19 Offline: penuh (OCR on-device).
20 Bahasa: "Foto hanya dibaca sekali…", "OK, Simpan Semua",
"Periksa tiap barang sebelum disimpan." 21 Edge: struk panjang (2+
foto); struk kusut/gelap; total struk tidak ketemu (tanpa baris TOTAL);
barang tanpa harga; 20+ barang. 22 Konsistensi: harga bertitik seperti
`AmountField`; chip kategori sama dengan Catat Uang.
23 Test: TC-STR-01 foto struk gas → kategori Gas/LPG bisa dipilih
(P0-6); TC-STR-02 OCR berjalan → tombol disabled + spinner;
TC-STR-03 izin ditolak permanen → kartu penjelasan + tombol pengaturan;
TC-STR-04 tanggal salah → error inline; TC-STR-05 selisih total →
peringatan merah, tetap bisa simpan; TC-STR-06 simpan 3 barang →
3 transaksi Keluar + saldo berkurang; TC-STR-07 foto tidak disimpan
(cache bersih setelah simpan).

### 3.15 Kelola Kategori (`Categories.kt:190-303` — `CategoryManageScreen`, `AddCategoryDialog`)

**Temuan.**
- KG1. Sudah BAIK: tambah kategori dari form + dari layar ini; nama
  maks 30 + counter (`:78-86`); 59 ikon + 14 warna (tanpa ungu —
  `CategoryCatalog`); pratinjau langsung; error inline di dialog
  (`:163-167` — SATU-SATUNYA dialog dengan error inline, jadikan pola);
  hapus hanya buatan sendiri + belum dipakai + dialog konfirmasi.
- KG2. **Lingkaran warna 40dp bisa diketuk** (`:148-151`) — <48dp (P1-8).
  Grid ikon 56dp bisa diketuk (`:124-127`) — lulus (56 ≥ 48), tapi jarak
  antar-ikon 4dp < 8dp (P1-8, pro-rules touch spacing).
- KG3. Grid ikon `LazyVerticalGrid` tinggi tetap 208dp DI DALAM `Column`
  `verticalScroll` (`:111-143`) — nested scroll (grid di dalam kolom
  scroll) — gestur bisa berebut; di layar kecil, 208dp tetap + dialog
  M3 bisa memotong konten.
- KG4. Warna kategori baru TIDAK BOLEH ungu (bagus) — tapi kategori
  bawaan Tagihan `#7C5CBF` tetap ungu (P0-1) dan tetap tampil di daftar
  ini tanpa penjelasan.
- KG5. Daftar kategori tanpa pencarian; tanpa jumlah pemakaian per
  kategori ("dipakai 12×"); tanpa urutan selain Keluar-dulu-Masuk-kemudian.
- KG6. Layar ini TIDAK ADA di drawer (hanya dari Batas Belanja +
  chip "+ Tambah Kategori") — lihat §3.11.
- KG7. Ikon terpilih + warna terpilih hanya teks kecil 12sp `AbuHangat`
  (`:144,177`) — di latar putih lulus (4,80:1), tapi tanpa pratinjau
  nama yang cukup besar (pratinjau ada di bawah — cukup, pertahankan).

**Perbaikan.** Lingkaran warna → 48dp + jarak 8dp; grid ikon: jarak 8dp
+ tinggi fleksibel (`weight` + `maxHeight` 208dp) + hilangkan nested
scroll (dialog memakai 1 kolom scroll saja, grid TIDAK scroll sendiri
bila memungkinkan — atau jadikan grid BUKAN lazy: 59 ikon dalam
`Column`+`Row` biasa di dalam scroll dialog); tambah pencarian kategori
+ jumlah pemakaian; tambah entri drawer (lihat §3.11); ganti warna
Tagihan (P0-1).

**Spek 23 poin.** 1 Tujuan: tambah/lihat/hapus kategori sendiri.
2 Entry: Batas Belanja ("Kelola Kategori"); chip "+ Tambah Kategori"
(Catat Uang); drawer (sesudah §3.11). 3 Exit & back: kembali ke
pemanggil; back → sebelumnya. 4 Layout: penjelasan; tombol Tambah 48dp;
seksi Uang Keluar (n) + Uang Masuk (n); baris per kategori (chip, nama,
Bawaan/Buatan sendiri, hapus bila boleh). 5 Konten: `categories`
(bawaan id 1–22 + buatan id 23+); `CategoryCatalog` (59 ikon, 14 warna).
6 Loading: skeleton 3 baris. 7 Kosong: n/a (selalu ada 22 bawaan).
8 Error: inline di dialog (nama kosong/ganda, nama >30).
9 Sukses: snackbar + kategori baru langsung terpilih di form pemanggil.
10 Disabled: Simpan disabled bila nama kosong; hapus tidak tampil
untuk bawaan. 11 Validasi: nama 1–30 karakter; nama tidak ganda dalam
jenis yang sama; ikon + warna wajib (ada default).
12 Bisnis: bawaan tidak bisa dihapus/diubah; buatan bisa dihapus hanya
bila belum dipakai (transaksi/batas/tagihan); id 1–22 dipertahankan
untuk cadangan v3; sub-kategori BELUM ada (Opsi B — di luar revisi ini,
jangan dicampur). 13 Hierarki: tambah → daftar. 14 Token: ikut §1;
tanpa ungu di pilihan warna (sudah benar). 15 Spacing: ikut §1.6;
grid ikon jarak 8dp. 16 Sentuh: lingkaran warna 48dp; ikon 56dp;
baris ≥56dp; hapus 48dp. 17 A11y: ikon berlabel nama Indonesia
(sudah ada); warna terpilih ditandai centang + teks.
18 Navigasi: kembali ke pemanggil. 19 Offline: penuh.
20 Bahasa: "Tambah Kategori", "Bawaan", "Buatan sendiri".
21 Edge: nama 30 karakter; nama ganda beda jenis (boleh); hapus
kategori yang dipakai → ditolak + alasan. 22 Konsistensi: dialog
error inline = pola untuk SEMUA dialog (P0-5); chip kategori sama.
23 Test: TC-KAT-01 tambah "Oli Motor" → muncul + terpilih di form;
TC-KAT-02 nama ganda sejenis → error inline; TC-KAT-03 hapus kategori
dipakai → ditolak + alasan; TC-KAT-04 hapus bawaan → tombol tidak ada;
TC-KAT-05 lingkaran warna 48dp + jarak 8dp (360dp); TC-KAT-06 grid
ikon tidak nested-scroll.

### 3.16 Utang & Pinjaman (`ScreensBills.kt:529-710` — `UtangScreen`) — layar ke-16, ada di drawer

**Temuan.**
- U1. Hapus utang LANGSUNG tanpa konfirmasi (`:583-587`).
- U2. **Jatuh tempo ketik bebas** "YYYY-MM-DD, boleh kosong" (`:634-639`)
  tanpa validasi/format — tanggal salah ("32-13-2026") tersimpan mentah;
  pengurutan memakai perbandingan string tanggal (`:552-557`).
- U3. Chip jenis "Utang (saya berutang)" + "Pinjaman (saya meminjami)"
  dalam `Row` tanpa scroll (`:606-615`) — label sangat panjang →
  **meluber (P0-4)**.
- U4. Dialog bayar: `useWallet` checkbox + daftar dompet tinggi tetap
  120dp; validasi jumlah lewat repo (pesan snackbar — P0-5 bila dari
  dialog); tanpa info sisa utang yang jelas di judul dialog selain
  1 baris teks.
- U5. Status "Lunas" hanya teks hijau; "sudah lewat" merah + tebal
  (bagus — ada teks, bukan warna saja).
- U6. Tanpa ringkasan total ("Total utang Rp … • Total pinjaman Rp …")
  di atas daftar.

**Perbaikan.** Hapus → konfirmasi; jatuh tempo → pemilih tanggal M3
(boleh kosong = tanpa tanggal); chip jenis → `LazyRow` atau 2 baris
penuh; dialog bayar: validasi inline + tombol Simpan disabled bila
jumlah 0 / melebihi sisa; tambah ringkasan total di atas daftar.

**Spek 23 poin (ringkas).** 1 Tujuan: lacak utang & pinjaman + cicilan
bayar. 2 Entry: drawer. 3 Exit & back: kembali ke sebelumnya.
4 Layout: ringkasan total; tombol Catat 48dp; kartu per utang
(nama, total/dibayar/sisa, jatuh tempo, catatan, status, bayar/hapus).
5 Konten: `debtsFlow` space aktif; bayar via `payDebt` (masuk/keluar
dompet). 6 Loading: skeleton. 7 Kosong: "Belum ada utang atau pinjaman."
8 Error: inline di dialog. 9 Sukses: snackbar. 10 Disabled: Simpan
bila jumlah 0 / tanpa dompet (bila pakai dompet).
11 Validasi: nama orang + jumlah > 0; tanggal valid bila diisi.
12 Bisnis: belum lunas & lewat di atas, lunas di bawah; bayar utang =
Keluar, terima pinjaman kembali = Masuk (bila lewat dompet); bayar
tanpa dompet = catat saja. 13 Hierarki: ringkasan → kartu.
14 Token: ikut §1. 15 Spacing: ikut §1.6. 16 Sentuh: ≥48dp.
17 A11y: status teks + warna. 18 Navigasi: ke Dompet.
19 Offline: penuh. 20 Bahasa: "Utang ke …", "Pinjaman ke …",
"Catat Pembayaran". 21 Edge: tanpa tanggal; lunas sebagian; bayar
melebihi sisa (tolak/ingatkan). 22 Konsistensi: kartu + dialog sama.
23 Test: TC-UTA-01 jatuh tempo lewat pemilih tanggal; TC-UTA-02 hapus →
konfirmasi; TC-UTA-03 bayar melebihi sisa → ditolak inline;
TC-UTA-04 chip jenis tidak meluber 360dp; TC-UTA-05 urutan: lewat di
atas, lunas di bawah.

### 3.17 Layar pendukung (ringkas — bukan 15 layar utama)

**Kunci PIN (`SettingsScreens.kt:847-906` — `LockScreen`).**
Temuan: tanpa batas percobaan/delay (PIN 4–6 digit, percobaan tanpa
batas — P1-5); tanpa "Lupa PIN" (jalan keluar hanya "Keluar dan masuk
dengan akun lain" — bagus, ada); tanpa indikator percobaan salah ke-n;
tombol Buka tanpa loading. Perbaikan: PIN salah 3× → jeda 30 detik
(dengan hitung mundur terlihat) + tombol Buka disabled saat jeda;
"Lupa PIN? Keluar dan masuk dengan kata sandi, lalu buat PIN baru di
Pengaturan" (tulis eksplisit — jangan biarkan pengguna menebak);
error inline + fokus kembali ke field; tanpa penguncian permanen.
Test: TC-KUN-01 3× salah → jeda 30 dtk; TC-KUN-02 PIN benar → terbuka.

**Terima Undangan (`SettingsScreens.kt:908-1000` — `InviteScreen`).**
Temuan: status "checking" hanya teks polos tanpa spinner (`:930`);
form buat profil tanpa tombol lihat kata sandi (`:962-968` — bandingkan
Setup/Login yang punya); tanpa info siapa pengundang (hanya "Pasanganmu"
— nama pengundang tidak ditampilkan, padahal profil pengundang ada di DB);
tombol Setuju/Tolak berdampingan 2× `weight(1f)` — cukup, tapi label
"Setuju, Gabung" + "Tolak" tanpa konfirmasi tolak (tolak = bunuh token —
tambahkan konfirmasi sekali ketuk? Putuskan: tolak langsung + snackbar
dengan "Urungkan" 5 detik — bila "Urungkan" tidak mungkin karena token
1× pakai, JANGAN tawarkan; ganti: dialog konfirmasi "Tolak undangan?
Tautan tidak bisa dipakai lagi."). Perbaikan: spinner saat memeriksa;
tombol mata kata sandi; tampilkan nama pengundang ("Erwin mengundangmu…");
Tolak → konfirmasi. Test: TC-UND-01 tautan tidak berlaku → pesan +
tombol Kembali; TC-UND-02 setuju → mode Bersama aktif; TC-UND-03 tolak
→ konfirmasi dulu.

**Catatan Kerusakan (`CrashLog.kt:174-288` — `CrashLogScreen`, `CrashLogSection`).**
Temuan: log tampil 11sp tanpa monospace (`:184,280`) — stack trace sulit
dibaca; layar tampil SEBELUM login (bagus — jangan diubah); tombol
Salin/Bagikan/Hapus/Lanjutkan sudah lengkap; `CrashLogSection` di
Pengaturan hanya tampil bila ada log (bagus). Perbaikan: log pakai
`FontFamily.Monospace` 12sp + scroll; tambah baris "Versi aplikasi +
model HP" di atas log (sudah ada di isi log — tampilkan ringkas di luar
kartu); pertahankan urutan tombol. Test: TC-CRA-01 ada log → layar tampil
sebelum login; TC-CRA-02 salin → clipboard berisi log; TC-CRA-03 hapus →
tidak tampil lagi.


---

## 4. Daftar prioritas perbaikan

### P0 — Blokir rilis (9 item). Semua wajib selesai + teruji di HP sebelum code 6 diserahkan.

| ID | Temuan | Bukti (file:baris) | Perbaikan (1 baris) |
|---|---|---|---|
| P0-1 | **Ungu bocor lewat data seed:** preset tagihan Biznet, MyRepublic, Vidio, Canva `#7C3AED` (ungu M3 persis) + kategori Tagihan `#7C5CBF` (ungu). `ThemeTokensTest` tidak mengunci warna seed. | `data/Seed.kt:5,38,40,48,53` | Ganti: Tagihan → `#0F766E` (teal-700; cek beda dari Pendidikan `#0E7C86` — bedakan lewat ikon+label bila masih dekat, atau pilih `#9A3412` bila uji beda gagal); Biznet → `#1D4ED8`; MyRepublic → `#BE185D`; Vidio → `#0EA5E9`; Canva → `#00C4CC` (teal brand Canva). Migrasi data lama (tagihan/kategori yang sudah memakai hex lama → hex baru) + tambah test "tidak ada `#7C…`/`#6…ED` ungu di Seed + CategoryCatalog + brandColor kecuali OVO (lihat P1-17)". |
| P0-2 | **Edit transaksi menampilkan nilai default** (jumlah 0, kategori default, tanggal hari ini, dompet pertama) — form edit tidak memuat nilai asli. | `ui/Forms.kt:66-80` | Jangan tampilkan form sebelum `editingTx` tiba (skeleton) + isi field SEKALI dari nilai asli; test TC-CAT-01. |
| P0-3 | **`SpaceSwitcher` meluber di 360dp:** 3 chip `Row` tanpa scroll (≈465dp konten vs 328dp tersedia) — chip "Uang Pribadi Istri" terpotong/tak bisa diketuk. | `ui/Common.kt:150-173` | Ganti `Row` → `LazyRow` (atau `FlowRow` 2 baris). Berlaku untuk SEMUA pemakaian SpaceSwitcher (Beranda, Kalender, Batas, Dompet, Tagihan, Cita-cita, Utang, Laporan). |
| P0-4 | **Chip-row di dialog meluber:** jenis pindah (TransferDialog), jenis utang (Utang), jenis dompet (WalletFormDialog) — `Row` tanpa scroll, label panjang, lebar konten dialog ±264dp. | `ui/ScreensBudget.kt:453-469,559-568`; `ui/ScreensBills.kt:606-615` | Semua ganti `LazyRow` (atau susun vertikal 2×2). Test TC-DOM-01/02, TC-UTA-04 di 360dp. |
| P0-5 | **Validasi di dalam dialog tidak terlihat:** semua dialog form memakai `vm.showMessage` → snackbar di `Scaffold` yang tertutup dialog modal. Pengguna ketuk Simpan → tidak ada reaksi yang terlihat. | `ui/ScreensBudget.kt:257-260` (batas), `:596-599` (transfer); `ui/ScreensBills.kt` (tagihan/cita-cita/utang); `ui/SettingsScreens.kt` (kata sandi/PIN) | Pola `AddCategoryDialog` (error inline `error` state di dalam dialog) dijadikan pola WAJIB semua dialog: error inline + Simpan disabled bila tidak valid + input dipertahankan. |
| P0-6 | **Foto Struk hanya menawarkan 8 kategori pertama** (`take(8)`) — Gas/LPG, Air Minum, Jajan, Rokok, Pulsa, Sosial, Servis Motor tidak bisa dipilih saat review. | `ui/Receipt.kt:347` | Hapus `take(8)`; tampilkan semua kategori Keluar (LazyRow + hitung, atau grid + cari). Test TC-STR-01. |
| P0-7 | **Huruf putih chip inisial tak terbaca** di brand terang: Jago 1,46:1; PLN 1,53:1; GoPay 2,62:1; SeaBank 2,86:1; Permata 3,19:1; BNI 3,37:1; DANA 3,46:1; ShopeePay 3,66:1; Danamon 3,95:1 (syarat 4,5:1). | `ui/Theme.kt:361-380` (`BrandInitialChip` selalu putih) | Fungsi murni `initialTextColor(bgHex)` (putih bila ≥4,5:1, bila tidak `Tinta`) + unit test per brand (§1.2). |
| P0-8 | **Nama libur cuti bersama 2,94:1** — teks 13sp `KuningCuti` di ringkasan hari (dan daftar libur bila memakai warna sama). | `ui/ScreensHome.kt:453-459` | Teks libur/cuti memakai `KuningTeks` `#854D0E` (uji ≥4,5:1); `KuningCuti` hanya untuk dot 6dp. |
| P0-9 | **Tidak ada loading state di layar mana pun** (0 `CircularProgressIndicator`): kilas EmptyState palsu (Batas/Tagihan/Cita-cita/Laporan) + tombol tetap aktif saat proses (Login, Daftar, Simpan, Bayar, Setor, OCR) → double-tap / simpan ganda. | `ui/ScreensBudget.kt:70-78`; `ui/ScreensBills.kt:81-84,343-348`; `ui/Reports.kt:343-347`; `ui/Receipt.kt:119-130`; `ui/SettingsScreens.kt:656-684,813-831` | Setiap layar: skeleton saat muat awal (bukan EmptyState); setiap tombol proses: spinner + disabled + field disabled selama berjalan. Test TC-BAT-07, TC-STR-02, TC-LOG-03, TC-SET-06. |

### P1 — Konsistensi & kualitas (22 item). Wajib di code 6 kecuali dinyatakan butuh keputusan pengguna.

| ID | Temuan | Bukti |
|---|---|---|
| P1-1 | Teks sekunder `AbuHangat` 12–13sp di latar Krem 4,49:1 / di `#F5EFE6` 4,20:1 (gagal tipis) — 32× teks 12sp. | §1.2 `AbuTeks`; `ScreensHome.kt:121-124,429-432` dkk. |
| P1-2 | Tanpa tombol Up/kembali di layar sub (Catat, Kelola Kategori, Foto Struk) + back-stack menumpuk tanpa `popUpTo` (back mengulang riwayat layar, bukan keluar). | `MainActivity.kt` (TopAppBar hanya hamburger; grep `popUpTo`: 0). |
| P1-3 | Hapus tanpa konfirmasi + tanpa Urungkan: batas, tagihan, cita-cita, utang, transaksi ("Hapus catatan ini"). | `ScreensBudget.kt:190-194`; `ScreensBills.kt:165-169,391-395,583-587`; `Forms.kt:303-312`. |
| P1-4 | Drawer: ikon ganda (Utang=Laporan `DateRange`; Tagihan=Struk `Receipt`); tanpa badge Batas Belanja; tanpa "Lainnya"; Keluar tidak menempel bawah; header tanpa mark. | `MainActivity.kt:91-95`; grep `badge`: 0. |
| P1-5 | PIN tanpa batas percobaan/delay (LockScreen) + tanpa jalan "Lupa kata sandi/PIN" di mana pun (pengguna lupa = terkunci permanen dari data offline-nya). | `SettingsScreens.kt:847-906`; `LockScreen` tanpa counter/delay. |
| P1-6 | Hardcode: `Color.White` kartu 18×; hex mentah `#B45309` ×2, `#78716C`, `#D6D3D1`; `fontSize` tanpa token; `bodySmall`/`labelSmall` M3 tidak di-override. | `ScreensBudget.kt:185,203`; `Reports.kt:93`; `SettingsScreens.kt:752`. |
| P1-7 | 100% string UI hardcode di Kotlin; `strings.xml` hanya `app_name`. Semua string baru revisi ini wajib masuk `strings.xml`. | `res/values/strings.xml`. |
| P1-8 | Target sentuh <48dp: lingkaran warna 40dp (Tambah Kategori); "Top Up" 12sp; "Batal lunas" 12sp; jarak antar-ikon grid 4dp (<8dp). | `Categories.kt:148-151`; `ScreensBudget.kt:396-404`; `ScreensBills.kt:150-157`. |
| P1-9 | Grafik tanpa semantik/label nilai: BarChart tanpa nilai per batang; Donut tanpa `semantics` (TalkBack tidak bisa); grafik harga tanpa label. | `Reports.kt:232-264,266-332,412`. |
| P1-10 | Angka besar terpotong: Sisa `displayLarge` 34sp `maxLines=1`; saldo dompet `maxLines=1`; total donut tengah 15sp `maxLines=1`. | `ScreensHome.kt:104-109`; `ScreensBudget.kt:392`; `Reports.kt:317-324`. |
| P1-11 | Catat Uang: ganti jenis saat edit mempertahankan kategori arah berlawanan; `AmountField` tanpa error inline; tanggal tanpa label/ikon. | `Forms.kt:141-147,163-176`; `Common.kt:62-89`. |
| P1-12 | Riwayat: tanpa tombol hapus pencarian/filter; empty state tidak membedakan "belum ada data" vs "filter tidak cocok"; tanpa jumlah hasil. | `ScreensHome.kt:238-296`. |
| P1-13 | Tanggal ketik bebas tanpa validasi/pemilih: jatuh tempo utang, tanggal struk. | `ScreensBills.kt:634-639`; `Receipt.kt:293-298`. |
| P1-14 | `ModeOptionCard` tanpa semantik terpilih (hanya warna+garis). | `SettingsScreens.kt:740-755`. |
| P1-15 | Foto Struk: izin kamera ditolak → tanpa penjelasan/tombol pengaturan; OCR gagal → tanpa tombol "Coba lagi". | `Receipt.kt:176-181,196-206`. |
| P1-16 | Bentuk tombol tidak pernah di-set (DESIGN.md: radius tombol 8dp) + radius dialog default M3 28dp vs kartu 12dp. | §1.6 token `ButtonShape`/`DialogShape`. |
| P1-17 | **Butuh keputusan:** OVO `#4C3494` adalah ungu brand (bukan ungu M3). Opsi: (a) pertahankan sebagai warna brand + prioritaskan file logo resmi OVO; (b) chip sementara `Tinta` sampai logo resmi ada. Jangan diam-diam membiarkan ungu tampil. | `Theme.kt:brandColor` (`"ovo" -> "#4C3494"`). |
| P1-18 | Login/Setup: tombol tetap aktif saat menyimpan (double-tap); Login tanpa mark brand; Setup langkah 3 tanpa tombol Salin; email login tidak di-trim. | `SettingsScreens.kt:656-684,768-769,712-730,813-831`. |
| P1-19 | Laporan: kartu "Saldo bulan ini" tanpa saldo AWAL bulan (keputusan: opening→closing balance). Tambah "Saldo awal → Saldo akhir" (rumus §3.10). | `Reports.kt:125-145`. |
| P1-20 | Batas Belanja periode "Minggu" selalu dibagi 7 (hari ini Jumat → seharusnya sisa hari minggu). | `ScreensBudget.kt:160`. |
| P1-21 | Kalender: ringkasan hari tanpa nama hari ("Sabtu, 5 Desember 2026"); pindah bulan me-reset tanggal terpilih ke tanggal 1. | `ScreensHome.kt:449`; stepper `selectedDate = "$it-01"`. |
| P1-22 | Dompet: **tidak ada jalan edit dompet** (ubah nama panggilan/saldo) dari layar mana pun — verifikasi ke Repository; bila memang tidak ada, tambahkan sebagai bagian revisi (dengan konfirmasi + penjelasan saldo manual). | `ScreensBudget.kt:303-420` (tidak ada `updateWallet`). |

### P2 — Polish (20 item). Kerjakan bila P0+P1 selesai; jangan menunda rilis karenanya.

| ID | Temuan |
|---|---|
| P2-1 | Tanpa dark mode (`darkColorScheme` di-import tapi mati; tema selalu terang). Putuskan eksplisit "terang saja di v1" + tulis di DESIGN.md, atau buat skema gelap penuh (jangan setengah). |
| P2-2 | Tanpa `testTag` (0) di seluruh UI — UI test tidak bisa menarget elemen. Tambah testTag pada CTA utama + field jumlah + chip jenis. |
| P2-3 | Ikon Jolly tidak pernah tampil di dalam aplikasi (0 referensi di `src/`+`res/`); mark sambutan memakai ikon dompet generik. Tampilkan Jolly di sambutan + drawer header begitu aset tersedia. |
| P2-4 | State mati `overBudgetDialog` (`ScreensBudget.kt:120`) + `addLimit = vm.repo.let { 0L }` (`:258`) — hapus/bersihkan. |
| P2-5 | `parseColor` fallback diam-diam ke `HijauTua` saat hex rusak (`Theme.kt:183-192`) — catat/log, jangan sembunyikan (warna salah = data salah). |
| P2-6 | Log crash 11sp tanpa monospace (`CrashLog.kt:184,280`) — ganti `FontFamily.Monospace` 12sp. |
| P2-7 | Drawer: Keluar tidak menempel bawah; tanpa indikator space aktif; tanpa avatar/inisial profil login. |
| P2-8 | `EmptyState` tanpa ikon dan tanpa CTA (teks saja, `Common.kt:150-163`). |
| P2-9 | Tinggi tetap di dialog (daftar dompet 120/150/180dp) + nested scroll grid ikon 208dp di dalam kolom scroll (Tambah Kategori) — ganti tinggi fleksibel + hilangkan nested scroll. Juga: `FotoStrukScreen` meng-assign `walletId` saat composition (`Receipt.kt:199`) — pindahkan ke `LaunchedEffect`. |
| P2-10 | Tanpa `imePadding` di form mana pun — verifikasi keyboard vs tombol Simpan di HP kecil (§5). |
| P2-11 | Tanpa motion token (transisi navigasi default; tanpa penanganan reduced-motion). |
| P2-12 | Nested clickable: kartu Harga (bisa diketuk) + `IconButton` edit di dalamnya (`Reports.kt:369-399`) — verifikasi ketuk edit tidak membuka detail. |
| P2-13 | "Belum ada batas" mengabaikan filter pemilik (`ScreensBudget.kt:150-152`). |
| P2-14 | "Top Up" di semua baris dompet (termasuk e-wallet itu sendiri) — tampilkan hanya bila relevan (§3.7). |
| P2-15 | `months` di-`remember` tanpa key (`Reports.kt:76`) — basi bila aplikasi terbuka melewati pergantian bulan; total donut 15sp — samakan aturan adaptif P1-10. |
| P2-16 | Warna kategori APK vs aplikasi web belum diverifikasi silang (web tidak dibaca dalam audit ini) — cek sebelum klaim "sama dengan web". |
| P2-17 | Invite "checking" hanya teks polos tanpa spinner (`SettingsScreens.kt:930`). |
| P2-18 | Dialog over-budget: 2 `TextButton` berdampingan di `dismissButton` (risiko meluber 360dp) — susun vertikal. |
| P2-19 | `FontWeight.SemiBold` dipakai 5× padahal font hanya 400+700 — ganti `Bold`/`Normal` (jangan variable font). |
| P2-20 | Sisa negatif di Beranda tanpa penjelasan ("uang tidak cukup sampai akhir bulan"); nama Setup tanpa batas panjang; validasi email Setup longgar (`contains("@")` saja). |

**Total: P0 9 + P1 22 + P2 20 = 51 item.**

### Keputusan yang harus ditanyakan ke pengguna (JANGAN diputuskan sendiri oleh build agent)

1. **Lainnya (§3.11):** Opsi A (drawer 9 inti + seksi Lainnya berisi Foto Struk/Kelola Kategori/Pengaturan) atau Opsi B (tanpa Lainnya, hapus dari keputusan navbar)?
2. **OVO ungu (P1-17):** pertahankan `#4C3494` sebagai warna brand, atau chip `Tinta` sementara sampai logo resmi OVO ada?
3. **Warna Tagihan `#7C5CBF` (P0-1):** ganti ke `#0F766E` (rekomendasi spek) atau warna lain? Perlu migrasi data lama.
4. **Lupa kata sandi/PIN (P1-5):** jalan keluar resmi apa (impor cadangan dari layar Login? reset lewat bukti PIN lama? terima risiko terkunci)?
5. **"Ambil dari kategori lain" (§3.13 F6):** implementasikan pemindahan batas sungguhan, atau relabel jujur "Simpan saja, atur batas nanti"?
6. **Dark mode (P2-1):** terang saja di v1, atau skema gelap penuh?
7. **Edit dompet (P1-22):** bila Repository memang belum punya edit dompet, tambah di revisi ini?

---

## 5. Catatan jujur — apa yang TIDAK bisa diverifikasi tanpa HP sungguhan

Audit ini **hanya pembacaan kode** (read-only, tanpa build, tanpa emulator/KVM,
tanpa HP). Yang berikut ini TIDAK TERBUKTI dan wajib dicek di POCO pengguna
(atau HP Android lain) sebelum code 6 diserahkan:

1. **Tampilan visual apa pun** — warna, jarak, dan keterbacaan di layar nyata
   (termasuk apakah ungu M3 masih muncul di komponen yang tidak saya temukan
   lewat grep, mis. `DatePicker` header, menu overflow, atau `TimePicker`
   bila ada). Screenshot tiap layar di 360dp WAJIB dilampirkan build agent.
2. **Lebar 360dp** — semua hitungan meluber (§P0-3/P0-4, tombol aksi
   Cita-cita, dialog over-budget 2 tombol) adalah hitungan kasar dari panjang
   label; hanya HP yang membuktikan.
3. **Bug edit transaksi (P0-2)** — logikanya deterministik dari kode
   (`remember(editId)` + `LaunchedEffect` async), tapi gejala visualnya
   (form menampilkan default) belum dilihat langsung.
4. **Kontras** — angka di §1/§4 dihitung dari hex (rumus WCAG), bukan diukur
   dari piksel render. Warna yang sama bisa tampil berbeda bila ada
   transparansi/overlay (mis. `parseColor(...).copy(alpha = 0.15f)` di
   `CategoryIconChip` — kontras ikon di atas latar 15% tidak saya hitung).
5. **Perilaku keyboard** (imePadding, tombol Simpan tertutup keyboard),
   **rotasi/landscape**, **font terbesar sistem** (Dynamic Type — Compose
   mengikuti `fontScale`; layout 48dp bisa pecah bila skala 1,3×),
   **TalkBack** (urutan fokus, pengumuman chip/sel kalender/grafik),
   **reduced-motion**, **dark mode sistem** (aplikasi memaksa terang —
   apakah status bar/navigation bar ikut terang? tidak ada
   `enableEdgeToEdge`/insets eksplisit di kode).
6. **Kamera + OCR** (Foto Struk): akurasi ML Kit, kecepatan, perilaku
   izin, dan apakah foto cache benar-benar terhapus — tidak bisa diuji
   di VM.
7. **Alur setup → undang pasangan di HP yang sama** (deep link
   `catatankeuangan://undang`), **Salin/Pulihkan Data via SAF** (file
   manager tiap HP berbeda), **share sheet** undangan.
8. **Performa**: 1.200 transaksi/tahun di `LazyColumn` tanpa pagination,
   59 ikon di dialog, donut/bar Canvas — tidak diukur (tidak ada
   profiler di VM ini).
9. **Kesesuaian warna kategori dengan aplikasi web** (P2-16) — web tidak
   dibaca dalam audit ini.
10. **Upgrade sistem** (Kotlin/AGP/Gradle/Compose BOM, Version Catalog,
    lint) — di luar audit UI ini; risikonya (API M3 berubah, `LinearProgressIndicator`
    overload lambda, DatePicker) harus dibuktikan build agent dengan build
    hijau + test hijau, bukan klaim.

**Yang TIDAK saya klaim:** saya tidak mengklaim tampilan sudah bagus —
sebaliknya, §3–§4 menunjukkan 51 item yang harus diperbaiki. Saya juga
tidak mengklaim tidak ada temuan lain: audit ini statis; hanya HP +
pengguna yang bisa menemukan sisanya.

---

## Lampiran A — Indeks bukti utama (file:baris)

| Bukti | Lokasi |
|---|---|
| Token M3 anti-ungu lengkap | `ui/Theme.kt:101-142` |
| Ungu seed `#7C3AED` ×4 + Tagihan `#7C5CBF` | `data/Seed.kt:5,38,40,48,53` |
| OVO `#4C3494`, Jago `#FFD100`, dkk. | `ui/Theme.kt:386-408` (`brandColor`) |
| Chip inisial huruf selalu putih | `ui/Theme.kt:361-380` |
| Edit transaksi stale-remember | `ui/Forms.kt:66-80` |
| SpaceSwitcher `Row` tanpa scroll | `ui/Common.kt:150-173` |
| Chip-row dialog tanpa scroll | `ui/ScreensBudget.kt:453-469,559-568`; `ui/ScreensBills.kt:606-615` |
| Validasi dialog via snackbar | `ui/ScreensBudget.kt:257-260,596-599`; `ui/ScreensBills.kt` (dialog bayar/setor/utang); `ui/SettingsScreens.kt:330-383` |
| Foto Struk `take(8)` | `ui/Receipt.kt:347` |
| Teks libur `KuningCuti` 13sp | `ui/ScreensHome.kt:453-459` |
| Kalender sel 48dp + angka 9sp | `ui/ScreensHome.kt:382-402` |
| Tanpa `CircularProgressIndicator` | grep `ui/` → 0 hasil |
| Tanpa `popUpTo`/`BackHandler` | grep `src/` → 0 hasil |
| Tanpa `badge` / tanpa rute "Lainnya" | grep → 0 hasil |
| Ikon drawer ganda | `MainActivity.kt:91-95` |
| `Color.White` kartu 18× | grep `containerColor = Color.White` → 18 |
| `strings.xml` hanya `app_name` | `res/values/strings.xml` |
| `darkColorScheme` import mati | `ui/Theme.kt:70` |
| 0 file logo resmi | `res/drawable/logo_*` → 0 file |
| 0 `testTag` | grep → 0 hasil |
| 0 referensi "jolly" | grep `src/`+`res/` → 0 hasil |

## Lampiran B — Kontras terukur (WCAG 2.2 AA, syarat teks normal 4,5:1)

| Pasangan | Rasio | Lulus? |
|---|---|---|
| Tinta `#1C1917` di Krem `#FAF7F2` | 16,37:1 | Ya |
| HijauTua `#14532D` di putih | 9,11:1 | Ya |
| Putih di HijauTua / MerahBata | 9,11 / 6,47:1 | Ya |
| MerahBata di MerahMuda `#FEE2E2` | 5,30:1 | Ya |
| AmberGelap `#B45309` di putih | 5,02:1 | Ya |
| AbuHangat `#78716C` di putih | 4,80:1 | Ya (tipis) |
| **AbuHangat di Krem** | **4,49:1** | **Tidak** |
| **AbuHangat di `#F5EFE6`** | **4,20:1** | **Tidak** |
| AbuTeks `#57534E` di Krem / putih / `#F5EFE6` | 7,14 / 7,63 / 6,67:1 | Ya |
| **KuningCuti `#CA8A04` di putih (teks)** | **2,94:1** | **Tidak** |
| Putih di `#FFD100` (Jago) / `#FACC15` (PLN) / `#00AED6` (GoPay) | 1,46 / 1,53 / 2,62:1 | **Tidak** |
| Putih di `#F15A23` / `#EE4D2D` / `#00A651` / `#009444` | 3,37 / 3,66 / 3,19 / 3,95:1 | **Tidak** |
| Putih di `#0060AF` (BCA) / `#00529C` (BRI) / `#003D79` (Mandiri) | 6,38 / 7,82 / 10,80:1 | Ya |

## Lampiran C — Hasil generator ui-ux-pro-max (arsip, bukan spek)

- Design system: style Minimalism & Swiss Style; pattern Product Demo + Features;
  motion Subtle (scroll reveal 300–400 ms, power1.out); anti-pattern: pure white
  backgrounds. Palet generator (`#1E40AF`/`#0F172A`/`#059669`) dan tipografi
  Caveat/Quicksand **ditolak** karena melanggar keputusan terkunci (lihat §0).
- Stack jetpack-compose: **0 hasil** (2 percobaan: "finance dashboard mobile",
  "dashboard mobile") — tidak ada panduan stack dari database; dipakai fallback
  pro-rules + Material 3.
- Domain ux yang dipakai: "error summary validation" (3 hasil),
  "touch target minimum" (3 hasil: 48dp Android, jarak ≥8dp).
- Pre-delivery checklist pro-rules dipakai sebagai penutup §2.5/§5
  (ikon vektor saja, tanpa emoji — grep emoji di `ui/`: tidak ditemukan
  pemakaian emoji sebagai ikon; logo resmi hanya dari file resmi;
  safe area — tanpa `enableEdgeToEdge`, verifikasi di HP).

---

## 6. Arah C "Kontemporer" (code 8, 2026-12-07 — keputusan pengguna)

**Keputusan:** pengguna memilih "Ya, bangun code 8 arah C" (08:18 WIB).
Ini OD4 yang selama ini terbuka — sekarang diputuskan. Arah C sudah
diterapkan di aplikasi WEB; code 8 menyelaraskan APK ke token yang sama.
Sumber token: `research_notes/arahan-desain-modern-20261207/report.md`
bagian "Arah C" + `kontemporer/design-system/keuangankontemporer/MASTER.md`
(Minimalism & Swiss Style, light, density 8/dashboard).

### 6.1 Token arah C (menggantikan palet "Buku kas" code 6/7)

| Token baru | Hex | Menggantikan | Dipakai untuk |
|---|---|---|---|
| `Latar` | `#F8FAFC` | `Krem` `#FAF7F2` | Latar belakang aplikasi + drawer |
| `Navy` | `#0F172A` | `HijauTua` `#14532D` | Primer: tombol utama, menu aktif, angka Sisa positif |
| `Slate` | `#334155` | hijau sekunder `#365314` | Secondary M3 |
| `BiruAksen` | `#0369A1` | — (baru) | Masuk (angka, legenda, tautan "Masuk") |
| `BiruMuda` | `#E0F2FE` | `HijauMuda` `#DCFCE7` | Wadah primer/aktif (drawer terpilih, chip terpilih, hari ini) |
| `AbuMuda` | `#E8ECF1` | `#F5EFE6` | surfaceVariant / wadah permukaan |
| `Garis` | `#E2E8F0` | `#D6D3D1` / `#E7E5E4` | outline / outlineVariant |
| `Merah` | `#DC2626` | `MerahBata` `#B91C1C` | Destruktif / Keluar / error |
| `MerahMuda` | `#FEE2E2` | (tetap) | errorContainer / kartu peringatan |
| `MerahTeks` | `#B91C1C` | — (baru) | Teks merah kecil di atas kartu MerahMuda |
| `Tinta` | `#020617` | `#1C1917` | Teks utama |
| `AbuTeks` | `#475569` | `#57534E` | Teks sekunder + ikon tak terpilih drawer |

**Yang sengaja TIDAK diubah (data color, bukan token tema):**
- 14 warna kategori + warna chip brand (`brandColor`, `SeedCategories`,
  `BillPresets`) — tetap, kecuali melanggar kontras. Tidak ada yang
  melanggar: guard ungu (`ThemeTokensTest`) tetap lolos; OVO tetap Tinta
  (bukan ungu `#4C3494`).
- `KuningCuti` `#CA8A04` (titik penanda, bukan teks), `KuningTeks`
  `#854D0E`, `AmberGelap` `#B45309`, `AbuNonTeks` `#A8A29E` (bukan teks),
  `AbuGelap` `#44403C` — tetap.
- Logo Jolly + ikon launcher, 8 logo resmi bank/e-wallet, crash fix code 7
  (`drawable/jolly_logo.png`, 0 `R.mipmap`) — tetap.

### 6.2 Kontras arah C (WCAG 2.2, dihitung — diuji di ThemeTokensTest)

| Pasangan | Rasio | Lolos 4,5:1 |
|---|---|---|
| Tinta `#020617` di Latar `#F8FAFC` | 19,28:1 | Ya |
| Navy `#0F172A` di Latar | 17,06:1 | Ya |
| Navy di BiruMuda `#E0F2FE` (drawer aktif) | 15,56:1 | Ya |
| Slate `#334155` di Latar | 9,90:1 | Ya |
| AbuTeks `#475569` di Latar | 7,24:1 | Ya |
| AbuTeks di putih | 7,58:1 | Ya |
| BiruAksen `#0369A1` di putih / Latar | 5,93 / 5,67:1 | Ya |
| Putih di Navy | 17,85:1 | Ya |
| Putih di BiruAksen | 5,93:1 | Ya |
| Merah `#DC2626` di putih (Keluar, tombol) | 4,83:1 | Ya |
| **Merah `#DC2626` di MerahMuda `#FEE2E2`** | **3,95:1** | **Tidak — itulah alasan MerahTeks ada** |
| MerahTeks `#B91C1C` di MerahMuda (2 titik: peringatan Beranda, izin kamera Foto Struk) | 5,30:1 | Ya |

Preseden: aplikasi web arah C memakai `#B91C1C` (`--out-ink`) untuk teks
merah kecil dengan alasan yang sama.

### 6.3 Tipografi arah C

- **Judul + angka uang: Outfit.** **Isi/body: Work Sans.** Keduanya berkas
  TTF STATIS (Regular 400 + Bold 700), latin, OFL, self-hosted
  (`res/font/outfit*.ttf`, `res/font/work_sans*.ttf`, `keep.xml`),
  menggantikan Plus Jakarta Sans (dihapus hanya setelah grep 0 pemakaian).
- Probe di `MainActivity.onCreate` kini memeriksa KEDUA keluarga font;
  bila salah satu gagal dimuat → huruf sistem (pengaman crash 2026-12-06).
- Teks lisensi OFL: `assets/OFL-Outfit.txt` + `assets/OFL-Work-Sans.txt`;
  layar Pengaturan → Tentang menyebut "Outfit + Work Sans".
- Statis, bukan variabel: berkas font variabel pernah gagal dimuat di POCO
  pengguna (2026-12-06) — alasan yang sama seperti Plus Jakarta Sans dulu.

### 6.4 Aturan sentuh — konflik yang dimenangkan dengan benar

Laporan arah desain web menulis "target sentuh mengikuti pengecualian 36px
di DESIGN.md". **Itu pengecualian WEB. Untuk APK berlaku aturan NATIVE
48dp** (preceden code 7: "Pengecualian 36px web TIDAK dipakai di APK —
native 48dp yang diikuti"). Code 8 tidak mengubah satu pun ukuran target
sentuh; pengecualian yang dicatat code 7 (tombol lihat kata sandi 40×40dp
di slot `trailingIcon` M3, area efektif selebar field 56dp) tetap berlaku.

### 6.5 Yang tidak berubah di code 8

Struktur (drawer kiri, kalender grid, Masuk/Keluar/Sisa, satu-angka-satu-
rumah), semua fitur code 6/7 (sub-kategori, logo bank asli, offline-first),
istilah (tanpa PnL/ROI), Rupiah bertitik, bahasa sehari-hari. Tanpa fitur
baru, tanpa ubah alur, tanpa redesign struktur layar. `versionCode` 7 → 8.

---

*Akhir file. Satu-satunya file yang ditulis audit ini:
`~/workspace/apk-catatan-keuangan/DESIGN-REVISION.md`. Kode tidak diubah.*
*(Ditambah §6 oleh build code 8, 2026-12-07.)*
