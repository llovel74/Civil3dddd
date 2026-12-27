package com.example.util

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

data class JalaliParts(val year: Int, val month: Int, val day: Int) {
    fun format(): String = "%04d/%02d/%02d".format(year, month, day)
    fun formatPersian(): String = toPersianDigits(format())
    fun formatLong(): String = "${toPersianDigits(day.toString())} ${monthName(month)} ${toPersianDigits(year.toString())}"

    companion object {
        val MONTH_NAMES = listOf(
            "فروردین", "اردیبهشت", "خرداد",
            "تیر", "مرداد", "شهریور",
            "مهر", "آبان", "آذر",
            "دی", "بهمن", "اسفند"
        )

        fun monthName(month: Int): String = MONTH_NAMES.getOrElse(month - 1) { "" }
    }
}

object JalaliDate {
    private val irTimeZone = TimeZone.getTimeZone("Asia/Tehran")

    fun todayEpochDay(): Long {
        val cal = Calendar.getInstance(irTimeZone)
        val utcMs = cal.timeInMillis + cal.timeZone.getOffset(cal.timeInMillis)
        return Math.floorDiv(utcMs, 86_400_000L)
    }

    fun nowJalali(): JalaliParts = epochDayToJalali(todayEpochDay())

    fun nowJalaliString(): String = nowJalali().format()

    fun nowTimeString(): String {
        val cal = Calendar.getInstance(irTimeZone)
        return "%02d:%02d".format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    }

    fun nowJalaliDateTime(): String = "${nowJalali().format()} ${nowTimeString()}"

    fun currentYear(): Int = nowJalali().year

    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliParts {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return JalaliParts(jy, jm, jd)
    }

    fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
        val jyAdj = jy + 1595
        var days = -355668 + (365 * jyAdj) + ((jyAdj / 33) * 8) + (((jyAdj % 33) + 3) / 4) + jd +
            if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30) + 186
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            gy += 100 * (--days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val isLeap = (gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)
        val salA = intArrayOf(0, 31, if (isLeap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var gm = 0
        while (gm < 13 && gd > salA[gm]) {
            gd -= salA[gm]
            gm++
        }
        return Triple(gy, gm, gd)
    }

    fun epochDayToJalali(epochDay: Long): JalaliParts {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = epochDay * 86_400_000L
        return gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun jalaliToEpochDay(jy: Int, jm: Int, jd: Int): Long {
        val (gy, gm, gd) = jalaliToGregorian(jy, jm, jd)
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.set(gy, gm - 1, gd, 0, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return Math.floorDiv(cal.timeInMillis, 86_400_000L)
    }

    fun parseJalaliToEpochDay(dateStr: String): Long? {
        val ascii = toEnglishDigits(dateStr).trim().replace('-', '/')
        val parts = ascii.split("/")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (y !in 1300..1500 || m !in 1..12 || d !in 1..31) return null
        return runCatching { jalaliToEpochDay(y, m, d) }.getOrNull()
    }

    fun currentMonthRange(): Pair<Long, Long> {
        val today = nowJalali()
        val start = jalaliToEpochDay(today.year, today.month, 1)
        val daysInMonth = daysInJalaliMonth(today.year, today.month)
        return start to (start + daysInMonth - 1)
    }

    fun previousMonthRange(): Pair<Long, Long> {
        val today = nowJalali()
        val prevYear = if (today.month == 1) today.year - 1 else today.year
        val prevMonth = if (today.month == 1) 12 else today.month - 1
        val start = jalaliToEpochDay(prevYear, prevMonth, 1)
        val daysInMonth = daysInJalaliMonth(prevYear, prevMonth)
        return start to (start + daysInMonth - 1)
    }

    fun currentYearRange(): Pair<Long, Long> {
        val y = nowJalali().year
        val start = jalaliToEpochDay(y, 1, 1)
        val end = jalaliToEpochDay(y, 12, daysInJalaliMonth(y, 12))
        return start to end
    }

    fun currentWeekRange(): Pair<Long, Long> {
        val today = todayEpochDay()
        return (today - 6) to today
    }

    fun isJalaliLeapYear(year: Int): Boolean {
        val mod = ((year + 38) * 31) % 128
        return mod < 31
    }

    fun daysInJalaliMonth(year: Int, month: Int): Int = when {
        month <= 6 -> 31
        month <= 11 -> 30
        else -> if (isJalaliLeapYear(year)) 30 else 29
    }

    fun calculateWorkedMinutes(checkIn: String, checkOut: String): Long {
        val inParts = toEnglishDigits(checkIn).trim().split(":")
        val outParts = toEnglishDigits(checkOut).trim().split(":")
        if (inParts.size != 2 || outParts.size != 2) return 0L
        val inMin = (inParts[0].toIntOrNull() ?: return 0L) * 60 + (inParts[1].toIntOrNull() ?: return 0L)
        val outMin = (outParts[0].toIntOrNull() ?: return 0L) * 60 + (outParts[1].toIntOrNull() ?: return 0L)
        return (outMin - inMin).coerceIn(0, 1440).toLong()
    }

    fun formatDurationMinutes(minutes: Long): String {
        val h = minutes / 60
        val m = minutes % 60
        return "${toPersianDigits(h.toString())} ساعت و ${toPersianDigits(m.toString())} دقیقه"
    }
}

fun toPersianDigits(input: String): String {
    val persian = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    val sb = StringBuilder(input.length)
    for (ch in input) {
        if (ch in '0'..'9') sb.append(persian[ch - '0']) else sb.append(ch)
    }
    return sb.toString()
}

fun toEnglishDigits(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
        when (ch) {
            in '۰'..'۹' -> sb.append(('0' + (ch - '۰')))
            in '٠'..'٩' -> sb.append(('0' + (ch - '٠')))
            else -> sb.append(ch)
        }
    }
    return sb.toString()
}

fun formatToman(amount: Long, showUnit: Boolean = true): String {
    val sign = if (amount < 0) "-" else ""
    val digits = abs(amount).toString()
    val formatted = digits.reversed().chunked(3).joinToString(",").reversed()
    val persian = sign + toPersianDigits(formatted)
    return if (showUnit) "$persian تومان" else persian
}

fun formatCompactToman(amount: Long): String {
    val absVal = abs(amount)
    val sign = if (amount < 0) "-" else ""
    return when {
        absVal >= 1_000_000_000L -> {
            val v = absVal / 100_000_000L / 10.0
            "$sign${toPersianDigits(v.toString())} میلیارد"
        }
        absVal >= 1_000_000L -> {
            val v = absVal / 100_000L / 10.0
            "$sign${toPersianDigits(if (v % 1.0 == 0.0) v.toLong().toString() else v.toString())} میلیون"
        }
        absVal >= 1_000L -> {
            val v = absVal / 1_000L
            "$sign${toPersianDigits(v.toString())} هزار"
        }
        else -> "$sign${toPersianDigits(absVal.toString())}"
    }
}
