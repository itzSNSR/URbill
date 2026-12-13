# URbill device test checklist

## v1.5 (7) local testing · 13 December 2026

[Local APK](Builds/URbill_v1.5_Testing_DebugSigned.apk) · [Build identity, hashes and skipped tests](Builds/URbill_v1.5_Testing_Verification.md)

**Vivo V2437 in-place update PASSED on 13 December 2026.** Installed 1.5 (7) over 1.4.1 (6) with owner approval. APK hash matched. Remaining device checks are NOT RUN. Earlier results below apply only to the versions named.
Use a separate test profile and synthetic data for fresh-install, restore, cancellation and error cases.
Record device, OS, language, screen size and observed result against each check. Stop on a mismatch.
No installation, uninstall, data clearing, distribution or live update change is authorized by this checklist.

### Installation passed · data continuity NOT RUN

- [ ] After separate owner approval, verify a readable off-device v1.4.1 full backup and record the old totals, inventory, current draft, photo, signature, preferences and next bill number. Check package, signing digest and APK hash against the build evidence first.
- [ ] Verify Android offers an in-place update from testing build 6. Stop if it asks for removal. No uninstall or data clearing. Confirm 1.5 (7), no repeated onboarding and no change to saved records, balance, draft or media. Verify the next number on test data only.
- [ ] In a separate clean profile, check Light, Grid, four tabs, no stock enforcement, no discount, no taxes or logo enabled. Check approved splash → intro once on cold launch, warm resume and reduced motion.

### Region, prices and ledger — NOT RUN

- [ ] In airplane mode, choose India, the US, France, Japan and Kuwait. Search by code and name, override the calling code and currency independently. Try a custom region, code +999 and currency QAZ with symbol Qz and 3 decimals. Reject a leading-zero code, empty symbol and invalid currency. Reopen after process death.
- [ ] Leave the customer blank. Then try +91, UK 07700900123 under +44, pasted +447700900123 and Italian +39 0612345678. Verify preview, PDF and WhatsApp chooser retain the intended number. Never send a message during this check.
- [ ] Try switching currency with a cart, discount, charge or tender in progress. It must stay unchanged. Finish or clear only a test draft, switch, then try Undo. Check old prices, costs, MRP, offers and quantities in Items. Only matching products and fixed charges may enter a bill. Switch back and rescan the original barcode.
- [ ] Test integer JPY, two-place INR/USD/EUR and three-place KWD. Check line rounding, percentage, fixed and manual amounts. Try card, cash, custom and credit. UPI should appear only for INR. Do not make any payment.
- [ ] In QAZ use a Temporary Item at 1.234/kg × 1.5 kg, override to 1.800, discount 10%, tax 5% and manual charge 0.009. Expect 1.710. Record 1.001 on credit. Switch to JPY, settle the remaining 0.709 and record a 0.105 refund on the test bill. Expect net Qz1.605. Confirm no stock movement or invented cost.
- [ ] Verify History, Statistics, ledger, payment corrections, PDF report and export previews keep currencies separate. Round-trip CSV, XLSX and JSON including leading zeros, custom precision and historical rates. Confirm no cross-currency total.
- [ ] Restore a v1 ZIP and a v2 ZIP in a disposable test profile. Check replace and merge, repeated import, checksums, cancelled picker, unavailable storage, draft, counters, tax snapshots, deleted-sale audit, product images and signatures. Older builds cannot read format 2.

### UI, scanner and practice — NOT RUN

- [ ] Test the Temporary Item action above Grid/List in All and empty categories. Verify info, edit, remove, restart, sale and cancellation. Check wrapped units, kg/g, photo actions and custom prices on a narrow screen.
- [ ] Start in Billing and Items. Open Settings and a child page, then use the top arrow and system Back. Confirm the originating tab, search, category, filter, scroll and cart survive rotation and navigation.
- [ ] In English, Malayalam, Hindi, Tamil, Telugu, Arabic RTL, Spanish and French, check money labels, keyboard decimals, clipping, Store & branding, image picker, camera permission and file pickers. Repeat under Dark, AMOLED and system themes.
- [ ] Scan known and unknown codes. Check all three dialog buttons, paused callbacks in both unknown and link dialogs, resume, leading zeros, torch, duplicate suppression, sound, vibration and silent settings.
- [ ] Replay Billing, Quantity, Checkout, Receipt, History, Items, Charges and Backup from a populated shop and an empty one. Check actual highlights, input, Back, Skip, Done and replay. Practice must leave real records, draft, stock, numbers and money intact. No external payment, backup, share or print action should run.
- [ ] Upload, crop, replace and remove a transparent PNG signature. Try a tiny image and cancel the picker. Check paid-only placement under the stamp, old saved image and legacy drawn signature, logo independence and historical copies.

### Ten skipped Android checks — NOT RUN

- [ ] **Six native PDF checks** cover the PDF signature, private receipts directory, each template, each paper size, safe file names and rebuilding the same bill. Compare Modern, Minimal and Thermal on A4, A5, 58 mm and 80 mm against preview. Check white background, margins, RATE and unit where shown, legible long names, selectable Unicode, page breaks and totals.
- [ ] **Four share and file checks** cover FileProvider authority, PDF MIME/read grant, WhatsApp package targeting and failed destination handling. Also check a real SAF save and Android print preview on a test document. Physical printing needs separate authorization.

## Earlier versions

A Vivo V2437 was connected on 13 December 2026 and the migration build was installed over v1.2.
The app opened, kept the old products and one cart item, and showed the product grid, cart bar,
dark theme and centre scanner. The intro, other tabs, camera, SAF, notifications, installer and
RTL were not checked. **All unchecked items below remain NOT RUN.**
The automated JVM tests passed (96 tests, 0 failures). Automated tests do not replace camera,
SAF, notification, installer or visual checks.

The in-app update path *has* been run end to end on this phone; see "Update path" below.

## Builds

| File | Signing | Package | Version | Size | SHA-256 |
|---|---|---|---|---|---|
| `Builds/URbill_v1.4.1_Testing_DebugSigned.apk` | `CN=Android Debug` | `com.snsr.urbill` | 1.4.1 (6) | 15,832,301 bytes | `dc45dbaf9ad0398846ca6f58bf764b88ec230a9ba393ea8a7c3ff85aec9e32b4` |
| `Builds/URbill_v1.4_Testing_DebugSigned.apk` | `CN=Android Debug` | `com.snsr.urbill` | 1.4 (5) | 15,832,301 bytes | `c6c57e547187cf3553e7230c4ba81f637abf69d3524fbeaa01b479ccf6cca013` |
| `Builds/URbill_v1.3_Production_Testing.apk` | `CN=URbill, OU=SNSR, O=SNSR` | `com.snsr.urbill` | 1.3 (4) | 15,820,009 bytes | `b8461061e14c956448c60c9f03d35d37ac62ac62388ac09bc4823c90232a5b22` |
| `Builds/URbill_v1.3_Migration_DebugSigned.apk` | `CN=Android Debug` (same cert as v1.2) | `com.snsr.urbill` | 1.3 (4) | 15,815,917 bytes | `7ff59e212974161b4f9532035b1a7a321b8df394ebcad6858b59a14e58323c60` |

Production certificate SHA-256:
`5C:78:2C:4A:7A:B2:D0:FB:46:9D:14:BF:28:11:3A:7E:B8:41:AE:90:8E:B7:F7:2A:AB:E7:3F:E7:4C:E4:B4:78`

Testing channel certificate SHA-256 (debug key, used by `update.json` `certSha256`):
`3aaf2b8094cf222cabdd68060b7cc5d5abdf1786b79fdac8c644b880cde104ed`

## Update path (run 13 Dec 2026, passed)

Pre-release: `https://github.com/itzSNSR/URbill/releases/tag/v1.4-testing`

- [x] `UPDATE_FEATURE/update.json` and `notifications/announcements.json` reachable from the raw URL.
- [x] Settings → Check for update finds a higher versionCode (5 → 6) and shows size and SHA-256.
- [x] Download and verify APK completes; the GitHub release-asset CDN host is accepted.
- [x] Verification rejects nothing: SHA-256, package, versionCode and signing key all match.
- [x] Install goes through Android's own confirmation ("Do you want to update this app?"); URbill
      never installs silently and the signature check is never bypassed.
- [x] After the update: versionCode 6 / 1.4.1, `firstInstallTime` unchanged (no uninstall), and
      products, bills, cart, settings and the saved product photo are all still there.
- [x] A fresh check on versionCode 6 reports "You have the latest version".

The migration APK is **not a production build**. It exists only to install over the debug-signed
v1.2 app, reach its private database and create a full backup.

## Install path

### A. No old `com.snsr.urbill` app is installed

- [ ] Copy `URbill_v1.4.1_Testing_DebugSigned.apk` to the phone.
- [ ] Allow installs from this file manager when Android asks.
- [ ] Install and open. Check the approved intro and launcher icon.

### B. Debug-signed v1.2 `com.snsr.urbill` is installed

Android rejects a different signing key. Do **not** uninstall before the backup exists.

- [ ] Install `URbill_v1.3_Migration_DebugSigned.apk` over v1.2. It must not ask to uninstall.
- [ ] Open it and check that products, bills, payments, settings and pictures are present.
- [ ] Settings → Backup & restore → **Back up now**. Wait for the success message.
- [ ] Open the saved `.urbill` ZIP in a file manager and confirm it exists.
- [ ] Copy the ZIP to another device or cloud storage and note its size.
- [ ] Uninstall the migration build. This deletes app-private data.
- [ ] Install `URbill_v1.4.1_Testing_DebugSigned.apk`.
- [ ] Settings → Backup & restore → Restore → choose the ZIP → preview → Replace.
- [ ] Compare product, bill, payment and logo counts with the notes from step 2.

If the install says `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, stop. Do not uninstall. The installed
app does not have the expected certificate, or a different app owns the package.

## Checklist (mark each only after it is seen on the device)

### Start and theme

- [ ] Cold start shows the approved 3-second logo animation, then Billing.
- [ ] Launcher icon and Android 12 splash use the receipt/U mark.
- [ ] Warm resume and tab switches do not replay the intro.
- [ ] Light is the fresh-install default.
- [ ] Dark, AMOLED and Follow system all redraw every screen, sheet and dialog.
- [ ] Receipt paper stays white in every theme.
- [ ] Reduce animations (or Animator duration scale = 0) skips motion and reaches Billing.

### Billing and money

- [ ] Grid is the default layout. Switch to List, open another tab, return: layout is kept.
- [ ] Tap a product, change quantity, edit rate, remove a line.
- [ ] Discount starts off. Tax and additional charges are user-defined.
- [ ] Cash, UPI, card/custom and credit each save a bill.
- [ ] Total = subtotal − discount + saved charges. Check a manual calculation.
- [ ] Credit balance stays outstanding and can be settled from History.
- [ ] Stock is information only and never blocks a bill.
- [ ] Bill numbers do not repeat after a restart.

### Receipt, PDF and print

- [ ] Receipt screen shows the same items and totals as the saved bill.
- [ ] Save PDF opens Android's document picker and writes a readable PDF.
- [ ] Share PDF opens the Android share sheet with a real file.
- [ ] Print opens Android's print dialog.
- [ ] Signature image and logo appear only when enabled.
- [ ] Share to WhatsApp opens a chat; it does not send automatically.

### Backup, restore and portability

- [ ] Full backup includes bills, ledger, products, settings, logo, signature and product pictures.
- [ ] Restore preview shows counts and asks Merge or Replace.
- [ ] Merge twice does not duplicate products or bills.
- [ ] Replace restores the same totals and pictures on a clean install.
- [ ] A renamed text file and a truncated ZIP are rejected with a clear error.
- [ ] Bill CSV, XLSX and JSON exports open in a spreadsheet or text editor.
- [ ] Product CSV/JSON/XLSX round trip keeps leading zeros in barcodes.
- [ ] Archive/unarchive keeps statistics correct.

### Camera, barcode and UPI

- [ ] Barcode billing off: four equal bottom tabs, no centre button.
- [ ] Barcode billing on: scanner button appears in the centre; Add Item appears on Items.
- [ ] Camera permission deny, allow and permanent deny all show a clear path.
- [ ] EAN-13, EAN-8, UPC, Code 128 and QR decode into the correct field.
- [ ] A duplicate barcode is refused with the owner's choice.
- [ ] UPI QR contains the shop UPI ID and the exact bill amount.
- [ ] Manual confirmation is labelled as shopkeeper confirmation, not bank verification.

### Announcements and updates

- [ ] Settings shows a notification dot/bell only for new announcements.
- [ ] Announcement refresh works on Wi-Fi, then in airplane mode shows the cached copy.
- [ ] Notification permission deny, allow and Android 13+ prompt behave correctly.
- [ ] A repeated announcement does not notify twice.
- [ ] Update check works manually and does not run on every launch.
- [ ] Debug package cannot install the production APK and says why.
- [ ] A bad host, HTTP link, missing SHA-256 or size is refused before download.
- [ ] A valid newer APK is checked for size, SHA-256, package, versionCode and certificate.
- [ ] Android asks for install approval; URbill never installs silently.

### Languages, text and navigation

For **each** of English, മലയാളം, हिन्दी, தமிழ், తెలుగు, العربية, Español, Français:

- [ ] Bottom tabs show the right language. No language shows another language's text.
- [ ] Screen titles, shared buttons, rows, notes and dialogs use that language.
- [ ] Arabic flips the whole layout to right-to-left.
- [ ] Long labels wrap or ellipsize; no text is cut in half or overlaps a button.
- [ ] Product names, customer names, shop name and bills stay exactly as typed.
- [ ] Switching language keeps the cart, form drafts and current tab.
- [ ] Airplane mode changes language with no network.
- [ ] Settings back arrow returns to the previous Settings page, then to the tab.
- [ ] System Back returns from a Settings page, a sheet and a bill without closing randomly.

### Screen behaviour

- [ ] Bottom sheets are compact when content is short and scroll when content is long.
- [ ] Billing search, Items search, category filter and scroll position survive tab changes.
- [ ] History filter, sort, search and scroll position survive tab changes.
- [ ] Product cards show the real barcode icon, not a text glyph.
- [ ] Tutorials darken the screen, spotlight the real control and let the control be used.
- [ ] Action steps unlock Continue only after the real action.
- [ ] Back, Skip and Done work. A completed tutorial does not auto-start again.
- [ ] Tutorial data does not overwrite real products or bills.

### Reliability

- [ ] Kill the app during a restore; reopen and check that data is unchanged or fully restored.
- [ ] Fill storage almost full and try a backup; a clear error appears, no partial file is kept.
- [ ] Rotate on Billing, Checkout and Settings; no form value is lost.
- [ ] Process death on a form does not lose the saved bill draft.
- [ ] No crash after 20 rapid tab switches and 10 bill saves.

## Notes

- The migration APK must never be published as a release.
- The production APK must never be re-signed with the debug key.
- Keep `keystore.properties` and `signing/urbill-release.jks` out of Git and off remote build services.
