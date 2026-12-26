package com.example.khata.ui.pay

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khata.data.AccountDao
import com.example.khata.data.AccountEntity
import com.example.khata.data.ContactDao
import com.example.khata.data.ContactEntity
import com.example.khata.data.EntryDao
import com.example.khata.data.EntryEntity
import com.example.khata.data.EntryType
import com.example.khata.data.Prefs
import com.example.khata.widget.refreshKhataWidgets
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@HiltViewModel
class PayViewModel @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val contacts: ContactDao,
    private val entries: EntryDao,
    private val accountsDao: AccountDao,
    private val settings: DataStore<Preferences>,
) : ViewModel() {
    private val _contact = MutableStateFlow<ContactEntity?>(null)
    private val _rows = MutableStateFlow<List<EntryEntity>>(emptyList())
    private val _accounts = MutableStateFlow<List<AccountEntity>>(emptyList())
    private val _lastUpiApp = MutableStateFlow<String?>(null)

    val contact = _contact.asStateFlow()
    val rows = _rows.asStateFlow()
    val accounts = _accounts.asStateFlow()
    val lastUpiApp = _lastUpiApp.asStateFlow()

    private var loadedPhone: String? = null

    fun load(phone: String) {
        if (loadedPhone == phone) return
        loadedPhone = phone
        viewModelScope.launch {
            contacts.observeByPhone(phone).collect { _contact.value = it }
        }
        viewModelScope.launch {
            entries.observeForContact(phone).collect { _rows.value = it }
        }
        viewModelScope.launch {
            accountsDao.observeAll().collect { _accounts.value = it }
        }
        viewModelScope.launch {
            settings.data.map { it[Prefs.LAST_UPI_APP] }.collect { _lastUpiApp.value = it }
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

    fun saveLastUpiApp(pkg: String) = viewModelScope.launch {
        settings.edit { it[Prefs.LAST_UPI_APP] = pkg }
    }

    suspend fun saveUpiId(phone: String, upiId: String) {
        contacts.setUpiId(phone, upiId)
    }

    suspend fun recordPayment(
        phone: String,
        amountPaise: Long,
        accountName: String,
        appLabel: String,
    ) {
        val c = _contact.value
        val latest = _rows.value.maxByOrNull { it.timestamp }
        entries.insert(
            EntryEntity(
                type = EntryType.GAVE,
                amountPaise = amountPaise,
                contactPhoneNorm = phone,
                contactNameSnap = c?.name ?: latest?.contactNameSnap,
                contactPhoneSnap = c?.phoneDisplay ?: latest?.contactPhoneSnap,
                category = "Settlement",
                note = "Paid via $appLabel",
                accountName = accountName.ifBlank { "Cash" },
            )
        )
        if (c != null) contacts.touch(phone, System.currentTimeMillis())
        refreshKhataWidgets(ctx)
    }
}
