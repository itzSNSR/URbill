package com.snsr.urbill.ui

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.composed
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned

/**
 * Bounds of the controls that a tutorial points at, in window coordinates.
 * Only the controls currently on screen have a fresh rectangle.
 */
object TutorialAnchors {
    val bounds = mutableStateMapOf<String, Rect>()
}

/** Marks a real control so the coach-mark can cut a hole around it. */
fun Modifier.tutorialAnchor(id: String): Modifier = composed {
    DisposableEffect(id) {
        onDispose { TutorialAnchors.bounds.remove(id) }
    }
    onGloballyPositioned {
        val visible = it.boundsInRoot()
        if (!visible.isEmpty) TutorialAnchors.bounds[id] = visible
        else TutorialAnchors.bounds.remove(id)
    }
}
