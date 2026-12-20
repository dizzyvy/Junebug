package com.junebug.emulator.app.mobile.feature.gamemenu.states

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.junebug.emulator.R
import com.junebug.emulator.app.utils.android.settings.JunebugSettingsMenuLink

@Composable
fun GameMenuStatesScreen(
    viewModel: GameMenuStatesViewModel,
    isSaving: Boolean,
    onStateClicked: (Int) -> Unit,
) {
    val state = viewModel.uiStates.collectAsState(initial = GameMenuStatesViewModel.State())

    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text(text = stringResource(if (isSaving) R.string.game_menu_save else R.string.game_menu_load))
        state.value.entries.forEachIndexed { index, entry ->
            JunebugSettingsMenuLink(
                title = { Text(text = entry.title) },
                subtitle = {
                    Text(
                        text =
                            if (isSaving && entry.exists) {
                                stringResource(R.string.game_menu_state_will_overwrite, entry.description)
                            } else {
                                entry.description
                            },
                    )
                },
                enabled = entry.enabled,
                icon = {
                    if (entry.preview != null) {
                        Image(
                            modifier = Modifier.size(48.dp),
                            bitmap = entry.preview.asImageBitmap(),
                            contentScale = ContentScale.Crop,
                            contentDescription = stringResource(R.string.game_menu_state_preview, entry.title),
                        )
                    }
                },
                onClick = { onStateClicked(index) },
            )
        }
    }
}
