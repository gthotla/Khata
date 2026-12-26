package com.example.khata.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.khata.data.ContactEntity
import com.example.khata.data.ContactsReader
import com.example.khata.data.EntryEntity
import com.example.khata.data.EntryType
import com.example.khata.domain.formatPaise
import com.example.khata.domain.formatRelativeDate
import com.example.khata.domain.parseUpiId
import com.example.khata.ui.theme.Kinetic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Clean indigo squircle brand mark with ₹ glyph. */
@Composable
fun KhataBrandMark(size: Dp = 32.dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.30f))
            .background(Kinetic.Primary),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "₹",
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (size.value * 0.54f).sp
        )
    }
}

/** Consistent minimal section heading with optional badge count and trailing action. */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    badge: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (badge != null) {
                StatusPill(
                    text = badge,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(
                onClick = onAction,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.height(32.dp)
            ) {
                Text(
                    actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

/** Uppercase quiet label above grouped setting/list sections. */
@Composable
fun SectionEyebrow(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 0.8.sp,
        modifier = modifier.padding(start = 4.dp)
    )
}

/** Crisp pill progress bar with no Material 3 stop indicator dot or track gap. */
@Composable
fun CleanProgressBar(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    height: Dp = 6.dp,
) {
    val clamped = progress.coerceIn(0f, 1f)
    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
        val r = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(color = trackColor, size = size, cornerRadius = r)
        if (clamped > 0f) {
            val w = (size.width * clamped).coerceAtLeast(size.height)
            drawRoundRect(color = color, size = Size(w.coerceAtMost(size.width), size.height), cornerRadius = r)
        }
    }
}

/** Centered empty-state card with tinted circular icon badge, title, and concise guidance. */
@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    KineticCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (action != null) {
                Spacer(Modifier.height(4.dp))
                action()
            }
        }
    }
}

/**
 * Contact avatar: loads [photoUri] when available and falls back to a
 * deterministic colored initials circle with dark-mode-safe contrast.
 */
@Composable
fun InitialAvatar(
    name: String,
    modifier: Modifier = Modifier,
    photoUri: String? = null,
    size: Dp = 42.dp,
) {
    val ctx = LocalContext.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.3f
    val photo by produceState<ImageBitmap?>(initialValue = null, photoUri) {
        value = if (photoUri.isNullOrBlank()) null
        else withContext(Dispatchers.IO) {
            try {
                ctx.contentResolver.openInputStream(Uri.parse(photoUri))?.use { stream ->
                    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                    BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
                }
            } catch (_: Exception) {
                null
            }
        }
    }
    val initials = remember(name) {
        name.trim().split(" ").filter { it.isNotEmpty() }.take(2)
            .map { it.first().uppercase() }.joinToString("")
            .ifEmpty { "?" }
    }
    val (fg, bg) = remember(name, isDark) {
        val lightPalette = listOf(
            Color(0xFF4F46E5) to Color(0xFFEEF2FF),
            Color(0xFF047857) to Color(0xFFECFDF5),
            Color(0xFFB45309) to Color(0xFFFFFBEB),
            Color(0xFF0369A1) to Color(0xFFF0F9FF),
            Color(0xFFBE123C) to Color(0xFFFFF1F2),
            Color(0xFF6D28D9) to Color(0xFFF5F3FF),
        )
        val darkPalette = listOf(
            Color(0xFFA5B4FC) to Color(0xFF252A54),
            Color(0xFF6EE7B7) to Color(0xFF0B3B2E),
            Color(0xFFFCD34D) to Color(0xFF3E2D12),
            Color(0xFF7DD3FC) to Color(0xFF10324A),
            Color(0xFFFDA4AF) to Color(0xFF451926),
            Color(0xFFC4B5FD) to Color(0xFF2D2150),
        )
        val palette = if (isDark) darkPalette else lightPalette
        palette[kotlin.math.abs(name.hashCode()) % palette.size]
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        val bmp = photo
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                initials,
                color = fg,
                fontWeight = FontWeight.Bold,
                style = if (size < 36.dp) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge
            )
        }
    }
}

/** Flat, crisp Kinetic Ledger surface card with subtle hairline border (no muddy shadows). */
@Composable
fun KineticCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
    elevation: Dp = 0.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val border = BorderStroke(0.75.dp, borderColor)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = containerColor,
            shadowElevation = elevation,
            border = border,
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            shadowElevation = elevation,
            border = border,
        ) {
            Column(content = content)
        }
    }
}

/** Inset hairline divider used inside grouped cards to prevent nested box clutter. */
@Composable
fun InsetDivider(
    startPadding: Dp = 16.dp,
    endPadding: Dp = 16.dp,
    modifier: Modifier = Modifier,
) {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
        thickness = 0.75.dp,
        modifier = modifier.padding(start = startPadding, end = endPadding)
    )
}

/** Clean segmented pill track with crisp elevated active segment. */
@Composable
fun SegmentedTabBar(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            options.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .clickable { onSelect(idx) },
                    shape = RoundedCornerShape(11.dp),
                    color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                    border = if (selected) BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)) else null,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                    )
                }
            }
        }
    }
}

/** Clean borderless pill search bar with compact single-line height. */
@Composable
fun SoftSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(
                placeholder,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Icon(
                Icons.Filled.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Clear search",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        textStyle = MaterialTheme.typography.bodyMedium,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
            unfocusedBorderColor = Color.Transparent,
        ),
        singleLine = true,
        modifier = modifier.fillMaxWidth()
    )
}

/** Compact pill badge matching refined Kinetic Ledger status pills. */
@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            maxLines = 1,
        )
    }
}

/**
 * Clean borderless transaction row meant for grouped lists (separated by [InsetDivider]).
 * Keeps title, 2-part subtitle, and tabular amount balanced with no cramped text wrapping.
 */
@Composable
fun EntryRowItem(
    entry: EntryEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isExpense = entry.type == EntryType.EXPENSE
    val isGave = entry.type == EntryType.GAVE
    val amountText = when (entry.type) {
        EntryType.EXPENSE -> "−${formatPaise(entry.amountPaise)}"
        EntryType.GAVE -> "−${formatPaise(entry.amountPaise)}"
        EntryType.GOT -> "+${formatPaise(entry.amountPaise)}"
    }
    val amountColor = when (entry.type) {
        EntryType.GAVE -> MaterialTheme.colorScheme.tertiary
        EntryType.GOT -> MaterialTheme.colorScheme.secondary
        EntryType.EXPENSE -> MaterialTheme.colorScheme.onSurface
    }
    val pillBg = when (entry.type) {
        EntryType.GAVE -> MaterialTheme.colorScheme.tertiaryContainer
        EntryType.GOT -> MaterialTheme.colorScheme.secondaryContainer
        EntryType.EXPENSE -> MaterialTheme.colorScheme.surfaceVariant
    }
    val pillText = when {
        entry.isSplit -> "Split"
        entry.type == EntryType.EXPENSE -> "Expense"
        entry.type == EntryType.GAVE -> "You gave"
        else -> "You got"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isExpense && entry.contactNameSnap == null) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        } else if (entry.contactNameSnap == null) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(pillBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (isGave) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                    contentDescription = null,
                    tint = amountColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        } else {
            InitialAvatar(entry.contactNameSnap, size = 40.dp)
        }

        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                entry.note.ifBlank { entry.contactNameSnap ?: entry.category },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val sub = buildString {
                if (!entry.contactNameSnap.isNullOrBlank() && entry.note.isNotBlank()) {
                    append(entry.contactNameSnap)
                } else {
                    append(entry.category)
                }
                append(" • ")
                append(formatRelativeDate(entry.timestamp).substringBefore(","))
            }
            Text(
                sub,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                amountText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = amountColor,
            )
            Text(
                pillText,
                style = MaterialTheme.typography.labelSmall,
                color = if (isExpense) MaterialTheme.colorScheme.onSurfaceVariant else amountColor,
            )
        }
    }
}

/** Standalone bordered transaction card wrapper (kept for places displaying a single row). */
@Composable
fun EntryRowCard(
    entry: EntryEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    KineticCard(modifier = modifier.fillMaxWidth()) {
        EntryRowItem(entry = entry, onClick = onClick)
    }
}

/** Dialog to manually create a contact when contacts permission isn't granted or person isn't saved. */
@Composable
fun ManualContactDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, phoneNorm: String, phoneDisplay: String, upiId: String?) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var upi by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add contact") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Name") },
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; error = null },
                    label = { Text("Phone number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = upi,
                    onValueChange = { upi = it; error = null },
                    label = { Text("UPI ID (optional)") },
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cleanName = name.trim()
                    val norm = ContactsReader.normalizePhone(phone)
                    val cleanUpi = if (upi.isBlank()) null else parseUpiId(upi)
                    when {
                        cleanName.isEmpty() -> error = "Enter a contact name."
                        norm.length < 7 -> error = "Enter a valid phone number."
                        upi.isNotBlank() && cleanUpi == null -> error = "Invalid UPI ID (example: name@bank)."
                        else -> onSave(cleanName, norm, phone.trim(), cleanUpi)
                    }
                }
            ) { Text("Add") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

/**
 * Scrollable Android-style contact picker dialog showing each contact's photo/initials,
 * name, and phone number with live search and quick manual-add / phone-sync actions.
 */
@Composable
fun ContactPickerDialog(
    contacts: List<ContactEntity>,
    selectedPhone: String?,
    onSelect: (ContactEntity) -> Unit,
    onAddManual: () -> Unit,
    onSyncPhone: () -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(contacts, query) {
        contacts.filter {
            query.isBlank() ||
                it.name.contains(query, ignoreCase = true) ||
                it.phoneDisplay.contains(query, ignoreCase = true) ||
                it.phoneNorm.contains(query)
        }.sortedWith(
            compareByDescending<ContactEntity> { it.lastActivityAt > 0L }
                .thenBy { it.name.lowercase() }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Select Contact", style = MaterialTheme.typography.titleLarge)
                Row {
                    IconButton(onClick = onSyncPhone) {
                        Icon(Icons.Filled.Sync, contentDescription = "Sync phone contacts")
                    }
                    IconButton(onClick = onAddManual) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = "Add contact manually")
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SoftSearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Search name or phone"
                )
                if (filtered.isEmpty()) {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            if (contacts.isEmpty()) "No contacts synced yet."
                            else "No matching contact.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = onSyncPhone) { Text("Sync Phone") }
                            TextButton(onClick = onAddManual) { Text("+ Add New") }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filtered, key = { it.phoneNorm }) { c ->
                            val isSelected = c.phoneNorm == selectedPhone
                            KineticCard(
                                onClick = { onSelect(c) },
                                cornerRadius = 14.dp,
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.surface,
                                borderColor = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    InitialAvatar(c.name, photoUri = c.photoUri, size = 40.dp)
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            c.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            c.phoneDisplay,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            Icons.Filled.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

/**
 * Branded bank & wallet icon:
 * - SBI: classic SBI blue keyhole circle emblem
 * - Union Bank: crimson & royal-blue dual emblem with bold U crest
 * - Cash: emerald wallet icon
 * - Other banks: indigo bank icon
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
