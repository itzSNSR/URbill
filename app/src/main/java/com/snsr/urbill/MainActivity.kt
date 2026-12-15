package com.snsr.urbill

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.snsr.urbill.data.AnnouncementWork
import com.snsr.urbill.state.*
import com.snsr.urbill.ui.*
import com.snsr.urbill.screens.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val store: AppStore by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent { AppRoot(store) }
    }

}

@Composable
fun AppRoot(store: AppStore) {
    val s = store.state
    val appContext = LocalContext.current.applicationContext
    val introDone = rememberSaveable { mutableStateOf(false) }
    val reducedMotion = remember {
        runCatching {
            Settings.Global.getFloat(
                appContext.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
    LaunchedEffect(Unit) {
        // Hourly best-effort announcement refresh. It never blocks billing.
        AnnouncementWork.schedule(appContext)
    }
    UrbillTheme(mode = s.theme, accent = s.accent) {
        LocalizedApp(s.language) {
        Box(Modifier.fillMaxSize().background(U.bg)) {
            when {
                store.storageError != null -> {
                    StorageRecovery(store)
                    return@Box
                }
                !introDone.value -> UrbillAnimatedIntro(
                    onAnimationFinished = { introDone.value = true },
                    reducedMotion = reducedMotion,
                    // Continue from the settled logo frame, the same shape and size as the
                    // Android 12+ system splash, so the handover has no scale or mask jump.
                    startProgress = INTRO_START_PROGRESS
                )
                store.loading -> UrbillIntroFrame(1f)
                !s.setupDone || store.onboardingStep < 4 -> OnboardingHost(store)
                else -> MainHost(store)
            }
            SheetAndDialogHost(store)
            TutorialOverlay(store)
            if (store.saving) {
                androidx.compose.ui.window.Dialog(onDismissRequest = {}) {
                    androidx.compose.material3.CircularProgressIndicator(color = U.primary)
                }
            }
            store.snack?.let { snack ->
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .imePadding()
                        // Above the cart bar, the View Bill button and the bottom navigation, so
                        // a temporary message never covers the action the owner needs next.
                        .padding(horizontal = 14.dp, vertical = 112.dp)
                ) {
                    SnackbarBar(
                        message = snack.msg,
                        action = snack.action,
                        onAction = { snack.undo?.invoke() },
                        onDismiss = { store.snack = null }
                    )
                }
            }
        }
        }
    }
}

/** Wraps the app context so Android resources use the chosen UI language. */
class LocalizedContext(base: Context, locale: Locale) : ContextWrapper(
    base.createConfigurationContext(
        Configuration(base.resources.configuration).apply { setLocale(locale) }
    )
) {
    private val inner = base
    override fun startActivity(intent: Intent) = inner.startActivity(intent)
    override fun startActivity(intent: Intent, options: Bundle?) = inner.startActivity(intent, options)
}

@Composable
internal fun LocalizedApp(language: String, content: @Composable () -> Unit) {
    val base = LocalContext.current
    val rtl = language == "ar"
    val localized = remember(language, base) {
        if (language == "en") base else LocalizedContext(base, Locale.forLanguageTag(language))
    }
    // A wrapped Context does not carry the Activity's result registry. Camera, photo
    // and document pickers must keep the Activity owner in every language.
    val resultRegistryOwner = checkNotNull(LocalActivityResultRegistryOwner.current) {
        "ActivityResultRegistryOwner is missing"
    }
    CompositionLocalProvider(
        LocalContext provides localized,
        LocalActivityResultRegistryOwner provides resultRegistryOwner,
        LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) { content() }
}

@Composable
fun MainHost(store: AppStore) {
    BackHandler {
        if (!store.back()) {
            // Stay in the app; the root tab has no default back action.
        }
    }
    val route = store.stack.lastOrNull()
    val onTab = route == null
    val tabStates = rememberSaveableStateHolder()
    Column(Modifier.fillMaxSize().imePadding()) {
        Box(Modifier.weight(1f)) {
            if (route == null) {
                tabStates.SaveableStateProvider(store.activeTab) {
                    when (store.activeTab) {
                        "items" -> ItemsTab(store)
                        "history" -> HistoryTab(store)
                        "sales" -> SalesTab(store)
                        else -> BillingTab(store)
                    }
                }
            } else {
                // Each pushed route keeps its own saveable state (scroll position, open fields) under
                // a stable key. Without this, opening a nested Settings page disposed the parent's
                // scroll state and Back returned to the top of a long list.
                val session = store.editor
                if (session != null) {
                    // Editor state lives in the ViewModel. Never reuse another visit's picker key.
                    key(session.id, route) { RouteHost(store, route) }
                } else {
                    tabStates.SaveableStateProvider("route:${store.stack.size}:$route") {
                        RouteHost(store, route)
                    }
                }
            }
        }
        if (onTab) {
            BottomNav(
                active = store.activeTab,
                onChange = { store.tab(it) },
                barcode = store.state.barcode.enabled,
                language = store.state.language,
                onScan = { store.openScanner("bill") },
                onAdd = {
                    store.tab("items")
                    store.push(Route.Editor())
                }
            )
        } else {
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
fun RouteHost(store: AppStore, route: Route) {
    when (route) {
        is Route.Cart -> CartScreen(store)
        is Route.Checkout -> CheckoutScreen(store)
        is Route.Upi -> UpiScreen(store)
        is Route.Complete -> CompleteScreen(store, route.no)
        is Route.Receipt -> ReceiptScreen(store, route.no)
        is Route.BillDetail -> BillDetailScreen(store, route.no)
        is Route.Editor -> ProductEditorScreen(store)
        is Route.Gallery -> GalleryScreen(store)
        is Route.Crop -> CropScreen(store)
        is Route.Scanner -> ScannerScreen(store, route.mode)
        is Route.Settings -> SettingsScreen(store, route.page)
        is Route.Signature -> SignatureScreen(store)
        is Route.Stats -> SalesTab(store)
        is Route.Archived -> ArchivedScreen(store)
        is Route.HistExport -> HistoryExportScreen(store, route.format)
        is Route.HistImport -> HistoryImportScreen(store)
        is Route.ProductIO -> ProductIOScreen(store)
        is Route.QuickGuide -> QuickGuideScreen(store)
    }
}

/* ------------------------------------------------------------------ */
/* Approved intro                                                     */
/* ------------------------------------------------------------------ */

/** The official URbill mark: a receipt with a U inside. */
@Composable
fun BrandMark(modifier: Modifier = Modifier, mono: Color? = null) {
    Image(
        painter = painterResource(R.drawable.urbill_brand_logo),
        contentDescription = null,
        modifier = modifier,
        colorFilter = mono?.let { ColorFilter.tint(it) }
    )
}

@Composable
private fun StorageRecovery(store: AppStore) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf("") }
    val export = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) scope.launch {
            result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    val source = com.snsr.urbill.data.LegacyReader.file(context.filesDir)
                    source.inputStream().use { input ->
                        checkNotNull(context.contentResolver.openOutputStream(uri)).use { input.copyTo(it) }
                    }
                    "Original JSON exported"
                } catch (_: Exception) { "Could not export original JSON" }
            }
        }
    }
    var legacy by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        legacy = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.snsr.urbill.data.LegacyReader.file(context.filesDir).isFile
        }
    }
    Column(Modifier.fillMaxSize().systemBarsPadding().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text(store.storageError.orEmpty(), color = U.ink)
        Btn("Reload saved data", store::reload)
        if (legacy) Btn("Export original v1.2 JSON", { export.launch("urbill-recovery.json") })
        Text(result, color = U.ink)
    }
}
