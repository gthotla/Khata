package com.example.khata.ui.settings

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.khata.R
import com.example.khata.data.EntryType
import com.example.khata.domain.categoryChipLabel
import com.example.khata.domain.currentMonthKey
import com.example.khata.domain.formatPaise
import com.example.khata.domain.formatPaiseForInput
import com.example.khata.domain.isRuleDue
import com.example.khata.domain.nextRuleDate
import com.example.khata.domain.parseRupeesToPaise
import com.example.khata.domain.sanitizeAmountInput
import com.example.khata.domain.sortCategoriesForPicker
import com.example.khata.ui.components.AccountTile
import com.example.khata.ui.components.DangerButton
import com.example.khata.ui.components.EmptyState
import com.example.khata.ui.components.HeroPage
import com.example.khata.ui.components.KhataChip
import com.example.khata.ui.components.KhataField
import com.example.khata.ui.components.KhataSheet
import com.example.khata.ui.components.KhataStepper
import com.example.khata.ui.components.MainButton
import com.example.khata.ui.components.MoneyText
import com.example.khata.ui.components.RoundIconButton
import com.example.khata.ui.components.SoftButton
import com.example.khata.ui.components.TextLink
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.KhataType
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun MonthlyEntriesScreen(
    onBack: () -> Unit,
    onAddRule: () -> Unit,
    onEditRule: (Long) -> Unit,
    onShowSnack: (String) -> Unit,
    vm: SettingsViewModel = hiltViewModel(),
) {
    val scope = rememberCoroutineScope()
    val rules by vm.rules.collectAsState()
    val c = Khata.colors
    val today = remember { LocalDate.now() }
    val dueCount = remember(rules, today) { rules.count { isRuleDue(it, today) } }
    val nextDate = remember(rules, today) { rules.map { nextRuleDate(it, today) }.minOrNull() }

    HeroPage(
        sheetGap = 18.dp,
        hero = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundIconButton(iconRes = R.drawable.ic_k_back, contentDescription = "Back", onClick = onBack, onHero = true)
                RoundIconButton(iconRes = R.drawable.ic_k_plus, contentDescription = "New monthly entry", onClick = onAddRule, onHero = true)
            }
            Text("Monthly entries", style = KhataType.title40, color = c.onHero)
            Text(
                text = if (rules.isEmpty()) "Automate rent, salary or bills" else "${rules.size} active",
                style = KhataType.label14,
                color = c.onHeroMuted,
            )
        },
        sheet = {
            if (rules.isEmpty()) {
                EmptyState(
                    iconRes = R.drawable.ic_k_repeat,
                    title = "No monthly entries",
                    body = "Add rent, salary or bills once and Khata adds them each month.",
                    action = { MainButton(label = "Add monthly entry", iconRes = R.drawable.ic_k_plus, onClick = onAddRule) },
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.soft)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (dueCount > 0) "$dueCount ${if (dueCount == 1) "entry is" else "entries are"} due" else "Nothing is due today",
                            style = KhataType.row17,
                            color = c.ink,
                        )
                        val sub = if (dueCount > 0) {
                            "Tap to add it now"
                        } else if (nextDate != null) {
                            "Next one: ${nextDate.dayOfMonth} ${nextDate.month.getDisplayName(TextStyle.FULL, Locale.US)}"
                        } else {
                            "All caught up"
                        }
                        Text(sub, style = KhataType.label14, color = c.muted)
                    }
                    TextLink(
                        label = if (dueCount > 0) "Add now" else "Check now",
                        onClick = {
                            scope.launch {
                                val posted = vm.postDueRulesNow()
                                onShowSnack(
                                    if (posted > 0) "$posted ${if (posted == 1) "entry" else "entries"} added"
                                    else "Nothing due today"
                                )
                            }
                        },
                    )
                }

                rules.forEachIndexed { idx, rule ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clickable(role = Role.Button) { onEditRule(rule.id) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(rule.note.ifBlank { rule.category }, style = KhataType.row17, color = c.ink)
                            Text("${rule.category} · ${rule.accountName}", style = KhataType.label14, color = c.muted)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            MoneyText(text = formatPaise(rule.amountPaise), style = KhataType.amount17, color = c.ink)
                            Text("Day ${rule.dayOfMonth}", style = KhataType.label14, color = c.muted)
                        }
                    }
                    if (idx < rules.lastIndex) HorizontalDivider(color = c.line.copy(alpha = 0.6f))
                }
                MainButton(label = "Add monthly entry", iconRes = R.drawable.ic_k_plus, onClick = onAddRule)
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MonthlyRuleEditScreen(
    editId: Long? = null,
    onBack: () -> Unit,
    onSaved: (String) -> Unit,
    vm: SettingsViewModel = hiltViewModel(),
) {
    val scope = rememberCoroutineScope()
    val rules by vm.rules.collectAsState()
    val categories by vm.cats.collectAsState()
    val accounts by vm.accountsList.collectAsState()
    val editing = remember(rules, editId) { rules.firstOrNull { it.id == editId } }
    val isEdit = editing != null
    val c = Khata.colors

    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Housing & Rent") }
    var selectedAccount by remember { mutableStateOf("") }
    var dayOfMonth by remember { mutableIntStateOf(1) }
    var initialized by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var showAddNowPrompt by remember { mutableStateOf(false) }

    LaunchedEffect(editing) {
        if (!initialized && editing != null) {
            amountText = formatPaiseForInput(editing.amountPaise)
            note = editing.note
            selectedCategory = editing.category
            selectedAccount = editing.accountName
            dayOfMonth = editing.dayOfMonth
            initialized = true
        }
    }
    LaunchedEffect(accounts) {
        if (selectedAccount.isBlank() && accounts.isNotEmpty()) {
            selectedAccount = accounts.first().name
        }
    }

    val amountPaise = parseRupeesToPaise(amountText)
    val orderedCats = remember(categories) { sortCategoriesForPicker(categories.map { it.name }) }

    HeroPage(
        sheetGap = 20.dp,
        hero = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (isEdit) "Edit monthly entry" else "New monthly entry", style = KhataType.title36, color = c.onHero)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isEdit) {
                        RoundIconButton(iconRes = R.drawable.ic_k_trash, contentDescription = "Delete", onClick = { showDelete = true }, onHero = true)
                    }
                    RoundIconButton(iconRes = R.drawable.ic_k_x, contentDescription = "Close", onClick = onBack, onHero = true)
                }
            }
        },
        sheet = {
            KhataField(
                label = "Amount",
                value = amountText,
                onValueChange = { amountText = sanitizeAmountInput(it) },
                placeholder = "12000",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            KhataField(
                label = "Note",
                value = note,
                onValueChange = { note = it },
                placeholder = "Monthly rent",
                maxLength = 120,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Day of the month", style = KhataType.row17, color = c.ink)
                KhataStepper(value = dayOfMonth, min = 1, max = 28, onValueChange = { dayOfMonth = it })
            }
            if (accounts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Paid from", style = KhataType.label14, color = c.muted)
                    if (accounts.size <= 3) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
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
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Category", style = KhataType.label14, color = c.muted)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    orderedCats.forEach { catName ->
                        KhataChip(
                            label = categoryChipLabel(catName),
                            selected = selectedCategory == catName,
                            onClick = { selectedCategory = catName },
                        )
                    }
                }
            }
            MainButton(
                label = if (isEdit) "Save changes" else "Add monthly entry",
                enabled = amountPaise > 0L,
                onClick = {
                    val acc = selectedAccount.ifBlank { "Cash" }
                    if (editing != null) {
                        vm.updateRule(
                            editing.copy(
                                amountPaise = amountPaise,
                                category = selectedCategory,
                                accountName = acc,
                                note = note.trim(),
                                dayOfMonth = dayOfMonth,
                            )
                        )
                        onSaved("Monthly entry updated")
                    } else {
                        val today = LocalDate.now()
                        if (today.dayOfMonth >= dayOfMonth) {
                            showAddNowPrompt = true
                        } else {
                            vm.addRule(EntryType.EXPENSE, amountPaise, selectedCategory, acc, note, null, dayOfMonth)
                            onSaved("Monthly entry added")
                        }
                    }
                },
            )
        },
    )

    if (showAddNowPrompt) {
        val today = remember { LocalDate.now() }
        val monthName = today.month.getDisplayName(TextStyle.FULL, Locale.US)
        KhataSheet(onDismiss = { showAddNowPrompt = false }) {
            Text("Add this month's too?", style = KhataType.sheet24, color = c.ink)
            Text("Day $dayOfMonth has passed for $monthName.", style = KhataType.body16, color = c.muted)
            MainButton(
                label = "Add it now",
                onClick = {
                    showAddNowPrompt = false
                    scope.launch {
                        vm.addRule(EntryType.EXPENSE, amountPaise, selectedCategory, selectedAccount.ifBlank { "Cash" }, note, null, dayOfMonth)
                        vm.postDueRulesNow()
                        onSaved("Added for $monthName")
                    }
                },
            )
            SoftButton(
                label = "Start next month",
                onClick = {
                    showAddNowPrompt = false
                    vm.addRule(
                        EntryType.EXPENSE, amountPaise, selectedCategory, selectedAccount.ifBlank { "Cash" },
                        note, null, dayOfMonth, lastPostedMonth = currentMonthKey(today),
                    )
                    onSaved("Starts next month")
                },
            )
        }
    }

    if (showDelete && editing != null) {
        KhataSheet(onDismiss = { showDelete = false }) {
            Text("Stop this monthly entry?", style = KhataType.sheet24, color = c.ink)
            MoneyText(
                text = "${formatPaise(editing.amountPaise)}${if (editing.note.isNotBlank()) ", ${editing.note}" else ""}. Entries already added stay.",
                style = KhataType.body16,
                color = c.muted,
                maxLines = 3,
            )
            DangerButton(
                label = "Delete monthly entry",
                onClick = {
                    showDelete = false
                    vm.deleteRule(editing.id)
                    onSaved("Monthly entry deleted")
                },
            )
            MainButton(label = "Keep it", onClick = { showDelete = false })
        }
    }
}
