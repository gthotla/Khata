package com.example.khata.ui.ledger

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.khata.R
import com.example.khata.data.AccountEntity
import com.example.khata.domain.formatPaise
import com.example.khata.ui.components.AccountTile
import com.example.khata.ui.components.DangerButton
import com.example.khata.ui.components.KhataSheet
import com.example.khata.ui.components.MainButton
import com.example.khata.ui.components.MoneyText
import com.example.khata.ui.components.NavRow
import com.example.khata.ui.components.SoftButton
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.KhataType
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerMenuSheet(
    hasBalance: Boolean,
    isSavedContact: Boolean,
    onRemind: () -> Unit,
    onExport: () -> Unit,
    onEditContact: () -> Unit,
    onRemoveContact: () -> Unit,
    onAddToContacts: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = Khata.colors
    KhataSheet(onDismiss = onDismiss) {
        Text("Options", style = KhataType.sheet24, color = c.ink)
        if (hasBalance) {
            NavRow(
                title = "Send a reminder",
                iconRes = R.drawable.ic_k_bell,
                showChevron = false,
                onClick = { onDismiss(); onRemind() },
            )
            HorizontalDivider(color = c.line)
        }
        NavRow(
            title = "Share statement",
            iconRes = R.drawable.ic_k_file,
            showChevron = false,
            onClick = { onDismiss(); onExport() },
        )
        HorizontalDivider(color = c.line)
        if (isSavedContact) {
            NavRow(
                title = "Edit contact",
                iconRes = R.drawable.ic_k_pencil,
                showChevron = false,
                onClick = { onDismiss(); onEditContact() },
            )
            HorizontalDivider(color = c.line)
            NavRow(
                title = "Remove contact",
                iconRes = R.drawable.ic_k_trash,
                showChevron = false,
                onClick = { onDismiss(); onRemoveContact() },
            )
        } else {
            NavRow(
                title = "Add to contacts",
                iconRes = R.drawable.ic_k_userplus,
                showChevron = false,
                onClick = { onDismiss(); onAddToContacts() },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerExportSheet(
    name: String,
    onPdf: () -> Unit,
    onPlainText: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = Khata.colors
    KhataSheet(onDismiss = onDismiss) {
        Text("Share statement", style = KhataType.sheet24, color = c.ink)
        Text(
            "Export your full history with $name.",
            style = KhataType.body16,
            color = c.muted,
        )
        NavRow(
            title = "PDF statement",
            subtitle = "Structured A4 summary with running balance",
            iconRes = R.drawable.ic_k_file,
            onClick = { onDismiss(); onPdf() },
        )
        HorizontalDivider(color = c.line)
        NavRow(
            title = "Plain text",
            subtitle = "Share quickly in WhatsApp or Messages",
            iconRes = R.drawable.ic_k_note,
            onClick = { onDismiss(); onPlainText() },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerSettleSheet(
    name: String,
    netPaise: Long,
    accounts: List<AccountEntity>,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = Khata.colors
    val theyOwe = netPaise > 0L
    val amt = formatPaise(abs(netPaise))
    var selectedAccount by remember(accounts) {
        mutableStateOf(accounts.firstOrNull()?.name ?: "Cash")
    }

    KhataSheet(onDismiss = onDismiss) {
        Text("Mark as settled?", style = KhataType.sheet24, color = c.ink)
        MoneyText(
            text = if (theyOwe) {
                "Records $amt received from $name today. The balance becomes zero."
            } else {
                "Records $amt paid to $name today. The balance becomes zero."
            },
            style = KhataType.body16,
            color = c.muted,
            maxLines = 4,
        )
        if (accounts.isNotEmpty()) {
            Text(
                text = if (theyOwe) "Received in" else "Paid from",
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
        MainButton(
            label = "Record $amt",
            onClick = { onConfirm(selectedAccount) },
        )
        SoftButton(
            label = "Not now",
            onClick = onDismiss,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoveContactSheet(
    name: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = Khata.colors
    val first = name.substringBefore(" ")
    KhataSheet(onDismiss = onDismiss) {
        Text("Remove $name?", style = KhataType.sheet24, color = c.ink)
        Text(
            "Your entries with $first are kept and still count. You can add this contact again later.",
            style = KhataType.body16,
            color = c.muted,
        )
        DangerButton(label = "Remove contact", onClick = onConfirm)
        MainButton(label = "Keep contact", onClick = onDismiss)
    }
}
