package com.example.khata.ui.add

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.khata.R
import com.example.khata.data.EntryEntity
import com.example.khata.data.EntryType
import com.example.khata.domain.categoryChipLabel
import com.example.khata.domain.computeSplit
import com.example.khata.domain.formatPaise
import com.example.khata.domain.formatPaiseForInput
import com.example.khata.domain.formatRelativeDate
import com.example.khata.domain.parseRupeesToPaise
import com.example.khata.domain.sanitizeAmountInput
import com.example.khata.domain.sortCategoriesForPicker
import com.example.khata.ui.components.AccountTile
import com.example.khata.ui.components.DangerButton
import com.example.khata.ui.components.HeroPage
import com.example.khata.ui.components.KhataAvatar
import com.example.khata.ui.components.KhataChip
import com.example.khata.ui.components.KhataField
import com.example.khata.ui.components.KhataIcon
import com.example.khata.ui.components.KhataSegmented
import com.example.khata.ui.components.KhataSheet
import com.example.khata.ui.components.KhataStepper
import com.example.khata.ui.components.KhataToggle
import com.example.khata.ui.components.MainButton
import com.example.khata.ui.components.MoneyText
import com.example.khata.ui.components.RoundIconButton
import com.example.khata.ui.components.RupeeInputTransformation
import com.example.khata.ui.components.SoftButton
import com.example.khata.ui.components.TextLink
import com.example.khata.ui.components.scaledStyle
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.KhataType
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun EntryScreen(
    editingId: Long? = null,
    initialType: EntryType = EntryType.EXPENSE,
    initialPhone: String? = null,
    pickedPhone: String? = null,
    onClearPickedPhone: () -> Unit = {},
    onPickContact: () -> Unit,
    onBack: () -> Unit,
    onSaved: (String) -> Unit,
    vm: AddEntryViewModel = hiltViewModel(),
) {
    val isEdit = editingId != null
    val scope = rememberCoroutineScope()
    val contacts by vm.all.collectAsState()
    val categories by vm.cats.collectAsState()
    val accounts by vm.accounts.collectAsState()

    var loadedExisting by remember { mutableStateOf<EntryEntity?>(null) }
    var initialized by rememberSaveable { mutableStateOf(false) }

    var typeName by rememberSaveable { mutableStateOf(initialType.name) }
    val type = EntryType.valueOf(typeName)
    var amountText by rememberSaveable { mutableStateOf("") }
    var selectedPhone by rememberSaveable { mutableStateOf(initialPhone) }
    var selectedAccount by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(if (initialType == EntryType.EXPENSE) "Food & Dining" else "General") }
    var userPickedCategory by rememberSaveable { mutableStateOf(isEdit) }
    var note by rememberSaveable { mutableStateOf("") }
    var timestampMs by rememberSaveable { mutableStateOf(System.currentTimeMillis()) }
    var isSplit by rememberSaveable { mutableStateOf(false) }
    var splitCount by rememberSaveable { mutableIntStateOf(2) }

    var showWhen by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var showDiscard by remember { mutableStateOf(false) }
    var personError by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    val amountFocus = remember { FocusRequester() }
    val scrollState = rememberScrollState()

    LaunchedEffect(editingId) {
        if (editingId != null && !initialized) {
            val existing = vm.getEntryById(editingId)
            if (existing != null) {
                loadedExisting = existing
                typeName = existing.type.name
                amountText = formatPaiseForInput(existing.amountPaise)
                selectedPhone = existing.contactPhoneNorm
                selectedAccount = existing.accountName
                selectedCategory = existing.category
                userPickedCategory = true
                note = existing.note
                timestampMs = existing.timestamp
                isSplit = existing.isSplit
            }
            initialized = true
        } else if (!isEdit && !initialized) {
            initialized = true
            runCatching { amountFocus.requestFocus() }
        }
    }

    LaunchedEffect(pickedPhone) {
        if (!pickedPhone.isNullOrBlank()) {
            selectedPhone = pickedPhone
            personError = null
            onClearPickedPhone()
        }
    }

    LaunchedEffect(accounts) {
        if (selectedAccount.isBlank() && accounts.isNotEmpty()) {
            selectedAccount = accounts.first().name
        }
    }

    val dirty = if (isEdit) {
        val e = loadedExisting
        e != null && (
            type != e.type ||
                parseRupeesToPaise(amountText) != e.amountPaise ||
                selectedPhone != e.contactPhoneNorm ||
                selectedAccount != e.accountName ||
                selectedCategory != e.category ||
                note.trim() != e.note
            )
    } else {
        amountText.isNotEmpty() || note.isNotBlank() || (selectedPhone != initialPhone)
    }

    val requestClose: () -> Unit = {
        if (dirty) showDiscard = true else onBack()
    }
    BackHandler(onBack = requestClose)

    val c = Khata.colors
    val amountPaise = parseRupeesToPaise(amountText)
    val selectedContact = contacts.firstOrNull { it.phoneNorm == selectedPhone }
    val personDisplayName = selectedContact?.name
        ?: loadedExisting?.takeIf { it.contactPhoneNorm == selectedPhone }?.contactNameSnap
        ?: selectedPhone
    val firstName = personDisplayName?.substringBefore(" ")

    val orderedCatNames = remember(categories, selectedCategory) {
        val base = sortCategoriesForPicker(categories.map { it.name })
        if (selectedCategory.isNotBlank() && selectedCategory !in base) {
            listOf(selectedCategory) + base
        } else {
            base
        }
    }

    val showSplit = !isEdit && type != EntryType.GOT
    val splitResult = if (showSplit && isSplit && amountPaise > 0L) {
        computeSplit(
            amountPaise = amountPaise,
            peopleCount = splitCount,
            isExpense = type == EntryType.EXPENSE,
            hasPerson = selectedPhone != null,
            personFirstName = firstName,
        )
    } else {
        null
    }

    val canSave = !saving && amountPaise > 0L && (splitResult == null || splitResult.ownPaise > 0L)
    val saveLabel = when {
        isEdit -> "Save changes"
        amountPaise <= 0L -> "Save"
        splitResult != null -> "Save ${formatPaise(splitResult.saveButtonAmountPaise)}"
        else -> "Save ${formatPaise(amountPaise)}"
    }

    HeroPage(
        scrollState = scrollState,
        sheetGap = 22.dp,
        hero = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isEdit) "Edit entry" else "New entry",
                    style = KhataType.title40,
                    color = c.onHero,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isEdit && loadedExisting != null) {
                        RoundIconButton(
                            iconRes = R.drawable.ic_k_trash,
                            contentDescription = "Delete entry",
                            onClick = { showDelete = true },
                            onHero = true,
                        )
                    }
                    RoundIconButton(
                        iconRes = R.drawable.ic_k_x,
                        contentDescription = "Close",
                        onClick = requestClose,
                        onHero = true,
                    )
                }
            }

            KhataSegmented(
                options = listOf("Expense", "You gave", "You got"),
                selectedIndex = when (type) {
                    EntryType.EXPENSE -> 0
                    EntryType.GAVE -> 1
                    EntryType.GOT -> 2
                },
                onSelect = { idx ->
                    val next = EntryType.entries[idx]
                    typeName = next.name
                    personError = null
                    if (!userPickedCategory) {
                        selectedCategory = if (next == EntryType.EXPENSE) "Food & Dining" else "General"
                    }
                },
                onHero = true,
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicTextField(
                    value = amountText,
                    onValueChange = { amountText = sanitizeAmountInput(it) },
                    singleLine = true,
                    textStyle = scaledStyle(KhataType.hero80).copy(
                        color = c.onHero,
                        textAlign = TextAlign.Center,
                    ),
                    cursorBrush = SolidColor(c.onHero),
                    visualTransformation = RupeeInputTransformation(FontWeight.SemiBold),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(amountFocus),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                            if (amountText.isEmpty()) {
                                MoneyText(
                                    text = "₹0",
                                    style = KhataType.hero80,
                                    color = c.onHeroMuted,
                                )
                            }
                            inner()
                        }
                    },
                )
            }

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clip(CircleShape)
                        .background(c.heroControl)
                        .clickable(role = Role.Button) { showWhen = true }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    KhataIcon(resId = R.drawable.ic_k_cal, size = 18.dp, tint = c.onHero)
                    Text(
                        text = formatRelativeDate(timestampMs),
                        style = KhataType.label15.copy(fontWeight = FontWeight.SemiBold),
                        color = c.onHero,
                    )
                }
            }
        },
        sheet = {
            // Person row
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (selectedPhone != null && !personDisplayName.isNullOrBlank()) {
                        KhataAvatar(name = personDisplayName, size = 46.dp)
                    } else {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(c.soft),
                            contentAlignment = Alignment.Center,
                        ) {
                            KhataIcon(resId = R.drawable.ic_k_userplus, size = 20.dp, tint = c.ink)
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (type == EntryType.EXPENSE) "With, optional" else "With",
                            style = KhataType.label14,
                            color = c.muted,
                        )
                        Text(
                            text = personDisplayName ?: if (type == EntryType.EXPENSE) "No one" else "Choose a person",
                            style = KhataType.row17.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selectedPhone != null) c.ink else c.muted,
                        )
                    }
                    if (type == EntryType.EXPENSE && selectedPhone != null) {
                        RoundIconButton(
                            iconRes = R.drawable.ic_k_x,
                            contentDescription = "Clear person",
                            onClick = { selectedPhone = null },
                            onHero = false,
                        )
                    }
                    TextLink(
                        label = if (selectedPhone != null) "Change" else "Choose",
                        onClick = onPickContact,
                    )
                }
                if (personError != null) {
                    Text(personError!!, style = KhataType.label14, color = c.debit)
                }
            }

            // Account row
            if (accounts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (type == EntryType.GOT) "Received in" else "Paid from",
                        style = KhataType.label14,
                        color = c.muted,
                    )
                    if (accounts.size <= 3) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            accounts.forEach { acc ->
                                AccountTile(
                                    name = acc.name,
                                    type = acc.type,
                                    selected = selectedAccount == acc.name,
                                    onClick = { selectedAccount = acc.name },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            accounts.forEach { acc ->
                                AccountTile(
                                    name = acc.name,
                                    type = acc.type,
                                    selected = selectedAccount == acc.name,
                                    onClick = { selectedAccount = acc.name },
                                    modifier = Modifier.width(114.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Category chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Category", style = KhataType.label14, color = c.muted)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    orderedCatNames.forEach { catName ->
                        KhataChip(
                            label = categoryChipLabel(catName),
                            selected = selectedCategory == catName,
                            onClick = {
                                selectedCategory = catName
                                userPickedCategory = true
                            },
                        )
                    }
                }
            }

            // Note
            KhataField(
                label = "Note",
                value = note,
                onValueChange = { note = it },
                placeholder = "What was this for?",
                maxLength = 120,
            )

            // Split equally (new entry, Expense or You gave)
            if (showSplit) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Split equally", style = KhataType.row17, color = c.ink)
                            Text("Divide this between people", style = KhataType.label14, color = c.muted)
                        }
                        KhataToggle(checked = isSplit, onCheckedChange = { isSplit = it })
                    }
                    if (isSplit) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("People, including you", style = KhataType.body16, color = c.ink)
                            KhataStepper(
                                value = splitCount,
                                min = 2,
                                max = 20,
                                onValueChange = { splitCount = it },
                            )
                        }
                        if (splitResult != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(c.soft)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                KhataIcon(resId = R.drawable.ic_k_info, size = 18.dp, tint = c.ink)
                                MoneyText(
                                    text = splitResult.summary,
                                    style = KhataType.label15,
                                    color = c.ink,
                                    maxLines = 3,
                                )
                            }
                        }
                    }
                }
            } else if (isEdit && loadedExisting?.isSplit == true) {
                Text(
                    text = "This entry came from a split",
                    style = KhataType.label14,
                    color = c.muted,
                )
            }

            // Main save button
            MainButton(
                label = saveLabel,
                enabled = canSave,
                onClick = {
                    if ((type == EntryType.GAVE || type == EntryType.GOT) && selectedPhone == null) {
                        personError = if (type == EntryType.GAVE) {
                            "Pick who you gave it to."
                        } else {
                            "Pick who you got it from."
                        }
                        scope.launch { scrollState.animateScrollTo(0) }
                        return@MainButton
                    }
                    saving = true
                    scope.launch {
                        val ok = vm.save(
                            editingId = editingId,
                            type = type,
                            amountPaise = amountPaise,
                            contactPhone = selectedPhone,
                            category = selectedCategory,
                            accountName = selectedAccount.ifBlank { "Cash" },
                            note = note,
                            timestamp = timestampMs,
                            isSplit = if (isEdit) (loadedExisting?.isSplit == true) else isSplit,
                            splitCount = splitCount,
                        )
                        saving = false
                        if (ok) {
                            onSaved("Entry saved")
                        }
                    }
                },
            )
        },
    )

    if (showWhen) {
        val currentDt = Instant.ofEpochMilli(timestampMs).atZone(ZoneId.systemDefault()).toLocalDateTime()
        WhenSheet(
            initialDateTime = currentDt,
            onApply = { dt ->
                timestampMs = dt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                showWhen = false
            },
            onDismiss = { showWhen = false },
        )
    }

    if (showDelete && loadedExisting != null) {
        val e = loadedExisting!!
        KhataSheet(onDismiss = { showDelete = false }) {
            Text("Delete this entry?", style = KhataType.sheet24, color = c.ink)
            MoneyText(
                text = "${formatPaise(e.amountPaise)}${if (e.note.isNotBlank()) ", ${e.note}" else ""}. Balances update straight away and this cannot be undone.",
                style = KhataType.body16,
                color = c.muted,
                maxLines = 4,
            )
            DangerButton(
                label = "Delete entry",
                onClick = {
                    showDelete = false
                    scope.launch {
                        vm.delete(e)
                        onSaved("Entry deleted")
                    }
                },
            )
            MainButton(label = "Keep it", onClick = { showDelete = false })
        }
    }

    if (showDiscard) {
        KhataSheet(onDismiss = { showDiscard = false }) {
            Text("Leave without saving?", style = KhataType.sheet24, color = c.ink)
            Text("What you typed will be lost.", style = KhataType.body16, color = c.muted)
            DangerButton(
                label = "Leave",
                onClick = {
                    showDiscard = false
                    onBack()
                },
            )
            MainButton(label = "Keep editing", onClick = { showDiscard = false })
        }
    }
}
