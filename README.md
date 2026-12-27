# URbill — Free Offline Billing & POS App for Android

**Your Business. Your Bill.**

[![Download APK](https://img.shields.io/badge/Download-Android%20APK-16865C?logo=android&logoColor=white)](https://github.com/itzSNSR/URbill/releases/latest)
[![Website](https://img.shields.io/badge/Official-Website-2563EB)](https://urbill.ai.studio/)
[![GitHub release](https://img.shields.io/github/v/release/itzSNSR/URbill)](https://github.com/itzSNSR/URbill/releases/latest)
[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](https://github.com/itzSNSR/URbill/releases/latest)
[![License: AGPL v3](https://img.shields.io/badge/License-AGPL_v3-blue.svg)](LICENSE)

**URbill by SNSR** is a free, offline-first point of sale (POS), retail billing and inventory management app for Android. Create professional PDF bills and receipts, scan product barcodes, manage stock, track sales and accept payments without depending on an always-online billing server.

Designed for small businesses, shop owners, independent sellers and retailers in India and around the world, URbill turns an Android phone into a portable billing counter.

**Free to use. No subscriptions. Source code available on GitHub.**

[Official website](https://urbill.ai.studio/) · [Download latest APK](https://github.com/itzSNSR/URbill/releases/latest) · [Report an issue](https://github.com/itzSNSR/URbill/issues)

## Download URbill APK for Android

Get the latest official release directly from GitHub.

- [Download URbill — latest release](https://github.com/itzSNSR/URbill/releases/latest)
- [Visit the official URbill website](https://urbill.ai.studio/)
- [Version history and release notes](CHANGELOG.md)

**Requirements:** Android 8.0 (Oreo, API 26) or newer.

1. Open the latest release and download the APK under Assets.
2. Open the downloaded APK and allow installation from that source if Android prompts you.
3. Enter your store details, add products and start billing.
4. Existing production users can check for updates in Settings → Check for Update. Back up business data before updating; older debug-signed testing builds require the [migration guide](MIGRATION_v1.5.md).

## Features

| Feature | What you can do |
| --- | --- |
| Offline POS billing | Create bills, calculate totals and manage your product catalog without a continuous internet connection. |
| PDF bill and receipt maker | Generate, preview, share and print receipts through Android's printing facilities. |
| Barcode scanner | Scan products with your phone camera, enter barcodes manually and add items to a bill. |
| Inventory and stock management | Track available stock, set low-stock thresholds and update quantities. Stock tracking is optional. |
| Custom units and pricing | Sell by piece, weight, volume or custom units; use flexible rates and quantities. |
| Product management | Organize categories, search products, add photos or icons, crop images and manage hidden products. |
| Discounts and additional charges | Apply discounts and configurable fixed, percentage or manual charges and taxes. |
| UPI QR payments | Show a payment QR with the bill amount and manually confirm the payment. |
| Sales analytics | Review sales totals, payment breakdowns and top-selling products using saved bills. |
| Bill history | Find, filter, archive and manage previous transactions. |
| Multiple currencies | Configure country and currency settings for your business. |
| Data backup and portability | Export and import supported data formats, create full backup ZIP files and restore records. |
| Store customization | Personalize receipts with store details, optional logo and signature. |
| Light and dark themes | Choose light, dark, AMOLED or system appearance. |

## Your business, your choice — customizable features

URbill is designed to adapt to each business, rather than force every business to use the same tools and workflows. Existing and upcoming non-essential features follow a user-choice-first approach.

- Enable, disable or customize optional features according to your business needs, wherever supported.
- Use only the tools you need, such as inventory tracking, barcode scanning, receipt customization, payment QR codes and additional charges.
- Planned advanced features, including Billu AI, QR ordering, multi-store connectivity, notifications, extended printer support and regional tax modules, will remain optional and configurable where practical.
- Choose your own compatible AI API provider, hosting and domain for planned integrations; these services may have independent costs.

Core billing and essential functionality are preserved. Optional features should not be required to use URbill for everyday offline billing. Customization availability varies by feature and release; upcoming capabilities are not yet part of the current Android release.

**Your Business. Your Bill. Your Data. Your Choice.**

## Upcoming — URbill Extended

The planned Windows-first PC edition will expand URbill into an offline-first business ecosystem:

- Restaurant and supermarket POS, kitchen orders and customer QR ordering.
- Multi-store connectivity via user-owned domains, self-hosted servers, LAN and WAN.
- Billu AI for mobile and PC, with offline-friendly assistance and optional user-owned AI APIs.
- Smart notifications, extended printer and POS peripheral support.
- Offline GST JSON exports and community-contributed international tax modules.
- Experimental open-source billing hardware, subject to feasibility.

These are proposed features, not current release capabilities. Non-essential features will remain optional and configurable where practical.

**[Explore the full upcoming roadmap](UPcoming.md)**

## A billing app for different businesses

URbill is designed as a flexible mobile billing solution for:

- **Grocery shops, kirana stores and supermarkets:** barcode billing, product categories and stock tracking.
- **Vegetable, fruit, meat and fish shops:** weight-based billing, custom quantities and flexible pricing.
- **Clothing, footwear and jewellery shops:** product photos, categories, personalized bills and variable prices.
- **Electronics, stationery and general stores:** product search, inventory records and PDF receipts.
- **Small cafés, home businesses, market stalls and service providers:** portable billing, configurable charges and sales history.

## Offline-first billing and data control

Core billing, product records, stock management and sales history are designed to work offline. URbill uses a local Room database for business records and DataStore for preferences, so routine checkout does not require a cloud billing account.

Internet access may be needed for optional online functions such as checking for updates, downloading announcements or sharing through internet-based services. Keep regular backups of your business records, particularly before reinstalling the app or changing devices.

## Receipt printing, PDF invoices and payments

URbill supports receipt layouts including modern, minimal and thermal-style templates, with A4, A5, 58 mm and 80 mm paper options. Export PDF bills, preview them inside the app or share them with customers using compatible apps such as WhatsApp.

Printing depends on the printer and Android print service available on your device. UPI payment confirmation is manual; generating a QR code does not automatically verify a successful transaction.

## Language and currency support

The interface includes resources for English, Malayalam, Hindi, Tamil, Telugu, Arabic, Spanish and French. Some messages remain in English, and receipt document text is currently English. Arabic supports right-to-left layout. Country and currency settings help adapt billing to different markets.

## Frequently asked questions

### Is URbill a free billing app for Android?

Yes. URbill is free to use and does not require a subscription for its core billing features. Download the official APK from [GitHub Releases](https://github.com/itzSNSR/URbill/releases/latest).

### Can I use URbill without internet?

Yes. Everyday POS billing, local inventory management and saved sales records are designed to work offline. Online sharing, updates and similar optional services may require internet access.

### Can I create bills with taxes or service charges?

Yes. URbill supports user-defined taxes and charges using fixed amounts, percentages or manual values. Businesses should verify local tax and invoice requirements independently; URbill does not claim certified GST or other statutory compliance.

### Can URbill scan barcodes and create PDF receipts?

Yes. It includes a camera-based barcode scanner and PDF receipt generation with multiple templates and paper sizes.

### Is URbill suitable for a small shop in India?

URbill is designed for small retail businesses including grocery stores, kirana shops and independent sellers. It supports INR, UPI QR payment presentation, stock tracking and flexible billing units.

### Can I use URbill on a computer?

The current public app is for Android. A desktop version is not part of the current Android release.

## Technology stack

| Technology | Purpose |
| --- | --- |
| Kotlin | Native Android development |
| Jetpack Compose and Material 3 | User interface |
| Room / SQLite | Local business records |
| Jetpack DataStore | App preferences |
| CameraX and ZXing | Barcode scanning |
| Android PDF and print APIs | Receipt generation and printing |
| WorkManager | Background announcement refresh |
| Gradle | Android build system |

Package name: `com.snsr.urbill`. Minimum SDK: 26. Target SDK: 35.

## Build from source

Install Android Studio with Android SDK 35 and a compatible JDK (the project documentation recommends JDK 21).

```bash
git clone https://github.com/itzSNSR/URbill.git
cd URbill
./gradlew :app:assembleDebug
```

On Windows, use:

```powershell
.\gradlew.bat :app:assembleDebug
```

Run unit tests with `./gradlew :app:testDebugUnitTest`. The debug app uses a separate package identity from the official production app. Build and test commands are shown above; release-specific information is available in the release notes.

## Feedback and contributions

Found a bug or have an idea for a better billing experience? Open a [GitHub issue](https://github.com/itzSNSR/URbill/issues) with your Android version, app version, reproduction steps and relevant screenshots. Remove customer and business-sensitive information before submitting reports.

If URbill is useful to you, consider starring the repository and sharing the official website with other small business owners.

## Source code and licensing

URbill is free and open-source software licensed under the **GNU Affero General Public License v3.0 (AGPL-3.0)**.

You are free to use, study, modify and redistribute URbill in accordance with the license terms.

Commercial use is permitted. Distributed modified versions and qualifying modified network services must provide corresponding source code as required by the license. Third-party dependencies retain their respective licenses.

- [Software License](LICENSE)
- [Copyright Notice](COPYRIGHT.md)
- [Trademark and Branding Policy](TRADEMARKS.md)
- [Third-Party Notices](NOTICE.md)
- [Contribution Guidelines](CONTRIBUTING.md)
- [Security Policy](SECURITY.md)
- [Privacy Policy](PRIVACY.md)

Copyright © 2026 Sabarinadh S R (SNSR).

**Free. Open Source. No Subscriptions.**

---

**URbill by SNSR** — Your Business. Your Bill.

Developed by [SNSR](https://github.com/itzSNSR).

[urbill.ai.studio](https://urbill.ai.studio/) · [GitHub Releases](https://github.com/itzSNSR/URbill/releases/latest)
