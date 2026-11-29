package com.forgebuild.forgehouse50.ui.read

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

    val currentChapterProgress by remember(currentChapterInfo, listState) {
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

    LaunchedEffect(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset, listState.isScrollInProgress) {
        if (!hasReachedEnd && dayLoaded && chapters.isNotEmpty()) {
            val isSentinelVisible = listState.layoutInfo.visibleItemsInfo.any { it.key == sentinelKey }
            if (ReadingCompletionLogic.shouldMarkEndReached(
                    isSentinelVisible = isSentinelVisible,
                    isScrollInProgress = listState.isScrollInProgress,
                    dayLoaded = dayLoaded,
                    alreadyReached = hasReachedEnd,
                    userGestureSeen = userGestureSeen,
                    restoring = restoring,
                )
            ) {
                hasReachedEnd = true
                posStorage.setReachedEnd(uid, activeDay, true)
            }
        }
    }

    // Measured heights for header and bottom dock to guarantee zero overlap and full scroll clearance
    var headerHeightDp by remember { mutableStateOf(116.dp) }
    var bottomDockHeightDp by remember { mutableStateOf(140.dp) }
    val density = LocalDensity.current
    var showFontSizeDialog by remember { mutableStateOf(false) }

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

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, playerController) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    playerController.onAppBackgroundedOrLocked()
                }
                Lifecycle.Event.ON_RESUME -> {
                    scope.launch { repo.audioManager.refreshLocalIndex() }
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
    val hasMinTime = timerTick >= ReadingCompletionLogic.MINIMUM_READING_SECONDS
    val canComplete = ReadingCompletionLogic.canMarkComplete(timerTick, hasReachedEnd)

    // Root layout: pointerInput lives strictly on LazyColumn (Scripture surface), so bottom-dock
    // audio playback controls never count as reading interaction.
    Box(
        modifier = Modifier.fillMaxSize(),
    ) {
        // Continuous scrollable content extending to physical bottom edge
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(timer) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent(PointerEventPass.Initial)
                            timer.onInteraction()
                            isIdlePaused = false
                        }
                    }
                },
            contentPadding = PaddingValues(top = headerHeightDp + 8.dp, bottom = bottomDockHeightDp + 16.dp, start = 20.dp, end = 20.dp),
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
                        Column(Modifier.fillMaxWidth().padding(top = if (cIdx == 0) 8.dp else 36.dp, bottom = 12.dp)) {
                            if (cIdx > 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(bottom = 28.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                )
                            }
                            Text(
                                "${ch.first} ${ch.second}",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    // Intros
                    passage?.intros?.forEachIndexed { iIdx, intro ->
                        item(key = "ch_intro_${ch.first}_${ch.second}_$iIdx") {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                            ) {
                                Row(Modifier.padding(14.dp)) {
                                    Box(
                                        Modifier
                                            .width(3.dp)
                                            .height(36.dp)
                                            .background(
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                                RoundedCornerShape(2.dp),
                                            ),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        intro.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontSize = MaterialTheme.typography.bodyMedium.fontSize * fontScale,
                                        fontWeight = FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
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
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        v.heading_before,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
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
                                    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 3.dp)) {
                                        Text(
                                            "${v.verse}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.width(28.dp).padding(top = 3.dp),
                                        )
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                v.text,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontSize = MaterialTheme.typography.bodyLarge.fontSize * fontScale,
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

                    // Chapter attribution (if present)
                    if (passage != null && passage.attribution.isNotBlank()) {
                        item(key = "ch_attr_${ch.first}_${ch.second}") {
                            Spacer(Modifier.height(14.dp))
                            Text(
                                passage.attribution,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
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

                // Redesigned compact header (2a) & counters (2c)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .onGloballyPositioned { coordinates ->
                    headerHeightDp = with(density) { coordinates.size.height.toDp() }
                },
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
            tonalElevation = 4.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                // Row 1: Back arrow, Title (never truncates mid-word), translation chip, Aa text size, Add note
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }

                    // Title with Book & Chapter - never truncates mid-word
                    Text(
                        text = "${currentChapter?.first.orEmpty()} ${currentChapter?.second ?: 1}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                    )

                    // Compact translation chip (tap opens bottom sheet)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .clickable { showTranslationPicker = true },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Icon(
                                Icons.Filled.LibraryBooks,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                translation.removePrefix("versewell-").uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    // Text size button (compact 48dp action target)
                    IconButton(
                        onClick = { showFontSizeDialog = true },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                "Aa",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    // Note shortcut (compact 48dp action target)
                    IconButton(
                        onClick = {
                            val cur = currentChapter
                            onAddNote(activeDay, cur?.first.orEmpty(), cur?.second ?: 1, "1", "observation")
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        ) {
                            Box(modifier = Modifier.padding(6.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Filled.Edit,
                                    contentDescription = "Add note",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                // Row 2 (slim, optional): Day tabs only when catch-up or read-ahead exist
                if (days.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        days.forEachIndexed { idx, d ->
                            FilterChip(
                                selected = activeIdx == idx,
                                onClick = { activeIdx = idx },
                                label = {
                                    Text("Day $d${if (completedDays.contains(d)) " (Done)" else ""}")
                                },
                            )
                        }
                    }
                }

                // Row 3: Chapter indicator + chapter nav shortcuts + calm verses/chapters remaining counter chip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Chapter number with real total (never truncated)
                    Text(
                        text = "Chapter ${currentChapterIdx + 1} of ${chapters.size}${if (days.size > 1) " · Day $activeDay" else ""}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    // Small chapter navigation shortcuts
                    IconButton(
                        onClick = {
                            if (currentChapterIdx > 0) {
                                val targetBounds = chapterBoundsList.getOrNull(currentChapterIdx - 1)
                                if (targetBounds != null) {
                                    scope.launch { listState.animateScrollToItem(targetBounds.startIndex) }
                                }
                            }
                        },
                        enabled = currentChapterIdx > 0,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous chapter", Modifier.size(18.dp))
                    }

                    IconButton(
                        onClick = {
                            if (currentChapterIdx < chapters.lastIndex) {
                                val targetBounds = chapterBoundsList.getOrNull(currentChapterIdx + 1)
                                if (targetBounds != null) {
                                    scope.launch { listState.animateScrollToItem(targetBounds.startIndex) }
                                }
                            }
                        },
                        enabled = currentChapterIdx < chapters.lastIndex,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next chapter", Modifier.size(18.dp))
                    }

                    Spacer(Modifier.weight(1f))

                    // Calm Counters Chip (2c)
                    if (isCurrentDone) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        ) {
                            Text(
                                "Completed",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    } else if (versesLeft > 0 || chaptersLeft > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        ) {
                            val counterText = if (chaptersLeft > 0) {
                                "$versesLeft verses · $chaptersLeft ch left"
                            } else {
                                "$versesLeft verses left"
                            }
                            Text(
                                counterText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                // Thin progress bar for current chapter (height 3dp, resets per chapter)
                ExpressiveLinearProgress(
                    progress = { currentChapterProgress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(3.dp),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        // ONE bottom dock composable (2b): owns all bottom UI and reserves real height in contentPadding
        Surface(
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.98f),
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .onGloballyPositioned { coordinates ->
                    bottomDockHeightDp = with(density) { coordinates.size.height.toDp() }
                }
                .animateContentSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (selectedVerses.isNotEmpty()) {
                    // Verse Selected State (never overlaps timer: replaces timer inside dock, with timer chip visible)
                    val rangeText = ScriptureReferenceUtils.formatVerseRange(selectedVerses).orEmpty()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "v. $rangeText",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }

                        // Running timer chip remains visible in selection state
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            val m = timerTick / 60
                            val s = timerTick % 60
                            Text(
                                text = String.format("%d:%02d", m, s),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            )
                        }

                        Spacer(Modifier.weight(1f))

                        FilledTonalButton(
                            onClick = {
                                val cur = currentChapter
                                val b = cur?.first.orEmpty()
                                val c = cur?.second ?: 0
                                val v = rangeText
                                selectedVerses = emptySet()
                                onAddNote(activeDay, b, c, v, "question")
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(Icons.Filled.HelpOutline, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Question", style = MaterialTheme.typography.labelMedium)
                        }

                        Button(
                            onClick = {
                                val cur = currentChapter
                                val b = cur?.first.orEmpty()
                                val c = cur?.second ?: 0
                                val v = rangeText
                                selectedVerses = emptySet()
                                onAddNote(activeDay, b, c, v, "observation")
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(Icons.Filled.Edit, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add note", style = MaterialTheme.typography.labelMedium)
                        }

                        IconButton(
                            onClick = { selectedVerses = emptySet() },
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(Icons.Filled.Close, "Clear selection", Modifier.size(18.dp))
                        }
                    }
                } else {
                    // Reading State
                    if (isCurrentDone) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                if (days.size > 1) "Day $activeDay reading complete" else "Reading complete",
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            ExpressiveButton(onClick = { onOpenQuiz(activeDay) }) {
                                Icon(Icons.Filled.Quiz, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Quiz")
                            }
                        }
                        if (days.size > 1 && activeIdx < days.lastIndex && !completedDays.contains(days[activeIdx + 1])) {
                            Spacer(Modifier.height(8.dp))
                            ExpressiveButton(
                                onClick = { activeIdx++ },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Continue with day ${days[activeIdx + 1]}")
                            }
                        }
                    } else {
                        // Timer & encouragement row
                        Row(
                            Modifier.fillMaxWidth().padding(bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            if (isIdlePaused) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        Icons.Filled.Pause,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        ReaderErrorSanitizer.pauseBannerText(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.tertiary,
                                    )
                                }
                            } else {
                                val encouragement = remember(timerTick) {
                                    ReaderEncouragement.getMessage(timerTick)
                                }
                                if (!encouragement.isNullOrBlank()) {
                                    Text(
                                        encouragement,
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }

                            val m = timerTick / 60
                            val s = timerTick % 60
                            Text(
                                String.format("%d:%02d / 5:00", m, s),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (hasMinTime) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        // Helper text when day completion is disabled
                        if (!canComplete) {
                            val helper = ReadingCompletionLogic.completionHelperText(
                                readingSeconds = timerTick,
                                hasReachedEnd = hasReachedEnd,
                                lastChapterTitle = lastChapterTitle,
                            )
                            if (helper.isNotBlank()) {
                                Text(
                                    helper,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(bottom = 6.dp),
                                )
                            }
                        }

                        if (error != null) {
                            Text(
                                error.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(bottom = 6.dp),
                            )
                        }

                        // Complete Day Button
                        ExpressiveButton(
                            onClick = {
                                if (completeBusy || !canComplete) return@ExpressiveButton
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
                            },
                            Modifier.fillMaxWidth(),
                            enabled = canComplete,
                            busy = completeBusy,
                        ) {
                            Text("Mark day $activeDay reading complete")
                        }
                    }
                }
            }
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
        if (floatingAudioState.mode != FloatingAudioMode.HIDDEN) {
            FloatingAudioControl(
                state = floatingAudioState,
                playerState = playerState,
                currentChapter = curCh,
                currentChapterKey = curAudioKey,
                isCurrentDownloaded = curLocalRow != null || curDownloadState is ChapterAudioDownloadState.Downloaded,
                currentDownloadState = curDownloadState,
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
                onCycleSpeed = { playerController.cycleSpeed() },
                onClosePlayer = { playerController.stopAndDismiss() },
                onStartOver = { playerController.startOver() },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = bottomDockHeightDp + 14.dp),
            )
        }

        // Compact font size dialog (Aa)
        if (showFontSizeDialog) {
            AlertDialog(
                onDismissRequest = { showFontSizeDialog = false },
                title = {
                    Text(
                        "Text size",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TextButton(
                                onClick = {
                                    fontScale = (fontScale - 0.1f).coerceAtLeast(0.85f)
                                    repo.session.fontScale = fontScale
                                },
                            ) {
                                Text("A-", fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = fontScale,
                                onValueChange = {
                                    fontScale = it
                                    repo.session.fontScale = it
                                },
                                valueRange = 0.85f..1.6f,
                                steps = 6,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    fontScale = (fontScale + 0.1f).coerceAtMost(1.6f)
                                    repo.session.fontScale = fontScale
                                },
                            ) {
                                Text("A+", fontWeight = FontWeight.Bold)
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        ) {
                            Text(
                                "The word of God is living and active.",
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = MaterialTheme.typography.bodyMedium.fontSize * fontScale,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showFontSizeDialog = false }) {
                        Text("Done")
                    }
                },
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
    }
}

/**
 * Strips cross-chapter running alphabetic/numeric prefixes like "a ", "b. ", "1) ", "d a " from raw footnote strings (Issue 3).
 */
private fun cleanFootnoteText(raw: String): String {
    val stripped = raw.replace(Regex("^(?:[a-zA-Z]{1,2}[.)\\s]\\s*|\\d{1,2}[.)\\s]\\s*)+"), "")
    return stripped.trim().ifEmpty { raw.trim() }
}


@Composable
private fun FloatingAudioControl(
    state: FloatingAudioUiState,
    playerState: AudioPlayerUiState,
    currentChapter: Pair<String, Int>?,
    currentChapterKey: String?,
    isCurrentDownloaded: Boolean,
    currentDownloadState: ChapterAudioDownloadState,
    onPrimaryTap: () -> Unit,
    onPlayCurrentChapter: () -> Unit,
    onDownloadCurrentChapter: () -> Unit,
    onCancelCurrentDownload: () -> Unit,
    onDeleteCurrentChapter: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onCycleSpeed: () -> Unit,
    onClosePlayer: () -> Unit,
    onStartOver: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    LaunchedEffect(state.mode) {
        if (state.mode == FloatingAudioMode.DOWNLOAD_FAILED) {
            expanded = true
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.widthIn(min = 240.dp, max = 310.dp),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Filled.Headphones,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = state.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                            Text(
                                text = state.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        IconButton(onClick = { expanded = false }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Collapse audio controls", modifier = Modifier.size(20.dp))
                        }
                    }

                    if (state.hasActivePlayer) {
                        Slider(
                            value = playerState.progressFraction,
                            onValueChange = onSeekFraction,
                            valueRange = 0f..1f,
                            modifier = Modifier.fillMaxWidth().height(26.dp),
                        )
                        if (playerState.resumeFromMs != null && !playerState.isPlaying) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = com.forgebuild.forgehouse50.audio.AudioResumePolicy.resumeLabel(playerState.resumeFromMs),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                TextButton(onClick = onStartOver) { Text("Start over") }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilledTonalButton(
                                onClick = onPrimaryTap,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Icon(
                                    if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (playerState.isPlaying) "Pause" else "Play", style = MaterialTheme.typography.labelMedium)
                            }
                            Surface(
                                onClick = onCycleSpeed,
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                            ) {
                                Text(
                                    text = state.speedLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = {
                                onClosePlayer()
                                expanded = false
                            }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Filled.Close, contentDescription = "Stop audio", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    val viewingOtherChapter = currentChapter != null &&
                        playerState.activeChapterKey != null &&
                        playerState.activeChapterKey != currentChapterKey
                    if (!state.hasActivePlayer || viewingOtherChapter) {
                        if (viewingOtherChapter) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        }
                        val chLabel = currentChapter?.let { "${it.first} ${it.second}" } ?: "This chapter"
                        when (currentDownloadState) {
                            is ChapterAudioDownloadState.Connecting,
                            is ChapterAudioDownloadState.Downloading -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = if (currentDownloadState is ChapterAudioDownloadState.Downloading) {
                                            "Downloading $chLabel (${(currentDownloadState.fraction * 100).toInt()}%)"
                                        } else {
                                            "Preparing $chLabel…"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(onClick = onCancelCurrentDownload) {
                                        Text("Cancel")
                                    }
                                }
                            }
                            else -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    if (isCurrentDownloaded) {
                                        FilledTonalButton(
                                            onClick = onPlayCurrentChapter,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Play $chLabel", style = MaterialTheme.typography.labelMedium)
                                        }
                                        IconButton(onClick = onDeleteCurrentChapter, modifier = Modifier.size(34.dp)) {
                                            Icon(
                                                Icons.Filled.Delete,
                                                contentDescription = "Delete $chLabel audio",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = onDownloadCurrentChapter,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Download $chLabel audio", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    } else if (isCurrentDownloaded) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(onClick = onDeleteCurrentChapter) {
                                Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.width(4.dp))
                                Text("Remove chapter audio", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    if (!state.errorMessage.isNullOrBlank()) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (state.hasActivePlayer || state.mode == FloatingAudioMode.READY || state.mode == FloatingAudioMode.DOWNLOADING || state.mode == FloatingAudioMode.DOWNLOAD_FAILED) {
                Surface(
                    onClick = { expanded = !expanded },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    tonalElevation = 4.dp,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = "Audio controls", modifier = Modifier.size(15.dp))
                        if (state.hasActivePlayer) {
                            Text(
                                text = state.speedLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            Surface(
                onClick = {
                    if (state.mode == FloatingAudioMode.DOWNLOADING) {
                        expanded = !expanded
                    } else {
                        onPrimaryTap()
                    }
                },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (state.isIndeterminate) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(52.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeWidth = 3.5.dp,
                        )
                    } else {
                        CircularProgressIndicator(
                            progress = { state.ringProgress },
                            modifier = Modifier.size(52.dp),
                            color = when (state.mode) {
                                FloatingAudioMode.DOWNLOAD_FAILED -> MaterialTheme.colorScheme.error
                                FloatingAudioMode.PLAYING, FloatingAudioMode.PAUSED, FloatingAudioMode.DOWNLOADING -> MaterialTheme.colorScheme.primary
                                FloatingAudioMode.READY -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                FloatingAudioMode.NEEDS_DOWNLOAD, FloatingAudioMode.HIDDEN -> MaterialTheme.colorScheme.outlineVariant
                            },
                            trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            strokeWidth = 3.5.dp,
                        )
                    }
                    val icon = when (state.mode) {
                        FloatingAudioMode.PLAYING -> Icons.Filled.Pause
                        FloatingAudioMode.PAUSED, FloatingAudioMode.READY -> Icons.Filled.PlayArrow
                        FloatingAudioMode.DOWNLOADING -> Icons.Filled.Download
                        FloatingAudioMode.DOWNLOAD_FAILED -> Icons.Filled.ErrorOutline
                        FloatingAudioMode.NEEDS_DOWNLOAD, FloatingAudioMode.HIDDEN -> Icons.Filled.Headphones
                    }
                    val tint = when (state.mode) {
                        FloatingAudioMode.DOWNLOAD_FAILED -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = when (state.mode) {
                            FloatingAudioMode.PLAYING -> "Pause audio"
                            FloatingAudioMode.PAUSED, FloatingAudioMode.READY -> "Play audio"
                            FloatingAudioMode.DOWNLOADING -> "Audio download progress"
                            FloatingAudioMode.DOWNLOAD_FAILED -> "Retry audio download"
                            FloatingAudioMode.NEEDS_DOWNLOAD, FloatingAudioMode.HIDDEN -> "Download chapter audio"
                        },
                        tint = tint,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}
