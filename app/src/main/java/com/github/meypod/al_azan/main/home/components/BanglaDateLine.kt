package com.github.meypod.al_azan.main.home.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.github.meypod.al_azan.core.domain.util.BanglaCalendar
import java.time.LocalDate

/** The Bangla (Bangabda) date of the viewed Gregorian day, e.g. "25 Agrahayon 1433". */
@Composable
fun BanglaDateLine(year: Int, month: Int, day: Int, locale: String, modifier: Modifier = Modifier) {
    val text = BanglaCalendar.fromGregorian(LocalDate.of(year, month, day)).format(bangla = locale.startsWith("bn"))
    Text(
        text,
        modifier = modifier.fillMaxWidth(),
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
    )
}
