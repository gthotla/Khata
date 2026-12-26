package com.example.khata.domain

import androidx.room.withTransaction
import com.example.khata.data.EntryEntity
import com.example.khata.data.KhataDb
import com.example.khata.data.RecurringEntity
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val MONTH_KEY_FMT = DateTimeFormatter.ofPattern("yyyy-MM", Locale.US)

fun currentMonthKey(date: LocalDate = LocalDate.now()): String = date.format(MONTH_KEY_FMT)

/** True when [rule] has not been posted for [today]'s month and today is on or after [rule.dayOfMonth]. */
fun isRuleDue(rule: RecurringEntity, today: LocalDate = LocalDate.now()): Boolean {
    if (rule.amountPaise <= 0L) return false
    val key = currentMonthKey(today)
    return rule.lastPostedMonth != key && today.dayOfMonth >= rule.dayOfMonth.coerceIn(1, 28)
}

/**
 * Timestamp for a due rule posted on [now]: the rule's day this month at 9:00 AM,
 * or [now] if 9:00 AM on that day has not come yet.
 */
fun rulePostTimestamp(
    dayOfMonth: Int,
    now: LocalDateTime = LocalDateTime.now(),
    zone: ZoneId = ZoneId.systemDefault(),
): Long {
    val ym = YearMonth.from(now)
    val clampedDay = dayOfMonth.coerceIn(1, ym.lengthOfMonth())
    val nineAm = now.toLocalDate().withDayOfMonth(clampedDay).atTime(9, 0)
    val chosen = if (nineAm.isAfter(now)) now else nineAm
    return chosen.atZone(zone).toInstant().toEpochMilli()
}

/** Next upcoming occurrence date for [rule] relative to [today]. */
fun nextRuleDate(rule: RecurringEntity, today: LocalDate = LocalDate.now()): LocalDate {
    val day = rule.dayOfMonth.coerceIn(1, 28)
    val key = currentMonthKey(today)
    return if (rule.lastPostedMonth != key && today.dayOfMonth < day) {
        today.withDayOfMonth(day)
    } else {
        today.plusMonths(1).withDayOfMonth(day)
    }
}

/**
 * Posts all due recurring rules inside one Room transaction (B9).
 * Re-reads each rule inside the transaction so concurrent runs cannot double-post.
 * Returns the number of entries actually inserted.
 */
suspend fun postDueRules(
    db: KhataDb,
    now: LocalDateTime = LocalDateTime.now(),
    zone: ZoneId = ZoneId.systemDefault(),
): Int {
    val today = now.toLocalDate()
    val monthKey = currentMonthKey(today)
    var posted = 0
    val snapshots = db.entries().latestSnapshotsOnce().associateBy { it.phone }

    db.withTransaction {
        val rules = db.recurring().getAllOnce()
        for (rule in rules) {
            if (!isRuleDue(rule, today)) continue
            val ts = rulePostTimestamp(rule.dayOfMonth, now, zone)
            val contact = rule.contactPhoneNorm?.let { db.contacts().getByPhone(it) }
            val snap = rule.contactPhoneNorm?.let { snapshots[it] }
            db.entries().insert(
                EntryEntity(
                    type = rule.type,
                    amountPaise = rule.amountPaise,
                    contactPhoneNorm = rule.contactPhoneNorm,
                    contactNameSnap = contact?.name ?: snap?.name,
                    contactPhoneSnap = contact?.phoneDisplay ?: snap?.display,
                    category = rule.category,
                    note = rule.note.ifBlank { "Monthly entry" },
                    timestamp = ts,
                    accountName = rule.accountName,
                )
            )
            if (rule.contactPhoneNorm != null && contact != null) {
                db.contacts().touch(rule.contactPhoneNorm, ts)
            }
            db.recurring().markPosted(rule.id, monthKey)
            posted++
        }
    }
    return posted
}
