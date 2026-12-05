package com.ogos.apprandomizador.features.oracle.history.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.material3.Checkbox
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.outcome.StoredAiReading
import com.ogos.apprandomizador.core.ui.format.ColorUtils
import com.ogos.apprandomizador.features.oracle.history.domain.OracleHistoryItem

/** Linha do histórico: resposta, selo de IA, hora, pergunta e um resumo da leitura quando existe. */
@Composable
fun HistoryCard(
    item: OracleHistoryItem,
    timeLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selecting: Boolean = false,
    isSelected: Boolean = false,
    onLongClick: (() -> Unit)? = null
) {
    val selectLabel = stringResource(R.string.history_select)
    Surface(
        modifier = modifier.fillMaxWidth()
            .semantics { if (selecting) selected = isSelected }
            .combinedClickable(onClick = onClick, onLongClick = onLongClick,
                onLongClickLabel = if (onLongClick != null) selectLabel else null),
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (selecting) Checkbox(checked = isSelected, onCheckedChange = null)
                AnswerPill(answer = item.answer, colorArgb = item.answerColor)
                if (item.aiReading != null) AiBadge()
                Spacer(Modifier.weight(1f))
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            QuestionLine(question = item.question)
            item.aiReading?.let { AiSummaryLine(it) }
        }
    }
}

/** Pílula com a resposta, na cor que ela teve na revelação. Registros antigos usam a cor neutra. */
@Composable
internal fun AnswerPill(answer: String, colorArgb: Long?, modifier: Modifier = Modifier) {
    val container = colorArgb?.let { Color(it) } ?: MaterialTheme.colorScheme.secondaryContainer
    val content = colorArgb?.let { if (ColorUtils.isLightBase(it)) Color(0xFF1B1B1B) else Color.White }
        ?: MaterialTheme.colorScheme.onSecondaryContainer
    Surface(shape = RoundedCornerShape(50), color = container, modifier = modifier) {
        Text(
            text = answer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = content
        )
    }
}

@Composable
internal fun AiBadge(modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.tertiaryContainer, modifier = modifier) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Text(
                text = stringResource(R.string.oracle_history_ai_badge),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
    }
}

@Composable
private fun QuestionLine(question: String?) {
    val text = question?.takeIf { it.isNotBlank() }
    Text(
        text = text ?: stringResource(R.string.oracle_history_no_question),
        style = MaterialTheme.typography.bodyLarge,
        color = if (text != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        fontStyle = if (text != null) FontStyle.Normal else FontStyle.Italic,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun AiSummaryLine(reading: StoredAiReading) {
    if (reading.title == null && reading.essence == null) return
    val primary = MaterialTheme.colorScheme.primary
    val summary = buildAnnotatedString {
        append(reading.title.orEmpty())
        reading.essence?.let { essence ->
            if (reading.title != null) append(" · ")
            withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = primary)) { append(essence) }
        }
    }
    Text(
        text = summary,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}
