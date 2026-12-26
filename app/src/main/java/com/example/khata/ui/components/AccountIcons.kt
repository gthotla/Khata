package com.example.khata.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.khata.domain.parseRupeesToPaise
import com.example.khata.domain.sanitizeAmountInput

/** Supported money-source account types (no credit cards). */
data class AccountTypeOption(val code: String, val label: String)

val ACCOUNT_TYPES = listOf(
    AccountTypeOption("BANK", "Bank"),
    AccountTypeOption("CASH", "Cash"),
    AccountTypeOption("WALLET", "Wallet"),
    AccountTypeOption("SAVINGS", "Savings"),
    AccountTypeOption("SALARY", "Salary"),
    AccountTypeOption("OTHER", "Other"),
)

fun accountTypeLabel(code: String): String = when (code.uppercase()) {
    "CASH" -> "Cash"
    "WALLET" -> "Digital wallet"
    "SAVINGS" -> "Savings"
    "SALARY" -> "Salary account"
    "OTHER" -> "Other source"
    else -> "Bank account"
}

data class AccountPreset(val name: String, val type: String)

/** Quick-pick Indian banks and money sources with built-in original vector logos. */
val ACCOUNT_PRESETS = listOf(
    AccountPreset("Union Bank", "BANK"),
    AccountPreset("SBI Bank", "BANK"),
    AccountPreset("HDFC Bank", "BANK"),
    AccountPreset("ICICI Bank", "BANK"),
    AccountPreset("Axis Bank", "BANK"),
    AccountPreset("Kotak Bank", "BANK"),
    AccountPreset("Bank of Baroda", "BANK"),
    AccountPreset("PNB", "BANK"),
    AccountPreset("Canara Bank", "BANK"),
    AccountPreset("IndusInd Bank", "BANK"),
    AccountPreset("IDFC First", "BANK"),
    AccountPreset("Yes Bank", "BANK"),
    AccountPreset("Federal Bank", "BANK"),
    AccountPreset("Indian Bank", "BANK"),
    AccountPreset("Bank of India", "BANK"),
    AccountPreset("PhonePe", "WALLET"),
    AccountPreset("Google Pay", "WALLET"),
    AccountPreset("Paytm", "WALLET"),
    AccountPreset("Cash", "CASH"),
    AccountPreset("Savings", "SAVINGS"),
    AccountPreset("Salary", "SALARY"),
)

/** Clean centered monogram emblem for banks without a dedicated geometric symbol. */
@Composable
private fun MonogramBadge(
    label: String,
    bgColor: Color,
    accentColor: Color,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawArc(
                color = accentColor,
                startAngle = -55f,
                sweepAngle = 110f,
                useCenter = false,
                style = Stroke(width = this.size.minDimension * 0.11f, cap = StrokeCap.Round),
                topLeft = Offset(this.size.width * 0.08f, this.size.height * 0.08f),
                size = Size(this.size.width * 0.84f, this.size.height * 0.84f),
            )
        }
        Text(
            text = label,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (size.value * if (label.length >= 3) 0.27f else 0.34f).sp,
            letterSpacing = (-0.5).sp,
        )
    }
}

/**
 * Original geometric vector emblems for Indian banks and money sources.
 * Designed as crisp offline vector icons (no copyrighted photos or network requests).
 */
@Composable
fun AccountIcon(
    accountName: String,
    accountType: String = "BANK",
    size: Dp = 32.dp,
    modifier: Modifier = Modifier,
) {
    val lower = accountName.lowercase()
    when {
        lower.contains("sbi") || lower.contains("state bank") -> {
            Canvas(modifier = modifier.size(size)) {
                val r = this.size.minDimension / 2f
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                drawCircle(color = Color(0xFF0066B2), radius = r)
                drawCircle(color = Color.White, radius = r * 0.28f, center = Offset(cx, cy))
                drawRect(
                    color = Color.White,
                    topLeft = Offset(cx - r * 0.085f, cy),
                    size = Size(r * 0.17f, r * 0.98f),
                )
            }
        }
        lower.contains("union") || lower.contains("uboi") -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(Color(0xFF004C97)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = Color(0xFFD71920),
                        startAngle = 90f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset.Zero,
                        size = this.size,
                    )
                    val pad = this.size.minDimension * 0.25f
                    drawArc(
                        color = Color.White,
                        startAngle = 0f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(pad, pad * 0.8f),
                        size = Size(this.size.width - pad * 2f, this.size.height - pad * 1.6f),
                        style = Stroke(width = this.size.minDimension * 0.16f, cap = StrokeCap.Round)
                    )
                    drawLine(
                        color = Color.White,
                        start = Offset(pad, pad * 0.9f),
                        end = Offset(pad, this.size.height * 0.54f),
                        strokeWidth = this.size.minDimension * 0.16f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = Color.White,
                        start = Offset(this.size.width - pad, pad * 0.9f),
                        end = Offset(this.size.width - pad, this.size.height * 0.54f),
                        strokeWidth = this.size.minDimension * 0.16f,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
        lower.contains("hdfc") -> {
            // Interlocking crimson & navy square mark
            Canvas(modifier = modifier.size(size).clip(CircleShape)) {
                drawRect(color = Color(0xFF004C8F), size = this.size)
                val m = this.size.minDimension * 0.20f
                val inner = this.size.minDimension - m * 2f
                drawRect(
                    color = Color(0xFFED232A),
                    topLeft = Offset(m, m),
                    size = Size(inner, inner),
                    style = Stroke(width = this.size.minDimension * 0.16f)
                )
                drawRect(
                    color = Color.White,
                    topLeft = Offset(m + inner * 0.22f, m + inner * 0.22f),
                    size = Size(inner * 0.56f, inner * 0.56f)
                )
                drawRect(
                    color = Color(0xFF004C8F),
                    topLeft = Offset(m + inner * 0.34f, m + inner * 0.34f),
                    size = Size(inner * 0.32f, inner * 0.32f)
                )
            }
        }
        lower.contains("icici") -> {
            // Saffron orange & maroon curved crest
            Canvas(modifier = modifier.size(size).clip(CircleShape)) {
                val w = this.size.width
                val h = this.size.height
                drawRect(color = Color(0xFFF37E20), size = this.size)
                drawArc(
                    color = Color(0xFF8B1A1A),
                    startAngle = 150f,
                    sweepAngle = 210f,
                    useCenter = true,
                    topLeft = Offset(0f, h * 0.18f),
                    size = Size(w, h)
                )
                drawCircle(color = Color.White, radius = w * 0.09f, center = Offset(w * 0.5f, h * 0.29f))
                drawLine(
                    color = Color.White,
                    start = Offset(w * 0.5f, h * 0.45f),
                    end = Offset(w * 0.5f, h * 0.78f),
                    strokeWidth = w * 0.14f,
                    cap = StrokeCap.Round
                )
            }
        }
        lower.contains("axis") -> {
            // Burgundy bold geometric A chevron
            Canvas(modifier = modifier.size(size).clip(CircleShape)) {
                val w = this.size.width
                val h = this.size.height
                drawRect(color = Color(0xFF97144D), size = this.size)
                val path = Path().apply {
                    moveTo(w * 0.5f, h * 0.20f)
                    lineTo(w * 0.76f, h * 0.76f)
                    lineTo(w * 0.60f, h * 0.76f)
                    lineTo(w * 0.5f, h * 0.52f)
                    lineTo(w * 0.40f, h * 0.76f)
                    lineTo(w * 0.24f, h * 0.76f)
                    close()
                }
                drawPath(path, color = Color.White)
            }
        }
        lower.contains("kotak") -> {
            // Crimson & white rounded infinity ribbon
            Canvas(modifier = modifier.size(size).clip(CircleShape)) {
                val w = this.size.width
                val h = this.size.height
                drawRect(color = Color(0xFFED1C24), size = this.size)
                val s = w * 0.11f
                drawCircle(
                    color = Color.White,
                    radius = w * 0.17f,
                    center = Offset(w * 0.34f, h * 0.50f),
                    style = Stroke(width = s)
                )
                drawCircle(
                    color = Color(0xFF003874),
                    radius = w * 0.17f,
                    center = Offset(w * 0.66f, h * 0.50f),
                    style = Stroke(width = s)
                )
            }
        }
        lower.contains("baroda") || lower.contains("bob") -> {
            // Vibrant orange emblem with white geometric sun-B
            MonogramBadge(
                label = "BOB",
                bgColor = Color(0xFFF26522),
                accentColor = Color(0xFFFFD180),
                size = size,
                modifier = modifier
            )
        }
        lower.contains("pnb") || lower.contains("punjab national") -> {
            // Deep maroon & amber crest
            MonogramBadge(
                label = "PNB",
                bgColor = Color(0xFFA20A3A),
                accentColor = Color(0xFFF7B500),
                size = size,
                modifier = modifier
            )
        }
        lower.contains("canara") -> {
            // Sky blue & golden yellow twin wing triangles
            Canvas(modifier = modifier.size(size).clip(CircleShape)) {
                val w = this.size.width
                val h = this.size.height
                drawRect(color = Color(0xFF009ADE), size = this.size)
                val yellowWing = Path().apply {
                    moveTo(w * 0.22f, h * 0.68f)
                    lineTo(w * 0.50f, h * 0.24f)
                    lineTo(w * 0.56f, h * 0.68f)
                    close()
                }
                val whiteWing = Path().apply {
                    moveTo(w * 0.48f, h * 0.72f)
                    lineTo(w * 0.78f, h * 0.34f)
                    lineTo(w * 0.74f, h * 0.72f)
                    close()
                }
                drawPath(yellowWing, color = Color(0xFFFFCC00))
                drawPath(whiteWing, color = Color.White)
            }
        }
        lower.contains("indusind") -> {
            // Rich burgundy diamond emblem
            Canvas(modifier = modifier.size(size).clip(CircleShape)) {
                val w = this.size.width
                val h = this.size.height
                drawRect(color = Color(0xFF832127), size = this.size)
                val d = Path().apply {
                    moveTo(w * 0.5f, h * 0.22f)
                    lineTo(w * 0.78f, h * 0.5f)
                    lineTo(w * 0.5f, h * 0.78f)
                    lineTo(w * 0.22f, h * 0.5f)
                    close()
                }
                drawPath(d, color = Color.White, style = Stroke(width = w * 0.09f, join = StrokeJoin.Round))
                drawCircle(color = Color(0xFFF6C445), radius = w * 0.10f, center = Offset(w * 0.5f, h * 0.5f))
            }
        }
        lower.contains("idfc") -> {
            // Deep maroon triple bar mark
            Canvas(modifier = modifier.size(size).clip(CircleShape)) {
                val w = this.size.width
                val h = this.size.height
                drawRect(color = Color(0xFF9D1D27), size = this.size)
                val bh = h * 0.11f
                drawRoundRect(Color.White, Offset(w * 0.24f, h * 0.28f), Size(w * 0.52f, bh), CornerRadius(bh / 2f))
                drawRoundRect(Color.White, Offset(w * 0.24f, h * 0.45f), Size(w * 0.36f, bh), CornerRadius(bh / 2f))
                drawRoundRect(Color.White, Offset(w * 0.24f, h * 0.62f), Size(w * 0.20f, bh), CornerRadius(bh / 2f))
            }
        }
        lower.contains("yes bank") || lower.contains("yesbank") -> {
            // Navy blue with crimson checkmark tick
            Canvas(modifier = modifier.size(size).clip(CircleShape)) {
                val w = this.size.width
                val h = this.size.height
                drawRect(color = Color(0xFF003B71), size = this.size)
                val tick = Path().apply {
                    moveTo(w * 0.24f, h * 0.52f)
                    lineTo(w * 0.44f, h * 0.70f)
                    lineTo(w * 0.78f, h * 0.32f)
                }
                drawPath(tick, color = Color(0xFFE31837), style = Stroke(width = w * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        lower.contains("federal") -> {
            MonogramBadge(
                label = "FB",
                bgColor = Color(0xFF004C97),
                accentColor = Color(0xFFF4A900),
                size = size,
                modifier = modifier
            )
        }
        lower.contains("indian bank") -> {
            MonogramBadge(
                label = "IB",
                bgColor = Color(0xFF1A4D8F),
                accentColor = Color(0xFFF4B400),
                size = size,
                modifier = modifier
            )
        }
        lower.contains("bank of india") || lower == "boi" -> {
            MonogramBadge(
                label = "BOI",
                bgColor = Color(0xFF00529B),
                accentColor = Color(0xFFF58220),
                size = size,
                modifier = modifier
            )
        }
        lower.contains("iob") || lower.contains("overseas") -> {
            MonogramBadge(
                label = "IOB",
                bgColor = Color(0xFF003F87),
                accentColor = Color(0xFF60A5FA),
                size = size,
                modifier = modifier
            )
        }
        lower.contains("phonepe") -> {
            MonogramBadge(
                label = "Pe",
                bgColor = Color(0xFF5F259F),
                accentColor = Color(0xFFC4B5FD),
                size = size,
                modifier = modifier
            )
        }
        lower.contains("paytm") -> {
            MonogramBadge(
                label = "P",
                bgColor = Color(0xFF00BAF2),
                accentColor = Color(0xFF002970),
                size = size,
                modifier = modifier
            )
        }
        lower.contains("gpay") || lower.contains("google pay") -> {
            MonogramBadge(
                label = "G",
                bgColor = Color(0xFF1A73E8),
                accentColor = Color(0xFF34A853),
                size = size,
                modifier = modifier
            )
        }
        accountType.equals("CASH", ignoreCase = true) || lower == "cash" -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Payments,
                    contentDescription = accountName,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(size * 0.54f)
                )
            }
        }
        accountType.equals("WALLET", ignoreCase = true) -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(Color(0xFFF3E8FF)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.AccountBalanceWallet,
                    contentDescription = accountName,
                    tint = Color(0xFF7C3AED),
                    modifier = Modifier.size(size * 0.54f)
                )
            }
        }
        accountType.equals("SAVINGS", ignoreCase = true) -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(Color(0xFFCCFBF1)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Savings,
                    contentDescription = accountName,
                    tint = Color(0xFF0F766E),
                    modifier = Modifier.size(size * 0.54f)
                )
            }
        }
        accountType.equals("SALARY", ignoreCase = true) -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Work,
                    contentDescription = accountName,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(size * 0.54f)
                )
            }
        }
        accountType.equals("OTHER", ignoreCase = true) -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.AccountBalanceWallet,
                    contentDescription = accountName,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(size * 0.54f)
                )
            }
        }
        else -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.AccountBalance,
                    contentDescription = accountName,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(size * 0.54f)
                )
            }
        }
    }
}

@Composable
fun AccountEditorContent(
    name: String,
    type: String,
    opening: String,
    onNameChange: (String) -> Unit,
    onTypeChange: (String) -> Unit,
    onOpeningChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Quick pick", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ACCOUNT_PRESETS.forEach { preset ->
                FilterChip(
                    selected = name.equals(preset.name, ignoreCase = true),
                    onClick = {
                        onNameChange(preset.name)
                        onTypeChange(preset.type)
                    },
                    leadingIcon = {
                        AccountIcon(preset.name, preset.type, size = 18.dp)
                    },
                    shape = CircleShape,
                    label = { Text(preset.name) }
                )
            }
        }
        Text("Source type", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ACCOUNT_TYPES.forEach { opt ->
                FilterChip(
                    selected = type == opt.code,
                    onClick = { onTypeChange(opt.code) },
                    shape = CircleShape,
                    label = { Text(opt.label) }
                )
            }
        }
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text("Account name") },
            placeholder = { Text("e.g. HDFC Salary, Cash") },
            shape = RoundedCornerShape(14.dp),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = opening,
            onValueChange = { onOpeningChange(sanitizeAmountInput(it)) },
            label = { Text("Starting balance ₹ (optional)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(14.dp),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Shared Add/Edit account dialog: pick money source type (no credit cards),
 * optionally tap a bank/wallet preset to auto-fill its emblem, type a name,
 * and optionally set an opening balance.
 */
@Composable
fun AccountEditorDialog(
    title: String,
    confirmLabel: String,
    initialName: String = "",
    initialType: String = "BANK",
    initialOpening: String = "",
    onDismiss: () -> Unit,
    onConfirm: (name: String, type: String, openingBalancePaise: Long) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var type by remember { mutableStateOf(initialType) }
    var opening by remember { mutableStateOf(initialOpening) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AccountIcon(accountName = name.ifBlank { type }, accountType = type, size = 34.dp)
                Text(title)
            }
        },
        text = {
            AccountEditorContent(
                name = name,
                type = type,
                opening = opening,
                onNameChange = { name = it },
                onTypeChange = { type = it },
                onOpeningChange = { opening = it },
            )
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = { onConfirm(name.trim(), type, parseRupeesToPaise(opening)) }
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
