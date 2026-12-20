package com.junebug.emulator.app.tv.main

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import com.junebug.emulator.R
import com.junebug.emulator.app.mobile.feature.shortcuts.ShortcutsGenerator
import com.junebug.emulator.app.shared.GameInteractor
import com.junebug.emulator.app.shared.game.BaseGameActivity
import com.junebug.emulator.app.shared.game.GameLauncher
import com.junebug.emulator.app.shared.main.BusyActivity
import com.junebug.emulator.app.shared.main.GameLaunchTaskHandler
import com.junebug.emulator.app.tv.channel.ChannelUpdateWork
import com.junebug.emulator.app.tv.favorites.TVFavoritesFragment
import com.junebug.emulator.app.tv.games.TVGamesFragment
import com.junebug.emulator.app.tv.home.TVHomeFragment
import com.junebug.emulator.app.tv.search.TVSearchFragment
import com.junebug.emulator.app.tv.shared.BaseTVActivity
import com.junebug.emulator.app.tv.shared.TVHelper
import com.junebug.emulator.common.coroutines.launchOnState
import com.junebug.emulator.common.coroutines.safeCollect
import com.junebug.emulator.common.coroutines.safeLaunch
import com.junebug.emulator.lib.injection.PerActivity
import com.junebug.emulator.lib.injection.PerFragment
import com.junebug.emulator.lib.library.covers.CustomCoverManager
import com.junebug.emulator.lib.library.db.JunebugDatabase
import com.junebug.emulator.lib.library.db.entity.Game
import dagger.Provides
import dagger.android.ContributesAndroidInjector
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import javax.inject.Inject

@OptIn(DelicateCoroutinesApi::class)
class MainTVActivity : BaseTVActivity(), BusyActivity {
    @Inject
    lateinit var gameInteractor: GameInteractor

    @Inject
    lateinit var gameLaunchTaskHandler: GameLaunchTaskHandler

    var mainViewModel: MainTVViewModel? = null
    private var pendingCustomCoverGame: Game? = null
    private val customCoverPicker =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            val game = pendingCustomCoverGame
            pendingCustomCoverGame = null
            if (uri != null && game != null) {
                gameInteractor.onSetCustomCoverUri(game, uri.toString())
            }
        }

    override fun activity(): Activity = this

    fun pickCustomCover(game: Game) {
        pendingCustomCoverGame = game
        customCoverPicker.launch(arrayOf("image/*"))
    }

    override fun isBusy(): Boolean = mainViewModel?.inProgress?.value ?: false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tv_main)

        val factory = MainTVViewModel.Factory(applicationContext)
        mainViewModel = ViewModelProvider(this, factory).get(MainTVViewModel::class.java)

        launchOnState(Lifecycle.State.CREATED) {
            mainViewModel?.inProgress?.safeCollect {
                findViewById<View>(R.id.tv_loading).isVisible = it
            }
        }

        ensureLegacyStoragePermissionsIfNeeded()
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?,
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        when (requestCode) {
            BaseGameActivity.REQUEST_PLAY_GAME -> {
                GlobalScope.safeLaunch {
                    gameLaunchTaskHandler.handleGameFinish(false, this@MainTVActivity, resultCode, data)
                    ChannelUpdateWork.enqueue(applicationContext)
                }
            }
        }
    }

    private fun ensureLegacyStoragePermissionsIfNeeded() {
        if (TVHelper.isSAFSupported(this) || hasLegacyPermissions()) {
            return
        }

        val requestPermission = ActivityResultContracts.RequestPermission()
        val requestPermissionLauncher =
            registerForActivityResult(requestPermission) { isGranted ->
                if (!isGranted) {
                    finish()
                }
            }
        requestPermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    private fun hasLegacyPermissions(): Boolean {
        val result = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
        return result == PackageManager.PERMISSION_GRANTED
    }

    @dagger.Module
    abstract class Module {
        @PerFragment
        @ContributesAndroidInjector(modules = [TVHomeFragment.Module::class])
        abstract fun tvHomeFragment(): TVHomeFragment

        @PerFragment
        @ContributesAndroidInjector(modules = [TVGamesFragment.Module::class])
        abstract fun tvGamesFragment(): TVGamesFragment

        @PerFragment
        @ContributesAndroidInjector(modules = [TVSearchFragment.Module::class])
        abstract fun tvSearchFragment(): TVSearchFragment

        @PerFragment
        @ContributesAndroidInjector(modules = [TVFavoritesFragment.Module::class])
        abstract fun tvFavoritesFragment(): TVFavoritesFragment

        @dagger.Module
        companion object {
            @Provides
            @PerActivity
            @JvmStatic
            fun gameInteractor(
                activity: MainTVActivity,
                junebugDb: JunebugDatabase,
                shortcutsGenerator: ShortcutsGenerator,
                gameLauncher: GameLauncher,
                customCoverManager: CustomCoverManager,
            ) =
                GameInteractor(
                    activity,
                    junebugDb,
                    true,
                    shortcutsGenerator,
                    gameLauncher,
                    customCoverManager,
                    activity::pickCustomCover,
                )
        }
    }
}
