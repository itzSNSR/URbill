# WORK_STATE

Updated: 2026-12-13 (Sections 4–7 implemented and built; final handoff)

## Current state

Sections 4, 5, 6 and 7 are implemented. Automated checks pass. Physical device checks did not
run because no phone or emulator was available.

- Tests: **88, 0 failures, 0 errors, 10 skipped**. XML: `.tmp/cs-final-results/testDebugUnitTest`.
- Production APK: `Builds/URbill_v1.3_Production_Testing.apk`
  - package `com.snsr.urbill`, version 1.3 (4), target SDK 35
  - production cert SHA-256 `5C:78:2C:4A:7A:B2:D0:FB:46:9D:14:BF:28:11:3A:7E:B8:41:AE:90:8E:B7:F7:2A:AB:E7:3F:E7:4C:E4:B4:78`
  - size 15,820,009 bytes; SHA-256 `b8461061e14c956448c60c9f03d35d37ac62ac62388ac09bc4823c90232a5b22`
  - zipalign 4 verified; APK Signature Scheme v2/v3 verified; one signer
- Migration APK: `Builds/URbill_v1.3_Migration_DebugSigned.apk` (debug cert `3aaf…04ed`, same as
  v1.2; only for installing over v1.2 and making a backup). Not a production artifact.
- Device checklist: `DEVICE_TEST_CHECKLIST.md`. Every device item is NOT RUN.

## Files and behaviour changed

Section 4: `data/Backup.kt`, `Portable.kt`, `Transfers.kt`, `Repository.kt`, transfer UI,
receipt ZIP/PDF report, SAF backup and restore.

Section 5: `data/Announcements.kt`, `AnnouncementWorker.kt`, `Update.kt`,
`screens/UpdateScreens.kt`, manifest permissions, FileProvider, settings routes.
Live announcement URL uses `notifications/announcements.json`; source file exists locally.
Update URL is `UPDATE_FEATURE/update.json`; it has no published APK yet.

Section 6:
- Locale shift fixed. Default English; each of ml/hi/ta/te/ar/es/fr has its own 332 strings.
- `ui/LocalizedStrings.kt` and `tr()` translate shared components and 135 screen labels.
  Dynamic strings and receipt document text stay as before.
- `ui/UrbillIntro.kt` is the exact approved intro. Approved brand vector and adaptive icon are
  installed. `BrandMark` uses the approved asset.
- Compact bottom sheets; real barcode icon; tab scroll/search/filter preservation.
- Interactive tutorial anchors with spotlight and action-gated Continue.
- Simulated printer settings removed. Version labels use the installed build.

Section 7: release signing never falls back to debug. `-PurbillUnsigned` makes an unsigned
release for local production signing.

## Known gaps (do not hide)

- CRASH FOUND ON DEVICE: in a non-English language, opening Settings store info or the scanner
  threw `IllegalStateException: No ActivityResultRegistryOwner was provided via
  LocalActivityResultRegistryOwner`. Root cause: `LocalizedApp` replaced `LocalContext` with a
  wrapper but did not re-provide the Activity result owner, so `rememberLauncherForActivityResult`
  failed. Fix: capture `LocalActivityResultRegistryOwner.current` before the provider and provide
  it inside. Rebuild and reinstall the migration APK, then retest a non-English menu.
- Device session 13 Dec 2026: Vivo V2437 (Android) connected by ADB. Installed
  `URbill_v1.3_Migration_DebugSigned.apk` over the debug-signed v1.2. Install succeeded without
  uninstall; package now 1.3 (4), and the existing cart item and products remained. The app
  opened and the dark system theme, English UI, product grid, cart bar and centre scanner were
  seen. A second launch showed the grid at the top correctly; the earlier clipped first row was
  a saved scroll position, not a layout fault. Intro timing, light theme, all tabs, camera, SAF,
  notifications, installer and RTL are still unverified. Production APK is not installed.
- No complete device or emulator visual test. Camera, SAF, notifications, APK install, RTL
  clipping, screen sizes and all interaction timing are unverified.
- Translation coverage is the 332-string glossary. Some dynamic messages, long help text,
  errors and accessibility labels remain English.
- Tutorials use the current cart, not an isolated practice database.
- Some tutorial anchors (quantity sheet, receipt actions) are not registered yet; their cards
  still show and Next works.
- The public raw URLs return HTTP 404 right now because `notifications/announcements.json` and
  `UPDATE_FEATURE/update.json` are local uncommitted files. No push was allowed. Until the owner
  pushes them to `main`, announcements use the bundled fallback and the update check shows a
  network/read error. `UPDATE_FEATURE/update.json` also still has versionCode 3 and no APK.
- Codespace `urbill-build-pjv7r6jg5v45f64vq` was stopped after the final build. Do not upload
  `signing/` or `keystore.properties` if it is started again.
- Git work tree has uncommitted changes. No commit, push, install or publication was made.

## Exact next action

Stop the Codespace. Give the APK to the owner with `DEVICE_TEST_CHECKLIST.md`. Start with install
path B if v1.2 is installed. Do not uninstall before a verified backup. Then run the device
checklist and fix only observed failures.
