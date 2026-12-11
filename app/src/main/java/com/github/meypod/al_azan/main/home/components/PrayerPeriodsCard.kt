package com.github.meypod.al_azan.main.home.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.meypod.al_azan.R
import com.github.meypod.al_azan.core.domain.model.calculation.Period
import com.github.meypod.al_azan.core.domain.model.calculation.PeriodKind
import com.github.meypod.al_azan.core.domain.model.settings.NumberingSystem
import com.github.meypod.al_azan.core.domain.util.formatInstant
import kotlin.time.Instant

fun periodNameRes(kind: PeriodKind): Int =
    when (kind) {
        PeriodKind.Tahajjud -> R.string.tahajjud
        PeriodKind.Fajr -> R.string.fajr
        PeriodKind.ForbiddenMorning, PeriodKind.ForbiddenNoon, PeriodKind.ForbiddenEvening -> R.string.wq_forbidden_time
        PeriodKind.Ishraq -> R.string.wq_ishraq
        PeriodKind.Chasht -> R.string.wq_chasht
        PeriodKind.Zawal -> R.string.wq_zawal
        PeriodKind.Dhuhr -> R.string.dhuhr
        PeriodKind.Asr -> R.string.asr
        PeriodKind.Maghrib -> R.string.maghrib
        PeriodKind.Awwabin -> R.string.wq_awwabin
        PeriodKind.Isha -> R.string.isha
    }

@Composable
fun periodName(kind: PeriodKind): String = stringResource(periodNameRes(kind))

/** Formats an instant as a clock time; 12 hour times carry am/pm so ranges that cross noon read clearly. */
fun clockText(
    instant: Instant,
    locale: String,
    numberingSystem: NumberingSystem,
    is24Hours: Boolean,
): String = formatInstant(instant, locale, "gregorian", if (is24Hours) "Hm" else "hm", numberingSystem)

fun rangeText(
    period: Period,
    locale: String,
    numberingSystem: NumberingSystem,
    is24Hours: Boolean,
): String {
    val start = clockText(period.start, locale, numberingSystem, is24Hours)
    return if (period.isMoment) start else start + " \u2013 " + clockText(period.lastMinute, locale, numberingSystem, is24Hours)
}

/** Every period of the viewed day as a row with its time range; forbidden times are red and the one in progress is outlined. */
@Composable
fun PrayerPeriodsCard(
    periods: List<Period>,
    now: Instant,
    locale: String,
    numberingSystem: NumberingSystem,
    is24Hours: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        periods.forEach { period ->
            val ongoing = period.isOngoing(now) && period.kind.isOnTimeline
            val color = if (period.kind.isForbidden) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = if (ongoing) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        periodName(period.kind),
                        modifier = Modifier.weight(1f, fill = false),
                        color = color,
                        fontWeight = if (ongoing) FontWeight.SemiBold else FontWeight.Normal,
                    )
                    Text(
                        rangeText(period, locale, numberingSystem, is24Hours),
                        color = color,
                        fontWeight = if (ongoing) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}
