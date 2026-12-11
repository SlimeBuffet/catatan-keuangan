# Catatan Keuangan — Current UI/UX & Product Quality Audit

**Audit date:** 12 December 2026  
**Branch:** `fix/financial-core-hardening`  
**Audit commit baseline:** `9cd561159f96adc21af607390f7bc46cbace72cd`  
**Method:** static source review of Kotlin/Compose, Room, DataStore, Android Manifest, Gradle configuration, tests, PR metadata and GitHub Actions.  
**Important limitation:** no APK was installed during this audit; no emulator/physical-device screenshots or manual TalkBack walkthrough were available. Scores below are qualitative static-review judgements, not lab measurements.

---

## 1. Executive assessment

The current app has a useful foundation: offline-first operation, Indonesian money formatting, quick income/expense actions, wallet spaces, local receipt OCR, broad category picker work, lifecycle-aware state collection, a consistent palette and a number of repository-level financial integrity fixes.

It is **not yet aligned with a complete global mobile-finance product standard**. The largest gaps are not missing modules. They are:
1. navigation and layout adaptation;
2. state durability and separation of UI from data access;
3. family identity/permissions and privacy;
4. accessibility evidence and system insets;
5. precise financial metric definitions;
6. local data encryption/secure backup;
7. test and release evidence.

### Static review scorecard

These scores indicate estimated alignment based on source evidence only.

| Area | Static score / 5 | Status | Key reason |
|---|---:|---|---|
| Visual identity and tokens | 3.5 | Partial pass | Consistent Navy/Slate/Blue foundation, Outfit/Work Sans, contrast helper and token tests; still many inline styles and text literals |
| Navigation / IA | 2.5 | Partial pass | Left drawer is retained per locked product decision; secondary pages provide a drawer shortcut, but frequent routes remain one tap behind |
| Dashboard hierarchy | 3.5 | Partial pass | Money-first summary and quick actions; “Sisa bulan ini” is month-to-date Masuk minus Keluar, with wallet balance shown separately |
| Transaction entry | 3.0 | Partial pass | Amount/category/wallet/date flow exists; draft state and direct DAO access remain concerns |
| Category discovery | 3.5 | Partial pass | Transaction/receipt and budget creation now use broad searchable category selection; device/usability validation remains open |
| Receipt OCR | 3.0 | Partial pass | Camera/gallery, on-device OCR, up to 8 images and review; no crop/perspective/confidence/durable draft |
| Charts / reporting | 2.5 | Partial pass | Custom bar/donut charts, visible labels and some descriptions; not every mark is independently accessible/drillable |
| Accessibility | 2.0 | Needs evidence | Some 48dp rows and chart descriptions; no complete TalkBack/device-scale evidence |
| Adaptive / responsive UI | 1.5 | Needs work | No verified medium/expanded layout; no visible edge-to-edge setup in Activity and no explicit adjustResize in Manifest |
| Architecture / state | 2.0 | Needs work | One global ViewModel; screen code can access Room DAOs; transient form/OCR state uses remember |
| Family identity / privacy | 1.5 | Needs work | Data model and settings still hardcode husband/wife; no general role/child policy |
| Security / data protection | 3.0 | Partial pass | PBKDF2 credentials and AES-GCM encrypted backup exports; active Room DB remains plaintext and needs a separate migration strategy |
| Localization / content | 1.0 | Needs work | strings.xml contains app_name only; user-facing copy mostly hardcoded in Kotlin |
| Performance evidence | 1.5 | Needs work | No Macrobenchmark/Baseline Profile evidence or device measurements in repository |

**Interpretation:** this is a prioritization scorecard, not a rating from users or an independent lab. A 3.0 means useful foundations exist, but the standard is not yet fully met.

---

## 2. Evidence from current source

### 2.1 Navigation and adaptive layout
**Files**
- `app/src/main/java/id/catatan/keuangan/MainActivity.kt`
- `app/src/main/AndroidManifest.xml`

**Observed**
- `MENU_ITEMS` defines 9 main destinations.
- `MENU_LAINNYA` defines Foto Struk, Kelola Kategori and Pengaturan.
- Compact navigation uses `ModalNavigationDrawer` with a top app bar.
- Non-home pages show an Up/back button.
- `PRODUCT.md` explicitly locks navigation to a left drawer and forbids a bottom navbar. Secondary pages have a drawer shortcut while retaining the Up/back affordance.
- Activity Manifest has no explicit `windowSoftInputMode="adjustResize"`.
- `MainActivity.onCreate` does not visibly call `enableEdgeToEdge()`.

**Assessment**
The left drawer is an explicit product decision, not an accidental omission. Improve its grouping, scroll behavior and TalkBack selection; retain the secondary-page shortcut instead of introducing a conflicting bottom navbar. With targetSdk 36, edge-to-edge and IME behavior still require device verification.

**Required change**
Retain the left drawer at all widths. Improve drawer hierarchy and selection semantics; a persistent drawer on wide screens may be evaluated only if it remains consistent with the left-navigation decision. Verify 360dp/600–840dp/840dp+ layouts, back stack and system insets on devices.

### 2.2 Dashboard and money semantics
**File:** `app/src/main/java/id/catatan/keuangan/ui/ScreensHome.kt`

**Observed**
- Dashboard shows active SpaceSwitcher, “Sisa [month]”, incoming and outgoing totals, per-day estimate, wallet total, +Masuk/−Keluar, bill reminders and last five transactions.
- Current calculation for the main “Sisa [month]” value is monthly incoming minus monthly outgoing.
- Current wallet total is displayed separately.

**Assessment**
The hierarchy is useful, but the word “Sisa” can be confused with actual current balance. Monthly net cash flow and current wallet balance are different metrics.

**Required change**
Keep both metrics distinct and label the first as “Arus kas bersih bulan ini” or explicitly explain how it is calculated. Do not silently change historical accounting logic without reconciliation tests.

### 2.2 Home dashboard metric semantics

**File:** `app/src/main/java/id/catatan/keuangan/ui/ScreensHome.kt`

The main Home value is calculated as incoming transactions minus outgoing transactions for the current month. It is now labelled **“Arus kas bersih [bulan]”**, not “Sisa”, and the accompanying daily metric is described as an average from the beginning of the current month. Current wallet balance remains a separate value. This avoids presenting month-to-date net flow as an amount still available to spend through month-end.

This wording change is in source. It still needs comprehension testing with Indonesian users and screenshot/layout verification at compact widths and large font scale.

### 2.3 Transaction entry and state
**Files**
- `app/src/main/java/id/catatan/keuangan/ui/Forms.kt`
- `app/src/main/java/id/catatan/keuangan/ui/Common.kt`

**Observed**
- AmountField formats typed digits as Rupiah.
- Form includes date, broad category, wallet and note.
- Save action checks amount and wallet.
- The screen directly accesses `vm.repo.db.transactions().byId(...)` and `vm.repo.db.budgets().one(...)`.
- Multiple form fields are held in local `remember` state.

**Assessment**
The task flow exists, but screen-level Room access makes business decisions harder to test and maintain. Drafts can be lost after process recreation, depending on the state being held.

**Required change**
Move reads and financial decisions behind ViewModel/use cases/repositories. Add a durable draft strategy for in-progress transaction entry and tests for process recreation.

### 2.4 Category picker and taxonomy
**Files**
- `app/src/main/java/id/catatan/keuangan/data/CategoryTaxonomy.kt`
- `app/src/main/java/id/catatan/keuangan/data/Subcategories.kt`
- `app/src/main/java/id/catatan/keuangan/util/Money.kt`
- `app/src/main/java/id/catatan/keuangan/ui/ScreensBudget.kt`

**Observed**
- New taxonomy additions are 9 broad top-level groups.
- Historical built-in category IDs and older detail records remain to protect compatibility.
- Transaction and receipt screens use a broad category picker.
- Budget setup still presents categories in a horizontal LazyRow of FilterChips.
- Classifier logic still had separate vehicle child IDs while a test expected a single broad Motor group.

**Assessment**
The taxonomy direction matches the product decision, but classifier output, tests and category picker implementations were inconsistent.

**Action in this audit**
- Changed all vehicle matcher outputs to the broad Motor parent (ID 23).
- Added generic Makan/Makanan terms while keeping the more specific animal-food checks before the generic match.
- Updated tests to use general category labels rather than named brands/items.
- Added a missing test import that caused unit-test compilation failure.

### 2.5 Reports and charts
**File:** `app/src/main/java/id/catatan/keuangan/ui/Reports.kt`

**Observed**
- Six-month incoming/outgoing bar chart.
- Current-month category donut.
- Price history.
- Bar chart includes numeric labels and an overall semantics description.
- Donut has an overall description and adjacent text rows.
- Selected donut category reveals related transactions.

**Assessment**
The existing charts already follow part of the benchmark: visible numeric values, legend, labels and detail rows. Remaining work:
- selected bar/month drill-down;
- clear period/scope control;
- accessible per-category/per-period data representation;
- number/label collision checks at small widths and larger font sizes;
- tests using empty, one-category, many-category and very large values.

Do not replace the existing charts solely to use a chart library.

### 2.6 OCR and receipt review
**File:** `app/src/main/java/id/catatan/keuangan/ui/Receipt.kt`

**Observed**
- On-device ML Kit recognition.
- Camera and gallery input.
- Up to eight images per batch.
- Receipt items can be reviewed and edited.
- Item categories use broad options and unknown items require review.
- Receipt state is stored in local Compose remember variables.
- Source comments state photos are not persisted after OCR.

**Assessment**
The review-before-save approach is correct. Remaining trust gaps are manual crop/rotate/perspective, per-field uncertainty, draft survival, duplicate/retry protection and a real receipt test corpus. Preserve privacy promise if photo storage or cloud OCR is ever introduced.

### 2.7 Design system and accessibility
**Files**
- `app/src/main/java/id/catatan/keuangan/ui/Theme.kt`
- `app/src/main/java/id/catatan/keuangan/ui/Common.kt`
- `app/src/test/java/id/catatan/keuangan/ThemeTokensTest.kt` (existing test inventory)

**Observed**
- Current Navy/Slate/Blue and neutral surfaces.
- Outfit and Work Sans font resources.
- Contrast helper and tests.
- Generic icon mappings and explicit logo registry for a small number of verified assets.
- Some labels, chart semantics, 48dp controls and empty/loading states.

**Assessment**
The foundation is worth keeping. Missing evidence: full screen TalkBack labels/order, 48dp audit of every touchable element, large-font screenshots, adaptive layouts and rendered contrast after alpha/overlay.

### 2.8 Family model and authorization
**Files**
- `app/src/main/java/id/catatan/keuangan/data/Entities.kt`
- `app/src/main/java/id/catatan/keuangan/data/SettingsStore.kt`
- `app/src/main/java/id/catatan/keuangan/ui/Common.kt`
- `app/src/main/java/id/catatan/keuangan/ui/SettingsScreens.kt`
- `app/src/main/java/id/catatan/keuangan/ui/ScreensBudget.kt`

**Observed**
- Room version is 2.
- Profile.role remains a String representing suami/istri.
- Wallet owner and space values use suami/istri/bersama.
- Transaction enteredBy and Budget owner are relationship-specific strings.
- SettingsStore uses shared/private husband/wife space keys.
- Current invitation text explicitly says the link opens on the same phone because the app is offline.

**Assessment**
This cannot safely become a family/child permission system with a label-only UI change.

**Required change**
Design stable member IDs, family/workspace IDs and permission policies with a Room migration that preserves old profile and transaction meaning. Nicknames must never be authorization keys. A backend is required before true cross-device family use.

### 2.9 Security and backup
**Files**
- `app/src/main/java/id/catatan/keuangan/data/Backup.kt`
- `app/src/main/java/id/catatan/keuangan/data/Entities.kt`
- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/id/catatan/keuangan/util/Money.kt`

**Observed**
- New credentials use PBKDF2-HMAC-SHA256 with legacy verification support.
- Android Auto Backup is disabled.
- Network permissions are removed for offline-first behaviour.
- JSON v1–v4 backup/restore remains supported for compatibility.
- New `.ckbackup` exports use AES-256-GCM with PBKDF2-HMAC-SHA256; tests cover round-trip, wrong password and tampering.
- The active Room database is still plaintext at rest; live DB encryption requires a separate safe migration.

**Assessment**
Credential hashing is a positive improvement, but it is not database encryption. Backup files are sensitive. This remains a release/privacy gap.

### 2.10 Architecture and tests
**Files**
- `app/src/main/java/id/catatan/keuangan/ui/AppViewModel.kt`
- `app/src/main/java/id/catatan/keuangan/data/Repository.kt`
- `app/src/main/java/id/catatan/keuangan/data/Entities.kt`

**Observed**
- AppViewModel acts as a single app-wide state holder and exposes Repository.
- Screens can access Room DAOs through vm.repo.db.
- Room remains version 2; `exportSchema` is enabled and KSP writes snapshots to `app/schemas`, collected as a CI artifact. Source snapshots and migration tests remain open.
- CI has unit-test, debug build and lint steps.
- Static test inventory previously described 127 @Test declarations; that count is not a passing-test count.

**Assessment**
The next architecture improvement should be incremental: screen-level ViewModels/state holders, repository/use-case boundaries and exported Room schemas. Avoid a large rewrite that risks ledger correctness.

---

## 3. CI result at audit baseline

Latest Actions run associated with baseline commit:
- [Android CI run 48855965474](https://github.com/SlimeBuffet/catatan-keuangan/actions/runs/48855965474)
- Result: **failure**.
- Unit-test compilation failed in `SubcategoryTest.kt:136` because `CompleteCategoryTaxonomy` was referenced without an import.
- Debug APK build: success.
- Android lint: success.
- Test report artifact was not produced because test compilation failed.

The source patch in the audit commit fixes the missing import, removes contradictory same-input assertions, removes brand/individual-item examples from the broad taxonomy test cases and aligns motor classifier output to the broad parent category. The latest budget screen change also replaces the long horizontal category chip row with a searchable broad-category picker. A new CI run must confirm all changes; no test is claimed to pass until the run completes.

---

## 4. P0/P1/P2 gap register

| ID | Priority | Gap | Required evidence to close |
|---|---|---|---|
| UX-001 | P0 | Family roles and access still hardcoded to husband/wife | Generic stable IDs, role/permission tests, Room migration test, old-data preservation |
| UX-002 | P0 | Live Room database remains unencrypted at rest | Threat model, SQLCipher/key-management design, tested migration preserving existing DB and rollback path. Backup export encryption is implemented separately. |
| UX-003 | P0 | CI unit test compilation currently failed at baseline | New head Actions green; test report artifact available |
| UX-004 | Source fix applied / QA pending | Home uses “Sisa bulan ini” for month-to-date Masuk minus Keluar; this is not a forecast or all-wallet balance | Validate wording comprehension and verify wallet balance remains a distinct metric |
| UX-005 | P1 | Drawer-first navigation is required by product but needs usability/accessibility verification | Grouping, scroll reachability, secondary-page drawer shortcut, TalkBack and compact/wide screenshots |
| UX-006 | P1 | Screen composables directly access Room | Repository/use-case boundary and tests for critical reads/writes |
| UX-007 | P1 | Draft state uses transient remember | Rotation/process death draft tests for transaction and receipt |
| UX-008 | P1 | No complete edge-to-edge/IME verification | API 35/36 device screenshot and keyboard walkthrough |
| UX-009 | P1 | TalkBack and touch target audit incomplete | Screen-by-screen accessibility evidence |
| UX-010 | P1 | Strings mostly hardcoded | Resource-based content, plural/format tests |
| UX-011 | P1 | Budget category selection was horizontal chips | Searchable broad picker implemented in source on the latest branch; 360dp/large-font and TalkBack validation still required |
| UX-012 | P1 | Chart drill-down and per-mark accessibility incomplete | Accessible data table/list and chart interaction tests |
| UX-013 | P1 | Receipt crop/rotation/confidence/draft/duplicate controls incomplete | Receipt corpus tests and failure/retry tests |
| UX-014 | P2 | No Macrobenchmark/Baseline Profile | Cold start, navigation and long-list benchmark results |
| UX-015 | P2 | Brand asset inventory is small | Verified official asset provenance/permission list; otherwise neutral fallback |
| UX-016 | P1 | Room schema export enabled; versioned snapshots/migration proof not yet committed | Collect schema artifact, commit v1/v2 snapshots, then add migration tests before DB version bump |

---

## 5. What should not be done yet

- Do not replace the entire theme.
- Do not add more categories or make a category for each brand/item.
- Do not add bottom navigation: `PRODUCT.md` explicitly locks the app to a left navigation drawer.
- Do not enable bank/SMS/notification sync without a privacy/security design and explicit consent.
- Do not promise multi-device family management while the product has no sync backend.
- Do not declare UI “audited” solely from source; real-device and TalkBack evidence is required.
- Do not merge the draft PR until the new CI is green and the user approves.

---

## 6. Audit verdict

**Current status: strong prototype foundation; not release-ready by evidence.**

The best near-term investment is to close P0 financial trust/privacy/identity issues and P1 navigation, state, accessibility and device-layout gaps. A global-standard redesign should preserve the current brand identity and reduce unnecessary complexity, not turn the product into a copy of Monarch, Spendee, or Money Lover.
