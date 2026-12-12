# URbill v1.0 — Manual test plan

UI testing build. The build agent compiled the app and built the APK. It did not open the app on a phone or emulator. Run this list on your own phone.

## Install

1. Copy `URbill_v1.0_UI_Testing.apk` to the phone.
2. Allow install from this source when Android asks.
3. Open URbill. Check the splash, then the welcome screen.
4. Check Android Settings, Apps, URbill: version `1.0`, package `com.snsr.urbill`.

## First run

1. Welcome, Next, store name and address.
2. Choose sample data.
3. Check that Billing opens with four equal tabs and no scanner button.
4. Check that the theme is dark by default.

## Billing

1. Add a piece item with plus. Check the total.
2. Add a kg item with plus. Check 250 g steps and the printed quantity.
3. Open the quantity sheet. Type an exact quantity. Try g and kg.
4. Set a custom rate. Check that only this line changes.
5. Set a custom total. Check the line total.
6. Switch list and grid. Check that the cart and the category stay.
7. Create, rename, reorder and delete a category. Check that products are kept.
8. Add a discount in percent and in rupees. Check the total.
9. Add a customer name and phone.
10. Clear the bill and use Undo.

## Checkout

1. Cash: type the amount received. Check change.
2. UPI: open the QR screen, confirm payment. Check the receipt.
3. Credit: part payment. Check PARTIALLY PAID.
4. Custom method: add a name, pay with it.
5. Check that the bill number follows the prefix.

## Receipt

1. Open the receipt. Check that the page is white in dark theme.
2. Switch Modern, Minimal and Thermal.
3. Switch A4, A5, 58 mm and 80 mm.
4. Check logo, tax number, signature and footer blocks.
5. Open the share sheet. Check that each option says it is simulated.

## History

1. Open the new bill. Check items and totals.
2. Search by bill number and customer.
3. Filter by status and sort by date and amount.
4. Swipe a bill, tap Archive, then Undo.
5. Open Archived bills and unarchive.
6. Mark an unpaid bill as paid. Cancel another bill.

## Items

1. Add an item with a name, price, unit and colour.
2. Add special prices for 2 and 5 pieces.
3. Add a barcode. Try a duplicate barcode.
4. Delete an item and confirm. Archive an item and restore it.
5. Open the simulated image search and gallery.

## Settings

1. Change theme to light, dark, system and AMOLED. Check the receipt stays white.
2. Change the accent colour.
3. Turn Barcode billing on. Check the raised scanner and all four tabs.
4. Scan with the simulated camera. Check known and unknown codes.
5. Turn Barcode billing off. Check that saved barcodes stay.
6. Open Payments, add a custom method. Check it in checkout.
7. Open Printer, send a test page. Check the simulated notice.
8. Change language. Check the bottom tab labels.
9. Open About. Check the two GitHub links and the version.
10. Open Check for update. Check the versionCode explanation and the simulated download.
11. Run Backup and Restore. Check the simulated notice.

## Tutorials and announcements

1. Start a tutorial. Step forward, then Done.
2. Check the progress count in Settings.
3. Reset tutorial progress.
4. Open announcements, mark one read and clear one with Undo.

## Stability

1. Turn the phone to landscape and back.
2. Send the app to the background and open it again. Check that the cart and bills are still there.
3. Force stop the app and open it again. Check saved data.
4. Use Android back from a dialog, a sheet, a settings page, a screen and a tab.
