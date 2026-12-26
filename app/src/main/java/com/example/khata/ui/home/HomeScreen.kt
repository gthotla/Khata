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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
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
import com.example.khata.ui.components.CleanProgressBar
import com.example.khata.ui.components.EmptyStateCard
import com.example.khata.ui.components.EntryRowItem
import com.example.khata.ui.components.InitialAvatar
import com.example.khata.ui.components.InsetDivider
import com.example.khata.ui.components.KhataBrandMark
import com.example.khata.ui.components.KineticCard
import com.example.khata.ui.components.ManualContactDialog
import com.example.khata.ui.components.SectionHeader
import com.example.khata.ui.components.SegmentedTabBar
import com.example.khata.ui.components.StatusPill
import com.example.khata.ui.pay.PaySheet
import kotlin.math.abs

private fun activeAgo(lastActive: Long): String {
    if (lastActive <= 0) return "New"
    val days = (System.currentTimeMillis() - lastActive) / 86_400_000L
    return if (days < 1) "Today" else "${days}d ago"
}

/**
 * Refined Home screen: minimal brand header with Contacts shortcut, calm spend hero card,
 * unified Balances card, clean Accounts strip, compact Active Debts carousel,
 * and grouped Recent Activity card with FAB bottom clearance.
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
    val netPeer = gave - got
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Minimal Header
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
                    KhataBrandMark(size = 32.dp)
                    Text(
                        "Khata",
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                Surface(
                    onClick = onOpenContacts,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.Group,
                            contentDescription = "Contacts",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            "Contacts",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Clean Monthly Spend Hero Card
        item {
            KineticCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Monthly spend",
                            style = MaterialTheme.typography.labelLarge,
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
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            "of ${formatPaise(budget)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                    CleanProgressBar(
                        progress = used,
                        color = if (overBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        height = 6.dp
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        val rawPct = if (budget > 0) ((month * 100) / budget).toInt() else 0
                        Text(
                            "$rawPct% used",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (overBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            if (overBudget) "Over by ${formatPaise(month - budget)}"
                            else "${formatPaise(budget - month)} remaining",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (overBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Unified Peer Balances Card
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = "Peer balances",
                    badge = if (gave > 0 || got > 0) {
                        "Net " + (if (netPeer >= 0) "+" else "") + formatPaise(netPeer)
                    } else null,
                    actionLabel = "Settle up",
                    onAction = onOpenContacts,
                )
                KineticCard(onClick = onOpenContacts, cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.secondaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Filled.ArrowDownward,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    "You'll get",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                formatPaise(gave),
                                color = MaterialTheme.colorScheme.secondary,
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Text(
                                "$gaveCount ${if (gaveCount == 1) "person" else "people"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        VerticalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f),
                            thickness = 0.75.dp,
                            modifier = Modifier.fillMaxHeight().padding(vertical = 2.dp)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.errorContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Filled.ArrowUpward,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    "You owe",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                formatPaise(got),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Text(
                                "$gotCount ${if (gotCount == 1) "person" else "people"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Clean Accounts Strip
        if (accounts.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = "Accounts")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(accounts, key = { it.entity.id }) { acc ->
                            KineticCard(
                                onClick = { editingAccount = acc },
                                cornerRadius = 16.dp,
                                modifier = Modifier.width(156.dp)
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AccountIcon(
                                            accountName = acc.entity.name,
                                            accountType = acc.entity.type,
                                            size = 26.dp
                                        )
                                        Text(
                                            acc.entity.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        formatPaise(acc.balancePaise),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = if (acc.balancePaise < 0) MaterialTheme.colorScheme.error
                                        else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        if (acc.entity.type.equals("CASH", true)) "Cash wallet" else "Bank account",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!hasContacts && recent.isEmpty()) {
            item {
                KineticCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Track money by person", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Allow contacts access to pick friends quickly, or add someone manually. Everything stays on your phone.",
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
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(
                        title = "Active debts",
                        badge = "${debts.size} open",
                        actionLabel = "All",
                        onAction = onOpenContacts,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(debts.take(6), key = { it.phone }) { d ->
                            val owesYou = d.net > 0
                            KineticCard(
                                onClick = { onOpenLedger(d.phone) },
                                cornerRadius = 18.dp,
                                modifier = Modifier.width(216.dp)
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        InitialAvatar(d.name, photoUri = d.photoUri, size = 38.dp)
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
                                                if (owesYou) "Owes you" else "You owe",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                formatPaise(abs(d.net)),
                                                style = MaterialTheme.typography.titleLarge,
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
                                                    Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(13.dp))
                                                    Text("Remind", style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        } else {
                                            Button(
                                                onClick = { payTarget = d },
                                                shape = CircleShape,
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                                modifier = Modifier.height(30.dp)
                                            ) {
                                                Text("Pay", style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Grouped Recent Activity
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = "Recent activity",
                    actionLabel = "View all",
                    onAction = onOpenHistory,
                )
                SegmentedTabBar(
                    options = listOf("All", "Expenses", "Peer"),
                    selectedIndex = tab,
                    onSelect = { tab = it }
                )
                if (shown.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        title = "No entries yet",
                        subtitle = "Tap + to log an expense or record a peer split.",
                    )
                } else {
                    KineticCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                        shown.forEachIndexed { idx, e ->
                            if (idx > 0) InsetDivider(startPadding = 66.dp)
                            EntryRowItem(
                                entry = e,
                                onClick = {
                                    if (e.contactPhoneNorm != null) onOpenLedger(e.contactPhoneNorm)
                                    else editEntry = e
                                }
                            )
                        }
                    }
                }
            }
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
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = draftOpening,
                        onValueChange = { draftOpening = sanitizeAmountInput(it) },
                        label = { Text("Opening balance (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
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
