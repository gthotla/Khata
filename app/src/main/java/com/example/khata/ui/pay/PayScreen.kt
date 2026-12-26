package com.example.khata.ui.pay

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.khata.R
import com.example.khata.domain.UpiApp
import com.example.khata.domain.amountYouOwePaise
import com.example.khata.domain.formatPaise
import com.example.khata.domain.formatPaiseForInput
import com.example.khata.domain.installedUpiApps
import com.example.khata.domain.mobileVpa
import com.example.khata.domain.parseRupeesToPaise
import com.example.khata.domain.resolveBestUpiIntent
import com.example.khata.domain.sanitizeAmountInput
import com.example.khata.domain.upiPayIntent
import com.example.khata.ui.components.AccountTile
import com.example.khata.ui.components.AutoFitMoneyText
import com.example.khata.ui.components.HeroPage
import com.example.khata.ui.components.KeyValueRow
import com.example.khata.ui.components.KhataIcon
import com.example.khata.ui.components.KhataSheet
import com.example.khata.ui.components.MainButton
import com.example.khata.ui.components.MoneyText
import com.example.khata.ui.components.RoundIconButton
import com.example.khata.ui.components.RupeeInputTransformation
import com.example.khata.ui.components.SoftButton
import com.example.khata.ui.components.TextLink
import com.example.khata.ui.components.scaledStyle
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.KhataType
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PayScreen(
    phone: String,
    onBack: () -> Unit,
    onEditUpi: (String) -> Unit,
    onRecorded: (String) -> Unit,
    onShowSnack: (String) -> Unit,
    vm: PayViewModel = hiltViewModel(),
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(phone) { vm.load(phone) }

    val contact by vm.contact.collectAsState()
    val accounts by vm.accounts.collectAsState()
    val lastUpiApp by vm.lastUpiApp.collectAsState()

    val owedPaise = amountYouOwePaise(vm.netPaise())
    val name = vm.displayName(phone)
    val displayPhone = vm.displayPhone(phone)
    val c = Khata.colors

    var amountText by rememberSaveable { mutableStateOf("") }
    var initializedAmount by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(owedPaise) {
        if (!initializedAmount && owedPaise > 0L) {
            amountText = formatPaiseForInput(owedPaise)
            initializedAmount = true
        }
    }

    val nonCashAccounts = remember(accounts) {
        val bankOnes = accounts.filter { !it.type.equals("CASH", ignoreCase = true) }
        bankOnes.ifEmpty { accounts }
    }
    var selectedAccount by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(nonCashAccounts) {
        if (selectedAccount.isBlank() && nonCashAccounts.isNotEmpty()) {
            selectedAccount = nonCashAccounts.first().name
        }
    }

    val upiApps = remember(ctx) { installedUpiApps(ctx) }
    var selectedPkg by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(upiApps, lastUpiApp) {
        if (selectedPkg == null && upiApps.isNotEmpty()) {
            selectedPkg = upiApps.firstOrNull { it.packageName == lastUpiApp }?.packageName
                ?: upiApps.first().packageName
        }
    }

    // Saved with rememberSaveable so process death while inside the UPI app still shows "Did it go through?"
    var awaitingConfirm by rememberSaveable { mutableStateOf(false) }
    var pendingAmountPaise by rememberSaveable { mutableStateOf(0L) }
    var pendingAccountName by rememberSaveable { mutableStateOf("") }
    var pendingAppLabel by rememberSaveable { mutableStateOf("UPI") }
    var manualApp by remember { mutableStateOf<UpiApp?>(null) }

    val savedVpa = contact?.upiId?.takeIf { it.isNotBlank() }
    val guessedVpa = mobileVpa(phone)
    val activeVpa = savedVpa ?: guessedVpa
    val vpaSource = when {
        savedVpa != null -> "Saved UPI ID"
        guessedVpa != null -> "Guess from the phone number"
        else -> null
    }

    val amountPaise = parseRupeesToPaise(amountText)
    val balanceAfter = vm.netPaise() + pendingAmountPaise

    val copyText: (String) -> Unit = { value ->
        val cb = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText("Khata", value))
        onShowSnack("Copied")
    }

    if (awaitingConfirm) {
        BackHandler { awaitingConfirm = false }
        HeroPage(
            sheetGap = 20.dp,
            hero = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Did it go through?", style = KhataType.title36, color = c.onHero)
                }
                AutoFitMoneyText(
                    text = formatPaise(pendingAmountPaise),
                    style = KhataType.hero80,
                    color = c.onHero,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            sheet = {
                KeyValueRow(key = "To", value = name)
                KeyValueRow(key = "From", value = pendingAccountName.ifBlank { "UPI" })
                KeyValueRow(key = "Paid with", value = pendingAppLabel)
                KeyValueRow(
                    key = "Balance after",
                    value = when {
                        balanceAfter == 0L -> "Settled up"
                        balanceAfter < 0L -> "You owe ${formatPaise(-balanceAfter)}"
                        else -> "Owes you ${formatPaise(balanceAfter)}"
                    },
                    isMoney = true,
                    showDivider = false,
                )
                MainButton(
                    label = "Yes, record it",
                    onClick = {
                        scope.launch {
                            vm.recordPayment(
                                phone = phone,
                                amountPaise = pendingAmountPaise,
                                accountName = pendingAccountName,
                                appLabel = pendingAppLabel,
                            )
                            awaitingConfirm = false
                            onRecorded("${formatPaise(pendingAmountPaise)} to $name recorded")
                        }
                    },
                )
                SoftButton(
                    label = "No, it did not",
                    onClick = { awaitingConfirm = false },
                )
            },
        )
        return
    }

    HeroPage(
        sheetGap = 22.dp,
        hero = {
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
                Text("Pay $name", style = KhataType.sheet24, color = c.onHero, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Box(Modifier.size(44.dp))
            }

            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicTextField(
                    value = amountText,
                    onValueChange = { amountText = sanitizeAmountInput(it) },
                    singleLine = true,
                    textStyle = scaledStyle(KhataType.hero88).copy(
                        color = c.onHero,
                        textAlign = TextAlign.Center,
                    ),
                    cursorBrush = SolidColor(c.onHero),
                    visualTransformation = RupeeInputTransformation(FontWeight.SemiBold),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                            if (amountText.isEmpty()) {
                                MoneyText(text = "₹0", style = KhataType.hero88, color = c.onHeroMuted)
                            }
                            inner()
                        }
                    },
                )
            }

            val diffText = when {
                owedPaise <= 0L -> "Amount to send"
                amountPaise == owedPaise -> "Full amount you owe"
                amountPaise < owedPaise -> "Part of the ${formatPaise(owedPaise)} you owe"
                else -> "${formatPaise(amountPaise - owedPaise)} more than you owe"
            }
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                MoneyText(text = diffText, style = KhataType.label14, color = c.onHeroMuted)
            }
        },
        sheet = {
            // UPI ID row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = vpaSource ?: "UPI ID",
                        style = KhataType.label14,
                        color = c.muted,
                    )
                    Text(
                        text = activeVpa ?: "Add a UPI ID",
                        style = KhataType.row17,
                        color = if (activeVpa != null) c.ink else c.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TextLink(
                    label = if (activeVpa != null) "Change" else "Add",
                    onClick = { onEditUpi(phone) },
                )
            }

            // From accounts (non-cash preferred)
            if (nonCashAccounts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("From", style = KhataType.label14, color = c.muted)
                    if (nonCashAccounts.size <= 3) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            nonCashAccounts.forEach { acc ->
                                AccountTile(
                                    name = acc.name,
                                    type = acc.type,
                                    selected = selectedAccount == acc.name,
                                    onClick = { selectedAccount = acc.name },
                                    height = 52.dp,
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
                            nonCashAccounts.forEach { acc ->
                                AccountTile(
                                    name = acc.name,
                                    type = acc.type,
                                    selected = selectedAccount == acc.name,
                                    onClick = { selectedAccount = acc.name },
                                    height = 52.dp,
                                    modifier = Modifier.width(114.dp),
                                )
                            }
                        }
                    }
                }
            }

            // No UPI apps installed
            if (upiApps.isEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("No UPI apps found", style = KhataType.section16, color = c.ink)
                    Text(
                        "Copy these details and pay from another device or bank app.",
                        style = KhataType.body16,
                        color = c.muted,
                    )
                    CopyDetailRow(label = "UPI ID", value = activeVpa ?: displayPhone, onCopy = copyText)
                    CopyDetailRow(label = "Phone", value = displayPhone, onCopy = copyText)
                    CopyDetailRow(label = "Amount", value = formatPaise(amountPaise), onCopy = copyText)
                }
            } else {
                // App grid (4 per row)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Pay with", style = KhataType.label14, color = c.muted)
                    val tiles = upiApps.take(7)
                    val allEntries = tiles + listOf(null) // null = "Other apps"
                    allEntries.chunked(4).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowItems.forEach { app ->
                                val isOther = app == null
                                val isSelected = !isOther && app!!.packageName == selectedPkg
                                UpiAppTile(
                                    app = app,
                                    selected = isSelected,
                                    onClick = {
                                        if (isOther) {
                                            if (activeVpa == null) {
                                                onEditUpi(phone)
                                                return@UpiAppTile
                                            }
                                            val chooser = Intent.createChooser(
                                                upiPayIntent(null, activeVpa, name, amountPaise),
                                                "Pay with",
                                            )
                                            pendingAmountPaise = amountPaise
                                            pendingAccountName = selectedAccount
                                            pendingAppLabel = "UPI"
                                            awaitingConfirm = true
                                            runCatching { ctx.startActivity(chooser) }
                                        } else {
                                            selectedPkg = app!!.packageName
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(4 - rowItems.size) {
                                Box(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                val chosenApp = upiApps.firstOrNull { it.packageName == selectedPkg }
                val btnLabel = when {
                    activeVpa == null -> "Add a UPI ID"
                    chosenApp != null && amountPaise > 0L -> "Pay ${formatPaise(amountPaise)} with ${chosenApp.label}"
                    else -> "Pay ${formatPaise(amountPaise)}"
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    MainButton(
                        label = btnLabel,
                        enabled = activeVpa == null || amountPaise > 0L,
                        onClick = {
                            if (activeVpa == null) {
                                onEditUpi(phone)
                                return@MainButton
                            }
                            val targetApp = chosenApp ?: upiApps.first()
                            vm.saveLastUpiApp(targetApp.packageName)
                            val intent = resolveBestUpiIntent(
                                context = ctx,
                                packageName = targetApp.packageName,
                                upiId = activeVpa,
                                name = name,
                                amountPaise = amountPaise,
                            )
                            if (intent == null) {
                                manualApp = targetApp
                            } else {
                                pendingAmountPaise = amountPaise
                                pendingAccountName = selectedAccount
                                pendingAppLabel = targetApp.label
                                awaitingConfirm = true
                                runCatching { ctx.startActivity(intent) }
                            }
                        },
                    )
                    if (activeVpa != null && chosenApp != null) {
                        Text(
                            text = "Opens ${chosenApp.label} with the details filled in",
                            style = KhataType.label14,
                            color = c.muted,
                        )
                    }
                }
            }
        },
    )

    manualApp?.let { app ->
        val tenDigits = phone.filter(Char::isDigit).takeLast(10)
        KhataSheet(onDismiss = { manualApp = null }) {
            Text("Pay in ${app.label}", style = KhataType.sheet24, color = c.ink)
            Text(
                "${app.label} doesn't accept prefilled links. Follow these steps:",
                style = KhataType.body16,
                color = c.muted,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("1. Copy $tenDigits", style = KhataType.body16, color = c.ink)
                Text("2. Open ${app.label} and send ${formatPaise(amountPaise)}", style = KhataType.body16, color = c.ink)
                Text("3. Come back to Khata to record it", style = KhataType.body16, color = c.ink)
            }
            SoftButton(label = "Copy number", iconRes = R.drawable.ic_k_copy, onClick = { copyText(tenDigits) })
            MainButton(
                label = "Open ${app.label}",
                onClick = {
                    manualApp = null
                    pendingAmountPaise = amountPaise
                    pendingAccountName = selectedAccount
                    pendingAppLabel = app.label
                    awaitingConfirm = true
                    ctx.packageManager.getLaunchIntentForPackage(app.packageName)?.let {
                        runCatching { ctx.startActivity(it) }
                    }
                },
            )
        }
    }
}

@Composable
private fun UpiAppTile(
    app: UpiApp?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Khata.colors
    val iconBitmap = remember(app?.packageName) {
        app?.icon?.let { runCatching { it.toBitmap(120, 120).asImageBitmap() }.getOrNull() }
    }
    Column(
        modifier = modifier
            .semantics { this.selected = selected }
            .clickable(role = Role.RadioButton, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .then(
                        if (selected) Modifier.border(2.dp, c.ink, RoundedCornerShape(19.dp)).padding(3.dp)
                        else Modifier.padding(3.dp)
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.soft),
                contentAlignment = Alignment.Center,
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = app?.label,
                        modifier = Modifier.size(60.dp).clip(RoundedCornerShape(16.dp)),
                    )
                } else {
                    KhataIcon(
                        resId = if (app == null) R.drawable.ic_k_grid else R.drawable.ic_k_wallet,
                        size = 24.dp,
                        tint = c.ink,
                    )
                }
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .offset(x = 2.dp, y = (-2).dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(c.ink),
                    contentAlignment = Alignment.Center,
                ) {
                    KhataIcon(resId = R.drawable.ic_k_check, size = 12.dp, tint = c.sheet)
                }
            }
        }
        Text(
            text = app?.label ?: "Other apps",
            style = KhataType.label14,
            color = c.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CopyDetailRow(
    label: String,
    value: String,
    onCopy: (String) -> Unit,
) {
    val c = Khata.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(c.soft)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = KhataType.label14, color = c.muted)
            Text(value, style = KhataType.row17, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        RoundIconButton(
            iconRes = R.drawable.ic_k_copy,
            contentDescription = "Copy $label",
            onClick = { onCopy(value) },
            onHero = false,
            iconSize = 18.dp,
        )
    }
}
