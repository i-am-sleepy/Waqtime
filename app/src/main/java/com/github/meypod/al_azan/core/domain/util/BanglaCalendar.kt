package com.github.meypod.al_azan.core.domain.util

import java.time.LocalDate
import java.time.Year
import java.time.temporal.ChronoUnit

/** A date in the Bangladeshi national Bangla calendar (Bangabda). [month] is 1 (Boishakh) to 12 (Choitro). */
data class BanglaDate(val year: Int, val month: Int, val day: Int) {
    fun format(bangla: Boolean): String {
        val name = (if (bangla) BanglaCalendar.MONTHS_BN else BanglaCalendar.MONTHS_EN)[month - 1]
        val text = "$day $name $year"
        return if (bangla) BanglaCalendar.toBanglaDigits(text) else text
    }
}

/**
 * The revised Bangla calendar of Bangladesh (Bangla Academy, adopted 2019): the year starts on 14 April,
 * the first six months have 31 days, Kartik to Choitro have 30, except Falgun which has 29 days
 * (30 when the Gregorian year it falls in is a leap year). The year number is the Gregorian year minus 593
 * from 14 April onwards. Month starts: Boishakh 14 Apr, Joishtho 15 May, Asharh 15 Jun, Srabon 16 Jul,
 * Bhadro 16 Aug, Ashwin 16 Sep, Kartik 17 Oct, Agrahayon 16 Nov, Poush 16 Dec, Magh 15 Jan, Falgun 14 Feb,
 * Choitro 15 Mar.
 */
object BanglaCalendar {
    val MONTHS_EN = listOf(
        "Boishakh", "Joishtho", "Asharh", "Srabon", "Bhadro", "Ashwin",
        "Kartik", "Agrahayon", "Poush", "Magh", "Falgun", "Choitro",
    )
    val MONTHS_BN = listOf(
        "বৈশাখ", "জ্যৈষ্ঠ", "আষাঢ়", "শ্রাবণ", "ভাদ্র", "আশ্বিন",
        "কার্তিক", "অগ্রহায়ণ", "পৌষ", "মাঘ", "ফাল্গুন", "চৈত্র",
    )

    fun fromGregorian(date: LocalDate): BanglaDate {
        val thisYearStart = LocalDate.of(date.year, 4, 14)
        val yearStart = if (date >= thisYearStart) thisYearStart else LocalDate.of(date.year - 1, 4, 14)
        val falgunLength = if (Year.isLeap((yearStart.year + 1).toLong())) 30 else 29
        val lengths = intArrayOf(31, 31, 31, 31, 31, 31, 30, 30, 30, 30, falgunLength, 30)
        var remaining = ChronoUnit.DAYS.between(yearStart, date).toInt()
        var month = 0
        while (month < 11 && remaining >= lengths[month]) {
            remaining -= lengths[month]
            month++
        }
        return BanglaDate(yearStart.year - 593, month + 1, remaining + 1)
    }

    fun toBanglaDigits(text: String): String =
        text.map { if (it in '0'..'9') '\u09E6' + (it - '0') else it }.joinToString("")
}
