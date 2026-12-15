package com.example.khata.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val timeFmt = SimpleDateFormat("h:mm a", Locale.US)
private val dayFmt = SimpleDateFormat("MMM d", Locale.US)
private val dayYearFmt = SimpleDateFormat("MMM d, yyyy", Locale.US)
private val shortMonthFmt = SimpleDateFormat("MMM", Locale.US)
private val fullMonthFmt = SimpleDateFormat("MMMM yyyy", Locale.US)

/** Deterministic Indian lakh grouping (e.g. 1234567 -> "12,34,567") regardless of device ICU. */
private fun formatIndianWhole(rupees: Long): String {
    if (rupees < 1000L) return rupees.toString()
    val last3 = (rupees % 1000L).toString().padStart(3, '0')
    var rem = rupees / 1000L
    val groups = mutableListOf<String>()
    while (rem >= 100L) {
        groups += (rem % 100L).toString().padStart(2, '0')
        rem /= 100L
    }
    if (rem > 0L) groups += rem.toString()
    return groups.reversed().joinToString(",") + "," + last3
}

/** 185000 paise -> "₹1,850". Zero paise omits decimals; non-zero shows .xx */
fun formatPaise(paise: Long, withSymbol: Boolean = true): String {
    val negative = paise < 0
    val abs = kotlin.math.abs(paise)
    val rupees = abs / 100
    val rest = (abs % 100).toInt()
    val grouped = formatIndianWhole(rupees)
    val body = if (rest == 0) grouped else "$grouped.${rest.toString().padStart(2, '0')}"
    val prefix = if (withSymbol) "₹" else ""
    return (if (negative) "-" else "") + prefix + body
}

/** Formats paise for prefilling numeric text inputs (no grouping commas, optional decimals). */
fun formatPaiseForInput(paise: Long): String {
    if (paise <= 0L) return ""
    val rupees = paise / 100
    val rest = (paise % 100).toInt()
    return if (rest == 0) rupees.toString() else "$rupees.${rest.toString().padStart(2, '0')}"
}

/** Sanitizes numeric currency input: digits, single dot, max 7 integer digits & 2 decimals. */
fun sanitizeAmountInput(input: String): String {
    val filtered = input.filter { it.isDigit() || it == '.' }
    val parts = filtered.split(".")
    val intPart = parts[0].take(7)
    if (parts.size == 1) return intPart
    return intPart + "." + parts.drop(1).joinToString("").take(2)
}

/** Parses rupee text (e.g. "1850.5") cleanly to paise using BigDecimal without float drift. */
fun parseRupeesToPaise(input: String): Long {
    val clean = input.trim()
    if (clean.isEmpty() || clean == ".") return 0L
    return try {
        BigDecimal(clean)
            .multiply(BigDecimal(100))
            .setScale(0, RoundingMode.HALF_UP)
            .longValueExact()
            .coerceAtLeast(0L)
    } catch (_: Exception) {
        0L
    }
}

/** Amount the user still owes for a negative net balance, as positive paise. */
fun amountYouOwePaise(netBalancePaise: Long): Long =
    if (netBalancePaise < 0) -netBalancePaise else 0L

/** Start/end epoch-ms of the month containing [now]. */
fun monthBounds(now: Long = System.currentTimeMillis()): Pair<Long, Long> {
    val cal = Calendar.getInstance().apply { timeInMillis = now }
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    val start = cal.timeInMillis
    cal.add(Calendar.MONTH, 1)
    return start to cal.timeInMillis
}

/** Bounds of the month [back] months ago (0 = current month, 1 = last month). */
fun monthBoundsShifted(back: Int, now: Long = System.currentTimeMillis()): Pair<Long, Long> {
    val cal = Calendar.getInstance().apply {
        timeInMillis = now
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, -back)
    }
    return monthBounds(cal.timeInMillis)
}

data class MonthWindow(val shortLabel: String, val startMs: Long, val endMs: Long)

/** Returns 6 consecutive month windows ending at [offset] months ago (oldest first). */
fun lastSixMonthWindows(offset: Int, now: Long = System.currentTimeMillis()): List<MonthWindow> {
    return (5 downTo 0).map { step ->
        val (s, e) = monthBoundsShifted(offset + step, now)
        MonthWindow(shortMonthFmt.format(Date(s)), s, e)
    }
}

fun monthTitleForOffset(offset: Int, now: Long = System.currentTimeMillis()): String {
    val (s, _) = monthBoundsShifted(offset, now)
    return fullMonthFmt.format(Date(s))
}

/** Midnight 00:00:00.000 of the day containing [millis] in local timezone. */
fun dayStartMillis(millis: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

/** Exclusive end bound (00:00:00.000 of the day after [millis]) for inclusive end-date queries. */
fun dayEndExclusiveMillis(millis: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = dayStartMillis(millis)
        add(Calendar.DAY_OF_YEAR, 1)
    }
    return cal.timeInMillis
}

fun formatRangeLabel(startMs: Long, endInclusiveMs: Long): String =
    "${dayFmt.format(Date(startMs))} – ${dayYearFmt.format(Date(endInclusiveMs))}"

/** Formats relative timestamp: Today, Yesterday (even across year boundaries), or short date. */
fun formatRelativeDate(ts: Long, now: Long = System.currentTimeMillis()): String {
    val today = Calendar.getInstance().apply { timeInMillis = now }
    val target = Calendar.getInstance().apply { timeInMillis = ts }
    val sameDay = today.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
        today.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
    if (sameDay) return "Today, ${timeFmt.format(Date(ts))}"

    val yesterday = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
    val isYesterday = yesterday.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
        yesterday.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
    if (isYesterday) return "Yesterday, ${timeFmt.format(Date(ts))}"

    return if (today.get(Calendar.YEAR) == target.get(Calendar.YEAR)) {
        dayFmt.format(Date(ts))
    } else {
        dayYearFmt.format(Date(ts))
    }
}
