package com.junebug.touchinput.radial.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import com.junebug.touchinput.radial.LocalJunebugPadTheme

@Composable
fun JunebugCompositeForeground(pressed: State<Boolean>) {
    val theme = LocalJunebugPadTheme.current
    GlassSurface(
        modifier = Modifier.fillMaxSize(),
        fillColor = theme.compositeFill(pressed.value),
        shadowColor = theme.level2Shadow,
        shadowWidth = theme.level2ShadowWidth,
    )
}
