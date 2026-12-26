package com.example.khata.ui.home

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.khata.data.AccountDao
import com.example.khata.data.AccountEntity
import com.example.khata.data.ContactDao
import com.example.khata.data.ContactEntity
import com.example.khata.data.ContactsReader
import com.example.khata.data.EntryDao
import com.example.khata.data.EntryEntity
import com.example.khata.data.KhataDb
import com.example.khata.data.Prefs
import com.example.khata.data.RecurringDao
import com.example.khata.data.hasDuplicateAccountName
import com.example.khata.domain.mergePeople
import com.example.khata.domain.monthBounds
import com.example.khata.domain.monthBoundsShifted
import com.example.khata.domain.summarizePeople
import com.example.khata.widget.refreshKhataWidgets
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

data class DebtRow(
    val phone: String,
    val name: String,
    val photoUri: String?,
    val net: Long,
    val lastActive: Long,
)

data class AccountBalanceRow(
    val entity: AccountEntity,
    val balancePaise: Long,
    val outflowPaise: Long,
    val inflowPaise: Long,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext private val ctx: android.content.Context,
    private val db: KhataDb,
    private val entries: EntryDao,
    private val contacts: ContactDao,
    private val accountsDao: AccountDao,
    private val recurringDao: RecurringDao,
    private val reader: ContactsReader,
    private val settings: DataStore<Preferences>,
) : ViewModel() {
    private val _month = MutableStateFlow(0L)
    private val _lastMonth = MutableStateFlow(0L)
    private val _gave = MutableStateFlow(0L)
    private val _got = MutableStateFlow(0L)
    private val _gaveCount = MutableStateFlow(0)
    private val _gotCount = MutableStateFlow(0)
    private val _recent = MutableStateFlow<List<EntryEntity>>(emptyList())
    private val _debts = MutableStateFlow<List<DebtRow>>(emptyList())
    private val _accounts = MutableStateFlow<List<AccountBalanceRow>>(emptyList())
    private val _budget = MutableStateFlow(Prefs.DEFAULT_BUDGET_PAISE)
    private val _hasContacts = MutableStateFlow(false)
    private val _hasPeopleEntries = MutableStateFlow(false)
    private val _todayKey = MutableStateFlow(LocalDate.now())
    private val _resumeTick = MutableStateFlow(0)

    val month = _month.asStateFlow()
    val lastMonth = _lastMonth.asStateFlow()
    val gave = _gave.asStateFlow()
    val got = _got.asStateFlow()
    val gaveCount = _gaveCount.asStateFlow()
    val gotCount = _gotCount.asStateFlow()
    val recent = _recent.asStateFlow()
    val debts = _debts.asStateFlow()
    val accounts = _accounts.asStateFlow()
    val budget = _budget.asStateFlow()
    val hasContacts = _hasContacts.asStateFlow()
    val hasPeopleEntries = _hasPeopleEntries.asStateFlow()
    val todayKey = _todayKey.asStateFlow()

    private var started = false

    fun onResume() {
        _todayKey.value = LocalDate.now()
        _resumeTick.value++
    }

    private fun midnightTickFlow() = flow {
        while (true) {
            emit(System.currentTimeMillis())
            val zone = ZoneId.systemDefault()
            val nextMidnight = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val waitMs = (nextMidnight - System.currentTimeMillis() + 250L).coerceAtLeast(1_000L)
            delay(waitMs)
        }
    }

    /** Idempotent — call from LaunchedEffect. Observes live month spend, balances, accounts, and recents. */
    fun start() {
        if (started) return
        started = true

        val timeAnchor = combine(midnightTickFlow(), _resumeTick) { now, _ -> now }

        viewModelScope.launch {
            timeAnchor.collect { _todayKey.value = LocalDate.now() }
        }
        viewModelScope.launch {
            entries.observeRecent(25).collect { _recent.value = it }
        }
        viewModelScope.launch {
            timeAnchor.flatMapLatest { now ->
                val (s, e) = monthBounds(now)
                entries.observeMonthExpense(s, e)
            }.collect { _month.value = it }
        }
        viewModelScope.launch {
            timeAnchor.flatMapLatest { now ->
                val (ps, pe) = monthBoundsShifted(1, now)
                entries.observeMonthExpense(ps, pe)
            }.collect { _lastMonth.value = it }
        }
        viewModelScope.launch {
            combine(accountsDao.observeAll(), entries.observeAccountFlows()) { accs, flows ->
                val flowMap = flows.associateBy { it.accountName }
                accs.map { a ->
                    val f = flowMap[a.name]
                    val outflow = (f?.expensePaise ?: 0L) + (f?.gavePaise ?: 0L)
                    val inflow = f?.gotPaise ?: 0L
                    AccountBalanceRow(
                        entity = a,
                        balancePaise = a.openingBalancePaise + inflow - outflow,
                        outflowPaise = outflow,
                        inflowPaise = inflow,
                    )
                }
            }.collect { _accounts.value = it }
        }
        viewModelScope.launch {
            combine(contacts.observeAll(), entries.observeBalances(), entries.latestSnapshots()) { cs, bs, snaps ->
                _hasContacts.value = cs.isNotEmpty()
                val merged = mergePeople(cs, bs, snaps)
                _hasPeopleEntries.value = merged.any { it.hasEntries }
                val summary = summarizePeople(merged)
                _debts.value = merged.filter { it.netPaise != 0L }.map { p ->
                    DebtRow(
                        phone = p.phoneNorm,
                        name = p.name,
                        photoUri = p.photoUri,
                        net = p.netPaise,
                        lastActive = p.lastActivityAt,
                    )
                }
                _gave.value = summary.toCollectPaise
                _got.value = summary.toPayPaise
                _gaveCount.value = summary.oweMeCount
                _gotCount.value = summary.iOweCount
            }.collect {}
        }
        viewModelScope.launch {
            settings.data.map { it[Prefs.MONTH_BUDGET] ?: Prefs.DEFAULT_BUDGET_PAISE }
                .collect { _budget.value = it }
        }
    }

    fun sync(onDone: (Int) -> Unit = {}) = viewModelScope.launch {
        val found = reader.readAll()
        if (found.isNotEmpty()) contacts.insertAll(found)
        onDone(found.size)
    }

    fun addManualContact(name: String, phoneNorm: String, phoneDisplay: String, upiId: String?) =
        viewModelScope.launch {
            contacts.upsert(
                ContactEntity(
                    phoneNorm = phoneNorm,
                    name = name,
                    phoneDisplay = phoneDisplay,
                    upiId = upiId,
                    lastActivityAt = System.currentTimeMillis(),
                )
            )
        }

    fun addAccount(name: String, type: String, openingBalancePaise: Long) = viewModelScope.launch {
        val clean = name.trim()
        if (clean.isEmpty()) return@launch
        if (hasDuplicateAccountName(accountsDao.getAllOnce(), clean)) return@launch
        accountsDao.upsert(AccountEntity(name = clean, type = type, openingBalancePaise = openingBalancePaise))
        refreshKhataWidgets(ctx)
    }

    fun updateAccount(account: AccountEntity, newName: String, newType: String, openingBalancePaise: Long) =
        viewModelScope.launch {
            val clean = newName.trim()
            if (clean.isEmpty()) return@launch
            if (hasDuplicateAccountName(accountsDao.getAllOnce(), clean, excludeId = account.id)) return@launch
            db.withTransaction {
                if (clean != account.name) {
                    entries.renameAccountInEntries(account.name, clean)
                    recurringDao.renameAccountInRules(account.name, clean)
                }
                accountsDao.update(account.copy(name = clean, type = newType, openingBalancePaise = openingBalancePaise))
            }
            refreshKhataWidgets(ctx)
        }
}
