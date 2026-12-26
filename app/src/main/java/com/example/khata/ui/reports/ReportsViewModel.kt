package com.example.khata.ui.reports

import androidx.lifecycle.ViewModel
import com.example.khata.data.AccountFlow
import com.example.khata.data.CategoryDao
import com.example.khata.data.CategoryDetail
import com.example.khata.data.ContactDao
import com.example.khata.data.EntryDao
import com.example.khata.data.EntryEntity
import com.example.khata.data.MonthTotal
import com.example.khata.domain.dayEndExclusiveMillis
import com.example.khata.domain.dayStartMillis
import com.example.khata.domain.formatRangeLabel
import com.example.khata.domain.lastSixMonthWindows
import com.example.khata.domain.mergePeople
import com.example.khata.domain.monthBoundsShifted
import com.example.khata.domain.monthTitleForOffset
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first

data class TopPeer(
    val phone: String,
    val name: String,
    val photoUri: String?,
    val gave: Long,
    val got: Long,
) {
    val volume: Long get() = gave + got
}

data class PeriodReport(
    val title: String,
    val expense: Long,
    val gave: Long,
    val got: Long,
    val cats: List<CategoryDetail>,
    val budgets: Map<String, Long?>,
    val accounts: List<AccountFlow>,
    val peers: List<TopPeer>,
    val trend: List<MonthTotal>,
    val trendMonthOffsets: List<Int>,
    val entries: List<EntryEntity>,
    val isCustomRange: Boolean,
)

@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val entries: EntryDao,
    private val contacts: ContactDao,
    private val categories: CategoryDao,
) : ViewModel() {
    private val _state = MutableStateFlow<PeriodReport?>(null)
    private val _oldestOffset = MutableStateFlow(0)
    val state = _state.asStateFlow()
    val oldestOffset = _oldestOffset.asStateFlow()

    suspend fun loadMonth(offset: Int) {
        val (s, e) = monthBoundsShifted(offset)
        loadBounds(s, e, monthTitleForOffset(offset), trendEndOffset = offset, isCustomRange = false)
    }

    suspend fun loadCustomRange(startMs: Long, endInclusiveMs: Long) {
        val s = dayStartMillis(minOf(startMs, endInclusiveMs))
        val endDay = maxOf(startMs, endInclusiveMs)
        val e = dayEndExclusiveMillis(endDay)
        loadBounds(s, e, formatRangeLabel(s, endDay), trendEndOffset = 0, isCustomRange = true)
    }

    private suspend fun loadBounds(
        s: Long,
        e: Long,
        title: String,
        trendEndOffset: Int,
        isCustomRange: Boolean,
    ) {
        val oldestTs = entries.oldestTimestamp()
        if (oldestTs != null) {
            val zone = ZoneId.systemDefault()
            val oldestYm = YearMonth.from(Instant.ofEpochMilli(oldestTs).atZone(zone))
            val curYm = YearMonth.now(zone)
            _oldestOffset.value = ChronoUnit.MONTHS.between(oldestYm, curYm).toInt().coerceAtLeast(0)
        } else {
            _oldestOffset.value = 0
        }

        val expense = entries.monthExpense(s, e)
        val gave = entries.monthGave(s, e)
        val got = entries.monthGot(s, e)
        val cats = entries.spendByCategoryDetailed(s, e)
        val accountFlows = entries.accountFlowsInRange(s, e)
        val periodRows = entries.monthEntries(s, e)

        val mergedPeople = mergePeople(
            contacts = contacts.getAll(),
            balances = entries.contactVolumesInRange(s, e),
            snapshots = entries.latestSnapshotsOnce(),
        )
        val peers = mergedPeople
            .filter { it.gavePaise > 0L || it.gotPaise > 0L }
            .map { p ->
                TopPeer(
                    phone = p.phoneNorm,
                    name = p.name,
                    photoUri = p.photoUri,
                    gave = p.gavePaise,
                    got = p.gotPaise,
                )
            }
            .sortedByDescending { it.volume }
            .take(4)

        val budgetMap = mutableMapOf<String, Long?>()
        categories.observeAll().first().forEach { budgetMap[it.name] = it.budgetPaise }

        val windows = lastSixMonthWindows(trendEndOffset)
        val trend = windows.map { w ->
            MonthTotal(w.shortLabel, entries.monthExpense(w.startMs, w.endMs))
        }
        val offsets = (5 downTo 0).map { trendEndOffset + it }

        _state.value = PeriodReport(
            title = title,
            expense = expense,
            gave = gave,
            got = got,
            cats = cats,
            budgets = budgetMap,
            accounts = accountFlows.sortedByDescending { it.expensePaise + it.gavePaise + it.gotPaise },
            peers = peers,
            trend = trend,
            trendMonthOffsets = offsets,
            entries = periodRows,
            isCustomRange = isCustomRange,
        )
    }
}
