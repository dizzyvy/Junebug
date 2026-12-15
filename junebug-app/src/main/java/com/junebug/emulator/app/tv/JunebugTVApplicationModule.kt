package com.junebug.emulator.app.tv

import com.junebug.emulator.app.tv.folderpicker.TVFolderPickerActivity
import com.junebug.emulator.app.tv.folderpicker.TVFolderPickerLauncher
import com.junebug.emulator.app.tv.game.TVGameActivity
import com.junebug.emulator.app.tv.gamemenu.TVGameMenuActivity
import com.junebug.emulator.app.tv.input.TVGamePadBindingActivity
import com.junebug.emulator.app.tv.input.TVGamePadShortcutBindingActivity
import com.junebug.emulator.app.tv.main.MainTVActivity
import com.junebug.emulator.app.tv.settings.TVSettingsActivity
import com.junebug.emulator.lib.injection.PerActivity
import dagger.Module
import dagger.android.ContributesAndroidInjector

@Module
abstract class JunebugTVApplicationModule {
    @PerActivity
    @ContributesAndroidInjector(modules = [MainTVActivity.Module::class])
    abstract fun tvMainActivity(): MainTVActivity

    @PerActivity
    @ContributesAndroidInjector
    abstract fun tvGameActivity(): TVGameActivity

    @PerActivity
    @ContributesAndroidInjector
    abstract fun tvGameMenuActivity(): TVGameMenuActivity

    @PerActivity
    @ContributesAndroidInjector
    abstract fun tvFolderPickerLauncher(): TVFolderPickerLauncher

    @PerActivity
    @ContributesAndroidInjector
    abstract fun tvFolderPickerActivity(): TVFolderPickerActivity

    @PerActivity
    @ContributesAndroidInjector
    abstract fun tvGamePadBindingActivity(): TVGamePadBindingActivity

    @PerActivity
    @ContributesAndroidInjector
    abstract fun tvGamePadShortcutBindingActivity(): TVGamePadShortcutBindingActivity

    @PerActivity
    @ContributesAndroidInjector(modules = [TVSettingsActivity.Module::class])
    abstract fun tvSettingsActivity(): TVSettingsActivity
}
