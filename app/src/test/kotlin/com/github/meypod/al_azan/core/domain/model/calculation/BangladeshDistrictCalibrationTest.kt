package com.github.meypod.al_azan.core.domain.model.calculation

import io.github.meypod.adhan_kotlin.CalculationParameters
import io.github.meypod.adhan_kotlin.Coordinates
import io.github.meypod.adhan_kotlin.PrayerTimes
import io.github.meypod.adhan_kotlin.data.DateComponents
import io.github.meypod.adhan_kotlin.model.Rounding
import org.junit.Ignore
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
        if (kept.size < 20) return Score(label, 0.0, 0.0, kept.size)
        return Score(label, 100.0 * kept.count { it == 0 } / kept.size, 100.0 * kept.count { abs(it) <= 1 } / kept.size, kept.size)
    }

    private fun top(name: String, s: List<Score>) =
        s.sortedWith(compareByDescending<Score> { it.within1Pct }.thenByDescending { it.exactPct }).take(7)
            .forEach { println("BDDIST $name ${it.label} exact=%.1f%% within1=%.1f%% n=${it.n}".format(it.exactPct, it.within1Pct)) }

    private val rules: Map<String, (Double) -> Int> = mapOf(
        "round" to { x -> floor(x + 0.5).toInt() }, "floor" to { x -> floor(x).toInt() }, "ceil" to { x -> ceil(x).toInt() },
    )

    @Ignore("diagnostic, run on demand")
    @Test
    fun grid() {
        val rows = load()
        val dhakaIdx = rows.indices.filter { rows[it].name == "Dhaka" }
        val base = BangladeshProfile.parameters.copy(rounding = Rounding.NONE)
        fun times(p: CalculationParameters) = rows.map { PrayerTimes(it.c, it.d, p) }

        val fajrAll = mutableListOf<Score>(); val fajrDhaka = mutableListOf<Score>()
        val sahriAll = mutableListOf<Score>(); val sahriDhaka = mutableListOf<Score>()
        var a = 17.0
        while (a <= 18.61) {
            val xs = times(base.copy(fajrAngle = a)).map { minutes(it.fajr) }
            for ((rn, rule) in rules) for (k in -1..3) {
                val lbl = "angle=%.2f %s k=%d".format(a, rn, k)
                val fe = rows.indices.map { rows[it].fajr - (rule(xs[it]) + k) }
                val se = rows.indices.map { rows[it].sahri - (rule(xs[it]) + k) }
                fajrAll += score(lbl, fe); sahriAll += score(lbl, se)
                fajrDhaka += score(lbl, dhakaIdx.map { fe[it] }); sahriDhaka += score(lbl, dhakaIdx.map { se[it] })
            }
            a += 0.05
        }
        top("fajr ALL", fajrAll); top("fajr DHAKA", fajrDhaka)
        top("sahri ALL", sahriAll); top("sahri DHAKA", sahriDhaka)

        val sun = times(base.copy(maghribAngle = 0.0)).map { minutes(it.maghrib) }
        val iftarAll = mutableListOf<Score>(); val iftarDhaka = mutableListOf<Score>()
        for ((rn, rule) in rules) {
            var m = -1.0
            while (m <= 3.01) {
                val e = rows.indices.map { rows[it].iftar - rule(sun[it] + m) }
                val lbl = "sunset%+.1f %s".format(m, rn)
                iftarAll += score(lbl, e); iftarDhaka += score(lbl, dhakaIdx.map { e[it] })
                m += 0.1
            }
        }
        top("iftar ALL", iftarAll); top("iftar DHAKA", iftarDhaka)
    }
}
