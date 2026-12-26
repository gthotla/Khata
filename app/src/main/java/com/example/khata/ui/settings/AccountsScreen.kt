package com.example.khata.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.khata.R
import com.example.khata.domain.formatMinus
import com.example.khata.domain.formatPaise
import com.example.khata.ui.components.AccountIcon
import com.example.khata.ui.components.AutoFitMoneyText
import com.example.khata.ui.components.HeroPage
import com.example.khata.ui.components.KhataIcon
import com.example.khata.ui.components.MainButton
import com.example.khata.ui.components.MoneyText
import com.example.khata.ui.components.RoundIconButton
import com.example.khata.ui.home.HomeViewModel
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.KhataType

@Composable
fun AccountsScreen(
    onBack: () -> Unit,
    onAddAccount: () -> Unit,
    onEditAccount: (Long) -> Unit,
    homeVm: HomeViewModel = hiltViewModel(),
) {
    LaunchedEffect(Unit) { homeVm.start() }
    val accounts by homeVm.accounts.collectAsState()
    val total = accounts.sumOf { it.balancePaise }
    val c = Khata.colors

    HeroPage(
        sheetGap = 16.dp,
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
                RoundIconButton(
                    iconRes = R.drawable.ic_k_plus,
                    contentDescription = "Add account",
                    onClick = onAddAccount,
                    onHero = true,
                )
            }
            Text("Accounts", style = KhataType.title40, color = c.onHero)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("In all accounts", style = KhataType.label14, color = c.onHeroMuted)
                AutoFitMoneyText(
                    text = formatMinus(total),
                    style = KhataType.hero72,
                    color = c.onHero,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        sheet = {
            accounts.forEachIndexed { idx, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .clickable(role = Role.Button) { onEditAccount(row.entity.id) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    AccountIcon(
                        accountName = row.entity.name,
                        accountType = row.entity.type,
                        size = 42.dp,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(row.entity.name, style = KhataType.row17, color = c.ink)
                        MoneyText(
                            text = "Started at ${formatMinus(row.entity.openingBalancePaise)}",
                            style = KhataType.label14,
                            color = c.muted,
                        )
                    }
                    MoneyText(
                        text = formatMinus(row.balancePaise),
                        style = KhataType.amount17,
                        color = if (row.balancePaise < 0L) c.debit else c.ink,
                    )
                    KhataIcon(resId = R.drawable.ic_k_right, size = 18.dp, tint = c.muted)
                }
                if (idx < accounts.lastIndex) {
                    HorizontalDivider(color = c.line.copy(alpha = 0.6f))
                }
            }

            Text(
                text = "Balances are worked out from your entries. Khata never connects to your bank.",
                style = KhataType.label14,
                color = c.muted,
                modifier = Modifier.padding(top = 8.dp),
            )

            MainButton(
                label = "Add account",
                iconRes = R.drawable.ic_k_plus,
                onClick = onAddAccount,
            )
        },
    )
}
