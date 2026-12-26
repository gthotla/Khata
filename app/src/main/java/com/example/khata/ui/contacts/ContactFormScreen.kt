package com.example.khata.ui.contacts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.example.khata.R
import com.example.khata.data.ContactDao
import com.example.khata.data.ContactEntity
import com.example.khata.data.ContactsReader
import com.example.khata.domain.parseUpiId
import com.example.khata.ui.components.HeroPage
import com.example.khata.ui.components.KhataAvatar
import com.example.khata.ui.components.KhataField
import com.example.khata.ui.components.MainButton
import com.example.khata.ui.components.PreviewCard
import com.example.khata.ui.components.RoundIconButton
import com.example.khata.ui.components.TextLink
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.KhataType
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
class ContactFormViewModel @Inject constructor(
    private val contacts: ContactDao,
) : ViewModel() {
    suspend fun getByPhone(phoneNorm: String): ContactEntity? = contacts.getByPhone(phoneNorm)

    suspend fun save(contact: ContactEntity) {
        contacts.upsert(contact)
    }
}

@Composable
fun ContactFormScreen(
    editPhone: String? = null,
    initialPhone: String? = null,
    selectOnCreate: Boolean = false,
    onBack: () -> Unit,
    onOpenExisting: (String) -> Unit,
    onSaved: (phoneNorm: String, name: String) -> Unit,
    vm: ContactFormViewModel = hiltViewModel(),
) {
    val isEdit = !editPhone.isNullOrBlank()
    val scope = rememberCoroutineScope()
    val c = Khata.colors

    var existing by remember { mutableStateOf<ContactEntity?>(null) }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf(initialPhone.orEmpty()) }
    var upi by remember { mutableStateOf("") }

    var nameErr by remember { mutableStateOf<String?>(null) }
    var phoneErr by remember { mutableStateOf<String?>(null) }
    var duplicateContact by remember { mutableStateOf<ContactEntity?>(null) }
    var upiErr by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(editPhone) {
        if (editPhone != null) {
            val loaded = vm.getByPhone(editPhone)
            existing = loaded
            if (loaded != null) {
                name = loaded.name
                phone = loaded.phoneDisplay
                upi = loaded.upiId.orEmpty()
            }
        }
    }

    HeroPage(
        sheetGap = 22.dp,
        hero = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isEdit) "Edit contact" else "New contact",
                    style = KhataType.title40,
                    color = c.onHero,
                )
                RoundIconButton(
                    iconRes = R.drawable.ic_k_x,
                    contentDescription = "Close",
                    onClick = onBack,
                    onHero = true,
                )
            }

            PreviewCard(
                title = name.trim().ifBlank { "New contact" },
                subtitle = phone.trim().ifBlank { "Phone number" },
                leading = {
                    KhataAvatar(
                        name = name.trim().ifBlank { "?" },
                        size = 48.dp,
                        onHero = true,
                    )
                },
            )
        },
        sheet = {
            KhataField(
                label = "Name",
                value = name,
                onValueChange = {
                    name = it
                    nameErr = null
                },
                placeholder = "Rahul Sharma",
                error = nameErr,
            )

            KhataField(
                label = "Phone number",
                value = phone,
                onValueChange = {
                    phone = it
                    phoneErr = null
                    duplicateContact = null
                },
                placeholder = "+91 98765 43210",
                readOnly = isEdit,
                error = phoneErr,
                helperText = if (isEdit) "The number ties this ledger together, so it stays fixed" else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            )

            if (duplicateContact != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "You already have this number as ${duplicateContact!!.name}.",
                        style = KhataType.label14,
                        color = c.debit,
                        modifier = Modifier.weight(1f),
                    )
                    TextLink(
                        label = "Open",
                        onClick = { onOpenExisting(duplicateContact!!.phoneNorm) },
                    )
                }
            }

            KhataField(
                label = "UPI ID, optional",
                value = upi,
                onValueChange = {
                    upi = it
                    upiErr = null
                },
                placeholder = "name@bank",
                error = upiErr,
            )

            MainButton(
                label = when {
                    isEdit -> "Save changes"
                    selectOnCreate -> "Add and select"
                    else -> "Add contact"
                },
                onClick = {
                    val cleanName = name.trim()
                    if (cleanName.isEmpty()) {
                        nameErr = "Enter a name."
                        return@MainButton
                    }
                    val cleanUpi = upi.trim()
                    val parsedUpi = if (cleanUpi.isEmpty()) null else parseUpiId(cleanUpi)
                    if (cleanUpi.isNotEmpty() && parsedUpi == null) {
                        upiErr = "This doesn't look like a UPI ID. Example: name@bank"
                        return@MainButton
                    }

                    if (isEdit) {
                        val base = existing ?: return@MainButton
                        scope.launch {
                            vm.save(base.copy(name = cleanName, upiId = parsedUpi))
                            onSaved(base.phoneNorm, cleanName)
                        }
                        return@MainButton
                    }

                    val digits = phone.filter(Char::isDigit)
                    if (digits.length < 7) {
                        phoneErr = "Enter a phone number with at least 7 digits."
                        return@MainButton
                    }
                    val norm = ContactsReader.normalizePhone(phone)
                    scope.launch {
                        val dup = vm.getByPhone(norm)
                        if (dup != null) {
                            duplicateContact = dup
                            return@launch
                        }
                        vm.save(
                            ContactEntity(
                                phoneNorm = norm,
                                name = cleanName,
                                phoneDisplay = phone.trim(),
                                upiId = parsedUpi,
                                lastActivityAt = System.currentTimeMillis(),
                            )
                        )
                        onSaved(norm, cleanName)
                    }
                },
            )
        },
    )
}
