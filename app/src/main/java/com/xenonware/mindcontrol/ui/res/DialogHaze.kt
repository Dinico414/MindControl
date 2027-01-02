package com.xenonware.mindcontrol.ui.res

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.isCrossWindowBlurEnabled
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties

/**
 * Haze over the whole screen behind a dialog.
 *
 * blurBehindRadius asks the compositor to blur the screen behind the dialog window. Most
 * devices enable it, but some GPUs (this MindOne) report mBlurEnabled=false and silently
 * drop it, so it is only half the effect — the scrim still dims reliably.
 */
private val HAZE_BLUR_RADIUS = 24.dp
private val HAZE_SCRIM_ALPHA = 0.40f

/** Number of dialogs currently composed, so the haze is only applied while one is up. */
private var openDialogs by mutableIntStateOf(0)

/**
 * Dialog properties with the haze attached. Composable so it can track that a dialog is on
 * screen: the effect enters and leaves composition together with the dialog itself.
 */
@Composable
fun hazeDialogProperties(
    usePlatformDefaultWidth: Boolean = true,
    decorFitsSystemWindows: Boolean = true,
): DialogProperties {
    DisposableEffect(Unit) {
        openDialogs++
        onDispose { openDialogs-- }
    }
    return DialogProperties(
        usePlatformDefaultWidth = usePlatformDefaultWidth,
        decorFitsSystemWindows = decorFitsSystemWindows,
        blurBehindRadius = HAZE_BLUR_RADIUS,
        scrimAlpha = HAZE_SCRIM_ALPHA,
    )
}

/**
 * Fallback haze for devices that reject cross-window blur (this MindOne reports
 * mBlurEnabled=false). Blurs the activity's own content while a dialog is in front, so the
 * background still hazes; the dialog card is its own window and stays sharp.
 *
 * Driven by the dialog count rather than window focus: focus is also lost to the recents
 * overview, the notification shade and other apps, which must not blur the app.
 */
@Composable
fun Modifier.dialogHaze(): Modifier {
    val fallbackNeeded = !LocalWindowInfo.current.isCrossWindowBlurEnabled
    val active = openDialogs > 0 && fallbackNeeded
    val radius by animateDpAsState(
        targetValue = if (active) HAZE_BLUR_RADIUS else 0.dp,
        animationSpec = tween(durationMillis = 200),
        label = "dialogHaze",
    )
    return if (radius > 0.dp) this.blur(radius) else this
}
