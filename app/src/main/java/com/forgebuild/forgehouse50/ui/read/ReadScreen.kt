package com.forgebuild.forgehouse50.ui.read

import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.em

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.forgebuild.forgehouse50.audio.AudioChapterMeta
import com.forgebuild.forgehouse50.audio.AudioLogic
import com.forgebuild.forgehouse50.audio.AudioPlayerController
import com.forgebuild.forgehouse50.audio.AudioPlayerUiState
import com.forgebuild.forgehouse50.audio.ChapterAudioDownloadState
import com.forgebuild.forgehouse50.audio.DownloadedAudioChapter
import com.forgebuild.forgehouse50.audio.FloatingAudioLogic
import com.forgebuild.forgehouse50.audio.FloatingAudioMode
import com.forgebuild.forgehouse50.audio.FloatingAudioUiState
import com.forgebuild.forgehouse50.data.ReadingCompletionLogic
import com.forgebuild.forgehouse50.data.ReaderIdleController
import com.forgebuild.forgehouse50.data.SystemMonotonicClock
import java.util.Locale
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.forgebuild.forgehouse50.data.AppCache
import com.forgebuild.forgehouse50.data.DayResponse
import com.forgebuild.forgehouse50.data.OfflineCompletionQueue
import com.forgebuild.forgehouse50.data.CompletionRetryPolicy
import com.forgebuild.forgehouse50.data.PrefsReaderAnchorStorage
import com.forgebuild.forgehouse50.data.ReaderAnchorLogic
import com.forgebuild.forgehouse50.data.ChapterShape
import kotlinx.coroutines.flow.collectLatest
import com.forgebuild.forgehouse50.data.PassageResponse
import com.forgebuild.forgehouse50.data.PendingCompletion
import com.forgebuild.forgehouse50.data.PrefsReaderPositionStorage
import com.forgebuild.forgehouse50.data.PrefsTimerStorage
import com.forgebuild.forgehouse50.data.ReaderEncouragement
import com.forgebuild.forgehouse50.data.ReaderErrorSanitizer
import com.forgebuild.forgehouse50.data.ReadingTimer
import com.forgebuild.forgehouse50.data.runSuspendCatching
import com.forgebuild.forgehouse50.data.Repository
import com.forgebuild.forgehouse50.data.SavedReaderPosition
import com.forgebuild.forgehouse50.data.ScriptureReferenceUtils
import com.forgebuild.forgehouse50.data.Verse
import com.forgebuild.forgehouse50.ui.ExpressiveButton
import com.forgebuild.forgehouse50.ui.ExpressiveLinearProgress
import com.forgebuild.forgehouse50.ui.ExpressiveLoading
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Rebuilt Continuous Reader screen (Item 3):
 * - Continuous scroll across all chapters of the day (LazyColumn)
 * - Full-height content extending to bottom edge behind floating translucent bottom panel
 * - Monotonic active reading timer with idle detection (60s) and immediate touch resume
 * - Live status line with "Paused. Touch the screen to continue" on idle pause
 * - 26 sincere encouragement messages from minute 5 to 30, static after 30
 * - Chapter progress bar (0..100%) resetting per chapter
 * - "Chapter X of Y" indicators in compact top header
 * - Restores exact day, chapter, and scroll offset across navigation & restarts
 * - Less prominent chapter intro styling (muted, normal weight, subtle accent)
 * - Verse-level headings (heading_before) rendered as distinct section headings
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadScreen(
    repo: Repository,
    day: Int = 1,
    sessionDays: List<Int> = listOf(day),
    onBack: () -> Unit,
    onOpenQuiz: (Int) -> Unit,
    onAddNote: (day: Int, book: String, chapter: Int, verse: String?, type: String?) -> Unit,
    onManageTranslations: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uid = repo.session.userId ?: "local"

    val days = remember(sessionDays, day) {
        val list = sessionDays.distinct().sorted()
        if (list.isEmpty()) listOf(day) else list
    }
    var activeIdx by remember(days) {
        val idx = days.indexOf(day).coerceAtLeast(0)
        mutableIntStateOf(idx)
    }
    val activeDay = days.getOrElse(activeIdx) { day }

    var dayData by remember(activeDay) { mutableStateOf(AppCache.getDay(context, activeDay)) }
    var dayLoaded by remember(activeDay) { mutableStateOf(dayData != null) }

    var translation by remember { mutableStateOf(repo.session.translationId ?: Repository.KJV_ID) }
    var availableTranslations by remember { mutableStateOf<List<String>>(listOf(Repository.KJV_ID)) }

    var reloadToken by remember { mutableIntStateOf(0) }
    var completedDays by remember(days) {
        val done = mutableSetOf<Int>()
        for (d in days) {
            if (AppCache.getDay(context, d)?.progress?.completed == true) {
                done.add(d)
            }
        }
        mutableStateOf<Set<Int>>(done)
    }

    var error by remember { mutableStateOf<String?>(null) }
    var completeBusy by remember { mutableStateOf(false) }
    var fontScale by remember { mutableFloatStateOf(repo.session.fontScale) }
    var showTranslationPicker by remember { mutableStateOf(false) }

    val posStorage = remember { PrefsReaderPositionStorage(context) }

    LaunchedEffect(activeDay) {
        runCatching { repo.ensureBundledKjvImported() }
        val onDevice = buildList {
            add(Repository.KJV_ID)
            repo.downloadedTranslations().forEach { add(it.translation) }
        }
        availableTranslations = onDevice
        val resolved = when {
            translation in onDevice -> translation
            else -> Repository.KJV_ID
        }
        translation = resolved
        repo.session.translationId = resolved

        error = null
        runSuspendCatching { repo.api.day(activeDay) }.onSuccess {
            dayData = it
            error = null
            if (it.progress.completed) completedDays = completedDays + activeDay
            AppCache.saveDay(context, activeDay, it)
        }.onFailure { t ->
            if (dayData == null) {
                error = ReaderErrorSanitizer.toUserMessage(
                    t,
                    fallback = "Could not load today's reading plan. Check your connection and try again."
                )
            }
        }
        dayLoaded = true
    }

    val assignments = dayData?.assignments ?: emptyList()
    val chapters = remember(assignments) {
        assignments.flatMap { a -> (a.chapter_start..a.chapter_end).map { a.book to it } }
    }

    // Active reading timer with monotonic clock & idle detection
    val timer = remember(activeDay, uid) {
        ReadingTimer(uid, activeDay, PrefsTimerStorage(context))
    }
    var timerTick by remember(activeDay) { mutableIntStateOf(timer.getReadingSeconds()) }
    var isIdlePaused by remember { mutableStateOf(false) }

    LaunchedEffect(timer) {
        timer.start()
        while (true) {
            delay(1000L)
            val s = timer.tick()
            timerTick = s
            isIdlePaused = timer.isIdlePaused()
            if (s % 5 == 0) timer.persist()
        }
    }

    DisposableEffect(timer) {
        onDispose {
            timer.pause()
        }
    }

    // n1 (FH-007): inactivity pause. Survives rotation/recreation via rememberSaveable.
    var idleOverlayShown by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var idleResumeAudio by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val idle = remember(activeDay, uid) {
        ReaderIdleController(SystemMonotonicClock(), startPaused = idleOverlayShown, resumeAudioOnContinue = idleResumeAudio)
    }
    LaunchedEffect(idle) { if (idle.isPaused) timer.pause() }

    LaunchedEffect(uid) {
        if (uid != "local") {
            runCatching { OfflineCompletionQueue(context).processQueue(uid, repo.api) }
        }
    }

    // Passages cache for all chapters of the day
    val chapterPassages = remember(activeDay, translation, reloadToken) {
        mutableStateMapOf<Pair<String, Int>, PassageResponse>()
    }
    val chapterLoading = remember(activeDay, translation, reloadToken) {
        mutableStateMapOf<Pair<String, Int>, Boolean>()
    }
    val chapterErrors = remember(activeDay, translation, reloadToken) {
        mutableStateMapOf<Pair<String, Int>, String>()
    }

    LaunchedEffect(chapters, translation, reloadToken) {
        for (ch in chapters) {
            if (!chapterPassages.containsKey(ch)) {
                scope.launch {
                    chapterLoading[ch] = true
                    runSuspendCatching { repo.getPassage(ch.first, ch.second, ch.second, translation) }
                        .onSuccess {
                            chapterPassages[ch] = it
                            chapterErrors.remove(ch)
                            chapterLoading[ch] = false
                        }
                        .onFailure { t ->
                            chapterErrors[ch] = ReaderErrorSanitizer.toUserMessage(
                                t,
                                fallback = "Could not load ${ch.first} ${ch.second}. Check your connection and tap retry."
                            ) ?: "Could not load ${ch.first} ${ch.second}."
                            chapterLoading[ch] = false
                        }
                }
            }
        }
    }

    val listState = rememberLazyListState()

    // m5: anchor-based resume. Restoring is PROGRAMMATIC and never counts as reading.
    val anchorStore = remember { PrefsReaderAnchorStorage(context) }
    var restoreDone by remember(activeDay) { mutableStateOf(false) }
    var restoring by remember(activeDay) { mutableStateOf(false) }
    var userGestureSeen by remember(activeDay) { mutableStateOf(false) }

    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { if (it is androidx.compose.foundation.interaction.DragInteraction.Start) userGestureSeen = true }
    }

    fun currentItemKeys(): List<String> = ReaderAnchorLogic.buildKeys(chapters) { ch ->
        chapterPassages[ch]?.let { p -> ChapterShape(p.intros.size, p.verses.map { it.verse }, p.attribution.isNotBlank()) }
    }

    LaunchedEffect(chapters, activeDay, dayLoaded, chapterPassages.toMap()) {
        if (restoreDone || !dayLoaded || chapters.isEmpty()) return@LaunchedEffect
        val saved = anchorStore.get(uid, activeDay)
        if (saved == null) { restoreDone = true; return@LaunchedEffect }
        if (!ReaderAnchorLogic.isReadyToRestore(saved, chapters) { chapterPassages[it] != null }) return@LaunchedEffect
        val idx = ReaderAnchorLogic.resolveIndex(saved, currentItemKeys())
        if (idx != null) {
            restoring = true
            runCatching {
                listState.scrollToItem(idx)
                val size = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == idx }?.size ?: 0
                if (size > 0 && saved.offsetPermille > 0) listState.scrollBy(size * saved.offsetPermille / 1000f)
            }
            restoring = false
        }
        restoreDone = true
    }

    fun saveAnchorNow() {
        if (!restoreDone || restoring || !dayLoaded || activeDay in completedDays) return
        val first = listState.layoutInfo.visibleItemsInfo.firstOrNull() ?: return
        ReaderAnchorLogic.anchorFor(first.key, listState.firstVisibleItemScrollOffset, first.size)
            ?.let { anchorStore.save(uid, activeDay, it) }
    }

    // Debounced (~1s after scrolling settles) autosave.
    LaunchedEffect(listState, activeDay) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collectLatest { delay(1000); saveAnchorNow() }
    }

    // Save on pause/stop/background so it survives the app being killed.
    val anchorLifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(anchorLifecycleOwner, activeDay) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_PAUSE || e == Lifecycle.Event.ON_STOP) saveAnchorNow() }
        anchorLifecycleOwner.lifecycle.addObserver(obs)
        onDispose { saveAnchorNow(); anchorLifecycleOwner.lifecycle.removeObserver(obs) }
    }

    // Map each chapter to its item indices in LazyColumn
    data class ChapterItemBounds(
        val chapterIdx: Int,
        val book: String,
        val chapter: Int,
        val startIndex: Int,
        val itemCount: Int,
    )

    val chapterBoundsList by remember(chapters, chapterPassages.toMap()) {
        derivedStateOf {
            var currentIndex = 0
            chapters.mapIndexed { idx, ch ->
                val p = chapterPassages[ch]
                // 1 item for header, 1 item for intro (if present), verses (1 each), 1 item for attribution
                var count = 1 // header
                if (p != null) {
                    if (p.intros.isNotEmpty()) count += p.intros.size
                    count += p.verses.size
                    if (p.attribution.isNotBlank()) count += 1
                } else {
                    count += 1 // loading or error row
                }
                val bounds = ChapterItemBounds(
                    chapterIdx = idx,
                    book = ch.first,
                    chapter = ch.second,
                    startIndex = currentIndex,
                    itemCount = count,
                )
                currentIndex += count
                bounds
            }
        }
    }

    // Determine currently visible chapter and progress through it
    val currentChapterInfo by remember(chapterBoundsList) {
        derivedStateOf {
            val firstVisible = listState.firstVisibleItemIndex
            val bounds = chapterBoundsList.lastOrNull { it.startIndex <= firstVisible }
                ?: chapterBoundsList.firstOrNull()
            bounds
        }
    }

    val currentChapterIdx = currentChapterInfo?.chapterIdx ?: 0
    val currentChapter = chapters.getOrNull(currentChapterIdx)

    val currentChapterProgressState = remember(currentChapterInfo, listState) {
        derivedStateOf {
            val bounds = currentChapterInfo ?: return@derivedStateOf 0f
            val info = listState.layoutInfo
            val visible = info.visibleItemsInfo
            val first = visible.firstOrNull() ?: return@derivedStateOf 0f
            val last = visible.last()
            ReaderProgress.chapterFraction(
                startIndex = bounds.startIndex,
                itemCount = bounds.itemCount,
                firstVisibleIndex = first.index,
                firstVisibleOffsetPx = listState.firstVisibleItemScrollOffset,
                firstVisibleSizePx = first.size,
                lastVisibleIndex = last.index,
                lastVisibleBottomPx = last.offset + last.size,
                viewportEndPx = info.viewportEndOffset,
                viewportPx = (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(1),
                avgItemPx = visible.map { it.size }.average().toFloat(),
                canScrollForward = listState.canScrollForward,
                isLastChapter = bounds.chapterIdx == chapterBoundsList.lastIndex,
            )
        }
    }

    val sentinelKey = remember(activeDay) { ReadingCompletionLogic.dayEndSentinelKey(activeDay) }
    var hasReachedEnd by remember(activeDay) {
        mutableStateOf(posStorage.hasReachedEnd(uid, activeDay))
    }
    val lastChapterTitle = remember(chapters) {
        chapters.lastOrNull()?.let { "${it.first} ${it.second}" }.orEmpty()
    }

    // n2 (FH-008): evaluated from the CURRENT layout on every layout/scroll/load change (not on a scroll-event edge).
    // `userGestureSeen` = a real finger drag started and has not yet settled; restores and jumps never set it.
    LaunchedEffect(activeDay, sentinelKey, chapters) {
        var wasScrolling = false
        snapshotFlow {
            val li = listState.layoutInfo
            val sentinelVisible = li.visibleItemsInfo.any { it.key == sentinelKey } ||
                (li.totalItemsCount > 0 && !listState.canScrollForward &&
                    li.visibleItemsInfo.lastOrNull()?.key == sentinelKey)
            val allLoaded = chapters.isNotEmpty() && chapters.all { chapterPassages[it] != null }
            ReaderEndSnapshot(sentinelVisible, listState.isScrollInProgress, userGestureSeen, restoring, dayLoaded, allLoaded)
        }.collect { snap ->
            if (!hasReachedEnd && snap.dayLoaded && chapters.isNotEmpty() &&
                ReadingCompletionLogic.shouldMarkEndReached(
                    isSentinelVisible = snap.sentinelVisible,
                    isScrollInProgress = snap.scrolling,
                    dayLoaded = snap.dayLoaded,
                    alreadyReached = hasReachedEnd,
                    userGestureSeen = snap.userGesture,
                    restoring = snap.restoring,
                    allChaptersLoaded = snap.allLoaded,
                )
            ) {
                hasReachedEnd = true
                posStorage.setReachedEnd(uid, activeDay, true)
            }
            // The member's gesture is spent once the scroll it started has settled.
            if (wasScrolling && !snap.scrolling) userGestureSeen = false
            wasScrolling = snap.scrolling
        }
    }

    val density = LocalDensity.current
    var showSheet by remember { mutableStateOf(false) }
    var audioVisible by remember { mutableStateOf(true) }
    var audioExpanded by remember { mutableStateOf(false) }
    var barsAcc by remember { mutableStateOf(ReaderChromeLogic.Acc()) }

    // Calm reader counters (2c): verses remaining in current chapter and chapters remaining in day
    val counterState by remember(currentChapterInfo, chapterPassages.toMap(), listState) {
        derivedStateOf {
            val bounds = currentChapterInfo ?: return@derivedStateOf (0 to 0)
            val p = chapterPassages[Pair(bounds.book, bounds.chapter)]
            val totalVerses = p?.verses?.size ?: 0
            val introCount = p?.intros?.size ?: 0
            val verseStartIndex = bounds.startIndex + 1 + introCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val vLeft = when {
                lastVisible < verseStartIndex -> totalVerses
                lastVisible >= verseStartIndex + totalVerses -> 0
                else -> (verseStartIndex + totalVerses - 1 - lastVisible).coerceIn(0, totalVerses)
            }
            val cLeft = (chapters.size - 1 - bounds.chapterIdx).coerceAtLeast(0)
            vLeft to cLeft
        }
    }
    val versesLeft = counterState.first
    val chaptersLeft = counterState.second

    var selectedVerses by remember(currentChapterIdx, activeIdx) { mutableStateOf<Set<Int>>(emptySet()) }
    var openFootnoteVerse by remember(activeDay) { mutableStateOf<Int?>(null) }

    // Item i10: Offline chapter audio controller & manifest state (zero coupling to ReadingTimer)
    val playerController = remember { AudioPlayerController(context.applicationContext) }
    val playerState by playerController.uiState.collectAsState()
    val audioManifests by repo.audioManager.manifests.collectAsState()
    val chapterAudioStates by repo.audioManager.chapterStates.collectAsState()
    val localAudioByVersion by repo.audioManager.localChaptersByVersion.collectAsState()
    val activeAudioCode = remember(translation) { AudioLogic.normalizeVersionCode(translation) }
    val activeAudioManifest = audioManifests[activeAudioCode]
    val activeLocalAudioRows = localAudioByVersion[activeAudioCode].orEmpty()

    // n1 (FH-007): idle polling, overlay, audio pause/resume. Activity = real pointer events only.
    val playingNow by rememberUpdatedState(playerState.isPlaying)
    val onUserActivity = remember(idle, timer) {
        {
            if (!idle.isPaused) {
                idle.onUserActivity()
                timer.onInteraction()
            }
        }
    }
    LaunchedEffect(idle) {
        while (true) {
            delay(500L)
            if (idle.poll(playingNow)) {
                timer.pause()
                if (idle.resumeAudioOnContinue) playerController.pause()
                idleResumeAudio = idle.resumeAudioOnContinue
                idleOverlayShown = true
                showSheet = false
                showTranslationPicker = false
            }
        }
    }
    val onIdleContinue = remember(idle, timer, playerController) {
        {
            val resumeAudio = idle.dismiss()
            idleOverlayShown = false
            idleResumeAudio = false
            timer.start()
            isIdlePaused = false
            if (resumeAudio) playerController.togglePlayPause()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, playerController, idle, timer) {
        var wentBackground = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    playerController.onAppBackgroundedOrLocked()
                    if (!wentBackground) { wentBackground = true; idle.onBackground(); timer.pause() }
                }
                Lifecycle.Event.ON_RESUME -> {
                    scope.launch { repo.audioManager.refreshLocalIndex() }
                    if (wentBackground) {
                        wentBackground = false
                        if (idle.onForeground()) {
                            idleResumeAudio = false
                            idleOverlayShown = true
                            showSheet = false
                            showTranslationPicker = false
                        } else {
                            timer.start()
                        }
                    }
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            playerController.release()
        }
    }

    LaunchedEffect(activeDay, translation) {
        playerController.stopAndDismiss()
        repo.audioManager.refreshLocalIndex()
        repo.audioManager.loadManifestIfSupported(translation)
    }

    // Sync ONLY genuine active reading time accrued by ReadingTimer every 30 seconds
    // (passive audio playback on an untouched screen accrues 0s and syncs 0s).
    LaunchedEffect(activeDay, timer) {
        var lastSyncedSeconds = timer.getReadingSeconds()
        while (isActive) {
            delay(30_000)
            val currentSeconds = timer.getReadingSeconds()
            val delta = AudioLogic.computeSyncedReadingDelta(currentSeconds, lastSyncedSeconds)
            if (delta > 0) {
                try {
                    repo.api.addReadingTime(activeDay, delta)
                    lastSyncedSeconds = currentSeconds
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    // Keep lastSyncedSeconds unchanged so delta retries on next tick
                }
            }
        }
    }

    val isCurrentDone = completedDays.contains(activeDay)
    // The gate (unchanged logic): read in a derived state so only a flip recomposes this scope.
    val canComplete by remember { derivedStateOf { ReadingCompletionLogic.canMarkComplete(timerTick, hasReachedEnd) } }
    val barMode = ReaderBottomBarLogic.mode(isCurrentDone, canComplete)
    val pinned = ReaderBottomBarLogic.pinsBars(barMode) || selectedVerses.isNotEmpty()
    val pinnedState = rememberUpdatedState(pinned)
    val atTop by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 40 } }
    val nearEnd by remember {
        derivedStateOf {
            val li = listState.layoutInfo
            li.totalItemsCount > 0 && (li.visibleItemsInfo.lastOrNull()?.index ?: 0) >= li.totalItemsCount - 2
        }
    }
    val barsVisible = barsAcc.visible || pinned || atTop || nearEnd
    // Wave only while the finger is actually dragging the text. isScrollInProgress stays true during
    // the fling after release (and for programmatic jumps), which kept the line wavy "by itself".
    val isDraggedByFinger = listState.interactionSource.collectIsDraggedAsState()
    val isScrollingState = isDraggedByFinger
    val nestedConnection = remember(listState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // Only a real finger/mouse scroll can hide the bars; programmatic jumps never do.
                barsAcc = ReaderChromeLogic.onScroll(
                    barsAcc, available.y, source == NestedScrollSource.UserInput, atTop, nearEnd, pinnedState.value,
                )
                return Offset.Zero
            }
        }
    }

    fun completeDay() {
        if (completeBusy || !canComplete) return
        scope.launch {
            completeBusy = true
            error = null
            val sec = timer.getReadingSeconds()
            val firstOpened = timer.getFirstOpenedAt()
            val res = runSuspendCatching {
                repo.api.completeDay(
                    n = activeDay,
                    readingSeconds = sec,
                    firstOpenedAt = firstOpened,
                    finalChapterReached = true,
                )
            }
            if (res.isSuccess) {
                timer.clear()
                posStorage.clear(uid, activeDay)
                anchorStore.clear(uid, activeDay)
                completedDays = completedDays + activeDay
                dayData?.let { cur ->
                    val upd = cur.copy(progress = cur.progress.copy(completed = true))
                    dayData = upd
                    AppCache.saveDay(context, activeDay, upd)
                }
                com.forgebuild.forgehouse50.widget.WidgetRefreshWorker.refreshWidgetState(context, repo)
                com.forgebuild.forgehouse50.widget.ForgeHouseWidgetProvider.updateAll(context)
            } else {
                val ex = res.exceptionOrNull() ?: Exception()
                if (CompletionRetryPolicy.isRetryable(ex)) {
                    OfflineCompletionQueue(context).enqueue(
                        uid,
                        PendingCompletion(activeDay, sec, firstOpened, true),
                    )
                    error = "Completion saved offline. Will sync when reconnected."
                } else {
                    error = CompletionRetryPolicy.rejectionMessage(ex)
                }
            }
            completeBusy = false
        }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topChrome = statusTop + 12.dp + 52.dp
    val bottomChrome = navBottom + 56.dp + 12.dp + 16.dp

    BoxWithConstraints(modifier = Modifier.fillMaxSize().observeUserActivity(onUserActivity)) {
        val screenW = with(density) { maxWidth.toPx() }
        val screenH = with(density) { maxHeight.toPx() }
        // Scripture surface: pointerInput lives strictly here, so bars/sheet/audio never count as reading interaction.
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(nestedConnection)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { barsAcc = ReaderChromeLogic.onTapToggle(barsAcc, pinnedState.value) })
                }
                .pointerInput(timer) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent(PointerEventPass.Initial)
                            timer.onInteraction()
                            isIdlePaused = false
                        }
                    }
                },
            contentPadding = PaddingValues(top = topChrome + 8.dp, bottom = bottomChrome + 24.dp, start = 22.dp, end = 22.dp),
        ) {
            if (!dayLoaded) {
                item(key = "loading_day") {
                    Box(Modifier.fillMaxWidth().height(260.dp), contentAlignment = Alignment.Center) {
                        ExpressiveLoading()
                    }
                }
            } else if (chapters.isEmpty()) {
                item(key = "empty_day") {
                    Box(Modifier.fillMaxWidth().height(260.dp), contentAlignment = Alignment.Center) {
                        Text(
                            "No reading assigned for day $activeDay.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            } else {
                chapters.forEachIndexed { cIdx, ch ->
                    val passage = chapterPassages[ch]
                    val isLoading = chapterLoading[ch] == true
                    val chError = chapterErrors[ch]

                    // Chapter heading item
                    item(key = "ch_head_${ch.first}_${ch.second}") {
                        if (cIdx == 0) {
                            // The top bar already names the chapter: no duplicated big heading.
                            Spacer(Modifier.height(4.dp))
                        } else {
                            Column(Modifier.fillMaxWidth().padding(top = 40.dp, bottom = 12.dp)) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(bottom = 24.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                )
                                Text(
                                    "${ch.first} ${ch.second}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    // Intros
                    passage?.intros?.forEachIndexed { iIdx, intro ->
                        item(key = "ch_intro_${ch.first}_${ch.second}_$iIdx") {
                            Text(
                                intro.text,
                                style = MaterialTheme.typography.bodySmall,
                                fontStyle = FontStyle.Italic,
                                fontSize = MaterialTheme.typography.bodySmall.fontSize * fontScale,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                            )
                        }
                    }

                    // Loading indicator for this chapter
                    if (isLoading && passage == null) {
                        item(key = "ch_loading_${ch.first}_${ch.second}") {
                            Box(Modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) {
                                ExpressiveLoading()
                            }
                        }
                    }

                    // Error row for this chapter
                    if (chError != null && passage == null) {
                        item(key = "ch_error_${ch.first}_${ch.second}") {
                            Column(
                                Modifier.fillMaxWidth().padding(vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    chError,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Spacer(Modifier.height(10.dp))
                                FilledTonalButton(onClick = { reloadToken++ }) { Text("Retry") }
                            }
                        }
                    }

                    // Verses
                    passage?.verses?.forEach { v ->
                        item(key = "v_${ch.first}_${ch.second}_${v.verse}") {
                            Column(Modifier.fillMaxWidth()) {
                                // Verse-level heading (Item 4)
                                if (!v.heading_before.isNullOrBlank()) {
                                    Text(
                                        v.heading_before,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontStyle = FontStyle.Italic,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = MaterialTheme.typography.bodySmall.fontSize * fontScale,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                                    )
                                }

                                val isSelected = selectedVerses.contains(v.verse)
                                Surface(
                                    onClick = {
                                        selectedVerses = if (isSelected) selectedVerses - v.verse else selectedVerses + v.verse
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else androidx.compose.ui.graphics.Color.Transparent,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
                                ) {
                                    Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 3.dp)) {
                                        Column(Modifier.weight(1f)) {
                                            val numColor = MaterialTheme.colorScheme.primary
                                            val body = remember(v.verse, v.text, numColor) {
                                                buildAnnotatedString {
                                                    withStyle(SpanStyle(fontSize = 0.7.em, baselineShift = BaselineShift.Superscript, color = numColor, fontWeight = FontWeight.SemiBold)) {
                                                        append("${v.verse} ")
                                                    }
                                                    append(v.text)
                                                }
                                            }
                                            Text(
                                                body,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontFamily = FontFamily.Serif,
                                                fontSize = 15.5.sp * fontScale,
                                                lineHeight = (15.5f * 1.55f * fontScale).sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )

                                            // Footnotes chip & expandable panel
                                            if (v.footnotes.isNotEmpty()) {
                                                val isOpen = openFootnoteVerse == v.verse
                                                Spacer(Modifier.height(4.dp))
                                                Surface(
                                                    onClick = { openFootnoteVerse = if (isOpen) null else v.verse },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (isOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = if (isOpen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                                                    tonalElevation = 2.dp,
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (isOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                                    ),
                                                    modifier = Modifier.padding(vertical = 2.dp),
                                                ) {
                                                    Box(
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Icon(
                                                            Icons.Filled.Notes,
                                                            contentDescription = "Footnotes",
                                                            modifier = Modifier.size(15.dp),
                                                        )
                                                    }
                                                }

                                                if (isOpen) {
                                                    Spacer(Modifier.height(4.dp))
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                        shape = MaterialTheme.shapes.large,
                                                        tonalElevation = 3.dp,
                                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                                    ) {
                                                        Column(Modifier.padding(14.dp)) {
                                                            Row(
                                                                Modifier.fillMaxWidth(),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                            ) {
                                                                Text(
                                                                    "Footnotes · Verse ${v.verse}",
                                                                    style = MaterialTheme.typography.labelLarge,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = MaterialTheme.colorScheme.primary,
                                                                )
                                                                IconButton(
                                                                    onClick = { openFootnoteVerse = null },
                                                                    modifier = Modifier.size(24.dp),
                                                                ) {
                                                                    Icon(Icons.Filled.Close, "Close", modifier = Modifier.size(16.dp))
                                                                }
                                                            }
                                                            Spacer(Modifier.height(6.dp))
                                                            val cleanedNotes = v.footnotes.map { cleanFootnoteText(it) }
                                                            cleanedNotes.forEachIndexed { idx, noteText ->
                                                                if (idx > 0) {
                                                                    HorizontalDivider(
                                                                        modifier = Modifier.padding(vertical = 6.dp),
                                                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                                                    )
                                                                }
                                                                if (cleanedNotes.size > 1) {
                                                                    Row(Modifier.fillMaxWidth()) {
                                                                        Text(
                                                                            "${idx + 1}.",
                                                                            style = MaterialTheme.typography.bodyMedium,
                                                                            fontWeight = FontWeight.Bold,
                                                                            color = MaterialTheme.colorScheme.primary,
                                                                            modifier = Modifier.width(22.dp),
                                                                        )
                                                                        Text(
                                                                            noteText,
                                                                            style = MaterialTheme.typography.bodyMedium,
                                                                            fontSize = MaterialTheme.typography.bodyMedium.fontSize * fontScale,
                                                                            color = MaterialTheme.colorScheme.onSurface,
                                                                            modifier = Modifier.weight(1f),
                                                                        )
                                                                    }
                                                                } else {
                                                                    Text(
                                                                        noteText,
                                                                        style = MaterialTheme.typography.bodyMedium,
                                                                        fontSize = MaterialTheme.typography.bodyMedium.fontSize * fontScale,
                                                                        color = MaterialTheme.colorScheme.onSurface,
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Attribution: one quiet footer at the end of the day's list (item kept for stable indices).
                    if (passage != null && passage.attribution.isNotBlank()) {
                        item(key = "ch_attr_${ch.first}_${ch.second}") {
                            if (cIdx == chapters.lastIndex) {
                                Text(
                                    passage.attribution,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 8.dp),
                                )
                            } else {
                                Spacer(Modifier.height(1.dp))
                            }
                        }
                    }
                }
            }
            if (dayLoaded && chapters.isNotEmpty()) {
                item(key = sentinelKey) {
                    Spacer(Modifier.height(24.dp))
                }
            }
        }

        // Top chrome: opaque status area + the always-visible official wavy progress + auto-hiding slim bar.
        Column(Modifier.align(Alignment.TopCenter).fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
            Spacer(Modifier.height(statusTop))
            ReaderWavyLine(target = currentChapterProgressState, isScrolling = isScrollingState)
            AnimatedVisibility(
                visible = barsVisible,
                enter = slideInVertically(tween(250)) { -it } + fadeIn(tween(250)),
                exit = slideOutVertically(tween(250)) { -it } + fadeOut(tween(200)),
            ) {
                ReaderTopBar(
                    title = ReaderChromeLogic.title(currentChapter?.first.orEmpty(), currentChapter?.second ?: 1, currentChapterIdx, chapters.size),
                    translationLabel = translation.removePrefix("versewell-").uppercase(),
                    onBack = onBack,
                    onTitleClick = { showSheet = true },
                    onTranslationClick = { showTranslationPicker = true },
                    onMoreClick = { showSheet = true },
                )
            }
        }

        // Floating opaque bottom bar (timer ring + Mark complete). Never auto-hides while Mark complete is enabled.
        AnimatedVisibility(
            visible = barsVisible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(tween(250)) { it } + fadeIn(tween(250)),
            exit = slideOutVertically(tween(250)) { it } + fadeOut(tween(200)),
        ) {
            val selection = if (selectedVerses.isNotEmpty()) {
                val rangeText = ScriptureReferenceUtils.formatVerseRange(selectedVerses).orEmpty()
                ReaderSelectionUi(
                    rangeText = rangeText,
                    onQuestion = {
                        val cur = currentChapter
                        selectedVerses = emptySet()
                        onAddNote(activeDay, cur?.first.orEmpty(), cur?.second ?: 0, rangeText, "question")
                    },
                    onNote = {
                        val cur = currentChapter
                        selectedVerses = emptySet()
                        onAddNote(activeDay, cur?.first.orEmpty(), cur?.second ?: 0, rangeText, "observation")
                    },
                    onClear = { selectedVerses = emptySet() },
                )
            } else null
            ReaderBottomBar(
                mode = barMode,
                seconds = { timerTick },
                hasReachedEnd = hasReachedEnd,
                idlePaused = isIdlePaused,
                doneLabel = if (days.size > 1) "Day $activeDay complete" else "Reading complete",
                busy = completeBusy,
                error = error,
                selection = selection,
                nextDayLabel = if (days.size > 1 && activeIdx < days.lastIndex && !completedDays.contains(days[activeIdx + 1])) "Day ${days[activeIdx + 1]}" else null,
                onComplete = { completeDay() },
                onQuiz = { onOpenQuiz(activeDay) },
                onNextDay = { activeIdx++ },
                modifier = Modifier.padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 12.dp),
            )
        }

        // Floating audio control with progress ring (k11 / FH-011)
        val isAudioSupported = AudioLogic.isTranslationAudioAvailable(
            translationIdOrCode = activeAudioCode,
            versionsCatalog = repo.audioManager.versionsCatalog.value,
            cachedManifest = activeAudioManifest,
            localVerifiedChaptersCount = activeLocalAudioRows.size,
        )
        val curCh = currentChapter
        val curAudioKey = curCh?.let { AudioLogic.chapterKey(activeAudioCode, it.first, it.second) }
        val curLocalRow = curCh?.let { ch ->
            activeLocalAudioRows.firstOrNull { it.book.equals(ch.first, ignoreCase = true) && it.chapter == ch.second }
        }
        val curManifestMeta = curCh?.let { ch ->
            AudioLogic.findChapterInManifest(activeAudioManifest, ch.first, ch.second)
        }
        val curDownloadState = curAudioKey?.let { chapterAudioStates[it] } ?: ChapterAudioDownloadState.Idle
        val floatingAudioState = FloatingAudioLogic.resolve(
            isAudioSupported = isAudioSupported,
            currentBook = curCh?.first,
            currentChapter = curCh?.second,
            activeAudioCode = activeAudioCode,
            currentChapterKey = curAudioKey,
            isCurrentDownloaded = curLocalRow != null || curDownloadState is ChapterAudioDownloadState.Downloaded,
            currentDownloadState = curDownloadState,
            manifestMeta = curManifestMeta,
            localRow = curLocalRow,
            playerState = playerState,
        )
        // m6: load this chapter's audio paused at the remembered position (never auto-plays).
        LaunchedEffect(curAudioKey, curLocalRow?.sha256) {
            val ch = curCh
            if (ch != null && curLocalRow != null) {
                val file = repo.audioManager.getVerifiedLocalChapterFile(
                    translationIdOrCode = activeAudioCode, book = ch.first, chapter = ch.second,
                )
                if (file != null) {
                    playerController.preloadSavedPosition(
                        localFile = file,
                        versionCodeOrId = activeAudioCode,
                        book = ch.first,
                        chapter = ch.second,
                        fingerprint = curLocalRow.sha256,
                        fallbackDurationMs = curLocalRow.durationMs,
                    )
                }
            }
        }
        if (audioVisible && floatingAudioState.mode != FloatingAudioMode.HIDDEN) {
            ReaderAudioLayer(
                state = floatingAudioState,
                playerState = playerState,
                currentChapter = curCh,
                translationLabel = translation.removePrefix("versewell-").uppercase(),
                currentChapterKey = curAudioKey,
                isCurrentDownloaded = curLocalRow != null || curDownloadState is ChapterAudioDownloadState.Downloaded,
                currentDownloadState = curDownloadState,
                expanded = audioExpanded,
                onExpandedChange = { audioExpanded = it },
                screenW = screenW, screenH = screenH,
                insetTop = with(density) { statusTop.toPx() },
                insetBottom = with(density) { navBottom.toPx() },
                reservedBottom = with(density) { (56.dp + 12.dp + 16.dp).toPx() },
                onPrimaryTap = {
                    when (floatingAudioState.mode) {
                        FloatingAudioMode.PLAYING, FloatingAudioMode.PAUSED -> {
                            playerController.togglePlayPause()
                        }
                        FloatingAudioMode.READY -> {
                            curCh?.let { ch ->
                                scope.launch {
                                    val file = repo.audioManager.getVerifiedLocalChapterFile(
                                        translationIdOrCode = activeAudioCode,
                                        book = ch.first,
                                        chapter = ch.second,
                                    )
                                    if (file != null) {
                                        val dur = curLocalRow?.durationMs?.takeIf { it > 0L }
                                            ?: curManifestMeta?.duration_ms
                                            ?: 0L
                                        playerController.playOrToggleLocalChapter(
                                            localFile = file,
                                            versionCodeOrId = activeAudioCode,
                                            book = ch.first,
                                            chapter = ch.second,
                                            fallbackDurationMs = dur,
                                            fingerprint = curLocalRow?.sha256 ?: file.length().toString(),
                                        )
                                    }
                                }
                            }
                        }
                        FloatingAudioMode.NEEDS_DOWNLOAD, FloatingAudioMode.DOWNLOAD_FAILED -> {
                            curCh?.let { ch ->
                                repo.audioManager.startChapterDownload(activeAudioCode, ch.first, ch.second)
                            }
                        }
                        FloatingAudioMode.DOWNLOADING, FloatingAudioMode.HIDDEN -> Unit
                    }
                },
                onPlayCurrentChapter = {
                    curCh?.let { ch ->
                        scope.launch {
                            val file = repo.audioManager.getVerifiedLocalChapterFile(
                                translationIdOrCode = activeAudioCode,
                                book = ch.first,
                                chapter = ch.second,
                            )
                            if (file != null) {
                                val dur = curLocalRow?.durationMs?.takeIf { it > 0L }
                                    ?: curManifestMeta?.duration_ms
                                    ?: 0L
                                playerController.playOrToggleLocalChapter(
                                    localFile = file,
                                    versionCodeOrId = activeAudioCode,
                                    book = ch.first,
                                    chapter = ch.second,
                                    fallbackDurationMs = dur,
                                    fingerprint = curLocalRow?.sha256 ?: file.length().toString(),
                                )
                            }
                        }
                    }
                },
                onDownloadCurrentChapter = {
                    curCh?.let { ch -> repo.audioManager.startChapterDownload(activeAudioCode, ch.first, ch.second) }
                },
                onCancelCurrentDownload = {
                    curCh?.let { ch -> repo.audioManager.cancelChapterDownload(activeAudioCode, ch.first, ch.second) }
                },
                onDeleteCurrentChapter = {
                    curCh?.let { ch ->
                        scope.launch {
                            if (playerState.activeChapterKey == curAudioKey) {
                                playerController.stopAndDismiss()
                            }
                            repo.audioManager.deleteChapterAudio(activeAudioCode, ch.first, ch.second)
                        }
                    }
                },
                onSeekFraction = { playerController.seekToFraction(it) },
                onSetSpeed = { playerController.setSpeed(it) },
                onClosePlayer = { playerController.stopAndDismiss() },
                onStartOver = { playerController.startOver() },
            )
        }

        if (showSheet) {
            ReaderSheet(
                days = days, activeIdx = activeIdx, completedDays = completedDays,
                chapters = chapters.mapIndexed { i, c ->
                    ReaderSheetChapter("${c.first} ${c.second}", passed = isCurrentDone || i < currentChapterIdx, current = i == currentChapterIdx)
                },
                remainingLine = ReaderChromeLogic.remainingLine(versesLeft, chaptersLeft),
                fontScale = fontScale,
                audioSupported = isAudioSupported, audioVisible = audioVisible,
                onSelectDay = { activeIdx = it; showSheet = false },
                onJumpToChapter = { i ->
                    showSheet = false
                    chapterBoundsList.getOrNull(i)?.let { b -> scope.launch { listState.animateScrollToItem(b.startIndex) } }
                },
                onFontScale = { fontScale = it; repo.session.fontScale = it },
                onAddNote = {
                    showSheet = false
                    val cur = currentChapter
                    onAddNote(activeDay, cur?.first.orEmpty(), cur?.second ?: 1, "1", "observation")
                },
                onToggleAudio = { audioVisible = !audioVisible; if (!audioVisible) audioExpanded = false },
                onOpenTranslations = { showSheet = false; showTranslationPicker = true },
                onDismiss = { showSheet = false },
                onUserActivity = onUserActivity,
            )
        }

        if (showTranslationPicker) {
            ModalBottomSheet(
                onDismissRequest = { showTranslationPicker = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .observeUserActivity(onUserActivity)
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Select Bible translation",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    for (tId in availableTranslations) {
                        val normId = repo.normalizeTranslation(tId)
                        val isSelected = repo.normalizeTranslation(translation) == normId
                        val code = normId.removePrefix("versewell-").uppercase()
                        val label = if (normId == Repository.KJV_ID) "King James Version (KJV)" else code
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (repo.normalizeTranslation(translation) != normId) {
                                        translation = normId
                                        repo.session.translationId = normId
                                    }
                                    showTranslationPicker = false
                                },
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                else MaterialTheme.colorScheme.surfaceVariant
                            ),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSelected) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = "Active",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            showTranslationPicker = false
                            onManageTranslations()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.LibraryBooks, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Manage translations…")
                    }
                }
            }
        }

        // n1: always the last child so it sits above bars, bubble and card, and blocks them.
        ReaderIdleOverlay(visible = idleOverlayShown, onContinue = onIdleContinue, modifier = Modifier.fillMaxSize())
    }
}

/**
 * Strips cross-chapter running alphabetic/numeric prefixes like "a ", "b. ", "1) ", "d a " from raw footnote strings (Issue 3).
 */
private fun cleanFootnoteText(raw: String): String {
    val stripped = raw.replace(Regex("^(?:[a-zA-Z]{1,2}[.)\\s]\\s*|\\d{1,2}[.)\\s]\\s*)+"), "")
    return stripped.trim().ifEmpty { raw.trim() }
}

private data class ReaderEndSnapshot(
    val sentinelVisible: Boolean,
    val scrolling: Boolean,
    val userGesture: Boolean,
    val restoring: Boolean,
    val dayLoaded: Boolean,
    val allLoaded: Boolean,
)
