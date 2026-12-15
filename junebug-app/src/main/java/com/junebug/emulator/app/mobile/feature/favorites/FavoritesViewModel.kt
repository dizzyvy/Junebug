package com.junebug.emulator.app.mobile.feature.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import com.junebug.emulator.common.paging.buildFlowPaging
import com.junebug.emulator.lib.library.db.JunebugDatabase
import com.junebug.emulator.lib.library.db.entity.Game
import kotlinx.coroutines.flow.Flow

class FavoritesViewModel(junebugDb: JunebugDatabase) : ViewModel() {
    class Factory(val junebugDb: JunebugDatabase) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FavoritesViewModel(junebugDb) as T
        }
    }

    val favorites: Flow<PagingData<Game>> =
        buildFlowPaging(20, viewModelScope) { junebugDb.gameDao().selectFavorites() }
}
