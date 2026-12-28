# Lyrics

## Where lyrics come from

`LyricsRepositoryImpl` tries these in order and stops at the first hit:

1. Memory (the last 100 tracks)
2. Room, `lyrics` table
3. Tags inside the audio file
4. A `.lrc` file with the same name next to it
5. [LRCLIB](https://lrclib.net), only if the user turned it on

The user can change the order of steps 3 to 5 in Settings → Miscellaneous. A manual refresh skips steps 1 and 2.

## Privacy rule

LRCLIB is **off by default**, and requests start only from `openLyrics()` or `refreshLyrics()`. A plain track change searches locally only. This way, skipping through songs never sends a listening history to a server.

While the lyrics view stays open, each new track calls `openLyrics()`, so it may use the network if the user opted in.

A request contains title, artist, album and duration, plus the app's name as the User-Agent. Don't add to that.

## What gets saved

| Result | Saved in Room? | Reason |
|---|---|---|
| Found | Yes | Never look the same track up twice |
| Instrumental | Yes | LRCLIB says the track has no lyrics |
| Not found | No | The user may add a file, or LRCLIB may gain the song |
| Network error | No | It says nothing about the track |

`EmbeddedLyricsSource` also remembers, until the app restarts, which files have no lyrics in their tags.

## Reading files

- **MP3** uses our own `Id3UsltParser`, because Media3's ID3 decoder ignores lyrics frames.
- **FLAC and OGG** use Media3's `MetadataRetriever`. It is in the `media3-inspector` artifact (`androidx.media3.inspector`), no longer in `media3-exoplayer`.
- The parsers in `:core:model` are plain Kotlin, so test them without Android.
- **`.lrc` files often can't be read on Android 10 and newer**, because scoped storage hides non-media files. Fixing that needs all-files access or a folder the user picks. This was left out on purpose.

## Matching on LRCLIB

`LrcLibClient` asks for an exact match, then searches by artist and title, then by title without brackets such as "(Remastered)". `LrcLibScorer` rates the search results by title, artist, album, duration and whether the lyrics are synced.

- **Never take the first result, and reject weak ones.** Wrong lyrics are worse than none.
- Requests run one at a time, at least 300 ms apart. LRCLIB is a free public service.

Scraping Google was rejected as a fallback: it is fragile, breaks their terms and is bad for privacy.

## Screen

`LyricsSheet` is part of the player transition, so read [morph-transition.md](morph-transition.md) before changing its layout. The active line comes from `currentLyricsLineIndex`, which runs only while the sheet is open.
