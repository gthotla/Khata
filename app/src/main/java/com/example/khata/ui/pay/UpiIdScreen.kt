package com.example.khata.ui.pay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.khata.R
import com.example.khata.domain.parseUpiId
import com.example.khata.domain.suggestedMobileVpas
import com.example.khata.ui.components.HeroPage
import com.example.khata.ui.components.KhataChip
import com.example.khata.ui.components.KhataField
import com.example.khata.ui.components.MainButton
import com.example.khata.ui.components.RoundIconButton
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.KhataType
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UpiIdScreen(
    phone: String,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    vm: PayViewModel = hiltViewModel(),
) {
    val scope = rememberCoroutineScope()
    LaunchedEffect(phone) { vm.load(phone) }
    val contact by vm.contact.collectAsState()
    val name = vm.displayName(phone)
    val c = Khata.colors

    var upiInput by remember { mutableStateOf("") }
    var initialized by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(contact) {
        if (!initialized && contact != null) {
            upiInput = contact?.upiId.orEmpty()
            initialized = true
        }
    }

    val guesses = remember(phone) { suggestedMobileVpas(phone).take(6) }

    HeroPage(
        sheetGap = 22.dp,
        hero = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundIconButton(
                    iconRes = R.drawable.ic_k_back,
                    contentDescription = "Back",
                    onClick = onBack,
                    onHero = true,
                )
                Text("UPI ID", style = KhataType.bar20, color = c.onHero)
                Box(Modifier.size(44.dp))
            }
            Text(
                text = "Save $name's UPI ID or paste a upi:// link.",
                style = KhataType.body16,
                color = c.onHeroMuted,
            )
        },
        sheet = {
            KhataField(
                label = "UPI ID",
                value = upiInput,
                onValueChange = {
                    upiInput = it
                    error = null
                },
                placeholder = "name@bank",
                error = error,
            )

            if (guesses.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Guesses from phone number", style = KhataType.section16, color = c.ink)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        guesses.forEach { vpa ->
                            KhataChip(
                                label = vpa,
                                selected = upiInput.trim().equals(vpa, ignoreCase = true),
                                onClick = {
                                    upiInput = vpa
                                    error = null
                                },
                            )
                        }
                    }
                    Text(
                        text = "These are guesses. Check that your UPI app shows the right name before you pay.",
                        style = KhataType.label14,
                        color = c.muted,
                    )
                }
            }

            MainButton(
                label = "Use this UPI ID",
                onClick = {
                    val parsed = parseUpiId(upiInput)
                    if (parsed == null) {
                        error = "This doesn't look like a UPI ID. Example: name@bank"
                        return@MainButton
                    }
                    scope.launch {
                        vm.saveUpiId(phone, parsed)
                        onSaved()
                    }
                },
            )
        },
    )
}
