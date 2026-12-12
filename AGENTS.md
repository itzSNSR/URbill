# AGENTS.md

## What this repository is

URbill v1.0 UI testing build. A native Android app in Kotlin and Jetpack Compose.
The app recreates the approved React prototype in `URbill UI/` without a WebView.

- Application: URbill
- Branding: URbill by SNSR
- Developer: SNSR
- Package: `com.snsr.urbill`
- Version name: `1.0`
- Version code: `1`
- Minimum Android: 8.0 (API 26)
- Target Android: 15 (API 35)

## Rules

1. Do not replace Compose screens with a WebView.
2. Do not simplify or remove an approved screen without permission.
3. The receipt is always white, in every theme.
4. Dark theme is the default. Barcode billing is off by default, so the bottom bar has four equal tabs.
5. Every simulated feature must say that it is simulated in the app.
6. Every update path must compare `versionCode`. A newer build installs over an older build only with the same signing key.
7. Never commit keys, keystores, tokens, passwords, `local.properties` or build output.
8. Keep small English in UI text. Use short sentences.

## Source layout

```
app/src/main/java/com/snsr/urbill/
  MainActivity.kt        App root, route host, splash
  model/                 Data classes, samples, money helpers
  state/AppStore.kt      Persisted state, routes, actions
  ui/Theme.kt            Colour tokens, themes, accents
  ui/Kit.kt              Shared buttons, bars, fields, sheets, dialogs
  screens/               One file per screen area
    Billing.kt           Billing tab, quantity sheet, categories
    Checkout.kt          Cart, checkout, UPI, complete
    Receipts.kt          Receipt document, share sheet, signature
    History.kt           History, bill detail, archived, import/export
    Items.kt             Items tab, product editor, images
    Stats.kt             Statistics tab
    Scanner.kt           Simulated scanner
    Onboarding.kt        Welcome, setup, sample choice, restore
    Settings.kt          Settings pages, announcements, about, update
    Tutorials.kt         Coach-mark overlay
    Host.kt              Sheet and dialog host
    Util.kt              Small text helpers
```

## State

`AppState` is serializable and saved to `filesDir/urbill_state.json` with a 300 ms delay.
UI-only state (navigation stack, sheet, dialog, snackbar, tutorial, update, backup) lives in `AppStore` and is not saved.

## Build

```bash
export JAVA_HOME=/path/to/jdk-21
./gradlew :app:assembleDebug     # fast UI build
./gradlew :app:assembleRelease   # signed with the debug key in this repo
```

The release build is signed with the standard **debug** key. It is not the production URbill signing identity.

## Before a production release

- Create a real release keystore and keep it out of the repository.
- Sign with the same key as every future release.
- Compare `versionCode` in the update check.
- Replace simulated features with real integrations only after approval.
