package com.example.khata.ui.contacts

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khata.data.ContactBalance
import com.example.khata.data.ContactDao
import com.example.khata.data.ContactEntity
import com.example.khata.data.ContactsReader
import com.example.khata.data.EntryDao
import com.example.khata.domain.dialPhoneSafe
import com.example.khata.domain.formatPaise
import com.example.khata.domain.sendPaymentReminder
import com.example.khata.ui.components.EmptyStateCard
import com.example.khata.ui.components.InitialAvatar
import com.example.khata.ui.components.KineticCard
import com.example.khata.ui.components.ManualContactDialog
import com.example.khata.ui.components.SegmentedTabBar
import com.example.khata.ui.components.SoftSearchField
import com.example.khata.ui.components.StatusPill
import com.example.khata.ui.pay.PaySheet
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.math.abs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class ContactsViewModel @Inject constructor(
    private val contacts: ContactDao,
    private val entries: EntryDao,
    private val reader: ContactsReader,
) : ViewModel() {
    private val _all = MutableStateFlow<List<ContactEntity>>(emptyList())
    private val _balances = MutableStateFlow<Map<String, Long>>(emptyMap())
    val all = _all.asStateFlow()
    val balances = _balances.asStateFlow()

    suspend fun refresh() {
        contacts.observeAll().collect { _all.value = it }
    }

    suspend fun refreshBalances() {
        entries.observeBalances().collect { list: List<ContactBalance> ->
            _balances.value = list.associate { (it.phoneNorm ?: "") to it.netPaise }
        }
    }

    fun importContacts(onDone: (Int) -> Unit = {}) = viewModelScope.launch {
        val found = reader.readAll()
        if (found.isNotEmpty()) contacts.insertAll(found)
        onDone(found.size)
    }

    fun addManual(name: String, phoneNorm: String, phoneDisplay: String, upiId: String?) =
        viewModelScope.launch {
            contacts.upsert(
                ContactEntity(
                    phoneNorm = phoneNorm,
                    name = name,
                    phoneDisplay = phoneDisplay,
                    upiId = upiId,
                    lastActivityAt = System.currentTimeMillis(),
                )
            )
        }
}

/**
 * Refined Contacts hub: single-line search bar, sleek filter chips, unified Net Balances card
 * with vertical hairline divider, fixed pluralization, crisp contact ledger cards.
 */
@Composable
fun ContactsScreen(
    onOpenLedger: (String) -> Unit,
    onBack: () -> Unit = {},
    vm: ContactsViewModel = hiltViewModel(),
) {
    val all by vm.all.collectAsState()
    val balances by vm.balances.collectAsState()
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableIntStateOf(0) } // 0 all, 1 owes me, 2 i owe, 3 settled
    var addManualOpen by remember { mutableStateOf(false) }
    var payTarget by remember { mutableStateOf<Pair<ContactEntity, Long>?>(null) }
    val ctx = LocalContext.current

    fun syncNow() {
        vm.importContacts { count ->
            Toast.makeText(
                ctx,
                if (count > 0) "Synced $count contacts" else "No phone contacts found",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) syncNow()
        else Toast.makeText(ctx, "Contacts permission denied.", Toast.LENGTH_SHORT).show()
    }

    fun requestOrSync() {
        if (ContactsReader.hasPermission(ctx)) syncNow()
        else launcher.launch(Manifest.permission.READ_CONTACTS)
    }

    LaunchedEffect(Unit) {
        launch { vm.refreshBalances() }
        vm.refresh()
    }

    val nets = remember(all, balances) { all.associate { it.phoneNorm to (balances[it.phoneNorm] ?: 0L) } }
    val owesMe = remember(nets) { nets.count { it.value > 0 } }
    val iOwe = remember(nets) { nets.count { it.value < 0 } }
    val settledCount = remember(nets) { nets.count { it.value == 0L } }
    val toCollect = remember(nets) { nets.values.filter { it > 0 }.sum() }
    val toPay = remember(nets) { nets.values.filter { it < 0 }.sum() }
    val netTotal = toCollect + toPay

    val rows = remember(all, nets, query, filter) {
        all.filter {
            query.isBlank() || it.name.contains(query, true) || it.phoneDisplay.contains(query)
        }.filter {
            val net = nets[it.phoneNorm] ?: 0L
            when (filter) {
                1 -> net > 0
                2 -> net < 0
                3 -> net == 0L
                else -> true
            }
        }.sortedByDescending {
            (nets[it.phoneNorm] ?: 0L).let { n -> if (n == 0L) Long.MIN_VALUE else abs(n) }
        }
    }

    Column(Modifier.fillMaxSize()) {
        // Minimal Top Header
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Text(
                            "Contacts",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = { addManualOpen = true }) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = "Add contact manually")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), thickness = 0.75.dp)
            }
        }

        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(0.dp))

            SoftSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Search name or phone"
            )

            SegmentedTabBar(
                options = listOf(
                    "All ${all.size}",
                    "Owes $owesMe",
                    "Owe $iOwe",
                    "Settled $settledCount",
                ),
                selectedIndex = filter,
                onSelect = { filter = it }
            )

            // Unified Net Balances Summary Card (no nested gray boxes)
            KineticCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Net peer balance", style = MaterialTheme.typography.titleMedium)
                        StatusPill(
                            text = (if (netTotal >= 0) "+" else "") + formatPaise(netTotal),
                            containerColor = if (netTotal >= 0) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.errorContainer,
                            contentColor = if (netTotal >= 0) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.error,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), thickness = 0.75.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                "To collect",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "+${formatPaise(toCollect)}",
                                color = MaterialTheme.colorScheme.secondary,
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Text(
                                "$owesMe ${if (owesMe == 1) "friend" else "friends"} pending",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        VerticalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                            thickness = 0.75.dp,
                            modifier = Modifier.fillMaxHeight()
                        )
                        Column(
                            Modifier
                                .weight(1f)
                                .padding(start = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                "To pay",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                formatPaise(toPay),
                                color = MaterialTheme.colorScheme.tertiary,
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Text(
                                "$iOwe ${if (iOwe == 1) "friend" else "friends"} pending",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (all.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Outlined.Group,
                    title = "No contacts yet",
                    subtitle = "Sync phone contacts or add someone manually. Everything stays offline on your device.",
                    action = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { requestOrSync() }, shape = CircleShape) {
                                Text("Sync contacts")
                            }
                            OutlinedButton(onClick = { addManualOpen = true }, shape = CircleShape) {
                                Text("Add manually")
                            }
                        }
                    }
                )
            } else if (rows.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Outlined.Group,
                    title = "No matches",
                    subtitle = "Try clearing your search or switching balance filters."
                )
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(rows, key = { it.phoneNorm }) { c ->
                    val net = nets[c.phoneNorm] ?: 0L
                    KineticCard(
                        onClick = { onOpenLedger(c.phoneNorm) },
                        cornerRadius = 16.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                InitialAvatar(c.name, photoUri = c.photoUri, size = 40.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        c.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        c.phoneDisplay,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    text = when {
                                        net > 0 -> "Owes ${formatPaise(net)}"
                                        net < 0 -> "You owe ${formatPaise(-net)}"
                                        else -> "Settled"
                                    },
                                    containerColor = when {
                                        net > 0 -> MaterialTheme.colorScheme.secondaryContainer
                                        net < 0 -> MaterialTheme.colorScheme.errorContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    contentColor = when {
                                        net > 0 -> MaterialTheme.colorScheme.secondary
                                        net < 0 -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            if (net != 0L) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                    thickness = 0.75.dp
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        onClick = { dialPhoneSafe(ctx, c.phoneDisplay) },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                    ) {
                                        Icon(
                                            Icons.Filled.Call,
                                            contentDescription = "Call ${c.name}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(8.dp).size(16.dp)
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val body = if (net > 0) {
                                                "Hi ${c.name}, a friendly reminder: ${formatPaise(net)} is pending from our shared expenses."
                                            } else {
                                                "Hi ${c.name}, I'll settle ${formatPaise(-net)} with you soon."
                                            }
                                            sendPaymentReminder(ctx, c.phoneDisplay, body)
                                        },
                                        shape = CircleShape,
                                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(13.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Remind", style = MaterialTheme.typography.labelLarge)
                                    }
                                    if (net < 0) {
                                        Button(
                                            onClick = { payTarget = c to -net },
                                            shape = CircleShape,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text("Pay UPI", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            TextButton(
                onClick = { requestOrSync() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    "Sync phone contacts (${all.size})",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }

    if (addManualOpen) {
        ManualContactDialog(
            onDismiss = { addManualOpen = false },
            onSave = { name, norm, display, upi ->
                vm.addManual(name, norm, display, upi)
                addManualOpen = false
                Toast.makeText(ctx, "Added $name", Toast.LENGTH_SHORT).show()
            }
        )
    }
    payTarget?.let { (c, owed) ->
        PaySheet(phone = c.phoneNorm, name = c.name, owedPaise = owed, onClose = { payTarget = null })
    }
}
