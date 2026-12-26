package com.example.khata.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.khata.R
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.KhataType

@Composable
fun KhataField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    error: String? = null,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    maxLength: Int? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    helperText: String? = null,
) {
    val c = Khata.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val borderColor = when {
        error != null -> c.debit
        focused -> c.ink
        else -> c.fieldBorder
    }
    val borderWidth = if (error != null || focused) 2.dp else 1.dp

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label.isNotEmpty()) {
            Text(text = label, style = KhataType.label14, color = c.muted)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (readOnly) c.soft else Color.Transparent)
                .border(borderWidth, borderColor, RoundedCornerShape(12.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicTextField(
                value = value,
                onValueChange = { next ->
                    val limited = if (maxLength != null) next.take(maxLength) else next
                    onValueChange(limited)
                },
                readOnly = readOnly,
                singleLine = singleLine,
                textStyle = KhataType.row17.copy(color = if (readOnly) c.muted else c.ink),
                cursorBrush = SolidColor(c.ink),
                interactionSource = interaction,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                visualTransformation = visualTransformation,
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(text = placeholder, style = KhataType.row17, color = c.muted)
                    }
                    inner()
                },
            )
        }
        if (error != null) {
            Text(text = error, style = KhataType.label14, color = c.debit)
        } else if (helperText != null) {
            Text(text = helperText, style = KhataType.label14, color = c.muted)
        }
    }
}

@Composable
fun KhataSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val c = Khata.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clip(CircleShape)
            .background(c.heroControl)
            .padding(start = 16.dp, end = if (query.isNotEmpty()) 4.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        KhataIcon(
            resId = R.drawable.ic_k_search,
            size = 20.dp,
            tint = c.onHeroMuted,
        )
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = KhataType.body16.copy(color = c.onHero),
                cursorBrush = SolidColor(c.onHero),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(text = placeholder, style = KhataType.body16, color = c.onHeroMuted)
                    }
                    inner()
                },
            )
        }
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = { onQueryChange("") }),
                contentAlignment = Alignment.Center,
            ) {
                KhataIcon(
                    resId = R.drawable.ic_k_x,
                    size = 18.dp,
                    tint = c.onHeroMuted,
                    contentDescription = "Clear search",
                )
            }
        }
    }
}

@Composable
fun KhataToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = Khata.colors
    val trackColor by animateColorAsState(
        targetValue = if (checked) c.primary else c.switchOff,
        animationSpec = tween(160),
        label = "toggleTrack",
    )
    val knobColor = if (checked) c.onPrimary else Color.White
    val offset by animateDpAsState(
        targetValue = if (checked) 22.dp else 0.dp,
        animationSpec = tween(160),
        label = "toggleKnob",
    )
    Box(
        modifier = modifier
            .height(44.dp)
            .width(56.dp)
            .semantics {
                selected = checked
                stateDescription = if (checked) "On" else "Off"
            }
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(30.dp)
                .clip(CircleShape)
                .background(trackColor)
                .padding(3.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = offset)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(knobColor),
            )
        }
    }
}

@Composable
fun KhataStepper(
    value: Int,
    min: Int,
    max: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Khata.colors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val canDec = value > min
        val canInc = value < max
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(c.soft)
                .clickable(enabled = canDec, role = Role.Button) { onValueChange((value - 1).coerceAtLeast(min)) },
            contentAlignment = Alignment.Center,
        ) {
            KhataIcon(
                resId = R.drawable.ic_k_minus,
                size = 18.dp,
                tint = if (canDec) c.ink else c.switchOff,
                contentDescription = "Decrease",
            )
        }
        Box(
            modifier = Modifier.widthIn(min = 40.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = value.toString(), style = KhataType.amount17, color = c.ink)
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(c.soft)
                .clickable(enabled = canInc, role = Role.Button) { onValueChange((value + 1).coerceAtMost(max)) },
            contentAlignment = Alignment.Center,
        ) {
            KhataIcon(
                resId = R.drawable.ic_k_plus,
                size = 18.dp,
                tint = if (canInc) c.ink else c.switchOff,
                contentDescription = "Increase",
            )
        }
    }
}
