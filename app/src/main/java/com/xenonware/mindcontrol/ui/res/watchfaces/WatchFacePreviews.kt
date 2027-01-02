package com.xenonware.mindcontrol.ui.res.watchfaces

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.xenonware.mindcontrol.SettingsManager
import com.xenonware.mindcontrol.ui.theme.Palette
import com.xenonware.mindcontrol.ui.theme.PaletteTheme
import java.util.Calendar

/**
 * Time source for the watch faces. In a @Preview [previewTimeMillis] is set so every face
 * shows the same frozen time instead of ticking live.
 */
@Volatile
internal var previewTimeMillis: Long? = null

/** Current time in millis, or the frozen preview time when one is active. */
internal fun watchNow(): Long = previewTimeMillis ?: System.currentTimeMillis()

/**
 * Whether the face should show the hour in 24-hour form. In a @Preview [previewIs24Hour]
 * overrides the system setting, because layout lib has no real user setting to read.
 */
@Volatile
internal var previewIs24Hour: Boolean? = null

/** True when the clock should use 24-hour time, honoring the preview override first. */
internal fun is24HourClock(context: Context): Boolean =
    previewIs24Hour ?: DateFormat.is24HourFormat(context)

/** The classic "watch advert" time: 10:10:30. */
internal fun defaultPreviewTime(): Long = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, 22)
    set(Calendar.MINUTE, 10)
    set(Calendar.SECOND, 30)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

/**
 * Freezes the watch faces at [time] for as long as this composable is alive.
 *
 * The assignment happens during composition, not in the effect: the faces read [watchNow]
 * while their own `remember` runs, which is before any effect would have been dispatched.
 */
@Composable
internal fun FrozenWatchTime(time: Long, is24Hour: Boolean = true) {
    previewTimeMillis = time
    previewIs24Hour = is24Hour
    DisposableEffect(time) {
        onDispose {
            previewTimeMillis = null
            previewIs24Hour = null
        }
    }
}

/**
 * Preview board showing every watch face at the classic 10:10:30 "watch advert" time.
 *
 * The preview time is frozen through [FrozenWatchTime] so no face ticks in the preview
 * pane, and each face is drawn with the normal AOD black background it gets on device.
 */
@Composable
private fun WatchFacePreviewBoard(is24Hour: Boolean = true, content: @Composable () -> Unit) {
    FrozenWatchTime(defaultPreviewTime(), is24Hour = is24Hour)
    PaletteTheme(palette = Palette.Black, darkTheme = true) {
        Box(
            modifier = Modifier
                .aspectRatio(1f)
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

/**
 * TextWatches
 * StartDialog
 */
@Preview(name = "Stacked (Modern)", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun StackedWatchFacePreview() {
    WatchFacePreviewBoard { StackedWatchFace(isActive = true) }
}

@Preview(name = "Inline (Modern)", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun InlineWatchFacePreview() {
    WatchFacePreviewBoard { InlineWatchFace(isActive = true) }
}

@Preview(name = "Nothing Dot (Stacked)", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun StackedDotWatchFacePreview() {
    WatchFacePreviewBoard { StackedDotWatchFace(isActive = true) }
}

@Preview(name = "Nothing Dot (Inline)", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun InlineDotWatchFacePreview() {
    WatchFacePreviewBoard { InlineDotWatchFace(isActive = true) }
}

@Preview(name = "Digital (Stacked)", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun StackedDigitalWatchFacePreview() {
    WatchFacePreviewBoard { StackedDigitalWatchFace(isActive = true) }
}

@Preview(name = "Digital (Inline)", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun InlineDigitalWatchFacePreview() {
    WatchFacePreviewBoard { InlineDigitalWatchFace(isActive = true) }
}

@Preview(name = "Pixel (Stacked)", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun PixelStackedWatchFacePreview() {
    WatchFacePreviewBoard { PixelStackedWatchFace(isActive = true) }
}

@Preview(name = "Pixel (Inline)", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun PixelInlineWatchFacePreview() {
    WatchFacePreviewBoard { PixelInlineWatchFace(isActive = true) }
}
/**
 * EndDialog
 */

/**
 * AnalogWatches
 * StartDialog
 */

@Preview(name = "Analog Clock", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun AnalogWatchFacePreview() {
    WatchFacePreviewBoard { AnalogWatchFace(isActive = true) }
}

@Preview(name = "Analog Clock – Simple", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun SimpleWatchFacePreview() {
    WatchFacePreviewBoard { SimpleWatchFace(isActive = true) }
}

@Preview(name = "Simple Ring", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun SimpleRingWatchFacePreview() {
    WatchFacePreviewBoard { SimpleRingWatchFace(isActive = true) }
}

@Preview(name = "Analog Clock – Stretch", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun StretchWatchFacePreview() {
    WatchFacePreviewBoard { StretchWatchFace(isActive = true) }
}

@Preview(name = "Analog Clock – Planets", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun PlanetsWatchFacePreview() {
    WatchFacePreviewBoard { PlanetsWatchFace(isActive = true) }
}

@Preview(name = "Analog Clock – Abstract", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun AnalogAbstractWatchFacePreview() {
    WatchFacePreviewBoard { AnalogAbstractWatchFace(isActive = true) }
}
/**
 * EndDialog
 */

/**
 * SquareWatch
 */
@Preview(name = "Square – Digital", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun SquareClockDigitalPreview() {
    WatchFacePreviewBoard {
        SquareClockWatchFace(
            isActive = true,
            overrideMode = SettingsManager.SquareClockMode.DIGITAL,
        )
    }
}

@Preview(name = "Square – Analog", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun SquareClockAnalogPreview() {
    WatchFacePreviewBoard {
        SquareClockWatchFace(
            isActive = true,
            overrideMode = SettingsManager.SquareClockMode.ANALOG
        )
    }
}

/**
 * MorphWatch
 */
@Preview(name = "Morph – Digital", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun MorphDigitalPreview() {
    WatchFacePreviewBoard {
        MorphWatchFace(
            isActive = true,
            overrideMode = SettingsManager.MorphClockMode.DIGITAL,
        )
    }
}

@Preview(name = "Morph – Analog", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun MorphAnalogPreview() {
    WatchFacePreviewBoard {
        MorphWatchFace(
            isActive = true,
            overrideMode = SettingsManager.MorphClockMode.ANALOG,
        )
    }
}

/**
 * ConcentricWatch
 */
@Preview(name = "Concentric", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun ConcentricWatchFacePreview() {
    WatchFacePreviewBoard { ConcentricWatchFace(isActive = true) }
}

/**
 * TrackWatch
 */
@Preview(name = "Track", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun TrackWatchFacePreview() {
    WatchFacePreviewBoard { TrackWatchFace(isActive = true) }
}

/**
 * RessenceWatch
 */
@Preview(name = "Ressence", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun RessenceWatchFacePreview() {
    WatchFacePreviewBoard { RessenceWatchFace(isActive = true, batteryLevel = 80) }
}

/**
 * RingsWatch
 */
@Preview(name = "Rings", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun RingsWatchFacePreview() {
    WatchFacePreviewBoard { RingsWatchFace(isActive = true) }
}

/**
 * SpinnerWatch
 */
@Preview(name = "Spinner", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun SpinnerWatchFacePreview() {
    WatchFacePreviewBoard { SpinnerWatchFace(isActive = true) }
}

/**
 * BlockWatch
 */
@Preview(name = "Blocks", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun BlocksWatchFacePreview() {
    WatchFacePreviewBoard { QuicksandBlocksWatchFace(isActive = true) }
}

/**
 * BarsWatch
 */
@Preview(name = "Bars", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun BarsWatchFacePreview() {
    WatchFacePreviewBoard { BarsWatchFace(isActive = true) }
}

/**
 * DigitalAbstractWatch
 */
@Preview(name = "Digital Abstract", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun DigitalAbstractWatchFacePreview() {
    WatchFacePreviewBoard { DigitalAbstractWatchFace(isActive = true) }
}

/**
 * CubedWatch
 */
@Preview(name = "Cubed", showBackground = true, backgroundColor = 0xFF000000, apiLevel = 37)
@Composable
fun CubedWatchFacePreview() {
    WatchFacePreviewBoard { CubedWatchFace(isActive = true) }
}