package com.example.khata.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.khata.R
import com.example.khata.domain.formatPaise
import com.example.khata.domain.formatPaiseForInput
import com.example.khata.domain.parseRupeesToPaise
import com.example.khata.domain.sanitizeAmountInput
import com.example.khata.ui.components.HeroPage
import com.example.khata.ui.components.KeyValueRow
import com.example.khata.ui.components.KhataChip
import com.example.khata.ui.components.MainButton
import com.example.khata.ui.components.MoneyText
import com.example.khata.ui.components.RoundIconButton
import com.example.khata.ui.components.RupeeInputTransformation
import com.example.khata.ui.components.scaledStyle
import com.example.khata.ui.home.HomeViewModel
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.KhataType

@Composable
fun BudgetScreen(
    onBack: () -> Unit,
    onSaved: (String) -> Unit,
    vm: SettingsViewModel = hiltViewModel(),
    homeVm: HomeViewModel = hiltViewModel(),
) {
    LaunchedEffect(Unit) { homeVm.start() }
    val savedBudget by vm.budget.collectAsState()
    val monthSpend by homeVm.month.collectAsState()
    val lastMonthSpend by homeVm.lastMonth.collectAsState()

    var amountText by remember { mutableStateOf("") }
    var initialized by remember { mutableStateOf(false) }
    LaunchedEffect(savedBudget) {
        if (!initialized) {
            amountText = if (savedBudget > 0L) formatPaiseForInput(savedBudget) else ""
            initialized = true
        }
    }

    val c = Khata.colors
    val paise = parseRupeesToPaise(amountText)
    val over = paise > 0L && monthSpend > paise

    HeroPage(
        sheetGap = 20.dp,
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
                Text("Monthly budget", style = KhataType.bar20, color = c.onHero)
                Box(Modifier.size(44.dp))
            }

            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicTextField(
                    value = amountText,
                    onValueChange = { amountText = sanitizeAmountInput(it) },
                    singleLine = true,
                    textStyle = scaledStyle(KhataType.hero80).copy(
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
                                MoneyText(text = "₹0", style = KhataType.hero80, color = c.onHeroMuted)
                            }
                            inner()
                        }
                    },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                listOf(2_500_000L to "₹25,000", 4_000_000L to "₹40,000", 5_000_000L to "₹50,000").forEach { (preset, label) ->
                    KhataChip(
                        label = label,
                        selected = paise == preset,
                        onClick = { amountText = formatPaiseForInput(preset) },
                        onHero = true,
                    )
                }
            }
        },
        sheet = {
            KeyValueRow(key = "Spent this month", value = formatPaise(monthSpend), isMoney = true)
            if (paise > 0L) {
                KeyValueRow(
                    key = if (over) "Over by" else "Left to spend",
                    value = formatPaise(if (over) monthSpend - paise else paise - monthSpend),
                    valueColor = if (over) c.debit else c.ink,
                    isMoney = true,
                )
            }
            KeyValueRow(
                key = "Last month",
                value = formatPaise(lastMonthSpend),
                isMoney = true,
                showDivider = false,
            )
            Text(
                text = "Set to ₹0 to turn off the monthly budget bar on Home.",
                style = KhataType.label14,
                color = c.muted,
            )
            MainButton(
                label = "Save budget",
                onClick = {
                    vm.setBudget(paise)
                    onSaved(if (paise > 0L) "Budget saved" else "Budget cleared")
                },
            )
        },
    )
}
