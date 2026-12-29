package com.xenonware.mindcontrol

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object ButtonState {
    private val _pressedKeys = MutableStateFlow<Set<Int>>(emptySet())
    val pressedKeys: StateFlow<Set<Int>> = _pressedKeys.asStateFlow()

    fun setKeyPressed(keyCode: Int, isPressed: Boolean) {
        _pressedKeys.value = if (isPressed) {
            _pressedKeys.value + keyCode
        } else {
            _pressedKeys.value - keyCode
        }
    }

    private val _gamepadProfile = MutableStateFlow(1)
    val gamepadProfile: StateFlow<Int> = _gamepadProfile.asStateFlow()

    fun setGamepadProfile(profile: Int) {
        _gamepadProfile.value = profile
    }

    private val _foregroundPackage = MutableStateFlow<String?>(null)
    val foregroundPackage: StateFlow<String?> = _foregroundPackage.asStateFlow()

    fun setForegroundPackage(pkg: String?) {
        _foregroundPackage.value = pkg
    }
    private val _metaState = MutableStateFlow(0)
    val metaState: StateFlow<Int> = _metaState.asStateFlow()

    fun setMetaState(meta: Int) {
        _metaState.value = meta
    }
    private val _torchOn = MutableStateFlow(false)
    val torchOn: StateFlow<Boolean> = _torchOn.asStateFlow()

    fun setTorchOn(on: Boolean) {
        _torchOn.value = on
    }
    private val _cameraInUse = MutableStateFlow(false)
    val cameraInUse: StateFlow<Boolean> = _cameraInUse.asStateFlow()

    fun setCameraInUse(inUse: Boolean) {
        _cameraInUse.value = inUse
    }
    private val _gamepadActive = MutableStateFlow(false)
    val gamepadActive: StateFlow<Boolean> = _gamepadActive.asStateFlow()

    fun setGamepadActive(active: Boolean) {
        _gamepadActive.value = active
    }
}
