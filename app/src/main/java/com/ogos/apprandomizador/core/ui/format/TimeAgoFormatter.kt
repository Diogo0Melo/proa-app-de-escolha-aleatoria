package com.ogos.apprandomizador.core.ui.format

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.ogos.apprandomizador.R
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

object TimeAgoFormatter {
    @Composable
    fun formatLastUse(dateTimeHistory: Instant?, nowInstant: Instant): String {
        if (dateTimeHistory == null) {
            return stringResource(R.string.time_ago_never)
        }

        val zoneId = ZoneId.systemDefault()
        val now = nowInstant.atZone(zoneId)
        val lastUse = dateTimeHistory.atZone(zoneId)

        val seconds = ChronoUnit.SECONDS.between(lastUse, now)
        val minutes = ChronoUnit.MINUTES.between(lastUse, now)
        val hours = ChronoUnit.HOURS.between(lastUse, now)
        val days = ChronoUnit.DAYS.between(lastUse, now)
        val months = ChronoUnit.MONTHS.between(lastUse, now)
        val years = ChronoUnit.YEARS.between(lastUse, now)

        return when {
            seconds < 60 -> stringResource(R.string.time_ago_just_now)
            minutes < 60 -> stringResource(R.string.time_ago_minutes, minutes)
            hours < 24 -> pluralStringResource(R.plurals.time_ago_hours, hours.toInt(), hours)
            days < 30 -> pluralStringResource(R.plurals.time_ago_days, days.toInt(), days)
            months < 12 -> pluralStringResource(R.plurals.time_ago_months, months.toInt(), months)
            else -> pluralStringResource(R.plurals.time_ago_years, years.toInt(), years)
        }
    }

    fun formatCreatedAt(createdDateTime: Instant): String {
        val zoneId = ZoneId.systemDefault()
        val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(zoneId)
        return formatter.format(createdDateTime)
    }
}
