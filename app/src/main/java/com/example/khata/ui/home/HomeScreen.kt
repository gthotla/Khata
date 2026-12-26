package com.example.khata.ui.home

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.khata.R
import com.example.khata.data.EntryEntity
import com.example.khata.data.EntryType
import com.example.khata.domain.formatMinus
import com.example.khata.domain.formatPaise
import com.example.khata.domain.formatShortRelativeDay
import com.example.khata.domain.formatSigned
import com.example.khata.domain.percentOf
import com.example.khata.ui.components.AccountIcon
import com.example.khata.ui.components.AutoFitMoneyText
import com.example.khata.ui.components.CategoryIconView
import com.example.khata.ui.components.EmptyState
import com.example.khata.ui.components.EntryRow
import com.example.khata.ui.components.HeroPage
import com.example.khata.ui.components.HeroPill
import com.example.khata.ui.components.KhataAvatar
import com.example.khata.ui.components.KhataBar
import com.example.khata.ui.components.MainButton
import com.example.khata.ui.components.MoneyText
import com.example.khata.ui.components.RoundIconButton
import com.example.khata.ui.components.SoftButton
import com.example.khata.ui.components.TextLink
import com.example.khata.domain.sendPaymentReminder
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.KhataType
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun HomeScreen(
    onOpenContacts: (filter: String) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenLedger: (phone: String) -> Unit,
    onOpenEntry: (type: EntryType) -> Unit,
    onEditEntry: (id: Long) -> Unit,
    onOpenPay: (phone: String) -> Unit,
    onOpenBudget: () -> Unit,
    onOpenAddAccount: () -> Unit,
    onOpenEditAccount: (id: Long) -> Unit,
    onOpenNewContact: () -> Unit,
    onShowSnack: (String) -> Unit,
    bottomBar: @Composable () -> Unit,
    vm: HomeViewModel = hiltViewModel(),
) {
    val ctx = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(Unit) { vm.start() }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.onResume()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val monthSpend by vm.month.collectAsState()
    val toCollect by vm.gave.collectAsState()
    val toPay by vm.got.collectAsState()
    val oweMeCount by vm.gaveCount.collectAsState()
    val iOweCount by vm.gotCount.collectAsState()
    val debts by vm.debts.collectAsState()
    val recent by vm.recent.collectAsState()
    val accounts by vm.accounts.collectAsState()
    val budget by vm.budget.collectAsState()
    val hasContacts by vm.hasContacts.collectAsState()
    val hasPeopleEntries by vm.hasPeopleEntries.collectAsState()
    val todayKey by vm.todayKey.collectAsState()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            vm.sync { count ->
                onShowSnack(if (count > 0) "Synced $count contacts" else "No contacts found on this phone")
            }
        } else {
            onShowSnack("Contacts are off. You can still add people here.")
        }
    }

    val c = Khata.colors
    val monthName = todayKey.month.getDisplayName(TextStyle.FULL, Locale.US)

    HeroPage(
        bottomBar = bottomBar,
        hero = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "Khata", style = KhataType.bar20, color = c.onHero)
                RoundIconButton(
                    iconRes = R.drawable.ic_k_users,
                    contentDescription = "Contacts",
                    onClick = { onOpenContacts("all") },
                    onHero = true,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Spent in $monthName",
                    style = KhataType.label14,
                    color = c.onHeroMuted,
                )
                AutoFitMoneyText(
                    text = formatPaise(monthSpend),
                    style = KhataType.hero80,
                    color = c.onHero,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (budget > 0L) {
                val pct = percentOf(monthSpend, budget)
                val over = monthSpend > budget
                val diff = if (over) monthSpend - budget else budget - monthSpend
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KhataBar(
                        fraction = if (over) 1f else (monthSpend.toFloat() / budget.toFloat()),
                        onHero = true,
                        fillColor = if (over) c.onHeroDebit else c.onHero,
                        height = 6.dp,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MoneyText(
                            text = "$pct% of ${formatPaise(budget)}",
                            style = KhataType.label14,
                            color = c.onHeroMuted,
                        )
                        MoneyText(
                            text = if (over) "${formatPaise(diff)} over" else "${formatPaise(diff)} left",
                            style = KhataType.label14.copy(fontWeight = if (over) FontWeight.SemiBold else FontWeight.Normal),
                            color = if (over) c.onHeroDebit else c.onHeroMuted,
                        )
                    }
                }
            } else {
                TextLink(
                    label = "Set a monthly budget",
                    onClick = onOpenBudget,
                    onHero = true,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HeroPill(
                    label = "Expense",
                    iconRes = R.drawable.ic_k_plus,
                    primary = true,
                    onClick = { onOpenEntry(EntryType.EXPENSE) },
                    modifier = Modifier.weight(1f),
                )
                HeroPill(
                    label = "You gave",
                    iconRes = R.drawable.ic_k_up,
                    onClick = { onOpenEntry(EntryType.GAVE) },
                    modifier = Modifier.weight(1f),
                )
                HeroPill(
                    label = "You got",
                    iconRes = R.drawable.ic_k_down,
                    onClick = { onOpenEntry(EntryType.GOT) },
                    modifier = Modifier.weight(1f),
                )
            }
        },
        sheet = {
            // 1. You'll get / You owe split summary
            if (hasPeopleEntries) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(role = Role.Button) { onOpenContacts("owe_me") }
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        val label = if (oweMeCount > 0) {
                            val unit = if (oweMeCount == 1) "person" else "people"
                            "You'll get · $oweMeCount $unit"
                        } else {
                            "You'll get"
                        }
                        Text(text = label, style = KhataType.label14, color = c.muted, maxLines = 1)
                        MoneyText(
                            text = formatPaise(toCollect),
                            style = KhataType.total32,
                            color = if (toCollect > 0L) c.credit else c.ink,
                        )
                    }

                    VerticalDivider(
                        modifier = Modifier.height(48.dp),
                        thickness = 1.dp,
                        color = c.line,
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(role = Role.Button) { onOpenContacts("i_owe") }
                            .padding(start = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        val label = if (iOweCount > 0) {
                            val unit = if (iOweCount == 1) "person" else "people"
                            "You owe · $iOweCount $unit"
                        } else {
                            "You owe"
                        }
                        Text(text = label, style = KhataType.label14, color = c.muted, maxLines = 1)
                        MoneyText(
                            text = formatPaise(toPay),
                            style = KhataType.total32,
                            color = if (toPay > 0L) c.debit else c.ink,
                        )
                    }
                }
            }

            // 2. First-run card when there are no contacts and no people entries
            if (!hasContacts && !hasPeopleEntries) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(c.soft)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Track money with people", style = KhataType.name19, color = c.ink)
                    Text(
                        "Bring in your contacts to see who owes who. Khata never uploads them.",
                        style = KhataType.body16,
                        color = c.muted,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MainButton(
                            label = "Allow contacts",
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    ctx, Manifest.permission.READ_CONTACTS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    vm.sync { count ->
                                        onShowSnack(
                                            if (count > 0) "Synced $count contacts"
                                            else "No contacts found on this phone"
                                        )
                                    }
                                } else {
                                    permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            height = 48.dp,
                        )
                        SoftButton(
                            label = "Add one",
                            onClick = onOpenNewContact,
                            modifier = Modifier.weight(1f),
                            height = 48.dp,
                        )
                    }
                }
            }

            // 3. Accounts strip
            if (accounts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Accounts", style = KhataType.section16, color = c.ink)
                        TextLink(label = "Add", onClick = onOpenAddAccount)
                    }

                    if (accounts.size <= 3) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            accounts.forEach { acc ->
                                HomeAccountCard(
                                    acc = acc,
                                    onClick = { onOpenEditAccount(acc.entity.id) },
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
                                HomeAccountCard(
                                    acc = acc,
                                    onClick = { onOpenEditAccount(acc.entity.id) },
                                    modifier = Modifier.width(114.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 4. Open balances (top creditor + top debtor, or top two of non-empty side)
            val topOweMe = debts.filter { it.net > 0L }.sortedByDescending { it.net }
            val topIOwe = debts.filter { it.net < 0L }.sortedBy { it.net }
            val openRows = buildList {
                if (topOweMe.isNotEmpty() && topIOwe.isNotEmpty()) {
                    add(topOweMe.first())
                    add(topIOwe.first())
                } else {
                    addAll((topOweMe + topIOwe).take(2))
                }
            }
            if (openRows.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Open balances", style = KhataType.section16, color = c.ink)
                        TextLink(label = "See all", onClick = { onOpenContacts("all") })
                    }
                    openRows.forEach { row ->
                        val owesYou = row.net > 0L
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp)
                                .clickable(role = Role.Button) { onOpenLedger(row.phone) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            KhataAvatar(name = row.name, size = 42.dp)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = row.name,
                                    style = KhataType.row17,
                                    color = c.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                MoneyText(
                                    text = if (owesYou) "Owes you ${formatPaise(row.net)}"
                                    else "You owe ${formatPaise(-row.net)}",
                                    style = KhataType.label14,
                                    color = if (owesYou) c.credit else c.debit,
                                )
                            }
                            if (owesYou) {
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 40.dp)
                                        .clip(CircleShape)
                                        .background(c.soft)
                                        .clickable(role = Role.Button) {
                                            val firstName = row.name.substringBefore(" ")
                                            sendPaymentReminder(
                                                ctx,
                                                row.phone,
                                                "Hi $firstName, quick reminder that ${formatPaise(row.net)} is pending on Khata.",
                                            )
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "Remind",
                                        style = KhataType.label15.copy(fontWeight = FontWeight.SemiBold),
                                        color = c.ink,
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 40.dp)
                                        .widthIn(min = 68.dp)
                                        .clip(CircleShape)
                                        .background(c.primary)
                                        .clickable(role = Role.Button) { onOpenPay(row.phone) }
                                        .padding(horizontal = 18.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "Pay",
                                        style = KhataType.label15.copy(fontWeight = FontWeight.SemiBold),
                                        color = c.onPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Recent (latest 6)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Recent", style = KhataType.section16, color = c.ink)
                    if (recent.isNotEmpty()) {
                        TextLink(label = "See all", onClick = onOpenHistory)
                    }
                }
                if (recent.isEmpty()) {
                    EmptyState(
                        iconRes = R.drawable.ic_k_clock,
                        title = "No entries yet",
                        body = "Tap Expense above to add your first one",
                    )
                } else {
                    recent.take(6).forEachIndexed { idx, entry ->
                        HomeEntryItem(
                            entry = entry,
                            onEditEntry = onEditEntry,
                            onOpenLedger = onOpenLedger,
                        )
                        if (idx < recent.take(6).lastIndex) {
                            HorizontalDivider(thickness = 1.dp, color = c.line.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun HomeAccountCard(
    acc: AccountBalanceRow,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Khata.colors
    val neg = acc.balancePaise < 0L
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(c.sheet)
            .border(1.dp, c.line, RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AccountIcon(
            accountName = acc.entity.name,
            accountType = acc.entity.type,
            size = 28.dp,
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = acc.entity.name,
                style = KhataType.label14,
                color = c.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            MoneyText(
                text = formatMinus(acc.balancePaise),
                style = KhataType.amount17,
                color = if (neg) c.debit else c.ink,
            )
        }
    }
}

@Composable
private fun HomeEntryItem(
    entry: EntryEntity,
    onEditEntry: (Long) -> Unit,
    onOpenLedger: (String) -> Unit,
) {
    val c = Khata.colors
    val isExpense = entry.type == EntryType.EXPENSE
    val isGot = entry.type == EntryType.GOT
    val dayStr = formatShortRelativeDay(entry.timestamp)
    val title = entry.note.ifBlank {
        when (entry.type) {
            EntryType.EXPENSE -> entry.category
            EntryType.GAVE -> "You gave"
            EntryType.GOT -> "You got"
        }
    }
    val subBase = if (isExpense) entry.category else (entry.contactNameSnap ?: entry.contactPhoneNorm ?: "Person")
    val signed = if (isGot) formatSigned(entry.amountPaise) else formatSigned(-entry.amountPaise)
    val verb = when (entry.type) {
        EntryType.EXPENSE -> "expense"
        EntryType.GAVE -> "you gave"
        EntryType.GOT -> "you got"
    }

    EntryRow(
        title = title,
        subtitle = "$subBase · $dayStr",
        amountText = signed,
        amountColor = if (isGot) c.credit else c.ink,
        accessibilityLabel = "$title, $subBase, $dayStr, $verb ${formatPaise(entry.amountPaise)}",
        leading = {
            if (isExpense) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(c.soft),
                    contentAlignment = Alignment.Center,
                ) {
                    CategoryIconView(name = entry.category, icon = null, size = 20.dp, tint = c.ink)
                }
            } else {
                KhataAvatar(name = subBase, size = 42.dp)
            }
        },
        onClick = {
            val phone = entry.contactPhoneNorm
            if (!isExpense && !phone.isNullOrBlank()) {
                onOpenLedger(phone)
            } else {
                onEditEntry(entry.id)
            }
        },
    )
}
