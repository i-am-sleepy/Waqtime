package com.github.meypod.al_azan.core.domain.model.calculation

import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** A span of the day in which voluntary prayer is not offered. */
data class ForbiddenWindow(val kind: Kind, val start: Instant, val end: Instant) {
    enum class Kind { Morning, Noon, Evening }

    fun isOngoing(now: Instant): Boolean = now >= start && now < end
}

/**
 * The three forbidden (makruh) prayer windows in the Hanafi convention used in Bangladesh:
 * after sunrise, at the zenith just before Dhuhr, and shortly before sunset.
 * The durations are the commonly quoted ones; they are conventions, not astronomical facts.
 */
object ForbiddenTimes {
    const val MORNING_MINUTES = 15
    const val NOON_MINUTES = 10
    const val EVENING_MINUTES = 15

    fun windows(sunrise: Instant, dhuhr: Instant, sunset: Instant): List<ForbiddenWindow> = listOf(
        ForbiddenWindow(ForbiddenWindow.Kind.Morning, sunrise, sunrise + MORNING_MINUTES.minutes),
        ForbiddenWindow(ForbiddenWindow.Kind.Noon, dhuhr - NOON_MINUTES.minutes, dhuhr),
        ForbiddenWindow(ForbiddenWindow.Kind.Evening, sunset - EVENING_MINUTES.minutes, sunset),
    )
}
