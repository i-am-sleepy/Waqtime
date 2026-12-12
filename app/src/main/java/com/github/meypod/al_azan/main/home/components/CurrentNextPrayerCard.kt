package com.github.meypod.al_azan.main.home.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.meypod.al_azan.R
import com.github.meypod.al_azan.core.domain.model.calculation.DayPeriods
import com.github.meypod.al_azan.core.domain.model.calculation.Period
import com.github.meypod.al_azan.core.domain.model.settings.NumberingSystem
import kotlin.time.Instant

/** The period in progress (with a progress bar and time left) and the next obligatory prayer. */
@Composable
fun CurrentNextPrayerCard(
    periods: List<Period>,
    now: Instant,
    locale: String,
    numberingSystem: NumberingSystem,
    is24Hours: Boolean,
    modifier: Modifier = Modifier,
    previousIsha: Period? = null,
) {
    val forbidden = DayPeriods.ongoingForbidden(periods, now)
    // A running forbidden time overrides the current prayer, as in the reference app.
    val current = forbidden ?: DayPeriods.current(periods, now, previousIsha)
    val isForbidden = forbidden != null
    val next = DayPeriods.nextMainPrayer(periods, now)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (current != null) {
            val total = (current.end - current.start).inWholeSeconds.coerceAtLeast(1)
            val left = (current.end - now).inWholeSeconds.coerceAtLeast(0)
            val minutesLeft = (left + 59) / 60
            val durationText = if (minutesLeft >= 60) {
                stringResource(R.string.wq_duration_h_m, minutesLeft / 60, minutesLeft % 60)
            } else {
                stringResource(R.string.wq_duration_m, minutesLeft)
            }
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (isForbidden) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                contentColor = if (isForbidden) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        stringResource(
                            when {
                                isForbidden -> R.string.wq_currently_ongoing
                                current.kind.isMainPrayer -> R.string.wq_current_prayer
                                else -> R.string.wq_current_time
                            },
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(periodName(current.kind), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            rangeText(current, locale, numberingSystem, is24Hours),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Text(stringResource(R.string.wq_time_remaining, durationText), style = MaterialTheme.typography.titleMedium)
                    LinearProgressIndicator(
                        progress = { 1f - left.toFloat() / total.toFloat() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        if (next != null) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(stringResource(R.string.wq_next_prayer), style = MaterialTheme.typography.titleMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(periodName(next.kind), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            rangeText(next, locale, numberingSystem, is24Hours),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}
