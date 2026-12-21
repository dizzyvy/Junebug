package com.junebug.emulator.app.mobile.feature.main

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.fredporciuncula.flow.preferences.FlowSharedPreferences
import com.junebug.emulator.R
import com.junebug.emulator.app.mobile.feature.favorites.FavoritesScreen
import com.junebug.emulator.app.mobile.feature.favorites.FavoritesViewModel
import com.junebug.emulator.app.mobile.feature.games.GameInfoScreen
import com.junebug.emulator.app.mobile.feature.games.GameInfoViewModel
import com.junebug.emulator.app.mobile.feature.games.GamesScreen
import com.junebug.emulator.app.mobile.feature.games.GamesViewModel
import com.junebug.emulator.app.mobile.feature.home.HomeScreen
import com.junebug.emulator.app.mobile.feature.home.HomeViewModel
import com.junebug.emulator.app.mobile.feature.search.SearchScreen
import com.junebug.emulator.app.mobile.feature.search.SearchViewModel
import com.junebug.emulator.app.mobile.feature.settings.advanced.AdvancedSettingsScreen
import com.junebug.emulator.app.mobile.feature.settings.advanced.AdvancedSettingsViewModel
import com.junebug.emulator.app.mobile.feature.settings.bios.BiosScreen
import com.junebug.emulator.app.mobile.feature.settings.bios.BiosSettingsViewModel
import com.junebug.emulator.app.mobile.feature.settings.coreselection.CoresSelectionScreen
import com.junebug.emulator.app.mobile.feature.settings.coreselection.CoresSelectionViewModel
import com.junebug.emulator.app.mobile.feature.settings.general.SettingsScreen
import com.junebug.emulator.app.mobile.feature.settings.general.SettingsViewModel
import com.junebug.emulator.app.mobile.feature.settings.inputdevices.InputDevicesSettingsScreen
import com.junebug.emulator.app.mobile.feature.settings.inputdevices.InputDevicesSettingsViewModel
import com.junebug.emulator.app.mobile.feature.settings.savesync.SaveSyncSettingsScreen
import com.junebug.emulator.app.mobile.feature.settings.savesync.SaveSyncSettingsViewModel
import com.junebug.emulator.app.mobile.feature.shortcuts.ShortcutsGenerator
import com.junebug.emulator.app.mobile.feature.systems.LibraryHealthScreen
import com.junebug.emulator.app.mobile.feature.systems.LibraryHealthViewModel
import com.junebug.emulator.app.mobile.feature.systems.MetaSystemsScreen
import com.junebug.emulator.app.mobile.feature.systems.MetaSystemsViewModel
import com.junebug.emulator.app.mobile.shared.compose.ui.AppTheme
import com.junebug.emulator.app.shared.GameInteractor
import com.junebug.emulator.app.shared.game.BaseGameActivity
import com.junebug.emulator.app.shared.game.GameLauncher
import com.junebug.emulator.app.shared.input.InputDeviceManager
import com.junebug.emulator.app.shared.main.BusyActivity
import com.junebug.emulator.app.shared.main.GameLaunchTaskHandler
import com.junebug.emulator.app.shared.settings.SettingsInteractor
import com.junebug.emulator.common.coroutines.safeLaunch
import com.junebug.emulator.ext.feature.review.ReviewManager
import com.junebug.emulator.lib.android.JunebugComponentActivity
import com.junebug.emulator.lib.bios.BiosManager
import com.junebug.emulator.lib.core.CoresSelection
import com.junebug.emulator.lib.injection.PerActivity
import com.junebug.emulator.lib.library.MetaSystemID
import com.junebug.emulator.lib.library.SystemID
import com.junebug.emulator.lib.library.covers.CustomCoverManager
import com.junebug.emulator.lib.library.db.JunebugDatabase
import com.junebug.emulator.lib.library.db.entity.Game
import com.junebug.emulator.lib.preferences.SharedPreferencesHelper
import com.junebug.emulator.lib.saves.PortableBackup
import com.junebug.emulator.lib.savesync.SaveSyncManager
import com.junebug.emulator.lib.storage.DirectoriesManager
import dagger.Provides
import de.charlex.compose.material3.HtmlText
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import javax.inject.Inject

@OptIn(DelicateCoroutinesApi::class)
class MainActivity : JunebugComponentActivity(), BusyActivity {
    @Inject
    lateinit var gameLaunchTaskHandler: GameLaunchTaskHandler

    @Inject
    lateinit var saveSyncManager: SaveSyncManager

    @Inject
    lateinit var portableBackup: PortableBackup

    @Inject
    lateinit var junebugDb: JunebugDatabase

    @Inject
    lateinit var gameInteractor: GameInteractor

    @Inject
    lateinit var biosManager: BiosManager

    @Inject
    lateinit var coresSelection: CoresSelection

    @Inject
    lateinit var settingsInteractor: SettingsInteractor

    @Inject
    lateinit var inputDeviceManager: InputDeviceManager

    private val reviewManager = ReviewManager()

    private val mainViewModel: MainViewModel by viewModels {
        MainViewModel.Factory(applicationContext, saveSyncManager)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            SystemBarStyle.dark(Color.TRANSPARENT),
            SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        GlobalScope.safeLaunch {
            reviewManager.initialize(applicationContext)
        }

        setContent {
            val navController = rememberNavController()
            MainScreen(navController)
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun MainScreen(navController: NavHostController) {
        AppTheme {
            val navBackStackEntry = navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry.value?.destination
            val currentRoute =
                currentDestination?.route
                    ?.let { MainRoute.findByRoute(it) }
                    ?: MainRoute.HOME

            val infoDialogDisplayed =
                remember {
                    mutableStateOf(false)
                }

            LaunchedEffect(currentRoute) {
                mainViewModel.changeRoute(currentRoute)
            }

            val selectedGameState =
                remember {
                    mutableStateOf<Game?>(null)
                }

            val onGameLongClick = { game: Game ->
                selectedGameState.value = game
            }

            val onGameClick = { game: Game ->
                gameInteractor.onGamePlay(game)
            }

            val onGameFavoriteToggle = { game: Game, isFavorite: Boolean ->
                gameInteractor.onFavoriteToggle(game, isFavorite)
            }

            val onHelpPressed = {
                infoDialogDisplayed.value = true
            }

            val mainUIState =
                mainViewModel.state
                    .collectAsState(MainViewModel.UiState())
                    .value

            Scaffold(
                topBar = {
                    MainTopBar(
                        currentRoute = currentRoute,
                        navController = navController,
                        onHelpPressed = onHelpPressed,
                        mainUIState = mainUIState,
                        onUpdateQueryString = { mainViewModel.changeQueryString(it) },
                    )
                },
                bottomBar = { MainNavigationBar(currentRoute, navController) },
            ) { padding ->
                NavHost(
                    modifier = Modifier.fillMaxSize(),
                    navController = navController,
                    startDestination = MainRoute.HOME.route,
                ) {
                    composable(MainRoute.HOME) {
                        HomeScreen(
                            modifier = Modifier.padding(padding),
                            viewModel =
                                viewModel(
                                    factory =
                                        HomeViewModel.Factory(
                                            applicationContext,
                                            junebugDb,
                                            coresSelection,
                                        ),
                                ),
                            onGameClick = onGameClick,
                            onGameLongClick = onGameLongClick,
                            onOpenCoreSelection = { navController.navigateToRoute(MainRoute.SETTINGS_CORES_SELECTION) },
                        )
                    }
                    composable(MainRoute.FAVORITES) {
                        FavoritesScreen(
                            modifier = Modifier.padding(padding),
                            viewModel =
                                viewModel(
                                    factory = FavoritesViewModel.Factory(junebugDb, applicationContext),
                                ),
                            onGameClick = onGameClick,
                            onGameLongClick = onGameLongClick,
                            onBrowseSystems = { navController.navigateToRoute(MainRoute.SYSTEMS) },
                        )
                    }
                    composable(MainRoute.SEARCH) {
                        SearchScreen(
                            modifier = Modifier.padding(padding),
                            viewModel =
                                viewModel(
                                    factory = SearchViewModel.Factory(junebugDb),
                                ),
                            searchQuery = mainUIState.searchQuery,
                            onGameClick = onGameClick,
                            onGameLongClick = onGameLongClick,
                            onGameFavoriteToggle = onGameFavoriteToggle,
                        )
                    }
                    composable(MainRoute.SYSTEMS) {
                        MetaSystemsScreen(
                            modifier = Modifier.padding(padding),
                            navController = navController,
                            viewModel =
                                viewModel(
                                    factory =
                                        MetaSystemsViewModel.Factory(
                                            junebugDb,
                                            applicationContext,
                                        ),
                                ),
                            onLibraryHealth = { navController.navigateToRoute(MainRoute.LIBRARY_HEALTH) },
                        )
                    }
                    composable(MainRoute.SYSTEM_GAMES) { entry ->
                        val metaSystemId = entry.arguments?.getString("metaSystemId")
                        GamesScreen(
                            modifier = Modifier.padding(padding),
                            viewModel =
                                viewModel(
                                    factory =
                                        GamesViewModel.Factory(
                                            junebugDb,
                                            MetaSystemID.valueOf(metaSystemId!!),
                                        ),
                                ),
                            onGameClick = onGameClick,
                            onGameLongClick = onGameLongClick,
                            onGameFavoriteToggle = onGameFavoriteToggle,
                        )
                    }
                    composable(MainRoute.GAME_INFO) { entry ->
                        val gameId = entry.arguments?.getInt("gameId") ?: -1
                        GameInfoScreen(
                            modifier = Modifier.padding(padding),
                            gameId = gameId,
                            viewModel =
                                viewModel(
                                    key = "game-info-$gameId",
                                    factory =
                                        GameInfoViewModel.Factory(
                                            junebugDb,
                                            coresSelection,
                                            biosManager,
                                        ),
                                ),
                            onPlay = { gameInteractor.onGamePlay(it) },
                            onFavoriteToggle = { game, isFavorite ->
                                gameInteractor.onFavoriteToggle(game, isFavorite)
                            },
                            onMoreActions = { selectedGameState.value = it },
                            onOpenBiosSettings = { navController.navigateToRoute(MainRoute.SETTINGS_BIOS) },
                            onOpenCoreSettings = { navController.navigateToRoute(MainRoute.SETTINGS_CORES_SELECTION) },
                        )
                    }
                    composable(MainRoute.LIBRARY_HEALTH) {
                        LibraryHealthScreen(
                            modifier = Modifier.padding(padding),
                            viewModel = viewModel(factory = LibraryHealthViewModel.Factory(junebugDb)),
                        )
                    }
                    composable(MainRoute.SETTINGS) {
                        SettingsScreen(
                            modifier = Modifier.padding(padding),
                            viewModel =
                                viewModel(
                                    factory =
                                        SettingsViewModel.Factory(
                                            applicationContext,
                                            settingsInteractor,
                                            saveSyncManager,
                                            FlowSharedPreferences(
                                                SharedPreferencesHelper.getLegacySharedPreferences(
                                                    applicationContext,
                                                ),
                                            ),
                                        ),
                                ),
                            navController = navController,
                            portableBackup = portableBackup,
                            gameDao = junebugDb.gameDao(),
                        )
                    }
                    composable(MainRoute.SETTINGS_ADVANCED) {
                        AdvancedSettingsScreen(
                            modifier = Modifier.padding(padding),
                            viewModel =
                                viewModel(
                                    factory =
                                        AdvancedSettingsViewModel.Factory(
                                            applicationContext,
                                            settingsInteractor,
                                        ),
                                ),
                            navController = navController,
                        )
                    }
                    composable(MainRoute.SETTINGS_BIOS) {
                        BiosScreen(
                            modifier = Modifier.padding(padding),
                            viewModel =
                                viewModel(
                                    factory = BiosSettingsViewModel.Factory(biosManager),
                                ),
                        )
                    }
                    composable(MainRoute.SETTINGS_CORES_SELECTION) {
                        CoresSelectionScreen(
                            modifier = Modifier.padding(padding),
                            viewModel =
                                viewModel(
                                    factory =
                                        CoresSelectionViewModel.Factory(
                                            applicationContext,
                                            coresSelection,
                                        ),
                                ),
                        )
                    }
                    composable(MainRoute.SETTINGS_INPUT_DEVICES) {
                        InputDevicesSettingsScreen(
                            modifier = Modifier.padding(padding),
                            viewModel =
                                viewModel(
                                    factory =
                                        InputDevicesSettingsViewModel.Factory(
                                            applicationContext,
                                            inputDeviceManager,
                                        ),
                                ),
                        )
                    }
                    composable(MainRoute.SETTINGS_SAVE_SYNC) {
                        SaveSyncSettingsScreen(
                            modifier = Modifier.padding(padding),
                            viewModel =
                                viewModel(
                                    factory =
                                        SaveSyncSettingsViewModel.Factory(
                                            application,
                                            saveSyncManager,
                                        ),
                                ),
                        )
                    }
                }
            }

            MainGameContextActions(
                selectedGameState = selectedGameState,
                shortcutSupported = gameInteractor.supportShortcuts(),
                onGamePlay = { gameInteractor.onGamePlay(it) },
                onOpenInfo = { game -> navController.navigate("games/${game.id}/info") },
                onGameRestart = { gameInteractor.onGameRestart(it) },
                onFavoriteToggle = { game: Game, isFavorite: Boolean ->
                    gameInteractor.onFavoriteToggle(game, isFavorite)
                },
                onCreateShortcut = { gameInteractor.onCreateShortcut(it) },
                onSetCustomName = { game, name -> gameInteractor.onSetCustomName(game, name) },
                onClearCustomName = { game -> gameInteractor.onClearCustomName(game) },
                onSetCustomCoverUri = { game, uri -> gameInteractor.onSetCustomCoverUri(game, uri) },
                onClearCustomCoverUri = { game -> gameInteractor.onClearCustomCoverUri(game) },
            )

            if (infoDialogDisplayed.value) {
                val message =
                    remember {
                        val systemFolders =
                            SystemID.values()
                                .joinToString(", ") { "<i>${it.dbname}</i>" }

                        getString(R.string.junebug_help_content)
                            .replace("\$SYSTEMS", systemFolders)
                    }

                AlertDialog(
                    text = { HtmlText(text = message) },
                    onDismissRequest = { infoDialogDisplayed.value = false },
                    confirmButton = { },
                )
            }
        }
    }

    override fun activity(): Activity = this

    override fun isBusy(): Boolean = mainViewModel.state.value.operationInProgress ?: false

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?,
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        when (requestCode) {
            BaseGameActivity.REQUEST_PLAY_GAME -> {
                GlobalScope.safeLaunch {
                    gameLaunchTaskHandler.handleGameFinish(
                        true,
                        this@MainActivity,
                        resultCode,
                        data,
                    )
                }
            }
        }
    }

    @dagger.Module
    abstract class Module {
        @dagger.Module
        companion object {
            @Provides
            @PerActivity
            @JvmStatic
            fun settingsInteractor(
                activity: MainActivity,
                directoriesManager: DirectoriesManager,
            ) = SettingsInteractor(activity, directoriesManager)

            @Provides
            @PerActivity
            @JvmStatic
            fun gameInteractor(
                activity: MainActivity,
                junebugDb: JunebugDatabase,
                shortcutsGenerator: ShortcutsGenerator,
                gameLauncher: GameLauncher,
                customCoverManager: CustomCoverManager,
            ) = GameInteractor(activity, junebugDb, false, shortcutsGenerator, gameLauncher, customCoverManager)
        }
    }
}
