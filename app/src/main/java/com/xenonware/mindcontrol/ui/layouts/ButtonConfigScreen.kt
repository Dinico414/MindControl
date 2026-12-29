package com.xenonware.mindcontrol.ui.layouts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.xenon.mylibrary.ActivityScreen
import com.xenon.mylibrary.res.XenonDialog
import com.xenon.mylibrary.values.ExtraLargerCornerRadius
import com.xenon.mylibrary.values.SmallestCornerRadius
import com.xenonware.mindcontrol.ConditionType
import com.xenonware.mindcontrol.Conditions
import com.xenonware.mindcontrol.PermissionStatus
import com.xenonware.mindcontrol.R
import com.xenonware.mindcontrol.SettingsManager
import com.xenonware.mindcontrol.ShellManager
import com.xenonware.mindcontrol.ui.res.ActionIcon
import com.xenonware.mindcontrol.ui.res.getActionDisplayName
import com.xenonware.mindcontrol.ui.res.getTypeDisplayName
import com.xenonware.mindcontrol.ui.res.isActionDisabled
import com.xenonware.mindcontrol.ui.res.topFadingEdge
import com.xenonware.mindcontrol.ui.theme.BlueTheme
import com.xenonware.mindcontrol.ui.theme.GreenTheme
import com.xenonware.mindcontrol.ui.theme.Palette
import com.xenonware.mindcontrol.ui.theme.PaletteTheme
import com.xenonware.mindcontrol.ui.theme.RedTheme
import com.xenonware.mindcontrol.ui.theme.YellowTheme

@Composable
fun ButtonConfigScreen(
    keyCode: Int,
    name: String,
    modifier: Modifier = Modifier,
    keyboardPalette: Palette,
    isFromKeyboard: Boolean = false,
    isScreenOff: Boolean,
    shellPermission: Boolean,
    onScreenOffChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onSelectAction: (Int, String, String) -> Unit,
) {
    val context = LocalContext.current
    var showDisabledDialog by rememberSaveable { mutableStateOf(false) }
    var showFocusWarningDialog by rememberSaveable { mutableStateOf(false) }

    // Per-state "if" rule. Feature drop 4 gates the whole thing.
    val ifAvailable = Conditions.isAvailable
    val stateStr = if (isScreenOff) SettingsManager.STATE_OFF else SettingsManager.STATE_ON
    var showConditionPicker by remember { mutableStateOf(false) }
    var condition by remember(keyCode, stateStr) {
        mutableStateOf(Conditions.getCondition(context, keyCode, stateStr))
    }

    val overrideScreenOff = remember { SettingsManager.isOverrideScreenOffEnabled(context) }
    val isVolumeButton = keyCode == 24 || keyCode == 25
    // Gen 2 has no Camera Button (27) and no Focus Button (134), so the rules for those two
    // codes only apply on Gen 1.
    val hasCameraHardware = remember { SettingsManager.getDeviceGen(context).hasCameraButton }
    val isCameraButton = hasCameraHardware && keyCode == 27
    val isFocusButton = hasCameraHardware && keyCode == 134

    val themeWrapper: @Composable (@Composable () -> Unit) -> Unit = when {
        isFromKeyboard || keyCode == 111 -> { content -> PaletteTheme(palette = keyboardPalette) { content() } }
        keyCode == 131 -> { content -> RedTheme { content() } }
        keyCode == 133 || keyCode == 132 -> { content -> YellowTheme { content() } }
        keyCode == 24 || keyCode == 25 -> { content -> GreenTheme { content() } }
        isCameraButton || isFocusButton -> { content -> BlueTheme { content() } }
        else -> { content -> content() }
    }

    themeWrapper {
        if (showDisabledDialog) {
            XenonDialog(
                properties = DialogProperties(usePlatformDefaultWidth = true),
                onDismissRequest = { showDisabledDialog = false },
                title = stringResource(R.string.notice),
                confirmButtonText = stringResource(R.string.ok),
                onConfirmButtonClick = { showDisabledDialog = false },
                content = {
                    val message = when {
                        !overrideScreenOff -> stringResource(R.string.override_disabled_msg)
                        isCameraButton -> stringResource(R.string.camera_limit_msg)
                        isVolumeButton && !shellPermission -> stringResource(R.string.volume_shell_msg)
                        !shellPermission -> stringResource(R.string.non_volume_shell_msg)
                        else -> stringResource(R.string.config_unavailable_msg)
                    }
                    Text(message)
                }
            )
        }
        if (showFocusWarningDialog) {
            XenonDialog(
                properties = DialogProperties(usePlatformDefaultWidth = true),
                onDismissRequest = { showFocusWarningDialog = false },
                title = stringResource(R.string.warning),
                confirmButtonText = stringResource(R.string.i_understand),
                onConfirmButtonClick = {
                    showFocusWarningDialog = false
                    onScreenOffChange(true)
                },
                content = {
                    Text(stringResource(R.string.focus_warning_msg))
                }
            )
        }

        val displayName = when (keyCode) {
            131 -> stringResource(R.string.ai_button)
            133 -> stringResource(R.string.camera_up)
            132 -> stringResource(R.string.camera_down)
            24 -> stringResource(R.string.volume_up)
            25 -> stringResource(R.string.volume_down)
            27 -> if (hasCameraHardware) stringResource(R.string.camera_button) else name
            134 -> if (hasCameraHardware) stringResource(R.string.focus_button) else name
            111 -> stringResource(R.string.keyboard)
            else -> name
        }

        ActivityScreen(
            modifier = modifier,
            titleText = stringResource(R.string.button_config_title, displayName),
            onNavigationIconClick = onBack,
            navigationIcon = {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back)
                )
            },
            expandable = false,
            contentModifier = Modifier.fillMaxSize(),
            content = { paddingValues ->
                val stateLabel = stringResource(if (isScreenOff) R.string.screen_off else R.string.screen_on)

                // Better Shift (Shift keys only): Single press + Hold, fixed, overrides locked on
                val isShiftKey = SettingsManager.isShiftKey(keyCode)
                var betterShift by rememberSaveable {
                    mutableStateOf(isShiftKey && SettingsManager.isBetterShiftEnabled(context))
                }

                // Zero-latency remapping (every button except Shift): Single press fires on release,
                // multi-press patterns are hidden. Actions and Button Override stay fully configurable.
                val supportsZeroLatency = SettingsManager.supportsZeroLatency(keyCode)
                var zeroLatency by rememberSaveable {
                    mutableStateOf(SettingsManager.isZeroLatencyEnabled(context, keyCode))
                }

                val pressTypes = when {
                    betterShift -> listOf("SINGLE_PRESS")
                    keyCode == 132 || keyCode == 133 -> listOf("SINGLE_PRESS")
                    zeroLatency -> listOf("SINGLE_PRESS")
                    else -> listOf("SINGLE_PRESS", "DOUBLE_PRESS", "TRIPLE_PRESS", "QUADRUPLE_PRESS", "QUINTUPLE_PRESS")
                }
                val holdTypes = when {
                    betterShift -> listOf("HOLD")
                    keyCode == 132 || keyCode == 133 || (isVolumeButton && isScreenOff) -> emptyList()
                    zeroLatency -> listOf("HOLD")
                    else -> listOf("HOLD", "PRESS_AND_HOLD", "DOUBLE_TAP_AND_HOLD")
                }

                var isButtonOverride by rememberSaveable {
                    mutableStateOf(SettingsManager.isButtonOverrideEnabled(context, keyCode))
                }
                val isKeyboardKey = isFromKeyboard || SettingsManager.isKeyboardKey(keyCode)
                var isIgnoreKeyboardActive by rememberSaveable {
                    mutableStateOf(SettingsManager.isIgnoreKeyboardActive(context, keyCode))
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(40.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Button(
                            onClick = { onScreenOffChange(false) },
                            border = if (isScreenOff) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                            colors = if (!isScreenOff) ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                            else ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        ) { Text(stringResource(R.string.screen_on)) }

                        Button(
                            onClick = {
                                if (!overrideScreenOff) {
                                    showDisabledDialog = true
                                } else if (isCameraButton) {
                                    showDisabledDialog = true
                                } else if (isVolumeButton && !shellPermission) {
                                    showDisabledDialog = true
                                } else if (!isVolumeButton && !shellPermission) {
                                    showDisabledDialog = true
                                } else if (isFocusButton && !isScreenOff) {
                                    showFocusWarningDialog = true
                                } else {
                                    onScreenOffChange(true)
                                }
                            },
                            border = if (!isScreenOff) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                            colors = when {
                                !overrideScreenOff || isCameraButton || (isVolumeButton && !shellPermission) || (!isVolumeButton && !shellPermission) -> ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                                    contentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                )
                                isScreenOff -> ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                                else -> ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            }
                        ) { Text(stringResource(R.string.screen_off)) }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .topFadingEdge(16.dp),
                        contentPadding = PaddingValues(
                            top = 16.dp,
                            bottom = 16.dp + paddingValues.calculateBottomPadding(),
                            start = 16.dp,
                            end = 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (isShiftKey) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    shape = RoundedCornerShape(ExtraLargerCornerRadius),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 14.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.better_shift),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = stringResource(
                                                    if (betterShift) R.string.better_shift_on_desc
                                                    else R.string.better_shift_off_desc
                                                ),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Switch(
                                            checked = betterShift,
                                            onCheckedChange = {
                                                betterShift = it
                                                SettingsManager.setBetterShiftEnabled(context, it)
                                                // the two override switches follow the new mode
                                                isButtonOverride = SettingsManager.isButtonOverrideEnabled(context, keyCode)
                                                isIgnoreKeyboardActive = SettingsManager.isIgnoreKeyboardActive(context, keyCode)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (supportsZeroLatency) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    shape = RoundedCornerShape(ExtraLargerCornerRadius),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 14.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.zero_latency_remapping),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = stringResource(R.string.zero_latency_remapping_desc),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Switch(
                                            checked = zeroLatency,
                                            onCheckedChange = {
                                                zeroLatency = it
                                                SettingsManager.setZeroLatencyEnabled(context, keyCode, it)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                shape = RoundedCornerShape(ExtraLargerCornerRadius),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.button_override),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = stringResource(R.string.button_override_desc),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Switch(
                                        checked = betterShift || isButtonOverride,
                                        enabled = !betterShift,
                                        onCheckedChange = {
                                            isButtonOverride = it
                                            SettingsManager.setButtonOverrideEnabled(context, keyCode, it)
                                        }
                                    )
                                }
                            }
                        }

                        if (isKeyboardKey) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    shape = RoundedCornerShape(ExtraLargerCornerRadius),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 14.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.ignore_keyboard_active),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = stringResource(R.string.ignore_keyboard_active_desc),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Switch(
                                            checked = betterShift || isIgnoreKeyboardActive,
                                            enabled = !betterShift,
                                            onCheckedChange = {
                                                isIgnoreKeyboardActive = it
                                                SettingsManager.setIgnoreKeyboardActive(context, keyCode, it)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (ifAvailable) {
                            item {
                                ConditionBlock(
                                    condition = condition,
                                    stateLabel = stateLabel,
                                    onPickClick = { showConditionPicker = true }
                                )
                            }
                            if (condition != null) {
                                item {
                                    ActionSectionLabel(
                                        title = stringResource(R.string.if_actions),
                                        description = stringResource(R.string.if_actions_desc)
                                    )
                                }
                            }
                        }

                        items(pressTypes.size) { index ->
                            val type = pressTypes[index]
                            val shape = when {
                                pressTypes.size == 1 -> RoundedCornerShape(ExtraLargerCornerRadius )
                                index == 0 -> RoundedCornerShape(
                                    topStart = ExtraLargerCornerRadius ,
                                    topEnd = ExtraLargerCornerRadius ,
                                    bottomStart = SmallestCornerRadius,
                                    bottomEnd = SmallestCornerRadius
                                )
                                index == pressTypes.size - 1 -> RoundedCornerShape(
                                    topStart = SmallestCornerRadius,
                                    topEnd = SmallestCornerRadius,
                                    bottomStart = ExtraLargerCornerRadius ,
                                    bottomEnd = ExtraLargerCornerRadius
                                )
                                else -> RoundedCornerShape(SmallestCornerRadius)
                            }

                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                shape = shape,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val bucket = if (ifAvailable && condition != null)
                                    SettingsManager.ifStateOf(stateStr) else stateStr
                                MindControlActionSelector(keyCode, bucket, type, onSelectAction, locked = betterShift, shellPermission = shellPermission)
                            }
                        }

                        if (holdTypes.isNotEmpty()) {
                            item {
                                Spacer(modifier = Modifier.height(14.dp))
                            }
                            items(holdTypes.size) { index ->
                                val type = holdTypes[index]
                                val shape = when {
                                    holdTypes.size == 1 -> RoundedCornerShape(ExtraLargerCornerRadius)
                                    index == 0 -> RoundedCornerShape(
                                        topStart = ExtraLargerCornerRadius ,
                                        topEnd = ExtraLargerCornerRadius ,
                                        bottomStart = SmallestCornerRadius,
                                        bottomEnd = SmallestCornerRadius
                                    )
                                    index == holdTypes.size - 1 -> RoundedCornerShape(
                                        topStart = SmallestCornerRadius,
                                        topEnd = SmallestCornerRadius,
                                        bottomStart = ExtraLargerCornerRadius ,
                                        bottomEnd = ExtraLargerCornerRadius
                                    )
                                    else -> RoundedCornerShape(SmallestCornerRadius)
                                }

                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    shape = shape,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    val bucket = if (ifAvailable && condition != null)
                                        SettingsManager.ifStateOf(stateStr) else stateStr
                                    MindControlActionSelector(keyCode, bucket, type, onSelectAction, locked = betterShift, shellPermission = shellPermission)
                                }
                            }
                        }

                        // ── "else" branch: the normal actions for this screen state ──
                        if (ifAvailable && condition != null) {
                            item {
                                Spacer(modifier = Modifier.height(14.dp))
                                ActionSectionLabel(
                                    title = stringResource(R.string.else_actions),
                                    description = stringResource(R.string.else_actions_desc)
                                )
                            }
                            items(pressTypes.size) { index ->
                                val type = pressTypes[index]
                                val shape = when {
                                    pressTypes.size == 1 -> RoundedCornerShape(ExtraLargerCornerRadius)
                                    index == 0 -> RoundedCornerShape(
                                        topStart = ExtraLargerCornerRadius,
                                        topEnd = ExtraLargerCornerRadius,
                                        bottomStart = SmallestCornerRadius,
                                        bottomEnd = SmallestCornerRadius
                                    )
                                    index == pressTypes.size - 1 -> RoundedCornerShape(
                                        topStart = SmallestCornerRadius,
                                        topEnd = SmallestCornerRadius,
                                        bottomStart = ExtraLargerCornerRadius,
                                        bottomEnd = ExtraLargerCornerRadius
                                    )
                                    else -> RoundedCornerShape(SmallestCornerRadius)
                                }

                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    shape = shape,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    MindControlActionSelector(keyCode, stateStr, type, onSelectAction, locked = betterShift, shellPermission = shellPermission)
                                }
                            }
                            if (holdTypes.isNotEmpty()) {
                                item {
                                    Spacer(modifier = Modifier.height(14.dp))
                                }
                                items(holdTypes.size) { index ->
                                    val type = holdTypes[index]
                                    val shape = when {
                                        holdTypes.size == 1 -> RoundedCornerShape(ExtraLargerCornerRadius)
                                        index == 0 -> RoundedCornerShape(
                                            topStart = ExtraLargerCornerRadius,
                                            topEnd = ExtraLargerCornerRadius,
                                            bottomStart = SmallestCornerRadius,
                                            bottomEnd = SmallestCornerRadius
                                        )
                                        index == holdTypes.size - 1 -> RoundedCornerShape(
                                            topStart = SmallestCornerRadius,
                                            topEnd = SmallestCornerRadius,
                                            bottomStart = ExtraLargerCornerRadius,
                                            bottomEnd = ExtraLargerCornerRadius
                                        )
                                        else -> RoundedCornerShape(SmallestCornerRadius)
                                    }

                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        shape = shape,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        MindControlActionSelector(keyCode, stateStr, type, onSelectAction, locked = betterShift, shellPermission = shellPermission)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        )

        if (showConditionPicker) {
            ConditionPickerDialog(
                selected = condition,
                onSelect = { picked ->
                    condition = picked
                    Conditions.setCondition(context, keyCode, stateStr, picked)
                    showConditionPicker = false
                },
                onDismissRequest = { showConditionPicker = false }
            )
        }
    }
}

private val YellowContainer = Color(0xFFFFF8E1)
private val YellowContent = Color(0xFF9A6B00)

@Composable
private fun ConditionBlock(
    condition: ConditionType?,
    stateLabel: String,
    onPickClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = RoundedCornerShape(ExtraLargerCornerRadius),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onPickClick)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (condition != null) {
                    Icon(
                        imageVector = conditionIcon(condition),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = condition?.let { conditionLabel(it) }
                            ?: stringResource(R.string.if_condition_none),
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (condition != null) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = condition?.let { conditionDescription(it) }
                            ?: stringResource(R.string.if_condition_none_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (condition != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.if_condition_active_desc, stateLabel),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.change_action),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

        }
    }
}

@Composable
private fun ActionSectionLabel(title: String, description: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 6.dp, start = 4.dp, end = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun MindControlActionSelector(
    keyCode: Int,
    state: String,
    type: String,
    onSelectAction: (Int, String, String) -> Unit,
    locked: Boolean = false,
    shellPermission: Boolean = true
) {
    val context = LocalContext.current
    var showWarningDialog by remember { mutableStateOf(false) }

    val rootStatus by ShellManager.rootStatus.collectAsState()
    val shizukuInstalled = remember(context) { ShellManager.isShizukuInstalled(context) }

    val action = remember(keyCode, state, type, locked) {
        if (locked) SettingsManager.getEffectiveAction(context, keyCode, state, type)
        else SettingsManager.getAction(context, keyCode, state, type)
    }

    val requiresShell = remember(action) { isActionDisabled(action, shellReady = false) }
    val isWarning = !shellPermission && requiresShell

    val shortcutLabel = stringResource(R.string.tab_shortcuts)
    val activitiesLabel = stringResource(R.string.tab_activities)
    val speedDialLabel = stringResource(R.string.speed_dial)
    val urlLabel = stringResource(R.string.url)
    val qrCodeLabel = stringResource(R.string.qr_code)
    val actionDisplayName = getActionDisplayName(action)

    val displayAction = remember(action, actionDisplayName, shortcutLabel, activitiesLabel, speedDialLabel, urlLabel, qrCodeLabel) {
        if (action.startsWith(SettingsManager.PREFIX_APP)) {
            val pkg = action.removePrefix(SettingsManager.PREFIX_APP)
            try {
                val pm = context.packageManager
                pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
            } catch (_: Exception) {
                pkg
            }
        } else if (action.startsWith(SettingsManager.PREFIX_ACTIVITY)) {
            SettingsManager.parseActivityAction(action)?.label ?: activitiesLabel
        } else if (action.startsWith(SettingsManager.PREFIX_SHORTCUT)) {
            val parts = action.removePrefix(SettingsManager.PREFIX_SHORTCUT).split("||")
            parts.getOrNull(1) ?: shortcutLabel
        } else if (action.startsWith(SettingsManager.PREFIX_SPEED_DIAL)) {
            "$speedDialLabel: " + action.removePrefix(SettingsManager.PREFIX_SPEED_DIAL)
        } else if (action.startsWith(SettingsManager.PREFIX_URL)) {
            "$urlLabel: " + action.removePrefix(SettingsManager.PREFIX_URL)
        } else if (action.startsWith(SettingsManager.PREFIX_QR_CODE)) {
            "$qrCodeLabel: " + action.removePrefix(SettingsManager.PREFIX_QR_CODE)
        } else {
            actionDisplayName
        }
    }

    val displayType = getTypeDisplayName(type)

    if (showWarningDialog) {
        val [fixButtonText, onFixClick] = when {
            rootStatus != PermissionStatus.UNAVAILABLE && rootStatus != PermissionStatus.GRANTED -> {
                stringResource(R.string.grant_root) to { ShellManager.requestRoot() }
            }
            !shizukuInstalled -> {
                stringResource(R.string.install_shizuku) to { ShellManager.openShizukuStorePage(context) }
            }
            else -> {
                stringResource(R.string.enable_shizuku) to { ShellManager.requestShizuku(context) }
            }
        }

        XenonDialog(
            properties = DialogProperties(usePlatformDefaultWidth = true),
            onDismissRequest = { showWarningDialog = false },
            title = stringResource(R.string.permission_required_title),
            confirmButtonText = fixButtonText,
            onConfirmButtonClick = {
                showWarningDialog = false
                onFixClick()
            },
            actionButton1Text = stringResource(R.string.change_action),
            onActionButton1Click = {
                showWarningDialog = false
                onSelectAction(keyCode, state, type)
            },
            content = {
                Text(
                    text = stringResource(R.string.permission_required_desc, displayAction),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(88.dp)
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = "$displayType: ",
            modifier = Modifier.width(165.dp),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start
        )
        Spacer(modifier = Modifier.width(8.dp))
        OutlinedButton(
            onClick = {
                if (isWarning) {
                    showWarningDialog = true
                } else {
                    onSelectAction(keyCode, state, type)
                }
            },
            enabled = !locked,
            border = BorderStroke(
                1.dp,
                when {
                    isWarning -> YellowContent
                    locked -> MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)
                    else -> MaterialTheme.colorScheme.outline
                }
            ),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = if (isWarning) YellowContainer else MaterialTheme.colorScheme.surface,
                contentColor = if (isWarning) YellowContent else MaterialTheme.colorScheme.primary,
                disabledContainerColor = if (isWarning) YellowContainer else MaterialTheme.colorScheme.surface,
                disabledContentColor = if (isWarning) YellowContent else MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
            ),
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 8.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                val tint = when {
                    isWarning -> YellowContent
                    locked -> MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                    else -> MaterialTheme.colorScheme.primary
                }
                Text(
                    text = displayAction,
                    color = tint,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isWarning) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = YellowContent,
                        modifier = Modifier
                            .size(24.dp)
                            .padding(start = 4.dp)
                    )
                } else {
                    ActionIcon(
                        action = action,
                        modifier = Modifier
                            .size(24.dp)
                            .padding(start = 4.dp),
                        tint = tint
                    )
                }
                if (locked) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(20.dp)
                            .padding(start = 4.dp)
                    )
                }
            }
        }
    }
}