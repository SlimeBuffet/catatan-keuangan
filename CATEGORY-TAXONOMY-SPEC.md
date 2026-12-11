# Household Category Taxonomy — Complete Proposal for Catatan Keuangan

**Project:** Catatan Keuangan Android  
**Branch basis:** \`b41d3ecc7019ae22295a0368dc6c6be315b904a8\`  
**Date:** 11 December 2026  
**Scope:** proposal/specification only. Existing category rows and IDs are not changed by this document.

---

## 1. Executive decision

The current seed has **28 category rows** (23 expense and 5 income) and \`CategoryCatalog\` has **61 icon choices**. Icon choices are not categories. This is a useful small starter set, but it is not sufficient for detailed household budgeting, meaningful reports or accurate receipt categorization.

The recommended taxonomy is a **two-level hierarchy only**:
- Level 1 = 18–20 broad groups.
- Level 2 = clear, selectable categories beneath each group.
- No third nested level in the first iteration; the current data model and picker logic support only one parent/child level.

A comprehensive taxonomy should be available without showing 100+ chips at once. Users should see a short group list, search and common choices. Categories are for classifying **what the money was for**; they must not be used to disguise transfers, savings allocation, refunds or debt principal as income/expense.

### Design principles

1. Familiar Indonesian wording, not accounting vocabulary.
2. Parent groups are broad enough to remain stable over years.
3. Child categories answer “uang ini dipakai untuk apa?”.
4. Similar items belong together; avoid near-duplicates.
5. Default categories should fit common Indonesian household usage: warung, market, galon, LPG, BPJS, pulsa/data, ojol, school, motor, family obligations.
6. Users can add custom categories, but should not need to build the taxonomy themselves.
7. Do not let OCR silently assign an uncertain item to “Belanja”.
8. A category may appear in budget and reports only once in its parent group; no double counting.

---

## 2. Proposed expense taxonomy

The following is a broad reference proposal. It is intentionally detailed; it does not mean every child must be visible on the first screen. The user can start with common categories and reveal the full tree on demand.

### E01 — Makan & Minum

- Bahan makanan / belanja dapur
- Beras, mie dan bahan pokok
- Daging, ayam dan ikan
- Telur dan produk susu
- Sayur, buah dan bumbu
- Roti dan makanan siap saji
- Makan di rumah / lauk matang
- Makan di luar / restoran
- Pesan antar makanan
- Kopi, teh dan minuman
- Jajan dan camilan
- Air minum / galon
- Kebutuhan acara makan keluarga

### E02 — Rumah & Tempat Tinggal

- Sewa / kontrak
- Cicilan rumah / KPR (cash outflow; do not confuse with principal/interest in reports)
- Perabot dan furniture
- Peralatan rumah tangga
- Perbaikan rumah
- Renovasi
- Perlengkapan dapur
- Kebersihan rumah
- Laundry rumah / cuci kiloan
- Jasa kebersihan / ART
- Keamanan dan iuran lingkungan
- Perlengkapan kamar / kasur
- Kebutuhan taman / halaman

### E03 — Tagihan & Utilitas

- Listrik / token PLN
- Air / PDAM
- Gas / LPG (legacy category 16)
- Internet rumah
- TV kabel
- Iuran sampah
- Telepon rumah
- Tagihan utilitas lainnya

Do not make “Netflix”, “Spotify” or each telco a core expenditure category. Those are service/provider identities for bills; the expense purpose is a subscription or digital service.

### E04 — Transportasi & Kendaraan

- BBM / bensin (legacy category 2)
- Transportasi umum
- Ojek online
- Taksi / rental
- Bus / kereta
- Parkir dan tol (legacy category 27)
- Servis motor (legacy 25)
- Servis mobil
- Oli dan cairan kendaraan (legacy 24)
- Ban dan suku cadang
- Cuci kendaraan
- Pajak kendaraan / STNK (legacy 26)
- Asuransi kendaraan
- Cicilan kendaraan
- Keperluan perjalanan kerja

### E05 — Kesehatan & Medis

- Dokter / konsultasi
- Klinik
- Rumah sakit / rawat inap
- Obat / apotek
- Vitamin dan suplemen
- Laboratorium / pemeriksaan
- Gigi
- Mata / kacamata / lensa
- Terapi / fisioterapi
- Alat kesehatan
- Persalinan / kesehatan ibu
- BPJS Kesehatan / premi kesehatan

### E06 — Perawatan Diri & Kecantikan

- Sabun mandi dan perlengkapan mandi
- Sampo dan perawatan rambut
- Skincare
- Sunscreen
- Kosmetik / makeup
- Parfum dan wewangian
- Deodoran
- Potong rambut / barbershop
- Salon / perawatan
- Produk kebersihan pribadi
- Perawatan tubuh

Keep this separate from household cleaning products. The parser must distinguish “sabun mandi” from “sabun cuci piring”.

### E07 — Pakaian & Aksesori

- Pakaian sehari-hari
- Seragam
- Sepatu
- Sandal
- Tas
- Jam / aksesori
- Pakaian kerja
- Perbaikan / jahit pakaian
- Perlengkapan ibadah

### E08 — Anak & Kebutuhan Keluarga

- Susu formula / makanan bayi
- Popok dan tisu bayi
- Perlengkapan bayi
- Pakaian anak
- Mainan dan aktivitas anak
- Penitipan / daycare
- Uang saku anak
- Kebutuhan keluarga lainnya

### E09 — Pendidikan & Pengembangan

- Uang sekolah / kuliah
- Uang pangkal / pendaftaran
- Buku dan alat tulis
- Seragam dan perlengkapan sekolah
- Les / bimbingan belajar
- Kursus dan pelatihan
- Sertifikasi / ujian
- Kegiatan sekolah / study tour
- Pendidikan nonformal

### E10 — Komunikasi & Digital

- Pulsa telepon
- Paket data
- Internet seluler
- Aplikasi dan software
- Cloud storage
- Streaming film/video
- Musik digital
- Game dan pembelian dalam game
- Domain / hosting / layanan digital
- Perangkat dan aksesori digital

For fixed monthly subscriptions, record the recurring schedule in Tagihan Bulanan and let the transaction use the appropriate purpose category. Avoid counting the bill twice.

### E11 — Hiburan, Hobi & Olahraga

- Bioskop
- Konser / pertunjukan
- Event / hiburan
- Buku / komik
- Game fisik / board game
- Hobi dan kerajinan
- Fitness / gym
- Olahraga / perlengkapan olahraga
- Rekreasi keluarga
- Kegiatan komunitas

### E12 — Perjalanan & Liburan

- Tiket pesawat
- Tiket kereta / bus / kapal
- Hotel / penginapan
- Transportasi lokal
- Makan saat perjalanan
- Tiket wisata / atraksi
- Dokumen perjalanan / visa
- Asuransi perjalanan
- Bagasi / perlengkapan perjalanan
- Oleh-oleh

### E13 — Sosial, Keluarga & Ibadah

- Zakat
- Infak / sedekah
- Qurban
- Donasi / bantuan sosial
- Persembahan / iuran ibadah
- Pernikahan / hadiah
- Duka cita / pemakaman
- Bantuan orang tua / keluarga
- Iuran RT/RW atau komunitas bila tidak termasuk utilitas
- Kegiatan sosial

### E14 — Keuangan, Bank & Biaya Layanan

- Biaya administrasi bank
- Biaya transfer / ATM
- Biaya kartu / tahunan
- Bunga pinjaman / kartu kredit
- Denda keterlambatan
- Biaya layanan pembayaran
- Biaya provisi / administrasi pinjaman
- Biaya investasi / broker

**Do not put loan principal here.** Principal repayment is a balance-sheet/cash-movement event, not consumption expense.

### E15 — Pajak, Dokumen & Administrasi

- Pajak penghasilan
- Pajak bumi dan bangunan
- Pajak usaha
- Denda / administrasi
- Dokumen identitas / paspor
- Perizinan
- Bea meterai
- Administrasi pemerintah
- Pajak dan dokumen lainnya

Vehicle tax should normally remain in Transportasi & Kendaraan so the vehicle's total cost is visible there; do not duplicate it in E15.

### E16 — Pekerjaan & Usaha

- Bahan baku / stok usaha
- Peralatan kerja
- Perlengkapan kantor
- Pengiriman / logistik
- Iklan / promosi
- Software kerja
- Sewa tempat usaha
- Transportasi kerja
- Biaya operasional usaha
- Pendidikan / sertifikasi kerja

The household app may include these categories, but should let users filter personal vs business purpose if business expenses become material.

### E17 — Hewan Peliharaan

- Makanan hewan
- Dokter hewan
- Obat / vaksin
- Grooming
- Perlengkapan
- Penitipan hewan

### E18 — Asuransi & Perlindungan

- Asuransi jiwa
- Asuransi kendaraan
- Asuransi rumah / properti
- Asuransi perjalanan
- Asuransi pendidikan
- Premi perlindungan lainnya

Avoid duplicating BPJS Kesehatan or insurance premiums already classified under health. The selected group should follow how the household wants to analyse the cost; only one transaction row may be counted.

### E19 — Belanja Pribadi & Lain-lain

- Belanja umum (only for items genuinely not classifiable)
- Barang kecil / kebutuhan mendadak
- Biaya tak terduga
- Kategori belum ditentukan

“Belanja umum” must not be the automatic OCR default. “Kategori belum ditentukan” should be a visible temporary state and can be excluded from category analytics until the user classifies it.

---

## 3. Proposed income taxonomy

Income should also be more descriptive than the existing five broad rows.

### I01 — Gaji & Pendapatan Kerja

- Gaji pokok
- Tunjangan
- Lembur
- THR
- Bonus kerja
- Komisi
- Insentif
- Uang makan / transport dari kantor

### I02 — Usaha & Penjualan

- Penjualan barang
- Penjualan jasa
- Pendapatan toko / usaha
- Margin / keuntungan usaha
- Pendapatan marketplace

### I03 — Freelance & Proyek

- Freelance
- Konsultasi
- Proyek sekali bayar
- Pekerjaan sampingan
- Royalti / lisensi

### I04 — Sewa & Aset Produktif

- Sewa rumah / kamar
- Sewa kendaraan / alat
- Sewa lahan
- Pendapatan aset lainnya

### I05 — Hasil Investasi & Simpanan

- Bunga tabungan / deposito
- Kupon obligasi
- Dividen
- Hasil investasi terealisasi
- Pendapatan investasi lainnya

Do not classify transfer from one’s own investment account or withdrawal of savings as ordinary income unless it represents a realized return/profit. The cash received and the income earned are different concepts.

### I06 — Hadiah, Bantuan & Dukungan

- Hadiah
- Bantuan keluarga
- Bantuan sosial
- Beasiswa / bantuan pendidikan
- Pemberian lainnya

### I07 — Refund, Pengembalian & Cashback

- Pengembalian barang
- Refund pesanan
- Klaim asuransi
- Cashback
- Reward / poin yang dicairkan
- Pengembalian biaya

Where possible, link a refund to the original expense and reduce that expense rather than inflating ordinary income.

### I08 — Penjualan Aset Pribadi

- Jual barang bekas
- Jual kendaraan
- Jual aset lainnya

Cash proceeds from selling an asset are not necessarily operating income/profit. Reports should distinguish proceeds from actual gain where the cost basis is known.

### I09 — Pendapatan Lainnya

- Pendapatan lain yang belum cocok
- Penerimaan non-rutin yang perlu ditinjau

As with expenses, avoid using “Lainnya” as the normal catch-all.

---

## 4. Separate cash movement from income/expense category

This is more important than simply adding many categories.

A household ledger needs to distinguish **cash moving into/out of a wallet** from **income earned or expense consumed**. Recommended transaction nature:

| Nature | Example | Changes wallet? | Ordinary income/expense report? |
|---|---|---:|---|
| Operating income | Salary, business revenue, interest received | Yes | Income |
| Operating expense | Groceries, fuel, utilities | Yes | Expense |
| Internal transfer | BCA → cash wallet, GoPay top-up | Yes, two wallets | No |
| Savings allocation | Wallet → savings goal | Yes, internal allocation | No |
| Debt principal received | Borrow money | Yes | No ordinary income |
| Debt principal repaid | Pay loan principal | Yes | No ordinary expense |
| Debt interest/fee | Loan interest, late fee | Yes | Expense |
| Refund / reversal | Returned purchase | Yes | Usually reduces original expense |
| Asset sale proceeds | Sell used phone | Yes | Separate proceeds / realized gain treatment |
| Owner contribution | Household member puts funds into shared pool | Yes | Separate contribution, not salary |

**Current code finding:** \`Repository.payDebt\` currently creates ordinary transaction rows in categories “Lainnya” (expense for debt paid; income for receivable collected). This will contaminate expense/income and category reports. Before adding many categories, introduce an explicit financial movement nature and update reports, budgets, filters and backup schema accordingly.

Do not solve this by inventing categories such as “Bayar Utang” under expenses. That still makes ordinary consumption reports misleading.

### Required data model direction

- Keep \`amount\` and wallet balance mutation as the cash movement.
- Add a transaction nature/classification independent of direction, or create a separately linked cash-movement record for debt/transfer/savings.
- Store the related debt ID, goal ID, source transaction ID or original expense ID when applicable.
- Reports must explicitly choose which natures count as income and expense.
- Budgets should normally measure operating expenses only, with optional views for debt servicing, taxes/fees and transfers.
- Backup JSON must preserve the new nature and relationships. Import old v1–v4 with an explicit legacy mapping, not guess missing detail.

---

## 5. Category UX for a complete catalogue

### Category picker

- Search field at the top with synonyms (e.g. “BBM”, “bensin”, “Pertalite” map to Transportasi › BBM).
- Recently used categories and pinned favourites.
- Parent groups shown as a compact list; child categories appear after tapping a parent.
- Show breadcrumbs on selection.
- If the user searches a child term, show the child and its parent.
- Use a full-width modal sheet or full screen when the tree is large. Avoid one long horizontal chip row.
- Keep the selected state and TalkBack semantics.
- Add “Tambah kategori” as an explicit action after search returns no suitable result.
- Do not make colour the only distinguishing attribute.

### Smart category defaults

- In Catat Uang, start with recent/frequent categories only when the user has a clear prior choice; never preselect a stale hidden category.
- For receipts, prefill only high-confidence suggestions; uncertain lines need confirmation.
- Show “Disarankan: Transportasi › BBM” and why (matched term “Pertalite”), not “Ditebak” with no explanation.
- A manual correction may update local synonym rules only after explicit consent and should be reversible.
- Store original OCR name and normalised name separately so learning/renaming does not corrupt history.

### Reporting and budgets

- Parent totals aggregate child rows exactly once.
- A chart of “Makan & Minum” includes child rows for grocery, dining out, food delivery, etc.
- If a child category is directly selected, show its own amount and parent context.
- A transaction has one effective category; never count it in both parent and child.
- Category merges are data migrations with a preview of affected transaction, budget and bill records.
- Category deletion is blocked while records depend on it, or uses explicit remap with a preview.

---

## 6. Backward-compatible seed/migration strategy

**Do not change or reuse existing built-in IDs 1–28.** Existing transaction rows and backups reference those IDs.

1. Create stable category keys (e.g. \`food.groceries\`, \`transport.fuel\`) independent of display label and Room numeric ID.
2. Keep current IDs and labels where possible; build a mapping from legacy IDs to proposed keys.
3. Add missing built-ins using IDs above current maximum or a dedicated category-key mapping table. Never overwrite a user's custom category that happens to occupy a reserved-looking ID.
4. Generalize current one-off \`computeBuiltinBackfill\` logic so all missing groups/children are inserted safely.
5. Preserve old categories and historical transaction references. If a category is split (e.g. old “Belanja”), do not guess which child a historical transaction belongs to.
6. Offer optional bulk reclassification with preview, count, total value and “Batalkan” path.
7. Keep one parent-child level initially. The current \`parentId\` structure and \`orderedCategoriesForPicker\` are designed for one level; adding grandchildren requires a separate tree migration and UX decision.
8. Update seed/backfill tests, backup compatibility tests and report aggregation tests before release.

### Suggested rollout

- Phase A: establish stable keys, transaction nature and alias/synonym dictionary.
- Phase B: add new parent groups and the most common children; do not migrate old IDs.
- Phase C: expand receipt and budget pickers.
- Phase D: add the remaining less-common children and optional favourites.
- Phase E: evaluate usage and prune duplicate labels only through a safe migration.

---

## 7. Minimum category test suite

- Every built-in key is unique and has one parent max.
- Parent and child use the same transaction kind (income/expense).
- No cycles or missing parent IDs.
- All seeded icon keys map to a real icon.
- All seed category IDs remain stable across releases.
- All old backup versions still import without changing old transaction category IDs.
- Parent totals equal sum of direct child transactions exactly once.
- Category merge/remap preserves transaction count and total wallet movement.
- Receipt suggestions cover Indonesian synonyms and reject ambiguous false positives.
- Unknown OCR item stays unclassified until reviewed; it does not fall back to “Belanja”.
- Debt principal, refunds, transfers and savings allocations do not pollute ordinary expense/income totals.
- Custom categories survive every built-in backfill.

---

## 8. Reference library

- [BPS household final consumption / COICOP](https://web-api.bps.go.id/download.php?f=dLW8+tSHhDt+EbLeX3JwQXBXeUlUWTNhcDJIbmVHYTVCNlgxbWNNbVZXU0JDemdFd3pHMW9PeERENjQ1QjQ1azBKRFIwbkNDSWUyS0YwOHE3ZGR6UGVRdUhqTmptWm5VY2xSUWpnKzJ5LzUyREhlbXNwZlZnMnpVL1dOZzl3cHluZE5MSkZaeTlMTVRzNjgwb0w0S0orS2ZsbGVLVGdmd3ZuSGRGWG1VOE9TdDNqc2pLZFBuWlhrQmJPT3hKNlhWUkpFQ1dnN2lENDZtZEd3UUh2bWRvVkdrYjQ0RktkTjdySURCRG43YTQyMG15a3JuaGRWbzIvUWpOYlU3Rjl0aTEyZ3hXQmRjd1JTNTJ1azdFbzBsMzVjcEdFa1Q1U3o0L0QxNUcrYm9iUHBPVHFQUTltTk5aMEZLdmwzSEl3RmNWc0JjcTVJQk5sZ1pCU0E5) — broad Indonesian household consumption classification: food, housing/utilities/fuels, furnishings, health, transport, communications, recreation, education, hospitality and other goods/services.
- [OJK Sikapi Uangmu](https://sikapiuangmu.ojk.go.id/) — local financial literacy and household budgeting references.
- [CFPB Your Money, Your Goals Toolkit](https://www.consumerfinance.gov/consumer-tools/educator-tools/your-money-your-goals/toolkit/) — supplementary household budget category checklist; adapt to Indonesian use rather than copying US-specific labels.

This is a proposed comprehensive starting taxonomy, not a tax classification or formal bookkeeping chart of accounts. Final labels should be validated with real household transactions and user comprehension tests.


---

## 9. Implemented taxonomy snapshot — 2026-12-11

The current branch implements **139 new category records** in `data/CategoryTaxonomy.kt`: 111 outgoing-side entries (including the explicit OCR review state) and 28 incoming-side entries, with ten added top-level groups and 129 child categories. The catalogue is seeded idempotently for both fresh installs and existing databases by `AppRepository.ensureSeeded()`. Historical IDs 1–28 and positive custom IDs are not reassigned; the additional built-ins use reserved negative IDs.

The receipt category suggester now uses the expanded Indonesian synonym mapping in `guessCategoryId()`. An unknown OCR line maps to **Perlu Ditinjau**, not to a guessed “Belanja” category. The Foto Struk flow blocks saving until the user chooses a real expense category for every enabled unknown line. The searchable category dialog replaces the previous long horizontal chip row.

Automated checks in `CategoryTaxonomyTest` cover unique IDs, valid icon keys, parent links, idempotent backfill, duplicate-name avoidance and preserving custom IDs. `ReceiptTest` covers common Indonesian receipt terms and the unknown-item state.

### Accounting boundary retained

The catalogue deliberately does not add ordinary “expense” categories for debt principal repayment or savings transfers, nor ordinary “income” categories for principal receivable recovery. Those are balance-sheet movements, not consumption/income. The current debt-payment implementation still writes its cash movement through existing generic transaction categories; that is a known reporting-model limitation and requires a dedicated transfer/principal transaction type before a complete accounting correction. Do not solve it by assigning a misleading ordinary category.

The 139 records are a comprehensive household starting catalogue, not a tax code or formal accounting chart. Historical categories are not bulk-reclassified.
