package com.xenonware.mindcontrol

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import androidx.core.content.edit

enum class ConditionType(val storageKey: String) {
    MEDIA_PLAYING("MEDIA_PLAYING"),
    HEADPHONES_CONNECTED("HEADPHONES_CONNECTED"),
    DARK_MODE("DARK_MODE"),
    LOCATION_ENABLED("LOCATION_ENABLED"),
    DND_ENABLED("DND_ENABLED"),
    WIFI_ENABLED("WIFI_ENABLED"),
    BLUETOOTH_ENABLED("BLUETOOTH_ENABLED"),
    CHARGING("CHARGING"),
    BATTERY_SAVER("BATTERY_SAVER"),
    SILENT_MODE("SILENT_MODE"),
    LOW_BATTERY("LOW_BATTERY"),
    MOBILE_DATA_ENABLED("MOBILE_DATA_ENABLED"),
    NFC_ENABLED("NFC_ENABLED"),
    PORTRAIT("PORTRAIT"),
    MEDIA_APP_FOREGROUND("MEDIA_APP_FOREGROUND"),
    CAPS_LOCK("CAPS_LOCK"),
    FLASHLIGHT_ON("FLASHLIGHT_ON"),
    CAMERA_IN_USE("CAMERA_IN_USE"),
    GAMEPAD_ACTIVE("GAMEPAD_ACTIVE"),
    AUTO_ROTATE_ON("AUTO_ROTATE_ON"),
    AUTO_BRIGHTNESS_ON("AUTO_BRIGHTNESS_ON"),
    MIC_MUTED("MIC_MUTED");

    companion object {
        fun fromKey(key: String?): ConditionType? =
            entries.firstOrNull { it.storageKey == key }
    }
}

object Conditions {
    private const val KEY_CONDITION_PREFIX = "condition_"
    val isAvailable: Boolean
        get() = SettingsManager.isFeatureDropAtLeast(3)

    private fun keyOf(keyCode: Int, state: String): String =
        KEY_CONDITION_PREFIX + keyCode + "_" + state

    fun getCondition(context: Context, keyCode: Int, state: String): ConditionType? {
        if (!isAvailable) return null
        val storedId = SettingsManager.prefs(context).getString(keyOf(keyCode, state), null)
        return ConditionType.fromKey(storedId)
    }

    fun setCondition(context: Context, keyCode: Int, state: String, type: ConditionType?) {
        SettingsManager.prefs(context).edit {
            if (type == null) remove(keyOf(keyCode, state))
            else putString(keyOf(keyCode, state), type.storageKey)
        }
    }
}

class ConditionEvaluator(context: Context) {

    private val appContext = context.applicationContext ?: context
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val handler = Handler(Looper.getMainLooper())

    @Volatile
    private var headphonesConnected: Boolean = computeHeadphonesConnected()
    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            headphonesConnected = computeHeadphonesConnected()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            headphonesConnected = computeHeadphonesConnected()
        }
    }

    fun register() {
        headphonesConnected = computeHeadphonesConnected()
        audioManager.registerAudioDeviceCallback(audioDeviceCallback, handler)
    }

    fun unregister() {
        try {
            audioManager.unregisterAudioDeviceCallback(audioDeviceCallback)
        } catch (_: Exception) {
        }
    }

    fun evaluate(type: ConditionType): Boolean = when (type) {
        ConditionType.MEDIA_PLAYING -> isMediaPlaying()
        ConditionType.HEADPHONES_CONNECTED -> headphonesConnected
        ConditionType.DARK_MODE -> isDarkMode()
        ConditionType.LOCATION_ENABLED -> isLocationEnabled()
        ConditionType.DND_ENABLED -> isDndEnabled()
        ConditionType.WIFI_ENABLED -> isWifiEnabled()
        ConditionType.BLUETOOTH_ENABLED -> isBluetoothEnabled()
        ConditionType.CHARGING -> isCharging()
        ConditionType.BATTERY_SAVER -> isBatterySaverEnabled()
        ConditionType.SILENT_MODE -> isSilentMode()
        ConditionType.LOW_BATTERY -> isLowBattery()
        ConditionType.MOBILE_DATA_ENABLED -> isMobileDataEnabled()
        ConditionType.NFC_ENABLED -> isNfcEnabled()
        ConditionType.PORTRAIT -> isPortrait()
        ConditionType.MEDIA_APP_FOREGROUND -> isMediaAppForeground()
        ConditionType.CAPS_LOCK -> isCapsLock()
        ConditionType.FLASHLIGHT_ON -> ButtonState.torchOn.value
        ConditionType.CAMERA_IN_USE -> ButtonState.cameraInUse.value
        ConditionType.GAMEPAD_ACTIVE -> ButtonState.gamepadActive.value
        ConditionType.AUTO_ROTATE_ON -> isAutoRotateEnabled()
        ConditionType.AUTO_BRIGHTNESS_ON -> isAutoBrightnessEnabled()
        ConditionType.MIC_MUTED -> isMicMuted()
    }

    // ── Media ────────────────────────────────────────────────────────────

    private fun isMediaPlaying(): Boolean {
        return hasActiveMediaSession() || runCatching { audioManager.isMusicActive }.getOrDefault(defaultValue = false)
    }
    private fun hasActiveMediaSession(): Boolean = runCatching {
        val msm = appContext.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        val sessions = msm.getActiveSessions(
            ComponentName(appContext, NotificationListener::class.java)
        )
        sessions.any { session ->
            val state = session.playbackState
            val metadata = session.metadata
            // Playing or merely paused — the player is still there and still the user's media.
            val stateIsLive = state != null &&
                state.state != PlaybackState.STATE_NONE &&
                state.state != PlaybackState.STATE_ERROR
            val hasContent = metadata != null &&
                (metadata.getDescription().title != null ||
                    metadata.getString(MediaMetadata.METADATA_KEY_TITLE) != null ||
                    metadata.getString(MediaMetadata.METADATA_KEY_ARTIST) != null)
            stateIsLive || hasContent
        }
    }.getOrDefault(defaultValue = false)

    private fun isMediaAppForeground(): Boolean = runCatching {
        val info = NotificationListener.activeMediaInfoFlow.value ?: return false
        val current = ButtonState.foregroundPackage.value ?: return false
        current == info.packageName
    }.getOrDefault(defaultValue = false)

    // ── Headphones ───────────────────────────────────────────────────────

    private fun computeHeadphonesConnected(): Boolean = runCatching {
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        devices.any { device ->
            when (device.type) {
                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                AudioDeviceInfo.TYPE_BLE_HEADSET,
                AudioDeviceInfo.TYPE_BLE_SPEAKER,
                AudioDeviceInfo.TYPE_USB_HEADSET,
                -> true
                else -> false
            }
        }
    }.getOrDefault(defaultValue = false)

    // ── System state ─────────────────────────────────────────────────────

    private fun isDarkMode(): Boolean {
        val mode = appContext.resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK
        return mode == android.content.res.Configuration.UI_MODE_NIGHT_YES
    }

    private fun isLocationEnabled(): Boolean = runCatching {
        val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as android.location.LocationManager
        lm.isLocationEnabled
    }.getOrDefault(defaultValue = false)

    private fun isDndEnabled(): Boolean = runCatching {
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        nm.isNotificationPolicyAccessGranted &&
            nm.currentInterruptionFilter != android.app.NotificationManager.INTERRUPTION_FILTER_ALL
    }.getOrDefault(defaultValue = false)

    private fun isWifiEnabled(): Boolean = runCatching {
        val wm = appContext.getSystemService(Context.WIFI_SERVICE) as android.net.wifi.WifiManager
        wm.isWifiEnabled
    }.getOrDefault(defaultValue = false)

    private fun isBluetoothEnabled(): Boolean = runCatching {
        val bm = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as android.bluetooth.BluetoothManager
        bm.adapter?.isEnabled == true
    }.getOrDefault(defaultValue = false)

    private fun isCharging(): Boolean = runCatching {
        val intent = appContext.registerReceiver(null, batteryIntentFilter())
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
    }.getOrDefault(defaultValue = false)

    private fun isBatterySaverEnabled(): Boolean = runCatching {
        val pm = appContext.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
        pm.isPowerSaveMode
    }.getOrDefault(defaultValue = false)

    private fun isSilentMode(): Boolean = runCatching {
        audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL
    }.getOrDefault(defaultValue = false)

    private fun isLowBattery(): Boolean = runCatching {
        val intent = appContext.registerReceiver(null, batteryIntentFilter())
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        if (level < 0 || scale <= 0) return false
        level * 100 / scale <= 20
    }.getOrDefault(defaultValue = false)

    private fun isMobileDataEnabled(): Boolean = runCatching {
        android.provider.Settings.Global.getInt(
            appContext.contentResolver,
            "mobile_data",
            0
        ) == 1
    }.getOrDefault(defaultValue = false)

    private fun isNfcEnabled(): Boolean = runCatching {
        android.provider.Settings.Global.getInt(
            appContext.contentResolver,
            "nfc_on",
            0
        ) == 1
    }.getOrDefault(defaultValue = false)

    private fun isPortrait(): Boolean {
        val rotation = runCatching {
            val wm = appContext.getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager
            wm.defaultDisplay.rotation
        }.getOrDefault(defaultValue = android.view.Surface.ROTATION_0)
        return rotation == android.view.Surface.ROTATION_0 ||
            rotation == android.view.Surface.ROTATION_180
    }

    private fun isAutoRotateEnabled(): Boolean = runCatching {
        android.provider.Settings.System.getInt(
            appContext.contentResolver,
            android.provider.Settings.System.ACCELEROMETER_ROTATION,
            0
        ) == 1
    }.getOrDefault(defaultValue = false)

    private fun isAutoBrightnessEnabled(): Boolean = runCatching {
        android.provider.Settings.System.getInt(
            appContext.contentResolver,
            android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE,
            android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
        ) == android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
    }.getOrDefault(defaultValue = false)

    private fun isMicMuted(): Boolean = runCatching {
        audioManager.isMicrophoneMute
    }.getOrDefault(defaultValue = false)

    private fun isCapsLock(): Boolean = runCatching {
        android.view.KeyEvent.metaStateHasModifiers(
            ButtonState.metaState.value,
            android.view.KeyEvent.META_CAPS_LOCK_ON
        )
    }.getOrDefault(defaultValue = false)

    private fun batteryIntentFilter() = android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED)
}
