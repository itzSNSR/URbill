# AGENTS.md

## What this repository is

URbill 1.5 is the current production release (tag `v1.5`, versionCode 7), signed with the permanent
release key. Older `-testing` tags were debug-signed and cannot be updated in place; see
`MIGRATION_v1.5.md`. A native Android app in Kotlin and Jetpack Compose.
The app started from the approved React prototype in `URbill UI/` and has no WebView.
Physical device checks are still pending; see `DEVICE_TEST_CHECKLIST.md`.

- Application: URbill
- Branding: URbill by SNSR
- Developer: SNSR
- Package: `com.snsr.urbill`
- Version name: `1.5`
- Version code: `7`
- Minimum Android: 8.0 (API 26)
- Target Android: 15 (API 35)
- Font: Inter, bundled (SIL Open Font License)

## Rules

1. Do not replace Compose screens with a WebView.
2. Do not simplify or remove an approved screen without permission.
3. The receipt is always white, in every theme.
4. **Light theme is the default** on a fresh install. Themes: Light, Dark, Follow system, AMOLED.
5. **Grid is the default billing layout.** The app remembers the last List/Grid choice. There is no layout setting in Settings; the switch sits on the Billing tab.
6. Barcode billing is off by default, so the bottom bar has four equal tabs.
7. Stock tracking is off by default. Stock is information only. It never blocks a bill, and it can go below zero.
8. Discount is off for every new bill. Receipt logo is off by default. No tax or charge is on by default.
9. Taxes and additional charges are user-defined (fixed, percentage or manual). There is no fixed "first tax" or "second tax". A bill keeps its own saved charge names, methods and amounts.
10. Every simulated feature must say that it is simulated in the app.
11. Every update path must compare `versionCode`. A newer build installs over an older build only with the same signing key.
12. Never commit keys, keystores, tokens, passwords, `local.properties` or build output.
13. Keep UI text short. English is the development language.
14. Change shared components in `ui/Kit.kt` and `ui/Theme.kt`, not one screen at a time.

## Source layout

```
app/src/main/java/com/snsr/urbill/
  MainActivity.kt        App root, intro animation, app shell, bottom nav, brand mark
  model/                 Data classes, samples, money helpers
  state/AppStore.kt      Persisted state, routes, actions
  ui/Theme.kt            Colour tokens, themes, Inter typography
  ui/Kit.kt              Shared buttons, bars, fields, sheets, dialogs, cards, nav
  screens/               One file per screen area
    Billing.kt           Billing tab, quantity sheet, categories
    Checkout.kt          Cart, totals, checkout, UPI, complete
    Receipts.kt          Receipt document, share sheet, signature
    History.kt           History, bill detail, archived, import/export
    Items.kt             Items tab, product editor, stock, images
    Stats.kt             Statistics tab, real saved-bill figures
    Scanner.kt           Camera barcode scanner and scan corrections
    Onboarding.kt        Welcome, setup, sample choice, restore
    Settings.kt          Settings pages, charges, announcements, about, update
    Tutorials.kt         Coach-mark overlay
    Host.kt              Sheet and dialog host
    Util.kt              Small text helpers
```

## State

Business data is stored in Room schema 4. Legacy prices default to INR. Bill, product and fixed-charge snapshots preserve currency and precision. Backups write format 2 and read formats 1 and 2. A serializable settings blob is kept in DataStore.
The legacy v1.2 JSON is read once for migration. The full backup ZIP contains Room records,
the ledger, settings, drafts, counters, logo, signature and product pictures.
A corrupt legacy file is copied aside before a fresh state is used.
UI-only state (navigation stack, sheet, dialog, snackbar, tutorial, update, backup) lives in `AppStore`
and is not saved.

Uploaded images are copied into app storage and are included in backups.

## Build

```bash
export JAVA_HOME=/path/to/jdk-21
./gradlew :app:assembleDebug     # fast UI build, package .debug
./gradlew :app:assembleRelease   # production signing only when keystore.properties exists
./gradlew -PurbillUnsigned :app:assembleRelease  # unsigned, for remote build + local signing
```

Production signing uses `signing/urbill-release.jks`, alias `urbill`, from the gitignored
`keystore.properties`. A release build never falls back to the debug key. Remote Codespace builds
are unsigned and are signed locally. Do not upload the keystore or properties file.

## Languages

`app/src/main/res/values/strings.xml` and `values-ml`, `-hi`, `-ta`, `-te`, `-ar`, `-es`, `-fr`
hold 332 translated UI strings from `URbill_UI_Translations.md`.

Each locale also has 57 Section 8 labels in `section8.xml`.
Shared components and many screen labels resolve through `ui/LocalizedStrings.kt` and `tr()`.
Some dynamic messages, long help text, errors and accessibility labels are still English and
must be moved to resources before claiming complete translation. Arabic sets a right-to-left
layout direction. Receipt document text stays English by design.

## Before a production release

- Keep `signing/urbill-release.jks` and `keystore.properties` out of Git and off remote builders.
- Sign with the same key as every future release.
- Compare `versionCode` in the update check.
- Run `DEVICE_TEST_CHECKLIST.md` on a real phone.
- Move the remaining hard-coded UI text to string resources and review every translation.
- Do not publish `Builds/URbill_v1.3_Migration_DebugSigned.apk`; it is only a data-migration bridge.
