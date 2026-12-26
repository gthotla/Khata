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
            var openingPlayed by rememberSaveable { mutableStateOf(false) }
            var isRelockReturn by rememberSaveable { mutableStateOf(false) }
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
                                isRelockReturn = true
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
                when {
                    lockState == null -> {
                        Box(Modifier.fillMaxSize().background(Khata.colors.heroBg))
                    }
                    lockState == true && !unlocked -> {
                        LockGate(
                            playFullAnimation = !isRelockReturn && !openingPlayed,
                            onAnimationDone = { openingPlayed = true },
                            onUnlock = {
                                openingPlayed = true
                                unlocked = true
                            },
                        )
                    }
                    lockState == false && !openingPlayed -> {
                        com.example.khata.ui.lock.OpeningScreen(
                            isLocked = false,
                            playFullAnimation = true,
                            onAnimationComplete = { openingPlayed = true },
                        )
                    }
                    else -> {
                        KhataNav(
                            pendingLedgerPhone = pendingLedgerPhone.value,
                            onConsumedPendingLedger = { pendingLedgerPhone.value = null },
                        )
                    }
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
private fun LockGate(
    playFullAnimation: Boolean,
    onAnimationDone: () -> Unit,
    onUnlock: () -> Unit,
) {
    val activity = LocalContext.current as FragmentActivity
    var failedMsg by remember { mutableStateOf<String?>(null) }
    var noScreenLock by remember { mutableStateOf(false) }
    var animDone by remember { mutableStateOf(!playFullAnimation) }

    fun auth() {
        val mgr = androidx.biometric.BiometricManager.from(activity)
        val hasBio = mgr.canAuthenticate(BIOMETRIC_STRONG or BIOMETRIC_WEAK) ==
            androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS
        val hasCred = mgr.canAuthenticate(
            BIOMETRIC_WEAK or androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
        ) == androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS

        if (!hasBio && !hasCred) {
            noScreenLock = true
            return
        }
        noScreenLock = false

        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    failedMsg = null
                    onUnlock()
                }
                override fun onAuthenticationError(code: Int, errString: CharSequence) {
                    when (code) {
                        BiometricPrompt.ERROR_LOCKOUT, BiometricPrompt.ERROR_LOCKOUT_PERMANENT ->
                            failedMsg = "Too many tries. Wait 30 seconds."
                        BiometricPrompt.ERROR_USER_CANCELED, BiometricPrompt.ERROR_NEGATIVE_BUTTON ->
                            Unit
                        else -> failedMsg = "That didn't match. Try again."
                    }
                }
            }
        )
        val infoBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Khata")
            .setSubtitle("Confirm it's you to open your ledger")
        if (hasBio) {
            infoBuilder
                .setAllowedAuthenticators(BIOMETRIC_STRONG or BIOMETRIC_WEAK)
                .setNegativeButtonText("Cancel")
        } else {
            infoBuilder.setAllowedAuthenticators(
                BIOMETRIC_WEAK or androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        }
        prompt.authenticate(infoBuilder.build())
    }

    LaunchedEffect(animDone) {
        if (animDone) auth()
    }

    com.example.khata.ui.lock.OpeningScreen(
        isLocked = true,
        playFullAnimation = playFullAnimation,
        failedMessage = failedMsg,
        noScreenLock = noScreenLock,
        onUnlockClick = { auth() },
        onOpenSecuritySettings = {
            runCatching {
                activity.startActivity(Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS))
            }
        },
        onAnimationComplete = {
            animDone = true
            onAnimationDone()
        },
    )
}
