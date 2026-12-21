package com.junebug.emulator.app.mobile.feature.games

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.junebug.emulator.lib.bios.BiosManager
import com.junebug.emulator.lib.core.CoresSelection
import com.junebug.emulator.lib.library.GameSystem
import com.junebug.emulator.lib.library.db.JunebugDatabase
import com.junebug.emulator.lib.library.db.entity.Game
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class GameInfoViewModel(
    private val database: JunebugDatabase,
    private val coresSelection: CoresSelection,
    private val biosManager: BiosManager,
) : ViewModel() {
    data class Details(
        val game: Game,
        val coreName: String,
        val supportedFormats: List<String>,
        val missingBiosFiles: List<String>,
    )

    sealed interface State {
        object Loading : State
        data class Loaded(val details: Details) : State
        object Missing : State
        object Failed : State
    }

    class Factory(
        private val database: JunebugDatabase,
        private val coresSelection: CoresSelection,
        private val biosManager: BiosManager,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            GameInfoViewModel(database, coresSelection, biosManager) as T
    }

    private val mutableState = MutableStateFlow<State>(State.Loading)
    val state = mutableState.asStateFlow()

    fun load(gameId: Int) {
        viewModelScope.launch {
            mutableState.value = State.Loading
            try {
                val game = database.gameDao().selectById(gameId)
                if (game == null) {
                    mutableState.value = State.Missing
                    return@launch
                }
                val system = GameSystem.findById(game.systemId)
                val coreConfig = coresSelection.getCoreConfigForSystem(system)
                val missingBiosFiles =
                    withContext(Dispatchers.IO) {
                        biosManager.getMissingBiosFiles(coreConfig, game)
                    }
                mutableState.value =
                    State.Loaded(
                        Details(
                            game = game,
                            coreName = coreConfig.coreID.coreDisplayName,
                            supportedFormats = system.supportedExtensions,
                            missingBiosFiles = missingBiosFiles,
                        ),
                    )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutableState.value = State.Failed
            }
        }
    }
}
