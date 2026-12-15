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
import com.example.khata.domain.monthBoundsShifted
import com.example.khata.domain.monthTitleForOffset
import dagger.hilt.android.lifecycle.HiltViewModel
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
    val entries: List<EntryEntity>,
)

@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val entries: EntryDao,
    private val contacts: ContactDao,
    private val categories: CategoryDao,
) : ViewModel() {
    private val _state = MutableStateFlow<PeriodReport?>(null)
    val state = _state.asStateFlow()

    suspend fun loadMonth(offset: Int) {
        val (s, e) = monthBoundsShifted(offset)
        loadBounds(s, e, monthTitleForOffset(offset), trendEndOffset = offset)
    }

    suspend fun loadCustomRange(startMs: Long, endInclusiveMs: Long) {
        val s = dayStartMillis(minOf(startMs, endInclusiveMs))
        val endDay = maxOf(startMs, endInclusiveMs)
        val e = dayEndExclusiveMillis(endDay)
        loadBounds(s, e, formatRangeLabel(s, endDay), trendEndOffset = 0)
    }

    private suspend fun loadBounds(
        s: Long,
        e: Long,
        title: String,
        trendEndOffset: Int,
    ) {
        val expense = entries.monthExpense(s, e)
        val gave = entries.monthGave(s, e)
        val got = entries.monthGot(s, e)
        val cats = entries.spendByCategoryDetailed(s, e)
        val accountFlows = entries.accountFlowsInRange(s, e)

        val vols = entries.contactVolumesInRange(s, e)
        val contactMap = contacts.getAll().associateBy { it.phoneNorm }
        val periodRows = entries.monthEntries(s, e)
        val snapNames = periodRows.mapNotNull { row ->
            row.contactPhoneNorm?.let { p -> row.contactNameSnap?.let { p to it } }
        }.toMap()

        val peers = vols.mapNotNull { v ->
            val phone = v.phoneNorm ?: return@mapNotNull null
            val c = contactMap[phone]
            TopPeer(
                phone = phone,
                name = c?.name ?: snapNames[phone] ?: phone,
                photoUri = c?.photoUri,
                gave = v.gavePaise,
                got = v.gotPaise,
            )
        }.sortedByDescending { it.volume }.take(3)

        val budgetMap = mutableMapOf<String, Long?>()
        categories.observeAll().first().forEach { budgetMap[it.name] = it.budgetPaise }

        val trend = lastSixMonthWindows(trendEndOffset).map { w ->
            MonthTotal(w.shortLabel, entries.monthExpense(w.startMs, w.endMs))
        }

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
            entries = periodRows,
        )
    }
}
