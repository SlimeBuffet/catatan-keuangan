# UI/UX Audit & APK Optimization Roadmap

**Project:** Catatan Keuangan Android  
**Repository:** \`SlimeBuffet/catatan-keuangan\`  
**Audit branch:** \`fix/financial-core-hardening\`  
**Audit basis:** commit \`b41d3ecc7019ae22295a0368dc6c6be315b904a8\`  
**Date:** 11 December 2026  
**Method:** static review of Kotlin/Compose, theme, navigation, data/catalog and product specifications. This is not a rendered visual audit: no APK was installed, no emulator or physical phone was available, and no screenshots were captured. Any issue involving actual clipping, color appearance, camera quality, keyboard overlap, or animation must be confirmed in a device test.

---

## 1. Executive assessment

The app has a clear product identity: an offline-first household cashbook, Indonesian everyday language, shared/personal money spaces, Rupiah formatting, and a compact left drawer. The current “Kontemporer” direction (Navy / Slate / light blue / white surfaces, Outfit + Work Sans) is a reasonable foundation. It should be refined rather than replaced wholesale.

The highest-value next release is not a decorative redesign. It is a **trust and task-completion redesign**: make it obvious what the user can do, what a financial number means, which money space is active, whether a receipt was read correctly, and whether a write actually completed.

### Priorities

| Priority | Area | Why it matters | Expected deliverable |
|---|---|---|---|
| P0 | Receipt transaction integrity and review | One receipt may create many ledger rows; a partial write is financially confusing. | Atomic batch save, explicit review, clear error recovery. |
| P0 | Cash movement vs income/expense meaning | Debt principal and internal movements should not distort the household’s income/expense report. | Separate transaction nature from cash direction. |
| P0 | Official logo and asset permission gate | A logo can be genuine but still used in the wrong variant or without the rights required for publication. | Audited brand registry and approved assets only. |
| P1 | Navigation, active-space clarity, and back behaviour | The same category or wallet can exist in multiple spaces; a wrong space can lead to wrong data entry. | Consistent navigation policy and always-visible space context. |
| P1 | Accessibility and adaptive layout | Text, touch targets, keyboard, and system bars must work on small and large Android devices. | 48dp interaction targets, 12sp+ body text, lifecycle-aware state, insets. |
| P1 | Category discovery and OCR suggestions | A very large category tree should not become a long row of chips. | Searchable hierarchical picker and confidence-based suggestions. |
| P2 | Visual polish, motion, and report interaction | These improve perceived quality after the core task is safe. | Tokenized component library, subtle motion, richer charts. |

### Strengths to preserve

- Clear Indonesian labels: **Masuk, Keluar, Sisa**, not accounting jargon.
- Rupiah values use integer amounts and Indonesian thousands separators.
- The light design system uses measured contrast tokens rather than depending on Material defaults.
- The current drawer intentionally keeps a short primary menu and puts less-used screens under “Lainnya”.
- The app has explicit empty/loading states in some flows and confirmation dialogs for destructive actions.
- The offline-first privacy promise is differentiated and should remain visible in relevant screens.
- Brand logo lookup already exists through \`BrandLogoOrChip\`; it needs a more complete asset/permission model rather than being discarded.

---

## 2. Current implementation findings

These findings are based on source inspection, not visual screenshots.

| Finding | Current evidence | Risk / recommendation |
|---|---|---|
| Flow state is collected with \`collectAsState\` across the app. | \`MainActivity.kt\`, \`ScreensHome.kt\`, \`Forms.kt\`, \`Reports.kt\`, \`ScreensBills.kt\`, \`ScreensBudget.kt\`, \`SettingsScreens.kt\`. | Prefer \`collectAsStateWithLifecycle\` for Android UI state. Collection should respect foreground lifecycle and reduce unnecessary background work. |
| User-entered UI state mostly uses \`remember\`; no \`rememberSaveable\` usage was found in the reviewed screen files. | Form, receipt and filter states are held locally in composables. | Draft entries, filters, selected dates, receipt review and camera workflow can be lost on rotation/process recreation. Move durable drafts to ViewModel/Room or use saveable state for small fields. Never save raw receipt images in saved-state bundles. |
| App does not explicitly enable edge-to-edge or declare resize behaviour. | \`MainActivity.kt\` has no \`enableEdgeToEdge()\`; Manifest activity has no explicit \`windowSoftInputMode="adjustResize"\`. | Target SDK is 36. Android 15+ enforces edge-to-edge for apps targeting API 35+. Add safe inset handling and IME handling, then test system bars, gesture navigation and keyboards. |
| UI copy is hardcoded in Kotlin. | \`strings.xml\` contains only \`app_name\`. | Move user-facing strings into resources. This centralizes Indonesian copy, TalkBack labels, plurals, validation messages and future localization. |
| Custom interactive controls need a semantics pass. | Several icon/category/color elements use custom clickable boxes; only selected screens have test tags and semantics. | Add role, selected state, state description, labels and minimum touch bounds. Make sure an action is not discoverable only by color or gesture. |
| Drawer is the only primary navigation structure. | \`ModalNavigationDrawer\` with 9 primary destinations and “Lainnya”. | Keep the product’s no-bottom-navbar decision on compact phones. Use a permanent drawer or navigation rail on larger widths rather than stretching phone layouts. |
| A number of screens use horizontally scrolling chips for choices. | Space switcher, wallet selector, category selector, filters and receipt categories use \`LazyRow\`. | Horizontal chips are fine for small sets, but are inefficient for 60+ icons or 100+ categories. Use search + a grouped selector for large taxonomies. |
| Logo display is fixed to a circular 40dp container. | \`BrandLogoOrChip\` scales any asset to about 72% of 40dp. | Wide bank wordmarks and product lockups become too small. Use aspect-ratio-aware rounded containers and official icon/wordmark variants. |
| Some chart information is primarily visual. | Custom Canvas bar/donut charts in \`Reports.kt\`. | Expose values, category names, trend descriptions and equivalent accessible rows/table. Colour alone must not carry meaning. |
| Most lists need a stable-key/content-type audit. | Multiple \`LazyColumn\`/\`LazyRow\` item lists use dynamic financial records. | Add stable IDs as keys and content types where list items are heterogeneous. Confirm scroll position and edit state remain stable after insert/delete/reorder. |

### Design-system decision

Keep the present Arah C visual foundation for the next implementation pass:

- Navy \`#0F172A\` as the primary action and navigation anchor.
- Slate \`#334155\` as secondary emphasis.
- Blue accent \`#0369A1\` for positive/incoming information and links.
- Light neutral surface \`#F8FAFC\`, white cards and restrained border \`#E2E8F0\`.
- Red \`#DC2626\` for outgoing/error/destructive state, with \`#B91C1C\` for small red text on pale-red surfaces.
- Outfit for headings/large money values; Work Sans for body copy.
- Keep category and brand colours as data accents; never use them as large UI backgrounds or as the only status cue.

Do not introduce gradients, random provider colours, decorative illustrations, or a second design language into existing screens. Make the same component look and behave the same throughout the app.

---

## 3. Global experience specification

### 3.1 The money-space context must never be ambiguous

The active space is a critical financial context, not a decorative filter.

**Required behaviour**
- Put a clear “Uang Bersama” / “Uang Pribadi Suami” / “Uang Pribadi Istri” indicator near the top of every screen that reads or writes space-scoped data.
- Keep the selected space visible after navigation, and show it again inside entry confirmations.
- When a user changes space, reset or reload the related filters, wallet selection, category suggestion and draft scope deliberately. Do not silently keep a wallet from the previous space.
- In create/edit forms, show the active space beside the wallet field and repeat it in the final save review when the action has material impact.
- Never provide a UI that suggests one person’s private wallet can pay a bill or transaction belonging to another space.

**Acceptance criteria**
- Every space-scoped screen makes the current space visible without opening a menu.
- Changing space cannot leave the previously selected wallet silently selected if that wallet belongs elsewhere.
- Automated tests cover space switching during unsaved form and receipt review.
- A wrong-space write must be rejected in the repository even if the UI filter is bypassed.

### 3.2 Navigation and back stack

Current drawer navigation uses a \`popUpTo("beranda")\` policy, while screen callbacks navigate directly. This can produce different back-stack behaviour depending on how the destination was opened.

**Required behaviour**
- Define one navigation helper for all app destinations. A drawer destination should open as a top-level destination; a task screen such as “Catat Uang” or “Foto Struk” should behave like a task and return to the screen that launched it.
- Back from a task screen should return to the source screen. Back from a top-level destination should follow a documented policy, not create repeated copies of Beranda.
- Do not close a partially completed receipt or financial form without warning if its draft has changed.
- On medium/expanded windows, adapt the drawer into a permanent drawer or rail while preserving the same destination model.
- Add clear selected state and TalkBack labels to all navigation destinations. Do not rely on icons alone.

**Acceptance criteria**
- Test all 12 destinations from drawer, from home shortcuts and from cross-screen links.
- Repeated taps on one drawer item do not create duplicate destinations.
- Back, Up, system back gesture and app relaunch give predictable results.
- A dirty form has explicit “Simpan draft”, “Buang perubahan” or “Lanjutkan mengedit” choices as appropriate.

### 3.3 Edge-to-edge, keyboard and responsive layout

Target SDK 36 means the app must be designed for modern system bars and cutouts.

**Required behaviour**
- Enable edge-to-edge in the Activity.
- Handle system bar, display cutout and IME insets; set \`windowSoftInputMode="adjustResize"\`.
- Use the Material 3 Scaffold inset contract consistently. Do not add padding twice or let the list draw under the navigation bar.
- Keep primary save/confirm actions visible above the keyboard, either with an appropriate bottom action area or scroll-to-focused-field behaviour.
- Test at compact widths (360dp, 393dp), medium width (600–840dp) and expanded width (840dp+).
- At wider widths, use a content max-width and two-pane arrangements where it materially helps; do not stretch line-item forms to the full tablet width.

**Acceptance criteria**
- No field, button, dialog action or list item is obscured by system bars or the IME.
- Landscape and split-screen are usable.
- A receipt review can scroll to the last item and reach Save even with the keyboard open.
- Layouts remain usable at system font scale 1.0, 1.3 and 1.5.

### 3.4 Typography, contrast and touch

- Body text: target 14–16sp for ordinary content; avoid information-bearing text below 12sp. Calendar numerals may require a compact treatment, but selected day, date summary and events must remain available in readable text.
- Primary amount: use adaptive sizing and allow wrapping/two-line layout if needed; do not shrink a money value into illegibility.
- Status: combine colour with label and shape/icon (“Aman”, “Hampir habis”, “Lewat batas”), not colour alone.
- Interactive target: at least 48×48dp even when the visible glyph is smaller.
- Maintain at least 4.5:1 contrast for normal text, and at least 3:1 for large text and meaningful non-text controls/graphics where applicable.
- Support display/font scaling and avoid clipping fixed-width amounts.

**Acceptance criteria**
- TalkBack can identify each button, icon action, selector, chart and selected item.
- Selected/unselected state is announced for chips and category choices.
- Users can complete all critical workflows without swipe-only actions.
- Colour contrast is measured from actual rendered pairs after opacity, overlay and disabled states are applied.

### 3.5 Loading, empty, error and confirmation states

Every async action needs four distinct states:
1. Loading: progress indicator plus task-specific wording.
2. Success: what was saved, how many items, where it was saved.
3. Recoverable error: preserve all input; show the exact issue beside the relevant field or section.
4. Empty: explain why the section is empty and give the next useful action.

Avoid generic “Gagal” snackbars where the user cannot tell what failed. Avoid reporting success after partial save. Destructive actions need a confirmation that says what data is removed and what happens to linked financial records.

### 3.6 Reusable component system

Create a documented component inventory before restyling each screen:

- \`ScreenHeader\`: title, short context, optional action.
- \`SpaceHeader\`: active shared/personal-space indicator.
- \`MoneyHero\`: amount, direction/context label, period and explanatory note.
- \`MoneySummaryRow\`: Masuk, Keluar, Sisa.
- \`FinancialListRow\`: consistent icon/logo, primary label, secondary metadata, right-aligned amount.
- \`StatusPill\`: label + icon + accessible state description.
- \`SearchableCategoryPicker\`: category tree, search, recent/frequent options, parent/child context.
- \`WalletPicker\`: approved logo or neutral provider icon, nickname, account owner/space and balance.
- \`LoadingSkeleton\`, \`EmptyState\`, \`InlineError\`, \`UndoBanner\`.
- \`MoneyAmountField\`: numeric keyboard, Indonesian Rupiah formatting, helper/error and max-value handling.
- \`ConfirmFinancialActionDialog\`: source, destination, amount, date, space and the effect on the ledger.

Each component must have previews for normal, selected, error, loading, disabled, long text, large font and narrow width.

---

## 4. Screen-by-screen audit and optimization

### 4.1 Beranda

**Goal:** in a few seconds, answer “berapa sisa uang bulan ini?” and “apa yang harus saya lakukan sekarang?”

- Keep Sisa Bulan Ini as the dominant number. Add period label and one short explanation of the calculation. Make a negative or near-zero result explicit instead of relying on colour.
- Keep the Masuk / Keluar summary close to Sisa; do not compete with too many equal-sized cards.
- Keep two primary actions: “Catat Uang Masuk” and “Catat Uang Keluar”. These actions should open the relevant preselected form.
- Display the active money space, current month and one clear budget/bill warning group. Limit the number of urgent alerts and provide a route to see all.
- Keep recent transactions concise; each row should show merchant/note, category, wallet, date and amount without excessive metadata.
- If the account has no wallets or no transactions, use a specific empty state and the matching CTA.
- Provide an explanatory detail path for how Sisa is derived (opening balance + masuk − keluar; internal transfers and saving allocations are not ordinary income/expense).

**Acceptance criteria:** users can start a new income/expense entry in at most two taps; the primary balance never gets clipped at long values or large font size.

### 4.2 Riwayat Uang

- Default to newest first, grouped by date with daily incoming/outgoing subtotals.
- Search should include note, merchant, item name and category.
- Filters should be visible and removable: date range, Masuk/Keluar, owner/recorder, wallet, category, space.
- Show result count and active filters; offer “Hapus filter”.
- Empty states must distinguish “belum ada catatan pada periode ini” from “tidak ada hasil yang cocok dengan pencarian”.
- Provide edit, duplicate and delete actions with clear affordances and undo where safe.
- Retain scroll position when returning from edit.

**Acceptance criteria:** any active filter can be identified and cleared; the visible sum is clearly labelled as a filtered subtotal, not the whole month.

### 4.3 Kalender

- Preserve the real calendar grid and Monday–Sunday order.
- A day cell should not encode multiple meanings using tiny dots alone. Use one number, a compact event marker and a selected-day summary below the grid.
- Selected-day header should show the full date and day name; preserve the chosen date when moving between months if that date exists, otherwise explain how selection changes.
- Holiday and collective-leave markers need a legend and text description below the calendar. A red date must not imply a holiday without a label.
- Include “Catat uang pada tanggal ini” with the date explicitly shown in the form.
- Screen reader should announce day, date, selected state and transaction presence.

**Acceptance criteria:** calendar remains understandable at larger font scaling, TalkBack can inspect dates, and the selected day is not silently reset on month navigation.

### 4.4 Batas Belanja

- Keep the monthly summary, but show total limit, spent, remaining and carried-in amount separately.
- Each budget card should show category path (e.g. “Kendaraan › Bensin”), limit, spent, remaining, progress and status label.
- Different budget records for the same category but different owner/space must remain isolated; the recent code change keys the metrics by budget row ID and computes spending by that row’s space. Add tests for duplicate category/space combinations and the “Semua” aggregate.
- “Minggu” must define exactly whether it means remaining current week or current calendar week and label the period accordingly.
- Explain rollover with a short expandable note; do not silently add prior-month balance to a limit.
- The “Belum ada batas” list should have search and grouped categories. The user should not need to scroll a very long row of chips.
- Suggest limits only from the same space and owner. Clearly label suggestions as calculated from previous recorded spending, not as a recommendation from a bank.
- Over-budget dialog must offer actions that actually exist. Do not label “ambil dari kategori lain” unless the app really transfers or reallocates a budget.

**Acceptance criteria:** adding/editing/deleting one budget cannot affect another owner/space; every displayed amount can be traced to the selected budget record.

### 4.5 Dompet, Bank & E-Wallet

- Make account nickname the primary label and brand logo/name secondary; do not assume the user has only one BCA or one DANA account.
- Display owner and space separately (Suami/Istri/Bersama; Uang Bersama/Pribadi).
- Show bank/e-wallet logo at a readable size, using a correct official asset variant; do not put a wide wordmark into a tiny circular crop.
- Group by Bank, E-Wallet, Tunai and Lainnya; show subtotal and overall total with the active space.
- “Tambah”, “Pindah”, “Top Up”, “Tarik Tunai”, “Setor Tunai” should be explicit actions with clear source and destination.
- Make manual balance edits visibly different from real transactions. Confirm before overwriting a manually maintained balance and explain how the adjustment affects history.
- Do not show Top Up for accounts for which that action does not make sense.
- A wallet with a zero or negative balance should remain visible and clearly labelled; do not hide accounts with empty balances.

**Acceptance criteria:** every transfer shows source, destination, amount and date before confirmation; it changes wallet balances but not ordinary income/expense reports.

### 4.6 Tagihan Bulanan

- Group status into Terlewat, Jatuh tempo, Akan datang and Terbayar; do not rely on colour alone.
- Each bill row: provider logo/name, bill label, expected amount, due date, active/pause status and owner/space.
- The payment confirmation must show the wallet, the exact amount, active space, and whether the amount will reduce the wallet balance and add a transaction.
- Bill payment should be idempotent per bill/month; after save, show “Sudah dibayar” and offer a receipt/details route.
- If a bill’s amount changes month to month, distinguish expected amount from actual paid amount.
- Be clear that reminders currently displayed inside the app are not necessarily scheduled Android notifications. Do not promise H-3/H-1 notifications until they are implemented and tested.
- Deleting a bill should explain whether old payment history stays.

### 4.7 Cita-cita / Tabungan

- Show target amount, amount accumulated, remaining target and completion progress.
- “Setor” is a transfer/allocation from a wallet into a goal, not ordinary Keluar. The UI must explain this before save.
- Show deposit history, date and source wallet.
- On delete, state exactly what happens to the accumulated funds; preserve the current data-conservation policy that deposits are returned to their source wallet, and test it.
- Do not show a completed goal only through a green colour.

### 4.8 Utang & Pinjaman

- Split “Saya berutang” and “Orang berutang kepada saya” into distinct, clearly labelled tabs or filters.
- Show principal, paid-to-date, remaining amount and due date. Overdue status needs explicit wording.
- Payment flow must show “Bayar utang” or “Terima pembayaran piutang”, wallet, space, date and amount.
- A principal repayment is not ordinary household consumption/income. Current \`Repository.payDebt\` writes debt principal into ordinary category “Lainnya” as \`keluar\` or \`masuk\`. This distorts spending/income and category reports. This needs a separate cash-movement nature (see the category spec) before production reporting can be trusted.
- Interest, penalty, admin charges and fees are real costs; distinguish them from principal.
- Show debt payment history and provide a correction route with ledger reversal, not an untracked edit.

### 4.9 Laporan Uang

- Add an explicit reporting period and active space to every chart.
- Provide at least one text summary before the chart: “Keluar bulan ini Rp…” and the largest expense categories.
- Every chart must have a non-colour equivalent: legend, amounts, labels and accessible description/table.
- Tapping a donut segment should filter the transaction list and show the selected category name, amount and share.
- Make the difference between “income”, “expense”, internal transfer, savings allocation, debt principal and refund visible.
- Avoid calculating “saldo awal” from current wallet total if historical manual balance changes/adjustments can occur during the period; use a ledger opening-balance calculation with explicit adjustment semantics.
- Price history should show unit, pack/size/variant and source to avoid comparing apples with oranges.

### 4.10 Catat Uang

- Show direction and active space at the top.
- Use a short progressive form: amount → category → wallet → date → note. Keep optional fields collapsed until needed.
- Category selection should be searchable and hierarchical; display the category path for children.
- Wallet list should only show wallets valid for the active space and should not default to a stale wallet from a previous entry.
- Keep the save action visible above the keyboard.
- On validation error, retain all entered fields and scroll to the invalid field.
- Edit mode must load the saved data before showing editable controls; if loading fails, do not render a blank/default form as if it were ready.
- Changing the direction must reset an incompatible category and explain why.
- Duplicate entry should be clearly separated from Save, so users do not create duplicate transactions accidentally.

### 4.11 Kelola Kategori

- The current add-category dialog combines name, direction, parent, a 61-option icon grid and colour picker in one vertically scrolling dialog. The icon grid uses custom clickable boxes; selected/role semantics need attention.
- Move to a full-screen editor or a well-sized bottom sheet with progressive sections: name/type → parent → icon → optional colour → preview.
- Keep built-in category names stable unless migration/alias is carefully planned. User-defined categories must remain intact.
- Search should filter both category names and synonyms, and show the parent context.
- Do not require a custom colour for a useful category; default icons/colours should be sufficient.
- Prevent duplicate/near-duplicate categories, and make it easy to merge categories only with an explicit, reversible migration.

### 4.12 Pengaturan, Backup, Login and Invite

- Break the long settings page into titled groups: Mode & Ruang, Profil & Keamanan, Salin/Pulihkan Data, Preferensi, Tentang.
- Put the offline privacy promise next to backup and invite language.
- Backup import needs: selected file name, backup version/date if available, data counts, warning that current data is replaced, confirmation, progress, success summary and failure recovery.
- Backup export needs a completion message plus file name/location. Do not describe it as cloud sync.
- Login and PIN screens need clear error/recovery guidance. Offline-first means account recovery may be impossible without a backup; say this before users depend on the app.
- Invite text must state plainly that the app is offline and the link does not create multi-device sync.
- Use password visibility controls with accessible labels and ensure loading prevents multiple submissions.
- Display app version and useful support/diagnostic export without exposing private financial data.

---

## 5. Prioritized implementation roadmap

### P0 — before any APK is called release-candidate

1. Receipt review and batch save become financially atomic.
2. No silent category fallback to “Belanja” for uncertain OCR items.
3. Debt principal, refunds, internal transfers and savings allocations are not counted as ordinary income/expense.
4. Logo registry distinguishes official asset source from permission/usage approval; unapproved assets are not shipped in a public build.
5. Fix edge-to-edge, keyboard and safe-inset behaviour on target SDK 36.
6. Confirm all destructive and financial actions show the correct space, wallet and amount.
7. Add TalkBack semantics to all custom controls, graphs and brand/logo components.

### P1 — before broad household use

1. Replace lifecycle-unaware state collection with lifecycle-aware collection where appropriate.
2. Save user drafts and important filter state; ensure receipt review survives activity recreation.
3. Add searchable category picker with one-level hierarchy and recent/frequent selections.
4. Normalize reusable form/list/card components.
5. Add stable keys and content types to dynamic lazy lists.
6. Move UI copy to string resources and add plural formatting.
7. Add adaptive drawer/rail layouts for medium and expanded windows.
8. Add chart summaries and accessible data table/rows.
9. Add undo/correction for financial entries where the ledger allows it.
10. Add visual previews for 360dp/393dp/600dp/840dp+ and font scale 1.0/1.3/1.5.

### P2 — quality and delight

1. Subtle motion for screen transitions, saving, status changes and chart selection; observe system reduced-motion settings.
2. Haptic confirmation for high-confidence actions only; never make haptics the only feedback.
3. Home screen shortcuts and optional quick actions.
4. More nuanced empty states and onboarding tips.
5. Dark theme only if designed and tested as a complete palette; do not just invert current colours.
6. Baseline Profiles and macrobenchmarking of first launch, home, transaction save, history scroll and receipt review.

---

## 6. Device validation matrix

| Test | Devices/layout | Pass condition |
|---|---|---|
| Compact width | 360dp Android phone | No clipping/overflow; primary action reachable. |
| Common width | 393–412dp | Form, drawer, chips and cards have comfortable spacing. |
| Large font | Font scale 1.3 and 1.5 | Amounts, cards and dialogs reflow; text is not clipped. |
| Landscape | Phone landscape | Critical entry and receipt flow remain usable. |
| Medium window | 600–840dp | Navigation and content reflow without excessive empty width. |
| Expanded | 840dp+ tablet/foldable | Permanent drawer/rail and bounded content width. |
| IME | numeric keyboard open | Save/confirm and validation remain reachable. |
| TalkBack | all critical flows | Navigation, amount, wallet, space, status and confirmation are announced correctly. |
| Switch/large touch | Accessibility Scanner / Switch Access | No gesture-only task; custom targets meet 48dp. |
| Process recreation | rotate, background/kill/reopen | Drafts either restore or user gets an explicit recovery decision. |
| Financial boundaries | wrong space, empty wallet, partial failure | No cross-space write, no partial silent save, no duplicated ledger row. |

### Required evidence before release-candidate

- Screenshots for every primary screen at compact and expanded sizes.
- A screen recording of adding an expense, paying a bill, setting a budget and scanning a receipt.
- Accessibility Scanner report and TalkBack walkthrough notes.
- UI tests for navigation, data-entry and receipt review.
- Macrobenchmark or measured cold start/scroll/save times on a reference device.
- Proof that all financial writes and reversals are correct in Room integration tests.

---

## 7. Reference library

The following sources are implementation/design references, not a mandate to copy another product’s appearance.

### Android / Jetpack Compose

- [Android accessibility foundations](https://developer.android.com/design/ui/mobile/guides/foundations/accessibility) — scalable text, minimum 12sp body, contrast, 48dp targets, non-colour cues.
- [Android accessibility apps guide](https://developer.android.com/guide/topics/ui/accessibility/apps) — contrast and touch-target recommendations.
- [Jetpack Compose accessibility codelab](https://developer.android.com/codelabs/jetpack-compose-accessibility) — semantics, TalkBack and target sizing.
- [Compose state lifespans](https://developer.android.com/develop/ui/compose/state-lifespans) — when to use remember, rememberSaveable and longer-lived state.
- [Lifecycle in Jetpack Compose](https://developer.android.com/topic/libraries/architecture/lifecycle) — lifecycle-aware Flow collection.
- [Compose performance best practices](https://developer.android.com/develop/ui/compose/performance/bestpractices) — stable lazy keys, content types and recomposition.
- [Window size classes](https://developer.android.com/develop/ui/compose/layouts/adaptive/window-size-classes) — compact/medium/expanded layouts.
- [Set up edge-to-edge](https://developer.android.com/develop/ui/compose/system/setup-e2e) — target API 35+, system bars, IME and resize handling.
- [Window insets in Compose](https://developer.android.com/develop/ui/compose/system/insets) — safe drawing and interactive content.
- [Navigation adaptive layouts](https://developer.android.com/develop/ui/compose/layouts/adaptive/build-adaptive-navigation) — adaptive drawer/rail patterns.

### Household finance taxonomy

- [BPS: Pengeluaran Konsumsi Akhir Rumah Tangga / COICOP](https://web-api.bps.go.id/) — Indonesian household consumption groupings such as food, clothing, housing/utilities/fuels, household maintenance, health, transport, communication, recreation, education and other goods/services. Use as a completeness cross-check, not as a forced in-app accounting model.
- [OJK consumer financial planning resources](https://sikapiuangmu.ojk.go.id/) — use as a local reference for budgeting, household commitments and financial literacy when finalizing copy and category definitions.
- [CFPB spending tracker](https://www.consumerfinance.gov/consumer-tools/educator-tools/your-money-your-goals/toolkit/) — supplementary category checklist for housing, utilities, groceries, transport, health, education/childcare, pets and helping others; adapt to Indonesian usage.

### Receipt capture visual inspiration

- [Expensya receipt capture](https://www.expensya.com/en/solutions/mobility/) — camera, multi-page capture, crop/rotate and add-another flow.
- [Bokio receipt capture/categorization](https://www.bokio.se/blogg/arkivering-av-bokforing-digitalt-eller-pa-papper/) — visible crop control and subsequent category selection.
- [ScanMate receipt review concept](https://dribbble.com/shots/26355130-ScanMate-Smart-Receipt-Expense-Tracker-App-UI) — merchant/date/total review and separate save action. Treat as concept art, not a verified benchmark.

### Important note

This document is the product/UX worklist for the next APK implementation phase. It does not certify the present APK visually, functionally or legally. Implement the P0 items, produce screenshots and device evidence, then repeat the audit against the built APK.


---

## 12. Source implementation status — 2026-12-11

Audit findings have now been converted into source changes on `fix/financial-core-hardening`. This section separates implemented work from work that still needs an emulator/device pass.

### Implemented

1. **Lifecycle-aware state collection:** the main navigation, Home, Budget, Bills, Reports, Settings, transaction forms, Category management and Receipt screens now use `collectAsStateWithLifecycle` (including initial-value collectors). Flows are collected in alignment with the screen lifecycle instead of remaining active when a screen is stopped.
2. **Receipt category selection:** each receipt line uses a compact searchable category picker. The former long horizontal row of every category has been removed; the picker displays parent context and supports search by parent or child label.
3. **Receipt review safety:** unknown item descriptions map to the explicit `Perlu Ditinjau` state. The save action blocks until every enabled line has a real expense category selected.
4. **Brand fallbacks:** brand rendering uses an explicit resource registry. Missing/unapproved/outdated brands display a neutral institution icon and visible provider name; brand-coloured initials are not presented as logo substitutes.
5. **Category backfill:** built-in categories are seeded transactionally and idempotently. Existing transaction IDs, built-in IDs 1–28 and positive custom category IDs are preserved.

### Visual verification and remaining work

The code review above is not a substitute for visual inspection on actual devices. The following are still release-gate items:

- Exercise navigation/back stack on a small phone (360dp width), a large phone, landscape, split-screen and large font scale.
- Verify edge-to-edge content, status/navigation bars, IME/keyboard and bottom controls on Android 15/16 targets.
- Walk through TalkBack focus order, semantics labels, disabled/loading states, 48dp target sizes and 4.5:1 text contrast in every primary screen.
- Capture before/after screenshots for Home, transaction editor, budget, bills, debts, wish goals, reports and settings; review clipping, scroll traps, truncation and dense number formatting.
- Measure first-frame, screen transition and report rendering performance on a physical mid-range device.
- Verify process death/state restoration on transaction and receipt forms.
- Run the end-to-end receipt batch tests and manual physical-device camera/photo-picker walkthrough.

### Release decision

Lifecycle-aware collection and the Receipt category selector are implemented source changes. A full redesign of every screen, screenshot-based visual regression, TalkBack walkthrough and physical-device performance test are **not yet complete**. Do not label the APK production-ready until those release gates pass.


## 13. Latest implementation delta — 2026-12-11

The Receipt screen now also includes:
- camera framing guide and high-quality JPEG capture;
- EXIF rotation/mirror normalization before ML Kit;
- Indonesian date suggestion and a grand-total parser that excludes subtotal/tax/discount totals;
- overflow-safe line and aggregate arithmetic;
- explicit cancellation propagation and temporary resource cleanup.

The branch currently has 127 declared `@Test` methods in 14 Kotlin test files. This is source inventory only; CI determines how many pass. The current UI changes are focused on screen lifecycle and Receipt ergonomics. The rest of the UI roadmap still requires screenshot-based visual comparison and actual device accessibility/adaptive checks.
