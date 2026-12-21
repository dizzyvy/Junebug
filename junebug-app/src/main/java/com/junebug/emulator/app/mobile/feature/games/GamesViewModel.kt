package com.junebug.emulator.app.mobile.feature.games

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import com.junebug.emulator.common.paging.buildFlowPaging
import com.junebug.emulator.lib.library.MetaSystemID
import com.junebug.emulator.lib.library.db.JunebugDatabase
import com.junebug.emulator.lib.library.db.entity.Game
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest

class GamesViewModel(
    private val junebugDb: JunebugDatabase,
    initialMetaSystem: MetaSystemID,
) : ViewModel() {
    class Factory(
        private val junebugDb: JunebugDatabase,
        private val initialMetaSystem: MetaSystemID,
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GamesViewModel(junebugDb, initialMetaSystem) as T
        }
    }

    private val metaSystemId = MutableStateFlow(initialMetaSystem)

    enum class SortOrder { TITLE, RECENTLY_PLAYED }
    enum class GameFilter { ALL, FAVORITES, MISSING_ARTWORK }
    enum class ViewMode { LIST, GRID }

    val sortOrder = MutableStateFlow(SortOrder.TITLE)
    val gameFilter = MutableStateFlow(GameFilter.ALL)
    val viewMode = MutableStateFlow(ViewMode.LIST)

    @OptIn(ExperimentalCoroutinesApi::class)
    val games: Flow<PagingData<Game>> =
        combine(metaSystemId, sortOrder, gameFilter) { metaSystem, sort, filter ->
            Triple(metaSystem.systemIDs.map { it.dbname }, sort, filter)
        }.flatMapLatest { (systemIds, sort, filter) ->
            if (systemIds.isEmpty()) return@flatMapLatest emptyFlow()
            buildFlowPaging(20, viewModelScope) {
                junebugDb.gameDao().selectBySystemsOrganized(
                    systemIds = systemIds,
                    favoritesOnly = filter == GameFilter.FAVORITES,
                    missingArtworkOnly = filter == GameFilter.MISSING_ARTWORK,
                    recentFirst = sort == SortOrder.RECENTLY_PLAYED,
                )
            }
        }
}
