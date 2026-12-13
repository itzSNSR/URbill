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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsr.urbill.model.TUTORIALS
import com.snsr.urbill.state.AppStore
import com.snsr.urbill.ui.Btn
import com.snsr.urbill.ui.BtnVariant
import com.snsr.urbill.ui.TagChip
import com.snsr.urbill.ui.TutorialAnchors
import com.snsr.urbill.ui.U
import com.snsr.urbill.ui.tr

/**
 * Coach marks over the running app. The scrim does not take input, so the user
 * can operate the real control in the spotlight. Action steps unlock Continue
 * only after the app records the matching action.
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

    LaunchedEffect(id, index) {
        // Move to the tab the step belongs to. Routes such as checkout are
        // reached by the user's own taps during the tour.
        when (step.tab) {
            "history" -> if (store.activeTab != "history" && store.stack.isEmpty()) store.tab("history")
            "items" -> if (store.activeTab != "items" && store.stack.isEmpty()) store.tab("items")
        }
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
            if (waiting) {
                Spacer(Modifier.height(8.dp))
                Text(tr("Use the highlighted control on the screen. Continue unlocks after that action."),
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = c.primary
                )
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
                    Btn("Back", { store.tutorialStep = index - 1 }, variant = BtnVariant.OUTLINE)
                }
                Btn("Skip", { store.finishTutorial() }, modifier = Modifier.weight(1f), variant = BtnVariant.OUTLINE)
                Btn(
                    when {
                        waiting -> "Do the step"
                        last -> "Done"
                        else -> "Next"
                    },
                    {
                        if (last) store.finishTutorial() else store.tutorialStep = index + 1
                    },
                    modifier = Modifier.weight(1f),
                    enabled = !waiting
                )
            }
            if (waiting && acted) Spacer(Modifier.height(1.dp))
        }
    }
}
