# URbill by SNSR — Approved UI Requirements

This file records the agreed UI requirements for the interactive UI prototype. It is the design source of truth for the later native Android implementation.

Application name: **URbill**
Branding: **URbill by SNSR**
Developer: **SNSR** — https://github.com/itzSNSR
Project repository: https://github.com/itzSNSR/URbill

The prototype is offline-first. It has no login, subscription, advertisement, account or server. All highlighted figures and outcomes are UI simulations unless noted.

## 1. Design system

- Premium, modern, calm look. Android-mobile first (393 × 852 design frame).
- Typography: regular and medium weights for body text, labels and product details. Bold or semibold only for headings, totals and primary actions. No "everything bold" styling.
- Rounded components, soft shadows, clear hierarchy, consistent 4/8 px spacing rhythm.
- Lightweight animation only: sheet-up, fade, pop, scan line, quantity bump, icon transition.
- Empty states, dialogs and bottom sheets share one visual language.
- Text must wrap or truncate correctly. Content scrolls. Safe areas and keyboards must stay usable.
- One shared set of components: `Btn`, `IconBtn`, `Field`, `Choice`, `Toggle`, `Checkbox`, `Sheet`, `Dialog`, `EmptyState`, `Screen`, `ProductTile`, `QtyStepper`, `LayoutSwitch`, `StatusStamp`, `SwipeRow`.

## 2. Themes

Themes: **Light**, **Dark**, **System**, **AMOLED black**. Dark is the default for a fresh installation. AMOLED uses pure black. The receipt document is always white, independent of the app theme. Pastel product colours must stay readable in both light and dark themes.

## 3. Onboarding

- Branded splash with URbill / URbill by SNSR, then the store's own name and logo after setup.
- Welcome offers **Create Store** and **Restore Backup**, plus a short offline-billing explanation.
- Store setup asks only for the store name (required), address, phone and an optional tax number. Branding is optional and can change later.
- Sample catalogue: Chicken ₹160/kg, Milk ₹28, Tomato ₹40/kg, Fish ₹180/kg, Bread ₹40, Egg ₹7.
- Sample actions: **Explore Demo**, **Start Real Billing**, **Clear Sample Items**, and a **Keep sample products** option.
- Demonstration bills carry a visible **Demo** label. Real bills never do.
- Short coach-mark tutorials, each skippable: quantity add/reduce, List/Grid, exact quantity, custom price, categories, barcode scanning, reveal archive, unarchive. Include Skip, Got it and Replay Tutorials (Settings → Tutorials).

## 4. Navigation

- Barcode OFF (default): **Billing | Items | History | Statistics**, four equal destinations, no central gap and no scanner.
- Barcode ON: **Billing | Items | raised central button | History | Statistics**. The central button is a scanner on Billing, History and Statistics. On Items it changes to **Plus** and opens Add Item. The icon transition is animated. No duplicate floating buttons.
- Settings gear appears only on Billing and Items. History and Statistics have no gear.
- Items has a labelled **+ Add Item** button beside the search field. Both Add Item entry points open the same product editor.
- History has a full-width search field and a separate three-dot menu.

## 5. Billing

- Two real layouts: **List** (default) and **Grid**. A compact switch shows both icon and text. Switching preserves cart, quantities and the selected category. The chosen layout is remembered.
- The entire product card or pill uses the product's pastel colour, not only the image area.
- Each card shows image or emoji, name, unit price, selling unit, current quantity and separate Minus / Plus controls. Quantities are never attached to the price text.
- Measured products show meaningful values: 500 g, 2 kg, 250 ml.
- Plus adds quantity. Minus reduces quantity and never removes the line immediately. At zero the line leaves the cart and Undo is offered. A separate **Remove All** action exists.
- Tapping the quantity opens an exact quantity editor. A measured product opens the quantity sheet when first selected.
- Quantity controls work in both layouts and every category. The cart stays synchronised across screens.
- Compact current-bill panel shows item count, current total and **View Bill**.

## 6. Categories

- **All** shows every active product. It never shows an Add Existing Item tile.
- Custom categories may end with an Add Existing Item tile, which opens an existing-product selector.
- Create, rename, reorder, set default, add existing products, remove membership and delete a category without deleting products.
- Category management is available by long-press and by a visible **Manage categories** action.
- Products may belong to several categories.

## 7. Items and the product editor

- Items screen: search, category filters, product count, image, price, unit, Add Item, Edit, Duplicate, Archive/Unarchive, barcode management.
- **Sell By** grouped selector replaces individual unit chips:
  - Item: Piece, Packet, Box, Dozen, Pair
  - Weight: kg, g, mg
  - Volume: L, ml
  - Length: m, cm, ft
  - Time: Minute, Hour, Day
  - Custom: user-defined unit (plus legacy open price)
- The price label follows the unit: Price per kg, Price per hour, Price per piece, and so on.
- **Special Pricing** replaces Advanced Pricing. Optional toggle, OFF by default. Rule editor supports Add Rule, Edit Rule and Remove Rule, with examples (1 item ₹10, 3 items ₹25, 1 kg ₹160).
- Product image experience: emoji suggestions from the name, built-in visuals, gallery, crop, image URL, online image search, image removal and custom product colour.
- Online image search screen contains search field, results, image preview, source information, Select Image, loading, no-results, network-error and retry states. Results are mock data; production requires a licensed image provider.
- Selected image and colour update the live product-card preview.
- Barcodes: multiple assignments per product, manual entry, Scan Barcode, edit/remove, duplicate warning, move link to an existing product, cancel. Leading zeroes are preserved as strings.

## 8. Cart, custom price and discount

- Compact cart rows: image, name, quantity, unit rate, calculated total, Plus/Minus, **Edit Price**, Remove.
- **Add More Items** returns to Billing without clearing the cart.
- Show subtotal, discount and final payable separately.
- **Custom Price** toggle with an info icon. Example shown: Chicken ₹160/kg, 2 kg normally ₹320, the shopkeeper may override the current line to ₹240. The override affects only the current bill.
- Turning Custom Price off restores the calculated price.
- If quantity changes while a custom total is active, a dialog offers **Keep Custom Total** or **Recalculate Price**.
- Discount is OFF for every new bill. A visible toggle enables percentage or manual ₹ discount, presets and manual entry. Invalid discounts show a message. Calculations are interactive and accurate.

## 9. Checkout

- Payment cards: **Cash**, **UPI**, **Credit / Pay Later** and **Custom**. Custom opens a name field (for example “Credit Card” or “Bank transfer”), records the bill as paid, and saves the name for later use.

Taxes are optional. The first tax has an editable name (GST, VAT, Sales Tax and so on), a rate and quick rates. A second optional tax has its own name and rate. The tax number and its label (GSTIN, VATIN, TIN) are hidden unless the shopkeeper enables them. Each active tax appears on its own line at checkout and on the receipt.
- Cash: amount received, change to return, Confirm Payment.
- UPI: configured UPI ID, **Show Payment QR** button (never shown automatically), QR screen, manual confirmation. Confirmation is labelled as made by the shopkeeper, never bank-verified.
- Credit: total, amount paid, outstanding, **Record Credit Bill**, partial payment, later settlement and payment history.
- Customer: only optional **name** and **WhatsApp number**, with +91 suggested. No separate phone field. When both are empty, the customer block is hidden on the receipt. No N/A, Unknown or Walk-in Customer placeholders.

## 10. Receipts

- Professional white document, never dark: store name, optional logo, address, unique bill number, date, time, optional customer, item table, quantity, unit rate, amount, subtotal, discount, final total, payment method, payment status, amount paid, outstanding balance and optional footer.
- Templates: **Modern**, **Minimal**, **Thermal**, each visually distinct.
- Paper: **A4**, **A5**, **58 mm**, **80 mm**. The preview reflects the template and paper size.
- Status stamps: PAID green, UNPAID amber, PARTIALLY PAID blue, PENDING amber, REFUNDED purple, CANCELLED muted red/grey, FAILED red. Text and a visual indicator.
- Logo and signature are optional and independent. Logo: upload, crop, preview, replace, remove, enable/disable. Signature: upload, finger-drawing canvas with Undo/Clear/Save, preview, remove, enable/disable, optional paid-receipts-only.
- The signature appears directly under the payment-status stamp, including PAID. Unused branding areas are hidden.
- Receipt actions stay separate: **Save PDF**, **Share PDF**, **WhatsApp**, **Print**, optional **Share Text**. Each has its own interface. Native PDF, sharing and printing are production work.

## 11. History and archive

- History: full-width search, three-dot menu, date groups, bill number, customer name when available, time, payment method, status, total, outstanding amount, sorting, filters, multiple selection and empty state.
- Three-dot menu: Import History, Export History, Sort, Select Multiple, Quick Guide.
- Export formats: JSON, CSV, XLSX, PDF report, ZIP with individual PDF receipts. Import formats: JSON, CSV, XLSX. Import has preview, column mapping, duplicate warnings, confirmation and result.
- Swipe a bill left to reveal **Archive**. The bill moves only after the Archive button is tapped. An accessible row menu offers the same action. Undo is offered. A first-use hint demonstrates the gesture.
- Archived Bills lives at Settings → Data & Storage → Archived Bills. Swiping reveals **Unarchive** and **Delete**. Delete needs confirmation. Unsettled bills show an extra warning and require acknowledgement. Archived bills remain in financial statistics.

## 12. Statistics

- No Settings gear.
- Show gross sales, net sales, discounts, amount collected, outstanding credit, refunds, number of bills, average bill, payment-method breakdown, sales over time, best-selling products, best-selling categories, and profit only when cost data exists.
- Ranges: Today, Yesterday, This Week, This Month, Custom Range. Charts are readable. Empty state exists. Demonstration data is clearly marked.

## 13. Scanner

- Camera preview region, scanning frame, light scan animation, torch, continuous scanning, manual barcode entry, permission UI, camera-unavailable state and retry.
- Known barcode: product feedback and add to bill.
- Unknown barcode: Create New Product, Link Existing Product, Cancel.
- Measured product after a scan: quantity sheet.
- Scanner interfaces exist for billing and for assigning a barcode in the editor.
- Camera scanning is simulated in this prototype. Native Android uses CameraX / ML Kit offline.

## 14. Settings

No crowded single screen. Sections: Store & Branding, Appearance, Billing Preferences, Barcode & Scanner, Payments, Receipt & Printing, Language, Data & Storage, Backup & Restore, Tutorials, About URbill, Check for Update. Each opens a subpage or grouped rows.

- Store & Branding: name, address, logo, signature, receipt footer, branding preview.
- Language: English, Malayalam, Hindi. Layout must survive longer translated labels.
- Backup & Restore: create, save, restore, details, local file, cloud provider, restore preview, Merge or Replace, duplicate warnings, confirmation, success and failure.
- Product import/export and templates exist separately.

## 15. Developer branding and announcements

- Preserve both GitHub links:
  - Developer: https://github.com/itzSNSR
  - Project: https://github.com/itzSNSR/URbill
- About URbill shows: URbill by SNSR, Developer: SNSR, Installed Version: 1.0 and both links.
- Notification bell at top right of Settings. Unread announcements show a count on the bell and a red dot on the Billing and Items Settings gears.
- Announcement card: title, message, developer name, date, type, priority. **Got it** acknowledges. Update announcements offer **View Update**. An **X** button clears an unwanted announcement. Cleared announcements leave the list and the unread count. Offer Undo after clearing.
- Empty, offline and loading states exist. Billing is never interrupted by popups.

## 16. Updates

- **Check for Update** stays clearly accessible in Settings and About.
- Source: https://github.com/itzSNSR/URbill/releases
- States: ready, checking, up to date, update available, network unavailable, check failed, download confirmation, download progress, download failed, ready to install, invalid/incompatible update.
- Available update shows installed version, available version, release notes, APK size and a Download action.
- Updates are user-controlled. No automatic or forced update.

## 17. Prototype rules

- Every listed screen is reachable and interactive with local UI state.
- Shared components only, no contradictory local styles.
- Existing useful features are preserved: GitHub links, Check for Update, barcode options, categories, pricing, receipt actions and store settings.
- Simulated behaviour is labelled as simulated. Mock data never claims to be a working external integration.
- Documentation files: `UI_REQUIREMENTS.md`, `UI_IMPLEMENTATION_STATUS.md`, `ANDROID_HANDOFF.md`, `UI_TEST_CHECKLIST.md`.
