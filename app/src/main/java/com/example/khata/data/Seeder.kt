package com.example.khata.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.room.withTransaction
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object Seeder {
    private val mutex = Mutex()

    /**
     * Seeds default categories and accounts at most once, guarded by a mutex and a Room transaction.
     * Also cleans up duplicate accounts with the same trimmed lowercase name when their opening
     * balance is 0, keeping the oldest row.
     */
    suspend fun seedOnce(db: KhataDb, settings: DataStore<Preferences>) = mutex.withLock {
        val alreadySeeded = settings.data.first()[Prefs.SEEDED] == true
        if (alreadySeeded) return@withLock

        db.withTransaction {
            if (db.categories().count() == 0) {
                db.categories().seedDefaults(DEFAULT_CATEGORIES)
            }
            if (db.accounts().count() == 0) {
                db.accounts().insertAll(DEFAULT_ACCOUNTS)
            } else {
                val all = db.accounts().getAllOnce().sortedBy { it.id }
                val seen = mutableSetOf<String>()
                for (acc in all) {
                    val key = acc.name.trim().lowercase()
                    if (!seen.add(key) && acc.openingBalancePaise == 0L) {
                        db.accounts().deleteById(acc.id)
                    }
                }
            }
        }

        settings.edit { it[Prefs.SEEDED] = true }
    }
}

/** True if [candidate] collides with any existing account name (ignoring case and outer spaces). */
fun hasDuplicateAccountName(
    accounts: List<AccountEntity>,
    candidate: String,
    excludeId: Long? = null,
): Boolean {
    val norm = candidate.trim().lowercase()
    if (norm.isEmpty()) return false
    return accounts.any { it.id != excludeId && it.name.trim().lowercase() == norm }
}
