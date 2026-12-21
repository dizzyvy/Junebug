package com.junebug.emulator.app.mobile.feature.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import android.content.Context
import com.junebug.emulator.common.paging.buildFlowPaging
import com.junebug.emulator.lib.library.db.JunebugDatabase
import com.junebug.emulator.lib.library.db.entity.Game
import com.junebug.emulator.lib.preferences.SharedPreferencesHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FavoritesViewModel(junebugDb: JunebugDatabase, context: Context) : ViewModel() {
    enum class ViewMode { LIST, GRID }

    class Factory(val junebugDb: JunebugDatabase, val context: Context) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FavoritesViewModel(junebugDb, context) as T
        }
    }

    private val preferences = SharedPreferencesHelper.getSharedPreferences(context)
    val viewMode = MutableStateFlow(
        runCatching { ViewMode.valueOf(preferences.getString(PREF_VIEW_MODE, null) ?: "GRID") }
            .getOrDefault(ViewMode.GRID),
    )

    fun setViewMode(mode: ViewMode) {
        viewMode.value = mode
        preferences.edit().putString(PREF_VIEW_MODE, mode.name).apply()
    }

    val favorites: Flow<PagingData<Game>> =
        buildFlowPaging(20, viewModelScope) { junebugDb.gameDao().selectFavorites() }

    private companion object {
        const val PREF_VIEW_MODE = "favorites_games_view_mode"
    }
}
