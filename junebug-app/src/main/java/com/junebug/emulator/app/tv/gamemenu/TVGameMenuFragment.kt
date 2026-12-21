package com.junebug.emulator.app.tv.gamemenu

import android.os.Bundle
import android.view.View
import androidx.leanback.preference.LeanbackPreferenceFragmentCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.junebug.emulator.R
import com.junebug.emulator.app.shared.coreoptions.CoreOptionsPreferenceHelper
import com.junebug.emulator.app.shared.coreoptions.JunebugCoreOption
import com.junebug.emulator.app.shared.gamemenu.GameMenuHelper
import com.junebug.emulator.app.shared.input.InputDeviceManager
import com.junebug.emulator.common.coroutines.launchOnState
import com.junebug.emulator.common.coroutines.safeCollect
import com.junebug.emulator.lib.bios.BiosManager
import com.junebug.emulator.lib.library.GameSystem
import com.junebug.emulator.lib.library.SystemCoreConfig
import com.junebug.emulator.lib.library.db.entity.Game
import com.junebug.emulator.lib.preferences.SharedPreferencesHelper
import com.junebug.emulator.lib.saves.StatesManager
import com.junebug.emulator.lib.saves.StatesPreviewManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TVGameMenuFragment(
    private val statesManager: StatesManager,
    private val statesPreviewManager: StatesPreviewManager,
    private val inputDeviceManager: InputDeviceManager,
    private val biosManager: BiosManager,
    private val game: Game,
    private val systemCoreConfig: SystemCoreConfig,
    private val coreOptions: Array<JunebugCoreOption>,
    private val advancedCoreOptions: Array<JunebugCoreOption>,
    private val numDisks: Int,
    private val currentDisk: Int,
    private val audioEnabled: Boolean,
    private val fastForwardEnabled: Boolean,
    private val fastForwardSupported: Boolean,
) : LeanbackPreferenceFragmentCompat() {
    override fun onCreatePreferences(
        savedInstanceState: Bundle?,
        rootKey: String?,
    ) {
        preferenceManager.preferenceDataStore =
            SharedPreferencesHelper.getSharedPreferencesDataStore(requireContext())
        setPreferencesFromResource(R.xml.tv_game_settings, rootKey)
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)

        GameMenuHelper.setupAudioOption(preferenceScreen, audioEnabled)
        setupReadinessSummary()
        GameMenuHelper.setupFastForwardOption(preferenceScreen, fastForwardEnabled, fastForwardSupported)
        GameMenuHelper.setupSaveOption(preferenceScreen, systemCoreConfig)

        if (numDisks > 1) {
            GameMenuHelper.setupChangeDiskOption(activity, preferenceScreen, currentDisk, numDisks)
        }

        launchOnState(Lifecycle.State.CREATED) {
            initializeLoadAndSave()
        }

        launchOnState(Lifecycle.State.CREATED) {
            initializeControllers()
        }
    }

    private fun setupReadinessSummary() {
        val system = GameSystem.findById(game.systemId)
        val readinessPreference = Preference(requireContext()).apply {
            title = getString(R.string.system_readiness_title)
            summary = getString(R.string.system_readiness_checking)
            order = 0
            isPersistent = false
            preferenceScreen.addPreference(this)
        }
        viewLifecycleOwner.lifecycleScope.launch {
            val missingBios =
                withContext(Dispatchers.IO) {
                    biosManager.getMissingBiosFiles(systemCoreConfig, game)
                }
            readinessPreference.summary =
                buildList {
                    add(getString(R.string.system_readiness_selected_core, systemCoreConfig.coreID.coreDisplayName))
                    add(getString(R.string.system_readiness_formats, system.supportedExtensions.joinToString()))
                    add(
                        if (missingBios.isEmpty()) {
                            getString(R.string.system_readiness_bios_present)
                        } else {
                            getString(R.string.system_readiness_bios_missing, missingBios.joinToString())
                        },
                    )
                    add(getString(R.string.system_readiness_launch_check))
                }.joinToString("\n")
        }
    }

    private suspend fun initializeControllers() {
        inputDeviceManager.getGamePadsObservable()
            .safeCollect { setupCoreOptions(it.size) }
    }

    private fun setupCoreOptions(connectedGamePads: Int) {
        val coreOptionsScreen =
            findPreference<PreferenceScreen>(GameMenuHelper.SECTION_CORE_OPTIONS)
                ?: return

        coreOptionsScreen.removeAll()

        CoreOptionsPreferenceHelper.addPreferences(
            coreOptionsScreen,
            game.systemId,
            coreOptions.toList(),
            advancedCoreOptions.toList(),
        )

        CoreOptionsPreferenceHelper.addControllers(
            coreOptionsScreen,
            game.systemId,
            systemCoreConfig.coreID,
            connectedGamePads,
            systemCoreConfig.controllerConfigs,
        )
    }

    private suspend fun initializeLoadAndSave() {
        val saveScreen = findPreference<PreferenceScreen>(GameMenuHelper.SECTION_SAVE_GAME)
        val loadScreen = findPreference<PreferenceScreen>(GameMenuHelper.SECTION_LOAD_GAME)

        saveScreen?.isEnabled = systemCoreConfig.statesSupported
        loadScreen?.isEnabled = systemCoreConfig.statesSupported

        val slotsInfo = statesManager.getSavedSlotsInfo(game, systemCoreConfig.coreID)

        slotsInfo.forEachIndexed { index, saveInfo ->
            val bitmap =
                GameMenuHelper.getSaveStateBitmap(
                    requireContext(),
                    statesPreviewManager,
                    saveInfo,
                    game,
                    systemCoreConfig.coreID,
                    index,
                )

            if (saveScreen != null) {
                GameMenuHelper.addSavePreference(saveScreen, index, saveInfo, bitmap)
            }

            if (loadScreen != null) {
                GameMenuHelper.addLoadPreference(loadScreen, index, saveInfo, bitmap)
            }
        }
    }

    override fun onPreferenceTreeClick(preference: Preference): Boolean {
        if (GameMenuHelper.onPreferenceTreeClicked(activity, preference)) {
            return true
        }
        return super.onPreferenceTreeClick(preference)
    }

    @dagger.Module
    class Module
}
