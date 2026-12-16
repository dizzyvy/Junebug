package com.junebug.emulator.app.mobile.shared.compose.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val JunebugColorScheme =
    darkColorScheme(
        primary = Color(0xFFDEF67C),
        onPrimary = Color(0xFF182235),
        primaryContainer = Color(0xFF34425B),
        onPrimaryContainer = Color(0xFFF4F6FA),
        secondary = Color(0xFFFFB955),
        onSecondary = Color(0xFF182235),
        secondaryContainer = Color(0xFF4A3A2A),
        onSecondaryContainer = Color(0xFFF4F6FA),
        tertiary = Color(0xFFAFB9CA),
        onTertiary = Color(0xFF182235),
        background = Color(0xFF182235),
        onBackground = Color(0xFFF4F6FA),
        surface = Color(0xFF182235),
        onSurface = Color(0xFFF4F6FA),
        surfaceVariant = Color(0xFF202D43),
        onSurfaceVariant = Color(0xFFAFB9CA),
        outline = Color(0xFF34425B),
        outlineVariant = Color(0xFF303E55),
        surfaceTint = Color(0xFFDEF67C),
        inverseSurface = Color(0xFFF4F6FA),
        inverseOnSurface = Color(0xFF182235),
        inversePrimary = Color(0xFF738430),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        scrim = Color(0xFF000000),
    )

@Composable
fun AppTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(colorScheme = JunebugColorScheme, content = content)
}
