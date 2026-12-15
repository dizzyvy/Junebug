package com.junebug.touchinput.radial.layouts

import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import com.junebug.touchinput.radial.controls.JunebugControlButton
import com.junebug.touchinput.radial.controls.JunebugControlCross
import com.junebug.touchinput.radial.controls.JunebugControlFaceButtons
import com.junebug.touchinput.radial.layouts.shared.ComposeTouchLayouts
import com.junebug.touchinput.radial.layouts.shared.SecondaryAnalogLeft
import com.junebug.touchinput.radial.layouts.shared.SecondaryButtonL
import com.junebug.touchinput.radial.layouts.shared.SecondaryButtonMenu
import com.junebug.touchinput.radial.layouts.shared.SecondaryButtonMenuPlaceholder
import com.junebug.touchinput.radial.layouts.shared.SecondaryButtonR
import com.junebug.touchinput.radial.layouts.shared.SecondaryButtonStart
import com.junebug.touchinput.radial.settings.TouchControllerSettingsManager
import com.junebug.touchinput.radial.ui.JunebugButtonForeground
import com.junebug.touchinput.radial.ui.JunebugCrossForegroundAlternate
import gg.padkit.PadKitScope
import gg.padkit.ids.Id
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

@Composable
fun PadKitScope.N64Left(
    modifier: Modifier = Modifier,
    settings: TouchControllerSettingsManager.Settings,
) {
    BaseLayoutLeft(
        settings = settings,
        modifier = modifier,
        primaryDial = { JunebugControlCross(id = Id.DiscreteDirection(ComposeTouchLayouts.MOTION_SOURCE_DPAD)) },
        secondaryDials = {
            SecondaryAnalogLeft()
            SecondaryButtonL()
            JunebugControlButton(
                modifier = Modifier.radialPosition(60f),
                id = Id.Key(KeyEvent.KEYCODE_BUTTON_L2),
                label = "Z",
            )
            SecondaryButtonMenuPlaceholder(settings)
        },
    )
}

@Composable
fun PadKitScope.N64Right(
    modifier: Modifier = Modifier,
    settings: TouchControllerSettingsManager.Settings,
) {
    BaseLayoutRight(
        settings = settings,
        modifier = modifier,
        primaryDial = {
            JunebugControlFaceButtons(
                rotationInDegrees = 90f,
                ids =
                    persistentListOf(
                        Id.Key(KeyEvent.KEYCODE_BUTTON_B),
                        Id.Key(KeyEvent.KEYCODE_BUTTON_Y),
                        Id.Key(KeyEvent.KEYCODE_BUTTON_L2),
                    ),
                idsForegrounds =
                    persistentMapOf<Id.Key, @Composable (State<Boolean>) -> Unit>(
                        Id.Key(KeyEvent.KEYCODE_BUTTON_B) to { JunebugButtonForeground(pressed = it, label = "A") },
                        Id.Key(KeyEvent.KEYCODE_BUTTON_Y) to { JunebugButtonForeground(pressed = it, label = "B") },
                        Id.Key(KeyEvent.KEYCODE_BUTTON_L2) to { JunebugButtonForeground(pressed = it, label = "Z") },
                    ),
            )
        },
        secondaryDials = {
            SecondaryButtonR()
            SecondaryButtonStart(position = 2)
            JunebugControlCross(
                modifier =
                    Modifier
                        .radialPosition(+80f - 180f)
                        .radialScale(2.0f),
                id = Id.DiscreteDirection(ComposeTouchLayouts.MOTION_SOURCE_RIGHT_STICK),
                allowDiagonals = false,
                foreground = { JunebugCrossForegroundAlternate(it) },
            )
            SecondaryButtonMenu(settings)
        },
    )
}
