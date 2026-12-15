package com.junebug.touchinput.radial.layouts

import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import com.junebug.touchinput.radial.controls.JunebugControlButton
import com.junebug.touchinput.radial.controls.JunebugControlCross
import com.junebug.touchinput.radial.controls.JunebugControlFaceButtons
import com.junebug.touchinput.radial.layouts.shared.ComposeTouchLayouts
import com.junebug.touchinput.radial.layouts.shared.SecondaryButtonMenu
import com.junebug.touchinput.radial.layouts.shared.SecondaryButtonStart
import com.junebug.touchinput.radial.settings.TouchControllerSettingsManager
import com.junebug.touchinput.radial.ui.JunebugButtonForeground
import gg.padkit.PadKitScope
import gg.padkit.ids.Id
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

@Composable
fun PadKitScope.LynxLeft(
    modifier: Modifier = Modifier,
    settings: TouchControllerSettingsManager.Settings,
) {
    BaseLayoutLeft(
        settings = settings,
        modifier = modifier,
        primaryDial = { JunebugControlCross(id = Id.DiscreteDirection(ComposeTouchLayouts.MOTION_SOURCE_DPAD)) },
        secondaryDials = {
            JunebugControlButton(
                modifier = Modifier.radialPosition(120f),
                id = Id.Key(KeyEvent.KEYCODE_BUTTON_L1),
                label = "OPTION 1",
            )
            JunebugControlButton(
                modifier = Modifier.radialPosition(-120f),
                id = Id.Key(KeyEvent.KEYCODE_BUTTON_R1),
                label = "OPTION 2",
            )
        },
    )
}

@Composable
fun PadKitScope.LynxRight(
    modifier: Modifier = Modifier,
    settings: TouchControllerSettingsManager.Settings,
) {
    BaseLayoutRight(
        settings = settings,
        modifier = modifier,
        primaryDial = {
            JunebugControlFaceButtons(
                rotationInDegrees = -15f,
                ids =
                    persistentListOf(
                        Id.Key(KeyEvent.KEYCODE_BUTTON_A),
                        Id.Key(KeyEvent.KEYCODE_BUTTON_B),
                    ),
                idsForegrounds =
                    persistentMapOf<Id.Key, @Composable (State<Boolean>) -> Unit>(
                        Id.Key(KeyEvent.KEYCODE_BUTTON_A) to { JunebugButtonForeground(pressed = it, label = "A") },
                        Id.Key(KeyEvent.KEYCODE_BUTTON_B) to { JunebugButtonForeground(pressed = it, label = "B") },
                    ),
            )
        },
        secondaryDials = {
            SecondaryButtonStart()
            SecondaryButtonMenu(settings)
        },
    )
}
