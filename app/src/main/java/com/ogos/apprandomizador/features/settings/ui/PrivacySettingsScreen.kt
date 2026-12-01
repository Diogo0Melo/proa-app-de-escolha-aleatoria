package com.ogos.apprandomizador.features.settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.ui.component.ConfirmationDialog
import com.ogos.apprandomizador.core.ui.rememberDeviceAuthentication

@Composable
fun PrivacySettingsScreen(
    hasSavedKey: Boolean,
    onRemoveCredentials: () -> Unit,
    modifier: Modifier = Modifier,
    protectHistory: Boolean,
    onHistoryProtectionChange: (Boolean) -> Unit
) {
    val authenticate = rememberDeviceAuthentication()
    var showRemoveConfirmation by rememberSaveable { mutableStateOf(false) }

    if (showRemoveConfirmation) {
        ConfirmationDialog(
            title = stringResource(R.string.ai_remove_confirm_title),
            message = stringResource(R.string.ai_remove_confirm_message),
            confirmLabel = stringResource(R.string.ai_remove_confirm_action),
            dismissLabel = stringResource(R.string.cancel),
            onConfirm = {
                showRemoveConfirmation = false
                onRemoveCredentials()
            },
            onDismiss = { showRemoveConfirmation = false }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        SettingsGroupCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Key,
                    contentDescription = null,
                    tint = if (hasSavedKey) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_privacy_key_status_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(
                            if (hasSavedKey) R.string.settings_privacy_key_saved
                            else R.string.settings_privacy_key_empty
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        SettingsGroupCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.settings_privacy_how_it_works),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = stringResource(R.string.settings_privacy_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SettingsGroupCard {
            SettingsSwitchRow(
                icon = Icons.Filled.Shield,
                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                title = stringResource(R.string.settings_history_protection_title),
                subtitle = stringResource(R.string.settings_history_protection_description),
                checked = protectHistory,
                onCheckedChange = { enabled ->
                    if (enabled) onHistoryProtectionChange(true)
                    else authenticate { onHistoryProtectionChange(false) }
                }
            )
        }

        if (hasSavedKey) {
            OutlinedButton(
                onClick = { showRemoveConfirmation = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text(stringResource(R.string.settings_privacy_remove_credentials))
            }
        }
    }
}
