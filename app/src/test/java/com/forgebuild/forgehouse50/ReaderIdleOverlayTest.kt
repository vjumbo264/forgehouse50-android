package com.forgebuild.forgehouse50

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.platform.testTag
import com.forgebuild.forgehouse50.ui.ForgeHouseTheme
import com.forgebuild.forgehouse50.ui.read.ReaderIdleOverlayContent
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [30], qualifiers = "w360dp-h800dp-xxhdpi")
class ReaderIdleOverlayTest {
    @get:Rule val rule = createComposeRule()

    @Test fun dismissingTapDoesNotPressTheButtonUnderneath() {
        var underneathClicks = 0
        var continues = 0
        rule.setContent {
            ForgeHouseTheme(darkTheme = false) {
                var shown by remember { mutableStateOf(true) }
                Box(Modifier.fillMaxSize()) {
                    Button(onClick = { underneathClicks++ }, modifier = Modifier.fillMaxSize().testTag("under")) { Text("Mark complete") }
                    if (shown) ReaderIdleOverlayContent(onContinue = { continues++; shown = false })
                }
            }
        }
        rule.onNodeWithText("Paused").assertIsDisplayed()
        rule.onNodeWithText("Tap anywhere to continue").assertIsDisplayed()
        rule.onNodeWithText("Paused").performClick()
        rule.waitForIdle()
        assertEquals(1, continues)
        assertEquals("the dismissing tap must not reach the button underneath", 0, underneathClicks)
        rule.onNodeWithTag("under").performClick()
        assertEquals(1, underneathClicks)
    }

    @Test fun screenshotLight() = shot(false, "idle_overlay_light")
    @Test fun screenshotDark() = shot(true, "idle_overlay_dark")

    private fun shot(dark: Boolean, name: String) {
        rule.setContent {
            ForgeHouseTheme(darkTheme = dark) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                    Box(Modifier.fillMaxSize()) {
                        Text("And the angel said unto him, Gird thyself, and bind on thy sandals.")
                        ReaderIdleOverlayContent(onContinue = {})
                    }
                }
            }
        }
        rule.waitForIdle()
        val bmp = rule.onRoot().captureToImage().asAndroidBitmap()
        val dir = File(System.getenv("READER_SHOTS_DIR") ?: "build/reader-shots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
