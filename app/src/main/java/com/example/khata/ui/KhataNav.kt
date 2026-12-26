package com.example.khata.ui

import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import com.example.khata.ui.add.EntryScreen
import com.example.khata.ui.components.KhataBottomBar
import com.example.khata.ui.components.KhataSnack
import com.example.khata.ui.components.KhataTab
import com.example.khata.ui.contacts.ContactFormScreen
import com.example.khata.ui.contacts.ContactsScreen
import com.example.khata.ui.contacts.PickContactScreen
import com.example.khata.ui.history.HistoryScreen
import com.example.khata.ui.home.HomeScreen
import com.example.khata.ui.ledger.LedgerScreen
import com.example.khata.ui.pay.PayScreen
import com.example.khata.ui.pay.UpiIdScreen
import com.example.khata.ui.reports.ReportsScreen
import com.example.khata.ui.settings.AboutScreen
import com.example.khata.ui.settings.AccountEditScreen
import com.example.khata.ui.settings.AccountsScreen
import com.example.khata.ui.settings.BudgetScreen
import com.example.khata.ui.settings.CategoriesScreen
import com.example.khata.ui.settings.CategoryEditScreen
import com.example.khata.ui.settings.MonthlyEntriesScreen
import com.example.khata.ui.settings.MonthlyRuleEditScreen
import com.example.khata.ui.settings.SettingsScreen
import com.example.khata.ui.settings.WidgetsScreen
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
                    onOpenContacts = { filter -> nav.navigate("settings/contacts?filter=$filter") },
                    onOpenHistory = { navigateTab("history") },
                    onOpenLedger = { phone -> nav.navigate("ledger/${Uri.encode(phone)}") },
                    onOpenEntry = { type -> nav.navigate("entry?type=${type.name}") },
                    onEditEntry = { id -> nav.navigate("entry/$id") },
                    onOpenPay = { phone -> nav.navigate("pay/${Uri.encode(phone)}") },
                    onOpenBudget = { nav.navigate("settings/budget") },
                    onOpenAddAccount = { nav.navigate("settings/accounts/edit?id=-1") },
                    onOpenEditAccount = { id -> nav.navigate("settings/accounts/edit?id=$id") },
                    onOpenNewContact = { nav.navigate("contact/new?select=false") },
                    onShowSnack = { snackMessage = it },
                    bottomBar = bottomBar,
                )
            }
            composable("history") {
                HistoryScreen(
                    onAddExpense = { nav.navigate("entry?type=EXPENSE") },
                    onEditEntry = { id -> nav.navigate("entry/$id") },
                    onOpenLedger = { phone -> nav.navigate("ledger/${Uri.encode(phone)}") },
                    bottomBar = bottomBar,
                )
            }
            composable("reports") {
                ReportsScreen(
                    onOpenLedger = { phone -> nav.navigate("ledger/${Uri.encode(phone)}") },
                    onShowSnack = { snackMessage = it },
                    bottomBar = bottomBar,
                )
            }
            composable("settings") {
                SettingsScreen(
                    onOpenContacts = { nav.navigate("settings/contacts?filter=all") },
                    onOpenBudget = { nav.navigate("settings/budget") },
                    onOpenAccounts = { nav.navigate("settings/accounts") },
                    onOpenCategories = { nav.navigate("settings/categories") },
                    onOpenMonthly = { nav.navigate("settings/monthly") },
                    onOpenWidgets = { nav.navigate("settings/widgets") },
                    onOpenAbout = { nav.navigate("settings/about") },
                    onShowSnack = { snackMessage = it },
                    bottomBar = bottomBar,
                )
            }
            composable("settings/budget") {
                BudgetScreen(
                    onBack = { nav.popBackStack() },
                    onSaved = { msg -> snackMessage = msg; nav.popBackStack() },
                )
            }
            composable("settings/accounts") {
                AccountsScreen(
                    onBack = { nav.popBackStack() },
                    onAddAccount = { nav.navigate("settings/accounts/edit?id=-1") },
                    onEditAccount = { id -> nav.navigate("settings/accounts/edit?id=$id") },
                )
            }
            composable(
                "settings/accounts/edit?id={id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = -1L }),
            ) { entry ->
                val rawId = entry.arguments?.getLong("id") ?: -1L
                AccountEditScreen(
                    editId = rawId.takeIf { it > 0L },
                    onBack = { nav.popBackStack() },
                    onOpenMonthly = { nav.navigate("settings/monthly") },
                    onSaved = { msg -> snackMessage = msg; nav.popBackStack() },
                )
            }
            composable("settings/categories") {
                CategoriesScreen(
                    onBack = { nav.popBackStack() },
                    onAddCategory = { nav.navigate("settings/categories/edit?name=") },
                    onEditCategory = { name -> nav.navigate("settings/categories/edit?name=${Uri.encode(name)}") },
                )
            }
            composable(
                "settings/categories/edit?name={name}",
                arguments = listOf(navArgument("name") { type = NavType.StringType; defaultValue = "" }),
            ) { entry ->
                val raw = entry.arguments?.getString("name").orEmpty()
                CategoryEditScreen(
                    editName = raw.takeIf { it.isNotBlank() }?.let { Uri.decode(it) },
                    onBack = { nav.popBackStack() },
                    onSaved = { msg -> snackMessage = msg; nav.popBackStack() },
                )
            }
            composable("settings/monthly") {
                MonthlyEntriesScreen(
                    onBack = { nav.popBackStack() },
                    onAddRule = { nav.navigate("settings/monthly/edit?id=-1") },
                    onEditRule = { id -> nav.navigate("settings/monthly/edit?id=$id") },
                    onShowSnack = { snackMessage = it },
                )
            }
            composable(
                "settings/monthly/edit?id={id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = -1L }),
            ) { entry ->
                val rawId = entry.arguments?.getLong("id") ?: -1L
                MonthlyRuleEditScreen(
                    editId = rawId.takeIf { it > 0L },
                    onBack = { nav.popBackStack() },
                    onSaved = { msg -> snackMessage = msg; nav.popBackStack() },
                )
            }
            composable("settings/widgets") {
                WidgetsScreen(
                    onBack = { nav.popBackStack() },
                    onShowSnack = { snackMessage = it },
                )
            }
            composable("settings/about") {
                AboutScreen(onBack = { nav.popBackStack() })
            }
            composable(
                "settings/contacts?filter={filter}",
                arguments = listOf(navArgument("filter") { type = NavType.StringType; defaultValue = "all" }),
            ) { entry ->
                val initialFilter = entry.arguments?.getString("filter") ?: "all"
                ContactsScreen(
                    initialFilter = initialFilter,
                    onBack = { nav.popBackStack() },
                    onOpenLedger = { phone -> nav.navigate("ledger/${Uri.encode(phone)}") },
                    onOpenPay = { phone -> nav.navigate("pay/${Uri.encode(phone)}") },
                    onAddContact = { nav.navigate("contact/new?select=false") },
                    onShowSnack = { snackMessage = it },
                )
            }
            composable(
                "ledger/{phone}",
                arguments = listOf(navArgument("phone") { type = NavType.StringType }),
            ) { entry ->
                val phone = Uri.decode(entry.arguments?.getString("phone").orEmpty())
                LedgerScreen(
                    phone = phone,
                    onBack = { nav.popBackStack() },
                    onOpenEntry = { type, p ->
                        nav.navigate("entry?type=${type.name}&phone=${Uri.encode(p)}")
                    },
                    onEditEntry = { id -> nav.navigate("entry/$id") },
                    onOpenPay = { p -> nav.navigate("pay/${Uri.encode(p)}") },
                    onEditContact = { p -> nav.navigate("contact/${Uri.encode(p)}/edit") },
                    onAddToContacts = { p -> nav.navigate("contact/new?select=false&phone=${Uri.encode(p)}") },
                    onShowSnack = { snackMessage = it },
                )
            }
            composable(
                "pay/{phone}",
                arguments = listOf(navArgument("phone") { type = NavType.StringType }),
            ) { entry ->
                val phone = Uri.decode(entry.arguments?.getString("phone").orEmpty())
                PayScreen(
                    phone = phone,
                    onBack = { nav.popBackStack() },
                    onEditUpi = { p -> nav.navigate("pay/${Uri.encode(p)}/upi") },
                    onRecorded = { msg ->
                        snackMessage = msg
                        nav.popBackStack()
                    },
                    onShowSnack = { snackMessage = it },
                )
            }
            composable(
                "pay/{phone}/upi",
                arguments = listOf(navArgument("phone") { type = NavType.StringType }),
            ) { entry ->
                val phone = Uri.decode(entry.arguments?.getString("phone").orEmpty())
                UpiIdScreen(
                    phone = phone,
                    onBack = { nav.popBackStack() },
                    onSaved = {
                        snackMessage = "UPI ID saved"
                        nav.popBackStack()
                    },
                )
            }
            composable(
                "entry?type={type}&phone={phone}",
                arguments = listOf(
                    navArgument("type") { type = NavType.StringType; defaultValue = EntryType.EXPENSE.name },
                    navArgument("phone") { type = NavType.StringType; nullable = true; defaultValue = null },
                ),
            ) { entry ->
                val typeStr = entry.arguments?.getString("type") ?: EntryType.EXPENSE.name
                val type = runCatching { EntryType.valueOf(typeStr) }.getOrDefault(EntryType.EXPENSE)
                val phoneArg = entry.arguments?.getString("phone")?.let { Uri.decode(it) }
                val pickedPhone by entry.savedStateHandle
                    .getStateFlow<String?>("pickedPhone", null)
                    .collectAsState()
                EntryScreen(
                    initialType = type,
                    initialPhone = phoneArg,
                    pickedPhone = pickedPhone,
                    onClearPickedPhone = { entry.savedStateHandle["pickedPhone"] = null },
                    onPickContact = { nav.navigate("contact/pick") },
                    onBack = { nav.popBackStack() },
                    onSaved = { msg ->
                        snackMessage = msg
                        nav.popBackStack()
                    },
                )
            }
            composable(
                "entry/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { entry ->
                val id = entry.arguments?.getLong("id") ?: return@composable
                val pickedPhone by entry.savedStateHandle
                    .getStateFlow<String?>("pickedPhone", null)
                    .collectAsState()
                EntryScreen(
                    editingId = id,
                    pickedPhone = pickedPhone,
                    onClearPickedPhone = { entry.savedStateHandle["pickedPhone"] = null },
                    onPickContact = { nav.navigate("contact/pick") },
                    onBack = { nav.popBackStack() },
                    onSaved = { msg ->
                        snackMessage = msg
                        nav.popBackStack()
                    },
                )
            }
            composable("contact/pick") {
                PickContactScreen(
                    onBack = { nav.popBackStack() },
                    onPick = { phone ->
                        nav.previousBackStackEntry?.savedStateHandle?.set("pickedPhone", phone)
                        nav.popBackStack()
                    },
                    onAddNew = { nav.navigate("contact/new?select=true") },
                    onShowSnack = { snackMessage = it },
                )
            }
            composable(
                "contact/new?select={select}&phone={phone}",
                arguments = listOf(
                    navArgument("select") { type = NavType.BoolType; defaultValue = false },
                    navArgument("phone") { type = NavType.StringType; nullable = true; defaultValue = null },
                ),
            ) { entry ->
                val select = entry.arguments?.getBoolean("select") ?: false
                val initPhone = entry.arguments?.getString("phone")?.let { Uri.decode(it) }
                ContactFormScreen(
                    initialPhone = initPhone,
                    selectOnCreate = select,
                    onBack = { nav.popBackStack() },
                    onOpenExisting = { existingPhone ->
                        nav.popBackStack()
                        nav.navigate("ledger/${Uri.encode(existingPhone)}")
                    },
                    onSaved = { norm, name ->
                        if (select) {
                            nav.popBackStack()
                            nav.previousBackStackEntry?.savedStateHandle?.set("pickedPhone", norm)
                            nav.popBackStack()
                        } else {
                            snackMessage = "$name added"
                            nav.popBackStack()
                            nav.navigate("ledger/${Uri.encode(norm)}")
                        }
                    },
                )
            }
            composable(
                "contact/{phone}/edit",
                arguments = listOf(navArgument("phone") { type = NavType.StringType }),
            ) { entry ->
                val phone = Uri.decode(entry.arguments?.getString("phone").orEmpty())
                ContactFormScreen(
                    editPhone = phone,
                    onBack = { nav.popBackStack() },
                    onOpenExisting = { },
                    onSaved = { _, _ ->
                        snackMessage = "Contact updated"
                        nav.popBackStack()
                    },
                )
            }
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
