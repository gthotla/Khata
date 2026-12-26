package com.example.khata.ui.add

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.khata.data.AccountDao
import com.example.khata.data.AccountEntity
import com.example.khata.data.CategoryDao
import com.example.khata.data.CategoryEntity
import com.example.khata.data.ContactDao
import com.example.khata.data.ContactEntity
import com.example.khata.data.ContactsReader
import com.example.khata.data.EntryDao
import com.example.khata.data.EntryEntity
import com.example.khata.data.EntryType
import com.example.khata.data.KhataDb
import com.example.khata.widget.refreshKhataWidgets
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class AddEntryViewModel @Inject constructor(
    @ApplicationContext private val appCtx: Context,
    private val db: KhataDb,
    private val entries: EntryDao,
    private val contacts: ContactDao,
    private val categories: CategoryDao,
    private val accountsDao: AccountDao,
    private val reader: ContactsReader,
) : ViewModel() {
    private val _all = MutableStateFlow<List<ContactEntity>>(emptyList())
    private val _cats = MutableStateFlow<List<CategoryEntity>>(emptyList())
    private val _accounts = MutableStateFlow<List<AccountEntity>>(emptyList())
    val all = _all.asStateFlow()
    val cats = _cats.asStateFlow()
    val accounts = _accounts.asStateFlow()

    init {
        viewModelScope.launch {
            launch { contacts.observeAll().collect { _all.value = it } }
            launch { categories.observeAll().collect { _cats.value = it } }
            accountsDao.observeAll().collect { _accounts.value = it }
        }
    }

    fun syncPhoneContacts(onDone: (Int) -> Unit = {}) = viewModelScope.launch {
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

    /**
     * Saves a new entry (applying equal group split when [isSplit] is true)
     * or updates an existing [editingId].
     */
    suspend fun save(
        editingId: Long?,
        type: EntryType,
        amountPaise: Long,
        contactPhone: String?,
        category: String,
        accountName: String,
        note: String,
        timestamp: Long,
        isSplit: Boolean,
        splitCount: Int = 2,
    ): Boolean {
        if (amountPaise <= 0) return false
        if ((type == EntryType.GAVE || type == EntryType.GOT) && contactPhone == null) return false
        val c = contactPhone?.let { contacts.getByPhone(it) }
        val cleanAccount = accountName.ifBlank { "Cash" }

        if (editingId != null) {
            val existing = entries.getById(editingId)
            val samePerson = existing != null && existing.contactPhoneNorm == contactPhone
            val nameSnap = c?.name ?: if (samePerson) existing?.contactNameSnap else null
            val phoneSnap = c?.phoneDisplay ?: if (samePerson) existing?.contactPhoneSnap else null
            entries.update(
                EntryEntity(
                    id = editingId,
                    type = type,
                    amountPaise = amountPaise,
                    contactPhoneNorm = contactPhone,
                    contactNameSnap = nameSnap,
                    contactPhoneSnap = phoneSnap,
                    category = category,
                    note = note.trim(),
                    timestamp = timestamp,
                    isSplit = isSplit,
                    accountName = cleanAccount,
                )
            )
            if (contactPhone != null && c != null) contacts.touch(contactPhone, System.currentTimeMillis())
            refreshKhataWidgets(appCtx)
            return true
        }

        val count = splitCount.coerceAtLeast(2)
        if (isSplit && type != EntryType.GOT) {
            val personalShare = amountPaise / count
            val remainder = amountPaise - personalShare
            val splitTag = if (note.isBlank()) "Split ÷$count" else "${note.trim()} (Split ÷$count)"

            db.withTransaction {
                if (type == EntryType.EXPENSE && contactPhone == null) {
                    entries.insert(
                        EntryEntity(
                            type = EntryType.EXPENSE,
                            amountPaise = personalShare,
                            category = category,
                            note = splitTag,
                            timestamp = timestamp,
                            isSplit = true,
                            accountName = cleanAccount,
                        )
                    )
                } else if (contactPhone != null) {
                    val peerShare = if (type == EntryType.EXPENSE && count > 2) amountPaise / count else remainder
                    if (personalShare > 0) {
                        entries.insert(
                            EntryEntity(
                                type = EntryType.EXPENSE,
                                amountPaise = personalShare,
                                category = category,
                                note = splitTag,
                                timestamp = timestamp,
                                isSplit = true,
                                accountName = cleanAccount,
                            )
                        )
                    }
                    if (peerShare > 0) {
                        entries.insert(
                            EntryEntity(
                                type = EntryType.GAVE,
                                amountPaise = peerShare,
                                contactPhoneNorm = contactPhone,
                                contactNameSnap = c?.name,
                                contactPhoneSnap = c?.phoneDisplay,
                                category = category,
                                note = splitTag,
                                timestamp = timestamp,
                                isSplit = true,
                                accountName = cleanAccount,
                            )
                        )
                        if (c != null) contacts.touch(contactPhone, System.currentTimeMillis())
                    }
                }
            }
            refreshKhataWidgets(appCtx)
            return true
        }

        entries.insert(
            EntryEntity(
                type = type,
                amountPaise = amountPaise,
                contactPhoneNorm = contactPhone,
                contactNameSnap = c?.name,
                contactPhoneSnap = c?.phoneDisplay,
                category = category,
                note = note.trim(),
                timestamp = timestamp,
                isSplit = false,
                accountName = cleanAccount,
            )
        )
        if (contactPhone != null && c != null) contacts.touch(contactPhone, System.currentTimeMillis())
        refreshKhataWidgets(appCtx)
        return true
    }

    suspend fun getEntryById(id: Long): EntryEntity? = entries.getById(id)

    suspend fun delete(entry: EntryEntity) {
        entries.deleteById(entry.id)
        entry.contactPhoneNorm?.let { phone ->
            val latest = entries.lastTimestampForContact(phone)
            if (contacts.getByPhone(phone) != null) {
                contacts.touch(phone, latest)
            }
        }
        refreshKhataWidgets(appCtx)
    }
}
