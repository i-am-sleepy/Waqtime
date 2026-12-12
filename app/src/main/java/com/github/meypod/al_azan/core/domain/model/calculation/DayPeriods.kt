package com.github.meypod.al_azan.core.domain.model.calculation

import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

enum class PeriodKind {
    Tahajjud,
    Fajr,
    ForbiddenMorning,
    Ishraq,
    Chasht,
    ForbiddenNoon,
    Zawal,
    Dhuhr,
    Asr,
    ForbiddenEvening,
    Maghrib,
    Awwabin,
    Isha,
    ;

    val isForbidden: Boolean get() = this == ForbiddenMorning || this == ForbiddenNoon || this == ForbiddenEvening

    /** One of the five obligatory prayers. */
    val isMainPrayer: Boolean get() = this == Fajr || this == Dhuhr || this == Asr || this == Maghrib || this == Isha

    /**
     * Periods that sit on the main timeline, as opposed to ones that overlap another (Tahajjud and Isha share the night,
     * evening forbidden sits inside Asr, Awwabin inside Maghrib) or are a single moment (Zawal).
     */
    val isOnTimeline: Boolean get() = this != Zawal && this != ForbiddenEvening && this != Awwabin && this != Tahajjud
}

/** A named stretch of the day, [start] inclusive to [end] exclusive. [Zawal] is a single moment (start == end). */
data class Period(val kind: PeriodKind, val start: Instant, val end: Instant) {
    val isMoment: Boolean get() = end <= start

    /** The last minute that belongs to the period: what is printed as the end of the range. */
    val lastMinute: Instant get() = if (isMoment) start else end - 1.minutes

    fun isOngoing(now: Instant): Boolean = !isMoment && now >= start && now < end
}

/**
 * The day laid out the way Bangladeshi prayer apps print it: every prayer as a range that ends the
 * minute before the next one starts, plus the recommended and forbidden periods between them.
 *
 * Rules (read off the reference app's own output and the usual Hanafi conventions):
 *  - Tahajjud: last third of the night, until Fajr.
 *  - Fajr: Fajr until sunrise.
 *  - Forbidden (morning): sunrise for 15 minutes. Ishraq follows until Chasht.
 *  - Chasht: from a quarter of the way between sunrise and Maghrib, until the noon forbidden time.
 *  - Forbidden (noon): from 7 minutes before Dhuhr, printed until 2 minutes before it.
 *  - Salatuz Zawal: the moment Dhuhr starts.
 *  - Dhuhr until Asr, Asr until Maghrib.
 *  - Forbidden (evening): the last 15 minutes before Maghrib.
 *  - Maghrib until Isha; Awwabin covers the same span.
 *  - Isha until the next Fajr.
 */
object DayPeriods {
    const val FORBIDDEN_MORNING_MINUTES = 15
    const val FORBIDDEN_NOON_START_BEFORE_DHUHR = 7
    const val FORBIDDEN_NOON_END_BEFORE_DHUHR = 1
    const val FORBIDDEN_EVENING_MINUTES = 15

    private fun Instant.roundedToMinute(): Instant {
        val minuteMillis = 60_000L
        return Instant.fromEpochMilliseconds(Math.floorDiv(toEpochMilliseconds() + minuteMillis / 2, minuteMillis) * minuteMillis)
    }

    fun compute(
        /** Start of the last third of the night that ends at [fajr] (yesterday's Tahajjud time). */
        tahajjudStart: Instant?,
        fajr: Instant,
        sunrise: Instant,
        dhuhr: Instant,
        asr: Instant,
        maghrib: Instant,
        isha: Instant,
        /** Tomorrow's Fajr: where Isha ends. */
        nextFajr: Instant?,
    ): List<Period> {
        val ishraqStart = sunrise + FORBIDDEN_MORNING_MINUTES.minutes
        val chashtStart = (sunrise + (maghrib - sunrise) / 4).roundedToMinute()
        val noonStart = dhuhr - FORBIDDEN_NOON_START_BEFORE_DHUHR.minutes
        val noonEnd = dhuhr - FORBIDDEN_NOON_END_BEFORE_DHUHR.minutes
        return buildList {
            if (tahajjudStart != null && tahajjudStart < fajr) add(Period(PeriodKind.Tahajjud, tahajjudStart, fajr))
            add(Period(PeriodKind.Fajr, fajr, sunrise))
            add(Period(PeriodKind.ForbiddenMorning, sunrise, ishraqStart))
            add(Period(PeriodKind.Ishraq, ishraqStart, chashtStart))
            add(Period(PeriodKind.Chasht, chashtStart, noonStart))
            add(Period(PeriodKind.ForbiddenNoon, noonStart, noonEnd))
            add(Period(PeriodKind.Zawal, dhuhr, dhuhr))
            add(Period(PeriodKind.Dhuhr, dhuhr, asr))
            add(Period(PeriodKind.Asr, asr, maghrib))
            add(Period(PeriodKind.ForbiddenEvening, maghrib - FORBIDDEN_EVENING_MINUTES.minutes, maghrib))
            add(Period(PeriodKind.Maghrib, maghrib, isha))
            add(Period(PeriodKind.Awwabin, maghrib, isha))
            add(Period(PeriodKind.Isha, isha, nextFajr ?: isha))
        }
    }

    /**
     * The timeline period that contains [now], if any. [previousIsha] is last night's Isha (it ends at today's Fajr),
     * which is still the current prayer in the hours after midnight, before today's own list begins.
     */
    fun current(periods: List<Period>, now: Instant, previousIsha: Period? = null): Period? =
        periods.firstOrNull { it.kind.isOnTimeline && it.isOngoing(now) }
            ?: previousIsha?.takeIf { it.isOngoing(now) }

    /** The forbidden-prayer window running at [now], if any. It takes over the "current" display from the prayer it sits inside. */
    fun ongoingForbidden(periods: List<Period>, now: Instant): Period? =
        periods.firstOrNull { it.kind.isForbidden && it.isOngoing(now) }

    /** The next obligatory prayer that starts after [now]. */
    fun nextMainPrayer(periods: List<Period>, now: Instant): Period? =
        periods.firstOrNull { it.kind.isMainPrayer && it.start > now }
}
