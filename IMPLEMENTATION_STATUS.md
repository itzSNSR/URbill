# URbill 1.3 — implementation status

Native Kotlin and Jetpack Compose. Date: 13 December 2026.

## Build facts

| Item | Value |
| --- | --- |
| Package | `com.snsr.urbill` |
| Version name | `1.3` |
| Version code | `4` |
| Minimum SDK | 26 |
| Target SDK | 35 |
| Production APK | `Builds/URbill_v1.3_Production_Testing.apk` |
| Production certificate SHA-256 | `5C:78:2C:4A:7A:B2:D0:FB:46:9D:14:BF:28:11:3A:7E:B8:41:AE:90:8E:B7:F7:2A:AB:E7:3F:E7:4C:E4:B4:78` |
| APK size | 15,820,009 bytes |
| APK SHA-256 | `b8461061e14c956448c60c9f03d35d37ac62ac62388ac09bc4823c90232a5b22` |
| Verification | v2/v3 signature, one signer, zipalign 4, target SDK 35 |
| Migration APK | `Builds/URbill_v1.3_Migration_DebugSigned.apk` (debug cert `3aaf…04ed`, same as v1.2; not production) |
| Automated tests | 88 total, 0 failures, 0 errors, 10 skipped |
| Device tests | **NOT RUN** — see `DEVICE_TEST_CHECKLIST.md` |

`UPDATE_FEATURE/update.json` still points at the old testing release. No APK was published.
The production artifact was built unsigned on the Codespace and signed locally with
`signing/urbill-release.jks`. The debug key was never used for the production APK.

## Implemented and automatically verified

- Room database schema 3, financial ledger, payments, taxes and charges, credit balances.
- Full versioned backup and restore with checksum media, validation, merge/replace and rollback.
- Real CSV/XLSX/JSON import and export, PDF report and receipt ZIP.
- Real camera barcode scanner and UPI QR generation.
- Real receipt PDF, share and Android print services.
- Live announcements with cache, hourly WorkManager refresh, preferences and dedupe.
- Manual update check with HTTPS/host/package/size/SHA-256 checks and verified APK install hand-off.
- Approved 3-second native intro, adaptive icon and brand vector.
- Correct eight-locale file mapping; shared static labels and 135 screen labels translated.
- Compact sheets, barcode icon, preserved tab state and interactive tutorials.
- Production signing and migration bridge.

## Not verified or incomplete

- No physical phone or emulator: camera, SAF pickers, notifications, installer, RTL layout,
  text clipping, themes and all touch timing are unverified.
- Translation coverage is the 332-string glossary; some dynamic/help/error/accessibility text
  remains English.
- Tutorials use the current cart, not an isolated practice database.
- Some tutorial anchors are missing; those steps show the card without a spotlight.
- No install, uninstall, push or publication was made.

## Upgrade rule

The v1.2 APK is debug-signed. Do **not** uninstall it before a backup exists. Install
`URbill_v1.3_Migration_DebugSigned.apk` over v1.2, open it, create a full backup, copy that
backup off the phone, then uninstall, install the production APK and restore. Keep the
migration APK out of any public release.
