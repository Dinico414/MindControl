package com.xenonware.mindcontrol.ui.res.watchfaces

import android.service.notification.StatusBarNotification
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.xenon.mylibrary.theme.QuicksandTitleVariable
import com.xenonware.mindcontrol.MediaInfo
import com.xenonware.mindcontrol.SettingsManager
import com.xenonware.mindcontrol.ui.res.UnifiedAodStyle

fun getComposeFontFamily(
    key: String,
    weight: Int = 400,
    flexWidth: Int = SettingsManager.FLEX_WIDTH_DEFAULT,
    flexGrade: Int = SettingsManager.FLEX_GRADE_DEFAULT,
    flexOpticalSize: Int = SettingsManager.FLEX_OPSZ_DEFAULT,
    flexThickStroke: Int = SettingsManager.FLEX_XOPQ_DEFAULT,
    flexThinStroke: Int = SettingsManager.FLEX_YOPQ_DEFAULT,
    flexCounterWidth: Int = SettingsManager.FLEX_XTRA_DEFAULT,
    flexFigureHeight: Int = SettingsManager.FLEX_YTFI_DEFAULT,
): FontFamily {
    return when (key) {
        "ROBOTO_FLEX" -> flexFontFamily(
            weight = weight,
            width = flexWidth.toFloat(),
            grade = flexGrade,
            opticalSize = flexOpticalSize,
            thickStroke = flexThickStroke,
            thinStroke = flexThinStroke,
            counterWidth = flexCounterWidth,
            figureHeight = flexFigureHeight,
        )
        "QUICKSAND" -> QuicksandTitleVariable
        "SANS_SERIF" -> FontFamily.SansSerif
        "SERIF" -> FontFamily.Serif
        "MONOSPACE" -> FontFamily.Monospace
        "CURSIVE" -> FontFamily.Cursive
        else -> QuicksandTitleVariable
    }
}

@Composable
fun TextAodStyle(
    isActive: Boolean,
    notifications: List<StatusBarNotification>,
    mediaInfo: MediaInfo?,
    isCharging: Boolean,
    batteryLevel: Int,
    animatedTextAlpha: Float,
    offsetY: Float,
    isMediaEnabled: Boolean = true,
    overrideLayout: SettingsManager.TextClockLayout? = null,
    overrideSubstyle: SettingsManager.TextClockSubstyle? = null,
    overrideFontFamilyKey: String? = null,
    overrideFontWeightInt: Int? = null,
    overrideIsItalic: Boolean? = null,
    overrideFlexWidth: Int? = null,
    overrideFlexGrade: Int? = null,
    overrideFlexOpticalSize: Int? = null,
    overrideFlexThickStroke: Int? = null,
    overrideFlexThinStroke: Int? = null,
    overrideFlexCounterWidth: Int? = null,
    overrideFlexFigureHeight: Int? = null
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
        watchFace = {
            GlassWatch {
                TextWatchFace(
                    isActive = isActive,
                    overrideLayout = overrideLayout,
                    overrideSubstyle = overrideSubstyle,
                    overrideFontFamilyKey = overrideFontFamilyKey,
                    overrideFontWeightInt = overrideFontWeightInt,
                    overrideIsItalic = overrideIsItalic,
                    overrideFlexWidth = overrideFlexWidth,
                    overrideFlexGrade = overrideFlexGrade,
                    overrideFlexOpticalSize = overrideFlexOpticalSize,
                    overrideFlexThickStroke = overrideFlexThickStroke,
                    overrideFlexThinStroke = overrideFlexThinStroke,
                    overrideFlexCounterWidth = overrideFlexCounterWidth,
                    overrideFlexFigureHeight = overrideFlexFigureHeight
                )
            }
        }
    )
}

@Composable
fun TextWatchFace(
    isActive: Boolean,
    overrideLayout: SettingsManager.TextClockLayout? = null,
    overrideSubstyle: SettingsManager.TextClockSubstyle? = null,
    overrideFontFamilyKey: String? = null,
    overrideFontWeightInt: Int? = null,
    overrideIsItalic: Boolean? = null,
    overrideFlexWidth: Int? = null,
    overrideFlexGrade: Int? = null,
    overrideFlexOpticalSize: Int? = null,
    overrideFlexThickStroke: Int? = null,
    overrideFlexThinStroke: Int? = null,
    overrideFlexCounterWidth: Int? = null,
    overrideFlexFigureHeight: Int? = null
) {
    val context = LocalContext.current
    val layout = overrideLayout ?: SettingsManager.getTextClockLayout(context)
    val substyle = overrideSubstyle ?: SettingsManager.getTextClockSubstyle(context)
    val familyKey = overrideFontFamilyKey ?: SettingsManager.getTextClockFontFamily(context)
    val weightInt = overrideFontWeightInt ?: SettingsManager.getTextClockFontWeight(context)
    val isItalic = overrideIsItalic ?: SettingsManager.isTextClockItalic(context)

    // Roboto Flex variation axes (only used when the Roboto Flex family is selected).
    val flexWidth = overrideFlexWidth ?: SettingsManager.getTextClockFlexWidth(context)
    val flexGrade = overrideFlexGrade ?: SettingsManager.getTextClockFlexGrade(context)
    val flexOpsz = overrideFlexOpticalSize ?: SettingsManager.getTextClockFlexOpticalSize(context)
    val flexXopq = overrideFlexThickStroke ?: SettingsManager.getTextClockFlexThickStroke(context)
    val flexYopq = overrideFlexThinStroke ?: SettingsManager.getTextClockFlexThinStroke(context)
    val flexXtra = overrideFlexCounterWidth ?: SettingsManager.getTextClockFlexCounterWidth(context)
    val flexYtfi = overrideFlexFigureHeight ?: SettingsManager.getTextClockFlexFigureHeight(context)

    val fontFamily = getComposeFontFamily(
        key = familyKey,
        weight = weightInt,
        flexWidth = flexWidth,
        flexGrade = flexGrade,
        flexOpticalSize = flexOpsz,
        flexThickStroke = flexXopq,
        flexThinStroke = flexYopq,
        flexCounterWidth = flexXtra,
        flexFigureHeight = flexYtfi,
    )
    val fontWeight = FontWeight(weightInt)
    val fontStyle = if (isItalic) FontStyle.Italic else FontStyle.Normal

    when (substyle) {
        SettingsManager.TextClockSubstyle.MODERN -> {
            when (layout) {
                SettingsManager.TextClockLayout.INLINE -> InlineWatchFace(
                    isActive = isActive,
                    fontFamily = fontFamily,
                    fontWeight = fontWeight,
                    fontStyle = fontStyle
                )
                SettingsManager.TextClockLayout.STACKED -> StackedWatchFace(
                    isActive = isActive,
                    fontFamily = fontFamily,
                    fontWeight = fontWeight,
                    fontStyle = fontStyle
                )
            }
        }
        SettingsManager.TextClockSubstyle.NOTHING -> {
            when (layout) {
                SettingsManager.TextClockLayout.INLINE -> InlineDotWatchFace(isActive = isActive)
                SettingsManager.TextClockLayout.STACKED -> StackedDotWatchFace(isActive = isActive)
            }
        }
        SettingsManager.TextClockSubstyle.DIGITAL -> {
            when (layout) {
                SettingsManager.TextClockLayout.INLINE -> InlineDigitalWatchFace(isActive = isActive)
                SettingsManager.TextClockLayout.STACKED -> StackedDigitalWatchFace(isActive = isActive)
            }
        }
        SettingsManager.TextClockSubstyle.PIXEL -> {
            when (layout) {
                SettingsManager.TextClockLayout.INLINE -> PixelInlineWatchFace(isActive = isActive)
                SettingsManager.TextClockLayout.STACKED -> PixelStackedWatchFace(isActive = isActive)
            }
        }
    }
}
