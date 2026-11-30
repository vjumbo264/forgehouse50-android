package com.forgebuild.forgehouse50.ui.read

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** n1 (FH-007): bold full-screen pause layer shown after the idle time. It blocks everything underneath. */
const val IDLE_OVERLAY_TEST_TAG = "reader_idle_overlay"
const val IDLE_OVERLAY_DESCRIPTION = "Reading paused. Tap to continue."

@Composable
fun ReaderIdleOverlay(visible: Boolean, onContinue: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val animationsOn = remember(visible) {
        runCatching { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f }
            .getOrDefault(true)
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(if (animationsOn) 180 else 0)),
        exit = fadeOut(tween(if (animationsOn) 120 else 0)),
        modifier = modifier,
    ) {
        ReaderIdleOverlayContent(onContinue)
    }
}

@Composable
fun ReaderIdleOverlayContent(onContinue: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            // clickable consumes the pointer events, so nothing underneath receives the dismissing tap.
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onContinue,
            )
            .semantics {
                contentDescription = IDLE_OVERLAY_DESCRIPTION
                liveRegion = LiveRegionMode.Assertive
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(144.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.Pause, contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(96.dp),
                    )
                }
            }
            Text("Paused", style = MaterialTheme.typography.headlineLarge, color = Color.White)
            Text("Tap anywhere to continue", style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.85f))
        }
    }
}

/** Non-consuming touch observer (initial pass): existing gestures keep working. Only real pointer events fire it. */
fun Modifier.observeUserActivity(onActivity: () -> Unit): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial)
            onActivity()
        }
    }
}
