package com.example.khata

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.khata.data.Prefs
import com.example.khata.ui.add.AddEntrySheet
import com.example.khata.ui.contacts.ContactsScreen
import com.example.khata.ui.history.HistoryScreen
import com.example.khata.ui.home.HomeScreen
import com.example.khata.ui.ledger.LedgerScreen
import com.example.khata.ui.reports.ReportsScreen
import com.example.khata.ui.settings.SettingsScreen
import com.example.khata.ui.theme.KhataTheme
import com.example.khata.widget.EXTRA_OPEN_LEDGER_PHONE
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.map

private data class Tab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val TABS = listOf(
    Tab("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    Tab("history", "History", Icons.Filled.History, Icons.Outlined.History),
    Tab("reports", "Reports", Icons.Filled.PieChart, Icons.Outlined.PieChart),
    Tab("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings),
)

private const val RELOCK_AFTER_MS = 30_000L

/** FragmentActivity base so BiometricPrompt can attach for app lock. */
@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    @Inject lateinit var settings: DataStore<Preferences>
    private var pendingLedgerPhone = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingLedgerPhone.value = intent?.getStringExtra(EXTRA_OPEN_LEDGER_PHONE)
        setContent {
            val theme by settings.data.map { it[Prefs.THEME] ?: "system" }
                .collectAsState(initial = "system")
            val lockState by settings.data.map<Preferences, Boolean?> { it[Prefs.APP_LOCK] == true }
                .collectAsState(initial = null)
            var unlocked by rememberSaveable { mutableStateOf(false) }
            var backgroundedAt by rememberSaveable { mutableLongStateOf(0L) }
            val lifecycleOwner = LocalLifecycleOwner.current

            DisposableEffect(lifecycleOwner, lockState) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> {
                            if (!isChangingConfigurations) {
                                backgroundedAt = System.currentTimeMillis()
                            }
                        }
                        Lifecycle.Event.ON_START -> {
                            if (lockState == true && backgroundedAt > 0L &&
                                System.currentTimeMillis() - backgroundedAt > RELOCK_AFTER_MS
                            ) {
                                unlocked = false
                            }
                            backgroundedAt = 0L
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            val dark = when (theme) {
                "light" -> false
                "dark" -> true
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            KhataTheme(dark) {
                if (lockState == null) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                } else if (lockState == true && !unlocked) {
                    LockGate(onUnlock = { unlocked = true })
                } else {
                    KhataNav(
                        pendingLedgerPhone = pendingLedgerPhone.value,
                        onConsumedPendingLedger = { pendingLedgerPhone.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(EXTRA_OPEN_LEDGER_PHONE)?.let {
            pendingLedgerPhone.value = it
        }
    }
}

@Composable
private fun LockGate(onUnlock: () -> Unit) {
    val activity = LocalContext.current as FragmentActivity
    var failed by remember { mutableStateOf(false) }

    fun auth() {
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onUnlock()
                }
                override fun onAuthenticationError(code: Int, errString: CharSequence) {
                    failed = true
                }
            }
        )
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock Khata")
                .setSubtitle("Confirm it's you to open your ledger")
                .setAllowedAuthenticators(BIOMETRIC_STRONG or BIOMETRIC_WEAK)
                .setNegativeButtonText("Cancel")
                .build()
        )
    }

    LaunchedEffect(Unit) { auth() }
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Filled.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text("Khata is locked", style = MaterialTheme.typography.titleLarge)
        if (failed) {
            Spacer(Modifier.height(6.dp))
            Text(
                "Authentication needed to continue.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(16.dp))
        Button(onClick = { auth() }, shape = CircleShape) { Text("Unlock") }
    }
}

@Composable
fun KhataNav(
    pendingLedgerPhone: String? = null,
    onConsumedPendingLedger: () -> Unit = {},
) {
    val nav = rememberNavController()
    var showAdd by remember { mutableStateOf(false) }
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val isTopTab = TABS.any { it.route == route }

    LaunchedEffect(pendingLedgerPhone) {
        if (!pendingLedgerPhone.isNullOrBlank()) {
            nav.navigate("ledger/${Uri.encode(pendingLedgerPhone)}") {
                launchSingleTop = true
            }
            onConsumedPendingLedger()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (isTopTab) {
                Column {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f),
                        thickness = 0.75.dp
                    )
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        TABS.forEach { t ->
                            val selected = route == t.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    nav.navigate(t.route) { launchSingleTop = true; popUpTo("home") }
                                },
                                icon = {
                                    Icon(
                                        if (selected) t.selectedIcon else t.unselectedIcon,
                                        contentDescription = t.label
                                    )
                                },
                                label = { Text(t.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            )
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (route == "home" || route == "history" || route == "reports") {
                FloatingActionButton(
                    onClick = { showAdd = true },
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 2.dp, pressedElevation = 4.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add entry")
                }
            }
        }
    ) { pad ->
        NavHost(nav, startDestination = "home", modifier = Modifier.padding(pad)) {
            composable("home") {
                HomeScreen(
                    onOpenLedger = { nav.navigate("ledger/${Uri.encode(it)}") },
                    onOpenHistory = {
                        nav.navigate("history") { launchSingleTop = true; popUpTo("home") }
                    },
                    onOpenContacts = { nav.navigate("settings/contacts") }
                )
            }
            composable("history") {
                HistoryScreen(onOpenLedger = { nav.navigate("ledger/${Uri.encode(it)}") })
            }
            composable(
                "ledger/{phone}",
                arguments = listOf(navArgument("phone") { type = NavType.StringType })
            ) { entry ->
                LedgerScreen(
                    phone = Uri.decode(entry.arguments?.getString("phone").orEmpty()),
                    onBack = { nav.popBackStack() }
                )
            }
            composable("reports") {
                ReportsScreen(onOpenLedger = { nav.navigate("ledger/${Uri.encode(it)}") })
            }
            composable("settings") {
                SettingsScreen(onOpenContacts = { nav.navigate("settings/contacts") })
            }
            composable("settings/contacts") {
                ContactsScreen(
                    onOpenLedger = { nav.navigate("ledger/${Uri.encode(it)}") },
                    onBack = { nav.popBackStack() }
                )
            }
        }
    }
    if (showAdd) AddEntrySheet(onClose = { showAdd = false })
}
