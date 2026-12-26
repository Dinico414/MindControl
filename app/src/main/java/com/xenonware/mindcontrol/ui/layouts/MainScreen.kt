package com.xenonware.mindcontrol.ui.layouts

import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.xenonware.mindcontrol.ButtonState
import com.xenonware.mindcontrol.PermissionStatus
import com.xenonware.mindcontrol.SettingsManager
import com.xenonware.mindcontrol.ShellManager
import com.xenonware.mindcontrol.ui.res.DeviceGenPickerDialog
import com.xenonware.mindcontrol.ui.theme.BlueTheme
import com.xenonware.mindcontrol.ui.theme.GreenTheme
import com.xenonware.mindcontrol.ui.theme.Palette
import com.xenonware.mindcontrol.ui.theme.PaletteTheme
import com.xenonware.mindcontrol.ui.theme.RedTheme
import com.xenonware.mindcontrol.ui.theme.YellowTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

val PairSaver = listSaver<Pair<Int, String>?, Any>(
    save = { if (it == null) emptyList() else listOf(it.first, it.second) },
    restore = { if (it.isEmpty()) null else (it[0] as Int) to (it[1] as String) }
)

@Composable
fun MindControlMainScreen(
    modifier: Modifier = Modifier,
    devicePalette: Palette,
    keyboardPalette: Palette,
    onDevicePaletteChange: (Palette) -> Unit,
    onKeyboardPaletteChange: (Palette) -> Unit,
) {
    val context = LocalContext.current
    val safePadding = WindowInsets.safeDrawing.asPaddingValues()
    var selectedButton by rememberSaveable(stateSaver = PairSaver) { mutableStateOf(null) }
    var showKeyboard by rememberSaveable { mutableStateOf(false) }
    var configFromKeyboard by rememberSaveable { mutableStateOf(false) }
    // Gamepad mode is remembered while the app runs, so returning from a picker keeps it.
    // It is deliberately not persisted: a fresh start goes back to keyboard mode.
    var gamepadMode by remember { mutableStateOf(false) }
    // Active controller profile, mirrored from shared state so a switch made by the service (from
    // a profile-switch key press) is reflected in the header without leaving the screen.
    val gamepadProfile by ButtonState.gamepadProfile.collectAsState()
    // Seed shared state from storage so the first frame already shows the stored profile.
    LaunchedEffect(Unit) {
        ButtonState.setGamepadProfile(SettingsManager.getActiveGamepadProfile(context))
    }
    // Whether the "which apps get the gamepad keyboard" screen is open.
    var showAppPicker by rememberSaveable { mutableStateOf(false) }
    // Which keyboard key is having a controller action assigned, when that picker is open.
    var gamepadPickerKey by rememberSaveable(stateSaver = PairSaver) { mutableStateOf(null) }
    var actionSelectionConfig by rememberSaveable(stateSaver = ActionConfigSaver) { mutableStateOf(null) }
    var isScreenOff by rememberSaveable { mutableStateOf(false) }
    // The generation is what decides which hardware buttons the grid shows, so it is read on
    // every launch and can only be changed through the picker dialog.
    var deviceGen by rememberSaveable { mutableStateOf(SettingsManager.getDeviceGen(context)) }
    // Shown on every launch until the user ticks "Never show again" on the picker.
    var showGenPicker by rememberSaveable {
        mutableStateOf(SettingsManager.shouldShowDeviceGenPrompt(context))
    }

    val rootStatus by ShellManager.rootStatus.collectAsState()
    val shizukuStatus by ShellManager.shizukuStatus.collectAsState()
    val shellPermission =
        rootStatus == PermissionStatus.GRANTED || shizukuStatus == PermissionStatus.GRANTED

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        ShellManager.init(context) // idempotent; can also live in MainActivity.onCreate
        if (context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
        while (true) {
            // Cheap status refresh off the main thread; never triggers a root prompt
            withContext(Dispatchers.IO) { ShellManager.refresh() }
            delay(2000.milliseconds)
        }
    }

    val state = when {
        actionSelectionConfig != null -> "action_selection"
        gamepadPickerKey != null -> "gamepad_picker"
        selectedButton != null -> "config"
        showAppPicker -> "app_picker"
        showKeyboard -> "keyboard"
        else -> "grid"
    }

    val view = LocalView.current
    val isDark = isSystemInDarkTheme()

    SideEffect {
        val window = (context as ComponentActivity).window
        val insetsController = WindowCompat.getInsetsController(window, view)

        if (state == "grid" || state == "keyboard") {
            insetsController.isAppearanceLightStatusBars = false
            insetsController.isAppearanceLightNavigationBars = false
        } else {
            insetsController.isAppearanceLightStatusBars = !isDark
            insetsController.isAppearanceLightNavigationBars = !isDark
        }
    }

    PredictiveBackHandler(enabled = state != "grid") { progress ->
        try {
            progress.collect { }
            when (state) {
                "action_selection" -> actionSelectionConfig = null
                "app_picker" -> showAppPicker = false
                "gamepad_picker" -> gamepadPickerKey = null
                "config" -> {
                    val cameFromKeyboard = configFromKeyboard
                    selectedButton = null
                    isScreenOff = false
                    configFromKeyboard = false
                    if (!cameFromKeyboard) showKeyboard = false
                }
                "keyboard" -> showKeyboard = false
            }
        } catch (_: Exception) {
            // Cancelled
        }
    }

    AnimatedContent(
        targetState = state, transitionSpec = {
            when {
                // Keyboard transitions (Vertical)
                targetState == "keyboard" && initialState == "grid" -> {
                    slideInVertically { it } + fadeIn() togetherWith slideOutVertically { -it / 3 } + fadeOut()
                }
                initialState == "keyboard" && targetState == "grid" -> {
                    slideInVertically { -it / 3 } + fadeIn() togetherWith slideOutVertically { it } + fadeOut()
                }

                // Forward: Grid -> Config, Config -> ActionSelection, Keyboard -> Config
                (targetState == "config" && (initialState == "grid" || initialState == "keyboard")) ||
                        (targetState == "action_selection" && initialState == "config") -> {
                    slideInHorizontally { it } + fadeIn() togetherWith slideOutHorizontally { -it / 3 } + fadeOut()
                }

                // Backward: ActionSelection -> Config, Config -> Grid, Config -> Keyboard
                (initialState == "action_selection" && targetState == "config") ||
                        (initialState == "config" && (targetState == "grid" || targetState == "keyboard")) -> {
                    slideInHorizontally { -it / 3 } + fadeIn() togetherWith slideOutHorizontally { it } + fadeOut()
                }

                else -> fadeIn() togetherWith fadeOut()
            }
        }, label = "ScreenTransition"
    ) { s ->
        when (s) {
            "action_selection" -> {
                val config = actionSelectionConfig
                if (config != null) {
                    val themeWrapper: @Composable (@Composable () -> Unit) -> Unit = when {
                        configFromKeyboard || config.keyCode == 111 -> { content -> PaletteTheme(palette = keyboardPalette) { content() } }
                        config.keyCode == 131 -> { content -> RedTheme { content() } }
                        config.keyCode == 133 || config.keyCode == 132 -> { content -> YellowTheme { content() } }
                        config.keyCode == 24 || config.keyCode == 25 -> { content -> GreenTheme { content() } }
                        config.keyCode == 27 || config.keyCode == 134 -> { content -> BlueTheme { content() } }
                        else -> { content -> content() }
                    }
                    themeWrapper {
                        ActionSelectionScreen(
                            config = config,
                            onBack = { actionSelectionConfig = null },
                            onActionSelected = { _ ->
                                actionSelectionConfig = null
                            },
                            modifier = modifier
                        )
                    }
                }
            }

            // No safePadding here: the screen owns its insets, like the other full screens.
            "keyboard" -> PaletteTheme(palette = keyboardPalette) {
                CustomKeyboardScreen(
                    modifier = modifier,
                    devicePalette = devicePalette,
                    shellReady = shellPermission,
                    gamepadMode = gamepadMode,
                    onGamepadModeChange = { gamepadMode = it },
                    gamepadProfile = gamepadProfile,
                    onGamepadProfileChange = {
                        SettingsManager.setActiveGamepadProfile(context, it)
                        ButtonState.setGamepadProfile(it)
                    },
                    onOpenAppPicker = { showAppPicker = true },
                    onBack = { showKeyboard = false },
                    onKeySelected = { code, name ->
                        if (gamepadMode) {
                            // Gamepad mode has its own picker: one key, exactly one action.
                            gamepadPickerKey = code to name
                        } else {
                            configFromKeyboard = true
                            selectedButton = code to name
                        }
                    })
            }

            // A sibling of the keyboard, so it is full screen on its own.
            "app_picker" -> GamepadAppPickerScreen(
                modifier = modifier,
                onBack = { showAppPicker = false }
            )

            "gamepad_picker" -> {
                val button = gamepadPickerKey
                if (button != null) {
                    GamepadButtonPickerScreen(
                        keyCode = button.first,
                        name = button.second,
                        modifier = modifier,
                        onBack = { gamepadPickerKey = null }
                    )
                } else {
                    Box(modifier.fillMaxSize())
                }
            }

            "config" -> {
                val button = selectedButton
                if (button != null) {
                    ButtonConfigScreen(
                        keyCode = button.first,
                        name = button.second,
                        modifier = modifier,
                        keyboardPalette = keyboardPalette,
                        isFromKeyboard = configFromKeyboard,
                        isScreenOff = isScreenOff,
                        shellPermission = shellPermission,
                        onScreenOffChange = { isScreenOff = it },
                        onBack = {
                            val cameFromKeyboard = configFromKeyboard
                            selectedButton = null
                            isScreenOff = false
                            configFromKeyboard = false
                            if (!cameFromKeyboard) showKeyboard = false
                        },
                        onSelectAction = { keyCode, stateStr, type ->
                            actionSelectionConfig = ActionConfig(keyCode, stateStr, type)
                        }
                    )
                } else {
                    Box(modifier.fillMaxSize())
                }
            }

            else -> GridScreen(
                modifier = modifier.padding(safePadding),
                devicePalette = devicePalette,
                keyboardPalette = keyboardPalette,
                onDevicePaletteChange = onDevicePaletteChange,
                onKeyboardPaletteChange = onKeyboardPaletteChange,
                deviceGen = deviceGen,
                onButtonSelected = { code, name ->
                    if (code == 111) showKeyboard = true
                    else selectedButton = code to name
                })
        }
    }

    // Sits above the grid so it can be dismissed without leaving the screen.
    if (showGenPicker) {
        DeviceGenPickerDialog(
            initialGen = deviceGen,
            onDismissRequest = { showGenPicker = false },
            onGenSelected = { gen, neverShowAgain ->
                deviceGen = gen
                SettingsManager.setDeviceGen(context, gen)
                if (neverShowAgain) SettingsManager.setShowDeviceGenPrompt(context, false)
                showGenPicker = false
            }
        )
    }
}