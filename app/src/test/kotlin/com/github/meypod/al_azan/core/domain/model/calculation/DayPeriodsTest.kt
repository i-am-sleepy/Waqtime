package com.github.meypod.al_azan.core.domain.model.calculation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Instant

/** Reproduces the day layout of the reference app for 10 December (times in minutes after midnight, UTC used as a plain clock). */
class DayPeriodsTest {
    private fun at(h: Int, m: Int, dayOffset: Int = 0) = Instant.fromEpochMilliseconds(((dayOffset * 24 + h) * 60L + m) * 60_000L)

    private fun clock(i: Instant): String {
        val minutes = Math.floorMod(i.toEpochMilliseconds() / 60_000L, 1440L).toInt()
        return "%d:%02d".format(minutes / 60, minutes % 60)
    }

    private val periods = DayPeriods.compute(
        tahajjudStart = at(1, 15),
        fajr = at(5, 17),
        sunrise = at(6, 39),
        dhuhr = at(11, 57),
        asr = at(15, 37),
        maghrib = at(17, 13),
        isha = at(18, 35),
        nextFajr = at(5, 17, dayOffset = 1),
    )

    private fun range(kind: PeriodKind): String {
        val p = periods.first { it.kind == kind }
        return if (p.isMoment) clock(p.start) else clock(p.start) + "-" + clock(p.lastMinute)
    }

    @Test
    fun `ranges match the reference layout`() {
        assertEquals("1:15-5:16", range(PeriodKind.Tahajjud))
        assertEquals("5:17-6:38", range(PeriodKind.Fajr))
        assertEquals("6:39-6:53", range(PeriodKind.ForbiddenMorning))
        assertEquals("6:54-9:17", range(PeriodKind.Ishraq))
        assertEquals("9:18-11:49", range(PeriodKind.Chasht))
        assertEquals("11:50-11:55", range(PeriodKind.ForbiddenNoon))
        assertEquals("11:57", range(PeriodKind.Zawal))
        assertEquals("11:57-15:36", range(PeriodKind.Dhuhr))
        assertEquals("15:37-17:12", range(PeriodKind.Asr))
        assertEquals("16:58-17:12", range(PeriodKind.ForbiddenEvening))
        assertEquals("17:13-18:34", range(PeriodKind.Maghrib))
        assertEquals("17:13-18:34", range(PeriodKind.Awwabin))
        assertEquals("18:35-5:16", range(PeriodKind.Isha))
    }

    @Test
    fun `current and next prayer are picked from the timeline`() {
        val now = at(14, 8)
        assertEquals(PeriodKind.Dhuhr, DayPeriods.current(periods, now)?.kind)
        assertEquals(PeriodKind.Asr, DayPeriods.nextMainPrayer(periods, now)?.kind)
        // Inside the evening forbidden window the current period is still Asr, not the overlay.
        assertEquals(PeriodKind.Asr, DayPeriods.current(periods, at(17, 0))?.kind)
        // Between the forbidden-noon window and Dhuhr there is a one minute gap with no period.
        assertNull(DayPeriods.current(periods, at(11, 56)))
        assertNotNull(DayPeriods.current(periods, at(11, 57)))
    }

    @Test
    fun `isha stays the current prayer through the night, including after midnight`() {
        val lastNightsIsha = Period(PeriodKind.Isha, at(18, 35, dayOffset = -1), at(5, 17))
        // After midnight, before today's list has anything running: last night's Isha.
        assertEquals(PeriodKind.Isha, DayPeriods.current(periods, at(0, 30), lastNightsIsha)?.kind)
        // Without it there would be no current period at that hour.
        assertNull(DayPeriods.current(periods, at(0, 30)))
        // Tahajjud overlaps the night but does not replace Isha as the current prayer.
        assertEquals(PeriodKind.Isha, DayPeriods.current(periods, at(2, 0), lastNightsIsha)?.kind)
        // From Fajr on, today's list takes over.
        assertEquals(PeriodKind.Fajr, DayPeriods.current(periods, at(5, 30), lastNightsIsha)?.kind)
    }

    @Test
    fun `a running forbidden window is reported so it can override the current prayer`() {
        assertEquals(PeriodKind.ForbiddenMorning, DayPeriods.ongoingForbidden(periods, at(6, 45))?.kind)
        assertEquals(PeriodKind.ForbiddenNoon, DayPeriods.ongoingForbidden(periods, at(11, 52))?.kind)
        assertEquals(PeriodKind.ForbiddenEvening, DayPeriods.ongoingForbidden(periods, at(17, 0))?.kind)
        assertNull(DayPeriods.ongoingForbidden(periods, at(14, 8)))
        // The window is over once Maghrib starts.
        assertNull(DayPeriods.ongoingForbidden(periods, at(17, 13)))
        // The prayer underneath is unchanged, so the UI can still tell what the next prayer is.
        assertEquals(PeriodKind.Asr, DayPeriods.current(periods, at(17, 0))?.kind)
        assertEquals(PeriodKind.Maghrib, DayPeriods.nextMainPrayer(periods, at(17, 0))?.kind)
    }
}
