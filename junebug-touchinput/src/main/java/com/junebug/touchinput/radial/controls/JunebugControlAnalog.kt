package com.junebug.touchinput.radial.controls

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.junebug.touchinput.radial.LocalJunebugPadTheme
import com.junebug.touchinput.radial.ui.JunebugButtonForeground
import com.junebug.touchinput.radial.ui.JunebugControlBackground
import gg.padkit.PadKitScope
import gg.padkit.controls.ControlAnalog
import gg.padkit.ids.Id

context(PadKitScope)
@Composable
fun JunebugControlAnalog(
    modifier: Modifier = Modifier,
    analogPressId: Id.Key? = null,
    id: Id.ContinuousDirection,
) {
    val theme = LocalJunebugPadTheme.current
    Box(
        modifier = modifier.padding(theme.padding),
        contentAlignment = Alignment.Center,
    ) {
        ControlAnalog(
            id = id,
            analogPressId = analogPressId,
            background = {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) { JunebugControlBackground(Modifier.fillMaxSize(0.8f)) }
            },
            foreground = { JunebugButtonForeground(pressed = it) },
        )
    }
}
