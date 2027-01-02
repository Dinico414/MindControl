package com.xenonware.mindcontrol.ui.res.watchfaces

import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.PathMeasure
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.res.ResourcesCompat
import com.xenonware.mindcontrol.R
import com.xenonware.mindcontrol.SettingsManager
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.time.Duration.Companion.milliseconds
import android.graphics.Path as NativePath

/**
 * Morph watch face: a bold matte-black face with a fisheye lens-bulge over it.
 *
 * Everything is laid out flat, then every point is pushed through [FisheyeLens], a radial
 * globe/fisheye mapping: content around the centre swells toward the viewer and the outer rim
 * compresses and curves along the circular aperture.
 *
 * Two modes, picked by [SettingsManager.MorphClockMode]:
 *  - [SettingsManager.MorphClockMode.DIGITAL]: oversized extra-wide numerals, hour on top and
 *    minutes below, filling the lens (like the Samsung Morph face).
 *  - [SettingsManager.MorphClockMode.ANALOG]: only the current hour, blown up to fill the whole
 *    lens, with three hands cut across it.
 */
@Composable
fun MorphWatchFace(
    isActive: Boolean,
    overrideMode: SettingsManager.MorphClockMode? = null,
) {
    val context = LocalContext.current
    val mode = overrideMode ?: remember(context) { SettingsManager.getMorphClockMode(context) }
    val is24Hour = is24HourClock(context)
    val scheme = remember(context) { dynamicDarkColorScheme(context) }
    val accent = scheme.primary
    val numberColor = scheme.tertiary
    val glyphs = remember(context) { MorphGlyphCache.digital(context) }

    val animatedAlpha by animateFloatAsState(
        targetValue = if (isActive) 1f else 0.7f,
        animationSpec = tween(500),
        label = "alpha",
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
    val hour12 = (hour24 % 12).let { if (it == 0) 12 else it }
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
        val r = min(w, h) / 2f
        val lens = FisheyeLens(cx, cy, r)

        val aperture = Path().apply {
            addOval(Rect(cx - r, cy - r, cx + r, cy + r))
        }
        clipPath(aperture) {
            val displayHour = if (is24Hour) hour24 else hour12
            if (mode == SettingsManager.MorphClockMode.DIGITAL) {
                drawMorphDigital(
                    cx = cx, cy = cy, r = r,
                    hour24 = displayHour, minute = minute,
                    glyphs = glyphs, lens = lens,
                    color = Color.White
                )
            } else {
                drawMorphAnalog(
                    cx = cx, cy = cy, r = r,
                    hour24 = displayHour, minute = minute, second = second, millis = millis,
                    active = isActive,
                    accent = accent,
                    numberColor = numberColor,
                    glyphs = glyphs, lens = lens
                )
            }
        }
    }
}

// ── Fisheye lens ────────────────────────────────────────────────────────────────

/**
 * Radial fisheye warp. A flat point at radius s (1 = lens rim) lands at
 * `sin(strength * s) / sin(strength)`, so the centre is magnified (by `strength / sin(strength)`)
 * and the rim is compressed radially, making straight edges bow out like a globe seen through a
 * wide-angle lens. Angles are preserved, so "12 is up" stays up.
 */
private class FisheyeLens(
    private val cx: Float,
    private val cy: Float,
    private val radius: Float,
) {
    private val sinStrength = sin(MORPH_FISHEYE_STRENGTH.toDouble()).toFloat()
    private val maxFlat = (PI / 2.0 / MORPH_FISHEYE_STRENGTH).toFloat()

    fun map(x: Float, y: Float): Offset {
        val dx = x - cx
        val dy = y - cy
        val len = hypot(dx, dy)
        if (len < 1e-5f) return Offset(cx, cy)
        val s = (len / radius).coerceAtMost(maxFlat)
        val rho = sin(MORPH_FISHEYE_STRENGTH * s) / sinStrength
        val k = (radius * rho) / len
        return Offset(cx + dx * k, cy + dy * k)
    }
}

// Layout tuning. All radius fractions are relative to the lens radius `r`, in flat (pre-warp)
// space, so the warp is what makes the result fill the dial like the reference.
private const val MORPH_FISHEYE_STRENGTH = 1.55f

// Digital: two huge rows, hour above and minutes below, nearly touching in the middle.
private const val MORPH_DIGITAL_ROW_HEIGHT = 0.78f
private const val MORPH_DIGITAL_ROW_GAP = 0.0f
private const val MORPH_DIGITAL_ROW_WIDTH = 1.80f
private const val MORPH_DIGITAL_DIGIT_GAP = -0.02f // fraction of the row height (negative = slight tuck)

// Analog: the current hour stretched over the whole lens (half-extent relative to `r`), with
// three hands on top.
private const val MORPH_ANALOG_FILL = 1.34f

// Analog only: the second digit of the hour carries more weight than the first. It is drawn
// taller and a touch wider than its natural proportion, so the pair leans toward the right.
// Single-digit hours use the plain fill.
private const val MORPH_ANALOG_FIRST_HEIGHT = 0.84f
private const val MORPH_ANALOG_SECOND_HEIGHT = 1.14f
private const val MORPH_ANALOG_SECOND_WIDTH = 1.08f

// Drop shadow under the analog hands (fractions of the lens radius).
private const val MORPH_HAND_SHADOW_DX = 0.022f
private const val MORPH_HAND_SHADOW_DY = 0.026f
private const val MORPH_HAND_SHADOW_ALPHA = 0.55f
private const val MORPH_HAND_SHADOW_BLUR = 0.035f // fraction of the lens radius

// ── Digital face ───────────────────────────────────────────────────────────────

private fun DrawScope.drawMorphDigital(
    cx: Float,
    cy: Float,
    r: Float,
    hour24: Int,
    minute: Int,
    glyphs: Map<Char, MorphGlyph>,
    lens: FisheyeLens,
    color: Color,
) {
    val rowHeight = r * MORPH_DIGITAL_ROW_HEIGHT
    val rowGap = r * MORPH_DIGITAL_ROW_GAP
    val rowWidth = r * MORPH_DIGITAL_ROW_WIDTH
    val topCenterY = cy - rowGap / 2f - rowHeight / 2f
    val bottomCenterY = cy + rowGap / 2f + rowHeight / 2f

    val hourText = String.format(Locale.US, "%02d", hour24)
    val minuteText = String.format(Locale.US, "%02d", minute)

    drawWarpedRow(hourText, glyphs, lens, cx, topCenterY, rowHeight, rowWidth, color)
    drawWarpedRow(minuteText, glyphs, lens, cx, bottomCenterY, rowHeight, rowWidth, color)
}

/**
 * Per-digit emphasis for [drawWarpedRow]: [height] multiplies the row height, [widthBoost]
 * multiplies the glyph's natural width on top of the shared horizontal fit.
 */
private class DigitScale(val height: Float = 1f, val widthBoost: Float = 1f)

/**
 * Lays [text] out flat as one row, stretching the glyph inks horizontally so the row exactly fills
 * [targetWidth], then warps each glyph contour point through [lens] and fills the combined path.
 *
 * [scaleFor] lets a face give individual digits more weight than their neighbours.
 */
private fun DrawScope.drawWarpedRow(
    text: String,
    glyphs: Map<Char, MorphGlyph>,
    lens: FisheyeLens,
    centerX: Float,
    centerY: Float,
    rowHeight: Float,
    targetWidth: Float,
    color: Color,
    scaleFor: (index: Int) -> DigitScale = { DigitScale() },
) {
    val chars = text.filter { it in glyphs }.toList()
    if (chars.isEmpty()) return

    val gap = rowHeight * MORPH_DIGITAL_DIGIT_GAP
    val scales = chars.indices.map(scaleFor)
    val heights = chars.indices.map { rowHeight * scales[it].height }
    val naturalWidth = chars.indices.sumOf { i ->
        (glyphs.getValue(chars[i]).aspect * heights[i] * scales[i].widthBoost).toDouble()
    }.toFloat()
    val available = (targetWidth - gap * (chars.size - 1)).coerceAtLeast(1f)
    val xScale = available / naturalWidth

    val path = Path().apply { fillType = PathFillType.NonZero }
    var cursor = centerX - targetWidth / 2f
    for (index in chars.indices) {
        val glyph = glyphs.getValue(chars[index])
        val glyphHeight = heights[index]
        val glyphWidth = glyph.aspect * glyphHeight * scales[index].widthBoost * xScale
        for (contour in glyph.contours) {
            for (i in contour.indices) {
                val nx = contour[i].x
                val ny = contour[i].y
                val flatX = cursor + nx * glyphWidth
                val flatY = centerY - glyphHeight / 2f + ny * glyphHeight
                val p = lens.map(flatX, flatY)
                if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            path.close()
        }
        cursor += glyphWidth + gap
    }
    drawPath(path, color)
}

// ── Analog face ────────────────────────────────────────────────────────────────

private fun DrawScope.drawMorphAnalog(
    cx: Float,
    cy: Float,
    r: Float,
    hour24: Int,
    minute: Int,
    second: Int,
    millis: Int,
    active: Boolean,
    accent: Color,
    numberColor: Color,
    glyphs: Map<Char, MorphGlyph>,
    lens: FisheyeLens,
) {
    // Only the current hour, blown up to fill the whole lens. The glyph box is stretched to the
    // full diameter and then passed through the lens warp, so the digits balloon in the middle
    // and their edges bow out to the rim. Two-digit hours put the emphasis on the second digit:
    // it is drawn taller and wider, so the pair leans toward the right. Tertiary ties the numeral
    // to the theme's accent colour.
    val hourText = hour24.toString()
    drawWarpedRow(
        text = hourText,
        glyphs = glyphs,
        lens = lens,
        centerX = cx,
        centerY = cy,
        rowHeight = r * MORPH_ANALOG_FILL,
        targetWidth = r * MORPH_ANALOG_FILL,
        color = numberColor,
        scaleFor = { index ->
            when {
                hourText.length < 2 -> DigitScale()
                index == 0 -> DigitScale(height = MORPH_ANALOG_FIRST_HEIGHT)
                else -> DigitScale(
                    height = MORPH_ANALOG_SECOND_HEIGHT,
                    widthBoost = MORPH_ANALOG_SECOND_WIDTH,
                )
            }
        },
    )

    // Hands get a soft drop shadow so they lift off the numeral behind them. The shadow is the
    // same capsule, translated down-right, drawn first in translucent black.
    val shadowOffsetX = r * MORPH_HAND_SHADOW_DX
    val shadowOffsetY = r * MORPH_HAND_SHADOW_DY
    val shadowBlur = r * MORPH_HAND_SHADOW_BLUR
    val shadowColor = Color.Black.copy(alpha = MORPH_HAND_SHADOW_ALPHA)

    // Hour hand, minute hand, second hand (hidden while dimmed for AOD).
    val hourRad = Math.toRadians((((hour24 % 12) + minute / 60f) * 30f - 90f).toDouble())
    drawWarpedHand(
        lens, cx, cy,
        angleRad = hourRad,
        startR = 0.03f * r, endR = 0.43f * r,
        thickness = 0.085f * r,
        color = shadowColor,
        offsetX = shadowOffsetX,
        offsetY = shadowOffsetY,
        blurRadius = shadowBlur,
    )
    drawWarpedHand(
        lens, cx, cy,
        angleRad = hourRad,
        startR = 0.03f * r, endR = 0.43f * r,
        thickness = 0.085f * r,
        color = Color.White
    )

    val minuteRad = Math.toRadians(((minute + second / 60f) * 6f - 90f).toDouble())
    drawWarpedHand(
        lens, cx, cy,
        angleRad = minuteRad,
        startR = 0.03f * r, endR = 0.64f * r,
        thickness = 0.065f * r,
        color = shadowColor,
        offsetX = shadowOffsetX,
        offsetY = shadowOffsetY,
        blurRadius = shadowBlur,
    )
    drawWarpedHand(
        lens, cx, cy,
        angleRad = minuteRad,
        startR = 0.03f * r, endR = 0.64f * r,
        thickness = 0.065f * r,
        color = Color.White
    )

    if (active) {
        val secondRad = Math.toRadians(((second + millis / 1000f) * 6f - 90f).toDouble())
        drawWarpedHand(
            lens, cx, cy,
            angleRad = secondRad,
            startR = -0.14f * r, endR = 0.86f * r,
            thickness = 0.022f * r,
            color = shadowColor,
            offsetX = shadowOffsetX,
            offsetY = shadowOffsetY,
            blurRadius = shadowBlur,
        )
        drawWarpedHand(
            lens, cx, cy,
            angleRad = secondRad,
            startR = -0.14f * r, endR = 0.86f * r,
            thickness = 0.022f * r,
            color = accent
        )
    }

    // Hub: three concentric warped discs, like the other analog faces. Slightly larger than a
    // plain dial so it covers the hand tails and the roots of their shadows.
    drawWarpedDisc(lens, cx, cy, 0.050f * r, Color.White)
    drawWarpedDisc(lens, cx, cy, 0.032f * r, Color.Black)
    drawWarpedDisc(lens, cx, cy, 0.018f * r, accent)
}

/**
 * A rounded-end hand capsule laid out along [angleRad] from [startR] to [endR] in flat space,
 * with the long sides sampled so the lens bends them, then filled.
 */
private fun DrawScope.drawWarpedHand(
    lens: FisheyeLens,
    cx: Float,
    cy: Float,
    angleRad: Double,
    startR: Float,
    endR: Float,
    thickness: Float,
    color: Color,
    offsetX: Float = 0f,
    offsetY: Float = 0f,
    blurRadius: Float = 0f,
) {
    val dx = cos(angleRad).toFloat()
    val dy = sin(angleRad).toFloat()
    // Perpendicular (one side of the hand).
    val perpX = -dy
    val perpY = dx
    val half = thickness / 2f
    val capSteps = 8
    val sideSteps = 14

    val flat = ArrayList<Offset>(2 * (capSteps + 1) + 2 * sideSteps)
    // Rounded tip: sweeps from the minus side, around the front, to the plus side.
    for (i in 0..capSteps) {
        val phi = -PI / 2 + PI * i / capSteps
        val c = cos(phi).toFloat()
        val s = sin(phi).toFloat()
        flat += Offset(
            dx * endR + half * (dx * c + perpX * s),
            dy * endR + half * (dy * c + perpY * s)
        )
    }
    // Plus side back to the tail.
    for (i in 1..sideSteps) {
        val t = i / sideSteps.toFloat()
        val rr = endR + (startR - endR) * t
        flat += Offset(dx * rr + perpX * half, dy * rr + perpY * half)
    }
    // Rounded tail.
    for (i in 0..capSteps) {
        val phi = PI / 2 + PI * i / capSteps
        val c = cos(phi).toFloat()
        val s = sin(phi).toFloat()
        flat += Offset(
            dx * startR + half * (dx * c + perpX * s),
            dy * startR + half * (dy * c + perpY * s)
        )
    }
    // Minus side forward, closing the outline.
    for (i in 1..sideSteps) {
        val rr = startR + (endR - startR) * i / sideSteps
        flat += Offset(dx * rr - perpX * half, dy * rr - perpY * half)
    }

    val path = Path().apply { fillType = PathFillType.NonZero }
    for (i in flat.indices) {
        val p = lens.map(cx + flat[i].x, cy + flat[i].y)
        if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
    }
    path.close()
    when {
        blurRadius > 0f -> drawIntoCanvas { canvas ->
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color.toArgb()
                maskFilter = BlurMaskFilter(blurRadius, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.save()
            canvas.translate(offsetX, offsetY)
            canvas.nativeCanvas.drawPath(path.asAndroidPath(), paint)
            canvas.restore()
        }
        offsetX != 0f || offsetY != 0f -> withTransform({ translate(offsetX, offsetY) }) {
            drawPath(path, color)
        }
        else -> drawPath(path, color)
    }
}

private fun DrawScope.drawWarpedDisc(
    lens: FisheyeLens,
    cx: Float,
    cy: Float,
    radius: Float,
    color: Color,
) {
    val steps = 40
    val path = Path().apply { fillType = PathFillType.NonZero }
    for (i in 0 until steps) {
        val a = 2.0 * PI * i / steps
        val p = lens.map(
            cx + radius * cos(a).toFloat(),
            cy + radius * sin(a).toFloat()
        )
        if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
    }
    path.close()
    drawPath(path, color)
}

// ── Digit glyph outlines ───────────────────────────────────────────────────────

/**
 * One flattened glyph outline. [contours] hold normalised points: x runs 0..1 across the ink
 * width, y runs 0..1 from the top to the bottom of the digits. [aspect] is ink width / ink height
 * so rows can pack glyphs edge to edge.
 */
private class MorphGlyph(
    val contours: List<List<Offset>>,
    val aspect: Float,
)

/**
 * Extracts Roboto Flex's black expanded digit outlines (wght 1000, wdth 151) once and flattens
 * them into polylines. Keeping them as polylines means the fisheye warp can bend every contour
 * point instead of only transforming whole glyph boxes.
 */
private object MorphGlyphCache {
    private var cache: Map<Char, MorphGlyph>? = null

    /** Black expanded glyphs, like the Morph reference. */
    fun digital(context: Context): Map<Char, MorphGlyph> {
        cache?.let { return it }
        return build(context).also { cache = it }
    }

    private fun build(context: Context): Map<Char, MorphGlyph> {
        val base: Typeface = ResourcesCompat.getFont(context, R.font.caprasimo) ?: Typeface.DEFAULT
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = base
            textSize = 200f
            textAlign = Paint.Align.CENTER
        }

        val rawBounds = HashMap<Char, List<List<Offset>>>()
        var globalMinY = Float.MAX_VALUE
        var globalMaxY = -Float.MAX_VALUE

        for (ch in '0'..'9') {
            val raw = NativePath()
            paint.getTextPath(ch.toString(), 0, 1, 0f, 0f, raw)

            val contours = ArrayList<List<Offset>>()
            val pm = PathMeasure(raw, false)
            do {
                val len = pm.length
                if (len > 0.01f) {
                    // Fine sampling keeps the glyph's sharp corners when flattening.
                    val count = (len / (paint.textSize * 0.012f)).toInt().coerceIn(32, 700)
                    val pts = ArrayList<Offset>(count + 1)
                    val pos = FloatArray(2)
                    for (i in 0..count) {
                        pm.getPosTan(len * i / count, pos, null)
                        pts += Offset(pos[0], pos[1])
                    }
                    contours += pts
                    for (p in pts) {
                        if (p.y < globalMinY) globalMinY = p.y
                        if (p.y > globalMaxY) globalMaxY = p.y
                    }
                }
            } while (pm.nextContour())
            rawBounds[ch] = contours
        }

        val height = (globalMaxY - globalMinY).coerceAtLeast(1f)
        val result = HashMap<Char, MorphGlyph>()
        for ((ch, contours) in rawBounds) {
            val all = contours.flatten()
            if (all.isEmpty()) continue
            val minX = all.minOf { it.x }
            val maxX = all.maxOf { it.x }
            val width = (maxX - minX).coerceAtLeast(1f)
            result[ch] = MorphGlyph(
                contours = contours.map { contour ->
                    contour.map { p ->
                        Offset((p.x - minX) / width, (p.y - globalMinY) / height)
                    }
                },
                aspect = width / height
            )
        }
        return result
    }
}
