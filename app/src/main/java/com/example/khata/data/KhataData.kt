package com.example.khata.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

/**
 * Contact-first ledger schema.
 *
 * Money is stored as integer paise (Long). Formatting happens only at the UI edge.
 * Each entry snapshots contact name+number so history survives rename/deletion.
 * Contacts are identified by normalized phone, NOT Android contact id (PRD rule).
 */

enum class EntryType { EXPENSE, GAVE, GOT }

/** Room persists enums as their names. */
class EntryTypeConverter {
    @TypeConverter fun toString(type: EntryType): String = type.name
    @TypeConverter fun toType(name: String): EntryType = EntryType.valueOf(name)
}

@Entity(
    tableName = "contacts",
    indices = [Index(value = ["phoneNorm"], unique = true)]
)
data class ContactEntity(
    @PrimaryKey val phoneNorm: String,
    val name: String,
    val phoneDisplay: String,
    val photoUri: String? = null,
    val upiId: String? = null,
    val lastActivityAt: Long = 0L,
)

@Entity(tableName = "entries")
data class EntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: EntryType,
    /** Integer paise. Never store rupees as float. */
    val amountPaise: Long,
    val contactPhoneNorm: String? = null,
    val contactNameSnap: String? = null,
    val contactPhoneSnap: String? = null,
    val category: String = "General",
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    /** Split equally with group (auto-divides into personal share). */
    val isSplit: Boolean = false,
    /** Account or wallet used (e.g. "Cash", "Bank Account 1"). */
    val accountName: String = "Cash",
)

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    /** "CASH" or "BANK". */
    val type: String = "BANK",
    val openingBalancePaise: Long = 0L,
)

data class AccountFlow(
    val accountName: String,
    val expensePaise: Long,
    val gavePaise: Long,
    val gotPaise: Long,
) {
    val netFlowPaise: Long get() = gotPaise - expensePaise - gavePaise
}

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val name: String,
    val icon: String = "",
    /** Monthly budget in paise, null = no budget. */
    val budgetPaise: Long? = null,
)

data class ContactBalance(
    val phoneNorm: String?,
    val gavePaise: Long,
    val gotPaise: Long,
) {
    /** gave - got. Positive = they owe you. */
    val netPaise: Long get() = gavePaise - gotPaise
}

@Dao
interface ContactDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(contacts: List<ContactEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(contact: ContactEntity)

    @Query("SELECT * FROM contacts ORDER BY lastActivityAt DESC")
    fun observeAll(): Flow<List<ContactEntity>>

    @Query("SELECT * FROM contacts WHERE phoneNorm = :phone LIMIT 1")
    suspend fun getByPhone(phone: String): ContactEntity?

    @Query("SELECT * FROM contacts WHERE phoneNorm = :phone LIMIT 1")
    fun observeByPhone(phone: String): Flow<ContactEntity?>

    @Query("SELECT * FROM contacts")
    suspend fun getAll(): List<ContactEntity>

    @Query("UPDATE contacts SET upiId = :upiId WHERE phoneNorm = :phone")
    suspend fun setUpiId(phone: String, upiId: String)

    @Query("UPDATE contacts SET lastActivityAt = :at WHERE phoneNorm = :phone")
    suspend fun touch(phone: String, at: Long)

    @Query("DELETE FROM contacts WHERE phoneNorm = :phone")
    suspend fun deleteByPhone(phone: String)
}

@Dao
interface EntryDao {
    @Insert
    suspend fun insert(entry: EntryEntity): Long

    @Update
    suspend fun update(entry: EntryEntity)

    @Query("DELETE FROM entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM entries ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<EntryEntity>>

    @Query("SELECT * FROM entries ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<EntryEntity>>

    @Query("SELECT * FROM entries WHERE contactPhoneNorm = :phone ORDER BY timestamp DESC")
    fun observeForContact(phone: String): Flow<List<EntryEntity>>

    @Query("SELECT COALESCE(MAX(timestamp), 0) FROM entries WHERE contactPhoneNorm = :phone")
    suspend fun lastTimestampForContact(phone: String): Long

    /** Net per contact for balances hub. */
    @Query(
        """SELECT contactPhoneNorm AS phoneNorm,
           SUM(CASE WHEN type = 'GAVE' THEN amountPaise ELSE 0 END) AS gavePaise,
           SUM(CASE WHEN type = 'GOT' THEN amountPaise ELSE 0 END) AS gotPaise
           FROM entries WHERE contactPhoneNorm IS NOT NULL
           GROUP BY contactPhoneNorm"""
    )
    fun observeBalances(): Flow<List<ContactBalance>>

    /** This-month personal spend (EXPENSE rows within [start,end)). */
    @Query(
        "SELECT COALESCE(SUM(amountPaise),0) FROM entries " +
            "WHERE type = 'EXPENSE' AND timestamp >= :start AND timestamp < :end"
    )
    suspend fun monthExpense(start: Long, end: Long): Long

    @Query(
        "SELECT COALESCE(SUM(amountPaise),0) FROM entries " +
            "WHERE type = 'EXPENSE' AND timestamp >= :start AND timestamp < :end"
    )
    fun observeMonthExpense(start: Long, end: Long): Flow<Long>

    @Query(
        "SELECT COALESCE(SUM(amountPaise),0) FROM entries " +
            "WHERE type = 'GAVE' AND timestamp >= :start AND timestamp < :end"
    )
    suspend fun monthGave(start: Long, end: Long): Long

    @Query(
        "SELECT COALESCE(SUM(amountPaise),0) FROM entries " +
            "WHERE type = 'GOT' AND timestamp >= :start AND timestamp < :end"
    )
    suspend fun monthGot(start: Long, end: Long): Long

    /** Spend grouped by category for a month (reports donut). */
    @Query(
        "SELECT category AS name, SUM(amountPaise) AS total FROM entries " +
            "WHERE type = 'EXPENSE' AND timestamp >= :start AND timestamp < :end " +
            "GROUP BY category ORDER BY total DESC"
    )
    suspend fun spendByCategory(start: Long, end: Long): List<CategoryTotal>

    @Query(
        "SELECT strftime('%Y-%m', datetime(timestamp/1000, 'unixepoch','localtime')) AS month," +
            " SUM(CASE WHEN type='EXPENSE' THEN amountPaise ELSE 0 END) AS total " +
            "FROM entries GROUP BY month ORDER BY month DESC LIMIT 6"
    )
    suspend fun lastSixMonths(): List<MonthTotal>

    /** Category spend with transaction counts (reports list). */
    @Query(
        "SELECT category AS name, SUM(amountPaise) AS total, COUNT(*) AS txns FROM entries " +
            "WHERE type = 'EXPENSE' AND timestamp >= :start AND timestamp < :end " +
            "GROUP BY category ORDER BY total DESC"
    )
    suspend fun spendByCategoryDetailed(start: Long, end: Long): List<CategoryDetail>

    /** Per-contact volumes for Top Counterparties (all-time, used by DailyWorker). */
    @Query(
        """SELECT contactPhoneNorm AS phoneNorm,
           SUM(CASE WHEN type = 'GAVE' THEN amountPaise ELSE 0 END) AS gavePaise,
           SUM(CASE WHEN type = 'GOT' THEN amountPaise ELSE 0 END) AS gotPaise
           FROM entries WHERE contactPhoneNorm IS NOT NULL
           GROUP BY contactPhoneNorm"""
    )
    suspend fun contactVolumes(): List<ContactBalance>

    /** Per-contact volumes within a specific month range (used by ReportsScreen). */
    @Query(
        """SELECT contactPhoneNorm AS phoneNorm,
           SUM(CASE WHEN type = 'GAVE' THEN amountPaise ELSE 0 END) AS gavePaise,
           SUM(CASE WHEN type = 'GOT' THEN amountPaise ELSE 0 END) AS gotPaise
           FROM entries WHERE contactPhoneNorm IS NOT NULL AND timestamp >= :start AND timestamp < :end
           GROUP BY contactPhoneNorm"""
    )
    suspend fun contactVolumesInRange(start: Long, end: Long): List<ContactBalance>

    @Query("SELECT * FROM entries WHERE timestamp >= :start AND timestamp < :end ORDER BY timestamp DESC")
    suspend fun monthEntries(start: Long, end: Long): List<EntryEntity>

    /** All-time inflow/outflow totals grouped by accountName. */
    @Query(
        """SELECT accountName AS accountName,
           SUM(CASE WHEN type = 'EXPENSE' THEN amountPaise ELSE 0 END) AS expensePaise,
           SUM(CASE WHEN type = 'GAVE' THEN amountPaise ELSE 0 END) AS gavePaise,
           SUM(CASE WHEN type = 'GOT' THEN amountPaise ELSE 0 END) AS gotPaise
           FROM entries
           GROUP BY accountName"""
    )
    fun observeAccountFlows(): Flow<List<AccountFlow>>

    /** Range-scoped inflow/outflow totals grouped by accountName (Reports). */
    @Query(
        """SELECT accountName AS accountName,
           SUM(CASE WHEN type = 'EXPENSE' THEN amountPaise ELSE 0 END) AS expensePaise,
           SUM(CASE WHEN type = 'GAVE' THEN amountPaise ELSE 0 END) AS gavePaise,
           SUM(CASE WHEN type = 'GOT' THEN amountPaise ELSE 0 END) AS gotPaise
           FROM entries
           WHERE timestamp >= :start AND timestamp < :end
           GROUP BY accountName"""
    )
    suspend fun accountFlowsInRange(start: Long, end: Long): List<AccountFlow>

    @Query(
        """SELECT accountName AS accountName,
           SUM(CASE WHEN type = 'EXPENSE' THEN amountPaise ELSE 0 END) AS expensePaise,
           SUM(CASE WHEN type = 'GAVE' THEN amountPaise ELSE 0 END) AS gavePaise,
           SUM(CASE WHEN type = 'GOT' THEN amountPaise ELSE 0 END) AS gotPaise
           FROM entries
           GROUP BY accountName"""
    )
    suspend fun accountFlowsOnce(): List<AccountFlow>

    @Query("UPDATE entries SET accountName = :newName WHERE accountName = :oldName")
    suspend fun renameAccountInEntries(oldName: String, newName: String)

    @Query("SELECT * FROM entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): EntryEntity?

    @Query("UPDATE entries SET category = :newName WHERE category = :oldName")
    suspend fun renameCategoryInEntries(oldName: String, newName: String)

    @Query(
        """SELECT contactPhoneNorm AS phone, contactNameSnap AS name, contactPhoneSnap AS display, MAX(timestamp) AS at
           FROM entries WHERE contactPhoneNorm IS NOT NULL AND contactNameSnap IS NOT NULL
           GROUP BY contactPhoneNorm"""
    )
    fun latestSnapshots(): Flow<List<ContactSnapshot>>

    @Query(
        """SELECT contactPhoneNorm AS phone, contactNameSnap AS name, contactPhoneSnap AS display, MAX(timestamp) AS at
           FROM entries WHERE contactPhoneNorm IS NOT NULL AND contactNameSnap IS NOT NULL
           GROUP BY contactPhoneNorm"""
    )
    suspend fun latestSnapshotsOnce(): List<ContactSnapshot>

    @Query("SELECT MIN(timestamp) FROM entries")
    suspend fun oldestTimestamp(): Long?
}

data class ContactSnapshot(
    val phone: String,
    val name: String,
    val display: String?,
    val at: Long,
)

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY id ASC")
    fun observeAll(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY id ASC")
    suspend fun getAllOnce(): List<AccountEntity>

    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(accounts: List<AccountEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: AccountEntity): Long

    @Update
    suspend fun update(account: AccountEntity)

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun deleteById(id: Long)
}

data class CategoryTotal(val name: String, val total: Long)
data class CategoryDetail(val name: String, val total: Long, val txns: Int)
data class MonthTotal(val month: String, val total: Long)

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    @Query("SELECT * FROM categories WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun seedDefaults(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE name = :name")
    suspend fun deleteByName(name: String)

    @Query("UPDATE categories SET budgetPaise = :budget WHERE name = :name")
    suspend fun setBudget(name: String, budget: Long?)
}

/** Monthly recurring rule posted by DailyWorker when due. */
@Entity(tableName = "recurring")
data class RecurringEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: EntryType,
    val amountPaise: Long,
    val category: String = "General",
    val note: String = "",
    val contactPhoneNorm: String? = null,
    /** Day of month (1-28) to post. */
    val dayOfMonth: Int = 1,
    /** "yyyy-MM" of last posting, "" if never. */
    val lastPostedMonth: String = "",
    val accountName: String = "Cash",
)

@Dao
interface RecurringDao {
    @Query("SELECT * FROM recurring ORDER BY dayOfMonth ASC")
    fun observeAll(): Flow<List<RecurringEntity>>

    @Insert
    suspend fun insert(rule: RecurringEntity): Long

    @Update
    suspend fun update(rule: RecurringEntity)

    @Query("SELECT * FROM recurring WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): RecurringEntity?

    @Query("DELETE FROM recurring WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM recurring")
    suspend fun getAllOnce(): List<RecurringEntity>

    @Query("UPDATE recurring SET lastPostedMonth = :month WHERE id = :id")
    suspend fun markPosted(id: Long, month: String)

    @Query("UPDATE recurring SET accountName = :newName WHERE accountName = :oldName")
    suspend fun renameAccountInRules(oldName: String, newName: String)

    @Query("UPDATE recurring SET category = :newName WHERE category = :oldName")
    suspend fun renameCategoryInRules(oldName: String, newName: String)

    @Query("SELECT COUNT(*) FROM recurring WHERE accountName = :accountName")
    suspend fun countForAccount(accountName: String): Int
}

@Database(
    entities = [
        ContactEntity::class,
        EntryEntity::class,
        CategoryEntity::class,
        RecurringEntity::class,
        AccountEntity::class,
    ],
    version = 5,
    exportSchema = false
)
@TypeConverters(EntryTypeConverter::class)
abstract class KhataDb : RoomDatabase() {
    abstract fun contacts(): ContactDao
    abstract fun entries(): EntryDao
    abstract fun categories(): CategoryDao
    abstract fun recurring(): RecurringDao
    abstract fun accounts(): AccountDao
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `accounts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `type` TEXT NOT NULL, `openingBalancePaise` INTEGER NOT NULL)"
        )
        db.execSQL("ALTER TABLE `entries` ADD COLUMN `accountName` TEXT NOT NULL DEFAULT 'Cash'")
        db.execSQL("ALTER TABLE `recurring` ADD COLUMN `accountName` TEXT NOT NULL DEFAULT 'Cash'")
        db.execSQL("INSERT INTO `accounts` (`name`, `type`, `openingBalancePaise`) VALUES ('Cash', 'CASH', 0)")
        db.execSQL("INSERT INTO `accounts` (`name`, `type`, `openingBalancePaise`) VALUES ('Union Bank', 'BANK', 0)")
        db.execSQL("INSERT INTO `accounts` (`name`, `type`, `openingBalancePaise`) VALUES ('SBI Bank', 'BANK', 0)")
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("UPDATE `accounts` SET `name` = 'Union Bank' WHERE `name` = 'Bank Account 1'")
        db.execSQL("UPDATE `accounts` SET `name` = 'SBI Bank' WHERE `name` = 'Bank Account 2'")
        db.execSQL("UPDATE `entries` SET `accountName` = 'Union Bank' WHERE `accountName` = 'Bank Account 1'")
        db.execSQL("UPDATE `entries` SET `accountName` = 'SBI Bank' WHERE `accountName` = 'Bank Account 2'")
        db.execSQL("UPDATE `recurring` SET `accountName` = 'Union Bank' WHERE `accountName` = 'Bank Account 1'")
        db.execSQL("UPDATE `recurring` SET `accountName` = 'SBI Bank' WHERE `accountName` = 'Bank Account 2'")
    }
}

val DEFAULT_ACCOUNTS = listOf(
    AccountEntity(name = "Cash", type = "CASH", openingBalancePaise = 0L),
    AccountEntity(name = "Union Bank", type = "BANK", openingBalancePaise = 0L),
    AccountEntity(name = "SBI Bank", type = "BANK", openingBalancePaise = 0L),
)

/** Default categories matching Stitch reports screen. */
val DEFAULT_CATEGORIES = listOf(
    CategoryEntity("Food & Dining", "\uD83C\uDF54"),
    CategoryEntity("Housing & Rent", "\uD83C\uDFE0"),
    CategoryEntity("Groceries", "\uD83D\uDED2"),
    CategoryEntity("Transport", "\uD83D\uDE95"),
    CategoryEntity("Leisure & Subs", "\uD83C\uDF89"),
    CategoryEntity("General", ""),
)
