# URbill — Master development prompt for the next AI agent

> ## v1.2 UPDATE — READ THIS FIRST
>
> The owner reviewed v1.0 and approved a new UI direction. This block overrides every
> conflicting line later in this file.
>
> Now in the code as **v1.2 UI testing** (versionName `1.2`, versionCode `3`):
>
> - **Light theme is the default.** Dark, AMOLED and Follow system remain. The choice is saved.
> - **Grid is the default billing layout.** The app remembers the last List/Grid choice.
>   The Billing Layout row is removed from Settings and Appearance.
> - **Taxes are user-defined**, any number of them: fixed, percentage (on the subtotal after
>   discount) or manual per bill. There is no fixed "first tax" or "second tax". A bill keeps
>   its own charge snapshot. No tax or charge is on by default.
> - **Stock tracking is optional and off by default.** Stock never blocks a bill, may go negative,
>   and is deducted only when a bill is saved.
> - **Receipt logo is off by default.** Logo and signature are independent. The logo can be a real
>   uploaded picture (Photo Picker, centre-cropped into app storage) or an emoji.
> - **The app shell reserves a separate bottom bar row.** Scrolling products never pass behind it.
> - **Settings has a visible back arrow**, and every subpage returns to its parent.
> - **Inter is bundled** (SIL OFL). Semibold is reserved for headings and totals.
> - **The approved intro animation is native Compose** (receipt/U mark, wordmark, SNSR byline),
>   works in light and dark themes, and uses the same mark as the adaptive launcher icon.
> - **A global "Clear Demo & Start Fresh" strip** shows on every screen while demo mode is on.
>   It removes demo products and demo bills only, then leaves clean empty states.
> - **The scanner has one continuous switch**, torch/sound/vibration controls, recent scan rows
>   with plus/minus, undo of the last scan, and an unknown-barcode flow that keeps the code.
> - **Duplicate barcodes are blocked** (no "Add anyway").
> - **Statistics use saved bills**, not fixed demo totals. Archived bills are included.
>   Empty states appear when there are no bills. Profit is not invented.
> - **Translation resources** for English, Malayalam, Hindi, Tamil, Telugu, Arabic, Spanish and
>   French are in `res/values*` (332 strings each). Only the bottom navigation is wired to them;
>   the rest of the UI text is still hard-coded English.
> - Bill dates are real dates, bill numbers continue from a saved counter, and a corrupt state
>   file is copied aside before any reset.
>
> **Signing:** v1.2 is signed with the debug key on the owner's laptop
> (`3aaf2b8094cf222cabdd68060b7cc5d5abdf1786b79fdac8c644b880cde104ed`). The installed v1.0 APK
> was signed on another machine with `5d4d5e626cf008fda72a515dad093016386f45370f1259459303c63595d0f787`.
> That private key is not in the project. Android rejects v1.2 over v1.0 until the original key
> is supplied or v1.0 is uninstalled (which deletes app data). Do not uninstall without the owner.
>
> Production work still not started: Room migration, real camera, real PDF/print, real backup,
> real GitHub announcements, production signing, and full string extraction.

---

Read this whole file before you write code. It is the only handover you get.
It records the product, the approved design, the current Android code, what works, what is fake,
all known bugs, and the order to do the work.

You have no access to the earlier conversations. Everything you need is here or in the files named here.

---

## 0. Your mission

Turn the existing **URbill v1.0 UI testing build** into a **production, offline-first billing app**
for small shops, without losing any approved screen, flow or visual decision.

The current app is a native Kotlin + Jetpack Compose recreation of an approved React prototype.
It is a real, installable app. Most screens and most business logic are written and run.
Many integrations are **simulated on purpose** and say "simulated" in the UI.

Your job is **not** to rewrite the app. Your job is, in this order:

1. Keep the approved UI.
2. Replace the disposable storage and fake data with real, exact, durable data.
3. Fix the correctness bugs listed in section 11.
4. Replace each simulated integration with a real Android implementation.
5. Add tests, signing and a release process.

Read section 13 before you plan the work. It tells you what to reuse and what to replace.

---

## 1. Product overview

| Item | Value |
| --- | --- |
| Application name | URbill |
| Branding | URbill by SNSR |
| Developer | SNSR |
| Package name | `com.snsr.urbill` |
| Repository | https://github.com/itzSNSR/URbill |
| Releases | https://github.com/itzSNSR/URbill/releases |
| Developer profile | https://github.com/itzSNSR |
| Installed version now | versionName `1.0`, versionCode `1` |
| Theme default | Dark |
| Accounts, login, ads, subscription, cloud | None. Never add them without a written request. |

URbill is a point-of-sale and billing app for small shops: grocery, meat and fish, bakery,
supermarket, and simple service shops (sale by hour or by metre). It must work with no network.
All shop data stays on the device. Backups go only where the owner sends them.

Business rules that define the product:

- Fast billing: tap a product, set a quantity, take payment, show or print a receipt.
- Exact weights and volumes, not only whole pieces.
- Optional tax, optional discount, optional customer.
- Credit bills with later settlement.
- A receipt that is always a white document, in every theme.
- The owner's data is never silently lost or changed.

---

## 2. Exact paths

All paths are absolute on the owner's Windows machine.

```
D:\Projects\URbill\                          Android project root (git root)
D:\Projects\URbill\app\                      Android application module
D:\Projects\URbill\app\src\main\java\com\snsr\urbill\
D:\Projects\URbill\app\src\main\res\
D:\Projects\URbill\Builds\URbill_v1.0_UI_Testing.apk   current test APK (gitignored)
D:\Projects\URbill\NEXT_AGENT_PROMPT.md     this file
D:\Projects\URbill\AGENTS.md                short repo rules
D:\Projects\URbill\IMPLEMENTATION_STATUS.md build facts and status
D:\Projects\URbill\TEST_PLAN.md             manual test plan
D:\Projects\URbill\CHANGELOG.md
D:\Projects\URbill\URbill UI\               React prototype — DESIGN SOURCE OF TRUTH (do not edit)
D:\Projects\URbill\URbill UI\UI_REQUIREMENTS.md
D:\Projects\URbill\URbill UI\ANDROID_HANDOFF.md
D:\Projects\URbill\URbill UI\WHAT_I_MADE.md
D:\Projects\URbill\URbill UI\UI_IMPLEMENTATION_STATUS.md
D:\Projects\URbill\URbill UI\UI_TEST_CHECKLIST.md
D:\Projects\URbill\URbill UI\src\proto\screens\*.tsx
D:\Projects\URbill\URbill UI\src\proto\state.tsx
D:\Projects\URbill\URbill UI\src\proto\data.ts
D:\Projects\URbill\URbill UI\src\proto\ui.tsx
```

### Current source structure (9,128 lines of Kotlin, no tests)

```
app/src/main/java/com/snsr/urbill/
  MainActivity.kt        152  Activity, splash, tab host, RouteHost dispatch, BackHandler
  model/Model.kt         318  Domain types, money and quantity helpers, colour tokens, business helpers
  model/Samples.kt       355  Sample products, sample bills, stats series, announcements, tutorials
  state/AppStore.kt      672  AppState, routes, sheets, dialogs, actions, JSON persistence
  ui/Theme.kt            195  ThemeMode, Accent, UrbColors, MaterialTheme wiring
  ui/Kit.kt             1401  Shared component kit (buttons, bars, sheets, dialogs, tiles, nav, swipe)
  screens/Billing.kt    1049  Billing tab, product tiles use, quantity sheet, category sheets
  screens/Checkout.kt    775  Line card, totals, cart, discount, customer, checkout, UPI, complete
  screens/Receipts.kt    636  Receipt document, receipt screen, share sheet, signature pad
  screens/History.kt     628  History, bill detail, bill sheets, archived bills, import/export, guide
  screens/Items.kt       809  Items tab, product editor, gallery, crop, image sheets, product I/O
  screens/Stats.kt       311  Statistics tab (hard-coded figures)
  screens/Scanner.kt     220  Simulated scanner
  screens/Onboarding.kt  366  Welcome, store setup, samples, restore
  screens/Settings.kt   1047  Settings home and every settings page, announcements, about, update
  screens/Tutorials.kt    92  Coach-mark overlay
  screens/Host.kt          65  Turns SheetRoute / DialogRoute into UI
  screens/Util.kt          37  Number and date text helpers
app/src/main/res/
  drawable/ic_launcher.xml, values/strings.xml, values/themes.xml
app/src/main/AndroidManifest.xml
```

There is **no** `androidTest`, **no** `test`, **no** `proguard-rules.pro`, **no** mipmap icon,
**no** `res/xml` backup rules, **no** localization resource folders.

---

## 3. Design source of truth

**The design is the React prototype in `D:\Projects\URbill\URbill UI`.** It is a Figma Make export:
an interactive phone prototype, not a static picture. It is text code (`.tsx`), so you can read it
without seeing images. **Do not edit the prototype. Read it.**

Run it only if you need to compare behaviour:

```
cd "D:/Projects/URbill/URbill UI"
npx --yes pnpm@10 install
npm run dev            # open http://localhost:5173/#15
```

Read these prototype documents, in this order, before changing any screen:

1. `UI_REQUIREMENTS.md` — approved UI requirements (the contract).
2. `ANDROID_HANDOFF.md` — routes, tokens, component behaviour, business rules, native work.
3. `WHAT_I_MADE.md` — feature index and file map.
4. `UI_IMPLEMENTATION_STATUS.md` — what the prototype itself marks as fabricated.
5. `UI_TEST_CHECKLIST.md` — the manual test in the prototype's words.

There is no separate Figma file link and no screenshot set. Treat the `.tsx` files as the visuals:
`src/proto/ui.tsx` (components and tokens), `src/index.css` (colour variables and animation),
`src/proto/screens/*` (layouts), `src/proto/state.tsx` (state and actions),
`src/proto/data.ts` (types, samples, money helpers).

If you must choose between this document and the prototype, the prototype plus
`UI_REQUIREMENTS.md` wins for look and behaviour. This document wins for current code facts.

---

## 4. Non-negotiable rules (approved decisions)

Do not silently change any of these. Ask the owner first, in writing, with a reason.

1. **No WebView.** Recreate screens in Compose.
2. **Do not simplify, merge or delete an approved screen or interaction.** Density, spacing, copy
   and flow were reviewed and approved.
3. **The receipt is always white** (`#FFFFFF`, ink `#202420`), in every theme.
4. **Light theme is the default** on a fresh install (changed in v1.2). Themes: Light, Dark, Follow system, AMOLED. The choice is saved.
5. **Barcode billing is OFF by default.** OFF = four equal bottom tabs, no centre button.
   ON = `Billing | Items | raised centre button | History | Statistics`. On Items the centre
   button becomes Plus and opens Add Item.
6. **Settings gear appears only on Billing and Items.** History and Statistics have no gear.
7. **Grid is the default billing layout** (changed in v1.2). The last choice is remembered. Cart, category and quantities survive a List/Grid switch. There is no layout row in Settings.
8. **Minus never removes a line immediately**; at zero the line leaves and Undo is offered.
9. **Discount is off for every new bill.** Discount is applied before tax.
10. **Taxes are user-defined and off by default** (changed in v1.2). Any number of taxes or
    additional charges, each fixed, percentage or manual. No compounding. A bill stores its own
    charge snapshot. The tax registration name and number are hidden unless the owner enables them.
11. **UPI is never verified by the app.** Confirmation is by the shopkeeper and must say so.
12. **Custom payment** is a shop-defined name (e.g. Credit Card, Bank transfer). It does not
    verify a card or a bank.
13. **One barcode maps to one product.** Barcodes are strings; leading zeros are kept.
14. **Archiving needs a second, explicit tap** on the revealed button. Archived bills still count
    in statistics. Archived products leave billing but stay in old bills.
15. **Every simulated feature says "simulated" in the UI** until the real integration works.
    Never make mock data look like a real external result.
16. **Updates are always user-initiated.** Never auto-install, never force.
17. Keep both developer links and "Check for Update" reachable: About and Settings.
18. **Small, plain English in UI text.** Short sentences. No marketing filler.
19. **Never commit** keys, keystores, tokens, `local.properties` or build output.
20. **Do not install or uninstall anything on the owner's phone without an explicit request.**

---

## 5. UI design specification

This section repeats the tokens so you can work without the prototype. Keep them.

### 5.1 Colour tokens

| Token | Light | Dark | AMOLED |
| --- | --- | --- | --- |
| bg | `#F7F8F5` | `#101310` | `#000000` |
| surface | `#FFFFFF` | `#1A1E1A` | `#0B0D0B` |
| surface2 | `#EFF2EC` | `#232823` | `#151815` |
| surface3 | `#E5E9E1` | `#2D332C` | `#202420` |
| line | `#DCE1D7` | `#353C34` | `#2C312C` |
| ink | `#202420` | `#E6EAE3` | same as dark |
| ink2 | `#555D54` | `#B2BAB0` | same as dark |
| ink3 | `#7D857B` | `#879085` | same as dark |
| danger | `#B3261E` | `#FFB4AB` | same as dark |
| warn | `#8A5A00` | `#F5C56B` | same as dark |
| info | `#2A5EA8` | `#A9C7FF` | same as dark |

Accents (`ui/Theme.kt`), light / dark / soft-light / soft-dark:

| Accent | Light | Dark |
| --- | --- | --- |
| Leaf green (default) | `#246B50` | `#8BD5B0` |
| Lagoon teal | `#00696E` | `#80D4D9` |
| Indigo | `#4355B9` | `#BAC3FF` |
| Plum | `#8E4585` | `#FFAAF0` |
| Terracotta | `#9C4A23` | `#FFB693` |

Product pastels, light / dark: mint `#E0EDC9`/`#2B3A22`, blue `#D6E8FF`/`#1F3149`,
lavender `#E6DFFF`/`#2D2846`, coral `#FFDAD6`/`#47231F`, peach `#FFE4BF`/`#45321A`,
yellow `#FFF0C2`/`#403816`, pink `#FFD8E4`/`#452130`, neutral `#FFFFFF`/`#232823`.
The **whole** product tile uses the pastel, not only the visual area.
On a custom hex colour, ink is chosen by relative luminance (> 0.33 → dark ink, else white).

### 5.2 Typography

Inter in the design. The app currently uses the system sans-serif because Inter is not bundled.
Body and labels use regular/medium. Semibold only for titles, totals and primary actions.
Never 700/800 except brand moments. Sizes in use: 34 display, 26/22/20/18 titles, 16 top bar,
15 body, 14 compact, 13 label, 12.5 secondary, 11.5 chip, 10 nav label. Line height ≈ 1.2 titles,
1.4 body. Product names clamp to two lines. Money uses tabular figures where available.

Bundling Inter is allowed and desirable. Do it with `res/font` or a downloadable-font request,
and keep a system fallback. Malayalam and Devanagari need Noto fallbacks when full translation lands.

### 5.3 Spacing, shape, elevation

- Spacing scale: 2, 4, 6, 8, 10, 12, 16, 20, 24, 32 dp. Screen side padding 12–16 dp.
- Radii: 26–30 cards and tiles, 22–24 rows, 18–20 fields, pill buttons/chips/search/toggles,
  32 sheet top corners, 28 dialogs.
- Shadows are very soft: card ≈ 1.5–6 dp, floating bar ≈ 8–10 dp, dialog ≈ 24 dp.
- Design frame 393 × 852 dp. Content scrolls. Status bar inset on top, gesture inset at bottom.

### 5.4 Shared components (`ui/Kit.kt`, reuse these; do not fork styles)

`Btn` (PRIMARY, TONAL, OUTLINE, TEXT, DANGER, DANGER_TONAL, SURFACE; sizes SM 36 / MD 48 / LG 56 dp),
`IconBtn`, `TopBar` (floating 56 dp capsule, 12 dp side margins, title + optional sub, back or logo,
actions), `StoreAvatar`, `ScreenScaffold` (bar + scrolling body + fixed footer), `UrbSheet`
(M3 `ModalBottomSheet`, 32 dp top corners, handle, title/sub/close, scroll body, fixed footer),
`UrbDialog` (28 dp card, icon circle, 20 sp title, body, right-aligned actions), `Field`,
`SearchField`, `ChoiceChip`, `CheckRow`, `RadioRow`, `UrbSwitch`, `CardBox`, `SectionLabel`,
`RowItem`, `NoteBox`, `TagChip`, `StatusStamp`, `ProgressBar`, `ProductVisual`, `QtyStepper`,
`ProductTile`, `ProductPill`, `LayoutSwitch`, `SwipeRow`, `BottomNav`, `ScanButton`, `SnackbarBar`.

`StatusStamp`: uppercase text with a leading dot inside a 1.5 dp coloured border, 7 dp radius,
−2° rotation. PAID green, UNPAID/PENDING amber, PARTIALLY PAID blue, REFUNDED purple,
CANCELLED grey, FAILED red.

`SwipeRow`: rows translate up to 82 dp per action; a swipe only reveals; a tap on the revealed
button performs the action; vertical scroll stays native.

`SnackbarBar`: ink background, background-coloured text, 18 dp radius, optional Undo, 2.8 s.

### 5.5 Animation

Lightweight only: sheet slide-up (M3 default), fade, small pop on icon change, scan line sweep
(1.8 s reverse loop), quantity bump, snackbar fade/slide. Respect the system reduced-motion
setting; the scan loop must stop when it is on. **Current code has no reduced-motion handling.**

### 5.6 Navigation model

Single activity. `activeTab` (billing / items / history / sales) plus a route stack plus one sheet
plus one dialog plus one snackbar plus an optional tutorial overlay.
Back order, implemented in `AppStore.back()`: dialog → sheet → search → tutorial → settings
sub-page → stack pop → return to Billing tab.

Screens: splash, welcome, setup, samples, restore, billing, items, history, statistics,
cart, checkout, upi, complete, receipt, bill detail, product editor, gallery, crop, scanner,
settings index, 14 settings pages, archived, history export, history import, product I/O,
quick guide, signature.

Sheets: quantity, category menu/create/rename/reorder/add-products, billing overflow,
discount, customer, share, history filter/menu/sort, bill row, item menu, image more/URL/search,
logo pick, tutorial list.
Dialogs: clear cart, category delete, category remove, product delete, duplicate barcode,
payment confirm, printer off, bill void, mark paid, archived delete, import confirm,
restore confirm, update download, update install, keep custom total, reset barcodes.

---

## 6. Current architecture

- Kotlin 2.2.10, Jetpack Compose (BOM 2024.09.00, Material 3), single `ComponentActivity`.
- One `AndroidViewModel` named `AppStore`, created with `by viewModels()` in `MainActivity`.
- `AppState` is an immutable `@Serializable` data class held in `mutableStateOf`. Every action
  calls `store.set { state -> state.copy(...) }`, which reassigns state and schedules a save.
- UI-only state lives in the same view model and is not saved: route stack, sheet, dialog,
  snackbar, tutorial, update, backup, camera, draft product, QR visibility, splash.
- Persistence: `filesDir/urbill_state.json`, prettyPrint off, `encodeDefaults = true`,
  `ignoreUnknownKeys = true`, written 300 ms after the last change.
- Navigation: sealed interfaces `Route`, `SheetRoute`, `DialogRoute`. `MainActivity.RouteHost`
  switches on `Route`; `screens/Host.kt` switches on sheet and dialog.
- Theme: `UrbillTheme(mode, accent)` builds `UrbColors` and exposes it through
  `LocalUrb`; screens read it with `val c = U`. MaterialTheme is also configured.
- Money and quantities: `Double` rupees, `round2`, Indian digit grouping, `₹` prefix,
  three-decimal quantities, unit-aware display (`fmtQty`).
- No DI framework, no repository layer, no use-case layer, no coroutines Flow, no Room,
  no DataStore, no WorkManager. Everything is synchronous in the view model.

Strengths to keep: the component kit, the theme tokens, the screen layouts, the domain model
shape, the route model, the copy, the empty states, the simulated-feature honesty.

Weaknesses to fix: storage, dates, taxes on historical receipts, statistics, all integrations,
no tests, no signing story, no migrations, no performance work for large data.

---

## 7. Feature list and current status

Legend: **WORKING** = logic is real and interactive (UI not visually verified on a device by the
previous agent). **SIMULATED** = on purpose, labelled in the UI, no real integration.
**BROKEN** = does something wrong. **MISSING** = approved but not implemented.

### 7.1 Foundation

| Feature | Status | Notes |
| --- | --- | --- |
| Splash with brand | WORKING | 1.2 s, then onboarding or main app |
| Welcome, Create store, Restore backup | WORKING | Restore path is SIMULATED |
| Store setup (name required, address, phone, tax number, emoji logo) | WORKING | Emoji logo only |
| Sample catalogue choice, keep-samples toggle | WORKING | Clears products/bills per choice |
| Themes light/dark/system/AMOLED + 5 accents | WORKING | |
| Dark default, receipt always white | WORKING | |
| 8 coach-mark tutorials with saved progress | WORKING | Written hints, no spotlight cut-out |
| Android back order | WORKING | |
| State persistence across relaunch | WORKING | JSON only; see 11.1 |
| Localisation en/ml/hi | PARTIAL | Only the four tab labels change |

### 7.2 Billing

| Feature | Status |
| --- | --- |
| Four equal tabs / raised scanner when barcode billing is on | WORKING |
| List and Grid layouts, saved choice, cart survives switch | WORKING |
| Category pills, long-press menu, Manage categories | WORKING |
| Category create, rename, arrow reorder, set default, add/remove products, delete (keeps products) | WORKING |
| Search products by name or barcode, recent and frequent chips | WORKING |
| Full-pastel product tiles, separate minus / quantity / plus, selected outline | WORKING |
| Weighted steps (kg/L 0.25, others 1), quantity display in g/ml below 1 | WORKING |
| Quantity sheet: rate edit, save-as-default rate, g/kg switch, chips, custom total, offer badge | WORKING |
| Custom price with info example, custom total per line, keep/recalculate on quantity change | WORKING |
| Special pricing rules by exact quantity | WORKING (see bug 11.2) |
| Current-bill bar with count, total, View Bill | WORKING |
| Cart rows, Edit Price, Delete, Remove All with confirmation, Undo on zero | WORKING |
| Discount sheet: percent or flat, presets, validation, applied before tax | WORKING |
| Customer sheet: name + WhatsApp only, optional | WORKING |

### 7.3 Checkout and receipts

| Feature | Status |
| --- | --- |
| Cash with amount received, round-up chips, change, short-payment error | WORKING |
| UPI screen, demo QR on request, shopkeeper confirmation, reference number | QR SIMULATED |
| Credit: total, outstanding, part payment, unpaid/partial/paid status | WORKING |
| Custom payment name, saved names, reuse | WORKING (records only) |
| Complete screen, receipt link, new bill | WORKING |
| Receipt templates Modern / Minimal / Thermal | WORKING |
| Paper A4 / A5 / 58 mm / 80 mm preview widths | WORKING |
| Status stamps, logo block, customer block, tax lines, payment block, footer | WORKING |
| Signature pad, saved strokes, paid-only option, receipt placement | WORKING |
| Save PDF / Share PDF / WhatsApp / Print / Share Text | SIMULATED (fake progress) |

### 7.4 History

| Feature | Status |
| --- | --- |
| List with date groups, daily totals, method icon, status chip, demo chip, due amount | WORKING |
| Search by bill number or customer | WORKING |
| Filters (all/paid/unpaid/partial/credit/cash/upi/custom) and sort (new/old/high/low) | WORKING |
| Swipe to reveal Archive, Undo | WORKING |
| Bill detail with compact receipt, unarchive | WORKING |
| Settle credit (part/full), mark as paid, cancel bill | WORKING |
| Archived bills: search, unarchive, delete with confirmation (+ unsettled warning) | WORKING |
| History export (JSON/CSV/XLSX/PDF report/ZIP) | SIMULATED |
| History import with preview and duplicate warning | SIMULATED |
| Quick guide | WORKING |
| Select multiple + bulk archive/export | MISSING |

### 7.5 Items

| Feature | Status |
| --- | --- |
| Items list, search, category chips, Archived filter, count | WORKING |
| Product editor: name, Sell By groups, unit-aware price label, MRP, cost, custom colour | WORKING |
| Special Pricing rules add/remove | WORKING |
| Emoji suggestions from name, colour keys, hex colour | WORKING |
| Barcodes: list, manual add, duplicate warning, remove, leading zeros | WORKING (allows override — bug 11.4) |
| Archive / unarchive / duplicate / delete | WORKING |
| Gallery, crop, image URL, online image search, remove image | SIMULATED |
| Product import/export | SIMULATED |

### 7.6 Statistics

| Feature | Status |
| --- | --- |
| Range chips, net-sales hero, comparison, 8 metric tiles | SIMULATED (hard-coded numbers) |
| Estimated profit from cost price | SIMULATED (invented quantities) |
| Hourly bars, 30-day trend, payment split, best products, best categories | SIMULATED |
| Export report | SIMULATED (toast) |

### 7.7 Settings, announcements, updates

| Feature | Status |
| --- | --- |
| Settings home with grouped rows, store card, bell with unread count, sample banner | WORKING |
| Store & branding, logo pick, appearance, billing preferences (prefix, footer, 2 taxes, tax number) | WORKING |
| Barcode & scanner: billing switch, continuous/sound/vibrate, reset saved barcodes | WORKING (behaviour flags unused) |
| Payments: UPI ID, custom method names add/remove | WORKING |
| Receipt & printing: template, paper, blocks, printer name/paper/test page | Printer SIMULATED |
| Language page, data & storage, backup & restore, tutorials | Backup SIMULATED |
| Archived bills entry, quick guide | WORKING |
| Announcements from bundled data, mark read, mark all, clear + Undo, unread badge and gear dot | WORKING (local data) |
| About: brand, developer, version, package, both GitHub links (real Intents), Check for update | WORKING |
| Check for Update with versionCode comparison, download and install dialogs | SIMULATED, fixed demo remote code 2 |

---

## 8. Business logic and billing calculations (as implemented)

Money is rupees as `Double`. `round2` = `(v*100).roundToInt()/100.0`. Quantities round to 3.
Display uses Indian grouping (`#,##,##0.00`), `₹`, and no trailing `.00` unless exact.

Units (`SellUnit`): PC, KG, G, MG, L, ML, M, CM, FT, DOZEN, PAIR, PACKET, BOX, MINUTE, HOUR,
DAY, CUSTOM, OPEN. **Weighted** (fractional, sub-unit display): KG, G, MG, L, ML, M, CM, FT, OPEN.
kg/L show g/ml when the quantity is below 1.

```
hitRule(qty, rules)   = rules.first { |rule.qty - qty| < 0.0001 }
autoTotal(qty, rate, rules) = hitRule()?.price ?: round2(qty * rate)
lineTotal(line)       = line.custom ?: autoTotal(line.qty, line.rate, line.rules)
subtotal              = round2(sum of lineTotal)
flatAmount            = discount==null ? 0
                        : pct  -> round2(subtotal * value / 100)
                        : flat -> min(value, subtotal)
taxParts              = for each enabled tax: round2(max(0, subtotal - flatAmount) * rate / 100)
total                 = round2(subtotal - flatAmount + taxTotal)
```

Bill number: `prefix + (max(numeric part of existing bill numbers, 1048) + 1)`.
Default prefix `MS-`. There is no uniqueness check.

Payment status:

- Cash and custom → PAID.
- UPI → PAID only after the shopkeeper confirms; `manualConfirm = true`, random 12-digit `ref`.
- Credit: paid ≥ total → PAID; 0 < paid < total → PARTIAL; paid = 0 → UNPAID.
- PENDING, REFUNDED, FAILED exist only for sample or imported records today.
- Cancel → CANCELLED (sample-only status today for new bills; the action exists in bill detail).

Cart rules: identical non-weighted products at the same rate and with no custom total merge.
Weighted products create a new line when added. Reducing to zero removes the line and offers Undo.
`lineTotal` uses rules even when the rate was edited — this is a bug, see 11.2.

Custom total: `line.custom` replaces the calculated total for that line only. The catalogue price
does not change unless "Save as default rate" is ticked. Changing quantity with a custom total
asks Keep Custom Total or Recalculate.

Tax: applied after discount, one line per tax at checkout and on the receipt, tax number hidden
unless enabled. The receipt currently reads taxes from the **live cart** — bug, see 11.1.

Customer: name and WhatsApp number only. Both empty → the receipt omits the customer block.

Archive: hides from History, keeps in statistics, requires the revealed button tap, Undo offered.

---

## 9. Data and persistence

### 9.1 What exists today

- One JSON file, `filesDir/urbill_state.json`, containing the whole `AppState`.
- Written 300 ms after a change, from a `viewModelScope` coroutine on the main dispatcher,
  with `file.writeText(...)` — not atomic, no temp file, no fsync, no backup copy.
- `load()` catches every exception and returns a **default `AppState()`** — a corrupt file
  silently resets the shop to sample data. This is the most dangerous defect in the app.
- No schema version. Adding, renaming or removing a field breaks decoding of old data
  (unknown keys are ignored, but a missing required field or a changed enum fails).
- No migration, no import/export of this file, no backup location outside app storage.

Persisted fields worth preserving: theme, accent, layout, tutorial and announcement ids,
setup flags, store profile, products, categories, default category, cart, discount, customer,
payment method and typed amounts, custom payment names, bills, last bill, history filter/sort,
statistics range, language, receipt template and paper, logo/signature/footer flags,
signature strokes, bill prefix, thanks text, tax settings, enabled methods, barcode prefs,
printer, sample mode, last backup text, last scan.

Not persisted: everything in section 6 listed as UI-only, including the product editor draft.

### 9.2 Required production storage

- **Room** (or an equivalent typed local database) for: store profile (single row),
  products, product barcodes (1:N), categories (M:N with products), bills,
  bill lines, payments/settlements, tax snapshots per bill, and a small key-value table
  for app settings if you prefer one source of truth.
- **Money as integer paise** (Long) or exact decimal. Never `Double` for a stored amount.
  Quantities as integer milli-units (e.g. grams × 1000) or BigDecimal with a fixed scale.
- **Dates as epoch millis**, with a stored IANA zone or offset at the time of the bill.
  Keep a display formatter; never store "Today" as data.
- **DataStore (Preferences or Proto)** for theme, accent, layout, language, barcode prefs,
  update preferences, onboarding flags, tutorial/announcement ids.
- **Bill number** generated inside a transaction; add a uniqueness constraint and a per-prefix
  counter so a cleared or imported History cannot reissue a number.
- **Migrations** for every schema change, plus a one-time importer for the existing
  `urbill_state.json` so no installed user loses data. Import must be idempotent and must run
  before any new bill is written. Keep the old file untouched as a recovery copy.
- A single writer, transactional updates, and a real error path: show a blocking message if the
  database cannot be written. Never swallow it.

### 9.3 Required native functionality (currently absent)

| Area | Today | Needed |
| --- | --- | --- |
| Camera barcode | Fake preview, demo codes | CameraX + ML Kit offline, torch, continuous decode, duplicate frame suppression, permission states, no-camera state |
| Product images | Emoji, "image" shows a placeholder icon | Photo picker, crop, downscale, local file, cache, delete on replace |
| PDF | Fake progress | Real white-page PDF for 3 templates × 4 paper sizes, correct pagination for long bills, FileProvider, share |
| Print | Fake toast | Android Print Framework (PDF) and/or Bluetooth ESC/POS for 58/80 mm, real connection state |
| WhatsApp / share | Fake sheet | Share sheet with PDF and text, WhatsApp deep link |
| Backup / restore | Fake progress, fake restore | Storage Access Framework file, versioned archive with checksum, merge or replace, preview, duplicate handling, password option |
| Import / export | Fake screens | JSON, CSV, XLSX parse/write; PDF report; ZIP of receipts; column mapping; duplicate detection |
| Statistics | Hard-coded | Aggregate from bills, with archived handling, refunds, credit, discounts, real ranges and profit only when cost exists |
| Announcements | Bundled list | GitHub-hosted JSON, cached, offline-safe, never interrupt billing |
| Update | Fixed versionCode 2 | GitHub Releases API, semantic + versionCode check, download with progress, signature and version validation, PackageInstaller, user-confirmed |
| Permissions | none declared | Camera (if used), `REQUEST_INSTALL_PACKAGES`, `INTERNET` only for update/announcements, Bluetooth for printing |
| Share/install plumbing | none | FileProvider paths in the manifest, `res/xml/file_paths.xml` |
| Localisation | 4 tab labels | `values-ml`, `values-hi` string resources; survive 200 % font scale |
| Accessibility | mixed | Content descriptions, ≥48 dp targets, scaling, reduced motion |
| Backup rules | none | `android:fullBackupContent` / `dataExtractionRules` so a device backup does not restore a stale DB |

Do not add a network dependency to billing, receipts or storage. The app must bill with the
radio off.

---

## 10. What is actually implemented vs planned

Implemented and interactive (code path exists, compiles, launched once on a phone):
billing tiles and quantity logic, cart, discount, customer, payments, bill creation, receipt
rendering, signature drawing, history list/filter/sort/archive/settle/cancel, items CRUD,
categories, settings pages that change real state, tutorials, announcements state, GitHub link
Intents, versionCode comparison against a constant, JSON persistence.

Simulated (no real side effect, labelled in the UI): camera and barcode decode, gallery/crop/URL/
online image search, PDF/image/text share, WhatsApp, printing and printer connection, backup and
restore, bill and product import/export, GitHub announcements fetch, update download and install,
UPI QR and payment verification, store logo upload, statistics figures, product images.

Planned (approved but absent): multi-select in History, bulk archive/export, real dates and day
grouping, per-bill tax snapshots, default-category-on-start behaviour, full localisation,
production signing, in-place update over the tested build, crash/error reporting (optional),
performance work for thousands of bills.

---

## 11. Known bugs and limitations (fix these; they are real)

### 11.1 Data correctness (highest priority)

1. **Corrupt or unreadable state resets everything to samples.** `AppStore.load()` catches and
   returns `AppState()`. A crash or a schema change wipes the shop. Fix with atomic writes,
   versioned schema, a recovery copy, and a visible error screen.
2. **A non-atomic write can corrupt the file.** `writeText` on the whole state, main dispatcher,
   every 300 ms, no temp file. Move to Room and do not keep this path.
3. **Receipt tax lines come from the current cart, not the bill.**
   `ReceiptDoc` calls `state.taxParts`, which is computed from `state.cart`. Open an old bill with
   an empty cart and the tax lines vanish; open it after a new bill and the tax amounts are wrong.
   Store tax name, rate and amount on each bill.
4. **Bills have no real date.** `Bill.date` is a display string ("Today"). Bills never move to
   "Yesterday". Date groups, ranges and sorting cannot be trusted across days.
5. **Bill numbers can repeat.** No uniqueness check; the number derives from the max number in
   the current list, so cleared, imported or archived-only history can reissue a number.
6. **Discount percentage is lost on the bill.** Only the rupee amount is stored (`flatAmount`),
   so a receipt or report cannot show "5 %".
7. **Tax setting changes rewrite history.** Changing a tax rate changes tax display on all old
   receipts, because tax is read from settings.
8. **Archived products can be added to categories** from the Add Existing Items sheet
   (the list is not filtered by `archived`).
9. **Duplicate barcode is allowed** through "Add anyway" in the product editor and through
   `DupBarcodeDialog` (which only says OK). This breaks the one-barcode-one-product rule.
10. **Scanner "Link existing" opens the menu of the first product**, not the scanned code's
    target, and "Create product" opens an empty editor without attaching the scanned barcode.
11. **Default category is never used on start.** `defaultCat` is stored and shown, but Billing
    opens `activeCat`, which persists across restarts. Set `activeCat = defaultCat` on cold start
    (or on tab entry) per the approved rule.
12. **`AppStore.tab()` contains a no-op line** (`salesRange = if (tab=="sales") x else x`).
    Remove it.

### 11.2 Calculation

13. **Offer rules override an edited rate.** `lineTotal` applies `rules` even when the cashier
    changed the rate for this sale, so 2 kg at ₹100 with a "2 kg → ₹300" rule charges ₹300.
    Rules must apply only when the rate equals the product's rule rate, or be dropped for that line.
14. **`QtySheet` recalculates the custom-total question for any quantity or rate change**, even
    when the rate alone changed; the wording is about quantity. Align the condition and the copy.
15. **Custom total above or below the calculated total is allowed silently** (it shows a small
    note). That matches the rule, but there is no confirmation step and no audit trail.
16. **Price 0 is accepted** for a piece item, which creates a free line. Require an explicit
    "free item" confirmation or a non-zero price for non-open units.
17. **Round-up chips can include the exact total and duplicates**; the list is filtered but not
    ordered and can be empty for odd totals. Make the chip set deterministic.

### 11.3 UI and interaction

18. **Dead routes:** `Route.Crop` is never pushed (no entry from Gallery), `SheetRoute.ProductIO`
    renders `Unit`, and `DialogRoute.ArchivedDelete`, `KeepCustomTotal`, `PaymentConfirm`,
    `PrinterOff` are never opened. Either wire them or delete them; do not leave empty paths.
19. **Scanner shows "Continuous scan" twice** (one chip is placed without a modifier, plus a
    padded row).
20. **No multi-select in History** though the menu copy and the approved requirements describe it.
21. **"Crop" screen is a fake zoom/rotate preview** and is unreachable; the gallery sets
    `Visual("image", emoji)`, which renders a generic image placeholder, not the emoji.
22. **`ProductVisual` for `kind = "image"` always draws a placeholder icon.** Real images need an
    image loader and a cached file path.
23. **Small touch targets:** some `IconBtn`s are 28–36 dp, and text links ("Remove All", "Clear")
    are small. Raise to ≥48 dp hit area without changing the visual size.
24. **No keyboard inset handling** in `ScreenScaffold`; the footer can sit under the keyboard on
    devices that ignore `adjustResize`.
25. **Landscape is claimed but not designed.** `configChanges` handles rotation; layouts are
    phone-portrait only.
26. **Settings shows hard-coded "v1.0"**, and About shows "1.0 (build $code)" instead of the real
    versionName. Read both from PackageManager/BuildConfig.
27. **Update page keeps its last state** when reopened after a check; it should reset to idle or
    re-check, and "Up to date" must be reachable once versionCode becomes 2.

### 11.4 Platform and build

28. **No INTERNET permission**, so no real update or announcement check can run until you add it.
29. **No FileProvider, no install permission, no camera or Bluetooth permissions.**
30. **Release is signed with the standard Android debug key**, `isMinifyEnabled = false`, and the
    referenced `app/proguard-rules.pro` does not exist. No R8 rules for kotlinx.serialization,
    which the release build will need once minified.
31. **Launcher icon is one vector drawable**, no adaptive icon, no mipmap densities. Android 8+
    will mask or letterbox it.
32. **`allowBackup="true"` with no backup rules**; a device restore can bring back a stale JSON.
33. **No tests of any kind.** No CI. No lint gate.
34. **Inter is not bundled**, and there are no Malayalam/Hindi font or string resources.
35. **No statistics from real data**, no crash reporting, no analytics (keep it that way unless
    the owner asks).
36. **The screens were never visually reviewed on a device.** Only "the APK installs, opens and
    stays in the foreground" was confirmed on a Vivo V2437 (Android 16).

---

## 12. Dependencies and environment

Current dependencies (all in `app/build.gradle.kts`):

```
Compose BOM 2024.09.00: ui, ui-graphics, ui-tooling-preview, foundation, material3,
                        material-icons-extended, ui-tooling (debug)
androidx.activity:activity-compose 1.9.2
androidx.lifecycle:lifecycle-viewmodel-compose 2.8.7, lifecycle-runtime-compose 2.8.7
androidx.core:core-ktx 1.13.1
org.jetbrains.kotlinx:kotlinx-serialization-json 1.7.3
```

Toolchain:

| Item | Version |
| --- | --- |
| AGP | 8.13.2 |
| Gradle wrapper | 8.14.2 |
| Kotlin | 2.2.10 (+ compose and serialization plugins) |
| Java toolchain | 17 source/target and Kotlin jvmTarget 17 |
| JDK to run Gradle | Temurin 21 at `C:\Users\Sabari Nadh S R\AppData\Local\Java\jdk-21.0.13.1+2` |
| compileSdk / targetSdk | 35 |
| minSdk | 26 (Android 8.0) |
| Android SDK | `C:\Users\Sabari Nadh S R\AppData\Local\Android\Sdk`, build-tools 35.0.0 |
| gradle.properties | `-Xmx3072m`, parallel, caching, AndroidX, non-transitive R |

Known environment traps:

- **Java 25 breaks AGP 8.13** ("What went wrong: 25.0.5.0.2"). Always export JDK 21.
- `local.properties` points at the SDK and is gitignored. Recreate it on any new machine.
- Windows shell here is Git Bash. Use POSIX paths and `./gradlew.bat`.
- Do not use sudo. Do not install or remove apps on the owner's phone unless asked.

You will add, at minimum: Room (+ KSP), DataStore, CameraX, ML Kit barcode-scanning, WorkManager
(optional), an image loader (Coil), Kotlin coroutines test, JUnit4/5, Robolectric or instrumented
Compose tests, and `androidx.security` only if you encrypt backups. Choose libraries the project
does not already use only when they are needed for a listed requirement, and record the reason.

---

## 13. Reuse vs replace

**Reuse unchanged (do not rewrite):**

- `ui/Theme.kt` tokens, `buildColors`, accent model — extend, do not restyle.
- `ui/Kit.kt` components and their measurements. Add capabilities (image loading, accessible
  targets, motion respect) inside them, not as per-screen forks.
- All screen layouts in `screens/*.kt`, their copy, empty states, dialogs and sheet structure.
- `model/Model.kt` types as the *shape* of the domain; keep names where possible.
- `AppStore` route model (`Route`, `SheetRoute`, `DialogRoute`) and `back()` order.
- `MainActivity.RouteHost`, `screens/Host.kt`, `Tutorials.kt`, `Util.kt`.
- The sample catalogue, announcements copy and tutorial copy (used for onboarding and demo mode).

**Replace in place (same call sites, new implementation):**

- `AppStore` persistence: JSON file → Room + DataStore, with a one-time importer and error states.
  Keep the public action names (`addToCart`, `complete`, `settleBill`, …) so screens do not change.
- `model` money helpers: `Double` rupees → integer paise (or BigDecimal), keeping `inr`, `fmtQty`
  and `round2` signatures so UI code stays untouched.
- `Bill` model: add real timestamps, tax snapshots, discount kind/value, store snapshot,
  payment records. Keep old fields as derived display values where the UI reads them.
- `Stats.kt` data source: hard-coded ranges → queries over bills.
- Every simulated integration listed in section 9.3: replace the fake body, keep the screen,
  the states and the labels (then remove the "simulated" note only when the real thing works).
- `Settings.kt` update flow: constant → real GitHub check, with a proper state machine.
- Build file: signing config, R8 with serialization rules, Room/KSP, versionCode bump.

**Do not do:** rewrite the app in another architecture "for cleanliness", move screens to
navigation-compose, replace Material 3 with something else, restyle the design, rename the
package, or drop the prototype's density to make the code easier.

---

## 14. GitHub, announcements and updates

- Repo: https://github.com/itzSNSR/URbill (public, `main`, clean tree at handover).
  Commits: `060335a` UI testing build, `f3dda31` relaunch fix, `a77c8ef` build hash and release link.
- Release already published: **URbill v1.0 — UI Testing**, tag `v1.0-ui-testing`, pre-release,
  asset `URbill_v1.0_UI_Testing.apk` (11,410,648 bytes).
- APK SHA-256: `705242d86c5a34ae0374a09419dc596a894a6d30a3208560ee7a3d4dddb0e4f2`
- Signing certificate SHA-256: `5d4d5e626cf008fda72a515dad093016386f45370f1259459303c63595d0f787`
  (`CN=Android Debug` — the standard AOSP debug identity, not a production identity).

Announcements: today a bundled list in `model/Samples.kt` (`ANNOUNCEMENTS`) with read and cleared
ids in `AppState`. Production: host a small JSON file (repo `main` or release asset), cache it,
show cached data when offline, never fetch during billing, never show a modal popup, keep the
bell count and gear dot, keep "Got it", "Mark all read", per-card clear with Undo, and type and
priority chips. If an announcement carries an update, "View Update" opens the update page.

Update flow to build:

1. User taps Check for Update (Settings or About). Fetch the latest release from the GitHub API.
2. Compare `versionCode` (primary) and show versionName. States: idle, checking, up to date,
   available, offline, failed, downloading (progress), download failed, ready to install,
   invalid/incompatible.
3. Show installed version, new version, release notes, APK size, and a Download button.
4. Download the asset to app cache, verify size, `versionCode` and the signing certificate
   matches the installed app before offering install.
5. Install with `PackageInstaller` (or `ACTION_VIEW` on a FileProvider URI) after explicit
   confirmation. No silent install, no forced update, no auto-download on mobile data.
6. Keep "Open release page" as a fallback that opens the browser.

---

## 15. Signing, versioning and in-place updates

Facts you must respect:

- Package `com.snsr.urbill`, versionName `1.0`, versionCode `1`.
- The installed UI testing APK is signed with the **standard Android debug key**
  (`CN=Android Debug`, SHA-256 `5d4d…f787`).
- Android only installs over an existing app when the package, the signing certificate and a
  **higher or equal** versionCode match.

Therefore:

- **To update the tested APK in place**, the next build must be signed with the standard debug
  keystore (any AOSP debug keystore produces this same certificate) and must use
  `versionCode >= 2`. That is fine for internal testing only.
- **A production keystore cannot install over the debug-signed build.** The owner must uninstall
  the test build once, which deletes app data. Before that switch, provide a working export/backup
  and tell the owner the exact steps. Never do the uninstall yourself.
- Create the production keystore once, keep it outside the repository, back it up with the owner,
  and sign every future release with it. Store the passwords outside the repo.
- Keep `versionName` human-facing and `versionCode` strictly increasing. Define the scheme now
  (for example `versionCode = major*10000 + minor*100 + patch`) and document it.
- Do not commit `*.jks`, `*.keystore`, `local.properties`, `Builds/` or `build/`.
  `.gitignore` already covers them; keep it that way.
- Before a production release, enable R8, add keep rules for kotlinx.serialization and Room,
  check the APK with `apksigner verify` and `zipalign -c`, and record the SHA-256 in
  `IMPLEMENTATION_STATUS.md`.

---

## 16. Build instructions

Local build (Windows, Git Bash):

```bash
export JAVA_HOME="$LOCALAPPDATA/Java/jdk-21.0.13.1+2"
cd "D:/Projects/URbill"
./gradlew.bat :app:assembleDebug        # fast loop; install with adb install -r
./gradlew.bat :app:assembleRelease      # currently debug-signed, unminified
./gradlew.bat :app:testDebugUnitTest    # once tests exist
./gradlew.bat :app:lintDebug            # once you add the gate
```

Device check (only with the owner's phone connected and permission to install):

```bash
ADB="$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe"
"$ADB" devices
"$ADB" install -r "Builds/URbill_v1.0_UI_Testing.apk"
"$ADB" shell am start -n com.snsr.urbill/.MainActivity
```

Heavy builds (R8, full SDK, long test runs) may use the existing GitHub Codespace, **through the
CLI only, never the browser**. Turn it on only when needed and stop it afterwards.

```bash
gh auth status
gh codespace list
gh codespace ssh -c <name>              # then work in /workspaces/URbill
gh codespace cp -e "remote/path" "local/path"
gh codespace stop -c <name>
```

Remote setup that is known to work:

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export ANDROID_HOME=$HOME/android-sdk
export PATH=$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH
git pull
./gradlew :app:assembleRelease
```

Notes: the default remote Java is 25 and breaks AGP; export JDK 21. `gh codespace cp` needs
absolute remote paths. The Codespace clones the repo, so push your work first (only when the
owner asks you to commit and push).

---

## 17. Testing requirements

There are no tests today. Add them as you change behaviour, not at the end.

Unit (JVM, fast, must pass on every build):

- Money: paise conversion, rounding, Indian formatting, no float drift.
- Line total: plain, weighted, exact-quantity rule, custom total, edited rate with rules.
- Cart merge rules, quantity steps, zero-removal.
- Discount percent/flat, clamp to subtotal, 100 % limit.
- Tax: zero, one, two, after discount, snapshotted per bill.
- Totals: subtotal → discount → tax → total for a table of cases including 0.005 rounding.
- Bill numbering: sequence, prefix change, imported history, uniqueness.
- Status transitions: cash, UPI confirm, credit 0/part/full, settle, cancel.
- Archive: hidden from list, present in statistics, unarchive, delete rules.
- Room: insert/read/update bills with lines, migration from JSON importer, idempotent re-import.

Instrumented / Compose UI (a small, focused set):

- Onboarding to first bill.
- Add weighted product, change quantity in the sheet, checkout cash, receipt shows the right total.
- Credit bill, part payment, settle from History, status changes.
- Archive with swipe, Undo, archived list.
- Theme switch keeps the receipt white.
- Barcode billing toggle changes the bottom bar and keeps all four tabs.
- Rotation and process death keep the cart and the draft-safe state.
- Update flow state machine with a fake API.

Manual (before any release, on a real phone, with `TEST_PLAN.md` extended):

- Every screen in section 7, in light, dark and AMOLED.
- 200 % font scale, small screen, long product names, long bills (100+ lines), 2,000 bills.
- Airplane mode: billing, receipts, history, restore from a local file all still work.
- Camera permission allow/deny, no camera, torch.
- PDF open in a viewer, share to WhatsApp, print to a real printer if available.
- Install an update over the previous build with a higher versionCode.
- Force stop, low storage, corrupt backup file, wrong password.

Performance targets: product search and category switch under 100 ms with 5,000 products;
History scroll smooth with 5,000 bills; bill save under 150 ms; app cold start under 2 s on a
mid-range phone. Measure, do not guess, and record numbers in `IMPLEMENTATION_STATUS.md`.

---

## 18. Security, data preservation, release rules

- Billing data is the owner's business record. Never delete, rewrite or "clean up" real data
  without an explicit instruction and a backup.
- Backups must be restorable, versioned, checksummed, and tested by restoring on a clean install.
- Do not add analytics, ads, trackers or accounts. No telemetry of bill contents.
- Network use is limited to the GitHub announcement/update endpoints. Declare `INTERNET` only for
  that, and keep every billing path offline.
- Never log bill contents, customer phone numbers or signatures.
- Validate everything imported from a file: counts, types, money ranges, duplicate ids, unknown
  units. Fail with a clear message, not a crash.
- Keep the signature drawing local. If you encrypt backups, derive the key from the owner's
  password and never store it.
- Release only after: unit + instrumented tests pass, lint has no new errors, manual plan passes,
  versionCode is bumped, signed with the intended key, APK verified, notes and changelog written,
  SHA-256 recorded.
- Publish as a GitHub release only when the owner asks. Pre-releases for testing builds,
  full releases for production builds.

---

## 19. Structured implementation order

Do not jump ahead. Each phase ends with a gate; do not start the next phase until the gate passes.

**Phase 0 — Baseline (no feature work)**
Read this file and the five prototype documents. Build debug, install on the owner's phone only
if allowed, open every screen, take screenshots, write a one-page baseline of visual defects into
`IMPLEMENTATION_STATUS.md`. Run the existing `TEST_PLAN.md` once and record failures.
Gate: you can list every screen, every simulated label and every crash you saw.

**Phase 1 — Data foundation (the real risk)**
Add Room, DataStore, integer money, real timestamps, bill tax snapshots, uniqueness constraints.
Write the JSON importer with tests. Keep every screen working against the new store through the
same `AppStore` action names. Add atomic, transactional writes and a visible failure path.
Gate: identical UI, data survives kill/relaunch/migration, 2,000-bill and 5,000-product
performance measured, importer tested on a copy of a real device file.

**Phase 2 — Correctness bugs**
Fix 11.1 and 11.2 completely: receipt taxes, dates and day groups, bill numbers, discount kind,
default category, duplicate barcodes, scanner link/create, offer rules with edited rates,
zero-price guard, round-up chips, dead routes, double scan chip. Add the missing History
multi-select and bulk archive/export.
Gate: unit tests cover each fixed rule; manual pass on the affected screens.

**Phase 3 — Platform features that make it a billing app**
Real camera scanning (CameraX + ML Kit), real product images (picker, crop, storage, Coil),
real PDF for three templates and four paper sizes, real share, real print (framework first,
Bluetooth ESC/POS second), real backup/restore through SAF, real import/export (JSON, CSV, XLSX,
PDF report, ZIP). Remove each "simulated" label only when its real path passes a manual test.
Gate: a bill can be scanned, saved, exported to PDF, shared and printed with the radio off.

**Phase 4 — Network features, still user-controlled**
Announcements from a cached JSON source. Update check against GitHub Releases, download with
progress, version and signature validation, PackageInstaller install, all states from section 14.
Add `INTERNET`, FileProvider, `REQUEST_INSTALL_PACKAGES`, backup rules.
Gate: an update installs over the previous build in place, and a bad or tampered file is rejected.

**Phase 5 — Statistics, language, accessibility, polish**
Replace hard-coded statistics with real queries and real ranges, including archived bills,
refunds, discounts and profit only when cost exists. Empty and error states for every list.
Bundle Inter with Malayalam and Devanagari fallbacks, add `values-ml` and `values-hi`. Audit
touch targets, content descriptions, font scale, reduced motion, landscape.
Gate: statistics match a hand-calculated fixture; 200 % font scale has no clipped control.

**Phase 6 — Release engineering**
Production keystore (with the owner), signing config from a local properties file outside git,
increasing versionCode, R8 with keep rules, lint gate, CI build, release notes template,
`CHANGELOG.md`, `IMPLEMENTATION_STATUS.md`, `TEST_PLAN.md` updated. Explain the one-time uninstall
needed to move from the debug-signed test build to the production key.
Gate: a signed release APK verifies, installs on a clean phone, and the whole manual plan passes.

**Phase 7 — Handover**
Final report: APK path, size, SHA-256, signing fingerprint, package, versionName, versionCode,
release link, completed features, remaining simulated items (should be none in production
paths), known issues, and the manual checklist result.

---

## 20. Definition of done

The app is production-ready when all of these are true:

1. No screen, flow or visual decision from the prototype is missing or restyled without approval.
2. No "simulated" label remains on a feature that is part of real billing, because the feature is
   real. Any remaining simulated item is explicitly accepted by the owner.
3. Bills, products, categories, taxes and payments are stored in a typed local database with
   migrations, and no crash or schema change can silently reset data.
4. Money is exact. Receipts, history and statistics agree with each other for the same bill.
5. The receipt is always white, correct for all three templates and four paper sizes, and can be
   saved, shared and printed.
6. Billing, receipts, history, items and statistics work with no network.
7. Updates are user-initiated, versionCode-checked, signature-checked and install in place.
8. Tests exist for the money, totals, taxes, numbering, status and storage rules; they pass.
9. A signed release exists with a documented key, version scheme, SHA-256 and release notes.
10. The final report states exactly what was verified on a device and what was not.

---

## 21. Working rules for you, the agent

- Keep the owner's existing files, branches and phone state. Do not push, deploy or publish
  unless asked.
- Ask only when you cannot continue without information. Otherwise choose, state the choice, and
  continue.
- After each phase, write a short status into `IMPLEMENTATION_STATUS.md` with what changed,
  what you verified and what you could not verify.
- Say clearly when you did not look at a screen. A build passing is not a UI test.
- When a fix changes a rule from section 8, update this file and `AGENTS.md` in the same change.
- Do not remove a simulated label to make the app look finished. Remove it only when the real
  path works and was tested.
- Keep the code small and plain. Follow the existing file layout, naming and component kit.
