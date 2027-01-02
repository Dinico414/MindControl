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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.xenonware.mindcontrol.MediaInfo
import com.xenonware.mindcontrol.ui.res.UnifiedAodStyle
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun SimpleRingAodStyle(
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
        watchFace = { GlassWatch { SimpleRingWatchFace(isActive = isActive) } }
    )
}

/**
 * Same dial as [SimpleWatchFace], with two changes:
 *  – the hour numbers are drawn at half the height
 *  – a faint ring sits behind everything, framing the dial
 */
@Composable
fun SimpleRingWatchFace(isActive: Boolean) {
    val textMeasurer = rememberTextMeasurer()
    val context = LocalContext.current
    val scheme = remember(context) { dynamicDarkColorScheme(context) }
    val secondColor = scheme.primary

    val animatedAlpha by animateFloatAsState(
        targetValue = if (isActive) 1f else 0.7f,
        animationSpec = tween(500),
        label = "alpha"
    )

    var time by remember { mutableLongStateOf(watchNow()) }
    LaunchedEffect(isActive) {
        if (previewTimeMillis != null) return@LaunchedEffect
        while (true) {
            time = watchNow()
            if (isActive) delay(16.milliseconds) else delay(1000.milliseconds)
        }
    }

    val calendar = Calendar.getInstance().apply { timeInMillis = time }
    val hour = calendar.get(Calendar.HOUR)
    val minute = calendar.get(Calendar.MINUTE)
    val second = calendar.get(Calendar.SECOND)
    val millis = calendar.get(Calendar.MILLISECOND)

    Canvas(
        modifier = Modifier
            .fillMaxWidth(0.78f)
            .aspectRatio(1f)
            .graphicsLayer(alpha = animatedAlpha)
    ) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = w / 2f

        // Awake: solid band filling the space between the two rings, at the same 0.3 alpha.
        // Drawing it as one thick stroke keeps it transparent to whatever sits behind the dial,
        // and it is painted first so the ticks, numbers and hands all land on top of it.
        // Battery saver: the fill is dropped and only the two hairline borders remain.
        val outerRing = r * 0.99f
        val innerRing = r * 0.67f
        if (isActive) {
            drawCircle(
                color = Color.White.copy(alpha = 0.3f),
                radius = (outerRing + innerRing) / 2f,
                center = Offset(cx, cy),
                style = Stroke(width = outerRing - innerRing)
            )
        } else {
            drawCircle(
                color = Color.White.copy(alpha = 0.3f),
                radius = outerRing,
                center = Offset(cx, cy),
                style = Stroke(width = r * 0.016f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.3f),
                radius = innerRing,
                center = Offset(cx, cy),
                style = Stroke(width = r * 0.014f)
            )
        }

        for (i in 0 until 60) {
            val angleDeg = i * 6f - 90f
            val rad = Math.toRadians(angleDeg.toDouble())
            val isMain = i % 5 == 0
            // Hour ticks at two thirds of their previous length.
            val tickLen = if (isMain) r * 0.077f else r * 0.045f
            val strokeWidth = if (isMain) r * 0.018f else r * 0.009f
            val alpha = if (isMain) 0.9f else 0.45f
            // Left a little clear of the outer ring so the ticks sit inside it.
            val outer = r * 0.945f
            drawLine(
                color = Color.White.copy(alpha = alpha),
                start = Offset(cx + (outer - tickLen) * cos(rad).toFloat(), cy + (outer - tickLen) * sin(rad).toFloat()),
                end = Offset(cx + outer * cos(rad).toFloat(), cy + outer * sin(rad).toFloat()),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        }

        // Hour numbers at half the height of SimpleWatchFace's, widened so the halved
        // height does not leave them looking pinched.
        val numStyle = TextStyle(
            color = Color.White,
            fontSize = (r * 0.12f / density / fontScale).sp,
            fontWeight = FontWeight(1000),
            fontFamily = flexFontFamily(
                weight = 600,
                width = 150f,
                grade = 0,
                counterWidth = 323,
                figureHeight = 788,
            )
        )
        // Push the numbers out as far as they go without touching the ticks: the longest tick
        // reaches in to (tickOuter - hourTickLen), so the glyphs are set just inside that.
        val tickOuter = r * 0.945f
        val longestTick = r * 0.077f
        val tickInner = tickOuter - longestTick
        val numLayouts = (1..12).map { textMeasurer.measure(it.toString(), numStyle) }
        val halfNumHeight = (numLayouts.maxOf { it.size.height } / 2f)
        val numRadius = tickInner - halfNumHeight - r * 0.03f
        for (n in 1..12) {
            val numDeg = n * 30f
            val rad = Math.toRadians((numDeg - 90f).toDouble())
            val anchor = Offset(cx + numRadius * cos(rad).toFloat(), cy + numRadius * sin(rad).toFloat())
            val layout = numLayouts[n - 1]
            rotate(degrees = numDeg, pivot = anchor) {
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(
                        anchor.x - layout.size.width / 2f,
                        anchor.y - layout.size.height / 2f - layout.size.height * 0.04f
                    )
                )
            }
        }

        val hourAngle = (hour + minute / 60f) * 30f - 90f
        val hourRad = Math.toRadians(hourAngle.toDouble())
        drawPillHand(
            cx, cy,
            startR = r * 0.16f, endR = r * 0.52f,
            thickness = r * 0.105f,
            angleRad = hourRad,
            outlineColor = Color.White,
            outlineWidth = r * 0.022f,
            fillColor = null
        )

        val minuteAngle = (minute + second / 60f) * 6f - 90f
        val minuteRad = Math.toRadians(minuteAngle.toDouble())
        drawPillHand(
            cx, cy,
            startR = r * 0.16f, endR = r * 0.76f,
            thickness = r * 0.085f,
            angleRad = minuteRad,
            outlineColor = Color.White,
            outlineWidth = r * 0.022f,
            fillColor = null
        )

        if (isActive) {
            val secondAngle = (second + millis / 1000f) * 6f - 90f
            val secondRad = Math.toRadians(secondAngle.toDouble())
            drawLine(
                color = secondColor,
                start = Offset(cx - r * 0.14f * cos(secondRad).toFloat(), cy - r * 0.14f * sin(secondRad).toFloat()),
                end = Offset(cx + r * 0.86f * cos(secondRad).toFloat(), cy + r * 0.86f * sin(secondRad).toFloat()),
                strokeWidth = r * 0.012f,
                cap = StrokeCap.Round
            )
        }

        drawCircle(color = Color.White, radius = r * 0.045f, center = Offset(cx, cy))
        drawCircle(color = Color.Black, radius = r * 0.028f, center = Offset(cx, cy))
        drawCircle(color = secondColor, radius = r * 0.016f, center = Offset(cx, cy))
    }
}
