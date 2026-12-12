# Official Brand Logo Audit & Asset Compliance Register

**Project:** Catatan Keuangan Android  
**Branch basis:** \`b41d3ecc7019ae22295a0368dc6c6be315b904a8\`  
**Date:** 11 December 2026  
**Requirement:** every bank, e-wallet and named service logo shown in the APK should use the brand owner's official artwork and the correct usage variant. A file being publicly downloadable or appearing in Google Play does not automatically prove permission for every use.

---

## 1. Executive finding

The repository already has an official-logo path, \`BrandLogoOrChip\`, and provenance notes under \`LOGO-RESMI.md\` and \`brand-assets/README.md\`. However, the current implementation is **not yet “all official logos”**:

- There are currently 8 final drawable logo files: BCA, GoPay, ShopeePay, Jago, Spotify, Netflix, YouTube Premium and Google One.
- The wallet catalogue has 11 named banks and 5 named e-wallets (16 real providers, plus generic “Lainnya” options). Only 4 wallet-provider logos are installed: BCA, GoPay, ShopeePay and Jago.
- Many bill providers are still represented by initials, generic colours or fallback icons.
- Some installed assets need a usage/variant correction or permission check before public distribution.

**Important distinction:** “official artwork” and “approved use” are different checks. A logo may come from the bank’s website or official app listing but still have limitations for commercial use, external marketing, product UI or modification. The APK should only ship assets whose source and permitted use have both been checked.

---

## 2. Current asset inventory

### 2.1 Final drawable logos found

| Key | Current file | Used for | Audit finding |
|---|---|---|---|
| bca | \`logo_bca.png\` | Bank wallet | Source is an official BCA SVG, but the file was cropped to remove the tagline. BCA's current Brand Assets terms say do not modify/adapt/transform the artwork. Replace with the official no-tagline variant, not a cropped lockup; obtain written approval if needed for commercial distribution. |
| gopay | \`logo_gopay.png\` | E-wallet | Downloaded from official GoPay media kit. The repository note says GoPay requires approval for use and approval was not requested. Mark **HOLD** until permission is confirmed or use a neutral wallet symbol + “GoPay” text. |
| shopeepay | \`logo_shopeepay.png\` | E-wallet | Current file is a ShopeePay Acceptance Mark. Official guidance says that mark represents ShopeePay as an available payment option and belongs in a consistent row of payment marks. A wallet account identity row should use the standard ShopeePay logo/approved icon variant, not a payment acceptance badge. |
| jago | \`logo_jago.png\` | Bank wallet | Official Play Store app icon from PT Bank Jago listing; not yet verified against an official downloadable brand artwork/usage guide. Ask for/locate the current Media Assets package and record the actual permission state. |
| spotify | \`logo_spotify.png\` | Bill/subscription | Official Spotify developer asset is recorded. Verify current guidance for use in an unrelated finance app and keep the official aspect ratio/clear space. A tiny icon inside a circle can make the mark unreadable. |
| netflix | \`logo_netflix.png\` | Bill/subscription | Sourced from Netflix's official Play Store listing because Brand Assets was inaccessible. Prefer the actual downloadable Brand Assets artwork and usage guidance if it can be obtained. |
| youtube-premium | \`logo_youtube_premium.png\` | Bill/subscription | Current file uses the red YouTube play mark, not a clearly distinct YouTube Premium lockup. This may identify YouTube generally rather than the specific paid service. Use the official Premium lockup/approved variant if supplied and legible. |
| google-one | \`logo_google_one.png\` | Bill/subscription | Source is the official Google Play listing icon. Check Google product brand guidance and use an approved Google One logo asset if available. |

### 2.2 Wallet brand inventory

| Type | Brand/key | Current status |
|---|---|---|
| Bank | BCA | Asset installed; replace cropped variant / verify use approval. |
| Bank | BRI | Missing final asset; use current official BRI artwork from its latest Brand/Annual Report identity reference, then verify permissions and clear space. |
| Bank | Mandiri | Missing; official Bank Mandiri Brand Guideline says use provided artwork only, do not redraw/change colour, and use must be consulted/approved by Corporate Secretary Group. **Approval required.** |
| Bank | BNI | Missing; source the current official bank wordmark, not old/third-party recolours. |
| Bank | BTN | Missing; BTN has an official Company Identity page with “Download Primary Logo”; prefer the downloadable primary asset and follow current identity rules. |
| Bank | CIMB Niaga | Missing; use official current CIMB Niaga artwork and guideline. |
| Bank | Danamon | Missing; official annual-report identity describes the symbol and wordmark as a combined corporate identity. Do not use the symbol alone unless allowed by the current guideline. |
| Bank | Permata | Missing; official artwork/permission not yet evidenced in this audit. |
| Bank | BSI | Missing; official annual report describes the mark as wordmark + star icon. Use the complete official lockup unless the guideline permits the icon alone. |
| Bank | Jago | Asset installed; source is Play Store icon, formal media kit not verified. |
| Bank | SeaBank | Missing; official asset/usage terms not yet evidenced. |
| E-wallet | GoPay | Asset installed but usage approval not confirmed; **HOLD**. |
| E-wallet | DANA | Missing; obtain official brand/media kit or ask DANA for the asset. |
| E-wallet | OVO | Missing; obtain official OVO artwork; do not substitute an unofficial purple glyph. |
| E-wallet | ShopeePay | Asset installed but current variant is an acceptance mark; replace with standard wallet identity variant for wallet rows. |
| E-wallet | LinkAja | Missing; LinkAja's official About page has a Media Kit with downloadable original logo artwork and explicit no-redraw/no-change guidance. Use that original package and observe its conditions. |

### 2.3 Named bill/service providers

The preset catalogue contains PLN, PDAM, IndiHome, Biznet, First Media, MyRepublic, Orbit, BPJS Kesehatan, BPJS Ketenagakerjaan, Netflix, Spotify, YouTube Premium, Disney+, Vidio, Prime Video, Apple Music, iCloud, Google One, Canva, Microsoft 365, Cicilan, Sekolah, Pajak, Iuran and Lainnya.

- Named provider/service → use the provider's own official logo/approved icon where permission and asset are verified.
- Generic bill types (Cicilan, Sekolah, Pajak, Iuran, Lainnya) → not a corporate brand; use a neutral category icon, not an invented “logo”.
- PDAM is a regional service/provider class, not one nationwide brand lockup; show a water icon and the user-entered local provider name unless the regional company has supplied an official approved logo.
- A custom bill name has no verified brand asset unless the user supplies it or the service publishes one.

---

## 3. Official asset sourcing policy

Accept sources in this order:

1. Brand owner's official media kit / brand asset portal.
2. Brand owner's corporate identity or logo guideline, with direct downloadable original artwork.
3. Brand owner's official newsroom/website asset directly served by the brand.
4. Brand owner's official app listing only as a temporary identification reference—not as automatic permission for unrelated commercial use.
5. Written artwork supplied by the brand's media/partnership/corporate secretary team.

Never use as the final source:
- Random Google Images result.
- Simple Icons, Iconduck or any icon pack as a substitute for a specific company logo.
- Wikimedia/Brandfetch/Seeklogo/Logopedia or scraped brand image pages as the final logo source.
- Recreated SVGs, text typed in a similar font, AI-generated logo art, traced marks or manually recoloured logos.
- A screenshot of a brand page where an official download is available.

### For every asset, record

- Stable key and brand name.
- Asset filename and SHA-256.
- Original source URL and publisher/domain.
- Download date, version/date shown by brand.
- Whether the downloaded file is unchanged.
- Asset type: full wordmark, horizontal lockup, stacked lockup, icon, app icon, acceptance mark.
- Aspect ratio, official minimum screen size and clear space.
- Background variants permitted.
- Usage restrictions, attribution requirements and whether written permission is needed.
- Approval status and supporting email/document if required.
- Screenshots or source files in \`brand-assets/<brand-key>/\`.

### Approval states

Use one of:
- \`APPROVED_FOR_APP_UI\`
- \`OFFICIAL_SOURCE_PERMISSION_UNCONFIRMED\`
- \`WRITTEN_APPROVAL_REQUIRED\`
- \`OFFICIAL_ASSET_NOT_FOUND\`
- \`GENERIC_NON_BRAND\`

Only \`APPROVED_FOR_APP_UI\` assets may be included in a public release build. A personal/local build may use a separate policy only after the app owner has made an informed decision; do not quietly ship an unapproved logo in a public APK.

---

## 4. UI component changes required

### 4.1 Do not put every logo in a circle

The current \`BrandLogoOrChip\` uses a 40dp circle and scales every asset to about 72% of that size. This is unsuitable for horizontal wordmarks, which become very small.

Replace the one-size circular component with an aspect-ratio-aware family:

- \`BrandLogoSquare\`: square app icon or officially approved stand-alone symbol.
- \`BrandLogoLockup\`: full horizontal/stacked official lockup, fitted to a rounded neutral container.
- \`BrandPaymentMark\`: acceptance mark, only inside a payment-method selection/list where its official usage context is satisfied.
- \`BrandPlaceholder\`: generic bank/wallet/service icon plus visible provider name. This is a neutral identification fallback, not a substitute brand logo.

Rules:
- Keep the original artwork proportions; use \`ContentScale.Fit\`.
- Do not clip a logo into a circle if that changes the shape or clear-space requirement.
- Do not recolour, add shadows, create a gradient behind it, stretch, crop a tagline, or redraw the mark.
- Use a light/white logo surface only if that is an approved brand background.
- The brand name should remain visible in text beside the logo; the image itself must not be the only identity cue.
- Provide a useful TalkBack description (e.g. “Logo BCA” or “Logo DANA”) when the image is meaningful; decorative duplicates should be hidden from accessibility.
- Set a minimum usable display size consistent with that brand’s own guideline. Do not shrink an identity mark to fit a tiny leading slot.

### 4.2 Asset registry

Use a central registry, not \`getIdentifier\` magic alone, so source and permission state are explicit:

\`\`\`kotlin
data class BrandAsset(
    val key: String,
    val displayName: String,
    val drawableRes: Int?,
    val variant: BrandLogoVariant,
    val sourceUrl: String?,
    val permissionStatus: BrandPermissionStatus,
    val minimumWidthDp: Int?,
    val aspectRatio: Float?
)
\`\`\`

The registry must not contain a drawable for an asset that is on HOLD. Add automated tests that every non-generic wallet/bill key has one registry entry and every public-build drawable is approved.

---

## 5. Official-source register

The following are current source leads; they do not, by themselves, mean the APK has permission to redistribute the art.

| Brand | Official source | Notes |
|---|---|---|
| BCA | [BCA Brand Assets](https://www.bca.co.id/id/tentang-bca/media-riset/pressroom/Brand-Assets) and [Corporate Identity Manual](https://www.bca.co.id/-/media/Feature/Card/List-Card/Tentang-BCA/Brand-Assets/PDF/Corporate-Identity-Manual--CIM--BCA.pdf) | BCA says do not adapt/transform, and commercial distribution requires written consent. Use the separate “logo without tagline” original asset; do not crop an existing lockup. |
| Mandiri | [Mandiri Brand Guideline](https://www.bankmandiri.co.id/brandguideline) | Artwork must not be redrawn/changed; use needs consultation/approval by Corporate Secretary Group. |
| BRI | [BRI Annual Report 2025](https://bri.co.id/web/guest/api/files?path=%2Fsites%2Fdefault%2Ffiles%2Fdocuments%2FAnnual+Report+BRI+Tahun+2025_Bahasa+%282%29.pdf) | Latest identity reference located in this audit; use current official artwork rather than old third-party logos. |
| BTN | [BTN Company Identity](https://www.btn.co.id/en/About/Governance/Company-Culture/Company-Identity) | Official “Download Primary Logo” page. |
| CIMB Niaga | [CIMB Niaga Annual Report 2025](https://investor.cimbniaga.co.id/) | Locate/download the current logo artwork and identity guide from CIMB Niaga's own investor/brand source. |
| Danamon | [Danamon Annual Report 2022](https://www.danamon.co.id/-/media/ALL-CONTENT-ABOUT-DANAMON/LAPORAN-KEUANGAN/LAPORAN-TAHUNAN/2022/pdf/en/4-Profil-Perusahaan-AR-Bank-Danamon-2022-ENG.pdf) | Describes symbol + logotype as one identity. Use a current source/package before release. |
| BSI | [BSI Annual Report 2024](https://ir.bankbsi.co.id/misc/AR/AR2024-ID/73/) | Describes official mark as wordmark + five-point star icon. |
| LinkAja | [LinkAja official Media Kit](https://linkaja.id/about) | Official page offers downloadable logo ZIP and says use original artwork, don't redraw or change colour/proportion/effects. |
| ShopeePay | [ShopeePay Brand Guidelines](https://product.shopeepay.co.id/products/brand-guidelines) | Standard logo is wallet icon + “Pay” logotype; acceptance mark is specifically for showing payment availability. |
| GoPay | [GoPay Media Kit](https://gopay.co.id/media-kit) | Existing project note says use requires GoPay approval; retain HOLD until approved. |
| DANA | [DANA official website](https://www.dana.id/) | Official asset package/permission not yet evidenced in this audit; request media/brand assets. |
| OVO | [OVO official website](https://www.ovo.id/) | Official asset package/permission not yet evidenced in this audit; request media/brand assets. |
| SeaBank | [SeaBank Indonesia](https://www.seabank.co.id/) | Official asset package/permission not yet evidenced in this audit; request bank artwork. |
| Jago | [Bank Jago Media Assets](https://www.jago.com/en/media-center/media-assets) | Existing project uses the official Play Store app icon; replace/confirm with the current downloadable brand asset and its terms. |
| Netflix | [Netflix Brand Assets](https://brand.netflix.com/en/assets/logos) | Prefer brand-owner downloads over app-listing artwork. |
| Spotify | [Spotify Design Guidelines](https://developer.spotify.com/documentation/design) | Follow the exact guidance for mark, background, clear space and use outside Spotify products. |
| YouTube | [YouTube Brand Resources](https://www.youtube.com/howyoutubeworks/resources/brand-resources/) | Do not use generic YouTube play icon as a product-specific Premium identity unless the guidelines permit it. |
| Google | [Google Brand Resource Center](https://about.google/brand-resource-center/) | Use exact product asset and Google brand usage rules; verify Google One product identity. |

**Source leads that still require direct verification/permission:** Permata, BNI, First Media, Biznet, MyRepublic, Orbit, BPJS Kesehatan, BPJS Ketenagakerjaan, Disney+, Vidio, Prime Video, Apple Music/iCloud, Canva and Microsoft 365. Keep the current generic provider icon + visible service name until an official asset and usage status are recorded.

---

## 6. Release checklist for each logo

- [ ] Asset downloaded from the brand owner or supplied by the brand.
- [ ] Exact variant is appropriate for wallet identity, bill/provider identity or payment acceptance.
- [ ] No colour, shape, proportion or clear-space alteration.
- [ ] Official minimum screen size is met.
- [ ] Light/dark/background rule is respected.
- [ ] Source URL, date and original file saved in \`brand-assets/<key>/\`.
- [ ] Usage rights/permission state reviewed and recorded.
- [ ] Brand name remains visible beside the logo in the app.
- [ ] TalkBack label is meaningful.
- [ ] Asset registry test passes.
- [ ] No unapproved asset is included in the public APK.

---

## 7. Key conclusions

1. The request for official logos is correct, but “officially downloaded” is not sufficient. We must check permission, correct lockup and minimum display size.
2. BCA needs a non-cropped official variant; the existing crop is not consistent with the BCA no-transformation rule.
3. GoPay should be held until the media-kit approval requirement is satisfied.
4. ShopeePay should use its standard wallet identity logo in the wallet list; acceptance mark belongs in a payment-acceptance context.
5. Brand marks should be displayed at a readable aspect ratio, not forced into the same 40dp circle.
6. For providers whose official assets are not available/approved, use a neutral generic icon plus their visible text name—not a fake logo or a third-party icon.

This is an asset governance and UX specification, not legal advice or a statement that any third-party mark is licensed for redistribution.


---

## 8. Runtime implementation status — 2026-12-11

The current APK implementation is deliberately stricter than the initial inventory:

- `Theme.kt` now uses an explicit generated-resource map rather than dynamic `getIdentifier`, so missing assets cannot silently resolve under a different package name.
- Only four first-party/product icons are mapped at runtime: Spotify, Netflix, YouTube Premium and Google One.
- BCA, Bank Jago, GoPay and ShopeePay assets are no longer present in `app/src/main/res/drawable`; their provenance/source files remain under `brand-assets/` for reference. Unsupported providers display a neutral generic institution icon with the provider's visible name.
- Brand-coloured initials are no longer used as a substitute for official logos.
- The UI preserves the image aspect ratio using `ContentScale.Fit`.

### Newly verified changes

1. **BCA:** BCA's live Brand Assets page says its assets are limited to media publication, prohibits modifications, and requires written approval for commercial copying/distribution. Until the intended APK distribution/use is confirmed and the required approval exists, the runtime uses a generic bank icon. Source: https://www.bca.co.id/id/tentang-bca/media-riset/pressroom/brand-assets
2. **Bank Jago:** Bank Jago announced its new visual identity on **11 June 2026**. The old Play Store-derived image in the APK is stale and has been removed. Use the current official combination mark from https://www.jago.com/id/media-center/media-assets (the page exposes https://www.jago.com/images/brand/logo-jago-yellow-re.svg); verify clear space, contrast and exact screen-size rules before adding it.
3. **ShopeePay:** its official guidelines distinguish its standard wallet identity (wallet icon + “Pay” logotype) from an Acceptance Mark. The old project asset is an Acceptance Mark and is not appropriate as a generic wallet logo; it is now held out of the APK. Source: https://product.shopeepay.co.id/products/brand-guidelines
4. **GoPay:** the source media kit stays archived, but the image is not rendered until the project’s approval condition is resolved.

### Release rule

A brand asset is not marked “approved for release” merely because it came from an official website. The source, exact logo variant, intended context, current version, licence/permission, minimum size and clear space must all be recorded. A neutral icon plus the provider name is the deliberate fallback.
