package com.example.khata.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.khata.R
import com.example.khata.data.hasDuplicateAccountName
import com.example.khata.domain.formatMinus
import com.example.khata.domain.formatPaiseForInput
import com.example.khata.domain.parseSignedRupeesToPaise
import com.example.khata.domain.sanitizeSignedAmountInput
import com.example.khata.ui.components.ACCOUNT_PRESETS
import com.example.khata.ui.components.ACCOUNT_TYPES
import com.example.khata.ui.components.AccountIcon
import com.example.khata.ui.components.DangerButton
import com.example.khata.ui.components.HeroPage
import com.example.khata.ui.components.KhataChip
import com.example.khata.ui.components.KhataField
import com.example.khata.ui.components.KhataSheet
import com.example.khata.ui.components.MainButton
import com.example.khata.ui.components.PreviewCard
import com.example.khata.ui.components.RoundIconButton
import com.example.khata.ui.components.SoftButton
import com.example.khata.ui.components.TextLink
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.KhataType
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AccountEditScreen(
    editId: Long? = null,
    onBack: () -> Unit,
    onOpenMonthly: () -> Unit = {},
    onSaved: (String) -> Unit,
    vm: SettingsViewModel = hiltViewModel(),
) {
    val scope = rememberCoroutineScope()
    val accounts by vm.accountsList.collectAsState()
    val editing = remember(accounts, editId) { accounts.firstOrNull { it.id == editId } }
    val isEdit = editing != null
    val c = Khata.colors

    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("BANK") }
    var openingText by remember { mutableStateOf("") }
    var initialized by remember { mutableStateOf(false) }
    var showAllPresets by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var showDelete by remember { mutableStateOf(false) }
    var inUseCount by remember { mutableStateOf(0) }

    LaunchedEffect(editing) {
        if (!initialized && editing != null) {
            name = editing.name
            type = editing.type
            openingText = when {
                editing.openingBalancePaise == 0L -> ""
                editing.openingBalancePaise < 0L -> "-${formatPaiseForInput(-editing.openingBalancePaise)}"
                else -> formatPaiseForInput(editing.openingBalancePaise)
            }
            initialized = true
        }
    }

    val openingPaise = parseSignedRupeesToPaise(openingText)
    val presetsToShow = if (showAllPresets) ACCOUNT_PRESETS else ACCOUNT_PRESETS.take(6)

    HeroPage(
        sheetGap = 20.dp,
        hero = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isEdit) "Edit account" else "Add account",
                    style = KhataType.title40,
                    color = c.onHero,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isEdit && accounts.size > 1) {
                        RoundIconButton(
                            iconRes = R.drawable.ic_k_trash,
                            contentDescription = "Delete account",
                            onClick = {
                                scope.launch {
                                    inUseCount = vm.countRulesUsingAccount(editing!!.name)
                                    showDelete = true
                                }
                            },
                            onHero = true,
                        )
                    }
                    RoundIconButton(
                        iconRes = R.drawable.ic_k_x,
                        contentDescription = "Close",
                        onClick = onBack,
                        onHero = true,
                    )
                }
            }

            PreviewCard(
                title = name.trim().ifBlank { "Account name" },
                subtitle = "Started at ${formatMinus(openingPaise)}",
                leading = {
                    AccountIcon(
                        accountName = name.trim().ifBlank { type },
                        accountType = type,
                        size = 48.dp,
                    )
                },
            )
        },
        sheet = {
            if (!isEdit) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Pick a bank or source", style = KhataType.label14, color = c.muted)
                        if (ACCOUNT_PRESETS.size > 6) {
                            TextLink(
                                label = if (showAllPresets) "Show less" else "Show all",
                                onClick = { showAllPresets = !showAllPresets },
                            )
                        }
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        presetsToShow.forEach { preset ->
                            KhataChip(
                                label = preset.name,
                                selected = name.equals(preset.name, ignoreCase = true),
                                onClick = {
                                    name = preset.name
                                    type = preset.type
                                    nameError = null
                                },
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Type", style = KhataType.label14, color = c.muted)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ACCOUNT_TYPES.forEach { (code, label) ->
                        KhataChip(
                            label = label,
                            selected = type.equals(code, ignoreCase = true),
                            onClick = { type = code },
                        )
                    }
                }
            }

            KhataField(
                label = "Name",
                value = name,
                onValueChange = {
                    name = it
                    nameError = null
                },
                placeholder = "SBI Bank",
                error = nameError,
            )

            KhataField(
                label = "Starting balance",
                value = openingText,
                onValueChange = { openingText = sanitizeSignedAmountInput(it) },
                placeholder = "0",
                helperText = "You can start with a minus sign (e.g. -5000).",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )

            MainButton(
                label = if (isEdit) "Save changes" else "Add account",
                onClick = {
                    val clean = name.trim()
                    if (clean.isEmpty()) {
                        nameError = "Enter a name."
                        return@MainButton
                    }
                    if (hasDuplicateAccountName(accounts, clean, excludeId = editing?.id)) {
                        nameError = "You already have an account called $clean."
                        return@MainButton
                    }
                    if (editing != null) {
                        vm.updateAccount(editing, clean, type, openingPaise)
                        onSaved("Account updated")
                    } else {
                        vm.addAccount(clean, type, openingPaise)
                        onSaved("Account added")
                    }
                },
            )
        },
    )

    if (showDelete && editing != null) {
        KhataSheet(onDismiss = { showDelete = false }) {
            if (inUseCount > 0) {
                val unit = if (inUseCount == 1) "entry uses" else "entries use"
                Text("${editing.name} is in use", style = KhataType.sheet24, color = c.ink)
                Text(
                    "$inUseCount monthly $unit this account. Change that first.",
                    style = KhataType.body16,
                    color = c.muted,
                )
                MainButton(
                    label = "Open monthly entries",
                    onClick = {
                        showDelete = false
                        onOpenMonthly()
                    },
                )
                SoftButton(label = "Not now", onClick = { showDelete = false })
            } else {
                Text("Delete ${editing.name}?", style = KhataType.sheet24, color = c.ink)
                Text(
                    "Entries that used ${editing.name} are kept, but this balance leaves your total. This cannot be undone.",
                    style = KhataType.body16,
                    color = c.muted,
                )
                DangerButton(
                    label = "Delete account",
                    onClick = {
                        showDelete = false
                        vm.deleteAccount(editing.id)
                        onSaved("Account deleted")
                    },
                )
                MainButton(label = "Keep it", onClick = { showDelete = false })
            }
        }
    }
}
