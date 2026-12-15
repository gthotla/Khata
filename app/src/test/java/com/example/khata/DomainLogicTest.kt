package com.example.khata

import com.example.khata.data.ContactsReader
import com.example.khata.domain.amountYouOwePaise
import com.example.khata.domain.dayEndExclusiveMillis
import com.example.khata.domain.dayStartMillis
import com.example.khata.domain.formatPaise
import com.example.khata.domain.formatPaiseForInput
import com.example.khata.domain.formatRelativeDate
import com.example.khata.domain.lastSixMonthWindows
import com.example.khata.domain.mobileVpa
import com.example.khata.domain.monthBounds
import com.example.khata.domain.monthBoundsShifted
import com.example.khata.domain.parseRupeesToPaise
import com.example.khata.domain.sanitizeAmountInput
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainLogicTest {

    @Test
    fun formatPaise_usesIndianLakhGrouping() {
        assertEquals("₹1,850", formatPaise(185_000L))
        assertEquals("₹12,34,567", formatPaise(123_456_700L))
        assertEquals("₹1,850.50", formatPaise(185_050L))
        assertEquals("-₹500.05", formatPaise(-50_005L))
        assertEquals("1,000", formatPaise(100_000L, withSymbol = false))
    }

    @Test
    fun sanitizeAndParseRupees_handlesPrecisionAndMultipleDots() {
        assertEquals("123.45", sanitizeAmountInput("123.4.56"))
        assertEquals("1234567.89", sanitizeAmountInput("123456789.899"))
        assertEquals(185_050L, parseRupeesToPaise("1850.5"))
        assertEquals(10_005L, parseRupeesToPaise("100.05"))
        assertEquals(0L, parseRupeesToPaise("."))
        assertEquals("1850.50", formatPaiseForInput(185_050L))
        assertEquals("1850", formatPaiseForInput(185_000L))
    }

    @Test
    fun amountYouOwe_returnsPositiveWhenNegative() {
        assertEquals(0L, amountYouOwePaise(50_000L))
        assertEquals(0L, amountYouOwePaise(0L))
        assertEquals(12_500L, amountYouOwePaise(-12_500L))
    }

    @Test
    fun normalizePhone_unifiesIndianFormats() {
        assertEquals("+919876543210", ContactsReader.normalizePhone("98765 43210"))
        assertEquals("+919876543210", ContactsReader.normalizePhone("09876543210"))
        assertEquals("+919876543210", ContactsReader.normalizePhone("+91 98765-43210"))
        assertEquals("+919876543210", ContactsReader.normalizePhone("919876543210"))
        assertEquals("+14155551234", ContactsReader.normalizePhone("+1 (415) 555-1234"))
    }

    @Test
    fun mobileVpa_extractsValidIndianVpa() {
        assertEquals("9876543210@upi", mobileVpa("+919876543210"))
        assertNull(mobileVpa("12345"))
        assertNull(mobileVpa("5000000000"))
    }

    @Test
    fun monthBoundsShifted_andLastSixMonths_areSafeOnDay31() {
        val mar31 = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 31, 18, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val (febStart, febEnd) = monthBoundsShifted(1, mar31)
        val calStart = Calendar.getInstance().apply { timeInMillis = febStart }
        val calEnd = Calendar.getInstance().apply { timeInMillis = febEnd }
        assertEquals(Calendar.FEBRUARY, calStart.get(Calendar.MONTH))
        assertEquals(1, calStart.get(Calendar.DAY_OF_MONTH))
        assertEquals(Calendar.MARCH, calEnd.get(Calendar.MONTH))
        assertEquals(1, calEnd.get(Calendar.DAY_OF_MONTH))

        val windows = lastSixMonthWindows(0, mar31)
        assertEquals(6, windows.size)
        assertEquals(listOf("Oct", "Nov", "Dec", "Jan", "Feb", "Mar"), windows.map { it.shortLabel })
        assertTrue(monthBounds(mar31).first < monthBounds(mar31).second)
    }

    @Test
    fun formatRelativeDate_handlesYesterdayAcrossYearBoundary() {
        val jan1 = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 1, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val dec31 = Calendar.getInstance().apply {
            set(2025, Calendar.DECEMBER, 31, 21, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val formatted = formatRelativeDate(dec31, now = jan1)
        assertTrue("Expected Yesterday, got: $formatted", formatted.startsWith("Yesterday"))
    }

    @Test
    fun dayBounds_coverFullLocalDay() {
        val midDay = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 2, 15, 42, 11)
            set(Calendar.MILLISECOND, 123)
        }.timeInMillis
        val start = dayStartMillis(midDay)
        val end = dayEndExclusiveMillis(midDay)
        assertEquals(24L * 60L * 60L * 1000L, end - start)
    }
}
