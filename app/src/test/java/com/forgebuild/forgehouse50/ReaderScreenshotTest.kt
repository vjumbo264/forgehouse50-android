package com.forgebuild.forgehouse50

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.forgebuild.forgehouse50.audio.*
import com.forgebuild.forgehouse50.ui.ForgeHouseTheme
import com.forgebuild.forgehouse50.ui.read.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** u7: renders the REAL reader components (top bar, wavy line, bottom bar, audio, sheet) in a reading harness and writes PNGs. */
data class Scene(val progress: Float, val bars: Boolean, val bottom: String, val secs: Int, val audio: String?, val sheet: Boolean)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [30])
class ReaderScreenshotTest {
    @get:Rule val rule = createComposeRule()

    companion object {
        val SCENES = mapOf(
        "top_p0" to Scene(0.0f, true, "reading", 17, null, false),
        "mid_hidden" to Scene(0.5f, false, "reading", 120, null, false),
        "end_ready" to Scene(1.0f, true, "ready", 310, null, false),
        "end_needscroll" to Scene(0.6f, true, "reading", 310, null, false),
        "done" to Scene(1.0f, true, "done", 310, null, false),
        "audio_bubble" to Scene(0.3f, true, "reading", 40, "bubble", false),
        "audio_card" to Scene(0.3f, true, "reading", 40, "card", false),
        "audio_dl" to Scene(0.3f, true, "reading", 40, "download", false),
        "sheet" to Scene(0.3f, true, "reading", 40, null, true),
        )
        val VERSES = listOf(
            "Now about that time Herod the king stretched forth his hands to vex certain of the church.",
            "And he killed James the brother of John with the sword.",
            "And because he saw it pleased the Jews, he proceeded further to take Peter also. (Then were the days of unleavened bread.)",
            "And when he had apprehended him, he put him in prison, and delivered him to four quaternions of soldiers to keep him; intending after Easter to bring him forth to the people.",
            "Peter therefore was kept in prison: but prayer was made without ceasing of the church unto God for him.",
            "And when Herod would have brought him forth, the same night Peter was sleeping between two soldiers, bound with two chains: and the keepers before the door kept the prison.",
            "And, behold, the angel of the Lord came upon him, and a light shined in the prison: and he smote Peter on the side, and raised him up, saying, Arise up quickly. And his chains fell off from his hands.",
            "And the angel said unto him, Gird thyself, and bind on thy sandals. And so he did. And he saith unto him, Cast thy garment about thee, and follow me.",
            "And he went out, and followed him; and wist not that it was true which was done by the angel; but thought he saw a vision.",
            "When they were past the first and the second ward, they came unto the iron gate that leadeth unto the city; which opened to them of his own accord.",
            "And when Peter was come to himself, he said, Now I know of a surety, that the Lord hath sent his angel, and hath delivered me out of the hand of Herod.",
        )
    }

    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_top_p0_light_fs10() = shot("big_top_p0_light_fs10", false, 1.0f, SCENES.getValue("top_p0"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_top_p0_dark_fs10() = shot("big_top_p0_dark_fs10", true, 1.0f, SCENES.getValue("top_p0"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_mid_hidden_light_fs10() = shot("big_mid_hidden_light_fs10", false, 1.0f, SCENES.getValue("mid_hidden"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_mid_hidden_dark_fs10() = shot("big_mid_hidden_dark_fs10", true, 1.0f, SCENES.getValue("mid_hidden"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_end_ready_light_fs10() = shot("big_end_ready_light_fs10", false, 1.0f, SCENES.getValue("end_ready"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_end_ready_dark_fs10() = shot("big_end_ready_dark_fs10", true, 1.0f, SCENES.getValue("end_ready"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_end_needscroll_light_fs10() = shot("big_end_needscroll_light_fs10", false, 1.0f, SCENES.getValue("end_needscroll"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_end_needscroll_dark_fs10() = shot("big_end_needscroll_dark_fs10", true, 1.0f, SCENES.getValue("end_needscroll"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_done_light_fs10() = shot("big_done_light_fs10", false, 1.0f, SCENES.getValue("done"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_done_dark_fs10() = shot("big_done_dark_fs10", true, 1.0f, SCENES.getValue("done"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_audio_bubble_light_fs10() = shot("big_audio_bubble_light_fs10", false, 1.0f, SCENES.getValue("audio_bubble"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_audio_bubble_dark_fs10() = shot("big_audio_bubble_dark_fs10", true, 1.0f, SCENES.getValue("audio_bubble"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_audio_card_light_fs10() = shot("big_audio_card_light_fs10", false, 1.0f, SCENES.getValue("audio_card"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_audio_card_dark_fs10() = shot("big_audio_card_dark_fs10", true, 1.0f, SCENES.getValue("audio_card"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_audio_dl_light_fs10() = shot("big_audio_dl_light_fs10", false, 1.0f, SCENES.getValue("audio_dl"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_audio_dl_dark_fs10() = shot("big_audio_dl_dark_fs10", true, 1.0f, SCENES.getValue("audio_dl"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_sheet_light_fs10() = shot("big_sheet_light_fs10", false, 1.0f, SCENES.getValue("sheet"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_sheet_dark_fs10() = shot("big_sheet_dark_fs10", true, 1.0f, SCENES.getValue("sheet"))
    @Test @Config(qualifiers = "w360dp-h720dp-xhdpi") fun small_top_p0_light_fs10() = shot("small_top_p0_light_fs10", false, 1.0f, SCENES.getValue("top_p0"))
    @Test @Config(qualifiers = "w360dp-h720dp-xhdpi") fun small_top_p0_dark_fs10() = shot("small_top_p0_dark_fs10", true, 1.0f, SCENES.getValue("top_p0"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_top_p0_light_fs13() = shot("big_top_p0_light_fs13", false, 1.3f, SCENES.getValue("top_p0"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_top_p0_dark_fs13() = shot("big_top_p0_dark_fs13", true, 1.3f, SCENES.getValue("top_p0"))
    @Test @Config(qualifiers = "w360dp-h720dp-xhdpi") fun small_end_ready_light_fs10() = shot("small_end_ready_light_fs10", false, 1.0f, SCENES.getValue("end_ready"))
    @Test @Config(qualifiers = "w360dp-h720dp-xhdpi") fun small_end_ready_dark_fs10() = shot("small_end_ready_dark_fs10", true, 1.0f, SCENES.getValue("end_ready"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_end_ready_light_fs13() = shot("big_end_ready_light_fs13", false, 1.3f, SCENES.getValue("end_ready"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_end_ready_dark_fs13() = shot("big_end_ready_dark_fs13", true, 1.3f, SCENES.getValue("end_ready"))
    @Test @Config(qualifiers = "w360dp-h720dp-xhdpi") fun small_end_needscroll_light_fs10() = shot("small_end_needscroll_light_fs10", false, 1.0f, SCENES.getValue("end_needscroll"))
    @Test @Config(qualifiers = "w360dp-h720dp-xhdpi") fun small_end_needscroll_dark_fs10() = shot("small_end_needscroll_dark_fs10", true, 1.0f, SCENES.getValue("end_needscroll"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_end_needscroll_light_fs13() = shot("big_end_needscroll_light_fs13", false, 1.3f, SCENES.getValue("end_needscroll"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_end_needscroll_dark_fs13() = shot("big_end_needscroll_dark_fs13", true, 1.3f, SCENES.getValue("end_needscroll"))
    @Test @Config(qualifiers = "w360dp-h720dp-xhdpi") fun small_audio_card_light_fs10() = shot("small_audio_card_light_fs10", false, 1.0f, SCENES.getValue("audio_card"))
    @Test @Config(qualifiers = "w360dp-h720dp-xhdpi") fun small_audio_card_dark_fs10() = shot("small_audio_card_dark_fs10", true, 1.0f, SCENES.getValue("audio_card"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_audio_card_light_fs13() = shot("big_audio_card_light_fs13", false, 1.3f, SCENES.getValue("audio_card"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_audio_card_dark_fs13() = shot("big_audio_card_dark_fs13", true, 1.3f, SCENES.getValue("audio_card"))
    @Test @Config(qualifiers = "w360dp-h720dp-xhdpi") fun small_done_light_fs10() = shot("small_done_light_fs10", false, 1.0f, SCENES.getValue("done"))
    @Test @Config(qualifiers = "w360dp-h720dp-xhdpi") fun small_done_dark_fs10() = shot("small_done_dark_fs10", true, 1.0f, SCENES.getValue("done"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_done_light_fs13() = shot("big_done_light_fs13", false, 1.3f, SCENES.getValue("done"))
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun big_done_dark_fs13() = shot("big_done_dark_fs13", true, 1.3f, SCENES.getValue("done"))

    private fun shot(name: String, dark: Boolean, fontScale: Float, sc: Scene) {
        rule.setContent {
            ForgeHouseTheme(darkTheme = dark) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) { Harness(sc) }
                }
            }
        }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1500)
        val bmp = rule.onRoot().captureToImage().asAndroidBitmap()
        val dir = File(System.getProperty("reader.shots.dir") ?: "build/reader-shots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Composable
    private fun Harness(sc: Scene) {
        val progress = remember { mutableStateOf(sc.progress) }
        val scrolling = remember { mutableStateOf(!sc.bars) }
        var expanded by remember { mutableStateOf(sc.audio == "card" || sc.audio == "download") }
        val density = LocalDensity.current
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val sw = with(density) { maxWidth.toPx() }
            val sh = with(density) { maxHeight.toPx() }
            val statusTop = 24.dp
            LazyColumn(contentPadding = PaddingValues(top = statusTop + 12.dp + 52.dp + 8.dp, bottom = 56.dp + 12.dp + 16.dp + 24.dp, start = 22.dp, end = 22.dp)) {
                item {
                    Text("Now at the end of Acts 11", style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(bottom = 14.dp))
                }
                VERSES.forEachIndexed { i, t ->
                    item {
                        val numColor = MaterialTheme.colorScheme.primary
                        val body = buildAnnotatedString {
                            withStyle(SpanStyle(fontSize = 0.7.em, baselineShift = BaselineShift.Superscript, color = numColor, fontWeight = FontWeight.SemiBold)) { append("${i + 1} ") }
                            append(t)
                        }
                        Text(body, style = MaterialTheme.typography.bodyLarge, fontFamily = FontFamily.Serif, fontSize = 15.5.sp,
                            lineHeight = (15.5f * 1.55f).sp, modifier = Modifier.padding(vertical = 3.dp))
                    }
                }
                item { Text("Scripture text: KJV, via VerseWell", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth().padding(top = 28.dp)) }
            }
            Column(Modifier.align(Alignment.TopCenter).fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
                Spacer(Modifier.height(statusTop))
                ReaderWavyLine(target = progress, isScrolling = scrolling)
                if (sc.bars) ReaderTopBar("Acts 12 · 1/5", "KJV", {}, {}, {}, {})
            }
            if (sc.bars) {
                val mode = when (sc.bottom) { "ready" -> BottomBarMode.READY; "done" -> BottomBarMode.DONE; else -> BottomBarMode.READING }
                ReaderBottomBar(
                    mode = mode, seconds = { sc.secs }, hasReachedEnd = sc.bottom != "reading" || sc.secs >= 300 && sc.progress >= 1f,
                    idlePaused = false, doneLabel = "Day 19 complete", busy = false, error = null, selection = null,
                    nextDayLabel = if (mode == BottomBarMode.DONE) "Day 20" else null, onComplete = {}, onQuiz = {}, onNextDay = {},
                    modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp).padding(bottom = 12.dp + 24.dp),
                )
            }
            if (sc.audio != null) {
                val dl = sc.audio == "download"
                val fs = if (dl) FloatingAudioUiState(FloatingAudioMode.NEEDS_DOWNLOAD, 0f, false, "Acts 12", "Tap to download (3.2 MB)", "1.0x", false, null)
                    else FloatingAudioUiState(FloatingAudioMode.PAUSED, 0.2f, false, "Acts 12", "1:23 / 7:00", "1.0x", true, null)
                val ps = AudioPlayerUiState(activeChapterKey = if (dl) null else "k", isPlaying = false, positionMs = 83_000, durationMs = 420_000, speed = 1f, resumeFromMs = if (dl) null else 83_000)
                ReaderAudioLayer(
                    state = fs, playerState = ps, currentChapter = "Acts" to 12, translationLabel = "KJV", currentChapterKey = "k",
                    isCurrentDownloaded = !dl, currentDownloadState = ChapterAudioDownloadState.Idle,
                    expanded = expanded, onExpandedChange = { expanded = it },
                    screenW = sw, screenH = sh, insetTop = with(density) { statusTop.toPx() }, insetBottom = with(density) { 24.dp.toPx() },
                    reservedBottom = with(density) { 84.dp.toPx() },
                    onPrimaryTap = {}, onPlayCurrentChapter = {}, onDownloadCurrentChapter = {}, onCancelCurrentDownload = {},
                    onDeleteCurrentChapter = {}, onSeekFraction = {}, onSetSpeed = {}, onClosePlayer = {}, onStartOver = {},
                )
            }
            if (sc.sheet) {
                ReaderSheet(
                    days = listOf(19, 20), activeIdx = 0, completedDays = emptySet(),
                    chapters = listOf(ReaderSheetChapter("Acts 11", true, false), ReaderSheetChapter("Acts 12", false, true), ReaderSheetChapter("Acts 13", false, false)),
                    remainingLine = ReaderChromeLogic.remainingLine(17, 4), fontScale = 1f, audioSupported = true, audioVisible = true,
                    onSelectDay = {}, onJumpToChapter = {}, onFontScale = {}, onAddNote = {}, onToggleAudio = {}, onOpenTranslations = {}, onDismiss = {},
                )
            }
        }
    }
}
