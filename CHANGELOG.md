# Changelog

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
