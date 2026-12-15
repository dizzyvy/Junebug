package com.junebug.emulator.lib.core.assetsmanager

import android.content.SharedPreferences
import com.junebug.emulator.lib.core.CoreUpdater
import com.junebug.emulator.lib.library.CoreID
import com.junebug.emulator.lib.storage.DirectoriesManager

class NoAssetsManager : CoreID.AssetsManager {
    override suspend fun clearAssets(directoriesManager: DirectoriesManager) {}

    override suspend fun retrieveAssetsIfNeeded(
        coreUpdaterApi: CoreUpdater.CoreManagerApi,
        directoriesManager: DirectoriesManager,
        sharedPreferences: SharedPreferences,
    ) {
    }
}
