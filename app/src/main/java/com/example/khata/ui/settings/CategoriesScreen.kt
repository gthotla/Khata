package com.example.khata.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.khata.R
import com.example.khata.domain.CATEGORY_ICON_KEYS
import com.example.khata.domain.formatPaise
import com.example.khata.domain.formatPaiseForInput
import com.example.khata.domain.parseRupeesToPaise
import com.example.khata.domain.sanitizeAmountInput
import com.example.khata.ui.components.CategoryIconView
import com.example.khata.ui.components.DangerButton
import com.example.khata.ui.components.HeroPage
import com.example.khata.ui.components.KhataField
import com.example.khata.ui.components.KhataIcon
import com.example.khata.ui.components.KhataSheet
import com.example.khata.ui.components.MainButton
import com.example.khata.ui.components.MoneyText
import com.example.khata.ui.components.RoundIconButton
import com.example.khata.ui.components.categoryIconDrawable
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.KhataType
import kotlinx.coroutines.launch

@Composable
fun CategoriesScreen(
    onBack: () -> Unit,
    onAddCategory: () -> Unit,
    onEditCategory: (String) -> Unit,
    vm: SettingsViewModel = hiltViewModel(),
) {
    val cats by vm.cats.collectAsState()
    val c = Khata.colors
    val limited = cats.filter { (it.budgetPaise ?: 0L) > 0L }
    val totalLimit = limited.sumOf { it.budgetPaise ?: 0L }

    HeroPage(
        sheetGap = 14.dp,
        hero = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundIconButton(iconRes = R.drawable.ic_k_left, contentDescription = "Back", onClick = onBack, onHero = true)
                RoundIconButton(iconRes = R.drawable.ic_k_plus, contentDescription = "New category", onClick = onAddCategory, onHero = true)
            }
            Text("Categories", style = KhataType.title40, color = c.onHero)
            MoneyText(
                text = if (limited.isEmpty()) "No monthly limits yet"
                else "${formatPaise(totalLimit)} a month across ${limited.size} ${if (limited.size == 1) "limit" else "limits"}",
                style = KhataType.label14,
                color = c.onHeroMuted,
            )
        },
        sheet = {
            cats.forEachIndexed { idx, cat ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .clickable(role = Role.Button) { onEditCategory(cat.name) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier.size(42.dp).clip(CircleShape).background(c.soft),
                        contentAlignment = Alignment.Center,
                    ) {
                        CategoryIconView(name = cat.name, icon = cat.icon, size = 20.dp, tint = c.ink)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(cat.name, style = KhataType.row17, color = c.ink)
                        val b = cat.budgetPaise
                        MoneyText(
                            text = if (b != null && b > 0L) "${formatPaise(b)} a month" else "No monthly limit",
                            style = KhataType.label14,
                            color = c.muted,
                        )
                    }
                    KhataIcon(resId = R.drawable.ic_k_right, size = 18.dp, tint = c.muted)
                }
                if (idx < cats.lastIndex) HorizontalDivider(color = c.line.copy(alpha = 0.6f))
            }
            MainButton(label = "New category", iconRes = R.drawable.ic_k_plus, onClick = onAddCategory)
        },
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CategoryEditScreen(
    editName: String? = null,
    onBack: () -> Unit,
    onSaved: (String) -> Unit,
    vm: SettingsViewModel = hiltViewModel(),
) {
    val scope = rememberCoroutineScope()
    val cats by vm.cats.collectAsState()
    val editing = remember(cats, editName) { cats.firstOrNull { it.name == editName } }
    val isEdit = editing != null
    val isGeneral = editing?.name == "General"
    val c = Khata.colors

    var name by remember { mutableStateOf("") }
    var iconKey by remember { mutableStateOf("tag") }
    var limitText by remember { mutableStateOf("") }
    var initialized by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var showDelete by remember { mutableStateOf(false) }

    LaunchedEffect(editing) {
        if (!initialized && editing != null) {
            name = editing.name
            iconKey = editing.icon.takeIf { it in CATEGORY_ICON_KEYS } ?: "tag"
            limitText = editing.budgetPaise?.takeIf { it > 0L }?.let { formatPaiseForInput(it) }.orEmpty()
            initialized = true
        }
    }

    HeroPage(
        sheetGap = 20.dp,
        hero = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (isEdit) "Edit category" else "New category", style = KhataType.title40, color = c.onHero)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isEdit && !isGeneral) {
                        RoundIconButton(
                            iconRes = R.drawable.ic_k_trash,
                            contentDescription = "Delete category",
                            onClick = { showDelete = true },
                            onHero = true,
                        )
                    }
                    RoundIconButton(iconRes = R.drawable.ic_k_x, contentDescription = "Close", onClick = onBack, onHero = true)
                }
            }
        },
        sheet = {
            KhataField(
                label = "Name",
                value = name,
                onValueChange = { name = it; nameError = null },
                placeholder = "Health",
                readOnly = isGeneral,
                error = nameError,
                helperText = if (isGeneral) "General cannot be renamed or deleted." else null,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Icon", style = KhataType.label14, color = c.muted)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CATEGORY_ICON_KEYS.forEach { key ->
                        val selected = iconKey == key
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) c.primary else c.soft)
                                .border(if (selected) 2.dp else 1.dp, if (selected) c.ink else c.line, RoundedCornerShape(14.dp))
                                .clickable(role = Role.RadioButton) { iconKey = key },
                            contentAlignment = Alignment.Center,
                        ) {
                            KhataIcon(
                                resId = categoryIconDrawable(key),
                                size = 22.dp,
                                tint = if (selected) c.onPrimary else c.ink,
                            )
                        }
                    }
                }
            }

            KhataField(
                label = "Monthly limit, optional",
                value = limitText,
                onValueChange = { limitText = sanitizeAmountInput(it) },
                placeholder = "0",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )

            MainButton(
                label = if (isEdit) "Save changes" else "Add category",
                onClick = {
                    val clean = name.trim()
                    if (clean.isEmpty()) {
                        nameError = "Enter a name."
                        return@MainButton
                    }
                    val limitPaise = parseRupeesToPaise(limitText).takeIf { it > 0L }
                    if (editing != null) {
                        scope.launch {
                            val ok = vm.renameCategory(editing.name, clean, iconKey, limitPaise)
                            if (!ok) {
                                nameError = "You already have a category called $clean."
                            } else {
                                onSaved("Category updated")
                            }
                        }
                    } else {
                        if (cats.any { it.name.equals(clean, ignoreCase = true) }) {
                            nameError = "You already have a category called $clean."
                            return@MainButton
                        }
                        vm.addCategory(clean, iconKey, limitPaise)
                        onSaved("Category added")
                    }
                },
            )
        },
    )

    if (showDelete && editing != null) {
        KhataSheet(onDismiss = { showDelete = false }) {
            Text("Delete ${editing.name}?", style = KhataType.sheet24, color = c.ink)
            Text(
                "Past entries keep the name ${editing.name}. You can't pick it for new ones.",
                style = KhataType.body16,
                color = c.muted,
            )
            DangerButton(
                label = "Delete category",
                onClick = {
                    showDelete = false
                    vm.deleteCategory(editing.name)
                    onSaved("Category deleted")
                },
            )
            MainButton(label = "Keep it", onClick = { showDelete = false })
        }
    }
}
