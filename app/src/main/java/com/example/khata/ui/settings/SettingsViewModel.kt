package com.example.khata.ui.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.khata.data.AccountDao
import com.example.khata.data.AccountEntity
import com.example.khata.data.CategoryDao
import com.example.khata.data.CategoryEntity
import com.example.khata.data.ContactDao
import com.example.khata.data.ContactEntity
import com.example.khata.data.EntryDao
import com.example.khata.data.EntryType
import com.example.khata.data.KhataDb
import com.example.khata.data.Prefs
import com.example.khata.data.RecurringDao
import com.example.khata.data.RecurringEntity
import com.example.khata.data.hasDuplicateAccountName
import com.example.khata.domain.postDueRules
import com.example.khata.widget.refreshKhataWidgets
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val db: KhataDb,
    private val categories: CategoryDao,
    private val recurring: RecurringDao,
    private val entries: EntryDao,
    private val contacts: ContactDao,
    private val accountsDao: AccountDao,
    private val settings: DataStore<Preferences>,
) : ViewModel() {
    private val _cats = MutableStateFlow<List<CategoryEntity>>(emptyList())
    private val _rules = MutableStateFlow<List<RecurringEntity>>(emptyList())
    private val _contacts = MutableStateFlow<List<ContactEntity>>(emptyList())
    private val _accounts = MutableStateFlow<List<AccountEntity>>(emptyList())
    private val _theme = MutableStateFlow("system")
    private val _lock = MutableStateFlow(false)
    private val _reminder = MutableStateFlow(false)
    private val _budget = MutableStateFlow(Prefs.DEFAULT_BUDGET_PAISE)

    val cats = _cats.asStateFlow()
    val rules = _rules.asStateFlow()
    val contactsList = _contacts.asStateFlow()
    val accountsList = _accounts.asStateFlow()
    val theme = _theme.asStateFlow()
    val lock = _lock.asStateFlow()
    val reminder = _reminder.asStateFlow()
    val budget = _budget.asStateFlow()

    init {
        viewModelScope.launch { accountsDao.observeAll().collect { _accounts.value = it } }
        viewModelScope.launch { categories.observeAll().collect { _cats.value = it } }
        viewModelScope.launch { recurring.observeAll().collect { _rules.value = it } }
        viewModelScope.launch { contacts.observeAll().collect { _contacts.value = it } }
        viewModelScope.launch {
            settings.data.map { it[Prefs.THEME] ?: "system" }.collect { _theme.value = it }
        }
        viewModelScope.launch {
            settings.data.map { it[Prefs.APP_LOCK] == true }.collect { _lock.value = it }
        }
        viewModelScope.launch {
            settings.data.map { it[Prefs.DAILY_REMINDER] == true }.collect { _reminder.value = it }
        }
        viewModelScope.launch {
            settings.data.map { it[Prefs.MONTH_BUDGET] ?: Prefs.DEFAULT_BUDGET_PAISE }
                .collect { _budget.value = it }
        }
    }

    fun setTheme(v: String) = viewModelScope.launch {
        settings.edit { it[Prefs.THEME] = v }
    }

    fun setLock(v: Boolean) = viewModelScope.launch {
        settings.edit { it[Prefs.APP_LOCK] = v }
    }

    fun setReminder(v: Boolean) = viewModelScope.launch {
        settings.edit { it[Prefs.DAILY_REMINDER] = v }
    }

    fun setBudget(paise: Long) = viewModelScope.launch {
        settings.edit { it[Prefs.MONTH_BUDGET] = paise.coerceAtLeast(0L) }
    }

    fun setCategoryBudget(name: String, paise: Long?) = viewModelScope.launch {
        categories.setBudget(name, paise)
    }

    fun addCategory(name: String, icon: String, budgetPaise: Long?) = viewModelScope.launch {
        val clean = name.trim()
        if (clean.isEmpty()) return@launch
        categories.upsert(CategoryEntity(clean, icon.trim(), budgetPaise?.takeIf { it > 0 }))
    }

    suspend fun renameCategory(oldName: String, newName: String, icon: String, budgetPaise: Long?): Boolean {
        val clean = newName.trim()
        if (clean.isEmpty()) return false
        val budget = budgetPaise?.takeIf { it > 0 }
        if (oldName == clean) {
            categories.upsert(CategoryEntity(clean, icon.trim(), budget))
            return true
        }
        if (oldName == "General") return false
        if (categories.getByName(clean) != null) return false
        db.withTransaction {
            categories.upsert(CategoryEntity(clean, icon.trim(), budget))
            entries.renameCategoryInEntries(oldName, clean)
            recurring.renameCategoryInRules(oldName, clean)
            categories.deleteByName(oldName)
        }
        return true
    }

    fun deleteCategory(name: String) = viewModelScope.launch {
        if (name == "General") return@launch
        categories.deleteByName(name)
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
                    recurring.renameAccountInRules(account.name, clean)
                }
                accountsDao.update(account.copy(name = clean, type = newType, openingBalancePaise = openingBalancePaise))
            }
            refreshKhataWidgets(ctx)
        }

    suspend fun countRulesUsingAccount(accountName: String): Int = recurring.countForAccount(accountName)

    fun deleteAccount(id: Long) = viewModelScope.launch {
        if (_accounts.value.size <= 1) return@launch
        accountsDao.deleteById(id)
        refreshKhataWidgets(ctx)
    }

    fun addRule(
        type: EntryType,
        paise: Long,
        category: String,
        accountName: String,
        note: String,
        phone: String?,
        day: Int,
        lastPostedMonth: String = "",
    ) = viewModelScope.launch {
        if (paise <= 0) return@launch
        if ((type == EntryType.GAVE || type == EntryType.GOT) && phone == null) return@launch
        recurring.insert(
            RecurringEntity(
                type = type,
                amountPaise = paise,
                category = category,
                note = note.trim(),
                contactPhoneNorm = phone,
                dayOfMonth = day.coerceIn(1, 28),
                lastPostedMonth = lastPostedMonth,
                accountName = accountName.ifBlank { "Cash" },
            )
        )
    }

    fun updateRule(rule: RecurringEntity) = viewModelScope.launch {
        if (rule.amountPaise <= 0) return@launch
        if ((rule.type == EntryType.GAVE || rule.type == EntryType.GOT) && rule.contactPhoneNorm == null) return@launch
        recurring.update(rule.copy(dayOfMonth = rule.dayOfMonth.coerceIn(1, 28)))
    }

    fun deleteRule(id: Long) = viewModelScope.launch { recurring.delete(id) }

    /** Posts any due recurring rules for the current month immediately inside one transaction (B9). */
    suspend fun postDueRulesNow(): Int {
        val posted = postDueRules(db)
        if (posted > 0) refreshKhataWidgets(ctx)
        return posted
    }
}
