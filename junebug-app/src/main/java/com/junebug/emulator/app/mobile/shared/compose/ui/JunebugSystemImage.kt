package com.junebug.emulator.app.mobile.shared.compose.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.junebug.emulator.R
import com.junebug.emulator.app.shared.systems.MetaSystemInfo
import com.junebug.emulator.lib.library.MetaSystemID

@Composable
fun JunebugSystemImage(system: MetaSystemInfo) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .aspectRatio(2.03f)
                .background(Color(system.metaSystem.color())),
        contentAlignment = Alignment.Center,
    ) {
        val isReferenceNdsArt = system.metaSystem == MetaSystemID.NDS
        Image(
            modifier =
                if (isReferenceNdsArt) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier.fillMaxSize(0.75f)
                },
            painter =
                painterResource(
                    id =
                        if (isReferenceNdsArt) {
                            R.drawable.junebug_platform_nds
                        } else {
                            system.metaSystem.imageResId
                        },
                ),
            contentDescription = stringResource(id = system.metaSystem.titleResId),
            contentScale = ContentScale.FillBounds,
        )
    }
}
