package com.github.meypod.al_azan.core.domain.model.calculation

import io.github.meypod.adhan_kotlin.Coordinates
import io.github.meypod.adhan_kotlin.PrayerTimes
import io.github.meypod.adhan_kotlin.data.DateComponents
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.time.Instant

/**
 * Accuracy gate: Waqtime's Bangladesh profile must reproduce the official IFB Ramadan 2026
 * timetable for Dhaka to within one minute on every day.
 */
class BangladeshProfileTest {
    private data class Official(val year: Int, val month: Int, val day: Int, val sahri: Int, val fajr: Int, val iftar: Int)

    private fun hm(s: String): Int {
        val (h, m) = s.split(":").map { it.trim().toInt() }
        return h * 60 + m
    }

    /** Minute of the day in Asia/Dhaka (UTC+6, no daylight saving). */
    private fun dhakaMinute(i: Instant): Int =
        Math.floorMod(Math.floorDiv(i.toEpochMilliseconds(), 60_000L) + 6 * 60, 1440L).toInt()

    private fun load(): List<Official> {
        val text = checkNotNull(javaClass.classLoader?.getResourceAsStream("ifb_dhaka_ramadan_2026.csv")) {
            "fixture missing"
        }.bufferedReader().readText()
        return text.lines().filter { it.isNotBlank() && !it.startsWith("#") }.map { line ->
            val c = line.split(",")
            val d = c[0].split("-").map { it.toInt() }
            Official(d[0], d[1], d[2], hm(c[1]), hm(c[2]), hm(c[3]))
        }
    }

    @Test
    fun `dhaka ramadan 2026 matches official IFB times within one minute`() {
        val dhaka = Coordinates(23.7104, 90.40744)
        val rows = load()
        assertTrue("expected 30 days of fixtures, got ${rows.size}", rows.size == 30)

        val fajrErr = mutableListOf<Int>()
        val iftarErr = mutableListOf<Int>()
        val sahriErr = mutableListOf<Int>()
        for (r in rows) {
            val date = DateComponents(r.year, r.month, r.day)
            val times = PrayerTimes(dhaka, date, BangladeshProfile.parameters)
            fajrErr += r.fajr - dhakaMinute(times.fajr)
            iftarErr += r.iftar - dhakaMinute(times.maghrib)
            sahriErr += r.sahri - dhakaMinute(BangladeshProfile.sahriEnd(dhaka, date))
        }
        fun summary(name: String, e: List<Int>) =
            "BDTEST $name: errors(official-computed) min=${e.min()} max=${e.max()} exact=${e.count { it == 0 }}/${e.size} list=$e"
        val report = listOf(summary("fajr", fajrErr), summary("iftar", iftarErr), summary("sahri", sahriErr))
        report.forEach { println(it) }
        val worst = maxOf(fajrErr.maxOf { abs(it) }, iftarErr.maxOf { abs(it) }, sahriErr.maxOf { abs(it) })
        assertTrue("Worst error $worst min exceeds 1 minute.\n" + report.joinToString("\n"), worst <= 1)
    }
}
