package com.example.khata.ui.ledger

import android.content.Intent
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.khata.ui.components.EmptyStateCard
import com.example.khata.ui.components.InitialAvatar
import com.example.khata.ui.components.KineticCard
import com.example.khata.ui.components.SectionEyebrow
import com.example.khata.ui.components.StatusPill
import com.example.khata.ui.pay.PaySheet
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
    fun settleAll(accountName: String = "Cash", onDone: (Long) -> Unit) = viewModelScope.launch {
        val c = _contact.value
        val latest = _rows.value.maxByOrNull { it.timestamp }
        val phone = c?.phoneNorm ?: latest?.contactPhoneNorm ?: return@launch onDone(0L)
        val net = netPaise()
        if (net == 0L) return@launch onDone(0L)
        val type = if (net > 0) EntryType.GOT else EntryType.GAVE
        entries.insert(
            EntryEntity(
                type = type,
                amountPaise = abs(net),
                contactPhoneNorm = phone,
                contactNameSnap = c?.name ?: latest?.contactNameSnap,
                contactPhoneSnap = c?.phoneDisplay ?: latest?.contactPhoneSnap,
                category = "Settlement",
                note = "Full settlement",
                accountName = accountName.ifBlank { "Cash" },
            )
        )
        if (c != null) contacts.touch(phone, System.currentTimeMillis())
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

@Composable
private fun LedgerQuickAction(
    icon: ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (enabled) tint else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(16.dp)
            )
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Refined Contact Ledger screen: clean header with hairline divider, calm hero balance card,
 * single-row quick action strip (Remind | Settle | Export), color-consistent timeline
 * (You Gave = rose/debit, You Got = emerald/credit), clean sticky action bar with vector arrows.
 */
@Composable
fun LedgerScreen(
    phone: String,
    onBack: () -> Unit = {},
    onOpenEntry: (EntryType, String) -> Unit = { _, _ -> },
    onEditEntry: (Long) -> Unit = {},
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
            .groupBy { monthFmt.format(Date(it.timestamp)) }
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
        // Minimal Top Header
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    InitialAvatar(name, photoUri = contact?.photoUri, size = 40.dp)
                    Column(Modifier.weight(1f).padding(start = 4.dp)) {
                        Text(
                            name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            displayPhone,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { dialPhoneSafe(ctx, displayPhone) }) {
                        Icon(Icons.Filled.Call, contentDescription = "Call $name", modifier = Modifier.size(20.dp))
                    }
                    Box {
                        IconButton(onClick = { menu = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Ledger options", modifier = Modifier.size(20.dp))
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
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), thickness = 0.75.dp)
            }
        }

        LazyColumn(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Calm Net Balance Hero Card
            item {
                val cardBg = when {
                    net > 0 -> MaterialTheme.colorScheme.secondaryContainer
                    net < 0 -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surface
                }
                val accent = when {
                    net > 0 -> MaterialTheme.colorScheme.secondary
                    net < 0 -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                KineticCard(
                    cornerRadius = 20.dp,
                    containerColor = cardBg,
                    borderColor = if (net == 0L) MaterialTheme.colorScheme.outlineVariant else accent.copy(alpha = 0.22f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                when {
                                    net > 0 -> "$name owes you"
                                    net < 0 -> "You owe $name"
                                    else -> "All settled up"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = accent.copy(alpha = 0.9f)
                            )
                            Text(
                                if (net == 0L) "₹0" else formatPaise(abs(net)),
                                style = MaterialTheme.typography.displaySmall,
                                color = if (net == 0L) MaterialTheme.colorScheme.onSurface else accent
                            )
                        }
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)),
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
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Pay ${formatPaise(-net)} via UPI", fontWeight = FontWeight.Bold) }
                }
            }

            // Single Grouped Quick Action Strip
            item {
                KineticCard(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LedgerQuickAction(
                            icon = Icons.AutoMirrored.Filled.Send,
                            label = "Remind",
                            tint = MaterialTheme.colorScheme.secondary,
                            onClick = { sendReminder() },
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                            thickness = 0.75.dp,
                            modifier = Modifier.fillMaxHeight().padding(vertical = 10.dp)
                        )
                        LedgerQuickAction(
                            icon = Icons.Filled.DoneAll,
                            label = "Settle",
                            tint = MaterialTheme.colorScheme.primary,
                            enabled = net != 0L,
                            onClick = { confirmSettle = true },
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                            thickness = 0.75.dp,
                            modifier = Modifier.fillMaxHeight().padding(vertical = 10.dp)
                        )
                        LedgerQuickAction(
                            icon = Icons.Filled.FileUpload,
                            label = "Export",
                            tint = MaterialTheme.colorScheme.primary,
                            onClick = { exportDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (rows.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        title = "No entries yet",
                        subtitle = "Record your first entry with $name using You Gave or You Got below."
                    )
                }
            }

            // Consistent Color Polarity Timeline (Gave = debit/rose, Got = credit/emerald)
            groups.forEach { (month, list) ->
                item {
                    Box(Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.Center) {
                        SectionEyebrow(month)
                    }
                }
                items(list, key = { it.id }) { e ->
                    val isGave = e.type == EntryType.GAVE
                    val accent = when (e.type) {
                        EntryType.GAVE -> MaterialTheme.colorScheme.tertiary
                        EntryType.GOT -> MaterialTheme.colorScheme.secondary
                        EntryType.EXPENSE -> MaterialTheme.colorScheme.onSurface
                    }
                    val tintBg = when (e.type) {
                        EntryType.GAVE -> MaterialTheme.colorScheme.tertiaryContainer
                        EntryType.GOT -> MaterialTheme.colorScheme.secondaryContainer
                        EntryType.EXPENSE -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    val bal = running[e.id] ?: 0L
                    KineticCard(
                        onClick = { editEntry = e },
                        cornerRadius = 16.dp,
                        containerColor = MaterialTheme.colorScheme.surface,
                        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = if (isGave) 24.dp else 0.dp,
                                end = if (e.type == EntryType.GOT) 24.dp else 0.dp
                            )
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    text = when (e.type) {
                                        EntryType.GAVE -> "You gave"
                                        EntryType.GOT -> "$name paid"
                                        EntryType.EXPENSE -> "Expense"
                                    },
                                    containerColor = tintBg,
                                    contentColor = accent
                                )
                                Text(
                                    (if (e.type == EntryType.GOT) "+" else "−") + formatPaise(e.amountPaise),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = accent
                                )
                            }
                            if (e.note.isNotBlank()) {
                                Text(
                                    e.note,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                "${e.accountName} • ${e.category} • ${timeFmt.format(Date(e.timestamp))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                thickness = 0.75.dp
                            )
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Balance after",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        when {
                                            bal > 0 -> "Owes ${formatPaise(bal)}"
                                            bal < 0 -> "You owe ${formatPaise(-bal)}"
                                            else -> "Settled"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = when {
                                            bal > 0 -> MaterialTheme.colorScheme.secondary
                                            bal < 0 -> MaterialTheme.colorScheme.tertiary
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    if (e.isSplit) {
                                        StatusPill(
                                            text = "Split",
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Clean Sticky Bottom Action Bar
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f), thickness = 0.75.dp)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { addType = EntryType.GAVE },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.tertiary
                        ),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("You Gave", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { addType = EntryType.GOT },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.secondary
                        ),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("You Got", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    addType?.let { t ->
        LaunchedEffect(t) {
            onOpenEntry(t, phone)
            addType = null
        }
    }
    editEntry?.let { e ->
        LaunchedEffect(e.id) {
            onEditEntry(e.id)
            editEntry = null
        }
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
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("Name") },
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true
                )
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
