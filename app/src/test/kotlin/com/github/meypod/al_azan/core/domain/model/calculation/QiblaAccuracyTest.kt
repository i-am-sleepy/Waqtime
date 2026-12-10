package com.github.meypod.al_azan.core.domain.model.calculation

import io.github.meypod.adhan_kotlin.Coordinates
import io.github.meypod.adhan_kotlin.Qibla
import org.junit.Assert.assertEquals
import org.junit.Test

/** Qibla bearings (degrees clockwise from true north) for Bangladeshi cities, against the great-circle bearing to the Kaaba. */
class QiblaAccuracyTest {
    private fun check(name: String, lat: Double, lon: Double, expected: Double) {
        assertEquals(name, expected, Qibla(Coordinates(lat, lon)).direction, 0.15)
    }

    @Test
    fun `qibla bearing for bangladeshi cities`() {
        check("Dhaka", 23.7104, 90.40744, 277.66)
        check("Chattogram", 22.3569, 91.7832, 279.26)
        check("Sylhet", 24.8949, 91.8687, 277.01)
        check("Rajshahi", 24.3745, 88.6042, 276.48)
    }
}
