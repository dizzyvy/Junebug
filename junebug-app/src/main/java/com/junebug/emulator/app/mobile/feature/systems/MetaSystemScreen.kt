package com.junebug.emulator.app.mobile.feature.systems

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.junebug.emulator.R
import com.junebug.emulator.app.mobile.shared.compose.ui.JunebugEmptyView
import com.junebug.emulator.app.mobile.shared.compose.ui.JunebugPageHeader
import com.junebug.emulator.app.mobile.shared.compose.ui.JunebugSystemCard
import com.junebug.emulator.app.shared.systems.MetaSystemInfo

@Composable
fun MetaSystemsScreen(
    modifier: Modifier = Modifier,
    navController: NavController,
    viewModel: MetaSystemsViewModel,
) {
    val metaSystems = viewModel.availableMetaSystems.collectAsState(emptyList())
    MetaSystemsScreen(
        modifier = modifier,
        metaSystems = metaSystems.value,
        onSystemClicked = { navController.navigate("systems/${it.metaSystem.name}") },
    )
}

@Composable
private fun MetaSystemsScreen(
    modifier: Modifier = Modifier,
    metaSystems: List<MetaSystemInfo>,
    onSystemClicked: (MetaSystemInfo) -> Unit,
) {
    if (metaSystems.isEmpty()) {
        JunebugEmptyView()
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 15.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            JunebugPageHeader(
                label = stringResource(R.string.junebug_systems_kicker),
                title = stringResource(R.string.title_systems),
                subtitle = stringResource(R.string.junebug_systems_subtitle),
                count =
                    "%02d SYSTEM%s".format(
                        metaSystems.size,
                        if (metaSystems.size == 1) "" else "S",
                    ),
                topPadding = 0.dp,
                titleTopPadding = 17.dp,
            )
        }
        items(metaSystems.size, key = { metaSystems[it].metaSystem }) { index ->
            val system = metaSystems[index]
            JunebugSystemCard(
                modifier = Modifier.padding(top = 17.dp).animateItem(),
                system = system,
                onClick = { onSystemClicked(system) },
            )
        }
    }
}
