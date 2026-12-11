# Bukti Sumber Logo Resmi (Wave 1 — 7 Desember 2026)

Folder ini menyimpan file ASLI tiap logo + sumbernya, sebagai bukti bila
Google Play atau pemilik merek bertanya. Jangan hapus. File final yang
dipakai aplikasi ada di `app/src/main/res/drawable/logo_<kunci>.png`.

Tanggal unduh semua file: **2026-12-07** (WIB).

## Per brand

### BCA — `bca/logo-bca.svg`
- Sumber: situs resmi BCA, `https://www.bca.co.id/` → aset publik
  `https://pustaka.bca.co.id/public-assets/logo-bca.svg`
  (logo biru #0F60AD; file SVG asli berisi lockup lengkap + tagline
  "Senantiasa di Sisi Anda" — tagline dipotong saat render ke PNG,
  logonya sendiri tidak diubah).
- File final: `logo_bca.png` 1200×377, 57.736 byte.
- **KOREKSI PENTING terhadap riset 2026-12-06:** PDF "BCA Brand
  Guidelines V1" di `bcatoday.org` yang dikutip riset ternyata milik
  **Business Council of Alabama** (Amerika Serikat), BUKAN Bank Central
  Asia — logonya berbeda total. PDF itu TIDAK dipakai. Logo yang
  dipasang berasal dari situs resmi Bank Central Asia (bca.co.id)
  seperti di atas. Aturan BCA yang benar (biru/putih saja, jangan
  diubah) tetap dipatuhi; PDF Alabama tidak lagi dijadikan rujukan.

### GoPay — `gopay/UPDATED-Logo-GoPay.zip`
- Sumber: media kit resmi `https://gopay.co.id/media-kit` → tombol
  "Logo Assets" → `https://d2v6npc8wmnkqk.cloudfront.net/storage/41482/UPDATED-Logo-GoPay.zip`
- File final: `logo_gopay.png` 1816×391, 26.614 byte — dari
  `Media Kit/GoPay/PNG/GoPay.png` (lockup horizontal: logogram dompet
  + wordmark "gopay", latar transparan), hanya dipotong margin
  transparannya.
- Aturan dipatuhi: tidak diputar/di-stretch/diubah warna; wordmark
  tidak dipakai sendirian.
- **Catatan:** halaman media kit menyatakan pemakaian material butuh
  persetujuan GoPay ("Penggunaan seluruh material … harus berdasarkan
  persetujuan kami"). Pengguna memutuskan 2026-12-06 23:53 WIB untuk
  TIDAK mengirim surat izin — logo ini diambil dari media kit publik
  saja, persetujuan belum diminta. Bila GoPay keberatan, file ini yang
  pertama dilepas.

### ShopeePay — `shopeepay/shopeepay-acceptance-s-o.svg`
- Sumber: panduan resmi `https://product.shopeepay.com/products/brand-guidelines`
  → `https://product.shopeepay.com/static/images/pages/products/branding-guidelines/shopeepay-acceptance-s-o.svg`
- File final: `logo_shopeepay.png` 361×361, 6.551 byte — **Acceptance
  Mark** persegi (latar oranye, dompet putih + "S" oranye), yaitu
  format yang panduan ShopeePay tentukan untuk daftar pilihan
  pembayaran ("Preferred Online Payment Identity: white acceptance
  mark on orange background"; min 35px). Diambil langsung dari gambar
  yang tertanam di SVG resmi, tanpa diubah.
- BUKAN `spay-i.png` dari halaman yang sama — file itu ternyata
  gambar DIAGRAM panduan (berisi anotasi "0.25X"), bukan aset logonya.

### Jago — `jago/jago-playstore-icon-512.png`
- Sumber: listing resmi Play Store milik PT Bank Jago Tbk,
  `https://play.google.com/store/apps/details?id=com.jago.digitalBanking`
  (ikon aplikasi, 512×512, diperbarui setelah rebrand 11 Jun 2026).
- File final: `logo_jago.png` 512×512, 13.828 byte, tanpa diubah.
- Verifikasi: ini logo BARU 2026 — wordmark "jago" kuning-oranye
  gelap (cokelat tua di atas kuning) + tiga titik di atas huruf "J",
  sesuai pengumuman resmi `jago.com/en/media-center/events/say-yellow-to-the-next-chapter-of-jago`.
  Logo lama (ikon oranye + wordmark hitam) TIDAK dipakai.
- Catatan: halaman Media Assets resmi
  (`jago.com/en/media-center/media-assets`) tidak menampilkan tautan
  unduhan yang bisa diambil dari VM ini (Cloudflare memblokir curl;
  teks halaman tidak memuat tautan file), jadi dipakai ikon resmi dari
  listing Play Store Jago sendiri, bukan dari koleksi logo pihak
  ketiga.

### Spotify — `spotify/spotify-icon1.svg`
- Sumber: halaman resmi Spotify for Developers,
  `https://developer.spotify.com/documentation/design` → aset
  `https://developer-assets.spotifycdn.com/images/guidelines/design/icon1.svg`
- File final: `logo_spotify.png` 186×186, 3.826 byte — ikon hijau
  Spotify (#1ED760) di atas putih, dipotong mengikuti lingkaran dan
  latar putih di luar lingkaran dibuat transparan (logo di dalam
  lingkaran tidak diubah; bingkai abu-abu contoh panduan ikut
  terpotong). Ikon saja dipakai karena ruang hanya 40dp — sesuai
  panduan ("Use the icon on its own only if you do not have enough
  room for the full logo"); min ikon 21px digital terpenuhi.
- Dengan memakai aset ini, pengguna menerima Spotify Developer Terms
  (tertera di halaman panduan).

### Netflix — `netflix/netflix-playstore-icon-512.png`
- Sumber: listing resmi Play Store milik Netflix, Inc.,
  `https://play.google.com/store/apps/details?id=com.netflix.mediaclient`
  (ikon aplikasi: N Symbol merah di atas hitam, 512×512).
- File final: `logo_netflix.png` 512×512, 48.444 byte, tanpa diubah.
- Aturan dipatuhi: hanya N Symbol (tidak digabung dengan wordmark);
  N tidak di atas latar merah; merah #E50914 tidak diubah.
- Catatan: situs resmi `brand.netflix.com/en/assets/logos` (yang
  menurut tinjauan publik memang menyediakan tombol unduh N Symbol +
  Wordmark) TIDAK bisa diakses dari VM ini — curl ditolak 403 dan
  layanan fetch memblokir domain itu. Karena itu dipakai ikon resmi
  dari listing Play Store Netflix sendiri, bukan Brandfetch/Seeklogo/
  koleksi lain. Bila akses brand.netflix.com sudah bisa, ganti dengan
  file unduhan langsung dari sana dan catat di sini.

### YouTube Premium — `youtube-premium/yt-icon-192.png`, `ytp-573.png`
- Sumber: situs resmi YouTube, `https://www.youtube.com/premium` dan
  manifest resmi `https://www.youtube.com/manifest.webmanifest`:
  - Ikon tombol play: `https://www.gstatic.com/youtube/img/branding/favicon/favicon_192x192_v2.png`
  - Lockup lengkap "YouTube Premium": `https://www.gstatic.com/youtube/img/promos/growth/45a7af631008ae8f37b376c96cbc4edbb72a2f997ccd69151c9b26e1a0d02dd2_573x93.png`
    (juga tersimpan sebagai `ytp-573.png` — bukti lockup resminya)
- File final: `logo_youtube_premium.png` 192×135, 2.788 byte —
  HANYA ikon tombol play merah (#FF0033) + segitiga putih, dipotong
  mengikuti isi gambar. Alasan: lockup lengkap (573×93) tidak terbaca
  bila dipaksa ke lingkaran 40dp; baris tagihan sudah berlabel
  "YouTube Premium" di samping logo. Tidak diubah warnanya.
- Catatan: halaman Brand Resources YouTube
  (`youtube.com/howyoutubeworks/resources/brand-resources/`) adalah
  aplikasi JS yang tidak memuat tautan unduhan dalam HTML-nya, jadi
  dipakai aset yang disajikan YouTube sendiri di halaman Premium-nya.

### Google One — `google-one/google-one-playstore-icon-512.png`
- Sumber: listing resmi Play Store milik Google LLC,
  `https://play.google.com/store/apps/details?id=com.google.android.apps.subscriptions.red`
  (ikon aplikasi: mark "1" warna Google, 512×512, latar transparan).
- File final: `logo_google_one.png` 512×512, 7.386 byte, tanpa diubah.
- Catatan: Google Brand Resource Center
  (`about.google/brand-resource-center/products-and-services/`) tidak
  punya halaman/panduan khusus Google One — hanya mengarahkan ke
  panduan umum pemakaian ikon produk. Karena itu dipakai ikon resmi
  dari listing Play Store Google One sendiri, bukan dari koleksi logo
  pihak ketiga.

## Yang TIDAK dipakai (sesuai keputusan pengguna)
- Mandiri, Microsoft 365, Apple Music/iCloud: butuh izin tertulis;
  pengguna membatalkan pengiriman surat izin 2026-12-06 23:53 WIB.
  Tetap chip inisial.
- Simple Icons, idn_finlogos, Wikimedia Commons, Brandfetch,
  Seeklogo, LogoHub, dan koleksi logo lain: TIDAK ADA satu pun file
  final yang berasal dari sana. Periksa: semua file di
  `app/src/main/res/drawable/logo_*.png` berasal dari sumber di atas.


## Runtime asset policy — checked 2026-12-11

The APK no longer bundles or renders the BCA, Bank Jago, GoPay or ShopeePay raster placeholders from `app/src/main/res/drawable`. Their source/reference files remain here for provenance, but they are **not active UI assets**.

| Provider | Current action | Reason / evidence |
|---|---|---|
| BCA | HOLD — neutral generic bank icon in APK | BCA's own brand-assets disclaimer limits downloads to media publication and disallows commercial copying/distribution without written approval. The raster previously used in the APK was derived from a source lockup; do not crop or modify the official file. Source: https://www.bca.co.id/id/tentang-bca/media-riset/pressroom/brand-assets |
| Bank Jago | HOLD — neutral generic bank icon in APK | Bank Jago announced a new visual identity and logo on 11 June 2026. The archived Play Store icon is now outdated. Current official asset page: https://www.jago.com/id/media-center/media-assets ; current combination-mark asset URL exposed by that page: https://www.jago.com/images/brand/logo-jago-yellow-re.svg |
| GoPay | HOLD — neutral generic wallet icon in APK | Official media-kit ZIP is archived here, but the project’s existing review records the need for approval. Do not render it until that approval status is resolved. Source: https://gopay.co.id/media-kit |
| ShopeePay | HOLD — neutral generic wallet icon in APK | Archived SVG is an Acceptance Mark, not the standard wallet identity logo. The official guide distinguishes the two and says the standard logo consists of the Shopee wallet icon plus the “Pay” logotype. Source: https://product.shopeepay.co.id/products/brand-guidelines |
| Spotify, Netflix, YouTube Premium, Google One | Active only where the product’s own icon is appropriate | These are the only four assets explicitly mapped by `officialBrandLogoResources` in `ui/Theme.kt`. The brand name remains visible next to the mark. |

For every provider without a current, approved, context-appropriate logo, the APK now renders a neutral Material bank/institution icon, not a generated initial or a third-party logo pack. The APK resource folder no longer contains the four held raster images. Do not re-add them to runtime resources until the asset, context, date and use-right status are reviewed.

This is an asset governance decision, not a claim that the four active marks are licensed for every commercial redistribution scenario. Review each brand’s current terms before publishing a public or commercial APK.
