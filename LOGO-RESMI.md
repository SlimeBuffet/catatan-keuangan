# Logo Resmi Brand — Catatan Keuangan (APK)

Keputusan pengguna 2026-12-06: **bila ada logo resmi, pakai logo resminya saja** —
jangan chip inisial, jangan gambar ulang / tiruan.

## Cara kerja di aplikasi (sudah dibangun, Opsi A / code 5)

- Taruh file logo **resmi** (diambil dari sumber resmi brand, **tanpa diubah**
  warna/bentuknya, latar transparan, format PNG) di `app/src/main/res/drawable/`
  dengan nama `logo_<kunci>` — contoh: `logo_bca.png`, `logo_gopay.png`,
  `logo_pln.png`.
- Aplikasi otomatis memakai file itu di baris dompet dan baris tagihan
  (`BrandLogoOrChip` di `ui/Theme.kt`): logo tampil apa adanya (tanpa tint)
  di atas lingkaran putih. Selama file belum ada, **chip inisial warna brand
  tetap jadi fallback sementara** — aplikasi tidak pernah menampilkan gambar
  tiruan.
- Kunci yang dipakai: `bankKey` dompet (mis. `bca`, `gopay`) atau `presetKey`
  tagihan (mis. `pln`, `netflix`). Tanda `-` pada kunci menjadi `_` pada nama
  file (`bpjs-kesehatan` → `logo_bpjs_kesehatan.png`).

## Gelombang 1 — TERPASANG 2026-12-07 (8 logo)

Semua file di `app/src/main/res/drawable/`, latar transparan, tanpa
diubah warna/bentuknya. Bukti asli + URL sumber per brand ada di
`brand-assets/README.md` (satu folder per brand).

| Kunci | Nama file | Ukuran | Sumber resmi | Aturan yang dipatuhi |
|---|---|---|---|---|
| bca | `logo_bca.png` | 1200×377, 57.736 byte | SVG resmi `bca.co.id` (`pustaka.bca.co.id/public-assets/logo-bca.svg`); tagline "Senantiasa di Sisi Anda" dipotong, logo tidak diubah | Biru #0F60AD saja |
| gopay | `logo_gopay.png` | 1816×391, 26.614 byte | Media kit resmi `gopay.co.id/media-kit` → ZIP Logo Assets (`UPDATED-Logo-GoPay.zip`, `GoPay/PNG/GoPay.png`) | Lockup utuh, tidak diputar/di-stretch; ⚠️ media kit menyatakan pemakaian butuh persetujuan GoPay — persetujuan BELUM diminta (pengguna membatalkan surat izin 2026-12-06) |
| shopeepay | `logo_shopeepay.png` | 361×361, 6.551 byte | Panduan resmi `product.shopeepay.com/products/brand-guidelines` → Acceptance Mark persegi (`shopeepay-acceptance-s-o.svg`) | Format Acceptance Mark untuk daftar pilihan bayar; min 35px terpenuhi |
| jago | `logo_jago.png` | 512×512, 13.828 byte | Ikon resmi listing Play Store PT Bank Jago Tbk (`com.jago.digitalBanking`) — halaman Media Assets `jago.com` tidak memuat tautan unduhan yang bisa diambil dari VM | Logo BARU 11 Jun 2026 (wordmark kuning-oranye + tiga titik di atas "J"); logo lama tidak dipakai |
| spotify | `logo_spotify.png` | 186×186, 3.826 byte | `developer.spotify.com/documentation/design` → `developer-assets.spotifycdn.com/.../icon1.svg` | Ikon saja karena ruang 40dp (diizinkan panduan); hijau #1ED760 hanya di latar putih; min ikon 21px terpenuhi; pemakaian menerima Spotify Developer Terms |
| netflix | `logo_netflix.png` | 512×512, 48.444 byte | Ikon resmi listing Play Store Netflix, Inc. (`com.netflix.mediaclient`) — `brand.netflix.com` tidak bisa diakses dari VM ini (curl 403, fetch diblokir) | Hanya N Symbol, tidak digabung wordmark; N tidak di atas latar merah; merah #E50914 |
| youtube-premium | `logo_youtube_premium.png` | 192×135, 2.788 byte | Aset resmi `youtube.com/premium` + manifest `youtube.com/manifest.webmanifest` (ikon tombol play `gstatic.com/youtube/img/branding/favicon/favicon_192x192_v2.png`); lockup lengkap tersimpan di `brand-assets/youtube-premium/ytp-573.png` | Hanya ikon play (lockup lengkap tidak terbaca di 40dp); merah tidak diubah |
| google-one | `logo_google_one.png` | 512×512, 7.386 byte | Ikon resmi listing Play Store Google LLC (`com.google.android.apps.subscriptions.red`) — Brand Resource Center tidak punya panduan khusus Google One | Mengikuti panduan umum ikon produk Google |

**Tidak ada satu pun file final dari Simple Icons / idn_finlogos /
Wikimedia / Brandfetch / Seeklogo / koleksi logo lain.**

**KOREKSI terhadap riset 2026-12-06:** PDF "BCA Brand Guidelines V1"
di `bcatoday.org` yang dikutip riset ternyata milik **Business
Council of Alabama** (AS), bukan Bank Central Asia — logonya beda
total dan PDF itu tidak dipakai. Logo BCA di atas berasal dari situs
resmi Bank Central Asia (bca.co.id). Lihat `brand-assets/README.md`.

## Logo yang masih menunggu file resminya (semua — belum ada satu pun file di proyek)

### Bank — `logo_<bankKey>.png`
| Kunci | Nama file | Brand |
|---|---|---|
| bca | `logo_bca.png` | BCA — ✅ TERPASANG 2026-12-07 |
| bri | `logo_bri.png` | BRI |
| mandiri | `logo_mandiri.png` | Mandiri |
| bni | `logo_bni.png` | BNI |
| btn | `logo_btn.png` | BTN |
| cimb | `logo_cimb.png` | CIMB Niaga |
| danamon | `logo_danamon.png` | Danamon |
| permata | `logo_permata.png` | Permata |
| bsi | `logo_bsi.png` | BSI |
| jago | `logo_jago.png` | Jago — ✅ TERPASANG 2026-12-07 |
| seabank | `logo_seabank.png` | SeaBank |
| bank-lain | — | Bank Lainnya (bukan brand — tetap chip inisial) |

### E-Wallet — `logo_<bankKey>.png`
| Kunci | Nama file | Brand |
|---|---|---|
| gopay | `logo_gopay.png` | GoPay — ✅ TERPASANG 2026-12-07 |
| dana | `logo_dana.png` | DANA |
| ovo | `logo_ovo.png` | OVO |
| shopeepay | `logo_shopeepay.png` | ShopeePay — ✅ TERPASANG 2026-12-07 |
| linkaja | `logo_linkaja.png` | LinkAja |
| ewallet-lain | — | E-Wallet Lainnya (bukan brand — tetap chip inisial) |

### Tagihan — `logo_<presetKey>.png`
| Kunci | Nama file | Brand |
|---|---|---|
| pln | `logo_pln.png` | PLN |
| indihome | `logo_indihome.png` | IndiHome |
| biznet | `logo_biznet.png` | Biznet |
| firstmedia | `logo_firstmedia.png` | First Media |
| myrepublic | `logo_myrepublic.png` | MyRepublic |
| orbit | `logo_orbit.png` | Orbit |
| bpjs-kesehatan | `logo_bpjs_kesehatan.png` | BPJS Kesehatan |
| bpjs-ketenagakerjaan | `logo_bpjs_ketenagakerjaan.png` | BPJS Ketenagakerjaan |
| netflix | `logo_netflix.png` | Netflix — ✅ TERPASANG 2026-12-07 |
| spotify | `logo_spotify.png` | Spotify — ✅ TERPASANG 2026-12-07 |
| youtube-premium | `logo_youtube_premium.png` | YouTube Premium — ✅ TERPASANG 2026-12-07 |
| disney-plus | `logo_disney_plus.png` | Disney+ — chip fallback (belum ada file logo resmi) |
| vidio | `logo_vidio.png` | Vidio |
| prime-video | `logo_prime_video.png` | Prime Video |
| apple-music | `logo_apple_music.png` | Apple Music |
| icloud | `logo_icloud.png` | iCloud |
| google-one | `logo_google_one.png` | Google One — ✅ TERPASANG 2026-12-07 |
| canva | `logo_canva.png` | Canva |
| microsoft-365 | `logo_microsoft_365.png` | Microsoft 365 |

### Bukan brand (tetap chip inisial / ikon objek — tidak butuh logo)
- Dompet: `tunai` (Tunai), `lainnya` (Lainnya).
- Tagihan: `pdam` (PDAM — tidak ada logo nasional; tetap ikon tetesan air),
  `cicilan`, `sekolah`, `pajak`, `iuran`, `lainnya`.

## Aturan pengumpulan file (dari riset logo 2026-12-06)

- **Hanya dari sumber resmi brand** (media kit / pedoman merek resmi, atau
  file yang diberikan langsung oleh tim brand). Koleksi gratis (Simple Icons,
  idn_finlogos, Wikimedia) **bukan** izin merek dan **bukan** sumber file akhir.
- Logo adalah merek dagang terdaftar — pakai tanpa diubah, sertakan catatan
  non-afiliasi bila diminta brand, simpan bukti sumber per brand.
- Beberapa brand mewajibkan izin tertulis sebelum dipakai: **Mandiri**,
  **Microsoft 365**, **Apple Music / iCloud** (izin lisensi). Jangan pakai
  logo mereka sebelum izin tertulis ada.
- Catatan riset: preset `disney-hotstar` sudah kedaluwarsa — layanan ini
  berganti nama menjadi **Disney+** di Indonesia per 9 Oktober 2025.
  **Selesai di code 6 (2026-12-07):** preset diganti jadi `disney-plus`
  "Disney+" (warna #1D4ED8). Belum ada file logo resmi Disney+ yang tersedia
  publik — preset memakai chip inisial fallback sampai ada file resmi.
  Logo TIDAK diambil dari koleksi gratis.

## Status

- 2026-12-06 (code 5): jalur logo resmi dibangun; **0 file logo resmi di
  proyek** — semua brand masih tampil sebagai chip inisial sementara.
- 2026-12-07 (Gelombang 1): **8 file logo resmi terpasang** (BCA, GoPay,
  ShopeePay, Jago, Spotify, Netflix, YouTube Premium, Google One) —
  `BrandLogoOrChip` akan otomatis menampilkannya; 24 logo lainnya masih
  chip inisial. Bukti sumber di `brand-assets/README.md`. Tidak ada file
  dari koleksi tidak resmi. Mandiri / Microsoft 365 / Apple Music /
  iCloud sengaja tidak dipasang (butuh izin tertulis; pengguna
  membatalkan surat izin 2026-12-06).
- 2026-12-07 (code 6): preset `disney-hotstar` → `disney-plus` "Disney+"
  (chip fallback, belum ada file logo resmi). Warna ungu dihapus dari data:
  Tagihan #7C5CBF → #0F766E, preset Biznet/MyRepublic/Vidio/Canva
  #7C3AED diganti, OVO #4C3494 diganti chip Tinta sementara. Huruf chip
  brand kini mengikuti kontras (putih hanya bila ≥4,5:1, kalau tidak Tinta).
