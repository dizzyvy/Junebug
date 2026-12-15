package com.junebug.emulator.app.mobile.feature.systems

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.junebug.emulator.app.shared.systems.MetaSystemInfo
import com.junebug.emulator.lib.library.GameSystem
import com.junebug.emulator.lib.library.db.JunebugDatabase
import com.junebug.emulator.lib.library.metaSystemID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MetaSystemsViewModel(junebugDb: JunebugDatabase, appContext: Context) : ViewModel() {
    class Factory(
        val junebugDb: JunebugDatabase,
        val appContext: Context,
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MetaSystemsViewModel(junebugDb, appContext) as T
        }
    }

    val availableMetaSystems: Flow<List<MetaSystemInfo>> =
        junebugDb.gameDao()
            .selectSystemsWithCount()
            .map { systemCounts ->
                systemCounts.asSequence()
                    .filter { (_, count) -> count > 0 }
                    .map { (systemId, count) -> GameSystem.findById(systemId).metaSystemID() to count }
                    .groupBy { (metaSystemId, _) -> metaSystemId }
                    .map { (metaSystemId, counts) -> MetaSystemInfo(metaSystemId, counts.sumBy { it.second }) }
                    .sortedBy { it.getName(appContext) }
                    .toList()
            }
}
