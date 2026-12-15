package com.example.khata.ui.add

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.example.khata.ui.components.AccountIcon
import com.example.khata.ui.components.ContactPickerDialog
import com.example.khata.ui.components.InitialAvatar
import com.example.khata.ui.components.KineticCard
import com.example.khata.ui.components.ManualContactDialog
import com.example.khata.ui.components.SegmentedTabBar
import com.example.khata.ui.components.StatusPill
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

private val dateFmt = SimpleDateFormat("EEE, d MMM • h:mm a", Locale.US)

/**
 * M2 Quick-Add / Edit sheet (stitch quick_add_entry):
 * segmented type, hero amount, Android-style scrollable contact picker with photo/name/number,
 * payment account selector (Cash / Bank Account 1 / Bank Account 2), category + note card,
 * split toggle, date/time row, Save/Delete.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEntrySheet(
    initialContact: String? = null,
    initialType: EntryType = EntryType.EXPENSE,
    editEntry: EntryEntity? = null,
    onClose: () -> Unit,
    vm: AddEntryViewModel = hiltViewModel(),
) {
    val isEditing = editEntry != null
    var type by remember(editEntry) { mutableStateOf(editEntry?.type ?: initialType) }
    var digits by remember(editEntry) {
        mutableStateOf(editEntry?.let { formatPaiseForInput(it.amountPaise) } ?: "")
    }
    var selectedPhone by remember(editEntry) {
        mutableStateOf(editEntry?.contactPhoneNorm ?: initialContact)
    }
    var category by remember(editEntry) {
        mutableStateOf(
            editEntry?.category ?: if ((editEntry?.type ?: initialType) == EntryType.EXPENSE) "Food & Dining" else "General"
        )
    }
    var accountName by remember(editEntry) {
        mutableStateOf(editEntry?.accountName ?: "Cash")
    }
    var note by remember(editEntry) { mutableStateOf(editEntry?.note ?: "") }
    var split by remember(editEntry) { mutableStateOf(editEntry?.isSplit ?: false) }
    var splitCount by remember { mutableIntStateOf(2) }
    var millis by remember(editEntry) { mutableLongStateOf(editEntry?.timestamp ?: System.currentTimeMillis()) }
    var pickerOpen by remember { mutableStateOf(false) }
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }
    var addManualOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current

    val all by vm.all.collectAsState()
    val cats by vm.cats.collectAsState()
    val accounts by vm.accounts.collectAsState()
    val recents = remember(all) { all.sortedByDescending { it.lastActivityAt }.take(6) }
    val selectedContact = remember(all, selectedPhone) {
        all.firstOrNull { it.phoneNorm == selectedPhone }
    }

    LaunchedEffect(accounts) {
        if (!isEditing && accounts.isNotEmpty() && accounts.none { it.name == accountName }) {
            accountName = accounts.first().name
        }
    }

    fun syncPhone() {
        vm.syncPhoneContacts { count ->
            Toast.makeText(
                ctx,
                if (count > 0) "Synced $count contacts" else "No phone contacts found",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) syncPhone()
        else Toast.makeText(ctx, "Contacts permission denied.", Toast.LENGTH_SHORT).show()
    }

    fun requestOrSync() {
        if (ContactsReader.hasPermission(ctx)) syncPhone()
        else permLauncher.launch(Manifest.permission.READ_CONTACTS)
    }

    val paise = parseRupeesToPaise(digits)

    val badge = when (type) {
        EntryType.GAVE -> "YOU LENT TO FRIEND"
        EntryType.GOT -> "YOU GOT FROM FRIEND"
        EntryType.EXPENSE -> "PERSONAL EXPENSE"
    }
    val typeLabel = when (type) {
        EntryType.EXPENSE -> "Expense"
        EntryType.GAVE -> "You Gave"
        EntryType.GOT -> "You Got"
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
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            if (isEditing) "Edit Entry" else "Quick Add",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            if (isEditing) "Update or delete this entry" else "Tap to log in under 3s",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row {
                    if (isEditing) {
                        IconButton(
                            onClick = { confirmDelete = true },
                            colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete entry")
                        }
                    }
                    Surface(
                        onClick = onClose,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Close",
                            modifier = Modifier.padding(8.dp).size(18.dp)
                        )
                    }
                }
            }

            SegmentedTabBar(
                options = listOf("Expense", "↑ You Gave", "↓ You Got"),
                selectedIndex = EntryType.entries.indexOf(type),
                onSelect = { idx ->
                    val t = EntryType.entries[idx]
                    type = t
                    error = null
                    if (t == EntryType.GOT) split = false
                }
            )

            KineticCard(cornerRadius = 24.dp, elevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPill(
                        text = badge,
                        containerColor = when (type) {
                            EntryType.GAVE -> MaterialTheme.colorScheme.tertiaryContainer
                            EntryType.GOT -> MaterialTheme.colorScheme.secondaryContainer
                            EntryType.EXPENSE -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        contentColor = when (type) {
                            EntryType.GAVE -> MaterialTheme.colorScheme.tertiary
                            EntryType.GOT -> MaterialTheme.colorScheme.secondary
                            EntryType.EXPENSE -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Text(
                        formatPaise(paise),
                        fontSize = 40.sp,
                        style = MaterialTheme.typography.displaySmall,
                        color = when (type) {
                            EntryType.GAVE -> MaterialTheme.colorScheme.tertiary
                            EntryType.GOT -> MaterialTheme.colorScheme.secondary
                            EntryType.EXPENSE -> MaterialTheme.colorScheme.onSurface
                        }
                    )
                    OutlinedTextField(
                        value = digits,
                        onValueChange = { digits = sanitizeAmountInput(it); error = null },
                        placeholder = { Text("Enter amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.Transparent,
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Account / Payment Method Selector (Cash, Bank Account 1, Bank Account 2...)
            KineticCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (type == EntryType.GOT) "RECEIVED IN ACCOUNT" else "PAID FROM ACCOUNT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        accounts.forEach { acc ->
                            val selected = accountName == acc.name
                            FilterChip(
                                selected = selected,
                                onClick = { accountName = acc.name },
                                shape = CircleShape,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = Color.White,
                                ),
                                leadingIcon = {
                                    AccountIcon(
                                        accountName = acc.name,
                                        accountType = acc.type,
                                        size = 20.dp
                                    )
                                },
                                label = { Text(acc.name) }
                            )
                        }
                    }
                }
            }

            // Clean Android-style Contact Picker Card ("WITH WHOM?")
            KineticCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (type == EntryType.EXPENSE) "WITH WHOM? (OPTIONAL)" else "WITH WHOM? (REQUIRED)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (type != EntryType.EXPENSE && selectedPhone == null) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row {
                            IconButton(
                                onClick = { addManualOpen = true },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.PersonAdd, contentDescription = "Add contact", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { pickerOpen = true },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = "Browse contacts", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    if (selectedContact != null) {
                        Surface(
                            onClick = { pickerOpen = true },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                InitialAvatar(selectedContact.name, photoUri = selectedContact.photoUri, size = 42.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(selectedContact.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        selectedContact.phoneDisplay,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { selectedPhone = null }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove contact", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    } else {
                        Surface(
                            onClick = { pickerOpen = true },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Filled.Contacts,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    "Pick a contact (scroll & search)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (recents.isNotEmpty()) {
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            recents.forEach { c ->
                                FilterChip(
                                    selected = selectedPhone == c.phoneNorm,
                                    onClick = {
                                        selectedPhone = if (selectedPhone == c.phoneNorm) null else c.phoneNorm
                                        error = null
                                    },
                                    shape = CircleShape,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = Color.White,
                                    ),
                                    label = { Text(c.name) },
                                    leadingIcon = { InitialAvatar(c.name, photoUri = c.photoUri, size = 24.dp) }
                                )
                            }
                        }
                    }
                }
            }

            KineticCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "CATEGORY",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        cats.forEach { c ->
                            FilterChip(
                                selected = category == c.name,
                                onClick = { category = c.name },
                                shape = CircleShape,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                ),
                                label = { Text("${c.icon} ${c.name}".trim()) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        placeholder = { Text("Note (e.g. Dinner & drinks)") },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.Transparent,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            }

            if (!isEditing && type != EntryType.GOT) {
                KineticCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Split equally with group", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Auto-divides into personal share",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = split, onCheckedChange = { split = it })
                        }
                        if (split) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("People in split", style = MaterialTheme.typography.bodySmall)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { if (splitCount > 2) splitCount-- }) {
                                        Icon(Icons.Filled.Remove, contentDescription = "Fewer people")
                                    }
                                    Text("÷ $splitCount", style = MaterialTheme.typography.titleMedium)
                                    IconButton(onClick = { if (splitCount < 20) splitCount++ }) {
                                        Icon(Icons.Filled.Add, contentDescription = "More people")
                                    }
                                }
                            }
                            if (paise > 0) {
                                val share = paise / splitCount
                                val peer = if (type == EntryType.EXPENSE && splitCount > 2) share else paise - share
                                val preview = if (selectedContact != null) {
                                    "Your share: ${formatPaise(share)} (Expense) • ${selectedContact.name} owes ${formatPaise(peer)}"
                                } else {
                                    "Your personal share saved: ${formatPaise(share)} (1/$splitCount of ${formatPaise(paise)})"
                                }
                                Text(
                                    preview,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { showDate = true },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(dateFmt.format(Date(millis)))
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Button(
                onClick = {
                    scope.launch {
                        val ok = vm.save(
                            editingId = editEntry?.id,
                            type = type,
                            amountPaise = paise,
                            contactPhone = selectedPhone,
                            category = category,
                            accountName = accountName,
                            note = note,
                            timestamp = millis,
                            isSplit = split,
                            splitCount = splitCount,
                        )
                        if (ok) onClose()
                        else error = if (paise <= 0) "Enter an amount greater than zero."
                        else "Pick a contact for $typeLabel."
                    }
                },
                shape = CircleShape,
                contentPadding = PaddingValues(vertical = 15.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (isEditing) "Update Entry • ${formatPaise(paise)}"
                    else "Save Entry • $typeLabel ${formatPaise(paise)}",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (pickerOpen) {
        ContactPickerDialog(
            contacts = all,
            selectedPhone = selectedPhone,
            onSelect = { c ->
                selectedPhone = c.phoneNorm
                pickerOpen = false
                error = null
            },
            onAddManual = {
                pickerOpen = false
                addManualOpen = true
            },
            onSyncPhone = { requestOrSync() },
            onDismiss = { pickerOpen = false }
        )
    }

    if (showDate) {
        val state = rememberDatePickerState(initialSelectedDateMillis = millis)
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { d ->
                            val cal = Calendar.getInstance().apply { timeInMillis = millis }
                            val h = cal.get(Calendar.HOUR_OF_DAY); val m = cal.get(Calendar.MINUTE)
                            cal.timeInMillis = d
                            cal.set(Calendar.HOUR_OF_DAY, h); cal.set(Calendar.MINUTE, m)
                            millis = cal.timeInMillis
                        }
                        showDate = false; showTime = true
                    }
                ) { Text("Next") }
            }
        ) { DatePicker(state) }
    }
    if (showTime) {
        val cal = remember(millis) { Calendar.getInstance().apply { timeInMillis = millis } }
        val state = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE)
        )
        DatePickerDialog(
            onDismissRequest = { showTime = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val c = Calendar.getInstance().apply { timeInMillis = millis }
                        c.set(Calendar.HOUR_OF_DAY, state.hour)
                        c.set(Calendar.MINUTE, state.minute)
                        millis = c.timeInMillis
                        showTime = false
                    }
                ) { Text("Done") }
            }
        ) { TimePicker(state) }
    }
    if (addManualOpen) {
        ManualContactDialog(
            onDismiss = { addManualOpen = false },
            onSave = { name, norm, display, upi ->
                vm.addManualContact(name, norm, display, upi)
                selectedPhone = norm
                addManualOpen = false
                error = null
                Toast.makeText(ctx, "Added $name", Toast.LENGTH_SHORT).show()
            }
        )
    }
    if (confirmDelete && editEntry != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete entry?") },
            text = { Text("Remove ${formatPaise(editEntry.amountPaise)} (${editEntry.note.ifBlank { editEntry.category }})?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            vm.delete(editEntry)
                            confirmDelete = false
                            onClose()
                        }
                    }
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}
