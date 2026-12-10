package com.github.meypod.al_azan.core.domain.model.calculation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Instant

class ForbiddenTimesTest {
    private fun at(minute: Int) = Instant.fromEpochMilliseconds(minute * 60_000L)

    @Test
    fun `windows follow sunrise, dhuhr and sunset`() {
        val w = ForbiddenTimes.windows(sunrise = at(360), dhuhr = at(720), sunset = at(1080))
        assertEquals(at(360) to at(375), w[0].start to w[0].end)
        assertEquals(at(710) to at(720), w[1].start to w[1].end)
        assertEquals(at(1065) to at(1080), w[2].start to w[2].end)
    }

    @Test
    fun `ongoing is inclusive of start and exclusive of end`() {
        val w = ForbiddenTimes.windows(at(360), at(720), at(1080))[0]
        assertTrue(w.isOngoing(at(360)))
        assertTrue(w.isOngoing(at(374)))
        assertFalse(w.isOngoing(at(375)))
        assertFalse(w.isOngoing(at(359)))
    }
}
