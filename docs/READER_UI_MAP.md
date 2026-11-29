# Reader UI map (u0, Nov 29 2026)

Branch: `reader-ui-nov29`, based on `fix-round-nov29` (m4 progress, m5 scroll resume, m6 audio resume live there).

## Files
- `ui/read/ReadScreen.kt` - one big `ReadScreen` composable (state + UI) + `FloatingAudioControl`.
- `ui/read/ReaderProgress.kt` - pure `chapterFraction` (0 at top, exactly 1.0 at chapter end).
- `data/ReadingCompletionLogic.kt` - pure gate: `canMarkComplete(seconds, hasReachedEnd)` and `shouldMarkEndReached(...)`.
- `data/ReadingTimer` (+ `PrefsTimerStorage`) - monotonic, idle-aware timer. `timerTick` state in ReadScreen drives UI.
- `data/ReaderAnchorLogic`, `PrefsReaderAnchorStorage` - scroll anchor save/restore (programmatic, `restoring` flag).
- `audio/AudioPlayerController` (ExoPlayer, local files only), `AudioLogic`, `FloatingAudioLogic` (pure mode resolver), `AudioResume`.
- `ui/Expressive.kt` - thin wrappers over official M3 Expressive components (material3 1.5.0-alpha28 incl. LinearWavyProgressIndicator).

## Gate (where it lives)
`hasReachedEnd` in ReadScreen is set only inside a LaunchedEffect when `ReadingCompletionLogic.shouldMarkEndReached(isSentinelVisible, isScrollInProgress, dayLoaded, alreadyReached, userGestureSeen, restoring)` is true. `userGestureSeen` flips on a real `DragInteraction.Start` from `listState.interactionSource`; `restoring` is true during anchor restore. Programmatic `animateScrollToItem` / `scrollToItem` never emit a DragInteraction, so they never satisfy the gate. `canComplete = canMarkComplete(timerTick, hasReachedEnd)`. The redesign keeps this block untouched.

## Old layout problems (root causes)
- Wavy progress was 3dp high: the wave needs ~10dp+ to render, so only a dot showed; value came from a lambda reading layout info with no easing -> jumps.
- Header = 3 rows + progress; bottom dock 0.98-alpha surface -> verses showed through; floating audio button at fixed offset above dock, not draggable.

## New structure (this round)
`ReadScreen` keeps all state/logic; UI split into `ReaderChrome.kt` (pure auto-hide + layout helpers), `ReaderTopBar`, `ReaderBottomBar`, `ReaderSheet`, `ReaderAudio` (bubble/card + pure `BubbleLogic`).
