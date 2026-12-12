package com.snsr.urbill.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsr.urbill.model.TUTORIALS
import com.snsr.urbill.state.AppStore
import com.snsr.urbill.ui.Btn
import com.snsr.urbill.ui.BtnVariant
import com.snsr.urbill.ui.TagChip
import com.snsr.urbill.ui.U

/**
 * Coach-mark player. Steps show over the running app so the user can look at the real controls.
 * The demo animations from the prototype are replaced by a short written hint.
 */
@Composable
fun TutorialOverlay(store: AppStore) {
    val id = store.tutorial ?: return
    val tutorial = TUTORIALS.firstOrNull { it.id == id } ?: return
    val index = store.tutorialStep.coerceIn(0, tutorial.steps.lastIndex)
    val step = tutorial.steps[index]
    val last = index == tutorial.steps.lastIndex
    val c = U

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(
                interactionSource = MutableInteractionSource(),
                indication = null
            ) { }
    ) {
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(14.dp)
                .navigationBarsPadding()
                .shadow(18.dp, RoundedCornerShape(28.dp))
                .clip(RoundedCornerShape(28.dp))
                .background(c.surface)
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TagChip(tutorial.name, "green")
                Spacer(Modifier.weight(1f))
                Text("${index + 1} of ${tutorial.steps.size}", fontSize = 12.sp, color = c.ink3)
            }
            Spacer(Modifier.height(12.dp))
            Text(step.title, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
            Spacer(Modifier.height(6.dp))
            Text(step.body, fontSize = 14.sp, lineHeight = 20.sp, color = c.ink2)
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
                Btn("Skip", { store.finishTutorial() }, modifier = Modifier.weight(1f), variant = BtnVariant.OUTLINE)
                Btn(
                    if (last) "Done" else "Next",
                    {
                        if (last) store.finishTutorial() else store.tutorialStep = index + 1
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
