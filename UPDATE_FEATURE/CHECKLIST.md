# Update feature checklist

Use this list in order. Do not skip the signing step.

## One-time setup

- [ ] `signing/urbill-release.jks` exists (already created on this computer).
- [ ] `keystore.properties` exists and is gitignored.
- [ ] The keystore and properties file are backed up in two safe places.
- [ ] You accept that the first build signed with this new key needs one uninstall on the phone.
- [ ] After that uninstall, every future build uses this same key.

## Code

- [ ] Update code is in `data/Update.kt` and `screens/UpdateScreens.kt`.
- [ ] `INTERNET` and `ACCESS_NETWORK_STATE` permissions are in `AndroidManifest.xml`.
- [ ] Settings opens the real update page for the `"update"` route.
- [ ] Old simulated update constants, dialogs and routes are removed.
- [ ] The update check is **manual only**. There is no automatic release poll.
- [ ] Debug builds cannot install the production APK.
- [ ] `app/build.gradle.kts` uses `keystore.properties` for the production build.
- [ ] `versionCode` increased. It must be higher than the installed build.
- [ ] `versionName` matches `update.json`.

## Build

- [ ] `gradlew :app:assembleRelease` passes.
- [ ] `apksigner verify --print-certs` shows certificate `5C:78:…:B4:78`.
- [ ] APK copied to `Builds/`.
- [ ] `update.json` has the same versionCode and versionName as the APK.
- [ ] `update.json` is committed to `main` (the app downloads it from `main`).

## Publish

- [ ] Tag created: `v<versionName>-ui-testing`.
- [ ] Pre-release created on GitHub.
- [ ] APK uploaded as a release asset with the exact name used in `apkUrl`.
- [ ] `apkUrl` opens the file in a browser.
- [ ] `releaseUrl` opens the release page.

## Test on a phone

- [ ] Install the previous build.
- [ ] Install the new build over it with the same signing key.
- [ ] Open Settings → Check for update. It must say "latest".
- [ ] Raise `versionCode` in `update.json` by one on GitHub (test only).
- [ ] Check again. It must show "Update found" and the version.
- [ ] Tap Download. It must show size/hash verification before the Android install prompt.
- [ ] Android must ask for install approval. URbill must never install silently.
- [ ] Turn on airplane mode. Check again. It must show a clear network error, not a crash.
- [ ] Kill and reopen the app. The saved last result and time must show.
- [ ] Confirm the app checks only when the owner taps Check for update.

## Rules

- [ ] Never commit `signing/`, `keystore.properties`, passwords or tokens.
- [ ] Never change the package name.
- [ ] Never reuse a versionCode.
- [ ] Never sign a release with the debug key after this migration.
- [ ] Never add automatic APK installation. The user installs the file.
- [ ] Keep `update.json` small and valid JSON. A broken file stops every update check.
