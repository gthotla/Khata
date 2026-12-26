package com.example.khata.ui.contacts

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khata.R
import com.example.khata.data.ContactDao
import com.example.khata.data.ContactEntity
import com.example.khata.data.ContactsReader
import com.example.khata.data.EntryDao
import com.example.khata.domain.formatPaise
import com.example.khata.ui.components.EmptyState
import com.example.khata.ui.components.HeroOverlap
import com.example.khata.ui.components.KhataAvatar
import com.example.khata.ui.components.KhataIcon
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
class PickContactViewModel @Inject constructor(
    private val contacts: ContactDao,
    private val entries: EntryDao,
    private val reader: ContactsReader,
) : ViewModel() {
    private val _contacts = MutableStateFlow<List<ContactEntity>>(emptyList())
    private val _balances = MutableStateFlow<Map<String, Long>>(emptyMap())
    val contactsList = _contacts.asStateFlow()
    val balances = _balances.asStateFlow()

    init {
        viewModelScope.launch {
            combine(contacts.observeAll(), entries.observeBalances()) { cs, bs ->
                _contacts.value = cs
                _balances.value = bs.mapNotNull { b -> b.phoneNorm?.let { it to b.netPaise } }.toMap()
            }.collect {}
        }
    }

    fun sync(onDone: (Int) -> Unit) = viewModelScope.launch {
        val found = reader.readAll()
        if (found.isNotEmpty()) contacts.insertAll(found)
        onDone(found.size)
    }
}

@Composable
fun PickContactScreen(
    selectedPhone: String? = null,
    onBack: () -> Unit,
    onPick: (String) -> Unit,
    onAddNew: () -> Unit,
    onShowSnack: (String) -> Unit,
    vm: PickContactViewModel = hiltViewModel(),
) {
    val ctx = LocalContext.current
    val all by vm.contactsList.collectAsState()
    val balances by vm.balances.collectAsState()
    var query by remember { mutableStateOf("") }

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

    val q = query.trim().lowercase()
    val filtered = remember(all, q) {
        if (q.isEmpty()) all
        else all.filter {
            it.name.lowercase().contains(q) || it.phoneNorm.contains(q) || it.phoneDisplay.contains(q)
        }
    }
    val recent = remember(filtered) {
        filtered.filter { it.lastActivityAt > 0L }.sortedByDescending { it.lastActivityAt }.take(5)
    }
    val recentPhones = remember(recent) { recent.map { it.phoneNorm }.toSet() }
    val others = remember(filtered, recentPhones) {
        filtered.filter { it.phoneNorm !in recentPhones }.sortedBy { it.name.lowercase() }
    }

    val c = Khata.colors
    val openSync: () -> Unit = {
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            RoundIconButton(
                                iconRes = R.drawable.ic_k_left,
                                contentDescription = "Back",
                                onClick = onBack,
                                onHero = true,
                            )
                            Text("Choose contact", style = KhataType.bar20, color = c.onHero)
                        }
                        RoundIconButton(
                            iconRes = R.drawable.ic_k_userplus,
                            contentDescription = "New contact",
                            onClick = onAddNew,
                            onHero = true,
                        )
                    }
                    if (all.isNotEmpty()) {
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
                    .background(c.sheet)
                    .padding(top = 22.dp),
            )
        }

        if (all.isEmpty()) {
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
                                MainButton(label = "Sync phone contacts", onClick = openSync)
                                TextLink(label = "Add one", onClick = onAddNew)
                                TextLink(
                                    label = "Phone settings",
                                    onClick = {
                                        val i = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.fromParts("package", ctx.packageName, null)
                                        }
                                        runCatching { ctx.startActivity(i) }
                                    },
                                )
                            }
                        },
                        modifier = Modifier.widthIn(max = MaxContentWidth),
                    )
                }
            }
        } else {
            if (recent.isNotEmpty()) {
                item(key = "hdr_recent") {
                    Text(
                        "Recent",
                        style = KhataType.section16,
                        color = c.ink,
                        modifier = Modifier
                            .offset(y = -HeroOverlap)
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                    )
                }
                items(recent, key = { "rec_${it.phoneNorm}" }) { person ->
                    val net = balances[person.phoneNorm] ?: 0L
                    PickContactCard(
                        person = person,
                        subtitle = when {
                            net > 0L -> "Owes you ${formatPaise(net)}"
                            net < 0L -> "You owe ${formatPaise(-net)}"
                            else -> "Settled"
                        },
                        subtitleColor = when {
                            net > 0L -> c.credit
                            net < 0L -> c.debit
                            else -> c.muted
                        },
                        selected = person.phoneNorm == selectedPhone,
                        onClick = { onPick(person.phoneNorm) },
                        modifier = Modifier
                            .offset(y = -HeroOverlap)
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                    )
                }
            }

            if (others.isNotEmpty()) {
                item(key = "hdr_others") {
                    Text(
                        "Phone contacts",
                        style = KhataType.section16,
                        color = c.ink,
                        modifier = Modifier
                            .offset(y = -HeroOverlap)
                            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 6.dp),
                    )
                }
                items(others, key = { "all_${it.phoneNorm}" }) { person ->
                    PickContactCard(
                        person = person,
                        subtitle = person.phoneDisplay,
                        subtitleColor = c.muted,
                        selected = person.phoneNorm == selectedPhone,
                        onClick = { onPick(person.phoneNorm) },
                        modifier = Modifier
                            .offset(y = -HeroOverlap)
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                    )
                }
            }

            item(key = "sync_footer") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = -HeroOverlap)
                        .padding(top = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    TextLink(label = "Sync phone contacts", onClick = openSync)
                }
            }
        }
    }
}

@Composable
private fun PickContactCard(
    person: ContactEntity,
    subtitle: String,
    subtitleColor: androidx.compose.ui.graphics.Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Khata.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(c.sheet)
            .border(if (selected) 2.dp else 1.dp, if (selected) c.ink else c.line, RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        KhataAvatar(name = person.name, size = 44.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = person.name,
                style = KhataType.row17,
                color = c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            MoneyText(text = subtitle, style = KhataType.label14, color = subtitleColor)
        }
        if (selected) {
            KhataIcon(resId = R.drawable.ic_k_check, size = 20.dp, tint = c.ink)
        }
    }
}
