# URbill v1.2 — Manual UI test plan

UI testing build. The build agent compiled the app and built the APK. It did **not** open the app on a phone or emulator. Run this list on your own phone.

APK: `Builds/URbill_v1.2_UI_Testing.apk`
Package: `com.snsr.urbill` · versionName `1.2` · versionCode `3`

## Install

**Signing warning.** The v1.2 APK is signed with the debug key on this computer
(`3aaf2b80…04ed`). The installed v1.0 APK uses a different debug key (`5d4d5e62…f787`),
and that private key is not available here. Android will refuse to install v1.2 over v1.0.
Choose one:

- Supply the original debug keystore so the APK can be re-signed, or
- Uninstall v1.0 first. This deletes local app data. The build agent did not do this.

1. After the install problem is solved, open URbill. Check the intro: logo reveal, wordmark, "by SNSR", progress line.
3. Switch the phone to dark theme, open the app again, and check that the intro is still readable.
4. Check the launcher icon and the splash icon: green receipt with a U inside.
5. Android Settings → Apps → URbill: version `1.2`, versionCode `3`.
6. Check the About page: version 1.2, build 3.

## First run

1. Welcome → Next → store name and address.
2. Choose the sample catalogue.
3. Billing opens in **Grid** layout, **Light** theme, four equal tabs, no scanner button.
4. Scroll products. Cards must stop above the bottom navigation, never behind it.
5. Check the demo strip at the bottom: **Clear Demo & Start Fresh**.

## Design system

1. Check every tab: title size, spacing, card corners, icon alignment, price alignment.
2. Check that prices use even figures and do not jump when quantity changes.
3. Press buttons and tabs: small press animation, animated tab colour and switch thumb.
4. Set Android font size to Large. Check that text does not clip in cards, rows, sheets or the bottom bar.

## Billing

1. Add a piece item with plus. Check the total.
2. Add a kg item. Check the 250 g step and the quantity sheet.
3. Type an exact quantity, switch g and kg, set a custom rate and a custom total.
4. Switch Grid and List. Check that the cart, category and quantities stay.
5. Close and reopen the app. The chosen layout must stay.
6. Long product name: two lines in Grid, one line with ellipsis in List, no height jump.
7. Create, rename, reorder and delete a category. Products must stay.
8. Add a discount. Check the total and the "Change discount" row.
9. Clear the bill and use Undo.

## Taxes and additional charges

1. Settings → Billing → Taxes & additional charges. It starts empty.
2. Add **GST** as a tax, percentage, 5%. Add **Packing** as an additional charge, fixed, ₹20.
3. Add **Service** as an additional charge, manual.
4. Return to the bill. All three lines appear in the cart totals.
5. Type a manual amount. The total changes at once.
6. Uncheck one charge in Settings. New bills must not show it.
7. Complete a bill, open the receipt, then change the GST rate in Settings. The old receipt must keep 5%.
8. Start a new bill. The manual amount must be empty again.
9. Settings → Billing preferences → Show tax registration. Add a name and your own number. Check the receipt, then hide it. The saved details must stay.

## Billing at zero stock

1. Items → edit a product → Track stock on. Set stock 0.
2. Go to Billing and add that product. It must add normally and the bill must complete.
3. Check the card badge: "Out of stock".
4. Save the bill, then open Items. Stock should now be below zero.
5. Cancel that bill from History. Stock must go back up.
6. Turn Track stock off. The saved stock value must stay when you turn it on again.

## Global demo action

1. With demo mode on, open Billing, Items, Cart, Checkout, History, Statistics, Settings, a subpage, Receipt and Scanner. The demo strip must be visible on each.
2. Add one real product and complete one bill (they are marked demo while sample mode is on, so instead: note the demo products).
3. Tap **Clear Demo & Start Fresh**, cancel once, then confirm.
4. Demo products, demo bills and demo statistics must disappear. Empty states appear.
5. The strip and the demo badges must be gone everywhere.
6. Restart the app. Demo data must not come back.

## Cart and checkout

1. Product rows: name, quantity, rate, line total aligned.
2. Edit quantity, edit price, remove a line.
3. Discount off by default on a new bill.
4. Customer name and WhatsApp number are optional.
5. Cash: amount received and change.
6. UPI: demo QR, "not bank verified" text, manual confirm.
7. Credit: part payment, PARTIALLY PAID stamp.
8. Custom payment name.
9. Completion screen and receipt.

## Receipt and signature

1. Receipt is white in Light, Dark, AMOLED and Follow system.
2. Modern, Minimal and Thermal templates; A4, A5, 58 mm, 80 mm.
3. Long bill: scroll the preview; no clipping.
4. Charges appear as separate lines with the saved names.
5. Settings → Store logo → Upload from gallery. Pick a picture. Check the preview, replace it.
6. Show logo on bill is off by default. Turn it on, check the receipt, turn it off. The logo must stay saved.
7. Signature: draw with a finger, check smoothing and round ends. Undo, redo, clear, save.
8. Draw a small signature in the corner. After saving, the empty space must be cropped.
9. Upload a signature picture. Check it on the receipt.
10. Show signature on receipt, then Paid receipts only.

## Scanner

1. Settings → Barcode & scanner → Barcode billing on. The centre scanner appears, no dark ring.
2. Open the scanner. There must be exactly **one** "Continuous scanning" control.
3. Toggle torch, sound and vibration. Close and reopen: the choices must stay.
4. Scan a demo code. With Continuous on, the scanner stays open.
5. Scan the same code again. Quantity must increase.
6. In the recent list, press minus to zero. The line leaves the bill.
7. Press "Undo last" after a scan. The correct product must lose one unit.
8. With Continuous off, one scan returns to Billing.
9. Scan an unknown code: Create product keeps the barcode; Link existing lists products and attaches the code.
10. Try to add the same barcode to a second product in Items. It must be refused.
11. Items → centre Plus → Scan barcode: the code must go into the product editor.

## History and statistics

1. Search, filter, sort, select, swipe.
2. A swipe alone must not archive. Tap Archive, then Undo.
3. Archived bills screen: unarchive and delete workflows.
4. Statistics: figures match your saved bills, not fixed numbers.
5. Payment split and best sellers look right.
6. With no bills in a range, an empty state appears.
7. Archived bills are included.

## Themes and language

1. Light (default), Dark, AMOLED, Follow system. Check contrast and product pastel colours.
2. Change accent colour.
3. Language: English, മലയാളം, हिन्दी, தமிழ், తెలుగు, العربية, Español, Français.
4. Check the bottom tabs in each language. Arabic moves the layout right to left.
5. Turn on airplane mode. Language switching must still work.
6. Check that product names, store name and bills are not translated.

## Navigation and back

1. Settings back arrow returns to the tab you came from. Cart, category and layout stay.
2. Settings subpage back returns to Settings home.
3. Android back from a dialog, sheet, search, subpage, screen and tab.
4. Open Settings from Billing, then from Items. Back must return to the right tab.
5. Keyboard open: fields stay visible, back closes the keyboard first.
6. Rotate the phone on Billing, Cart, Settings and Receipt.

## Notifications, about and update

1. Bell unread count, red dot on both gears, announcements screen.
2. Mark read, mark all read, clear with Undo.
3. Restart the app. Read and cleared states must stay.
4. Notification settings: all four switches work; refresh shows a local (simulated) result.
5. About: new logo, version 1.2, versionCode 3, both GitHub links.
6. Check for update: simulated states, versionCode explanation, no auto install.

## Stability

1. Force stop and reopen. Bills, products, cart, settings, logo, signature and language must stay.
2. Turn on demo, clear it, restart.
3. Try a very long store name and product name.
4. Small phone (5.0–5.5 inch) and large font: no overlapping bottom bar, demo strip or cart bar.
