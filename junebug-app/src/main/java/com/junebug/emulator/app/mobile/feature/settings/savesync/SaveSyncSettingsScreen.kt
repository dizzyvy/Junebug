package com.junebug.emulator.app.mobile.feature.settings.savesync

import android.content.Intent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import com.junebug.emulator.R
import com.junebug.emulator.app.shared.savesync.SaveSyncWork
import com.junebug.emulator.app.utils.android.ComposableLifecycle
import com.junebug.emulator.app.utils.android.settings.JunebugCardSettingsGroup
import com.junebug.emulator.app.utils.android.settings.JunebugSettingsListMultiSelect
import com.junebug.emulator.app.utils.android.settings.JunebugSettingsMenuLink
import com.junebug.emulator.app.utils.android.settings.JunebugSettingsPage
import com.junebug.emulator.app.utils.android.settings.JunebugSettingsSwitch
import com.junebug.emulator.app.utils.android.settings.booleanPreferenceState
import com.junebug.emulator.app.utils.android.settings.stringsSetPreferenceState

@Composable
fun SaveSyncSettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SaveSyncSettingsViewModel,
) {
    val context = LocalContext.current

    ComposableLifecycle { _, event ->
        if (event == Lifecycle.Event.ON_RESUME) viewModel.refresh()
    }

    val saveSyncState =
        viewModel.uiState
            .collectAsState()
            .value

    val isSyncInProgress =
        viewModel.saveSyncInProgress
            .collectAsState(true)
            .value
    val saveSyncFailed = viewModel.saveSyncFailed.collectAsState(false).value

    JunebugSettingsPage(modifier = modifier.fillMaxSize()) {
        JunebugCardSettingsGroup {
            when {
                !saveSyncState.isSupported ->
                    Text(
                        text = stringResource(R.string.settings_save_sync_not_supported),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier =
                            Modifier
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                                .semantics { liveRegion = LiveRegionMode.Polite },
                    )
                isSyncInProgress ->
                    Text(
                        text = stringResource(R.string.settings_save_sync_in_progress),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier =
                            Modifier
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                                .semantics { liveRegion = LiveRegionMode.Polite },
                    )
                saveSyncFailed ->
                    Text(
                        text = stringResource(R.string.settings_save_sync_failed),
                        color = MaterialTheme.colorScheme.error,
                        modifier =
                            Modifier
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                                .semantics { liveRegion = LiveRegionMode.Polite },
                    )
            }
            if (saveSyncState.isSupported) {
                JunebugSettingsMenuLink(
                    title = {
                        Text(
                            text =
                                stringResource(
                                    id = R.string.settings_save_sync_configure,
                                    saveSyncState.provider,
                                ),
                        )
                    },
                    subtitle = { Text(text = saveSyncState.configInfo) },
                    enabled = saveSyncState.settingsActivity != null && !isSyncInProgress,
                    onClick = {
                        saveSyncState.settingsActivity?.let { activity ->
                            context.startActivity(Intent(context, activity))
                        }
                    },
                )
            }
            JunebugSettingsSwitch(
                state = booleanPreferenceState(R.string.pref_key_save_sync_enable, default = false),
                title = { Text(text = stringResource(id = R.string.settings_save_sync_include_saves)) },
                subtitle = {
                    Text(
                        text =
                            stringResource(
                                id = R.string.settings_save_sync_include_saves_description,
                                saveSyncState.savesSpace,
                            ),
                    )
                },
                enabled = saveSyncState.isSupported && saveSyncState.isConfigured && !isSyncInProgress,
            )
            JunebugSettingsListMultiSelect(
                state =
                    stringsSetPreferenceState(
                        stringResource(R.string.pref_key_save_sync_cores),
                        emptySet(),
                    ),
                title = { Text(text = stringResource(id = R.string.settings_save_sync_include_states)) },
                subtitle = { Text(text = stringResource(id = R.string.settings_save_sync_include_states_description)) },
                entryValues = saveSyncState.coreNames,
                entries = saveSyncState.coreVisibleNames,
                enabled = saveSyncState.isSupported && saveSyncState.isConfigured && !isSyncInProgress,
                confirmButton = stringResource(id = R.string.ok),
            )
            JunebugSettingsSwitch(
                state = booleanPreferenceState(R.string.pref_key_save_sync_auto, default = false),
                title = { Text(text = stringResource(id = R.string.settings_save_sync_enable_auto)) },
                subtitle = { Text(text = stringResource(id = R.string.settings_save_sync_enable_auto_description)) },
                enabled = saveSyncState.isSupported && saveSyncState.isConfigured && !isSyncInProgress,
            )
            JunebugSettingsMenuLink(
                title = { Text(text = stringResource(id = R.string.settings_save_sync_refresh)) },
                subtitle = {
                    Text(
                        text =
                            stringResource(
                                id = R.string.settings_save_sync_refresh_description,
                                saveSyncState.lastSyncInfo,
                            ),
                    )
                },
                enabled = saveSyncState.isSupported && saveSyncState.isConfigured && !isSyncInProgress,
                onClick = { SaveSyncWork.enqueueManualWork(context) },
            )
        }
    }
}
