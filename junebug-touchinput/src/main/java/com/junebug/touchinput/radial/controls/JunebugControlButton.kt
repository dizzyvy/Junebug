package com.junebug.touchinput.radial.controls

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.junebug.touchinput.radial.LocalJunebugPadTheme
import com.junebug.touchinput.radial.ui.JunebugButtonForeground
import com.junebug.touchinput.radial.ui.JunebugControlBackground
import gg.padkit.PadKitScope
import gg.padkit.controls.ControlButton
import gg.padkit.ids.Id
import gg.padkit.layouts.radial.secondarydials.LayoutRadialSecondaryDialsScope

context(PadKitScope, LayoutRadialSecondaryDialsScope)
@Composable
fun JunebugControlButton(
    modifier: Modifier = Modifier,
    id: Id.Key,
    label: String? = null,
    icon: Int? = null,
) {
    val theme = LocalJunebugPadTheme.current
    ControlButton(
        modifier = modifier.padding(theme.padding),
        id = id,
        foreground = { JunebugButtonForeground(pressed = it, icon = icon, label = label) },
        background = { JunebugControlBackground() },
    )
}
