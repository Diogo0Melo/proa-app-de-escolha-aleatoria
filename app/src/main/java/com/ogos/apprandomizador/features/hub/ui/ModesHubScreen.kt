package com.ogos.apprandomizador.features.hub.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.ui.component.CatalogModeIcon
import com.ogos.apprandomizador.core.ui.navigation.ModeCatalog
import com.ogos.apprandomizador.core.ui.navigation.ModeEntry
import com.ogos.apprandomizador.core.ui.navigation.NavigationSharedKey
import com.ogos.apprandomizador.core.ui.navigation.navigationSharedContainer
import com.ogos.apprandomizador.core.database.OracleModeStats
import com.ogos.apprandomizador.core.entropy.SystemWallClock
import com.ogos.apprandomizador.core.entropy.WallClock
import com.ogos.apprandomizador.core.ui.format.TimeAgoFormatter
import com.ogos.apprandomizador.core.ui.theme.AppRandomizadorTheme

@Composable
fun ModesHubRoute(
    onModeSelected: (ModeEntry) -> Unit,
    stats: Map<String, OracleModeStats>,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp
) {
    ModesHubScreen(
        modes = ModeCatalog.entries,
        stats = stats,
        onModeSelected = onModeSelected,
        modifier = modifier,
        bottomContentPadding = bottomContentPadding
    )
}

@Composable
fun ModesHubScreen(
    modes: List<ModeEntry>,
    stats: Map<String, OracleModeStats>,
    onModeSelected: (ModeEntry) -> Unit,
    modifier: Modifier = Modifier,
    wallClock: WallClock = SystemWallClock,
    bottomContentPadding: Dp = 0.dp
) {
    val now = remember(stats) { wallClock.now() }
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 20.dp + bottomContentPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalItemSpacing = 12.dp
    ) {
        item(span = StaggeredGridItemSpan.FullLine) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.modes_hub_title), style = MaterialTheme.typography.headlineSmall)
                }
                Text(
                    stringResource(R.string.modes_hub_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(modes, key = ModeEntry::id) { mode ->
            val usage = stats[mode.id]
            val usageLabel = if (mode.hasUsageStats) stringResource(R.string.uses_count, usage?.uses ?: 0) else null
            val lastUseLabel = if (mode.hasUsageStats) {
                stringResource(R.string.last_use, TimeAgoFormatter.formatLastUse(usage?.lastUsedAt, now))
            } else null
            val accessibilityLabel = listOfNotNull(
                stringResource(mode.titleRes),
                stringResource(mode.descriptionRes),
                usageLabel,
                lastUseLabel
            ).joinToString(". ")
            Card(
                modifier = Modifier
                    .navigationSharedContainer(NavigationSharedKey.ModeCard(mode.id))
                    .fillMaxWidth()
                    .clickable { onModeSelected(mode) }
                    .testTag("mode-${mode.id}")
                    .semantics { contentDescription = accessibilityLabel },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CatalogModeIcon(mode, tint = MaterialTheme.colorScheme.primary)
                    Text(stringResource(mode.titleRes), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(mode.descriptionRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (usageLabel != null && lastUseLabel != null) Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            usageLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            lastUseLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Hub de modos")
@Composable
private fun ModesHubPreview() {
    AppRandomizadorTheme {
        ModesHubScreen(
            modes = ModeCatalog.entries,
            stats = emptyMap(),
            onModeSelected = {}
        )
    }
}
