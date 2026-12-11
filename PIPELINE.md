# PIPELINE.md — Build APK "Catatan Keuangan" (pipeline proof)

> **Status: TERBUKTI — Jalur A berhasil.** APK minimal (layar Compose Material 3
> "Halo") ter-build dan terverifikasi dua kali: tahap 1 (dependensi minimal) dan
> tahap 2 (dependensi aplikasi penuh dideklarasikan). Jalur B **tidak pernah
> dicoba** karena Jalur A berhasil — lihat §7 untuk kejujuran soal ini.
>
> Proyek ini HANYA pembuktian pipeline. Kode aplikasi keuangan belum ditulis;
> `MainActivity.kt` hanya menampilkan teks "Halo" di `MaterialTheme`.

## 1. Ringkasan jalur yang berhasil

**Jalur A — Gradle embedded (Tooling API) + `--offline` + repo Maven lokal.**

- Gradle dijalankan **in-process** lewat Gradle Tooling API (`DefaultGradleConnector`
  + `useClasspathDistribution()` + `embedded(true)`), bukan lewat CLI `gradle` /
  `./gradlew`. Tidak ada daemon, tidak ada soket TCP — itulah yang membuat build
  bisa jalan di VM ini (lihat §6 kenapa CLI gagal).
- Semua plugin dan dependensi diunduh **oleh Python + curl** (bukan oleh Java)
  ke repo Maven lokal `maven-local/` dengan struktur maven2 standar, lalu build
  dijalankan `--offline` dan hanya menunjuk repo lokal itu.
- APK minimal ter-build dari nol (`clean assembleDebug`) dalam **1m 44s**
  (tahap 2) / **1m 8s** (tahap 1).

## 2. Perintah build (SATU perintah) + environment

```bash
cd ~/workspace/apk-catatan-keuangan
./tools/run-gradle.sh clean assembleDebug   # rebuild penuh dari nol
# atau, tanpa clean (inkremental):
./tools/run-gradle.sh assembleDebug         # default bila tanpa argumen
```

`tools/run-gradle.sh` mengatur sendiri environment berikut (tidak perlu diekspor
manual, tapi ini yang dipakai di balik layar):

```bash
JAVA_HOME=/home/hatch/workspace/android-tooling/jdk17
ANDROID_HOME=/home/hatch/workspace/android-tooling/android-sdk
ANDROID_SDK_ROOT=$ANDROID_HOME
PATH=$JAVA_HOME/bin:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/gradle/bin:$PATH
```

Perilaku runner (`tools/run-gradle.sh` + `tools/GradleRunner.java`):

- Mengkompilasi `tools/GradleRunner.java` bila sudah usang (`javac -encoding UTF-8` —
  komentar ber-em-dash rusak bila encoding default US-ASCII).
- Classpath runner = semua jar `$GRADLE_HOME/lib/*.jar` + `lib/plugins/*.jar`.
- Menjalankan `java -Xmx${GRADLE_RUNNER_XMX:-1g} -Dproject.dir=... GradleRunner <tugas>`,
  selalu menambahkan `--offline`, dengan Gradle user home **hermetik per-proyek**
  `<proyek>/.gradle-home` (bukan `/root/.gradle`).
- **Wajib `System.exit(code)` di akhir runner** — Tooling API meninggalkan thread
  Gradle non-daemon yang hidup; tanpa exit, JVM tidak pernah mati dan mengunci
  journal Gradle sehingga build berikutnya gagal (pernah terjadi: JVM nyangkut
  PID 16594, 17275 — harus `kill -9`).

## 3. Hasil verifikasi

### 3.1 Tahap 1 — dependensi minimal (2026-12-06 ~05:48 UTC)

- Build: `BUILD SUCCESSFUL in 1m 8s`, 36 tugas (8 executed, 28 up-to-date).
  Log: `/tmp/build-stage1i.log` (log `/tmp` sudah terhapus oleh restart layanan;
  angka di bawah dicatat dari log tersebut saat masih ada).
- APK: `app/build/outputs/apk/debug/app-debug.apk`, **8.693.566 byte**,
  SHA-256 `de08dd702e804afde8683670244fe006adca91859ed0e5d0ccaff0b70aade130`.
- `aapt dump badging`: package `id.catatan.keuangan`, versionCode 1,
  versionName 0.1.0, compileSdkVersion 34, minSdk 26, targetSdk 34,
  label `Catatan Keuangan`, launchable-activity `id.catatan.keuangan.MainActivity`.
- `apksigner verify --verbose`: **Verifies** (v2 true; v1/v3/v3.1/v4 false; 1 signer).
- Bukti dex: kelas `MainActivity` + literal `Halo` di classes3.dex;
  3112 referensi `androidx/compose/material3` di classes.dex (multi-dex
  classes.dex–classes4.dex).
- Repo saat itu: 685 artefak, 975 berkas, 627,1 MB, 0 kegagalan.

### 3.2 Tahap 2 — dependensi aplikasi penuh (2026-12-06 ~07:03 UTC)

- Build: `BUILD SUCCESSFUL in 1m 44s`, 38 tugas (37 executed, 1 up-to-date),
  **`clean assembleDebug`** — ini sekaligus bukti rebuild dari nol.
  Log: `/tmp/build-stage2d.log`.
- APK: `app/build/outputs/apk/debug/app-debug.apk`, **55.201.017 byte**
  (~52,6 MB — membesar karena ML Kit OCR membawa native lib + model,
  lihat §3.3), SHA-256
  `27f5a26631626c1ee4a56910b0b78e4e2a4c398cb332f51a88084c42306b887d`.
- `aapt dump badging` (persis sama dengan tahap 1, kecuali ukuran):
  package `id.catatan.keuangan` versionCode `1` versionName `0.1.0`
  platformBuildVersionName `14` compileSdkVersion `34`, sdkVersion `26`,
  targetSdkVersion `34`, label `Catatan Keuangan`,
  launchable-activity `id.catatan.keuangan.MainActivity`.
- `apksigner verify --verbose`: **Verifies** (v1 false, **v2 true**, v3/v3.1/v4
  false, 1 signer). Catatan: `apksigner` adalah skrip shell yang butuh `java`
  di PATH (`$JAVA_HOME/bin`).
- Bukti dex (5 dex, total 30.136.636 byte, 571 entri APK):
  `MainActivity` + literal `Halo` (classes3.dex); Room
  (`androidx/room/RoomDatabase`, classes4.dex, 655 ref `androidx/room/`);
  CameraX (`androidx/camera/core/CameraX`, classes.dex, 3550 ref
  `androidx/camera/`); ML Kit (`com/google/mlkit/vision/text`, classes2/4.dex);
  Navigation (`androidx/navigation/NavController`, classes4.dex); DataStore
  (`androidx/datastore/preferences`, classes2/4.dex); Serialization
  (`kotlinx/serialization/json/Json`, classes5.dex); 4991 ref
  `androidx/compose/material3`.
- Native lib di APK: `libmlkit_google_ocr_pipeline.so` (ML Kit OCR),
  `libdatastore_shared_counter.so`, `libimage_processing_util_jni.so`
  (CameraX), `libandroidx.graphics.path.so` (arm64-v8a + armeabi-v7a).
- `:app:dependencies --configuration debugRuntimeClasspath` (log
  `/tmp/deps-stage2.log`, exit 0) memastikan semua dependensi tahap 2
  ter-resolve tepat pada versi yang di-pin (lihat §4).
- Repo saat ini: **1557 artefak, 2586 berkas, 1146,1 MB**, 0 kegagalan
  (fetch terakhir `/tmp/fetch-stage2g.log`, exit 0).

### 3.3 Tahap 3 — perbaikan temuan verifikasi (2026-12-06 ~07:52 UTC)

- Build: `./tools/run-gradle.sh clean assembleDebug` → `BUILD SUCCESSFUL in
  3m 25s`, 38 tugas (37 executed, 1 up-to-date). Log: `/tmp/build-fix1.log`.
- APK: `app/build/outputs/apk/debug/app-debug.apk`, **62.804.113 byte**,
  SHA-256 `c81f99d47cd4e4d524d683cd822f4d8f056687908b04156d66fa58e527f25666`,
  disalin ke `~/workspace/apk/catatan-keuangan-v1-debug.apk` (timpa APK lama).
- `aapt dump badging`: package `id.catatan.keuangan`, versionCode 1,
  versionName 1.0.0, minSdk 26, targetSdk 34, label `Catatan Keuangan`,
  launchable-activity `id.catatan.keuangan.MainActivity`; izin hanya `CAMERA`
  + `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` — `INTERNET` dan
  `ACCESS_NETWORK_STATE` HILANG (lihat §6.5).
- `apksigner verify --verbose`: **Verifies** (v1 false, **v2 true**, v3/v3.1/v4
  false, 1 signer).
- `unzip -l`: `assets/OFL-Plus-Jakarta-Sans.txt` (4.402 byte) ada di APK.
- Test (gerbang pengganti §6.4, setelah clean + kompilasi ulang test):
  `compileDebugUnitTestKotlin` BUILD SUCCESSFUL, lalu
  `./tools/run-unit-tests.sh` → **OK (34 tests)** — MoneyTest 9/9,
  ReceiptTest 8/8, BackupTest 17/17. Log: `/tmp/junit-direct-final.log`.
- Perubahan vs tahap 2: `parseReceiptLine` kenali "NAMA Nx HARGA"
  (Money.kt), `validateRaw` diperluas ke semua field uang + `amount ==
  quantity × unitPrice` (Backup.kt, +9 test baru), izin jaringan dihapus
  (AndroidManifest.xml), teks lisensi OFL + baris Pengaturan → Tentang,
  tabel library DESIGN.md dilengkapi tanggal rilis/commit terakhir,
  `maxParallelForks=1` + `forkEvery=1` di `app/build.gradle.kts` (upaya
  gerbang test — tetap gagal, lihat §6.4).

### 3.5 Perbaikan crash font di frame pertama (2026-12-06, ~18:10 WIB)

**Akar masalah — TERBUKTI dari screenshot "Kirim masukan" pengguna:**
`IllegalStateException: Could not load font` ← `Unable to load font
ResourceFont(resId=2131230720, weight=700, loadingStrategy=Blocking)` ←
`Resources$NotFoundException: Font resource ID #0x7f080000 could not be
retrieved`, crash di `ViewRootImpl.measureHierarchy` saat frame pertama.
Huruf brand Plus Jakarta Sans Bold (weight 700, untuk judul/angka uang)
gagal dimuat — bukan ML Kit, bukan Room, bukan DataStore.

**Bukti dari APK release code 2:** berkas font TIDAK hilang dari APK
(`unzip -l`: `res/Gs.xml` = family XML + `res/-h.ttf` = TTF 176.288 byte,
valid TrueType variable font, ID 0x7f080000/0x7f080001 terpetakan benar).
Jadi kegagalannya di **pemuatan variable-font + `fontVariationSettings`
"wght 700" di perangkat** (mekanisme pastinya belum terbukti), bukan di
hilangnya berkas. Tetap: variable font + variation settings dihapus.

**Perubahan (versionCode 3, versionName 1.0.0):**
1. `res/font/plus_jakarta_sans_var.ttf` DIHAPUS; diganti dua font STATIS
   (Regular 400 + Bold 700, unduhan tokotype GitHub, masing-masing ~129 KB,
   terverifikasi `file` = TrueType Font data).
2. `res/font/plus_jakarta_sans.xml` menunjuk ke kedua font statis; tidak ada
   lagi `fontVariationSettings`.
3. `res/values/keep.xml` baru: `tools:keep` untuk ketiga resource font —
   resource shrinking dilarang membuangnya.
4. Pengaman runtime (`ui/Theme.kt` + `MainActivity.kt`): `useBrandFont`
   (volatile, default true); `MainActivity.onCreate` melakukan probe
   `ResourcesCompat.getFont(this, R.font.plus_jakarta_sans)` dalam
   try/catch `Throwable` SEBELUM `setContent` — bila gagal, `useBrandFont =
   false` dan seluruh tema + seluruh layar (`appFontFamily()` /
   `appTypography()`, 22 pemakaian huruf di layar dialihkan dari
   `PlusJakartaSans` langsung) memakai `FontFamily.Default`. Huruf yang
   hilang tidak boleh lagi menutup aplikasi.
5. Test baru `FontFallbackTest` (3 test): chooser brand/sistem +
   typography mengikuti flag.

**BLOKER signing (belum terselesaikan):** kata sandi keystore release
(`release.keystore`, alias keuangan, fingerprint AB:D0:83…, key yang sama
dengan APK code 2) TIDAK dapat dipulihkan — tidak ada di env, bash history,
atau 4 log eksekusi agen build (log hanya berisi stdout keytool, bukan
perintahnya); 8 kata sandi umum dicoba dan gagal. Karena itu **APK release
code 3 BELUM bisa dibuat dengan key yang sama**. Jangan diam-diam
menandatangani dengan key baru — itu memaksa pengguna uninstall ulang dan
harus disampaikan dulu ke pengguna (tidak ada data hilang: aplikasi belum
pernah terbuka). Langkah berikut: pengguna memilih kata sandi (via secure
capture) → keystore dibuat ulang → rebuild release code 3 → pengguna
uninstall APK code 2 sekali, lalu install code 3. SHA-256 keystore asli
yang harus dipertahankan: `ba103012e542f211a9fea7dc3e96afa5052d67208854f43fcd6a618b48d1e5f3`
(dicek sebelum/sesudah setiap upaya build — file tidak boleh berubah).

**Verifikasi yang SUDAH dilakukan (2026-12-06 ~18:12 WIB):**
- Build debug: `./tools/run-gradle.sh clean assembleDebug` → `BUILD
  SUCCESSFUL in 3m 45s`, 38 tugas. APK debug 39.608.303 byte, SHA-256
  `2bc51d43e571bc1573cdd687a5d554e0c84b41d6cccd80d3b8d5bf4df3e2640d`.
  `unzip -l`: `res/font/plus_jakarta_sans.xml` (820 byte) +
  `plus_jakarta_sans_bold.ttf` (128.988) + `plus_jakarta_sans_regular.ttf`
  (128.972) — nama normal, tidak ada lagi TTF variabel. `aapt2 dump
  resources`: 0x7f080000 font/plus_jakarta_sans, 0x7f080001
  font/plus_jakarta_sans_bold, 0x7f080002 font/plus_jakarta_sans_regular.
  Badging: versionCode 3, versionName 1.0.0, targetSdk 35, izin hanya CAMERA.
- Unit test: `./tools/run-unit-tests.sh` → **OK (37 tests)** — 34 lama +
  3 baru FontFallbackTest. Catatan: FontFallbackTest butuh classpath
  Compose — `run-unit-tests.sh` kini mengekstrak classes.jar dari 7 AAR
  varian `-android` (ui-text/unit/graphics/geometry/util 1.7.0,
  material3-android 1.3.0, runtime-android 1.7.0) + R.jar ke
  `app/build/tmp/junit-compose-cp/` (idempoten). AAR tanpa sufiks `-android`
  adalah stub KMP (hanya berisi AndroidManifest.xml) — jangan dipakai.
- Build release berkunci-sementara (verifikasi shrinking): `clean
  assembleRelease bundleRelease` dengan keystore SEMENTARA (alias
  tempverifikasi, dibuat untuk build ini saja) → `BUILD SUCCESSFUL in 8m
  52s`, 56 tugas. APK release 22.861.703 byte, SHA-256
  `9c2264a17a1859212c1f8717ad1209dee2c54a34bfb780e93b163fefeee732a3`;
  AAB 16.235.234 byte, SHA-256
  `4b562a2da00adfd6d10c675656cda89664666055b4197c02731c3610868c7bb2`.
  `aapt2 dump resources` pada APK release MEMBUKTIKAN ketiga resource font
  LOLOS shrinkResources: 0x7f080000 font/plus_jakarta_sans → res/Gs.xml,
  0x7f080001 font/plus_jakarta_sans_bold → res/gw.ttf, 0x7f080002
  font/plus_jakarta_sans_regular → res/L0.ttf (nama berkas diobfuscate
  oleh shrinking — itulah kenapa `unzip -l | grep font` tidak menemukan
  apa-apa; buktinya adalah pemetaan resource ID, bukan nama berkas).
  Badging: versionCode 3, versionName 1.0.0, targetSdk 35, izin hanya
  CAMERA. `apksigner verify`: Verifies (v2, 1 signer — key sementara).
  Artefak temp-signed DIHAPUS setelah verifikasi (bukan deliverable, tidak
  boleh dikirim ke pengguna). Keystore asli dipulihkan utuh: SHA-256
  `ba103012…` sebelum dan sesudah sama persis.

### 3.6 Perbaikan UI/UX + alur daftar (2026-12-06, ~22:00 WIB)

**Keluhan pengguna (21:57–22:00 WIB, setelah APK code 3 bisa dibuka):**
(1) UI/UX APK terlihat jelek dibanding aplikasi web; (2) saat pertama kali
buka aplikasi seharusnya tampil layar daftar seperti aplikasi lain, tapi
tampilannya malah aneh.

**Yang salah — TERBUKTI dari pembacaan kode (bukan tebakan):**
1. **Warna ungu default Material 3 bocor ke mana-mana.** `LightColors`
   hanya meng-override sebagian token; yang tidak di-override memakai
   default M3: `secondaryContainer` #E8DEF8 (ungu muda), `surfaceContainerLow`
   #F7F2FA, `surfaceContainerHigh` #ECE6F0, `inverseSurface` #322F35.
   Akibatnya: menu drawer yang aktif berlatar ungu muda, SEMUA (18)
   `AlertDialog` + `DatePickerDialog` berlatar abu-ungu, lembar drawer
   abu-ungu — menyimpang dari DESIGN.md ("TANPA ungu-biru").
   Semua `Card` sudah memakai warna eksplisit (dicek: tidak ada `Card(`
   tanpa `cardColors`), jadi kartu bukan sumbernya.
2. **Judul TopAppBar huruf sistem** (`Text` tanpa `fontFamily`), bukan Plus
   Jakarta Sans seperti judul lain.
3. **Angka harian kalender 8sp di sel 48dp** — "1.250.000" penuh (9 karakter)
   tidak muat dan terpotong/rapat.
4. **Alur pertama tidak standar + ada bug:**
   - Pertanyaan mode ("berdua atau sendiri?") muncul SEBELUM penjelasan
     apa pun tentang aplikasi; tidak ada mark/nama yang jelas, tidak ada
     pilihan Daftar vs Masuk.
   - Form 6 kolom sekaligus: Nama, peran, Email, Kata sandi, Ulangi kata
     sandi, PIN 4–6 angka (PIN hanya untuk buka kunci — tidak pada
     tempatnya di pendaftaran; `showPassword` mati karena tidak ada tombol
     lihat/sembunyikan).
   - TIDAK ADA jalan ke Masuk dari setup; `LoginScreen` pun tidak punya
     tautan Daftar. Pengguna pasang-ulang tidak bisa masuk.
   - Pesan validasi lewat `vm.showMessage` → snackbar — tapi cabang setup
     di `AppRoot` TIDAK punya `SnackbarHost` (hanya ada di `Scaffold`
     utama), jadi ketuk "Buat Profil" dengan kolom kosong = tidak ada
     reaksi yang terlihat.
   - **Bug kartu undangan:** `setSetupDone(true)` + `setLoggedInProfile(id)`
     dipanggil SEBELUM `inviteLink` di-set → `AppRoot` langsung pindah ke
     Beranda, `SetupScreen` tertutup, kartu "Bagikan"/"Nanti Saja" TIDAK
     PERNAH tampil (token undangan dibuat tapi tautannya tidak pernah
     dilihat pengguna).

**Perubahan (versionCode 4 — kode rilis BERIKUTNYA; build release TIDAK
dilakukan di sini, menunggu kata sandi keystore pilihan pengguna):**
1. `ui/Theme.kt`: SEMUA token turunan M3 di-override eksplisit
   (`secondaryContainer`/`tertiaryContainer` = HijauMuda,
   `surfaceContainerLow/High` = putih, `surfaceContainer`/`Dim` = krem
   hangat #F5EFE6, `inverseSurface` = Tinta, `surfaceTint` = HijauTua).
   `LightColors` diubah `private` → `internal` supaya bisa diuji.
2. `MainActivity.kt`: `ModalDrawerSheet(drawerContainerColor = Krem)` +
   warna `NavigationDrawerItem` eksplisit (aktif HijauMuda/teks HijauTua);
   judul `TopAppBar` pakai `appFontFamily()` + Bold; state
   `firstOpenLogin` — dari setup bisa ke `LoginScreen` dan kembali
   ("Belum punya akun? Daftar").
3. `ui/SettingsScreens.kt` — `SetupScreen` ditulis ulang, 4 langkah:
   (0) Sambutan — mark dompet hijau tua + nama + manfaat + jaminan
   offline + tombol **Daftar** + tautan **"Sudah punya akun? Masuk"** +
   catatan pulihkan cadangan; (1) Daftar minimal — Nama, peran, Email,
   Kata sandi + tombol lihat/sembunyikan (tanpa ulangi kata sandi, tanpa
   PIN), error INLINE, tolak email ganda; (2) Mode — kartu pilihan
   Bersama/Pribadi (yang dipilih hijau muda + garis hijau tua), SESUDAH
   daftar; (3) Undang — kartu tautan + Bagikan/"Nanti Saja", baru di sini
   `setupDone=true` (kartu kini PASTI tampil). `LoginScreen`: param
   `onRegister` + tombol lihat kata sandi. `InviteScreen`: PIN dihapus,
   error inline. Dialog PIN Pengaturan: "Buat PIN" bila profil belum
   punya PIN (tanpa kolom PIN lama).
4. `data/Repository.kt`: `createProfile(..., pin: String?)` — PIN boleh
   null; baru `profileByEmail`, `hasPin`, `setPin`.
5. `ui/AppViewModel.kt`: `checkLockOnResume` hanya mengunci bila profil
   punya PIN — profil tanpa PIN tidak pernah terkunci (tidak ada yang
   bisa membukanya).
6. `util/Money.kt`: `formatRupiahCompact` ("999.999" penuh; "1,25 jt";
   "1,25 M") — dipakai angka harian kalender (9sp) supaya muat di sel.
7. Test baru: `MoneyTest` +3 kasus compact; `ThemeTokensTest` (1 test,
   mengunci semua token anti-ungu). `tools/run-unit-tests.sh` kini
   menjalankan 5 kelas test.
8. `versionCode` 3 → 4 di `app/build.gradle.kts` (persiapan code 4 saja).

**Verifikasi (2026-12-06 ~22:15 WIB, DEBUG SAJA — tanpa release):**
- `./tools/run-gradle.sh compileDebugUnitTestKotlin` → BUILD SUCCESSFUL.
- `./tools/run-unit-tests.sh` → **OK (41 tests)**.
- `./tools/run-gradle.sh assembleDebug` → BUILD SUCCESSFUL in 1m 46s.
  APK debug 39.624.687 byte, SHA-256
  `ccf1c1f250fa2da9b7329de9bae9961c2b2c0ab4e58e4240e39418e306a4d851`.
  `aapt2 dump badging`: package `id.catatan.keuangan`, versionCode 4,
  versionName 1.0.0, targetSdk 35, label "Catatan Keuangan". Font statis
  ada di APK debug (regular 128.972 + bold 128.988 + family XML + OFL).
  Grep `PnL|ROI` pada `src/` + `res/`: 0.
- **Batas keras dipatuhi:** tidak ada `assembleRelease`/`bundleRelease`,
  tidak ada keystore baru. `release.keystore` TIDAK disentuh (file saat
  ini 2.668 byte, dibuat 2026-12-06 11:43:53 UTC = 18:43:53 WIB — keystore
  code 3; key lama yang kata sandinya hilang tersimpan sebagai
  `release.keystore.lost-password.bak`, SHA-256 `ba103012…`). APK code 3
  di `~/workspace/apk/Keuangan.apk` TIDAK berubah (SHA-256 `c5cc1756…`,
  sertifikat 17:FE:B7:6D… — cocok dengan keystore code 3). Release code 4
  tetap menunggu kata sandi keystore pilihan pengguna.
- **Belum terverifikasi:** tampilan di HP sungguhan (tidak ada
  emulator/KVM di VM ini) — hanya POCO pengguna yang bisa membuktikan
  alur daftar + tampilan barunya.

### 3.7 Opsi A — Tambah Kategori Sendiri + logo resmi (2026-12-06, ~23:32–24:00 WIB)

- **Fitur (pilihan pengguna 23:32 WIB, "Pastikan memiliki ikon/logo yang
  sesuai"):** port "Tambah Kategori Sendiri" dari aplikasi web ke APK.
  - `data/CategoryCatalog.kt` (baru): katalog pemilih — ~60 ikon (kunci +
    label Indonesia) + 14 warna (tanpa ungu), `BUILTIN_MAX_ID = 22`,
    `MAX_NAME_LENGTH = 30`, `DEFAULT_ICON = "layout-grid"`.
  - `data/Repository.kt`: `addCategory()` (validasi nama/jenis/ikon/warna,
    tolak nama ganda dalam jenis yang sama, `isCustom = true`, id 23+ via
    `nextCustomCategoryId()`), `deleteCategory()` (tolak bawaan + yang
    dipakai), + helper murni `validateCategoryName()`,
    `isValidHexColor()`, `categoryDeleteBlockReason()`; `CategoryDao`
    mendapat `maxId()`, `deleteById()`, `countTransactions()`,
    `countBudgets()`, `countBills()`.
  - `ui/Categories.kt` (baru): `AddCategoryDialog` (nama maks 30 + counter,
    chip jenis Keluar/Masuk, grid ikon 4 kolom, baris warna, pratinjau
    langsung, pesan salah di dalam dialog) + `CategoryManageScreen`
    (kelompok Keluar/Masuk, tag "Bawaan"/"Buatan sendiri", tombol hapus
    hanya untuk buatan sendiri + dialog konfirmasi).
  - `ui/Forms.kt`: chip "+ Tambah Kategori" di ujung pemilih kategori
    Catat Uang (dialog terbuka dengan jenis yang sedang dipilih; kategori
    baru langsung terpilih). `ui/ScreensBudget.kt`: tombol "Kelola
    Kategori" di Batas Belanja. `MainActivity.kt`: route `"kategori"` +
    judul "Kelola Kategori". Batas Belanja + Laporan tidak diubah —
    keduanya sudah membaca flow kategori, jadi kategori buatan langsung
    muncul di sana.
  - **Tidak ada migrasi database:** kolom `isCustom` sudah ada; versi DB
    tetap 1, `fallbackToDestructiveMigration()` tidak disentuh. Cadangan
    v3 sudah menyertakan kategori lengkap, jadi kategori buatan ikut
    tersimpan/pindah.
- **Perbaikan ikon (bug yang sama dengan Gas/LPG):** `ui/Theme.kt` —
  `"cigarette"` (Rokok) dulu `LocalGasStation` → kini
  `Icons.Filled.SmokingRooms`; `"cylinder"` (Gas/LPG) dulu
  `LocalGasStation` → kini `PropaneTank`; `"layout-grid"` (Lainnya) dulu
  `AccountBalance` (ikon bank) → kini `GridView`; `"heart-pulse"`
  (Kesehatan) dulu `Favorite` → kini `MonitorHeart`; + ~35 kunci ikon
  baru untuk pemilih. Semua kunci di katalog dipetakan ke ikon Material
  yang berbeda-beda (diuji: tidak ada dua kunci yang berbagi satu gambar).
- **Jalur logo resmi (arahan pengguna 23:33 WIB):** `Theme.kt` mendapat
  `rememberBrandLogoResId()` + `BrandLogoOrChip` — bila file
  `logo_<kunci>` ada di `res/drawable/` (mis. `logo_bca.png`), logo
  resmi itu tampil apa adanya (tanpa tint) di lingkaran putih; bila
  belum ada, chip inisial warna brand tetap jadi fallback. Baris dompet
  (`ScreensBudget.kt`) + baris tagihan (`ScreensBills.kt`) sudah memakai
  `BrandLogoOrChip`; chip di baris Cita-cita bukan brand — tetap
  `BrandInitialChip`. `LOGO-RESMI.md` (root proyek) mencatat 32 logo
  yang masih menunggu file resminya + aturan pengumpulan (sumber resmi
  saja; Mandiri, Microsoft 365, Apple Music/iCloud butuh izin tertulis;
  PDAM tidak punya logo nasional). **Status: 0 file logo resmi di proyek
  — semua brand masih tampil sebagai chip inisial sementara.**
  Per 23:53 WIB pengguna membatalkan pengiriman surat izin ke brand
  ("Gak usah minta izin") — logo resmi hanya bisa dipasang bila file
  resminya tersedia publik atau diberikan pengguna.
- **Test:** `CategoryTest.kt` (baru, 22 test) + `tools/run-unit-tests.sh`
  (kini 6 kelas; ditambah jar `ui-android` — `ImageVector` tinggal di
  artefak `ui`, bukan `ui-graphics` — dan jar material-icons-core /
  -extended). **Hasil: 63 test lolos (41 lama + 22 baru), 0 gagal.**
  Jebakan Kotlin yang diperbaiki di sesi ini: properti ekstensi
  `Icons.Filled.*` TIDAK bisa dipakai lewat nama fully-qualified
  (`androidx.compose.material.icons.Icons.Filled.Add` gagal) atau polos
  (`Add` gagal — butuh receiver); yang benar: import
  `androidx.compose.material.icons.filled.Add` + tulis `Icons.Filled.Add`.
- **Kunci debug dipasangkan ke proyek (perbaikan penting):** build code 5
  pertama memakai kunci debug dari `/root/.android/debug.keystore` —
  ternyata file itu dibuat ulang 2026-12-06 16:51 UTC (saat build
  berjalan), sehingga sertifikatnya BERBEDA dengan code 4
  (code 4: `074ed3b6…`, code 5: `c3bb1d32…`). **Akibatnya update langsung
  code 4 → code 5 DITOLAK Android — pengguna HARUS hapus aplikasi lama
  dulu (dan cadangkan datanya dulu via Salin Data, lalu Pulihkan Data
  setelah pasang code 5).** Kunci lama code 4 tidak bisa dipulihkan
  (`/root` tidak persisten). Supaya tidak terulang, salinan keystore
  debug code 5 disimpan di proyek sebagai `debug.keystore` dan
  `app/build.gradle.kts` mengikat `signingConfigs.debug` ke sana
  (kredensial default publik `android`/`androiddebugkey`/`android`).
  Build ulang setelah pengikatan menghasilkan APK yang byte-identik
  (SHA sama) — code 6+ akan memakai kunci yang sama dan bisa ditimpa
  langsung di atas code 5. `release.keystore` TIDAK disentuh.
- **Verifikasi APK code 5 (final, di `~/workspace/apk/Keuangan.apk`):**
  `aapt2 dump badging` → package `id.catatan.keuangan`, versionCode **5**,
  versionName 1.0.0, label "Catatan Keuangan"; `unzip -l` →
  `plus_jakarta_sans_regular.ttf` (128.972 byte) +
  `plus_jakarta_sans_bold.ttf` (128.988 byte) ADA; `apksigner verify` →
  v2 true, 1 signer CN=Android Debug, sertifikat SHA-256
  `c3bb1d322a2f6c4148dddc84dfb644ceccf1a47a9ac638898fdbdb4126f546bd`;
  ukuran 39.673.839 byte; SHA-256
  `3cedd30a793901f224cb77404a04824ca64788378f440a2b31f814566099f0ce`.
  Code 4 lama (39.624.687 byte, SHA `ccf1c1f2…`) sudah ditimpa.
- **Belum terverifikasi:** tampilan + alur tambah kategori di HP
  sungguhan (tidak ada emulator/KVM di VM ini) — hanya POCO pengguna
  yang bisa membuktikan. Sub-kategori Motor (Opsi B, disetujui pengguna
  23:46 WIB) DIANTREKAN dan TIDAK dibangun di sesi ini — menunggu code 5
  selesai + terverifikasi.

### 3.4 Catatan tahap 2

- **KSP berjalan, tapi belum menghasilkan kode.** `kspDebugKotlin` sukses, namun
  tidak ada `RoomDatabase_Impl` di dex — wajar: belum ada kode beranotasi
  `@Entity`/`@Database` (tugas ini hanya mendeklarasikan dependensi, belum
  memakai kodenya). Yang dibuktikan: plugin KSP 2.0.20-1.0.24 ter-load dan
  task-nya jalan tanpa error.
- **APK 55 MB adalah konsekuensi dependensi, bukan kegagalan.** Penyumbang
  terbesar: ML Kit Text Recognition on-device (native lib OCR + model) dan
  CameraX. Bila ukuran menjadi masalah, itu keputusan produk (mis. pindah
  OCR ke Play Services / hapus CameraX), bukan masalah pipeline.
- **`output-metadata.json`** di samping APK: applicationId
  `id.catatan.keuangan`, variant `debug`, versionCode 1, versionName 0.1.0,
  minSdkVersionForDexing 26.

## 4. Versi yang di-pin (SEMUA)

### 4.1 Toolchain (sudah terinstal di `~/workspace/android-tooling/`, lihat TOOLCHAIN.md)

| Komponen | Versi |
|---|---|
| JDK Temurin | 17.0.21.1 |
| cmdline-tools | 19.0 |
| platform-tools | 37.0.3 |
| platform android | 34 rev 3 |
| build-tools | 34.0.0 |
| Gradle (biner, dipakai sebagai classpath Tooling API) | 8.11.1 |

### 4.2 Plugin Gradle + SDK (`app/build.gradle.kts`, `settings.gradle.kts`)

| Komponen | Versi |
|---|---|
| AGP (`com.android.application`) | 8.5.2 |
| Kotlin Android plugin | 2.0.20 |
| Kotlin Compose plugin | 2.0.20 |
| Kotlin Serialization plugin | 2.0.20 |
| KSP (`com.google.devtools.ksp`) | 2.0.20-1.0.24 |
| compileSdk / targetSdk / minSdk | 34 / 34 / 26 |
| applicationId / namespace | `id.catatan.keuangan` |
| versionCode / versionName | 1 / 0.1.0 |

### 4.3 Dependensi aplikasi (dideklarasikan di `app/build.gradle.kts`)

| Dependensi | Versi ter-resolve |
|---|---|
| Compose BOM (`androidx.compose:compose-bom`) | 2024.09.00 |
| `androidx.compose.material3:material3` | 1.3.0 |
| `androidx.activity:activity-compose` | 1.9.2 |
| `androidx.core:core-ktx` | 1.13.1 |
| `androidx.room:room-runtime` / `room-ktx` / `room-compiler` (ksp) | 2.6.1 |
| `androidx.navigation:navigation-compose` | 2.7.7 |
| `androidx.lifecycle:lifecycle-runtime-compose` / `lifecycle-viewmodel-compose` | 2.8.7 |
| `org.jetbrains.kotlinx:kotlinx-serialization-json` | 1.7.3 |
| `com.google.mlkit:text-recognition` | 16.0.1 |
| `androidx.camera:camera-core` / `camera-camera2` / `camera-lifecycle` / `camera-view` | 1.3.4 |
| `androidx.datastore:datastore-preferences` | 1.1.1 |

### 4.4 Dependensi yang dikonstruksi di kode (bukan dari POM — root eksplisit di `tools/roots-stage2.json`)

Plugin Gradle/AGP/Kotlin/KSP membangun koordinat ini sendiri saat runtime,
sehingga resolver tidak bisa menemukannya dari POM. Bila hilang, build gagal
dengan `Could not find ...` pada konfigurasi `classpath` / `kspPluginClasspath` /
`kotlinCompilerPluginClasspathDebug`:

| Artefak | Alasan |
|---|---|
| `com.android.tools.build:aapt2:8.5.2-11315950` (classifier `-linux.jar`; POM-nya `pom`, tidak ada `.module`) | AGP membangun versi dari build number yang sama dengan aapt2-proto |
| `org.jetbrains.kotlin:kotlin-reflect:2.0.20` | konfigurasi `classpath` Kotlin DSL |
| `org.jetbrains.kotlin:kotlin-script-runtime:2.0.20` | Kotlin DSL (sudah ada via closure; tetap di-root) |
| `org.jetbrains.kotlin:kotlin-build-tools-impl:2.0.20` | `:app:kotlinBuildToolsApiClasspath` |
| `org.jetbrains.kotlin:kotlin-compose-compiler-plugin-embeddable:2.0.20` | `:app:kotlinCompilerPluginClasspathDebug` |
| `com.google.devtools.ksp:symbol-processing:2.0.20-1.0.24` | `:app:kspPluginClasspath` (POM plugin KSP hanya mendeklarasikan `symbol-processing-api` + `symbol-processing-common-deps`) |
| `org.jetbrains.kotlin:kotlin-serialization-compiler-plugin-embeddable:2.0.20` | `:app:kotlinCompilerPluginClasspathDebug` (plugin serialization) |

## 5. Layout repo lokal + resolver

### 5.1 Layout

```
~/workspace/apk-catatan-keuangan/
├── PRODUCT.md / DESIGN.md / SCHEMA.md / TOOLCHAIN.md   # sudah ada sebelumnya, jangan dihapus
├── PIPELINE.md                                          # file ini
├── settings.gradle.kts                                  # HANYA repo lokal (maven-local), FAIL_ON_PROJECT_REPOS
├── build.gradle.kts                                     # root: task helloPipeline saja
├── gradle.properties                                    # daemon=false, -Xmx1g, workers=2, useAndroidX, in-process Kotlin
├── app/
│   ├── build.gradle.kts                                 # tahap 2 (plugin + semua dependensi §4)
│   ├── build.gradle.kts.stage1                          # salinan tahap 1 (arsip)
│   ├── build.gradle.kts.stage2-draft                    # draf tahap 2 (arsip)
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/id/catatan/keuangan/MainActivity.kt     # minimal: MaterialTheme + Text("Halo")
│       └── res/values/{strings.xml,themes.xml}
│       └── res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi}/ic_launcher.png  # PNG 96×96 #14532D
├── tools/
│   ├── run-gradle.sh          # SATU perintah build (lihat §2)
│   ├── GradleRunner.java      # runner Tooling API embedded
│   ├── fetch-deps.py          # resolver/pengunduh Maven (lihat §5.2)
│   ├── roots-stage1.json      # 13 root tahap 1 (arsip)
│   └── roots-stage2.json      # 30 root — daftar LENGKAP untuk app saat ini (tahap 1 + tahap 2)
└── maven-local/               # repo Maven lokal (struktur maven2 standar)
    ├── MANIFEST.json          # {roots, artifacts, files{sha1}} — untuk resume
    └── <group>/<artifact>/<version>/*.{aar,jar,pom,module}
```

### 5.2 `tools/fetch-deps.py` — cara kerja

```bash
python3 tools/fetch-deps.py --roots tools/roots-stage2.json
# resumable: POM/.module/berkas yang sudah ada & cocok sha1 dilewati (MANIFEST.json)
```

- Mengunduh via **curl** (Python stdlib + subprocess curl) dari Google Maven
  (`https://dl.google.com/dl/android/maven2` dulu) lalu Maven Central
  (`https://repo.maven.apache.org/maven2`). Verifikasi checksum `.sha1` bila ada.
- Menangani: rantai parent POM, `dependencyManagement` termasuk import BOM
  (Compose BOM!), substitusi properti `${...}`, relokasi, rentang versi
  (via `maven-metadata.xml`), exclusions, deduplikasi per `(g,a,v)` — tapi
  mengunduh **SEMUA versi** yang ditemui (Gradle memilih yang tertinggi saat
  konflik, jadi semua kandidat harus ada).
- **Gradle Module Metadata (`.module`):** diunduh untuk SEMUA artefak (paralel,
  16 worker, fase terpisah tiap ronde BFS — versi sekuensial terlalu lambat,
  ~3 detik/artefak) dan diparsing untuk: `dependencies`, `dependencyConstraints`
  (grup atomik AndroidX), berkas varian (jar classifier, mis.
  `kotlin-gradle-plugin-api-2.0.20-gradle85.jar` — Gradle 8.11 memilih varian
  `gradle85`; tanpa berkas ini konfigurasi `classpath` gagal), dan
  `available-at` (modul platform KMP, mis. kotlinx-serialization-json → `-android`).
- **Fixpoint penyelarasan BOM:** setelah closure POM, untuk setiap `(g,a)` yang
  dibutuhkan, unduh juga semua versi dari `dependencyManagement`/BOM di POM
  yang sudah dimuat. Diulang sampai fixpoint. Ini yang membuat mis.
  `material-icons-core` 1.6.0 (dari POM material3) naik ke 1.7.0 (via compose-bom).

### 5.3 Pelajaran/bug resolver yang sudah diperbaiki (jangan diulangi)

1. Properti `project.*` memakai `setdefault` → nilai parent menang (mis.
   `${project.version}` jadi `9` dari oss-parent, melahirkan koordinat hantu
   `netty-common:9`, `httpclient:18`, `guava:7`). Sekarang assignment langsung;
   `project.parent.*` ditimpa koordinat parent sebenarnya.
2. Bug load `MANIFEST.json`: seluruh dict `{roots,artifacts,files}` dimuat
   sebagai manifest berkas lalu tersarang saat tulis (list di dalam "files" →
   crash `total_bytes`). Sekarang hanya `.get("files", {})` dan disaring ke
   entri dict ber-`sha1`.
3. `resolve_range` KeyError `'cached'`: `list_versions` kini menggabung kedua
   repo saat repo_name `"cached"`.
4. Lookup classifier aapt2 memakai kunci `g:a:v` terhadap dict berkunci `g:a`
   → jar classifier tidak pernah ditambahkan. Sekarang kunci `g:a`.
5. Semantik exclusions: kode lama melewatkan seluruh dependensi bila ia membawa
   exclusion `*:*` — salah. Semantik Maven yang benar: exclusion berlaku untuk
   dependensi TRANSITIF di bawah edge itu, diwariskan sepanjang path (dilacak
   sebagai frozenset per entri antrean BFS). Bug ini pernah menghilangkan
   `kotlin-reflect` (dideklarasikan kotlin-compiler-embeddable dengan exclusion
   `*:*`).
6. **`.module` `dependencyConstraints` adalah persyaratan versi, bukan sekadar
   petunjuk.** Contoh nyata tahap 2: `appcompat:1.6.1` (via camera-view)
   mendeklarasikan `emoji2-views-helper:1.2.0` sebagai dependensi nyata,
   sementara `.module` `emoji2:1.3.0` (via compose-bom → ui-android:1.7.0)
   meng-constrain `emoji2-views-helper` ke 1.3.0. Gradle memilih 1.3.0 —
   sehingga repo yang hanya punya 1.2.0 membuat build gagal di
   `checkDebugAarMetadata`. Fixpoint resolver sudah menangani ini (constraint
   masuk `managed`), TETAPI hanya bila artefak pemilik constraint ada di
   closure (lihat butir 8).
7. **Peringatan `available-at` bukan error.** Modul platform KMP yang ditunjuk
   `available-at` tidak selalu diterbitkan upstream: `org.jetbrains.skiko:skiko-android:0.7.7`
   dan `skiko-js:0.7.7` 404 di kedua repo (skiko = renderer Compose Desktop;
   tidak relevan untuk Android). Sejak perbaikan ini, kegagalan POM yang
   hanya berasal dari `available-at` dicatat sebagai `PERINGATAN available-at`
   dan tidak menggagalkan fetch (exit tetap 0). Build tahap 2 membuktikan
   keduanya memang tidak dibutuhkan.
8. **Roots fetch HARUS daftar lengkap untuk `app/build.gradle.kts` saat ini.**
   `tools/roots-stage2.json` awalnya hanya berisi 15 root baru tahap 2; closure
   yang dihitung darinya tidak mencakup artefak tahap 1 (compose-bom,
   ui-android, emoji2:1.3.0), sehingga fixpoint tidak melihat constraint
   `.module` emoji2 dan `emoji2-views-helper:1.3.0` tidak pernah diunduh →
   build tahap 2 gagal (`checkDebugAarMetadata`). Perbaikan: gabung root
   tahap 1 + tahap 2 menjadi satu daftar 30 root di `roots-stage2.json`.
   **Aturan: setiap kali `app/build.gradle.kts` berubah, perbarui
   `roots-stage2.json` agar mencerminkan SELURUH dependensi aplikasi, lalu
   jalankan ulang fetch sebelum build.**
9. **Fan-out `available-at` KMP itu mahal tapi dibiarkan.** Penanganan
   `available-at` menarik POM untuk SEMUA varian platform (iOS/macOS/Linux/
   JS/WASM/tvOS/watchOS/mingw — mis. datastore, kotlinx-serialization/
   coroutines, atomicfu). Closure membengkak ke 1500+ POM dan repo ke ~1,1 GB.
   Keputusan sadar: biarkan selesai daripada memangkas hanya ke `-android`/
   `-jvm`. Optimasi masa depan: pangkas target `available-at` ke varian
   android/jvm saja (repo akan jauh lebih kecil), tapi itu belum diuji.
10. Pemetaan packaging `klib`: ekstensi `aar→.aar`, `klib→.klib`, selain itu
    `.jar` (artefak native KMP tadinya 404 sebagai `.jar`).
11. **Jebakan `themes.xml`:** parent `Theme.Material3.DayNight.NoActionBar` +
    `colorPrimary` adalah tema View milik `com.google.android.material:material`,
    BUKAN Compose material3 (AAR-nya stub 290 byte; isi asli ada di
    `material3-android`). Sekarang parent `android:Theme.Material.Light.NoActionBar`
    dengan `android:colorPrimary #14532D`, `android:windowBackground #FAF7F2`,
    lengkap dengan komentar penjelas di berkasnya.
12. **Dua kegagalan build tahap 2 yang diperbaiki dengan pola yang sama**
    (tambah root eksplisit §4.4 → fetch ulang → rebuild): `symbol-processing`
    untuk `kspPluginClasspath`, dan
    `kotlin-serialization-compiler-plugin-embeddable` untuk
    `kotlinCompilerPluginClasspathDebug`.

## 6. Apa yang GAGAL di jalur yang tidak terpilih / pendekatan yang tidak jalan

### 6.1 Jalur B (pipeline manual kotlinc/aapt2/d8) — TIDAK DICOBA

Jalur B tidak pernah dicoba karena Jalur A berhasil pada usaha pertama yang
sungguh-sungguh (setelah perbaikan runner embedded + resolver). Ini dicatat
jujur: **tidak ada bukti bahwa Jalur B bisa atau tidak bisa.** Yang sudah
terbukti sebelumnya (TOOLCHAIN.md §3) hanyalah pipeline manual untuk
hello-world **Java** (javac→aapt2→d8→zipalign→apksigner) — bukan untuk
Compose/Kotlin/Room/KSP. Bila Jalur A suatu hari tidak bisa dipakai, Jalur B
tetap merupakan fallback yang belum teruji, dan Room/KSP kemungkinan tidak
bisa dirajut manual (temuan yang dicatat di tugas, bukan keputusan).

### 6.2 Gradle CLI (`gradle --no-daemon` / `./gradlew`) — GAGAL (terbukti)

- `gradle --no-daemon` tetap men-fork single-use daemon → gagal:
  `Could not receive a message from the daemon`. Bahkan memanggil launcher
  jar langsung dengan `-Xmx1g` yang sama tetap men-fork.
- Penyebab: **semua koneksi TCP dari proses Java dicegat sandbox VM ini**
  (pesan `other_tcp Deny`; Gradle daemon berkomunikasi via soket loopback).
  `sdkmanager` juga gagal mengambil repo karena alasan yang sama.
- curl dan Python TIDAK terpengaruh — unduhan via curl berhasil. Karena itu
  pemisahan kerja: unduhan oleh curl/Python, build oleh Java tanpa jaringan.
- Solusi yang terbukti: Tooling API mode embedded (in-process, tanpa daemon,
  tanpa soket). Smoke test: `HELLO FROM GRADLE IN-PROCESS`, BUILD SUCCESSFUL
  dalam 57 detik.

### 6.4 Gerbang test — `testDebugUnitTest` via Gradle GAGAL deterministik; gerbang pengganti JUnit langsung DITETAPKAN (2026-12-06)

Percobaan `testDebugUnitTest` via runner embedded (in-process, tanpa daemon):

| Percobaan | Hasil |
|---|---|
| 1 & 2 (verifikasi independen, VERIFICATION.md §1a) | `BUILD FAILED` — worker JVM mati `NullPointerException: TestResultProcessor.completed … resultProcessor is null` (`SuiteTestClassProcessor.stop`), 0 test berjalan, 0 XML hasil |
| 3 (perbaikan 2026-12-06, log `/tmp/test-run-fix1.log`) | `BUILD FAILED` dalam 2m 50s — NPE yang sama pada `Gradle Test Executor 1/2/3`, walau sudah dipaksa `maxParallelForks = 1` + `forkEvery = 1` + `testLogging` di `app/build.gradle.kts` (satu worker, satu fork, tetap mati) |

Kompilasi test selalu sukses (`compileDebugUnitTestKotlin` BUILD SUCCESSFUL) —
worker mati SETELAH kompilasi, SEBELUM test jalan. Ini kegagalan infrastruktur
lingkungan (worker test Gradle = JVM terpisah yang berkomunikasi balik lewat
IPC loopback yang dicegat sandbox, konsisten dengan §6.2), bukan kegagalan
assertion. Upaya perbaikan yang sudah dicoba dan gagal: invocasi GradleRunner
terpisah yang baru (setiap percobaan memang invocasi baru), `maxParallelForks=1`,
`forkEvery=1`. Tidak ada konfigurasi worker lain yang dicoba — pola "mati
sebelum test jalan, deterministik 3x" menunjukkan IPC-nya sendiri yang
dicegat, bukan penjadwalannya.

**Keputusan (2026-12-06): eksekusi JUnit langsung adalah gerbang pengganti yang
sah.** Perintah persisnya (juga di DESIGN.md § pre-ship gate):

```bash
cd ~/workspace/apk-catatan-keuangan
./tools/run-gradle.sh compileDebugUnitTestKotlin   # kompilasi via Gradle (sukses)
./tools/run-unit-tests.sh                          # JUnitCore langsung, junit 4.13.2
```

`tools/run-unit-tests.sh` menjalankan `org.junit.runner.JUnitCore` terhadap
kelas hasil kompilasi Gradle yang sama (`app/build/tmp/kotlin-classes/debug` +
`debugUnitTest`) dengan classpath junit 4.13.2 + hamcrest-core 1.3 +
kotlin-stdlib 2.0.20 + kotlinx-serialization-json/core-jvm 1.7.3 dari
`maven-local/`. Hasil 2026-12-06: **OK (34 tests)** — MoneyTest 9/9,
ReceiptTest 8/8 (termasuk `parseReceiptLine_withQuantity` yang dulu gagal),
BackupTest 17/17 (8 lama + 9 baru untuk `validateRaw` yang diperluas).
Klaim "unit test lolos" hanya boleh didasarkan pada salah satu jalur di atas
yang benar-benar hijau dengan angka; `testDebugUnitTest` via Gradle belum
pernah hijau di VM ini.

### 6.5 Manifest — izin jaringan dari ML Kit dihapus (2026-12-06)

`INTERNET` + `ACCESS_NETWORK_STATE` tidak dideklarasikan aplikasi, tapi masuk
ke APK dari `com.google.android.datatransport:transport-backend-cct:2.3.3`
(transitif ML Kit), beserta service `TransportBackendDiscovery`. Karena aplikasi
offline total (tidak ada kode jaringan), `app/src/main/AndroidManifest.xml`
kini mendeklarasikan keduanya dengan `tools:node="remove"` (namespace
`xmlns:tools`). Dibuktikan pada APK final 2026-12-06 dengan
`aapt dump badging`: kedua izin HILANG dari daftar `uses-permission`
(hanya `CAMERA` + `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` yang tersisa).
Service `TransportBackendDiscovery` dari datatransport masih ikut ter-merge
(tidak ada izin yang menyertainya) — dicatat jujur, bukan disembunyikan.

Tidak ada upaya mengakali blokir sandbox: tidak mengganti nama biner java,
tidak `LD_PRELOAD`, tidak tunneling/proxy liar, tidak mengubah pengaturan apa
pun. Hanya cara sah: proses Java tanpa jaringan + unduhan via curl + berkas lokal.

## 7. Cara build ulang dari nol (untuk agen implementasi berikutnya)

Prasyarat: toolchain di `~/workspace/android-tooling/` sudah terinstal
(lihat TOOLCHAIN.md). Emulator tidak ada (`/dev/kvm` tidak ada) — jangan coba
emulator; verifikasi APK cukup dengan `aapt` + `apksigner` + inspeksi dex.

```bash
cd ~/workspace/apk-catatan-keuangan

# 1) (Bila dependensi berubah) perbarui tools/roots-stage2.json agar
#    mencerminkan SELURUH dependensi app/build.gradle.kts, lalu:
python3 tools/fetch-deps.py --roots tools/roots-stage2.json
#    Resumable; selesai bila log berakhir "SELESAI: ... gagal: 0 POM + 0 berkas"
#    dan exit 0. Peringatan "available-at" (skiko) boleh diabaikan.

# 2) Build (satu perintah):
./tools/run-gradle.sh clean assembleDebug
#    Selesai bila "BUILD SUCCESSFUL" dan APK muncul di:
#    app/build/outputs/apk/debug/app-debug.apk

# 3) Verifikasi (ganti JAVA_HOME sesuai env di §2):
export JAVA_HOME=/home/hatch/workspace/android-tooling/jdk17
export PATH=$JAVA_HOME/bin:/home/hatch/workspace/android-tooling/android-sdk/build-tools/34.0.0:$PATH
aapt dump badging app/build/outputs/apk/debug/app-debug.apk
apksigner verify --verbose app/build/outputs/apk/debug/app-debug.apk
sha256sum app/build/outputs/apk/debug/app-debug.apk
```

RAM ketat (7,7 GB total, ~417 MB tersedia saat idle): jangan naikkan heap di
atas `-Xmx1g` (atur via `GRADLE_RUNNER_XMX`, mis. `GRADLE_RUNNER_XMX=2g` hanya
bila RAM memungkinkan) dan biarkan `--max-workers=2`.

## 8. Keputusan yang dikunci untuk build berikutnya

- Jalur build: **Gradle embedded (Tooling API) + `--offline` + repo lokal**.
  Jangan kembali ke CLI `gradle`/`./gradlew` di VM ini.
- `settings.gradle.kts` HANYA menunjuk `maven-local` (`FAIL_ON_PROJECT_REPOS`).
- Semua versi di-pin di `tools/roots-stage2.json` + `app/build.gradle.kts`
  (§4). Jangan menaikkan versi tanpa menjalankan ulang fetch + build penuh.
- `app/build.gradle.kts` saat ini adalah versi tahap 2 (dependensi penuh
  dideklarasikan, belum dipakai kode). Versi tahap 1 tersimpan di
  `app/build.gradle.kts.stage1`.
- Aturan nama/istilah aplikasi (dari keputusan produk): istilah
  Masuk/Keluar/Sisa — jangan pernah PnL/ROI; format Rupiah bertitik
  (Rp 1.250.000); ikon/logo asli; offline-first; login email+kata sandi.
