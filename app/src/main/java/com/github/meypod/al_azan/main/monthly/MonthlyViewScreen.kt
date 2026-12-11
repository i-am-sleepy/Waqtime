package com.github.meypod.al_azan.main.monthly

import android.icu.text.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.TextButton
import androidx.compose.material3.FabPosition
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.meypod.al_azan.R
import com.github.meypod.al_azan.core.domain.model.settings.ThemeColor
import com.github.meypod.al_azan.core.domain.util.resolvedFirstDayOfWeek
import com.github.meypod.al_azan.core.presentation.AlAzanThemePreview
import com.github.meypod.al_azan.core.presentation.ClassicHighlightBackground
import com.github.meypod.al_azan.core.presentation.DarkOnTertiaryContainer
import com.github.meypod.al_azan.core.presentation.DarkTertiary
import com.github.meypod.al_azan.core.presentation.DarkTertiaryContainer
import com.github.meypod.al_azan.core.presentation.LightOnTertiaryContainer
import com.github.meypod.al_azan.core.presentation.LightTertiaryContainer
import com.github.meypod.al_azan.core.presentation.components.ScreenScaffold
import com.github.meypod.al_azan.core.presentation.components.calendar.CalendarDateField
import com.github.meypod.al_azan.core.presentation.components.calendar.CalendarPickerPrecision
import com.github.meypod.al_azan.core.presentation.components.calendar.rememberUserPickerCalendars
import com.github.meypod.al_azan.core.presentation.navigation.NavigationController
import com.github.meypod.al_azan.core.presentation.util.drawHorizontalScrollbar
import com.github.meypod.al_azan.core.presentation.util.shareText
import com.github.meypod.al_azan.core.presentation.util.drawVerticalScrollbar
import com.github.meypod.al_azan.core.presentation.util.dropShadow2
import kotlinx.datetime.LocalDate

// Breathing room added to the widest measured cell text so glyphs never touch the
// column edge. Columns are floored at this content width; the table fills the card
// when the columns fit and scrolls horizontally (cutting off at the card edge) when
// they don't, instead of clipping or wrapping the text.
private val COLUMN_TEXT_CUSHION = 6.dp

// End inset on every row so the last column clears the vertical scrollbar.
private val ROW_END_INSET = 4.dp

/** One table column: its header text and how to read it from a day's row. */
private class MonthlyColumn(val label: Int, val value: (MonthlyDayRow) -> String)

private val PRAYER_COLUMNS = listOf(
    MonthlyColumn(R.string.date_column) { it.day },
    MonthlyColumn(R.string.fajr) { it.fajr },
    MonthlyColumn(R.string.dhuhr) { it.dhuhr },
    MonthlyColumn(R.string.asr) { it.asr },
    MonthlyColumn(R.string.maghrib) { it.maghrib },
    MonthlyColumn(R.string.isha) { it.isha },
)

private val SAHRI_IFTAR_COLUMNS = listOf(
    MonthlyColumn(R.string.date_column) { it.day },
    MonthlyColumn(R.string.sahri_ends) { it.sahri },
    MonthlyColumn(R.string.iftar) { it.iftar },
)

@Composable
fun MonthlyViewScreen(
    uiState: MonthlyViewUiState,
    onAction: (MonthlyViewUiAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val showSahriIftar = rememberSaveable { mutableStateOf(MonthlyViewLaunchHint.consumeSahriIftar()) }
    val columns = if (showSahriIftar.value) SAHRI_IFTAR_COLUMNS else PRAYER_COLUMNS
    val context = LocalContext.current
    val chooserTitle = stringResource(R.string.wq_share_chooser)
    val appName = stringResource(R.string.app_name)
    val headers = columns.map { stringResource(it.label) }
    ScreenScaffold(
        title = stringResource(R.string.monthly_view_title),
        onBackClick = { NavigationController.navigateBack() },
        modifier = modifier,
        floatingActionButton = {
            AnimatedVisibility(
                modifier = Modifier.graphicsLayer { clip = false },
                visible = !uiState.isCurrentMonth,
                enter = slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = tween(durationMillis = 150),
                ),
                exit = slideOutVertically(
                    targetOffsetY = { it * 3 },
                    animationSpec = tween(durationMillis = 200),
                ),
            ) {
                val buttonShape = MaterialTheme.shapes.extraLarge
                // classic themes use the high-contrast scheme; keep this button on the
                // normal tertiary tones so it looks the same across themes
                val dark = uiState.themeColor.isDark()
                val containerColor = if (uiState.themeColor.isClassic()) {
                    if (dark) DarkTertiaryContainer else LightTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.tertiaryContainer
                }
                val contentColor = if (uiState.themeColor.isClassic()) {
                    if (dark) DarkOnTertiaryContainer else LightOnTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.onTertiaryContainer
                }
                ExtendedFloatingActionButton(
                    onClick = { onAction(MonthlyViewUiAction.OnShowThisMonthClick) },
                    shape = buttonShape,
                    modifier = Modifier
                        .widthIn(min = 160.dp)
                        .dropShadow2(buttonShape),
                    containerColor = containerColor,
                    contentColor = contentColor,
                ) {
                    Text(
                        stringResource(R.string.show_this_month),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        },
        floatingActionButtonPosition = FabPosition.Center,
        // The card fills the screen and the table scrolls inside it; the page itself must
        // not also scroll, so the header stays pinned and the scrollbars stay anchored.
        scrollable = false,
        contentPadding = PaddingValues(),
        verticalArrangement = Arrangement.Top,
    ) {
        Column(
            Modifier.padding(dimensionResource(R.dimen.page_padding)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.page_padding)),
        ) {
            // Wrap to a second line when the two buttons can't fit side by side instead
            // of squashing one into a 1-char-wide column.
            FlowRow(
                Modifier
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.element_padding)),
            ) {
                OutlinedButton(onClick = { onAction(MonthlyViewUiAction.OnPrevMonthClick) }) {
                    Icon(painterResource(R.drawable.arrow_back), null)
                    Text(stringResource(R.string.prev_month), modifier = Modifier.padding(start = 6.dp))
                }
                OutlinedButton(onClick = { onAction(MonthlyViewUiAction.OnNextMonthClick) }) {
                    Text(stringResource(R.string.next_month), modifier = Modifier.padding(end = 6.dp))
                    Icon(painterResource(R.drawable.arrow_forward), null)
                }
            }
            uiState.anchorDate?.let { anchorDate ->
                // Picking a month shows it, in whichever calendar the picker was showing.
                CalendarDateField(
                    date = anchorDate,
                    onDateChange = { date, index -> onAction(MonthlyViewUiAction.OnDatePicked(date, monthlyCalendarModeAt(index))) },
                    calendars = rememberUserPickerCalendars(uiState.settings, uiState.hijriDateAdjustment),
                    weekLocale = uiState.settings.selectedLocale,
                    numberingSystem = uiState.settings.numberingSystem,
                    modifier = Modifier.fillMaxWidth(),
                    firstDayOfWeek = uiState.settings.resolvedFirstDayOfWeek(),
                    calendarIndex = uiState.calendarMode.pickerIndex,
                    skeleton = DateFormat.YEAR_MONTH,
                    precision = CalendarPickerPrecision.Month,
                )
            }
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.element_padding)),
                verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.element_padding)),
            ) {
                FilterChip(
                    selected = !showSahriIftar.value,
                    onClick = { showSahriIftar.value = false },
                    label = { Text(stringResource(R.string.wq_tab_prayer_times)) },
                )
                FilterChip(
                    selected = showSahriIftar.value,
                    onClick = { showSahriIftar.value = true },
                    label = { Text(stringResource(R.string.wq_tab_sahri_iftar)) },
                )
                TextButton(
                    onClick = {
                        val text = buildString {
                            appendLine("$appName \u00b7 ${uiState.locationName}")
                            appendLine(uiState.monthTitle)
                            appendLine()
                            uiState.rows.forEach { row ->
                                append(row.day)
                                append(": ")
                                appendLine(
                                    columns.drop(1).mapIndexed { i, c -> "${headers[i + 1]} ${c.value(row)}" }.joinToString(" | "),
                                )
                            }
                        }
                        shareText(context, text, chooserTitle)
                    },
                ) {
                    Text(stringResource(R.string.wq_share))
                }
            }
        }

        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.element_padding)),
            ) {
                MonthlyTable(
                    rows = uiState.rows,
                    columns = columns,
                    themeColor = uiState.themeColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            }
        }
    }
}

@Composable
private fun MonthlyTable(
    rows: List<MonthlyDayRow>,
    columns: List<MonthlyColumn>,
    themeColor: ThemeColor,
    modifier: Modifier = Modifier,
) {
    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()
    val cellWidth = rememberColumnFloor(rows, columns)
    // Bottom-anchored horizontal scrollbar spans the whole table viewport.
    BoxWithConstraints(modifier.drawHorizontalScrollbar(hScroll)) {
        // Stretch the row content to the card width so SpaceBetween distributes the
        // columns when they fit; once their combined floor exceeds the card the content
        // overflows and the shared horizontal scroll kicks in (columns then pack).
        val rowWidth = maxWidth
        Column(Modifier.fillMaxSize()) {
            // Header sits outside the vertical scroll so it stays pinned over the rows.
            HeaderRow(columns, cellWidth, rowWidth, ROW_END_INSET, hScroll)
            HorizontalDivider()
            Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .drawVerticalScrollbar(vScroll)
                    .verticalScroll(vScroll),
            ) {
                rows.forEach { row ->
                    DayRow(row, columns, themeColor, cellWidth, rowWidth, ROW_END_INSET, hScroll)
                    // classic-light marks today with a filled background, so leave its
                    // divider default; other themes get an accent-colored divider.
                    if (row.isToday && themeColor != ThemeColor.ClassicLight) {
                        HorizontalDivider(color = todayAccentColor(themeColor))
                    } else {
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

// The widest cell text (header labels + every day's values) at the current font scale
// and locale, so a column is never narrower than its content and text never clips.
@Composable
private fun rememberColumnFloor(rows: List<MonthlyDayRow>, columns: List<MonthlyColumn>): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val headerStyle = MaterialTheme.typography.labelMedium
    val bodyStyle = MaterialTheme.typography.bodySmall
    val headers = columns.map { stringResource(it.label) }
    return remember(rows, columns, headers, headerStyle, bodyStyle, density) {
        var widestPx = 0
        headers.forEach { widestPx = maxOf(widestPx, measurer.measure(it, headerStyle).size.width) }
        rows.forEach { row ->
            columns.forEach {
                widestPx = maxOf(widestPx, measurer.measure(it.value(row), bodyStyle).size.width)
            }
        }
        with(density) { widestPx.toDp() } + COLUMN_TEXT_CUSHION
    }
}

@Composable
private fun HeaderRow(
    columns: List<MonthlyColumn>,
    cellWidth: Dp,
    rowWidth: Dp,
    endInset: Dp,
    scrollState: ScrollState,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(vertical = 8.dp)
            // Floor the row at the card width so SpaceBetween has room to distribute; the
            // end inset sits inside that bound (not added on top) so the content stays
            // exactly the viewport width and doesn't trigger a spurious horizontal scroll.
            .widthIn(min = rowWidth)
            .padding(end = endInset)
            .semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        columns.forEach {
            Text(
                stringResource(it.label),
                modifier = Modifier.width(cellWidth),
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// classic themes' primary is near-black/near-white, so it barely reads as a highlight.
// mirror the sharia times box: classic-light gets a cream background with dark text,
// classic-dark a gold accent, others the normal primary tint.
@Composable
private fun todayAccentColor(themeColor: ThemeColor): Color =
    when {
        themeColor == ThemeColor.ClassicLight -> MaterialTheme.colorScheme.primary
        themeColor == ThemeColor.ClassicDark -> DarkTertiary
        else -> MaterialTheme.colorScheme.primary
    }

@Composable
private fun DayRow(
    row: MonthlyDayRow,
    columns: List<MonthlyColumn>,
    themeColor: ThemeColor,
    cellWidth: Dp,
    rowWidth: Dp,
    endInset: Dp,
    scrollState: ScrollState,
) {
    val accent = todayAccentColor(themeColor)
    val classicLightToday = row.isToday && themeColor == ThemeColor.ClassicLight
    // One merged node per day: TalkBack reads each time with its prayer name, plus "Today".
    val rowDescription = columns.map { stringResource(it.label) to it.value(row) }
        .joinToString(", ") { (name, value) -> "$name $value" }
        .let { if (row.isToday) "${stringResource(R.string.today)}, $it" else it }
    Row(
        Modifier
            .fillMaxWidth()
            .then(
                if (classicLightToday) {
                    Modifier
                        .clip(MaterialTheme.shapes.medium)
                        .background(ClassicHighlightBackground)
                } else {
                    Modifier
                },
            )
            .horizontalScroll(scrollState)
            .padding(vertical = 8.dp)
            .widthIn(min = rowWidth)
            .padding(end = endInset)
            .semantics(mergeDescendants = true) { contentDescription = rowDescription },
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        columns.forEach {
            Text(
                it.value(row),
                modifier = Modifier.width(cellWidth),
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (row.isToday) FontWeight.ExtraBold else FontWeight.Normal,
                color = if (row.isToday) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun previewRows() = (1..31).map { MonthlyDayRow(it.toString(), "03:59", "03:59", "03:59", "03:59", "03:59", isToday = it == 15) }

@Preview(showBackground = true)
@Composable
private fun HeaderRowPreview() {
    AlAzanThemePreview {
        HeaderRow(PRAYER_COLUMNS, 64.dp, 320.dp, ROW_END_INSET, rememberScrollState())
    }
}

@Preview(showBackground = true)
@Composable
private fun DayRowPreview() {
    AlAzanThemePreview {
        val scroll = rememberScrollState()
        Column {
            DayRow(
                MonthlyDayRow("15", "03:59", "13:00", "16:30", "20:15", "21:45", isToday = true),
                PRAYER_COLUMNS,
                ThemeColor.Default,
                64.dp,
                320.dp,
                ROW_END_INSET,
                scroll,
            )
            DayRow(
                MonthlyDayRow("16", "04:00", "13:00", "16:30", "20:16", "21:46"),
                PRAYER_COLUMNS,
                ThemeColor.Default,
                64.dp,
                320.dp,
                ROW_END_INSET,
                scroll,
            )
        }
    }
}

@Preview(heightDp = 600)
@Composable
private fun MonthlyViewPreview() {
    AlAzanThemePreview {
        MonthlyViewScreen(
            uiState = MonthlyViewUiState(
                anchorDate = LocalDate(2026, 11, 3),
                rows = previewRows(),
            ),
            onAction = {},
        )
    }
}
