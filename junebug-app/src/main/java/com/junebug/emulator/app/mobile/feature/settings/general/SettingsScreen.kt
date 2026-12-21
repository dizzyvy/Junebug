package com.junebug.emulator.app.mobile.feature.settings.general

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import androidx.navigation.NavController
import com.junebug.emulator.R
import com.junebug.emulator.app.mobile.feature.main.MainRoute
import com.junebug.emulator.app.mobile.feature.main.navigateToRoute
import com.junebug.emulator.app.mobile.shared.compose.ui.JunebugPageHeader
import com.junebug.emulator.app.shared.library.LibraryIndexScheduler
import com.junebug.emulator.app.utils.android.settings.JunebugCardSettingsGroup
import com.junebug.emulator.app.utils.android.settings.JunebugSettingsList
import com.junebug.emulator.app.utils.android.settings.JunebugSettingsMenuLink
import com.junebug.emulator.app.utils.android.settings.JunebugSettingsSlider
import com.junebug.emulator.app.utils.android.settings.JunebugSettingsSwitch
import com.junebug.emulator.app.utils.android.settings.booleanPreferenceState
import com.junebug.emulator.app.utils.android.settings.indexPreferenceState
import com.junebug.emulator.app.utils.android.settings.intPreferenceState
import com.junebug.emulator.app.utils.android.stringListResource
import com.junebug.emulator.lib.library.db.dao.GameDao
import com.junebug.emulator.lib.saves.PortableBackup

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel,
    navController: NavController,
    portableBackup: PortableBackup,
    gameDao: GameDao,
) {
    val state =
        viewModel.uiState
            .collectAsState(SettingsViewModel.State())
            .value

    val scanInProgress =
        viewModel.directoryScanInProgress
            .collectAsState(false)
            .value

    val indexingInProgress =
        viewModel.indexingInProgress
            .collectAsState(false)
            .value

    Column(modifier = modifier.fillMaxSize()) {
        JunebugPageHeader(
            label = stringResource(R.string.junebug_settings_kicker),
            title = stringResource(R.string.title_settings),
            topPadding = 12.dp,
            titleTopPadding = 6.dp,
        )
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 12.dp, end = 12.dp, top = 19.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            RomsSettings(
                state = state,
                onChangeFolder = { viewModel.changeLocalStorageFolder() },
                indexingInProgress = indexingInProgress,
                scanInProgress = scanInProgress,
            )
            GeneralSettings()
            InputSettings(navController = navController)
            MiscSettings(
                indexingInProgress = indexingInProgress,
                isSaveSyncSupported = state.isSaveSyncSupported,
                navController = navController,
                portableBackup = portableBackup,
                gameDao = gameDao,
            )
        }
    }
}

@Composable
private fun MiscSettings(
    indexingInProgress: Boolean,
    isSaveSyncSupported: Boolean,
    navController: NavController,
    portableBackup: PortableBackup,
    gameDao: GameDao,
) {
    JunebugCardSettingsGroup(
        title = { Text(text = stringResource(id = R.string.settings_category_misc).uppercase()) },
    ) {
        PortableBackupSettings(portableBackup, gameDao)
        if (isSaveSyncSupported) {
            JunebugSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.settings_title_save_sync)) },
                subtitle = {
                    Text(text = stringResource(id = R.string.settings_description_save_sync))
                },
                onClick = { navController.navigateToRoute(MainRoute.SETTINGS_SAVE_SYNC) },
            )
        }
        JunebugSettingsMenuLink(
            title = { Text(text = stringResource(id = R.string.settings_title_open_cores_selection)) },
            subtitle = {
                Text(text = stringResource(id = R.string.settings_description_open_cores_selection))
            },
            onClick = { navController.navigateToRoute(MainRoute.SETTINGS_CORES_SELECTION) },
        )
        JunebugSettingsMenuLink(
            title = { Text(text = stringResource(id = R.string.settings_title_display_bios_info)) },
            subtitle = {
                Text(text = stringResource(id = R.string.settings_description_display_bios_info))
            },
            enabled = !indexingInProgress,
            onClick = { navController.navigateToRoute(MainRoute.SETTINGS_BIOS) },
        )
        JunebugSettingsMenuLink(
            title = { Text(text = stringResource(id = R.string.settings_title_advanced_settings)) },
            subtitle = {
                Text(text = stringResource(id = R.string.settings_description_advanced_settings))
            },
            onClick = { navController.navigateToRoute(MainRoute.SETTINGS_ADVANCED) },
        )
    }
}

@Composable
private fun InputSettings(navController: NavController) {
    JunebugCardSettingsGroup(
        title = { Text(text = stringResource(id = R.string.settings_category_input).uppercase()) },
    ) {
        JunebugSettingsList(
            state =
                indexPreferenceState(
                    R.string.pref_key_haptic_feedback_mode,
                    "press",
                    stringListResource(R.array.pref_key_haptic_feedback_mode_values),
                ),
            title = {
                Text(text = stringResource(id = R.string.settings_title_enable_touch_feedback))
            },
            items = stringListResource(R.array.pref_key_haptic_feedback_mode_display_names),
        )
        JunebugSettingsMenuLink(
            title = { Text(text = stringResource(id = R.string.settings_title_gamepad_settings)) },
            subtitle = {
                Text(text = stringResource(id = R.string.settings_description_gamepad_settings))
            },
            onClick = { navController.navigateToRoute(MainRoute.SETTINGS_INPUT_DEVICES) },
        )
    }
}

@Composable
private fun GeneralSettings() {
    val hdMode = booleanPreferenceState(R.string.pref_key_hd_mode, false)
    val immersiveMode = booleanPreferenceState(R.string.pref_key_enable_immersive_mode, false)

    JunebugCardSettingsGroup(
        title = { Text(text = stringResource(id = R.string.settings_category_general).uppercase()) },
    ) {
        JunebugSettingsSwitch(
            state = booleanPreferenceState(R.string.pref_key_autosave, true),
            title = { Text(text = stringResource(id = R.string.settings_title_enable_autosave)) },
            subtitle = { Text(text = stringResource(id = R.string.settings_description_enable_autosave)) },
            verticalPadding = 8.dp,
        )
        JunebugSettingsSwitch(
            state = immersiveMode,
            title = { Text(text = stringResource(id = R.string.settings_title_immersive_mode)) },
            subtitle = { Text(text = stringResource(id = R.string.settings_description_immersive_mode)) },
        )
        JunebugSettingsSwitch(
            state = hdMode,
            title = { Text(text = stringResource(id = R.string.settings_title_hd_mode)) },
            subtitle = { Text(text = stringResource(id = R.string.settings_description_hd_mode)) },
            verticalPadding = 8.dp,
        )
        JunebugSettingsSlider(
            enabled = hdMode.value,
            state =
                intPreferenceState(
                    key = stringResource(id = R.string.pref_key_hd_mode_quality),
                    default = 2,
                ),
            steps = 1,
            valueRange = 0f..2f,
            title = { Text(text = stringResource(R.string.settings_title_hd_quality)) },
            subtitle = { Text(text = stringResource(id = R.string.settings_description_hd_quality)) },
        )
        JunebugSettingsList(
            enabled = !hdMode.value,
            state =
                indexPreferenceState(
                    R.string.pref_key_shader_filter,
                    "auto",
                    stringListResource(R.array.pref_key_shader_filter_values).toList(),
                ),
            title = { Text(text = stringResource(id = R.string.display_filter)) },
            items = stringListResource(R.array.pref_key_shader_filter_display_names),
        )
        JunebugSettingsList(
            state =
                indexPreferenceState(
                    R.string.pref_key_viewport_alignment,
                    "center",
                    stringListResource(R.array.pref_key_viewport_alignment_values).toList(),
                ),
            title = { Text(text = stringResource(id = R.string.settings_title_viewport_alignment)) },
            items = stringListResource(R.array.pref_key_viewport_alignment_display_names),
        )
    }
}

@Composable
private fun RomsSettings(
    state: SettingsViewModel.State,
    onChangeFolder: () -> Unit,
    indexingInProgress: Boolean,
    scanInProgress: Boolean,
) {
    val context = LocalContext.current

    val currentDirectory = state.currentDirectory
    val emptyDirectory = stringResource(R.string.none)

    val currentDirectoryName =
        remember(state.currentDirectory) {
            runCatching {
                DocumentFile.fromTreeUri(context, Uri.parse(currentDirectory))?.name
            }.getOrNull() ?: emptyDirectory
        }

    JunebugCardSettingsGroup(title = { Text(text = stringResource(id = R.string.roms)) }) {
        JunebugSettingsMenuLink(
            title = { Text(text = stringResource(id = R.string.directory)) },
            trailingValue = { Text(text = currentDirectoryName) },
            onClick = { onChangeFolder() },
            enabled = !indexingInProgress,
        )
        if (scanInProgress) {
            JunebugSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.stop)) },
                onClick = { LibraryIndexScheduler.cancelLibrarySync(context) },
            )
        } else {
            JunebugSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.rescan)) },
                action = {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = Color(0xFFDEF67C),
                        modifier = Modifier.size(18.dp),
                    )
                },
                onClick = { LibraryIndexScheduler.scheduleLibrarySync(context) },
                enabled = !indexingInProgress,
            )
        }
    }
}
