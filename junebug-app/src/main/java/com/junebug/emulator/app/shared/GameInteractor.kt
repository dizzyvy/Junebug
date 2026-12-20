package com.junebug.emulator.app.shared

import android.net.Uri
import androidx.lifecycle.lifecycleScope
import com.junebug.emulator.R
import com.junebug.emulator.app.mobile.feature.shortcuts.ShortcutsGenerator
import com.junebug.emulator.app.shared.game.GameLauncher
import com.junebug.emulator.app.shared.main.BusyActivity
import com.junebug.emulator.common.displayToast
import com.junebug.emulator.lib.library.covers.CustomCoverManager
import com.junebug.emulator.lib.library.db.JunebugDatabase
import com.junebug.emulator.lib.library.db.entity.Game
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import timber.log.Timber

class GameInteractor(
    private val activity: BusyActivity,
    private val junebugDb: JunebugDatabase,
    private val useLeanback: Boolean,
    private val shortcutsGenerator: ShortcutsGenerator,
    private val gameLauncher: GameLauncher,
    private val customCoverManager: CustomCoverManager,
    private val onPickCustomCover: (Game) -> Unit = {},
) {
    fun onGamePlay(game: Game) {
        if (!ensureNotBusy()) {
            return
        }
        gameLauncher.launchGameAsync(activity.activity(), game, true, useLeanback)
    }

    fun onGameRestart(game: Game) {
        if (!ensureNotBusy()) {
            return
        }
        gameLauncher.launchGameAsync(activity.activity(), game, false, useLeanback)
    }

    fun onFavoriteToggle(
        game: Game,
        isFavorite: Boolean,
    ) {
        launchAction(
            successMessageRes = R.string.game_interactor_action_succeeded,
            failureMessageRes = R.string.game_interactor_action_failed,
        ) {
            junebugDb.gameDao().updateFavorite(game.id, isFavorite)
        }
    }

    fun onCreateShortcut(game: Game) {
        launchAction(
            failureMessageRes = R.string.game_interactor_action_failed,
        ) {
            shortcutsGenerator.pinShortcutForGame(game)
        }
    }

    fun supportShortcuts(): Boolean {
        return shortcutsGenerator.supportShortcuts()
    }

    fun onSetCustomName(
        game: Game,
        customName: String,
    ) {
        launchAction(
            successMessageRes = R.string.game_interactor_action_succeeded,
            failureMessageRes = R.string.game_interactor_action_failed,
        ) {
            junebugDb.gameDao().updateCustomName(game.id, customName)
        }
    }

    fun onClearCustomName(game: Game) {
        launchAction(
            successMessageRes = R.string.game_interactor_action_succeeded,
            failureMessageRes = R.string.game_interactor_action_failed,
        ) {
            junebugDb.gameDao().updateCustomName(game.id, null)
        }
    }

    /**
     * Copies the image at [sourceUri] into app-private storage, then stores
     * the local file URI in the database.  This ensures the cover survives
     * app restarts regardless of where the user picked the file from.
     */
    fun onSetCustomCoverUri(
        game: Game,
        sourceUri: String,
    ) {
        launchAction(
            successMessageRes = R.string.game_interactor_custom_cover_updated,
            failureMessageRes = R.string.game_interactor_custom_cover_failed,
        ) {
            customCoverManager.replaceCover(game.id, Uri.parse(sourceUri)) { localUri ->
                junebugDb.gameDao().updateCustomCoverUri(game.id, localUri)
            }
        }
    }

    /**
     * Removes the custom cover: deletes the file from private storage and
     * clears the database field.
     */
    fun onClearCustomCoverUri(game: Game) {
        launchAction(
            successMessageRes = R.string.game_interactor_custom_cover_updated,
            failureMessageRes = R.string.game_interactor_custom_cover_failed,
        ) {
            customCoverManager.clearCover(game.id) {
                junebugDb.gameDao().updateCustomCoverUri(game.id, null)
            }
        }
    }

    fun onPickCustomCover(game: Game) {
        onPickCustomCover.invoke(game)
    }

    private fun launchAction(
        successMessageRes: Int? = null,
        failureMessageRes: Int? = null,
        block: suspend () -> Unit,
    ) {
        activity.lifecycleScope.launch {
            try {
                block()
                successMessageRes?.let { activity.activity().displayToast(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Game library action failed")
                failureMessageRes?.let { activity.activity().displayToast(it) }
            }
        }
    }

    private fun ensureNotBusy(): Boolean {
        if (activity.isBusy()) {
            activity.activity().displayToast(R.string.game_interactory_busy)
            return false
        }
        return true
    }
}
