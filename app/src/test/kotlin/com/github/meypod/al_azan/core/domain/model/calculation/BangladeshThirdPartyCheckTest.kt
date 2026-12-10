package com.github.meypod.al_azan.core.domain.model.calculation

import io.github.meypod.adhan_kotlin.CalculationMethod
import io.github.meypod.adhan_kotlin.Coordinates
import io.github.meypod.adhan_kotlin.Madhab
import io.github.meypod.adhan_kotlin.PrayerTimes
import io.github.meypod.adhan_kotlin.data.DateComponents
import io.github.meypod.adhan_kotlin.model.Rounding
import org.junit.Test
import kotlin.time.Instant

/** Diagnostic: compares the library with a few Dhaka times printed by third-party Bangladeshi timetables (not official). */
class BangladeshThirdPartyCheckTest {
    private fun hm(s: String): Int { val (h, m) = s.split(":").map { it.toInt() }; return h * 60 + m }
    private fun minutes(i: Instant): Double = Math.floorMod(i.toEpochMilliseconds() + 6 * 3_600_000L, 86_400_000L) / 60_000.0

    @Test
    fun compare() {
        val dhaka = Coordinates(23.7104, 90.40744)
        val raw = CalculationMethod.KARACHI.parameters.copy(
            madhab = Madhab.HANAFI,
            rounding = Rounding.NONE,
            methodAdjustments = CalculationMethod.KARACHI.parameters.methodAdjustments.copy(dhuhr = 0, maghrib = 0, isha = 0),
        )
        // date, source, Fajr, Dhuhr, Asr, Maghrib, Isha (as printed)
        val samples = listOf(
            listOf("2026-12-08", "kivabe", "05:11", "11:54", "15:36", "17:12", "18:34"),
            listOf("2026-11-30", "emythmakers", "05:05", "11:51", "15:35", "17:15", "18:33"),
            listOf("2026-01-25", "kivabe", "05:24", "12:14", "16:03", "17:43", "18:59"),
            listOf("2026-12-01", "al-habib", "05:05", "11:51", "15:37", "17:12", "18:32"),
        )
        for (s in samples) {
            val d = s[0].split("-").map { it.toInt() }
            val t = PrayerTimes(dhaka, DateComponents(d[0], d[1], d[2]), raw)
            val lib = listOf(
                "Fajr18" to minutes(t.fajr), "Dhuhr" to minutes(t.dhuhr), "AsrHanafi" to minutes(t.asr),
                "Sunset" to minutes(t.sunset), "Isha18" to minutes(t.isha),
            )
            val listed = listOf(hm(s[2]), hm(s[3]), hm(s[4]), hm(s[5]), hm(s[6]))
            val line = lib.indices.joinToString(" ") { i -> "%s listed-lib=%+.1f".format(lib[i].first, listed[i] - lib[i].second) }
            println("BDTP ${s[0]} ${s[1]}: $line")
        }
    }
}
