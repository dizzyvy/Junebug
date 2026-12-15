package com.junebug.touchinput.radial.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.junebug.touchinput.radial.LocalJunebugPadTheme

@Composable
fun JunebugControlBackground(modifier: Modifier = Modifier) {
    val theme = LocalJunebugPadTheme.current
    GlassSurface(
        modifier = modifier.fillMaxSize(),
        fillColor = theme.level1Fill,
        shadowColor = theme.level1Shadow,
        shadowWidth = theme.level1ShadowWidth,
    )
}
