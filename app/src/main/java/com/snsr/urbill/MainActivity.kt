package com.snsr.urbill

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.snsr.urbill.state.*
import com.snsr.urbill.ui.*
import com.snsr.urbill.screens.*
import kotlinx.coroutines.delay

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
    LaunchedEffect(Unit) {
        delay(1200)
        store.showSplash = false
    }
    UrbillTheme(mode = s.theme, accent = s.accent) {
        Box(Modifier.fillMaxSize().background(U.bg)) {
            when {
                store.showSplash -> SplashScreen()
                !s.setupDone || store.onboardingStep < 4 -> OnboardingHost(store)
                else -> MainHost(store)
            }
            if (store.showSplash) Unit
            SheetAndDialogHost(store)
            TutorialOverlay(store)
            store.snack?.let { snack ->
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 96.dp)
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

@Composable
fun MainHost(store: AppStore) {
    BackHandler {
        if (!store.back()) {
            // Stay in the app; the root tab has no default back action.
        }
    }
    val route = store.stack.lastOrNull()
    Box(Modifier.fillMaxSize()) {
        if (route == null) {
            when (store.activeTab) {
                "items" -> ItemsTab(store)
                "history" -> HistoryTab(store)
                "sales" -> SalesTab(store)
                else -> BillingTab(store)
            }
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 8.dp)
            ) {
                BottomNav(
                    active = store.activeTab,
                    onChange = { store.tab(it) },
                    barcode = store.state.barcode.enabled,
                    language = store.state.language,
                    onScan = { store.openScanner("bill") },
                    onAdd = { store.tab("items"); store.push(Route.Editor()) }
                )
            }
        } else {
            RouteHost(store, route)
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
        is Route.Editor -> ProductEditorScreen(store, route.productId, route.name)
        is Route.Gallery -> GalleryScreen(store)
        is Route.Crop -> CropScreen(store)
        is Route.Scanner -> ScannerScreen(store, route.mode)
        is Route.Settings -> SettingsScreen(store, route.page)
        is Route.Signature -> SignatureScreen(store)
        is Route.Stats -> SalesTab(store)
        is Route.Archived -> ArchivedScreen(store)
        is Route.HistExport -> HistoryExportScreen(store)
        is Route.HistImport -> HistoryImportScreen(store)
        is Route.ProductIO -> ProductIOScreen(store)
        is Route.QuickGuide -> QuickGuideScreen(store)
    }
}

@Composable
fun SplashScreen() {
    val c = U
    Box(Modifier.fillMaxSize().background(c.bg), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(96.dp).background(c.primary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("₹", fontSize = 42.sp, color = c.onPrimary)
            }
            Spacer(Modifier.height(20.dp))
            Text("URbill", fontSize = 34.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
            Spacer(Modifier.height(4.dp))
            Text("URbill by SNSR", fontSize = 13.sp, color = c.ink3)
            Spacer(Modifier.height(28.dp))
            Text("Offline billing for small shops", fontSize = 13.sp, color = c.ink2)
        }
    }
}
