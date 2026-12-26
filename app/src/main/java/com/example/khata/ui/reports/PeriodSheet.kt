package com.example.khata.ui.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.khata.R
import com.example.khata.domain.formatRangeLabel
import com.example.khata.ui.components.KhataChip
import com.example.khata.ui.components.KhataIcon
import com.example.khata.ui.components.KhataSegmented
import com.example.khata.ui.components.KhataSheet
import com.example.khata.ui.components.MainButton
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.KhataType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

private val GRID_DAYS = listOf("M", "T", "W", "T", "F", "S", "S")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodSheet(
    currentMonthOffset: Int,
    isCustomRange: Boolean,
    onSelectMonth: (offset: Int) -> Unit,
    onSelectRange: (startMs: Long, endInclusiveMs: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = Khata.colors
    val zone = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now(zone) }
    val currentYm = remember { YearMonth.from(today) }

    var tab by remember { mutableIntStateOf(if (isCustomRange) 1 else 0) }
    var pickerYear by remember { mutableIntStateOf(currentYm.minusMonths(currentMonthOffset.toLong()).year) }
    var chosenYm by remember { mutableStateOf(currentYm.minusMonths(currentMonthOffset.toLong())) }

    var rangeMonth by remember { mutableStateOf(currentYm) }
    var fromDate by remember { mutableStateOf(today.minusDays(6)) }
    var toDate by remember { mutableStateOf(today) }
    var pickingFrom by remember { mutableStateOf(true) }

    val startMs = fromDate.atStartOfDay(zone).toInstant().toEpochMilli()
    val endMs = toDate.atStartOfDay(zone).toInstant().toEpochMilli()

    KhataSheet(onDismiss = onDismiss) {
        Text("Choose period", style = KhataType.sheet24, color = c.ink)

        KhataSegmented(
            options = listOf("Month", "Dates"),
            selectedIndex = tab,
            onSelect = { tab = it },
            onHero = false,
        )

        if (tab == 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { pickerYear-- },
                    contentAlignment = Alignment.Center,
                ) {
                    KhataIcon(resId = R.drawable.ic_k_left, size = 20.dp, tint = c.ink, contentDescription = "Previous year")
                }
                Text(pickerYear.toString(), style = KhataType.section16, color = c.ink)
                val canNextYear = pickerYear < currentYm.year
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(enabled = canNextYear, role = Role.Button) { pickerYear++ },
                    contentAlignment = Alignment.Center,
                ) {
                    KhataIcon(
                        resId = R.drawable.ic_k_right,
                        size = 20.dp,
                        tint = if (canNextYear) c.ink else c.switchOff,
                        contentDescription = "Next year",
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Month.entries.chunked(3).forEach { rowMonths ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowMonths.forEach { m ->
                            val ym = YearMonth.of(pickerYear, m)
                            val future = ym.isAfter(currentYm)
                            val selected = ym == chosenYm
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) c.primary else c.soft)
                                    .clickable(enabled = !future, role = Role.Button) { chosenYm = ym }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = m.getDisplayName(TextStyle.SHORT, Locale.US),
                                    style = KhataType.label15.copy(fontWeight = FontWeight.SemiBold),
                                    color = when {
                                        future -> c.switchOff
                                        selected -> c.onPrimary
                                        else -> c.ink
                                    },
                                )
                            }
                        }
                    }
                }
            }

            val monthLabel = "${chosenYm.month.getDisplayName(TextStyle.FULL, Locale.US)} ${chosenYm.year}"
            MainButton(
                label = "Show $monthLabel",
                onClick = {
                    val offset = ChronoUnit.MONTHS.between(chosenYm, currentYm).toInt().coerceAtLeast(0)
                    onSelectMonth(offset)
                    onDismiss()
                },
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KhataChip(
                    label = "7 days",
                    selected = fromDate == today.minusDays(6) && toDate == today,
                    onClick = { fromDate = today.minusDays(6); toDate = today; rangeMonth = currentYm },
                    compactPadding = true,
                )
                KhataChip(
                    label = "30 days",
                    selected = fromDate == today.minusDays(29) && toDate == today,
                    onClick = { fromDate = today.minusDays(29); toDate = today; rangeMonth = currentYm },
                    compactPadding = true,
                )
                KhataChip(
                    label = "This year",
                    selected = fromDate == LocalDate.of(today.year, 1, 1) && toDate == today,
                    onClick = { fromDate = LocalDate.of(today.year, 1, 1); toDate = today; rangeMonth = currentYm },
                    compactPadding = true,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RangeBoundTile(
                    label = "From",
                    date = fromDate,
                    active = pickingFrom,
                    onClick = { pickingFrom = true },
                    modifier = Modifier.weight(1f),
                )
                RangeBoundTile(
                    label = "To",
                    date = toDate,
                    active = !pickingFrom,
                    onClick = { pickingFrom = false },
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { rangeMonth = rangeMonth.minusMonths(1) },
                    contentAlignment = Alignment.Center,
                ) {
                    KhataIcon(resId = R.drawable.ic_k_left, size = 18.dp, tint = c.ink, contentDescription = "Previous month")
                }
                Text(
                    text = "${rangeMonth.month.getDisplayName(TextStyle.FULL, Locale.US)} ${rangeMonth.year}",
                    style = KhataType.label15.copy(fontWeight = FontWeight.SemiBold),
                    color = c.ink,
                )
                val canNext = rangeMonth.isBefore(currentYm)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(enabled = canNext, role = Role.Button) { rangeMonth = rangeMonth.plusMonths(1) },
                    contentAlignment = Alignment.Center,
                ) {
                    KhataIcon(
                        resId = R.drawable.ic_k_right,
                        size = 18.dp,
                        tint = if (canNext) c.ink else c.switchOff,
                        contentDescription = "Next month",
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    GRID_DAYS.forEach { d ->
                        Text(
                            text = d,
                            style = KhataType.label14,
                            color = c.muted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                val first = rangeMonth.atDay(1)
                val offset = (first.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
                val days = rangeMonth.lengthOfMonth()
                val cells = ((offset + days + 6) / 7) * 7
                for (rowStart in 0 until cells step 7) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (col in 0 until 7) {
                            val dn = rowStart + col - offset + 1
                            if (dn < 1 || dn > days) {
                                Box(modifier = Modifier.weight(1f).aspectRatio(1.1f))
                            } else {
                                val date = rangeMonth.atDay(dn)
                                val isBound = date == fromDate || date == toDate
                                val inRange = date.isAfter(fromDate) && date.isBefore(toDate)
                                val future = date.isAfter(today)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1.1f)
                                        .background(if (inRange) c.soft else c.sheet)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(if (isBound) c.primary else if (inRange) c.soft else c.sheet)
                                        .clickable(enabled = !future, role = Role.Button) {
                                            if (pickingFrom) {
                                                fromDate = date
                                                if (toDate.isBefore(date)) toDate = date
                                                pickingFrom = false
                                            } else {
                                                if (date.isBefore(fromDate)) {
                                                    toDate = fromDate
                                                    fromDate = date
                                                } else {
                                                    toDate = date
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = dn.toString(),
                                        style = KhataType.label15.copy(fontWeight = if (isBound) FontWeight.SemiBold else FontWeight.Medium),
                                        color = when {
                                            future -> c.switchOff
                                            isBound -> c.onPrimary
                                            else -> c.ink
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            MainButton(
                label = "Show ${formatRangeLabel(startMs, endMs)}",
                onClick = {
                    onSelectRange(startMs, endMs)
                    onDismiss()
                },
            )
        }
    }
}

@Composable
private fun RangeBoundTile(
    label: String,
    date: LocalDate,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Khata.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .border(if (active) 2.dp else 1.dp, if (active) c.ink else c.line, RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(label, style = KhataType.label14, color = c.muted)
        Text(
            text = "${date.dayOfMonth} ${date.month.getDisplayName(TextStyle.SHORT, Locale.US)}",
            style = KhataType.amount17,
            color = c.ink,
        )
    }
}
