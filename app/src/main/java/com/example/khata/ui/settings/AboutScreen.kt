package com.example.khata.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.khata.R
import com.example.khata.ui.components.HeroPage
import com.example.khata.ui.components.KeyValueRow
import com.example.khata.ui.components.RoundIconButton
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.KhataType

@Composable
fun AboutScreen(
    onBack: () -> Unit,
) {
    val ctx = LocalContext.current
    val c = Khata.colors
    val versionName = remember(ctx) {
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "1.0.2" }
            .getOrDefault("1.0.2")
    }

    HeroPage(
        sheetGap = 16.dp,
        hero = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RoundIconButton(iconRes = R.drawable.ic_k_back, contentDescription = "Back", onClick = onBack, onHero = true)
            }
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.heroPrimary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = "Khata",
                    tint = c.onHeroPrimary,
                    modifier = Modifier.size(56.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Khata", style = KhataType.title40, color = c.onHero)
                Text("Version $versionName", style = KhataType.label14, color = c.onHeroMuted)
            }
        },
        sheet = {
            KeyValueRow(key = "Your data", value = "On this phone")
            KeyValueRow(key = "Internet access", value = "Not used")
            KeyValueRow(key = "License", value = "MIT", showDivider = false)
            Text(
                text = "Khata has no account and never uploads your entries. If your phone backs up its apps, that backup can include Khata. Clearing the app's data removes your entries.",
                style = KhataType.body16,
                color = c.muted,
            )
        },
    )
}
