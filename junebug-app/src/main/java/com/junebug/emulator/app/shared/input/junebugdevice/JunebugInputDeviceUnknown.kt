package com.junebug.emulator.app.shared.input.junebugdevice

import android.content.Context
import com.junebug.emulator.app.shared.input.InputKey
import com.junebug.emulator.app.shared.input.RetroKey
import com.junebug.emulator.app.shared.settings.GameShortcutType

object JunebugInputDeviceUnknown : JunebugInputDevice {
    override fun getDefaultBindings(): Map<InputKey, RetroKey> = emptyMap()

    override fun isSupported(): Boolean = false

    override fun isEnabledByDefault(appContext: Context): Boolean = false

    override fun getSupportedShortcuts(): List<GameShortcutType> = emptyList()

    override fun getCustomizableKeys(): List<RetroKey> = emptyList()
}
