# URbill progress

## Official release · v1.5.1 (12) · 16 December 2026

[GitHub release](https://github.com/itzSNSR/URbill/releases/tag/v1.5.1) · [Download APK](https://github.com/itzSNSR/URbill/releases/download/v1.5.1/URbill_v1.5.1.apk) · [Update manifest](https://raw.githubusercontent.com/itzSNSR/URbill/main/UPDATE_FEATURE/update.json) · [Announcements](https://raw.githubusercontent.com/itzSNSR/URbill/main/notifications/announcements.json)

The owner approved the existing production-signed Build 12. GitHub marks v1.5.1 as Latest. The APK is the original tested binary. Earlier release and candidate entries below are historical.

- Published source `08f8ed2` after retaining the existing announcement commit `4ee2476`. Published the update manifest and release announcement in `c8c6217`. All previous releases and announcement entries remain available.
- Verified the public download byte for byte. The signed APK is 20,510,137 bytes. SHA-256 `d25ce70338f3c315641b35e35fc5dc28b20bd698f2d634ba53a9e2d6cbc42990`.
- The approved build ran 209 tests. 197 passed, 0 failed, 0 errors and 12 native PDF and sharing checks were skipped. Coverage includes the rendered crop-to-product workflow, retained form inputs, shared photos, saved scanner preferences and in-place editor updates.
- Production v1.5 users can select Settings → Check for Update. Android requires user consent to install. The approved Build 12 already has the release versionCode. See [migration guidance](MIGRATION_v1.5.md) for older debug-signed installs.

## Section 9 · v1.5 (7) published as the official production release · 13 December 2026

[Production APK](Builds/URbill_v1.5.apk) · [GitHub release](https://github.com/itzSNSR/URbill/releases/tag/v1.5) · [Migration guide](MIGRATION_v1.5.md) · [Manual checklist](DEVICE_TEST_CHECKLIST.md)

URbill v1.5 is released. The release is titled **"URbill v1.5 — Official Release"**, tagged `v1.5`,
marked **Latest** and **not** a prerelease. `v1.4-testing` and `v1.0-ui-testing` are preserved.

## Released artifact

- `URbill_v1.5.apk`, 15,971,656 bytes (15.23 MB), SHA-256
  `c7b97ae7922b928b2acd2b99f5a5a061870e0bced503e689bbf83042539abb79`.
- Package `com.snsr.urbill`, versionName `1.5`, versionCode `7`, minSdk 26, targetSdk 35, label
  `URbill`, launcher `com.snsr.urbill.MainActivity`.
- Signed with the permanent production keystore, one signer, RSA 4096, certificate SHA-256
  `5C:78:2C:4A:7A:B2:D0:FB:46:9D:14:BF:28:11:3A:7E:B8:41:AE:90:8E:B7:F7:2A:AB:E7:3F:E7:4C:E4:B4:78`,
  valid to 2054-04-29. APK Signature Scheme v2 and v3 verify; `zipalign -c -P 16` passes.
- Direct URL `https://github.com/itzSNSR/URbill/releases/download/v1.5/URbill_v1.5.apk` returns
  HTTP 200, and the downloaded file re-verifies with the same hash, signer and alignment.

## How the APK was produced

No heavy Gradle build ran locally. The unsigned release APK from the Codespace was confirmed to
match the committed source twice: 497 of 497 archive entries identical to the already verified
testing build, and all 111 packed sources hashed equal to the working tree. It was then aligned with
`zipalign -P 16 -f 4` and signed with `signing/urbill-release.jks`. The keystore stayed on this
machine; no build host received it.

## Update channel

`UPDATE_FEATURE/update.json` on `main` now serves versionCode 7, versionName 1.5, the production APK
URL, size 15,971,656, the APK SHA-256 and the production `certSha256`. The in-app checks are
unchanged: package name, versionCode, SHA-256, size and signing certificate are all compared before
an install is offered, and no verification step is bypassed. Production installs see 1.5 as current.
Debug-signed testing installs are refused by `eligibility()` and by the certificate comparison in
`verifyApk()`; [MIGRATION_v1.5.md](MIGRATION_v1.5.md) documents the export, uninstall, install,
restore path. The app never uninstalls itself or clears its own data.

## Source

- Code commit `d6621c2` — 53 paths, the completed Section 8 source plus `Currency.kt`,
  `CurrencyTest.kt`, eight `section8.xml` locale files, Room schema `4.json` and the intro preview.
- Manifest commit `c021eec`.
- Excluded from the repository: keystore and `keystore.properties`, `Builds/`, `.tmp/`, both dated
  source zips, the screenshot and animation zips, reference artwork and the two error logs.

## Validation and known issue

122 tests collected, 112 passed, 0 failures, 0 errors; 10 checks are Android-specific and could not
run on the build machine. Physical device results beyond the owner-approved Vivo V2437 upgrade are
**NOT RUN**. The signature-image upload crash is documented as a known issue in the release notes
and is deferred to a later update by instruction. v1.5.1 was not started.

## Section 8 · v1.5 (7) ready for owner review · 13 December 2026

[Testing APK](Builds/URbill_v1.5_Testing_DebugSigned.apk) · [Verification and test results](Builds/URbill_v1.5_Testing_Verification.md) · [Manual checklist](DEVICE_TEST_CHECKLIST.md)

**112 passed, 10 skipped, 0 failures, 0 errors.** Codespace stopped. Owner-approved Vivo V2437 upgrade to 1.5 (7) passed. Remaining device checks are **NOT RUN**. Distribution still requires approval.

See **Section 8 final continuation** below for the completed work. Earlier version reports and handover instructions are historical.

## Production data integration

12 December 2026 · local working tree on main · 1.3 (4)

## Implemented

- AppStore loads Room and DataStore asynchronously. Edits queue in order. A Room revision rejects stale writes. Checkout and bill actions wait for a committed transaction and reload before showing success.
- Room schema 3 stores immutable sale details and unique public numbers. Checkout consumes the draft, allocates the counter, writes payment events and deducts tracked stock in one transaction. Archive keeps the ledger. Deletion uses audit tombstones. Cancellation records confirmed returns once.
- The serializable portion of AppState contains preferences. Records and drafts are transient in this serializer. A pending settings entry in Room allows a failed DataStore write to be retried at startup.
- Legacy migration preserves the source and a byte-verified private copy. It validates identities and amounts, imports the draft, settings and records and checks the Room readback before marking initialization complete. A failed load offers reload and export of the original JSON when available. Do not clear storage to recover.
- Legacy epochs use the device time zone at import. Missing epochs remain unknown and are excluded from dated reports. Legacy demo flags require review in History. Clear Demo leaves these bills and unverified products untouched. New bills use product provenance.
- Money uses paise, percentages use basis points, quantities use thousandths. Lines and percentage amounts round half up. History and Statistics use local business dates. Collected amounts reflect the current ledger for sales in the selected period.

## Verification

- The first local compile produced 262 Kotlin diagnostics. Final offline compileDebugKotlin, testDebugUnitTest and assembleDebug passed. All 12 JUnit and Robolectric tests passed with zero skips. They cover v1 and v2 Room upgrades, legacy conversion and recovery, rollback on a failed ledger insert, rapid AppStore edits and double checkout, payments, refunds, cancellation, stock, demo isolation, charge calculations and date boundaries.
- No remaining compiler errors. The Gradle log contains a nonfatal KSP AWT event-thread exception, deprecated API warnings and a warning about packaging unstripped native libraries. See .tmp/verify.log and app/build/reports/tests/testDebugUnitTest/index.html.
- Verified app/build/outputs/apk/debug/app-debug.apk with aapt, zipalign and apksigner. Package com.snsr.urbill.debug, version 1.3 (4), min 26, target 35. Size 22,925,100 bytes. APK SHA-256 E7E0278EB2A0987802B3730B0124388D8C744007FC36A666C039D6D710D62689. Debug certificate SHA-256 3aaf2b8094cf222cabdd68060b7cc5d5abdf1786b79fdac8c644b880cde104ed.

## Section 2 — Financial workflows (12 December 2026)

Milestones A–D implemented on the current Codex baseline. Room schema stays at 3; the new
ledger kind is stored as text and needs no migration.

- **A — Payments.** The bill three-dot menu shows Paid / Refunded / Due and the append-only
  ledger. It records part or full payments (cash, UPI, card), marks the rest paid, refunds
  part or all of the net collected amount, corrects a payment method and cancels a bill.
  Payments are bounded by the outstanding amount and refunds by the net collected amount.
  A correction appends a zero-amount `CORRECTION` row that points at the original payment;
  amounts, totals and the original row are unchanged, so it is not a refund. Cancelling a
  paid bill appends one refund of the net paid amount, sets CANCELLED, and returns stock only
  when "Goods returned to stock" is ticked. Repeating a cancellation changes nothing. Paid
  ledger rows are never edited or removed.
- **B — Charges.** Fees never store a registration. Tax registration name and number are
  trimmed, optional, per tax and off by default; identical registration pairs print once.
  The v1.2 shop-wide registration can be assigned explicitly to one tax, which clears the old
  global field. Discounts apply before non-compounding percentage charges; manual amounts and
  per-charge exclusions are draft-only and reset with the draft.
- **C — History and Statistics.** Swipe gestures and the `SwipeRow` component are gone; bill
  actions live in the three-dot menu and rows no longer repeat the bill number. History has
  search, filter, sort, multiselect with bulk archive and undo, plus per-bill unarchive and
  delete. Statistics keep sale-date net sales separate from record-date collections/refunds,
  so settling a credit bill is not counted twice. Import/export stays disabled and labelled
  not built.
- **D — Tests.** 20 unit/Robolectric tests (FinanceTest 11, RepositoryTest 9), 0 failures and
  0 skips. New coverage: payment transitions/bounds/repeat operations, method corrections,
  cancellation with and without stock return, bulk archive, tax exclusion/reset, registration
  rules, shared-pair dedupe, and sale-date versus collection-date totals.

Verification: the existing `urbill-build` Codespace ran
`:app:compileDebugKotlin :app:testDebugUnitTest :app:assembleDebug` — BUILD SUCCESSFUL
(2m46s incremental; clean run 5m13s), 20/20 tests. Debug APK 23,844,058 bytes, SHA-256
2A8B47F6543C013E26990D33F1DC59F79FBBF09B97CBC0434707A9C730A1D45B, package
com.snsr.urbill.debug, version 1.3 (4), min 26, target 35. Verified with apksigner and
zipalign; certificate SHA-256 5d4d5e626cf008fda72a515dad093016386f45370f1259459303c63595d0f787
(Codespace debug keystore, not production). Evidence: `.tmp/codespace-build2.log`,
`.tmp/codespace-results-final/`. Real-device payment/refund/cancellation checks are NOT RUN.

## Section 3 — Real device features (13 December 2026)

Sections 1–2 are untouched. Section 3 replaces simulated stand-ins with real Android
capability in the agreed order; each milestone claims only what the source proves.

- **3A — Barcode scanning.** `screens/ScannerCamera.kt` binds a real CameraX `Preview` and
  `ImageAnalysis` (KEEP_ONLY_LATEST, 90 ms minimum gap) to a `PreviewView`. Frames are
  rotated to upright luminance and decoded fully offline by ZXing
  (`PlanarYUVLuminanceSource` → `HybridBinarizer` → `MultiFormatReader`, `TRY_HARDER`) across
  13 symbologies. A `ScanDebounce` of 1200 ms stops repeat reads, the torch is driven through
  `cameraControl.enableTorch`, every `ImageProxy` is closed in `finally`, and the camera
  unbinds on dispose. `screens/Scanner.kt` adds the CAMERA runtime-permission flow, a
  permanent-denial state, a camera-failure banner and a reticle overlay on top of the live
  preview. The old hand-drawn Canvas preview and demo codes are gone.
- **3B — UPI QR.** `ui/Qr.kt` encodes with ZXing `QRCodeWriter` (EC level M), `model/Upi.kt`
  builds a validated `upi://pay?pa=&pn=&am=&cu=INR&tn=&tr=` URI in integer paise, and
  `Checkout.UpiScreen` shows that real QR. Payment is confirmed only by an explicit owner tap
  — nothing is auto-marked paid. The former hand-built 21×21 matrix (`demoQr`) no longer
  exists anywhere in the source.
- **3C — Product images.** `data/Media.kt` decodes picked images with a two-pass
  `inJustDecodeBounds`/`inSampleSize` downscale and writes them atomically into private
  storage (temp file → `fsync` → rename, UUID names); it also does square centre-and-zoom
  crops. `data/RemoteImage.kt` fetches one optional picture over https only, capped at 8 MB
  and verified as `image/*`. The editor's "Photo or mark" section drives the system photo
  picker (`PickVisualMedia`, no storage permission), the on-disk picture gallery, the crop
  screen (drag + zoom) and the https URL sheet. `ui/Kit.kt` now draws the stored bitmap in
  `ProductVisual` instead of a placeholder icon, and deleting a product also deletes a
  picture no other product uses. The fake image-search sheet is removed, because an offline
  app has no legitimate search provider to call; the sheet that remains says so plainly.

Verification: `:app:compileDebugKotlin` on the `urbill-build` Codespace — BUILD SUCCESSFUL
(57 s incremental), log `.tmp/cs-3c.log`. Grep of `app/src/main/java` returns zero hits for
`demoImages`, `ImageSearch` and `demoQr`. Unit tests were not re-run in this milestone and
still stand at the Section 2 result of 20/20; they run again in 3F. Two early 3C compile
attempts ran on the local machine before the Codespace was used; every later build is
remote. On-device checks (camera, UPI app hand-off) are NOT RUN — no device access was
granted.
- **3D — Store & Branding (logo and signature).** The crash cause was established from
  bytecode, not guessed. `javap -p -c` on `androidx.activity.ComponentActivity$activityResultRegistry$1`
  (activity 1.10.1) shows `onLaunch` has a single exception-table range, 214–251 → 254, whose
  only `astore` target is `android/content/IntentSender$SendIntentException`; the ordinary
  picker branch calls `ActivityCompat.startActivityForResult(...)` at bytecode 292 with no
  `ActivityNotFoundException` handler at all, and the Compose launcher registers through the
  lifecycle-free `ActivityResultRegistry.register` overload, so nothing suppresses the throw.
  A launch with no matching handler on the device therefore propagated out of the click and
  killed the process. Logo and Signature were exactly the two screens that launched the
  picker, which matches the two reported crashes. No device stack trace could be obtained, so
  this claim rests on the bytecode and the unguarded call sites.
  Fix: `screens/PicturePicker.kt` is now the single entry point, with
  `guardPickerLaunch(store, launch)` catching only `ActivityNotFoundException` and reporting
  "No photo picker on this phone · use Files to choose" instead of crashing; every other
  failure still propagates. All three product-image pickers route through the same guard.
  `screens/Settings.kt` now has one **Store & branding** row instead of separate "Store logo"
  and "Signature" rows; that page holds logo upload/replace, the logo emoji, "Show logo on
  receipts", remove-logo, the store details, and a Signature group with "Draw a signature",
  "Show signature on receipts" and "Paid receipts only". The draft stroke list and its undo
  and redo stacks survive leaving and returning to the screen, the crop is applied on the real
  bitmap, and only a saved signature is persisted (the scratch draft stays session-scoped, and
  the UI says so). Logo and signature visibility are independent switches, and a paid-only
  signature is suppressed on unpaid bills.
  `screens/Receipts.kt` prints the signature **below** the paid stamp in both the standard and
  thermal layouts, gated by `!signaturePaidOnly || bill.status == BillStatus.PAID`.

Verification: `:app:testDebugUnitTest` on the `urbill-build` Codespace — BUILD SUCCESSFUL in
41 s, log `.tmp/cs-3d-test.log`. 36 tests pass: `FinanceTest` 11, `RepositoryTest` 9,
`BrandingScreenTest` 4 and the new `BrandingBehaviourTest` 12. The 20 Section 1–2 tests are
unchanged and still green; result XML for all four classes was pulled from the Codespace and
each reports failures=0, errors=0. `BrandingBehaviourTest` covers the guarded launch (error
reported, not thrown), propagation of unrelated failures, draft survival across navigation,
undo/redo, filtering of strokes too short to save, independent visibility, paid-only hiding,
logo removal keeping store details, plain stored file names and the image-only picker
contract. On-device checks — the toast instead of a crash, the logo bitmap on the page and on
receipts, and the printed signature position — are **NOT RUN**; no device access was granted.


- **3E — Real PDF receipts and sharing.** `data/ReceiptPdf.kt` renders a genuine
  `android.graphics.pdf.PdfDocument`: text is drawn through real `Paint` columns rather than a
  bitmap screenshot, so the PDF has selectable text. `PageSize`/`pageSize(paper)` give A4
  210×297 mm, A5 148×210 mm and 80/58 mm roll with no fixed height; roll prints one tall page
  while A4/A5 paginate. Writing is atomic — a `<name>.tmp` file is `fsync`ed and then renamed —
  so a half-written receipt can never be handed to a share target. `plainText()` produces the
  plain-text receipt used by the Text action.
  `data/ReceiptShare.kt` does the real hand-off: `uriFor` through the declared
  `FileProvider` authority `<package>.files`; `sharePdf` sends `ACTION_SEND` with
  `application/pdf`, `EXTRA_STREAM` and a read grant inside a chooser; `shareText` sends
  `text/plain`; `shareToWhatsApp` addresses `com.whatsapp` directly with no chooser;
  `copyTo` writes to the folder returned by the system `CreateDocument` picker; `print` starts a
  real `PrintManager` job with a `PrintDocumentAdapter` that streams the finished bytes.
  `hasPrintService()` probes `queryIntentServices("android.printservice.PrintService")`, so a
  phone with no print service is told "No print service" instead of getting a dialog that never
  opens. `screens/Receipts.kt`'s `ShareSheet` builds the PDF on `Dispatchers.IO` and reports
  exactly one of Opened / Unavailable (naming the missing app) / Failed — a share is never
  reported as done when the target was absent.
  Two real defects were found by the new tests and fixed. First, `plainText()` omitted the
  "UPI confirmed by shopkeeper. Not bank verified." line that the PDF prints, so a text receipt
  implied a verified payment; it now appears whenever `bill.manualConfirm`. Second, raw
  exception text (for example "Failed to find configured root that contains /data/…") could
  reach the owner through a snackbar; every failure path now returns a sentence written for a
  shopkeeper, never a path or a class name. `plainText()` also gained cash received/change,
  credit paid plus outstanding, and refunds, so the text receipt agrees with the PDF figures.

Verification: `:app:compileDebugKotlin :app:testDebugUnitTest :app:assembleDebug` (with
`-PurbillUnsigned`) on the `urbill-build` Codespace — BUILD SUCCESSFUL in 35 s, log
`.tmp/cs-3f.log`. A forced clean rerun of the suite (`:app:testDebugUnitTest --rerun-tasks`,
`.tmp/cs-3f-final.log`) is the authoritative result: BUILD SUCCESSFUL in 1 m 35 s with 72 tests,
0 failures and 10 skips: `FinanceTest` 11, `RepositoryTest` 9, `BrandingScreenTest` 4,
`BrandingBehaviourTest` 12, `ReceiptPdfTest` 10, `ReceiptPdfRenderTest` 10 (6 skipped) and
`ReceiptShareTest` 16 (4 skipped). The original 20 tests from Sections 1–2 still pass untouched.
The 10 skips are proven platform limits of the test runner, not failures and not silently
passing tests. Robolectric 4.14.1 has no PDF engine — its `shadows-framework` jar contains no
`ShadowPdf*`, the native-runtime jar has no PDF entries, and `@GraphicsMode(NATIVE)` does not
help; a bare `PdfDocument()` plus `startPage` throws `IllegalStateException: document is
closed!`. Robolectric also reads the `<provider>` entry but leaves `metaData` null, so it never
parses `res/xml/file_paths.xml` and `FileProvider.getUriForFile` always fails there, which is
why the URI-dependent share tests are gated. Those gates are `assumeTrue` on a capability
probe, so each one is reported as a skip in the XML. The configuration that would actually
break on a device is still asserted unconditionally: the provider authority equals
`"<package>.files"`, the provider is private and grants URI permissions, the declared
`<files-path>` roots really do contain `filesDir/receipts`, and `copyTo` returns a declared
result and never throws for any URI.
The APK was built on the Codespace and signed locally with the existing
`~/.android/debug.keystore`; no key material was ever sent to the Codespace.
`app/build/outputs/apk/debug/app-debug.apk` and `.tmp/codespace-app-debug-final.apk`,
23,091,803 bytes, SHA-256
`E539A06C11042F5A9F0D7E6B7813EC97BA97691A490C54CB15D8308C74C5E245`. `apksigner verify`
passes with the v2 and v3 schemes and signer certificate SHA-256
`3aaf2b8094cf222cabdd68060b7cc5d5abdf1786b79fdac8c644b880cde104ed` — the same key as earlier
builds. `aapt2 dump badging` reports package `com.snsr.urbill.debug`, version 1.3 (4), min 26,
target 35. On-device checks — opening a real PDF, saving to a picked folder, the share and
WhatsApp hand-offs and the print dialog — are **NOT RUN**; no device access was granted.
Import and export in `History.kt` and the product import/export sheet in `Items.kt` remain
**simulated and are labelled as simulated in the UI**, because they are outside this
assignment's real-integration scope; they were not touched and are not claimed as real.

Heavy Gradle work (compilation, unit tests, APK assembly) now runs on the existing GitHub
Codespace `urbill-build-pjv7r6jg5v45f64vq` because this laptop has 8 GB RAM. Source editing
stays local: copy a secret-free source archive with `gh codespace cp`, never
`keystore.properties`, `*.jks`, tokens or `local.properties`. Remote build dir is
`/workspaces/urbill-src`, `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64` and
`ANDROID_HOME=/home/codespace/android-sdk`. Stop the Codespace with
`gh codespace stop -c urbill-build-pjv7r6jg5v45f64vq` after retrieving the log, test XML and
APK. Local Gradle is a fallback for small checks:

Use JDK 21 and the existing local Gradle cache. From the project root in PowerShell run

```powershell
$env:JAVA_HOME = "$HOME/AppData/Local/Java/jdk-21.0.13.1+2"
$env:GRADLE_USER_HOME = "$PWD/.tmp/gradle-home"
.\gradlew.bat --offline --max-workers=2 --no-parallel "-Dorg.gradle.jvmargs=-Xmx1900m -Dfile.encoding=UTF-8" "-Pkotlin.compiler.execution.strategy=in-process" :app:compileDebugKotlin :app:testDebugUnitTest :app:assembleDebug
```

Tests use synthetic fixtures based on the v1.2 source. No owner database, device or installed application was accessed. Verify an authorized copy of real legacy data, device process death and storage failures before relying on the build. The debug package has a .debug suffix and cannot see the installed production package's private files. No release, installation, upload or publication is part of this assignment.

## Section 4 — Backup, restore and portability (13 December 2026)

Real files replace every simulated import/export screen. No schema change was needed.

- **Backup container.** `data/Backup.kt` writes a versioned ZIP with `manifest.json`,
  `data.json` and `media/<name>`. The manifest carries format version 1, app version, time,
  SHA-256 and byte count of the payload, per-picture size/SHA-256, and record counts. Decode
  rejects bad format/version, a payload hash mismatch, a damaged or missing picture, duplicate
  or undeclared entries, unsafe paths (`..`, absolute, backslash), empty files and files over
  the size caps. `validateBackupPayload` checks unique ids, bill numbers, barcodes, payment ids
  and order, positive amounts, valid categories/charges, the draft, and audit tombstones.
- **Full contents.** The payload has Room records (products, categories, bills, the complete
  append-only ledger, charges, tombstones), the serializable settings blob, the bill counter and
  the draft. Pictures include the logo, signature images, product photos and every per-bill
  signature snapshot. `BackupFiles.collect` refuses a backup when a referenced picture is
  missing; `BackupFiles.install` writes each file through a synced temp file and a rename.
- **Restore.** `Repository.restore` previews before writing, then applies replace or merge in one
  Room transaction. Replace restores the settings blob and draft; merge keeps current settings,
  adds only missing products (by id/barcode), bills (by id/number), categories, charges and
  tombstones, and carries imported demo provenance into the settings. Settings publish after the
  records commit. A failure rolls records, counter, draft and settings back.
- **Exports and imports.** `data/Portable.kt` implements real CSV (RFC 4180 quoting, formula
  guard) and real XLSX (valid OOXML with inline strings; reader also handles shared strings).
  `data/Transfers.kt` writes bill files (JSON lossless; CSV/XLSX with item, charge, detail and
  payment JSON) and product files (with category names, barcodes, rules and stock). Ids, phone
  numbers and barcodes stay text, so leading zeros survive. Imports validate every row, show
  valid/invalid/duplicate counts, and `mergeBills` / `mergeProducts` skip repeats. `ReportPdf`
  writes a real A4 summary PDF; `ReceiptZip` writes a real ZIP of `ReceiptPdf` files.
- **UI.** Settings → Backup & restore uses the system `CreateDocument`/`OpenDocument` pickers
  and a preview dialog with Merge/Replace. History → Import/Export, Products → Import/Export,
  onboarding Restore and the Statistics export action all use real SAF files. The fake dialogs,
  fake progress loops and simulated labels for these flows are removed.

Verification: `:app:compileDebugKotlin :app:testDebugUnitTest` on the `urbill-build` Codespace —
BUILD SUCCESSFUL in 1 m 54 s, log `.tmp/cs-4b.log`. Test XML pulled to
`.tmp/cs-4b-results/testDebugUnitTest/`: **82 tests, 0 failures, 0 errors, 10 skips**. New
`BackupTest` has 10 tests: CSV formula/leading-zero round trip, XLSX round trip, bill and product
file round trips, backup checksum/media round trip, corrupted payload rejection, unsafe ZIP path
and empty file rejection, replace restore, repeated merge dedupe, invalid restore leaving data
untouched, and repeated bill/product import dedupe. The 72 tests from Sections 1–3 still pass.
Device checks for the SAF pickers, real file managers, a restore on another phone and large
backups are **NOT RUN**; no device access was granted. The Codespace was stopped afterwards.

Sections 5–7 below supersede the old handoff note. The recovery-screen export still contains only the
original v1.2 JSON; it is not a backup of current Room records or media.

## Section 5 — GitHub announcements and updates (13 December 2026)

- Real announcements from `https://raw.githubusercontent.com/itzSNSR/URbill/main/notifications/announcements.json`.
  The parser validates ids, levels, versions and HTTPS links, deduplicates ids and sorts by date.
  The last good list is cached atomically. A foreground refresh is throttled to 55 minutes; an
  hourly WorkManager job refreshes in the background when the owner allows it. Bundled fallback
  copy is shown when the file cannot be read. Notifications are created only for ids that were
  not in the previous cache; the bundled list never creates a badge.
- Real manual update check from `UPDATE_FEATURE/update.json`. A release is offered only when the
  versionCode is higher. The APK URL must be HTTPS on the allowed GitHub hosts, the package must
  be `com.snsr.urbill`, and the size and SHA-256 must be published. Download goes to app-private
  storage. Verification checks size, SHA-256, package, versionCode and the installed signing
  certificate before the FileProvider hand-off to Android's installer. The debug package cannot
  install the production APK. There is no automatic release poll and no silent install.
- Settings has a real notification permission card, announcement preferences, a refresh action
  and an update page. Old fake update constants, simulated dialogs and routes were removed.

Publication blocker: both public raw URLs returned HTTP 404 on 13 December 2026 because the
files are not on `main` yet. The local source files exist, but no push was allowed. Until the owner
publishes them, the app shows bundled announcements and a clear update-check read error.

Verification: `:app:compileDebugKotlin :app:testDebugUnitTest` — BUILD SUCCESSFUL in 2 m 6 s,
`.tmp/cs-5a.log`. Test XML in `.tmp/cs-5a-results`: **87 tests, 0 failures, 0 errors, 10 skips**.
`UpdateTest` adds 5 tests for manifest validation, HTTPS/host rules, debug eligibility and
announcement sanitising. Device notification and installer checks are **NOT RUN**.

## Section 6 — UI, languages and tutorials (13 December 2026)

- Fixed the locale shift. Default `values` held Malayalam; each locale held the next language.
  Default is English again. `ml`, `hi`, `ta`, `te`, `ar`, `es` and `fr` now each hold their own
  332 strings. A Robolectric test loads `t_billing` in all eight locales.
- Added `ui/LocalizedStrings.kt`: 332 static labels map to the existing semantic resources.
  Shared components and 135 screen labels call `tr()`. Dynamic values, product names, customer
  names and shop data never match the map and stay unchanged. Receipt document text stays English.
- Replaced the custom intro with the approved 3-second reference in `ui/UrbillIntro.kt`: exact
  vector wordmark, pulse, receipt, timing, reduced-motion handling, and a final-frame hold while
  data loads. The approved adaptive icon, monochrome icon and brand vector are installed.
- Bottom sheets now wrap content up to 86/92% of the screen. Barcode rows use a real barcode
  icon. Billing, Items, History and Archived keep search, filter and scroll state across tabs
  through `rememberSaveableStateHolder`.
- Tutorials now use a real anchor registry. The scrim does not take input; the current control is
  spotlighted. Add, open-cart and complete actions unlock Continue, and Back/Skip/Done work.
- Removed the simulated printer page. Printing now points to Android's real print services.
- Version labels use the installed build. Outdated simulated copy in onboarding and receipts was
  removed.

Verification: `.tmp/cs-6g.log` BUILD SUCCESSFUL for compile and tests. Visual review on a phone,
Arabic RTL clipping and every screen size are **NOT VIEWED**.

## Section 7 — Final validation and production APK (13 December 2026)

- Final JVM tests: **88 tests, 10 skipped, 0 failures, 0 errors** in `.tmp/cs-final-results`.
  This includes backup round trips, corrupted backup rejection, merge dedupe, finance totals,
  repository migration, update/announcement rules and all eight locale resources.
- `assembleRelease` on the Codespace was signed locally with `signing/urbill-release.jks`,
  alias `urbill`, and never with a debug key. APK:
  `Builds/URbill_v1.3_Production_Testing.apk`.
- Verified: package `com.snsr.urbill`, version 1.3, versionCode 4, target SDK 35, zipalign 4,
  APK Signature Scheme v2/v3, one signer, certificate SHA-256
  `5C:78:2C:4A:7A:B2:D0:FB:46:9D:14:BF:28:11:3A:7E:B8:41:AE:90:8E:B7:F7:2A:AB:E7:3F:E7:4C:E4:B4:78`.
  Size 15,820,009 bytes. SHA-256
  `b8461061e14c956448c60c9f03d35d37ac62ac62388ac09bc4823c90232a5b22`.
- Migration bridge: v1.2 was debug-signed. `Builds/URbill_v1.3_Migration_DebugSigned.apk` uses
  the same debug certificate (`3aaf…04ed`) and package so it can install over v1.2. The owner
  must open it, create a full backup, copy the backup off the phone, then uninstall, install the
  production APK and restore. This migration file is not a production artifact.
- No install, uninstall, data change, commit, push or publication was made. Device checks are
  **NOT RUN**; use `DEVICE_TEST_CHECKLIST.md`.

## Section 8 original handover · superseded by final continuation

**At the original handover** Section 8A-8D code is written and the main source set
compiles cleanly on the Codespace; the test suite has not yet been brought back to green after the
8D currency work. No release APK was built, nothing was committed, pushed, installed or released.
`HEAD` is still `b013947`.

What is in the working tree (uncommitted):

- **8A** signature upload replaces the drawing canvas (gallery pick, crop, preview, replace,
  remove, PNG alpha preserved, saved signatures and paid-only visibility kept), and the PDF was
  reworked to match the in-app preview: per-page left margin instead of a near-zero one, a capped
  RATE column that prints the real per-unit rate and unit, a dedicated amount paint, and thermal
  row heights. `data/ReceiptPdf.kt`, `screens/Receipts.kt`, `data/Media.kt`.
- **8B** "Temporary Item": full-width action above the product grid, identical in Grid and List and
  in empty categories, an (i) explanation, a `TemporaryItemSheet` with name/quantity/unit/rate and
  an optional total, immutable snapshots that survive receipts, History, refunds, backup and
  exports, and **no** catalogue product, stock movement or invented profit.
- **8C** scanner dialog rebuilt as stacked full-width buttons with the analyzer paused while it is
  open; a real back arrow beside the Settings title; a system splash that matches the Compose intro
  (`values-v31/themes.xml`); tutorials that open the screen a step lives on and only advance after
  the action is observed, with an isolated in-memory practice state.
- **8D** currency foundation: `model/Currency.kt` (bundled ISO currencies and countries, minor-unit
  scaling, parsing, phone normalisation), `Money.active`, per-bill `currencyCode` snapshots with
  Room **schema 3 → 4** and `MIGRATION_3_4`, a first-run region step and a Settings region page,
  international customer numbers, UPI hidden for non-rupee totals, and same-currency-only totals in
  History and Statistics.

Remote verification rounds (Codespace `urbill-build-pjv7r6jg5v45f64vq`, unsigned):

| Log | Task | Result |
| --- | --- | --- |
| `.tmp/cs-8d-verify.log` | compile + tests | BUILD FAILED 1m 10s, 16 `e:` |
| `.tmp/cs-8d-verify2.log` | compile + tests | BUILD FAILED 45s, 7 `e:` |
| `.tmp/cs-8d-verify3.log` | compile + tests | **compile clean**, 96 tests, 3 failed, 10 skipped |
| `.tmp/cs-8d-verify4.log` | compile + tests | BUILD FAILED 35s, 21 `e:`, all in test sources |

Last green baseline before 8D: **96 tests, 10 skipped, 0 failures, 0 errors** (`.tmp/remote-test-results`).
The 8D round adds `CurrencyTest` (13 tests), so the suite should collect **109**.

Three regressions from round 3 and the fixes applied (none of them re-run yet):

1. `Money.parse` rejected amounts with more fraction digits than the currency instead of rounding
   them; restored explicit HALF_UP rounding to the currency scale.
2. `ReceiptPdfRenderTest` still expected the pre-8D bare customer number; updated to the
   international `+91` form that WhatsApp and the PDF now print.
3. `RepositoryTest.exportedSchemasUpgradeWithExistingBills` only walked schemas 1–2 while the
   database is now version 4; it now walks 1–3, registers `MIGRATION_3_4` and asserts the migrated
   bill reads back `currencyCode == "INR"`.

Round 4 then failed only on the two test files (`Money.text` vs `Moneys.text` in `CurrencyTest`,
and a `SaleDetails(dial = …)` construction that does not exist). Both were corrected, but the round
was not re-run, so the tree is **unverified** at hand-off.

Still open: `app/schemas/…/4.json` is not on disk (only 1–3), a custom non-ISO currency cannot be
entered from the UI, drafts priced in the previous currency are not yet blocked or repriced on a
switch, several localized money strings still read as rupees, and no 8A/8B/8E test coverage or
instrumentation exists yet. Version bump to 1.5 / versionCode 7, the signed testing APK, zipalign and
signer verification, and the manual device checklist are all **NOT RUN**.

Verification: automated only. Nothing on a device, and no release artifact. See `WORK_STATE.md`
for the original command.

## Section 8 final continuation · 13 December 2026

- 22:13 Step 1 passed. Codespace -PurbillUnsigned :app:kspDebugKotlin --rerun :app:testDebugUnitTest (.tmp/cs-8d-verify6.log and -xml) generated 4.json, retrieved locally. 110 collected, 100 passed including all 14 CurrencyTest and all three former regressions, 10 platform skips, 0 failures/errors. Device checks NOT RUN.
- 22:21 8D persistence and UI milestone. .tmp/cs-8d-io.log and -xml confirm 110 collected, 100 passed, 10 skipped, zero failures/errors after Room 4, region, export and routing changes. Original prices and fixed charges retain separate contexts. Extra regressions pending.
- 22:26 8D and automated 8E milestone. .tmp/cs-8e-locale.log and -xml show 120 collected, 110 passed, 10 Android-specific skips, 0 failures/errors. Includes 16 currency tests, 14 backup tests, all eight practice route flows, transparent crop, scanner debounce, nested Back and locale/RTL checks. No physical-device claims.
- 22:33 Codespace acceptance succeeded in 3m 30s. -PurbillUnsigned :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease including lintVitalRelease. .tmp/cs-8e-acceptance-xml confirms 122 collected, 112 passed, all 16 CurrencyTest and all three previous regressions passed. Six native PDF and four share checks skipped, zero failures or errors. Physical tests NOT RUN.
- 22:34 Verified final Builds/URbill_v1.5_Testing_DebugSigned.apk using Android build-tools 35.0.0. URbill com.snsr.urbill 1.5 (7), min 26 target 35, non-debuggable, v2/v3 valid, zipalign -c -P 16 -v 4 passed. One v1.4.1 testing signer SHA-256 3aaf2b8094cf222cabdd68060b7cc5d5abdf1786b79fdac8c644b880cde104ed. APK 15,967,564 bytes, SHA-256 bbd037ebbe8bcb24eeeea3bb3882c69003533debee28be026abcf30a04012e7a.
- 22:35 Stopped existing urbill-build-pjv7r6jg5v45f64vq after artifact retrieval. GitHub API verified Shutdown. All heavy tasks ran there. Local signing and verification finished while the shutdown was pending.
- 22:36 Created Builds/URbill_v1.5_Testing_Verification.md from the verified final hash, exact Gradle commands and 11 XML reports. Listed the 10 skipped methods by name. The owner checklist remains NOT RUN.

### Changes in the Section 8 working tree

All paths under the main Kotlin root refer to `app/src/main/java/com/snsr/urbill/`. This includes the inherited 8A–8C work. The original handover above describes those changes.

| Area | Files |
| --- | --- |
| Build and storage | `app/build.gradle.kts`, `app/schemas/com.snsr.urbill.data.UrbillDatabase/4.json`, `data/Db.kt`, `data/Mappers.kt`, `data/Repository.kt`, `data/Backup.kt` |
| Model and app state | `model/Currency.kt`, `model/Domain.kt`, `model/Money.kt`, `state/AppStore.kt`, `MainActivity.kt` |
| Documents and transfers | `data/Media.kt`, `data/ReceiptPdf.kt`, `data/ReportPdf.kt`, `data/Transfers.kt` |
| Checkout and stock | `screens/Billing.kt`, `screens/Checkout.kt`, `screens/Items.kt`, `screens/Receipts.kt`, `screens/Scanner.kt`, `screens/ScannerCamera.kt` |
| Setup, history and practice | `screens/Onboarding.kt`, `screens/Settings.kt`, `screens/History.kt`, `screens/Stats.kt`, `screens/TransferScreens.kt`, `screens/Tutorials.kt`, `screens/Host.kt`, `screens/Util.kt` |
| Shared UI | `ui/Kit.kt`, `ui/LocalizedStrings.kt`, `ui/TutorialAnchors.kt`, `app/src/main/res/values-v31/themes.xml` |
| Monetary and setup labels | `section8.xml` in `app/src/main/res/values` and its ar, es, fr, hi, ml, ta and te variants |
| Tests under `app/src/test/java/com/snsr/urbill/` | `CurrencyTest.kt`, `BackupTest.kt`, `BrandingBehaviourTest.kt`, `LocalizationTest.kt`, `ReceiptPdfRenderTest.kt`, `RepositoryTest.kt` |
| Handover | `AGENTS.md`, `DEVICE_TEST_CHECKLIST.md`, `WORK_STATE.md`, `PROGRESS.md`, local verification file in Builds |

### Behavior and remaining checks

- Setup and Settings support an offline country search, manual country name, calling code and currency override. A custom currency uses a three-letter identifier, symbol and 0–3 decimal places. Calling code and length validation cannot establish whether a number is assigned.
- Priced drafts block currency changes. Catalogue prices, price rules, cost, MRP and stock valuation retain their currency. Only compatible products and fixed charges enter a new bill. There is no exchange rate or automatic conversion.
- Room 4 retains old INR data at two places. Bills preserve the context used to parse payments and refunds. Reports and portable records keep currencies separate. UPI is limited to INR. Receipts and stable exchange headers retain English text.
- Format 2 backups retain totals by currency. The app reads versions 1 and 2. Keep a verified older backup for v1.4.1 because older app versions cannot restore format 2.
- The three previously failing tests, legacy and international receipt numbers, all 16 currency tests and the automated Section 8 regression cases passed. The final Gradle run includes debug and unsigned release assembly. See the [verification report](Builds/URbill_v1.5_Testing_Verification.md) for exact commands, counts and checksums.
- Device install and upgrade, six native PDF checks, four file and share checks, physical backup and restore, printing, camera, walkthrough visuals and real Android language and layout checks are **NOT RUN**. See the [manual checklist](DEVICE_TEST_CHECKLIST.md).
- No commit, push, publication, installation, uninstall or live metadata change. Git HEAD remained `b013947`. The owner decides whether to approve device testing.
- 22:37 Section 8 handover complete. git diff --check passed, HEAD b013947, no staged files or changes to live metadata. APK hash and all handover links rechecked. Next action is owner review of Builds/URbill_v1.5_Testing_DebugSigned.apk and DEVICE_TEST_CHECKLIST.md. No installation, release, push or other distribution authorized. Device tests NOT RUN.
- 22:40 Owner-approved Vivo V2437 in-place adb install -r succeeded. Verified 1.5 (7), same first install time and data directory inode, installed APK SHA-256 matches Builds. No uninstall or clearing. App launch and business data checks NOT RUN.
