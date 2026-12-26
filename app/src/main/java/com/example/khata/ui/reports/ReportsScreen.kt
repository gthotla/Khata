package com.example.khata.ui.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.khata.R
import com.example.khata.domain.formatChartValue
import com.example.khata.domain.formatMinus
import com.example.khata.domain.formatPaise
import com.example.khata.domain.percentOf
import com.example.khata.domain.shareMonthlyReportImage
import com.example.khata.domain.shareMonthlyReportPdf
import com.example.khata.ui.components.AccountIcon
import com.example.khata.ui.components.AutoFitMoneyText
import com.example.khata.ui.components.CategoryIconView
import com.example.khata.ui.components.EmptyState
import com.example.khata.ui.components.HeroPage
import com.example.khata.ui.components.KhataAvatar
import com.example.khata.ui.components.KhataBar
import com.example.khata.ui.components.KhataIcon
import com.example.khata.ui.components.MainButton
import com.example.khata.ui.components.MoneyText
import com.example.khata.ui.components.RoundIconButton
import com.example.khata.ui.components.SoftButton
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.KhataType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ReportsScreen(
    onOpenLedger: (String) -> Unit,
    onShowSnack: (String) -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    vm: ReportsViewModel = hiltViewModel(),
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var monthOffset by rememberSaveable { mutableIntStateOf(0) }
    var customStart by rememberSaveable { mutableStateOf<Long?>(null) }
    var customEnd by rememberSaveable { mutableStateOf<Long?>(null) }
    var showPeriodSheet by remember { mutableStateOf(false) }
    var exportingKind by remember { mutableStateOf<String?>(null) } // "pdf" | "photo"

    val report by vm.state.collectAsState()
    val oldestOffset by vm.oldestOffset.collectAsState()

    val reload: () -> Unit = {
        scope.launch {
            val s = customStart
            val e = customEnd
            if (s != null && e != null) vm.loadCustomRange(s, e) else vm.loadMonth(monthOffset)
        }
    }

    LaunchedEffect(monthOffset, customStart, customEnd) { reload() }
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) reload()
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val c = Khata.colors
    val r = report
    val isCustom = customStart != null && customEnd != null
    val totalOut = (r?.expense ?: 0L) + (r?.gave ?: 0L)
    val isEmpty = r != null && totalOut == 0L && r.got == 0L && r.entries.isEmpty()

    HeroPage(
        bottomBar = bottomBar,
        sheetGap = 30.dp,
        hero = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!isCustom) {
                    val canBack = monthOffset < oldestOffset
                    RoundIconButton(
                        iconRes = R.drawable.ic_k_left,
                        contentDescription = "Previous month",
                        enabled = canBack,
                        onClick = { monthOffset++ },
                        onHero = true,
                    )
                } else {
                    Box(Modifier.size(44.dp))
                }

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { showPeriodSheet = true }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = r?.title ?: "Reports",
                        style = KhataType.bar20,
                        color = c.onHero,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    KhataIcon(resId = R.drawable.ic_k_down, size = 18.dp, tint = c.onHeroMuted)
                }

                if (isCustom) {
                    RoundIconButton(
                        iconRes = R.drawable.ic_k_x,
                        contentDescription = "Back to this month",
                        onClick = {
                            customStart = null
                            customEnd = null
                            monthOffset = 0
                        },
                        onHero = true,
                    )
                } else {
                    val canNext = monthOffset > 0
                    RoundIconButton(
                        iconRes = R.drawable.ic_k_right,
                        contentDescription = "Next month",
                        enabled = canNext,
                        onClick = { monthOffset = (monthOffset - 1).coerceAtLeast(0) },
                        onHero = true,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Total outflow", style = KhataType.label14, color = c.onHeroMuted)
                AutoFitMoneyText(
                    text = formatPaise(totalOut),
                    style = KhataType.hero72,
                    color = c.onHero,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (totalOut > 0L) {
                val pFrac = (r!!.expense.toFloat() / totalOut.toFloat()).coerceIn(0f, 1f)
                val lFrac = (r.gave.toFloat() / totalOut.toFloat()).coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(CircleShape),
                        horizontalArrangement = Arrangement.spacedBy(if (r.expense > 0L && r.gave > 0L) 3.dp else 0.dp),
                    ) {
                        if (r.expense > 0L) {
                            Box(
                                modifier = Modifier
                                    .weight(pFrac.coerceAtLeast(0.02f))
                                    .height(12.dp)
                                    .clip(CircleShape)
                                    .background(c.onHero),
                            )
                        }
                        if (r.gave > 0L) {
                            Box(
                                modifier = Modifier
                                    .weight(lFrac.coerceAtLeast(0.02f))
                                    .height(12.dp)
                                    .clip(CircleShape)
                                    .background(c.heroBarSecond),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        MoneyText(
                            text = "Personal ${formatPaise(r.expense)}",
                            style = KhataType.label14,
                            color = c.onHeroMuted,
                        )
                        MoneyText(
                            text = "Lent ${formatPaise(r.gave)}",
                            style = KhataType.label14,
                            color = c.onHeroMuted,
                        )
                    }
                }
            }
        },
        sheet = {
            if (isEmpty || r == null) {
                EmptyState(
                    iconRes = R.drawable.ic_k_bars,
                    title = "No entries in this period",
                    body = "Pick another month or add an entry to see your breakdown.",
                )
            } else {
                // 1. Recovered from friends
                if (r.got > 0L) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Recovered from friends", style = KhataType.row17, color = c.ink)
                        MoneyText(text = formatPaise(r.got), style = KhataType.amount17, color = c.credit)
                    }
                }

                // 2. Where it went
                if (r.cats.isNotEmpty()) {
                    val maxCat = r.cats.maxOf { it.total }.coerceAtLeast(1L)
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Where it went", style = KhataType.section16, color = c.ink)
                        r.cats.forEach { cat ->
                            val limit = if (!isCustom) r.budgets[cat.name]?.takeIf { it > 0L } else null
                            val frac = if (limit != null) {
                                (cat.total.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
                            } else {
                                (cat.total.toFloat() / maxCat.toFloat()).coerceIn(0f, 1f)
                            }
                            val overLimit = limit != null && cat.total > limit
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    CategoryIconView(name = cat.name, icon = null, size = 18.dp, tint = c.ink)
                                    Text(
                                        text = cat.name,
                                        style = KhataType.row17,
                                        color = c.ink,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    MoneyText(text = formatPaise(cat.total), style = KhataType.amount17, color = c.ink)
                                    Text(
                                        text = if (limit != null) "of ${formatPaise(limit)}" else "${percentOf(cat.total, r.expense)}%",
                                        style = KhataType.label14,
                                        color = c.muted,
                                    )
                                }
                                KhataBar(
                                    fraction = frac,
                                    fillColor = if (overLimit) c.debit else c.ink,
                                    height = 6.dp,
                                )
                            }
                        }
                    }
                }

                // 3. Six months bar chart
                if (r.trend.isNotEmpty()) {
                    val maxTrend = r.trend.maxOf { it.total }.coerceAtLeast(1L)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Six months", style = KhataType.section16, color = c.ink)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            r.trend.forEachIndexed { idx, m ->
                                val isCurrentBar = idx == r.trend.lastIndex
                                val h = if (m.total <= 0L) 4.dp else (96f * (m.total.toFloat() / maxTrend.toFloat())).dp.coerceAtLeast(4.dp)
                                val targetOffset = r.trendMonthOffsets.getOrElse(idx) { 0 }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(role = Role.Button) {
                                            customStart = null
                                            customEnd = null
                                            monthOffset = targetOffset
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = formatChartValue(m.total),
                                        style = KhataType.nav13,
                                        color = c.muted,
                                        maxLines = 1,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(h)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isCurrentBar) c.ink else c.line),
                                    )
                                    Text(
                                        text = m.month,
                                        style = if (isCurrentBar) KhataType.nav13Selected else KhataType.nav13,
                                        color = if (isCurrentBar) c.ink else c.muted,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. By account
                if (r.accounts.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("By account", style = KhataType.section16, color = c.ink)
                        r.accounts.forEachIndexed { idx, flow ->
                            val outTotal = flow.expensePaise + flow.gavePaise
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AccountIcon(accountName = flow.accountName, accountType = "BANK", size = 36.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(flow.accountName, style = KhataType.row17, color = c.ink)
                                    MoneyText(text = "In ${formatPaise(flow.gotPaise)}", style = KhataType.label14, color = c.muted)
                                }
                                MoneyText(
                                    text = formatMinus(-outTotal),
                                    style = KhataType.amount17,
                                    color = c.ink,
                                )
                            }
                            if (idx < r.accounts.lastIndex) {
                                HorizontalDivider(color = c.line.copy(alpha = 0.6f))
                            }
                        }
                    }
                }

                // 5. Top people (4)
                if (r.peers.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Top people", style = KhataType.section16, color = c.ink)
                        r.peers.forEachIndexed { idx, peer ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(role = Role.Button) { onOpenLedger(peer.phone) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                KhataAvatar(name = peer.name, size = 42.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(peer.name, style = KhataType.row17, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    MoneyText(
                                        text = "Gave ${formatPaise(peer.gave)} · Got ${formatPaise(peer.got)}",
                                        style = KhataType.label14,
                                        color = c.muted,
                                    )
                                }
                                KhataIcon(resId = R.drawable.ic_k_right, size = 18.dp, tint = c.muted)
                            }
                            if (idx < r.peers.lastIndex) {
                                HorizontalDivider(color = c.line.copy(alpha = 0.6f))
                            }
                        }
                    }
                }

                // 6. Share PDF / Share photo
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val exportPayload = com.example.khata.domain.MonthlyReportExport(
                        title = r.title,
                        personalSpend = r.expense,
                        peerLent = r.gave,
                        recovered = r.got,
                        categories = r.cats,
                        budgets = r.budgets,
                        accounts = r.accounts,
                        topPeers = r.peers.map {
                            com.example.khata.domain.PeerSummary(
                                name = it.name,
                                gave = it.gave,
                                got = it.got,
                            )
                        },
                        entries = r.entries,
                    )
                    MainButton(
                        label = if (exportingKind == "pdf") "Preparing…" else "Share PDF",
                        iconRes = R.drawable.ic_k_file,
                        enabled = exportingKind == null,
                        onClick = {
                            exportingKind = "pdf"
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    runCatching { shareMonthlyReportPdf(ctx, exportPayload) }.isSuccess
                                }
                                exportingKind = null
                                if (!ok) onShowSnack("Couldn't make the file. Try again.")
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    SoftButton(
                        label = if (exportingKind == "photo") "Preparing…" else "Share photo",
                        iconRes = R.drawable.ic_k_image,
                        enabled = exportingKind == null,
                        onClick = {
                            exportingKind = "photo"
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    runCatching { shareMonthlyReportImage(ctx, exportPayload) }.isSuccess
                                }
                                exportingKind = null
                                if (!ok) onShowSnack("Couldn't make the file. Try again.")
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
    )

    if (showPeriodSheet) {
        PeriodSheet(
            currentMonthOffset = monthOffset,
            isCustomRange = isCustom,
            onSelectMonth = { offset ->
                customStart = null
                customEnd = null
                monthOffset = offset
            },
            onSelectRange = { s, e ->
                customStart = s
                customEnd = e
            },
            onDismiss = { showPeriodSheet = false },
        )
    }
}
