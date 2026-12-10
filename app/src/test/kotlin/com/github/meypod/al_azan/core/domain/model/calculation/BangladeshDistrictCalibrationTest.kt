package com.github.meypod.al_azan.core.domain.model.calculation

import io.github.meypod.adhan_kotlin.CalculationParameters
import io.github.meypod.adhan_kotlin.Coordinates
import io.github.meypod.adhan_kotlin.PrayerTimes
import io.github.meypod.adhan_kotlin.data.DateComponents
import io.github.meypod.adhan_kotlin.model.Rounding
import org.junit.Test
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.time.Instant

/** Diagnostic: which rules best reproduce the official IFB figures across all districts. */
class BangladeshDistrictCalibrationTest {
    private data class Row(val c: Coordinates, val d: DateComponents, val sahri: Int, val fajr: Int, val iftar: Int, val name: String)

    private fun hm(s: String): Int { val (h, m) = s.split(":").map { it.toInt() }; return h * 60 + m }

    private fun load(): List<Row> {
        val text = checkNotNull(javaClass.classLoader?.getResourceAsStream("ifb_districts_ramadan_2026.csv")).bufferedReader().readText()
        return text.lines().filter { it.isNotBlank() && !it.startsWith("#") }.map { l ->
            val c = l.split(",")
            val d = c[3].split("-").map { it.toInt() }
            Row(Coordinates(c[1].toDouble(), c[2].toDouble()), DateComponents(d[0], d[1], d[2]), hm(c[4]), hm(c[5]), hm(c[6]), c[0])
        }
    }

    private fun minutes(i: Instant): Double =
        Math.floorMod(i.toEpochMilliseconds() + 6 * 3_600_000L, 86_400_000L) / 60_000.0

    private data class Score(val label: String, val exactPct: Double, val within1Pct: Double, val n: Int)

    private fun score(label: String, errs: List<Int>): Score {
        val kept = errs.filter { abs(it) <= 3 } // drop known typos in the source table
        return Score(label, 100.0 * kept.count { it == 0 } / kept.size, 100.0 * kept.count { abs(it) <= 1 } / kept.size, kept.size)
    }

    private fun top(name: String, s: List<Score>) =
        s.sortedWith(compareByDescending<Score> { it.within1Pct }.thenByDescending { it.exactPct }).take(8)
            .forEach { println("BDDIST $name ${it.label} exact=%.1f%% within1=%.1f%% n=${it.n}".format(it.exactPct, it.within1Pct)) }

    private val rules: Map<String, (Double) -> Int> = mapOf(
        "round" to { x -> floor(x + 0.5).toInt() }, "floor" to { x -> floor(x).toInt() }, "ceil" to { x -> ceil(x).toInt() },
    )

    @Test
    fun grid() {
        val rows = load()
        val base = BangladeshProfile.parameters.copy(rounding = Rounding.NONE)
        fun times(p: CalculationParameters) = rows.map { PrayerTimes(it.c, it.d, p) }

        val fajrS = mutableListOf<Score>()
        val sahriS = mutableListOf<Score>()
        var a = 17.0
        while (a <= 18.51) {
            val xs = times(base.copy(fajrAngle = a)).map { minutes(it.fajr) }
            for ((rn, rule) in rules) for (k in -2..3) {
                fajrS += score("angle=%.2f %s k=%d".format(a, rn, k), rows.indices.map { rows[it].fajr - (rule(xs[it]) + k) })
                sahriS += score("angle=%.2f %s k=%d".format(a, rn, k), rows.indices.map { rows[it].sahri - (rule(xs[it]) + k) })
            }
            a += 0.05
        }
        top("fajr", fajrS)
        top("sahri", sahriS)

        val sun = times(base.copy(maghribAngle = 0.0)).map { minutes(it.maghrib) }
        val iftarS = mutableListOf<Score>()
        for ((rn, rule) in rules) {
            var m = -1.0
            while (m <= 3.01) {
                iftarS += score("sunset%+.1f %s".format(m, rn), rows.indices.map { rows[it].iftar - rule(sun[it] + m) })
                m += 0.1
            }
        }
        top("iftar", iftarS)

        // Per-district view for the simplest candidate: iftar = floor(sunset + 0.3).
        val byD = rows.indices.groupBy { rows[it].name }
        val worst = byD.map { (n, idx) ->
            n to idx.map { rows[it].iftar - floor(sun[it] + 0.3).toInt() }.filter { abs(it) <= 3 }.let { e -> e.count { it == 0 } * 100.0 / e.size }
        }.sortedBy { it.second }.take(6)
        worst.forEach { println("BDDIST iftar-floor0.3 weakest district ${it.first}: exact=%.0f%%".format(it.second)) }
    }
}
