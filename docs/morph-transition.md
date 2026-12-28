# Morphing player transition

The album art, title, artist and playback buttons move smoothly between four layouts: mini player, full player, queue and lyrics. This is done by hand with `lerp()`; it doesn't use Compose shared elements. The code is in `LibraryScreen.kt`, mainly `QueueMorphLayer`.

## How it works

Three values drive everything:

| Value | Meaning |
|---|---|
| `expandedFraction` | 0 = mini player, 1 = full player. Follows the bottom sheet. |
| `queueAnimatable` | 0 = full player, 1 = queue |
| `lyricsAnimatable` | 0 = full player, 1 = lyrics |

Every moving element is placed with the same chain:

```kotlin
lerp(lerp(lerp(mini, full, expandedFraction), queue, queueProg), lyrics, lyricsProg)
```

**Ghosts.** `MiniPlayer`, `FullPlayer` and `QueueSheet` keep invisible placeholders where the shared elements would be. The overlay in `QueueMorphLayer` draws the only visible copy and handles its taps. The mini player draws its own art and buttons only until the overlay is ready.

**Anchors.** `FullPlayer` reports where its placeholders are. `LibraryScreen` saves all of them, plus the sheet's top edge (`sheetRootYPx`), as one `MorphAnchors` object while the sheet rests collapsed. The overlay uses only that saved copy. Mini, queue and lyrics positions are calculated from fixed dp values; the mini ones start from the saved sheet edge.

**Seek bar.** The lyrics view shows a real `VisualizerSeekBar` that moves from its full-player position. Dragging is disabled while it moves.

## Rules

Each of these fixed a real bug.

### 1. Never position the overlay from live measurements

- **Breaks as:** stutter, elements jumping back and forth, or a one-frame flash.
- **Why:** newer Compose versions delay and batch `onGloballyPositioned`. Two live values can come from different frames, so their difference wobbles.
- **Do:** use the saved `MorphAnchors`. If you need a new full-player position, add it to that class. For lyrics or queue positions, calculate from dp values instead.

### 2. Save anchors only when the sheet is collapsed and idle

- **Breaks as:** near the end of a fast collapse, elements jump toward the full player for one frame. A slow drag looks fine.
- **Why:** on a fast fling the sheet passes 5% while still moving, so the measured values are out of date.
- **Do:** keep both halves of `expandedFraction < 0.05f && !bottomSheet.isAnimationRunning`.

### 3. Save anchors only when a track exists

- **Breaks as:** elements rise from below the screen.
- **Why:** without a track the sheet's peek height is 0, so its top edge is the bottom of the screen.

### 4. Save anchors in `LibraryScreen`, not in the overlay

- **Breaks as:** a curved path and a snap, only on the first swipe after launch.
- **Why:** the overlay isn't composed until anchors exist, so it can miss the resting position.

### 5. Don't calculate the collapsed position from the sheet offset

`sheetRootYPx + maxOffset * expandedFraction` looks right but overshoots, because `sheetRootYPx` doesn't follow the offset exactly. Use the measured value.

### 6. Don't fall back to `maxOffset` when `requireOffset()` throws

- **Breaks as:** the player snaps shut for one frame.
- **Why:** `requireOffset()` can throw briefly during layout, and `maxOffset` means "collapsed".
- **Do:** reuse the last valid offset (`offsetCache`).

`expandedFraction` also can't move backward while the sheet animates. That is a second safety net and doesn't replace rule 2.

### 7. Queue and lyrics are never open together

Both start from the same full-player position. `onShowQueue` and `onOpenLyrics` each close the other first. Keep that check in the open handlers and out of the position math.

### 8. Move the mini player with `graphicsLayer` only

Swipe-to-dismiss and swipe-to-skip use `dismissOffsetY` and `skipOffsetX` as translations. A layout offset would move the measured nodes and spoil the anchors. Both are multiplied by a weight that drops to 0 as soon as the sheet starts to open.

### 9. No springs on positions during the morph

The only spring in the overlay is the album art's beat pulse. It fades in over the last 5% of opening and is off while the queue is open.

### 10. Read `queueAnimatable.value` inside `QueueMorphLayer`

Reading it in `LibraryScreen` would recompose the whole screen on every frame.

### 11. Lift `FullPlayer`'s bottom row without moving what's above it

The navigation-bar padding sits only on the shuffle / up next / repeat row. Adding it higher up moves the reported anchors.

## Opening the queue smoothly

Composing a screenful of queue rows on the first animation frame caused a visible hitch. So once the full player is open and idle, `queuePrewarm` composes `QueueSheet` ahead of time, invisibly. It is removed when the player collapses.

An invisible sheet must not take touches from the full player under it:

- While invisible it is moved a full screen height down. `alpha = 0` alone still catches taps, and turning off list scrolling isn't enough.
- Its own touch handlers are attached only when `progress > 0.5f`.
- The hidden list stays scrolled to the current track, so the rows prepared are the rows shown.

Two ideas were rejected: keeping the queue composed only after its first use (the first open would still stutter), and simplifying each row (risky for drag-to-reorder). The second is the fallback if slow phones still hitch.

## Checking a change

Unit tests don't cover this. On a real phone, try:

1. First swipe up after a cold start.
2. Fast flick closed, then a slow drag closed.
3. Open and close the queue and lyrics, including while a track changes.
4. Seek bar, "UP NEXT" and like buttons while the queue is closed.
5. Mini player swipes: left, right, and down three times.
