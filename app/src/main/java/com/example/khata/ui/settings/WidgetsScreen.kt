package com.example.khata.ui.settings

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.khata.R
import com.example.khata.ui.components.HeroPage
import com.example.khata.ui.components.MainButton
import com.example.khata.ui.components.MoneyText
import com.example.khata.ui.components.RoundIconButton
import com.example.khata.ui.components.SoftButton
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.KhataType
import com.example.khata.widget.BalancesWidgetProvider
import com.example.khata.widget.TopOwedWidgetProvider

@Composable
fun WidgetsScreen(
    onBack: () -> Unit,
    onShowSnack: (String) -> Unit,
) {
    val ctx = LocalContext.current
    val c = Khata.colors

    val pinWidget: (Class<*>) -> Unit = { cls ->
        val mgr = AppWidgetManager.getInstance(ctx)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && mgr.isRequestPinAppWidgetSupported) {
            mgr.requestPinAppWidget(ComponentName(ctx, cls), null, null)
        } else {
            onShowSnack("Long-press your home screen, tap Widgets, then pick Khata.")
        }
    }

    HeroPage(
        sheetGap = 20.dp,
        hero = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RoundIconButton(iconRes = R.drawable.ic_k_back, contentDescription = "Back", onClick = onBack, onHero = true)
                Text("Widgets", style = KhataType.bar20, color = c.onHero)
            }
            Text("Keep your balances and top debts on your home screen.", style = KhataType.body16, color = c.onHeroMuted)
        },
        sheet = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(c.sheet)
                    .border(1.dp, c.line, RoundedCornerShape(24.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Khata Balances", style = KhataType.section16, color = c.ink)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("You'll get", style = KhataType.label14, color = c.muted)
                        MoneyText(text = "₹14,200", style = KhataType.name19, color = c.credit)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("You owe", style = KhataType.label14, color = c.muted)
                        MoneyText(text = "₹3,500", style = KhataType.name19, color = c.debit)
                    }
                }
                HorizontalDivider(color = c.line)
                MainButton(label = "Add Balances widget", onClick = { pinWidget(BalancesWidgetProvider::class.java) })
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(c.sheet)
                    .border(1.dp, c.line, RoundedCornerShape(24.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Khata Who you owe", style = KhataType.section16, color = c.ink)
                Text("Quick access to the top two people you owe.", style = KhataType.label14, color = c.muted)
                SoftButton(label = "Add Who you owe widget", onClick = { pinWidget(TopOwedWidgetProvider::class.java) })
            }

            Text(
                text = "Widgets show amounts even when Khata is locked.",
                style = KhataType.label14,
                color = c.muted,
            )
        },
    )
}
