# UI/UX Standard Adoption Roadmap

**Purpose:** turn the global benchmark and internal standard into measurable, safe changes to Catatan Keuangan. This roadmap is an adoption sequence, not a feature wishlist.

## Rules for execution

- Work on `fix/financial-core-hardening`; do not push to `main` directly.
- Do not merge the existing draft PR without explicit approval.
- Preserve transaction and wallet records. Schema changes require migrations and old-data tests.
- Do not add a module merely because a competitor has it.
- Do not mark visual/accessibility/performance work complete without evidence.
- Group changes into small coherent PR commits; avoid rapid pushes that repeatedly cancel CI.

## Phase 0 — Repair and release hygiene

**Goal:** trustworthy baseline.

1. Fix the missing taxonomy test import and inconsistent category assertions.
2. Make OCR category suggestions respect broad default taxonomy.
3. Confirm test suite compiles and runs in GitHub Actions.
4. Refresh stale PR text and test counts only after evidence.
5. Preserve debug APK artifact and lint report; document any warnings/errors.
6. Verify Room backup/restore and old-category compatibility tests.

**Exit criteria**
- Unit tests green.
- Debug APK build green.
- Lint reviewed with no unexplained new critical error.
- New commit SHA and CI run link recorded.

## Phase 1 — Product navigation and visual standard

**Implementation note (12 Dec 2026):** The budget creation category selector uses a searchable selector based on the same broad parent taxonomy as transaction entry. The Home metric is labelled as month-to-date net cash flow, with its daily figure clarified as an average from the start of the month. Compact navigation has four primary bottom tabs (`Beranda`, `Riwayat`, `Batas`, `Laporan`); widths >=600dp use a matching NavigationRail. Secondary destinations stay in the drawer; device-level verification remains open. These are source-level changes only; no device screenshot, TalkBack or user-comprehension result is claimed.

**Goal:** same visual language, easier navigation, no redesign churn.

1. Use four compact primary destinations: Beranda, Riwayat, Batas, Laporan. **Implemented in source**; automated and device-level navigation verification remains open.
2. Keep infrequent secondary destinations in the drawer, with a drawer shortcut available from secondary screens.
3. **NavigationRail implemented in source** at screen width >=600dp; verify 600–840dp and 840dp+ layouts plus tab/back-stack restoration on devices.
4. Standardize typography, spacing, buttons, fields, cards, status and empty/error/loading components.
5. Replace horizontal chip rows for large lists with searchable grouped selectors. **Budget creation selector is now implemented in source**; visual and accessibility verification remains open.
6. Create screenshot set at 360dp, 393–412dp, 600–840dp and 840dp+, font scale 1.0/1.3/1.5.

**Exit criteria**
- Back stack and deep links behave predictably.
- No clipped amounts/labels.
- Primary task can be completed without opening multiple secondary menus.
- Screenshot regression baselines reviewed.

## Phase 2 — Family identity and privacy foundation

**Goal:** change from couple-specific identity to safe family-member architecture.

1. Define Family, Member, Profile, Workspace and Permission relationships.
2. Define custom display name/nickname separately from relationship.
3. Define Parent/Guardian, Adult Member and Child permission profiles.
4. Define private/shared account visibility and child-view defaults.
5. Create Room migration with stable member identifiers while preserving old husband/wife identities as neutral legacy records.
6. Update wallet, transaction, budget, wish, transfer and audit ownership to stable IDs.
7. Add authorization checks in repository/data access, not UI-only hiding.
8. Add test matrix for parent/child, multi-parent, adult member, shared wallet, personal wallet, backup/restore and migration.

**Exit criteria**
- Old profiles and transactions remain readable and retain their history.
- A child cannot read family totals through UI, query or backup export unless explicitly authorized.
- Nickname changes do not alter permissions.
- Every transaction remains attributable to a stable member identity.

## Phase 3 — Interaction, drafts and accessibility

**Goal:** make the frequent tasks quick and resilient.

1. Move Room reads/writes out of composables.
2. Add transaction and receipt draft persistence.
3. Add explicit save/error/retry/undo handling.
4. Audit touch targets, TalkBack, semantic selected states and contrast.
5. Add edge-to-edge and IME inset handling.
6. Test large text, landscape, split screen, rotation and process death.
7. Ensure search/filter/result-count/clear-filter flows are consistent.

**Exit criteria**
- No data loss in normal interruptions tested.
- All primary flows pass TalkBack and touch-target walkthrough.
- System bars and keyboard never cover critical input or save actions.

## Phase 4 — Dashboard, reports and receipt quality

**Goal:** reports explain the ledger and OCR stays reviewable.

1. Clarify cash flow versus current wallet balance.
2. Add chart period/scope clarity and selected-bar drill-down.
3. Provide accessible equivalent rows/tables for chart values.
4. Test chart display with zero, one, many and very large values.
5. Improve receipt crop/rotate/perspective and uncertain-field review only when the workflow can remain on-device.
6. Add duplicate/retry protection and durable OCR draft storage.
7. Build a receipt test corpus that represents common Indonesian thermal-paper formats.

**Exit criteria**
- Every displayed total can be reconciled to underlying entries.
- Every chart can be read without colour-only perception.
- OCR uncertainty is clearly disclosed; no uncertain value is silently accepted.
- Repeated save/retry cannot duplicate a receipt batch.

## Phase 5 — Architecture and performance quality

**Goal:** preserve maintainability and improve measured responsiveness.

1. Split screen state holders by feature, without rewriting the ledger wholesale.
2. Add repository/use-case boundaries and dependency injection only where useful.
3. Export Room schema and test version upgrades.
4. Add Baseline Profile/Macrobenchmark for startup, navigation, transaction entry and long history.
5. Measure cold/warm start, scrolling, report generation, OCR memory/time and APK size on representative hardware.
6. Review all logs, lint and accessibility findings.

**Exit criteria**
- Performance claims are supported by measurements before and after.
- Migration tests cover every supported database version.
- No increase in critical financial or privacy risk.

## Release gate

The app is not ready for public release until all P0 items are closed, the full CI run is green, APK signing and upgrade path are verified, backup/restore is tested, and real-device visual/accessibility checks pass. Device checks cannot be completed from static GitHub source inspection alone.

## Prioritization rule

When choosing between two changes, prefer the one that improves:
1. prevention of financial/data loss;
2. privacy and access correctness;
3. task completion and findability;
4. accessibility and resilience;
5. measured performance;
6. visual polish.

A new competitor feature ranks below all of these unless it is required to fix a user task or achieve a necessary standard.
