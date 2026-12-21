package com.junebug.emulator.app.tv.settings

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.InputDevice
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.leanback.preference.LeanbackPreferenceFragmentCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.junebug.emulator.R
import com.junebug.emulator.app.shared.input.InputDeviceManager
import com.junebug.emulator.app.shared.library.PendingOperationsMonitor
import com.junebug.emulator.app.shared.settings.SaveSyncPreferences
import com.junebug.emulator.app.shared.settings.SettingsInteractor
import com.junebug.emulator.common.coroutines.launchOnState
import com.junebug.emulator.common.coroutines.safeCollect
import com.junebug.emulator.common.kotlin.NTuple2
import com.junebug.emulator.lib.library.db.JunebugDatabase
import com.junebug.emulator.lib.preferences.SharedPreferencesHelper
import com.junebug.emulator.lib.saves.PortableBackup
import com.junebug.emulator.lib.savesync.SaveSyncManager
import dagger.android.support.AndroidSupportInjection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

class TVSettingsFragment : LeanbackPreferenceFragmentCompat() {
    @Inject
    lateinit var settingsInteractor: SettingsInteractor

    @Inject
    lateinit var biosPreferences: BiosPreferences

    @Inject
    lateinit var gamePadPreferencesHelper: GamePadPreferencesHelper

    @Inject
    lateinit var inputDeviceManager: InputDeviceManager

    @Inject
    lateinit var coresSelectionPreferences: CoresSelectionPreferences

    @Inject
    lateinit var saveSyncManager: SaveSyncManager

    @Inject
    lateinit var portableBackup: PortableBackup

    @Inject
    lateinit var junebugDb: JunebugDatabase

    lateinit var saveSyncPreferences: SaveSyncPreferences
    private var backupJob: Job? = null
    private var pendingBackup: PortableBackup.ValidatedBackup? = null
    private var restoringBackup = false
    private var recoveryJournals: List<String> = emptyList()

    private val requestCreateBackup = 7201
    private val requestOpenBackup = 7202

    override fun onAttach(context: Context) {
        AndroidSupportInjection.inject(this)

        saveSyncPreferences = SaveSyncPreferences(saveSyncManager)

        super.onAttach(context)
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)

        launchOnState(Lifecycle.State.CREATED) {
            val gamePadStatus =
                combine(
                    inputDeviceManager.getGamePadsObservable(),
                    inputDeviceManager.getEnabledInputsObservable(),
                    ::NTuple2,
                )

            gamePadStatus
                .distinctUntilChanged()
                .collect { (pads, enabledPads) -> addGamePadBindingsScreen(pads, enabledPads) }
        }

        refreshRecoveryPreference()

        launchOnState(Lifecycle.State.RESUMED) {
            inputDeviceManager.getEnabledInputsObservable()
                .distinctUntilChanged()
                .collect { refreshGamePadBindingsScreen(it) }
        }

        launchOnState(Lifecycle.State.RESUMED) {
            getSaveSyncScreen()?.let { screen ->
                PendingOperationsMonitor(requireContext())
                    .anySaveOperationInProgress()
                    .safeCollect { syncInProgress ->
                        saveSyncPreferences.updatePreferences(screen, syncInProgress)
                    }
            }
        }
    }

    override fun onCreatePreferences(
        savedInstanceState: Bundle?,
        rootKey: String?,
    ) {
        preferenceManager.preferenceDataStore =
            SharedPreferencesHelper.getSharedPreferencesDataStore(requireContext())
        setPreferencesFromResource(R.xml.tv_settings, rootKey)

        getCoresSelectionScreen()?.let {
            coresSelectionPreferences.addCoresSelectionPreferences(it)
        }

        getBiosInfoPreferenceScreen()?.let {
            biosPreferences.addBiosPreferences(it)
        }

        getAdvancedSettingsPreferenceScreen()?.let {
            AdvancedSettingsPreferences.updateCachePreferences(it)
        }

        getSaveSyncScreen()?.let {
            if (saveSyncManager.isSupported()) {
                saveSyncPreferences.addSaveSyncPreferences(it)
            }
            it.isVisible = saveSyncManager.isSupported()
        }
    }

    override fun onResume() {
        super.onResume()
        refreshSaveSyncScreen()
        refreshRecoveryPreference()
    }

    override fun onDestroy() {
        if (!restoringBackup) pendingBackup?.close()
        pendingBackup = null
        backupJob?.cancel()
        super.onDestroy()
    }

    private fun getGamePadPreferenceScreen(): PreferenceScreen? {
        return findPreference(resources.getString(R.string.pref_key_open_gamepad_settings))
    }

    private fun getSaveSyncScreen(): PreferenceScreen? {
        return findPreference(resources.getString(R.string.pref_key_open_save_sync_settings))
    }

    private fun getCoresSelectionScreen(): PreferenceScreen? {
        return findPreference(resources.getString(R.string.pref_key_open_cores_selection))
    }

    private fun getBiosInfoPreferenceScreen(): PreferenceScreen? {
        return findPreference(resources.getString(R.string.pref_key_display_bios_info))
    }

    private fun getAdvancedSettingsPreferenceScreen(): PreferenceScreen? {
        return findPreference(resources.getString(R.string.pref_key_advanced_settings))
    }

    private fun addGamePadBindingsScreen(
        gamePads: List<InputDevice>,
        enabledGamePads: List<InputDevice>,
    ) {
        lifecycleScope.launch {
            getGamePadPreferenceScreen()?.let {
                it.removeAll()
                gamePadPreferencesHelper.addGamePadsPreferencesToScreen(
                    it.context,
                    it,
                    gamePads,
                    enabledGamePads,
                )
            }
        }
    }

    private fun refreshGamePadBindingsScreen(enabledGamePads: List<InputDevice>) {
        lifecycleScope.launch {
            getGamePadPreferenceScreen()?.let {
                gamePadPreferencesHelper.refreshGamePadsPreferencesToScreen(it, enabledGamePads)
            }
        }
    }

    private fun refreshSaveSyncScreen() {
        getSaveSyncScreen()?.let {
            saveSyncPreferences.updatePreferences(it, false)
        }
    }

    override fun onPreferenceTreeClick(preference: Preference): Boolean {
        if (saveSyncPreferences.onPreferenceTreeClick(activity, preference)) {
            return true
        }

        when (preference.key) {
            getString(R.string.pref_key_portable_backup) -> {
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.portable_backup_title)
                    .setItems(
                        arrayOf(
                            getString(R.string.portable_backup_export),
                            getString(R.string.portable_backup_import),
                        ),
                    ) { _, which ->
                        if (which == 0) launchCreateBackupPicker() else launchOpenBackupPicker()
                    }
                    .show()
                return true
            }
            getString(R.string.pref_key_portable_recovery) -> {
                showRecoveryChoices()
                return true
            }
            getString(R.string.pref_key_reset_gamepad_bindings) ->
                lifecycleScope.launch {
                    handleResetGamePadBindings()
                }
            getString(R.string.pref_key_reset_settings) -> handleResetSettings()
        }
        return super.onPreferenceTreeClick(preference)
    }

    private fun launchCreateBackupPicker() {
        val intent =
            Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/zip"
                putExtra(Intent.EXTRA_TITLE, "junebug-save-backup.zip")
            }
        startActivityForResult(intent, requestCreateBackup)
    }

    private fun launchOpenBackupPicker() {
        val intent =
            Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/zip"
            }
        startActivityForResult(intent, requestOpenBackup)
    }

    @Deprecated("Handled for Android's document picker")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?,
    ) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != android.app.Activity.RESULT_OK) return
        val uri = data?.data ?: return
        when (requestCode) {
            requestCreateBackup -> runBackupOperation {
                val output =
                    requireContext().contentResolver.openOutputStream(uri)
                        ?: error("Could not open the selected destination")
                portableBackup.export(junebugDb.gameDao().selectAll(), output)
                showResult(getString(R.string.portable_backup_export_complete))
            }
            requestOpenBackup -> runBackupOperation {
                val input =
                    requireContext().contentResolver.openInputStream(uri)
                        ?: error("Could not read the selected backup")
                val backup = portableBackup.inspect(input, junebugDb.gameDao().selectAll())
                if (backup.conflicts.isEmpty()) {
                    applyBackup(backup, emptySet())
                } else {
                    pendingBackup = backup
                    showConflictChoices(backup)
                }
            }
        }
    }

    private fun runBackupOperation(block: suspend () -> Unit) {
        if (backupJob?.isActive == true) return
        val dialog =
            AlertDialog.Builder(requireContext())
                .setMessage(R.string.portable_backup_busy)
                .setNegativeButton(R.string.portable_backup_cancel) { _, _ -> backupJob?.cancel() }
                .create()
        dialog.setOnCancelListener { backupJob?.cancel() }
        dialog.show()
        backupJob = lifecycleScope.launch {
            try {
                block()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val invalidArchive =
                    error.message == "Backup manifest is missing" ||
                        error.message?.startsWith("Unsupported backup version") == true ||
                        error.message == "This archive was not created by Junebug"
                showResult(
                    if (invalidArchive) {
                        getString(R.string.portable_backup_invalid_archive)
                    } else {
                        error.message ?: getString(R.string.portable_backup_failed)
                    },
                )
            } finally {
                dialog.dismiss()
            }
        }
    }

    private fun showConflictChoices(backup: PortableBackup.ValidatedBackup) {
        val conflicts = backup.conflicts
        val checked = BooleanArray(conflicts.size)
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.portable_backup_conflicts_title)
            .setMessage(R.string.portable_backup_conflicts_description)
            .setMultiChoiceItems(conflicts.toTypedArray(), checked) { _, which, isChecked ->
                checked[which] = isChecked
            }
            .setPositiveButton(R.string.portable_backup_restore_selected) { _, _ ->
                val selected = conflicts.indices.filter { checked[it] }.map { conflicts[it] }.toSet()
                runBackupOperation { applyBackup(backup, selected) }
            }
            .setNegativeButton(R.string.portable_backup_cancel) { _, _ ->
                backup.close()
                pendingBackup = null
            }
            .setOnCancelListener {
                backup.close()
                pendingBackup = null
            }
            .show()
    }

    private suspend fun applyBackup(
        backup: PortableBackup.ValidatedBackup,
        replacements: Set<String>,
    ) {
        restoringBackup = true
        try {
            when (val result = portableBackup.restore(backup, replacements)) {
                is PortableBackup.RestoreResult.Success ->
                    showResult(
                        getString(
                            R.string.portable_backup_restore_complete,
                            result.restored,
                            result.keptExisting,
                        ),
                    )
                is PortableBackup.RestoreResult.Failure -> showResult(result.message)
                is PortableBackup.RestoreResult.RecoveryRequired ->
                    showResult(
                        getString(R.string.portable_backup_recovery_required, result.journalPath),
                    )
            }
            refreshRecoveryPreference()
        } finally {
            restoringBackup = false
            backup.close()
            pendingBackup = null
        }
    }

    private fun showResult(message: String) {
        if (!isAdded) return
        AlertDialog.Builder(requireContext())
            .setMessage(message)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun refreshRecoveryPreference() {
        lifecycleScope.launch {
            recoveryJournals = portableBackup.pendingRecoveryJournals()
            findPreference<Preference>(getString(R.string.pref_key_portable_recovery))?.isVisible =
                recoveryJournals.isNotEmpty()
        }
    }

    private fun showRecoveryChoices() {
        val journal = recoveryJournals.firstOrNull() ?: return
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.portable_backup_recovery_action)
            .setMessage(R.string.portable_backup_recovery_prompt)
            .setPositiveButton(R.string.portable_backup_restore_selected) { _, _ ->
                runBackupOperation {
                    when (val result = portableBackup.recover(journal)) {
                        PortableBackup.RecoveryResult.Success ->
                            showResult(getString(R.string.portable_backup_recovery_complete))
                        is PortableBackup.RecoveryResult.Failure -> showResult(result.message)
                    }
                    refreshRecoveryPreference()
                }
            }
            .setNegativeButton(R.string.portable_backup_cancel, null)
            .show()
    }

    private suspend fun handleResetGamePadBindings() {
        inputDeviceManager.resetAllBindings()
        refreshGamePadBindingsScreen(inputDeviceManager.getGamePadsObservable().first())
    }

    private fun handleResetSettings() {
        settingsInteractor.resetAllSettings()
        activity?.finish()
    }

    @dagger.Module
    class Module
}
