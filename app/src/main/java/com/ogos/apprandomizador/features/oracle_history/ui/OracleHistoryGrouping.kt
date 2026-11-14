package com.ogos.apprandomizador.features.oracle_history.ui

import com.ogos.apprandomizador.features.oracle_history.domain.OracleHistoryItem
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/** Seções da lista, na ordem em que aparecem. */
enum class HistorySection { TODAY, YESTERDAY, THIS_WEEK, OLDER }

data class HistorySectionGroup(val section: HistorySection, val items: List<OracleHistoryItem>)

private val TIME_ONLY = DateTimeFormatter.ofPattern("HH:mm")
private val DAY_AND_TIME = DateTimeFormatter.ofPattern("dd MMM · HH:mm", Locale.forLanguageTag("pt-BR"))
private val FULL_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm", Locale.forLanguageTag("pt-BR"))

/**
 * Agrupa por dia de calendário no fuso informado. A semana começa no domingo, como no Brasil.
 * Dentro de cada seção, mantém a ordem recebida (o repositório entrega do mais novo ao mais antigo).
 * Datas futuras, causadas por relógio desajustado, entram em "Hoje" em vez de "Anteriores".
 */
fun groupHistory(items: List<OracleHistoryItem>, now: Instant, zone: ZoneId): List<HistorySectionGroup> {
    val today = now.atZone(zone).toLocalDate()
    val yesterday = today.minusDays(1)
    val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
    val grouped = items.groupBy { item ->
        sectionOf(item.drawnAt.atZone(zone).toLocalDate(), today, yesterday, weekStart)
    }
    return HistorySection.entries.mapNotNull { section ->
        grouped[section]?.let { HistorySectionGroup(section, it) }
    }
}

private fun sectionOf(
    date: LocalDate,
    today: LocalDate,
    yesterday: LocalDate,
    weekStart: LocalDate
): HistorySection = when {
    date == today || date.isAfter(today) -> HistorySection.TODAY
    date == yesterday -> HistorySection.YESTERDAY
    !date.isBefore(weekStart) -> HistorySection.THIS_WEEK
    else -> HistorySection.OLDER
}

/** Busca simples nas perguntas, sem diferenciar maiúsculas. Itens sem pergunta só aparecem sem busca. */
fun filterByQuery(items: List<OracleHistoryItem>, query: String): List<OracleHistoryItem> {
    val term = query.trim()
    if (term.isEmpty()) return items
    return items.filter { it.question?.contains(term, ignoreCase = true) == true }
}

/** Hora apenas para tiragens de hoje; datas anteriores mostram dia e mês junto da hora. */
fun historyTimeLabel(drawnAt: Instant, now: Instant, zone: ZoneId): String {
    val local = drawnAt.atZone(zone)
    return if (local.toLocalDate() == now.atZone(zone).toLocalDate()) {
        TIME_ONLY.format(local)
    } else {
        DAY_AND_TIME.format(local)
    }
}

/** Data completa para o detalhe. */
fun historyFullTimeLabel(drawnAt: Instant, zone: ZoneId): String =
    FULL_DATE.format(drawnAt.atZone(zone))
