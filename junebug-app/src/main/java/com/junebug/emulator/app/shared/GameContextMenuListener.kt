package com.junebug.emulator.app.shared

import android.app.AlertDialog
import android.text.InputType
import android.view.ContextMenu
import android.view.View
import android.widget.EditText
import com.junebug.emulator.R
import com.junebug.emulator.lib.library.GameSystem
import com.junebug.emulator.lib.library.db.entity.Game
import java.text.DateFormat
import java.util.Date

class GameContextMenuListener(
    private val gameInteractor: GameInteractor,
    private val game: Game,
) : View.OnCreateContextMenuListener {
    override fun onCreateContextMenu(
        menu: ContextMenu,
        v: View,
        menuInfo: ContextMenu.ContextMenuInfo?,
    ) {
        menu.add(R.string.game_context_menu_resume).setOnMenuItemClickListener {
            gameInteractor.onGamePlay(game)
            true
        }

        menu.add(R.string.game_info_open).setOnMenuItemClickListener {
            val details =
                buildList {
                    add(v.context.getString(GameSystem.findById(game.systemId).titleResId))
                    game.developer?.takeIf { it.isNotBlank() }?.let {
                        add(v.context.getString(R.string.game_info_developer, it))
                    }
                    add(v.context.getString(R.string.game_info_file, game.fileName))
                    game.lastPlayedAt?.let {
                        add(
                            v.context.getString(
                                R.string.game_info_last_played,
                                DateFormat.getDateTimeInstance().format(Date(it)),
                            ),
                        )
                    }
                }.joinToString("\n")
            AlertDialog.Builder(v.context)
                .setTitle(game.displayName())
                .setMessage(details)
                .setPositiveButton(R.string.ok, null)
                .show()
            true
        }

        menu.add(R.string.game_context_menu_restart).setOnMenuItemClickListener {
            gameInteractor.onGameRestart(game)
            true
        }

        if (game.isFavorite) {
            menu.add(R.string.game_context_menu_remove_from_favorites).setOnMenuItemClickListener {
                gameInteractor.onFavoriteToggle(game, false)
                true
            }
        } else {
            menu.add(R.string.game_context_menu_add_to_favorites).setOnMenuItemClickListener {
                gameInteractor.onFavoriteToggle(game, true)
                true
            }
        }

        if (gameInteractor.supportShortcuts()) {
            menu.add(R.string.game_context_menu_create_shortcut).setOnMenuItemClickListener {
                gameInteractor.onCreateShortcut(game)
                true
            }
        }

        menu.add(
            if (game.customName != null) {
                R.string.game_context_menu_remove_custom_name
            } else {
                R.string.game_context_menu_add_custom_name
            },
        ).setOnMenuItemClickListener {
            if (game.customName != null) {
                gameInteractor.onClearCustomName(game)
            } else {
                showCustomNameDialog(v, game)
            }
            true
        }

        menu.add(
            if (game.customCoverUri != null) {
                R.string.game_context_menu_replace_custom_artwork
            } else {
                R.string.game_context_menu_add_custom_artwork
            },
        ).setOnMenuItemClickListener {
            gameInteractor.onPickCustomCover(game)
            true
        }

        if (game.customCoverUri != null) {
            menu.add(R.string.game_context_menu_remove_custom_artwork).setOnMenuItemClickListener {
                gameInteractor.onClearCustomCoverUri(game)
                true
            }
        }
    }

    private fun showCustomNameDialog(
        view: View,
        game: Game,
    ) {
        val input =
            EditText(view.context).apply {
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                setText(game.fileName)
                setSelection(text.length)
            }

        AlertDialog.Builder(view.context)
            .setTitle(R.string.game_context_menu_custom_name_dialog_title)
            .setView(input)
            .setPositiveButton(R.string.ok) { _, _ ->
                input.text.toString().trim().takeIf(String::isNotEmpty)?.let {
                    gameInteractor.onSetCustomName(game, it)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}
