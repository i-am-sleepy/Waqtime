package com.github.meypod.al_azan.core.domain.model.calculation

import io.github.meypod.adhan_kotlin.CalculationMethod
import io.github.meypod.adhan_kotlin.CalculationParameters
import io.github.meypod.adhan_kotlin.Coordinates
import io.github.meypod.adhan_kotlin.Madhab
import io.github.meypod.adhan_kotlin.PrayerTimes
import io.github.meypod.adhan_kotlin.data.DateComponents
import io.github.meypod.adhan_kotlin.model.Rounding
import kotlin.time.Instant

/**
 * Waqtime's "Bangladesh (Islamic Foundation)" calculation profile.
 *
 * Calibrated with the real Adhan library against the IFB official Ramadan 2026 timetable
 * (all 30 Dhaka days within one minute; 98 to 99% of all 63 districts within one minute):
 *
 *  - Fajr: 17.55 degrees (standard Karachi is 18 degrees; IFB's Fajr runs about 2 minutes later).
 *  - Maghrib / Iftar: about 1.7 minutes after sunset (see [MAGHRIB_ANGLE]).
 *  - Sahri end: the 18.1 degree dawn cut down to the whole minute (see [sahriEnd]).
 *  - Asr: Hanafi (shadow twice the object), as printed in Bangladeshi timetables.
 *  - Dhuhr (+4 min after solar noon) and Isha (18 degrees, +2 min) are provisional: they follow common
 *    Bangladeshi timetables but were not verified against an official IFB table. Users can
 *    fine-tune them in Adjustments.
 */
object BangladeshProfile {
    const val FAJR_ANGLE = 17.55
    const val ISHA_ANGLE = 18.0
    const val SAHRI_ANGLE = 18.1

    /**
     * Sun altitude (degrees below the horizon) for Maghrib/Iftar. Standard sunset is 0.833; the library
     * only uses this angle when it is later than sunset, so 0.98 (about 40 seconds later) plus a 1 minute
     * margin reproduces the official Iftar (about sunset + 1.7 minutes) on the Dhaka timetable.
     */
    const val MAGHRIB_ANGLE = 0.98
    const val MAGHRIB_MARGIN_MINUTES = 1
    /**
     * Bangladesh starts Hijri months by local moon sighting, which usually puts it one day behind the
     * calculated Umm al-Qura calendar the app shows by default. Applied once for Bangladesh locations;
     * the Hijri date adjustment setting can still be changed afterwards.
     */
    const val HIJRI_DAY_OFFSET = -1
    const val DHUHR_MARGIN_MINUTES = 4
    const val ISHA_MARGIN_MINUTES = 2

    val parameters: CalculationParameters
        get() {
            val base = CalculationMethod.KARACHI.parameters
            return base.copy(
                fajrAngle = FAJR_ANGLE,
                ishaAngle = ISHA_ANGLE,
                maghribAngle = MAGHRIB_ANGLE,
                madhab = Madhab.HANAFI,
                methodAdjustments = base.methodAdjustments.copy(
                    dhuhr = DHUHR_MARGIN_MINUTES,
                    maghrib = MAGHRIB_MARGIN_MINUTES,
                    isha = ISHA_MARGIN_MINUTES,
                ),
            )
        }

    /** True when [params] are exactly this profile (so the UI can show its name). */
    fun matches(params: CalculationParameters?): Boolean {
        if (params == null) return false
        val ref = parameters
        return params.method == ref.method &&
            params.fajrAngle == ref.fajrAngle &&
            params.ishaAngle == ref.ishaAngle &&
            params.ishaInterval == ref.ishaInterval &&
            params.maghribAngle == ref.maghribAngle &&
            params.madhab == ref.madhab &&
            params.methodAdjustments == ref.methodAdjustments
    }

    /**
     * Last moment to eat before the fast: the 18 degree dawn, dropped to the start of its minute.
     * Rounding down is the safe side for Sahri, and it matches the official Dhaka figures.
     */
    fun sahriEnd(coordinates: Coordinates, date: DateComponents): Instant {
        val dawn = PrayerTimes(
            coordinates,
            date,
            parameters.copy(fajrAngle = SAHRI_ANGLE, rounding = Rounding.NONE),
        ).fajr
        val minuteMillis = 60_000L
        return Instant.fromEpochMilliseconds(Math.floorDiv(dawn.toEpochMilliseconds(), minuteMillis) * minuteMillis)
    }
}
