package com.junebug.emulator.lib.saves.migrators

import com.junebug.emulator.lib.library.CoreID
import com.junebug.emulator.lib.library.SystemCoreConfig
import com.junebug.emulator.lib.library.db.entity.Game
import com.junebug.emulator.lib.storage.DirectoriesManager

interface SavesMigrator {
    fun loadPreviousSaveForGame(
        game: Game,
        directoriesManager: DirectoriesManager,
    ): ByteArray?
}

fun SystemCoreConfig.getSavesMigrator(): SavesMigrator? {
    return when (this.coreID) {
        CoreID.MELONDS -> MelonDsSavesMigrator
        else -> null
    }
}
