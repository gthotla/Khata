package com.example.khata

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.khata.data.Prefs
import com.example.khata.ui.KhataNav
import com.example.khata.ui.components.KhataIcon
import com.example.khata.ui.components.MainButton
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.KhataTheme
import com.example.khata.ui.theme.KhataType
import com.example.khata.widget.EXTRA_OPEN_LEDGER_PHONE
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.map

private const val RELOCK_AFTER_MS = 30_000L

/** FragmentActivity base so BiometricPrompt can attach for app lock. */
@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    @Inject lateinit var settings: DataStore<Preferences>
    private var pendingLedgerPhone = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.BLACK),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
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
                else -> isSystemInDarkTheme()
            }
            KhataTheme(dark) {
                if (lockState == null) {
                    Box(Modifier.fillMaxSize().background(Khata.colors.heroBg))
                } else if (lockState == true && !unlocked) {
                    LockGate(onUnlock = { unlocked = true })
                } else {
                    KhataNav(
                        pendingLedgerPhone = pendingLedgerPhone.value,
                        onConsumedPendingLedger = { pendingLedgerPhone.value = null },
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
            .background(Khata.colors.heroBg)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        KhataIcon(resId = R.drawable.ic_k_lock, size = 48.dp, tint = Khata.colors.onHero)
        Spacer(Modifier.height(16.dp))
        Text("Khata is locked", style = KhataType.sheet24, color = Khata.colors.onHero)
        Spacer(Modifier.height(6.dp))
        Text(
            if (failed) "That didn't match. Try again." else "Confirm it's you to open your ledger",
            style = KhataType.body16,
            color = if (failed) Khata.colors.onHeroDebit else Khata.colors.onHeroMuted,
        )
        Spacer(Modifier.height(24.dp))
        MainButton(
            label = if (failed) "Try again" else "Unlock",
            iconRes = R.drawable.ic_k_finger,
            onHero = true,
            onClick = { auth() },
            height = 60.dp,
        )
    }
}
