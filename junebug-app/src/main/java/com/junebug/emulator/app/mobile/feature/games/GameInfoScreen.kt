package com.junebug.emulator.app.mobile.feature.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.junebug.emulator.R
import com.junebug.emulator.app.mobile.shared.compose.ui.JunebugGameImage
import com.junebug.emulator.lib.library.GameSystem
import com.junebug.emulator.lib.library.db.entity.Game
import java.text.DateFormat
import java.util.Date

@Composable
fun GameInfoScreen(
    modifier: Modifier = Modifier,
    gameId: Int,
    viewModel: GameInfoViewModel,
    onPlay: (Game) -> Unit,
    onFavoriteToggle: (Game, Boolean) -> Unit,
    onMoreActions: (Game) -> Unit,
    onOpenBiosSettings: () -> Unit,
    onOpenCoreSettings: () -> Unit,
) {
    LaunchedEffect(gameId) { viewModel.load(gameId) }
    when (val state = viewModel.state.collectAsState().value) {
        GameInfoViewModel.State.Loading ->
            Column(
                modifier = modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator()
            }
        GameInfoViewModel.State.Missing ->
            Text(
                text = stringResource(R.string.game_info_unavailable),
                modifier = modifier.padding(24.dp),
            )
        GameInfoViewModel.State.Failed ->
            Column(
                modifier = modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.game_info_load_failed))
                OutlinedButton(onClick = { viewModel.load(gameId) }) {
                    Text(stringResource(R.string.library_retry))
                }
            }
        is GameInfoViewModel.State.Loaded -> {
            val game = state.details.game
            var isFavorite by remember(game.id) { mutableStateOf(game.isFavorite) }
            Column(
                modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                JunebugGameImage(game = game)
                Text(game.displayName(), style = MaterialTheme.typography.headlineSmall)
                Text(
                    stringResource(GameSystem.findById(game.systemId).titleResId),
                    style = MaterialTheme.typography.titleMedium,
                )
                game.developer?.takeIf { it.isNotBlank() }?.let {
                    Text(stringResource(R.string.game_info_developer, it))
                }
                Text(stringResource(R.string.game_info_file, game.fileName))
                game.lastPlayedAt?.let {
                    Text(
                        stringResource(
                            R.string.game_info_last_played,
                            DateFormat.getDateTimeInstance().format(Date(it)),
                        ),
                    )
                }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            stringResource(R.string.system_readiness_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(stringResource(R.string.system_readiness_selected_core, state.details.coreName))
                        Text(
                            stringResource(
                                R.string.system_readiness_formats,
                                state.details.supportedFormats.joinToString(),
                            ),
                        )
                        if (state.details.missingBiosFiles.isEmpty()) {
                            Text(stringResource(R.string.system_readiness_bios_present))
                        } else {
                            Text(
                                stringResource(
                                    R.string.system_readiness_bios_missing,
                                    state.details.missingBiosFiles.joinToString(),
                                ),
                            )
                            OutlinedButton(onClick = onOpenBiosSettings) {
                                Text(stringResource(R.string.settings_title_display_bios_info))
                            }
                        }
                        OutlinedButton(onClick = onOpenCoreSettings) {
                            Text(stringResource(R.string.settings_title_open_cores_selection))
                        }
                        Text(stringResource(R.string.system_readiness_launch_check))
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Button(onClick = { onPlay(game) }, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.game_context_menu_resume))
                    }
                    OutlinedButton(
                        onClick = {
                            isFavorite = !isFavorite
                            onFavoriteToggle(game, isFavorite)
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            stringResource(
                                if (isFavorite) {
                                    R.string.game_context_menu_remove_from_favorites
                                } else {
                                    R.string.game_context_menu_add_to_favorites
                                },
                            ),
                        )
                    }
                }
                OutlinedButton(onClick = { onMoreActions(game) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.game_info_more_actions))
                }
            }
        }
    }
}
