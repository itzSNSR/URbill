# URbill UI — Implementation Status

Last updated: 11 December 2026
Project: `D:\Projects\URbill\URbill UI`
Stack: React 19 + TypeScript + Vite 8 + Tailwind CSS v4 + lucide-react

## Validation

| Check | Command | Result |
| --- | --- | --- |
| TypeScript | `./node_modules/.bin/tsc --noEmit` | Pass, 0 errors |
| Production build | `npx vite build` | Pass |
| Dev server | `npx vite --host 127.0.0.1 --port 5173` | Starts, HTTP 200 |
| Visual check | Browser screenshots | Billing List, Billing Grid, historical bill detail with white receipt observed. Other screens not yet viewed in this session. |

Bundle note: the single JS chunk is about 617 kB before gzip. Vite only warns; the prototype is not split into routes.

## Implemented screens

The prototype lives under `src/proto`. Screens are registered by module (`screens`, `sheets`, `dialogs`, `tabs`) and merged in `PhoneApp.tsx`.

### Onboarding (`screens/Onboarding.tsx`)
- Splash (first run and personalised).
- Welcome with Create Store, Restore Backup, offline explanation.
- Store setup with optional branding and shortcut choice.
- Store logo picker.
- Sample catalogue screen with the six required products, Explore Demo, Start Real Billing, Clear Sample Items, Keep sample products.
- Restore (local and Drive mock), Merge/Replace confirmation.

### Billing (`screens/Billing.tsx`)
- Billing tab with List/Grid switch, remembered layout, category row, Manage categories, demo catalogue marker.
- Full pastel product tiles with separate Minus / quantity / Plus controls in both layouts.
- Quantity sheet with quick values, g/ml switching, rate editing, measured quantities.
- Custom Price toggle with information example.
- Keep Custom Total / Recalculate Price dialog when quantity changes on a custom line.
- Category create, menu, rename, reorder, delete, add/remove products.

### Items (`screens/Items.tsx`)
- Items tab with labelled + Add Item beside search, category filters including Archived, barcode-aware search.
- Item action sheet: Edit, Duplicate, Barcode management, Archive/Unarchive, Delete.
- Product editor: live preview, grouped Sell By selector (Item, Weight, Volume, Length, Time, Custom), unit-aware price label, Special Pricing rules, cost/MRP, categories, barcodes.
- Image experience: emoji suggestions, suggested photos, gallery, crop and zoom, image URL, full online image search mock (loading, empty, error, retry, preview, source, Select Image), colour picker, remove image.
- Multiple barcode assignment with duplicate and move warnings; leading zeroes preserved.

### Cart and checkout (`screens/Checkout.tsx`)
- Compact cart rows with quantity, unit rate, line total, Edit Price, Remove.
- Add More Items, Remove All, subtotal, discount toggle (OFF by default), discount sheet with validation and presets.
- Customer sheet with only name and WhatsApp number (+91 prefix).
- Checkout with Cash, UPI, Credit and Custom payment cards. Custom takes a shop-defined name (for example “Credit Card”), records the bill as paid and saves the name for reuse. Saved names can be removed in Settings → Payments.
- Cash amount received, change and round-up presets.
- UPI manual flow with optional amount QR, manual confirmation label.
- Credit amount paid now, outstanding and Record Credit Bill.

### Receipts (`screens/Receipts.tsx`)
- White receipt document independent of theme.
- Three real templates: Modern, Minimal, Thermal.
- Four paper sizes: A4, A5, 58 mm, 80 mm; width and layout respond.
- Status stamps for PAID, UNPAID, PARTIALLY PAID, PENDING, REFUNDED, CANCELLED, FAILED.
- Optional logo and signature; paid-only signature option; signature under the status stamp.
- Receipt actions: Save PDF, Share PDF, WhatsApp, Print, Share Text. Each opens its own simulated sheet with progress, success or error states.
- Signature screen with finger drawing canvas, Undo, Clear, Save, upload mock, preview and remove.

### History and archive (`screens/History.tsx`, `screens/HistoryIO.tsx`)
- Full-width search, filters, date grouping, sort, multiple selection, compact cards, status chips, outstanding amounts.
- Three-dot menu: Import History, Export History, Sort, Select Multiple, Quick Guide.
- Swipe-to-reveal Archive with Undo; accessible row menu; first-use hint.
- Archived Bills screen with swipe to reveal Unarchive and Delete, search, value total and unsettled deletion warning.
- Export workflow with five formats, range, archived toggle and simulated result.
- Import workflow with format/file choice, preview, column mapping, duplicate warning, confirmation, progress and result.

### Statistics (`screens/Sales.tsx`)
- Ranges Today, Yesterday, This Week, This Month, Custom.
- Gross sales, net sales, discounts, collected, outstanding credit, refunds, bill count, average bill.
- Payment split, bar chart, 30-day trend, best products, categories, period comparison.
- Profit shown only when at least one product has a cost price.
- Demonstration-data banner while sample mode is active.

### Scanner (`screens/Scanner.tsx`, existing, retained)
- Simulated camera preview, frame, animation, torch, continuous scanning, manual entry, permission, denied and unavailable states, retry.
- Known, unknown, link-existing and weighted flows.
- Billing and barcode assignment modes.

### Settings (`screens/Settings.tsx`)
- New grouped index with Store & Branding, Appearance, Billing, Receipt & Printing, Language, Data & Storage, Backup & Restore, Help, App.
- Announcement bell with unread count.
- Theme page with Light, Dark, System, AMOLED.
- Barcode settings page; receipt and printing page; tax settings; Data & Storage page; Tutorials page; announcements page.
- Store page includes logo/signature, footer and branding preview.
- About keeps both GitHub links and Installed Version 1.0.
- Check for Update page with every state and a prototype state picker.
- Backup and restore retained; printer, bill preferences, payments retained.

### Tutorials and announcements
- `proto/Tutorial.tsx`: eight coach-mark tutorials with animated mini demos, step dots, Skip, Next and Got it.
- `proto/announcements.ts`: local announcement data and unread helper.
- Announcement cards show title, message, SNSR, date, type, priority, Got it, View Update and an X clear button. Clearing removes the card and unread count, with Undo in the snackbar. Loading, empty and offline demonstrations exist.
- Red dots appear on Billing and Items Settings gears while announcements are unread.

## Implemented interactions
- Theme switching (Light, Dark, System, AMOLED) and accent colours.
- List/Grid switching with cart preserved and `localStorage` persistence.
- Quantity add/reduce, zero-removal with Undo, exact quantity editing, measured units.
- Custom line price, recalculation dialog, per-sale rate.
- Discount toggle, percentage/manual values, validation, live totals.
- Category create/rename/reorder/default/add/remove/delete.
- Add/Edit/Duplicate/Archive item.
- Image emoji, colour, gallery, crop, URL, mock online search.
- Multiple barcodes, duplicate resolution.
- Cart, customer, cash/UPI/credit/custom payment, partial credit, settlement, payment history.
- Custom payment names saved for reuse and shown on bills, History and receipts.
- Optional first and second tax with custom names and rates; optional tax number and label.
- Receipt template and paper switching, logo and signature toggles, live white receipt.
- Signature finger drawing.
- Archive swipe, Undo, Unarchive, Delete with warning.
- History search, filters, sort, selection, import/export simulations.
- Statistics range switching and chart interaction.
- Settings subpage navigation, announcements, tutorials replay, update states.
- Language selection changes bottom navigation labels.

## New files
- `src/proto/Tutorial.tsx`
- `src/proto/announcements.ts`
- `src/proto/screens/Receipts.tsx`
- `src/proto/screens/HistoryIO.tsx`
- `UI_REQUIREMENTS.md`
- `UI_IMPLEMENTATION_STATUS.md`
- `ANDROID_HANDOFF.md`
- `UI_TEST_CHECKLIST.md`

## Modified files
- `src/index.css` — AMOLED palette, existing tokens retained.
- `src/proto/data.ts` — status types, receipt/paper types, archived/demo/partial bill fields, status metadata, sample demo bills, time units, Product archive flag.
- `src/proto/state.tsx` — theme/layout/tutorials/announcements/signature/receipt defaults, dark default, credit paid, undo snackbar, stepLine, demo completion.
- `src/proto/ui.tsx` — ProductTile, LayoutSwitch, StatusStamp, SwipeRow, scanner/Plus centre button, snackbar support, localised nav labels.
- `src/proto/PhoneApp.tsx` — new modules, AMOLED, layout/theme persistence, tutorial host, undo action, Items centre button.
- `src/proto/screens/Onboarding.tsx` — sample catalogue, setup flow, merge/replace restore.
- `src/proto/screens/Billing.tsx` — List/Grid, quantity controls, info dialog, category accessibility, demo marker.
- `src/proto/screens/Items.tsx` — labelled Add Item, Sell By groups, Special Pricing, image search, item menu, archive support.
- `src/proto/screens/Checkout.tsx` — cart controls, discount toggle, credit part payment, custom payment, customer fields, labels.
- `src/proto/screens/History.tsx` — new History tab, swipe archive, menus, archive row actions, settlement, custom method labels, 5 receipt actions.
- `src/proto/screens/Sales.tsx` — required ranges and financial metrics.
- `src/proto/screens/Settings.tsx` — grouped settings, new subpages, announcements, AMOLED, updates, About links.
- `package.json` dependency lock was not changed; `pnpm-lock.yaml` unchanged. Dependencies were installed locally.

## Missing or partial requirements
1. **Language coverage** — English, Malayalam and Hindi can be selected. Only bottom-navigation labels are translated. The rest of the UI stays in English. Layout accommodates longer labels, but full translation is not done.
2. **Online product image search** — mock results only, clearly labelled. No external image API is called.
3. **Scanner** — completely simulated. No camera access, no real barcode decoding.
4. **PDF, share, print, WhatsApp and ZIP export** — designed interfaces with simulated progress and outcomes. No files are produced or shared.
5. **Updates** — states are designed and reachable through a prototype state picker. No GitHub request, APK download, validation or installation occurs.
6. **Statistics** — values for week, month, yesterday and custom come from representative data. Today is also representative; the screen does not fully aggregate the bill list.
7. **Import/export** — screens and states are complete; no file is parsed or written.
8. **Backup and restore** — local/cloud choices and merge/replace exist; restore uses sample data.
9. **Signature upload** — uses a built-in demo SVG. Gallery upload is represented, not implemented.
10. **Announcements** — local data only. No push or server.
11. **Barcode teaching tutorials** — available from Settings → Tutorials and the History hint. They do not all auto-start on first use.

## Simulated functionality (explicit)
- Camera preview, torch, scanning, beeps and vibration triggers.
- UPI QR image is a deterministic demo QR; no payment is verified.
- Cash/credit confirmation changes local UI state only.
- PDF save/share, printing, WhatsApp, copy/download and ZIP creation.
- Update checking, download progress, installation.
- Backup/restore, import/export, image search and product-image download.
- Demonstration bills and statistics are mock data.

## Known UI issues
- The A4 receipt uses a fixed page aspect ratio. A very long bill can overflow the preview card visually.
- Five receipt actions fit at 393 px but become tight below roughly 340 px.
- Signature is stored as a data URL in memory; very large drawings are not compressed.
- Announcement read and cleared state resets on a full page reload because only theme and layout are persisted.
- Some older gallery presets and guide copy still describe earlier flows (for example “Advanced pricing” labels in the design-file documentation pages). The interactive prototype uses the new names.
- The demo chip on the billing count row makes that row slightly taller on narrow screens.
- The single JS bundle triggers Vite's 500 kB warning.

## Preserved features
- Developer GitHub links and project GitHub link.
- Check for Update.
- Barcode options and multiple barcode management.
- Category management and item pricing.
- Receipt actions.
- Store, payment, printer, bill and backup settings.
