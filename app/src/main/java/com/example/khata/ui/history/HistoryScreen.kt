package com.example.khata.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khata.R
import com.example.khata.data.EntryDao
import com.example.khata.data.EntryEntity
import com.example.khata.data.EntryType
import com.example.khata.domain.formatHistoryGroup
import com.example.khata.domain.formatPaise
import com.example.khata.domain.formatSigned
import com.example.khata.ui.components.CategoryIconView
import com.example.khata.ui.components.EmptyState
import com.example.khata.ui.components.EntryRow
import com.example.khata.ui.components.HeroOverlap
import com.example.khata.ui.components.HeroPill
import com.example.khata.ui.components.KhataAvatar
import com.example.khata.ui.components.KhataChip
import com.example.khata.ui.components.KhataSearchBar
import com.example.khata.ui.components.MaxContentWidth
import com.example.khata.ui.components.MoneyText
import com.example.khata.ui.components.SheetRadius
import com.example.khata.ui.components.TextLink
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.KhataType
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val entries: EntryDao,
) : ViewModel() {
    private val _all = MutableStateFlow<List<EntryEntity>>(emptyList())
    val all = _all.asStateFlow()

    init {
        viewModelScope.launch { entries.observeAll().collect { _all.value = it } }
    }
}

private enum class HistoryFilter(val label: String) {
    ALL("All"),
    EXPENSES("Expenses"),
    GAVE("Gave"),
    GOT("Got"),
}

private sealed interface HistoryListItem {
    data class Header(val key: String, val label: String, val outPaise: Long) : HistoryListItem
    data class RowItem(val entry: EntryEntity, val showDivider: Boolean) : HistoryListItem
}

@Composable
fun HistoryScreen(
    onAddExpense: () -> Unit,
    onEditEntry: (Long) -> Unit,
    onOpenLedger: (String) -> Unit,
    bottomBar: @Composable () -> Unit,
    vm: HistoryViewModel = hiltViewModel(),
) {
    val all by vm.all.collectAsState()
    var filter by remember { mutableStateOf(HistoryFilter.ALL) }
    var rawQuery by remember { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }

    LaunchedEffect(rawQuery) {
        delay(150)
        debouncedQuery = rawQuery.trim()
    }

    val q = debouncedQuery.lowercase()
    val filtered = remember(all, filter, q) {
        all.filter { e ->
            val typeOk = when (filter) {
                HistoryFilter.ALL -> true
                HistoryFilter.EXPENSES -> e.type == EntryType.EXPENSE
                HistoryFilter.GAVE -> e.type == EntryType.GAVE
                HistoryFilter.GOT -> e.type == EntryType.GOT
            }
            if (!typeOk) return@filter false
            if (q.isEmpty()) return@filter true
            val amountDigits = (e.amountPaise / 100L).toString()
            val formatted = formatPaise(e.amountPaise, withSymbol = false).replace(",", "")
            e.note.lowercase().contains(q) ||
                e.category.lowercase().contains(q) ||
                (e.contactNameSnap?.lowercase()?.contains(q) == true) ||
                (e.contactPhoneNorm?.contains(q) == true) ||
                amountDigits.contains(q) ||
                formatted.contains(q)
        }
    }

    val flatItems = remember(filtered) {
        val grouped = linkedMapOf<String, MutableList<EntryEntity>>()
        filtered.forEach { e ->
            val key = formatHistoryGroup(e.timestamp)
            grouped.getOrPut(key) { mutableListOf() }.add(e)
        }
        buildList {
            grouped.entries.forEach { (label, rows) ->
                val out = rows
                    .filter { it.type == EntryType.EXPENSE || it.type == EntryType.GAVE }
                    .sumOf { it.amountPaise }
                add(HistoryListItem.Header(key = "hdr_$label", label = label, outPaise = out))
                rows.forEachIndexed { idx, row ->
                    add(HistoryListItem.RowItem(entry = row, showDivider = idx < rows.lastIndex))
                }
            }
        }
    }

    val c = Khata.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.sheet),
    ) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                item(key = "hero") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.heroBg)
                            .statusBarsPadding(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = MaxContentWidth)
                                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp + HeroOverlap),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("History", style = KhataType.title40, color = c.onHero)
                                HeroPill(
                                    label = "Add",
                                    iconRes = R.drawable.ic_k_plus,
                                    primary = true,
                                    onClick = onAddExpense,
                                )
                            }
                            if (all.isNotEmpty()) {
                                KhataSearchBar(
                                    query = rawQuery,
                                    onQueryChange = { rawQuery = it },
                                    placeholder = "Search note, category or person",
                                )
                            }
                        }
                    }
                }

                item(key = "sheet_top") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = -HeroOverlap)
                            .clip(RoundedCornerShape(topStart = SheetRadius, topEnd = SheetRadius))
                            .background(c.sheet),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = MaxContentWidth)
                                .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 6.dp),
                        ) {
                            if (all.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    HistoryFilter.entries.forEach { f ->
                                        KhataChip(
                                            label = f.label,
                                            selected = filter == f,
                                            onClick = { filter = f },
                                            compactPadding = true,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (all.isEmpty()) {
                    item(key = "empty_all") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = -HeroOverlap),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            EmptyState(
                                iconRes = R.drawable.ic_k_clock,
                                title = "No entries yet",
                                body = "Tap Add above to record your first expense or payment.",
                                modifier = Modifier.widthIn(max = MaxContentWidth).padding(horizontal = 20.dp),
                            )
                        }
                    }
                } else if (filtered.isEmpty()) {
                    item(key = "empty_filtered") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = -HeroOverlap),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            EmptyState(
                                iconRes = R.drawable.ic_k_search,
                                title = if (q.isNotEmpty()) "No matches for \u201C$debouncedQuery\u201D" else "No entries here",
                                body = if (q.isNotEmpty()) "Try another word, amount or filter." else "Try another filter.",
                                action = {
                                    TextLink(
                                        label = "Show all",
                                        onClick = {
                                            filter = HistoryFilter.ALL
                                            rawQuery = ""
                                        },
                                    )
                                },
                                modifier = Modifier.widthIn(max = MaxContentWidth).padding(horizontal = 20.dp),
                            )
                        }
                    }
                } else {
                    items(
                        items = flatItems,
                        key = { item ->
                            when (item) {
                                is HistoryListItem.Header -> item.key
                                is HistoryListItem.RowItem -> "entry_${item.entry.id}"
                            }
                        },
                    ) { item ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = -HeroOverlap),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = MaxContentWidth)
                                    .padding(horizontal = 20.dp),
                            ) {
                                when (item) {
                                    is HistoryListItem.Header -> {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 18.dp, bottom = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = item.label,
                                                style = KhataType.section16,
                                                color = c.ink,
                                            )
                                            if (item.outPaise > 0L) {
                                                MoneyText(
                                                    text = "${formatPaise(item.outPaise)} out",
                                                    style = KhataType.label14,
                                                    color = c.muted,
                                                )
                                            }
                                        }
                                        HorizontalDivider(thickness = 1.dp, color = c.line)
                                    }
                                    is HistoryListItem.RowItem -> {
                                        val entry = item.entry
                                        val isExpense = entry.type == EntryType.EXPENSE
                                        val isGot = entry.type == EntryType.GOT
                                        val title = entry.note.ifBlank {
                                            when (entry.type) {
                                                EntryType.EXPENSE -> entry.category
                                                EntryType.GAVE -> "You gave"
                                                EntryType.GOT -> "You got"
                                            }
                                        }
                                        val sub = if (isExpense) entry.category else (entry.contactNameSnap ?: entry.contactPhoneNorm ?: "Person")
                                        val amountText = if (isGot) formatSigned(entry.amountPaise) else formatSigned(-entry.amountPaise)
                                        EntryRow(
                                            title = title,
                                            subtitle = sub,
                                            amountText = amountText,
                                            amountColor = if (isGot) c.credit else c.ink,
                                            accessibilityLabel = "$title, $sub, ${if (isGot) "you got" else "spent"} ${formatPaise(entry.amountPaise)}",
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
                                                    KhataAvatar(name = sub, size = 42.dp)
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
                                        if (item.showDivider) {
                                            HorizontalDivider(thickness = 1.dp, color = c.line.copy(alpha = 0.6f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        bottomBar()
    }
}
