package com.example.khata.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.khata.R
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.KhataScrim
import com.example.khata.ui.theme.KhataType

/** Monochrome initials circle — no coloured initials per SPEC.md section 6. */
@Composable
fun KhataAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    onHero: Boolean = false,
) {
    val c = Khata.colors
    val initials = name.trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.take(1).uppercase() }
        .ifEmpty { "?" }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (onHero) c.heroPrimary else c.soft),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            style = KhataType.label14.copy(fontWeight = FontWeight.SemiBold),
            color = if (onHero) c.onHeroPrimary else c.ink,
            maxLines = 1,
        )
    }
}

@Composable
fun KhataBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    onHero: Boolean = false,
    fillColor: Color? = null,
    height: Dp = 6.dp,
) {
    val c = Khata.colors
    val track = if (onHero) c.heroTrack else c.line
    val fill = fillColor ?: if (onHero) c.onHero else c.ink
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(track),
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(height)
                    .clip(CircleShape)
                    .background(fill),
            )
        }
    }
}

@Composable
fun AccountTile(
    name: String,
    type: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
) {
    val c = Khata.colors
    val borderColor = if (selected) c.ink else c.line
    val borderWidth = if (selected) 2.dp else 1.dp
    Row(
        modifier = modifier
            .heightIn(min = height)
            .clip(RoundedCornerShape(14.dp))
            .background(c.sheet)
            .border(borderWidth, borderColor, RoundedCornerShape(14.dp))
            .semantics { this.selected = selected }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AccountIcon(accountName = name, accountType = type, size = 22.dp)
        Text(
            text = name,
            style = KhataType.label15.copy(fontWeight = FontWeight.SemiBold),
            color = c.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun NavRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    @DrawableRes iconRes: Int? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    showChevron: Boolean = true,
    minHeight: Dp = 56.dp,
) {
    val c = Khata.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        when {
            leading != null -> leading()
            iconRes != null -> KhataIcon(resId = iconRes, size = 22.dp, tint = c.ink)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = KhataType.row17,
                color = c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = KhataType.label14,
                    color = c.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            trailing()
        } else if (showChevron) {
            KhataIcon(resId = R.drawable.ic_k_right, size = 18.dp, tint = c.muted)
        }
    }
}

@Composable
fun KeyValueRow(
    key: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = Khata.colors.ink,
    isMoney: Boolean = false,
    showDivider: Boolean = true,
) {
    val c = Khata.colors
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = key, style = KhataType.body16, color = c.muted)
            if (isMoney) {
                MoneyText(text = value, style = KhataType.amount17, color = valueColor)
            } else {
                Text(
                    text = value,
                    style = KhataType.amount17,
                    color = valueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(thickness = 1.dp, color = c.line)
        }
    }
}

@Composable
fun PreviewCard(
    title: String,
    subtitle: String,
    leading: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Khata.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.heroControl)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        leading()
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = KhataType.name19,
                color = c.onHero,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = KhataType.label15,
                color = c.onHeroMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun EmptyState(
    @DrawableRes iconRes: Int,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    val c = Khata.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(c.soft),
            contentAlignment = Alignment.Center,
        ) {
            KhataIcon(resId = iconRes, size = 30.dp, tint = c.ink)
        }
        Text(
            text = title,
            style = KhataType.empty22,
            color = c.ink,
            textAlign = TextAlign.Center,
        )
        Text(
            text = body,
            style = KhataType.body16,
            color = c.muted,
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            Box(modifier = Modifier.padding(top = 8.dp)) { action() }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KhataSheet(
    onDismiss: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Khata.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = c.sheet,
        contentColor = c.ink,
        scrimColor = KhataScrim,
        tonalElevation = 0.dp,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(c.fieldBorder),
                )
            }
            content()
        }
    }
}

@Composable
fun KhataSnack(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val c = Khata.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(c.ink)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        KhataIcon(resId = R.drawable.ic_k_check, size = 18.dp, tint = c.sheet)
        Text(
            text = message,
            style = KhataType.label15.copy(fontWeight = FontWeight.SemiBold),
            color = c.sheet,
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = KhataType.label15.copy(fontWeight = FontWeight.SemiBold),
                color = c.sheet,
                modifier = Modifier
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
            )
        }
    }
}

data class KhataTab(
    val route: String,
    val label: String,
    @DrawableRes val iconRes: Int,
)

@Composable
fun KhataBottomBar(
    tabs: List<KhataTab>,
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Khata.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(c.sheet)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(thickness = 1.dp, color = c.line)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            tabs.forEach { tab ->
                val isSelected = currentRoute == tab.route
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .semantics {
                            selected = isSelected
                            contentDescription = tab.label
                        }
                        .clickable(role = Role.Tab, onClick = { onSelect(tab.route) })
                        .padding(top = 10.dp, bottom = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isSelected) c.soft else Color.Transparent)
                            .padding(horizontal = 18.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        KhataIcon(
                            resId = tab.iconRes,
                            size = 22.dp,
                            tint = if (isSelected) c.ink else c.muted,
                        )
                    }
                    Text(
                        text = tab.label,
                        style = if (isSelected) KhataType.nav13Selected else KhataType.nav13,
                        color = if (isSelected) c.ink else c.muted,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Shared entry row for Home and History per SPEC.md section 8.2. */
@Composable
fun EntryRow(
    title: String,
    subtitle: String,
    amountText: String,
    amountColor: Color,
    leading: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accessibilityLabel: String? = null,
) {
    val c = Khata.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .semantics(mergeDescendants = true) {
                if (accessibilityLabel != null) contentDescription = accessibilityLabel
            }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        leading()
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = KhataType.row17,
                color = c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = KhataType.label14,
                color = c.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        MoneyText(
            text = amountText,
            style = KhataType.amount17,
            color = amountColor,
        )
    }
}
