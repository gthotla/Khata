package com.example.khata.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.example.khata.data.EntryDao
import com.example.khata.data.EntryEntity
import com.example.khata.data.EntryType
import com.example.khata.ui.add.AddEntrySheet
import com.example.khata.ui.components.EntryRowCard
import com.example.khata.ui.components.KhataBrandMark
import com.example.khata.ui.components.SegmentedTabBar
import com.example.khata.ui.components.SoftSearchField
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@HiltViewModel
class HistoryViewModel @Inject constructor(private val entries: EntryDao) : ViewModel() {
    private val _rows = MutableStateFlow<List<EntryEntity>>(emptyList())
    val rows = _rows.asStateFlow()

    suspend fun watch() {
        entries.observeAll().collect { _rows.value = it }
    }
}

/** Full expense history: every entry, searchable, filterable by type, editable. */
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

    Column(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            Modifier.padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KhataBrandMark(size = 32.dp)
            Column {
                Text("History", style = MaterialTheme.typography.titleLarge)
                Text(
                    "${rows.size} TOTAL ENTRIES",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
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
        if (shown.isEmpty()) {
            Text(
                if (rows.isEmpty()) "No entries yet — tap + to add your first one."
                else "No matching entries.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 84.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(shown, key = { it.id }) { e ->
                EntryRowCard(
                    entry = e,
                    onClick = {
                        if (e.contactPhoneNorm != null) onOpenLedger(e.contactPhoneNorm)
                        else editEntry = e
                    }
                )
            }
        }
    }

    editEntry?.let { e ->
        AddEntrySheet(editEntry = e, onClose = { editEntry = null })
    }
}
