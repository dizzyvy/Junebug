package com.junebug.emulator.app.mobile.feature.game

import androidx.compose.runtime.Composable
import com.junebug.emulator.app.mobile.feature.gamemenu.GameMenuActivity
import com.junebug.emulator.app.shared.game.BaseGameActivity
import com.junebug.emulator.app.shared.game.BaseGameScreenViewModel

class GameActivity : BaseGameActivity() {
    @Composable
    override fun GameScreen(viewModel: BaseGameScreenViewModel) {
        MobileGameScreen(viewModel)
    }

    override fun getDialogClass() = GameMenuActivity::class.java
}
