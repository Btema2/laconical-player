# Architecture

## Screen structure

`MainActivity` shows one composable, `LibraryScreen`. Inside it, from back to front:

1. `BottomSheetScaffold`. The content is the `NavHost`; the sheet holds `FullPlayer` and `MiniPlayer`.
2. The top bar and bottom nav, drawn as overlays.
3. The mini player's gesture surface and `QueueMorphLayer` (queue, lyrics and the morphing elements).
4. Track menu, playlist menu, dialogs and song info.

Routes are in `ui/navigation/NavRoute.kt`. Tracks, Albums, Artists and Playlists are tabs. Favorites and the detail screens are opened from them. The four `settings*` routes are full-screen.

- **Search is not a route.** It is the `isSearchOpen` state in `LibraryScreen`, which fades the `NavHost` out and shows `SearchResultsPanel` on top.
- **The `NavHost` waits for the saved startup tab.** `startDestination` is read only once, so composing the graph before `startupView` loads would always open on Tracks.
- **Taps are blocked for 250 ms after each navigation** (`isTransitioning`), so a double tap can't hit the outgoing screen.

## State

`MainViewModel` owns playback, the library, lyrics and song info. Albums, Artists, Playlists and playlist detail have their own ViewModels in `ui/viewmodels/`.

- **`queue` is what is playing now**, taken from the album, playlist or search the user tapped. Queue changes edit `_currentQueue`, never `_allTracks`; mixing them up once reordered the whole library.
- **Cancel before restart.** `waveformJob`, `colorJob` and `lyricsJob` are cancelled when the track changes, so a slow result can't land on the wrong track.
- **Tracks load in batches** through `getTracksFlow()`. Favorites, playlists and lyrics of deleted files are purged only after the whole scan finishes and found something. Purging on a partial list would delete user data.
- **The amplitude ticker sleeps when paused.** It runs at about 60 fps during playback, decays to zero on pause, then suspends until playback resumes.

## Playback

| Class | Lifetime |
|---|---|
| `ExoPlayer` | One per process (Hilt singleton). Never call `release()` on it from the service. |
| `PlaybackService` and its `MediaSession` | The session is created in `onCreate` and released in `onDestroy`. Making it a singleton crashed when the service restarted. |
| `MusicPlayerImpl` and its `MediaController` | One per `MainViewModel`, released in `onCleared()`. |
| `AudioVisualizerManager` | One per process, but `MainViewModel.onCleared()` calls `destroy()` on it. |

- `MediaPreWarmer` connects a throwaway controller at app start so the first tap doesn't wait for the service.
- `MusicPlayerImpl` updates the current index in both `onMediaItemTransition` and `onTimelineChanged`. The second one is required: reordering the queue moves the current item without a transition.
- To stop and remove the notification, call `clearMediaItems()`. `stop()` alone leaves the old track in the notification.
- Position is polled every 50 ms while playing.

**Session restore:** the queue, index, shuffle and repeat are saved in `PlaybackSessionStore`. On launch, if the player still has a queue, the UI attaches to it. Otherwise the saved queue is loaded paused. `resolveSession()` handles tracks deleted in between.

## Waveform and pulse

There are two separate sources. They are easy to mix up:

| Source | Flow | Used for |
|---|---|---|
| `AudioVisualizerManager` | `waveform` | The moving line in `VisualizerSeekBar` |
| `WaveformExtractor` (Amplituda) | `currentNormalizedAmplitude` | The album art pulse and glow |

- `AudioVisualizerManager` uses Android's `Visualizer` and falls back to a generated sine wave when it gets no data. **Android requires the `RECORD_AUDIO` permission for `Visualizer`, and the manifest doesn't declare it**, so expect the sine wave. This hasn't been confirmed on a device.
- **Likely bug, found by reading the code:** `destroy()` stops the shared `AudioVisualizerManager` for good. If the app screen is closed while music keeps playing and then opened again, the new `MainViewModel` gets the stopped one and the seek bar line won't move.
- Amplituda isn't thread-safe, so `WaveformExtractor` runs one extraction at a time behind a `Mutex`. It can't be cancelled either: a cancelled job's work finishes in the background and its result is dropped.

## Storage

| Data | Where |
|---|---|
| Audio files | MediaStore, through content URIs. `Track.dataPath` is always null. |
| Favorites, playlists, play history, lyrics | Room, `MusicDatabase`, version 2 |
| Queue and playback state | DataStore `playback_session` |
| Album sort order, startup tab | DataStore `app_settings` |
| Lyrics settings | DataStore `lyrics_settings` |

- A Room schema change needs a new version, a migration in `Migrations.kt`, and a case in `MusicDatabaseMigrationTest`. Schemas are exported to `core/data/schemas/`.
- The play history table exists, but nothing calls `recordPlay()` yet.
- `:core:data` can't see enums from `:app`, so `AppSettingsStore` saves them by name and the ViewModels convert.

## Album art

Always load art with `AudioArtData(track.mediaUri, track.albumArtUri)`. Its type sends the request to our Coil fetcher; a bare URI would go to Coil's own. The fetcher and keyer are in `MainViewModel.kt` and registered in `LaconicalApp`.

- **Order:** the picture embedded in the file first, then MediaStore's `albumArtUri`. `embeddedArtCache` remembers which files have no embedded picture.
- **Cache key:** the track's URI plus a size bucket (`sm`, `md`, `lg` or `orig`). Tracks of one album do **not** share an entry, because their embedded pictures can differ.
- In list rows use `AsyncImage`, not `SubcomposeAsyncImage`. The extra composition per row caused visible stutter.

## Colors

`LibraryScreen` mixes a little of the playing track's dominant color into two dark base colors and provides them as `LocalAppBackground` (7%) and `LocalAppSurface` (6%). Surface is always the lighter one.

- `LaconicalTheme` is mostly Android Studio's default purple scheme, so `MaterialTheme.colorScheme` won't match the app.
- Material You colors are off on purpose.
- For hue changes use `Color.toHsl()` from `ColorUtils.kt`. Its hue is 0 to 1, so multiply by 360 for `Color.hsl`.

## Settings

Settings has three sub-screens: General (startup tab), Privacy (online features and the privacy meter) and Miscellaneous (lyrics source order).

- A new full-screen settings route must be added to the `onSettings` check in `LibraryScreen`, or the top bar and bottom nav will cover it.
- The meter level comes from how many entries in `privacyTradeoffs()` are enabled.
