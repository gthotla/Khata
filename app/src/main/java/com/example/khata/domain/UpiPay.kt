package com.example.khata.domain

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import androidx.core.net.toUri

/**
 * UPI helpers (PRD section 5). No SDK — plain VIEW intents on `upi://pay`.
 * Detects installed UPI apps with icons & intent availability (similar to Zomato/Swiggy),
 * and never trusts the returning app's result alone; the user confirms instead.
 */

data class UpiApp(
    val packageName: String,
    val label: String,
    val icon: Drawable? = null,
    val handlesIntent: Boolean = true,
)

/** Queries all UPI apps installed on the device (via upi:// intent + known UPI packages). */
fun installedUpiApps(context: Context): List<UpiApp> {
    val pm = context.packageManager
    val found = linkedMapOf<String, UpiApp>()

    val probe = Intent(
        Intent.ACTION_VIEW,
        "upi://pay?pa=test@upi&pn=Test&am=1.00&cu=INR".toUri()
    )

    // 1. Live active upi:// handlers (ready to receive direct VIEW intent).
    val activePackages = mutableSetOf<String>()
    listOf(PackageManager.MATCH_DEFAULT_ONLY, 0).forEach { flags ->
        try {
            pm.queryIntentActivities(probe, flags).forEach { r ->
                val pkg = r.activityInfo?.packageName ?: return@forEach
                activePackages += pkg
                if (!found.containsKey(pkg)) {
                    val label = runCatching {
                        val appInfo = pm.getApplicationInfo(pkg, 0)
                        pm.getApplicationLabel(appInfo).toString()
                    }.getOrElse { r.loadLabel(pm)?.toString() ?: pkg }
                    val icon = runCatching { pm.getApplicationIcon(pkg) }.getOrNull()
                    found[pkg] = UpiApp(pkg, label, icon, handlesIntent = true)
                }
            }
        } catch (_: Exception) {
            // Package visibility fallback below.
        }
    }

    // 2. Disabled/conditional upi:// handlers (e.g. GPay/PhonePe/MobiKwik/BHIM/YONO
    // when their IntentRegistrationActivity is disabled until activated).
    try {
        pm.queryIntentActivities(probe, PackageManager.MATCH_DISABLED_COMPONENTS).forEach { r ->
            val pkg = r.activityInfo?.packageName ?: return@forEach
            if (!found.containsKey(pkg) && pkg != context.packageName) {
                val label = runCatching {
                    val appInfo = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(appInfo).toString()
                }.getOrElse { r.loadLabel(pm)?.toString() ?: pkg }
                val icon = runCatching { pm.getApplicationIcon(pkg) }.getOrNull()
                found[pkg] = UpiApp(pkg, label, icon, handlesIntent = activePackages.contains(pkg))
            }
        }
    } catch (_: Exception) {
        // Ignore on restricted OEMs.
    }

    // 3. Known Indian UPI packages declared in AndroidManifest <queries>.
    KNOWN_UPI_PACKAGES.forEach { (pkg, fallbackName) ->
        if (!found.containsKey(pkg)) {
            try {
                if (pm.getLaunchIntentForPackage(pkg) != null) {
                    val info = pm.getApplicationInfo(pkg, 0)
                    val label = pm.getApplicationLabel(info)?.toString() ?: fallbackName
                    val icon = runCatching { pm.getApplicationIcon(pkg) }.getOrNull()
                    found[pkg] = UpiApp(pkg, label, icon, handlesIntent = activePackages.contains(pkg))
                }
            } catch (_: PackageManager.NameNotFoundException) {
                // Not installed.
            }
        }
    }

    // Prioritize popular UPI apps first, then alphabetical.
    val rank = KNOWN_UPI_PACKAGES.keys.withIndex().associate { it.value to it.index }
    return found.values.sortedWith(
        compareBy<UpiApp> { rank[it.packageName] ?: Int.MAX_VALUE }.thenBy { it.label.lowercase() }
    )
}

private val KNOWN_UPI_PACKAGES = linkedMapOf(
    "com.google.android.apps.nbu.paisa.user" to "Google Pay",
    "com.phonepe.app" to "PhonePe",
    "net.one97.paytm" to "Paytm",
    "in.org.npci.upiapp" to "BHIM",
    "in.amazon.mShop.android.shopping" to "Amazon Pay",
    "com.dreamplug.androidapp" to "CRED",
    "com.cred.club" to "CRED",
    "com.mobikwik_new" to "MobiKwik",
    "com.whatsapp" to "WhatsApp Pay",
    "com.whatsapp.w4b" to "WhatsApp Business",
    "money.super.payments" to "super.money",
    "com.naviapp" to "Navi",
    "com.fampay.in" to "FamPay",
    "money.jupiter" to "Jupiter",
    "indwin.c3.shareapp" to "Slice",
    "com.freecharge.android" to "Freecharge",
    "com.myairtelapp" to "Airtel Thanks",
    "com.sbi.lotusintouch" to "YONO SBI",
    "com.sbi.upi" to "BHIM SBI Pay",
    "com.infrasoft.uboi" to "Union Bank",
    "com.csam.icici.bank.imobile" to "iMobile Pay",
    "com.snapwork.hdfc" to "HDFC Bank",
    "com.hdfcbank.payzapp" to "PayZapp",
    "com.axis.mobile" to "Axis Mobile",
    "com.msf.kbank.mobile" to "Kotak Bank",
    "com.kotak.bank.kmb" to "Kotak811",
    "com.samsung.android.spay" to "Samsung Wallet",
    "com.phonepe.app.business" to "PhonePe Business",
    "com.paytm.merchants" to "Paytm Business",
)

/** Prefilled collect intent for the chosen app. Amount is decimal rupees ("1250.00"). */
fun upiPayIntent(
    packageName: String?,
    upiId: String,
    name: String,
    amountPaise: Long,
    note: String = "Khata settlement",
    schemePrefix: String = "upi://pay",
): Intent {
    val rupees = String.format(java.util.Locale.US, "%d.%02d", amountPaise / 100, kotlin.math.abs(amountPaise % 100))
    val uri = "$schemePrefix?pa=$upiId&pn=${Uri.encode(name)}&am=$rupees&cu=INR&tn=${Uri.encode(note)}".toUri()
    return Intent(Intent.ACTION_VIEW, uri).apply {
        if (packageName != null) setPackage(packageName)
    }
}

/**
 * Resolves the best intent to inject payee details ([upiId], [name], [amountPaise])
 * into [packageName] — tries standard `upi://pay` first, then known app-specific deep links
 * (`tez://upi/pay`, `phonepe://pay`, `ppe://pay`, `paytmmp://pay`), returning null only if
 * the app doesn't expose an enabled payment intent handler.
 */
fun resolveBestUpiIntent(
    context: Context,
    packageName: String,
    upiId: String,
    name: String,
    amountPaise: Long,
    note: String = "Khata settlement",
): Intent? {
    val pm = context.packageManager
    val candidates = mutableListOf(
        upiPayIntent(packageName, upiId, name, amountPaise, note, "upi://pay")
    )
    when (packageName) {
        "com.google.android.apps.nbu.paisa.user" ->
            candidates += upiPayIntent(packageName, upiId, name, amountPaise, note, "tez://upi/pay")
        "com.phonepe.app" -> {
            candidates += upiPayIntent(packageName, upiId, name, amountPaise, note, "phonepe://pay")
            candidates += upiPayIntent(packageName, upiId, name, amountPaise, note, "ppe://pay")
        }
        "net.one97.paytm" ->
            candidates += upiPayIntent(packageName, upiId, name, amountPaise, note, "paytmmp://pay")
    }
    return candidates.firstOrNull { pm.resolveActivity(it, 0) != null }
}

private val VPA_REGEX = Regex("^[a-zA-Z0-9._-]+@[a-zA-Z0-9.-]+$")

/** Extracts and validates `pa=` from a raw VPA or `upi://pay?...` link. */
fun parseUpiId(raw: String): String? {
    val t = raw.trim()
    if (t.isEmpty()) return null
    val candidate = if (!t.contains("://")) {
        t
    } else {
        try {
            t.toUri().getQueryParameter("pa")?.trim()
        } catch (_: Exception) {
            null
        }
    }
    return candidate?.takeIf { VPA_REGEX.matches(it) }
}

/**
 * Derives a payable VPA straight from the phone number: `<10-digit>@upi`.
 * Returns null for non-Indian-length numbers.
 */
fun mobileVpa(phoneNorm: String): String? {
    val digits = phoneNorm.filter(Char::isDigit)
    if (digits.length < 10) return null
    val ten = digits.takeLast(10)
    if (ten.length != 10 || ten[0] < '6') return null
    return "$ten@upi"
}

/**
 * Suggests common Indian mobile-number UPI handles so the user can pick/verify
 * a contact's likely UPI ID with one tap if not saved yet.
 */
fun suggestedMobileVpas(phoneNorm: String): List<String> {
    val digits = phoneNorm.filter(Char::isDigit)
    if (digits.length < 10) return emptyList()
    val ten = digits.takeLast(10)
    if (ten.length != 10 || ten[0] < '6') return emptyList()
    return listOf(
        "$ten@upi",
        "$ten@ybl",
        "$ten@okaxis",
        "$ten@paytm",
        "$ten@ibl",
        "$ten@axl",
    )
}
