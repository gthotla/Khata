package com.example.khata.ui.pay

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khata.data.AccountDao
import com.example.khata.data.AccountEntity
import com.example.khata.data.ContactDao
import com.example.khata.data.ContactEntity
import com.example.khata.data.ContactsReader
import com.example.khata.data.DEFAULT_ACCOUNTS
import com.example.khata.data.EntryDao
import com.example.khata.data.EntryEntity
import com.example.khata.data.EntryType
import com.example.khata.domain.UpiApp
import com.example.khata.domain.formatPaise
import com.example.khata.domain.formatPaiseForInput
import com.example.khata.domain.installedUpiApps
import com.example.khata.domain.mobileVpa
import com.example.khata.domain.parseRupeesToPaise
import com.example.khata.domain.parseUpiId
import com.example.khata.domain.resolveBestUpiIntent
import com.example.khata.domain.sanitizeAmountInput
import com.example.khata.domain.suggestedMobileVpas
import com.example.khata.domain.upiPayIntent
import com.example.khata.ui.components.AccountIcon
import com.example.khata.ui.components.InitialAvatar
import com.example.khata.ui.components.KineticCard
import com.example.khata.ui.components.StatusPill
import com.example.khata.widget.refreshKhataWidgets
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class PayViewModel @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val contacts: ContactDao,
    private val entries: EntryDao,
    private val accountsDao: AccountDao,
    private val reader: ContactsReader,
) : ViewModel() {
    private val _accounts = MutableStateFlow<List<AccountEntity>>(emptyList())
    val accounts = _accounts.asStateFlow()

    init {
        viewModelScope.launch {
            if (accountsDao.count() == 0) accountsDao.insertAll(DEFAULT_ACCOUNTS)
            accountsDao.observeAll().collect { _accounts.value = it }
        }
    }

    suspend fun currentContact(phone: String): ContactEntity? = contacts.getByPhone(phone)

    suspend fun findContactUpiIds(phone: String): List<String> = reader.findUpiIdsForPhone(phone)

    fun saveUpiId(phone: String, id: String) = viewModelScope.launch {
        contacts.setUpiId(phone, id)
    }

    /** Records the payment as a GAVE entry (balance moves back toward zero). */
    suspend fun recordPayment(phone: String, name: String, amountPaise: Long, accountName: String): Boolean {
        if (amountPaise <= 0) return false
        val c = contacts.getByPhone(phone) ?: ContactEntity(
            phoneNorm = phone,
            name = name,
            phoneDisplay = phone,
            lastActivityAt = System.currentTimeMillis(),
        ).also { contacts.upsert(it) }
        entries.insert(
            EntryEntity(
                type = EntryType.GAVE,
                amountPaise = amountPaise,
                contactPhoneNorm = phone,
                contactNameSnap = c.name,
                contactPhoneSnap = c.phoneDisplay,
                category = "Settlement",
                note = "UPI payment",
                accountName = accountName.ifBlank { "Union Bank" },
            )
        )
        contacts.touch(phone, System.currentTimeMillis())
        refreshKhataWidgets(ctx)
        return true
    }
}

private fun drawableToImageBitmap(drawable: Drawable?): ImageBitmap? {
    if (drawable == null) return null
    return try {
        val w = drawable.intrinsicWidth.coerceIn(48, 128)
        val h = drawable.intrinsicHeight.coerceIn(48, 128)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        bmp.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

/**
 * Zomato-style UPI Payment Sheet:
 * 1. Automatically scans device for all installed UPI apps (with real app icons)
 *    and checks the contact's saved / Android Contact UPI IDs + mobile VPA.
 * 2. Tapping any UPI app injects the payee UPI ID, name, and amount directly
 *    into that app (or falls back to opening the app with phone/UPI copied so the
 *    user can match the contact in Pay by Contacts), then confirms on return.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaySheet(
    phone: String,
    name: String,
    owedPaise: Long,
    onClose: () -> Unit,
    vm: PayViewModel = hiltViewModel(),
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var contact by remember { mutableStateOf<ContactEntity?>(null) }
    var amountText by remember { mutableStateOf(formatPaiseForInput(owedPaise)) }
    var overrideUpi by remember { mutableStateOf<String?>(null) }
    var contactBookVpas by remember { mutableStateOf<List<String>>(emptyList()) }
    var upiInput by remember { mutableStateOf("") }
    var editingUpi by remember { mutableStateOf(false) }
    var selectedPkg by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf<Long?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val apps = remember { installedUpiApps(ctx) }
    val accounts by vm.accounts.collectAsState()
    var accountName by remember { mutableStateOf("Union Bank") }

    LaunchedEffect(accounts) {
        val bankFirst = accounts.firstOrNull { it.type != "CASH" } ?: accounts.firstOrNull()
        if (bankFirst != null && accounts.none { it.name == accountName }) {
            accountName = bankFirst.name
        }
    }

    LaunchedEffect(phone) {
        val c = vm.currentContact(phone)
        contact = c
        val saved = c?.upiId?.takeIf { it.isNotBlank() }
        val discovered = vm.findContactUpiIds(phone)
        contactBookVpas = discovered
        overrideUpi = saved ?: discovered.firstOrNull()
        if (selectedPkg == null) selectedPkg = apps.firstOrNull()?.packageName
    }

    val paise = parseRupeesToPaise(amountText)
    val defaultMobileVpa = remember(phone) { mobileVpa(phone) }
    val suggestedVpas = remember(phone, contactBookVpas) {
        (contactBookVpas + suggestedMobileVpas(phone)).distinct()
    }
    val payee = overrideUpi ?: defaultMobileVpa
    val cleanTenDigits = remember(phone) { phone.filter(Char::isDigit).takeLast(10) }

    val returnLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (paise > 0) confirm = paise
    }

    fun copyToClipboard(label: String, text: String) {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun launchManualPayByContact(app: UpiApp) {
        val copyValue = cleanTenDigits.ifBlank { payee.orEmpty() }
        copyToClipboard("Pay $name", copyValue)
        val launch = ctx.packageManager.getLaunchIntentForPackage(app.packageName)
        if (launch != null) {
            try {
                returnLauncher.launch(launch)
                Toast.makeText(
                    ctx,
                    "Copied $copyValue for $name — paste to match contact in ${app.label}",
                    Toast.LENGTH_LONG
                ).show()
                return
            } catch (_: Exception) {
                // Fall through to error message.
            }
        }
        error = "Copied $copyValue — open ${app.label} to pay ${formatPaise(paise)}, then confirm."
        confirm = paise
    }

    fun payWithApp(app: UpiApp) {
        if (paise <= 0L) {
            error = "Enter an amount greater than zero."
            return
        }
        val vpa = payee
        if (vpa == null) {
            editingUpi = true
            error = "Enter or pick $name's UPI ID first."
            return
        }
        // Copy phone/UPI silently so fallback search in the target app is instant if needed.
        copyToClipboard("UPI details", vpa)

        val directIntent = resolveBestUpiIntent(ctx, app.packageName, vpa, name, paise)
        if (directIntent != null) {
            try {
                returnLauncher.launch(directIntent)
                return
            } catch (_: ActivityNotFoundException) {
                // Fall through to launch app for Pay by Contact.
            }
        }
        launchManualPayByContact(app)
    }

    fun openSystemUpiChooser() {
        if (paise <= 0L) {
            error = "Enter an amount greater than zero."
            return
        }
        val vpa = payee ?: run {
            editingUpi = true
            error = "Enter or pick $name's UPI ID first."
            return
        }
        try {
            val chooser = Intent.createChooser(
                upiPayIntent(null, vpa, name, paise),
                "Pay ${formatPaise(paise)} to $name"
            )
            returnLauncher.launch(chooser)
        } catch (_: ActivityNotFoundException) {
            error = "No UPI chooser available on this device."
        }
    }

    ModalBottomSheet(
        onDismissRequest = onClose,
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = null
    ) {
        Column(
            Modifier
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    InitialAvatar(name, photoUri = contact?.photoUri, size = 44.dp)
                    Column {
                        Text("Pay $name", style = MaterialTheme.typography.titleLarge)
                        Text(
                            contact?.phoneDisplay ?: phone,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(onClick = onClose, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", modifier = Modifier.padding(8.dp).size(18.dp))
                }
            }

            // Amount & Payee UPI Card
            KineticCard(cornerRadius = 20.dp, elevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = sanitizeAmountInput(it); error = null },
                        label = { Text("Amount (₹ • you owe ${formatPaise(owedPaise)})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedBorderColor = Color.Transparent,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (contactBookVpas.isNotEmpty() && payee in contactBookVpas) "FOUND IN CONTACTS"
                                else if (!contact?.upiId.isNullOrBlank() && payee == contact?.upiId) "SAVED UPI ID"
                                else "MOBILE PAY / UPI ID",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                payee ?: "No UPI ID set",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(onClick = { upiInput = payee.orEmpty(); editingUpi = !editingUpi }) {
                            Icon(
                                if (editingUpi) Icons.Filled.Close else Icons.Filled.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (editingUpi) "Done" else "Search / Edit")
                        }
                    }

                    if (editingUpi) {
                        OutlinedTextField(
                            value = upiInput,
                            onValueChange = { upiInput = it; error = null },
                            label = { Text("Search or paste UPI ID / upi:// link") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        if (suggestedVpas.isNotEmpty()) {
                            Text(
                                "TAP TO TRY CONTACT HANDLE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                suggestedVpas.forEach { suggestion ->
                                    FilterChip(
                                        selected = payee == suggestion,
                                        onClick = {
                                            overrideUpi = suggestion
                                            upiInput = suggestion
                                            vm.saveUpiId(phone, suggestion)
                                            error = null
                                        },
                                        shape = CircleShape,
                                        label = { Text(suggestion) }
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = {
                                val parsed = parseUpiId(upiInput)
                                if (parsed == null) {
                                    error = "Enter a valid UPI ID like name@bank or paste a upi:// link."
                                } else {
                                    vm.saveUpiId(phone, parsed)
                                    overrideUpi = parsed
                                    editingUpi = false
                                    error = null
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Use this UPI ID") }
                    }
                }
            }

            // Zomato-style Installed UPI Apps list with real app icons
            val bankAccounts = remember(accounts) { accounts.filter { it.type != "CASH" }.ifEmpty { accounts } }
            if (bankAccounts.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("FROM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    bankAccounts.forEach { acc ->
                        FilterChip(
                            selected = accountName == acc.name,
                            onClick = { accountName = acc.name },
                            shape = CircleShape,
                            leadingIcon = {
                                AccountIcon(
                                    accountName = acc.name,
                                    accountType = acc.type,
                                    size = 18.dp
                                )
                            },
                            label = { Text(acc.name) }
                        )
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "PAY USING UPI APPS (${apps.size} FOUND)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (cleanTenDigits.isNotBlank()) {
                    TextButton(
                        onClick = {
                            copyToClipboard("Phone", cleanTenDigits)
                            Toast.makeText(ctx, "Copied $cleanTenDigits", Toast.LENGTH_SHORT).show()
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy no.", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            if (apps.isEmpty()) {
                KineticCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "No UPI apps detected on this device.",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "Copy the payment details and pay in your banking app, then record it here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                copyToClipboard("UPI payment", "${payee ?: cleanTenDigits} ${formatPaiseForInput(paise)}")
                                confirm = paise
                            },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Copy Details + ${formatPaise(paise)}") }
                    }
                }
            } else {
                KineticCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        apps.forEachIndexed { idx, app ->
                            if (idx > 0) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                            val selected = selectedPkg == app.packageName
                            val appIcon = remember(app.packageName) { drawableToImageBitmap(app.icon) }
                            Surface(
                                onClick = {
                                    selectedPkg = app.packageName
                                    payWithApp(app)
                                },
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                else Color.Transparent,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (appIcon != null) {
                                        Image(
                                            bitmap = appIcon,
                                            contentDescription = app.label,
                                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp))
                                        )
                                    } else {
                                        Box(
                                            Modifier.size(38.dp).clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Filled.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(app.label, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            if (app.handlesIntent) "Direct UPI inject • $name"
                                            else "Open & match contact ($cleanTenDigits)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    } else {
                                        StatusPill(
                                            text = "Pay",
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = { openSystemUpiChooser() },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Other UPI Apps (System Chooser)")
                }

                val primaryApp = apps.firstOrNull { it.packageName == selectedPkg } ?: apps.first()
                Button(
                    onClick = { payWithApp(primaryApp) },
                    shape = CircleShape,
                    contentPadding = PaddingValues(vertical = 15.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Pay ${formatPaise(paise)} via ${primaryApp.label}",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    confirm?.let { amt ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("Did it go through?") },
            text = { Text("Did the payment of ${formatPaise(amt)} to $name go through?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            vm.recordPayment(phone, name, amt, accountName)
                            confirm = null
                            onClose()
                        }
                    }
                ) { Text("Yes, record it") }
            },
            dismissButton = {
                TextButton(onClick = { confirm = null }) { Text("No") }
            }
        )
    }
}
