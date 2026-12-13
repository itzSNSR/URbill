package com.snsr.urbill.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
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
import com.snsr.urbill.ui.*
import com.snsr.urbill.update.UpdateCenter
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Drop-in replacement for the old simulated UpdatePage in Settings.kt.
 *
 * In SettingsScreen change:
 *     "update" -> UpdatePage(store)
 * to:
 *     "update" -> UpdateSettingsPage(onBack = { store.pop() })
 *
 * Then delete the old private UpdatePage(), REMOTE_VERSION_CODE and REMOTE_VERSION_NAME.
 */
@Composable
fun UpdateSettingsPage(onBack: () -> Unit) {
    val c = U
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var linkError by remember { mutableStateOf<String?>(null) }

    val versionName = remember { UpdateCenter.installedVersionName(context) }
    val versionCode = remember {
        try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            if (Build.VERSION.SDK_INT >= 28) info.longVersionCode.toInt() else info.versionCode
        } catch (_: Exception) {
            0
        }
    }

    fun open(url: String) {
        if (url.isBlank()) {
            linkError = "This update does not have a link yet."
            return
        }
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            linkError = "No app can open this link."
        }
    }

    LaunchedEffect(Unit) {
        if (UpdateCenter.shouldAutoCheck(context)) UpdateCenter.refresh(context)
    }

    ScreenScaffold(
        title = "Check for update",
        sub = "GitHub releases · real check",
        onBack = onBack
    ) {
        Column(Modifier.padding(horizontal = 14.dp)) {
            Spacer(Modifier.height(10.dp))
            CardBox {
                Text("Installed version", fontFamily = Inter, fontSize = 12.5.sp, color = c.ink3)
                Text(
                    "$versionName · versionCode $versionCode",
                    fontFamily = Inter,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.ink
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "URbill compares versionCode, not only the version name. "
                        + "A newer build installs over this one only when both APKs use the same signing key.",
                    fontFamily = Inter,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = c.ink3
                )
            }

            Spacer(Modifier.height(14.dp))

            when (UpdateCenter.state) {
                "checking" -> {
                    CardBox {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Refresh, null, tint = c.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Checking GitHub…",
                                fontFamily = Inter,
                                fontSize = 14.sp,
                                color = c.ink
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        ProgressBar(70)
                    }
                }

                "available" -> {
                    val info = UpdateCenter.info
                    CardBox {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TagChip("Update found", "green")
                            Spacer(Modifier.weight(1f))
                            Text(
                                "v${info?.versionName ?: "?"}",
                                fontFamily = Inter,
                                fontSize = 12.5.sp,
                                color = c.ink3
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "URbill ${info?.versionName ?: ""} is available",
                            fontFamily = Inter,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.ink
                        )
                        Text(
                            "versionCode ${info?.versionCode ?: 0} · newer than $versionCode",
                            fontFamily = Inter,
                            fontSize = 12.5.sp,
                            color = c.ink3
                        )
                        if (!info?.notes.isNullOrBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                info?.notes ?: "",
                                fontFamily = Inter,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                color = c.ink2
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Btn(
                            "Download APK",
                            { open(info?.apkUrl ?: "") },
                            full = true,
                            icon = Icons.Filled.Download
                        )
                        Spacer(Modifier.height(8.dp))
                        Btn(
                            "Open release page",
                            { open(info?.releaseUrl ?: "") },
                            full = true,
                            variant = BtnVariant.OUTLINE
                        )
                    }
                }

                "latest" -> {
                    CardBox {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CheckCircle, null, tint = c.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "You have the latest version",
                                fontFamily = Inter,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = c.ink
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "The hosted version is not newer than versionCode $versionCode.",
                            fontFamily = Inter,
                            fontSize = 12.sp,
                            color = c.ink3
                        )
                    }
                }

                "error" -> {
                    CardBox {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Info, null, tint = c.warn, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Check failed",
                                fontFamily = Inter,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = c.ink
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            UpdateCenter.error ?: "Unknown error.",
                            fontFamily = Inter,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            color = c.ink2
                        )
                    }
                }
            }

            linkError?.let {
                Spacer(Modifier.height(10.dp))
                NoteBox(it, tone = "amber", icon = Icons.Filled.Info)
            }

            Spacer(Modifier.height(14.dp))
            Btn(
                if (UpdateCenter.state == "checking") "Checking…" else "Check for update",
                { scope.launch { UpdateCenter.refresh(context, force = true) } },
                full = true,
                size = BtnSize.LG,
                icon = if (UpdateCenter.state == "checking") null else Icons.Filled.SystemUpdate,
                enabled = UpdateCenter.state != "checking"
            )

            if (UpdateCenter.checkedAt > 0L) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Last checked: " + SimpleDateFormat("d MMM yyyy, h:mm a", Locale.US)
                        .format(Date(UpdateCenter.checkedAt)),
                    fontFamily = Inter,
                    fontSize = 11.5.sp,
                    color = c.ink3,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(16.dp))
            NoteBox(
                "The app only checks a small JSON file on GitHub. It never downloads or installs an APK by itself. "
                    + "Your browser or file manager asks you to install the file.",
                icon = Icons.Filled.Info
            )
            Spacer(Modifier.height(8.dp))
            NoteBox(
                "Updates work only with the same signing key. Keep the release keystore private and safe. "
                    + "If the key is lost, every user must uninstall once.",
                tone = "amber",
                icon = Icons.Filled.Info
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}
