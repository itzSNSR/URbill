# What I Made — URbill UI

**Project:** URbill by SNSR
**Type:** Interactive React + TypeScript UI prototype (not a native Android app)
**Root folder:** `D:\Projects\URbill\URbill UI`
**Main preview:** `http://127.0.0.1:5173/#15`
**Developer:** SNSR — https://github.com/itzSNSR
**Project:** https://github.com/itzSNSR/URbill

This file is the central index for another agent who will build the native app. It lists the features made, where each screen and rule lives, what is simulated, and which documents to read first.

---

## 1. Read these files first

| Document | Full file location | Purpose |
| --- | --- | --- |
| This summary | `D:\Projects\URbill\URbill UI\WHAT_I_MADE.md` | Central feature and file index |
| UI requirements | `D:\Projects\URbill\URbill UI\UI_REQUIREMENTS.md` | Approved UI behaviour |
| Implementation status | `D:\Projects\URbill\URbill UI\UI_IMPLEMENTATION_STATUS.md` | What is complete, partial or simulated |
| Android handoff | `D:\Projects\URbill\URbill UI\ANDROID_HANDOFF.md` | Routes, tokens, layouts, business rules and native work |
| Test checklist | `D:\Projects\URbill\URbill UI\UI_TEST_CHECKLIST.md` | Manual test for every screen and interaction |

Read in this order: this file, `UI_REQUIREMENTS.md`, `ANDROID_HANDOFF.md`, `UI_IMPLEMENTATION_STATUS.md`, then `UI_TEST_CHECKLIST.md`.

---

## 2. Run and check

Install dependencies once:

```bash
cd "D:\Projects\URbill\URbill UI"
npx --yes pnpm@10 install
```

Start the prototype:

```bash
cd "D:\Projects\URbill\URbill UI"
npm run dev
```

Open `http://localhost:5173/#15`. The page is the interactive phone prototype. Choose a workflow, use **Jump to any screen**, or tap inside the phone.

Build checks:

```bash
cd "D:\Projects\URbill\URbill UI"
./node_modules/.bin/tsc --noEmit
npx vite build
```

Current result: TypeScript passes with 0 errors. Production build passes. Vite shows only a large-chunk warning.

---

## 3. Project entry points

| File | Full file location | Role |
| --- | --- | --- |
| HTML shell | `D:\Projects\URbill\URbill UI\index.html` | Vite page |
| React entry | `D:\Projects\URbill\URbill UI\src\main.tsx` | Mounts React |
| App and page list | `D:\Projects\URbill\URbill UI\src\App.tsx` | Design-document pages and page 15 |
| Prototype host | `D:\Projects\URbill\URbill UI\src\proto\PhoneApp.tsx` | Phone frame, module registry, themes, persistence, tutorial host |
| Interactive page | `D:\Projects\URbill\URbill UI\src\docs\Prototype.tsx` | Workflows, jump list and phone preview |
| Global styles | `D:\Projects\URbill\URbill UI\src\index.css` | Colour tokens, light/dark/AMOLED, animations |
| Package scripts | `D:\Projects\URbill\URbill UI\package.json` | React 19, Vite 8, Tailwind 4, lucide-react |

The prototype uses one phone frame. Screens register themselves from screen modules. `PhoneApp.tsx` merges `tabs`, `screens`, `sheets` and `dialogs`. Later modules override earlier modules with the same key.

Current module order in `PhoneApp.tsx`:

`Onb, Bil, Itm, Chk, His, Sal, Set, Scn, Rcp, HistIO`

`Rcp` (Receipts) overrides the old `receipt` screen from Checkout. `HistIO` adds Archived Bills, import and export.

---

## 4. Features made

### Design system and themes
- Premium mobile design system with shared cards, rows, fields, choices, toggles, sheets, dialogs, empty states and navigation.
- Dark mode is the default. Light, System and AMOLED are available.
- AMOLED uses true black.
- Pastel product cards are readable in both themes.
- Receipts always stay white.
- Regular and medium text weights. Bold is reserved for headings, totals and actions.
- Shared components: `Btn`, `Field`, `Choice`, `Toggle`, `Checkbox`, `Sheet`, `Dialog`, `EmptyState`, `Screen`, `ProductTile`, `QtyStepper`, `LayoutSwitch`, `StatusStamp`, `SwipeRow`.

### Onboarding
- Branded splash.
- Welcome with Create Store, Restore Backup and offline explanation.
- Store setup with optional address, phone and tax number.
- Store logo selection.
- Sample catalogue with Chicken, Milk, Tomato, Fish, Bread and Egg.
- Explore Demo, Start Real Billing, Clear Sample Items and keep-samples option.
- Demo bills marked **Demo**.
- Short tutorials with Skip, Got it and replay.

### Billing
- List and Grid layouts. List is default.
- The chosen layout is saved and the cart survives a layout switch.
- Full pastel product cards.
- Separate minus, quantity and plus controls.
- Weighted quantities in g, kg, ml and L.
- Exact quantity sheet.
- Quantity zero removes the line and offers Undo.
- Remove All with confirmation.
- Current-bill bar with item count, total and View Bill.
- Category strip, default category and Manage categories.
- Category create, rename, reorder, delete, add products and remove products.

### Items and product editor
- Search, category filters, product count and labelled + Add Item beside search.
- Edit, Duplicate, Archive, Unarchive and Delete.
- Grouped **Sell By**: Item, Weight, Volume, Length, Time and Custom.
- Unit-aware price label, such as Price per kg or Price per hour.
- **Special Pricing** with optional rules. Off by default.
- Emoji suggestions from the product name.
- Gallery, crop, image URL, image remove and custom colour.
- Complete mock online image search: loading, no results, network error, retry, preview, source and Select Image.
- Multiple barcodes, manual entry, duplicate warning, move link and leading zero support.

### Cart, discounts and taxes
- Compact cart rows with quantity, rate, total, Edit Price and Remove.
- Add More Items returns to Billing with the cart kept.
- Custom line total with an information example.
- Keep Custom Total or Recalculate Price when quantity changes.
- Discount is OFF for each new bill.
- Percentage discount, manual ₹ discount, presets and validation.
- Optional first tax with editable name, rate and quick rates.
- Optional second tax with its own name and rate.
- Taxes are added after discount and shown as separate lines.
- Optional tax number (GSTIN, VATIN, TIN) and editable label. Hidden by default.

### Checkout and payments
- Cash with amount received, change, round-ups and validation.
- UPI with optional QR and manual shopkeeper confirmation. No bank verification.
- Credit / Pay Later with partial payment and outstanding amount.
- **Custom payment** with a shop-defined name such as Credit Card or Bank transfer.
- Custom payment records the bill as paid, saves the name for reuse, and shows it on the bill, History and receipt.
- Saved custom names can be removed in Settings → Payments.
- Optional customer name and WhatsApp number only. Both optional.

### Receipts
- Professional white receipt.
- Modern, Minimal and Thermal templates.
- A4, A5, 58 mm and 80 mm paper previews.
- Status stamps: PAID, UNPAID, PARTIALLY PAID, PENDING, REFUNDED, CANCELLED, FAILED.
- Optional logo and signature.
- Signature appears directly below the status stamp.
- Paid-only signature option.
- Finger-drawing signature with Undo, Clear, Save, preview and remove.
- Separate actions: Save PDF, Share PDF, WhatsApp, Print and Share Text.
- Each action has a simulated interface and progress/result state.

### History and archive
- Full-width search, filters, sort and multiple selection.
- Date groups and compact bill rows.
- Three-dot menu: Import History, Export History, Sort, Select Multiple, Quick Guide.
- Swipe left reveals Archive. Tap Archive to move the bill.
- Undo after archive.
- Archived Bills inside Settings → Data & Storage.
- Swipe to reveal Unarchive and Delete.
- Delete confirmation and extra warning for unsettled bills.
- Historical bill detail with white receipt.
- Credit settlement with full or partial payment.
- Import and export screens with preview, mapping, duplicate warning and simulated progress.

### Statistics
- Today, Yesterday, This Week, This Month and Custom ranges.
- Gross sales, net sales, discounts, collected, outstanding, refunds, bill count and average bill.
- Payment breakdown, sales chart, 30-day trend, best products and categories.
- Profit appears only when cost data exists.
- Demo-data label.
- Empty state.

### Scanner
- Simulated camera screen with scanning frame and animation.
- Torch, continuous scanning, manual entry and recent scan.
- Permission, denied, unavailable and retry states.
- Known, unknown, link-existing and weighted-product flows.
- Scanner is available from billing and barcode assignment.

### Settings
- Store & Branding, Appearance, Billing Preferences, Barcode & Scanner, Payments, Receipt & Printing, Language, Data & Storage, Backup & Restore, Tutorials, About and Check for Update.
- Store details, logo, signature, receipt footer and branding preview.
- Light, Dark, System, AMOLED and accent colours.
- Bill prefix, thank-you message, taxes and receipt defaults.
- Barcode billing switch, default OFF.
- UPI ID and available payment methods.
- Custom payment list management.
- Receipt template and paper preferences.
- English, Malayalam and Hindi selector. Bottom navigation labels change.
- Backup, restore, merge and replace screens.
- Product import and export.
- Announcements and updates.

### Developer branding and announcements
- About shows URbill by SNSR, Developer SNSR, Installed Version 1.0.
- Developer GitHub: https://github.com/itzSNSR
- Project GitHub: https://github.com/itzSNSR/URbill
- Bell with unread count.
- Red dots on Billing and Items Settings gears while announcements are unread.
- Announcement title, message, developer, date, type and priority.
- Got it, View Update, Mark all read.
- X button on each announcement clears it. Unread counts and gear dots update. Undo restores a cleared card.
- Loading, empty and offline states.
- No billing interruption by popups.

### Updates
- Check for Update stays available.
- Release source: https://github.com/itzSNSR/URbill/releases
- States include ready, checking, up to date, available, offline, failed, download confirmation, download progress, download failure, ready to install and invalid update.
- Update is always user-controlled.

---

## 5. Screen and route map

### Tab screens

| Route key | Screen | Full file location |
| --- | --- | --- |
| `billing` | Billing tab | `D:\Projects\URbill\URbill UI\src\proto\screens\Billing.tsx` |
| `items` | Items tab | `D:\Projects\URbill\URbill UI\src\proto\screens\Items.tsx` |
| `history` | History tab | `D:\Projects\URbill\URbill UI\src\proto\screens\History.tsx` |
| `sales` | Statistics tab | `D:\Projects\URbill\URbill UI\src\proto\screens\Sales.tsx` |

### Full screens

| Route key | Screen | Full file location |
| --- | --- | --- |
| `splash`, `welcome`, `setup`, `restore`, `samples` | Onboarding | `D:\Projects\URbill\URbill UI\src\proto\screens\Onboarding.tsx` |
| `cart`, `checkout`, `upi`, `complete` | Cart, checkout and payment | `D:\Projects\URbill\URbill UI\src\proto\screens\Checkout.tsx` |
| `editor`, `gallery`, `crop` | Product editor and images | `D:\Projects\URbill\URbill UI\src\proto\screens\Items.tsx` |
| `billDetail` | Historical bill | `D:\Projects\URbill\URbill UI\src\proto\screens\History.tsx` |
| `archived`, `histExport`, `histImport` | Archive, import and export | `D:\Projects\URbill\URbill UI\src\proto\screens\HistoryIO.tsx` |
| `stats` | Full statistics screen | `D:\Projects\URbill\URbill UI\src\proto\screens\Sales.tsx` |
| `scanner` | Barcode scanner | `D:\Projects\URbill\URbill UI\src\proto\screens\Scanner.tsx` |
| `receipt`, `signature` | Receipt and signature | `D:\Projects\URbill\URbill UI\src\proto\screens\Receipts.tsx` |
| `settings` | Settings index | `D:\Projects\URbill\URbill UI\src\proto\screens\Settings.tsx` |
| `set-store` | Store information | `D:\Projects\URbill\URbill UI\src\proto\screens\Settings.tsx` |
| `set-appearance` | Appearance | `D:\Projects\URbill\URbill UI\src\proto\screens\Settings.tsx` |
| `set-payments` | Payments | `D:\Projects\URbill\URbill UI\src\proto\screens\Settings.tsx` |
| `set-bill` | Billing preferences and taxes | `D:\Projects\URbill\URbill UI\src\proto\screens\Settings.tsx` |
| `set-printer` | Printer | `D:\Projects\URbill\URbill UI\src\proto\screens\Settings.tsx` |
| `set-backup` | Backup and restore | `D:\Projects\URbill\URbill UI\src\proto\screens\Settings.tsx` |
| `set-language` | Language | `D:\Projects\URbill\URbill UI\src\proto\screens\Settings.tsx` |
| `set-barcode` | Barcode and scanner settings | `D:\Projects\URbill\URbill UI\src\proto\screens\Settings.tsx` |
| `set-receipt` | Receipt and printing | `D:\Projects\URbill\URbill UI\src\proto\screens\Settings.tsx` |
| `set-data` | Data and storage | `D:\Projects\URbill\URbill UI\src\proto\screens\Settings.tsx` |
| `set-tutorials` | Tutorial list | `D:\Projects\URbill\URbill UI\src\proto\screens\Settings.tsx` |
| `announcements` | Developer announcements | `D:\Projects\URbill\URbill UI\src\proto\screens\Settings.tsx` |
| `about` | About URbill | `D:\Projects\URbill\URbill UI\src\proto\screens\Settings.tsx` |
| `update` | Check for Update | `D:\Projects\URbill\URbill UI\src\proto\screens\Settings.tsx` |

### Main sheets and dialogs

| Kind | Keys | Full file location |
| --- | --- | --- |
| Billing | `qty`, `catCreate`, `catMenu`, `catRename`, `catReorder`, `catAddProducts`, `overflow`; dialogs `catDelete`, `catRemove`, `clearCart` | `D:\Projects\URbill\URbill UI\src\proto\screens\Billing.tsx` |
| Items | `imageMore`, `imageUrl`, `imageSearch`, `itemMenu`; dialogs `productDelete`, `dupBarcode` | `D:\Projects\URbill\URbill UI\src\proto\screens\Items.tsx` |
| Checkout | `customer`, `discount`, `share`; dialogs `paymentConfirm`, `printerOff` | `D:\Projects\URbill\URbill UI\src\proto\screens\Checkout.tsx` |
| History | `histFilter`, `histMenu`, `histSort`, `billRow`; dialogs `billVoid`, `markPaid` | `D:\Projects\URbill\URbill UI\src\proto\screens\History.tsx` |
| Archive / import | dialogs `archivedDelete`, `importConfirm` | `D:\Projects\URbill\URbill UI\src\proto\screens\HistoryIO.tsx` |
| Scanner | `scanUnknown`, `scanLink` | `D:\Projects\URbill\URbill UI\src\proto\screens\Scanner.tsx` |
| Settings | `productIO`; dialogs `updateDownload`, `updateInstall`; onboarding `logoPick`, `restoreConfirm` | Settings and Onboarding files |
| Sales | `dateRange` | `D:\Projects\URbill\URbill UI\src\proto\screens\Sales.tsx` |

---

## 6. Core code map

| Responsibility | Full file location | What it contains |
| --- | --- | --- |
| Domain types and sample data | `D:\Projects\URbill\URbill UI\src\proto\data.ts` | `Product`, `CartLine`, `Bill`, `BillStatus`, `PayMethod`, `ReceiptTemplate`, `PaperSize`, `STATUS_META`, sample products, sample bills, units, money helpers |
| App state and actions | `D:\Projects\URbill\URbill UI\src\proto\state.tsx` | `AppState`, `baseState()`, themes, cart, taxes, custom payments, receipts, tutorials, announcements, `useApp()`, `act`, tax helpers, undo |
| Shared UI kit | `D:\Projects\URbill\URbill UI\src\proto\ui.tsx` | Cards, buttons, fields, sheets, dialogs, product tile, quantity controls, layout switch, status stamp, swipe row, nav |
| Phone host and registry | `D:\Projects\URbill\URbill UI\src\proto\PhoneApp.tsx` | Module merge, screen stack, theme classes, persistence, snackbar, tutorials |
| Tutorials | `D:\Projects\URbill\URbill UI\src\proto\Tutorial.tsx` | Coach-mark tutorials and overlays |
| Announcements data | `D:\Projects\URbill\URbill UI\src\proto\announcements.ts` | Local announcement records and unread helper |
| Demo presets | `D:\Projects\URbill\URbill UI\src\proto\presets.ts` | Named scenarios for the design-document pages |
| Design tokens | `D:\Projects\URbill\URbill UI\src\index.css` | Light, dark and AMOLED variables, pastel colours, animations |

The screen modules export `tabs`, `screens`, `sheets` and `dialogs`. Add a new module to `MODS` in `PhoneApp.tsx`. Keep new modules last if they must override an older screen key.

---

## 7. Important business rules

1. Dark theme is the default. The receipt is always white.
2. Barcode billing is OFF by default. OFF gives four equal navigation tabs. ON gives a raised central scanner, or Plus on Items.
3. Settings gear appears only on Billing and Items.
4. List is the default layout. The cart and category survive List/Grid switches.
5. Minus reduces quantity. Zero removes the line and offers Undo.
6. Weighted units accept fractions. Piece-like units use whole numbers.
7. A custom line total affects only the current bill. The catalog price does not change.
8. Discount is OFF for every new bill. It cannot exceed the subtotal.
9. Taxes are optional, applied after discount, and displayed as separate lines.
10. The tax number is hidden unless **Show tax number on receipts** is enabled.
11. Custom payment is recorded as paid with the shopkeeper's own method name. The app does not verify a card or bank.
12. Credit with no payment is Unpaid. Part payment is Partially paid. Full payment is Paid.
13. UPI is never bank-verified. Manual confirmation is labelled as shopkeeper confirmation.
14. Customer fields are optional. If both are empty, the receipt hides the customer block.
15. Archive only happens after tapping the revealed Archive button. A swipe alone does nothing.
16. Archived bills remain in financial statistics.
17. Barcodes are strings. Leading zeros are kept.
18. Updates are user-controlled. No forced or automatic install.
19. All money uses rupee display with 2-decimal rounding in the prototype.

---

## 8. Looks and layout summary for a coding agent

- Design frame: 393 × 852 dp.
- Top bar: floating rounded capsule, 12 dp side margins, 56 dp high, small secondary line under the title.
- Bottom navigation: floating capsule, four equal items. With barcode ON, a 64 dp raised circle sits at the centre.
- Cards: 24–30 dp radius, soft shadow, white or pastel surface.
- Product cards: full pastel background, circular visual, name, price and unit, then a separate quantity capsule at the bottom or right.
- Buttons: full pill, primary green, 56 dp high for main actions.
- Sheets: white/dark surface, 32 dp top corners, handle, title, close icon and fixed footer.
- Receipt: white page, aligned item table, totals at the right, status stamp near the payment area and optional signature directly below it.

Colour, type and spacing tokens are fully listed in `D:\Projects\URbill\URbill UI\ANDROID_HANDOFF.md`, section 4.

---

## 9. Simulated parts — do not present as production

- Camera preview, torch, barcode decoding and scan feedback.
- UPI payment checking. The demo QR is not connected to a bank.
- Card or custom payment verification. Custom only records the shopkeeper's choice.
- PDF save and share, print, WhatsApp and share sheet.
- ZIP creation and XLSX, CSV, JSON and PDF export.
- Import parsing.
- Online product image search. Results are mock data.
- Update check, APK download, validation and install.
- Backup and restore.
- Announcements. Data is local.
- Most statistics ranges use representative data.

Every simulated screen says so in the UI or in the status document. Do not remove those labels.

---

## 10. Native Android work needed later

The native app should rebuild this UI in Kotlin and Jetpack Compose. Recommended base:

- Room for products, barcodes, categories, bills, bill lines, payments and backups.
- DataStore for theme, layout, taxes, custom payment names, announcements and preferences.
- CameraX + ML Kit for offline barcode scanning.
- FileProvider, Android PDF generation and the Print Framework for receipts.
- GitHub Releases API with user-confirmed APK download and installation.
- Storage Access Framework for backup, with optional Google Drive.
- English, Malayalam and Hindi string resources.
- Full offline operation. No login, ads or cloud requirement.

Full native guidance, tokens, routes, rules and integrations are in `D:\Projects\URbill\URbill UI\ANDROID_HANDOFF.md`.

---

## 11. Files created or substantially changed

New:
- `D:\Projects\URbill\URbill UI\src\proto\Tutorial.tsx`
- `D:\Projects\URbill\URbill UI\src\proto\announcements.ts`
- `D:\Projects\URbill\URbill UI\src\proto\screens\Receipts.tsx`
- `D:\Projects\URbill\URbill UI\src\proto\screens\HistoryIO.tsx`
- `D:\Projects\URbill\URbill UI\UI_REQUIREMENTS.md`
- `D:\Projects\URbill\URbill UI\UI_IMPLEMENTATION_STATUS.md`
- `D:\Projects\URbill\URbill UI\ANDROID_HANDOFF.md`
- `D:\Projects\URbill\URbill UI\UI_TEST_CHECKLIST.md`
- `D:\Projects\URbill\URbill UI\WHAT_I_MADE.md`

Changed:
- `D:\Projects\URbill\URbill UI\src\proto\data.ts`
- `D:\Projects\URbill\URbill UI\src\proto\state.tsx`
- `D:\Projects\URbill\URbill UI\src\proto\ui.tsx`
- `D:\Projects\URbill\URbill UI\src\proto\PhoneApp.tsx`
- `D:\Projects\URbill\URbill UI\src\proto\screens\Onboarding.tsx`
- `D:\Projects\URbill\URbill UI\src\proto\screens\Billing.tsx`
- `D:\Projects\URbill\URbill UI\src\proto\screens\Items.tsx`
- `D:\Projects\URbill\URbill UI\src\proto\screens\Checkout.tsx`
- `D:\Projects\URbill\URbill UI\src\proto\screens\History.tsx`
- `D:\Projects\URbill\URbill UI\src\proto\screens\Sales.tsx`
- `D:\Projects\URbill\URbill UI\src\proto\screens\Settings.tsx`
- `D:\Projects\URbill\URbill UI\src\index.css`

Do not change the developer GitHub links, the project GitHub link or the Check for Update action.

---

## 12. Known limits

- Language translations cover bottom navigation only. The rest stays in English.
- The single JS bundle is larger than 500 kB, so Vite warns.
- Very long bills can overflow the fixed A4 receipt preview.
- Five receipt actions become tight below roughly 340 px width.
- Announcement read and cleared state does not survive a full page reload.
- Online image search, scanner, PDF and update checks are mock interfaces only.

---

## 13. Handoff order for the next agent

1. Open this file and read the four linked documents.
2. Run the prototype and test the flows in `UI_TEST_CHECKLIST.md`.
3. Freeze the UI decisions with the project owner.
4. Copy the design tokens and business rules into a Compose theme and domain model.
5. Build the native data layer and offline storage first.
6. Recreate each screen from `ANDROID_HANDOFF.md`, section 6.
7. Add CameraX scanning, PDF/print, sharing and GitHub updates last.
8. Keep every simulated label until the real integration works.
