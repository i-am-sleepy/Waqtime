package com.github.meypod.al_azan.main.home.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.meypod.al_azan.R
import com.github.meypod.al_azan.core.domain.model.adhan.ShariaTimes
import com.github.meypod.al_azan.core.domain.model.calculation.BangladeshProfile
import com.github.meypod.al_azan.core.domain.model.calculation.toCoordinates
import com.github.meypod.al_azan.core.domain.model.favorite_location.FavoriteLocation
import com.github.meypod.al_azan.core.domain.model.settings.NumberingSystem
import com.github.meypod.al_azan.core.presentation.components.ACard
import kotlin.time.Instant

/** Sahri end for the day of [shariaTimes] at [location], or null when it can't be calculated. */
fun sahriEndFor(shariaTimes: ShariaTimes?, location: FavoriteLocation?): Instant? =
    if (shariaTimes == null || location == null) {
        null
    } else {
        runCatching {
            BangladeshProfile.sahriEnd(location.locationDetail.toCoordinates(), shariaTimes.forDate)
        }.getOrNull()
    }

/**
 * Sahri end and Iftar for the viewed day, with a countdown to whichever comes next.
 * Iftar is the Maghrib time (so it follows the user's adjustments); Sahri end is
 * [BangladeshProfile.sahriEnd].
 */
@Composable
fun SahriIftarCard(
    shariaTimes: ShariaTimes?,
    location: FavoriteLocation?,
    now: Instant,
    locale: String,
    numberingSystem: NumberingSystem,
    is24Hours: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    showCountdown: Boolean = true,
) {
    val sahri = remember(shariaTimes?.forDate, location?.locationDetail) {
        sahriEndFor(shariaTimes, location)
    }
    if (shariaTimes != null && sahri != null) {
        val iftar = shariaTimes.maghrib
        val sahriText = clockText(sahri, locale, numberingSystem, is24Hours)
        val iftarText = clockText(iftar, locale, numberingSystem, is24Hours)
        val remainingMillis = when {
            !showCountdown -> null
            now < sahri -> (sahri - now).inWholeMilliseconds
            now < iftar -> (iftar - now).inWholeMilliseconds
            else -> null
        }
        val countdown = remainingMillis?.let { ms ->
            val total = ms / 1000
            "%02d:%02d:%02d".format(total / 3600, (total % 3600) / 60, total % 60)
        }
        ACard(modifier.clickable(onClick = onClick)) { cardPadding ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(cardPadding),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(stringResource(R.string.sahri_ends), style = MaterialTheme.typography.labelMedium)
                        Text(sahriText, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(stringResource(R.string.iftar), style = MaterialTheme.typography.labelMedium)
                        Text(iftarText, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (countdown != null) {
                    Text(
                        if (now < sahri) {
                            stringResource(R.string.sahri_ends_in, countdown)
                        } else {
                            stringResource(R.string.iftar_in, countdown)
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}
