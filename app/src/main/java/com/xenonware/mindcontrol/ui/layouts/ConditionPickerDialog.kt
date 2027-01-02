package com.xenonware.mindcontrol.ui.layouts

import com.xenonware.mindcontrol.ui.res.hazeDialogProperties

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardCapslock
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.NotInterested
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.xenon.mylibrary.res.XenonDialog
import com.xenon.mylibrary.values.ExtraLargerCornerRadius
import com.xenon.mylibrary.values.SmallestCornerRadius
import com.xenonware.mindcontrol.ConditionType
import com.xenonware.mindcontrol.R

@Composable
fun conditionLabel(type: ConditionType): String = stringResource(
    when (type) {
        ConditionType.MEDIA_PLAYING -> R.string.cond_media_playing
        ConditionType.HEADPHONES_CONNECTED -> R.string.cond_headphones_connected
        ConditionType.DARK_MODE -> R.string.cond_dark_mode
        ConditionType.LOCATION_ENABLED -> R.string.cond_location_enabled
        ConditionType.DND_ENABLED -> R.string.cond_dnd_enabled
        ConditionType.WIFI_ENABLED -> R.string.cond_wifi_enabled
        ConditionType.BLUETOOTH_ENABLED -> R.string.cond_bluetooth_enabled
        ConditionType.CHARGING -> R.string.cond_charging
        ConditionType.BATTERY_SAVER -> R.string.cond_battery_saver
        ConditionType.SILENT_MODE -> R.string.cond_silent_mode
        ConditionType.LOW_BATTERY -> R.string.cond_low_battery
        ConditionType.MOBILE_DATA_ENABLED -> R.string.cond_mobile_data_enabled
        ConditionType.NFC_ENABLED -> R.string.cond_nfc_enabled
        ConditionType.PORTRAIT -> R.string.cond_portrait
        ConditionType.MEDIA_APP_FOREGROUND -> R.string.cond_media_app_foreground
        ConditionType.CAPS_LOCK -> R.string.cond_caps_lock
        ConditionType.FLASHLIGHT_ON -> R.string.cond_flashlight_on
        ConditionType.CAMERA_IN_USE -> R.string.cond_camera_in_use
        ConditionType.GAMEPAD_ACTIVE -> R.string.cond_gamepad_active
        ConditionType.AUTO_ROTATE_ON -> R.string.cond_auto_rotate_on
        ConditionType.AUTO_BRIGHTNESS_ON -> R.string.cond_auto_brightness_on
        ConditionType.MIC_MUTED -> R.string.cond_mic_muted
    }
)

@Composable
fun conditionDescription(type: ConditionType): String = stringResource(
    when (type) {
        ConditionType.MEDIA_PLAYING -> R.string.cond_media_playing_desc
        ConditionType.HEADPHONES_CONNECTED -> R.string.cond_headphones_connected_desc
        ConditionType.DARK_MODE -> R.string.cond_dark_mode_desc
        ConditionType.LOCATION_ENABLED -> R.string.cond_location_enabled_desc
        ConditionType.DND_ENABLED -> R.string.cond_dnd_enabled_desc
        ConditionType.WIFI_ENABLED -> R.string.cond_wifi_enabled_desc
        ConditionType.BLUETOOTH_ENABLED -> R.string.cond_bluetooth_enabled_desc
        ConditionType.CHARGING -> R.string.cond_charging_desc
        ConditionType.BATTERY_SAVER -> R.string.cond_battery_saver_desc
        ConditionType.SILENT_MODE -> R.string.cond_silent_mode_desc
        ConditionType.LOW_BATTERY -> R.string.cond_low_battery_desc
        ConditionType.MOBILE_DATA_ENABLED -> R.string.cond_mobile_data_enabled_desc
        ConditionType.NFC_ENABLED -> R.string.cond_nfc_enabled_desc
        ConditionType.PORTRAIT -> R.string.cond_portrait_desc
        ConditionType.MEDIA_APP_FOREGROUND -> R.string.cond_media_app_foreground_desc
        ConditionType.CAPS_LOCK -> R.string.cond_caps_lock_desc
        ConditionType.FLASHLIGHT_ON -> R.string.cond_flashlight_on_desc
        ConditionType.CAMERA_IN_USE -> R.string.cond_camera_in_use_desc
        ConditionType.GAMEPAD_ACTIVE -> R.string.cond_gamepad_active_desc
        ConditionType.AUTO_ROTATE_ON -> R.string.cond_auto_rotate_on_desc
        ConditionType.AUTO_BRIGHTNESS_ON -> R.string.cond_auto_brightness_on_desc
        ConditionType.MIC_MUTED -> R.string.cond_mic_muted_desc
    }
)

fun conditionIcon(type: ConditionType): ImageVector = when (type) {
    ConditionType.MEDIA_PLAYING -> Icons.Rounded.MusicNote
    ConditionType.HEADPHONES_CONNECTED -> Icons.Rounded.Headphones
    ConditionType.DARK_MODE -> Icons.Rounded.DarkMode
    ConditionType.LOCATION_ENABLED -> Icons.Rounded.LocationOn
    ConditionType.DND_ENABLED -> Icons.Rounded.DoNotDisturbOn
    ConditionType.WIFI_ENABLED -> Icons.Rounded.Wifi
    ConditionType.BLUETOOTH_ENABLED -> Icons.Rounded.Bluetooth
    ConditionType.CHARGING -> Icons.Rounded.Power
    ConditionType.BATTERY_SAVER -> Icons.Rounded.BrightnessLow
    ConditionType.SILENT_MODE -> Icons.AutoMirrored.Rounded.VolumeOff
    ConditionType.LOW_BATTERY -> Icons.Rounded.BatteryAlert
    ConditionType.MOBILE_DATA_ENABLED -> Icons.Rounded.DataUsage
    ConditionType.NFC_ENABLED -> Icons.Rounded.Nfc
    ConditionType.PORTRAIT -> Icons.Rounded.ScreenRotation
    ConditionType.MEDIA_APP_FOREGROUND -> Icons.Rounded.MusicNote
    ConditionType.CAPS_LOCK -> Icons.Rounded.KeyboardCapslock
    ConditionType.FLASHLIGHT_ON -> Icons.Rounded.FlashlightOn
    ConditionType.CAMERA_IN_USE -> Icons.Rounded.PhotoCamera
    ConditionType.GAMEPAD_ACTIVE -> Icons.Rounded.SportsEsports
    ConditionType.AUTO_ROTATE_ON -> Icons.Rounded.ScreenRotation
    ConditionType.AUTO_BRIGHTNESS_ON -> Icons.Rounded.BrightnessAuto
    ConditionType.MIC_MUTED -> Icons.Rounded.MicOff
}

@Composable
fun ConditionPickerDialog(
    selected: ConditionType?,
    onSelect: (ConditionType?) -> Unit,
    onDismissRequest: () -> Unit,
) {
    XenonDialog(
        onDismissRequest = onDismissRequest,
        properties = hazeDialogProperties(),
        title = stringResource(R.string.if_select_condition_title),
        contentManagesScrolling = false,
        content = {
            val options: List<ConditionType?> = listOf(null) + ConditionType.entries

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                ,verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                options.forEachIndexed { index, type ->
                    ConditionRow(
                        icon = if (type == null) Icons.Rounded.NotInterested else conditionIcon(type),
                        title = if (type == null) stringResource(R.string.if_condition_none)
                        else conditionLabel(type),
                        description = if (type == null) stringResource(R.string.if_condition_none_desc)
                        else conditionDescription(type),
                        selected = selected == type,
                        shape = rowShape(index, options.size),
                        onClick = { onSelect(type) }
                    )
                }
            }
        }
    )
}

private fun rowShape(index: Int, total: Int): RoundedCornerShape = when {
    total == 1 -> RoundedCornerShape(ExtraLargerCornerRadius)
    index == 0 -> RoundedCornerShape(
        topStart = ExtraLargerCornerRadius,
        topEnd = ExtraLargerCornerRadius,
        bottomStart = SmallestCornerRadius,
        bottomEnd = SmallestCornerRadius
    )
    index == total - 1 -> RoundedCornerShape(
        topStart = SmallestCornerRadius,
        topEnd = SmallestCornerRadius,
        bottomStart = ExtraLargerCornerRadius,
        bottomEnd = ExtraLargerCornerRadius
    )
    else -> RoundedCornerShape(SmallestCornerRadius)
}

@Composable
private fun ConditionRow(
    icon: ImageVector,
    title: String,
    description: String,
    selected: Boolean,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                else MaterialTheme.colorScheme.surfaceContainerHighest
            )
            .border(
                BorderStroke(
                    width = if (selected) 1.dp else 0.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceContainerHighest
                ),
                shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
