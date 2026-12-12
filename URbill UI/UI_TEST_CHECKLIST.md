# URbill UI — Manual Test Checklist

Use this checklist to review the interactive prototype before native Android work starts.

## 0. Run the prototype

```bash
cd "D:\Projects\URbill\URbill UI"
npm run dev
```

Open the printed local URL (default http://localhost:5173) and choose **PAGE 15 · Interactive Prototype** from the page list, or open `http://localhost:5173/#15`.

Dependencies are already installed. If they are missing:

```bash
npx --yes pnpm@10 install
```

Production check:

```bash
./node_modules/.bin/tsc --noEmit
npx vite build
```

## 1. Shell, navigation and themes

- [ ] Phone frame shows a clean 393 × 852 Android layout with scrollable content.
- [ ] Dark is active on first load (after clearing site data).
- [ ] Theme buttons Light / Dark / System work. AMOLED shows true black.
- [ ] Theme survives a page reload.
- [ ] Light theme text has adequate contrast; no washed-out labels.
- [ ] Bottom navigation shows exactly four equal items with barcode OFF: Billing, Items, History, Statistics.
- [ ] No central gap, scanner or duplicate floating button when barcode is OFF.
- [ ] Settings gear appears on Billing and Items only. It is absent on History and Statistics.
- [ ] Bottom sheets slide from the bottom; dialogs centre; back closes dialog first, then sheet, then page.
- [ ] Snackbars are readable in both themes and do not cover the bottom bar permanently.
- [ ] All text wraps without clipping at 360 px width and with 130% font scale.

## 2. Onboarding

- [ ] Splash shows URbill and URbill by SNSR.
- [ ] Welcome shows Create Store, Restore Backup and the offline billing explanation.
- [ ] Create Store asks for store name (required), address, phone and GSTIN and does not require branding.
- [ ] Store logo picker can choose a logo or skip.
- [ ] Restore Backup lists a local file and a cloud provider option.
- [ ] Restore confirmation offers Merge and Replace, duplicate warning and a warning about replacing data.
- [ ] After setup the Billing screen opens with the new store name.
- [ ] Samples screen lists Chicken ₹160/kg, Milk ₹28, Tomato ₹40/kg, Fish ₹180/kg, Bread ₹40, Egg ₹7.
- [ ] Explore Demo opens Billing and starts the first tutorial.
- [ ] Start Real Billing keeps or clears samples according to the Keep sample products choice.
- [ ] Clear Sample Items asks for confirmation and removes only sample products.
- [ ] Demo bills show a visible Demo label; real bills do not.

## 3. Billing catalogue

- [ ] Product cards use the full pastel colour, not only the image.
- [ ] Each card shows visual, name, unit price, selling unit, quantity and separate Minus / Plus.
- [ ] Quantities are not glued to the price text.
- [ ] Weighted cards show 500 g, 1 kg, 2 kg, 250 ml style values.
- [ ] Plus increases quantity. Minus decreases by a sensible step without removing the line.
- [ ] Quantity that reaches zero removes the line and shows Undo.
- [ ] Undo restores the line and quantity.
- [ ] Tapping the quantity number opens the exact quantity editor.
- [ ] Tapping a measured product's quantity opens the quantity sheet on first selection.
- [ ] Quick quantity chips and rate editing work.
- [ ] Switching List / Grid preserves the cart, quantities and selected category.
- [ ] The chosen layout survives a reload.
- [ ] Grid shows two columns and the same controls as List.
- [ ] Search filters products live and handles no results.
- [ ] The demo catalogue marker is visible in sample mode and does not repeat on every card.
- [ ] The current-bill panel shows item count, total and View Bill and updates immediately.
- [ ] View Bill opens the cart without clearing it.
- [ ] All category pills filter correctly; All shows every active product.

## 4. Categories

- [ ] Category create works and the new category appears.
- [ ] Category long-press opens the management menu; the visible Manage categories action opens the same menu.
- [ ] Rename, reorder and set default work.
- [ ] All does not show an Add Existing Item tile.
- [ ] A custom category shows Add Existing Item at the end.
- [ ] Add Existing Item adds a product and Remove membership removes it.
- [ ] Deleting a category keeps its products.
- [ ] Products can belong to more than one category.
- [ ] The default category is marked.

## 5. Items and product editor

- [ ] Items screen shows search, category filters, count, images, prices, units and Add Item.
- [ ] The labelled + Add Item sits beside search even when barcode billing is OFF.
- [ ] Both Add Item entry points open the same editor.
- [ ] Selling units are grouped under Item, Weight, Volume, Length, Time and Custom.
- [ ] Each group exposes exactly the required units; Custom accepts a user-defined unit.
- [ ] The price label changes to Price per kg / per hour / per piece etc.
- [ ] Special Pricing is OFF by default.
- [ ] Enabling Special Pricing reveals Add Rule, and rules can be edited and removed.
- [ ] Disabling Special Pricing hides the rule editor.
- [ ] Emoji suggestions follow the product name.
- [ ] Selecting an emoji or image and colour updates the card preview immediately.
- [ ] Gallery has a simulated selection flow; crop has zoom and Apply.
- [ ] Image URL accepts a URL and shows it in the preview.
- [ ] Online image search shows search field, loading, mock results, preview, source and Select Image.
- [ ] Online image search shows no-results, network-error and Retry states.
- [ ] Remove image restores the emoji visual.
- [ ] Save adds or updates the product in Billing and Items.
- [ ] Duplicate creates a copy with no barcodes.
- [ ] Archive hides the item from active Billing and appears under Archived.
- [ ] Unarchive restores it.
- [ ] Delete requires confirmation and does not remove historical bills.
- [ ] The row three-dot menu exposes Edit, Duplicate, Barcodes, Archive and Delete.

## 6. Cart

- [ ] Cart rows are compact and show image, name, quantity, rate, line total, Plus/Minus, Edit Price and Remove.
- [ ] Add More Items returns to Billing with the cart intact.
- [ ] Remove All asks for confirmation.
- [ ] Subtotal, discount and final payable are separate and accurate.
- [ ] Discount is OFF for a new bill.
- [ ] Percentage discount and manual ₹ discount both work.
- [ ] Presets apply correctly.
- [ ] Invalid discount values show a validation message.
- [ ] Custom Price toggle opens the information example (Chicken ₹160/kg, 2 kg = ₹320, override ₹240).
- [ ] Custom total changes only the current line and not the catalog price.
- [ ] Turning Custom Price off restores the calculated total.
- [ ] Changing quantity while a custom total is active asks Keep Custom Total or Recalculate Price.
- [ ] Both choices produce the expected totals.

## 7. Checkout and payments

- [ ] Customer section has only name and WhatsApp number, with +91 suggested.
- [ ] Neither field is required.
- [ ] Cash shows amount received, change and Confirm Payment; validation blocks insufficient cash.
- [ ] UPI does not show a QR automatically.
- [ ] Show Payment QR opens the QR screen.
- [ ] Manual confirmation is labelled as shopkeeper confirmation, not bank verification.
- [ ] Credit shows total, amount paid and outstanding.
- [ ] Partial payment is accepted and produces Partially paid.
- [ ] Record Credit Bill completes the bill.
- [ ] Custom payment card sits with Cash, UPI and Credit.
- [ ] A custom name such as “Credit Card” can be typed.
- [ ] The Record button stays disabled until the custom name is filled.
- [ ] Recording a custom payment completes the bill as paid.
- [ ] The custom name is saved and shown for reuse at checkout.
- [ ] The custom name appears on the bill, History row, receipt and saved payment list.
- [ ] A saved custom method can be removed in Settings → Payments.
- [ ] Customer fields appear on the receipt only when supplied.
- [ ] Empty customer fields produce no N/A, Unknown or Walk-in Customer text.

## 8. Receipts

- [ ] Receipt is a white document in Light, Dark and AMOLED themes.
- [ ] Modern, Minimal and Thermal look clearly different.
- [ ] A4, A5, 58 mm and 80 mm change the page width and layout.
- [ ] Receipt includes store, address, unique number, date, time, item table, totals, payment method and status.
- [ ] Discount and outstanding appear only when relevant.
- [ ] Customer block appears only when a name or number exists.
- [ ] Optional store logo toggles correctly; unused logo space collapses.
- [ ] Status stamps exist for Paid, Unpaid, Partially Paid, Pending, Refunded, Cancelled, Failed and use the required colours.
- [ ] Signature appears directly under the status stamp, especially under PAID.
- [ ] Signature can be enabled independently and restricted to paid receipts.
- [ ] Signature screen supports finger drawing, Undo, Clear, Save, preview and remove.
- [ ] Save PDF, Share PDF, WhatsApp, Print and Share Text are separate actions.
- [ ] Each action opens its own interface and clearly says it is simulated.
- [ ] No screen claims a real file, print, WhatsApp message or payment was produced.

## 9. History

- [ ] History has a full-width search and no Settings gear.
- [ ] Three-dot menu contains Import History, Export History, Sort, Select Multiple and Quick Guide.
- [ ] Bills group by date and show bill number, customer, time, method, status, total and outstanding.
- [ ] Filters work and can be cleared.
- [ ] Sorting changes the order.
- [ ] Select Multiple allows several bills and shows a selection bar.
- [ ] Empty search results show an empty state.
- [ ] Swiping left reveals Archive without archiving automatically.
- [ ] Tapping Archive moves the bill and shows Undo.
- [ ] The bill row menu offers the same Archive action for accessibility.
- [ ] First-use hint demonstrates the swipe.
- [ ] Archived Bills is reachable at Settings → Data & Storage → Archived Bills.
- [ ] Swiping an archived bill reveals Unarchive and Delete without executing.
- [ ] Delete asks for confirmation.
- [ ] Deleting an unsettled bill shows the extra warning and requires acknowledgement.
- [ ] Archived bills still count in Statistics.
- [ ] Historical bill detail opens the white receipt.
- [ ] Settlement records partial and full payments and updates the status.

## 10. Import and export

- [ ] Export offers JSON, CSV, XLSX, PDF report and ZIP of PDF receipts.
- [ ] Export allows a range and archived inclusion.
- [ ] Export shows progress and a result.
- [ ] Import offers JSON, CSV and XLSX.
- [ ] Import shows file selection, preview, column mapping, duplicate warning and confirmation.
- [ ] Import shows progress and success/failure.
- [ ] Cancel is available at each step.

## 11. Statistics

- [ ] Statistics has no Settings gear.
- [ ] Ranges Today, Yesterday, This Week, This Month and Custom work.
- [ ] Gross, net, discounts, collected, outstanding, refunds, count and average are present.
- [ ] Payment breakdown and sales chart render.
- [ ] Best products and categories render.
- [ ] Profit appears only when cost data exists.
- [ ] Demonstration data is clearly marked.
- [ ] Empty data shows an empty state.

## 12. Scanner

- [ ] Barcode billing is OFF by default.
- [ ] Turning it ON in Settings adds the raised central button.
- [ ] On Billing, History and Statistics the centre button shows a scanner.
- [ ] On Items the centre button becomes Plus and opens Add Item.
- [ ] The icon transition animates.
- [ ] Scanner shows camera preview, frame, animation, torch, continuous toggle and manual entry.
- [ ] Camera permission, denied and unavailable states are present, with Retry.
- [ ] A known barcode adds the correct product and shows feedback.
- [ ] An unknown barcode offers Create New Product, Link Existing Product and Cancel.
- [ ] A measured product shows the quantity sheet after scanning.
- [ ] Barcode assignment from the editor opens the same scanner.
- [ ] The interface states that scanning is simulated.

## 13. Settings

- [ ] Settings is grouped, not one crowded page.
- [ ] Store & Branding opens name, address, logo, signature, footer and branding preview.
- [ ] Tax number has a label field and a Show on receipts toggle. It is hidden by default.
- [ ] Billing preferences has an optional first tax with an editable name and rate.
- [ ] An optional second tax can be enabled with its own name and rate.
- [ ] Both tax lines appear separately at checkout and on the receipt.
- [ ] Turning a tax off removes its line.
- [ ] Appearance offers Light, Dark, System, AMOLED and accents.
- [ ] Billing Preferences and Payments work.
- [ ] Barcode & Scanner has the master toggle and preferences.
- [ ] Receipt & Printing offers default template, paper and previews.
- [ ] Language offers English, Malayalam and Hindi and the layout survives switching.
- [ ] Data & Storage opens product import/export, Archived Bills and storage actions.
- [ ] Backup & Restore offers create, save, restore, provider, preview, merge/replace and result states.
- [ ] Tutorials lists all eight tutorials and Replay works.
- [ ] About URbill shows URbill by SNSR, Developer SNSR, Installed Version 1.0 and both GitHub links.
- [ ] Both GitHub links open the correct profiles.
- [ ] Check for Update is present and accessible from Settings and About.
- [ ] Update states include ready, checking, up to date, available, offline, failed, download confirmation, progress, download failure, ready to install and invalid update.
- [ ] Available update shows installed version, available version, release notes, APK size and Download.
- [ ] Updates are user-controlled; no forced or automatic update appears.

## 14. Announcements and tutorials

- [ ] Settings bell appears at top right.
- [ ] Unread count shows on the bell.
- [ ] Red dots appear on both Billing and Items Settings gears while announcements are unread.
- [ ] Announcement cards show title, message, SNSR, date, type and priority.
- [ ] Got it marks one read and clears its unread indicator.
- [ ] Each announcement card shows an X button at the top right.
- [ ] X clears the card from the list.
- [ ] Clearing a card lowers the bell count and removes the gear red dots when the count reaches zero.
- [ ] Undo restores the cleared card.
- [ ] Clearing all cards shows the empty state.
- [ ] Empty state says no announcements and has no unnecessary Show all action.
- [ ] Mark all read clears all red dots.
- [ ] View Update opens the update screen.
- [ ] Loading, empty and offline states are reachable and readable.
- [ ] No popup interrupts billing.
- [ ] Tutorials demonstrate quantity, List/Grid, exact quantity, custom price, categories, scanning, archive reveal and unarchive.
- [ ] Every tutorial has Skip, Got it and progress dots.
- [ ] Tutorials can be replayed from Settings.

## 15. Final checks

- [ ] Every route in the Jump to any screen list opens without a blank screen or console error.
- [ ] No dead buttons on Billing, Items, Cart, Checkout, Receipt, History, Statistics or Settings.
- [ ] All sheets and dialogs close with the close icon, scrim, Cancel and Android back.
- [ ] No horizontal overflow at 360 px width.
- [ ] No text overlaps, clipped bold totals or inaccessible fixed footers.
- [ ] Light, Dark and AMOLED were each viewed.
- [ ] TypeScript check passes: `./node_modules/.bin/tsc --noEmit`.
- [ ] Production build passes: `npx vite build`.
- [ ] The prototype never claims real payment verification, camera scanning, PDF sharing, printing or update installation.
