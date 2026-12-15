package com.example.khata.ui.settings

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khata.data.AccountDao
import com.example.khata.data.AccountEntity
import com.example.khata.data.CategoryDao
import com.example.khata.data.CategoryEntity
import com.example.khata.data.ContactDao
import com.example.khata.data.ContactEntity
import com.example.khata.data.DEFAULT_ACCOUNTS
import com.example.khata.data.EntryDao
import com.example.khata.data.EntryEntity
import com.example.khata.data.EntryType
import com.example.khata.data.KhataDb
import com.example.khata.data.Prefs
import com.example.khata.data.RecurringDao
import com.example.khata.data.RecurringEntity
import com.example.khata.domain.buildEntriesCsv
import com.example.khata.widget.refreshKhataWidgets
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val db: KhataDb,
    @ApplicationContext private val ctx: Context,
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
        viewModelScope.launch {
            if (accountsDao.count() == 0) accountsDao.insertAll(DEFAULT_ACCOUNTS)
            accountsDao.observeAll().collect { _accounts.value = it }
        }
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

    fun deleteCategory(name: String) = viewModelScope.launch {
        if (name == "General") return@launch
        categories.deleteByName(name)
    }

    fun addAccount(name: String, type: String, openingBalancePaise: Long) = viewModelScope.launch {
        val clean = name.trim()
        if (clean.isEmpty()) return@launch
        accountsDao.upsert(AccountEntity(name = clean, type = type, openingBalancePaise = openingBalancePaise))
        refreshKhataWidgets(ctx)
    }

    fun updateAccount(account: AccountEntity, newName: String, openingBalancePaise: Long) =
        viewModelScope.launch {
            val clean = newName.trim()
            if (clean.isEmpty()) return@launch
            if (clean != account.name) {
                entries.renameAccountInEntries(account.name, clean)
                recurring.renameAccountInRules(account.name, clean)
            }
            accountsDao.update(account.copy(name = clean, openingBalancePaise = openingBalancePaise))
            refreshKhataWidgets(ctx)
        }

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
                accountName = accountName.ifBlank { "Cash" },
            )
        )
    }

    fun deleteRule(id: Long) = viewModelScope.launch { recurring.delete(id) }

    /** Posts any due recurring rules for the current month immediately. */
    suspend fun postDueRulesNow(): Int {
        val cal = Calendar.getInstance()
        val monthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        var posted = 0
        recurring.getAllOnce().forEach { r ->
            if (r.lastPostedMonth != monthKey && day >= r.dayOfMonth && r.amountPaise > 0) {
                val c = r.contactPhoneNorm?.let { contacts.getByPhone(it) }
                entries.insert(
                    EntryEntity(
                        type = r.type,
                        amountPaise = r.amountPaise,
                        contactPhoneNorm = r.contactPhoneNorm,
                        contactNameSnap = c?.name,
                        contactPhoneSnap = c?.phoneDisplay,
                        category = r.category,
                        note = r.note.ifBlank { "Recurring" },
                        accountName = r.accountName,
                    )
                )
                if (r.contactPhoneNorm != null) contacts.touch(r.contactPhoneNorm, System.currentTimeMillis())
                recurring.markPosted(r.id, monthKey)
                posted++
            }
        }
        if (posted > 0) refreshKhataWidgets(ctx)
        return posted
    }

    suspend fun exportAllCsv(): String {
        val rows = entries.monthEntries(0L, Long.MAX_VALUE)
        return buildEntriesCsv(rows)
    }

    /** Copies the db (after a WAL checkpoint) to cache and returns a shareable URI. */
    suspend fun backupUri(): Uri? = withContext(Dispatchers.IO) {
        try {
            db.openHelper.writableDatabase.execSQL("pragma wal_checkpoint(TRUNCATE)")
            val src = ctx.getDatabasePath("khata.db")
            val dst = File(ctx.cacheDir, "khata-backup.db")
            src.copyTo(dst, overwrite = true)
            FileProvider.getUriForFile(ctx, "${ctx.packageName}.provider", dst)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Validates [uri] as a genuine Khata SQLite DB before closing Room,
     * cleaning up -wal/-shm files, and replacing khata.db.
     */
    suspend fun restoreFrom(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val temp = File(ctx.cacheDir, "restore-check.db")
        try {
            val copied = ctx.contentResolver.openInputStream(uri)?.use { input ->
                temp.outputStream().use { output -> input.copyTo(output) }
                true
            } ?: false
            if (!copied || !isValidKhataDb(temp)) return@withContext false

            db.close()
            val target = ctx.getDatabasePath("khata.db")
            File("${target.absolutePath}-wal").delete()
            File("${target.absolutePath}-shm").delete()
            temp.copyTo(target, overwrite = true)
            true
        } catch (_: Exception) {
            false
        } finally {
            temp.delete()
        }
    }

    private fun isValidKhataDb(file: File): Boolean {
        if (!file.exists() || file.length() < 100) return false
        val header = ByteArray(16)
        file.inputStream().use { if (it.read(header) < 16) return false }
        if (String(header, Charsets.US_ASCII) != "SQLite format 3\u0000") return false

        var checkDb: SQLiteDatabase? = null
        return try {
            checkDb = SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
            val tables = mutableSetOf<String>()
            checkDb.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { c ->
                while (c.moveToNext()) tables += c.getString(0)
            }
            tables.containsAll(listOf("contacts", "entries", "categories", "recurring"))
        } catch (_: Exception) {
            false
        } finally {
            checkDb?.close()
        }
    }
}
