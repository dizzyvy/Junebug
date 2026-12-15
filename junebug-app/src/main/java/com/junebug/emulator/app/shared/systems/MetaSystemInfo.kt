package com.junebug.emulator.app.shared.systems

import android.content.Context
import com.junebug.emulator.lib.library.MetaSystemID

data class MetaSystemInfo(val metaSystem: MetaSystemID, val count: Int) {
    fun getName(context: Context) = context.resources.getString(metaSystem.titleResId)
}
