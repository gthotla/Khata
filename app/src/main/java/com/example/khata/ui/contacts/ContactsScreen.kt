package com.example.khata.ui.contacts

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khata.R
import com.example.khata.data.ContactDao
import com.example.khata.data.ContactsReader
import com.example.khata.data.EntryDao
import com.example.khata.domain.PeopleSummary
import com.example.khata.domain.PersonRow
import com.example.khata.domain.dialPhoneSafe
import com.example.khata.domain.formatPaise
import com.example.khata.domain.mergePeople
import com.example.khata.domain.sendPaymentReminder
import com.example.khata.domain.summarizePeople
import com.example.khata.ui.components.AutoFitMoneyText
import com.example.khata.ui.components.EmptyState
import com.example.khata.ui.components.HeroOverlap
import com.example.khata.ui.components.KhataAvatar
import com.example.khata.ui.components.KhataChip
import com.example.khata.ui.components.KhataSearchBar
import com.example.khata.ui.components.MainButton
import com.example.khata.ui.components.MaxContentWidth
import com.example.khata.ui.components.MoneyText
import com.example.khata.ui.components.RoundIconButton
import com.example.khata.ui.components.SheetRadius
import com.example.khata.ui.components.TextLink
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.KhataType
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

@HiltViewModel
class ContactsViewModel @Inject constructor(
    private val contacts: ContactDao,
    private val entries: EntryDao,
    private val reader: ContactsReader,
) : ViewModel() {
    private val _summary = MutableStateFlow(
        PeopleSummary(emptyList(), 0L, 0L, 0, 0, 0)
    )
    val summary = _summary.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                contacts.observeAll(),
                entries.observeBalances(),
                entries.latestSnapshots(),
            ) { cs, bs, snaps ->
                summarizePeople(mergePeople(cs, bs, snaps))
            }.collect { _summary.value = it }
        }
    }

    fun sync(onDone: (Int) -> Unit) = viewModelScope.launch {
        val found = reader.readAll()
        if (found.isNotEmpty()) contacts.insertAll(found)
        onDone(found.size)
    }
}

private enum class ContactsFilter { ALL, OWE_ME, I_OWE, SETTLED }

@Composable
fun ContactsScreen(
    initialFilter: String = "all",
    onBack: () -> Unit,
    onOpenLedger: (String) -> Unit,
    onOpenPay: (String) -> Unit = onOpenLedger,
    onAddContact: () -> Unit = {},
    onShowSnack: (String) -> Unit = {},
    vm: ContactsViewModel = hiltViewModel(),
) {
    val ctx = LocalContext.current
    val summary by vm.summary.collectAsState()
    var query by remember { mutableStateOf("") }
    var filter by remember {
        mutableStateOf(
            when (initialFilter) {
                "owe_me" -> ContactsFilter.OWE_ME
                "i_owe" -> ContactsFilter.I_OWE
                "settled" -> ContactsFilter.SETTLED
                else -> ContactsFilter.ALL
            }
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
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

    val triggerSync: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            ctx, Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            vm.sync { count ->
                onShowSnack(if (count > 0) "Synced $count contacts" else "No contacts found on this phone")
            }
        } else {
            permLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    val q = query.trim().lowercase()
    val filtered = remember(summary.rows, filter, q) {
        summary.rows.filter { p ->
            val fOk = when (filter) {
                ContactsFilter.ALL -> true
                ContactsFilter.OWE_ME -> p.netPaise > 0L
                ContactsFilter.I_OWE -> p.netPaise < 0L
                ContactsFilter.SETTLED -> p.isSettled
            }
            if (!fOk) return@filter false
            if (q.isEmpty()) return@filter true
            p.name.lowercase().contains(q) ||
                p.phoneNorm.contains(q) ||
                p.phoneDisplay.contains(q)
        }
    }

    val c = Khata.colors
    val net = summary.netPaise
    val netLabel = when {
        net > 0L -> "Overall you are owed"
        net < 0L -> "Overall you owe"
        else -> "All settled"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(c.sheet),
        contentPadding = PaddingValues(bottom = 28.dp),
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
                        RoundIconButton(
                            iconRes = R.drawable.ic_k_left,
                            contentDescription = "Back",
                            onClick = onBack,
                            onHero = true,
                        )
                        Text("Contacts", style = KhataType.bar20, color = c.onHero)
                        RoundIconButton(
                            iconRes = R.drawable.ic_k_userplus,
                            contentDescription = "Add contact",
                            onClick = onAddContact,
                            onHero = true,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(netLabel, style = KhataType.label14, color = c.onHeroMuted)
                        AutoFitMoneyText(
                            text = formatPaise(kotlin.math.abs(net)),
                            style = KhataType.hero72,
                            color = c.onHero,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (summary.toCollectPaise > 0L || summary.toPayPaise > 0L) {
                            MoneyText(
                                text = "${formatPaise(summary.toCollectPaise)} to collect, ${formatPaise(summary.toPayPaise)} to pay",
                                style = KhataType.label14,
                                color = c.onHeroMuted,
                            )
                        }
                    }

                    if (summary.rows.isNotEmpty()) {
                        KhataSearchBar(
                            query = query,
                            onQueryChange = { query = it },
                            placeholder = "Search name or phone",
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
                        .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 10.dp),
                ) {
                    if (summary.rows.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            KhataChip(
                                label = "All ${summary.rows.size}",
                                selected = filter == ContactsFilter.ALL,
                                onClick = { filter = ContactsFilter.ALL },
                                compactPadding = true,
                            )
                            KhataChip(
                                label = "Owe me ${summary.oweMeCount}",
                                selected = filter == ContactsFilter.OWE_ME,
                                onClick = { filter = ContactsFilter.OWE_ME },
                                compactPadding = true,
                            )
                            KhataChip(
                                label = "I owe ${summary.iOweCount}",
                                selected = filter == ContactsFilter.I_OWE,
                                onClick = { filter = ContactsFilter.I_OWE },
                                compactPadding = true,
                            )
                            KhataChip(
                                label = "Settled ${summary.settledCount}",
                                selected = filter == ContactsFilter.SETTLED,
                                onClick = { filter = ContactsFilter.SETTLED },
                                compactPadding = true,
                            )
                        }
                    }
                }
            }
        }

        if (summary.rows.isEmpty()) {
            item(key = "empty") {
                Box(
                    modifier = Modifier.fillMaxWidth().offset(y = -HeroOverlap),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    EmptyState(
                        iconRes = R.drawable.ic_k_users,
                        title = "No contacts yet",
                        body = "Sync from your phone or add someone by hand.",
                        action = {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                            ) {
                                MainButton(label = "Sync phone contacts", onClick = triggerSync)
                                TextLink(label = "Add one", onClick = onAddContact)
                            }
                        },
                        modifier = Modifier.widthIn(max = MaxContentWidth),
                    )
                }
            }
        } else if (filtered.isEmpty()) {
            item(key = "empty_filter") {
                Box(
                    modifier = Modifier.fillMaxWidth().offset(y = -HeroOverlap),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    EmptyState(
                        iconRes = R.drawable.ic_k_search,
                        title = "No people here",
                        body = "Try another filter or search term.",
                        action = {
                            TextLink(
                                label = "Show all",
                                onClick = {
                                    filter = ContactsFilter.ALL
                                    query = ""
                                },
                            )
                        },
                    )
                }
            }
        } else {
            itemsIndexed(
                items = filtered,
                key = { _, p -> p.phoneNorm },
            ) { idx, person ->
                Box(
                    modifier = Modifier.fillMaxWidth().offset(y = -HeroOverlap),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = MaxContentWidth)
                            .padding(horizontal = 20.dp),
                    ) {
                        ContactRowItem(
                            person = person,
                            onClick = { onOpenLedger(person.phoneNorm) },
                            onCall = { dialPhoneSafe(ctx, person.phoneDisplay) },
                            onRemind = {
                                val first = person.name.substringBefore(" ")
                                sendPaymentReminder(
                                    ctx,
                                    person.phoneNorm,
                                    "Hi $first, quick reminder that ${formatPaise(person.netPaise)} is pending on Khata.",
                                )
                            },
                            onPay = { onOpenPay(person.phoneNorm) },
                        )
                        if (idx < filtered.lastIndex) {
                            HorizontalDivider(thickness = 1.dp, color = c.line.copy(alpha = 0.6f))
                        }
                    }
                }
            }

            item(key = "sync_footer") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = -HeroOverlap)
                        .padding(top = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    TextLink(label = "Sync phone contacts", onClick = triggerSync)
                }
            }
        }
    }
}

@Composable
private fun ContactRowItem(
    person: PersonRow,
    onClick: () -> Unit,
    onCall: () -> Unit,
    onRemind: () -> Unit,
    onPay: () -> Unit,
) {
    val c = Khata.colors
    val statusText = when {
        person.netPaise > 0L -> "Owes you ${formatPaise(person.netPaise)}"
        person.netPaise < 0L -> "You owe ${formatPaise(-person.netPaise)}"
        person.hasEntries -> "Settled up"
        else -> "No entries"
    }
    val statusColor = when {
        person.netPaise > 0L -> c.credit
        person.netPaise < 0L -> c.debit
        else -> c.muted
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        KhataAvatar(name = person.name, size = 46.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = person.name,
                style = KhataType.name19,
                color = c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            MoneyText(text = statusText, style = KhataType.label14, color = statusColor)
        }
        if (person.netPaise != 0L) {
            RoundIconButton(
                iconRes = R.drawable.ic_k_phone,
                contentDescription = "Call ${person.name}",
                onClick = onCall,
                onHero = false,
                iconSize = 18.dp,
            )
            if (person.netPaise > 0L) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(CircleShape)
                        .background(c.soft)
                        .clickable(role = Role.Button, onClick = onRemind)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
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
                        .widthIn(min = 64.dp)
                        .clip(CircleShape)
                        .background(c.primary)
                        .clickable(role = Role.Button, onClick = onPay)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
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
