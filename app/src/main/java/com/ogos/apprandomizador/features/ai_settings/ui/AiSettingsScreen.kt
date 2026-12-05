package com.ogos.apprandomizador.features.ai_settings.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.ui.component.ConfirmationDialog

@Composable
fun AiSettingsRoute(viewModel: AiSettingsViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showConsent by remember { mutableStateOf(false) }
    var showKey by remember { mutableStateOf(false) }
    var showModelMenu by remember { mutableStateOf(false) }
    var showRemoveConfirmation by remember { mutableStateOf(false) }

    if (showConsent) {
        val providerName = state.baseUrlAuthority ?: stringResource(R.string.ai_consent_default_provider)
        AlertDialog(
            onDismissRequest = { showConsent = false },
            title = { Text(stringResource(R.string.ai_consent_title)) },
            text = { Text(stringResource(R.string.ai_consent_message, providerName)) },
            confirmButton = { TextButton(onClick = { showConsent = false; viewModel.acceptConsentAndTest() }) { Text(stringResource(R.string.ai_consent_accept)) } },
            dismissButton = { TextButton(onClick = { showConsent = false }) { Text(stringResource(R.string.ai_consent_decline)) } }
        )
    }
    if (showRemoveConfirmation) {
        ConfirmationDialog(
            title = stringResource(R.string.ai_remove_confirm_title),
            message = stringResource(R.string.ai_remove_confirm_message),
            confirmLabel = stringResource(R.string.ai_remove_confirm_action),
            dismissLabel = stringResource(R.string.cancel),
            onConfirm = {
                showRemoveConfirmation = false
                viewModel.removeCredentials()
            },
            onDismiss = { showRemoveConfirmation = false }
        )
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(stringResource(R.string.ai_settings_title), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(R.string.ai_settings_subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.ai_section_connection), style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = state.baseUrl,
                    onValueChange = viewModel::updateBaseUrl,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.ai_base_url_label)) },
                    singleLine = true,
                    supportingText = { Text(stringResource(R.string.ai_base_url_hint)) }
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "https://generativelanguage.googleapis.com/v1beta/openai",
                        "https://api.openai.com/v1",
                        "https://openrouter.ai/api/v1",
                        "https://api.groq.com/openai/v1"
                    ).forEach { example ->
                        OutlinedButton(onClick = { viewModel.updateBaseUrl(example) }) {
                            Text(
                                when {
                                    example.contains("googleapis") -> stringResource(R.string.ai_provider_gemini)
                                    example.contains("openrouter") -> stringResource(R.string.ai_provider_openrouter)
                                    example.contains("groq") -> stringResource(R.string.ai_provider_groq)
                                    else -> stringResource(R.string.ai_provider_openai)
                                }
                            )
                        }
                    }
                }
                @Suppress("DEPRECATION")
                OutlinedTextField(
                    value = state.apiKeyInput?.value.orEmpty(),
                    onValueChange = viewModel::updateApiKey,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(if (state.hasSavedKey) R.string.ai_api_key_label_new else R.string.ai_api_key_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = { TextButton(onClick = { showKey = !showKey }) { Text(stringResource(if (showKey) R.string.ai_api_key_hide else R.string.ai_api_key_show)) } }
                )
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.ai_section_model), style = MaterialTheme.typography.titleLarge)
                androidx.compose.foundation.layout.Box {
                    OutlinedTextField(
                        value = state.model,
                        onValueChange = viewModel::updateModel,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.ai_model_id_label)) },
                        singleLine = true,
                        trailingIcon = { TextButton(onClick = { showModelMenu = !showModelMenu }) { Text(stringResource(R.string.ai_models_button)) } }
                    )
                    DropdownMenu(expanded = showModelMenu, onDismissRequest = { showModelMenu = false }) {
                        val matchingModels = viewModel.visibleModels()
                            .filter { it.contains(state.model, ignoreCase = true) }
                            .take(30)
                        if (matchingModels.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.ai_models_empty)) },
                                enabled = false,
                                onClick = {}
                            )
                        } else {
                            matchingModels.forEach { model ->
                                DropdownMenuItem(
                                    text = { Text(model) },
                                    onClick = { viewModel.updateModel(model); showModelMenu = false }
                                )
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = state.showAllModels, onCheckedChange = viewModel::toggleShowAll)
                    Text(stringResource(R.string.ai_show_all_models))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = state.enabled, onCheckedChange = viewModel::toggleEnabled)
                    Text(stringResource(R.string.ai_enable_reading))
                }
                when (val connection = state.connection) {
                    ConnectionState.Idle -> Unit
                    ConnectionState.Testing -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator()
                        Text(stringResource(R.string.ai_testing_connection))
                    }
                    is ConnectionState.Success -> Text(
                        stringResource(R.string.ai_connected_summary, connection.modelCount, connection.elapsedMillis),
                        color = MaterialTheme.colorScheme.primary
                    )
                    is ConnectionState.Error -> Text(connection.message.asText(), color = MaterialTheme.colorScheme.error)
                }
                state.message?.let { Text(it.asText(), color = MaterialTheme.colorScheme.primary) }
                Button(
                    onClick = { if (state.hasConsent) viewModel.testConnection() else showConsent = true },
                    modifier = Modifier.fillMaxWidth(), enabled = state.connection != ConnectionState.Testing
                ) { Text(stringResource(R.string.ai_test_connection)) }
                Button(onClick = viewModel::save, modifier = Modifier.fillMaxWidth(), enabled = !state.isSaving) {
                    if (state.isSaving) CircularProgressIndicator() else Text(stringResource(R.string.ai_save))
                }
                if (state.hasSavedKey) {
                    OutlinedButton(onClick = { showRemoveConfirmation = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.ai_remove_credentials))
                    }
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.ai_section_privacy), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.ai_privacy_body))
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun AiSettingsMessage.asText(): String = when (this) {
    AiSettingsMessage.ConsentRequired -> stringResource(R.string.ai_msg_consent_required)
    AiSettingsMessage.ApiKeyRequired -> stringResource(R.string.ai_msg_api_key_required)
    AiSettingsMessage.SavedKeyUnavailable -> stringResource(R.string.ai_msg_saved_key_unavailable)
    AiSettingsMessage.ModelIdRequired -> stringResource(R.string.ai_msg_model_id_required)
    AiSettingsMessage.ConnectedNoModels -> stringResource(R.string.ai_msg_connected_no_models)
    AiSettingsMessage.Saved -> stringResource(R.string.ai_msg_saved)
    is AiSettingsMessage.Raw -> text
}
