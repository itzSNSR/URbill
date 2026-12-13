# URbill update feature — handover folder

Everything a new AI or developer needs to make the in-app **Check for update** work for real.
This folder is self-contained. It does not change the app by itself.

## What is already true

| Item | Value |
| --- | --- |
| Package | `com.snsr.urbill` (never change) |
| Installed test build | `1.4.1`, versionCode `6`, signed with the debug key `3aaf…04ed` |
| Testing pre-release | `v1.4-testing` — https://github.com/itzSNSR/URbill/releases/tag/v1.4-testing |
| New release keystore | `signing/urbill-release.jks` (created on this computer) |
| Key alias | `urbill` |
| Key validity | until 2054 |
| Key certificate SHA-256 | `5C:78:2C:4A:7A:B2:D0:FB:46:9D:14:BF:28:11:3A:7E:B8:41:AE:90:8E:B7:F7:2A:AB:E7:3F:E7:4C:E4:B4:78` |
| Passwords | `keystore.properties` at the project root (gitignored) |
| Next versionCode | `7` |
| Next versionName | `1.4.2` |

Note on the testing channel: the published testing APKs are **release-variant builds signed with
the debug key**, not production-signed builds. Debug variant builds get the package
`com.snsr.urbill.debug` from `applicationIdSuffix`, which the update eligibility check rejects,
so a release build signed with the debug key is what the testing channel ships. Its
`certSha256` in `update.json` must therefore be the debug certificate
`3aaf2b8094cf222cabdd68060b7cc5d5abdf1786b79fdac8c644b880cde104ed`, not the production one.
`minVersionCode` stays `0` so the channel is never blocked. The production channel and this
testing channel must stay separate.

**Back up `signing/urbill-release.jks` and `keystore.properties` now.**
Keep them outside the repository. If they are lost, no installed user can update without uninstalling.

### One uninstall, then updates work

The old v1.2 uses the old debug key. A release built with the new release key cannot install over
it. Uninstall v1.2 once, install the production APK, and from then on every release signed with
the same key installs as a normal update. This is expected and happens once. The debug-signed
testing channel is separate and never needs that uninstall, because it keeps using the debug key.

Do not change the package name. Do not create a second keystore.

## How the check works

1. The app reads one small JSON file from the repository:
   `https://raw.githubusercontent.com/itzSNSR/URbill/main/UPDATE_FEATURE/update.json`
2. It compares `versionCode` with the installed package. Version names are display only.
3. If the hosted code is higher, the page shows the version, notes, size, SHA-256,
   a **Download and verify APK** button and an **Open release page** button.
4. The download is accepted only if the file's **SHA-256 and size** match the JSON, and the APK's
   **package name, versionCode and signing certificate** match what is installed. Any mismatch
   aborts the download with the reason shown in the app.
5. Only after that does an **Install update** button appear, which hands the file to Android's own
   installer. The app **never installs silently** and never bypasses signature verification.
6. GitHub release assets redirect to `release-assets.githubusercontent.com`; that host is in the
   allowlist (`ASSET_HOSTS` in `data/Update.kt`) beside `github.com` and
   `objects.githubusercontent.com`. A redirect to any other host is rejected.
7. A check runs only when the user taps the button. There is no background download or install.

### Why a JSON file and not the GitHub Releases API

- Unauthenticated GitHub API calls are limited to **60 per hour per IP**.
  Source: https://docs.github.com/en/rest/using-the-rest-api/rate-limits-for-the-rest-api
- `/releases/latest` **ignores pre-releases**. URbill publishes pre-releases.
- A raw file has no API rate limit and gives exactly the fields the app needs.
  It is served through GitHub's CDN, so a change can take a few minutes to appear.
- Release assets can be large; GitHub allows files up to 2 GiB per asset.
  Source: https://docs.github.com/en/repositories/releasing-projects-on-github/about-releases

You can move to the GitHub API later, but then handle pre-releases, rate limits, ETag caching
and error states. The JSON file is simpler and more reliable for this app.

## Folder map

```
UPDATE_FEATURE/
  README.md                  This file
  CHECKLIST.md               Step-by-step tick list
  update.json                The file the app downloads (edit through release.ps1)
  code/
    UpdateChecker.kt         Network + version compare + cache
    UpdateSettingsPage.kt    Real update screen (uses the existing UI kit)
    MainActivity-snippet.kt  Quiet daily check
    AndroidManifest-snippet.xml  INTERNET permission
    app-build.gradle.kts     Full Gradle file with release signing
  scripts/
    keystore-setup.ps1       Creates the keystore once (already done here)
    release.ps1              Build, sign, write update.json, publish
```

## Step 1 — add the code

1. Copy `code/UpdateChecker.kt` to `app/src/main/java/com/snsr/urbill/update/UpdateChecker.kt`.
2. Copy `code/UpdateSettingsPage.kt` to `app/src/main/java/com/snsr/urbill/screens/UpdateSettingsPage.kt`.
3. Add this line to `app/src/main/AndroidManifest.xml`, above `<application>`:

   ```xml
   <uses-permission android:name="android.permission.INTERNET" />
   ```

4. In `Settings.kt`, change the update route:

   ```kotlin
   "update" -> UpdateSettingsPage(onBack = { store.pop() })
   ```

5. Delete the old private `UpdatePage(store)`, `REMOTE_VERSION_CODE` and `REMOTE_VERSION_NAME`.
   The old page uses fixed demo values and must not stay.
6. In the Settings home, change the row subtitle from
   `"Optional · GitHub releases"` to `"GitHub releases · real check"`.
7. No background or quiet check is added: the shipped build checks only when the user taps
   the button, so nothing is downloaded without an explicit action.
8. Replace `app/build.gradle.kts` with `code/app-build.gradle.kts`, or copy only the
   `Properties`, `signingConfigs` and `buildTypes` parts. Keep the current dependencies.

## Step 2 — build and sign

The keystore already exists on this computer. Do not run `keystore-setup.ps1` again.
A new key would break updates for everyone.

```bash
export JAVA_HOME="$LOCALAPPDATA/Java/jdk-21.0.13.1+2"
./gradlew :app:compileDebugKotlin
./gradlew :app:assembleRelease
```

Check the signer:

```bash
"$LOCALAPPDATA/Android/Sdk/build-tools/35.0.0/apksigner.bat" verify --print-certs \
  app/build/outputs/apk/release/app-release.apk
```

It must show `CN=URbill, OU=SNSR, O=SNSR` and the certificate SHA-256 from the table above.
If it shows `CN=Android Debug`, Gradle did not find `keystore.properties`. Stop and fix it.

## Step 3 — publish

1. Raise `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Run:

   ```powershell
   powershell -ExecutionPolicy Bypass -File UPDATE_FEATURE\scripts\release.ps1 -SkipPublish
   ```

   This builds, copies the APK to `Builds/`, prints the SHA-256 and writes `update.json`.
3. Test the APK locally.
4. Publish when ready:

   ```powershell
   powershell -ExecutionPolicy Bypass -File UPDATE_FEATURE\scripts\release.ps1
   ```

   This commits `update.json`, pushes `main`, creates the tag
   `v<versionName>-ui-testing`, and creates a GitHub pre-release with the APK asset.
5. Wait a few minutes for the raw file cache, then use **Check for update** in the app.

The APK asset name in the release must match the name in `update.json` exactly.
The script keeps them in sync.

## Step 4 — test the update path

Use two builds with the new key:

1. Install build A (`versionCode` 4).
2. Build and install build B (`versionCode` 5) over A. It must install without an uninstall.
3. With B installed, set `update.json` to 6 on GitHub. Check for update: it must show 6.
4. Set it to 4. Check again: it must say "latest".
5. Airplane mode: check must show a network error, not a crash.
6. Kill and reopen: the last check time and state must stay.

Never test the update path by lowering `versionCode`. Android refuses downgrades.

## Rules

- Keep `versionCode` strictly increasing: 4, 5, 6, … No reuse.
- `versionName` and `update.json` must agree.
- Same package name forever.
- Same keystore for every release forever.
- Never commit `signing/`, `keystore.properties`, passwords or tokens.
- No automatic install, no forced update, no silent download.
- Keep `update.json` valid and small. A broken file stops every check.
- Simulated labels stay until a real feature replaces them. This update check is real.

## If something fails

| Symptom | Cause | Fix |
| --- | --- | --- |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | Different signing key | Re-sign with the same keystore. Never uninstall for the owner without approval. |
| Check says "Cannot reach GitHub" | No internet, wrong URL, or the file is missing | Open the URL in a browser. Fix the path or connection. |
| Check always says "latest" | `versionCode` in JSON is not higher | Raise it. Remember the CDN cache. |
| Release install works but update check fails | JSON not on `main` | Commit `UPDATE_FEATURE/update.json` to `main`. |
| Signer is `Android Debug` | `keystore.properties` not found | Put it at the project root with the correct paths. |
