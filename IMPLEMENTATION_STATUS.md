# URbill v1.0 — Implementation status

UI testing build. Native Kotlin and Jetpack Compose. Date: 12 December 2026.

## Build facts

| Item | Value |
| --- | --- |
| Package | `com.snsr.urbill` |
| Version name | `1.0` |
| Version code | `1` |
| Minimum SDK | 26 |
| Target SDK | 35 |
| Signing | Standard Android **debug** key (not the production key) |
| APK | `Builds/URbill_v1.0_UI_Testing.apk` |
| APK size | 11,410,648 bytes |
| SHA-256 | `705242d86c5a34ae0374a09419dc596a894a6d30a3208560ee7a3d4dddb0e4f2` |
| Signing certificate SHA-256 | `5d4d5e626cf008fda72a515dad093016386f45370f1259459303c63595d0f787` |
| Release | https://github.com/itzSNSR/URbill/releases/tag/v1.0-ui-testing |

## Done

### Foundation
- Compose theme with light, dark, follow-system and AMOLED modes.
- Five accent colours, pastel product cards, shared kit of buttons, bars, sheets and dialogs.
- Single saved `AppState` with local JSON storage, debounced writes.
- Android back order: dialog, sheet, search, settings page, screen stack, tab.
- Splash screen, onboarding flow with store setup, sample choice and restore.

### Billing
- Four equal tabs when barcode billing is off; raised scanner button when it is on.
- Category row with all categories, search, list and grid layouts.
- Product cards with quantity controls, weighted units and open price.
- Quantity sheet with exact quantity, unit switch, special prices, custom rate and custom total.
- Cart, discount sheet, customer sheet, checkout with cash, UPI, credit and custom methods.
- UPI screen with a demo QR, payment confirmation, complete screen.
- Bill clear with confirmation and Undo snacks.
- Categories: create, rename, reorder, delete, add products, remove products.

### Receipts and history
- Receipt document in modern, minimal and thermal templates, A4, A5, 58 mm and 80 mm.
- Receipt is always white; store logo, signature and footer blocks.
- Signature pad with strokes saved in app state.
- Share sheet for PDF, image, text and WhatsApp (simulated).
- History list with search, filters, sort, swipe actions, archive and unarchive.
- Bill detail with received amount, mark as paid and cancel bill.
- Archived bills screen, history export and import screens, quick guide.

### Items
- Items list, archive and restore, product editor with unit groups, price, MRP, cost, special pricing, barcodes and categories.
- Emoji visual picker, simulated gallery, crop and URL steps, simulated online image search.

### Statistics
- Range switch, totals, method split, top products, day chart and demo-data labels.

### Settings
- Store information, logo picker, appearance, billing preferences, barcode, payments, receipt, printer, language.
- Data and storage, backup and restore, tutorials, announcements, about, check for update.
- Developer links to `https://github.com/itzSNSR` and `https://github.com/itzSNSR/URbill`.
- Update flow compares `versionCode` and explains that a newer code installs over this build with the same key.

### Tutorials
- Eight tutorials with step-by-step coach marks and saved progress.

## Simulated in this build

Each of these says "simulated" in the app.

- Camera barcode scanning, torch and scan results.
- Online image search, image URL and gallery image import.
- PDF, image and text share sheets, WhatsApp hand-off.
- Printing and printer connection.
- Local backup and restore.
- Bill and product import and export.
- GitHub announcements and update download and install.
- UPI payment QR and confirmation.
- Store logo image upload (emoji marks are real).

## Known issues and limits

- The APK is signed with the debug key. A production build with a different key cannot install over it without an uninstall. The original URbill keystore was not in the project.
- Inter is not bundled; the app uses the Android system sans-serif font.
- The UI was compiled and the APK was built, but the screens were not opened on a phone or emulator by the build agent.
- Malayalam and Hindi translation cover the bottom tabs and a few labels only.
- Product images are emoji or initials, because the prototype images were sample files.
- Data lives on one phone; there is no account or cloud sync.

## Not started

- Production GitHub API for announcements and releases.
- Real camera, printing, file import and export.
- Play Store signing and publishing.
- Analytics, crash reporting and remote config.
