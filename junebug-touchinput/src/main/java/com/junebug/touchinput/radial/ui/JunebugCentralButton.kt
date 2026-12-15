package com.junebug.touchinput.radial.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import com.junebug.touchinput.radial.LocalJunebugPadTheme

@Composable
fun JunebugCentralButton(
    pressedState: State<Boolean>,
    label: String? = null,
) {
    val theme = LocalJunebugPadTheme.current
    Box(modifier = Modifier.padding(theme.padding)) {
        JunebugControlBackground()
        JunebugButtonForeground(
            pressed = pressedState,
            label = label,
        )
    }
}
