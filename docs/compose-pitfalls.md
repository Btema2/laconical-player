# Compose pitfalls

Bugs this app has already had, and the pattern that fixes each one. For the player transition see [morph-transition.md](morph-transition.md).

## Gestures

**`pointerInput` keeps old values.** The block doesn't restart on recomposition, so anything it captured goes stale. Wrap callbacks and values in `rememberUpdatedState`, or read a live source such as `animatable.value`. The same applies to `LaunchedEffect(Unit)`: a stale `isVisible` once turned the full player's particles off for good.

**Read the movement before consuming it.** `change.positionChange()` returns zero after `change.consume()`.

**Give the velocity tracker whole events.** Use `tracker.addPointerInputChange(change)`, not `addPosition()`. The second drops the samples batched between frames, so a quick flick on a slow phone measures as zero. This and the previous point made swipe-up-to-queue fail most of the time from v1.1 to v1.2.1.

**Reuse `Modifier.swipeUpGesture`** for swiping up. It leaves downward drags to the bottom sheet and gives way when a child, such as the seek bar, has taken the touch. `SwipeUpGestureTest` covers it.

**One gesture handler per surface.** The mini player handles skip and dismiss in one handler that locks to the first axis to pass touch slop. Two handlers would let a diagonal swipe trigger both.

**Check the track after an exit animation.** The song can change by itself while the mini player slides away. The skip and dismiss code compares track IDs before acting; otherwise it skips twice.

**Invisible isn't untouchable.** `alpha = 0f` still receives taps. Remove the element, or move it off-screen with `translationY`.

## Drag to reorder

- Move rows with `graphicsLayer` translations and change the data once, when the drag ends.
- Don't call `scrollToItem` when a drag starts.
- Limit the *visual* target to items already on screen. Moving rows above the first visible one makes `LazyColumn` compose new items mid-drag, which shows as a jump. The real drop position isn't limited.

```kotlin
val visTarget = if (from > target) target.coerceAtLeast(firstVisible) else target
translationY = when {
    index == from -> dy
    from < visTarget && index in (from + 1)..visTarget -> -itemHeightPx
    from > visTarget && index in visTarget until from -> itemHeightPx
    else -> 0f
}
```

## Lists

- Jump to the current track with `scrollToItem`, not `animateScrollToItem`. The animated version composes every row in between and loads its art.
- Don't scroll while the user is browsing. `QueueSheet` scrolls only while closed and at the moment it opens (`wasQueueOpen`).

## Top bar and full-screen routes

Don't use `BottomSheetScaffold`'s `topBar` slot. The scaffold moves its content down by the bar's height, so showing or hiding the bar makes Settings jump up or down in one frame.

Instead:

- `LaconicalTopBar` is an overlay inside the scaffold's content.
- `chromeAlpha` fades it and the bottom nav together, over the same `SLIDE_DURATION_MS` as the page slide.
- Each normal screen in the `NavHost` adds `padding(top = topBarHeight)` itself. The value never changes during a transition.
- Full-screen routes skip that padding and handle the status bar themselves.

## Page transitions

`NavTransitions.kt` slides pages by tab order; anything that isn't a tab counts as going forward. The page being covered doesn't animate. `NavTransitionsTest` covers the direction logic.

## Drawing

- **Particles:** update them in a `LaunchedEffect` and only draw in `Canvas`. Stop the frame loop when they aren't visible.
- **Blur:** `Modifier.blur` needs API 31 and `minSdk` is 26. Use `DownscaleBlurTransformation` for images.
- **App icon:** `painterResource(R.mipmap.ic_launcher)` crashes on API 26+ because the icon is an adaptive-icon XML. Convert it with `ContextCompat.getDrawable(...).toBitmap()`, as `SettingsScreen` does.
