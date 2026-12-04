package com.ogos.apprandomizador.features.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.color.ItemColorStrategy
import com.ogos.apprandomizador.core.data.OracleInitialSource
import com.ogos.apprandomizador.core.data.OracleSourcePreference
import com.ogos.apprandomizador.core.model.ItemList

internal fun ItemColorStrategy.labelRes(): Int = when (this) {
    ItemColorStrategy.RANDOM -> R.string.item_color_random
    ItemColorStrategy.SHADES -> R.string.item_color_shades
    ItemColorStrategy.MULTICOLOR -> R.string.item_color_multicolor
    ItemColorStrategy.SPECTRUM -> R.string.item_color_spectrum
    ItemColorStrategy.PASTEL -> R.string.item_color_pastel
}

private fun ItemColorStrategy.descriptionRes(): Int = when (this) {
    ItemColorStrategy.RANDOM -> R.string.item_color_random_desc
    ItemColorStrategy.SHADES -> R.string.item_color_shades_desc
    ItemColorStrategy.MULTICOLOR -> R.string.item_color_multicolor_desc
    ItemColorStrategy.SPECTRUM -> R.string.item_color_spectrum_desc
    ItemColorStrategy.PASTEL -> R.string.item_color_pastel_desc
}

internal fun OracleInitialSource.labelRes(): Int = when (this) {
    OracleInitialSource.CLASSIC -> R.string.oracle_initial_classic
    OracleInitialSource.LAST -> R.string.oracle_initial_last
    OracleInitialSource.CUSTOM -> R.string.oracle_initial_custom
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ItemColorStrategySheet(selected: ItemColorStrategy, onSelect: (ItemColorStrategy) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Text(stringResource(R.string.settings_item_colors), style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(R.string.item_colors_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(ItemColorStrategy.entries) { strategy ->
                SettingsGroupCard {
                    PreferenceOption(stringResource(strategy.labelRes()), stringResource(strategy.descriptionRes()), strategy == selected, {
                        onSelect(strategy)
                        onDismiss()
                    }) {
                        if (strategy.palette.isNotEmpty()) {
                            val sample = strategy.palette.take(12)
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                                sample.forEach { argb ->
                                    Box(Modifier.weight(1f).height(16.dp).clip(RoundedCornerShape(4.dp)).background(Color(argb)))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OracleInitialSourceSheet(
    preference: OracleSourcePreference, lists: List<ItemList>,
    onSelect: (OracleInitialSource, Long?) -> Unit, onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Text(stringResource(R.string.settings_oracle_initial_source), style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(R.string.oracle_initial_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                SettingsGroupCard {
                    PreferenceOption(stringResource(R.string.oracle_initial_classic), stringResource(R.string.oracle_initial_classic_desc), preference.mode == OracleInitialSource.CLASSIC, {
                        onSelect(OracleInitialSource.CLASSIC, null); onDismiss()
                    })
                    HorizontalDivider()
                    PreferenceOption(stringResource(R.string.oracle_initial_last), stringResource(R.string.oracle_initial_last_desc), preference.mode == OracleInitialSource.LAST, {
                        onSelect(OracleInitialSource.LAST, null); onDismiss()
                    })
                }
            }
            item {
                SettingsSectionHeader(stringResource(R.string.oracle_initial_custom))
                if (lists.isEmpty()) Text(stringResource(R.string.oracle_initial_no_lists), style = MaterialTheme.typography.bodyMedium)
                if (preference.mode == OracleInitialSource.CUSTOM && lists.none { it.id == preference.customId }) {
                    Text(stringResource(R.string.oracle_source_removed), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                }
            }
            items(lists, key = { it.id }) { list ->
                SettingsGroupCard {
                    PreferenceOption(list.topic, stringResource(R.string.oracle_source_items, list.enabledItems.size),
                        preference.mode == OracleInitialSource.CUSTOM && preference.customId == list.id, {
                            onSelect(OracleInitialSource.CUSTOM, list.id); onDismiss()
                        })
                }
            }
        }
    }
}

@Composable
private fun PreferenceOption(title: String, description: String, selected: Boolean, onClick: () -> Unit, content: @Composable ColumnScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton, onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        RadioButton(selected, onClick = null)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}
