package com.junebug.emulator.app.mobile.feature.favorites

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.paging.compose.collectAsLazyPagingItems
import com.junebug.emulator.R
import com.junebug.emulator.app.mobile.shared.compose.ui.JunebugGameCard
import com.junebug.emulator.app.mobile.shared.compose.ui.JunebugGameTexts
import com.junebug.emulator.app.mobile.shared.compose.ui.JunebugPageHeader
import com.junebug.emulator.app.mobile.shared.compose.ui.JunebugSmallGameImage
import com.junebug.emulator.lib.library.db.entity.Game

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FavoritesScreen(
    modifier: Modifier = Modifier,
    viewModel: FavoritesViewModel,
    onGameClick: (Game) -> Unit,
    onGameLongClick: (Game) -> Unit,
    onBrowseSystems: () -> Unit,
) {
    val games = viewModel.favorites.collectAsLazyPagingItems()
    val viewMode = viewModel.viewMode.collectAsState().value

    if (games.itemCount == 0) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            JunebugPageHeader(
                label = stringResource(R.string.junebug_favorites_kicker),
                title = stringResource(R.string.favorites),
                subtitle = stringResource(R.string.junebug_favorites_subtitle),
                topPadding = 29.dp,
                titleTopPadding = 10.dp,
                modifier = Modifier.align(Alignment.TopStart),
            )
            Column(
                modifier = Modifier.padding(top = 25.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(73.dp)
                            .background(Color(0xFF344342), RoundedCornerShape(24.dp))
                            .border(1.dp, Color(0xFF52664F), RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.favorite_empty_heart),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(width = 24.dp, height = 20.dp),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.junebug_favorites_empty_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.junebug_favorites_empty_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    modifier = Modifier.width(155.dp).height(44.dp),
                    onClick = onBrowseSystems,
                    shape = RoundedCornerShape(12.dp),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(text = stringResource(R.string.junebug_browse_games))
                        Icon(
                            painter = painterResource(R.drawable.arrow_right_reference),
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }
        }
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = stringResource(R.string.favorites), style = MaterialTheme.typography.titleLarge)
            SingleChoiceSegmentedButtonRow {
                FavoritesViewModel.ViewMode.values().forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = viewMode == mode,
                        onClick = { viewModel.setViewMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(index, FavoritesViewModel.ViewMode.values().size),
                        label = {
                            Text(
                                stringResource(
                                    if (mode == FavoritesViewModel.ViewMode.LIST) R.string.library_view_list else R.string.library_view_grid,
                                ),
                            )
                        },
                    )
                }
            }
        }
        if (viewMode == FavoritesViewModel.ViewMode.GRID) {
            LazyVerticalGrid(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                columns = GridCells.Adaptive(144.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(games.itemCount, key = { games[it]?.id ?: it }) { index ->
                    val game = games[index] ?: return@items
                    JunebugGameCard(
                        modifier = Modifier.animateItem(),
                        game = game,
                        onClick = { onGameClick(game) },
                        onLongClick = { onGameLongClick(game) },
                    )
                }
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                items(games.itemCount, key = { games[it]?.id ?: it }) { index ->
                    val game = games[index] ?: return@items
                    Surface(
                        modifier =
                            Modifier.fillMaxWidth().animateItem().combinedClickable(
                                onClick = { onGameClick(game) },
                                onLongClick = { onGameLongClick(game) },
                            ),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                            JunebugSmallGameImage(modifier = Modifier.size(48.dp), game = game)
                            JunebugGameTexts(modifier = Modifier.weight(1f).padding(start = 12.dp), game = game)
                        }
                    }
                }
            }
        }
    }
}
