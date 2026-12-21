package com.junebug.emulator.app.mobile.feature.settings.savesync

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.junebug.emulator.app.shared.library.PendingOperationsMonitor
import com.junebug.emulator.lib.library.CoreID
import com.junebug.emulator.lib.preferences.SharedPreferencesHelper
import com.junebug.emulator.lib.savesync.SaveSyncManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class SaveSyncSettingsViewModel(
    private val application: Application,
    private val saveSyncManager: SaveSyncManager,
) : ViewModel() {
    class Factory(
        private val application: Application,
        private val saveSyncManager: SaveSyncManager,
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SaveSyncSettingsViewModel(application, saveSyncManager) as T
        }
    }

    val saveSyncInProgress = PendingOperationsMonitor(getContext()).anySaveOperationInProgress()
    private val preferences = SharedPreferencesHelper.getSharedPreferences(getContext())
    private val lastSyncFailedKey = getContext().getString(com.junebug.emulator.lib.R.string.pref_key_last_save_sync_failed)
    private val mutableSaveSyncFailed = MutableStateFlow(preferences.getBoolean(lastSyncFailedKey, false))
    val saveSyncFailed = mutableSaveSyncFailed.asStateFlow()

    private val saveSyncFailedListener =
        SharedPreferences.OnSharedPreferenceChangeListener { sharedPreferences, key ->
            if (key == lastSyncFailedKey) {
                mutableSaveSyncFailed.value = sharedPreferences.getBoolean(lastSyncFailedKey, false)
            }
        }

    data class State(
        val isSupported: Boolean = false,
        val isConfigured: Boolean = false,
        val configInfo: String = "",
        val savesSpace: String = "",
        val lastSyncInfo: String = "",
        val coreNames: List<String> = emptyList(),
        val coreVisibleNames: List<String> = emptyList(),
        val provider: String = "",
        val settingsActivity: Class<out Activity>? = null,
    )

    private val mutableUiState = MutableStateFlow(State())
    val uiState = mutableUiState.asStateFlow()

    init {
        preferences.registerOnSharedPreferenceChangeListener(saveSyncFailedListener)
        refresh()
    }

    fun refresh() {
        mutableUiState.value = buildState()
    }

    override fun onCleared() {
        preferences.unregisterOnSharedPreferenceChangeListener(saveSyncFailedListener)
        super.onCleared()
    }

    private fun buildState(): State {
        return State(
            isSupported = saveSyncManager.isSupported(),
            isConfigured = saveSyncManager.isConfigured(),
            configInfo = saveSyncManager.getConfigInfo(),
            savesSpace = saveSyncManager.computeSavesSpace(),
            lastSyncInfo = saveSyncManager.getLastSyncInfo(),
            coreNames = computeCoreNames(),
            coreVisibleNames = computeCoreVisibleNames(),
            provider = saveSyncManager.getProvider(),
            settingsActivity = saveSyncManager.getSettingsActivity(),
        )
    }

    private fun computeCoreNames(): List<String> {
        return CoreID.values().map { it.coreName }
    }

    private fun computeCoreVisibleNames(): List<String> {
        val context = getContext()
        return CoreID.values().map { saveSyncManager.getDisplayNameForCore(context, it) }
    }

    private fun getContext(): Context {
        return application.applicationContext
    }
}
