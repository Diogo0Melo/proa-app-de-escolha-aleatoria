package com.ogos.apprandomizador.features.tarot.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.features.tarot.domain.Spread

@Composable
internal fun SetupContent(
    state: TarotUiState,
    onQuestionChange: (String) -> Unit,
    onSpreadChange: (Spread) -> Unit,
    onAllowReversedChange: (Boolean) -> Unit,
    onDraw: () -> Unit,
    voiceInputAvailable: Boolean,
    onVoiceInput: () -> Unit
) {
    Hero()
    QuestionField(
        question = state.question,
        onQuestionChange = onQuestionChange,
        voiceInputAvailable = voiceInputAvailable,
        onVoiceInput = onVoiceInput
    )
    SuggestionRow(onQuestionChange = onQuestionChange)
    SpreadPicker(selected = state.spread, onSpreadChange = onSpreadChange)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.4f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.tarot_allow_reversed), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
            Text(stringResource(R.string.tarot_allow_reversed_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = state.allowReversed, onCheckedChange = onAllowReversedChange)
    }
    Button(onClick = onDraw, modifier = Modifier.fillMaxWidth().height(56.dp)) {
        Text(stringResource(R.string.tarot_draw))
    }
}

@Composable
internal fun Hero() {
    val transition = rememberInfiniteTransition(label = "mystic-halo")
    val pulse by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "mystic-halo-alpha"
    )
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .graphicsLayer {
                        alpha = pulse
                        scaleX = 0.98f + 0.04f * pulse
                        scaleY = 0.98f + 0.04f * pulse
                    }
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            )
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        Text(
            stringResource(R.string.tarot_title),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            stringResource(R.string.tarot_intro_title),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
internal fun QuestionField(
    question: String,
    onQuestionChange: (String) -> Unit,
    voiceInputAvailable: Boolean,
    onVoiceInput: () -> Unit
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val voiceIcon: @Composable () -> Unit = {
        IconButton(onClick = onVoiceInput) {
            Icon(Icons.Filled.Mic, contentDescription = stringResource(R.string.voice_input))
        }
    }
    OutlinedTextField(
        value = question,
        onValueChange = onQuestionChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.tarot_intent_label)) },
        placeholder = { Text(stringResource(R.string.tarot_intent_placeholder)) },
        supportingText = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.question_not_saved), style = MaterialTheme.typography.bodySmall)
                Text(
                    "${question.length}/140",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (question.length >= 130) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
                )
            }
        },
        trailingIcon = if (voiceInputAvailable) voiceIcon else null,
        minLines = 2,
        maxLines = 3,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { keyboard?.hide() })
    )
}

@Composable
internal fun SuggestionRow(onQuestionChange: (String) -> Unit) {
    val suggestions = listOf(
        stringResource(R.string.tarot_suggestion_decision) to stringResource(R.string.tarot_suggestion_decision_question),
        stringResource(R.string.tarot_suggestion_relationship) to stringResource(R.string.tarot_suggestion_relationship_question),
        stringResource(R.string.tarot_suggestion_next_step) to stringResource(R.string.tarot_suggestion_next_step_question)
    )
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        suggestions.forEach { (label, question) ->
            SuggestionChip(onClick = { onQuestionChange(question) }, label = { Text(label) })
        }
    }
}

@Composable
internal fun SpreadPicker(selected: Spread, onSpreadChange: (Spread) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.tarot_spread), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SpreadOption(
                label = stringResource(R.string.tarot_one_card),
                count = 1,
                selected = selected == Spread.SINGLE,
                onClick = { onSpreadChange(Spread.SINGLE) },
                modifier = Modifier.weight(1f)
            )
            SpreadOption(
                label = stringResource(R.string.tarot_three_cards),
                count = 3,
                selected = selected == Spread.PAST_PRESENT_FUTURE,
                onClick = { onSpreadChange(Spread.PAST_PRESENT_FUTURE) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
internal fun SpreadOption(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .height(120.dp)
            .clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
            .border(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, shape)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(count) {
                Box(
                    modifier = Modifier
                        .size(width = if (count == 1) 22.dp else 16.dp, height = if (count == 1) 32.dp else 26.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(2.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, RoundedCornerShape(3.dp))
                )
            }
        }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
