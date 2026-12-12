# Catatan Keuangan — Product UI/UX Standard

**Document type:** internal normative product standard  
**Version:** 1.0  
**Date:** 12 December 2026  
**Source basis:** global competitor benchmark + Android/Apple platform guidance + current code audit  
**Scope:** standards to apply consistently to existing and future screens. This document does not authorize feature expansion by itself.

---

## 1. Purpose and hierarchy

The app adopts global product patterns only after evaluating whether they improve clarity, task completion, trust, accessibility or reliability for Indonesian household finance.

Use these requirement words:
- **MUST:** release requirement unless an approved exception is documented.
- **SHOULD:** expected default; deviations need a reason.
- **MAY:** optional when useful and consistent with product scope.

Product principles:
1. Simple by default; detail when requested.
2. One clear primary action per screen.
3. Financial values must be explainable and traceable.
4. Privacy is a data rule, not a visual trick.
5. Automation is reviewable and reversible.
6. Consistency beats novelty.
7. Offline behaviour and sync status must be honest.

---

## 2. Navigation and information architecture

### 2.1 Compact phone
**MUST** have no more than 3–5 primary destinations on compact windows. Four recommended destinations:

1. Beranda
2. Transaksi
3. Anggaran
4. Laporan

A central or prominent Catat action is a task action, not a destination tab. Secondary destinations should be reachable from a clear “Lainnya”/workspace route or contextual links. Do not make users use the drawer for the most frequent task.

This aligns with Android guidance for a bottom navigation bar with 3–5 primary destinations and Apple guidance that tab bars represent top-level destinations, not actions.

### 2.2 Medium and expanded windows
- **MUST** adapt to the available window width.
- Use Navigation Rail or a persistent navigation drawer when there is enough width.
- Preserve the same destinations and selected state across presentations.
- Do not simply stretch a phone layout across tablet width.
- Use sensible content max-width and two-pane layouts only where they improve reading or comparison.

### 2.3 Back stack and page context
- Top-level navigation must not create duplicate copies of the same destination.
- Back returns to the previous task/context; Up returns to the logical parent.
- Dirty forms and unfinished receipt reviews require a confirm/discard/save-draft choice.
- Every money-related screen MUST identify the active workspace/space and period where applicable.
- Changing workspace MUST not retain a wallet, member or filter from an incompatible scope.

### 2.4 Navigation labels
- Use text labels for all primary destinations.
- Icons must be semantically recognizable and consistent.
- Never rely on icon colour or visual position alone to convey selected state.
- Keep labels short, human-readable and in Indonesian.

---

## 3. Visual design system

### 3.1 Brand direction
Preserve the existing Navy / Slate / Blue / neutral surface direction and Outfit + Work Sans pairing. Do not introduce a second visual language or decorative gradients without a tested reason.

Existing palette baseline:
- Navy: #0F172A
- Slate: #334155
- Blue accent: #0369A1
- Light surface: #F8FAFC
- Border: #E2E8F0
- Error/outflow red: #DC2626, small text on pale red: #B91C1C

These are product tokens, not permission to use colour alone for meaning.

### 3.2 Typography
- Body text SHOULD be 14–16sp.
- Information-bearing text MUST remain readable; avoid below 12sp except dense secondary metadata with an equivalent accessible label.
- Amounts MUST support long values and font scaling without truncation.
- Use semantic type roles: display amount, page title, section title, body, metadata, label, error.
- Do not hardcode independent font sizes in every screen where a reusable Material typography role can be used.
- Support Android font scaling; use flexible height/wrapping instead of fixed-height text containers.

### 3.3 Spacing, shape and surfaces
- Adopt a documented 4dp base spacing rhythm.
- Use a small set of card, field, button and dialog corner radii.
- Use borders/elevation sparingly; visual grouping must not depend on shadow alone.
- Keep content density consistent between pages.
- Avoid horizontal chip rows for large choice sets; use searchable selectors.

### 3.4 Components and states
Create and maintain shared components for:
- Screen header and workspace header
- Amount field and amount summary
- Transaction/list row
- Wallet/account selector
- Searchable broad category picker
- Status label
- Primary and secondary buttons
- Date and period selector
- Loading, empty, error and offline states
- Confirm financial action dialog
- Undo/correction message
- Chart legend and accessible data table/list

Every interactive component MUST have normal, selected, disabled, loading, error, long-text and large-font behaviour defined.

### 3.5 Brand assets
- Use an official brand asset only when source, current variant, proportion and permission for the intended distribution are verified.
- Never redraw or approximate a bank/e-wallet logo.
- If an approved asset is not available, use a neutral institution icon with the provider name.
- Keep logo assets separate from category illustrations and never use provider colour as the only identifying signal.

---

## 4. Interaction and form standard

### 4.1 Quick transaction
- The amount and transaction direction must be obvious.
- Show the active account/wallet and workspace before save.
- Require only the information necessary to create a valid ledger entry.
- Defaults must be visible and editable.
- Details such as note, item, attachment or split are progressively disclosed.
- Keyboard type must match the field.
- Primary save action must remain reachable when the keyboard is open.
- Prevent repeated taps from generating duplicate transactions.

### 4.2 Validation and save feedback
- Validate inline near the field or relevant section.
- Retain user-entered values after recoverable failure.
- Show a precise saving state and prevent duplicate submission.
- Success feedback must say what was saved and where.
- Never show success after a partial financial write.
- Destructive actions require a clear impact statement and an undo/correction path where safe.

### 4.3 Form state durability
- Small UI-only state may use saveable Compose state.
- Transaction drafts and receipt review state SHOULD be stored in a ViewModel/SavedStateHandle or durable local draft storage when losing them would require re-entry.
- Raw receipt images must not be put into saved-state bundles.
- Process death, rotation, app background/foreground and navigation away must be tested.

### 4.4 Search and filtering
- Search should cover transaction note, merchant, item text and category where relevant.
- Active filters must be visible and individually clearable.
- Filtered totals MUST be labelled as filtered subtotals, not as full-period totals.
- Empty search results must differ from a truly empty ledger.

---

## 5. Financial information and trust

### 5.1 Amount semantics
Every important amount must have:
- A name (saldo, arus kas bersih, pemasukan, pengeluaran, sisa anggaran).
- A time scope (hari ini, bulan ini, seluruh waktu).
- A data scope (keluarga, anggota, wallet).
- A calculation explanation accessible from the screen.

Do not use “Sisa” ambiguously for both current wallet balance and income minus expense in the current month. Present them as distinct values.

### 5.2 Ledger rules
- Transfer between the user's own wallets is not ordinary income or expense.
- Savings allocation is not consumption unless the product explicitly models it as an outflow to a separate savings account.
- Debt principal, interest/fees and repayments must not be conflated.
- Refund, cancellation, bill reversal and edit operations must reconcile linked wallet balances and derived reports.
- The same financial operation must be atomic at the repository/database layer.
- Use integer Rupiah amounts; do not use floating point for money.
- Retain original transaction identity and timestamps during correction; keep an audit record for material edits.

### 5.3 Transaction history
- Sort newest first by default and group by date where useful.
- Show transaction name, category, account/wallet, date and amount.
- Preserve historical records across category simplification; map old detailed categories to broad labels for display without destroying original detail.
- Users must be able to find, inspect and export their historical records.

---

## 6. Dashboard and visualization standard

### 6.1 Dashboard hierarchy
1. Current workspace and period.
2. One main balance/cash-flow metric, clearly defined.
3. Income/outflow supporting summary.
4. One or two highest-priority warnings.
5. Primary transaction actions.
6. Recent activity and routes to deeper details.

Do not place too many cards at equal visual priority. Do not make the main value compete with promotional or decorative elements.

### 6.2 Chart requirements
- A chart MUST answer a specific question (trend, distribution, comparison, progress).
- Show the metric, period, unit and legend.
- Do not rely on colour alone; include labels and/or patterns and a textual explanation.
- Provide an accessible summary and an equivalent row/list/table for exact values.
- A selectable mark should expose the selected data in text, not only through colour/highlight.
- Chart axes and labels must remain readable at narrow width and large font size.
- Avoid 3D effects, decorative charts and more categories than can be read.
- Include a no-data state and explain why data may be absent.
- Do not imply forecast precision when the model is a simple average.

### 6.3 Progressive disclosure
Show a small amount of high-value information by default. Make detail discoverable when a user taps a card, chart item or section link.

---

## 7. Family privacy and role-independent identity

- **MUST** separate a member's identity, display nickname, relationship label and permission.
- Names such as Ayah, Ibu, Mama, Papa or Mami are free-form display labels; they never determine authorization.
- Use stable member IDs for data ownership and transaction attribution; never use the literal strings “suami” or “istri” as the long-term identity model.
- Parent/guardian and child capabilities must be explicit permissions.
- Family total and parent private balances are hidden from child profiles by default.
- Child users can see their own allowance, personal wallet and transactions when permitted.
- Parent/guardian views can inspect child activity according to policy, and sensitive actions should have a record of who approved them.
- Personal transactions are not automatically shared just because a profile belongs to a family.
- The user must be able to understand the scope of any shared account before adding or editing a transaction.
- Until a backend exists, do not promise cross-device synchronization, remote parent controls or push notifications. The current local-only device scope must be stated honestly.

---

## 8. Accessibility and responsive behaviour

- Interactive targets SHOULD be at least 48×48dp.
- Normal text SHOULD meet 4.5:1 contrast; meaningful non-text controls/graphics SHOULD meet 3:1 as applicable.
- Every icon-only action MUST have a meaningful TalkBack label.
- Custom selectors must announce role, selected state and available value.
- Charts must expose an understandable summary and alternative data.
- No important status may be communicated only through red/green.
- Support font scale 1.0, 1.3 and 1.5 in QA.
- Support compact, medium, expanded, landscape and split-screen layouts.
- System bars, camera cutouts and IME/keyboard insets must not obscure content.
- Test TalkBack focus order and keyboard navigation.

---

## 9. Architecture and engineering quality standard

- Separate UI state, domain decisions and data access.
- Composables MUST NOT query Room DAOs directly.
- UI events flow to a screen-level state holder/ViewModel; ViewModel calls use cases or repositories; repositories are the boundary to data sources.
- Expose immutable UI state and collect it with lifecycle awareness.
- Use a predictable one-way data flow.
- Use dependency injection when app complexity justifies it; avoid introducing abstractions without a testable boundary.
- Database schema changes require versioned migrations and migration tests; do not destructively recreate user data.
- Export and version the Room schema in source control for reviewable migrations.
- Critical financial operations need repository/unit tests and database integration tests.
- Use stable list keys for dynamic transaction lists.
- Measure startup and critical user journeys with Macrobenchmark/Baseline Profiles before claiming performance improvements.
- Keep lint warnings visible; do not use relaxed lint settings as proof that the app is warning-free.

---

## 10. Security, privacy and export

- Protect PIN/passwords using a password hashing scheme designed for credentials; never store raw secrets.
- Evaluate database encryption and secure key handling for sensitive local financial data.
- Backup files contain sensitive information; make encryption, export confirmation and restore preview explicit.
- Restore must validate schema/version before replacing existing data.
- Provide an understandable backup verification/restore result.
- Keep local-only, cloud-sync and bank-linking states distinct.
- Do not request SMS, notification, contact or bank permissions unless a specific supported feature needs them and consent is explicit.
- Explain what is stored, where it stays and what is shared.

---

## 11. Performance and quality gates

Minimum performance quality process:
- Profile app cold start, warm start and primary screen transition on a representative mid-range Android device.
- Measure scrolling on a long transaction history.
- Measure report rendering on a realistic large ledger.
- Measure OCR processing time and peak memory on typical receipt images.
- Test on a compact phone, common large phone and tablet/foldable width.
- Use Baseline Profiles for startup/navigation journeys where measurement shows benefit.
- Avoid regressions in interaction latency and responsiveness after redesigns.

Release checklist:
- Unit tests and repository integration tests pass.
- APK build succeeds.
- Lint report is reviewed; no unexplained new errors.
- Room migrations and backup restore tests pass.
- Screenshot/regression evidence exists for primary screens.
- TalkBack and touch target walkthrough passes.
- Edge-to-edge and IME tests pass on current Android target.
- No unresolved critical financial data corruption or access-control issue.

---

## 12. Platform references

- [Android app architecture](https://developer.android.com/topic/architecture)
- [Android architecture recommendations](https://developer.android.com/topic/architecture/recommendations)
- [Android navigation patterns](https://developer.android.com/design/ui/mobile/guides/layout-and-content/layout-and-nav-patterns)
- [Compose Navigation Bar](https://developer.android.com/develop/ui/compose/components/navigation-bar)
- [Android accessibility](https://developer.android.com/guide/topics/ui/accessibility/apps)
- [Android edge-to-edge](https://developer.android.com/develop/ui/views/layout/edge-to-edge)
- [Compose window insets](https://developer.android.com/develop/ui/compose/system/insets)
- [Android Baseline Profiles](https://developer.android.com/topic/performance/baselineprofiles/overview)
- [Apple Tab Bars HIG](https://developer.apple.com/design/human-interface-guidelines/tab-bars)
- [Apple Charts HIG](https://developer.apple.com/design/human-interface-guidelines/charts)
- [Apple Charting Data](https://developer.apple.com/design/human-interface-guidelines/charting-data)
- [Apple Typography HIG](https://developer.apple.com/design/human-interface-guidelines/typography)

---

## 13. Governance

Any deviation from this standard must record:
- Screen/component
- Relevant standard
- Reason for deviation
- User benefit
- Accessibility/privacy/performance impact
- Test evidence
- Owner and review date

Do not mark a standard “implemented” merely because a design document exists. It is implemented only when source code and acceptance evidence exist.
