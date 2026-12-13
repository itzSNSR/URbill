package com.snsr.urbill.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.snsr.urbill.data.UpdateCenter
import com.snsr.urbill.state.AppStore
import com.snsr.urbill.ui.*
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/* ------------------------------------------------------------------ */
/* Android notification permission                                    */
/* ------------------------------------------------------------------ */

private fun notificationsAllowed(context: android.content.Context): Boolean {
    if (Build.VERSION.SDK_INT >= 33 &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED
    ) return false
    return NotificationManagerCompat.from(context).areNotificationsEnabled()
}

/**
 * The owner controls Android notifications separately from the in-app announcement list.
 * Without permission the app still shows every announcement; it just stays silent outside.
 */
@Composable
fun NotificationPermissionCard() {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(notificationsAllowed(context)) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        allowed = notificationsAllowed(context)
    }
    CardBox {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Notifications, contentDescription = null, tint = U.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Android notifications"), fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = U.ink)
                Text(
                    if (allowed) "Allowed · new announcements can show outside the app" else "Blocked · announcements stay inside the app",
                    fontSize = 12.sp, color = U.ink3
                )
            }
        }
        if (!allowed) {
            Spacer(Modifier.height(10.dp))
            if (Build.VERSION.SDK_INT >= 33) {
                Btn("Allow notifications", { permission.launch(Manifest.permission.POST_NOTIFICATIONS) }, full = true, size = BtnSize.SM)
            } else {
                Btn("Open notification settings", {
                    try {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } catch (_: Exception) {
                        allowed = notificationsAllowed(context)
                    }
                }, full = true, size = BtnSize.SM, variant = BtnVariant.OUTLINE)
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/* Update check and verified download                                 */
/* ------------------------------------------------------------------ */

@Composable
fun UpdateSettingsPage(store: AppStore) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { UpdateCenter.init(context) }

    val state = UpdateCenter.state
    val remote = UpdateCenter.info
    val installedCode = UpdateCenter.installedCode(context)
    val installedName = UpdateCenter.installedName(context)
    var downloaded by remember(remote?.versionCode) { mutableStateOf<File?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableIntStateOf(0) }

    fun open(url: String) {
        if (!UpdateCenter.safeHttps(url, setOf("github.com"))) {
            localError = "This release does not have a safe GitHub link."
            return
        }
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            localError = "No app on this phone can open the link."
        }
    }

    ScreenScaffold(
        title = "Check for update",
        sub = "GitHub releases · real check",
        onBack = store::pop
    ) {
        Column(Modifier.padding(horizontal = 14.dp)) {
            Spacer(Modifier.height(10.dp))
            CardBox {
                Text(tr("Installed version"), fontSize = 12.5.sp, color = U.ink3)
                Text("$installedName · versionCode $installedCode", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = U.ink)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (context.packageName == UpdateCenter.PRODUCTION_PACKAGE)
                        "This is the production app. A newer APK must use the same package and signing key."
                    else
                        "This is a testing build with package ${context.packageName}. It cannot install the production APK.",
                    fontSize = 12.sp, lineHeight = 17.sp, color = U.ink3
                )
            }

            Spacer(Modifier.height(14.dp))
            when (state) {
                "checking" -> CardBox {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = U.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(tr("Checking GitHub…"), fontSize = 14.sp, color = U.ink)
                    }
                    Spacer(Modifier.height(10.dp))
                    ProgressBar(70)
                }

                "error" -> CardBox {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = U.warn, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(tr("Check failed"), fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = U.ink)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(UpdateCenter.error ?: "The update check failed.", fontSize = 12.5.sp, lineHeight = 17.sp, color = U.ink2)
                }

                "available" -> remote?.let { update ->
                    CardBox {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TagChip("Update found", "green")
                            Spacer(Modifier.weight(1f))
                            Text("v${update.versionName}", fontSize = 12.5.sp, color = U.ink3)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("URbill ${update.versionName} is available", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = U.ink)
                        Text("versionCode ${update.versionCode} · newer than $installedCode", fontSize = 12.5.sp, color = U.ink3)
                        if (update.notes.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(update.notes.take(1200), fontSize = 12.5.sp, lineHeight = 18.sp, color = U.ink2)
                        }
                        Spacer(Modifier.height(8.dp))
                        if (update.sizeBytes > 0) Text("Size ${sizeLabel(update.sizeBytes)}", fontSize = 11.5.sp, color = U.ink3)
                        if (update.sha256.isNotBlank()) {
                            Text("SHA-256 ${update.sha256.take(16)}…", fontSize = 11.5.sp, color = U.ink3)
                        }
                        if (UpdateCenter.cached) {
                            Spacer(Modifier.height(6.dp))
                            NoteBox("This is the saved result from the last check. Tap Check for update to refresh.", icon = Icons.Filled.Info)
                        }
                        Spacer(Modifier.height(10.dp))
                        val blocked = UpdateCenter.blockingReason(context, update)
                        if (blocked == null) {
                            if (downloaded == null) {
                                Btn(
                                    if (UpdateCenter.downloading) "Downloading… ${UpdateCenter.downloadProgress}%" else "Download and verify APK",
                                    {
                                        localError = null
                                        progress = 0
                                        scope.launch {
                                            val result = UpdateCenter.download(context) { progress = it }
                                            result.onSuccess {
                                                downloaded = it
                                                store.toast("Update downloaded and verified")
                                            }.onFailure {
                                                localError = it.message ?: "The APK download failed."
                                                store.toast(localError!!)
                                            }
                                        }
                                    },
                                    full = true, icon = Icons.Filled.Download, enabled = !UpdateCenter.downloading
                                )
                                if (UpdateCenter.downloading) {
                                    Spacer(Modifier.height(8.dp))
                                    ProgressBar(UpdateCenter.downloadProgress)
                                }
                            } else {
                                NoteBox("The APK matches the published SHA-256, package, versionCode and this app's signing key.", tone = "green", icon = Icons.Filled.CheckCircle)
                                Spacer(Modifier.height(8.dp))
                                Btn("Install update", {
                                    UpdateCenter.install(context, downloaded!!)
                                        .onSuccess { store.toast("Installer opened") }
                                        .onFailure {
                                            localError = it.message ?: "The installer did not open."
                                            store.toast(localError!!)
                                        }
                                }, full = true, icon = Icons.Filled.SystemUpdate)
                                Spacer(Modifier.height(6.dp))
                                Text(tr("Android asks you to confirm the install. URbill never installs silently."), fontSize = 11.5.sp, color = U.ink3)
                            }
                        } else {
                            NoteBox(blocked, "amber", Icons.Filled.Info)
                        }
                        if (update.releaseUrl.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Btn("Open release page", { open(update.releaseUrl) }, full = true, variant = BtnVariant.OUTLINE)
                        }
                    }
                }

                "latest" -> CardBox {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = U.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(tr("You have the latest version"), fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = U.ink)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(tr("No build with a higher versionCode was found."), fontSize = 12.5.sp, color = U.ink3)
                }

                else -> CardBox {
                    Text(tr("Tap Check for update to read the release file on GitHub."), fontSize = 13.sp, color = U.ink2)
                }
            }

            localError?.let {
                Spacer(Modifier.height(10.dp))
                NoteBox(it, "amber", Icons.Filled.Info)
            }

            Spacer(Modifier.height(14.dp))
            Btn(
                if (state == "checking") "Checking…" else "Check for update",
                {
                    localError = null
                    scope.launch { UpdateCenter.refresh(context) }
                },
                full = true, size = BtnSize.LG,
                icon = if (state == "checking") null else Icons.Filled.SystemUpdate,
                enabled = state != "checking"
            )

            if (UpdateCenter.checkedAt > 0L) {
                Spacer(Modifier.height(8.dp))
                Text(
                    tr("Last checked") + " " + SimpleDateFormat("d MMM yyyy, h:mm a", Locale.US)
                        .format(Date(UpdateCenter.checkedAt)) + if (UpdateCenter.cached) " · saved result" else "",
                    fontSize = 11.5.sp, color = U.ink3
                )
            }

            Spacer(Modifier.height(16.dp))
            NoteBox(
                "The app checks only when you tap the button. It never downloads or installs an APK by itself. " +
                    "A download is accepted only after its SHA-256, package, versionCode and signing key match.",
                icon = Icons.Filled.Info
            )
            Spacer(Modifier.height(8.dp))
            NoteBox(
                "Android allows an in-place update only when the new APK uses the same signing key. " +
                    "The debug testing build and the production app use different packages, so they cannot update each other.",
                tone = "amber", icon = Icons.Filled.Info
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}

private fun sizeLabel(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> String.format(Locale.US, "%.1f MB", bytes / 1024.0 / 1024.0)
    bytes >= 1024 -> "${bytes / 1024} KB"
    else -> "$bytes B"
}
