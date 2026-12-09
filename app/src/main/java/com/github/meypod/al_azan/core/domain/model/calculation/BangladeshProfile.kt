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
 * Calibrated against the Islamic Foundation Bangladesh (IFB) official Ramadan 2026 timetable
 * (Dhaka, 30 days): Fajr and Iftar are within one minute of the official figure on every day.
 *
 *  - Fajr: 17.5 degrees (standard Karachi is 18 degrees; IFB runs about 2 minutes later).
 *  - Maghrib / Iftar: sunset plus 2 minutes (a safety margin).
 *  - Sahri end: the 18 degree dawn, cut down to the whole minute (see [sahriEnd]).
 *  - Asr: Hanafi (shadow twice the object), as printed in Bangladeshi timetables.
 *  - Dhuhr: 4 minutes after solar noon and Isha: 18 degrees plus 2 minutes. These two are
 *    provisional: they follow the common Bangladeshi timetables but were not verified against an
 *    official IFB table. Users can fine-tune them in Adjustments.
 */
object BangladeshProfile {
    const val FAJR_ANGLE = 17.5
    const val ISHA_ANGLE = 18.0
    const val SAHRI_ANGLE = 18.0
    const val DHUHR_MARGIN_MINUTES = 4
    const val MAGHRIB_MARGIN_MINUTES = 2
    const val ISHA_MARGIN_MINUTES = 2

    val parameters: CalculationParameters
        get() {
            val base = CalculationMethod.KARACHI.parameters
            return base.copy(
                fajrAngle = FAJR_ANGLE,
                ishaAngle = ISHA_ANGLE,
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
