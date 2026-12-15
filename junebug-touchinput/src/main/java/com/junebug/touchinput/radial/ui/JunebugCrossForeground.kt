package com.junebug.touchinput.radial.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import com.junebug.touchinput.radial.LocalJunebugPadTheme
import gg.padkit.ui.DefaultCrossForeground

@Composable
fun JunebugCrossForeground(
    allowDiagonals: Boolean,
    directionState: State<Offset>,
) {
    DefaultCrossForeground(
        modifier = Modifier.fillMaxSize(),
        directionState = directionState,
        allowDiagonals = allowDiagonals,
        leftDial = {
            JunebugCrossButton(it, Icons.Default.KeyboardArrowLeft)
        },
        rightDial = {
            JunebugCrossButton(it, Icons.Default.KeyboardArrowRight)
        },
        topDial = {
            JunebugCrossButton(it, Icons.Default.KeyboardArrowUp)
        },
        bottomDial = {
            JunebugCrossButton(it, Icons.Default.KeyboardArrowDown)
        },
        foregroundComposite = {
            JunebugCompositeForeground(it)
        },
    )
}

@Composable
private fun JunebugCrossButton(
    pressedState: State<Boolean>,
    imageVector: ImageVector,
) {
    JunebugButtonForeground(
        pressed = pressedState,
        label = { },
        icon = {
            Icon(
                modifier = Modifier.size(maxWidth * 0.5f, maxHeight * 0.5f),
                imageVector = imageVector,
                contentDescription = "",
                tint = LocalJunebugPadTheme.current.icons(pressedState.value),
            )
        },
    )
}
