package com.xenonware.mindcontrol.ui.res.watchfaces

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight

/**
 * Roboto Flex with explicit axis values, loaded from the bundled font resource.
 *
 * Axis ranges as declared in the font's fvar table:
 *  - [weight] `wght`   100..1000  (lower = thinner strokes)
 *  - [width]  `wdth`    25..151   (lower = narrower letterforms, 100 is normal)
 *  - [grade]  `GRAD`  -200..150   (negative = strokes get thinner and lighter)
 *  - [opticalSize] `opsz` 8..144  (lower = forms tuned for small sizes)
 *  - [thickStroke] `XOPQ` 27..175 (lower = thinner thick-strokes)
 *  - [thinStroke] `YOPQ` 25..135  (lower = thinner thin-strokes)
 *  - [counterWidth] `XTRA` 323..603 (higher = wider counters)
 *  - [figureHeight] `YTFI` 560..788 (higher = taller figures)
 *
 * `null` leaves an axis at the font default.
 */
internal fun flexFontFamily(
    weight: Int = 400,
    width: Float = 100f,
    grade: Int? = null,
    opticalSize: Int? = null,
    thickStroke: Int? = null,
    thinStroke: Int? = null,
    counterWidth: Int? = null,
    figureHeight: Int? = null,
): FontFamily {
    val settings = buildList {
        add(FontVariation.weight(weight))
        add(FontVariation.Setting("wdth", width))
        grade?.let { add(FontVariation.grade(it)) }
        opticalSize?.let { add(FontVariation.Setting("opsz", it.toFloat())) }
        thickStroke?.let { add(FontVariation.Setting("XOPQ", it.toFloat())) }
        thinStroke?.let { add(FontVariation.Setting("YOPQ", it.toFloat())) }
        counterWidth?.let { add(FontVariation.Setting("XTRA", it.toFloat())) }
        figureHeight?.let { add(FontVariation.Setting("YTFI", it.toFloat())) }
    }
    return FontFamily(
        Font(
            resId = com.xenonware.mindcontrol.R.font.roboto_flex,
            weight = FontWeight(weight),
            style = FontStyle.Normal,
            variationSettings = FontVariation.Settings(*settings.toTypedArray()),
        )
    )
}

