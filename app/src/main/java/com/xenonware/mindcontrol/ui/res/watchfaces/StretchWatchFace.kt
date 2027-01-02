package com.xenonware.mindcontrol.ui.res.watchfaces

import android.graphics.Paint
import android.graphics.PathMeasure
import android.graphics.Rect
import android.graphics.Typeface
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.res.ResourcesCompat
import com.xenonware.mindcontrol.R
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.time.Duration.Companion.milliseconds
import android.graphics.Path as NativePath

/**
 * Hour numbers 1..12 drawn as real font outlines bent around the rim (an Apple "Contour" style
 * face). The digit shapes come from Roboto Flex via [Paint.getTextPath], are flattened into
 * polylines once, and then mapped into polar space so each numeral follows the circle.
 *
 * All numbers share one outer ring. 12 is upright, 1–6 point their end to the rim, 7–11 their
 * start. The weight comes from the font's own `wght` axis: 1000 at the current hour down to
 * 100 eleven hours away, in 12 discrete steps. The width never changes.
 */
@Composable
fun StretchWatchFace(isActive: Boolean) {
    val context = LocalContext.current
    val scheme = remember(context) { dynamicDarkColorScheme(context) }
    val secondColor = scheme.primary
    // Outlines for every weight step, built once. Index = rank (0 = heaviest).
    val glyphWeights = remember(context) { buildAllGlyphs(context) }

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

        // Outer ring every number is aligned to.
        val outerR = r * 0.93f
        // Numbers sit 30 deg apart, so the height (which maps to the angle for 1-11) is sized
        // to nearly fill that slot, and the width is sized so the two-digit 12 nearly touches
        // its neighbours along the arc.
        val digitHeight = r * 0.35f
        // 12 and 6 are upright, so their height is their radial reach, not their arc span.
        // Their box is shorter than the sideways digits so they read as compact and stay on
        // the rim. The height ramps by the exact same widthScale as the other numbers' width
        // (widest at the current hour, 1/3 at the furthest), so they never outgrow the rest.
        val uprightHeightBase = digitHeight * 0.40f
        // Width of 1-11 (12 and 6 get their own arc-slot width below).
        val digitWidth = r * 0.16f
        // Gap between the two digits of 10/11.
        val digitGap = r * 0.120f
        // 12 gets the whole 30 deg arc slot between 11 and 1, minus a small margin.
        val arcSlot = outerR * Math.toRadians(30.0).toFloat()
        val arcMargin = arcSlot * 0.05f

        // Hour hand's current hour number, 0..11 (12 o'clock is 0).
        val hourIdx = hour % 12

        for (n in 1..12) {
            // 0 at the current hour, 11 at the next hour clockwise -> one step per hour.
            val rank = ((hourIdx - (n % 12)) + 12) % 12
            // 12 and 6 sit 100 weight units lighter than the others, except at the heaviest
            // rank where they match. Glyphs are cached per rank, so map the target weight back
            // to the nearest cached rank.
            val rankWeight = MAX_WEIGHT - (MAX_WEIGHT - MIN_WEIGHT) * rank / (WEIGHT_STEPS - 1)
            val weightRank = if ((n == 12 || n == 6) && rank > 0) {
                val target = (rankWeight - 100).coerceAtLeast(MIN_WEIGHT)
                ((MAX_WEIGHT - target).toFloat() / (MAX_WEIGHT - MIN_WEIGHT) * (WEIGHT_STEPS - 1))
                    .roundToInt()
                    .coerceIn(0, WEIGHT_STEPS - 1)
            } else rank
            val glyphs = glyphWeights[weightRank]

            // Width ramp: widest at the current hour, stepping down to 1/3 at the furthest hour.
            // 1.25x the previous widest, which was already 1.25x the base width.
            val t = rank / (WEIGHT_STEPS - 1f)
            val widest = 1.25f * 1.25f
            val widthScale = widest - (widest - (1f / 3f)) * t
            var dw = digitWidth * widthScale
            // The gap between the two digits of 10/11 stays constant at its slimmest-state
            // size instead of ramping with the digit width, so wider numbers don't drift apart.
            var gap = digitGap * (1f / 3f)
            // 12 and 6 ramp their height by the same widthScale the other numbers use for
            // their width, so their radial reach shrinks/grows identically.
            val uprightHeight = uprightHeightBase * widthScale

            // 12 fills the whole arc slot between 11 and 1. 6 gets the same total width
            // (both digits of 12 together) so the two upright numbers match.
            if (n == 12 || n == 6) {
                val usable = arcSlot - arcMargin
                val glyphSum = glyphs['1']?.width ?: 0.5f
                val glyphTwo = glyphs['2']?.width ?: 0.5f
                val unit = usable / (glyphSum + glyphTwo + 0.1f)
                if (n == 12) {
                    dw = unit
                    gap = unit * 0.1f
                } else {
                    // 6 is a single glyph: scale it so its width equals 12's total span.
                    dw = usable / (glyphs['6']?.width ?: 0.5f)
                    gap = 0f
                }
            }

            val digits = n.toString()
            val numDeg = n * 30f

            // Lay the digits out edge to edge using their real widths, so "11" packs tightly.
            val widths = digits.map { glyphs[it]?.width ?: 0.5f }
            val totalW = widths.sum() * dw + (digits.length - 1) * gap

            // Path for the whole number, built in polar space. NonZero is what TrueType
            // outlines expect: counters (0/6/8/9) are reversed-winding inner contours and
            // stay hollow, while overlapping contours (4/6/9) union instead of punching
            // holes the way EvenOdd would.
            val path = Path().apply { fillType = PathFillType.NonZero }

            var cursor = 0f // distance from the start of the number, in px
            for (d in digits.indices) {
                val g = glyphs[digits[d]] ?: continue
                val digitPx = g.width * dw

                for (pts in g.contours) {
                    for (i in pts.indices) {
                        val gx = pts[i].x // centred on the digit, ±width/2
                        val gy = pts[i].y // 0 = top of the glyph, 1 = bottom

                        // Map the flat glyph point into polar space.
                        // 12 and 6 stand upright: reading runs along the arc, height runs
                        // radially. 1–5 read outward (end to the rim), 7–11 read inward
                        // (start to rim), so those sit turned 90 deg.
                        val radius: Float
                        val deg: Float
                        when {
                            n == 12 || n == 6 -> {
                                val tangential = cursor + (gx + g.width / 2f) * dw
                                val along = tangential - totalW / 2f
                                // At the bottom the arc runs the other way, so flip the reading
                                // direction to keep the digit upright rather than mirrored.
                                val dir = if (n == 12) 1f else -1f
                                deg = numDeg + Math.toDegrees(
                                    ((along * dir) / outerR).toDouble()
                                ).toFloat()
                                // 12 hangs inward from the rim, 6 stands on the rim.
                                radius = if (n == 12) {
                                    outerR - gy * uprightHeight
                                } else {
                                    outerR - uprightHeight + gy * uprightHeight
                                }
                            }
                            n <= 5 -> {
                                // Outward: the glyph's reading direction is the radius.
                                radius = outerR - totalW + cursor + (gx + g.width / 2f) * dw
                                deg = numDeg + Math.toDegrees(
                                    (((gy - 0.5f) * digitHeight) / radius).toDouble()
                                ).toFloat()
                            }
                            else -> {
                                // Inward: start at the rim, read toward the centre.
                                radius = outerR - cursor - (gx + g.width / 2f) * dw
                                deg = numDeg - Math.toDegrees(
                                    (((gy - 0.5f) * digitHeight) / radius).toDouble()
                                ).toFloat()
                            }
                        }

                        val rad = Math.toRadians((deg - 90f).toDouble())
                        val p = Offset(
                            cx + radius * cos(rad).toFloat(),
                            cy + radius * sin(rad).toFloat()
                        )
                        if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                        if (i == pts.lastIndex) path.close()
                    }
                }
                cursor += digitPx + gap
            }

            drawPath(path, color = Color.White)
        }

        // Hour hand: snaps from hour to hour instead of creeping with the minutes.
        val hourRad = Math.toRadians((hour * 30f - 90f).toDouble())
        drawLine(
            color = Color.White,
            start = Offset(cx + r * 0.10f * cos(hourRad).toFloat(), cy + r * 0.10f * sin(hourRad).toFloat()),
            end = Offset(cx + r * 0.46f * cos(hourRad).toFloat(), cy + r * 0.46f * sin(hourRad).toFloat()),
            strokeWidth = r * 0.11f,
            cap = StrokeCap.Round
        )

        // Minute hand: long thin bar
        val minuteDeg = (minute + second / 60f) * 6f
        val minuteRad = Math.toRadians((minuteDeg - 90f).toDouble())
        drawLine(
            color = Color.White,
            start = Offset(cx + r * 0.10f * cos(minuteRad).toFloat(), cy + r * 0.10f * sin(minuteRad).toFloat()),
            end = Offset(cx + r * 0.76f * cos(minuteRad).toFloat(), cy + r * 0.76f * sin(minuteRad).toFloat()),
            strokeWidth = r * 0.075f,
            cap = StrokeCap.Round
        )

        // Second hand: thin solid line in the primary colour
        if (isActive) {
            val secondDeg = (second + millis / 1000f) * 6f
            val secondRad = Math.toRadians((secondDeg - 90f).toDouble())
            drawLine(
                color = secondColor,
                start = Offset(cx - r * 0.42f * cos(secondRad).toFloat(), cy - r * 0.42f * sin(secondRad).toFloat()),
                end = Offset(cx + r * 0.82f * cos(secondRad).toFloat(), cy + r * 0.82f * sin(secondRad).toFloat()),
                strokeWidth = r * 0.012f,
                cap = StrokeCap.Round
            )
        }

        // Centre hub: white ring with a primary dot
        drawCircle(color = Color.White, radius = r * 0.045f, center = Offset(cx, cy))
        drawCircle(color = Color.Black, radius = r * 0.028f, center = Offset(cx, cy))
        drawCircle(color = secondColor, radius = r * 0.016f, center = Offset(cx, cy))
    }
}

// ── Digit glyphs ────────────────────────────────────────────────────────────────
// Outlines flattened from Syne (Google Fonts' geometric display face, wght 400..800) at 12
// weight steps. Coordinates are normalised: x is centred on the digit and measured in multiples
// of the reference digit width, y runs 0 (top) to 1 (bottom).

private class DigitGlyph(val contours: List<List<Offset>>, val width: Float)

private const val WEIGHT_STEPS = 12
private const val MAX_WEIGHT = 800
private const val MIN_WEIGHT = 400
// Rounding applied to every sharp corner of the glyph outline, as a fraction of the digit
// width.
private const val GLYPH_CORNER = 0.10f

private var glyphCache: List<Map<Char, DigitGlyph>>? = null

private fun buildAllGlyphs(context: android.content.Context): List<Map<Char, DigitGlyph>> {
    glyphCache?.let { return it }
    val base: Typeface = ResourcesCompat.getFont(context, R.font.rationale) ?: Typeface.DEFAULT

    // One fixed reference box so the glyph size doesn't change with the weight.
    val refPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = base
        textSize = 200f
        textAlign = Paint.Align.CENTER
    }
    val ref = Rect()
    refPaint.getTextBounds("0", 0, 1, ref)
    val refW = ref.width().toFloat().coerceAtLeast(1f)
    val refH = ref.height().toFloat().coerceAtLeast(1f)
    val refTop = ref.top.toFloat()

    return (0 until WEIGHT_STEPS).map { rank ->
        // rank 0 = heaviest (current hour), rank 11 = lightest.
        val weight = MAX_WEIGHT - (MAX_WEIGHT - MIN_WEIGHT) * rank / (WEIGHT_STEPS - 1)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = base
            textSize = 200f
            textAlign = Paint.Align.CENTER
            // Syne only has a weight axis, so that is all that moves.
            fontVariationSettings = "'wght' $weight"
        }

        val map = HashMap<Char, DigitGlyph>()
        for (ch in '0'..'9') {
            val raw = NativePath()
            paint.getTextPath(ch.toString(), 0, 1, 0f, 0f, raw)

            // Round every sharp corner of the glyph outline. Archivo is already a grotesque
            // with soft corners, so this is a mild extra pass.
            val native = NativePath()
            val corner = android.graphics.CornerPathEffect(refW * GLYPH_CORNER)
            Paint(Paint.ANTI_ALIAS_FLAG).apply { pathEffect = corner }.getFillPath(raw, native)

            val contours = ArrayList<List<Offset>>()
            val pm = PathMeasure(native, false)
            do {
                val len = pm.length
                if (len > 0.01f) {
                    val count = (len / (refW * 0.12f)).toInt().coerceIn(16, 96)
                    val pts = ArrayList<Offset>(count + 1)
                    val pos = FloatArray(2)
                    for (i in 0..count) {
                        pm.getPosTan(len * i / count, pos, null)
                        pts += Offset(pos[0] / refW, (pos[1] - refTop) / refH)
                    }
                    contours += pts
                }
            } while (pm.nextContour())

            val minX = contours.flatMap { c -> c.map { it.x } }.minOrNull() ?: 0f
            val maxX = contours.flatMap { c -> c.map { it.x } }.maxOrNull() ?: 1f
            val cxDigit = (minX + maxX) / 2f
            val width = (maxX - minX).coerceAtLeast(0.05f)

            map[ch] = DigitGlyph(
                contours = contours.map { c -> c.map { p -> Offset(p.x - cxDigit, p.y) } },
                width = width,
            )
        }
        map
    }.also { glyphCache = it }
}
