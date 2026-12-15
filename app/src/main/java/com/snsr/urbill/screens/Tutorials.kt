package com.snsr.urbill.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsr.urbill.model.TUTORIALS
import com.snsr.urbill.model.TutorialStep
import com.snsr.urbill.state.AppStore
import com.snsr.urbill.state.Route
import com.snsr.urbill.state.SheetRoute
import com.snsr.urbill.ui.Btn
import com.snsr.urbill.ui.BtnSize
import com.snsr.urbill.ui.BtnVariant
import com.snsr.urbill.ui.TagChip
import com.snsr.urbill.ui.TutorialAnchors
import com.snsr.urbill.ui.U
import com.snsr.urbill.ui.tr

/**
 * Coach marks over the running app. The scrim does not take input, so the user
 * can operate the real control in the spotlight. Action steps unlock Continue
 * only after the app records the matching action.
 *
 * Every step opens the screen its anchor actually lives on, so a tour never points at a control
 * that is not rendered. Tours run on practice data started by [AppStore.startTutorial], and Back,
 * Skip or Done return the owner to the screen the tour was launched from.
 */
@Composable
fun TutorialOverlay(store: AppStore) {
    val id = store.tutorial ?: return
    val tutorial = TUTORIALS.firstOrNull { it.id == id } ?: return
    val index = store.tutorialStep.coerceIn(0, tutorial.steps.lastIndex)
    val step = tutorial.steps[index]
    val last = index == tutorial.steps.lastIndex
    val c = U
    val rect = TutorialAnchors.bounds[step.anchor]
    var actionBase by remember(id, index) { mutableStateOf(store.tutorialActionMark) }
    val acted = store.tutorialActionMark > actionBase
    val waiting = step.advance == "action" && !acted
    /** True when a required action has no visible target yet, so the step must stay escapable. */
    var anchorMissing by remember(id, index) { mutableStateOf(false) }
    LaunchedEffect(id, index, rect) {
        if (rect != null) {
            anchorMissing = false
        } else {
            // A control may need a moment (a sheet opening, a list loading) before it reports its
            // rectangle. Only after that grace period do we treat the target as truly absent.
            delay(2500)
            anchorMissing = TutorialAnchors.bounds[step.anchor] == null
        }
    }

    LaunchedEffect(id, index) {
        openStepScreen(store, step)
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val cardAtTop = rect != null && rect.center.y > with(density) { maxHeight.toPx() / 2f }

        Canvas(Modifier.fillMaxSize()) {
            val scrim = Color.Black.copy(alpha = 0.55f)
            if (rect == null) {
                drawRect(scrim)
            } else {
                drawRect(scrim, topLeft = Offset.Zero, size = Size(size.width, rect.top))
                drawRect(scrim, topLeft = Offset(0f, rect.bottom), size = Size(size.width, size.height - rect.bottom))
                drawRect(scrim, topLeft = Offset(0f, rect.top), size = Size(rect.left, rect.height))
                drawRect(scrim, topLeft = Offset(rect.right, rect.top), size = Size(size.width - rect.right, rect.height))
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.92f),
                    topLeft = Offset(rect.left - 5f, rect.top - 5f),
                    size = Size(rect.width + 10f, rect.height + 10f),
                    cornerRadius = CornerRadius(16f, 16f),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        Column(
            Modifier
                .align(if (cardAtTop) Alignment.TopCenter else Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(14.dp)
                .then(if (cardAtTop) Modifier.statusBarsPadding() else Modifier.navigationBarsPadding())
                .shadow(18.dp, RoundedCornerShape(28.dp))
                .clip(RoundedCornerShape(28.dp))
                .background(c.surface)
                .clickable(
                    interactionSource = MutableInteractionSource(),
                    indication = null
                ) { }
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TagChip(tutorial.title, "green")
                Spacer(Modifier.weight(1f))
                Text("${index + 1} of ${tutorial.steps.size}", fontSize = 12.sp, color = c.ink3)
            }
            Spacer(Modifier.height(12.dp))
            Text(tr(step.title), fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
            Spacer(Modifier.height(6.dp))
            Text(tr(step.body), fontSize = 14.sp, lineHeight = 20.sp, color = c.ink2)
            when {
                waiting && anchorMissing -> {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        tr("This control is not on screen yet. Skip the step to continue."),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = c.primary
                    )
                }
                waiting -> {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        tr("Use the highlighted control on the screen. Continue unlocks after that action."),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = c.primary
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tutorial.steps.indices.forEach { i ->
                    Box(
                        Modifier
                            .size(width = if (i == index) 22.dp else 7.dp, height = 7.dp)
                            .clip(CircleShape)
                            .background(if (i == index) c.primary else c.surface3)
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (index > 0) {
                    Btn("Back", { store.tutorialGoTo(index - 1) }, variant = BtnVariant.OUTLINE, size = BtnSize.SM)
                }
                Btn("Skip", { store.endTutorial() }, modifier = Modifier.weight(1f), variant = BtnVariant.OUTLINE)
                if (waiting && anchorMissing) {
                    Btn(
                        "Skip step",
                        { if (last) store.finishTutorial() else store.tutorialGoTo(index + 1) },
                        modifier = Modifier.weight(1f),
                        variant = BtnVariant.TONAL
                    )
                } else {
                    Btn(
                        when {
                            waiting -> "Do the step"
                            last -> "Done"
                            else -> "Next"
                        },
                        {
                            if (last) store.finishTutorial() else store.tutorialGoTo(index + 1)
                        },
                        modifier = Modifier.weight(1f),
                        enabled = !waiting
                    )
                }
            }
        }
    }
}

/**
 * Opens the screen the current step points at. Anchors are grouped by the surface that renders
 * them, so the spotlight always has a real control to sit on. Where a step needs a bill to exist
 * (a cart, a checkout, a receipt) the tour fills its practice bill first: nothing is written and
 * the owner's own draft is restored when the tour closes.
 */
internal fun openStepScreen(store: AppStore, step: TutorialStep) {
    val anchor = step.anchor
    when {
        // The quantity sheet is opened by the previous step's action; leave it in place.
        anchor.startsWith("qty.") -> if (store.sheet !is SheetRoute.Qty) {
            store.state.products.firstOrNull()?.let { store.openSheet(SheetRoute.Qty(it.id)) }
        }

        anchor == "billing.cartbar" -> {
            store.seedPracticeCart()
            store.goTourTab("billing")
        }
        anchor == "items.first" -> store.goTourTab("items")
        anchor == "items.menu.hide" -> {
            store.goTourTab("items")
            store.state.products.firstOrNull()?.let { store.openSheet(SheetRoute.ItemMenu(it.id)) }
        }
        anchor == "items.hidden" -> {
            store.ensurePracticeHidden()
            store.goTourTab("items")
            store.closeSheet()
        }
        anchor.startsWith("history.") -> {
            store.ensurePracticeBill()
            store.goTourTab("history")
        }
        anchor == "settings.charges" -> store.openTourRoute(Route.Settings())
        anchor.startsWith("charges.") ->
            store.openTourRoute(Route.Settings("set-charges"))

        anchor.startsWith("settings.backup") -> store.openTourRoute(Route.Settings("set-backup"))

        anchor.startsWith("cart.") -> {
            store.seedPracticeCart()
            store.openTourRoute(Route.Cart)
        }

        anchor.startsWith("checkout.") -> {
            store.seedPracticeCart()
            store.openTourRoute(Route.Checkout)
        }

        anchor == "complete.receipt" -> {
            store.ensurePracticeBill()
            store.state.lastBill?.let { store.openTourRoute(Route.Complete(it)) }
        }

        anchor.startsWith("receipt.") -> {
            store.ensurePracticeBill()
            (store.state.lastBill ?: store.state.bills.firstOrNull()?.no)
                ?.let { store.openTourRoute(Route.Receipt(it)) }
        }

        else -> {
            if (anchor == "billing.grid") store.closeSheet()
            store.goTourTab(step.tab ?: "billing")
        }
    }
}
