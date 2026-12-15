package com.snsr.urbill.screens

import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsr.urbill.data.IssueReport
import com.snsr.urbill.state.AppStore
import com.snsr.urbill.ui.*

/*
 * Report an issue.
 *
 * The report goes to the public GitHub issue tracker, in the owner's own browser and with the
 * owner's own GitHub account. The app has no token, no backend and no upload: it only builds a
 * prefilled issue link from the words the owner typed plus the app version, the Android version and
 * the device model. Screenshots are attached later on the GitHub page, by the owner, because
 * attaching them here would mean uploading a file.
 */
@Composable
fun ReportIssuePage(store: AppStore) {
    val context = LocalContext.current
    val (versionName, versionCode) = appVersion(context)
    var kind by rememberSaveable { mutableStateOf("bug") }
    var summary by rememberSaveable { mutableStateOf("") }
    var detail by rememberSaveable { mutableStateOf("") }
    var problem by remember { mutableStateOf<String?>(null) }
    val device = "${Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() }} ${Build.MODEL.orEmpty()}".trim()
    val androidRelease = Build.VERSION.RELEASE.orEmpty().ifBlank { "unknown" }

    fun send() {
        if (summary.isBlank() && detail.isBlank()) {
            problem = "Describe the problem or the idea first"
            return
        }
        val url = IssueReport.url(
            kind, summary, detail, versionName, versionCode, androidRelease, Build.VERSION.SDK_INT, device
        )
        problem = if (openWebsite(context, url)) null
        else "No app on this phone can open GitHub. Open github.com in a browser instead."
    }

    ScreenScaffold(
        title = "Report an issue",
        sub = "Opens GitHub in your browser",
        onBack = store::pop,
        footer = {
            Btn("Open GitHub issue", { send() }, full = true, size = BtnSize.LG, icon = Icons.Filled.Info)
        }
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            NoteBox(
                "Reports go to the public URbill issue tracker on GitHub. You sign in with your own GitHub account and press Submit there.",
                "green",
                Icons.Filled.Info
            )
            Spacer(Modifier.height(12.dp))
            SectionLabel("What is it")
            ChipFlow {
                IssueReport.KINDS.forEach { option ->
                    ChoiceChip(option.label, kind == option.key) {
                        kind = option.key
                        problem = null
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Field("Short title", summary, { summary = it.take(80) }, placeholder = "Damaged receipt signature", maxChars = 80)
            Spacer(Modifier.height(10.dp))
            Field(
                "Description",
                detail,
                { detail = it.take(1000) },
                multiline = true,
                placeholder = "What you did, what you expected and what happened",
                maxChars = 1000
            )
            Spacer(Modifier.height(12.dp))
            SectionLabel("Included automatically")
            CardBox(pad = 12.dp) {
                Text(
                    "URbill $versionName ($versionCode) · Android $androidRelease · $device",
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = U.ink2
                )
                Text(
                    tr("Nothing else leaves the phone with this form."),
                    fontSize = 11.5.sp,
                    color = U.ink3
                )
            }
            problem?.let {
                Spacer(Modifier.height(10.dp))
                NoteBox(it, "amber", Icons.Filled.Info)
            }
            Spacer(Modifier.height(10.dp))
            NoteBox(IssueReport.REDACTION_WARNING, "amber", Icons.Filled.Info)
            Spacer(Modifier.height(8.dp))
            NoteBox(
                "Attach screenshots on the GitHub page, not here. URbill never uploads a file or a log by itself.",
                tone = "blue"
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}
