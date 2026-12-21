package com.junebug.emulator.app.mobile.feature.systems

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.junebug.emulator.R
import com.junebug.emulator.lib.library.db.dao.LibraryHealthCounts

@Composable
fun LibraryHealthScreen(
    modifier: Modifier = Modifier,
    viewModel: LibraryHealthViewModel,
) {
    val counts = viewModel.counts.collectAsState(LibraryHealthCounts(0, 0, 0)).value
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(stringResource(R.string.library_health_title), style = MaterialTheme.typography.headlineSmall)
        }
        item { HealthMetric(stringResource(R.string.library_health_games), counts.gameCount) }
        item { HealthMetric(stringResource(R.string.library_health_systems), counts.systemCount) }
        item { HealthMetric(stringResource(R.string.library_health_missing_artwork), counts.missingArtworkCount) }
        item {
            Text(
                stringResource(R.string.library_health_scope),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun HealthMetric(
    label: String,
    count: Int,
) {
    Card {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            Text(count.toString(), style = MaterialTheme.typography.headlineMedium)
        }
    }
}
