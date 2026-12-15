package com.junebug.emulator.app.tv.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import com.junebug.emulator.common.paging.buildFlowPaging
import com.junebug.emulator.lib.library.db.JunebugDatabase
import com.junebug.emulator.lib.library.db.entity.Game
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest

class TVSearchViewModel(private val junebugDb: JunebugDatabase) : ViewModel() {
    class Factory(val junebugDb: JunebugDatabase) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TVSearchViewModel(junebugDb) as T
        }
    }

    val queryString = MutableStateFlow("")

    @OptIn(ExperimentalCoroutinesApi::class)
    val searchResults: Flow<PagingData<Game>> =
        queryString
            .flatMapLatest {
                buildFlowPaging(20, viewModelScope) { junebugDb.gameSearchDao().search(it) }
            }
}
