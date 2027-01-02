package com.xenonware.mindcontrol.ui.res.watchfaces

import android.service.notification.StatusBarNotification
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.xenon.mylibrary.theme.QuicksandTitleVariable
import com.xenonware.mindcontrol.MediaInfo
import com.xenonware.mindcontrol.ui.res.UnifiedAodStyle
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.max
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun RingsAodStyle(
    isActive: Boolean,
    notifications: List<StatusBarNotification>,
    mediaInfo: MediaInfo?,
    isCharging: Boolean,
    batteryLevel: Int,
    animatedTextAlpha: Float,
    offsetY: Float,
    isMediaEnabled: Boolean = true
) {
    UnifiedAodStyle(
        isActive = isActive,
        notifications = notifications,
        mediaInfo = mediaInfo,
        isCharging = isCharging,
        batteryLevel = batteryLevel,
        animatedTextAlpha = animatedTextAlpha,
        offsetY = offsetY,
        isMediaEnabled = isMediaEnabled,
        watchFace = { GlassWatch { RingsWatchFace(isActive = isActive) } }
    )
}

/** Hour labels, 1 … 12, laid out descending clockwise. */
private val HOUR_LABELS = List(12) { (it + 1).toString() }

/** Minute / second labels in 5 steps, 05 … 55 then 00 for the full turn. */
private val STEP_LABELS = List(12) { i ->
    val value = (i + 1) * 5
    String.format(Locale.ROOT, "%02d", value % 60)
}

/** Rotation that puts label index 0 (base angle 0° = 12 o'clock) of a 12-label ring at [angleDeg]. */
private const val RING_LABEL_STEP_DEG = 30f

/** Azimuth of the fixed hand: 3 o'clock, straight to the right. */
private const val HAND_ANGLE = 90f

/**
 * Three concentric number rings that rotate under one fixed hand: a horizontal line from the
 * centre out to the rim (3 o'clock). Whatever number the hand touches is the current value.
 *
 *  – outer ring: hours, with a divider dash between every pair of numbers
 *  – middle ring: minutes in 5-minute steps, dividers as well
 *  – inner ring: seconds in 5-second steps, no dividers
 *
 * The hour ring only advances once per minute, the minute ring moves smoothly with the seconds
 * and the second ring moves smoothly with the milliseconds.
 */
@Composable
fun RingsWatchFace(isActive: Boolean) {
    val textMeasurer = rememberTextMeasurer()
    val context = LocalContext.current
    val localDensity = LocalDensity.current

    // Material You (dark): hours on the neutral surface, minutes on the accent, seconds dimmed.
    val scheme = remember(context) { dynamicDarkColorScheme(context) }
    val hourColor = scheme.onSurface
    val minuteColor = scheme.primary
    val secondColor = scheme.onSurface.copy(alpha = 0.8f)
    val hourDividerColor = scheme.onSurface.copy(alpha = 0.35f)
    val minuteDividerColor = scheme.primary.copy(alpha = 0.45f)
    val handColor = scheme.primary

    val animatedAlpha by animateFloatAsState(
        targetValue = if (isActive) 1f else 0.7f, animationSpec = tween(500), label = "alpha"
    )
    // The seconds ring disappears completely in the screen saver
    val secondsAlpha by animateFloatAsState(
        targetValue = if (isActive) 1f else 0f, animationSpec = tween(500), label = "seconds"
    )

    // Smooth while awake, once a minute in the screen saver
    var time by remember { mutableLongStateOf(watchNow()) }
    val isFullyInactive = !isActive && secondsAlpha == 0f
    LaunchedEffect(isFullyInactive) {
        if (previewTimeMillis != null) return@LaunchedEffect
        while (true) {
            time = watchNow()
            if (!isFullyInactive) {
                delay(16.milliseconds)
            } else {
                val cal = Calendar.getInstance().apply { timeInMillis = time }
                val delayToNextMinute =
                    60000L - (cal.get(Calendar.SECOND) * 1000L + cal.get(Calendar.MILLISECOND))
                delay(max(delayToNextMinute, 100L).milliseconds)
            }
        }
    }

    val calendar = Calendar.getInstance().apply { timeInMillis = time }
    val minute = calendar.get(Calendar.MINUTE)
    val second = calendar.get(Calendar.SECOND)
    val millis = calendar.get(Calendar.MILLISECOND)

    // A label at index i sits at base azimuth -i * 30° (numbers count down clockwise), so a
    // value is centred on the hand at 90° when the ring is rotated by 90 + index * 30°.
    // The rotation therefore grows with time, which turns the rings clockwise.
    val hourValue = (calendar.get(Calendar.HOUR_OF_DAY) % 12) + minute / 60f   // hours only tick per minute
    val minuteValue = minute + second / 60f
    val secondValue = second + millis / 1000f

    val hourRotation = HAND_ANGLE + (hourValue - 1f) * RING_LABEL_STEP_DEG
    val minuteRotation = HAND_ANGLE + (minuteValue / 5f - 1f) * RING_LABEL_STEP_DEG
    val secondRotation = HAND_ANGLE + (secondValue / 5f - 1f) * RING_LABEL_STEP_DEG

    Canvas(
        modifier = Modifier
            .fillMaxWidth(0.85f)
            .aspectRatio(1f)
            .graphicsLayer(alpha = animatedAlpha)
    ) {
        val r = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        fun pxToSp(px: Float): TextUnit = (px / localDensity.density / localDensity.fontScale).sp

        fun labelStyle(px: Float, color: Color, weight: FontWeight) = TextStyle(
            color = color,
            fontSize = pxToSp(px),
            fontWeight = weight,
            fontFamily = QuicksandTitleVariable
        )

        // Radius of the circle each ring's numbers sit on, evenly stepped from outside in.
        val hourRadius = r * 0.88f
        val minuteRadius = r * 0.64f
        val secondRadius = r * 0.40f

        val hourStyle = labelStyle(r * 0.105f, hourColor, FontWeight.SemiBold)
        val minuteStyle = labelStyle(r * 0.098f, minuteColor, FontWeight.Medium)
        val secondStyle = labelStyle(r * 0.088f, secondColor, FontWeight.Normal)

        // Four concentric outlines that fence in the three number rows, so each row reads as
        // a ring: the outer rim, the hour/minute boundary, the minute/second boundary and the
        // inner rim. Drawn first so the hand and numbers sit on top of them.
        val ringStrokeColor = scheme.onSurface.copy(alpha = 0.22f)
        val ringStroke = r * 0.006f
        val ringRadii = listOf(r * 0.98f, r * 0.76f, r * 0.52f, r * 0.28f)
        ringRadii.forEach { radius ->
            drawCircle(
                color = ringStrokeColor,
                radius = radius,
                center = center,
                style = Stroke(width = ringStroke)
            )
        }

        // The hand: fixed, horizontal, from the centre out to the rim.
        // Drawn underneath the rings so the number it points at stays fully readable.
        drawLine(
            color = handColor,
            start = center,
            end = Offset(center.x + r * 0.985f, center.y),
            strokeWidth = r * 0.018f,
            cap = StrokeCap.Round
        )

        drawNumberRing(
            measurer = textMeasurer,
            labels = HOUR_LABELS,
            style = hourStyle,
            center = center,
            radius = hourRadius,
            rotationDeg = hourRotation,
            highlightIndex = (hourValue.toInt() - 1).mod(HOUR_LABELS.size),
            handGap = r * 0.022f,
            dividerColor = hourDividerColor,
            dividerHalfLength = r * 0.042f,
            dividerStroke = r * 0.013f,
            alpha = 1f
        )

        drawNumberRing(
            measurer = textMeasurer,
            labels = STEP_LABELS,
            style = minuteStyle,
            center = center,
            radius = minuteRadius,
            rotationDeg = minuteRotation,
            highlightIndex = ((minuteValue / 5f).toInt() - 1).mod(STEP_LABELS.size),
            handGap = r * 0.022f,
            dividerColor = minuteDividerColor,
            dividerHalfLength = r * 0.036f,
            dividerStroke = r * 0.011f,
            alpha = 1f
        )

        if (secondsAlpha > 0f) {
            drawNumberRing(
                measurer = textMeasurer,
                labels = STEP_LABELS,
                style = secondStyle,
                center = center,
                radius = secondRadius,
                rotationDeg = secondRotation,
                highlightIndex = ((secondValue / 5f).toInt() - 1).mod(STEP_LABELS.size),
                handGap = r * 0.022f,
                dividerColor = null,
                dividerHalfLength = 0f,
                dividerStroke = 0f,
                alpha = secondsAlpha
            )
        }

        // Pivot on top of everything
        drawCircle(color = handColor, radius = r * 0.045f, center = center)
    }
}

/**
 * Draws one ring of 12 labels rotated by [rotationDeg]. When [dividerColor] is set a small
 * radial dash is drawn halfway between every pair of numbers.
 *
 * Labels are rigidly fixed to the ring: each one is drawn as though it were resting on the hand,
 * then rotated around the centre to its slot. The label currently under the hand therefore comes
 * out upright with the hand underlining it, while every other label is tilted by however far it
 * has travelled away from the hand.
 */
private fun DrawScope.drawNumberRing(
    measurer: TextMeasurer,
    labels: List<String>,
    style: TextStyle,
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    highlightIndex: Int,
    handGap: Float,
    dividerColor: Color?,
    dividerHalfLength: Float,
    dividerStroke: Float,
    alpha: Float
) {
    if (alpha <= 0f) return

    val count = labels.size
    val step = 360f / count

    // The number the hand is on is drawn a touch larger so it stays readable where the
    // hand line runs beneath it.
    val layouts = List(count) { i ->
        val labelStyle = if (i == highlightIndex) style.copy(fontSize = style.fontSize * 1.12f) else style
        measurer.measure(labels[i], labelStyle)
    }

    // A label rests on top of the hand, so its centre sits (handGap + height / 2) away from
    // the ring circle. That lift turns into a small tangential shift once the label is rotated
    // around the centre, pulling it off the middle of its slot. The shift is undone for the
    // dividers so they stay centred between the numbers.
    val lifts = List(count) { i ->
        val lift = handGap + layouts[i].size.height / 2f
        atan2(lift, radius) * 180f / PI.toFloat()
    }

    for (i in 0 until count) {
        // Numbers count down clockwise, so index i sits at -i * step.
        val azimuth = -i * step + rotationDeg
        val layout = layouts[i]

        // Paint the label as if it rested on the hand, then turn it out to its slot.
        rotate(degrees = azimuth - HAND_ANGLE, pivot = center) {
            drawText(
                textLayoutResult = layout,
                topLeft = Offset(
                    center.x + radius - layout.size.width / 2f,
                    center.y - layout.size.height - handGap
                ),
                alpha = alpha
            )
        }

        if (dividerColor != null) {
            val next = (i + 1) % count
            // Midway between this number and the next, less the lift shift of both.
            val dividerAzimuth = azimuth - step / 2f - (lifts[i] + lifts[next]) / 2f
            rotate(degrees = dividerAzimuth, pivot = center) {
                drawLine(
                    color = dividerColor,
                    start = Offset(center.x, center.y - radius - dividerHalfLength),
                    end = Offset(center.x, center.y - radius + dividerHalfLength),
                    strokeWidth = dividerStroke,
                    cap = StrokeCap.Round,
                    alpha = alpha * dividerColor.alpha
                )
            }
        }
    }
}
