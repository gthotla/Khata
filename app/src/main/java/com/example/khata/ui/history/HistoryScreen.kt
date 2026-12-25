package com.example.khata.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.example.khata.data.EntryDao
import com.example.khata.data.EntryEntity
import com.example.khata.data.EntryType
import com.example.khata.domain.formatPaise
import com.example.khata.ui.add.AddEntrySheet
import com.example.khata.ui.components.EmptyStateCard
import com.example.khata.ui.components.EntryRowItem
import com.example.khata.ui.components.InsetDivider
import com.example.khata.ui.components.KineticCard
import com.example.khata.ui.components.SectionEyebrow
import com.example.khata.ui.components.SegmentedTabBar
import com.example.khata.ui.components.SoftSearchField
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

private val monthHeaderFmt = SimpleDateFormat("MMMM yyyy", Locale.US)

private fun groupLabel(ts: Long, now: Long): String {
    val today = Calendar.getInstance().apply { timeInMillis = now }
    val target = Calendar.getInstance().apply { timeInMillis = ts }
    val sameDay = today.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
        today.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
    if (sameDay) return "Today"
    val yesterday = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
    val isYesterday = yesterday.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
        yesterday.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
    if (isYesterday) return "Yesterday"
    return monthHeaderFmt.format(Date(ts))
}

@HiltViewModel
class HistoryViewModel @Inject constructor(private val entries: EntryDao) : ViewModel() {
    private val _rows = MutableStateFlow<List<EntryEntity>>(emptyList())
    val rows = _rows.asStateFlow()

    suspend fun watch() {
        entries.observeAll().collect { _rows.value = it }
    }
}

/** Full expense history: date-grouped cards, clean search, segmented type filter, summary count. */
@Composable
fun HistoryScreen(
    onOpenLedger: (String) -> Unit,
    vm: HistoryViewModel = hiltViewModel(),
) {
    val rows by vm.rows.collectAsState()
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableIntStateOf(0) } // 0 all, 1 expense, 2 gave, 3 got
    var editEntry by remember { mutableStateOf<EntryEntity?>(null) }

    LaunchedEffect(Unit) { vm.watch() }

    val shown = remember(rows, query, filter) {
        rows.filter {
            when (filter) {
                1 -> it.type == EntryType.EXPENSE
                2 -> it.type == EntryType.GAVE
                3 -> it.type == EntryType.GOT
                else -> true
            }
        }.filter {
            query.isBlank() ||
                it.note.contains(query, true) ||
                it.category.contains(query, true) ||
                it.contactNameSnap.orEmpty().contains(query, true)
        }
    }

    val totalSum = remember(shown) { shown.sumOf { it.amountPaise } }
    val grouped = remember(shown) {
        val now = System.currentTimeMillis()
        shown.groupBy { groupLabel(it.timestamp, now) }.entries.toList()
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                "History",
                style = MaterialTheme.typography.headlineSmall,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                if (shown.isEmpty()) "0 entries"
                else "${shown.size} ${if (shown.size == 1) "entry" else "entries"} • ${formatPaise(totalSum)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }

        SoftSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = "Search note, category, or person"
        )

        SegmentedTabBar(
            options = listOf("All", "Expenses", "Gave", "Got"),
            selectedIndex = filter,
            onSelect = { filter = it }
        )

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 2.dp, bottom = 96.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (grouped.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        title = if (rows.isEmpty()) "No entries yet" else "No matching entries",
                        subtitle = if (rows.isEmpty()) "Tap + to record your first expense or split."
                        else "Try clearing your search or switching filters."
                    )
                }
            } else {
                grouped.forEach { (section, list) ->
                    item(key = "section_$section") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SectionEyebrow(section)
                            KineticCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                                list.forEachIndexed { idx, e ->
                                    if (idx > 0) InsetDivider(startPadding = 66.dp)
                                    EntryRowItem(
                                        entry = e,
                                        onClick = {
                                            if (e.contactPhoneNorm != null) onOpenLedger(e.contactPhoneNorm)
                                            else editEntry = e
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editEntry?.let { e ->
        AddEntrySheet(editEntry = e, onClose = { editEntry = null })
    }
}
