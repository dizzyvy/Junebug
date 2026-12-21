package com.junebug.emulator.app.mobile.feature.home

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import com.junebug.emulator.R
import com.junebug.emulator.app.mobile.shared.compose.ui.JunebugGameCard
import com.junebug.emulator.app.mobile.shared.compose.ui.JunebugGameTexts
import com.junebug.emulator.app.mobile.shared.compose.ui.JunebugPageHeader
import com.junebug.emulator.app.mobile.shared.compose.ui.JunebugSmallGameImage
import com.junebug.emulator.app.utils.android.ComposableLifecycle
import com.junebug.emulator.common.displayDetailsSettingsScreen
import com.junebug.emulator.lib.library.db.entity.Game

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel,
    onGameClick: (Game) -> Unit,
    onGameLongClick: (Game) -> Unit,
    onOpenCoreSelection: () -> Unit,
) {
    val context = LocalContext.current
    val applicationContext = context.applicationContext

    ComposableLifecycle { _, event ->
        when (event) {
            Lifecycle.Event.ON_RESUME -> {
                viewModel.updatePermissions(applicationContext)
            }
            else -> { }
        }
    }

    val permissionsLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { isGranted: Boolean ->
            if (!isGranted) {
                context.displayDetailsSettingsScreen()
            }
        }

    val state = viewModel.getViewStates().collectAsState(HomeViewModel.UIState())
    HomeScreen(
        modifier,
        state.value,
        onGameClick,
        onGameLongClick,
        onOpenCoreSelection,
        {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                return@HomeScreen
            }

            permissionsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        },
        { permissionsLauncher.launch(Manifest.permission.RECORD_AUDIO) },
        { viewModel.changeLocalStorageFolder(context) },
        { viewModel.setRecentViewMode(it) },
    ) // TODO COMPOSE We need to understand what's going to happen here.
}

@Composable
private fun HomeScreen(
    modifier: Modifier = Modifier,
    state: HomeViewModel.UIState,
    onGameClicked: (Game) -> Unit,
    onGameLongClick: (Game) -> Unit,
    onOpenCoreSelection: () -> Unit,
    onEnableNotificationsClicked: () -> Unit,
    onEnableMicrophoneClicked: () -> Unit,
    onSetDirectoryClicked: () -> Unit,
    onRecentViewModeChanged: (HomeViewModel.RecentViewMode) -> Unit,
) {
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .padding(top = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AnimatedVisibility(state.showNoNotificationPermissionCard) {
            HomeNotification(
                titleId = R.string.home_notification_title,
                messageId = R.string.home_notification_message,
                actionId = R.string.home_notification_action,
                onAction = onEnableNotificationsClicked,
            )
        }
        AnimatedVisibility(state.showNoGamesCard && state.indexInProgress) {
            HomeIndexingNotification()
        }
        AnimatedVisibility(state.indexFailed && !state.indexInProgress) {
            HomeNotification(
                titleId = R.string.library_index_failed_title,
                messageId = R.string.library_index_failed_message,
                actionId = R.string.library_index_failed_action,
                onAction = onSetDirectoryClicked,
            )
        }
        AnimatedVisibility(state.showNoGamesCard && !state.indexInProgress && !state.indexFailed) {
            HomeNotification(
                titleId = R.string.home_empty_title,
                messageId = R.string.home_empty_message,
                actionId = R.string.home_empty_action,
                onAction = onSetDirectoryClicked,
                enabled = !state.indexInProgress,
            )
        }
        AnimatedVisibility(state.showNoMicrophonePermissionCard) {
            HomeNotification(
                titleId = R.string.home_microphone_title,
                messageId = R.string.home_microphone_message,
                actionId = R.string.home_microphone_action,
                onAction = onEnableMicrophoneClicked,
            )
        }
        AnimatedVisibility(state.showDesmumeDeprecatedCard) {
            HomeNotification(
                titleId = R.string.home_notification_desmume_deprecated_title,
                messageId = R.string.home_notification_desmume_deprecated_message,
                actionId = R.string.home_notification_desmume_deprecated_action,
                onAction = onOpenCoreSelection,
            )
        }
        JunebugPageHeader(
            label = stringResource(R.string.junebug_home_kicker),
            title = stringResource(R.string.discover),
            subtitle = stringResource(R.string.junebug_home_subtitle),
            count = "%02d GAMES".format(state.recentGames.size),
            topPadding = 11.dp,
            titleTopPadding = 12.dp,
        )
        if (state.recentGames.isNotEmpty() || state.favoritesGames.isNotEmpty() || state.discoveryGames.isNotEmpty()) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.align(Alignment.End).padding(horizontal = 20.dp)) {
                HomeViewModel.RecentViewMode.values().forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = state.recentViewMode == mode,
                        onClick = { onRecentViewModeChanged(mode) },
                        shape = SegmentedButtonDefaults.itemShape(index, HomeViewModel.RecentViewMode.values().size),
                        label = {
                            Text(stringResource(if (mode == HomeViewModel.RecentViewMode.LIST) R.string.library_view_list else R.string.library_view_grid))
                        },
                    )
                }
            }
        }
        HomeRow(
            stringResource(id = R.string.recent),
            state.recentGames,
            onGameClicked,
            onGameLongClick,
            modifier = Modifier.padding(top = 13.dp),
            viewMode = state.recentViewMode,
        )
        HomeRow(
            stringResource(id = R.string.favorites),
            state.favoritesGames,
            onGameClicked,
            onGameLongClick,
            viewMode = state.recentViewMode,
        )
        HomeRow(
            stringResource(id = R.string.discover),
            state.discoveryGames,
            onGameClicked,
            onGameLongClick,
            viewMode = state.recentViewMode,
        )
    }
}

@Composable
private fun HomeIndexingNotification() {
    ElevatedCard(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.library_index_notification_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.library_index_notification_message),
                style = MaterialTheme.typography.bodyMedium,
            )
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeRow(
    title: String,
    games: List<Game>,
    onGameClicked: (Game) -> Unit,
    onGameLongClick: (Game) -> Unit,
    showTitle: Boolean = true,
    modifier: Modifier = Modifier,
    viewMode: HomeViewModel.RecentViewMode,
) {
    if (games.isEmpty()) {
        return
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (showTitle) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp),
            )
        }
        if (viewMode == HomeViewModel.RecentViewMode.LIST) {
            Column(modifier = Modifier.fillMaxWidth()) {
                games.forEach { game ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().combinedClickable(
                            onClick = { onGameClicked(game) },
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
            return@Column
        }
        if (viewMode == HomeViewModel.RecentViewMode.GRID) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                val columns = ((maxWidth + 13.dp) / (144.dp + 13.dp)).toInt().coerceAtLeast(1)
                Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    games.chunked(columns).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                            row.forEach { game ->
                                JunebugGameCard(
                                    modifier = Modifier.weight(1f),
                                    game = game,
                                    onClick = { onGameClicked(game) },
                                    onLongClick = { onGameLongClick(game) },
                                )
                            }
                            repeat(columns - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                        }
                    }
                }
            }
            return@Column
        }

    }
}

@Composable
private fun HomeNotification(
    titleId: Int,
    messageId: Int,
    actionId: Int,
    enabled: Boolean = true,
    onAction: () -> Unit = { },
) {
    ElevatedCard(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(titleId),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(messageId),
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(
                modifier = Modifier.align(Alignment.End),
                onClick = onAction,
                enabled = enabled,
            ) {
                Text(stringResource(id = actionId))
            }
        }
    }
}
