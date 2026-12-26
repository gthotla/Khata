package com.example.khata.domain

import com.example.khata.data.ContactBalance
import com.example.khata.data.ContactEntity
import com.example.khata.data.ContactSnapshot
import com.example.khata.data.EntryEntity
import com.example.khata.data.EntryType
import kotlin.math.abs

/** Unified view of a person across contacts, balances, and entry snapshots (B5). */
data class PersonRow(
    val phoneNorm: String,
    val name: String,
    val phoneDisplay: String,
    val photoUri: String?,
    val upiId: String?,
    val gavePaise: Long,
    val gotPaise: Long,
    val netPaise: Long,
    val hasEntries: Boolean,
    val isSavedContact: Boolean,
    val lastActivityAt: Long,
) {
    val isSettled: Boolean get() = hasEntries && netPaise == 0L
}

data class PeopleSummary(
    val rows: List<PersonRow>,
    val toCollectPaise: Long,
    val toPayPaise: Long,
    val oweMeCount: Int,
    val iOweCount: Int,
    val settledCount: Int,
) {
    val netPaise: Long get() = toCollectPaise - toPayPaise
}

/**
 * Single source of truth for Home, Contacts, Reports, widgets, and Ledger.
 * Merges saved contacts with people who only exist in entries (removed contacts).
 */
fun mergePeople(
    contacts: List<ContactEntity>,
    balances: List<ContactBalance>,
    snapshots: List<ContactSnapshot>,
): List<PersonRow> {
    val contactByPhone = contacts.associateBy { it.phoneNorm }
    val balanceByPhone = balances.mapNotNull { b -> b.phoneNorm?.let { it to b } }.toMap()
    val snapByPhone = snapshots.associateBy { it.phone }

    val allPhones = linkedSetOf<String>()
    allPhones.addAll(contactByPhone.keys)
    allPhones.addAll(balanceByPhone.keys)
    allPhones.addAll(snapByPhone.keys)

    return allPhones.map { phone ->
        val c = contactByPhone[phone]
        val b = balanceByPhone[phone]
        val s = snapByPhone[phone]
        val gave = b?.gavePaise ?: 0L
        val got = b?.gotPaise ?: 0L
        val net = gave - got
        val hasEntries = b != null || s != null
        val displayName = c?.name?.takeIf { it.isNotBlank() }
            ?: s?.name?.takeIf { it.isNotBlank() }
            ?: s?.display?.takeIf { it.isNotBlank() }
            ?: phone
        val displayPhone = c?.phoneDisplay?.takeIf { it.isNotBlank() }
            ?: s?.display?.takeIf { it.isNotBlank() }
            ?: phone
        val lastAt = maxOf(c?.lastActivityAt ?: 0L, s?.at ?: 0L)
        PersonRow(
            phoneNorm = phone,
            name = displayName,
            phoneDisplay = displayPhone,
            photoUri = c?.photoUri,
            upiId = c?.upiId,
            gavePaise = gave,
            gotPaise = got,
            netPaise = net,
            hasEntries = hasEntries,
            isSavedContact = c != null,
            lastActivityAt = lastAt,
        )
    }.sortedWith(
        compareBy<PersonRow> {
            when {
                it.netPaise != 0L -> 0
                it.hasEntries -> 1
                else -> 2
            }
        }
            .thenByDescending { abs(it.netPaise) }
            .thenBy { it.name.lowercase() }
    )
}

fun summarizePeople(rows: List<PersonRow>): PeopleSummary {
    var collect = 0L
    var pay = 0L
    var oweMe = 0
    var iOwe = 0
    var settled = 0
    for (r in rows) {
        when {
            r.netPaise > 0L -> {
                collect += r.netPaise
                oweMe++
            }
            r.netPaise < 0L -> {
                pay += -r.netPaise
                iOwe++
            }
            r.hasEntries -> settled++
        }
    }
    return PeopleSummary(
        rows = rows,
        toCollectPaise = collect,
        toPayPaise = pay,
        oweMeCount = oweMe,
        iOweCount = iOwe,
        settledCount = settled,
    )
}

/**
 * Computes running balance after each entry for a single person's ledger.
 * Ordered oldest-to-newest by (timestamp, id). EXPENSE rows do not change the balance.
 * Returns a map from entry id -> balancePaise after that entry.
 */
fun runningBalances(entries: List<EntryEntity>): Map<Long, Long> {
    val ordered = entries.sortedWith(compareBy<EntryEntity> { it.timestamp }.thenBy { it.id })
    var bal = 0L
    val result = HashMap<Long, Long>(ordered.size)
    for (e in ordered) {
        when (e.type) {
            EntryType.GAVE -> bal += e.amountPaise
            EntryType.GOT -> bal -= e.amountPaise
            EntryType.EXPENSE -> Unit
        }
        result[e.id] = bal
    }
    return result
}
