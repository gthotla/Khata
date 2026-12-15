package com.example.khata.ui.settings

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.khata.data.AccountEntity
import com.example.khata.data.CategoryEntity
import com.example.khata.data.EntryType
import com.example.khata.domain.formatPaise
import com.example.khata.domain.formatPaiseForInput
import com.example.khata.domain.parseRupeesToPaise
import com.example.khata.domain.sanitizeAmountInput
import com.example.khata.domain.shareCsvFile
import com.example.khata.ui.components.AccountIcon
import com.example.khata.ui.components.KhataBrandMark
import com.example.khata.ui.components.KineticCard
import com.example.khata.widget.BalancesWidgetProvider
import com.example.khata.widget.TopOwedWidgetProvider
import kotlinx.coroutines.launch

@Composable
private fun SettingsIconBadge(icon: ImageVector, tint: Color, bg: Color) {
    Box(
        Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

/** M6 settings: contacts hub, budgets, custom categories, CSV/DB backup + restore, biometric lock, reminders, recurring, theme. */
@Composable
fun SettingsScreen(
    onOpenContacts: () -> Unit = {},
    vm: SettingsViewModel = hiltViewModel(),
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val theme by vm.theme.collectAsState()
    val lock by vm.lock.collectAsState()
    val reminder by vm.reminder.collectAsState()
    val budget by vm.budget.collectAsState()
    val cats by vm.cats.collectAsState()
    val rules by vm.rules.collectAsState()
    val contacts by vm.contactsList.collectAsState()
    val accounts by vm.accountsList.collectAsState()

    var budgetDraft by remember { mutableStateOf<String?>(null) }
    var accountsOpen by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var addAccountOpen by remember { mutableStateOf(false) }
    var catBudgetsOpen by remember { mutableStateOf(false) }
    var editingCat by remember { mutableStateOf<CategoryEntity?>(null) }
    var addCatOpen by remember { mutableStateOf(false) }
    var recurringOpen by remember { mutableStateOf(false) }
    var restartNeeded by remember { mutableStateOf(false) }
    var restoreFailed by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) vm.setReminder(true) }
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            if (vm.restoreFrom(uri)) {
                restoreFailed = false
                restartNeeded = true
            } else {
                restoreFailed = true
            }
        }
    }
    val biometricOk = remember {
        BiometricManager.from(ctx).canAuthenticate(BIOMETRIC_STRONG or BIOMETRIC_WEAK) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }
    val notifGranted = remember {
        Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
            ctx, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KhataBrandMark(size = 32.dp)
                Column {
                    Text("Settings", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "PREFERENCES & VAULT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                "PEOPLE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
        item {
            KineticCard(onClick = onOpenContacts, modifier = Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(
                        Icons.Filled.Contacts,
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.primaryContainer
                    )
                    Column(Modifier.weight(1f)) {
                        Text("Contacts & Balances", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Import, manual add, balances, remind & call",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
        item {
            Text("DATA", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            KineticCard(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(
                        Icons.Filled.AccountBalanceWallet,
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.primaryContainer
                    )
                    Column(Modifier.weight(1f)) {
                        Text("Monthly budget", style = MaterialTheme.typography.titleMedium)
                        Text(formatPaise(budget), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { budgetDraft = formatPaiseForInput(budget) }) {
                        Text("Edit")
                    }
                }
            }
        }
        item {
            KineticCard(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(
                        Icons.Filled.FileDownload,
                        MaterialTheme.colorScheme.secondary,
                        MaterialTheme.colorScheme.secondaryContainer
                    )
                    Column(Modifier.weight(1f)) {
                        Text("Export full history (CSV)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Shares a .csv file of all entries",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = {
                            scope.launch {
                                val csv = vm.exportAllCsv()
                                shareCsvFile(ctx, "khata-full-history.csv", csv)
                            }
                        }
                    ) { Text("Export") }
                }
            }
        }
        item {
            KineticCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        SettingsIconBadge(
                            Icons.Filled.Backup,
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primaryContainer
                        )
                        Column(Modifier.weight(1f)) {
                            Text("Backup and restore", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Save your database offline or restore a Khata backup.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val uri = vm.backupUri()
                                    if (uri != null) {
                                        ctx.startActivity(
                                            Intent.createChooser(
                                                Intent(Intent.ACTION_SEND).setType("application/octet-stream")
                                                    .putExtra(Intent.EXTRA_STREAM, uri)
                                                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                                                "Share backup"
                                            )
                                        )
                                    } else {
                                        Toast.makeText(ctx, "Backup failed.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) { Text("Back up now") }
                        OutlinedButton(
                            onClick = { restoreLauncher.launch(arrayOf("*/*")) },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) { Text("Restore") }
                    }
                    if (restoreFailed) {
                        Text(
                            "Restore failed — pick a valid Khata backup (.db) file.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
        item {
            Text("SECURITY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            KineticCard(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(
                        Icons.Filled.Lock,
                        MaterialTheme.colorScheme.tertiary,
                        MaterialTheme.colorScheme.tertiaryContainer
                    )
                    Column(Modifier.weight(1f)) {
                        Text("App lock with biometrics", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (biometricOk) "Requires fingerprint or face unlock"
                            else "No biometrics enrolled on this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = lock && biometricOk,
                        enabled = biometricOk,
                        onCheckedChange = { vm.setLock(it) }
                    )
                }
            }
        }
        item {
            Text("PLANNING", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            KineticCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        SettingsIconBadge(
                            Icons.Filled.AccountBalance,
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primaryContainer
                        )
                        Column(Modifier.weight(1f)) {
                            Text("Accounts & wallets", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${accounts.size} accounts (bank & cash)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { accountsOpen = !accountsOpen }) {
                            Text(if (accountsOpen) "Hide" else "Manage")
                        }
                    }
                    if (accountsOpen) {
                        accounts.forEach { acc ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AccountIcon(accountName = acc.name, accountType = acc.type, size = 32.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(acc.name, fontWeight = FontWeight.Medium)
                                    Text(
                                        "${acc.type} • Opening ${formatPaise(acc.openingBalancePaise)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = { editingAccount = acc }) { Text("Edit") }
                                if (accounts.size > 1) {
                                    IconButton(onClick = { vm.deleteAccount(acc.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete ${acc.name}")
                                    }
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { addAccountOpen = true },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("+ Add Account / Wallet") }
                    }
                }
            }
        }
        item {
            KineticCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        SettingsIconBadge(
                            Icons.Filled.Category,
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primaryContainer
                        )
                        Column(Modifier.weight(1f)) {
                            Text("Categories and budgets", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${cats.size} categories configured",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { catBudgetsOpen = !catBudgetsOpen }) {
                            Text(if (catBudgetsOpen) "Hide" else "Manage")
                        }
                    }
                    if (catBudgetsOpen) {
                        cats.forEach { c ->
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${c.icon} ${c.name}".trim(), fontWeight = FontWeight.Medium)
                                    Text(
                                        c.budgetPaise?.let { "${formatPaise(it)} / mo" } ?: "No monthly budget",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = { editingCat = c }) { Text("Budget") }
                                if (c.name != "General") {
                                    IconButton(onClick = { vm.deleteCategory(c.name) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete ${c.name}")
                                    }
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { addCatOpen = true },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("+ Add Category") }
                    }
                }
            }
        }
        item {
            KineticCard(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(
                        Icons.Filled.NotificationsActive,
                        MaterialTheme.colorScheme.secondary,
                        MaterialTheme.colorScheme.secondaryContainer
                    )
                    Column(Modifier.weight(1f)) {
                        Text("Daily reminder", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Notifies pending peer balances daily.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = reminder,
                        onCheckedChange = { on ->
                            if (on && !notifGranted) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else vm.setReminder(on)
                        }
                    )
                }
            }
        }
        item {
            KineticCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        SettingsIconBadge(
                            Icons.Filled.Repeat,
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primaryContainer
                        )
                        Column(Modifier.weight(1f)) {
                            Text("Recurring entries", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${rules.size} monthly rules",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { recurringOpen = !recurringOpen }) {
                            Text(if (recurringOpen) "Hide" else "Manage")
                        }
                    }
                    if (recurringOpen) {
                        val contactNames = remember(contacts) { contacts.associate { it.phoneNorm to it.name } }
                        rules.forEach { r ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val peerName = r.contactPhoneNorm?.let { contactNames[it] ?: it }
                                Text(
                                    "${r.type} ${formatPaise(r.amountPaise)} • ${r.category}" +
                                        (peerName?.let { " • $it" } ?: "") + " • day ${r.dayOfMonth}",
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                IconButton(onClick = { vm.deleteRule(r.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete rule")
                                }
                            }
                        }
                        if (rules.isNotEmpty()) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val n = vm.postDueRulesNow()
                                        Toast.makeText(
                                            ctx,
                                            if (n > 0) "Posted $n due rule(s)" else "No rules due right now",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Run due rules now") }
                        }

                        var amount by remember { mutableStateOf("") }
                        var day by remember { mutableStateOf("1") }
                        var note by remember { mutableStateOf("") }
                        var rtype by remember { mutableStateOf(EntryType.EXPENSE) }
                        var rCat by remember { mutableStateOf("General") }
                        var rAcc by remember { mutableStateOf(accounts.firstOrNull()?.name ?: "Cash") }
                        var rPhone by remember { mutableStateOf<String?>(null) }
                        var rErr by remember { mutableStateOf<String?>(null) }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(rtype == EntryType.EXPENSE, { rtype = EntryType.EXPENSE; rErr = null }, { Text("Expense") }, shape = CircleShape)
                            FilterChip(rtype == EntryType.GAVE, { rtype = EntryType.GAVE; rErr = null }, { Text("Gave") }, shape = CircleShape)
                            FilterChip(rtype == EntryType.GOT, { rtype = EntryType.GOT; rErr = null }, { Text("Got") }, shape = CircleShape)
                        }
                        Text("Account", style = MaterialTheme.typography.labelSmall)
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            accounts.forEach { acc ->
                                FilterChip(rAcc == acc.name, { rAcc = acc.name }, { Text(acc.name) }, shape = CircleShape)
                            }
                        }
                        Text("Category", style = MaterialTheme.typography.labelSmall)
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            cats.forEach { c ->
                                FilterChip(rCat == c.name, { rCat = c.name }, { Text("${c.icon} ${c.name}".trim()) }, shape = CircleShape)
                            }
                        }
                        if (rtype != EntryType.EXPENSE || contacts.isNotEmpty()) {
                            Text(
                                if (rtype == EntryType.EXPENSE) "Contact (optional)" else "Contact (required)",
                                style = MaterialTheme.typography.labelSmall
                            )
                            if (contacts.isEmpty()) {
                                Text(
                                    "Add a contact first in Contacts & Balances.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            } else {
                                Row(
                                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (rtype == EntryType.EXPENSE) {
                                        FilterChip(rPhone == null, { rPhone = null }, { Text("None") }, shape = CircleShape)
                                    }
                                    contacts.take(12).forEach { c ->
                                        FilterChip(
                                            selected = rPhone == c.phoneNorm,
                                            onClick = { rPhone = c.phoneNorm; rErr = null },
                                            shape = CircleShape,
                                            label = { Text(c.name) }
                                        )
                                    }
                                }
                            }
                        }
                        OutlinedTextField(
                            value = amount,
                            onValueChange = { amount = sanitizeAmountInput(it); rErr = null },
                            label = { Text("Amount (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(14.dp),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text("Note") },
                            shape = RoundedCornerShape(14.dp),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = day,
                            onValueChange = { day = it.filter(Char::isDigit).take(2) },
                            label = { Text("Day of month (1–28)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        rErr?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                        Button(
                            onClick = {
                                val paise = parseRupeesToPaise(amount)
                                when {
                                    paise <= 0L -> rErr = "Enter an amount greater than zero."
                                    (rtype == EntryType.GAVE || rtype == EntryType.GOT) && rPhone == null ->
                                        rErr = "Select a contact for peer recurring rules."
                                    else -> {
                                        vm.addRule(rtype, paise, rCat, rAcc, note, rPhone, day.toIntOrNull() ?: 1)
                                        amount = ""; note = ""; rErr = null
                                    }
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Add monthly rule") }
                    }
                }
            }
        }
        item {
            Text("GENERAL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            KineticCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        SettingsIconBadge(
                            Icons.Filled.Widgets,
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primaryContainer
                        )
                        Column {
                            Text("Home screen widgets", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Pin Balances or Top 2 Amounts You Owe directly to your home screen.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val mgr = AppWidgetManager.getInstance(ctx)
                                if (mgr.isRequestPinAppWidgetSupported) {
                                    mgr.requestPinAppWidget(ComponentName(ctx, BalancesWidgetProvider::class.java), null, null)
                                } else {
                                    Toast.makeText(ctx, "Long-press your home screen → Widgets → Khata Balances", Toast.LENGTH_LONG).show()
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) { Text("Pin Balances") }
                        OutlinedButton(
                            onClick = {
                                val mgr = AppWidgetManager.getInstance(ctx)
                                if (mgr.isRequestPinAppWidgetSupported) {
                                    mgr.requestPinAppWidget(ComponentName(ctx, TopOwedWidgetProvider::class.java), null, null)
                                } else {
                                    Toast.makeText(ctx, "Long-press your home screen → Widgets → Khata Top 2 Owed", Toast.LENGTH_LONG).show()
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) { Text("Pin Top 2 Owed") }
                    }
                }
            }
        }
        item {
            KineticCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        SettingsIconBadge(
                            Icons.Filled.Palette,
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primaryContainer
                        )
                        Text("Appearance", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("system" to "System", "light" to "Light", "dark" to "Dark").forEach { (v, label) ->
                            FilterChip(theme == v, { vm.setTheme(v) }, { Text(label) }, shape = CircleShape)
                        }
                    }
                }
            }
        }
        item {
            KineticCard(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(
                        Icons.Filled.Info,
                        MaterialTheme.colorScheme.onSurfaceVariant,
                        MaterialTheme.colorScheme.surfaceVariant
                    )
                    Column {
                        Text("About Khata", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Track money by person, not spreadsheet. Offline-first, v1.0.2.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    budgetDraft?.let { draft0 ->
        var draft by remember { mutableStateOf(draft0) }
        AlertDialog(
            onDismissRequest = { budgetDraft = null },
            title = { Text("Monthly budget") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = sanitizeAmountInput(it) },
                    label = { Text("Budget (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.setBudget(parseRupeesToPaise(draft))
                        budgetDraft = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { budgetDraft = null }) { Text("Cancel") }
            }
        )
    }

    editingCat?.let { cat ->
        var draft by remember(cat) {
            mutableStateOf(cat.budgetPaise?.let { formatPaiseForInput(it) }.orEmpty())
        }
        AlertDialog(
            onDismissRequest = { editingCat = null },
            title = { Text("${cat.icon} ${cat.name}".trim()) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = sanitizeAmountInput(it) },
                    label = { Text("Monthly budget (₹, blank = none)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val paise = parseRupeesToPaise(draft).takeIf { it > 0 }
                        vm.setCategoryBudget(cat.name, paise)
                        editingCat = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingCat = null }) { Text("Cancel") }
            }
        )
    }

    if (addCatOpen) {
        var catName by remember { mutableStateOf("") }
        var catIcon by remember { mutableStateOf("🏷️") }
        var catBudget by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { addCatOpen = false },
            title = { Text("New category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = catName,
                        onValueChange = { catName = it },
                        label = { Text("Category name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = catIcon,
                        onValueChange = { catIcon = it.take(4) },
                        label = { Text("Emoji icon") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = catBudget,
                        onValueChange = { catBudget = sanitizeAmountInput(it) },
                        label = { Text("Monthly budget ₹ (optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (catName.isNotBlank()) {
                            vm.addCategory(catName, catIcon, parseRupeesToPaise(catBudget))
                            addCatOpen = false
                        }
                    }
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { addCatOpen = false }) { Text("Cancel") }
            }
        )
    }

    editingAccount?.let { acc ->
        var accName by remember(acc) { mutableStateOf(acc.name) }
        var accOpening by remember(acc) { mutableStateOf(formatPaiseForInput(acc.openingBalancePaise)) }
        AlertDialog(
            onDismissRequest = { editingAccount = null },
            title = { Text("Edit account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = accName,
                        onValueChange = { accName = it },
                        label = { Text("Account name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = accOpening,
                        onValueChange = { accOpening = sanitizeAmountInput(it) },
                        label = { Text("Opening balance (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.updateAccount(acc, accName, parseRupeesToPaise(accOpening))
                        editingAccount = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingAccount = null }) { Text("Cancel") }
            }
        )
    }

    if (addAccountOpen) {
        var accName by remember { mutableStateOf("") }
        var accType by remember { mutableStateOf("BANK") }
        var accOpening by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { addAccountOpen = false },
            title = { Text("New account / wallet") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(accType == "BANK", { accType = "BANK" }, { Text("Bank") }, shape = CircleShape)
                        FilterChip(accType == "CASH", { accType = "CASH" }, { Text("Cash") }, shape = CircleShape)
                    }
                    OutlinedTextField(
                        value = accName,
                        onValueChange = { accName = it },
                        label = { Text("Name (e.g. HDFC Bank)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = accOpening,
                        onValueChange = { accOpening = sanitizeAmountInput(it) },
                        label = { Text("Opening balance ₹ (optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (accName.isNotBlank()) {
                            vm.addAccount(accName, accType, parseRupeesToPaise(accOpening))
                            addAccountOpen = false
                        }
                    }
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { addAccountOpen = false }) { Text("Cancel") }
            }
        )
    }

    if (restartNeeded) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Restart required") },
            text = { Text("Backup restored. Restart the app to finish.") },
            confirmButton = {
                TextButton(onClick = { Process.killProcess(Process.myPid()) }) { Text("Restart now") }
            }
        )
    }
}
