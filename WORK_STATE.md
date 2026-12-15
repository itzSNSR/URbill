# WORK_STATE

## Official release · v1.5.1 (12) · 16 December 2026

[GitHub release](https://github.com/itzSNSR/URbill/releases/tag/v1.5.1) · [Download APK](https://github.com/itzSNSR/URbill/releases/download/v1.5.1/URbill_v1.5.1.apk) · [Update manifest](https://raw.githubusercontent.com/itzSNSR/URbill/main/UPDATE_FEATURE/update.json) · [Announcements](https://raw.githubusercontent.com/itzSNSR/URbill/main/notifications/announcements.json)

The owner approved the existing production-signed Build 12. GitHub marks v1.5.1 as Latest. The APK is the original tested binary. Earlier release and candidate entries below are historical.

### Publication verification

- The source tag `v1.5.1` resolves to `08f8ed27040245ef303cc8182536913a0e6f6e0b`. All 164 source checkpoint files match the tagged inputs after normalizing line endings.
- Verified `com.snsr.urbill`, versionName `1.5.1`, versionCode 12, release, minSdk 26, targetSdk 35. The public download returned HTTP 200. Its SHA-256 `d25ce70338f3c315641b35e35fc5dc28b20bd698f2d634ba53a9e2d6cbc42990` and 20,510,137-byte length match GitHub and the live update feed.
- Verified a single permanent signer with SHA-256 `5c782c4a7ab2d0fb469d14bf28113a7eb841ae908eb7f72aabe73fe74ce4b478`, APK signatures v2 and v3 and 16 KiB alignment. The original signed artifact, checkpoint, test reports and publication evidence are preserved in the local build archive.
- Both public JSON feeds returned HTTP 200. Compared the live data to the updater in v1.5. The newer versionCode, package, signing certificate, HTTPS hosts, size and digest pass its checks. The upgrade retains Room schema 4. Build 11 → 12 was installed in place. The production 7 → 12 Android installer flow was not repeated on a device.
- For the next release use the same signing key and a code greater than 12. The fresh scanner default is on and saved preferences remain authoritative.

## Section 9 · v1.5 (7) published as the official production release · 13 December 2026

[Production APK](Builds/URbill_v1.5.apk) · [GitHub release](https://github.com/itzSNSR/URbill/releases/tag/v1.5) · [Migration guide](MIGRATION_v1.5.md) · [Manual checklist](DEVICE_TEST_CHECKLIST.md)

URbill v1.5 is live. It is the first production-signed release:

- Release `v1.5`, title **"URbill v1.5 — Official Release"**, marked **Latest** and **not** a
  prerelease. Earlier releases `v1.4-testing` and `v1.0-ui-testing` are untouched.
- APK asset `URbill_v1.5.apk`, 15,971,656 bytes, SHA-256
  `c7b97ae7922b928b2acd2b99f5a5a061870e0bced503e689bbf83042539abb79`.
- Direct URL `https://github.com/itzSNSR/URbill/releases/download/v1.5/URbill_v1.5.apk` returns
  HTTP 200 and the downloaded file re-verifies byte for byte.
- Signed with the permanent production keystore, certificate SHA-256
  `5C:78:2C:4A:7A:B2:D0:FB:46:9D:14:BF:28:11:3A:7E:B8:41:AE:90:8E:B7:F7:2A:AB:E7:3F:E7:4C:E4:B4:78`,
  4096-bit RSA, single signer, APK Signature Scheme v2 and v3 both verified, `zipalign -c -P 16`
  passes.
- Source commit `d6621c2` on `main`; manifest commit `c021eec`.
- `UPDATE_FEATURE/update.json` now serves versionCode 7, versionName 1.5, the production APK URL,
  its SHA-256, size 15,971,656 and the production certificate. The raw URL returns the new JSON.
- No heavy Gradle build ran locally. The unsigned release APK from the Codespace was proved to match
  the committed source (497 of 497 zip entries identical to the verified testing build, and all 111
  packed sources hashed equal to the working tree) and was aligned and signed locally.
- Codespace `urbill-build` remains stopped; no build machine holds the keystore.
- Release notes state the known signature-image upload crash as an open defect for a later update,
  and record 122 collected / 112 passed / 0 failures / 10 Android-only unverified.

See **Section 9 continuation** below for the evidence trail. Earlier version reports and handover
instructions are historical.

## Section 8 · v1.5 (7) ready for owner review · 13 December 2026

[Testing APK](Builds/URbill_v1.5_Testing_DebugSigned.apk) · [Verification and test results](Builds/URbill_v1.5_Testing_Verification.md) · [Manual checklist](DEVICE_TEST_CHECKLIST.md)

**112 passed, 10 skipped, 0 failures, 0 errors.** Codespace stopped. Owner-approved Vivo V2437 upgrade to 1.5 (7) passed. Remaining device checks are **NOT RUN**. Distribution still requires approval.

## Historical 1.3 state

The 1.3 work (Sections 4–7) is finished and automated checks pass. A testing pre release is now
published on GitHub and the in app update path has been exercised on a real phone, from the
Check for update button through Android's own installer confirmation.

  Unit tests: **96 collected, 86 run, 10 skipped (6 PDF render, 4 share), 0 failures, 0 errors** on
  the 8A 8C baseline. The 8D round adds `CurrencyTest` (13 tests) and one extra schema age to
  `exportedSchemasUpgradeWithExistingBills`, so the next run collects **109**.
  `:app:compileDebugKotlin` and `:app:testDebugUnitTest` both succeed on the Codespace with the
  whole Section 8A–8C change set in place. No release APK has been built yet.
  Testing pre release: `https://github.com/itzSNSR/URbill/releases/tag/v1.4 testing`
    title "URbill 1.4   TESTING build (known bugs)", flagged `isPrerelease: true`
    content shown as version 1.4.1 / versionCode 6
  Update manifest: `UPDATE_FEATURE/update.json` → versionCode **6**, versionName **1.4.1**
    `apkUrl` …/download/v1.4 testing/URbill_v1.4.1_Testing_DebugSigned.apk
    size 15,832,301 bytes; SHA 256 `dc45dbaf9ad0398846ca6f58bf764b88ec230a9ba393ea8a7c3ff85aec9e32b4`
    `certSha256` `3aaf2b8094cf222cabdd68060b7cc5d5abdf1786b79fdac8c644b880cde104ed` (debug cert)
    `packageName` `com.snsr.urbill`, `minVersionCode` 0, `mandatory` false
  Announcements: `notifications/announcements.json` published; raw URL returns HTTP 200.
  APK: `Builds/URbill_v1.4.1_Testing_DebugSigned.apk`
    package `com.snsr.urbill`, version 1.4.1 (6), minSdk 26, targetSdk 35
    signed with the debug key (`CN=Android Debug`) so it installs **over** the debug signed
    builds already on the phone; zipalign 4 verified, one signer
  `Builds/URbill_v1.4_Testing_DebugSigned.apk` (versionCode 5) is kept on the release as well.

## Why versionCode 6 exists

versionCode 5 is what was installed on the phone. An update check can only be exercised when a
build with a **higher** versionCode exists, and nothing else changed between the two builds except
the CDN host fix that makes the download work at all. versionCode 6 is that build. The channel is
still a testing channel: package `com.snsr.urbill`, debug signing key, `minVersionCode` 0.

## Update path: what was actually observed on the device

Device Vivo V2437, serial `10BF3U1J76001F7`.

1. Settings → Check for update (installed 1.4 / versionCode 5) → "Update found · v1.4.1",
   "versionCode 6 · newer than 5", size 15.1 MB, SHA 256 prefix `dc45dbaf9ad03988…`.
2. "Download and verify APK" → progress to 67% → completed. The earlier failure
   "The APK came from an unexpected address" no longer occurs: GitHub now redirects assets to
   `release assets.githubusercontent.com`, and `ASSET_HOSTS` allowlists that host.
3. Verification passed: "The APK matches the published SHA 256, package, versionCode and this
   app's signing key." → "Install update" → "Android asks you to confirm the install. URbill
   never installs silently."
4. Android's own installer appeared: the first attempt asked to allow unknown sources for URbill
   (per app, `REQUEST_INSTALL_PACKAGES`); after granting it, the chooser listed Package installer,
   Termux, Archive Viewer and "Official installer". Picking Package installer + "Just once" gave
   "Do you want to update this app?" — an in place update, not a fresh install.
5. The install was completed by the owner manually. Result: `versionCode=6`, `versionName=1.4.1`,
   `firstInstallTime` unchanged at 2026 12 12 14:18:33 (so the app was never uninstalled),
   `lastUpdateTime` 2026 12 13 14:58:12. Signature verification was never bypassed.
6. After updating, Settings reads "v1.4.1 · English" and a fresh check says "You have the latest
   version".

## Data after the update

  Billing: 2 products, `cat` ₹1/kg 15.5 kg, `book` ₹100, cart 1 item ₹17.21, bill MS 1056.
  History: 7 bills, ₹4,053.90, credit ₹325.45, MS 1055/1054/1053/1052/1051/1050 as before.
  Statistics: 7 bills, ₹4,053.90, avg ₹579.13, credit ₹325.45.
  Settings: prefix `GSY`, UPI `snsrhere@ybl`, printer `RPP02N · 58 mm`, scanner on, AMOLED theme.
  Items: the saved product photo still loads ("Picture saved on this phone", "Saved image").

## Known bugs kept in this build (do not hide, do not fix yet)

  CRASH ON DEVICE: in a non English language, opening Settings store info or the scanner throws
  `IllegalStateException: No ActivityResultRegistryOwner was provided via
  LocalActivityResultRegistryOwner`. Root cause: `LocalizedApp` replaces `LocalContext` with a
  wrapper and does not re provide the Activity result owner. Fix documented in
  `Settings.kt`/`LocalizedStrings.kt` area: capture `LocalActivityResultRegistryOwner.current`
  before the provider and provide it inside. Not applied, by instruction.
  Translation coverage is the 332 string glossary. Some dynamic messages, long help text, errors
  and accessibility labels remain English.
  Tutorials use the current cart, not an isolated practice database; some anchors (quantity
  sheet, receipt actions) are not registered, so their cards show without a spotlight.
  No complete visual pass across all tabs, camera, SAF, notifications and RTL clipping.

## Section 8 session log

### 2026 12 13 — survey only (no code changed yet)

Read `Goal.md` (Section 8A–8E), `AGENTS.md`, `PROGRESS.md`, `WORK_STATE.md`. Surveyed the files
Section 8 touches: `Scanner.kt`, `Receipts.kt` (ReceiptDoc + SignatureScreen), `ReceiptPdf.kt`,
`PicturePicker.kt`, `Money.kt`, `Display.kt`, `Domain.kt`, `Preferences.kt`, `AppStore.kt`
(routes/AppState), `MainActivity.kt` (LocalizedApp provider at lines 143–156), `Items.kt`,
`Billing.kt`, `Settings.kt`. No Codespace started yet, no build run.

Findings recorded for the work below:
  `LocalizedApp` already re provides `LocalActivityResultRegistryOwner` (MainActivity.kt:150–155),
  so the crash recorded in "Known bugs" has to be re verified, not assumed. It must still be
  checked on device in a non English language before it is called fixed.
  Scanner feedback uses `ToneGenerator(AudioManager.STREAM_MUSIC, 45)` and a 70 ms beep; both
  volume and duration are too quiet to hear on a shop counter.
  `Money.inr`, `inrShort` and `groupIndian` hardcode `₹` and Indian digit grouping; 142 call sites
  across 17 files depend on them, so currency support needs one descriptor in `Money` and a
  default of INR that keeps existing data readable.
  `SignatureScreen` still renders the drawing canvas, Undo/Redo and stroke draft
  (`AppStore.signatureStrokes` / `signatureRedo`); Section 8A supersedes that with upload only.

### 2026 12 13 — scanner sound + 8C start (code edited, not compiled yet)

Scanner sound (owner request, done):
  `screens/Scanner.kt`: `ToneGenerator` is now built at `ToneGenerator.MAX_VOLUME` on
  `STREAM_MUSIC` (was `45`), held once in `remember` with a `DisposableEffect` release, and the
  beep is 150 ms (was 70 ms). It degrades to no sound (nullable) instead of crashing when the tone
  generator cannot be built.
  New `soundAllowed()` reads the live device state: silent ringer mode, media volume 0 or
  `totalSilence` (DND) all mute the beep. The beep still needs `barcode.sound`, and vibration is
  untouched.
  Honest device note: at `MAX_VOLUME` the beep is scaled by the media volume the owner has set.
  A silent phone stays silent, which is what "respect silent settings" means.

8C (in progress):
  Unknown barcode dialog actions no longer share one row: "Create product", "Link existing" and
  "Cancel" are full width stacked buttons, so long labels fit a narrow phone.
  `ScannerCamera.kt`: `CameraBarcodePreview` takes `paused`; pausing detaches the analyzer
  (`clearAnalyzer`) and resuming re attaches it, so no scan callback can arrive while a correction
  dialog is open. The preview and torch keep running.
  `Scanner.kt` passes `paused = unknown != null || linkCode != null`, and `handleRead` also
  returns early in that state as a second guard.
  `Settings.kt`: the root Settings page now has a visible back arrow
  (`ScreenScaffold(onBack = { store.pop() })`); the announcements bell stays on the right.
  `values v31/themes.xml`: the system splash now uses the intro paper colour
  (`urbill_intro_background`, was `splash_background` #F5F7F2) and the official mark
  (`urbill_launcher_foreground`, was the older `ic_launcher_foreground`), so the hand over to the
  approved intro has no visible change.

### 2026 12 13 — 8A signature upload (code edited, not compiled yet)

The drawing canvas is gone; a signature is now uploaded, cropped and saved as a picture.

  `screens/Receipts.kt`: `SignatureScreen` rewritten. Upload via the existing guarded picture picker,
  so the `ActivityNotFoundException` path is still covered by `guardPickerLaunch`. The picked file is
  copied into private storage with `saveBrandImage` first (PNG, so transparency survives), then the
  owner drags a 2.6:1 crop window over it and moves a width slider. "Use this crop" calls
  `saveSignatureImage` (PNG out), sets `signatureImage`, clears any legacy `signature` strokes,
  turns "Show on receipt" on, and deletes the temporary source. "Remove signature" clears the
  picture, the strokes and the receipt switch. The two switches (`Show on receipt`,
  `Paid receipts only`) and the saved preview card are kept.
  Crop drawing is shared maths now: `fittedRect()` letterboxes the picture and `cropWindow()` keeps
  the window inside it, so the preview cannot show a crop the saver cannot produce.
  `state/AppStore.kt`: removed `signatureStrokes` and `signatureRedo` (and the now unused `Offset`
  import). Nothing else referenced them.
  `data/Media.kt`: `saveSignatureImage` no longer calls `coerceIn` for width/height, which throws
  when a picture is smaller than the old 8 px floor. It clamps with `coerceAtLeast(1)`/
  `coerceAtMost(size)` instead.
  `screens/Settings.kt`: the row now reads "Upload a signature" with "Not added"/"Added".
  `test/BrandingBehaviourTest.kt`: the two drawing tests (`signatureDraftSurvivesLeavingTheScreen`,
  `undoAndRedoKeepBothStacks`) are replaced by upload tests — upload reaches the receipt model,
  replacing swaps the stored name, remove clears picture and strokes. The legacy stroke render
  path is untouched, so bills saved with a drawn signature still print.

### 2026 12 13 — 8C tutorial overhaul (code edited, not compiled yet)

Tours are now real, routed, action gated walkthroughs on isolated practice data.

  `state/AppStore.kt`
    `AppState.billByNo(no)` resolves a real bill or the practice bill.
    `AppState` gained transient `tutorialPractice` and `practiceBill` (never serialized, never in
    `bills`, so History/Statistics/exports/ledger/stock are untouched).
    `complete()` has a practice branch: builds the bill with `Repository.practiceSale`, stores it
    only in `practiceBill`, resets the draft and opens `Route.Complete`.
    `set()` short circuits persistence while `practiceBase != null`; `commit()` refuses with
    "Finish the tour to change saved bills", so no archive/payment can touch real records mid tour.
    `beginPractice()` / `endPractice()` snapshot and restore the live `AppState` exactly.
    `seedPracticeCart()` / `ensurePracticeBill()` give cart/checkout/receipt steps a real target.
    Navigation: `openTourRoute()` keeps a single tour route, `goTourTab()` returns to a tab,
    `back()` ends a tour before it pops the stack, `startTutorial()` captures the launch point and
    `endTutorial()`/`finishTutorial()` restore it.
  `data/Repository.kt`: `practiceCatalogue()` (prefixed demo ids, no barcodes, no stock tracking)
  and `practiceSale()` (in memory bill, `practice bill ` id / `P ` number bands, no insert, no
  stock movement).
  `screens/Tutorials.kt`: overlay resolves the anchor, spotlights it, gates `advance = "action"`
  steps on `tutorialActionMark`, opens the screen each anchor actually lives on, and exposes
  "Skip step" only when a required control is genuinely absent after a 2.5 s grace period.
  Anchors mounted everywhere the eight tours point (20 sites): `billing.grid`, `billing.cartbar`,
  `qty.value`, `qty.price`, `cart.discount`, `cart.total`, `checkout.methods`,
  `checkout.complete`, `complete.receipt`, `receipt.actions`, `nav.$id`, `history.tabs`,
  `history.row`, `history.rowmenu`, `items.add`, `settings.charges`, `charges.add`, `charges.row`,
  `settings.backup`.
  `ui/Kit.kt`: `RowItem` accepts a `modifier` so settings rows can host an anchor.
  `screens/Checkout.kt`: "Add items" returns to the Billing grid during a tour instead of popping
  to an empty stack.
  `screens/Receipts.kt`: print/share actions are refused with a toast while a tour is open.

### 2026 12 13 — 8B Temporary Item (code edited, not compiled yet)

A bill only line with no catalogue product behind it. Nothing is written to Items, stock never
moves, and profit stays unknown rather than guessed.

  `model/Domain.kt`
    `CartLine.temporary: Boolean = false` (default keeps every stored draft, backup and bill
    decoding unchanged) plus `isTemporary` which also recognises the `temp item ` id prefix.
    `CartLine.TEMP_PREFIX = "temp item "`; `temporaryLine(...)` builds a line that snapshots its own
    name, quantity, unit, custom unit, rate and optional final total, with `visual = none`,
    `color = neutral` and `costPaise = null`.
  `data/Repository.kt`
    `recordSale` handles a temporary line before the product lookup: no unit comparison, no stock
    deduction, `costPaise = null`. Without this branch the sale threw
    `IllegalArgumentException: Cart product is missing`.
    `validDraft` keeps temporary lines when the catalogue is re read on startup, so a restart no
    longer silently empties a draft that contains one.
    `movements` already filters on `stockDeducted`, so a temporary line never reaches the stock log.
  `state/AppStore.kt`
    `SheetRoute.TempItem(lineId: String? = null)` — the id makes the same sheet edit an existing
    temporary line.
    `addTemporaryItem(name, qtyMilli, unit, customUnit, ratePaise, overridePaise, lineId)` validates
    (non blank name, quantity in range, valid money), appends or updates the line and returns success.
    `complete()` no longer demands a catalogue product for a temporary line.
  `screens/Billing.kt`
    `TemporaryItemBar` — compact full width action pinned at the top of the product content, under the
    category selector and above the products, so it is identical in Grid and List and in every
    category including an empty one. Carries an (i) button.
    `TemporaryItemSheet` — name, sell by group + unit pills (same groups as the product editor),
    custom unit name, quantity, rate, optional custom total, live bill line preview and the total in
    the submit button. Edit mode adds a remove button and updates the existing line.
    The (i) dialog explains that the item is bill only, never touches stock and never invents profit.
  `screens/Checkout.kt`: tapping a temporary line in the cart opens the Temporary Item sheet instead
  of the quantity sheet (which returns early for a missing product).
  `screens/Host.kt`: routes `SheetRoute.TempItem` to the new sheet.

Refunds, cancellation and backup are already safe: `moveStock` only moves lines whose
`stockDeducted` is true (always false for a temporary line), `cancelBill` refunds through the
ledger rather than the catalogue, and the backup/export writers read `bill.items` snapshots.

Add/Edit Product polish in the same pass:

  `ui/Kit.kt`: new `ChipFlow` wraps choice chips onto as many lines as needed. Five chip rows that
  scrolled off screen are now wrapping: Sell By groups, unit pills, category chips, photo actions
  and emoji marks. `Items.kt` lost its last `horizontalScroll` import as a result.
  `screens/Items.kt`: the photo actions are also conditional now — "Crop" only appears when a
  picture exists and "Remove" only when something is set — which removes two dead buttons from a
  new item and keeps the row short enough to read.

### 2026 12 13 — 8A PDF/preview parity (code edited, not compiled yet)

  Real defect found: `data/ReceiptPdf.kt` drew every block at `x = 0` and only advanced `y`, so the
  printed receipt touched the left paper edge while the right margin was `2 x margin`. Both draw
  paths (roll and paginated sheet) now `canvas.save()` / `translate(margin, 0f)` / `restore()`
  around the block loop, which restores an even left and right margin from `previewGeometry`.
  RATE column: the PDF printed only `inr(line.ratePaise)`. It now prints the saved per unit rate
  **and** the resolved unit, `inr(ratePaise) + unitSuffix(unit, customUnit)` (`₹1/kg`, `₹100/piece`,
  custom units and owner entered prices included). New `Column.rateColumnWidth()` measures the widest
  label so the column grows instead of clipping, capped at 34% of the content width, and
  `tableHeader()`/`itemRow()` share it so the columns stay aligned.
  Thermal table parity: `itemRow()` now uses the preview's 9.5 (thermal) / 10 (sheet) size and a
  medium weight amount, and drops the RATE cell entirely on roll paper, matching `ReceiptDoc`.
  `screens/Receipts.kt`: the preview prints the same rate+unit text. The RATE column is measured with
  `rememberTextMeasurer` from the actual strings (54 dp floor, 74 dp cap) and used by both the header
  and the cells, so preview and PDF now show the same value in the same place.

### 2026 12 13 — Section 8 compile round: first build failed, then green

The first remote build of all Section 8 edits failed (`EXIT=1`, BUILD FAILED in 1m 51s). Real causes,
all fixed:

  `Billing.kt:198` used `SheetRoute.TempItem` as an object; it is a data class → `SheetRoute.TempItem()`.
  Experimental `FlowRow` API errors in `Billing.kt` (903/912) and `Items.kt` (119/368/379/415/446/461):
  `ChipFlow` takes plain `@Composable ()  > Unit` content, so the `FlowRowScope` receivers were wrong.
  `Scanner.kt:139/140`: `getNotificationPolicy`/`totalSilence` resolved only on newer APIs/ROMs →
  `NotificationManagerCompat.currentInterruptionFilter` + `INTERRUPTION_FILTER_NONE`.
  `Tutorials.kt:66`: missing `import kotlinx.coroutines.delay`.

Second run: `EXIT=0`, BUILD SUCCESSFUL in 1m 24s. Unit test run: `EXIT=0`, BUILD SUCCESSFUL in 1m 23s.
Re derived per class totals from the pulled XML (`.tmp/remote test results/`):

| Class | Tests | Skipped |
|   |   |   |
| BackupTest | 10 | 0 |
| BrandingBehaviourTest | 16 | 0 |
| BrandingScreenTest | 4 | 0 |
| FinanceTest | 11 | 0 |
| LocalizationTest | 1 | 0 |
| ReceiptPdfRenderTest | 13 | 6 |
| ReceiptPdfTest | 10 | 0 |
| ReceiptShareTest | 16 | 4 |
| RepositoryTest | 9 | 0 |
| UpdateTest | 6 | 0 |
| **Total** | **96** | **10** |

0 failures, 0 errors. The 10 skips are the six PDF render skips and four sharing/file provider skips
that `Goal.md` 8E requires to be either run on a device or reported as NOT RUN.

### 2026 12 13 — 8D currency foundation (code edited, not compiled yet)

The pivot is one mutable display currency instead of ~142 edited call sites:

  `model/Currency.kt` (new, 602 lines, no Android imports so it is unit testable):
  `data class Currency(code, symbol, decimals, name)` with `scale`, `isZeroDecimal`, `isRupee`;
  `object Currencies` with a ~165 row ISO table (`JPY ¥ 0`, `BHD د.ب 3`, `KWD د.ك 3`, …), `all`,
  `INR`, `of(code)` that never throws and falls back to INR.
  `data class Country(name, iso, dial, currencyCode)`; `object Countries` with a ~200 row table, `all`,
  `INDIA`, `of(iso)` and `splitDial()` that prefers the longest matching calling code.
  `object Moneys`: `group` (Indian 2 2 3 grouping only for rupees, Western 3s otherwise), `plain`,
  `text`, `format`, `short`, `parse` (BigDecimal, HALF_UP, rejects too many decimals and negatives,
  range checked) and `phoneParts(dial, national)`.
  `model/Money.kt`: `@Volatile var active: Currency` + `setActive()`. `text`/`inr`/`inrShort` delegate
  to `Moneys`, so every existing call site becomes currency aware; the inline rupee formatting is gone.
  `parse` now scales by the active currency's minor units.
  `state/AppStore.kt`: serialized `countryIso` and `currencyCode` on `AppState`, with
  `val currency` and `val country`. The hand written `state` setter calls `Money.setActive(value.currency)`,
  so the display currency can never drift from saved state. New `setCountry`, `setCurrency` and
  `setCountryAndCurrency`; switching currency is refused while the cart, discount or manual charges
  hold money (those amounts are in the old minor units) and during practice tours.
  `model/Domain.kt`: `Bill.currencyCode: String?` (null = saved before currency support = rupees),
  computed `Bill.currency`, `SaleDetails.dial`, `Bill.dial` + `fullPhone()`, and
  `Customer.dial: String?` (null = legacy Indian number).
  `data/Db.kt` v4: `bills.currency_code TEXT`, `MIGRATION_3_4` adds the column and backfills `'INR'`.
  `data/Mappers.kt` carries the column both ways. `data/Repository.kt` snapshots
  `currencyCode` and `dial` on both the live and the practice bill.
  `screens/Checkout.kt`: `CustomerSheet` keeps an explicit country code per customer (default = shop
  country), strips non digits so a pasted `+91 …` cannot double the code, and previews the normalised
  number. UPI is filtered out of the payment grid and `UpiScreen` early returns for non rupee totals.
  `screens/Receipts.kt`: the WhatsApp note names the saved number; totals format with the bill's own
  currency.
  `ui/Kit.kt`: new `CountryPickerSheet` and `CurrencyPickerSheet` (searchable, offline, paged with a
  "Show more" button — never a nested `LazyColumn`, because `UrbSheet`'s body is already a scrolling
  `ColumnScope`), `CountryDialField` (calling code chip + national number) and `currencyPrefix()`.
  `BtnVariant.GHOST` does not exist; the paged pickers use `OUTLINE`.
  `screens/Onboarding.kt`: new step 6, `RegionScreen` — country, calling code and currency, with the
  country's usual currency pre selected, an override picker and a manual three letter code entry that
  is validated. No location permission, no network. Reachable again from Settings.
  `screens/Settings.kt`: new "Country & currency" row and `RegionPage`, with a confirmation dialog
  before a currency switch clears an open bill. The brand phone field is now free text international
  (`+91 98470 12345` placeholder + hint) because it is printed verbatim on receipts.

### 8D currency round — remaining surfaces (2026 12 13, not compiled yet)

  `screens/Util.kt`: `moneyShort(v: Double)` replaced by `moneyShort(minor: Long, currency: Currency =
  Money.active) = Moneys.short(minor, currency)`. It had no call sites, so the signed change is safe;
  stat figures now come from the currency aware compact formatter instead of a rupee only `Double`.
  New imports `Currency`, `Money`, `Moneys`.
  `screens/Checkout.kt`: payment grid still filters UPI out for non rupee totals; the manual charges
  label and field prefix use `currencyPrefix(s.currency)`; the cash `Amount received` and credit
  `Amount paid now` fields use the active prefix; the UPI note reads only for rupees. New
  `private fun cashRounds(currency, total)` builds the quick cash chips by multiplying the currency's
  minor unit scale, so a rupee bill offers ₹10/₹100/₹500/₹2000 while any other currency rounds to
  whole units — a USD bill can never show a ₹2000 style chip. Amounts stay integer minor units.
  `screens/History.kt`: the two refund/settle `prefix = "₹"` fields now use the bill's own symbol.
  Every per bill figure (row totals, due, refunded, ledger rows, sheet sub, detail amounts, and the
  void/mark paid/refund dialogs) formats with `bill.currency`. The History header totals (today,
  outstanding credit, per date sales, archived total) add only bills saved in the active currency and
  say so in a comment, so unlike currencies are never summed.
  `screens/Stats.kt`: `SalesTab` derives `same` = bills whose currency snapshot matches the shop
  currency and feeds it to gross, discount, outstanding, average, the 7 day chart, collected by method,
  the week over week trend and best selling amounts. Mixed currency totals are structurally
  impossible instead of merely unlikely.
  `screens/Settings.kt`: the custom charge amount field prefix is `currencyPrefix(s.currency)`; the
  last hardcoded rupee symbol in a money input is gone.
  `screens/Receipts.kt`: `ReceiptDoc` keeps `val money = bill.currency` and passes it to every in document
  figure — pad rate column, line amounts, subtotal, discount, charges, total, cash/paid/outstanding,
  refunded — plus the share sheet summary, so an old rupee bill still prints rupees after a currency
  switch. The preview now matches the PDF, which already used `bill.currency`.
  `data/ReceiptPdf.kt`: both customer number lines print `bill.fullPhone() ?: bill.phone`, so a saved
  country code reaches paper and a legacy number still prints exactly as stored.
  `data/Transfers.kt`: the CSV export phone cell uses `bill.fullPhone()`, so exports carry the dial code.

A repo wide grep for `₹` in `app/src/main/java` now returns only comments and KDoc examples
(`Money.kt`, `Currency.kt`, `ReceiptPdf.kt`); no money is rendered with a rupee symbol any more.

## Files changed but not committed (hand off 2026 12 13)

`git status` at hand off. `HEAD` = `b013947` on `main`. Everything here is preserved as is.

Modified (29):
`Goal.md`, `WORK_STATE.md`, `app/src/main/java/com/snsr/urbill/data/{Db,Mappers,Media,ReceiptPdf,Repository,Transfers}.kt`,
`app/src/main/java/com/snsr/urbill/model/{Domain,Money}.kt`,
`app/src/main/java/com/snsr/urbill/screens/{Billing,Checkout,History,Host,Items,Onboarding,Receipts,Scanner,ScannerCamera,Settings,Stats,Tutorials,Util}.kt`,
`app/src/main/java/com/snsr/urbill/state/AppStore.kt`, `app/src/main/java/com/snsr/urbill/ui/Kit.kt`,
`app/src/main/res/values v31/themes.xml`,
`app/src/test/java/com/snsr/urbill/{BrandingBehaviourTest,ReceiptPdfRenderTest,RepositoryTest}.kt`

New, untracked (the only source files a new agent must keep):
`app/src/main/java/com/snsr/urbill/model/Currency.kt`
`app/src/test/java/com/snsr/urbill/CurrencyTest.kt`

Untracked but not source — leave alone, do not delete: `reference/`, `URbill UI/URbill_Intro_Preview.html`,
`Intro 20Animation.zip`, `URBill Android App UI Reference Board.png`, `URBill_Actual_App_Screenshots.zip`,
`urbill by snsr *.zip`, `build_errors.txt`, `errors_verbose.txt`, `image_58e05352.jpg`, `image_e201c7e4.png`.

Build logs kept: `.tmp/cs 8d verify.log`, ` verify2.log`, ` verify3.log`, ` verify4.log`.

Codespace `urbill build pjv7r6jg5v45f64vq` was stopped at hand off; `gh codespace ssh  c <id>` restarts it
automatically. `/workspaces/urbill src` holds the last unpacked tree.
### 8D verification rounds — compile green, tests converging (2026 12 13)

Work stopped here on the owner's instruction and handed to another agent. Nothing is committed,
pushed, installed or released; `HEAD` is still `b013947` and every source change below is
uncommitted working tree state.

Four remote rounds, each `:app:compileDebugKotlin :app:testDebugUnitTest` with ` Unsigned` on
`urbill build pjv7r6jg5v45f64vq`:

| Log | Result | Errors |
|     |     |     |
| `.tmp/cs 8d verify.log` | BUILD FAILED 1m10s | 16 `e:` lines |
| `.tmp/cs 8d verify2.log` | BUILD FAILED 45s | 7 `e:` lines (6 distinct) |
| `.tmp/cs 8d verify3.log` | **compile clean**, tests ran | 3 failing tests |
| `.tmp/cs 8d verify4.log` | BUILD FAILED 35s | 21 `e:` lines, all in two test files |

Round 1 fixes: `Domain.inr` widened to three arguments (`Receipts.kt` ×3), `Kit.kt` gained
`filled.Info` and a named `onPick`, `Settings.kt` gained `filled.Lock` plus a `String.Replace`
picker rewrite and `currencyPrefix(store.state.currency)`.

Round 2 fixes: `screens/Billing.kt` `TemporaryItemSheet` now hoists `val s = store.state` (both
`Unresolved reference 's'` gone), `screens/Onboarding.kt` `RegionScreen` calls `CountryPickerSheet`
with named `onPick`/`onClose`, and `Settings.kt` uses `existing?.value?.let { Money.text(it) }`.

Round 3 — **compilation is green** and the suite collected 96 tests: 3 failed, 10 skipped.

1. `FinanceTest.exactInputsAndRounding` (FinanceTest.kt:33). `Money.parse` had gained a
   "fraction digits beyond the currency" rejection, so `"123.445"` returned null instead of
   rounding. Reverted to explicit HALF_UP rounding in **`model/Money.kt`** (`parse`), because
   `Goal.md` 8D asks for explicit rounding, not rejection; the KDoc now says so. **This edit has
   not been compiled or tested yet.**
2. `ReceiptPdfRenderTest.customerNumberWordingMatchesThePreview` (line 148). The test still expected
   the old `Customer number: 9876543210`; the PDF now prints `bill.fullPhone()`, so the assertion was
   stale, not the code. Updated in **`app/src/test/.../ReceiptPdfRenderTest.kt`** to expect
   `Customer number: +919876543210`. **Not yet compiled.**
3. `RepositoryTest.exportedSchemasUpgradeWithExistingBills` (RoomConnectionManager.kt:221). The test
   only walked schema versions 1–2 while the database is now version 4, so no migration ended at the
   live version. Updated in **`app/src/test/.../RepositoryTest.kt`** to loop `1..3`, register
   `MIGRATION_3_4`, use `version >= 2` for `archived`/demo flags, and assert the migrated bill reads
   back `currencyCode == "INR"`. **Not yet compiled.**

Round 4 exposed only test source errors, no main source error: `CurrencyTest.kt` used
`Money.text(paise, currency)` (the two argument helper is `Moneys.text`) and
`ReceiptPdfRenderTest.kt` tried to build `SaleDetails(dial = …)`, whose parameter is named `dial`
only on `Bill`, not on `SaleDetails`, so Kotlin fell back to the synthetic serializer constructor.
`CurrencyTest` was fixed to `Moneys.text`, and the `SaleDetails` line was replaced by a
`bill.fullPhone()` assertion — but **that last rewrite dropped the "stored dial code" coverage
and the round has not been re run, so the current tree is unverified.**

Also added in this round, not yet run:

  **`app/src/test/java/com/snsr/urbill/CurrencyTest.kt` (new, 13 tests)**: bundled catalogue size,
  ISO minor units (USD/EUR 2, JPY/KRW 0, KWD/BHD 3), unknown code fallback, every country's
  currency resolving, Indian vs western grouping, zero  and three decimal rendering, parsing per
  precision, an old rupee bill keeping rupees after the shop switches to dollars, unlike
  currencies never summed, phone normalisation (`+91`, `+44`, leading zero strip, space handling),
  `Countries.splitDial` longest prefix (`+971` stays UAE), no single global length rule, compact
  figures (`₹1.5L`, `$1.5M`, `$34k`). With it the suite should collect **109**.
  **`screens/History.kt`**: `AmountCell` took `value != inr(0)` to decide the warn colour, which
  compared formatted text against the *active* currency. It now takes an explicit
  `highlight: Boolean`, and the Due cell passes `due > 0`, so an old dollar bill no longer colours
  or fails to colour its due amount because of the rupee comparison.

## Unfinished requirements (8D and later)

8D remaining: localized money aware strings for discounts/taxes, payment and refund copy, export
headers and tutorial examples still read as rupees in places; a custom (non ISO) currency code is
not yet enterable from the UI (only the bundled list); no test yet proves a draft priced in the old
currency is blocked or repriced on a currency switch, which `Goal.md` 8D demands explicitly.

8E not started: no `:app:assembleRelease`/`assembleDebug` run, no regenerated
`app/schemas/com.snsr.urbill.data.UrbillDatabase/4.json` (still only 1–3 on disk, so the schema
export must be produced by a remote run before the migration test can pass), no version bump
(versionName is still 1.4.1 / versionCode 6 → target **1.5 / 7**), no v1.5 APK, no zipalign/signer
verification, no SHA 256 or size record, and no 8A device logcat evidence for the original
signature save crash. Six native PDF skips and four sharing/file provider skips still need real
instrumentation or an explicit NOT RUN record.

8A/8B/8C code is in the tree but their tests are not written; the 8C device checks (originating tab
retained, splash hand over, tutorial isolation, practice bill absent from History) are unrun.

## Section 8 final continuation · 13 December 2026 (IST)

1. Restore tests and retrieve Room 4.
2. Finish region, price protection, precision, localization and portable records.
3. Run targeted regressions, full suite and unsigned assembly on the existing Codespace.
4. Stop remote compute, sign and verify locally, record device checklist.

- 22:06 Read handover and checked git status. Saved .tmp/section8-before-final.tgz, verified build allowlist and existing urbill-build-pjv7r6jg5v45f64vq (Shutdown). Billing API returned 404 due to missing user scope. ReceiptPdfRenderTest now copies existing SaleDetails with dial 44, asserts +44 text and retains +91. Next check quota and run baseline.
- 22:07 CLI authentication OK, browser denied GitHub quota page. Requested confirmation of included allowance or hard spending block. No remote compute started. Preserve baseline sources separately while reviewing independent 8D work.
- 22:08 Owner confirmed Codespace quota. Starting existing build host for the 109-test baseline. Review found PDF figures, export cells, report sums, percentage parsing and historical refund entry still depend on shop currency. Checkout also loses per-customer dial.
- 22:08 Codespace Available. .tmp/cs-8d-verify5.log using -PurbillUnsigned :app:compileDebugKotlin :app:testDebugUnitTest :app:assembleDebug. Baseline archive .tmp/section8-baseline.tgz.
- 22:08 Compared currency fixtures with actual catalogue. Corrected KWD symbol to د.ك and the INR assertion that dropped 50 paise. splitDial now requires explicit + to avoid treating a local number starting 98 as Iranian. Verify against baseline XML.
- 22:09 First schema pull found only 1–3. Remote JDK 21.0.13.1. Re-run KSP explicitly if skipped by incremental build.
- 22:10 Baseline run ended. See .tmp/cs-8d-verify5.log. Retrieving XML for exact counts.
- 22:11 Debug APK assembled remotely. Test output reports three CurrencyTest failures at lines 180, 90 and 73 matching the explicit prefix, KWD and fractional display fixes. Awaiting XML before next KSP/test run.
- 22:11 Round 5 XML .tmp/8d5-xml shows 110 collected (14 CurrencyTest, not 13), 97 passed, 3 failed, 10 skipped. Finance rounding, PDF customer number and schema 1–3 migration all passed. Started round 6 with corrected fixtures and forced KSP.
- 22:12 Added validated currency and region definitions, national number validation, exact compact formatting, language-specific separators and independent basis points. Added bill/product/charge currency JSON snapshots to Domain.kt, Db.kt and Mappers.kt. Final 4.json must be regenerated after these changes.
- 22:12 cs-8d-verify6 ended. BUILD SUCCESSFUL in 55s
- 22:13 AppStore and Repository now block switching a priced draft, use currency-scoped fixed charges, guard sale/UPI and preserve customer dial. Products, drafts, backup validation, practice examples and real sales now carry currency. Practice add uses cart change because edits there do not increment the database revision.
- 22:13 Step 1 passed. Codespace -PurbillUnsigned :app:kspDebugKotlin --rerun :app:testDebugUnitTest (.tmp/cs-8d-verify6.log and -xml) generated 4.json, retrieved locally. 110 collected, 100 passed including all 14 CurrencyTest and all three former regressions, 10 platform skips, 0 failures/errors. Device checks NOT RUN.
- 22:14 Shared region editor now supports offline lookup, manual country/dial and custom currency in setup and Settings. Customer sheet validates local or pasted international input. Percentage entry and fixed charge editing use independent scales. Next finish catalogue, PDF and historical payment paths.
- 22:14 Filtered Billing and scanner to matching prices. Items edits use their own price, MRP, cost and price-rule context. Refunds and settlements parse with bill precision, and UPI is filtered. Receipt preview and PDF use a shared rate label and saved context. Starting remote compile with new Room columns.
- 22:15 Currency, symbol and precision now travel with CSV/XLSX bill and product rows. Legacy missing headers default to INR. Preserved national phone, correction rows and basis points. Grouped report pages and export preview by full currency and removed page truncation.
- 22:16 cs-8d-regions ended. e: file:///workspaces/urbill-src/app/src/main/java/com/snsr/urbill/state/AppStore.kt:1038:28 Argument type mismatch: actual type is 'List<String>', but 'Set<String>' was expected. BUILD FAILED in 48s
- 22:18 Regions compile failed at AppStore.kt:1038 (List vs Set). Fixed practice id type and addressed testable tour gaps. Practice history and charges now have isolated rows, route anchors target their actual screens, unrelated actions cannot advance the tour, nested Back no longer duplicates Settings. Added scanner pause predicate and disabled practice transfer and UPI paths.
- 22:18 Retrieved regenerated Room schema 4 and confirmed currency_json on bills, products and charges. Read-only GitHub release list and live/local manifest show highest v1.4.1 (6) matching owner device report. Local SDK 35, JDK 21 and existing testing keystore present. No ADB or metadata edits.
- 22:19 Added six automated cases for custom input, locale and rounding, draft switch rejection, stock and UPI guards, real Room and ZIP lifecycle, refund ledger, mixed report pages, all three transfer formats and malformed metadata.
- 22:20 cs-8d-io ended. BUILD SUCCESSFUL in 1m 32s
- 22:21 8D persistence and UI milestone. .tmp/cs-8d-io.log and -xml confirm 110 collected, 100 passed, 10 skipped, zero failures/errors after Room 4, region, export and routing changes. Original prices and fixed charges retain separate contexts. Extra regressions pending.
- 22:21 Added four targeted media, scanner, navigation, temporary line and eight-tour state regressions. Set app/build.gradle.kts to 1.5 (7). Starting full remote suite. No live JSON changes.
- 22:22 cs-8e-regress ended. 120 tests completed, 1 failed, 10 skipped BUILD FAILED in 1m 15s
- 22:24 120 collected, 109 passed, 10 skipped, one failure. Tour fixture omitted the shop prefix. Asserted the exact prefixed practice number, demo flag and no stock deduction. Added Section 8 locale tables and RTL resource check. Removed fixed rupee examples and matched sample preview precision.
- 22:24 Applied translated payment, refund, discount, price and tax labels, localized numeric examples and saved-bill context to completion. Stable English export headers and receipt document text retained. Starting remote validation.
- 22:25 Verified 57 distinct resource keys in each of eight folders. Local v1.4.1 APK hash matches live metadata, package com.snsr.urbill (6), v2+v3, one signer 3aaf…04ed. git diff --check clean (line ending warnings only).
- 22:26 cs-8e-locale ended. BUILD SUCCESSFUL in 1m 17s
- 22:26 8D and automated 8E milestone. .tmp/cs-8e-locale.log and -xml show 120 collected, 110 passed, 10 Android-specific skips, 0 failures/errors. Includes 16 currency tests, 14 backup tests, all eight practice route flows, transparent crop, scanner debounce, nested Back and locale/RTL checks. No physical-device claims.
- 22:28 Blocked stale Undo and foreign cart writes, kept original customer dial, added dedicated card checkout and hid non-INR UPI settings. Backups now use format 2 with totals grouped by currency, read v1 ZIPs, keep archived bills with matching audit markers on merge. Added old ZIP, mixed audit and stale Undo tests.
- 22:29 Added Robolectric Arabic Compose registration test for image and permission launchers. Kept the quantity tour sheet in the coach-mark window so it cannot cover the walkthrough controls, and dispose stale anchor bounds. Normal sheets retain Material modal behavior.
- 22:30 Started .tmp/cs-8e-acceptance.log with -PurbillUnsigned :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease on existing host. Local Builds has no v1.5 artifact yet. Preparing manual acceptance evidence.
- 22:30 Added v1.5 manual checks at top of DEVICE_TEST_CHECKLIST.md with explicit NOT RUN for each device area, including ten gated tests. Updated AGENTS.md project facts for 1.5, Room 4 and v2 backups.
- 22:31 Acceptance source snapshot and schema have identical local/remote hashes. 4.json SHA-256 76dc62a862ffc9b2ec07379a5e077f32fcaaafb50c741a107f6ede9f0827dc56. Remote build reached both KSP tasks.
- 22:33 cs-8e-acceptance ended. BUILD SUCCESSFUL in 3m 30s
- 22:33 Codespace acceptance succeeded in 3m 30s. -PurbillUnsigned :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease including lintVitalRelease. .tmp/cs-8e-acceptance-xml confirms 122 collected, 112 passed, all 16 CurrencyTest and all three previous regressions passed. Six native PDF and four share checks skipped, zero failures or errors. Physical tests NOT RUN.
- 22:34 Retrieved .tmp/urbill-15-final-gradle.log and .tmp/urbill-v15-unsigned.apk. Codespace and local SHA-256 match at 1a601fbe794242866f0b4c7453547e22ed711486414ceeedc4cedeac4a9f5c26 for the unsigned 15,911,961-byte release. aapt2 confirmed com.snsr.urbill 1.5 (7) min 26 target 35. Stopping remote compute.
- 22:34 Aligned the retrieved release with zipalign -P 16 -f 4 and signed a local candidate in .tmp with the existing Android testing keystore. No production key used. Checking the signer before copying to Builds.
- 22:34 Signed candidate passed local SDK verification. Its sole signing certificate matches the v1.4.1 testing APK. Saved Builds/URbill_v1.5_Testing_DebugSigned.apk without overwriting earlier artifacts.
- 22:34 Verified final Builds/URbill_v1.5_Testing_DebugSigned.apk using Android build-tools 35.0.0. URbill com.snsr.urbill 1.5 (7), min 26 target 35, non-debuggable, v2/v3 valid, zipalign -c -P 16 -v 4 passed. One v1.4.1 testing signer SHA-256 3aaf2b8094cf222cabdd68060b7cc5d5abdf1786b79fdac8c644b880cde104ed. APK 15,967,564 bytes, SHA-256 bbd037ebbe8bcb24eeeea3bb3882c69003533debee28be026abcf30a04012e7a.
- 22:35 Stopped existing urbill-build-pjv7r6jg5v45f64vq after artifact retrieval. GitHub API verified Shutdown. All heavy tasks ran there. Local signing and verification finished while the shutdown was pending.
- 22:35 All 111 files in the exact source archive used on the Codespace match local build inputs byte for byte, including schema 4. Cross-checked the manual QAZ arithmetic and +44/+91 examples against the passing test cases. Compiler warnings remain, including deprecated APIs and redundant Json creation.
- 22:36 Created Builds/URbill_v1.5_Testing_Verification.md from the verified final hash, exact Gradle commands and 11 XML reports. Listed the 10 skipped methods by name. The owner checklist remains NOT RUN.
- 22:37 Updated current status at the top of both project records and connected the manual checklist to the verified APK and evidence. PROGRESS lists Section 8 files, currency policy, ZIP compatibility and device limitations.
- 22:37 Section 8 handover complete. git diff --check passed, HEAD b013947, no staged files or changes to live metadata. APK hash and all handover links rechecked. Next action is owner review of Builds/URbill_v1.5_Testing_DebugSigned.apk and DEVICE_TEST_CHECKLIST.md. No installation, release, push or other distribution authorized. Device tests NOT RUN.
- 22:40 Owner approved installation on Vivo. Verified Vivo V2437 with com.snsr.urbill 1.4.1 (6) and matching local v1.5 APK checksum. Proceeding with in-place update only.
- 22:40 Owner-approved Vivo V2437 in-place adb install -r succeeded. Verified 1.5 (7), same first install time and data directory inode, installed APK SHA-256 matches Builds. No uninstall or clearing. App launch and business data checks NOT RUN.

## Section 9 continuation · release execution · 13 December 2026 (IST)

1. Confirm the retrieved unsigned release still matches source, without a local Gradle build.
2. Align, sign and verify the production APK with the permanent keystore.
3. Commit the approved source, publish the release and point the update manifest at it.
4. Record the migration path for testing installs and close out the project records.

- 22:41 Compared the working tree with the source archive used on the Codespace. All 111 packed files hash equal, including schema 4.json and the ten untracked Section 8 sources, so no edit happened after the remote build. The unsigned APK was reused as is; no local Gradle build was started.
- 22:42 Cross-checked the 497 non-META-INF entries of .tmp/urbill-v15-unsigned.apk against the already verified Builds/URbill_v1.5_Testing_DebugSigned.apk. Every entry matched, confirming the retrieved artifact is the same code that passed 122/112/0.
- 22:43 Aligned with build-tools 35.0.0 zipalign -P 16 -f 4 and signed with signing/urbill-release.jks, alias urbill. The initial candidate was signed before zipalign; it was discarded and the aligned file was signed instead so the archive is aligned before signing, per Android guidance.
- 22:44 apksigner verify reports Verifies, v2 true, v3 true, one signer, certificate SHA-256 5c782c4a7ab2d0fb469d14bf28113a7eb841ae908eb7f72aabe73fe74ce4b478, RSA 4096, CN=URbill, OU=SNSR, O=SNSR, L=Thrissur, ST=Kerala, C=IN, private key 4096-bit. Expiry 2054-04-29.
- 22:44 v1 JAR scheme reports false, the same result the published v1.3 production APK gives. minSdk 26 means Android verifies v2/v3, so this is expected for release builds and not a defect. jarsigner confirms the JAR manifest and signature block are present and the signer certificate expires 2054-04-29.
- 22:44 zipalign -c -P 16 -v 4 passes. aapt2 badging reports package com.snsr.urbill, versionCode 7, versionName 1.5, targetSdk 35, label URbill, launcher com.snsr.urbill.MainActivity. Final size 15,971,656 bytes.
- 22:45 Saved Builds/URbill_v1.5.apk, SHA-256 c7b97ae7922b928b2acd2b99f5a5a061870e0bced503e689bbf83042539abb79. Earlier artifacts were not overwritten.
- 23:05 Staged 53 paths: 41 tracked modifications plus Currency.kt, CurrencyTest.kt, the eight section8.xml files, schema 4.json and the intro preview page. Left out both dated source zips, both screenshot zips, the reference artwork, the two error logs and the reference folder. Scanned the staged diff for keystore passwords, private keys and GitHub tokens; none present. keystore.properties and Builds/ remained ignored.
- 23:05 Committed d6621c2 "URbill v1.5 (7) - production release" and pushed main to origin.
- 23:36 Created release v1.5 with --latest: title "URbill v1.5 — Official Release", isPrerelease false, isDraft false, target main. The API confirms the asset digest matches the local SHA-256 and size 15,971,656. GitHub reports the release as Latest; v1.4-testing and v1.0-ui-testing are unchanged and still prereleases.
- 23:37 Downloaded the asset through the public URL. HTTP 200, 15,971,656 bytes, SHA-256 equal, apksigner Verifies with v2/v3 and the production certificate, zipalign -c -P 16 passes, badging reads 1.5 (7). The published artifact is the verified one.
- 23:38 Rewrote UPDATE_FEATURE/update.json for production: versionCode 7, versionName 1.5, the v1.5 APK URL, release URL, production certSha256, size and SHA-256. JSON parses, every field cross-checks against the APK, and manifestError() accepts it because the host is github.com, the digest is 64 hex characters and minVersionCode 0 is within bounds.
- 23:38 Committed c021eec and pushed. The raw URL on main now serves the production manifest, so installed production builds see versionCode 7 and report latest; debug-signed testing installs are still refused by eligibility() and by the certificate comparison in verifyApk().
- 23:39 Wrote MIGRATION_v1.5.md. It documents the debug-to-production certificate mismatch, the export-uninstall-install-restore order, where the data lives, the 1.3 production bridge, and that the app never uninstalls or clears itself.
- 23:40 No Codespace was started in this session, and urbill-build-pjv7r6jg5v45f64vq remains Shutdown. The keystore never left this machine.
