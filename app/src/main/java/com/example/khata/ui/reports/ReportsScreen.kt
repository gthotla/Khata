package com.example.khata.ui.reports

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.khata.domain.buildEntriesCsv
import com.example.khata.domain.dayStartMillis
import com.example.khata.domain.formatPaise
import com.example.khata.domain.monthBounds
import com.example.khata.domain.monthTitleForOffset
import com.example.khata.domain.shareCsvFile
import com.example.khata.domain.sharePdfStatement
import com.example.khata.ui.components.AccountIcon
import com.example.khata.ui.components.InitialAvatar
import com.example.khata.ui.components.KhataBrandMark
import com.example.khata.ui.components.KineticCard
import com.example.khata.ui.components.SegmentedTabBar
import com.example.khata.ui.components.StatusPill
import com.example.khata.ui.theme.Kinetic
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val PALETTE = listOf(
    Color(0xFF4F46E5), Color(0xFF10B981), Color(0xFFA5B4FC),
    Color(0xFFE11D48), Color(0xFFD97706), Color(0xFF0284C7),
    Color(0xFF7C3AED), Color(0xFF64748B),
)

private val pdfRowFmt = SimpleDateFormat("MMM d", Locale.US)
private val pillDateFmt = SimpleDateFormat("d MMM yyyy", Locale.US)

/**
 * M5 Reports (stitch financial_insights_reports): Monthly pager OR Custom Date Range
 * with Material 3 Calendar pickers, outflow/recovered, capital allocation bar,
 * Account breakdown, Donut + category budgets, 6-month trend, top peers, PDF + CSV export.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    onOpenLedger: (String) -> Unit = {},
    vm: ReportsViewModel = hiltViewModel(),
) {
    var mode by remember { mutableIntStateOf(0) } // 0 monthly, 1 custom range
    var offset by remember { mutableIntStateOf(0) }
    var customStart by remember { mutableLongStateOf(monthBounds().first) }
    var customEnd by remember { mutableLongStateOf(dayStartMillis(System.currentTimeMillis())) }

    var showRangePicker by remember { mutableStateOf(false) }
    var pickingSingleStart by remember { mutableStateOf(false) }
    var pickingSingleEnd by remember { mutableStateOf(false) }

    val state by vm.state.collectAsState()
    val ctx = LocalContext.current

    LaunchedEffect(mode, offset, customStart, customEnd) {
        if (mode == 0) vm.loadMonth(offset)
        else vm.loadCustomRange(customStart, customEnd)
    }

    val monthTitle = remember(offset) { monthTitleForOffset(offset) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KhataBrandMark(size = 32.dp)
                Column {
                    Text("Reports", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "FINANCIAL INSIGHTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            SegmentedTabBar(
                options = listOf("Monthly", "Custom Dates"),
                selectedIndex = mode,
                onSelect = { mode = it }
            )
            Spacer(Modifier.height(10.dp))
            if (mode == 0) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 1.dp,
                    ) {
                        IconButton(onClick = { if (offset < 24) offset++ }) {
                            Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month")
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(monthTitle, style = MaterialTheme.typography.titleMedium)
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 1.dp,
                    ) {
                        IconButton(onClick = { if (offset > 0) offset-- }, enabled = offset > 0) {
                            Icon(Icons.Filled.ChevronRight, contentDescription = "Next month")
                        }
                    }
                }
            } else {
                KineticCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { pickingSingleStart = true },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("From: ${pillDateFmt.format(Date(customStart))}", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { pickingSingleEnd = true },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("To: ${pillDateFmt.format(Date(customEnd))}", maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = { showRangePicker = true },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Calendar Range Picker")
                        }
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = false,
                                onClick = {
                                    val today = dayStartMillis(System.currentTimeMillis())
                                    val cal = Calendar.getInstance().apply {
                                        timeInMillis = today
                                        add(Calendar.DAY_OF_YEAR, -6)
                                    }
                                    customStart = cal.timeInMillis
                                    customEnd = today
                                },
                                shape = CircleShape,
                                label = { Text("Last 7 days") }
                            )
                            FilterChip(
                                selected = false,
                                onClick = {
                                    val today = dayStartMillis(System.currentTimeMillis())
                                    val cal = Calendar.getInstance().apply {
                                        timeInMillis = today
                                        add(Calendar.DAY_OF_YEAR, -29)
                                    }
                                    customStart = cal.timeInMillis
                                    customEnd = today
                                },
                                shape = CircleShape,
                                label = { Text("Last 30 days") }
                            )
                            FilterChip(
                                selected = false,
                                onClick = {
                                    val today = dayStartMillis(System.currentTimeMillis())
                                    val cal = Calendar.getInstance().apply {
                                        timeInMillis = today
                                        set(Calendar.DAY_OF_YEAR, 1)
                                    }
                                    customStart = cal.timeInMillis
                                    customEnd = today
                                },
                                shape = CircleShape,
                                label = { Text("This year") }
                            )
                        }
                    }
                }
            }
        }
        val r = state
        if (r == null) {
            item { Text("Loading…", style = MaterialTheme.typography.bodySmall) }
        } else {
            val outflow = r.expense + r.gave
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    KineticCard(cornerRadius = 20.dp, modifier = Modifier.weight(1f)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("↑ TOTAL OUTFLOW", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                            Text(formatPaise(outflow), style = MaterialTheme.typography.headlineSmall)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Personal", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatPaise(r.expense), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Lent", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatPaise(r.gave), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    KineticCard(cornerRadius = 20.dp, modifier = Modifier.weight(1f)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("↓ RECOVERED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            Text(
                                formatPaise(r.got),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            StatusPill(
                                text = "✓ From peer settles",
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Accounts Breakdown Card for selected period
            if (r.accounts.isNotEmpty()) {
                item {
                    KineticCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Accounts Breakdown", style = MaterialTheme.typography.titleMedium)
                            r.accounts.forEachIndexed { idx, acc ->
                                if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                val spent = acc.expensePaise + acc.gavePaise
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AccountIcon(
                                        accountName = acc.accountName,
                                        accountType = if (acc.accountName.equals("Cash", true)) "CASH" else "BANK",
                                        size = 34.dp
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(acc.accountName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "Out ${formatPaise(spent)} • In ${formatPaise(acc.gotPaise)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        (if (acc.netFlowPaise >= 0) "+" else "") + formatPaise(acc.netFlowPaise),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (acc.netFlowPaise >= 0) MaterialTheme.colorScheme.secondary
                                        else MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Dual-color Capital Allocation Card
            item {
                val personalPct = if (outflow <= 0) 0 else ((r.expense * 100) / outflow).toInt()
                val peerPct = if (outflow <= 0) 0 else 100 - personalPct
                KineticCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Capital Allocation", style = MaterialTheme.typography.titleMedium)
                            StatusPill(
                                text = "Outflow Split",
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val personalFraction = if (outflow <= 0) 0.5f else (r.expense.toFloat() / outflow).coerceIn(0f, 1f)
                        Canvas(Modifier.fillMaxWidth().height(10.dp)) {
                            val radius = CornerRadius(size.height / 2f, size.height / 2f)
                            drawRoundRect(Color(0xFF10B981), size = size, cornerRadius = radius)
                            if (personalFraction > 0f) {
                                drawRoundRect(
                                    Color(0xFF4F46E5),
                                    size = Size(size.width * personalFraction, size.height),
                                    cornerRadius = radius
                                )
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(Kinetic.Primary))
                                Text("Personal $personalPct% (${formatPaise(r.expense)})", style = MaterialTheme.typography.bodySmall)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(Kinetic.Credit))
                                Text("Peer $peerPct% (${formatPaise(r.gave)})", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            // Unified Expense Categories Card
            item {
                val maxCat = (r.cats.maxOfOrNull { it.total } ?: 0L).coerceAtLeast(1L)
                KineticCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column {
                            Text("Expense Categories", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Outflow distribution for ${r.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Canvas(Modifier.size(176.dp)) {
                                if (r.expense <= 0) {
                                    drawCircle(Color.Gray.copy(alpha = 0.25f), style = Stroke(32f))
                                } else {
                                    var start = -90f
                                    r.cats.forEachIndexed { i, c ->
                                        val sweep = (c.total.toFloat() / r.expense * 360f)
                                        drawArc(
                                            PALETTE[i % PALETTE.size], start, sweep,
                                            useCenter = false,
                                            style = Stroke(32f, cap = StrokeCap.Butt)
                                        )
                                        start += sweep
                                    }
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(formatPaise(r.expense), style = MaterialTheme.typography.headlineSmall)
                                Text(
                                    "TOTAL SPEND",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (r.cats.isEmpty()) {
                            Text(
                                "No personal expenses in ${r.title}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        r.cats.forEachIndexed { idx, c ->
                            val budget = r.budgets[c.name]
                            val over = mode == 0 && budget != null && c.total > budget
                            val color = if (over) MaterialTheme.colorScheme.error else PALETTE[idx % PALETTE.size]
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column {
                                            Text(c.name, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${c.txns} ${if (c.txns == 1) "transaction" else "transactions"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(formatPaise(c.total), style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                if (mode == 0 && budget != null) {
                                                    "of ${formatPaise(budget)}" + if (over) " • Over!" else ""
                                                } else {
                                                    "${(c.total * 100 / r.expense.coerceAtLeast(1L))}%"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = color
                                            )
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = {
                                            if (mode == 0 && budget != null && budget > 0) (c.total.toFloat() / budget).coerceIn(0f, 1f)
                                            else c.total.toFloat() / maxCat
                                        },
                                        color = color,
                                        trackColor = MaterialTheme.colorScheme.surface,
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier.fillMaxWidth().height(6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6-Month Trend Card
            item {
                KineticCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Last 6 months", style = MaterialTheme.typography.titleMedium)
                        val max = (r.trend.maxOfOrNull { it.total } ?: 0L).coerceAtLeast(1L)
                        Canvas(Modifier.fillMaxWidth().height(120.dp)) {
                            val n = r.trend.size
                            val gap = 18f
                            val w = (size.width - gap * (n - 1)) / n
                            r.trend.forEachIndexed { i, m ->
                                val ratio = m.total.toFloat() / max
                                val h = if (m.total <= 0L) 6f else (ratio * (size.height - 8)).coerceAtLeast(10f)
                                drawRoundRect(
                                    color = if (i == n - 1) Color(0xFF4F46E5) else Color(0xFFA5B4FC),
                                    topLeft = Offset(i * (w + gap), size.height - h),
                                    size = Size(w, h),
                                    cornerRadius = CornerRadius(10f, 10f)
                                )
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            r.trend.forEach { m ->
                                Text(
                                    m.month,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Top Counterparties Card
            if (r.peers.isNotEmpty()) {
                item {
                    KineticCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Top Counterparties", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Most active peer relationships in ${r.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            r.peers.forEachIndexed { i, p ->
                                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                Row(
                                    Modifier.fillMaxWidth().clickable { onOpenLedger(p.phone) }.padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box {
                                        InitialAvatar(p.name, photoUri = p.photoUri)
                                        Box(
                                            Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(if (i == 0) Kinetic.Primary else MaterialTheme.colorScheme.surfaceVariant),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                "${i + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (i == 0) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(p.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "Gave ${formatPaise(p.gave)} • Got ${formatPaise(p.got)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(formatPaise(p.volume), style = MaterialTheme.typography.titleMedium)
                                        Text("Total Volume", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Export & Vault Card
            item {
                KineticCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Export & Vault", style = MaterialTheme.typography.titleMedium)
                            StatusPill(
                                text = "● Offline Ready",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                onClick = {
                                    val summary = listOf(
                                        "Total Outflow: ${formatPaise(outflow)}",
                                        "Personal Spend: ${formatPaise(r.expense)}",
                                        "Peer Lent: ${formatPaise(r.gave)} • Recovered: ${formatPaise(r.got)}",
                                        "Categories: ${r.cats.joinToString { "${it.name} (${formatPaise(it.total)})" }}"
                                    )
                                    val rows = r.entries.map { e ->
                                        "${pdfRowFmt.format(Date(e.timestamp))}  |  ${e.type} ${formatPaise(e.amountPaise)}  |  " +
                                            "${e.accountName}  |  ${e.category}  |  ${e.note.ifBlank { e.contactNameSnap ?: "-" }}"
                                    }
                                    sharePdfStatement(
                                        context = ctx,
                                        fileName = "khata-${r.title}.pdf",
                                        title = "Khata Report — ${r.title}",
                                        subtitle = "Offline ledger statement • ${r.entries.size} entries",
                                        summaryLines = summary,
                                        rows = rows.ifEmpty { listOf("No entries recorded in ${r.title}.") },
                                    )
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                    Text("Statement PDF", style = MaterialTheme.typography.titleMedium)
                                    Text("Formal Statement", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Surface(
                                onClick = {
                                    shareCsvFile(
                                        context = ctx,
                                        fileName = "khata-${r.title}.csv",
                                        csvContent = buildEntriesCsv(r.entries),
                                    )
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.TableChart, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Text("Excel / CSV", style = MaterialTheme.typography.titleMedium)
                                    Text("Ledger Spreadsheet", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRangePicker) {
        val stateRange = rememberDateRangePickerState(
            initialSelectedStartDateMillis = customStart,
            initialSelectedEndDateMillis = customEnd
        )
        DatePickerDialog(
            onDismissRequest = { showRangePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val s = stateRange.selectedStartDateMillis
                        val e = stateRange.selectedEndDateMillis ?: s
                        if (s != null && e != null) {
                            customStart = dayStartMillis(s)
                            customEnd = dayStartMillis(e)
                        }
                        showRangePicker = false
                    }
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showRangePicker = false }) { Text("Cancel") }
            }
        ) {
            DateRangePicker(state = stateRange, modifier = Modifier.height(440.dp))
        }
    }

    if (pickingSingleStart) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = customStart)
        DatePickerDialog(
            onDismissRequest = { pickingSingleStart = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        picker.selectedDateMillis?.let { picked ->
                            customStart = dayStartMillis(picked)
                            if (customEnd < customStart) customEnd = customStart
                        }
                        pickingSingleStart = false
                    }
                ) { Text("Done") }
            },
            dismissButton = {
                TextButton(onClick = { pickingSingleStart = false }) { Text("Cancel") }
            }
        ) { DatePicker(picker) }
    }

    if (pickingSingleEnd) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = customEnd)
        DatePickerDialog(
            onDismissRequest = { pickingSingleEnd = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        picker.selectedDateMillis?.let { picked ->
                            customEnd = dayStartMillis(picked)
                            if (customStart > customEnd) customStart = customEnd
                        }
                        pickingSingleEnd = false
                    }
                ) { Text("Done") }
            },
            dismissButton = {
                TextButton(onClick = { pickingSingleEnd = false }) { Text("Cancel") }
            }
        ) { DatePicker(picker) }
    }
}
