# Catatan Keuangan

Aplikasi catatan keuangan rumah tangga offline-first untuk suami-istri.
Satu rumah tangga, dua login (Suami/Istri), dompet per pemilik (Suami, Istri,
Bersama), saldo dimasukkan manual — tidak tersambung ke bank.

## Yang ada di aplikasi

- Beranda dengan Sisa Bulan Ini, kalender grid asli (tanggal merah, libur nasional)
- Catat Uang Masuk / Uang Keluar, Rupiah bertitik (Rp 1.250.000)
- Dompet & Bank (BRI, BCA, Mandiri, BNI, dan lain-lain) + e-wallet (GoPay, DANA, OVO, ShopeePay)
- Batas Belanja, Target Tabungan (Cita-cita), Utang & Pinjaman, Tagihan Bulanan
- Laporan Uang, Harga Naik/Turun, Foto Struk (OCR di perangkat)
- Mode Uang Bersama / Uang Pribadi, undang pasangan lewat tautan
- Salin Data / Pulihkan Data (backup JSON v3)

## Teknologi

Kotlin, Jetpack Compose (Material 3), Room/SQLite, CameraX, ML Kit OCR.
Bahasa antarmuka: Bahasa Indonesia sehari-hari. Istilah uang: Masuk, Keluar, Sisa.

## Build

Lihat `TOOLCHAIN.md` untuk cara build dan `VERIFICATION.md` untuk bukti
pengujian. Build dijalankan lewat `tools/run-gradle.sh` (Gradle Tooling API),
bukan `gradle` CLI langsung.

## Yang sengaja tidak ada di repo ini

- `*.keystore` — kunci tanda tangan. Jangan pernah commit keystore.
- APK release (`Keuangan.apk`) — diunduh dari halaman Releases, bukan dari repo.

## Dokumen

`PRODUCT.md` (spesifikasi), `DESIGN.md` + `DESIGN-REVISION.md` (arah desain),
`SCHEMA.md` (model data), `PIPELINE.md`, `LOGO-RESMI.md` (logo resmi).
