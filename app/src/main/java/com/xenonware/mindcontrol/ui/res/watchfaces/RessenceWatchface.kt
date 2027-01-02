package com.xenonware.mindcontrol.ui.res.watchfaces

import android.service.notification.StatusBarNotification
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Battery0Bar
import androidx.compose.material.icons.rounded.Battery1Bar
import androidx.compose.material.icons.rounded.Battery2Bar
import androidx.compose.material.icons.rounded.Battery3Bar
import androidx.compose.material.icons.rounded.Battery4Bar
import androidx.compose.material.icons.rounded.Battery5Bar
import androidx.compose.material.icons.rounded.Battery6Bar
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.xenon.mylibrary.theme.QuicksandTitleVariable
import com.xenonware.mindcontrol.MediaInfo
import com.xenonware.mindcontrol.ui.res.UnifiedAodStyle
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun RessenceAodStyle(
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
        watchFace = { GlassWatch { RessenceWatchFace(isActive = isActive, batteryLevel = batteryLevel) } }
    )
}

/**
 * Ressence Type 3–inspired face, laid out like [TrackWatchFace]: the minute hand and a cross of
 * subdials rotate together once per minute around a fixed outer minute ring.
 *
 *  – outer: fixed minute ring (numerals 00 … 55 with minute ticks, 12 o'clock marker)
 *  – centre: big minute hand only; there is no centre dot
 *  – 180° opposite the minute hand: the hour subdial (half the size of the minute face), with
 *    odd-hour numerals / even-hour dashes and a medium hour hand
 *  – −75° (where Track's digital pill sat): the weekday gauge — Mon–Fri are separate pills, while
 *    the weekend (Sat + Sun) is one merged pill coloured in the theme's tertiary accent
 *  – +75° (where Track's date sat): the battery gauge — five segments around 90% of the circle
 *    (leaving a gap at the bottom for a vertical battery icon): a red outlined low segment from
 *    5–25%, three filled mid segments from 25–75% and a green outlined high segment from 75–95%
 *
 * The weekday and battery gauges are each half the size of the hour subdial.
 */
@Composable
fun RessenceWatchFace(isActive: Boolean, batteryLevel: Int = -1) {
    val textMeasurer = rememberTextMeasurer()
    val context = LocalContext.current
    val localDensity = LocalDensity.current

    // Material You colors: always the wallpaper-based dark scheme, like the other faces.
    val scheme = remember(context) { dynamicDarkColorScheme(context) }
    val accent = scheme.primary
    val onSurface = scheme.onSurface
    val tertiary = scheme.tertiary
    val onSurface25 = onSurface.copy(alpha = 0.25f)
    // Shared dim white for the secondary details: weekday pills, minute ticks, hour dividers
    // and the day-of-month ring.
    val detailWhite = Color.White.copy(alpha = 0.6f)

    // Google Material battery icon for the current level (0..6 bars, full at 100%).
    val batteryIcon: ImageVector = remember(batteryLevel) {
        val icons = listOf(
            Icons.Rounded.Battery0Bar,
            Icons.Rounded.Battery1Bar,
            Icons.Rounded.Battery2Bar,
            Icons.Rounded.Battery3Bar,
            Icons.Rounded.Battery4Bar,
            Icons.Rounded.Battery5Bar,
            Icons.Rounded.Battery6Bar,
        )
        val pct = batteryLevel.coerceIn(0, 100)
        if (pct >= 100) Icons.Rounded.BatteryFull else icons[pct * 6 / 100]
    }
    val batteryPainter = rememberVectorPainter(batteryIcon)

    val animatedAlpha by animateFloatAsState(
        targetValue = if (isActive) 1f else 0.7f, animationSpec = tween(500), label = "alpha"
    )
    // The battery gauge stays visible in AOD; nothing fades out, so no seconds alpha is needed.

    var time by remember { mutableLongStateOf(watchNow()) }
    val isFullyInactive = !isActive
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
    val hour = calendar.get(Calendar.HOUR_OF_DAY)
    val minute = calendar.get(Calendar.MINUTE)
    val second = calendar.get(Calendar.SECOND)
    val millis = calendar.get(Calendar.MILLISECOND)
    // Monday = 0 … Saturday = 5, Sunday = 6.
    val dayIdx = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7
    val dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH)
    val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)

    Canvas(
        modifier = Modifier
            .fillMaxWidth(0.85f)
            .aspectRatio(1f)
            .graphicsLayer(alpha = animatedAlpha)
    ) {
        val r = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        fun pxToSp(px: Float): TextUnit =
            (px / localDensity.density / localDensity.fontScale).sp

        fun style(sizePx: Float, color: Color, weight: FontWeight = FontWeight.Medium) = TextStyle(
            color = color,
            fontSize = pxToSp(sizePx),
            fontWeight = weight,
            fontFamily = QuicksandTitleVariable
        )

        // The cross rotates smoothly with the minute hand.
        val minuteAngle = (minute + second / 60f) * 6f
        val hourAngle = ((hour % 12) + minute / 60f) * 30f

        // Sizes: the hour subdial is half the minute face — and the minute face includes the
        // outer ring with the minute numbers — while the weekday / seconds gauges are each half
        // the hour subdial. The hour subdial sits on the opposite side of the minute hand at an
        // orbit equal to its own radius, so it spans from the centre out to the minute ring.
        val rMinuteFace = r * 0.835f
        val rHour = rMinuteFace * 0.5f     // 0.4175 r
        val rOrbit = rHour                 // touches the centre and the minute ring
        val rSmall = rHour * 0.5f          // 0.209 r
        // The minute hand is kept short so it leaves a clear gap to the outer minute ring, and
        // starts further from the centre so it clears the hour subdial plate that sits behind it.
        val minuteHandR = r * 0.655f
        val minuteHandInner = r * 0.075f

        // The rotating cross is asymmetric: it reaches 2*rHour toward the hour subdial and only
        // minuteHandR toward the minute tip. Slide the whole rigid group forward along the minute
        // axis by half that difference so its visual centre sits on the dial centre instead of
        // leaning toward the hour subdial.
        val crossShift = (2f * rHour - minuteHandR) / 2f
        val pivot = polar(center, crossShift, minuteAngle)

        // 180° opposite the minute hand = hour subdial, −75° = weekday, +75° = seconds.
        // The two small gauges sit 5px further out along their existing angles, away from
        // the hour face.
        val hourCenter = polar(pivot, rOrbit, minuteAngle + 180f)
        val dayCenter = polar(pivot, rOrbit + 5f, minuteAngle - 60f)
        val secCenter = polar(pivot, rOrbit + 5f, minuteAngle + 60f)

        val plateStroke = Stroke(width = r * 0.006f)

        // ---------------------------------------------------------------
        // 1. Fixed minute ring: markers / upright numbers, with equal ticks in between
        // ---------------------------------------------------------------
        // The minute band is fenced by two rings; its contents sit on their exact midpoint.
        val rMinuteInnerRing = r * 0.815f - r * 0.060f + 14f - 4f
        val rMinuteOuterRing = r * 0.815f + r * 0.052f + 16f
        val rMinuteNum = (rMinuteInnerRing + rMinuteOuterRing) / 2f

        // Hour subdial plate first, so the minute numerals sit on top of its outline. It gets a
        // second ring just inside its own edge, like the two gauges.
        drawCircle(color = onSurface25, radius = rHour, center = hourCenter, style = plateStroke)
        // Inner hour ring sits between the hand tip (0.60 rHour) and the numerals (0.86 rHour).
        drawCircle(color = onSurface25, radius = rHour * 0.73f, center = hourCenter, style = plateStroke)
        // Same size and weight as the hour numerals in the hour subdial (5% smaller).
        val minuteNumStyle = style(rHour * 0.30f * 0.95f, onSurface, FontWeight.Medium)
        // Seconds hand: only lights up the item under the current second, staying primary.
        val secondTick = second
        for (i in 0 until 60) {
            val angle = i * 6f
            val isSecond = i == secondTick
            if (i % 5 == 0) {
                val pos = polar(center, rMinuteNum, angle)
                val itemColor = if (isSecond) accent else onSurface
                when {
                    // Every 10-minute mark is a symbol: 30 is an outward-facing triangle like
                    // the Track face's marker (no centre dot); 00, 10, 20, 40, 50 are rings.
                    i == 30 -> drawOutwardMarker(pos, angle, r * 0.105f, itemColor)
                    i % 10 == 0 -> drawCircle(
                        color = itemColor,
                        radius = r * 0.034f,
                        center = pos,
                        style = Stroke(width = r * 0.013f)
                    )
                    else -> {
                        // Minute numbers stay upright: bottom down, like the hour numerals.
                        // Narrowed to 4/5 of their width, height untouched.
                        val layout = textMeasurer.measure(
                            String.format(Locale.getDefault(), "%02d", i), minuteNumStyle.copy(color = itemColor)
                        )
                        scale(scaleX = 0.8f, scaleY = 1f, pivot = pos) {
                            drawCentered(layout, pos)
                        }
                    }
                }
            } else {
                // Uniform tick between the numbers, sitting in the numeral band rather than
                // out at the rim. The current second is lit in primary.
                drawLine(
                    color = if (isSecond) accent else detailWhite,
                    start = polar(center, rMinuteNum - r * 0.021f, angle),
                    end = polar(center, rMinuteNum + r * 0.021f, angle),
                    strokeWidth = if (isSecond) r * 0.020f else r * 0.013f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Rings fencing the minute band.
        drawCircle(
            color = onSurface25,
            radius = rMinuteInnerRing,
            center = center,
            style = plateStroke
        )
        drawCircle(
            color = onSurface25,
            radius = rMinuteOuterRing,
            center = center,
            style = plateStroke
        )

        // ---------------------------------------------------------------
        // 1b. Day-of-month ring in the band the minute ticks used to occupy.
        //     One label per day of the current month, today at the bottom, the ring
        //     turning clockwise as the date advances, each bottom pointing outward.
        // ---------------------------------------------------------------
        // Centred between the minute outer ring and the date outer ring.
        val rDateOuterRing = r * 0.960f + 16f
        val rDayNum = (rMinuteOuterRing + rDateOuterRing) / 2f
        // Lighter than the hour and minute numbers: thin weight, dimmed white.
        val dayNumStyle = style(
            r * 0.080f,
            detailWhite,
            FontWeight.Light
        )
        val dayStep = 360f / daysInMonth
        for (d in 1..daysInMonth) {
            val angle = 180f - (d - dayOfMonth) * dayStep
            val pos = polar(center, rDayNum, angle)
            val layout = textMeasurer.measure(d.toString(), dayNumStyle)
            rotate(angle - 180f, pivot = pos) { drawCentered(layout, pos) }
        }
        // Ring just outside the date numbers — pushed 12px further out than the 0.960 r base.
        drawCircle(
            color = onSurface25,
            radius = r * 0.960f + 16f,
            center = center,
            style = plateStroke
        )

        // ---------------------------------------------------------------
        // 2. Hour subdial (opposite the minute hand) — odd numerals, even dashes
        // ---------------------------------------------------------------
        val hourNumStyle = style(rHour * 0.30f * 0.95f, onSurface, FontWeight.Medium)
        // Numerals and dividers sit on the exact midpoint between the hour subdial's two rings.
        val rHourOuterRing = rHour
        val rHourInnerRing = rHour * 0.73f
        val hourRingR = (rHourOuterRing + rHourInnerRing) / 2f
        for (h in 1..12) {
            val angle = h * 30f
            if (h % 2 == 1) {
                val layout = textMeasurer.measure(h.toString(), hourNumStyle)
                drawCentered(layout, polar(hourCenter, hourRingR, angle))
            } else {
                // Dashes are two thirds of their previous length (half-extent 0.11 r -> 0.0733 r).
                drawLine(
                    color = detailWhite,
                    start = polar(hourCenter, hourRingR - rHour * 0.0733f, angle),
                    end = polar(hourCenter, hourRingR + rHour * 0.0733f, angle),
                    strokeWidth = rHour * 0.055f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Medium hour hand, turning inside its own subdial.
        // Same tapered design as the minute hand: 85% of its length points from the centre out
        // to the hour, 15% pokes out behind the centre. No centre dot.
        drawTaperedHand(
            pivot = hourCenter,
            angleDeg = hourAngle,
            inner = -rHour * 0.60f * 0.15f / 0.85f,
            outer = rHour * 0.60f,
            centreWidth = rHour * 0.13f * 4f / 3f,
            tipWidth = rHour * 0.13f * 2f / 3f,
            color = onSurface
        )

        // ---------------------------------------------------------------
        // 3. Weekday gauge (−75°): 5 weekday pills + 1 merged weekend pill
        // ---------------------------------------------------------------
        // The gauge's outline ring is 4px larger than the content radius, so only the ring
        // grows — the pills, pointer and everything inside keep their size and position.
        drawCircle(
            color = onSurface25,
            radius = rSmall + 4f,
            center = dayCenter,
            style = plateStroke
        )
        // Second ring on the inside, 6px smaller.
        drawCircle(
            color = onSurface25,
            radius = (rSmall - rSmall * 0.15f / 2f) - 10f,
            center = dayCenter,
            style = plateStroke
        )

        // Pill thickness stays as it was, the pills themselves moved out to hug the gauge
        // edge, and the gap between them is halved.
        val step = 360f / 7f
        val gapDeg = 12f
        val pillStrokeWidth = rSmall * 0.15f
        // Centred between the two gauge rings: outer ring (rSmall + 4) and inner ring
        // ((rSmall - stroke/2) - 10). The pill's centreline sits on the exact midpoint.
        val rDayOuterRing = rSmall + 4f
        val rDayInnerRing = (rSmall - pillStrokeWidth / 2f) - 10f
        val pillRadius = (rDayOuterRing + rDayInnerRing) / 2f
        // Rim thickness of the weekend outline; the weekday pills are exactly as thick as the
        // gap left between the weekend's outer and inner borders.
        val rim = rSmall * 0.032f
        val weekdayThickness = pillStrokeWidth - 2f * rim

        for (pill in 0 until 6) {
            val startSlot = if (pill < 5) pill else 5
            val endSlot = if (pill < 5) pill + 1 else 7
            val startDeg = startSlot * step + gapDeg / 2f
            val sweep = (endSlot - startSlot) * step - gapDeg
            if (pill == 5) {
                // Weekend: one merged pill drawn as a closed hollow outline — the outer capsule
                // shape minus an inset one, so the border runs all the way round the pill.
                val outer = arcCapsulePath(dayCenter, pillRadius, startDeg, sweep, pillStrokeWidth)
                val inner = arcCapsulePath(dayCenter, pillRadius, startDeg, sweep, pillStrokeWidth - 2f * rim)
                val border = Path().apply {
                    addPath(outer)
                    addPath(inner)
                    // Inner capsule is strictly nested, so EvenOdd leaves just the border.
                    fillType = PathFillType.EvenOdd
                }
                drawPath(border, tertiary)
            } else {
                // Every weekday pill is the same dim white — today is shown by the pointer only.
                drawArc(
                    color = detailWhite,
                    startAngle = startDeg - 90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(dayCenter.x - pillRadius, dayCenter.y - pillRadius),
                    size = Size(pillRadius * 2f, pillRadius * 2f),
                    style = Stroke(width = weekdayThickness, cap = StrokeCap.Round)
                )
            }
        }

        // Pointer at today's pill (weekend points at the centre of the merged pill).
        val dayPointerAngle = if (dayIdx < 5) (dayIdx + 0.5f) * step else 6f * step
        // Another 5% larger: every dimension scaled by another 1.05 (total 1.1025).
        drawSmallGaugeHand(
            pivot = dayCenter,
            angleDeg = dayPointerAngle,
            length = rSmall * 0.58f * 1.05f * 1.05f,
            width = rSmall * 0.12f * 1.05f * 1.05f,
            color = onSurface
        )

        // ---------------------------------------------------------------
        // 4. Battery gauge (+75°): 5 segments around 90% of the circle, empty at the left,
        //    full at the right, with a vertical battery icon in the bottom gap.
        // ---------------------------------------------------------------
        // Battery gauge outline is 4px larger than its content radius, like the weekday gauge.
        drawCircle(
            color = onSurface25,
            radius = rSmall + 4f,
            center = secCenter,
            style = plateStroke
        )
        // Second ring inside, 6px smaller like the weekday gauge.
        drawCircle(
            color = onSurface25,
            radius = (rSmall - rSmall * 0.15f / 2f) - 10f,
            center = secCenter,
            style = plateStroke
        )

        val gaugeStroke = rSmall * 0.15f
        // Centred between the two battery gauge rings, like the weekday gauge.
        val rGaugeOuterRing = rSmall + 4f
        val rGaugeInnerRing = (rSmall - gaugeStroke / 2f) - 10f
        val gaugeRadius = (rGaugeOuterRing + rGaugeInnerRing) / 2f
        val gaugeRim = rSmall * 0.032f
        // 100% of the gauge covers 95% of the circle (342°); the remaining 5% is the gap at
        // the bottom that holds the battery icon. Start and sweep are derived so the gap is
        // always exactly centred on 180° (6 o'clock), the low end on the left and the high
        // end on the right.
        val gaugeSweepFull = 342f
        val gaugeStart = 180f + (360f - gaugeSweepFull) / 2f
        // Saturated red so it reads as a warning colour even against the dim white segments.
        val lowColor = Color(0xFFFF3B30)
        val highColor = Color(0xFF7BC67E)

        fun gaugeDeg(percent: Float) = gaugeStart + gaugeSweepFull * percent / 100f

        // Section boundaries in degrees relative to the gauge sweep (0 .. gaugeSweepFull).
        // The end sections start 2.5° in from each end instead of 5% in (5% of 342° = 17.1°),
        // so the gauge really uses 95% of the circle: the red starts at 2.5° and the green ends
        // 2.5° before the end of the sweep.
        val sections = listOf(
            2.5f to gaugeDeg(25f) - gaugeStart,
            gaugeDeg(25f) - gaugeStart to gaugeDeg(41.67f) - gaugeStart,
            gaugeDeg(41.67f) - gaugeStart to gaugeDeg(58.33f) - gaugeStart,
            gaugeDeg(58.33f) - gaugeStart to gaugeDeg(75f) - gaugeStart,
            gaugeDeg(75f) - gaugeStart to gaugeSweepFull - 2.5f,
        )
        // Same angular gap as the weekday indicator.
        val sectionGap = 12f
        sections.forEachIndexed { index, (from, to) ->
            val startDeg = gaugeStart + from + sectionGap / 2f
            val sweepDeg = (to - from) - sectionGap
            val outlined = index == 0 || index == 4
            if (outlined) {
                val rimColor = if (index == 0) lowColor else highColor
                val outer = arcCapsulePath(secCenter, gaugeRadius, startDeg, sweepDeg, gaugeStroke)
                val inner = arcCapsulePath(secCenter, gaugeRadius, startDeg, sweepDeg, gaugeStroke - 2f * gaugeRim)
                val border = Path().apply {
                    addPath(outer)
                    addPath(inner)
                    fillType = PathFillType.EvenOdd
                }
                drawPath(border, rimColor)
            } else {
                drawArc(
                    color = detailWhite,
                    startAngle = startDeg - 90f,
                    sweepAngle = sweepDeg,
                    useCenter = false,
                    topLeft = Offset(secCenter.x - gaugeRadius, secCenter.y - gaugeRadius),
                    size = Size(gaugeRadius * 2f, gaugeRadius * 2f),
                    style = Stroke(width = gaugeStroke - 2f * gaugeRim, cap = StrokeCap.Round)
                )
            }
        }

        // Battery hand: a tapered needle pointing at the current charge level around the gauge,
        // 95% forward / 5% behind the gauge centre, same design as the other hands.
        val chargePercent = batteryLevel.coerceIn(0, 100).toFloat()
        val chargeDeg = gaugeStart + gaugeSweepFull * chargePercent / 100f
        // Same hand size as the weekday pointer.
        drawSmallGaugeHand(
            pivot = secCenter,
            angleDeg = chargeDeg,
            length = rSmall * 0.58f * 1.05f * 1.05f,
            width = rSmall * 0.12f * 1.05f * 1.05f,
            color = onSurface
        )

        // Google Material battery icon, tiny, centred in the bottom gap (180° = straight down)
        // and rotated 90° clockwise so its terminal points to the right.
        val batCenter = polar(secCenter, gaugeRadius, 180f)
        val batIconSize = rSmall * 0.26f
        rotate(degrees = 90f, pivot = batCenter) {
            translate(
                left = batCenter.x - batIconSize / 2f,
                top = batCenter.y - batIconSize / 2f,
            ) {
                with(batteryPainter) {
                    draw(
                        size = Size(batIconSize, batIconSize),
                        colorFilter = ColorFilter.tint(detailWhite),
                    )
                }
            }
        }

        // ---------------------------------------------------------------
        // 5. Minute hand: big, straight from the centre — no centre dot.
        //    Tapered: twice as wide at the centre as at its outer tip.
        // ---------------------------------------------------------------
        drawTaperedHand(
            pivot = pivot,
            angleDeg = minuteAngle,
            inner = minuteHandInner,
            outer = minuteHandR,
            centreWidth = r * 0.075f,
            tipWidth = r * 0.0375f,
            color = onSurface
        )
    }
}

/** Closed polygon path with every corner rounded (corners cut back by [cornerRadius] along each edge). */
private fun roundedPolygonPath(points: List<Offset>, cornerRadius: Float): Path {
    val n = points.size
    fun towards(from: Offset, to: Offset, dist: Float): Offset {
        val d = to - from
        val len = d.getDistance()
        if (len == 0f) return from
        val t = (dist / len).coerceAtMost(0.5f)
        return Offset(from.x + d.x * t, from.y + d.y * t)
    }
    return Path().apply {
        for (i in 0 until n) {
            val prev = points[(i - 1 + n) % n]
            val curr = points[i]
            val next = points[(i + 1) % n]
            val start = towards(curr, prev, cornerRadius)
            val end = towards(curr, next, cornerRadius)
            if (i == 0) moveTo(start.x, start.y) else lineTo(start.x, start.y)
            quadraticTo(curr.x, curr.y, end.x, end.y)
        }
        close()
    }
}

/**
 * Track's 12 o'clock marker, 1:1: the same triangle shape, the same proportions, the same rounded
 * corners and the same punched hole (only the centre dot is gone), just flipped to face outward
 * at [angleDeg] and centred on [pos].
 *
 * Every fraction below is taken straight from TrackWatchFace, normalised by the triangle's height
 * (`r * 0.105f` there):
 *  - half base  = 0.06  / 0.105 = 0.5714 × height
 *  - corner     = 0.0286 / 0.105 = 0.2724 × height
 *  - hole       = 0.024 / 0.105 = 0.2286 × height
 *  - hole centre sits at the triangle centroid, height / 3 from the base toward the apex
 */
private fun DrawScope.drawOutwardMarker(
    pos: Offset,
    angleDeg: Float,
    height: Float,
    color: Color
) {
    val rad = Math.toRadians(angleDeg.toDouble())
    val outX = sin(rad).toFloat()
    val outY = -cos(rad).toFloat()
    // Perpendicular (one side of the triangle base).
    val sideX = -outY
    val sideY = outX
    val halfBase = height * (0.06f / 0.105f)
    val cornerRadius = height * (0.0286f / 0.105f)
    val hole = height * (0.024f / 0.105f)

    // Base nearer the centre, apex pointing outward; the whole triangle is centred on [pos].
    val baseCenter = Offset(pos.x - outX * height / 2f, pos.y - outY * height / 2f)
    val apex = Offset(pos.x + outX * height / 2f, pos.y + outY * height / 2f)
    val holeCenter = Offset(
        baseCenter.x + outX * height / 3f,
        baseCenter.y + outY * height / 3f
    )

    val triangle = roundedPolygonPath(
        points = listOf(
            Offset(baseCenter.x + sideX * halfBase, baseCenter.y + sideY * halfBase),
            Offset(baseCenter.x - sideX * halfBase, baseCenter.y - sideY * halfBase),
            apex
        ),
        cornerRadius = cornerRadius
    ).apply {
        // Punch a real hole (transparent, so album art shows through correctly).
        addOval(
            androidx.compose.ui.geometry.Rect(
                left = holeCenter.x - hole,
                top = holeCenter.y - hole,
                right = holeCenter.x + hole,
                bottom = holeCenter.y + hole
            )
        )
        fillType = PathFillType.EvenOdd
    }
    drawPath(triangle, color)
}

/**
 * Closed capsule outline following a circular arc of radius [arcRadius] around [center], from
 * [startDeg] sweeping clockwise by [sweepDeg], with [thickness] across and rounded ends. Used
 * for the weekend pill so its border closes all the way round.
 */
private fun arcCapsulePath(
    center: Offset,
    arcRadius: Float,
    startDeg: Float,
    sweepDeg: Float,
    thickness: Float
): Path {
    val half = thickness / 2f
    val outerR = arcRadius + half
    val innerR = arcRadius - half
    val endDeg = startDeg + sweepDeg

    fun radialPoint(radius: Float, deg: Float): Offset {
        val rad = Math.toRadians(deg.toDouble())
        return Offset(
            center.x + radius * sin(rad).toFloat(),
            center.y - radius * cos(rad).toFloat()
        )
    }

    // Offset from a cap centre: radial * cos(phi) + tangent * sin(phi), tangent along the sweep.
    fun capPoint(capCenter: Offset, deg: Float, phi: Double): Offset {
        val rad = Math.toRadians(deg.toDouble())
        val rx = sin(rad).toFloat()
        val ry = -cos(rad).toFloat()
        val tx = cos(rad).toFloat()
        val ty = sin(rad).toFloat()
        val c = cos(phi).toFloat()
        val s = sin(phi).toFloat()
        return Offset(
            capCenter.x + half * (rx * c + tx * s),
            capCenter.y + half * (ry * c + ty * s)
        )
    }

    val path = Path().apply { fillType = PathFillType.NonZero }
    val arcSteps = 16
    val capSteps = 10

    // Outer arc, start -> end.
    for (i in 0..arcSteps) {
        val p = radialPoint(outerR, startDeg + sweepDeg * i / arcSteps)
        if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
    }
    // End cap: outer point -> tip -> inner point.
    val endCenter = radialPoint(arcRadius, endDeg)
    for (i in 1..capSteps) {
        val p = capPoint(endCenter, endDeg, Math.PI * i / capSteps)
        path.lineTo(p.x, p.y)
    }
    // Inner arc, end -> start.
    for (i in 1..arcSteps) {
        val p = radialPoint(innerR, endDeg - sweepDeg * i / arcSteps)
        path.lineTo(p.x, p.y)
    }
    // Start cap: inner point -> tip -> outer point.
    val startCenter = radialPoint(arcRadius, startDeg)
    for (i in 1..capSteps) {
        val p = capPoint(startCenter, startDeg, Math.PI + Math.PI * i / capSteps)
        path.lineTo(p.x, p.y)
    }
    path.close()
    return path
}

/** Point on a circle; angle in degrees, clockwise from 12 o'clock. */
private fun polar(origin: Offset, radius: Float, angleDeg: Float): Offset {
    val rad = Math.toRadians(angleDeg.toDouble())
    return Offset(
        origin.x + radius * sin(rad).toFloat(),
        origin.y - radius * cos(rad).toFloat()
    )
}

private fun DrawScope.drawCentered(layout: TextLayoutResult, center: Offset, alpha: Float = 1f) {
    drawText(
        textLayoutResult = layout,
        topLeft = Offset(
            center.x - layout.size.width / 2f,
            center.y - layout.size.height / 2f - layout.size.height * 0.02f
        ),
        alpha = alpha
    )
}

/**
 * Tapered minute hand pointing outward from [pivot] at [angleDeg] (clockwise from 12), from
 * [inner] out to [outer]. Its width runs from [centreWidth] at the [inner] end down to
 * [tipWidth] at the [outer] end, with rounded caps at both ends.
 */
private fun DrawScope.drawTaperedHand(
    pivot: Offset,
    angleDeg: Float,
    inner: Float,
    outer: Float,
    centreWidth: Float,
    tipWidth: Float,
    color: Color,
    alpha: Float = 1f
) {
    val halfInner = centreWidth / 2f
    val halfOuter = tipWidth / 2f
    val capSteps = 10
    val rad = Math.toRadians(angleDeg.toDouble())
    val dx = sin(rad).toFloat()
    val dy = -cos(rad).toFloat()
    val px = -dy
    val py = dx

    // Cap arc: centre along the hand axis, radius [half], sweeping [fromPhi]..[toPhi] where
    // 0 points outward along the hand, ±PI/2 points sideways, PI points back toward the centre.
    fun capPoint(capCenter: Offset, half: Float, phi: Double): Offset {
        val c = cos(phi).toFloat()
        val s = sin(phi).toFloat()
        return Offset(
            capCenter.x + half * (dx * c + px * s),
            capCenter.y + half * (dy * c + py * s)
        )
    }

    val path = Path().apply { fillType = PathFillType.NonZero }
    val tipCenter = Offset(pivot.x + dx * outer, pivot.y + dy * outer)
    val tailCenter = Offset(pivot.x + dx * inner, pivot.y + dy * inner)

    // Tip cap: +PI/2 -> -PI/2 (outward half circle, from the +side over the point to the -side).
    for (i in 0..capSteps) {
        val phi = Math.PI / 2 - Math.PI * i / capSteps
        val p = capPoint(tipCenter, halfOuter, phi)
        if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
    }
    // -side, tip -> tail (a straight taper line).
    val tailMinus = capPoint(tailCenter, halfInner, -Math.PI / 2)
    path.lineTo(tailMinus.x, tailMinus.y)
    // Tail cap: -PI/2 -> -3PI/2 (the inner half circle back toward the centre).
    for (i in 1..capSteps) {
        val phi = -Math.PI / 2 - Math.PI * i / capSteps
        val p = capPoint(tailCenter, halfInner, phi)
        path.lineTo(p.x, p.y)
    }
    path.close()
    drawPath(path, color, alpha = alpha)
}

/**
 * Shared hand for the two small gauges (weekday pointer and battery needle): same tapered
 * design and 2:1 width ratio as the other hands, 15% tail overhang, length and width given as
 * fractions of the gauge radius.
 */
private fun DrawScope.drawSmallGaugeHand(
    pivot: Offset,
    angleDeg: Float,
    length: Float,
    width: Float,
    color: Color
) {
    drawTaperedHand(
        pivot = pivot,
        angleDeg = angleDeg,
        inner = -length * 0.15f / 0.85f,
        outer = length,
        centreWidth = width * 4f / 3f,
        tipWidth = width * 2f / 3f,
        color = color
    )
}

/** Filled capsule pointing outward from [pivot] at [angleDeg] (clockwise from 12). */
private fun DrawScope.drawFilledCapsule(
    pivot: Offset,
    angleDeg: Float,
    inner: Float,
    outer: Float,
    thickness: Float,
    color: Color,
    alpha: Float = 1f
) {
    rotate(angleDeg, pivot = pivot) {
        drawRoundRect(
            color = color,
            topLeft = Offset(pivot.x - thickness / 2f, pivot.y - outer),
            size = Size(thickness, outer - inner),
            cornerRadius = CornerRadius(thickness / 2f),
            alpha = alpha
        )
    }
}
