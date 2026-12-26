package com.example.khata.ui.ledger

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khata.data.AccountDao
import com.example.khata.data.AccountEntity
import com.example.khata.data.ContactDao
import com.example.khata.data.ContactEntity
import com.example.khata.data.EntryDao
import com.example.khata.data.EntryEntity
import com.example.khata.data.EntryType
import com.example.khata.domain.runningBalances
import com.example.khata.widget.refreshKhataWidgets
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.math.abs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class LedgerViewModel @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val contacts: ContactDao,
    private val entries: EntryDao,
    private val accountsDao: AccountDao,
) : ViewModel() {
    private val _contact = MutableStateFlow<ContactEntity?>(null)
    private val _rows = MutableStateFlow<List<EntryEntity>>(emptyList())
    private val _accounts = MutableStateFlow<List<AccountEntity>>(emptyList())
    private val _running = MutableStateFlow<Map<Long, Long>>(emptyMap())

    val contact = _contact.asStateFlow()
    val rows = _rows.asStateFlow()
    val accounts = _accounts.asStateFlow()
    val running = _running.asStateFlow()

    private var loadedPhone: String? = null

    fun load(phone: String) {
        if (loadedPhone == phone) return
        loadedPhone = phone
        viewModelScope.launch {
            contacts.observeByPhone(phone).collect { _contact.value = it }
        }
        viewModelScope.launch {
            accountsDao.observeAll().collect { _accounts.value = it }
        }
        viewModelScope.launch {
            entries.observeForContact(phone).collect { list ->
                _rows.value = list
                _running.value = runningBalances(list)
            }
        }
    }

    fun netPaise(): Long = _rows.value.fold(0L) { acc, e ->
        when (e.type) {
            EntryType.GAVE -> acc + e.amountPaise
            EntryType.GOT -> acc - e.amountPaise
            EntryType.EXPENSE -> acc
        }
    }

    fun displayName(fallbackPhone: String): String =
        _contact.value?.name?.takeIf { it.isNotBlank() }
            ?: _rows.value.maxByOrNull { it.timestamp }?.contactNameSnap?.takeIf { it.isNotBlank() }
            ?: fallbackPhone

    fun displayPhone(fallbackPhone: String): String =
        _contact.value?.phoneDisplay?.takeIf { it.isNotBlank() }
            ?: _rows.value.maxByOrNull { it.timestamp }?.contactPhoneSnap?.takeIf { it.isNotBlank() }
            ?: fallbackPhone

    /** Records a full settlement using the chosen account; falls back to snapshots if contact was removed (B6). */
    fun settleAll(phoneFallback: String, accountName: String, onDone: (Long) -> Unit) = viewModelScope.launch {
        val c = _contact.value
        val latest = _rows.value.maxByOrNull { it.timestamp }
        val phone = c?.phoneNorm ?: latest?.contactPhoneNorm ?: phoneFallback
        val net = netPaise()
        if (net == 0L) return@launch onDone(0L)
        val type = if (net > 0L) EntryType.GOT else EntryType.GAVE
        entries.insert(
            EntryEntity(
                type = type,
                amountPaise = abs(net),
                contactPhoneNorm = phone,
                contactNameSnap = c?.name ?: latest?.contactNameSnap,
                contactPhoneSnap = c?.phoneDisplay ?: latest?.contactPhoneSnap,
                category = "Settlement",
                note = "Full settlement",
                accountName = accountName.ifBlank { "Cash" },
            )
        )
        if (c != null) contacts.touch(phone, System.currentTimeMillis())
        refreshKhataWidgets(ctx)
        onDone(abs(net))
    }

    suspend fun deleteContact(phone: String) {
        contacts.deleteByPhone(phone)
        refreshKhataWidgets(ctx)
    }
}
