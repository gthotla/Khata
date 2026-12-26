package com.example.khata.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.KhataType

@Composable
fun RoundIconButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onHero: Boolean = true,
    enabled: Boolean = true,
    iconSize: Dp = 21.dp,
    tintOverride: Color? = null,
    backgroundOverride: Color? = null,
) {
    val c = Khata.colors
    val bg = backgroundOverride ?: if (onHero) c.heroControl else c.soft
    val tint = tintOverride ?: when {
        !enabled -> c.switchOff
        onHero -> c.onHero
        else -> c.ink
    }
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        KhataIcon(
            resId = iconRes,
            size = iconSize,
            tint = tint,
            contentDescription = contentDescription,
        )
    }
}

@Composable
fun HeroPill(
    label: String,
    @DrawableRes iconRes: Int? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
) {
    val c = Khata.colors
    val bg = if (primary) c.heroPrimary else c.heroControl
    val fg = if (primary) c.onHeroPrimary else c.onHero
    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
            .widthIn(min = 84.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        if (iconRes != null) {
            KhataIcon(resId = iconRes, size = 18.dp, tint = fg)
        }
        Text(
            text = label,
            style = KhataType.body16.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PillButtonBase(
    label: String,
    onClick: () -> Unit,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null,
    enabled: Boolean = true,
    height: Dp = 56.dp,
) {
    val c = Khata.colors
    val bg = if (enabled) container else c.soft
    val fg = if (enabled) content else c.muted
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = height)
            .clip(CircleShape)
            .background(bg)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = fg.copy(alpha = 0.12f)),
                onClick = onClick,
            )
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        if (iconRes != null) {
            KhataIcon(resId = iconRes, size = 20.dp, tint = fg)
        }
        Text(
            text = label,
            style = KhataType.amount17,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun MainButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null,
    enabled: Boolean = true,
    onHero: Boolean = false,
    height: Dp = 56.dp,
) {
    val c = Khata.colors
    PillButtonBase(
        label = label,
        onClick = onClick,
        container = if (onHero) c.heroPrimary else c.primary,
        content = if (onHero) c.onHeroPrimary else c.onPrimary,
        modifier = modifier,
        iconRes = iconRes,
        enabled = enabled,
        height = height,
    )
}

@Composable
fun SoftButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null,
    enabled: Boolean = true,
    onHero: Boolean = false,
    height: Dp = 56.dp,
) {
    val c = Khata.colors
    PillButtonBase(
        label = label,
        onClick = onClick,
        container = if (onHero) c.heroControl else c.soft,
        content = if (onHero) c.onHero else c.ink,
        modifier = modifier,
        iconRes = iconRes,
        enabled = enabled,
        height = height,
    )
}

@Composable
fun DangerButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null,
    enabled: Boolean = true,
    height: Dp = 56.dp,
) {
    val c = Khata.colors
    PillButtonBase(
        label = label,
        onClick = onClick,
        container = c.soft,
        content = c.debit,
        modifier = modifier,
        iconRes = iconRes,
        enabled = enabled,
        height = height,
    )
}

@Composable
fun TextLink(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onHero: Boolean = false,
    color: Color? = null,
) {
    val c = Khata.colors
    val fg = color ?: if (onHero) c.onHero else c.ink
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = KhataType.label15.copy(textDecoration = TextDecoration.Underline),
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
fun KhataChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onHero: Boolean = false,
    compactPadding: Boolean = false,
) {
    val c = Khata.colors
    val bg = when {
        onHero && selected -> c.heroPrimary
        onHero -> c.heroControl
        selected -> c.primary
        else -> c.soft
    }
    val fg = when {
        onHero && selected -> c.onHeroPrimary
        onHero -> c.onHero
        selected -> c.onPrimary
        else -> c.ink
    }
    val hPad = if (compactPadding) 13.dp else 16.dp
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(CircleShape)
            .background(bg)
            .semantics { this.selected = selected }
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = hPad, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = KhataType.label15.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun KhataSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onHero: Boolean = false,
) {
    val c = Khata.colors
    val track = if (onHero) c.heroControl else c.soft
    val activeBg = if (onHero) c.heroPrimary else c.primary
    val activeFg = if (onHero) c.onHeroPrimary else c.onPrimary
    val inactiveFg = if (onHero) c.onHeroMuted else c.muted

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(track)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { idx, label ->
            val isSelected = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) activeBg else Color.Transparent)
                    .semantics { selected = isSelected }
                    .clickable(role = Role.Tab, onClick = { onSelect(idx) })
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = KhataType.body16.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isSelected) activeFg else inactiveFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
