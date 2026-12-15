package com.example.khata.data

import android.Manifest
import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads device contacts on Dispatchers.IO and maps them to [ContactEntity].
 * Call only after READ_CONTACTS is granted. Duplicates collapse on
 * normalized phone (unique index in Room ignores conflicts).
 */
class ContactsReader(private val contentResolver: ContentResolver) {

    suspend fun readAll(): List<ContactEntity> = withContext(Dispatchers.IO) {
        val out = linkedMapOf<String, ContactEntity>()
        val cursor = try {
            contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
                ),
                null, null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )
        } catch (_: SecurityException) {
            null
        } ?: return@withContext emptyList()
        cursor.use {
            val nameIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val photoIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
            while (it.moveToNext()) {
                val name = it.getString(nameIdx).orEmpty().trim()
                val raw = it.getString(numIdx).orEmpty()
                val norm = normalizePhone(raw)
                if (name.isEmpty() || norm.length < 7 || out.containsKey(norm)) {
                    // Skip unnamed, too-short, or duplicate numbers.
                } else {
                    out[norm] = ContactEntity(
                        phoneNorm = norm,
                        name = name,
                        phoneDisplay = raw.trim(),
                        photoUri = it.getString(photoIdx),
                        lastActivityAt = 0L,
                    )
                }
            }
        }
        out.values.toList()
    }

    /**
     * Searches Android Contacts (Notes, IM, Websites, Nicknames) for any saved UPI IDs
     * belonging to the contact with [phoneNorm]. Returns empty if permission isn't granted.
     */
    suspend fun findUpiIdsForPhone(phoneNorm: String): List<String> = withContext(Dispatchers.IO) {
        val targetDigits = phoneNorm.filter(Char::isDigit).takeLast(10)
        if (targetDigits.length < 7) return@withContext emptyList()
        val contactIds = linkedSetOf<Long>()
        try {
            contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                ),
                null,
                null,
                null
            )?.use { c ->
                val idIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val numIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (c.moveToNext()) {
                    val num = c.getString(numIdx).orEmpty()
                    if (normalizePhone(num).endsWith(targetDigits)) {
                        contactIds += c.getLong(idIdx)
                    }
                }
            }
        } catch (_: SecurityException) {
            return@withContext emptyList()
        }
        if (contactIds.isEmpty()) return@withContext emptyList()

        val found = linkedSetOf<String>()
        val vpaPattern = Regex("[a-zA-Z0-9._-]{2,}@[a-zA-Z][a-zA-Z0-9]{1,20}")
        val emailDomains = setOf("gmail.com", "yahoo.com", "outlook.com", "hotmail.com", "icloud.com", "proton.me")
        val idsArg = contactIds.joinToString(",")
        try {
            contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(
                    ContactsContract.Data.DATA1,
                    ContactsContract.Data.MIMETYPE,
                ),
                "${ContactsContract.Data.CONTACT_ID} IN ($idsArg)",
                null,
                null
            )?.use { c ->
                val dataIdx = c.getColumnIndex(ContactsContract.Data.DATA1)
                val mimeIdx = c.getColumnIndex(ContactsContract.Data.MIMETYPE)
                while (c.moveToNext()) {
                    val mime = c.getString(mimeIdx).orEmpty()
                    if (mime == ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE) continue
                    val value = c.getString(dataIdx).orEmpty()
                    vpaPattern.findAll(value).forEach { match ->
                        val vpa = match.value.lowercase()
                        val domain = vpa.substringAfter('@')
                        if (domain !in emailDomains && !domain.contains('.')) {
                            found += match.value
                        }
                    }
                }
            }
        } catch (_: SecurityException) {
            return@withContext emptyList()
        }
        found.toList()
    }

    companion object {
        fun hasPermission(context: Context): Boolean =
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
                PackageManager.PERMISSION_GRANTED

        /**
         * Normalizes phone numbers so +91 98765 43210, 09876543210, and 9876543210
         * resolve to the same +919876543210 ledger identity.
         */
        fun normalizePhone(raw: String): String {
            val t = raw.trim()
            val plus = t.startsWith("+")
            val digits = t.filter(Char::isDigit)
            if (digits.isEmpty()) return ""
            // Indian 10-digit mobile numbers (with optional 0 or 91 prefix).
            val ten = when {
                digits.length == 10 && digits[0] in '6'..'9' -> digits
                digits.length == 11 && digits.startsWith("0") && digits[1] in '6'..'9' -> digits.substring(1)
                digits.length == 12 && digits.startsWith("91") && digits[2] in '6'..'9' -> digits.substring(2)
                else -> null
            }
            if (ten != null && (!plus || digits.startsWith("91"))) {
                return "+91$ten"
            }
            return if (plus) "+$digits" else digits
        }
    }
}
