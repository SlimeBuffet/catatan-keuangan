# UPGRADE-PREP — Persiapan Upgrade Versi APK "Catatan Keuangan"

**Tanggal persiapan awal:** 2026-12-07 (pengecekan 2026-12-06 ~18:00 UTC / 2026-12-07 ~01:00 WIB)
**Status:** dokumen historis dari audit 7 Desember 2026. Gunakan bagian
`Reassessment — 12 Desember 2026` di bawah sebagai koreksi untuk fakta yang
sudah berubah. Tabel keputusan dan bukti di bagian berikut tetap dipertahankan
sebagai rekaman alasan pada tanggal audit awal, bukan daftar versi terbaru hari ini.

Satu catatan kejujuran dari pekerjaan awal: `fetch-deps.py` berakhir **exit 1** —
bukan karena berkas artefak hilang, tetapi karena dua POM phantom
`kotlin-stdlib:unspecified`. **0 berkas jar/AAR gagal** pada audit awal.

**Yang tidak diubah dalam persiapan awal:** `app/build.gradle.kts`, `libs.versions.toml`,
kode sumber APK, konfigurasi detekt/ktlint, `tools/run-gradle.sh`.
Yang diubah saat itu: `tools/roots-stage2.json`, unduhan tooling/SDK dan laporan ini.

---

## Reassessment — 12 Desember 2026

Bagian ini mengoreksi kesimpulan awal yang sudah tidak berlaku. Fakta berikut
diperiksa kembali terhadap dokumentasi resmi Kotlin dan Android pada
12 Desember 2026.

### Koreksi fakta

1. **Kotlin 2.5.0 dapat dipasangkan dengan KSP 2.3.15.** Dokumentasi resmi
   Kotlin KSP quickstart sekarang menampilkan contoh persis pasangan
   Kotlin/KGP `2.5.0` + `com.google.devtools.ksp` `2.3.15`. Pernyataan
   bagian historis yang menyebut tidak ada KSP 2.4.x/2.5.x sehingga Kotlin
   2.5.0 tidak bisa digunakan adalah keliru. Lihat
   [KSP quickstart](https://kotlinlang.org/docs/ksp-quickstart.html).

2. **Batas kompatibilitas Kotlin/KGP sudah berubah.** Tabel kompatibilitas
   resmi JetBrains menyatakan KGP 2.5.0 fully supported dengan Gradle
   `8.14–9.8.1` dan AGP `8.8.2–9.4.1`. KGP 2.3.20–2.3.21 tercatat
   fully supported hanya sampai Gradle 9.3.0 dan AGP 9.0.0.
   Project saat ini memakai Kotlin 2.3.21 + Gradle 9.9.3 + AGP 9.5.3;
   walau CI project lulus, kombinasi tersebut berada di luar rentang
   fully-supported pada tabel JetBrains. Keberhasilan CI proyek adalah bukti
   empiris untuk source yang diuji, bukan pengganti matriks dukungan upstream.
   Lihat [Kotlin Gradle compatibility](https://kotlinlang.org/docs/gradle-configure-project.html).

3. **Android 17 SDK/API 37 kini tersedia sebagai preview.** Dokumentasi Android
   menyebut AGP minimal 8.9.0-rc01 untuk mengakses API 37 dan
   `compileSdk = 37`. Android menyarankan mengubah `targetSdk = 37` hanya
   setelah siap mengadopsi perubahan perilaku runtime Android 17. Karena itu,
   `compileSdk` dan `targetSdk` tidak boleh diperlakukan sebagai satu
   keputusan. Lihat [Android 17 SDK setup](https://developer.android.com/about/versions/17/setup-sdk).

4. **Compose BOM 2026.12.00 sudah tercantum sebagai stable/latest pada dokumentasi
   Compose saat audit ini.** BOM mengatur satu set versi Compose yang saling
   cocok; menaikkan BOM tidak boleh dilakukan terpisah dari pemeriksaan
   `minCompileSdk` pada AAR yang terpilih, AGP, SDK platform dan seluruh
   dependency terkait. Lihat [Compose BOM](https://developer.android.com/develop/ui/compose/bom).

### Baseline aktif dan kandidat validasi

- **Baseline aktif tetap tidak berubah:** Kotlin/KGP 2.3.21, KSP 2.3.15,
  AGP 9.5.3, Gradle 9.9.3, `compileSdk=36`, `targetSdk=36`, Compose BOM
  2026.06.01. Inilah konfigurasi yang saat ini telah dibangun dan diuji oleh
  CI pada branch ini.
- **Kandidat eksperimen untuk matrix teruji upstream:** Kotlin/KGP 2.5.0,
  KSP 2.3.15, AGP 9.4.1, Gradle 9.8.1, dan `compileSdk=37`; pertahankan
  `targetSdk=36` dahulu sampai perubahan perilaku Android 17 diuji pada
  perangkat. Dokumentasi AGP 9.4 menunjukkan API level maksimum 37 dan
  minimum Gradle 9.6.0; versi ini berada dalam rentang KGP 2.5.0 yang
  didukung JetBrains.
- Kandidat tersebut **belum diuji pada repository ini**. Jangan mengganti
  versi aktif hanya untuk menghilangkan lint warning. Buat trial terpisah,
  pastikan SDK Platform 37 dan Build Tools 37.x tersedia di runner,
  resolve semua dependency dari repository yang dipakai CI, lalu jalankan
  unit test, Room schema parity, APK build, lint, screenshot tests dan uji
  fisik sebelum memutuskan migrasi.
- Jangan menaikkan `targetSdk` ke 37 hanya karena `compileSdk=37` tersedia.
  Target SDK memicu opt-in perilaku runtime baru dan memerlukan pengujian
  tersendiri.

**Kesimpulan revisi:** audit 7 Desember tetap berguna sebagai catatan historis,
tetapi bukan lagi otoritas untuk versi terkini. Versi aktif dipertahankan
sampai kandidat toolchain baru benar-benar lulus validasi project secara
terpisah.

---

## 1. Keputusan final (lama → baru)

| Komponen | Lama | Baru (final) | Alasan / bukti |
|---|---|---|---|
| Kotlin (KGP) | 2.0.20 | **2.3.21** | KSP hanya ada sampai lini 2.3.x (lihat §2.1). 2.3.21 = patch terakhir lini 2.3.x yang stabil. Kotlin 2.5.0 & 2.4.21 TIDAK BISA dipakai proyek ini karena tidak ada KSP pendampingnya. |
| KSP | 2.0.20-1.0.24 | **2.3.15** | Rilis KSP terbaru yang ada (2026-12-03). Lini 2.4.x/2.5.x TIDAK ADA. |
| AGP | 8.5.2 | **9.5.3** | Current Release per developer.android.com (diperbarui 2026-12-03). |
| Gradle | 8.11.1 | **9.9.3** | Memenuhi syarat AGP 9.5.3 (≥ 9.6.0) + lantai keamanan CVE-2026-22865 (≥ 9.3.0). |
| JDK | 17.0.21.1 (Temurin) | **17 (tetap)** | AGP 9.5: min & default 17; Kotlin 2.3.x: compiler wajib JDK 17. |
| compileSdk | 35 | **36** | Target governance; platform android-36 berhasil diunduh (lihat §4). |
| targetSdk | 35 | **36** | Wajib Play Store sejak 31 Agu 2026 (perpanjangan 1 Nov 2026 berakhir). |
| minSdk | 26 | **26 (tetap)** | Governance default 24; app sudah 26 — tidak ada alasan menurunkan. Semua library baru minSdk ≤ 26 (diperiksa via AAR). |
| Build Tools | 35.0.0 | **36.0.0** | AGP 9.5: min & default 36.0.0. Berhasil diunduh (lihat §4). |
| Compose BOM | 2024.09.00 | **2026.06.01** | BOM 2026.12.00 TIDAK BISA dipakai: ui 1.13.1 & material3 1.5.0 `minCompileSdk=37`, sedangkan platform android-37 TIDAK TERSEDIA untuk diunduh (lihat §2.2). BOM 2026.06.01 adalah BOM terbaru yang seluruh isinya `minCompileSdk ≤ 36` (ui 1.11.4 = 35, material3 1.4.0 = 35). |
| Compose Compiler plugin | 2.0.20 | **2.3.21** | = versi Kotlin (aturan sejak Kotlin 2.0). Artefak `kotlin-compose-compiler-plugin-embeddable:2.3.21` terverifikasi ada (HTTP 200). |
| Room | 2.6.1 | **2.8.5** | Latest stable (9 Sep 2026). `room-runtime-android:2.8.5` `minCompileSdk=34`. Compiler-nya mendeklarasikan kotlin-stdlib 2.2.0 → kompatibel dengan Kotlin 2.3.21. |
| Navigation Compose | 2.7.7 | **2.9.8** | Latest 2.9.x; `navigation-compose-android:2.9.8` `minCompileSdk=35`. (2.10.x sudah `minCompileSdk=37`.) |
| Lifecycle runtime-compose | 2.8.7 | **2.10.0** | Latest 2.10.x; `minCompileSdk=35`. (2.11.x sudah `minCompileSdk=37`.) |
| Lifecycle viewmodel-compose | 2.8.7 | **2.10.0** | Sama seperti runtime-compose; `minCompileSdk=35`. |
| Activity Compose | 1.9.2 | **1.13.0** | Latest stable; `activity-compose:1.13.0` `minCompileSdk=36`. |
| Core KTX | 1.13.1 | **1.18.0** | Latest 1.18.x; `minCompileSdk=36`. (1.19.x sudah `minCompileSdk=37`.) |
| kotlinx-serialization-json | 1.7.3 | **1.11.0** | 1.11.0 dibangun di atas Kotlin 2.3.20 (POM: kotlin-stdlib 2.3.20) → selaras stdlib 2.3.21. 1.12.0/1.13.0 dibangun di atas Kotlin 2.4.10 → akan menarik stdlib 2.4.10, lebih baru dari compiler 2.3.21 (skew — dihindari). |
| ML Kit text-recognition | 16.0.1 | **16.0.1 (tetap)** | Sudah latest stable (metadata Google Maven: latest = release = 16.0.1). |
| CameraX core/camera2/lifecycle/view | 1.3.4 | **1.7.0** | Latest stable; keempat AAR `minCompileSdk=36`. |
| DataStore Preferences | 1.1.1 | **1.3.0** | Latest stable; `datastore-preferences-android:1.3.0` `minCompileSdk=34`. |
| Material Icons Extended | 1.7.0 | **1.7.8** | Versi yang dipetakan BOM 2026.06.01; `minCompileSdk=34`. |
| JUnit (test) | 4.13.2 | **4.13.2 (tetap)** | Tidak ada alasan mengubah; bukan bagian roots. |

### Yang TIDAK jadi naik (jujur — bukan kegagalan, tapi batas yang terbukti)

- **Kotlin 2.5.0 / 2.4.21 + KSP 2.5.x/2.4.x** — TIDAK ADA. Governance v1.0 §6
  mengasumsikan fallback "Kotlin 2.4.21 + KSP lini 2.4.x"; asumsi itu SALAH:
  KSP tidak pernah merilis lini 2.4.x (lihat §2.1).
- **Compose BOM 2026.12.00 (dan 2026.11.01, 2026.09.00, 2026.08.00)** —
  semuanya butuh `compileSdk 37`; platform android-37 tidak tersedia di repo
  SDK publik (lihat §2.2). Bahkan BOM 2026.09.00 pun sudah `minCompileSdk=37`
  (ui-android 1.12.1).
- **Navigation 2.10.x, Lifecycle 2.11.x, core-ktx 1.19.x, ui 1.12.x/1.13.x** —
  semuanya `minCompileSdk=37`; ditahan di versi terakhir yang `≤ 36` (tabel di atas).
- **kotlinx-serialization-json 1.12.0/1.13.0** — dibangun di atas Kotlin 2.4.10;
  ditahan di 1.11.0 agar stdlib tetap selaras 2.3.x.

---

## 2. Bukti verifikasi (URL + tanggal — dicek 2026-12-06 ~18:00 UTC)

### 2.1 KSP — penentu Kotlin (DICEK TIGA SUMBER, SEMUA SEPAKAT)

- GitHub API `api.github.com/repos/google/ksp/releases?per_page=10`:
  rilis terbaru **`2.3.15` (2026-12-03)**; 10 rilis terakhir semuanya lini 2.3.x
  (2.3.15 → 2.3.6). Tidak ada rilis 2.4.x/2.5.x.
- Maven Central `repo1.maven.org/maven2/com/google/devtools/ksp/symbol-processing-api/maven-metadata.xml`:
  `<latest>2.3.15</latest>`, daftar versi berhenti di 2.3.15. Sama untuk
  `symbol-processing`.
- Gradle Plugin Portal (ikuti redirect `-L`)
  `plugins.gradle.org/m2/com/google/devtools/ksp/com.google.devtools.ksp.gradle.plugin/maven-metadata.xml`:
  `<latest>2.3.15</latest>`; daftar versi berhenti di `2.3.15` (sebelumnya `2.2.21-2.0.5`).
- Probe langsung 404: `symbol-processing/2.4.0-1.0.28` → HTTP 404.
- Release notes KSP 2.3.15: mensyaratkan Gradle `8.13+` dan Kotlin Gradle Plugin
  `2.2.10+` → Kotlin 2.3.21 + Gradle 9.9.3 memenuhi syarat.
- **Keputusan:** Kotlin **2.3.21** (patch stabil terakhir lini 2.3.x, per
  `kotlin-stdlib/maven-metadata.xml`) + KSP **2.3.15**.

### 2.2 Compose BOM 2026.12.00 vs compileSdk 36 — KONFLIK TERBUKTI

- BOM page resmi `developer.android.com/develop/ui/compose/bom` (dibaca 2026-12-06):
  "Always use the latest Compose BOM version: **2026.12.00**" (stabil).
- POM BOM 2026.12.00: `material3 1.5.0`, `ui-android 1.13.1`,
  `material-icons-extended 1.7.8`.
- `aar-metadata.properties` dari AAR yang diunduh langsung (bukti keras, bukan
  klaim docs):
  - `material3-android:1.5.0` → `minCompileSdk=37`
  - `ui-android:1.13.1` → `minCompileSdk=37`
  - `navigation-compose-android:2.10.2` → `minCompileSdk=37`
  - `lifecycle-runtime-compose-android:2.11.1` → `minCompileSdk=37`
  - `core-ktx:1.19.1` → `minCompileSdk=37`
  - Pembanding (masih ≤ 36): `ui-android:1.11.4` → 35; `material3-android:1.4.0` → 35;
    `ui-android:1.12.1` → 37 (jadi batasnya antara BOM 2026.06.01 dan 2026.08.00).
- AGP menolak build bila `minCompileSdk` library > `compileSdk` app
  (`checkDebugAarMetadata`) — jadi BOM 2026.12.00 + compileSdk 36 PASTI gagal build.
- **Platform android-37 TIDAK TERSEDIA:**
  `dl.google.com/android/repository/repository2-1.xml` (diunduh 2026-12-06, 389.399 byte)
  hanya berisi api-level sampai **36** (platform `36-ext19`, `platform-36-ext19_r01.zip`);
  tidak ada satu pun entri api-level 37. Probe langsung 404:
  `platform-37_r01.zip`, `platform-37-ext1_r01.zip`, `platform-37_r02.zip`.
- **Keputusan:** compileSdk **36** + BOM **2026.06.01** (ui 1.11.4, material3 1.4.0).
  Opsi compileSdk 37 + BOM 2026.12.00 DITOLAK untuk saat ini — bukan karena
  governance melarang, tapi karena platform-37 tidak bisa diunduh dari mana pun
  yang publik. Bila suatu hari platform-37 muncul di repo SDK, BOM bisa naik ke
  2026.12.00 + Navigation 2.10.2 + Lifecycle 2.11.1 + core-ktx 1.19.1 sekaligus.

### 2.3 AGP 9.5.3 ↔ Gradle 9.9.3 ↔ JDK 17 ↔ Build Tools 36.0.0

- `developer.android.com/build/releases/agp-9-5-0-release-notes` (dibaca 2026-12-06):
  AGP 9.5 → API maks 37; Gradle **min 9.6.0** (default 9.6.0); SDK Build Tools
  **36.0.0** (min & default); JDK **17** (min & default). Gradle 9.9.3 ≥ 9.6.0 ✓.
- AGP 9.5.3 terverifikasi ada: `com/android/tools/build/gradle/maven-metadata.xml`
  (Google Maven) berisi `9.5.3`; `aapt2` untuk AGP 9.5.3 = **`9.5.3-16666295`**.
- Gradle 9.9.3: `services.gradle.org/distributions/gradle-9.9.3-bin.zip` HTTP 200
  (ikuti redirect), ukuran 134.970.743 byte, SHA-256 resmi
  `4f2135b741f272acc88c168a52202a0a63fceee0cd61ee753da79694cd2b1e4b`.
- CVE-2026-22865 (CVSS 8.6): diperbaiki di Gradle 9.3.0 / 8.14.4 → Gradle 9.9.3
  memenuhi lantai keamanan governance (≥ 9.3.0).

### 2.4 Kotlin 2.3.21 ↔ AGP 9.5.3 / Gradle 9.9.3 — PERINGATAN JUJUR

- Dokumen resmi JetBrains `kotlinlang.org/docs/gradle-configure-project.html`
  (tabel kompatibilitas KGP, dibaca 2026-12-06):
  - KGP **2.3.20–2.3.21**: Gradle **7.6.3–9.3.0**, AGP **8.2.2–9.0.0** (teruji penuh).
  - KGP **2.5.0**: Gradle 8.14–9.8.1, AGP 8.8.2–9.4.1.
  - KGP **2.4.20–2.4.21**: Gradle 7.6.3–9.7.0, AGP 8.5.2–9.3.1.
- **Artinya: TIDAK ADA versi Kotlin yang teruji penuh dengan AGP 9.5.3 +
  Gradle 9.9.3** — bahkan Kotlin 2.5.0 pun mentok di AGP 9.4.1 / Gradle 9.8.1
  dalam tabel JetBrains. Ini bukan penolakan, tapi batas teruji: dokumen Kotlin
  sendiri menyatakan kombinasi yang lebih baru "often work" (sering jalan) tapi
  "might encounter deprecation warnings or some new features might not work".
- **Implikasi untuk build agent:** kombinasi Kotlin 2.3.21 + AGP 9.5.3 +
  Gradle 9.9.3 adalah yang terbaik yang tersedia (KSP memaksa Kotlin 2.3.x;
  governance memaksa AGP 9.5.3/Gradle 9.9.3), tapi BUKAN kombinasi yang pernah
  diuji JetBrains. Bila build gagal di plugin Kotlin/AGP (bukan di dependensi),
  fallback yang sepenuhnya teruji adalah **AGP 9.0.0 + Gradle 9.3.0**
  (Gradle 9.3.0 masih memenuhi lantai CVE ≥ 9.3.0) dengan Kotlin 2.3.21 +
  KSP 2.3.15 yang sama. Fallback ini BELUM diunduh — minta bila dibutuhkan.
- Artefak Kotlin 2.3.21 terverifikasi ada (HTTP 200 di Maven Central):
  `kotlin-stdlib`, `kotlin-reflect`, `kotlin-script-runtime`,
  `kotlin-build-tools-impl`, `kotlin-compose-compiler-plugin-embeddable`,
  `kotlin-serialization-compiler-plugin-embeddable`, `kotlin-gradle-plugin`,
  keempat plugin marker (`kotlin-android`, `plugin.compose`,
  `plugin.serialization` 2.3.21 + `ksp` 2.3.15).

### 2.5 Library lain (metadata resmi, dicek 2026-12-06 ~18:00 UTC)

- Room latest stable **2.8.5** (Google Maven metadata; release notes
  `developer.android.com/jetpack/androidx/releases/room`: "Latest Update …
  September 09, 2026 — 2.8.5"). POM `room-compiler:2.8.5` mendeklarasikan
  kotlin-stdlib 2.2.0 → OK dengan Kotlin 2.3.21.
- ML Kit `text-recognition`: latest = release = **16.0.1** (tetap).
- CameraX latest stable **1.7.0** (core/camera2/lifecycle/view).
- Activity Compose latest stable **1.13.0**; Lifecycle latest stabil 2.11.1
  (tapi minCompileSdk 37 → pakai 2.10.0); Navigation latest **2.10.2**
  (tapi minCompileSdk 37 → pakai 2.9.8); DataStore latest **1.3.0**;
  core-ktx latest 1.19.1 (tapi minCompileSdk 37 → pakai 1.18.0);
  kotlinx-serialization-json latest **1.13.0** (tapi stdlib 2.4.10 → pakai 1.11.0).
- Semua angka `minCompileSdk` di atas berasal dari `aar-metadata.properties`
  AAR yang diunduh langsung, bukan dari klaim halaman web.

---

## 3. Status unduhan dependensi (fetch-deps.py)

**Perintah:** `python3 tools/fetch-deps.py --roots tools/roots-stage2.json`
(dijalankan 2026-12-06 ~18:11 UTC; sempat terputus oleh restart layanan VM
~18:20 UTC, lalu dilanjutkan ulang/resume sampai selesai ~19:12 UTC —
skrip ini resumable via `maven-local/MANIFEST.json`).

**Hasil akhir (dari log `~/workspace/android-tooling/downloads/fetch-upgrade-20261207.log`):**

```
[fetch-deps] closure: 3724 artefak unik (POM terunduh), gagal: 2, peringatan available-at: 2
[fetch-deps] berkas artefak: 6984 dibutuhkan, 4874 perlu diunduh, 2110 sudah ada (manifest cocok)
[fetch-deps] SELESAI: 3724 artefak, 8371 berkas, 3656.9 MB, gagal: 2 POM + 0 berkas, peringatan berkas varian: 0
```

- **Repo lokal sesudah fetch:** 3.724 artefak, 8.371 berkas, 3,5 GB
  (sebelumnya 1.560 artefak, 2.592 berkas, 1,2 GB).
- **Gagal 0 berkas** — semua jar/AAR/.module yang dibutuhkan berhasil diunduh.
- **Exit code = 1** (BUKAN 0) — semata-mata karena 2 POM "gagal" di bawah ini.
  Kriteria tugas "exit 0, gagal 0" TIDAK tercapai, dan TIDAK BISA dicapai dengan
  menjalankan ulang: kedua koordinat itu tidak akan pernah ada (bukti di bawah).
- **2 POM gagal — keduanya PHANTOM, bukan artefak nyata:**
  - `org.jetbrains.kotlin:kotlin-stdlib:unspecified`
  - `org.jetbrains.kotlin:kotlin-stdlib-common:unspecified`
  - Penyebab: POM-POM Compose yang dipublikasikan Gradle (mis.
    `androidx.compose.foundation:foundation-jvmstubs:1.8.1`,
    `material-ripple-jvmstubs:1.8.1`) mendeklarasikan dependensi dengan
    `<version>unspecified</version>` — artinya "versinya diatur platform/BOM
    saat resolve", bukan versi literal. Resolver `fetch-deps.py` menganggap
    "unspecified" sebagai versi dan mencoba mengunduhnya → 404 di KEDUA repo
    (dibuktikan langsung via curl: Central 404, Google Maven 404).
  - "unspecified" bukan versi yang pernah diterbitkan di repo mana pun; tidak
    ada "versi lama" yang bisa dipertahankan untuk koordinat ini, dan
    menjalankannya ulang tidak akan mengubah hasil.
  - Dampak build: TIDAK ADA yang hilang — Gradle sendiri me-resolve dependensi
    "unspecified" lewat BOM (`compose-bom` meng-constrain `kotlin-stdlib`),
    dan `kotlin-stdlib:2.3.21` sudah ada di repo lokal. Build agent yang akan
    membuktikan lewat `./tools/run-gradle.sh` (bila Gradle gagal di titik ini,
    itu bug resolver yang harus diperbaiki di `fetch-deps.py`, bukan kekurangan
    artefak).
- **2 peringatan available-at (boleh diabaikan, sesuai PIPELINE.md §5.3.7):**
  `org.jetbrains.skiko:skiko-android:0.7.7` dan `skiko-js:0.7.7` — 404 di kedua
  repo, sama seperti tahap 2 dulu; keduanya tidak relevan untuk Android.
- **Catatan `symbol-processing:2.3.15`:** POM-nya `<packaging>pom</packaging>`
  (tidak ada jar — 404 di Central untuk jar DAN .module). Ini BUKAN kegagalan:
  di lini KSP 2.3.x artefak ini menjadi agregator POM saja; kode aslinya ada di
  `symbol-processing-api:2.3.15` + `symbol-processing-common-deps:2.3.15` —
  keduanya sudah terverifikasi ada sebagai jar di repo lokal. Root eksplisit
  `symbol-processing:2.3.15` di `roots-stage2.json` tetap dipertahankan (POM-nya
  terunduh; tidak merugikan).
- **Verifikasi spot-check jar/AAR baru (semua ADA):** `kotlin-stdlib:2.3.21`,
  `gradle:9.5.3`, `aapt2:9.5.3-16666295-linux.jar`, `room-compiler:2.8.5`,
  `kotlin-compose-compiler-plugin-embeddable:2.3.21`,
  `kotlin-serialization-compiler-plugin-embeddable:2.3.21`,
  `kotlin-build-tools-impl:2.3.21`, `kotlin-reflect:2.3.21`,
  `camera-core/camera-view:1.7.0`, `navigation-compose-android:2.9.8`,
  `lifecycle-runtime-compose-android:2.10.0`, `activity-compose:1.13.0`,
  `core-ktx:1.18.0`, `material3-android:1.4.0`, `ui-android:1.11.4`,
  `datastore-preferences-android:1.3.0`, `text-recognition:16.0.1`.
- **Keamanan revert:** semua artefak LAMA masih ada di repo lokal
  (`kotlin-stdlib:2.0.20`, `gradle:8.5.2`, `compose-bom:2024.09.00`,
  `room-runtime:2.6.1`, dst.) — bila build agent memutuskan revert, cukup
  kembalikan `app/build.gradle.kts` + `roots-stage2.json` ke versi lama dan
  fetch ulang (tidak ada yang terhapus).

## 4. Status SDK lokal + Gradle 9.9.3

| Item | Status | Bukti |
|---|---|---|
| Gradle 9.9.3 | ✅ TERUNDUH + TERINSTAL + TERVERIFIKASI | `~/workspace/android-tooling/downloads/gradle-9.9.3-bin.zip` (134.970.743 byte); SHA-256 cocok dengan resmi `4f2135b7…b1e4b` (`sha256sum -c` → OK); diekstrak ke `~/workspace/android-tooling/gradle-9.9.3/` (147 MB); `gradle-9.9.3/bin/gradle --version` → "Welcome to Gradle 9.9.3!" (exit 0). Wiring: `GRADLE_HOME=/home/hatch/workspace/android-tooling/gradle-9.9.3 ./tools/run-gradle.sh …` — `run-gradle.sh` TIDAK diubah. |
| Platform android-36 | ✅ TERUNDUH + TERINSTAL | `platform-36-ext19_r01.zip` (66.057.671 byte, SHA-256 `55bd3620…b90ff`) dari `dl.google.com/android/repository/`; diinstal ke `~/workspace/android-tooling/android-sdk/platforms/android-36/` (135 MB); `source.properties`: `AndroidVersion.ApiLevel=36`, `ExtensionLevel=19`, `Pkg.Revision=1`. Catatan: nama direktori di dalam zip adalah `android-36-ext19` — sudah diganti namanya menjadi `android-36` saat instalasi (cara yang sama dengan instalasi platform-35 sebelumnya). |
| Build-tools 36.0.0 | ✅ TERUNDUH + TERINSTAL + TERVERIFIKASI | `build-tools_r36_linux.zip` (63.737.259 byte, SHA-256 `5d9ac77f…8250b`); diinstal ke `~/workspace/android-tooling/android-sdk/build-tools/36.0.0/`; `source.properties`: `Pkg.Revision=36.0.0`; `build-tools/36.0.0/aapt2 version` → "Android Asset Packaging Tool (aapt) 2.20-13193326". Catatan: nama direktori di dalam zip adalah `android-16` — sudah diganti namanya menjadi `36.0.0` saat instalasi. |
| Platform android-37 | ❌ TIDAK TERSEDIA (blocker untuk BOM 2026.12.00) | Tidak ada di `repository2-1.xml` (api-level maks 36); probe langsung `platform-37_r01.zip` / `platform-37-ext1_r01.zip` / `platform-37_r02.zip` → semua 404. Ini alasan BOM ditahan di 2026.06.01 (lihat §2.2). |
| JDK 17 | ✅ TETAP (tidak perlu diubah) | Temurin 17.0.21.1 di `~/workspace/android-tooling/jdk17` — sudah memenuhi AGP 9.5 (min & default 17) dan Kotlin 2.3.x. |

**Catatan instalasi:** ekstraksi platform-36 sempat gagal karena `/tmp`
(tmpfs 512 MB, sisa 118 MB) penuh saat unzip — JANGAN mengekstrak SDK ke
`/tmp`. Instalasi yang berhasil mengekstrak langsung ke direktori SDK
(`~/workspace/android-tooling/android-sdk/...`, 142 GB tersedia).

---

## 5. Instruksi persis untuk build agent

### 5.1 File yang harus diubah (dan ke versi apa)

1. **`app/build.gradle.kts`** — ganti blok `plugins` + `android` + `dependencies`
   ke versi tabel §1:
   - Plugin: `com.android.application` **9.5.3**; `org.jetbrains.kotlin.android`
     **2.3.21**; `org.jetbrains.kotlin.plugin.compose` **2.3.21**;
     `org.jetbrains.kotlin.plugin.serialization` **2.3.21**;
     `com.google.devtools.ksp` **2.3.15**.
   - `compileSdk = 36`, `buildToolsVersion = "36.0.0"`, `targetSdk = 36`,
     `minSdk = 26` (tetap).
   - Dependensi: `compose-bom:2026.06.01`; `activity-compose:1.13.0`;
     `core-ktx:1.18.0`; `room-runtime/room-ktx/room-compiler:2.8.5`;
     `navigation-compose:2.9.8`; `lifecycle-runtime-compose` +
     `lifecycle-viewmodel-compose:2.10.0`;
     `kotlinx-serialization-json:1.11.0`; `text-recognition:16.0.1` (tetap);
     `camera-*:1.7.0`; `datastore-preferences:1.3.0`;
     `material-icons-extended:1.7.8`.
2. **`gradle/libs.versions.toml`** (BARU — buat sesuai governance §2, tapi dengan
   angka tabel §1 di atas, BUKAN angka governance v1.0 yang sudah terbukti salah
   untuk proyek ini: kotlin `2.3.21`, ksp `2.3.15`, composeBom `2026.06.01`,
   room `2.8.5`). `app/build.gradle.kts` boleh tetap memakai versi literal
   untuk build pertama (seperti sekarang) — katalog adalah kerapian, bukan
   prasyarat build; jangan biarkan katalog memblokir build pertama.
3. **JANGAN ubah:** konfigurasi detekt/ktlint (milik agent adopsi lain),
   `tools/run-gradle.sh`, kode sumber aplikasi, `AndroidManifest.xml`,
   `debug.keystore` / `release.keystore`, `versionCode`/`versionName`
   (kecuali instruksi versi dari parent agent).

### 5.2 Gradle 9.9.3 — lokasi + wiring (JANGAN ubah run-gradle.sh)

- Distribusi diunduh ke `~/workspace/android-tooling/gradle-9.9.3/`
  (ekstrak dari `~/workspace/android-tooling/downloads/gradle-9.9.3-bin.zip`).
- Jalankan build dengan override env (tanpa mengubah file):
  `GRADLE_HOME=/home/hatch/workspace/android-tooling/gradle-9.9.3 ./tools/run-gradle.sh clean assembleDebug`
  (`run-gradle.sh` sudah membaca `GRADLE_HOME` dari env; default-nya tetap
  `…/android-tooling/gradle` = 8.11.1).
- Bila build dengan 9.9.3 gagal di Tooling API / plugin Kotlin, fallback:
  tetap pakai Gradle 8.11.1 untuk build pertama dengan AGP/Kotlin baru? TIDAK —
  AGP 9.5.3 butuh Gradle ≥ 9.6.0, jadi 8.11.1 tidak bisa. Fallback yang benar
  adalah AGP 9.0.0 + Gradle 9.3.0 (lihat §2.4) — unduhan belum disiapkan,
  minta ke parent agent bila dibutuhkan.
- Verifikasi Gradle terinstal: `gradle-9.9.3/bin/gradle --version`
  (CLI hanya untuk cek versi — build tetap lewat `run-gradle.sh` embedded,
  karena CLI Gradle men-fork daemon yang gagal di sandbox ini).

### 5.3 SDK 36 — lokasi

- `~/workspace/android-tooling/android-sdk/platforms/android-36/`
  (dari `platform-36-ext19_r01.zip`)
- `~/workspace/android-tooling/android-sdk/build-tools/36.0.0/`
  (dari `build-tools_r36_linux.zip`)
- Cek sebelum build: `ls platforms/` harus memuat `android-36`;
  `build-tools/36.0.0/aapt2` harus bisa dieksekusi.

### 5.4 Urutan build yang disarankan

1. `python3 tools/fetch-deps.py --roots tools/roots-stage2.json` — SUDAH dijalankan
   saat persiapan (hasil: 3.724 artefak, 0 berkas gagal; exit 1 hanya karena
   2 POM phantom `*:unspecified`, lihat §3). Ulangi bila `roots-stage2.json`
   berubah; hasil yang sama (2 phantom) akan terulang — itu BUKAN alasan
   menahan build. Uji yang menentukan adalah langkah 3 (build Gradle).
2. Ubah `app/build.gradle.kts` ke §5.1 (satu kali, semua versi sekaligus).
3. `GRADLE_HOME=…/gradle-9.9.3 ./tools/run-gradle.sh clean assembleDebug`
4. Verifikasi seperti biasa: `aapt dump badging`, `apksigner verify --verbose`,
   `sha256sum`, lalu `./tools/run-unit-tests.sh` (gerbang JUnit langsung —
   `testDebugUnitTest` via Gradle tetap gagal deterministik di VM ini, lihat
   PIPELINE.md §6.4).
5. Bila gagal: baca log dulu; kegagalan yang mungkin (sudah diantisipasi):
   - KSP/Room dengan Kotlin 2.3.21 → cek `kspDebugKotlin` (KSP 2.3.15 butuh
     KGP ≥ 2.2.10 ✓).
   - KGP 2.3.21 di luar rentang teruji AGP 9.5.3/Gradle 9.9.3 → fallback
     AGP 9.0.0 + Gradle 9.3.0 (§2.4).
   - Artefak `*.module` / varian `-android` yang hilang → tambah root eksplisit
     di `roots-stage2.json` (pola PIPELINE.md §5.3 butir 8/12) lalu fetch ulang.

### 5.5 Yang TIDAK boleh diubah / dilakukan build agent dari hasil persiapan ini

- Jangan menaikkan ke Kotlin 2.5.0/2.4.21 atau BOM 2026.12.00 tanpa BUKTI BARU
  (KSP 2.4.x/2.5.x terbit, atau platform android-37 tersedia di repo SDK).
  Kedua hal itu sudah dicek dan TIDAK ADA pada 2026-12-07.
- Jangan menurunkan `targetSdk`/`compileSdk` untuk menghindari pekerjaan migrasi.
- Jangan menjalankan `gradle`/`gradlew` CLI untuk build (daemon gagal di sandbox).
- Jangan menyentuh konfigurasi detekt/ktlint.

---

## 6. Koreksi terhadap governance v1.0 (untuk revisi dokumen departemen)

1. **§1/§6 salah soal KSP:** tidak ada KSP lini 2.4.x — fallback "Kotlin 2.4.21 +
   KSP 2.4.x" tidak bisa dieksekusi. KSP terakhir adalah 2.3.15; proyek berkode
   KSP (Room/Hilt) mentok di Kotlin 2.3.x sampai Google merilis KSP baru.
2. **§1/§2 salah soal BOM:** BOM 2026.12.00 mensyaratkan compileSdk 37
   (minCompileSdk=37 di AAR), sementara §1 menetapkan compileSdk 36 TANPA
   mencatat bahwa platform android-37 belum tersedia di repo SDK publik.
   Governance perlu satu baris: "BOM ≥ 2026.08.00 butuh compileSdk 37;
   platform-37 belum tersedia (dicek 2026-12-07) — proyek compileSdk 36
   memakai BOM ≤ 2026.06.01".
3. **§1 tidak mencatat batas teruji KGP:** tidak ada Kotlin yang teruji penuh
   dengan AGP 9.5.3/Gradle 9.9.3 menurut tabel resmi JetBrains (KGP 2.5.0
   mentok AGP 9.4.1/Gradle 9.8.1). Target governance sendiri berada di luar
   rentang teruji — perlu dicatat sebagai risiko, bukan disajikan sebagai
   kombinasi yang sudah terverifikasi.
