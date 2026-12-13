// Add these imports in MainActivity.kt
import androidx.compose.ui.platform.LocalContext
import com.snsr.urbill.update.UpdateCenter

// Inside AppRoot(store), before or after the splash block:
@Composable
fun UpdateAutoCheck() {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        // Quiet check, at most once per day. Never blocks the UI and never installs.
        if (UpdateCenter.shouldAutoCheck(context)) {
            UpdateCenter.refresh(context)
        }
    }
}

// Then call it once in AppRoot:
//
//     UrbillTheme(mode = s.theme, accent = s.accent) {
//         UpdateAutoCheck()
//         Box(Modifier.fillMaxSize().background(U.bg)) { ... }
//     }
