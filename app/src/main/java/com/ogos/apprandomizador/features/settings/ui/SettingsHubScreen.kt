package com.ogos.apprandomizador.features.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.ui.navigation.ModeCatalog
import com.ogos.apprandomizador.core.color.ItemColorStrategy
import com.ogos.apprandomizador.core.data.OracleInitialSource

@Composable
fun SettingsHubRoute(
    viewModel: SettingsHubViewModel,
    soundEnabled: Boolean,
    onSoundToggle: (Boolean) -> Unit,
    rouletteResetOnEnter: Boolean,
    onRouletteResetOnEnterToggle: (Boolean) -> Unit,
    onOpenAiSettings: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenVisibility: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenVoice: () -> Unit,
    onOpenNavigation: () -> Unit,
    startupScreen: String,
    onSetStartupScreen: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsHubScreen(
        state = state,
        onSetColorStrategy = viewModel::setColorStrategy,
        onSetOracleSource = viewModel::setOracleSource,
        soundEnabled = soundEnabled,
        onSoundToggle = onSoundToggle,
        rouletteResetOnEnter = rouletteResetOnEnter,
        onRouletteResetOnEnterToggle = onRouletteResetOnEnterToggle,
        onOpenAiSettings = onOpenAiSettings,
        onOpenAppearance = onOpenAppearance,
        onOpenVisibility = onOpenVisibility,
        onOpenPrivacy = onOpenPrivacy,
        onOpenVoice = onOpenVoice,
        onOpenNavigation = onOpenNavigation,
        startupScreen = startupScreen,
        onSetStartupScreen = onSetStartupScreen,
        modifier = modifier
    )
}

@Composable
fun SettingsHubScreen(
    state: SettingsHubUiState,
    onSetColorStrategy: (ItemColorStrategy) -> Unit,
    onSetOracleSource: (OracleInitialSource, Long?) -> Unit,
    soundEnabled: Boolean,
    onSoundToggle: (Boolean) -> Unit,
    rouletteResetOnEnter: Boolean,
    onRouletteResetOnEnterToggle: (Boolean) -> Unit,
    onOpenAiSettings: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenVisibility: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenVoice: () -> Unit,
    onOpenNavigation: () -> Unit,
    startupScreen: String,
    onSetStartupScreen: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showColorPicker by rememberSaveable { mutableStateOf(false) }
    var showOraclePicker by rememberSaveable { mutableStateOf(false) }
    if (showColorPicker && state.preferencesReady) {
        ItemColorStrategySheet(state.colorStrategy, onSetColorStrategy) { showColorPicker = false }
    }
    if (showOraclePicker && state.preferencesReady) {
        OracleInitialSourceSheet(state.oraclePreference, state.lists.filter { com.ogos.apprandomizador.core.model.ListVisibility.ORACLE.isVisible(it) || it.id == state.oraclePreference.customId }, onSetOracleSource) { showOraclePicker = false }
    }
    var showStartupPicker by rememberSaveable { mutableStateOf(false) }
    if (showStartupPicker) {
        StartupScreenPicker(
            currentId = startupScreen,
            onSelect = {
                onSetStartupScreen(it)
                showStartupPicker = false
            },
            onDismiss = { showStartupPicker = false }
        )
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            text = stringResource(R.string.settings_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SettingsSectionHeader(title = stringResource(R.string.settings_group_smart))
            SettingsGroupCard {
                SettingsRow(
                    icon = Icons.Filled.AutoAwesome,
                    iconTint = MaterialTheme.colorScheme.primary,
                    iconContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                    title = stringResource(R.string.settings_ai_title),
                    subtitle = stringResource(R.string.settings_ai_subtitle),
                    onClick = onOpenAiSettings,
                    trailing = {
                        AiStatusBadge(status = state.aiStatus)
                    }
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                )
                SettingsRow(
                    icon = Icons.Filled.Mic,
                    iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                    iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    title = stringResource(R.string.settings_voice_title),
                    subtitle = stringResource(R.string.settings_voice_subtitle),
                    onClick = onOpenVoice
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SettingsSectionHeader(title = stringResource(R.string.settings_group_experience))
            SettingsGroupCard {
                SettingsRow(
                    icon = Icons.Filled.Palette,
                    iconTint = MaterialTheme.colorScheme.primary,
                    iconContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    title = stringResource(R.string.settings_visibility_title),
                    subtitle = stringResource(R.string.settings_visibility_hint),
                    onClick = onOpenVisibility
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                SettingsRow(
                    icon = Icons.Filled.SpaceBar,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    iconContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    title = stringResource(R.string.navigation_bar_title),
                    subtitle = stringResource(R.string.navigation_bar_summary),
                    onClick = onOpenNavigation
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                SettingsRow(
                    icon = Icons.Filled.Home,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    iconContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    title = stringResource(R.string.navigation_startup_title),
                    subtitle = stringResource(ModeCatalog.find(startupScreen)?.titleRes ?: R.string.modes),
                    onClick = { showStartupPicker = true }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                SettingsSwitchRow(
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    iconTint = MaterialTheme.colorScheme.primary,
                    iconContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    title = stringResource(R.string.settings_sound_title),
                    subtitle = stringResource(R.string.settings_sound_subtitle),
                    checked = soundEnabled,
                    onCheckedChange = onSoundToggle
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                )
                SettingsSwitchRow(
                    icon = Icons.Filled.RestartAlt,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    iconContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    title = stringResource(R.string.settings_roulette_reset_title),
                    subtitle = stringResource(R.string.settings_roulette_reset_subtitle),
                    checked = rouletteResetOnEnter,
                    onCheckedChange = onRouletteResetOnEnterToggle
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                )
                SettingsRow(
                    icon = Icons.Filled.Palette,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    iconContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    title = stringResource(R.string.settings_appearance_title),
                    subtitle = stringResource(R.string.settings_appearance_subtitle),
                    onClick = onOpenAppearance
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SettingsSectionHeader(title = stringResource(R.string.settings_group_modes))
            SettingsGroupCard {
                SettingsRow(
                    icon = Icons.Filled.Palette,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    iconContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    title = stringResource(R.string.settings_item_colors),
                    subtitle = stringResource(state.colorStrategy.labelRes()),
                    onClick = { showColorPicker = true }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                SettingsRow(
                    icon = ImageVector.vectorResource(id = R.drawable.ic_mode_oracle),
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    iconContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    title = stringResource(R.string.settings_oracle_initial_source),
                    subtitle = if (state.oraclePreference.mode == OracleInitialSource.CUSTOM) {
                        state.lists.firstOrNull { it.id == state.oraclePreference.customId }?.topic
                            ?: stringResource(R.string.oracle_source_classic)
                    } else stringResource(state.oraclePreference.mode.labelRes()),
                    onClick = { showOraclePicker = true }
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SettingsSectionHeader(title = stringResource(R.string.settings_group_security))
            SettingsGroupCard {
                SettingsRow(
                    icon = Icons.Filled.Shield,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    iconContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    title = stringResource(R.string.settings_privacy_title),
                    subtitle = stringResource(R.string.settings_privacy_subtitle),
                    onClick = onOpenPrivacy
                )
            }
        }

       /*
        Spacer(modifier = Modifier.weight(1f, fill = false))

        Text(
            text = stringResource(R.string.settings_symbolic_readings),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
        )
        */

        val versionName = rememberAppVersionName()
        if (versionName.isNotBlank()) {
            Text(
                text = stringResource(R.string.settings_version_footer, versionName),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp)
            )
        }
    }
}

@Composable
private fun rememberAppVersionName(): String {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }
}

@Composable
private fun AiStatusBadge(status: AiHubStatus) {
    val labelRes = when (status) {
        AiHubStatus.READY -> R.string.settings_ai_status_ready
        AiHubStatus.DISABLED -> R.string.settings_ai_status_disabled
        AiHubStatus.KEY_UNAVAILABLE -> R.string.settings_ai_status_key_unavailable
        AiHubStatus.NOT_CONFIGURED -> R.string.settings_ai_status_not_configured
    }
    val dotColor = if (status == AiHubStatus.READY) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
