package com.example.khata.ui.ledger

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.khata.R
import com.example.khata.data.EntryEntity
import com.example.khata.data.EntryType
import com.example.khata.domain.dialPhoneSafe
import com.example.khata.domain.formatLedgerDate
import com.example.khata.domain.formatPaise
import com.example.khata.domain.formatSigned
import com.example.khata.domain.sendPaymentReminder
import com.example.khata.domain.sharePdfStatement
import com.example.khata.ui.components.AutoFitMoneyText
import com.example.khata.ui.components.CategoryIconView
import com.example.khata.ui.components.EmptyState
import com.example.khata.ui.components.HeroPage
import com.example.khata.ui.components.HeroPill
import com.example.khata.ui.components.KhataAvatar
import com.example.khata.ui.components.KhataIcon
import com.example.khata.ui.components.MainButton
import com.example.khata.ui.components.MoneyText
import com.example.khata.ui.components.RoundIconButton
import com.example.khata.ui.components.SoftButton
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.KhataType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.launch

private val ledgerMonthFmt = SimpleDateFormat("MMMM yyyy", Locale.US)

@Composable
fun LedgerScreen(
    phone: String,
    onBack: () -> Unit = {},
    onOpenEntry: (EntryType, String) -> Unit = { _, _ -> },
    onEditEntry: (Long) -> Unit = {},
    onOpenPay: (String) -> Unit = {},
    onEditContact: (String) -> Unit = {},
    onAddToContacts: (String) -> Unit = {},
    onShowSnack: (String) -> Unit = {},
    vm: LedgerViewModel = hiltViewModel(),
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(phone) { vm.load(phone) }

    val contact by vm.contact.collectAsState()
    val rows by vm.rows.collectAsState()
    val accounts by vm.accounts.collectAsState()
    val running by vm.running.collectAsState()

    var showMenu by remember { mutableStateOf(false) }
    var showExport by remember { mutableStateOf(false) }
    var showSettle by remember { mutableStateOf(false) }
    var showRemove by remember { mutableStateOf(false) }

    val c = Khata.colors
    val name = vm.displayName(phone)
    val displayPhone = vm.displayPhone(phone)
    val firstName = name.substringBefore(" ")
    val net = vm.netPaise()

    val sendReminder: () -> Unit = {
        val msg = if (net > 0L) {
            "Hi $firstName, quick reminder that ${formatPaise(net)} is pending on Khata."
        } else {
            "Hi $firstName, I'll settle ${formatPaise(-net)} soon."
        }
        sendPaymentReminder(ctx, phone, msg)
    }

    val exportPlainText: () -> Unit = {
        val header = when {
            net > 0L -> "$name owes you ${formatPaise(net)}"
            net < 0L -> "You owe $name ${formatPaise(-net)}"
            else -> "Settled up with $name"
        }
        val body = rows.sortedByDescending { it.timestamp }.joinToString("\n") { e ->
            val verb = when (e.type) {
                EntryType.GAVE -> "You gave"
                EntryType.GOT -> "You got"
                EntryType.EXPENSE -> "Your expense"
            }
            "${formatLedgerDate(e.timestamp)} · $verb ${formatPaise(e.amountPaise)}${if (e.note.isNotBlank()) " (${e.note})" else ""}"
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "Khata statement — $name\n$header\n\n$body")
        }
        runCatching { ctx.startActivity(Intent.createChooser(intent, "Share statement")) }
    }

    val exportPdf: () -> Unit = {
        scope.launch {
            val safeName = name.replace(Regex("[^A-Za-z0-9]+"), "-").trim('-').ifEmpty { "contact" }
            val summary = when {
                net > 0L -> "Owes you ${formatPaise(net)}"
                net < 0L -> "You owe ${formatPaise(-net)}"
                else -> "Settled up"
            }
            val lines = rows.sortedByDescending { it.timestamp }.map { e ->
                val verb = when (e.type) {
                    EntryType.GAVE -> "You gave"
                    EntryType.GOT -> "You got"
                    EntryType.EXPENSE -> "Your expense"
                }
                "${formatLedgerDate(e.timestamp)} · $verb ${formatPaise(e.amountPaise)}${if (e.note.isNotBlank()) " — ${e.note}" else ""}"
            }
            val ok = runCatching {
                sharePdfStatement(
                    context = ctx,
                    fileName = "khata-statement-$safeName.pdf",
                    title = "Khata statement — $name",
                    subtitle = "$summary, $displayPhone",
                    summaryLines = listOf(summary, "${rows.size} entries"),
                    rows = lines,
                )
            }.isSuccess
            if (!ok) onShowSnack("Couldn't make the file. Try again.")
        }
    }

    HeroPage(
        sheetGap = 18.dp,
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.sheet)
                    .navigationBarsPadding(),
            ) {
                HorizontalDivider(thickness = 1.dp, color = c.line)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MainButton(
                        label = "You gave",
                        iconRes = R.drawable.ic_k_up,
                        onClick = { onOpenEntry(EntryType.GAVE, phone) },
                        modifier = Modifier.weight(1f),
                    )
                    SoftButton(
                        label = "You got",
                        iconRes = R.drawable.ic_k_down,
                        onClick = { onOpenEntry(EntryType.GOT, phone) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
        hero = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundIconButton(
                    iconRes = R.drawable.ic_k_back,
                    contentDescription = "Back",
                    onClick = onBack,
                    onHero = true,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RoundIconButton(
                        iconRes = R.drawable.ic_k_phone,
                        contentDescription = "Call $name",
                        onClick = { dialPhoneSafe(ctx, displayPhone) },
                        onHero = true,
                    )
                    RoundIconButton(
                        iconRes = R.drawable.ic_k_dots,
                        contentDescription = "More options",
                        onClick = { showMenu = true },
                        onHero = true,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                KhataAvatar(name = name, size = 56.dp, onHero = true)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = name,
                        style = KhataType.title36,
                        color = c.onHero,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(text = displayPhone, style = KhataType.label14, color = c.onHeroMuted)
                }
            }

            val balLabel = when {
                net > 0L -> "Owes you"
                net < 0L -> "You owe"
                rows.isNotEmpty() -> "Settled up"
                else -> "Nothing between you yet"
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(balLabel, style = KhataType.label14, color = c.onHeroMuted)
                if (rows.isNotEmpty()) {
                    AutoFitMoneyText(
                        text = formatPaise(abs(net)),
                        style = KhataType.hero72,
                        color = c.onHero,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            when {
                net > 0L -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HeroPill(
                            label = "Remind",
                            iconRes = R.drawable.ic_k_bell,
                            primary = true,
                            onClick = sendReminder,
                            modifier = Modifier.weight(1f),
                        )
                        HeroPill(
                            label = "Settle",
                            iconRes = R.drawable.ic_k_check,
                            onClick = { showSettle = true },
                            modifier = Modifier.weight(1f),
                        )
                        HeroPill(
                            label = "Export",
                            iconRes = R.drawable.ic_k_file,
                            onClick = { showExport = true },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                net < 0L -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MainButton(
                            label = "Settle via UPI",
                            iconRes = R.drawable.ic_k_send,
                            onHero = true,
                            onClick = { onOpenPay(phone) },
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HeroPill(
                                label = "Message",
                                iconRes = R.drawable.ic_k_send,
                                onClick = sendReminder,
                                modifier = Modifier.weight(1f),
                            )
                            HeroPill(
                                label = "Mark settled",
                                iconRes = R.drawable.ic_k_check,
                                onClick = { showSettle = true },
                                modifier = Modifier.weight(1.2f),
                            )
                            HeroPill(
                                label = "Export",
                                iconRes = R.drawable.ic_k_file,
                                onClick = { showExport = true },
                                modifier = Modifier.weight(0.9f),
                            )
                        }
                    }
                }
                rows.isNotEmpty() -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeroPill(
                            label = "Export",
                            iconRes = R.drawable.ic_k_file,
                            onClick = { showExport = true },
                        )
                    }
                }
            }
        },
        sheet = {
            if (rows.isEmpty()) {
                EmptyState(
                    iconRes = R.drawable.ic_k_wallet,
                    title = "No entries yet",
                    body = "Tap You gave or You got below to start this ledger with $firstName.",
                )
            } else {
                val grouped = remember(rows) {
                    rows.sortedWith(compareByDescending<EntryEntity> { it.timestamp }.thenByDescending { it.id })
                        .groupBy { ledgerMonthFmt.format(Date(it.timestamp)) }
                }
                grouped.forEach { (monthTitle, monthRows) ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(monthTitle, style = KhataType.section16, color = c.ink)
                        monthRows.forEachIndexed { idx, entry ->
                            val balAfter = running[entry.id] ?: 0L
                            LedgerEntryItem(
                                entry = entry,
                                balAfter = balAfter,
                                onClick = { onEditEntry(entry.id) },
                            )
                            if (idx < monthRows.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = c.line.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }
        },
    )

    if (showMenu) {
        LedgerMenuSheet(
            hasBalance = net != 0L,
            isSavedContact = contact != null,
            onRemind = sendReminder,
            onExport = { showExport = true },
            onEditContact = { onEditContact(phone) },
            onRemoveContact = { showRemove = true },
            onAddToContacts = { onAddToContacts(phone) },
            onDismiss = { showMenu = false },
        )
    }

    if (showExport) {
        LedgerExportSheet(
            name = name,
            onPdf = exportPdf,
            onPlainText = exportPlainText,
            onDismiss = { showExport = false },
        )
    }

    if (showSettle && net != 0L) {
        LedgerSettleSheet(
            name = name,
            netPaise = net,
            accounts = accounts,
            onConfirm = { accName ->
                showSettle = false
                vm.settleAll(phoneFallback = phone, accountName = accName) {
                    onShowSnack("Settled with $name")
                }
            },
            onDismiss = { showSettle = false },
        )
    }

    if (showRemove) {
        RemoveContactSheet(
            name = name,
            onConfirm = {
                showRemove = false
                scope.launch {
                    vm.deleteContact(phone)
                    onShowSnack("$name removed")
                    onBack()
                }
            },
            onDismiss = { showRemove = false },
        )
    }
}

@Composable
private fun LedgerEntryItem(
    entry: EntryEntity,
    balAfter: Long,
    onClick: () -> Unit,
) {
    val c = Khata.colors
    val isExpense = entry.type == EntryType.EXPENSE
    val isGot = entry.type == EntryType.GOT
    val title = entry.note.ifBlank {
        when (entry.type) {
            EntryType.EXPENSE -> entry.category
            EntryType.GAVE -> "You gave"
            EntryType.GOT -> "You got"
        }
    }
    val sub = if (isExpense) {
        "${formatLedgerDate(entry.timestamp)} · Your expense"
    } else {
        "${formatLedgerDate(entry.timestamp)} · ${entry.accountName}"
    }
    val amtText = if (isGot) formatSigned(entry.amountPaise) else formatSigned(-entry.amountPaise)
    val balText = when {
        balAfter > 0L -> "Balance ${formatPaise(balAfter)}"
        balAfter < 0L -> "You owe ${formatPaise(-balAfter)}"
        else -> "Settled up"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(c.soft),
            contentAlignment = Alignment.Center,
        ) {
            if (isExpense) {
                CategoryIconView(name = entry.category, icon = null, size = 20.dp, tint = c.ink)
            } else {
                KhataIcon(
                    resId = if (isGot) R.drawable.ic_k_down else R.drawable.ic_k_up,
                    size = 18.dp,
                    tint = c.ink,
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = KhataType.row17,
                color = c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = sub,
                style = KhataType.label14,
                color = c.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            MoneyText(
                text = amtText,
                style = KhataType.amount17,
                color = if (isGot) c.credit else c.ink,
            )
            if (!isExpense) {
                MoneyText(
                    text = balText,
                    style = KhataType.label14,
                    color = c.muted,
                )
            }
        }
    }
}
