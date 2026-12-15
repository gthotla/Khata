package com.example.khata.ui.home

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.khata.data.ContactsReader
import com.example.khata.data.EntryEntity
import com.example.khata.data.EntryType
import com.example.khata.domain.formatPaise
import com.example.khata.domain.formatPaiseForInput
import com.example.khata.domain.parseRupeesToPaise
import com.example.khata.domain.sanitizeAmountInput
import com.example.khata.domain.sendPaymentReminder
import com.example.khata.ui.add.AddEntrySheet
import com.example.khata.ui.components.AccountIcon
import com.example.khata.ui.components.EntryRowCard
import com.example.khata.ui.components.InitialAvatar
import com.example.khata.ui.components.KhataBrandMark
import com.example.khata.ui.components.KineticCard
import com.example.khata.ui.components.ManualContactDialog
import com.example.khata.ui.components.SegmentedTabBar
import com.example.khata.ui.components.StatusPill
import com.example.khata.ui.pay.PaySheet
import kotlin.math.abs

private fun activeAgo(lastActive: Long): String {
    if (lastActive <= 0) return "New"
    val days = (System.currentTimeMillis() - lastActive) / 86_400_000L
    return if (days < 1) "Active today" else "Active ${days}d ago"
}

/**
 * M4 Home (stitch ledgerflow_home): brand header, spend hero + delta,
 * Peer Ledger Balance tiles, Accounts & Cash balances, Active Debts carousel,
 * segmented Recent Activity tabs.
 */
@Composable
fun HomeScreen(
    onOpenLedger: (String) -> Unit,
    onOpenHistory: () -> Unit = {},
    onOpenContacts: () -> Unit = {},
    vm: HomeViewModel = hiltViewModel(),
) {
    val month by vm.month.collectAsState()
    val lastMonth by vm.lastMonth.collectAsState()
    val gave by vm.gave.collectAsState()
    val got by vm.got.collectAsState()
    val gaveCount by vm.gaveCount.collectAsState()
    val gotCount by vm.gotCount.collectAsState()
    val recent by vm.recent.collectAsState()
    val debts by vm.debts.collectAsState()
    val accounts by vm.accounts.collectAsState()
    val budget by vm.budget.collectAsState()
    val hasContacts by vm.hasContacts.collectAsState()

    var tab by remember { mutableIntStateOf(0) } // 0 all, 1 expenses, 2 peer
    var editEntry by remember { mutableStateOf<EntryEntity?>(null) }
    var payTarget by remember { mutableStateOf<DebtRow?>(null) }
    var editingAccount by remember { mutableStateOf<AccountBalanceRow?>(null) }
    var addManualOpen by remember { mutableStateOf(false) }
    val ctx = LocalContext.current

    fun performSync() {
        vm.sync { count ->
            val msg = if (count > 0) "Synced $count contacts" else "No phone contacts found"
            Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) performSync()
        else Toast.makeText(ctx, "Contacts permission denied. You can add people manually.", Toast.LENGTH_SHORT).show()
    }

    fun requestOrSyncContacts() {
        if (ContactsReader.hasPermission(ctx)) performSync()
        else permLauncher.launch(Manifest.permission.READ_CONTACTS)
    }

    LaunchedEffect(Unit) { vm.start() }

    val pct = remember(lastMonth, month) {
        if (lastMonth <= 0) null
        else ((month - lastMonth) * 100.0 / lastMonth).toInt()
    }
    val used = remember(month, budget) {
        if (budget <= 0) 0f else (month.toFloat() / budget).coerceIn(0f, 1f)
    }
    val overBudget = budget > 0 && month > budget
    val shown = remember(recent, tab) {
        recent.filter {
            when (tab) {
                1 -> it.type == EntryType.EXPENSE
                2 -> it.type != EntryType.EXPENSE
                else -> true
            }
        }.take(6)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Header
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KhataBrandMark(size = 36.dp)
                    Column {
                        Text("Khata", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "HOME",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    onClick = onOpenContacts
                ) {
                    Box(Modifier.padding(9.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.NotificationsNone,
                            contentDescription = "Pending balances",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Spend Hero Card
        item {
            KineticCard(cornerRadius = 24.dp, elevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "MONTHLY SPEND",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        pct?.let {
                            val down = it <= 0
                            StatusPill(
                                text = (if (down) "↓ ${-it}%" else "↑ ${it}%") + " vs last mo",
                                containerColor = if (down) MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.errorContainer,
                                contentColor = if (down) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            formatPaise(month),
                            fontSize = 34.sp,
                            style = MaterialTheme.typography.displaySmall,
                        )
                        Text(
                            "/ ${formatPaise(budget)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                    LinearProgressIndicator(
                        progress = { used },
                        color = if (overBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier.fillMaxWidth().height(9.dp)
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        val rawPct = if (budget > 0) ((month * 100) / budget).toInt() else 0
                        Text(
                            "$rawPct% of monthly limit",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (overBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            if (overBudget) "Over by ${formatPaise(month - budget)}"
                            else "${formatPaise(budget - month)} left",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (overBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Peer Ledger Balance Tiles
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Peer Ledger Balance", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = onOpenContacts) {
                    Icon(Icons.Filled.Handshake, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Settle up")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                KineticCard(onClick = onOpenContacts, cornerRadius = 20.dp, modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "YOU WILL GET",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Box(
                                Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.ArrowDownward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            formatPaise(gave),
                            color = MaterialTheme.colorScheme.secondary,
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Text(
                            "from $gaveCount ${if (gaveCount == 1) "contact" else "contacts"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                KineticCard(onClick = onOpenContacts, cornerRadius = 20.dp, modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "YOU OWE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Box(
                                Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.errorContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.ArrowUpward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            formatPaise(got),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Text(
                            "to $gotCount ${if (gotCount == 1) "contact" else "contacts"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Accounts & Cash Tracking Strip
        if (accounts.isNotEmpty()) {
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Accounts & Cash", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Tap to edit",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(accounts, key = { it.entity.id }) { acc ->
                        KineticCard(
                            onClick = { editingAccount = acc },
                            cornerRadius = 18.dp,
                            modifier = Modifier.width(176.dp)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AccountIcon(
                                        accountName = acc.entity.name,
                                        accountType = acc.entity.type,
                                        size = 32.dp
                                    )
                                    Text(
                                        acc.entity.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    formatPaise(acc.balancePaise),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (acc.balancePaise < 0) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Out ${formatPaise(acc.outflowPaise)} • In ${formatPaise(acc.inflowPaise)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!hasContacts && recent.isEmpty()) {
            item {
                KineticCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Track money by person, not spreadsheet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Allow contacts access to pick friends quickly, or add someone manually. Nothing leaves your phone.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { requestOrSyncContacts() }, shape = CircleShape) {
                                Text("Allow contacts")
                            }
                            OutlinedButton(onClick = { addManualOpen = true }, shape = CircleShape) {
                                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add manually")
                            }
                        }
                    }
                }
            }
        }

        // Active Debts Carousel
        if (debts.isNotEmpty()) {
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Active Debts", style = MaterialTheme.typography.titleLarge)
                        StatusPill(
                            text = "${debts.size} open",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                    TextButton(onClick = onOpenContacts) { Text("All balances") }
                }
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(debts.take(6), key = { it.phone }) { d ->
                        val owesYou = d.net > 0
                        KineticCard(
                            onClick = { onOpenLedger(d.phone) },
                            cornerRadius = 20.dp,
                            modifier = Modifier.width(236.dp)
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    InitialAvatar(d.name, photoUri = d.photoUri)
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            d.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            activeAgo(d.lastActive),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Column {
                                        Text(
                                            if (owesYou) "OWES YOU" else "YOU OWE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (owesYou) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                                        )
                                        Text(
                                            formatPaise(abs(d.net)),
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = if (owesYou) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                                        )
                                    }
                                    if (owesYou) {
                                        Surface(
                                            onClick = {
                                                sendPaymentReminder(
                                                    ctx,
                                                    d.phone,
                                                    "Hi ${d.name}, a friendly reminder: ${formatPaise(d.net)} is pending on our ledger."
                                                )
                                            },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.secondary
                                        ) {
                                            Row(
                                                Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Text("Remind", style = MaterialTheme.typography.labelLarge)
                                            }
                                        }
                                    } else {
                                        Button(
                                            onClick = { payTarget = d },
                                            shape = CircleShape,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                        ) {
                                            Text("Pay", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Activity with Segmented Pill Switcher
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recent Activity", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = onOpenHistory) { Text("View all") }
            }
            Spacer(Modifier.height(6.dp))
            SegmentedTabBar(
                options = listOf("All", "Expenses", "Peer Ledger"),
                selectedIndex = tab,
                onSelect = { tab = it }
            )
        }
        if (shown.isEmpty()) {
            item {
                Text(
                    "No entries yet — tap + to add an expense or split.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(shown, key = { it.id }) { e ->
            EntryRowCard(
                entry = e,
                onClick = {
                    if (e.contactPhoneNorm != null) onOpenLedger(e.contactPhoneNorm)
                    else editEntry = e
                }
            )
        }
    }

    editEntry?.let { e ->
        AddEntrySheet(editEntry = e, onClose = { editEntry = null })
    }
    payTarget?.let { d ->
        PaySheet(phone = d.phone, name = d.name, owedPaise = -d.net, onClose = { payTarget = null })
    }
    editingAccount?.let { row ->
        var draftName by remember(row) { mutableStateOf(row.entity.name) }
        var draftOpening by remember(row) { mutableStateOf(formatPaiseForInput(row.entity.openingBalancePaise)) }
        AlertDialog(
            onDismissRequest = { editingAccount = null },
            title = { Text("Edit ${row.entity.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        label = { Text("Account name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = draftOpening,
                        onValueChange = { draftOpening = sanitizeAmountInput(it) },
                        label = { Text("Opening balance (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.updateAccount(row.entity, draftName, parseRupeesToPaise(draftOpening))
                        editingAccount = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingAccount = null }) { Text("Cancel") }
            }
        )
    }
    if (addManualOpen) {
        ManualContactDialog(
            onDismiss = { addManualOpen = false },
            onSave = { name, norm, display, upi ->
                vm.addManualContact(name, norm, display, upi)
                addManualOpen = false
                Toast.makeText(ctx, "Added $name", Toast.LENGTH_SHORT).show()
            }
        )
    }
}
