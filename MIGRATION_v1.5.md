# Moving from a testing build to URbill 1.5

URbill 1.5 (versionCode 7) is the first **production** release. It is signed with the permanent
URbill release key:

```
SHA-256  5C:78:2C:4A:7A:B2:D0:FB:46:9D:14:BF:28:11:3A:7E:B8:41:AE:90:8E:B7:F7:2A:AB:E7:3F:E7:4C:E4:B4:78
```

Every testing build released so far (`v1.0-ui-testing`, `v1.4-testing`, and the internal 1.5
testing APK) was signed with a **debug** certificate:

```
SHA-256  3AAF2B8094CF222CABDD68060B7CC5D5ABDF1786B79FDAC8C644B880CDE104ED
```

Android installs an update over an existing app only when the package name **and** the signing
certificate match. A debug-signed testing install therefore cannot accept the production APK, and
the production APK cannot accept a debug-signed update. This is enforced by the platform, not by
URbill, and there is no supported way to relax it.

The app also blocks this itself. `UpdateCenter.eligibility()` refuses any offer when the installed
package is not the production package, and `UpdateCenter.verifyApk()` compares the installed
certificate with the certificate inside the downloaded file before it hands the file to the
installer. A testing install is told:

> This is a testing build. It cannot install the production APK. Install the production app to
> receive updates.

No automatic migration is attempted, and the app never uninstalls itself or clears its own data.

## Your data is not lost

Shop data lives in three places, all of which survive an uninstall only through a backup:

- Room database — bills, payments, ledger, products, stock
- DataStore — settings and preferences
- App files — receipt logo, signature image, product pictures

Export a backup **before** you uninstall. The backup is a single ZIP that contains all of the above.

## Steps

1. **Update the testing app first if it is older than 1.4.1.** Backups written by very old builds
   are still readable, but the newest backup code is in 1.4.1+.
2. **Export a backup.** Open **Settings → Backup → Export backup** and save the ZIP somewhere
   outside the app — Google Drive, a computer, or a USB drive. Confirm the file exists and is not
   zero bytes.
3. **Write down the backup location.** You will need it in step 7.
4. **Uninstall the testing build.** Long-press the URbill icon → **App info** → **Uninstall**.
   This is the only step that removes app data, which is why step 2 comes first.
5. **Download the production APK** from
   [the v1.5 release](https://github.com/itzSNSR/URbill/releases/download/v1.5/URbill_v1.5.apk).
   Verify the SHA-256 if you want to be certain:
   `c7b97ae7922b928b2acd2b99f5a5a061870e0bced503e689bbf83042539abb79`.
6. **Install it.** Allow installing from this source when Android asks.
7. **Restore the backup.** On the welcome screen choose **Restore**, or open
   **Settings → Backup → Restore backup** and pick the ZIP from step 2. Check that your bills,
   products and settings are back before you rely on the app.
8. **Turn on update checks.** Open **Settings → About → Check for updates** once. From v1.5 onward
   every future release uses the same production key, so updates install in place and keep your
   data without any of these steps.

## Recovering if you uninstalled without a backup

An uninstalled app's private storage is deleted by Android and cannot be recovered by URbill. If the
phone has a device-level Google backup or a manufacturer cloud backup that included URbill, restoring
it may bring the database back; this is not guaranteed and is outside the app's control.

If the shop data exists in a v1.2-era JSON export, 1.5 still imports it once on setup. Restoring a
full ZIP backup is the recommended path.

## For reference

| Build | Certificate | Installs over production 1.5? |
| --- | --- | --- |
| URbill 1.5 (7) production | `5C:78:2C:4A:…:E4:B4:78` | Yes — same key, future releases |
| Internal 1.5 (7) testing | `3A:AF:2B:80:…:E1:04:ED` (debug) | No |
| 1.4.1 (6) testing | debug | No |
| 1.4 (5) testing | debug | No |
| 1.3 (4) production testing | production | Yes |

`Builds/URbill_v1.3_Migration_DebugSigned.apk` is a data-migration bridge only and is intentionally
not published.
