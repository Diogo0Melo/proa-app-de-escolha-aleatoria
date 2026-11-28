package com.ogos.apprandomizador.features.tarot.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.ui.ai.AiAction
import com.ogos.apprandomizador.features.tarot.domain.Reading

@Composable
internal fun RevealingStatus() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        Text(
            stringResource(R.string.tarot_revealing_cards),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            stringResource(R.string.tarot_revealing_subtext),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
internal fun InterpretingStatus() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        Text(
            stringResource(R.string.tarot_interpreting),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun ReadingContent(
    state: TarotUiState,
    speechAvailable: Boolean,
    speaking: Boolean,
    onSpeakReading: (Reading) -> Unit,
    onStopSpeaking: () -> Unit,
    onDeepenAi: () -> Unit,
    onCancelAi: () -> Unit,
    onReset: () -> Unit
) {
    val reading = state.reading
    if (reading != null) {
        Card(
            modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SpeechHeader(
                    title = stringResource(R.string.tarot_reading),
                    showSpeech = speechAvailable && !(state.aiEnabled && state.aiReading != null),
                    speaking = speaking,
                    onSpeak = { onSpeakReading(reading) },
                    onStop = onStopSpeaking
                )
                Text(
                    reading.summary.ifEmpty { stringResource(R.string.tarot_reading_fallback_summary) },
                    style = MaterialTheme.typography.bodyLarge
                )
                reading.sections.forEach { section ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(section.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(section.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Text(
                    stringResource(R.string.tarot_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (state.aiEnabled) {
        AiSection(
            state = state,
            speechAvailable = speechAvailable,
            speaking = speaking,
            onSpeakReading = onSpeakReading,
            onStopSpeaking = onStopSpeaking,
            onDeepenAi = onDeepenAi,
            onCancelAi = onCancelAi
        )
    }

    if (state.aiAction != AiAction.Loading) {
        OutlinedButton(onClick = onReset, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(stringResource(R.string.tarot_new_reading))
        }
    }
}

@Composable
internal fun AiSection(
    state: TarotUiState,
    speechAvailable: Boolean,
    speaking: Boolean,
    onSpeakReading: (Reading) -> Unit,
    onStopSpeaking: () -> Unit,
    onDeepenAi: () -> Unit,
    onCancelAi: () -> Unit
) {
    if (state.aiAction == AiAction.Deepen) {
        OutlinedButton(onClick = onDeepenAi, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.tarot_deepen_with_ai))
        }
    }
    if (state.aiAction == AiAction.Loading) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        if (state.aiAttempt > 1) {
            Text(
                stringResource(R.string.tarot_ai_retrying),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        OutlinedButton(onClick = onCancelAi, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.cancel)) }
    }
    if (state.aiAction == AiAction.Retry) {
        val failure = state.aiError
        if (failure != null) {
            Text(failure, color = MaterialTheme.colorScheme.error)
        } else {
            Text(
                stringResource(R.string.tarot_ai_cancelled),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        OutlinedButton(onClick = onDeepenAi, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(if (failure != null) R.string.try_again else R.string.tarot_deepen_with_ai))
        }
    }
    state.aiReading?.let { ai ->
        Card(
            modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SpeechHeader(
                    title = stringResource(R.string.tarot_ai_reading, state.aiModel.orEmpty()),
                    showSpeech = speechAvailable,
                    speaking = speaking,
                    onSpeak = { onSpeakReading(ai) },
                    onStop = onStopSpeaking
                )
                ai.title?.let { Text(it, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
                ai.opening?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                Text(ai.summary, style = MaterialTheme.typography.bodyLarge)
                ai.sections.forEach { section ->
                    Text(section.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(section.text, style = MaterialTheme.typography.bodyMedium)
                }
                ai.guidance?.let { LabeledBlock(stringResource(R.string.tarot_guidance), it) }
                ai.synthesis?.let { LabeledBlock(stringResource(R.string.tarot_synthesis), it) }
                Text(
                    stringResource(R.string.tarot_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun SpeechHeader(
    title: String,
    showSpeech: Boolean,
    speaking: Boolean,
    onSpeak: () -> Unit,
    onStop: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        if (showSpeech) {
            if (speaking) {
                IconButton(onClick = onStop) {
                    Icon(Icons.Filled.Stop, contentDescription = stringResource(R.string.tarot_stop_reading))
                }
            } else {
                IconButton(onClick = onSpeak) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = stringResource(R.string.tarot_listen_reading))
                }
            }
        }
    }
}

@Composable
internal fun LabeledBlock(label: String, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}
