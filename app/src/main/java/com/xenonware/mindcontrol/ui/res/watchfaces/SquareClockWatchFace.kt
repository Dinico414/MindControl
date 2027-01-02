package com.xenonware.mindcontrol.ui.res.watchfaces

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.xenon.mylibrary.theme.QuicksandTitleVariable
import com.xenonware.mindcontrol.SettingsManager
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.time.Duration.Companion.milliseconds

/**
 * Square watch face: a square ring of tick marks around the edge with the time in the middle.
 * The middle shows either the big digital time with a "15 MIN" sublabel (like the reference) or
 * analog hands, picked by [SettingsManager.SquareClockMode].
 *
 * [overrideMode] and [onModeChange] let the options dialog preview the selected mode without
 * committing it to preferences until the user confirms.
 */
@Composable
fun SquareClockWatchFace(
    isActive: Boolean,
    overrideMode: SettingsManager.SquareClockMode? = null,
    onModeChange: ((SettingsManager.SquareClockMode) -> Unit)? = null,
) {
    val textMeasurer = rememberTextMeasurer()
    val context = LocalContext.current
    val mode = overrideMode ?: remember(context) { SettingsManager.getSquareClockMode(context) }
    val is24Hour = is24HourClock(context)
    val litTickColor = MaterialTheme.colorScheme.primary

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
    val hour24 = calendar.get(Calendar.HOUR_OF_DAY)
    val minute = calendar.get(Calendar.MINUTE)
    val second = calendar.get(Calendar.SECOND)
    val millis = calendar.get(Calendar.MILLISECOND)
    val hour12 = (hour24 % 12).let { if (it == 0) 12 else it }
    val displayHour = if (is24Hour) hour24 else hour12

    Canvas(
        modifier = Modifier
            .fillMaxWidth(1.0f)
            .aspectRatio(1f)
            .graphicsLayer(alpha = animatedAlpha)
        ) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val half = min(w, h) / 2f

        // Tick ring: 60 ticks, one per second, fanning out radially from the centre. Tick 0
        // points straight up and each next tick is 6° further clockwise, so tick 30 is dead
        // centre at the bottom. Each tick is a short radial segment whose outer end sits on the
        // rounded-square outline, so the ends line up with the square (not a circle) and the
        // gaps between ticks grow towards the corners.
        //
        // Fit the rounded square to the canvas: the corners (its farthest points) touch the
        // canvas edge, so no tick is ever clipped off. Because the corners reach
        // sqrt(2)*(H-r)+r from the centre for a flat-side-at-H square, H is scaled down by that
        // factor to keep the whole shape inside the canvas.
        val cornerRadiusFrac = 0.36f
        val cornerReach = sqrt(2f) * (1f - cornerRadiusFrac) + cornerRadiusFrac
        val ringHalf = half / cornerReach
        val cornerRadius = ringHalf * cornerRadiusFrac
        // Lit ticks are drawn thicker than the remaining (dark) ones, which read as a thin
        // ring, while the elapsed seconds stand out.
        val litTickWidth = half * 0.036f
        val unlitTickWidth = litTickWidth * 0.5f
        val tickLen = half * 0.10f
        val unlitColor = Color.White.copy(alpha = 0.18f)

        val tickCount = 60
        val elapsedSeconds = second
        val isAnalog = mode == SettingsManager.SquareClockMode.ANALOG
        for (i in 0 until tickCount) {
            // Outward direction of this tick: tick 0 straight up, then 6° clockwise per tick.
            val angle = Math.toRadians((i * 6f - 90f).toDouble())
            val dx = cos(angle).toFloat()
            val dy = sin(angle).toFloat()

            // Five-minute marks (every 5th tick) are the "major" ones: lit and twice as long.
            val isFiveMinute = i % 5 == 0
            // 12/3/6/9 o'clock are the quarter-hour marks: they stay in the ring like any
            // other tick, but keep the normal length (only the non-quarter 5-minute marks
            // stretch to 2x).
            val isQuarterHour = i == 0 || i == 15 || i == 30 || i == 45
            val isLongMark = isFiveMinute && !isQuarterHour

            // In analog mode the ring is static: every tick is dark except the five-minute
            // marks, which are lit and twice as long (except 12/3/6/9). In digital mode the
            // ring fills with the seconds.
            val lit = if (isAnalog) isFiveMinute else i <= elapsedSeconds
            val len = if (isAnalog && isLongMark) tickLen * 2f else tickLen

            // Distance from the centre to where this ray meets the rounded square. This is
            // the only point the ray shares with the outline; the tick extends inward from
            // it by a fixed length, so every tick is the same size and ends on the outline.
            val radius = rayToRoundedSquare(dx, dy, ringHalf, cornerRadius)
            val end = Offset(cx + dx * radius, cy + dy * radius)
            val start = Offset(cx + dx * (radius - len), cy + dy * (radius - len))

            drawLine(
                color = if (lit) litTickColor else unlitColor,
                start = start,
                end = end,
                strokeWidth = if (lit) litTickWidth else unlitTickWidth,
                cap = StrokeCap.Round
            )
        }

        // Middle: digital time or analog hands.
        if (mode == SettingsManager.SquareClockMode.ANALOG) {
            // Hands match the Simple face: hollow pill outlines for hour and minute, a
            // primary-colored second hand, and the same three-ring centre dot.
            val hourAngle = (hour12 + minute / 60f) * 30f - 90f
            val hourRad = Math.toRadians(hourAngle.toDouble())
            drawPillHand(
                cx, cy,
                startR = half * 0.14f, endR = half * 0.44f,
                thickness = half * 0.084f,
                angleRad = hourRad,
                outlineColor = Color.White,
                outlineWidth = half * 0.018f,
                fillColor = null
            )

            val minuteRad = Math.toRadians((minute + second / 60f) * 6f - 90.0)
            drawPillHand(
                cx, cy,
                startR = half * 0.14f, endR = half * 0.64f,
                thickness = half * 0.068f,
                angleRad = minuteRad,
                outlineColor = Color.White,
                outlineWidth = half * 0.018f,
                fillColor = null
            )

            if (isActive) {
                val secondRad = Math.toRadians((second + millis / 1000f) * 6f - 90.0)
                // Stops just short of the hour numerals (they sit at 0.74*ringHalf), so the
                // hand never cuts through 12/3/6/9.
                val secondReach = ringHalf * 0.66f
                drawLine(
                    color = litTickColor,
                    start = Offset(cx - half * 0.14f * cos(secondRad).toFloat(), cy - half * 0.14f * sin(secondRad).toFloat()),
                    end = Offset(cx + secondReach * cos(secondRad).toFloat(), cy + secondReach * sin(secondRad).toFloat()),
                    strokeWidth = half * 0.012f,
                    cap = StrokeCap.Round
                )
            }

            drawCircle(color = Color.White, radius = half * 0.045f, center = Offset(cx, cy))
            drawCircle(color = Color.Black, radius = half * 0.028f, center = Offset(cx, cy))
            drawCircle(color = litTickColor, radius = half * 0.016f, center = Offset(cx, cy))

            // Hour numerals at 12/3/6/9, sitting just inside the ring where those
            // quarter-hour ticks are.
            val numeralStyle = TextStyle(
                color = Color.White,
                fontSize = (half * 0.16f / density / fontScale).sp,
                fontWeight = FontWeight.Bold,
                fontFamily = QuicksandTitleVariable,
                textAlign = TextAlign.Center
            )
            val numeralRadius = ringHalf * 0.74f
            val numerals = listOf(
                "12" to -90.0,
                "3" to 0.0,
                "6" to 90.0,
                "9" to 180.0,
            )
            for ((label, angleDeg) in numerals) {
                val rad = Math.toRadians(angleDeg)
                val layout = textMeasurer.measure(label, numeralStyle)
                val px = cx + numeralRadius * cos(rad).toFloat()
                val py = cy + numeralRadius * sin(rad).toFloat()
                // 12 and 6 stretch horizontally to 2x their width; 3 and 9 stretch
                // vertically to 2x their height. drawText can't scale, so each numeral is
                // drawn inside a transform scaled about its own centre.
                val stretchX = if (angleDeg == -90.0 || angleDeg == 90.0) 2f else 1f
                val stretchY = if (angleDeg == 0.0 || angleDeg == 180.0) 2f else 1f
                scale(stretchX, stretchY, pivot = Offset(px, py)) {
                    drawText(
                        textLayoutResult = layout,
                        topLeft = Offset(px - layout.size.width / 2f, py - layout.size.height / 2f)
                    )
                }
            }
        } else {
            val timeText = String.format(Locale.getDefault(), "%02d:%02d", displayHour, minute)
            val timeStyle = TextStyle(
                color = Color.White,
                fontSize = (half * 0.46f / density / fontScale).sp,
                fontWeight = FontWeight.Bold,
                fontFamily = QuicksandTitleVariable,
                textAlign = TextAlign.Center
            )
            val timeLayout = textMeasurer.measure(timeText, timeStyle)
            drawText(
                textLayoutResult = timeLayout,
                topLeft = Offset(cx - timeLayout.size.width / 2f, cy - timeLayout.size.height / 2f)
            )

        }
    }
}

/**
 * Distance from the centre to where the ray with unit direction ([dx],[dy]) leaves the
 * rounded square of half-extent [half] and corner radius [radius].
 *
 * The flat sides sit exactly at +/-[half], and each corner is an arc of radius [radius]
 * whose centre is inset by [radius], so the whole rounded square stays inside the
 * axis-aligned box [half] x [half] (the corners never poke past it).
 */
private fun rayToRoundedSquare(dx: Float, dy: Float, half: Float, radius: Float): Float {
    val innerHalf = half - radius

    // The ray reaches the vertical flat side at half/|dx| and the horizontal one at half/|dy|.
    // Whichever comes first is the exit point, provided the ray is still within the straight
    // part of that side (i.e. the other coordinate is <= innerHalf there).
    val enterX = if (abs(dx) > 1e-6f) half / abs(dx) else Float.MAX_VALUE
    val enterY = if (abs(dy) > 1e-6f) half / abs(dy) else Float.MAX_VALUE
    val hitOtherX = abs(dy) * enterX
    val hitOtherY = abs(dx) * enterY

    val flatHitsVertical = hitOtherX <= innerHalf + 1e-5f
    val flatHitsHorizontal = hitOtherY <= innerHalf + 1e-5f

    if (flatHitsVertical || flatHitsHorizontal) {
        return when {
            flatHitsVertical && flatHitsHorizontal -> min(enterX, enterY)
            flatHitsVertical -> enterX
            else -> enterY
        }
    }

    // Corner arc: solve |p - cornerCentre| = radius along the ray, taking the far root.
    val cornerX = (if (dx > 0f) 1f else -1f) * innerHalf
    val cornerY = (if (dy > 0f) 1f else -1f) * innerHalf
    val b = dx * cornerX + dy * cornerY
    val c = cornerX * cornerX + cornerY * cornerY - radius * radius
    val disc = b * b - c
    return b + sqrt(disc)
}

