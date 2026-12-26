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

/** "+₹3,500", "−₹700" (real minus sign, U+2212), "₹0". For rows. */
fun formatSigned(paise: Long): String = when {
    paise > 0L -> "+"
    paise < 0L -> "−"
    else -> ""
} + formatPaise(kotlin.math.abs(paise))

/** "−₹700" (real minus sign, U+2212) for negative balances, "₹700" otherwise. */
fun formatMinus(paise: Long): String = (if (paise < 0L) "−" else "") + formatPaise(kotlin.math.abs(paise))

/**
 * Formats chart bar value in rupees from paise:
 * under 1,000 whole; under 1,00,000 e.g. "34.9k"; at or above 1,00,000 e.g. "1.2L".
 */
fun formatChartValue(paise: Long): String {
    val absRupees = kotlin.math.abs(paise) / 100L
    return when {
        absRupees < 1_000L -> absRupees.toString()
        absRupees < 100_000L -> {
            val tenths = (absRupees + 50L) / 100L // rounded half up to 0.1k
            val whole = tenths / 10L
            val frac = tenths % 10L
            if (frac == 0L) "${whole}k" else "${whole}.${frac}k"
        }
        else -> {
            val tenths = (absRupees + 5_000L) / 10_000L // rounded half up to 0.1L
            val whole = tenths / 10L
            val frac = tenths % 10L
            if (frac == 0L) "${whole}L" else "${whole}.${frac}L"
        }
    }
}

/** Whole-number percentages rounded half-up that always sum to 100 (leftover goes to largest). */
fun percentagesSummingTo100(values: List<Long>): List<Int> {
    if (values.isEmpty()) return emptyList()
    val total = values.sumOf { it.coerceAtLeast(0L) }
    if (total <= 0L) return values.map { 0 }
    val rounded = values.map { v ->
        val safe = v.coerceAtLeast(0L)
        BigDecimal(safe)
            .multiply(BigDecimal(100))
            .divide(BigDecimal(total), 0, RoundingMode.HALF_UP)
            .toInt()
    }.toMutableList()
    val diff = 100 - rounded.sum()
    if (diff != 0) {
        val maxIdx = values.indices.maxByOrNull { values[it] } ?: 0
        rounded[maxIdx] = (rounded[maxIdx] + diff).coerceAtLeast(0)
    }
    return rounded
}

/** Whole percent rounded half up (0..N, clamped only if total <= 0). */
fun percentOf(part: Long, total: Long): Int {
    if (total <= 0L || part <= 0L) return 0
    return BigDecimal(part)
        .multiply(BigDecimal(100))
        .divide(BigDecimal(total), 0, RoundingMode.HALF_UP)
        .toInt()
}

private val dayMonthShortFmt = SimpleDateFormat("d MMM", Locale.US)
private val dayMonthYearShortFmt = SimpleDateFormat("d MMM yyyy", Locale.US)
private val weekdayDayMonthFmt = SimpleDateFormat("EEE, d MMM", Locale.US)
private val weekdayDayMonthYearFmt = SimpleDateFormat("EEE, d MMM yyyy", Locale.US)

/**
 * Date range label using "to" (never a dash):
 * same month -> "5 to 25 Dec"
 * same year -> "28 Nov to 25 Dec"
 * across years -> "28 Dec 2026 to 4 Jan 2027"
 */
fun formatRangeLabel(startMs: Long, endInclusiveMs: Long): String {
    val s = Calendar.getInstance().apply { timeInMillis = startMs }
    val e = Calendar.getInstance().apply { timeInMillis = endInclusiveMs }
    val sameYear = s.get(Calendar.YEAR) == e.get(Calendar.YEAR)
    val sameMonth = sameYear && s.get(Calendar.MONTH) == e.get(Calendar.MONTH)
    return when {
        sameMonth -> "${s.get(Calendar.DAY_OF_MONTH)} to ${dayMonthShortFmt.format(Date(endInclusiveMs))}"
        sameYear -> "${dayMonthShortFmt.format(Date(startMs))} to ${dayMonthShortFmt.format(Date(endInclusiveMs))}"
        else -> "${dayMonthYearShortFmt.format(Date(startMs))} to ${dayMonthYearShortFmt.format(Date(endInclusiveMs))}"
    }
}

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
        "${weekdayDayMonthFmt.format(Date(ts))}, ${timeFmt.format(Date(ts))}"
    } else {
        "${weekdayDayMonthYearFmt.format(Date(ts))}, ${timeFmt.format(Date(ts))}"
    }
}

/** History group heading: "Today", "Yesterday", "Mon, 21 Dec", or with year if not this year. */
fun formatHistoryGroup(ts: Long, now: Long = System.currentTimeMillis()): String {
    val today = Calendar.getInstance().apply { timeInMillis = now }
    val target = Calendar.getInstance().apply { timeInMillis = ts }
    val sameDay = today.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
        today.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
    if (sameDay) return "Today"
    val yesterday = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
    val isYesterday = yesterday.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
        yesterday.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
    if (isYesterday) return "Yesterday"
    return if (today.get(Calendar.YEAR) == target.get(Calendar.YEAR)) {
        weekdayDayMonthFmt.format(Date(ts))
    } else {
        weekdayDayMonthYearFmt.format(Date(ts))
    }
}

/** Short date for Home row suffix: "Today", "Yesterday", or "23 Dec". */
fun formatShortRelativeDay(ts: Long, now: Long = System.currentTimeMillis()): String {
    val today = Calendar.getInstance().apply { timeInMillis = now }
    val target = Calendar.getInstance().apply { timeInMillis = ts }
    if (today.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
        today.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
    ) return "Today"
    val yesterday = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
    if (yesterday.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
        yesterday.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
    ) return "Yesterday"
    return dayMonthShortFmt.format(Date(ts))
}

/** Ledger row date: "25 Dec". */
fun formatLedgerDate(ts: Long): String = dayMonthShortFmt.format(Date(ts))

/** Result of computing an equal split per SPEC.md section 8.3. */
data class SplitResult(
    val ownPaise: Long,
    val gavePaise: Long,
    val unsavedPaise: Long,
    val summary: String,
    val saveButtonAmountPaise: Long,
)

fun computeSplit(
    amountPaise: Long,
    peopleCount: Int,
    isExpense: Boolean,
    hasPerson: Boolean,
    personFirstName: String?,
): SplitResult {
    val n = peopleCount.coerceIn(2, 20)
    val own = amountPaise / n
    val name = personFirstName?.takeIf { it.isNotBlank() } ?: "they"
    return when {
        isExpense && !hasPerson -> SplitResult(
            ownPaise = own,
            gavePaise = 0L,
            unsavedPaise = amountPaise - own,
            summary = "Only your share, ${formatPaise(own)}, will be saved",
            saveButtonAmountPaise = own,
        )
        isExpense && n == 2 -> {
            val gave = amountPaise - own
            SplitResult(
                ownPaise = own,
                gavePaise = gave,
                unsavedPaise = 0L,
                summary = "Your share is ${formatPaise(own)}. $name owes you ${formatPaise(gave)}.",
                saveButtonAmountPaise = amountPaise,
            )
        }
        isExpense && n > 2 -> {
            val other = amountPaise - own - own
            SplitResult(
                ownPaise = own,
                gavePaise = own,
                unsavedPaise = other,
                summary = "Your share is ${formatPaise(own)}. $name owes you ${formatPaise(own)}. The other ${formatPaise(other)} is not saved.",
                saveButtonAmountPaise = amountPaise,
            )
        }
        else -> {
            val gave = amountPaise - own
            SplitResult(
                ownPaise = own,
                gavePaise = gave,
                unsavedPaise = 0L,
                summary = "Your share is ${formatPaise(own)}. $name owes you ${formatPaise(gave)}.",
                saveButtonAmountPaise = amountPaise,
            )
        }
    }
}

/**
 * Formats decimal rupee input with Indian lakh grouping while preserving trailing dot/decimals.
 * E.g. "1234567.5" -> "₹12,34,567.5"
 */
fun formatGroupedInput(sanitized: String): String {
    if (sanitized.isEmpty()) return ""
    val neg = sanitized.startsWith("-")
    val body = if (neg) sanitized.drop(1) else sanitized
    if (body.isEmpty()) return "−"
    val parts = body.split(".")
    val intDigits = parts[0].filter(Char::isDigit)
    val groupedInt = if (intDigits.isEmpty()) "0" else formatIndianWhole(intDigits.toLongOrNull() ?: 0L)
    val frac = if (parts.size > 1) ".${parts[1]}" else ""
    return (if (neg) "−" else "") + "₹" + groupedInt + frac
}

/** Sanitizes signed currency input (for account starting balance, e.g. credit cards). */
fun sanitizeSignedAmountInput(input: String): String {
    val isNeg = input.trimStart().startsWith("-") || input.trimStart().startsWith("−")
    val core = sanitizeAmountInput(input)
    return if (isNeg) "-$core" else core
}

fun parseSignedRupeesToPaise(input: String): Long {
    val clean = input.trim().replace("−", "-")
    val isNeg = clean.startsWith("-")
    val mag = parseRupeesToPaise(if (isNeg) clean.drop(1) else clean)
    return if (isNeg) -mag else mag
}
