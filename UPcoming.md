# Upcoming — URbill Extended

> Your Business. Your Bill. Your Data. Your Choice.

URbill Extended is a planned desktop POS and business management edition for restaurants, supermarkets and retail businesses. These features are roadmap proposals, not currently available functionality or guaranteed release commitments.

## Restaurant POS
- Table and dine-in management, takeaway and delivery orders.
- Kitchen order tickets (KOT), kitchen display system and order status tracking.
- Customizable menus, modifiers, combos and split bills.
- QR menus and customer self-ordering from their own phones.
- Staff approval of incoming orders and manual payment verification.

## Supermarket and retail POS
- Fast barcode billing, product search and keyboard shortcuts.
- Support for compatible barcode scanners, receipt printers and cash drawers.
- Inventory, suppliers, purchase orders, low-stock alerts, batches and expiry tracking.
- Weighted products, custom units, discounts, taxes, returns and refunds.
- Multiple checkout counters, staff permissions and sales reports.

## QR ordering
- Unique QR codes for tables, outlets and storefronts.
- Mobile-friendly ordering without mandatory customer app installation.
- Live menu availability, cart, order confirmation and status updates.
- Local-network ordering where practical; optional internet hosting for remote access.
- Optional UPI QR payments with manual verification or supported payment-provider integration.

## Billu AI — Bring Your Own API (BYOK)
Users can optionally purchase or obtain their own AI API access and connect it directly to URbill Extended. AI is not required for core billing.

Planned provider support includes OpenAI, Google Gemini, Anthropic, compatible custom endpoints and optional local models.

Potential AI features:
- Natural-language sales and inventory reports.
- Stock replenishment suggestions and demand forecasting assistance.
- Menu and product description assistance.
- Business insights and multilingual assistance.

API credentials should be stored securely using operating-system credential storage or a secured backend, never exposed to customer-facing QR pages or logs. Users control provider selection, spending limits and what data is shared. AI-generated financial or inventory actions require human approval. Provider charges and limits apply independently of URbill.

## Open integration API
- Documented, versioned APIs for products, inventory, orders, billing and reports.
- Optional integrations with accounting systems, e-commerce, kitchen displays and third-party tools.
- Scoped API keys, role-based access, rate limits, audit logs and revocable credentials.
- Optional authenticated webhooks for order and inventory events.
- No public exposure of internal POS data by default.

## Desktop and multi-outlet architecture
- Windows-first desktop edition; other platforms subject to feasibility.
- Offline-first billing with local storage, backup and recovery.
- Optional local server or self-hosted synchronization for multiple counters and outlets.
- User-owned domains and hosting for QR ordering and remote management.
- Conflict-aware synchronization, outlet-level permissions and consolidated reporting.
- Data export and import in documented formats; no mandatory cloud account for core offline billing.

## User-owned domains and multi-store connectivity
- Connect multiple stores, restaurants, warehouses and checkout counters through a user-owned domain and self-hosted server.
- Optional outlet subdomains, centralized dashboard, outlet-specific permissions and consolidated reporting.
- LAN mode for local counters, mobile devices, kitchen displays and QR orders without internet access.
- WAN mode for authenticated remote access and synchronization across geographically separated outlets using HTTPS or a secure VPN.
- Continue local billing during network outages; queue changes and synchronize when connectivity returns, with conflict handling and duplicate prevention.
- No mandatory URbill-hosted server or domain subscription. Hosting and domain costs are the user's responsibility.

## Billu AI — Mobile and PC
- Planned shared Billu AI experience across Android and desktop, with optional LAN/WAN connectivity to the user's own backend.
- Offline-friendly Billu Lite for local stock alerts, sales summaries and rule-based suggestions; optional on-device models where hardware permits.
- Online AI mode using user-owned API keys, custom compatible endpoints or a self-hosted model server.
- Optional cross-device conversation and preference synchronization under user control.
- Clearly indicate offline and online modes; never silently send business data to external AI providers.

## Smart notifications and push alerts
- Local notifications for low stock, expiry, pending orders, backup reminders and synchronization failures, including when offline where supported.
- Optional remote push notifications for new QR orders, kitchen updates, outlet activity and important business alerts on mobile and PC.
- Configurable notification categories, per-outlet subscriptions, quiet hours and staff permissions.
- Optional user-hosted notification backend; platform push delivery may require internet connectivity and external platform services.
- Queue missed events and reconcile them after reconnection; avoid sensitive invoice or customer details in lock-screen notifications by default.

## GST-ready offline reporting and JSON export (India)
- Maintain GSTIN, HSN/SAC, tax rates, place of supply, CGST/SGST/IGST and relevant invoice and credit-note records locally.
- Generate GST summaries and planned GSTR-1 JSON exports compatible with the applicable GST Portal schema, subject to validation and schema updates.
- Provide offline validation, error reports and exportable records for review by the business owner or accountant.
- Users manually upload supported JSON files through the GST Portal or its applicable offline utility and complete filing themselves.
- No mandatory government API integration, GST Portal credentials, automatic filing or direct government connection in the offline-first edition.
- Where e-invoicing or e-way bills are legally required, users must complete those processes through appropriate authorized channels; local exports alone do not establish compliance.

## Community-driven international tax support
- Invite open-source developers worldwide to contribute country-specific and regional tax modules, including VAT, GST, sales tax and other applicable systems.
- Plan a modular tax engine with documented extension interfaces, configurable rates, exemptions, rounding, tax-inclusive and tax-exclusive pricing, and jurisdiction-specific invoice requirements.
- Allow businesses to select their jurisdiction and enable relevant tax modules on mobile and desktop, with offline calculations and optional locally imported rule updates.
- Encourage contributors to provide official references, effective dates, test cases, translations and sample invoices for each jurisdiction.
- Review community contributions for correctness, security and compatibility before inclusion; clearly identify experimental or unverified modules.
- Explore jurisdiction-specific offline reporting and export formats where feasible. Direct government integration and automatic filing are not part of the offline-first plan.
- Tax rules change over time; version modules and document limitations. Businesses remain responsible for verifying applicable requirements with qualified local professionals.
- Publish contribution guidance and invite community maintainers to help keep regional modules up to date. No claim of worldwide tax compliance or guaranteed support for every country.

## Extended printer and POS peripheral support
- Explore 58 mm and 80 mm thermal receipt printers, ESC/POS-compatible devices, A4 invoice printers, label and barcode printers, and kitchen ticket printers.
- Support USB, Bluetooth, LAN/Ethernet and Wi-Fi printing where device drivers and platform capabilities permit.
- Configurable receipt layouts, logos, QR codes, multilingual text, paper widths and automatic cutting on compatible printers.
- Route kitchen tickets to designated printers; support multiple checkout counters, print queues, retries and controlled reprints.
- Explore cash drawers, customer-facing displays, barcode scanners and compatible weighing scales. Maintain a tested compatibility list rather than promising universal support.

## Experimental URbill billing device and open-source hardware
A dedicated, affordable URbill POS terminal is a long-term research proposal, not a confirmed product or manufacturing commitment.

- Explore a modular billing terminal using readily available single-board computers or mini PCs, touchscreen displays and replaceable peripherals.
- Investigate integrated or external thermal printers, barcode scanners, customer displays, Ethernet/Wi-Fi and optional backup power.
- Run URbill locally with offline-first billing, optional LAN/WAN synchronization and user-owned hosting; no mandatory proprietary cloud service.
- Prototype using off-the-shelf components before considering custom electronics or enclosures.
- Subject to feasibility and third-party rights, publish original schematics, PCB design files, enclosure CAD/STL files, firmware source, bill of materials, assembly instructions and repair documentation.
- Evaluate an appropriate open hardware license (such as CERN-OHL) and separate software/firmware licenses before publication.
- Prioritize repairability, replaceable components, accessible parts and community-built compatible devices.
- Validate electrical and thermal safety, reliability, printer compatibility, applicable certifications and manufacturing costs before any commercial deployment.
- No confirmed launch date, price, hardware specifications or guarantee of production. Users may continue using their existing compatible phones, PCs and peripherals.

## Proposed development phases
1. Desktop POS foundation, offline billing and inventory.
2. Restaurant workflows, kitchen tickets and hardware integrations.
3. QR ordering and optional self-hosted services.
4. Multi-counter and multi-outlet synchronization, integration APIs.
5. Mobile and PC Billu AI, offline assistance and optional user-owned APIs.
6. Smart notifications, user-owned domain connectivity and LAN/WAN resilience.
7. GST JSON export validation, security testing and pilot deployments.
8. Expanded printer and peripheral compatibility testing.
9. Community tax-module architecture, contribution guidelines and regional validation.
10. Optional open-hardware feasibility study and prototype, subject to resources and safety validation.

## Project principles
- Keep core billing independent of paid AI services.
- Preserve user ownership of business data and freedom of provider choice.
- Avoid mandatory URbill subscriptions for core functionality.
- Clearly disclose optional third-party API, hosting and payment-service costs.
- Prioritize reliability, accessibility, privacy and security.
- Validate applicable tax, payment and invoicing requirements before production deployment.

URbill Extended is a proposed expansion of URbill, not a replacement for the existing Android edition. The roadmap may evolve with community feedback and technical feasibility.
