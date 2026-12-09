package com.github.meypod.al_azan.core.domain.model.calculation

import io.github.meypod.adhan_kotlin.Coordinates
import io.github.meypod.adhan_kotlin.PrayerTimes
import io.github.meypod.adhan_kotlin.data.DateComponents
import io.github.meypod.adhan_kotlin.model.Rounding
import org.junit.Test
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.time.Instant

/** Diagnostic only: prints which angle/margin/rounding rules best reproduce the official Dhaka figures. */
class BangladeshCalibrationTest {
    private data class Official(val y: Int, val m: Int, val d: Int, val sahri: Int, val fajr: Int, val iftar: Int)

    private fun hm(s: String): Int {
        val (h, m) = s.split(":").map { it.trim().toInt() }
        return h * 60 + m
    }

    private fun load(): List<Official> {
        val text = checkNotNull(javaClass.classLoader?.getResourceAsStream("ifb_dhaka_ramadan_2026.csv")).bufferedReader().readText()
        return text.lines().filter { it.isNotBlank() && !it.startsWith("#") }.map { line ->
            val c = line.split(",")
            val d = c[0].split("-").map { it.toInt() }
            Official(d[0], d[1], d[2], hm(c[1]), hm(c[2]), hm(c[3]))
        }
    }

    /** Minutes since local midnight in Asia/Dhaka, keeping the seconds as a fraction. */
    private fun dhakaMinutes(i: Instant): Double {
        val ms = i.toEpochMilliseconds() + 6 * 3_600_000L
        return Math.floorMod(ms, 86_400_000L) / 60_000.0
    }

    private data class Result(val label: String, val exact: Int, val maxAbs: Int)

    private fun best(name: String, results: List<Result>) {
        val ranked = results.sortedWith(compareBy<Result> { if (it.maxAbs <= 1) 0 else 1 }.thenByDescending { it.exact })
        ranked.take(6).forEach { println("BDGRID $name ${it.label} exact=${it.exact}/30 maxAbs=${it.maxAbs}") }
    }

    private val rules: Map<String, (Double) -> Int> = mapOf(
        "round" to { x -> floor(x + 0.5).toInt() },
        "floor" to { x -> floor(x).toInt() },
        "ceil" to { x -> ceil(x).toInt() },
    )

    @Test
    fun grid() {
        val dhaka = Coordinates(23.7104, 90.40744)
        val rows = load()
        val base = BangladeshProfile.parameters.copy(rounding = Rounding.NONE)
        fun raw(p: io.github.meypod.adhan_kotlin.CalculationParameters) =
            rows.map { PrayerTimes(dhaka, DateComponents(it.y, it.m, it.d), p) }

        // Fajr and Sahri: vary the dawn angle.
        val fajrRes = mutableListOf<Result>()
        val sahriRes = mutableListOf<Result>()
        var a = 17.0
        while (a <= 19.01) {
            val times = raw(base.copy(fajrAngle = a))
            val xs = times.map { dhakaMinutes(it.fajr) }
            for ((rn, rule) in rules) for (k in -2..3) {
                val fe = rows.indices.map { rows[it].fajr - (rule(xs[it]) + k) }
                fajrRes += Result("angle=%.2f rule=%s k=%d".format(a, rn, k), fe.count { it == 0 }, fe.maxOf { abs(it) })
                val se = rows.indices.map { rows[it].sahri - (rule(xs[it]) + k) }
                sahriRes += Result("angle=%.2f rule=%s k=%d".format(a, rn, k), se.count { it == 0 }, se.maxOf { abs(it) })
            }
            a += 0.05
        }
        best("fajr", fajrRes)
        best("sahri", sahriRes)

        // Iftar: sunset plus a margin, or a below-horizon Maghrib angle.
        val iftarRes = mutableListOf<Result>()
        val sunset = raw(base.copy(maghribAngle = 0.0)).map { dhakaMinutes(it.maghrib) }
        for ((rn, rule) in rules) {
            var m = 0.0
            while (m <= 4.01) {
                val e = rows.indices.map { rows[it].iftar - rule(sunset[it] + m) }
                iftarRes += Result("sunset+%.1f rule=%s".format(m, rn), e.count { it == 0 }, e.maxOf { abs(it) })
                m += 0.1
            }
        }
        var b = 0.9
        while (b <= 1.8) {
            val xs = raw(base.copy(maghribAngle = b)).map { dhakaMinutes(it.maghrib) }
            for ((rn, rule) in rules) {
                val e = rows.indices.map { rows[it].iftar - rule(xs[it]) }
                iftarRes += Result("maghribAngle=%.2f rule=%s".format(b, rn), e.count { it == 0 }, e.maxOf { abs(it) })
            }
            b += 0.05
        }
        best("iftar", iftarRes)
        println("BDGRID raw sunset sample day1=%.2f day15=%.2f day30=%.2f".format(sunset[0], sunset[14], sunset[29]))
    }
}
