# WORK_STATE

Updated: 2026-12-13 (testing pre-release v1.4-testing published; in-app update path tested end to end)

## Current state

The 1.3 work (Sections 4–7) is finished and automated checks pass. A testing pre-release is now
published on GitHub and the in-app update path has been exercised on a real phone, from the
Check for update button through Android's own installer confirmation.

- Unit tests: **96, 0 failures, 0 errors** (`bash gradlew test` on the Codespace).
- Testing pre-release: `https://github.com/itzSNSR/URbill/releases/tag/v1.4-testing`
  - title "URbill 1.4 - TESTING build (known bugs)", flagged `isPrerelease: true`
  - content shown as version 1.4.1 / versionCode 6
- Update manifest: `UPDATE_FEATURE/update.json` → versionCode **6**, versionName **1.4.1**
  - `apkUrl` …/download/v1.4-testing/URbill_v1.4.1_Testing_DebugSigned.apk
  - size 15,832,301 bytes; SHA-256 `dc45dbaf9ad0398846ca6f58bf764b88ec230a9ba393ea8a7c3ff85aec9e32b4`
  - `certSha256` `3aaf2b8094cf222cabdd68060b7cc5d5abdf1786b79fdac8c644b880cde104ed` (debug cert)
  - `packageName` `com.snsr.urbill`, `minVersionCode` 0, `mandatory` false
- Announcements: `notifications/announcements.json` published; raw URL returns HTTP 200.
- APK: `Builds/URbill_v1.4.1_Testing_DebugSigned.apk`
  - package `com.snsr.urbill`, version 1.4.1 (6), minSdk 26, targetSdk 35
  - signed with the debug key (`CN=Android Debug`) so it installs **over** the debug-signed
    builds already on the phone; zipalign 4 verified, one signer
- `Builds/URbill_v1.4_Testing_DebugSigned.apk` (versionCode 5) is kept on the release as well.

## Why versionCode 6 exists

versionCode 5 is what was installed on the phone. An update check can only be exercised when a
build with a **higher** versionCode exists, and nothing else changed between the two builds except
the CDN host fix that makes the download work at all. versionCode 6 is that build. The channel is
still a testing channel: package `com.snsr.urbill`, debug signing key, `minVersionCode` 0.

## Update path: what was actually observed on the device

Device Vivo V2437, serial `10BF3U1J76001F7`.

1. Settings → Check for update (installed 1.4 / versionCode 5) → "Update found · v1.4.1",
   "versionCode 6 · newer than 5", size 15.1 MB, SHA-256 prefix `dc45dbaf9ad03988…`.
2. "Download and verify APK" → progress to 67% → completed. The earlier failure
   "The APK came from an unexpected address" no longer occurs: GitHub now redirects assets to
   `release-assets.githubusercontent.com`, and `ASSET_HOSTS` allowlists that host.
3. Verification passed: "The APK matches the published SHA-256, package, versionCode and this
   app's signing key." → "Install update" → "Android asks you to confirm the install. URbill
   never installs silently."
4. Android's own installer appeared: the first attempt asked to allow unknown sources for URbill
   (per-app, `REQUEST_INSTALL_PACKAGES`); after granting it, the chooser listed Package installer,
   Termux, Archive Viewer and "Official installer". Picking Package installer + "Just once" gave
   "Do you want to update this app?" — an in-place update, not a fresh install.
5. The install was completed by the owner manually. Result: `versionCode=6`, `versionName=1.4.1`,
   `firstInstallTime` unchanged at 2026-12-12 14:18:33 (so the app was never uninstalled),
   `lastUpdateTime` 2026-12-13 14:58:12. Signature verification was never bypassed.
6. After updating, Settings reads "v1.4.1 · English" and a fresh check says "You have the latest
   version".

## Data after the update

- Billing: 2 products, `cat` ₹1/kg 15.5 kg, `book` ₹100, cart 1 item ₹17.21, bill MS-1056.
- History: 7 bills, ₹4,053.90, credit ₹325.45, MS-1055/1054/1053/1052/1051/1050 as before.
- Statistics: 7 bills, ₹4,053.90, avg ₹579.13, credit ₹325.45.
- Settings: prefix `GSY`, UPI `snsrhere@ybl`, printer `RPP02N · 58 mm`, scanner on, AMOLED theme.
- Items: the saved product photo still loads ("Picture saved on this phone", "Saved image").

## Known bugs kept in this build (do not hide, do not fix yet)

- CRASH ON DEVICE: in a non-English language, opening Settings store info or the scanner throws
  `IllegalStateException: No ActivityResultRegistryOwner was provided via
  LocalActivityResultRegistryOwner`. Root cause: `LocalizedApp` replaces `LocalContext` with a
  wrapper and does not re-provide the Activity result owner. Fix documented in
  `Settings.kt`/`LocalizedStrings.kt` area: capture `LocalActivityResultRegistryOwner.current`
  before the provider and provide it inside. Not applied, by instruction.
- Translation coverage is the 332-string glossary. Some dynamic messages, long help text, errors
  and accessibility labels remain English.
- Tutorials use the current cart, not an isolated practice database; some anchors (quantity
  sheet, receipt actions) are not registered, so their cards show without a spotlight.
- No complete visual pass across all tabs, camera, SAF, notifications and RTL clipping.

## Exact next action

The update mechanism is proven. Next: fix the crash above (ActivityResultRegistryOwner), rebuild,
run the unit tests, and re-publish the testing channel with a versionCode above 6. Do not move to
a production release until the remaining device checklist items in `DEVICE_TEST_CHECKLIST.md`
have actually been run.
