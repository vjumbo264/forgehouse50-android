@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.forgebuild.forgehouse50.ui.read

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.forgebuild.forgehouse50.audio.AudioLogic
import com.forgebuild.forgehouse50.audio.AudioPlayerUiState
import com.forgebuild.forgehouse50.audio.AudioResumePolicy
import com.forgebuild.forgehouse50.audio.ChapterAudioDownloadState
import com.forgebuild.forgehouse50.audio.FloatingAudioMode
import com.forgebuild.forgehouse50.audio.FloatingAudioUiState
import com.forgebuild.forgehouse50.ui.ExpressiveButton
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun rememberAnimationsEnabled(): Boolean {
    val ctx = LocalContext.current
    return remember {
        runCatching {
            Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
        }.getOrDefault(true)
    }
}

/**
 * u1: the OFFICIAL Material 3 Expressive [LinearWavyProgressIndicator] (no custom drawing).
 * [target] is a derivedStateOf from the list state (read once here); the shown value eases with a
 * spring so it never jumps, and wave amplitude is on only while the member is scrolling.
 */
@Composable
fun ReaderWavyLine(target: State<Float>, isScrolling: State<Boolean>, modifier: Modifier = Modifier) {
    // [isScrolling] now means "finger is on the list and dragging" (see ReadScreen); flings and
    // programmatic jumps keep the line flat.
    val animOn = rememberAnimationsEnabled()
    val shown = animateFloatAsState(
        targetValue = target.value.coerceIn(0f, 1f),
        animationSpec = if (animOn) spring(stiffness = Spring.StiffnessMediumLow) else snap(),
        label = "readerProgress",
    )
    val amp = animateFloatAsState(
        targetValue = ReaderChromeLogic.waveAmplitude(isScrolling.value, animOn),
        animationSpec = if (animOn) tween(120) else snap(),
        label = "readerWaveAmp",
    )
    LinearWavyProgressIndicator(
        progress = { shown.value },
        modifier = modifier.fillMaxWidth().height(12.dp),
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
        amplitude = { amp.value },
    )
}

@Composable
fun ReaderTopBar(
    title: String,
    translationLabel: String,
    onBack: () -> Unit,
    onTitleClick: () -> Unit,
    onTranslationClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().height(52.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClickLabel = "Open reader options", onClick = onTitleClick)
                .padding(horizontal = 8.dp, vertical = 12.dp),
        )
        Surface(
            onClick = onTranslationClick,
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.heightIn(min = 36.dp).semantics { contentDescription = "Translation $translationLabel. Change translation" },
        ) {
            Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                Text(translationLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }
        IconButton(onClick = onMoreClick) { Icon(Icons.Filled.MoreVert, "More reader options") }
    }
}

/** Verse-selection actions shown inside the bottom bar (existing behaviour, new placement). */
data class ReaderSelectionUi(val rangeText: String, val onQuestion: () -> Unit, val onNote: () -> Unit, val onClear: () -> Unit)

/**
 * u3: compact, OPAQUE floating bar (56dp, 28dp corners). Visual only: the completion gate is decided
 * by the caller and passed in as [mode]; [seconds] is read here so timer ticks recompose only this bar.
 */
@Composable
fun ReaderBottomBar(
    mode: BottomBarMode,
    seconds: () -> Int,
    hasReachedEnd: Boolean,
    idlePaused: Boolean,
    doneLabel: String,
    busy: Boolean,
    error: String?,
    selection: ReaderSelectionUi?,
    nextDayLabel: String?,
    onComplete: () -> Unit,
    onQuiz: () -> Unit,
    onNextDay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            // Large system font: stack content so nothing truncates (text never overlaps or gets cut).
            val large = LocalDensity.current.fontScale > 1.15f
            Column(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 12.dp, vertical = 8.dp)) {
                when {
                    selection != null -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("v. ${selection.rangeText}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f), maxLines = 1)
                        IconButton(onClick = selection.onQuestion) { Icon(Icons.Filled.HelpOutline, "Ask a question about this verse") }
                        FilledTonalButton(onClick = selection.onNote) {
                            Icon(Icons.Filled.Edit, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text("Note")
                        }
                        IconButton(onClick = selection.onClear) { Icon(Icons.Filled.Close, "Clear selection") }
                    }
                    mode == BottomBarMode.DONE -> {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(doneLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f), maxLines = if (large) 2 else 1, overflow = TextOverflow.Ellipsis)
                            if (!large) {
                                if (nextDayLabel != null) TextButton(onClick = onNextDay) { Text(nextDayLabel, maxLines = 1) }
                                ExpressiveButton(onClick = onQuiz) { Text("Quiz") }
                            }
                        }
                        if (large) Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically) {
                            if (nextDayLabel != null) TextButton(onClick = onNextDay) { Text(nextDayLabel, maxLines = 1) }
                            ExpressiveButton(onClick = onQuiz) { Text("Quiz") }
                        }
                    }
                    else -> {
                        val s = seconds()
                        val ring by animateFloatAsState(ReaderBottomBarLogic.ringFraction(s), tween(400), label = "timerRing")
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(40.dp).semantics { contentDescription = ReaderBottomBarLogic.leftLabel(s) }, contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(
                                    progress = { ring }, modifier = Modifier.size(36.dp), strokeWidth = 4.dp,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    when {
                                        idlePaused -> "Paused. Touch to continue"
                                        mode == BottomBarMode.READY -> "Ready to finish"
                                        else -> ReaderBottomBarLogic.shortHelper(s, hasReachedEnd)
                                    },
                                    style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    String.format("%d:%02d / 5:00", s / 60, s % 60),
                                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                                )
                            }
                            if (!large) {
                                Spacer(Modifier.width(8.dp))
                                ExpressiveButton(onClick = onComplete, enabled = mode == BottomBarMode.READY, busy = busy) {
                                    Text("Mark complete", maxLines = 1)
                                }
                            }
                        }
                        if (large) ExpressiveButton(onClick = onComplete, enabled = mode == BottomBarMode.READY, busy = busy,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                            Text("Mark complete", maxLines = 1)
                        }
                    }
                }
            }
            if (!error.isNullOrBlank()) {
                Text(error, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp))
            }
        }
    }
}

data class ReaderSheetChapter(val label: String, val passed: Boolean, val current: Boolean)

/** u2: everything removed from the old header lives here. Jumps are programmatic (never count for the gate). */
@Composable
fun ReaderSheet(
    days: List<Int>, activeIdx: Int, completedDays: Set<Int>,
    chapters: List<ReaderSheetChapter>, remainingLine: String,
    fontScale: Float, audioSupported: Boolean, audioVisible: Boolean,
    onSelectDay: (Int) -> Unit, onJumpToChapter: (Int) -> Unit, onFontScale: (Float) -> Unit,
    onAddNote: () -> Unit, onToggleAudio: () -> Unit, onOpenTranslations: () -> Unit, onDismiss: () -> Unit,
    onUserActivity: () -> Unit = {},
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().observeUserActivity(onUserActivity).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Reader", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (days.size > 1) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    days.forEachIndexed { i, d ->
                        SegmentedButton(
                            selected = i == activeIdx, onClick = { onSelectDay(i) },
                            shape = SegmentedButtonDefaults.itemShape(i, days.size),
                            label = { Text("Day $d${if (d in completedDays) " ✓" else ""}", maxLines = 1) },
                        )
                    }
                }
            }
            Text(remainingLine, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Column {
                chapters.forEachIndexed { i, c ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable { onJumpToChapter(i) }.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                            if (c.passed) Icon(Icons.Filled.Check, "Passed", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(c.label, style = MaterialTheme.typography.bodyLarge, fontWeight = if (c.current) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
            HorizontalDivider()
            Text("Text size", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onFontScale((fontScale - 0.1f).coerceAtLeast(0.85f)) }) { Text("A-", fontWeight = FontWeight.Bold) }
                Slider(value = fontScale, onValueChange = onFontScale, valueRange = 0.85f..1.6f, steps = 6, modifier = Modifier.weight(1f))
                TextButton(onClick = { onFontScale((fontScale + 0.1f).coerceAtMost(1.6f)) }) { Text("A+", fontWeight = FontWeight.Bold) }
            }
            OutlinedButton(onClick = onOpenTranslations, modifier = Modifier.fillMaxWidth()) { Text("Translations") }
            OutlinedButton(onClick = onAddNote, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Edit, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Add a note for your leaders")
            }
            if (audioSupported) {
                OutlinedButton(onClick = onToggleAudio, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Headphones, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                    Text(if (audioVisible) "Hide audio player" else "Show audio player")
                }
            }
        }
    }
}

/** Persists the bubble side and vertical fraction per orientation. */
class BubblePositionStore(context: Context) {
    private val prefs = context.getSharedPreferences("reader_audio_bubble", Context.MODE_PRIVATE)
    fun get(orientation: String): Pair<Boolean, Float>? = BubbleLogic.decode(prefs.getString(orientation, null))
    fun save(orientation: String, sideRight: Boolean, yFraction: Float) {
        prefs.edit().putString(orientation, BubbleLogic.encode(sideRight, yFraction)).apply()
    }
}

/**
 * u4: movable 48dp bubble that snaps to the nearest edge, expanding into a compact ~300dp mini-player
 * card anchored at the bubble. Playback never touches the reading timer or scroll state.
 */
@Composable
fun ReaderAudioLayer(
    state: FloatingAudioUiState, playerState: AudioPlayerUiState,
    currentChapter: Pair<String, Int>?, translationLabel: String, currentChapterKey: String?,
    isCurrentDownloaded: Boolean, currentDownloadState: ChapterAudioDownloadState,
    expanded: Boolean, onExpandedChange: (Boolean) -> Unit,
    screenW: Float, screenH: Float, insetTop: Float, insetBottom: Float, reservedBottom: Float,
    onPrimaryTap: () -> Unit, onPlayCurrentChapter: () -> Unit, onDownloadCurrentChapter: () -> Unit,
    onCancelCurrentDownload: () -> Unit, onDeleteCurrentChapter: () -> Unit, onSeekFraction: (Float) -> Unit,
    onSetSpeed: (Float) -> Unit, onClosePlayer: () -> Unit, onStartOver: () -> Unit,
) {
    val density = LocalDensity.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val animOn = rememberAnimationsEnabled()
    val store = remember { BubblePositionStore(ctx) }
    val size = with(density) { 48.dp.toPx() }
    val margin = with(density) { 8.dp.toPx() }
    val cardW = with(density) { 300.dp.toPx() }
    val orient = BubbleLogic.orientationKey(screenW.toInt(), screenH.toInt())
    val ax = remember { Animatable(0f) }
    val ay = remember { Animatable(0f) }

    LaunchedEffect(orient, screenW, screenH, insetTop, insetBottom, reservedBottom) {
        val (right, frac) = store.get(orient) ?: (true to 0.55f)
        val p = BubbleLogic.snap(if (right) screenW else 0f, frac * screenH, size, screenW, screenH, insetTop, insetBottom, reservedBottom, margin)
        ax.snapTo(p.x); ay.snapTo(p.y)
    }

    fun settle(x: Float, y: Float) {
        val p = BubbleLogic.snap(x, y, size, screenW, screenH, insetTop, insetBottom, reservedBottom, margin)
        scope.launch {
            val spec = if (animOn) spring<Float>(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow) else snap()
            launch { ax.animateTo(p.x, spec) }
            launch { ay.animateTo(p.y, spec) }
        }
        store.save(orient, (p.x + size / 2f) > screenW / 2f, (p.y / screenH).coerceIn(0f, 1f))
    }

    // Shared drag handling with a simple fling projection; used by the bubble and by the card handle.
    fun dragModifier(): Modifier = Modifier.pointerInput(orient, screenW, screenH, reservedBottom) {
        val tracker = VelocityTracker()
        var acc = Offset.Zero
        detectDragGestures(
            onDragStart = { tracker.resetTracking(); acc = Offset.Zero },
            onDrag = { change, amount ->
                change.consume()
                acc += amount
                tracker.addPosition(change.uptimeMillis, acc)
                val c = BubbleLogic.clamp(ax.value + amount.x, ay.value + amount.y, size, screenW, screenH, insetTop, insetBottom, reservedBottom, margin)
                scope.launch { ax.snapTo(c.x); ay.snapTo(c.y) }
            },
            onDragEnd = {
                val v = tracker.calculateVelocity()
                settle(ax.value + v.x * 0.12f, ay.value + v.y * 0.12f)
            },
            onDragCancel = { settle(ax.value, ay.value) },
        )
    }

    Box(Modifier.fillMaxSize()) {
        if (expanded) {
            Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onExpandedChange(false) } })
            val origin = BubbleLogic.cardOrigin(
                BubbleLogic.Pos(ax.value, ay.value), size, cardW, with(density) { 360.dp.toPx() },
                screenW, screenH, insetTop, insetBottom, reservedBottom, margin,
            )
            ReaderAudioCard(
                state, playerState, currentChapter, translationLabel, currentChapterKey, isCurrentDownloaded, currentDownloadState,
                onMinimize = { onExpandedChange(false) }, onPrimaryTap = onPrimaryTap, onPlayCurrentChapter = onPlayCurrentChapter,
                onDownloadCurrentChapter = onDownloadCurrentChapter, onCancelCurrentDownload = onCancelCurrentDownload,
                onDeleteCurrentChapter = onDeleteCurrentChapter, onSeekFraction = onSeekFraction, onSetSpeed = onSetSpeed,
                onClosePlayer = { onClosePlayer(); onExpandedChange(false) }, onStartOver = onStartOver,
                handleModifier = dragModifier(),
                modifier = Modifier.offset { IntOffset(origin.x.roundToInt(), origin.y.roundToInt()) }.width(300.dp),
            )
        } else {
            val ringColor = if (state.mode == FloatingAudioMode.DOWNLOAD_FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            Surface(
                shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer, tonalElevation = 4.dp, shadowElevation = 6.dp,
                modifier = Modifier
                    .offset { IntOffset(ax.value.roundToInt(), ay.value.roundToInt()) }
                    .size(48.dp)
                    .semantics { contentDescription = "Audio player. Tap to open, drag to move" }
                    .then(dragModifier())
                    .clickable { onExpandedChange(true) },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    val showRing = state.hasActivePlayer || state.mode == FloatingAudioMode.DOWNLOADING || state.mode == FloatingAudioMode.DOWNLOAD_FAILED
                    if (showRing) {
                        if (state.isIndeterminate) CircularProgressIndicator(Modifier.size(44.dp), color = ringColor, strokeWidth = 3.dp)
                        else CircularProgressIndicator(progress = { state.ringProgress }, modifier = Modifier.size(44.dp), color = ringColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant, strokeWidth = 3.dp)
                    }
                    Icon(
                        if (state.mode == FloatingAudioMode.DOWNLOAD_FAILED) Icons.Filled.ErrorOutline else Icons.Filled.Headphones,
                        contentDescription = null, modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReaderAudioCard(
    state: FloatingAudioUiState, playerState: AudioPlayerUiState,
    currentChapter: Pair<String, Int>?, translationLabel: String, currentChapterKey: String?,
    isCurrentDownloaded: Boolean, currentDownloadState: ChapterAudioDownloadState,
    onMinimize: () -> Unit, onPrimaryTap: () -> Unit, onPlayCurrentChapter: () -> Unit, onDownloadCurrentChapter: () -> Unit,
    onCancelCurrentDownload: () -> Unit, onDeleteCurrentChapter: () -> Unit, onSeekFraction: (Float) -> Unit,
    onSetSpeed: (Float) -> Unit, onClosePlayer: () -> Unit, onStartOver: () -> Unit,
    handleModifier: Modifier, modifier: Modifier,
) {
    val chLabel = currentChapter?.let { "${it.first} ${it.second}" } ?: "This chapter"
    val viewingOther = currentChapter != null && playerState.activeChapterKey != null && playerState.activeChapterKey != currentChapterKey
    Surface(
        shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp, shadowElevation = 10.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier,
    ) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp)) {
            Box(Modifier.fillMaxWidth().height(28.dp).then(handleModifier).semantics { contentDescription = "Drag to move audio player" },
                contentAlignment = Alignment.Center) {
                Box(Modifier.width(36.dp).height(4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.outlineVariant))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("$chLabel · $translationLabel", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                IconButton(onClick = onMinimize) { Icon(Icons.Filled.KeyboardArrowDown, "Minimize audio player") }
                if (state.hasActivePlayer) IconButton(onClick = onClosePlayer) { Icon(Icons.Filled.Close, "Stop and close audio") }
            }
            if (state.hasActivePlayer) {
                var seeking by remember { mutableStateOf(false) }
                var seekWidthPx by remember { mutableStateOf(1f) }
                val seekAmp by animateFloatAsState(
                    targetValue = if (playerState.isPlaying && !seeking) 1f else 0f,
                    animationSpec = tween(150), label = "seekWaveAmp",
                )
                val seekFrac = playerState.progressFraction.coerceIn(0f, 1f)
                val thumbW = 4.dp
                val thumbWpx = with(androidx.compose.ui.platform.LocalDensity.current) { thumbW.toPx() }
                // One component owns both the wave and the playhead, so they can never disagree:
                // the wave stops a fixed 10 dp gap around the playhead and cannot poke past it.
                Box(
                    Modifier.fillMaxWidth().height(48.dp)
                        .onSizeChanged { seekWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                        .semantics { contentDescription = "Seek audio" }
                        .pointerInput(Unit) {
                            detectTapGestures { o ->
                                onSeekFraction((o.x / seekWidthPx).coerceIn(0f, 1f))
                            }
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { o -> seeking = true; onSeekFraction((o.x / seekWidthPx).coerceIn(0f, 1f)) },
                                onDragEnd = { seeking = false },
                                onDragCancel = { seeking = false },
                            ) { change, _ -> onSeekFraction((change.position.x / seekWidthPx).coerceIn(0f, 1f)) }
                        },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    LinearWavyProgressIndicator(
                        progress = { seekFrac },
                        modifier = Modifier.fillMaxWidth().height(12.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        gapSize = 10.dp,
                        amplitude = { seekAmp },
                    )
                    Box(
                        Modifier
                            .offset { androidx.compose.ui.unit.IntOffset((seekFrac * seekWidthPx - thumbWpx / 2f).toInt(), 0) }
                            .size(width = thumbW, height = if (seeking) 40.dp else 32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(AudioLogic.formatDurationMs(playerState.positionMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(AudioLogic.formatDurationMs(playerState.durationMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (playerState.resumeFromMs != null && !playerState.isPlaying) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(AudioResumePolicy.resumeLabel(playerState.resumeFromMs), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = onStartOver) { Text("Start over") }
                    }
                }
                val dur = playerState.durationMs.coerceAtLeast(1L).toFloat()
                val corner by animateDpAsState(if (playerState.isPlaying) 20.dp else 32.dp, tween(250), label = "playShape")
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    AssistChip(onClick = {
                        val i = BubbleLogic.SPEEDS.indexOfFirst { it == playerState.speed }
                        onSetSpeed(BubbleLogic.SPEEDS[(i + 1).mod(BubbleLogic.SPEEDS.size)])
                    }, label = { Text(BubbleLogic.speedLabel(playerState.speed)) })
                    IconButton(onClick = { onSeekFraction(((playerState.positionMs - 10_000L) / dur).coerceIn(0f, 1f)) }) { Icon(Icons.Filled.Replay10, "Back 10 seconds") }
                    FilledIconButton(onClick = onPrimaryTap, modifier = Modifier.size(64.dp), shape = RoundedCornerShape(corner)) {
                        Icon(if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            if (playerState.isPlaying) "Pause" else "Play", modifier = Modifier.size(32.dp))
                    }
                    IconButton(onClick = { onSeekFraction(((playerState.positionMs + 10_000L) / dur).coerceIn(0f, 1f)) }) { Icon(Icons.Filled.Forward10, "Forward 10 seconds") }
                    Spacer(Modifier.width(48.dp))
                }
            }
            if (!state.hasActivePlayer || viewingOther) {
                when (currentDownloadState) {
                    is ChapterAudioDownloadState.Connecting, is ChapterAudioDownloadState.Downloading -> Row(
                        Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (currentDownloadState is ChapterAudioDownloadState.Downloading) "Downloading ${(currentDownloadState.fraction * 100).toInt()}%" else "Preparing…",
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = onCancelCurrentDownload) { Text("Cancel") }
                    }
                    else -> if (isCurrentDownloaded) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = onPlayCurrentChapter, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Play $chLabel", maxLines = 1)
                            }
                            IconButton(onClick = onDeleteCurrentChapter) { Icon(Icons.Filled.Delete, "Remove $chLabel audio", tint = MaterialTheme.colorScheme.error) }
                        }
                    } else {
                        val failed = state.mode == FloatingAudioMode.DOWNLOAD_FAILED
                        Button(onClick = onDownloadCurrentChapter, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Filled.Download, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                            Text(if (failed) "Retry download" else ReaderBottomBarLogic.downloadLabel(state.subtitle), maxLines = 1)
                        }
                    }
                }
            }
            if (!state.errorMessage.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(state.errorMessage, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
