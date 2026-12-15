package com.example.khata.ui.ledger

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khata.data.ContactDao
import com.example.khata.data.ContactEntity
import com.example.khata.data.EntryDao
import com.example.khata.data.EntryEntity
import com.example.khata.data.EntryType
import com.example.khata.domain.dialPhoneSafe
import com.example.khata.domain.formatPaise
import com.example.khata.domain.sendPaymentReminder
import com.example.khata.domain.sharePdfStatement
import com.example.khata.ui.add.AddEntrySheet
import com.example.khata.ui.components.InitialAvatar
import com.example.khata.ui.components.KineticCard
import com.example.khata.ui.components.StatusPill
import com.example.khata.ui.pay.PaySheet
import com.example.khata.ui.theme.Kinetic
import com.example.khata.widget.refreshKhataWidgets
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private val monthFmt = SimpleDateFormat("MMMM yyyy", Locale.US)
private val timeFmt = SimpleDateFormat("MMM d, h:mm a", Locale.US)

@HiltViewModel
class LedgerViewModel @Inject constructor(
    @ApplicationContext private val ctx: android.content.Context,
    private val contacts: ContactDao,
    private val entries: EntryDao,
) : ViewModel() {
    private val _contact = MutableStateFlow<ContactEntity?>(null)
    private val _rows = MutableStateFlow<List<EntryEntity>>(emptyList())
    val contact = _contact.asStateFlow()
    val rows = _rows.asStateFlow()

    suspend fun load(phone: String) {
        viewModelScope.launch {
            contacts.observeByPhone(phone).collect { _contact.value = it }
        }
        entries.observeForContact(phone).collect { _rows.value = it }
    }

    fun netPaise(): Long = _rows.value.fold(0L) { acc, e ->
        when (e.type) {
            EntryType.GAVE -> acc + e.amountPaise
            EntryType.GOT -> acc - e.amountPaise
            EntryType.EXPENSE -> acc
        }
    }

    /** Records a full settlement: GOT when they owed you, GAVE when you owed them. */
    fun settleAll(onDone: (Long) -> Unit) = viewModelScope.launch {
        val phone = _contact.value?.phoneNorm ?: return@launch onDone(0L)
        val net = netPaise()
        if (net == 0L) return@launch onDone(0L)
        val type = if (net > 0) EntryType.GOT else EntryType.GAVE
        entries.insert(
            EntryEntity(
                type = type,
                amountPaise = abs(net),
                contactPhoneNorm = phone,
                contactNameSnap = _contact.value?.name,
                contactPhoneSnap = _contact.value?.phoneDisplay,
                category = "Settlement",
                note = "Full settlement",
            )
        )
        contacts.touch(phone, System.currentTimeMillis())
        refreshKhataWidgets(ctx)
        onDone(abs(net))
    }

    fun rename(newName: String) = viewModelScope.launch {
        val c = _contact.value ?: return@launch
        val clean = newName.trim()
        if (clean.isEmpty()) return@launch
        contacts.upsert(c.copy(name = clean))
        refreshKhataWidgets(ctx)
    }

    suspend fun deleteContact(phone: String) {
        contacts.deleteByPhone(phone)
        refreshKhataWidgets(ctx)
    }
}

/**
 * M3 ledger (stitch rahul_sharma_ledger_history): back top bar + avatar + menu,
 * net hero, Reminder/Settle/Export trio with circular icon badges,
 * month-grouped directional timeline with running balance and tap-to-edit entries,
 * sticky twin You Gave / You Got pill bar.
 */
@Composable
fun LedgerScreen(
    phone: String,
    onBack: () -> Unit = {},
    vm: LedgerViewModel = hiltViewModel(),
) {
    val contact by vm.contact.collectAsState()
    val rows by vm.rows.collectAsState()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var addType by remember { mutableStateOf<EntryType?>(null) }
    var editEntry by remember { mutableStateOf<EntryEntity?>(null) }
    var menu by remember { mutableStateOf(false) }
    var exportDialog by remember { mutableStateOf(false) }
    var editingName by remember { mutableStateOf(false) }
    var confirmSettle by remember { mutableStateOf(false) }
    var confirmDeleteContact by remember { mutableStateOf(false) }
    var showPay by remember { mutableStateOf(false) }

    LaunchedEffect(phone) { vm.load(phone) }

    val running: Map<Long, Long> = remember(rows) {
        var bal = 0L
        val map = mutableMapOf<Long, Long>()
        rows.sortedBy { it.timestamp }.forEach { e ->
            when (e.type) {
                EntryType.GAVE -> bal += e.amountPaise
                EntryType.GOT -> bal -= e.amountPaise
                EntryType.EXPENSE -> Unit
            }
            map[e.id] = bal
        }
        map
    }
    val net = remember(rows) {
        rows.fold(0L) { acc, e ->
            when (e.type) {
                EntryType.GAVE -> acc + e.amountPaise
                EntryType.GOT -> acc - e.amountPaise
                EntryType.EXPENSE -> acc
            }
        }
    }
    val name = contact?.name ?: rows.firstOrNull()?.contactNameSnap ?: phone
    val displayPhone = contact?.phoneDisplay ?: rows.firstOrNull()?.contactPhoneSnap ?: phone
    val groups = remember(rows) {
        rows.sortedByDescending { it.timestamp }
            .groupBy { monthFmt.format(Date(it.timestamp)).uppercase() }
            .entries.toList()
    }

    fun statement(): String = buildString {
        appendLine("$name • $displayPhone")
        appendLine(
            when {
                net > 0 -> "Net: they owe you ${formatPaise(net)}"
                net < 0 -> "Net: you owe ${formatPaise(-net)}"
                else -> "Net: settled up (₹0)"
            }
        )
        appendLine()
        rows.sortedBy { it.timestamp }.forEach { e ->
            appendLine(
                "${timeFmt.format(Date(e.timestamp))} | ${e.type} ${formatPaise(e.amountPaise)} | " +
                    "${e.note.ifBlank { e.category }} | bal ${formatPaise(running[e.id] ?: 0L)}"
            )
        }
    }

    fun shareTextStatement() {
        ctx.startActivity(
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, statement()),
                "Export ledger"
            )
        )
    }

    fun exportPdf() {
        val netSummary = when {
            net > 0 -> "$name owes you ${formatPaise(net)}"
            net < 0 -> "You owe $name ${formatPaise(-net)}"
            else -> "Settled up (₹0)"
        }
        val lines = rows.sortedBy { it.timestamp }.map { e ->
            "${timeFmt.format(Date(e.timestamp))}  |  ${e.type} ${formatPaise(e.amountPaise)}  |  " +
                "${e.note.ifBlank { e.category }}  |  Bal: ${formatPaise(running[e.id] ?: 0L)}"
        }
        sharePdfStatement(
            context = ctx,
            fileName = "khata-ledger-$name.pdf",
            title = "Khata Ledger: $name",
            subtitle = "$displayPhone • Generated ${timeFmt.format(Date())}",
            summaryLines = listOf("Current status: $netSummary", "Total transactions: ${rows.size}"),
            rows = lines.ifEmpty { listOf("No transactions recorded yet.") },
        )
    }

    fun sendReminder() {
        val body = if (net >= 0) {
            "Hi $name, a friendly reminder: ${formatPaise(net)} is pending from our shared expenses."
        } else {
            "Hi $name, I'll settle ${formatPaise(-net)} with you soon."
        }
        sendPaymentReminder(ctx, displayPhone, body)
    }

    Column(Modifier.fillMaxSize()) {
        // Header matching Stitch
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            InitialAvatar(name, photoUri = contact?.photoUri, size = 46.dp)
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(displayPhone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { dialPhoneSafe(ctx, displayPhone) }) {
                Icon(Icons.Filled.Call, contentDescription = "Call $name")
            }
            Box {
                Surface(
                    onClick = { menu = true },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Ledger options", modifier = Modifier.padding(8.dp).size(18.dp))
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem({ Text("Send reminder") }, { menu = false; sendReminder() })
                    DropdownMenuItem({ Text("Export PDF") }, { menu = false; exportPdf() })
                    DropdownMenuItem({ Text("Share text summary") }, { menu = false; shareTextStatement() })
                    if (contact != null) {
                        DropdownMenuItem({ Text("Edit contact") }, { menu = false; editingName = true })
                        DropdownMenuItem({ Text("Delete contact") }, { menu = false; confirmDeleteContact = true })
                    }
                }
            }
        }

        LazyColumn(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
        ) {
            item {
                val cardBg = when {
                    net > 0 -> MaterialTheme.colorScheme.secondaryContainer
                    net < 0 -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                val accent = when {
                    net > 0 -> MaterialTheme.colorScheme.secondary
                    net < 0 -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                KineticCard(
                    cornerRadius = 24.dp,
                    containerColor = cardBg,
                    borderColor = accent.copy(alpha = 0.25f),
                    elevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("NET BALANCE", style = MaterialTheme.typography.labelSmall, color = accent)
                            Text(
                                when {
                                    net > 0 -> "$name owes you ${formatPaise(net)}"
                                    net < 0 -> "You owe ${formatPaise(-net)}"
                                    else -> "Settled up"
                                },
                                style = MaterialTheme.typography.headlineSmall,
                                color = accent
                            )
                        }
                        Box(
                            Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (net >= 0) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
            if (net < 0) {
                item {
                    Button(
                        onClick = { showPay = true },
                        shape = CircleShape,
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Pay ${formatPaise(-net)} via UPI", fontWeight = FontWeight.Bold) }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KineticCard(onClick = { sendReminder() }, modifier = Modifier.weight(1f)) {
                        Column(
                            Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                Modifier.size(34.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                            }
                            Text("Reminder", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    KineticCard(
                        onClick = { if (net != 0L) confirmSettle = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                Modifier.size(34.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.DoneAll,
                                    contentDescription = null,
                                    tint = if (net != 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text("Settle All", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    KineticCard(onClick = { exportDialog = true }, modifier = Modifier.weight(1f)) {
                        Column(
                            Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                Modifier.size(34.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            }
                            Text("PDF / Export", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            if (rows.isEmpty()) {
                item {
                    Text(
                        "No transactions with $name yet — tap You Gave or You Got below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
            }
            groups.forEach { (month, list) ->
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                        StatusPill(
                            text = month,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(list, key = { it.id }) { e ->
                    val isGave = e.type == EntryType.GAVE
                    val bg = when (e.type) {
                        EntryType.GAVE -> MaterialTheme.colorScheme.secondaryContainer
                        EntryType.GOT -> MaterialTheme.colorScheme.primaryContainer
                        EntryType.EXPENSE -> MaterialTheme.colorScheme.surface
                    }
                    val accent = when (e.type) {
                        EntryType.GAVE -> MaterialTheme.colorScheme.secondary
                        EntryType.GOT -> MaterialTheme.colorScheme.primary
                        EntryType.EXPENSE -> MaterialTheme.colorScheme.onSurface
                    }
                    val bal = running[e.id] ?: 0L
                    KineticCard(
                        onClick = { editEntry = e },
                        cornerRadius = 20.dp,
                        containerColor = bg,
                        borderColor = accent.copy(alpha = 0.22f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = if (isGave) 28.dp else 0.dp,
                                end = if (e.type == EntryType.GOT) 28.dp else 0.dp
                            )
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    when (e.type) {
                                        EntryType.GAVE -> "↑ YOU GAVE"
                                        EntryType.GOT -> "↓ ${name.uppercase()} PAID"
                                        EntryType.EXPENSE -> "EXPENSE"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                                Text(
                                    formatPaise(e.amountPaise),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = accent
                                )
                            }
                            if (e.note.isNotBlank()) {
                                Text(e.note, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Running Balance", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        when {
                                            bal > 0 -> "Owes ${formatPaise(bal)}"
                                            bal < 0 -> "You owe ${formatPaise(-bal)}"
                                            else -> "Settled"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${e.accountName} • ${e.category} • ${timeFmt.format(Date(e.timestamp))}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                StatusPill(
                                    text = when {
                                        e.isSplit -> "Split"
                                        e.type == EntryType.GOT -> "Settled"
                                        else -> "Open"
                                    },
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = accent
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { addType = EntryType.GAVE },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Kinetic.DebitBorder),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.tertiary
                    ),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("↑ YOU GAVE ₹", fontWeight = FontWeight.Bold) }
                Button(
                    onClick = { addType = EntryType.GOT },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Kinetic.CreditBorder),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.secondary
                    ),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("↓ YOU GOT ₹", fontWeight = FontWeight.Bold) }
            }
        }
    }

    addType?.let { t ->
        AddEntrySheet(initialContact = phone, initialType = t, onClose = { addType = null })
    }
    editEntry?.let { e ->
        AddEntrySheet(editEntry = e, onClose = { editEntry = null })
    }
    if (showPay && net < 0) {
        PaySheet(phone = phone, name = name, owedPaise = -net, onClose = { showPay = false })
    }
    if (exportDialog) {
        AlertDialog(
            onDismissRequest = { exportDialog = false },
            title = { Text("Export ledger") },
            text = { Text("Choose a format to share $name's statement.") },
            confirmButton = {
                TextButton(onClick = { exportDialog = false; exportPdf() }) { Text("PDF Statement") }
            },
            dismissButton = {
                TextButton(onClick = { exportDialog = false; shareTextStatement() }) { Text("Plain Text") }
            }
        )
    }
    if (editingName) {
        var draft by remember { mutableStateOf(name) }
        AlertDialog(
            onDismissRequest = { editingName = false },
            title = { Text("Edit contact") },
            text = {
                OutlinedTextField(value = draft, onValueChange = { draft = it }, label = { Text("Name") }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = { vm.rename(draft); editingName = false }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingName = false }) { Text("Cancel") }
            }
        )
    }
    if (confirmSettle) {
        AlertDialog(
            onDismissRequest = { confirmSettle = false },
            title = { Text("Settle all?") },
            text = {
                Text(
                    "Records ${formatPaise(abs(net))} as " +
                        if (net > 0) "received from $name." else "paid to $name."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch { vm.settleAll { confirmSettle = false } }
                    }
                ) { Text("Settle") }
            },
            dismissButton = {
                TextButton(onClick = { confirmSettle = false }) { Text("Cancel") }
            }
        )
    }
    if (confirmDeleteContact) {
        AlertDialog(
            onDismissRequest = { confirmDeleteContact = false },
            title = { Text("Remove contact?") },
            text = { Text("Removes $name from your contacts list. Existing transaction history is preserved.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            vm.deleteContact(phone)
                            confirmDeleteContact = false
                            onBack()
                        }
                    }
                ) { Text("Remove", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteContact = false }) { Text("Cancel") }
            }
        )
    }
}
