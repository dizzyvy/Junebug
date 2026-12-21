package com.junebug.emulator.app.mobile.feature.games

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.junebug.emulator.R
import com.junebug.emulator.app.mobile.shared.compose.ui.FavoriteToggle
import com.junebug.emulator.app.mobile.shared.compose.ui.JunebugEmptyView
import com.junebug.emulator.app.mobile.shared.compose.ui.JunebugGameCard
import com.junebug.emulator.app.mobile.shared.compose.ui.JunebugGameListRow
import com.junebug.emulator.lib.library.db.entity.Game

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun GamesScreen(
    modifier: Modifier = Modifier,
    viewModel: GamesViewModel,
    onGameClick: (Game) -> Unit,
    onGameLongClick: (Game) -> Unit,
    onGameFavoriteToggle: (Game, Boolean) -> Unit,
) {
    val games = viewModel.games.collectAsLazyPagingItems()

    val sort = viewModel.sortOrder.collectAsState().value
    val filter = viewModel.gameFilter.collectAsState().value
    val viewMode = viewModel.viewMode.collectAsState().value

    Column(modifier = modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.library_sort_by),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.padding(horizontal = 16.dp)) {
            GamesViewModel.SortOrder.values().forEachIndexed { index, order ->
                SegmentedButton(
                    selected = sort == order,
                    onClick = { viewModel.sortOrder.value = order },
                    shape = SegmentedButtonDefaults.itemShape(index, GamesViewModel.SortOrder.values().size),
                ) {
                    Text(
                        stringResource(
                            if (order == GamesViewModel.SortOrder.TITLE) {
                                R.string.library_sort_title
                            } else {
                                R.string.library_sort_recent
                            },
                        ),
                    )
                }
            }
        }
        SingleChoiceSegmentedButtonRow(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            GamesViewModel.ViewMode.values().forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = viewMode == mode,
                    onClick = { viewModel.viewMode.value = mode },
                    shape = SegmentedButtonDefaults.itemShape(index, GamesViewModel.ViewMode.values().size),
                ) {
                    Text(
                        stringResource(
                            if (mode == GamesViewModel.ViewMode.LIST) {
                                R.string.library_view_list
                            } else {
                                R.string.library_view_grid
                            },
                        ),
                    )
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier =
                Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            FilterChip(
                selected = filter == GamesViewModel.GameFilter.ALL,
                onClick = { viewModel.gameFilter.value = GamesViewModel.GameFilter.ALL },
                label = { Text(stringResource(R.string.library_filter_all)) },
            )
            FilterChip(
                selected = filter == GamesViewModel.GameFilter.FAVORITES,
                onClick = { viewModel.gameFilter.value = GamesViewModel.GameFilter.FAVORITES },
                label = { Text(stringResource(R.string.library_filter_favorites)) },
            )
            FilterChip(
                selected = filter == GamesViewModel.GameFilter.MISSING_ARTWORK,
                onClick = { viewModel.gameFilter.value = GamesViewModel.GameFilter.MISSING_ARTWORK },
                label = { Text(stringResource(R.string.library_filter_missing_artwork)) },
            )
        }
        when (val refreshState = games.loadState.refresh) {
            LoadState.Loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.weight(1f).align(Alignment.CenterHorizontally),
                )
                return@Column
            }
            is LoadState.Error -> {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                    JunebugEmptyView(
                        modifier = Modifier.weight(1f),
                        text = stringResource(R.string.library_load_failed),
                    )
                    OutlinedButton(
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        onClick = { games.retry() },
                    ) {
                        Text(stringResource(R.string.library_retry))
                    }
                }
                return@Column
            }
            is LoadState.NotLoading -> Unit
        }
        if (games.itemCount == 0) {
            val emptyMessage =
                when (filter) {
                    GamesViewModel.GameFilter.ALL -> null
                    GamesViewModel.GameFilter.FAVORITES -> R.string.library_filter_empty_favorites
                    GamesViewModel.GameFilter.MISSING_ARTWORK -> R.string.library_filter_empty_artwork
                }
            JunebugEmptyView(
                modifier = Modifier.weight(1f),
                text = emptyMessage?.let { stringResource(it) } ?: stringResource(R.string.empty_view_default),
            )
            return@Column
        }
        when (viewMode) {
            GamesViewModel.ViewMode.LIST ->
                LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    items(games.itemCount, key = { games[it]?.id ?: it }) { index ->
                        val game = games[index] ?: return@items

                        JunebugGameListRow(
                            modifier = Modifier.animateItem(),
                            game = game,
                            onClick = { onGameClick(game) },
                            onLongClick = { onGameLongClick(game) },
                            onFavoriteToggle = { isFavorite -> onGameFavoriteToggle(game, isFavorite) },
                        )
                    }
                    item(key = "paging-footer") {
                        PagingFooter(
                            appendState = games.loadState.append,
                            onRetry = { games.retry() },
                        )
                    }
                }
            GamesViewModel.ViewMode.GRID ->
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(144.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(games.itemCount, key = { games[it]?.id ?: it }) { index ->
                        val game = games[index] ?: return@items

                        Box(modifier = Modifier.animateItem()) {
                            JunebugGameCard(
                                game = game,
                                onClick = { onGameClick(game) },
                                onLongClick = { onGameLongClick(game) },
                            )
                            Box(
                                modifier =
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(44.dp),
                            ) {
                                FavoriteToggle(
                                    isToggled = game.isFavorite,
                                    onFavoriteToggle = { isFavorite -> onGameFavoriteToggle(game, isFavorite) },
                                )
                            }
                        }
                    }
                    item(
                        key = "paging-footer",
                        span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) },
                    ) {
                        PagingFooter(
                            appendState = games.loadState.append,
                            onRetry = { games.retry() },
                        )
                    }
                }
            }
    }
}

@Composable
private fun PagingFooter(
    appendState: LoadState,
    onRetry: () -> Unit,
) {
    when (appendState) {
        LoadState.Loading -> CircularProgressIndicator(modifier = Modifier.padding(16.dp).size(24.dp))
        is LoadState.Error ->
            Column(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.library_load_failed))
                OutlinedButton(onClick = onRetry) { Text(stringResource(R.string.library_retry)) }
            }
        is LoadState.NotLoading -> Unit
    }
}
