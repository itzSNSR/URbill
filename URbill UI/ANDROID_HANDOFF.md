# URbill — Android Handoff

Design reference: interactive React prototype in `D:\Projects\URbill\URbill UI`.
Target: native Kotlin + Jetpack Compose Android app.
This document describes the approved prototype in words so a coding agent can rebuild it without seeing images.

## 1. Product summary

URbill by SNSR is an offline-first POS and billing app for small shops: supermarkets, groceries, meat and fish shops, bakeries and service providers. No login, subscription, advertisement or server account is required. The store's data stays on the device. Backups go only where the owner chooses.

Developer: SNSR — https://github.com/itzSNSR
Project: https://github.com/itzSNSR/URbill
Releases: https://github.com/itzSNSR/URbill/releases
Installed version in the prototype: 1.0.

## 2. Screen inventory and prototype routes

The prototype is a phone frame with a stack, a bottom tab, a sheet, a dialog and a snackbar. Each screen is registered by a string key.

### Full-screen base states
| Key | Description |
| --- | --- |
| `splash` | Branded splash. URbill before setup; store name + logo after setup. Auto-advances. |
| `welcome` | Welcome with Create Store, Restore Backup and offline explanation. |
| `setup` | Store name (required), address, phone, GSTIN, optional logo and app name. |
| `restore` | Backup source selection (local file or Drive), file list, password, warnings. |
| `samples` | Example catalogue with six sample products and demo/real choices. |

### Tabs
| Key | Label | Notes |
| --- | --- | --- |
| `billing` | Billing | Default tab. List or Grid. Settings and overflow in top bar. |
| `items` | Items | Product management. Settings gear, search, labelled + Add Item. |
| `history` | History | Search, filters, groups, swipe archive, three-dot menu. No gear. |
| `sales` | Statistics | Dashboard. Export icon only. No gear. |

### Stacked screens
`cart`, `checkout`, `upi`, `complete`, `receipt`, `billDetail`, `editor`, `gallery`, `crop`, `scanner`, `settings`, `set-store`, `set-appearance`, `set-payments`, `set-bill`, `set-printer`, `set-backup`, `set-language`, `set-barcode`, `set-receipt`, `set-data`, `set-tutorials`, `announcements`, `about`, `update`, `archived`, `histExport`, `histImport`, `signature`, `stats`.

### Overlays
Sheets: `qty`, `discount`, `customer`, `share`, `histFilter`, `histMenu`, `histSort`, `billRow`, `catCreate`, `catMenu`, `catRename`, `catReorder`, `catAddProducts`, `overflow`, `logoPick`, `imageMore`, `imageUrl`, `imageSearch`, `itemMenu`, `productIO`.

Dialogs: `clearCart`, `catDelete`, `catRemove`, `productDelete`, `dupBarcode`, `paymentConfirm`, `printerOff`, `billVoid`, `markPaid`, `archivedDelete`, `importConfirm`, `restoreConfirm`, `updateDownload`, `updateInstall`.

`Back` behaves like the Android back gesture: close dialog, then sheet, then pop stack, then return to Billing.

## 3. Navigation layout

Frame: 393 × 852 dp reference, Android status bar inset, bottom gesture bar.

- Top bars float as a full-width rounded capsule inside 12 dp side margins, 56 dp high, surface background, soft shadow. Left: back circle or store logo. Middle: title 16 sp semibold; optional 12 sp secondary line. Right: icon actions 44 dp.
- Bottom navigation is a floating capsule, 16 dp side margins, 64 dp high, surface, large soft shadow.
- Barcode OFF (default): four equal-width items: Billing, Items, History, Statistics. Each has a 32 dp icon area and a 10 sp label. Active item shows a pill-shaped soft primary background behind the icon and bold label.
- Barcode ON: row is `[Billing Items] 76dp [History Statistics]`. A 64 dp raised circular button sits at the horizontal centre, lifted 22 dp above the capsule, with a 5 dp background-coloured ring. It shows a scanner on Billing, History and Statistics. On Items it shows a Plus and opens Add Item. Icon changes animate with a pop.
- Settings gear exists only on Billing and Items. An unread developer announcement adds a 10 dp red dot at the gear's top-right.
- History and Statistics have no Settings gear.

## 4. Design tokens

### Typography
- Family: Inter. Malayalam and Devanagari fall back to Noto Sans Malayalam and Noto Sans Devanagari.
- Numerals: tabular for money and quantities.
- Weights: 400 regular and 500 medium for body, labels, product names and details; 600 semibold for titles, totals and primary actions. Avoid 700/800 except rare brand moments.
- Sizes in the prototype: 34 display, 26 heading, 20–22 large title, 18 sheet title, 16 top bar title, 15 body, 14 compact body, 13 label, 12 secondary, 11 chip, 10 nav label.
- Line height about 1.2 for titles and 1.4 for body. Long text wraps; product names clamp to two lines; list rows truncate.

### Colour tokens (light)
| Token | Value | Use |
| --- | --- | --- |
| bg | #F7F8F5 | App background |
| surface | #FFFFFF | Cards, bars |
| surface-2 | #EFF2EC | Secondary controls |
| surface-3 | #E5E9E1 | Tracks, stage |
| line | #DCE1D7 | Borders |
| ink | #202420 | Primary text |
| ink-2 | #555D54 | Secondary text |
| ink-3 | #7D857B | Tertiary text |
| primary | #246B50 | Main action |
| on-primary | #FFFFFF | Text on primary |
| primary-soft | #D4EAD9 | Tonal background |
| on-primary-soft | #0D3B29 | Text on tonal |
| danger | #B3261E | Destructive |
| warn | #8A5A00 | Warning text |
| info | #2A5EA8 | Info text |

Accent choices: Leaf green #246B50 (default), Lagoon teal #00696E, Indigo #4355B9, Plum #8E4585, Terracotta #9C4A23. Dark equivalents are lighter tints: #8BD5B0, #80D4D9, #BAC3FF, #FFAAF0, #FFB693.

### Colour tokens (dark, default)
bg #101310, surface #1A1E1A, surface-2 #232823, surface-3 #2D332C, line #353C34, ink #E6EAE3, ink-2 #B2BAB0, ink-3 #879085, primary #8BD5B0, on-primary #00391F, primary-soft #1D4C39, on-primary-soft #C4F0D8, danger #FFB4AB, warn #F5C56B, info #A9C7FF.

AMOLED: bg #000000, surface #0B0D0B, surface-2 #151815, surface-3 #202420, line #2C312C.

### Product pastels (light / dark)
Mint #E0EDC9 / #2B3A22; Blue #D6E8FF / #1F3149; Lavender #E6DFFF / #2D2846; Coral #FFDAD6 / #47231F; Peach #FFE4BF / #45321A; Yellow #FFF0C2 / #403816; Pink #FFD8E4 / #452130; Neutral #FFFFFF / #232823.
The full card uses the pastel. Text is ink; on custom hex colours contrast is computed (luminance > 0.33 → dark ink, else white). The receipt is always white #FFFFFF with dark text #202420.

### Shape, spacing, elevation
- Spacing scale: 2, 4, 6, 8, 10, 12, 16, 20, 24, 32 dp. Screen side padding 12–16 dp. Section gap 16–20 dp.
- Radii: 26–30 dp cards and product tiles, 22–24 dp rows, 18 dp fields, full pill for buttons, chips, search and toggles, 32 dp sheet top corners, 28 dp dialogs, 40 dp phone frame.
- Shadows: e1 subtle card (0 1 2 / 0 1 3), e2 floating bar (0 2 6 / 0 6 16), e3 raised (0 8 24 / 0 2 6). Use very low opacity.

## 5. Component behaviour

- **Primary button**: 56 dp high, full pill, primary fill, 15 sp semibold label, optional leading/trailing 18 dp icon, press scale 0.96.
- **Tonal button**: primary-soft fill, dark primary text. Outline: 1 dp line. Text button: primary text. Danger: filled danger. Danger tonal: danger-soft.
- **Icon button**: circular, 36–44 dp, hover/press surface-2.
- **Product tile (billing)**:
  - List: full-width 24 dp radius card, 68 dp minimum height, 8 dp padding, 48 dp circular visual at left, name (14 sp medium, 2 lines), price + unit (12.5 sp medium at 75% opacity), and a separate pill control at right.
  - Grid: two columns, 26 dp radius, minimum 164 dp high, 12 dp padding. Visual 48 dp at top, name, price, quantity control pinned to bottom.
  - Quantity control: translucent tinted capsule holding a 32 dp minus circle, a centre quantity text button, and a 32 dp primary plus circle. Zero shows "0" and disables minus. Selected cards have a 2 dp primary outline.
- **Layout switch**: capsule with List (icon + text) and Grid (icon + text), 40 dp high, active segment primary-soft.
- **Category pill**: 40 dp high, full pill. Active is ink background with background-coloured text. Default category shows a small star. Add is a dashed circle with plus.
- **Quantity sheet**: product visual + name + default rate; rate row with Edit rate; quantity block with large minus/plus, central numeric input and unit suffix; quick quantity chips; unit switch for kg/L (base vs g/ml); custom price card with toggle and info; summary with offer badge; footer remove, add/update.
- **Status stamp**: uppercase text with a leading dot inside a 1.5 dp coloured border, 7 dp radius, slight −2° rotation. PAID green; UNPAID and PENDING amber; PARTIALLY PAID blue; REFUNDED purple; CANCELLED grey; FAILED red.
- **Swipe row**: rows translate left up to 82 dp per action. Actions sit behind on the right. A swipe only reveals; a tap on the revealed button performs the action. Vertical scrolling stays native.
- **Snackbar**: ink background, background-coloured text, 18 dp radius, optional Undo action; auto-dismiss after 2.8 s.
- **Sheet**: scrim, 32 dp top radius, drag handle, title/subtitle, close icon, scrollable body, fixed footer above the navigation inset.
- **Dialog**: centred 28 dp card, icon circle, 20 sp title, body, right-aligned actions.
- **Empty state**: pastel organic illustration with an icon card, 17 sp title, 14 sp body, optional action.

## 6. Screen descriptions (no images required)

- **Billing**: top capsule with store logo, store name, "New bill · MS-1049", gear and overflow. Search row with a compact List/Grid switch. Horizontal category pills. Count row with demo marker and Manage categories. Scrollable product tiles. Bottom current-bill bar: count circle, "2 items · Current bill", total, white View Bill pill. Bottom navigation floats below.
- **Items**: top bar with Items title, product/category count and gear. Search field plus a primary "+ Add Item" pill. Category filter chips, including Archived when present. Rows show a circular visual on a pastel circle, name, price/unit, up to two category chips, barcode badge and a three-dot menu.
- **Product editor**: floating top bar with back and delete. Scroll body: live billing-pill preview card, name field, Sell By group selector, price field labelled by unit, category chips, emoji strip, suggested image strip, Search online / Image URL / Gallery / Remove choices, colour grid with hex field, Special Pricing card with toggle and rules, cost/MRP. Fixed Save button.
- **Cart**: floating top bar with bill number. Compact rows; each has quantity stepper, Custom chip, Edit Price and trash. Remove All text action. Totals card with discount toggle and Change discount. Footer Add More Items and Checkout.
- **Checkout**: customer card, item summary, totals, four payment cards in a 2×2 grid (Cash, UPI, Credit, Custom), conditional panels and a footer confirm button. Credit shows total, outstanding, amount paid now and presets. Custom shows a payment-name field with a placeholder such as “Credit Card”, saved-name chips, and a note that the app does not verify the card or bank. The footer reads “Record Credit Card · ₹total” and is disabled until a name is typed.
- **UPI**: amount hero on a blue pastel card, option to show QR, white demo QR card with amount and UPI ID when requested, manual confirmation note. Footer "I received this payment" and cancel.
- **Receipt screen**: template chips, paper chips, grey stage holding the white receipt, note about simulations, and five equal action buttons (Save PDF, Share PDF, WhatsApp, Print, Share Text) in the footer.
- **Receipt document**: white page. Header with logo, store name, address and phone on the left; BILL/TAX INVOICE, number, date/time, status stamp and optional signature on the right. The tax number appears only when enabled. Optional customer block. Item table with items, quantity, rate, amount. Right-aligned totals block with each tax on its own line. Payment method, paid amount, outstanding. Footer message. Minimal template removes fills and uses fine rules; Thermal uses monospace, centred header, dashed rules and a stacked layout.
- **History**: top capsule with count and filter + three-dot icons. Full-width search. Filter chips. Two summary cards (Today, Outstanding credit). First-use hint. Date group headings with daily totals. Swipe rows with method circle, customer or bill number, bill number/time/method/demo line, outstanding line, amount and status chip, plus a row three-dot. Selection mode adds check circles and a bottom archive/export bar.
- **Archived Bills**: top bar with count, search, explanatory note, value card, swipe rows. Unarchive is primary, Delete is danger.
- **Statistics**: title and export icon, range chips, optional demo banner, large primary net-sales card with comparison, 2×4 pastel metric grid, optional profit card, bar chart card, 30-day trend card, payment split card, best-products card with bars, best-categories pastels, comparison card.
- **Settings index**: store card, optional demo banner, then groups of rows. Bell with unread badge in the top bar. Rows have a pastel icon circle, title, subtitle and chevron/toggle/chip.
- **Announcements**: refresh and Mark all read, type chips, offline note, cards with bell icon, unread dot, title, date and SNSR, message, type and priority chips, Got it and View Update. Each card has an X at the top right. X clears the card and its unread badge, then shows Undo in the snackbar.
- **Update**: app card with installed version, prototype state chips, and a state-specific body. Available update shows a primary-soft summary, release notes, APK size, download/install buttons.
- **Scanner**: full-screen dark simulated camera, top close/title/torch, simulated-preview label, continuous badge, 272×180 scan frame with corner brackets and moving line, success tick, bottom white sheet with demo scan chips, recent scan card, manual entry, bill count and Done Scanning.
- **Signature**: white canvas with dotted grid over a baseline, finger drawing, Undo/Clear/Clear all, saved signature preview, upload demo and remove.

## 7. Business rules demonstrated

1. **Money** is stored in rupees with 2-decimal rounding. Display uses Indian digit grouping and the ₹ symbol. Quantitative values round to 3 decimals.
2. **Units**: piece, packet, box, dozen, pair, kg, g, mg, L, ml, m, cm, ft, minute, hour, day, custom, open price. Weighted units accept fractions; piece-like units use whole numbers. kg/L display sub-units as g/ml below 1.
3. **Rate** is price per selected unit. A line total is `quantity × rate`, unless an exact-quantity rule matches, or a custom line total is set.
4. **Special Pricing** rules match an exact quantity only. Example: 2 kg at ₹300 overrides 2 × ₹160.
5. **Custom line total**: `custom` replaces the computed line total for the current bill. The product price does not change unless the shopkeeper explicitly saves the new default rate. Turning custom price off restores the calculation. Changing quantity while custom is active asks to keep the total or recalculate.
6. **Discount** defaults to off for each bill. It may be a percentage or a flat amount. It cannot exceed the subtotal. Percentage cannot exceed 100.
7. **Tax** is optional, off by default, and applied after discount. The first tax has an editable name (GST, VAT, Sales Tax) and a rate; a second optional tax has its own name and rate. The tax number and its label (GSTIN, VATIN, TIN) are hidden unless the owner enables them.
7a. **Custom payment**: the owner types a name such as Credit Card or Bank transfer. The bill is saved as paid under that name, and the name is reused in later checkouts. The prototype labels this as shopkeeper-recorded; it does not verify a card or bank.
8. **Cart**: non-measured identical products merge; measured products may create a new line. Reducing to zero removes the line and offers Undo. Remove All requires confirmation.
9. **Bill number**: prefix (default MS-) + next integer above 1048. Must be unique.
10. **Payment status**: cash/UPI confirmed → paid; custom → paid by the shop-defined method; credit with no payment → unpaid; credit with part payment → partially paid; full payment → paid. Pending, refunded, cancelled and failed exist for imported or corrected records.
11. **UPI**: never auto-verified. Manual confirmation is stored and labelled on the receipt. The QR is shown only on request.
12. **Credit settlement** records amounts and produces partial or full status. It does not move money.
13. **Customer**: only name and WhatsApp number, both optional. If empty, the receipt omits the customer block.
14. **Archiving** hides a bill from daily History but keeps it in statistics. Unarchiving restores it. Deleting archived bills requires confirmation; unsettled bills need an explicit acknowledgement.
15. **Archived products** leave the billing catalogue but remain in old bills.
16. **Barcodes** are strings. Leading zeroes are significant. One barcode maps to one product; duplicates are blocked or explicitly moved.
17. **Demo** data: sample bills are labelled Demo and must not be mixed into real reporting without warning.
18. **Updates** are always user-initiated. Never auto-install.
19. **Theme** does not affect the receipt, which stays white.

## 8. Native Android work required

### Architecture
- Kotlin, Jetpack Compose, Material 3 with custom tokens above, single-activity navigation, ViewModel + immutable UI state, Coroutines/Flow.
- Room database: stores, products, barcodes (1:N), categories (M:N), bills, bill lines, payments, announcements cache, backups metadata. Money as integer paise or exact decimal, never Float.
- DataStore: theme (default dark), AMOLED, accent, layout (default list), barcode preferences, language, store settings, update preference, tutorial completion, announcement reads and cleared IDs.
- WorkManager for optional daily backup. All core features must work with no network permission.

### Platform integrations
- CameraX + ML Kit barcode scanning, offline, torch, continuous decode, duplicate frame suppression, permission handling, no-camera state.
- Android photo picker, crop, local file storage, image downscaling and caching.
- PDF generation with the exact three templates and four paper sizes; share via FileProvider; print via Android Print Framework or Bluetooth ESC/POS for thermal printers.
- WhatsApp deep link with text and optional PDF attachment; Android share sheet for PDF and text separately.
- GitHub Releases API check, asset download with progress, APK signature/version validation with PackageManager, install via PackageInstaller, all user-confirmed.
- UPI payment: show QR from a UPI URI or shop QR image. No automatic bank verification. Manual confirmation only. Optional future SMS/notification reading must be explicit and consented.
- Backup to Storage Access Framework and, if implemented, Google Drive AppDataFolder with the owner's own account. Merge/Replace with duplicate detection.
- Localisation: English, Malayalam, Hindi resource strings; test 200% font scale and long labels.
- Accessibility: content descriptions, 48 dp touch targets, global text scaling, reduced-motion support for scan/coach marks.

### External services to choose later
- Licensed product image search provider with source and licence metadata. The prototype uses mock results only. Record the provider and cache images for offline use.
- No analytics, ads or accounts by default.
- Push announcements are optional; the prototype uses bundled data. If remote, use a privacy-respecting channel and never interrupt billing.

## 9. Files to read next
- `UI_REQUIREMENTS.md` — approved requirements.
- `UI_IMPLEMENTATION_STATUS.md` — what exists today and what is simulated.
- `UI_TEST_CHECKLIST.md` — manual verification list.
- `src/proto/state.tsx`, `src/proto/data.ts` — UI state and domain types.
- `src/proto/ui.tsx` — shared component behaviour and tokens.
- `src/proto/screens/*` — screen layouts and interactions.
