package com.github.meypod.al_azan.main.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.github.meypod.al_azan.R
import com.github.meypod.al_azan.core.domain.model.settings.NumberingSystem
import kotlin.time.Instant

/** Sunrise and sunset of the viewed day. */
@Composable
fun SunTimesRow(
    sunrise: Instant,
    sunset: Instant,
    locale: String,
    numberingSystem: NumberingSystem,
    is24Hours: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.wq_sunrise), style = MaterialTheme.typography.labelMedium)
            Text(
                clockText(sunrise, locale, numberingSystem, is24Hours),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.wq_sunset), style = MaterialTheme.typography.labelMedium)
            Text(
                clockText(sunset, locale, numberingSystem, is24Hours),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
