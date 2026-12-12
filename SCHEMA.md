# SCHEMA.md — Backup JSON v4 (APK Android; meneruskan format web v3)

Sumber: `exportData` aplikasi web `aplikasi-catatan-keuangan` (sekali, read-only,
2026-12-06). Dokumen ini HANYA mencatat struktur field — TIDAK berisi data keuangan
asli pengguna. Nilai contoh di bawah adalah placeholder, bukan data pengguna.

Payload JSON v4 ini dibungkus dalam file ekspor `.ckbackup` terenkripsi AES-256-GCM. JSON v1–v4 tanpa enkripsi tetap diterima hanya untuk kompatibilitas restore lama. Detail field berikut menjelaskan payload setelah dekripsi.

## Top-level

| Field | Tipe | Keterangan |
|---|---|---|
| `version` | int | `4` |
| `exportedAt` | long | epoch ms saat ekspor |
| `mode` | string | `"bersama"` \| `"pribadi"` |
| `bersamaActive` | boolean | apakah Uang Bersama aktif untuk dua orang |
| `inviteStatus` | string | `"none"` \| `"pending"` \| `"accepted"` \| `"rejected"` \| `"expired"` \| `"revoked"` |
| `portfolioName` | string | nama portofolio rumah tangga |
| `profiles` | array | lihat di bawah |
| `wallets` | array | |
| `categories` | array | |
| `transactions` | array | |
| `transfers` | array | |
| `budgets` | array | |
| `wishes` | array | |
| `deposits` | array | setoran ke Cita-cita |
| `debts` | array | kewajiban dan jumlah yang telah dibayar |
| `debtPayments` | array | histori pembayaran utang/piutang (tambahan v4) |
| `bills` | array | |
| `billPayments` | array | tanda lunas per bulan |
| `priceEntries` | array | riwayat harga per barang |

Catatan impor (dari perilaku aplikasi web): file yang BUKAN cadangan aplikasi ini
DITOLAK sebelum data disentuh (jangan pernah menimpa data dengan file asing).
APK menerima cadangan v1–v4. v1/v2 (tanpa space) dipulihkan sebagai Bersama, semua di Uang Bersama. v3 tidak memiliki `debtPayments`; histori pembayaran yang tidak ada pada file lama tidak dapat direkonstruksi.
Profil mempertahankan nama + email; PIN + kata sandi TIDAK ikut dalam ekspor
(tidak ada hash PIN di ekspor).

## profiles

`{ "id": 1, "name": "Contoh", "role": "suami"|"istri", "email": null|string,
   "color": "#0B5D43", "space": "pribadi" }`

- `space` pada profil di ekspor adalah `"pribadi"` (bukan `pribadi_suami`).
- PIN/kata sandi tidak ada di ekspor. Di APK, saat impor: profil tanpa kredensial
  dibuat dengan status "belum ada kata sandi" — pengguna membuat kata sandi + PIN
  baru di HP (seperti alur profil lama di aplikasi web: buktikan dengan PIN lama,
  di APK: buat baru karena tidak ada yang bisa dibuktikan).

## wallets

`{ "id": 1, "nickname": "Bca", "bankKey": "bca", "bankName": "BCA",
   "owner": "suami"|"istri"|"bersama", "space": "bersama"|"pribadi_suami"|"pribadi_istri",
   "balance": 100000 (int Rupiah), "archived": false, "createdAt": epoch-ms }`

- `bankKey` dikenal: bank (mis. `bca`, `bri`, `mandiri`, ...), e-wallet
  (`gopay`, `dana`, `ovo`, `shopeepay`, `linkaja`, custom), `tunai`, lainnya.
  Di APK, terima `bankKey` apa pun (jangan menolak kunci yang tidak dikenal —
  cadangan web bisa berisi bank baru).

## categories (seed 22 — id 1–22 dipertahankan)

| id | name | kind | icon (Lucide) | color |
|---|---|---|---|---|
| 1 | Makan & Minum | keluar | utensils | #E8720C |
| 2 | Transport & Bensin | keluar | bike | #2563EB |
| 3 | Belanja | keluar | shopping-basket | #1E9E6A |
| 4 | Kesehatan | keluar | heart-pulse | #E5487C |
| 5 | Tagihan | keluar | receipt | #7C5CBF |
| 6 | Rumah Tangga | keluar | home | #B07D2B |
| 7 | Pendidikan | keluar | graduation-cap | #0E7C86 |
| 8 | Hiburan | keluar | clapperboard | #D64545 |
| 9 | Pakaian | keluar | shirt | #5B8DEF |
| 10 | Lainnya | keluar | layout-grid | #5C6B63 |
| 11 | Gaji | masuk | briefcase | #0B5D43 |
| 12 | Usaha | masuk | store | #1E9E6A |
| 13 | Bonus | masuk | gift | #C77F1A |
| 14 | Investasi | masuk | trending-up | #0E7C86 |
| 15 | Lainnya | masuk | circle-plus | #5C6B63 |
| 16 | Gas / LPG | keluar | cylinder | #B45309 |
| 17 | Air Minum / Galon | keluar | glass-water | #0284C7 |
| 18 | Jajan | keluar | cookie | #92400E |
| 19 | Rokok | keluar | cigarette | #44403C |
| 20 | Pulsa & Internet | keluar | wifi | #0E7490 |
| 21 | Sosial & Ibadah | keluar | heart-handshake | #365314 |
| 22 | Servis & Pajak Motor | keluar | wrench | #6B5B45 |

Field kategori: `{ "id", "name", "kind", "icon", "color", "isCustom": false, "createdAt" }`.
Kategori custom dari pengguna (`isCustom: true`) ikut dalam ekspor/impor.

## transactions

`{ "id", "kind": "masuk"|"keluar", "amount": int, "date": "YYYY-MM-DD",
   "categoryId", "walletId", "note": string,
   "priceItem": null | { "name", "quantity": int, "unitPrice": int,
                          "variant": null|string, "source": "struk"|"manual" },
   "enteredBy": "suami"|"istri", "space": "bersama"|"pribadi_suami"|"pribadi_istri",
   "createdAt": epoch-ms }`

- `amount` = `quantity × unitPrice` bila `priceItem` ada (validasi saat impor).
- `walletId` wajib (bukan null) pada data normal.

## transfers

`{ "id", "kind": "tarik_tunai"|"setor_tunai"|"topup"|"pindah", "amount": int,
   "date": "YYYY-MM-DD", "fromWalletId", "toWalletId", "note",
   "enteredBy", "space", "createdAt" }`

## budgets

Field dari `setbudget` (array `budgets` kosong di ekspor contoh, jadi bentuk objek
ekspor disimpulkan dari skema action — WAJIB diuji round-trip dengan file uji sendiri):
`{ "categoryId", "month": "YYYY-MM", "limitAmount": int,
   "owner": "suami"|"istri"|"bersama", "rollover": bool,
   "space": "bersama"|"pribadi_suami"|"pribadi_istri" }`
Ditambah kemungkinan field turunan di ekspor (`spent`, `carriedIn`) — bila ada,
perlakukan sebagai turunan (hitung ulang saat impor, jangan percaya begitu saja).

## wishes

`{ "name", "icon", "color": "#RRGGBB", "targetAmount": int,
   "deadline": null|"YYYY-MM-DD", "owner": "suami"|"istri"|"bersama",
   "space": "bersama"|"pribadi_suami"|"pribadi_istri" }`
(id + achieved + createdAt mengikuti pola entitas lain.)

## deposits (setoran Cita-cita)

`{ "wishId", "walletId", "amount": int, "date": "YYYY-MM-DD", "createdAt" }`
(bentuk disimpulkan dari `deposittowish` + `listwishdeposits` — uji round-trip.)

## debts

`DebtDto`: `{ "id", "kind": "utang"|"piutang", "personName", "amount": int,
   "paidAmount": int, "dueDate": null|"YYYY-MM-DD", "note", "space", "createdAt" }`.

## debtPayments (tambahan v4)

`DebtPaymentDto`: `{ "id", "debtId", "amount": int, "date": "YYYY-MM-DD",
   "transactionId": null|long, "createdAt": epoch-ms }`.

Histori pembayaran disimpan terpisah dari akumulasi `paidAmount`. `transactionId`
menunjuk catatan kas bila pembayaran memakai dompet; nilainya null bila tidak ada
transaksi kas terkait. File v1–v3 yang tidak memiliki array ini diimpor dengan
histori kosong, sementara `paidAmount` tetap dipertahankan.

## bills

`{ "name", "amount": int, "dueDay": 1–31, "space",
   "categoryId": null|int, "color": "#78716C", "icon": "receipt",
   "isSubscription": bool, "presetKey": "lainnya"|kunci preset,
   "reminderDays": 0–7 (default 3), "walletId": null|int }`
`billPayments`: tanda lunas per bulan — bentuk `{ "billId", "month": "YYYY-MM", ... }`
(disimpulkan; uji round-trip).

Kunci preset tagihan (dari aplikasi web): pln, pdam, indihome, biznet, firstmedia,
myrepublic, orbit, bpjs-kesehatan, bpjs-ketenagakerjaan, netflix, spotify,
youtube-premium, disney-hotstar, vidio, prime-video, apple-music, icloud, google-one,
canva, microsoft-365, cicilan, sekolah, pajak, iuran, lainnya/custom.

## priceEntries

`{ "id", "itemKey": "nama lowercase|variant", "itemName", "variant": null|string,
   "quantity": int, "unitPrice": int, "date": "YYYY-MM-DD",
   "source": "struk"|"manual", "space", "enteredBy", "transactionId", "createdAt" }`

## Aturan impor (APK)

1. Validasi dulu: `version` harus 1/2/3/4 dan ada kunci `transactions` + `wallets` +
   `categories` — bila bukan cadangan aplikasi ini, TOLAK sebelum menyentuh data
   (pesan bahasa biasa; data lama tetap utuh).
2. v1/v2 → semua space jadi `"bersama"`, mode `"bersama"`.
3. Ganti SELURUH data dengan isi file (seperti aplikasi web) — tapi HANYA setelah
   validasi lolos dan pengguna menekan konfirmasi (tampilkan ringkasan isi file:
   jumlah transaksi, dompet, dan mode sebelum menimpa).
4. Uang selalu integer. Validasi menolak nilai pecahan dan negatif pada field uang, termasuk saldo dompet, pembayaran, tagihan, batas belanja, serta harga.
5. `id` dipertahankan agar ekspor ulang dari APK menghasilkan file yang sama
   strukturnya dengan ekspor web (id kategori 1–22 tetap sama).
6. JSON v4 adalah format aktif APK. Ia mempertahankan field v3 dan menambahkan `debtPayments`; kompatibilitas import web harus diuji pada versi web yang benar-benar digunakan sebelum menyatakan round-trip dua arah.
