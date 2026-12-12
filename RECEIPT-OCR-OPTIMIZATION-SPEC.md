# Photo Receipt / OCR — Complete Optimization Specification

**Project:** Catatan Keuangan Android  
**Branch basis:** \`b41d3ecc7019ae22295a0368dc6c6be315b904a8\`  
**Date:** 11 December 2026  
**Status:** design and engineering specification only; no receipt implementation code is changed by this document.

---

## 1. Executive decision

The current Foto Struk screen already has useful basics: on-device ML Kit Latin text recognition, CameraX capture, gallery import, multi-strip overlap merging, editable line items, wallet/date/store fields, and a total-difference hint.

The next phase should turn it from a “take photo, then edit a long form” screen into a reliable receipt workflow:

**Choose source → capture/align → process → review detected fields → correct line items → verify total → save as one atomic batch → show a save summary.**

The critical requirement is trust. OCR is a suggestion engine, not the ledger authority. The user must be able to see what was detected, correct uncertain values and categories, and understand exactly what will be recorded.

## 2. Current implementation audit

Source inspected:
- \`app/src/main/java/id/catatan/keuangan/ui/Receipt.kt\`
- \`app/src/main/java/id/catatan/keuangan/util/Money.kt\`
- \`app/src/main/java/id/catatan/keuangan/data/Repository.kt\`
- \`app/src/test/java/id/catatan/keuangan/ReceiptTest.kt\`

| Current behaviour | Risk | Required change |
|---|---|---|
| \`CameraPreview\` creates a basic back-camera preview and ImageCapture. | No scan guide, focus/flash controls, crop review, rotate, zoom or capture error state. Camera bind failure is swallowed. | Build a document capture UI with visible guidance, focus/flash controls, retake and recoverable camera error. |
| Camera preview is a fixed 320dp. | It may be too short on compact phones or waste space on tall phones. | Use responsive preview aspect ratio and a compact control bar; adapt to available height. |
| Gallery import uses \`GetContent()\`. | The selected-media flow is less purpose-built than Android Photo Picker and the app may imply it can see all photos. | Use the Android Photo Picker contract where supported; request access only to the selected image(s). |
| Bitmap decode uses \`inSampleSize = 2\`. | A thermal receipt’s small characters can become too low-resolution. | Decode with bounds/orientation awareness and preserve enough pixels for OCR; downsample only after checking character pixel height. |
| OCR output is flattened into \`List<String>\`. | Text block geometry, line bounds, elements, rotation and confidence are discarded. | Preserve a structured OCR document model, including bounding boxes and confidence where provided. |
| Merchant is guessed from the first line with length >=3. | Store address, branch, cashier and slogans can be mistaken for merchant. | Merchant extraction should use header region and a confidence-based candidate list, user-confirmed. |
| Date is not parsed by OCR. | User must manually find and correct the date. | Detect date candidates and present one suggestion with confidence; retain manual date picker. |
| Total extraction uses the first line containing “TOTAL”. | May read SUBTOTAL, total discount, tax total or another total line. | Rank total candidates by semantic label, position and arithmetic consistency. |
| Product rows are parsed with a few regex patterns. | Layout differences, multiple columns, discounts, weights, refunds and OCR character errors are not represented. | Build a multi-stage parser with row geometry, token normalization, arithmetic checks and uncertain-field review. |
| Low-confidence category suggestions are not distinguished. | The user may think an incorrect category was verified. | Show “Saran kategori” with confidence/why; never silently choose the catch-all “Belanja” for unknown items. |
| Category selection is a horizontal LazyRow of all categories. | A complete taxonomy with 100+ choices becomes tedious to browse. | Searchable bottom sheet/full-screen picker with parent group, child, recent and common choices. |
| Review item has only name, qty, unit price, category and enabled. | No confidence, source line, extracted line total, adjustment, discount or user correction marker. | Add review model fields and line-level validation/errors. |
| User can uncheck a row but cannot add a missing item explicitly. | Manual corrections are constrained; deletion is indistinguishable from “not in this transaction”. | Add “Tambah barang”, “Hapus baris”, undo and “Abaikan baris” actions. |
| Save loops through individual \`addTransaction\` calls. | If item N fails after items 1..N-1 saved, user can leave with a partial receipt and only a summary count. | Add one repository-level atomic \`addReceiptBatch\` transaction, all-or-nothing. |
| Receipt UI state is local \`remember\`. | Rotation or process recreation can discard OCR review state. | Persist metadata/draft in ViewModel or Room; keep images only in an explicitly temporary cache. |
| Camera temp file is deleted on the successful decode path. | Exceptions or callback errors can leave a temp file. | Delete temp file in \`finally\`, including decode/OCR failure and cancellation paths. |
| Receipt tests cover 8 basic parser/merge cases. | No confidence, merchant/date, multi-total, tax/discount or partial-save tests. | Expand pure parser, repository integration and UI workflow tests. |

## 3. The target user experience

### Stage A — Choose capture source

Screen header: **Foto Struk**.

Show a short, precise privacy statement:

> Foto diproses di HP ini. Aplikasi menyimpan catatan barang dan transaksi, bukan foto struk. Pilih kamera atau galeri.

Buttons:
- **Foto dengan Kamera**
- **Pilih dari Galeri**

Secondary text: “Struk panjang? Kamu bisa menambahkan beberapa foto yang saling menyambung.”

Permission behaviour:
- Ask for CAMERA only after the user taps “Foto dengan Kamera”.
- If denied, explain why and keep “Pilih dari Galeri” available.
- If permanently denied, show “Buka Pengaturan HP”.
- Do not ask for full photo-library permission when the Android Photo Picker is sufficient.
- If the selected photo comes from a supported cloud media provider, explain that the provider supplies the selected file; do not claim no bytes ever travel outside the device before it is locally available.

### Stage B — Camera scan

**Capture layout**
- Preview fills the safe available area.
- A document/receipt guide frame is overlaid; guide is helpful, not a hard crop.
- Show the whole receipt where possible, with text readable.
- Controls: flash on/auto/off (if supported), focus tap, optional zoom, retake, capture.
- Clear status: “Pastikan tulisan terlihat tajam dan seluruh total terbaca.”
- Show a visible capture-state / processing indicator after shutter.
- Do not force users to align to a rigid ratio that cuts narrow or long receipts.

**Capture quality**
- Prefer CameraX ImageCapture quality configuration suitable for document text.
- Use correct image rotation/EXIF orientation.
- Do not reduce resolution blindly. ML Kit recommends sufficient pixel height for characters; its guidance says characters should ideally be at least 16×16 pixels, and focus quality has a significant effect on recognition.
- Avoid keeping camera preview frames for OCR when a high-quality still capture is available.
- Add optional crop/perspective correction after capture; preserve the original temporary file until the user accepts the crop or the session is abandoned.
- If blur/darkness is suspected, provide actionable prompts (“lebih dekat”, “lebih terang”, “jaga kamera sejajar”), not only “OCR gagal”.

### Stage C — Crop, rotate and multiple pages

After capture, show an image review screen:
- Crop/perspective handles around the receipt.
- Rotate left/right.
- Retake.
- Add another photo.
- Remove this page.
- Thumbnail strip of captured pages with order.
- A “Selesai memotret” action before OCR.
- For long receipts, guide the user to overlap the next photo with the previous one by a visible shared region, not only a text instruction.

Multi-page review:
- Keep thumbnails and page count (e.g. “Foto 2 dari 3”).
- Allow reordering and deletion before OCR.
- Merge based on normalized OCR text plus geometry/line similarity, not exact string equality alone.
- If a line appears on two adjacent strips, mark it as a possible overlap and deduplicate once, not twice.
- Show if the merge result is uncertain and let the user inspect both page snippets.

### Stage D — OCR progress

Use task-specific progress:
1. “Menyiapkan foto…”
2. “Membaca tulisan…”
3. “Menyusun barang dan harga…”
4. “Memeriksa jumlah…”

Provide Cancel. Preserve the source images while processing; delete temporary files after the OCR session is committed or explicitly abandoned.

Use an explicit state model:
- \`Idle\`
- \`Capturing\`
- \`ImageReview\`
- \`Processing\`
- \`ReviewReady\`
- \`NeedsManualReview\`
- \`SaveInProgress\`
- \`Saved\`
- \`RecoverableError\`

Avoid a single \`busy\` Boolean as the only representation of the workflow. The UI needs to know what can be retried and which data is still available.

### Stage E — Structured review

The review screen is the highest-value part of the workflow. It must make every extracted field understandable and correctable.

**Receipt header**
- Merchant / store name.
- Branch/address (optional; show only when detected).
- Receipt date and time.
- Receipt number/reference (optional).
- Payment method (optional, not inferred as wallet unless certain).
- Active space and selected wallet.
- A small thumbnail/“Lihat foto” action for current session only, if the image is still retained temporarily.

**Line-item table/cards**
Each item row:
- Checkbox / include toggle.
- Name.
- Quantity and unit.
- Unit price.
- Discount/line adjustment if detected.
- Calculated line total.
- Category suggestion and confidence label.
- “Edit” action.
- “Hapus baris” and “Tambah barang manual”.

For long items, show item name on its own row and amount details beneath; do not try to fit name, qty, price, category and amount across one horizontal line on a 360dp screen.

**Confidence and review**
- High confidence: compact suggestion label.
- Medium confidence: “Periksa” with a highlighted field.
- Low confidence: blank or “Belum dipilih”; never auto-save a guessed value as if confirmed.
- Show the original OCR string for a suspicious item in an expandable “Teks terbaca” section.
- Allow the user to compare the image crop with the parsed row.
- Highlight only the field that needs attention, not the whole receipt.

**Totals panel**
Keep separate:
- Item subtotal.
- Discount / coupon.
- Tax / PPN.
- Service charge.
- Rounding/other adjustment.
- Grand total on the receipt.
- Sum of included item rows.
- Difference between calculated and printed total.

Do not assume every receipt contains every adjustment. Fields can be optional and hidden until detected or manually added.

When totals do not match:
- Show “Jumlah barang berbeda Rp … dari total struk”.
- Explain possible causes: item missed, duplicate line, quantity wrong, discount/tax, or manual item.
- Allow save only after explicit acknowledgement or correction, according to product policy.
- Do not silently change product prices or line totals to force a match.

### Stage F — Save confirmation

Before saving, show a concise summary:
- “X barang akan dicatat sebagai Uang Keluar”
- Grand total.
- Date.
- Wallet nickname and current space.
- Store.
- Number of rows excluded.
- Difference from receipt total, if any.
- Button: **Simpan X Barang**.

During save:
- Disable repeated taps.
- Show progress and do not navigate away before the database transaction finishes.
- Use a unique draft/session ID to prevent duplicate save if the UI re-enters after interruption.
- Save all transactions and related price entries within one Room database transaction.
- Update the wallet balance in the same transaction.
- If validation fails, roll back every row, preserve the review and identify the invalid line.
- If the save succeeds, show a receipt summary and actions “Lihat catatan”, “Scan struk lagi”, “Kembali ke Beranda”.
- If save is interrupted, query by receipt draft/session ID before retrying; do not duplicate saved rows.

**Critical repository change**
Introduce one operation with a contract similar to:

\`\`\`kotlin
suspend fun addReceiptBatch(
    receipt: ReceiptDraft,
    items: List<ReceiptLineDraft>,
    idempotencyKey: String
): ReceiptSaveResult
\`\`\`

The actual model names may differ. The important property is that merchant/date, every transaction, price history, wallet balance updates and receipt batch identity commit or roll back together.

## 4. OCR / parsing pipeline

### 4.1 Image input

- Use the system Photo Picker where possible.
- Normalize EXIF rotation before OCR.
- Check input dimensions and character pixel height.
- Do not decode every image at half resolution by default.
- Use bounds-aware decoding to avoid out-of-memory on very large images.
- Apply crop/perspective correction to a copy; keep original in temporary storage until session completion.
- Consider simple grayscale/contrast enhancement only when it can be undone and is evaluated on a representative dataset.
- Use a robust file lifecycle: create → process → close recognizer → delete in \`finally\`.

### 4.2 Keep structured ML Kit output

Do not flatten the result immediately into strings. Keep:
- Page ID.
- Text block ID and text.
- Line ID, line text and bounding rectangle.
- Element text and bounding rectangle where available.
- Confidence if supplied.
- Rotation/angle where available.
- Normalized coordinates relative to the image.

This enables column detection (description / qty / unit / amount), highlighted review, line ordering and merging overlapping pages.

### 4.3 Parser stages

1. Normalize OCR text: whitespace, currency markers, Indonesian number separators, common OCR confusions such as O/0 and I/1 only where context supports correction.
2. Identify the receipt header: merchant, branch, date/time, receipt number.
3. Identify monetary rows: item description, quantity, unit, unit price, line total.
4. Identify summary rows: subtotal, discount, voucher, tax/PPN, service, rounding, total, paid, change.
5. Build row relationships using bounding-box columns and vertical proximity.
6. Calculate expected line totals and summary totals.
7. Compare detected totals and flag contradictions.
8. Produce confidence per field and a review queue.

### 4.4 Total extraction

The current “first line containing TOTAL” algorithm is not sufficient. It can choose “SUBTOTAL” or another label containing the word TOTAL.

Use semantic ranking:
- Grand total / TOTAL BAYAR / TOTAL TAGIHAN: highest candidate.
- Subtotal / SUB TOTAL: never treat as grand total when a later total exists.
- Total discount / total tax: never treat as purchase grand total.
- Tunai / cash / bayar / payment received: payment tender, not grand total.
- Kembali / change: not grand total.
- Use line order and arithmetic consistency as supporting signals.

If two candidates still tie, require user review.

### 4.5 Quantity, unit and price

Support patterns seen in Indonesian receipts:
- \`BERAS 5KG 52.000\`
- \`GULA PASIR 2 x 17.500\`
- \`AQUA GALON 2 19.000 38.000\`
- \`TELUR 1,5 KG 42.000\`
- \`MINYAK GORENG 2PCS 36.000\`
- \`DISKON PRODUK -5.000\`
- \`PROMO BUNDLING\`
- item name on one line and price/qty on the adjacent line.

Treat quantity, unit price and line total as separate fields. Do not assume the last number is always the unit price. Negative rows should only be accepted when a recognised discount/refund/adjustment context exists.

### 4.6 Merchant and date

- Merchant candidate is normally in the upper portion, but logos, addresses and branch codes may appear first.
- Date parser must support common Indonesian receipt formats (DD/MM/YYYY, DD-MM-YY, YYYY-MM-DD, month text, time next to date).
- Validate calendar dates and reject future/implausible dates unless the user confirms.
- Show the detected date as a suggestion; keep a date picker for correction.
- Do not invent a merchant/date when none is reliable.

### 4.7 Category suggestions

Replace \`guessCategoryId(name): Int\` with a suggestion result, e.g.:

\`\`\`kotlin
data class CategorySuggestion(
    val categoryId: Long?,
    val confidence: Float,
    val matchedTerms: List<String>,
    val needsConfirmation: Boolean
)
\`\`\`

- Use word boundaries/token normalization and a curated synonym dictionary, not broad substring matching alone.
- Use product terms and category taxonomy aliases in Indonesian.
- Use merchant context only as a weak additional signal. A supermarket can sell medicine, fuel vouchers or home items; store name alone must not decide the category.
- If low confidence or no match: leave category unselected and ask the user.
- Never silently set unknown OCR lines to “Belanja”.
- Learn from explicit user corrections only if a local, privacy-preserving rule store is designed and the user can inspect/delete it.

## 5. Category picker inside receipt review

With a comprehensive category taxonomy, horizontal category chips will not scale.

Use a modal bottom sheet or full-screen category picker:
- Search at the top.
- “Baru dipakai” and “Sering dipakai” shortcuts.
- Top-level groups as expandable rows.
- Child choices show breadcrumb (e.g. “Transportasi › BBM”).
- Show selected category and action “Pilih”.
- Keep “Belum yakin — pilih nanti” where product policy allows saving an uncategorized item.
- Do not require horizontal scrolling to discover a category.
- Use stable IDs as keys and preserve the scroll/search state when returning to the receipt.

## 6. Receipt data model

Recommended logical model (adapt to the existing Room schema; do not copy blindly):

**ReceiptDraft**
- id / idempotencyKey
- merchantName, merchantAddress?, receiptNumber?
- date, time?
- printedSubtotal?, printedDiscount?, printedTax?, printedService?, printedTotal?
- currency (IDR initially)
- walletId, space, enteredBy
- processingStatus and createdAt/updatedAt

**ReceiptPage**
- id, receiptDraftId, pageIndex
- temporaryUri or cache token, crop/rotation metadata
- processing status
- image should remain temporary and be removed when draft is saved/abandoned

**ReceiptLineDraft**
- id, pageId, sourceLineIds
- rawOcrText
- normalizedName
- quantity, unit, unitPrice, lineDiscount?, lineTotal
- suggestedCategoryId?, confirmedCategoryId?
- confidence per field
- included, editedByUser, validationErrors

**ReceiptAdjustment**
- type (discount/tax/service/rounding/other)
- label, amount, sign
- sourceLineId?

A first release does not need every field exposed at once, but the data model should not force all totals into one guessed \`receiptTotal\` value.

## 7. Privacy, errors and recovery

- The user-facing privacy statement must match actual implementation.
- Use a temporary cache directory with a predictable prefix and strict cleanup.
- Delete all temporary page files after save, cancel, error recovery or draft expiry.
- Never add INTERNET permission just for OCR if the product promise is on-device.
- Do not log OCR text, receipt totals, merchant names or raw image paths to crash logs.
- On OCR failure, preserve the page and offer: retake, crop, rotate, add brighter photo, choose another image, or manually enter items.
- On partial/low-quality OCR, show all raw text for manual rescue; do not discard everything.
- If the app is killed mid-scan, restore the draft state and clearly indicate whether temporary source images are still available.

## 8. Test and benchmark matrix

### Parser unit tests
- Indonesian thousands separators and \`Rp\` prefix.
- Quantity formats (1x, 2 x, 2PCS, kg/gram/litre).
- Separate quantity, unit price and line total columns.
- Subtotal vs grand total; tax/PPN; service; discount; voucher; rounding.
- Cash received and change must not be confused with total.
- Date formats and invalid dates.
- Merchant header with address, phone and cashier lines.
- False positives caused by words such as “TOTAL” embedded in a product name.
- OCR character errors and spaces within digits.
- Multi-column and wrapped product descriptions.

### Repository integration tests
- A receipt with N rows commits all rows and all price entries.
- Inject a failure on an item: no transactions, price entries or wallet changes remain.
- Retrying the same idempotency key does not duplicate rows.
- One wrong-space wallet rejects the whole batch.
- Negative/zero quantity, invalid amount and overlarge totals are rejected safely.

### Device tests
- Thermal receipt, faint ink, folded receipt, curled receipt, skewed receipt.
- Low light, glare, motion blur, flash on/off.
- Long receipt with 2–4 overlapping photos.
- Small fonts, dense item lists, barcodes and QR codes.
- Receipts from minimarket, supermarket, restaurant, pharmacy, petrol station, marketplace parcel and utility bill.
- 360dp phone, large font, landscape and TalkBack.

### Metrics to collect before setting targets
- Merchant detection accuracy.
- Date detection accuracy.
- Line-item precision/recall.
- Quantity/price exact-match rate.
- Grand-total exact-match rate.
- Category suggestion acceptance rate and correction rate.
- Percentage of receipts needing manual intervention.
- Median time from capture to review and review to save.
- Duplicate-save rate and partial-save rate (target must be zero).
- OCR processing time by image size/device class.

Do not invent accuracy percentages before collecting a representative Indonesian receipt test corpus.

## 9. Reference library

- [ML Kit Text Recognition v2 for Android](https://developers.google.com/ml-kit/vision/text-recognition/v2/android) — image quality/resolution, text blocks/lines/elements, bundled vs unbundled model.
- [Android Photo Picker](https://developer.android.com/training/data-storage/shared/photo-picker) — secure selection of chosen photos/videos without broad media-library access.
- [CameraX ImageCapture](https://developer.android.com/media/camera/camerax/take-photo) — capture to file or in-memory buffer.
- [CameraX configuration](https://developer.android.com/media/camera/camerax/configuration) — capture modes, resolution and use-case configuration.
- [Expensya receipt capture](https://www.expensya.com/en/solutions/mobility/) — multi-page scan, crop, rotate and add-new-page visual pattern.
- [Bokio digital receipts](https://www.bokio.se/blogg/arkivering-av-bokforing-digitalt-eller-pa-papper/) — crop and category selection example.
- [ScanMate concept UI](https://dribbble.com/shots/26355130-ScanMate-Smart-Receipt-Expense-Tracker-App-UI) — review-details and save separation; concept inspiration only.

**Release gate:** no “Foto Struk siap produksi” claim before all-or-nothing batch save, parser tests, representative real receipt tests and at least one physical Android device walkthrough pass.


---

## 10. Implemented source changes — 2026-12-11

The current branch has implemented the following source-level improvements:

- Gallery selection supports one batch of up to eight images and processes them sequentially.
- Camera and gallery images use a two-pass bounds decode and are downsampled so the longest side is at most approximately 2,600 px before OCR. Temporary bitmaps are recycled after recognition.
- ML Kit callback handling checks cancellation state; OCR no longer assumes every task callback is still active.
- The total-line heuristic ignores lines containing `SUBTOTAL` and accepts only a positive parsed total.
- Every enabled item is validated before saving. Quantity × unit-price and the grand total use overflow-checked arithmetic.
- The whole receipt is stored through one Room transaction: wallet sufficiency is checked once against the aggregate, then all transaction rows and price-history rows are inserted together. If validation fails, no item or balance change is committed.
- An unknown product maps to **Perlu Ditinjau**. The user must assign a category before the save action can proceed.

### Still outstanding before calling the OCR feature production-ready

The current source does **not** yet implement perspective correction, manual crop/rotate, EXIF-orientation regression coverage, merchant/date/tax/discount parsing, duplicate receipt idempotency keys, line confidence review, or a durable draft that survives process death. These remain in the specification backlog.

The all-or-nothing database path and parser/category rules are unit-testable, but real thermal-paper, skew, blur, glare, long-overlap and low-memory cases still need a representative Indonesian receipt corpus and a physical-device walkthrough. Do not report OCR accuracy or production readiness before those tests exist.


## 11. Camera orientation and capture UX — 2026-12-11

Additional implementation after section 10:

- JPEG EXIF orientation is read before OCR. The decoder applies mirrored, transverse, 90°, 180° and 270° transformations before ML Kit sees the bitmap.
- CameraX now uses maximize-quality capture with JPEG quality 95; decode still downsamples before OCR to control memory.
- The camera preview has an alignment frame and a short instruction to keep every receipt edge inside it.
- Camera actions expose 48dp minimum control height and prevent repeated capture while busy.
- OCR cancellation is propagated rather than swallowed; recognizer and temporary bitmap cleanup remain in `finally`.
- Legacy backup validation uses checked multiplication for quantity × unit price, rejecting overflow rather than relying on wrapped `Long` arithmetic.

These are code-level changes. Physical-device checks across different camera vendors and gallery providers are still required. Manual crop/rotate handles, perspective correction, per-line confidence overlays, merchant/tax/discount extraction, retry idempotency and process-death draft restoration remain backlog items.
