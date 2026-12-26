package com.example.khata

import com.example.khata.data.AccountEntity
import com.example.khata.data.ContactBalance
import com.example.khata.data.ContactEntity
import com.example.khata.data.ContactSnapshot
import com.example.khata.data.EntryEntity
import com.example.khata.data.EntryType
import com.example.khata.data.RecurringEntity
import com.example.khata.data.hasDuplicateAccountName
import com.example.khata.domain.ResolvedCategoryIcon
import com.example.khata.domain.computeSplit
import com.example.khata.domain.formatChartValue
import com.example.khata.domain.formatRangeLabel
import com.example.khata.domain.formatSigned
import com.example.khata.domain.isRuleDue
import com.example.khata.domain.mergePeople
import com.example.khata.domain.percentagesSummingTo100
import com.example.khata.domain.resolveCategoryIcon
import com.example.khata.domain.rulePostTimestamp
import com.example.khata.domain.runningBalances
import com.example.khata.domain.summarizePeople
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RedesignLogicTest {

    // 1. formatSigned: plus, U+2212 minus, zero, paise.
    @Test
    fun formatSigned_handlesPlusMinusZeroAndPaise() {
        assertEquals("+₹3,500", formatSigned(350_000L))
        assertEquals("−₹700", formatSigned(-70_000L))
        assertEquals("₹0", formatSigned(0L))
        assertEquals("+₹125.50", formatSigned(12_550L))
        assertEquals("−₹125.05", formatSigned(-12_505L))
        assertTrue(formatSigned(-100L).startsWith("\u2212"))
    }

    // 2. Range labels: same month, same year, across years.
    @Test
    fun formatRangeLabel_usesToWord() {
        fun ms(y: Int, m: Int, d: Int) = Calendar.getInstance().apply {
            set(y, m, d, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        assertEquals("5 to 25 Dec", formatRangeLabel(ms(2026, Calendar.DECEMBER, 5), ms(2026, Calendar.DECEMBER, 25)))
        assertEquals("28 Nov to 25 Dec", formatRangeLabel(ms(2026, Calendar.NOVEMBER, 28), ms(2026, Calendar.DECEMBER, 25)))
        assertEquals(
            "28 Dec 2026 to 4 Jan 2027",
            formatRangeLabel(ms(2026, Calendar.DECEMBER, 28), ms(2027, Calendar.JANUARY, 4))
        )
    }

    // 3. Split results: all four cases in 8.3, with amounts that do not divide evenly.
    @Test
    fun computeSplit_allFourCasesWithOddAmounts() {
        val c1 = computeSplit(100_001L, 3, isExpense = true, hasPerson = false, personFirstName = null)
        assertEquals(33_333L, c1.ownPaise)
        assertEquals(0L, c1.gavePaise)
        assertEquals(33_333L, c1.saveButtonAmountPaise)
        assertTrue(c1.summary.contains("Only your share"))

        val c2 = computeSplit(100_001L, 2, isExpense = true, hasPerson = true, personFirstName = "Rahul")
        assertEquals(50_000L, c2.ownPaise)
        assertEquals(50_001L, c2.gavePaise)
        assertEquals(100_001L, c2.ownPaise + c2.gavePaise + c2.unsavedPaise)
        assertTrue(c2.summary.contains("Rahul owes you"))

        val c3 = computeSplit(100_001L, 3, isExpense = true, hasPerson = true, personFirstName = "Rahul")
        assertEquals(33_333L, c3.ownPaise)
        assertEquals(33_333L, c3.gavePaise)
        assertEquals(33_335L, c3.unsavedPaise)
        assertEquals(100_001L, c3.ownPaise + c3.gavePaise + c3.unsavedPaise)
        assertTrue(c3.summary.contains("is not saved"))

        val c4 = computeSplit(100_001L, 4, isExpense = false, hasPerson = true, personFirstName = "Rahul")
        assertEquals(25_000L, c4.ownPaise)
        assertEquals(75_001L, c4.gavePaise)
        assertEquals(0L, c4.unsavedPaise)
        assertEquals(100_001L, c4.ownPaise + c4.gavePaise)
    }

    // 4. Running balance: order, same timestamps, expense rows ignored.
    @Test
    fun runningBalances_ordersByTimeThenIdAndIgnoresExpenses() {
        val entries = listOf(
            EntryEntity(id = 3, type = EntryType.GOT, amountPaise = 200_00L, timestamp = 2000L),
            EntryEntity(id = 2, type = EntryType.EXPENSE, amountPaise = 999_00L, timestamp = 1000L),
            EntryEntity(id = 1, type = EntryType.GAVE, amountPaise = 500_00L, timestamp = 1000L),
        )
        val map = runningBalances(entries)
        assertEquals(500_00L, map[1L])
        assertEquals(500_00L, map[2L])
        assertEquals(300_00L, map[3L])
    }

    // 5. mergePeople: contact only, entries only, both, removed contact keeps its name, totals match sum.
    @Test
    fun mergePeople_unifiesContactsAndRemovedSnapshots() {
        val contacts = listOf(
            ContactEntity(phoneNorm = "+911111111111", name = "Asha", phoneDisplay = "+91 11111 11111"),
            ContactEntity(phoneNorm = "+912222222222", name = "Bala", phoneDisplay = "+91 22222 22222"),
        )
        val balances = listOf(
            ContactBalance(phoneNorm = "+912222222222", gavePaise = 500_00L, gotPaise = 100_00L),
            ContactBalance(phoneNorm = "+913333333333", gavePaise = 0L, gotPaise = 250_00L),
        )
        val snapshots = listOf(
            ContactSnapshot(phone = "+913333333333", name = "Removed Ravi", display = "9333333333", at = 500L)
        )

        val rows = mergePeople(contacts, balances, snapshots)
        assertEquals(3, rows.size)
        val ravi = rows.first { it.phoneNorm == "+913333333333" }
        assertEquals("Removed Ravi", ravi.name)
        assertFalse(ravi.isSavedContact)
        assertEquals(-250_00L, ravi.netPaise)

        val summary = summarizePeople(rows)
        assertEquals(400_00L, summary.toCollectPaise)
        assertEquals(250_00L, summary.toPayPaise)
        assertEquals(1, summary.oweMeCount)
        assertEquals(1, summary.iOweCount)
        assertEquals(0, summary.settledCount)
        assertEquals(
            rows.filter { it.netPaise > 0 }.sumOf { it.netPaise },
            summary.toCollectPaise
        )
        assertEquals(
            rows.filter { it.netPaise < 0 }.sumOf { -it.netPaise },
            summary.toPayPaise
        )
    }

    // 6. Due rules: before the day, on the day, after it, already posted, December to January.
    @Test
    fun dueRules_handlesTimingAndYearRollover() {
        val rule = RecurringEntity(id = 1, type = EntryType.EXPENSE, amountPaise = 12_000_00L, dayOfMonth = 15)
        assertFalse(isRuleDue(rule, LocalDate.of(2026, 12, 14)))
        assertTrue(isRuleDue(rule, LocalDate.of(2026, 12, 15)))
        assertTrue(isRuleDue(rule, LocalDate.of(2026, 12, 25)))
        val postedDec = rule.copy(lastPostedMonth = "2026-12")
        assertFalse(isRuleDue(postedDec, LocalDate.of(2026, 12, 25)))
        assertTrue(isRuleDue(postedDec, LocalDate.of(2027, 1, 15)))

        val zone = ZoneId.of("UTC")
        val early = LocalDateTime.of(2026, 12, 15, 7, 30)
        val late = LocalDateTime.of(2026, 12, 15, 18, 0)
        assertEquals(early.atZone(zone).toInstant().toEpochMilli(), rulePostTimestamp(15, early, zone))
        assertEquals(
            LocalDateTime.of(2026, 12, 15, 9, 0).atZone(zone).toInstant().toEpochMilli(),
            rulePostTimestamp(15, late, zone)
        )
    }

    // 7. Period maths & duplicate account names.
    @Test
    fun duplicateAccountNames_ignoresCaseAndSpaces() {
        val accs = listOf(AccountEntity(id = 1, name = "SBI Bank", type = "BANK"))
        assertTrue(hasDuplicateAccountName(accs, "  sbi bank "))
        assertFalse(hasDuplicateAccountName(accs, "SBI Bank", excludeId = 1))
        assertFalse(hasDuplicateAccountName(accs, "HDFC Bank"))
    }

    // 8. Category icon lookup: key, default name, emoji, unknown.
    @Test
    fun resolveCategoryIcon_handlesAllCases() {
        assertEquals(ResolvedCategoryIcon.VectorKey("bolt"), resolveCategoryIcon("Bills", "bolt"))
        assertEquals(ResolvedCategoryIcon.VectorKey("fork"), resolveCategoryIcon("Food & Dining", ""))
        assertEquals(ResolvedCategoryIcon.VectorKey("check"), resolveCategoryIcon("Settlement", ""))
        assertEquals(ResolvedCategoryIcon.Emoji("🍕"), resolveCategoryIcon("Pizza", "🍕"))
        assertEquals(ResolvedCategoryIcon.VectorKey("tag"), resolveCategoryIcon("Custom", "unknown_key"))
    }

    // 9. Percentages add up to 100.
    @Test
    fun percentagesSummingTo100_alwaysTotals100() {
        assertEquals(100, percentagesSummingTo100(listOf(1L, 1L, 1L)).sum())
        assertEquals(100, percentagesSummingTo100(listOf(100L, 200L, 300L, 7L)).sum())
        assertEquals(listOf(0, 0), percentagesSummingTo100(listOf(0L, 0L)))
    }

    // 10. Chart labels: 0, 999, 1,000, 99,999, 1,00,000.
    @Test
    fun formatChartValue_formatsThresholds() {
        assertEquals("0", formatChartValue(0L))
        assertEquals("999", formatChartValue(999_00L))
        assertEquals("1k", formatChartValue(1_000_00L))
        assertEquals("34.9k", formatChartValue(34_850_00L))
        assertEquals("100k", formatChartValue(99_999_00L))
        assertEquals("1L", formatChartValue(100_000_00L))
        assertEquals("1.2L", formatChartValue(120_000_00L))
    }
}
