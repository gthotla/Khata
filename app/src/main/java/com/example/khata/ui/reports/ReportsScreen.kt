package com.example.khata.ui.reports

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.khata.domain.buildEntriesCsv
import com.example.khata.domain.dayStartMillis
import com.example.khata.domain.formatPaise
import com.example.khata.domain.monthBounds
import com.example.khata.domain.monthTitleForOffset
import com.example.khata.domain.shareCsvFile
import com.example.khata.domain.sharePdfStatement
import com.example.khata.ui.components.AccountIcon
import com.example.khata.ui.components.CleanProgressBar
import com.example.khata.ui.components.InitialAvatar
import com.example.khata.ui.components.InsetDivider
import com.example.khata.ui.components.KineticCard
import com.example.khata.ui.components.SectionEyebrow
import com.example.khata.ui.components.SegmentedTabBar
import com.example.khata.ui.components.StatusPill
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val CHART_PALETTE = listOf(
    Color(0xFF4F46E5),
    Color(0xFF10B981),
    Color(0xFF818CF8),
    Color(0xFFE11D48),
    Color(0xFFF59E0B),
    Color(0xFF0EA5E9),
    Color(0xFF8B5CF6),
    Color(0xFF64748B),
)

private val pdfRowFmt = SimpleDateFormat("MMM d", Locale.US)
private val pillDateFmt = SimpleDateFormat("d MMM yyyy", Locale.US)

/**
 * Refined Reports screen: minimal header, unified Outflow/Recovered summary card,
 * density-independent DP charts (fixes raw-px stroke/radius bugs), legend-coded category breakdown,
 * clean 6-month trend bars using theme tokens, tidy counterparty badges, and FAB clearance.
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Minimal Header + Period Control
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        "Reports",
                        style = MaterialTheme.typography.headlineSmall,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        if (mode == 0) monthTitle else "Custom range",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }

                SegmentedTabBar(
                    options = listOf("Monthly", "Custom dates"),
                    selectedIndex = mode,
                    onSelect = { mode = it }
                )

                if (mode == 0) {
                    KineticCard(cornerRadius = 14.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { if (offset < 24) offset++ }) {
                                Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month")
                            }
                            Text(
                                monthTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { if (offset > 0) offset-- }, enabled = offset > 0) {
                                Icon(Icons.Filled.ChevronRight, contentDescription = "Next month")
                            }
                        }
                    }
                } else {
                    KineticCard(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { pickingSingleStart = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(pillDateFmt.format(Date(customStart)), maxLines = 1, style = MaterialTheme.typography.labelLarge)
                                }
                                Text("to", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                OutlinedButton(
                                    onClick = { pickingSingleEnd = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(pillDateFmt.format(Date(customEnd)), maxLines = 1, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            OutlinedButton(
                                onClick = { showRangePicker = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pick range on calendar")
                            }
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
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
        }

        val r = state
        if (r == null) {
            item {
                Text(
                    "Loading report…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        } else {
            val outflow = r.expense + r.gave

            // Unified Cashflow Summary Card
            item {
                KineticCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    "Total outflow",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    formatPaise(outflow),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Spend ${formatPaise(r.expense)} • Lent ${formatPaise(r.gave)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            VerticalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                thickness = 0.75.dp,
                                modifier = Modifier.fillMaxHeight()
                            )
                            Column(
                                Modifier
                                    .weight(1f)
                                    .padding(start = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    "Recovered",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    formatPaise(r.got),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    "From settlements",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Inline Outflow Allocation Bar
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), thickness = 0.75.dp)
                        val personalPct = if (outflow <= 0) 0 else ((r.expense * 100) / outflow).toInt()
                        val peerPct = if (outflow <= 0) 0 else 100 - personalPct
                        val personalFraction = if (outflow <= 0) 0.5f else (r.expense.toFloat() / outflow).coerceIn(0f, 1f)
                        val primaryColor = MaterialTheme.colorScheme.primary
                        val creditColor = MaterialTheme.colorScheme.secondary
                        val emptyTrack = MaterialTheme.colorScheme.surfaceVariant
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Canvas(Modifier.fillMaxWidth().height(8.dp)) {
                                val radius = CornerRadius(size.height / 2f, size.height / 2f)
                                if (outflow <= 0) {
                                    drawRoundRect(emptyTrack, size = size, cornerRadius = radius)
                                } else {
                                    drawRoundRect(creditColor, size = size, cornerRadius = radius)
                                    if (personalFraction > 0f) {
                                        drawRoundRect(
                                            primaryColor,
                                            size = Size(size.width * personalFraction, size.height),
                                            cornerRadius = radius
                                        )
                                    }
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(primaryColor))
                                    Text("Personal $personalPct%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(creditColor))
                                    Text("Peer lent $peerPct%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            // Expense Categories (DP-scaled donut + legend dots + hairline rows)
            item {
                val maxCat = (r.cats.maxOfOrNull { it.total } ?: 0L).coerceAtLeast(1L)
                val emptyRingColor = MaterialTheme.colorScheme.surfaceVariant
                KineticCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.padding(horizontal = 16.dp)) {
                            Text("Spending by category", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Distribution for ${r.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                            Canvas(Modifier.size(164.dp)) {
                                val strokePx = 18.dp.toPx()
                                if (r.expense <= 0) {
                                    drawCircle(emptyRingColor, style = Stroke(strokePx))
                                } else {
                                    var start = -90f
                                    r.cats.forEachIndexed { i, c ->
                                        val sweep = (c.total.toFloat() / r.expense * 360f)
                                        drawArc(
                                            CHART_PALETTE[i % CHART_PALETTE.size],
                                            start,
                                            sweep,
                                            useCenter = false,
                                            style = Stroke(strokePx, cap = StrokeCap.Butt)
                                        )
                                        start += sweep
                                    }
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(formatPaise(r.expense), style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "Total spend",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (r.cats.isEmpty()) {
                            Text(
                                "No personal expenses in ${r.title}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        } else {
                            Column {
                                r.cats.forEachIndexed { idx, c ->
                                    if (idx > 0) InsetDivider()
                                    val budget = r.budgets[c.name]
                                    val over = mode == 0 && budget != null && c.total > budget
                                    val color = if (over) MaterialTheme.colorScheme.error else CHART_PALETTE[idx % CHART_PALETTE.size]
                                    val ratio = if (mode == 0 && budget != null && budget > 0) {
                                        (c.total.toFloat() / budget).coerceIn(0f, 1f)
                                    } else {
                                        c.total.toFloat() / maxCat
                                    }
                                    Column(
                                        Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(Modifier.size(9.dp).clip(CircleShape).background(color))
                                                Column {
                                                    Text(c.name, style = MaterialTheme.typography.titleMedium)
                                                    Text(
                                                        "${c.txns} ${if (c.txns == 1) "txn" else "txns"}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(formatPaise(c.total), style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    if (mode == 0 && budget != null) {
                                                        "of ${formatPaise(budget)}" + if (over) " • Over" else ""
                                                    } else {
                                                        "${(c.total * 100 / r.expense.coerceAtLeast(1L))}%"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        CleanProgressBar(progress = ratio, color = color, height = 5.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Accounts Breakdown
            if (r.accounts.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionEyebrow("Accounts breakdown")
                        KineticCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            r.accounts.forEachIndexed { idx, acc ->
                                if (idx > 0) InsetDivider(startPadding = 60.dp)
                                val spent = acc.expensePaise + acc.gavePaise
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AccountIcon(
                                        accountName = acc.accountName,
                                        accountType = if (acc.accountName.equals("Cash", true)) "CASH" else "BANK",
                                        size = 32.dp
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
                                        fontWeight = FontWeight.Bold,
                                        color = if (acc.netFlowPaise >= 0) MaterialTheme.colorScheme.secondary
                                        else MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6-Month Trend (DP-scaled rounded bars + theme-aware tint)
            item {
                val activeBar = MaterialTheme.colorScheme.primary
                val inactiveBar = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                val baseline = MaterialTheme.colorScheme.outlineVariant
                KineticCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("6-month trend", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        val max = (r.trend.maxOfOrNull { it.total } ?: 0L).coerceAtLeast(1L)
                        Canvas(Modifier.fillMaxWidth().height(124.dp)) {
                            val n = r.trend.size.coerceAtLeast(1)
                            val gapPx = 10.dp.toPx()
                            val cornerPx = 6.dp.toPx()
                            val baselineY = size.height - 1.dp.toPx()
                            drawLine(
                                color = baseline,
                                start = Offset(0f, baselineY),
                                end = Offset(size.width, baselineY),
                                strokeWidth = 1.dp.toPx()
                            )
                            val w = (size.width - gapPx * (n - 1)) / n
                            r.trend.forEachIndexed { i, m ->
                                val ratio = m.total.toFloat() / max
                                val maxH = baselineY - 4.dp.toPx()
                                val h = if (m.total <= 0L) 3.dp.toPx() else (ratio * maxH).coerceAtLeast(8.dp.toPx())
                                drawRoundRect(
                                    color = if (i == n - 1) activeBar else inactiveBar,
                                    topLeft = Offset(i * (w + gapPx), baselineY - h),
                                    size = Size(w, h),
                                    cornerRadius = CornerRadius(cornerPx, cornerPx)
                                )
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            r.trend.forEachIndexed { i, m ->
                                Text(
                                    m.month,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (i == r.trend.lastIndex) FontWeight.Bold else FontWeight.Medium,
                                    color = if (i == r.trend.lastIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Top Counterparties
            if (r.peers.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionEyebrow("Top counterparties")
                        KineticCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            r.peers.forEachIndexed { i, p ->
                                if (i > 0) InsetDivider(startPadding = 68.dp)
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenLedger(p.phone) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box {
                                        InitialAvatar(p.name, photoUri = p.photoUri, size = 40.dp)
                                        Box(
                                            Modifier
                                                .align(Alignment.BottomEnd)
                                                .offset(x = 2.dp, y = 2.dp)
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                                .background(if (i == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                "${i + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 10.sp,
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
                                    Text(
                                        formatPaise(p.volume),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Export Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionEyebrow("Export")
                        StatusPill(
                            text = "Offline ready",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        KineticCard(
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
                            cornerRadius = 16.dp,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.tertiaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                                }
                                Column {
                                    Text("PDF", style = MaterialTheme.typography.titleMedium)
                                    Text("Statement", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        KineticCard(
                            onClick = {
                                shareCsvFile(
                                    context = ctx,
                                    fileName = "khata-${r.title}.csv",
                                    csvContent = buildEntriesCsv(r.entries),
                                )
                            },
                            cornerRadius = 16.dp,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.secondaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.TableChart, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                }
                                Column {
                                    Text("CSV", style = MaterialTheme.typography.titleMedium)
                                    Text("Spreadsheet", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
