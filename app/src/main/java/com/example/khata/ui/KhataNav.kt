package com.example.khata.ui

import android.net.Uri
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.khata.R
import com.example.khata.data.EntryType
import com.example.khata.ui.add.AddEntrySheet
import com.example.khata.ui.components.KhataBottomBar
import com.example.khata.ui.components.KhataSnack
import com.example.khata.ui.components.KhataTab
import com.example.khata.ui.contacts.ContactsScreen
import com.example.khata.ui.history.HistoryScreen
import com.example.khata.ui.home.HomeScreen
import com.example.khata.ui.ledger.LedgerScreen
import com.example.khata.ui.reports.ReportsScreen
import com.example.khata.ui.settings.SettingsScreen
import kotlinx.coroutines.delay

private val KHATA_TABS = listOf(
    KhataTab("home", "Home", R.drawable.ic_k_home),
    KhataTab("history", "History", R.drawable.ic_k_clock),
    KhataTab("reports", "Reports", R.drawable.ic_k_bars),
    KhataTab("settings", "Settings", R.drawable.ic_k_gear),
)

@Composable
fun KhataNav(
    pendingLedgerPhone: String? = null,
    onConsumedPendingLedger: () -> Unit = {},
) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val isTopTab = KHATA_TABS.any { it.route == route }

    var snackMessage by remember { mutableStateOf<String?>(null) }
    var tempEntryType by remember { mutableStateOf<EntryType?>(null) }
    var tempEditId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(snackMessage) {
        if (snackMessage != null) {
            delay(3_000L)
            snackMessage = null
        }
    }

    LaunchedEffect(pendingLedgerPhone) {
        if (!pendingLedgerPhone.isNullOrBlank()) {
            nav.navigate("ledger/${Uri.encode(pendingLedgerPhone)}") {
                launchSingleTop = true
            }
            onConsumedPendingLedger()
        }
    }

    val navigateTab: (String) -> Unit = { target ->
        nav.navigate(target) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val bottomBar: @Composable () -> Unit = {
        KhataBottomBar(
            tabs = KHATA_TABS,
            currentRoute = route,
            onSelect = navigateTab,
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = nav,
            startDestination = "home",
            enterTransition = { fadeIn(animationSpec = tween(180)) },
            exitTransition = { fadeOut(animationSpec = tween(120)) },
            popEnterTransition = { fadeIn(animationSpec = tween(180)) },
            popExitTransition = { fadeOut(animationSpec = tween(120)) },
        ) {
            composable("home") {
                HomeScreen(
                    onOpenContacts = { nav.navigate("settings/contacts") },
                    onOpenHistory = { navigateTab("history") },
                    onOpenLedger = { phone -> nav.navigate("ledger/${Uri.encode(phone)}") },
                    onOpenEntry = { type -> tempEntryType = type },
                    onEditEntry = { id -> tempEditId = id },
                    onOpenPay = { phone -> nav.navigate("ledger/${Uri.encode(phone)}") },
                    onOpenBudget = { navigateTab("settings") },
                    onOpenAddAccount = { navigateTab("settings") },
                    onOpenEditAccount = { navigateTab("settings") },
                    onOpenNewContact = { nav.navigate("settings/contacts") },
                    onShowSnack = { snackMessage = it },
                    bottomBar = bottomBar,
                )
            }
            composable("history") {
                HistoryScreen(
                    onAddExpense = { tempEntryType = EntryType.EXPENSE },
                    onEditEntry = { id -> tempEditId = id },
                    onOpenLedger = { phone -> nav.navigate("ledger/${Uri.encode(phone)}") },
                    bottomBar = bottomBar,
                )
            }
            composable("reports") {
                Box(modifier = Modifier.fillMaxSize()) {
                    ReportsScreen(
                        onOpenLedger = { phone -> nav.navigate("ledger/${Uri.encode(phone)}") },
                    )
                }
            }
            composable("settings") {
                SettingsScreen(
                    onOpenContacts = { nav.navigate("settings/contacts") },
                )
            }
            composable("settings/contacts") {
                ContactsScreen(
                    onBack = { nav.popBackStack() },
                    onOpenLedger = { phone -> nav.navigate("ledger/${Uri.encode(phone)}") },
                )
            }
            composable(
                "ledger/{phone}",
                arguments = listOf(navArgument("phone") { type = NavType.StringType }),
            ) { entry ->
                val phone = Uri.decode(entry.arguments?.getString("phone").orEmpty())
                LedgerScreen(phone = phone, onBack = { nav.popBackStack() })
            }
        }

        if (tempEntryType != null) {
            AddEntrySheet(
                initialType = tempEntryType ?: EntryType.EXPENSE,
                onClose = { tempEntryType = null },
            )
        }
        if (tempEditId != null) {
            // Temporary hook until Phase 4 replaces AddEntrySheet with full EntryScreen.
            AddEntrySheet(
                initialType = EntryType.EXPENSE,
                onClose = { tempEditId = null },
            )
        }

        snackMessage?.let { msg ->
            KhataSnack(
                message = msg,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (isTopTab) 84.dp else 16.dp)
                    .navigationBarsPadding(),
            )
        }
    }
}
