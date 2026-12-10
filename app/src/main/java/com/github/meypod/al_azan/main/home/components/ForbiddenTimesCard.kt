package com.github.meypod.al_azan.main.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.meypod.al_azan.R
import com.github.meypod.al_azan.core.domain.model.adhan.ShariaTimes
import com.github.meypod.al_azan.core.domain.model.calculation.ForbiddenTimes
import com.github.meypod.al_azan.core.domain.model.calculation.ForbiddenWindow
import com.github.meypod.al_azan.core.domain.model.settings.NumberingSystem
import com.github.meypod.al_azan.core.domain.util.formatInstant
import com.github.meypod.al_azan.core.presentation.components.ACard
import kotlin.time.Instant

/** The three forbidden prayer windows of the viewed day, with the one in progress marked. */
@Composable
fun ForbiddenTimesCard(
    shariaTimes: ShariaTimes?,
    now: Instant,
    locale: String,
    numberingSystem: NumberingSystem,
    is24Hours: Boolean,
    modifier: Modifier = Modifier,
) {
    if (shariaTimes != null) {
        val windows = ForbiddenTimes.windows(shariaTimes.sunrise, shariaTimes.dhuhr, shariaTimes.sunset)
        val pattern = if (is24Hours) "HH:mm" else "hh:mm"
        fun fmt(i: Instant) = formatInstant(i, locale, "gregorian", pattern, numberingSystem)
        ACard(modifier) { cardPadding ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(cardPadding),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    stringResource(R.string.forbidden_times_title),
                    style = MaterialTheme.typography.labelMedium,
                )
                windows.forEach { w ->
                    val ongoing = w.isOngoing(now)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            stringResource(
                                when (w.kind) {
                                    ForbiddenWindow.Kind.Morning -> R.string.forbidden_morning
                                    ForbiddenWindow.Kind.Noon -> R.string.forbidden_noon
                                    ForbiddenWindow.Kind.Evening -> R.string.forbidden_evening
                                },
                            ),
                            fontWeight = if (ongoing) FontWeight.SemiBold else FontWeight.Normal,
                        )
                        Text(
                            fmt(w.start) + " – " + fmt(w.end) +
                                if (ongoing) "  " + stringResource(R.string.forbidden_ongoing) else "",
                            fontWeight = if (ongoing) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }
        }
    }
}
