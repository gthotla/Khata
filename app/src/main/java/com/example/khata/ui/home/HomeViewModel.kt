package com.example.khata.ui.home

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khata.data.AccountDao
import com.example.khata.data.AccountEntity
import com.example.khata.data.ContactDao
import com.example.khata.data.ContactEntity
import com.example.khata.data.ContactsReader
import com.example.khata.data.DEFAULT_ACCOUNTS
import com.example.khata.data.EntryDao
import com.example.khata.data.EntryEntity
import com.example.khata.data.Prefs
import com.example.khata.data.RecurringDao
import com.example.khata.domain.monthBounds
import com.example.khata.domain.monthBoundsShifted
import com.example.khata.widget.refreshKhataWidgets
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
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

@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext private val ctx: android.content.Context,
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

    private var started = false

    /** Idempotent — call from LaunchedEffect. Observes live month spend, balances, accounts, and recents. */
    fun start() {
        if (started) return
        started = true
        val (s, e) = monthBounds()
        val (ps, pe) = monthBoundsShifted(1)

        viewModelScope.launch {
            if (accountsDao.count() == 0) {
                accountsDao.insertAll(DEFAULT_ACCOUNTS)
            }
        }
        viewModelScope.launch {
            entries.observeRecent(25).collect { _recent.value = it }
        }
        viewModelScope.launch {
            entries.observeMonthExpense(s, e).collect { _month.value = it }
        }
        viewModelScope.launch {
            entries.observeMonthExpense(ps, pe).collect { _lastMonth.value = it }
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
            combine(contacts.observeAll(), entries.observeBalances()) { cs, bs ->
                _hasContacts.value = cs.isNotEmpty()
                val contactMap = cs.associateBy { it.phoneNorm }
                val nets = bs.associate { (it.phoneNorm ?: "") to it.netPaise }
                val all = nets.entries.mapNotNull { (phone, net) ->
                    if (phone.isBlank()) return@mapNotNull null
                    val c = contactMap[phone]
                    DebtRow(
                        phone = phone,
                        name = c?.name ?: phone,
                        photoUri = c?.photoUri,
                        net = net,
                        lastActive = c?.lastActivityAt ?: 0L,
                    )
                }
                _debts.value = all.filter { it.net != 0L }
                    .sortedByDescending { kotlin.math.abs(it.net) }
                _gave.value = all.filter { it.net > 0 }.sumOf { it.net }
                _got.value = all.filter { it.net < 0 }.sumOf { -it.net }
                _gaveCount.value = all.count { it.net > 0 }
                _gotCount.value = all.count { it.net < 0 }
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
        accountsDao.upsert(AccountEntity(name = clean, type = type, openingBalancePaise = openingBalancePaise))
        refreshKhataWidgets(ctx)
    }

    fun updateAccount(account: AccountEntity, newName: String, newType: String, openingBalancePaise: Long) =
        viewModelScope.launch {
            val clean = newName.trim()
            if (clean.isEmpty()) return@launch
            if (clean != account.name) {
                entries.renameAccountInEntries(account.name, clean)
                recurringDao.renameAccountInRules(account.name, clean)
            }
            accountsDao.update(account.copy(name = clean, type = newType, openingBalancePaise = openingBalancePaise))
            refreshKhataWidgets(ctx)
        }
}
