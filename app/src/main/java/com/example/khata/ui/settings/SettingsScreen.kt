package com.example.khata.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.khata.R
import com.example.khata.domain.formatPaise
import com.example.khata.ui.components.HeroPage
import com.example.khata.ui.components.KhataIcon
import com.example.khata.ui.components.KhataSegmented
import com.example.khata.ui.components.KhataToggle
import com.example.khata.ui.components.NavRow
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.KhataType

@Composable
fun SettingsScreen(
    onOpenContacts: () -> Unit,
    onOpenBudget: () -> Unit = {},
    onOpenAccounts: () -> Unit = {},
    onOpenCategories: () -> Unit = {},
    onOpenMonthly: () -> Unit = {},
    onOpenWidgets: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onShowSnack: (String) -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    vm: SettingsViewModel = hiltViewModel(),
) {
    val ctx = LocalContext.current
    val c = Khata.colors
    val contacts by vm.contactsList.collectAsState()
    val accounts by vm.accountsList.collectAsState()
    val cats by vm.cats.collectAsState()
    val rules by vm.rules.collectAsState()
    val budget by vm.budget.collectAsState()
    val lock by vm.lock.collectAsState()
    val reminder by vm.reminder.collectAsState()
    val theme by vm.theme.collectAsState()

    val versionName = remember(ctx) {
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "1.0.2" }
            .getOrDefault("1.0.2")
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            vm.setReminder(true)
        } else {
            vm.setReminder(false)
            onShowSnack("Notifications are off for Khata")
        }
    }

    val toggleBiometric: (Boolean) -> Unit = { enable ->
        if (!enable) {
            vm.setLock(false)
        } else {
            val mgr = BiometricManager.from(ctx)
            val can = mgr.canAuthenticate(BIOMETRIC_STRONG or BIOMETRIC_WEAK)
            if (can != BiometricManager.BIOMETRIC_SUCCESS) {
                onShowSnack("Set up a fingerprint or face in phone settings first")
            } else {
                val activity = ctx as? FragmentActivity
                if (activity != null) {
                    val prompt = BiometricPrompt(
                        activity,
                        ContextCompat.getMainExecutor(activity),
                        object : BiometricPrompt.AuthenticationCallback() {
                            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                                vm.setLock(true)
                            }
                        },
                    )
                    prompt.authenticate(
                        BiometricPrompt.PromptInfo.Builder()
                            .setTitle("Enable app lock")
                            .setSubtitle("Confirm it's you to lock Khata")
                            .setAllowedAuthenticators(BIOMETRIC_STRONG or BIOMETRIC_WEAK)
                            .setNegativeButtonText("Cancel")
                            .build()
                    )
                }
            }
        }
    }

    HeroPage(
        bottomBar = bottomBar,
        sheetGap = 24.dp,
        hero = {
            Text("Settings", style = KhataType.title40, color = c.onHero)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.heroControl)
                    .clickable(role = Role.Button, onClick = onOpenContacts)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(c.heroPrimary),
                    contentAlignment = Alignment.Center,
                ) {
                    KhataIcon(resId = R.drawable.ic_k_users, size = 22.dp, tint = c.onHeroPrimary)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Contacts and balances", style = KhataType.name19, color = c.onHero)
                    Text("${contacts.size} saved", style = KhataType.label14, color = c.onHeroMuted)
                }
                KhataIcon(resId = R.drawable.ic_k_right, size = 18.dp, tint = c.onHeroMuted)
            }
        },
        sheet = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Planning", style = KhataType.section16, color = c.ink, modifier = Modifier.padding(bottom = 6.dp))
                NavRow(
                    title = "Monthly budget",
                    subtitle = if (budget > 0L) formatPaise(budget) else "Not set",
                    iconRes = R.drawable.ic_k_target,
                    minHeight = 52.dp,
                    onClick = onOpenBudget,
                )
                HorizontalDivider(color = c.line.copy(alpha = 0.6f))
                NavRow(
                    title = "Accounts and sources",
                    subtitle = "${accounts.size} added",
                    iconRes = R.drawable.ic_k_bank,
                    minHeight = 52.dp,
                    onClick = onOpenAccounts,
                )
                HorizontalDivider(color = c.line.copy(alpha = 0.6f))
                NavRow(
                    title = "Categories and budgets",
                    subtitle = "${cats.size} categories",
                    iconRes = R.drawable.ic_k_tag,
                    minHeight = 52.dp,
                    onClick = onOpenCategories,
                )
                HorizontalDivider(color = c.line.copy(alpha = 0.6f))
                NavRow(
                    title = "Monthly entries",
                    subtitle = if (rules.isEmpty()) "None yet" else "${rules.size} active",
                    iconRes = R.drawable.ic_k_repeat,
                    minHeight = 52.dp,
                    onClick = onOpenMonthly,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Security and alerts", style = KhataType.section16, color = c.ink, modifier = Modifier.padding(bottom = 6.dp))
                NavRow(
                    title = "Biometric lock",
                    subtitle = "Fingerprint or face",
                    iconRes = R.drawable.ic_k_lock,
                    minHeight = 52.dp,
                    showChevron = false,
                    trailing = { KhataToggle(checked = lock, onCheckedChange = toggleBiometric) },
                    onClick = { toggleBiometric(!lock) },
                )
                HorizontalDivider(color = c.line.copy(alpha = 0.6f))
                val toggleReminder: (Boolean) -> Unit = { enable ->
                    if (!enable) {
                        vm.setReminder(false)
                    } else if (Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED
                    ) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        vm.setReminder(true)
                    }
                }
                NavRow(
                    title = "Daily reminder",
                    subtitle = "Pending balances, once a day",
                    iconRes = R.drawable.ic_k_bell,
                    minHeight = 52.dp,
                    showChevron = false,
                    trailing = { KhataToggle(checked = reminder, onCheckedChange = toggleReminder) },
                    onClick = { toggleReminder(!reminder) },
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Appearance", style = KhataType.section16, color = c.ink)
                val themeIdx = when (theme) {
                    "light" -> 1
                    "dark" -> 2
                    else -> 0
                }
                KhataSegmented(
                    options = listOf("System", "Light", "Dark"),
                    selectedIndex = themeIdx,
                    onSelect = { idx ->
                        vm.setTheme(
                            when (idx) {
                                1 -> "light"
                                2 -> "dark"
                                else -> "system"
                            }
                        )
                    },
                    onHero = false,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("More", style = KhataType.section16, color = c.ink, modifier = Modifier.padding(bottom = 6.dp))
                NavRow(
                    title = "Home screen widgets",
                    subtitle = "Balances, Who you owe",
                    iconRes = R.drawable.ic_k_grid,
                    minHeight = 52.dp,
                    onClick = onOpenWidgets,
                )
                HorizontalDivider(color = c.line.copy(alpha = 0.6f))
                NavRow(
                    title = "About Khata",
                    subtitle = "Version $versionName, stored on this phone",
                    iconRes = R.drawable.ic_k_info,
                    minHeight = 52.dp,
                    onClick = onOpenAbout,
                )
            }
        },
    )
}
