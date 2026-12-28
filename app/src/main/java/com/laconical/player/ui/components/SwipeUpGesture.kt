package com.laconical.player.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import kotlin.math.abs

/**
 * Follow-finger swipe-up that starts anywhere on this element, including on its child buttons: a real
 * drag past touch slop cancels the button's own press, while a plain tap never crosses slop and is
 * left alone. Downward drags are not consumed, so a parent sheet can still collapse.
 *
 * Siblings drawn on top are not covered: on the full player, previous/play/next belong to the morph
 * overlay, so a swipe starting on them is not seen here.
 *
 * @param onDragDelta vertical movement in px since the last event (negative is up).
 * @param onDragEnd vertical velocity in px/s on release (negative is up).
 */
@Composable
fun Modifier.swipeUpGesture(
    onDragDelta: (dy: Float) -> Unit,
    onDragEnd: (velocityY: Float) -> Unit,
): Modifier {
    val latestOnDragDelta by rememberUpdatedState(onDragDelta)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            // Feed whole changes, not addPosition(): bare positions drop the batched samples between
            // frames, and a quick flick on a slow frame rate then measures as velocity 0.
            val tracker = VelocityTracker()
            tracker.addPointerInputChange(down)
            var totalDy = 0f
            // Phase 1: detect direction WITHOUT consuming, so a downward drag stays available to
            // the sheet's own collapse-by-drag underneath.
            while (abs(totalDy) <= viewConfiguration.touchSlop) {
                val event = awaitPointerEvent()
                // Bail if a sibling (e.g. the seek bar) already consumed this event.
                if (event.changes.any { it.isConsumed }) return@awaitEachGesture
                val change = event.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                if (!change.pressed) return@awaitEachGesture // tap, no drag
                tracker.addPointerInputChange(change)
                totalDy += change.positionChange().y
            }
            if (totalDy > 0f) return@awaitEachGesture // downward: the sheet collapses
            // Phase 2: claim the upward drag and follow the finger live.
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                tracker.addPointerInputChange(change)
                // Read the delta BEFORE consuming: positionChange() is zero on a consumed change.
                val dy = change.positionChange().y
                change.consume()
                latestOnDragDelta(dy)
                if (!change.pressed) break
            }
            latestOnDragEnd(tracker.calculateVelocity().y)
        }
    }
}
