package com.xenonware.mindcontrol.ui.layouts

import android.content.Context
import android.content.res.Configuration
import android.hardware.input.InputManager
import android.view.InputDevice
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FilterCenterFocus
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.xenon.mylibrary.theme.QuicksandTitleVariable
import com.xenonware.mindcontrol.ButtonState
import com.xenonware.mindcontrol.R
import com.xenonware.mindcontrol.SettingsManager
import com.xenonware.mindcontrol.ui.theme.BlueTheme
import com.xenonware.mindcontrol.ui.theme.GreenTheme
import com.xenonware.mindcontrol.ui.theme.Palette
import com.xenonware.mindcontrol.ui.theme.PaletteTheme
import com.xenonware.mindcontrol.ui.theme.RedTheme
import com.xenonware.mindcontrol.ui.theme.YellowTheme

/**
 * The grid of physical buttons for the device.
 *
 * MindOne Gen 1 and Gen 2 expose different hardware, so the two generations get their own
 * arrangement of the same button tiles:
 *
 *  - Gen 1: AI / Camera Up+Down on top, Settings left and Volume + Camera / Focus right below.
 *  - Gen 2: same top half, but the volume rocker sits on the left and there is no Camera or
 *    Focus button, so the bottom half is Volume (+ keyboard when one is attached) left and
 *    Settings right.
 *
 * Both share [ButtonTile] / [StackedButtonTile] so the two layouts can never drift apart in
 * styling.
 */
@Composable
fun GridScreen(
    modifier: Modifier = Modifier,
    devicePalette: Palette,
    keyboardPalette: Palette,
    onDevicePaletteChange: (Palette) -> Unit,
    onKeyboardPaletteChange: (Palette) -> Unit,
    onButtonSelected: (Int, String) -> Unit,
    deviceGen: SettingsManager.DeviceGen = SettingsManager.DeviceGen.GEN1,
) {
    val pressedKeys by ButtonState.pressedKeys.collectAsState()
    val hasKeyboard = rememberHasKeyboard()

    when (deviceGen) {
        SettingsManager.DeviceGen.GEN1 -> Gen1Grid(
            modifier = modifier,
            pressedKeys = pressedKeys,
            hasKeyboard = hasKeyboard,
            devicePalette = devicePalette,
            keyboardPalette = keyboardPalette,
            onDevicePaletteChange = onDevicePaletteChange,
            onKeyboardPaletteChange = onKeyboardPaletteChange,
            onButtonSelected = onButtonSelected,
        )

        SettingsManager.DeviceGen.GEN2 -> Gen2Grid(
            modifier = modifier,
            pressedKeys = pressedKeys,
            hasKeyboard = hasKeyboard,
            devicePalette = devicePalette,
            keyboardPalette = keyboardPalette,
            onDevicePaletteChange = onDevicePaletteChange,
            onKeyboardPaletteChange = onKeyboardPaletteChange,
            onButtonSelected = onButtonSelected,
        )
    }
}

// ── Gen 1 ────────────────────────────────────────────────────────────────

@Composable
private fun Gen1Grid(
    modifier: Modifier,
    pressedKeys: Set<Int>,
    hasKeyboard: Boolean,
    devicePalette: Palette,
    keyboardPalette: Palette,
    onDevicePaletteChange: (Palette) -> Unit,
    onKeyboardPaletteChange: (Palette) -> Unit,
    onButtonSelected: (Int, String) -> Unit,
) {
    val aiButtonName = stringResource(R.string.ai_button)
    val cameraUpName = stringResource(R.string.camera_up)
    val cameraDownName = stringResource(R.string.camera_down)
    val keyboardName = stringResource(R.string.keyboard)
    val volumeUpName = stringResource(R.string.volume_up)
    val volumeDownName = stringResource(R.string.volume_down)
    val cameraButtonName = stringResource(R.string.camera_button)
    val focusButtonName = stringResource(R.string.focus_button)

    Column(modifier = modifier.fillMaxSize()) {
        // Top Part (Weight 2f)
        Row(
            modifier = Modifier
                .weight(2f)
                .fillMaxWidth(),
        ) {
            // AI Button
            RedTheme {
                ButtonTile(
                    keyCode = 131,
                    label = aiButtonName,
                    pressedKeys = pressedKeys,
                    onClick = { onButtonSelected(131, aiButtonName) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(end = 4.dp, bottom = 4.dp),
                    shape = RoundedCornerShape(16.dp),
                    icon = { tint -> StarsIcon(tint) },
                )
            }

            // Right Top Column
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                YellowTheme {
                    // Camera Up
                    ButtonTile(
                        keyCode = 133,
                        label = cameraUpName,
                        pressedKeys = pressedKeys,
                        onClick = { onButtonSelected(133, cameraUpName) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(start = 4.dp, bottom = 1.dp),
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = 4.dp,
                            bottomEnd = 4.dp
                        ),
                        icon = { tint -> VectorIcon(Icons.Rounded.KeyboardArrowUp, tint) },
                    )
                    // Camera Down
                    ButtonTile(
                        keyCode = 132,
                        label = cameraDownName,
                        pressedKeys = pressedKeys,
                        onClick = { onButtonSelected(132, cameraDownName) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(start = 4.dp, top = 1.dp, bottom = 4.dp),
                        shape = RoundedCornerShape(
                            topStart = 4.dp,
                            topEnd = 4.dp,
                            bottomStart = 16.dp,
                            bottomEnd = 16.dp
                        ),
                        icon = { tint -> VectorIcon(Icons.Rounded.KeyboardArrowDown, tint) },
                    )
                }
            }
        }

        // Bottom Part (Weight 4f)
        Row(
            modifier = Modifier
                .weight(4f)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                TogglesContainer(
                    modifier = Modifier
                        .weight(if (hasKeyboard) 3f else 4f)
                        .fillMaxWidth(),
                    hasKeyboard = hasKeyboard,
                    devicePalette = devicePalette,
                    keyboardPalette = keyboardPalette,
                    onDevicePaletteChange = onDevicePaletteChange,
                    onKeyboardPaletteChange = onKeyboardPaletteChange,
                )

                if (hasKeyboard) {
                    KeyboardTile(
                        keyboardPalette = keyboardPalette,
                        pressedKeys = pressedKeys,
                        onClick = { onButtonSelected(111, keyboardName) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(end = 4.dp, top = 4.dp),
                    )
                }
            }

            // Right Bottom Column
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                GreenTheme {
                    // Volume Up
                    ButtonTile(
                        keyCode = 24,
                        label = volumeUpName,
                        pressedKeys = pressedKeys,
                        onClick = { onButtonSelected(24, volumeUpName) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(start = 4.dp, top = 4.dp, bottom = 1.dp),
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = 4.dp,
                            bottomEnd = 4.dp
                        ),
                        icon = { tint -> VectorIcon(Icons.Filled.AddCircle, tint) },
                    )
                    // Volume Down
                    ButtonTile(
                        keyCode = 25,
                        label = volumeDownName,
                        pressedKeys = pressedKeys,
                        onClick = { onButtonSelected(25, volumeDownName) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(start = 4.dp, top = 1.dp, bottom = 4.dp),
                        shape = RoundedCornerShape(
                            topStart = 4.dp,
                            topEnd = 4.dp,
                            bottomStart = 16.dp,
                            bottomEnd = 16.dp
                        ),
                        icon = { tint -> VectorIcon(Icons.Filled.RemoveCircle, tint) },
                    )
                }
                // Camera + Focus row
                Row(
                    modifier = Modifier
                        .weight(2f)
                        .fillMaxWidth()
                ) {
                    BlueTheme {
                        // Camera Button
                        StackedButtonTile(
                            keyCode = 27,
                            label = cameraButtonName,
                            pressedKeys = pressedKeys,
                            onClick = { onButtonSelected(27, cameraButtonName) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(start = 4.dp, end = 1.dp, top = 4.dp),
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 4.dp,
                                bottomStart = 16.dp,
                                bottomEnd = 4.dp
                            ),
                            icon = { tint -> VectorIcon(Icons.Rounded.CameraAlt, tint) },
                        )
                        // Focus Button
                        StackedButtonTile(
                            keyCode = 134,
                            label = focusButtonName,
                            pressedKeys = pressedKeys,
                            onClick = { onButtonSelected(134, focusButtonName) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(start = 1.dp, top = 4.dp),
                            shape = RoundedCornerShape(
                                topStart = 4.dp,
                                topEnd = 16.dp,
                                bottomStart = 4.dp,
                                bottomEnd = 16.dp
                            ),
                            icon = { tint -> VectorIcon(Icons.Rounded.FilterCenterFocus, tint) },
                        )
                    }
                }
            }
        }
    }
}

// ── Gen 2 ────────────────────────────────────────────────────────────────

/**
 * Gen 2 has no Camera Button and no Focus Button, and its volume rocker moved to the left side.
 * The top half is unchanged; the bottom half mirrors: volume (and the keyboard tile when a
 * physical keyboard is attached) on the left, Settings on the right.
 */
@Composable
private fun Gen2Grid(
    modifier: Modifier,
    pressedKeys: Set<Int>,
    hasKeyboard: Boolean,
    devicePalette: Palette,
    keyboardPalette: Palette,
    onDevicePaletteChange: (Palette) -> Unit,
    onKeyboardPaletteChange: (Palette) -> Unit,
    onButtonSelected: (Int, String) -> Unit,
) {
    val aiButtonName = stringResource(R.string.ai_button)
    val cameraUpName = stringResource(R.string.camera_up)
    val cameraDownName = stringResource(R.string.camera_down)
    val keyboardName = stringResource(R.string.keyboard)
    val volumeUpName = stringResource(R.string.volume_up)
    val volumeDownName = stringResource(R.string.volume_down)

    Column(modifier = modifier.fillMaxSize()) {
        // Top Part (Weight 2f) — identical to Gen 1
        Row(
            modifier = Modifier
                .weight(2f)
                .fillMaxWidth(),
        ) {
            RedTheme {
                ButtonTile(
                    keyCode = 131,
                    label = aiButtonName,
                    pressedKeys = pressedKeys,
                    onClick = { onButtonSelected(131, aiButtonName) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(end = 4.dp, bottom = 4.dp),
                    shape = RoundedCornerShape(16.dp),
                    icon = { tint -> StarsIcon(tint) },
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                YellowTheme {
                    ButtonTile(
                        keyCode = 133,
                        label = cameraUpName,
                        pressedKeys = pressedKeys,
                        onClick = { onButtonSelected(133, cameraUpName) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(start = 4.dp, bottom = 1.dp),
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = 4.dp,
                            bottomEnd = 4.dp
                        ),
                        icon = { tint -> VectorIcon(Icons.Rounded.KeyboardArrowUp, tint) },
                    )
                    ButtonTile(
                        keyCode = 132,
                        label = cameraDownName,
                        pressedKeys = pressedKeys,
                        onClick = { onButtonSelected(132, cameraDownName) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(start = 4.dp, top = 1.dp, bottom = 4.dp),
                        shape = RoundedCornerShape(
                            topStart = 4.dp,
                            topEnd = 4.dp,
                            bottomStart = 16.dp,
                            bottomEnd = 16.dp
                        ),
                        icon = { tint -> VectorIcon(Icons.Rounded.KeyboardArrowDown, tint) },
                    )
                }
            }
        }

        // Bottom Part (Weight 4f) — mirrored: volume left, settings right
        Row(
            modifier = Modifier
                .weight(4f)
                .fillMaxWidth()
        ) {
            // Left Bottom Column: Volume +, Volume - and the keyboard tile, all one unit high.
            // The keyboard tile only exists while a physical keyboard is connected.
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                GreenTheme {
                    ButtonTile(
                        keyCode = 24,
                        label = volumeUpName,
                        pressedKeys = pressedKeys,
                        onClick = { onButtonSelected(24, volumeUpName) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(end = 4.dp, top = 4.dp, bottom = 1.dp),
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = 4.dp,
                            bottomEnd = 4.dp
                        ),
                        icon = { tint -> VectorIcon(Icons.Filled.AddCircle, tint) },
                    )
                    ButtonTile(
                        keyCode = 25,
                        label = volumeDownName,
                        pressedKeys = pressedKeys,
                        onClick = { onButtonSelected(25, volumeDownName) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(end = 4.dp, top = 1.dp, bottom = 4.dp),
                        shape = RoundedCornerShape(
                            topStart = 4.dp,
                            topEnd = 4.dp,
                            bottomStart = 16.dp,
                            bottomEnd = 16.dp
                        ),
                        icon = { tint -> VectorIcon(Icons.Filled.RemoveCircle, tint) },
                    )
                }

                if (hasKeyboard) {
                    KeyboardTile(
                        keyboardPalette = keyboardPalette,
                        pressedKeys = pressedKeys,
                        onClick = { onButtonSelected(111, keyboardName) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(end = 4.dp, top = 4.dp),
                    )
                }
            }

            // Right Bottom Column: Settings
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                TogglesContainer(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    hasKeyboard = hasKeyboard,
                    settingsOnRight = true,
                    devicePalette = devicePalette,
                    keyboardPalette = keyboardPalette,
                    onDevicePaletteChange = onDevicePaletteChange,
                    onKeyboardPaletteChange = onKeyboardPaletteChange,
                )
            }
        }
    }
}

// ── Shared tiles ─────────────────────────────────────────────────────────

/** Icon + label in a row, used by every full-width button tile. */
@Composable
private fun ButtonTile(
    keyCode: Int,
    label: String,
    pressedKeys: Set<Int>,
    onClick: () -> Unit,
    modifier: Modifier,
    shape: RoundedCornerShape,
    icon: @Composable (Color) -> Unit,
) {
    val pressed = pressedKeys.contains(keyCode)
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = shape,
        color = if (pressed) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.primaryContainer,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
        ) {
            Box(
                modifier = Modifier.weight(0.333f),
                contentAlignment = Alignment.Center,
            ) {
                icon(contentColor(pressed))
            }
            Box(
                modifier = Modifier.weight(0.667f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    fontFamily = QuicksandTitleVariable,
                    color = contentColor(pressed),
                )
            }
        }
    }
}

/** Icon above the label, used by the narrow Camera / Focus tiles. */
@Composable
private fun StackedButtonTile(
    keyCode: Int,
    label: String,
    pressedKeys: Set<Int>,
    onClick: () -> Unit,
    modifier: Modifier,
    shape: RoundedCornerShape,
    icon: @Composable (Color) -> Unit,
) {
    val pressed = pressedKeys.contains(keyCode)
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = shape,
        color = if (pressed) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
        ) {
            icon(contentColor(pressed))
            Spacer(modifier = Modifier.height(4.dp))
            AutoHyphenatedButtonText(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = QuicksandTitleVariable
                ),
                color = contentColor(pressed),
            )
        }
    }
}

/** The keyboard tile, painted with the keyboard palette instead of the device palette. */
@Composable
private fun KeyboardTile(
    keyboardPalette: Palette,
    pressedKeys: Set<Int>,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    PaletteTheme(palette = keyboardPalette) {
        ButtonTile(
            keyCode = 111,
            label = stringResource(R.string.keyboard),
            pressedKeys = pressedKeys,
            onClick = onClick,
            modifier = modifier,
            shape = RoundedCornerShape(16.dp),
            icon = { tint -> VectorIcon(Icons.Rounded.Keyboard, tint) },
        )
    }
}

@Composable
private fun contentColor(pressed: Boolean): Color =
    if (pressed) MaterialTheme.colorScheme.onPrimary
    else MaterialTheme.colorScheme.onPrimaryContainer

@Composable
private fun VectorIcon(imageVector: ImageVector, tint: Color) {
    Icon(
        imageVector = imageVector,
        contentDescription = null,
        tint = tint,
    )
}

@Composable
private fun StarsIcon(tint: Color) {
    Icon(
        painter = painterResource(id = R.drawable.stars),
        contentDescription = null,
        tint = tint,
    )
}

@Composable
private fun AutoHyphenatedButtonText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val textMeasurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val maxWidthPx = with(density) { maxWidth.toPx() }

        val singleLineWidth = remember(text, style, maxWidthPx) {
            textMeasurer.measure(
                text = text,
                style = style,
                maxLines = 1,
            ).size.width
        }

        val displayText = if (singleLineWidth <= maxWidthPx) {
            text
        } else {
            when (text) {
                "Kamerataste" -> "Kamera-\ntaste"
                "Fokustaste" -> "Fokus-\ntaste"
                else -> text
            }
        }

        Text(
            text = displayText,
            style = style,
            textAlign = TextAlign.Center,
            color = color,
        )
    }
}

@Composable
private fun rememberHasKeyboard(): Boolean {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current

    var hasKeyboard by remember {
        mutableStateOf(
            (configuration.keyboard != Configuration.KEYBOARD_NOKEYS) ||
            hasPhysicalKeyboardConnected(context)
        )
    }

    DisposableEffect(context, configuration) {
        val inputManager = context.getSystemService(Context.INPUT_SERVICE) as? InputManager
        val listener = object : InputManager.InputDeviceListener {
            private fun update() {
                val configHasKeyboard = configuration.keyboard != Configuration.KEYBOARD_NOKEYS
                val inputManagerHasKeyboard = inputManager?.let { im ->
                    im.inputDeviceIds.any { id ->
                        val device = im.getInputDevice(id)
                        ((device != null) && (!device.isVirtual) && ((device.sources and InputDevice.SOURCE_KEYBOARD) != 0))
                    }
                } == true
                hasKeyboard = configHasKeyboard || inputManagerHasKeyboard
            }

            override fun onInputDeviceAdded(deviceId: Int) = update()
            override fun onInputDeviceRemoved(deviceId: Int) = update()
            override fun onInputDeviceChanged(deviceId: Int) = update()
        }

        try {
            inputManager?.registerInputDeviceListener(listener, null)
            val configHasKeyboard = configuration.keyboard != Configuration.KEYBOARD_NOKEYS
            val inputManagerHasKeyboard = inputManager?.let { im ->
                im.inputDeviceIds.any { id ->
                    val device = im.getInputDevice(id)
                    ((device != null) && (!device.isVirtual) && ((device.sources and InputDevice.SOURCE_KEYBOARD) != 0))
                }
            } == true
            hasKeyboard = configHasKeyboard || inputManagerHasKeyboard
        } catch (_: Exception) {}

        onDispose {
            try {
                inputManager?.unregisterInputDeviceListener(listener)
            } catch (_: Exception) {}
        }
    }

    return hasKeyboard
}

private fun hasPhysicalKeyboardConnected(context: Context): Boolean {
    return try {
        val inputManager = context.getSystemService(Context.INPUT_SERVICE) as? InputManager
        inputManager?.inputDeviceIds?.any { id ->
            val device = inputManager.getInputDevice(id)
            ((device != null) && (!device.isVirtual) && ((device.sources and InputDevice.SOURCE_KEYBOARD) != 0))
        } == true
    } catch (_: Exception) {
        false
    }
}
