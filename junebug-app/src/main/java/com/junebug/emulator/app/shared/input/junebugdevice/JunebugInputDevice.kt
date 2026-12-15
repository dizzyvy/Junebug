package com.junebug.emulator.app.shared.input.junebugdevice

import android.content.Context
import android.view.InputDevice
import com.junebug.emulator.app.shared.input.InputKey
import com.junebug.emulator.app.shared.input.RetroKey
import com.junebug.emulator.app.shared.settings.GameShortcutType

interface JunebugInputDevice {
    fun getCustomizableKeys(): List<RetroKey>

    fun getDefaultBindings(): Map<InputKey, RetroKey>

    fun isSupported(): Boolean

    fun isEnabledByDefault(appContext: Context): Boolean

    fun getSupportedShortcuts(): List<GameShortcutType>
}

fun InputDevice?.getJunebugInputDevice(): JunebugInputDevice {
    return when {
        this == null -> JunebugInputDeviceUnknown
        (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD -> JunebugInputDeviceGamePad(this)
        (sources and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD -> JunebugInputDeviceKeyboard(this)
        else -> JunebugInputDeviceUnknown
    }
}
