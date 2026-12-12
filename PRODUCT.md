# PRODUCT.md — Catatan Keuangan (Android native)

## Platform: android

Aplikasi catatan keuangan rumah tangga offline-first untuk 2 orang (suami-istri),
dibangun ulang secara native dari aplikasi web `aplikasi-catatan-keuangan`
(Kotlin + Jetpack Compose + Material 3, Room/SQLite lokal, tanpa server).

- **Label aplikasi:** Catatan Keuangan (nama literal artifact; belum ada nama brand final — jangan mengarang nama lain)
- **Package id:** `id.catatan.keuangan` (boleh diganti nanti saat nama final diputuskan)
- **minSdk:** 26 (Android 8.0) — jalan di POCO M4 Pro dan HP kebanyakan
- **targetSdk:** 36 (compileSdk 36)
- **Build:** `./gradlew :app:assembleDebug` (Gradle Wrapper 9.9.3; debug keystore hanya untuk sideload/test)

## Siapa & apa

- Pengguna: Erwin (Suami) + Mbem (Istri), 1 HP bersama sebagai pemakaian utama.
- Fungsi: catat Uang Masuk / Uang Keluar, kelola dompet (bank / e-wallet / tunai),
  Batas Belanja, Tagihan Bulanan, Cita-cita, Utang & Pinjaman, Laporan Uang,
  Foto Struk (OCR on-device), kalender harian, cadangan JSON.
- Bahasa: Indonesia sehari-hari, tanpa jargon. Istilah uang HANYA Masuk / Keluar / Sisa.
  JANGAN PERNAH memakai PnL / ROI, Portofolio / Rekonsiliasi / Sinkronisasi / Autentikasi
  kecuali dijelaskan dengan kata biasa.
- Uang: integer Rupiah (Long), format titik `Rp 1.250.000` termasuk saat mengetik.

## Batasan (locked decisions — jangan dibalik)

- Navigasi kiri saja (NavigationDrawer / ModalNavigationDrawer). TANPA bottom navbar.
- Kalender grid asli: header Sen–Min, baris pertama tanggal 1–7, tanpa slide.
  Minggu + hari libur nasional merah (SKB 3 Menteri 2025–2027), cuti bersama titik kuning.
  Di luar 2025–2027 hanya Minggu yang merah.
- Login email + kata sandi saja (tanpa kartu pilih profil). PIN (4–6 digit) hanya untuk
  buka kunci setelah kunci otomatis 5 menit tidak dipakai. Hash kredensial baru memakai
  PBKDF2-HMAC-SHA256; hash SHA-256 lama masih dapat diverifikasi. Hanya ada "Keluar" —
  tanpa Ganti Profil, tanpa tombol Kunci.
- Offline-first, data lokal di HP (Room/SQLite). Tanpa server, tanpa sinkron.
  Android Auto Backup dinonaktifkan. Database lokal belum dienkripsi khusus saat tersimpan. Ekspor baru berupa `.ckbackup` terenkripsi AES-256-GCM (payload JSON v4); impor tetap menerima JSON v1–v4 lama (lihat SCHEMA.md). Kata sandi dan PIN tidak diekspor; akun aktif pada perangkat mempertahankan kredensial lokalnya saat restore. v4 menambah histori pembayaran utang. Jangan mengasumsikan file v4 otomatis kompatibel dua arah dengan aplikasi web versi lama.
- Ikon/logo asli saja; fallback chip inisial warna brand. Jangan mengarang nama/logo/kontak/harga.
- Dua space: Uang Bersama / Uang Pribadi (pribadi_suami, pribadi_istri) yang TIDAK PERNAH
  tercampur. Pindah antar space ditolak dengan bahasa biasa.
- Invite pasangan via TAUTAN saja, tanpa email. Token rahasia 32-byte di tautan, hanya
  hash SHA-256 yang disimpan, berlaku 7 hari, 1x pakai. Pasangan harus ketuk Setuju
  sebelum menjadi keuangan berdua. Tautan adalah satu-satunya kunci — siapa pun yang
  memegang tautan bisa gabung. Di aplikasi offline ini tautan dibuka di HP yang sama
  (tulis jujur di layar invite).
- Profil & Keamanan HANYA menampilkan profil yang sedang login. Kata sandi/PIN pasangan
  urusan masing-masing — tidak ada kontrol kredensial pasangan di layar orang lain.
- Foto Struk: FOTO TIDAK PERNAH DISIMPAN. Foto dibaca sekali, hanya baris barang yang
  disimpan. Foto asli tetap di galeri HP (aplikasi tidak bisa menghapus dari galeri).

## Fitur (ringkas — detail perilaku di DESIGN.md)

1. Beranda — Sisa Bulan Ini besar; satu baris Masuk • Keluar; ≈Rp/hari; Total di semua
   dompet (teks kecil); 2 tombol besar + Masuk / − Keluar; maks 2 baris peringatan;
   5 transaksi terakhir.
2. Riwayat Uang — daftar transaksi per bulan, terbaru dulu; filter jenis / siapa yang
   mencatat / kata kunci.
3. Kalender — grid bulanan + ringkasan harian (total Masuk, total Keluar, Sisa) +
   daftar transaksi hari itu + "+ Catat uang di tanggal ini" (mencatat pada tanggal
   yang diketuk, bukan hari ini). Daftar libur di bawah kalender.
4. Batas Belanja — Sisa + sisa per hari; status Aman / Hampir habis / Lewat batas di 75%;
   sisa dibawa ke bulan depan (rollover); ringkasan bulan lalu; saran batas dari data
   sendiri; alih Bulan | Minggu; filter Semua / Bersama / Suami / Istri; grup
   "Belum ada batas"; dialog over-budget TIDAK memblokir (Simpan saja / Ambil dari
   kategori lain / Naikkan batas bulan ini).
5. Dompet — grup Bank / E-Wallet / Tunai / Lainnya + subtotal per grup; per pemilik
   Suami / Istri / Bersama + nama panggilan; saldo manual. E-Wallet: GoPay, DANA, OVO,
   ShopeePay, LinkAja, "E-Wallet Lainnya" (nama bebas, mis. i.Saku).
   Transfer (Tarik Tunai / Setor Tunai / Top Up E-Wallet / Pindah Antar Dompet)
   TIDAK dihitung Masuk/Keluar.
6. Tagihan Bulanan — tipe bergambar (PLN, PDAM, IndiHome, Biznet, First Media,
   MyRepublic, Orbit, BPJS Kesehatan/Ketenagakerjaan, Netflix, Spotify, YouTube Premium,
   Disney+ Hotstar, Vidio, Prime Video, Apple Music, iCloud, Google One, Canva,
   Microsoft 365, cicilan, sekolah, pajak, iuran, custom); status Akan datang /
   Jatuh tempo / Terbayar / Terlewat; urut paling mendesak dulu
   (Terlewat → hari ini → terdekat → Terbayar → Nonaktif); pengingat H-3 / H-1.
7. Cita-cita — tabungan tujuan + Setor (dari dompet; bukan Keluar); tandai Tercapai.
8. Utang & Pinjaman — belum lunas & lewat jatuh tempo di atas, lunas di bawah.
9. Laporan Uang — grafik batang Masuk vs Keluar per bulan; donut Ke Mana Uang Keluar
   (maks 7 kategori + Lainnya, total di tengah, ketuk iris/baris = transaksi kategori
   itu); Harga Naik/Turun per barang (naik/turun terbesar dulu, Rp + %, per barang ada
   riwayat + grafik bulanan, ganti nama/gabung barang, pisah ukuran berbeda).
10. Foto Struk — kamera/galeri; baca toko/tanggal/barang/qty/harga satuan/kategori;
    review per barang sebelum simpan; "OK, Simpan Semua" menyimpan tiap barang sebagai
    Keluar; peringatan selisih total; struk panjang dibaca per pita horizontal yang
    tumpang-tindih bila perlu (logika gabung sama dengan aplikasi web).
11. Pengaturan — Mode & Undang Pasangan; Profil & Keamanan (hanya profil login);
    Salin Data / Pulihkan Data (ekspor/impor JSON v4); ganti kata sandi; ganti PIN.
12. Catat Uang — semua form baru default tanggal hari ini + tombol "Hari ini" bila tanggal
    berbeda; edit transaksi lama mempertahankan tanggal aslinya. Form edit punya
    "Catat Lagi Seperti Ini" (duplikat untuk pembelian berulang: gas, galon, bensin).

## Kategori (22, seed bawaan — nama, jenis, ikon Lucide, warna)

Lihat SCHEMA.md (tabel lengkap). Termasuk Gas / LPG (id 16) dan Air Minum / Galon (id 17).

## Yang TIDAK dibangun di fase ini

- Sinkron 2 HP / Cloudflare (fase terpisah, ditunda sejak 2026-12-05).
- Login Google (nanti).
- Play Store (langkah terpisah: butuh akun developer + signing release).
- Notifikasi pengingat terjadwal (H-3/H-1 tagihan, Batas Belanja 80%) — pengingat tampil
  di dalam aplikasi (Beranda + daftar Tagihan); alarm sistem belum.
