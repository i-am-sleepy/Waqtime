package com.github.meypod.al_azan.core.domain.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class BanglaCalendarTest {
    private fun bn(y: Int, m: Int, d: Int) = BanglaCalendar.fromGregorian(LocalDate.of(y, m, d)).let { Triple(it.year, it.month, it.day) }

    @Test
    fun `matches the reference app on 10 December 2026`() {
        assertEquals(Triple(1433, 8, 25), bn(2026, 12, 10)) // 25 Agrahayon 1433
    }

    @Test
    fun `year boundary at Pohela Boishakh`() {
        assertEquals(Triple(1432, 12, 30), bn(2026, 4, 13)) // 30 Choitro 1432
        assertEquals(Triple(1433, 1, 1), bn(2026, 4, 14)) // 1 Boishakh 1433
    }

    @Test
    fun `month starts follow the revised calendar`() {
        assertEquals(Triple(1433, 2, 1), bn(2026, 5, 15))
        assertEquals(Triple(1433, 3, 1), bn(2026, 6, 15))
        assertEquals(Triple(1433, 4, 1), bn(2026, 7, 16))
        assertEquals(Triple(1433, 5, 1), bn(2026, 8, 16))
        assertEquals(Triple(1433, 6, 1), bn(2026, 9, 16))
        assertEquals(Triple(1433, 7, 1), bn(2026, 10, 17))
        assertEquals(Triple(1433, 8, 1), bn(2026, 11, 16))
        assertEquals(Triple(1433, 9, 1), bn(2026, 12, 16))
        assertEquals(Triple(1433, 10, 1), bn(2027, 1, 15))
        assertEquals(Triple(1433, 11, 1), bn(2027, 2, 14))
        assertEquals(Triple(1433, 12, 1), bn(2027, 3, 15))
    }

    @Test
    fun `falgun has 30 days when the Gregorian year is a leap year`() {
        assertEquals(Triple(1434, 11, 16), bn(2028, 2, 29))
        assertEquals(Triple(1434, 11, 30), bn(2028, 3, 14))
        assertEquals(Triple(1434, 12, 1), bn(2028, 3, 15))
        assertEquals(Triple(1433, 11, 29), bn(2027, 3, 14))
    }

    @Test
    fun `formats in English and in Bangla`() {
        val d = BanglaCalendar.fromGregorian(LocalDate.of(2026, 12, 10))
        assertEquals("25 Agrahayon 1433", d.format(bangla = false))
        assertEquals("\u09E8\u09EB \u0985\u0997\u09CD\u09B0\u09B9\u09BE\u09AF\u09BC\u09A3 \u09E7\u09EA\u09E9\u09E9", d.format(bangla = true))
    }
}
