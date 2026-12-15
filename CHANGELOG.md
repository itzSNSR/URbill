# Changelog

## [1.5.1](https://github.com/itzSNSR/URbill/releases/tag/v1.5.1) · 16 December 2026

This update brings a more refined billing experience, improved product management and important reliability fixes.

### What's new

- Redesigned product grid with larger square product images and improved quantity controls.
- Interactive product image cropping with zoom, positioning and rotation.
- Improved photo, emoji and text mark selection.
- Product multi-selection with bulk hide, unhide and delete.
- Simplified onboarding with editable sample products.
- Barcode scanner enabled by default for new users.
- Improved PDF receipts, template selection and paper-size support.
- View PDF directly from the application.
- Improved country, currency and calling-code settings.
- Share URbill with a promotional poster.
- Improved icons, alignment and overall interface.

### Bug fixes

- Fixed product details resetting during image cropping.
- Fixed cropped product photos not being attached.
- Improved image storage and cancellation safety.
- Fixed hidden-product navigation.
- Improved receipt generation and sharing reliability.
- Improved startup animation and overall stability.

### Upgrade

The official APK is versionCode 12 for `com.snsr.urbill`. Production v1.5 users can update in place through Settings → Check for Update. Keep a current backup. Older debug-signed testing builds require the [migration steps](MIGRATION_v1.5.md).

SHA-256 `d25ce70338f3c315641b35e35fc5dc28b20bd698f2d634ba53a9e2d6cbc42990`

## 1.3 — Production testing — 13 December 2026

Native Android build with real local storage, portability, GitHub content and production signing.
No physical device test was done. See `DEVICE_TEST_CHECKLIST.md` for every NOT RUN item.

### Added
- Versioned full backup ZIP: Room records, ledger, settings, drafts, counters, logo, signature and
  product pictures, with payload/picture SHA-256, safe preview, merge/replace and rollback.
- Real CSV, XLSX and JSON bill/product import and export; real PDF report and receipt ZIP.
- Live GitHub announcements with cache, hourly WorkManager refresh, independent preferences and
  notification dedupe. No bundled sample creates a notification badge.
- Manual GitHub update check with HTTPS/host/package/hash/size checks, verified APK download and
  explicit debug-versus-production eligibility. Android owns the final install confirmation.
- Exact approved 3-second native intro from `Intro 20Animation.zip`, approved adaptive icon and
  shared brand vector.
- Real barcode icon on product rows; compact content-height bottom sheets; tab state preservation.
- Interactive tutorial spotlight over real controls, with action-gated Continue.

### Changed
- Fixed the locale-file shift: default resources are English again, and ml/hi/ta/te/ar/es/fr
  each hold their own 332 strings. Added a Robolectric test for every language.
- Shared UI components and 135 screen labels now resolve through the semantic resources.
- Settings no longer presents simulated printer pairing or simulated test pages.
- Release builds never fall back to the debug key. Production APK is signed with
  `signing/urbill-release.jks` and verified locally.
- Version 1.3 (4), package `com.snsr.urbill`, min SDK 26, target SDK 35.

### Known gaps
- No phone or emulator was available, so camera, SAF, notifications, install, RTL and visual
  checks are NOT RUN.
- Some dynamic and long help strings still use English; translations cover the 332-string
  glossary, not every sentence in the Kotlin source.
- Tutorials use the current cart as the practice surface; they do not yet create an isolated
  practice database.

## 1.2 — UI Testing — 12 December 2026

Second UI testing build. Visual and usability rework of every screen. Still not for real business billing.

### Changed
- Light theme is now the default. Dark, AMOLED and Follow system remain; the choice is saved.
- Grid is now the default billing layout. The last List/Grid choice is remembered. The Billing Layout row is gone from Settings and Appearance.
- New shared design system: Inter font (bundled), 12–20 dp radii, compact 34 dp chips, 46–52 dp buttons, quieter dividers, clearer hierarchy, tabular prices.
- Shared kit rebuilt: top bar, cards, inputs, switches, sheets, dialogs, empty states, snackbar, swipe rows and status stamps.
- App shell rebuilt: the bottom navigation has its own row, so products never scroll behind it. The raised centre button lost its dark ring.
- Settings has a visible back arrow; every subpage returns to its parent.
- Product cards have fixed heights, reserved metadata space, aligned quantity controls and optional stock lines.
- Receipt screen uses compact segmented controls for template and paper.
- Statistics now use saved bills instead of fixed demo figures, with real empty states, payment split and best sellers.
- About page uses the official URbill mark and the real installed version.
- Bill dates use the real calendar date; bill numbers continue from a saved counter.
- A corrupt state file is copied aside before a reset, instead of being lost silently.

### Added
- Approved intro animation in native Compose (receipt/U mark, wordmark, SNSR byline), visible in light and dark themes.
- Adaptive launcher icon, monochrome icon and matching Android 12 splash icon.
- Optional stock tracking per product: available stock, add/reduce, low-stock threshold, stock badges. Stock never blocks a bill and is deducted only when a bill is saved. Cancelling a bill puts stock back.
- Global "Clear Demo & Start Fresh" strip on every screen while demo mode is on. It removes demo products and demo bills only.
- Taxes and additional charges: any number, fixed / percentage / manual, enable and remove, per-bill snapshot.
- Manual charge amounts can be edited on the cart and checkout and reset for each new bill.
- Tax registration name and number are free text, with a separate visibility switch (off by default).
- Real store logo upload through the Android Photo Picker, centre-cropped into app storage, with preview, replace and remove. Show Logo on Bill is off by default.
- Signature image upload, undo, redo, clear, smoothed strokes and automatic empty-space cropping.
- Scanner rebuilt: one continuous switch, torch/sound/vibration controls, recent scan rows with plus/minus, undo of the last scan, manual entry, unknown-barcode create/link flow that keeps the code.
- Duplicate barcodes are blocked. The "Add anyway" path is removed.
- Notification preferences page (announcements, system notifications, background checks, sound, manual refresh), clearly marked as simulated.
- Language resources for English, Malayalam, Hindi, Tamil, Telugu, Arabic, Spanish and French (332 strings each). Bottom navigation uses them; Arabic switches to right-to-left.
- 64 dp minimum touch targets on shared controls; scrollable sheets and dialogs.

### Notes
- Signed with the standard debug key. The original URbill keystore is still not available.
- Camera, PDF, print, backup, import/export, image search and GitHub announcements remain simulated and say so.

## 1.0 — UI Testing — 12 December 2026

First native Android build of URbill for design and navigation review. Not for real business billing.

### Added
- Native Kotlin and Jetpack Compose app, package `com.snsr.urbill`, version `1.0`, versionCode `1`.
- Light, dark, follow-system and AMOLED themes with five accent colours.
- Onboarding: welcome, store setup, sample data choice and restore choice.
- Billing tab with categories, search, list and grid layouts and quantity controls.
- Quantity sheet with exact amounts, unit switch, special prices, custom rate and custom total.
- Cart, discount, customer, checkout, UPI, complete screen and receipt.
- Receipt templates: modern, minimal and thermal, on A4, A5, 58 mm and 80 mm paper.
- Signature pad and optional signature on paid receipts.
- History, bill detail, search, filters, sort, swipe archive and undo.
- Archived bills, bill import and export screens, quick guide.
- Items tab with product editor, units, prices, MRP, cost, barcodes and categories.
- Statistics tab with range, totals, payment split and top products.
- Settings: store, logo, appearance, billing, barcode, payments, receipt, printer, language, data, backup, tutorials, announcements, about and update.
- Eight in-app tutorials with saved progress.
- Developer links to GitHub and a versionCode-based update flow.
- Clear "simulated" labels on camera, image search, share, print, backup, import, export, announcements and updates.

### Notes
- Signed with the standard debug key. The original URbill signing keystore was not available.
- A production build that uses a different key cannot install over this build without an uninstall.
