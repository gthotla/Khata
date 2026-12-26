package com.example.khata.ui.add

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.khata.R
import com.example.khata.ui.components.KhataIcon
import com.example.khata.ui.components.KhataSegmented
import com.example.khata.ui.components.KhataSheet
import com.example.khata.ui.components.MainButton
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.KhataType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private val WEEKDAY_HEADERS = listOf("M", "T", "W", "T", "F", "S", "S")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhenSheet(
    initialDateTime: LocalDateTime,
    onApply: (LocalDateTime) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = Khata.colors
    val today = remember { LocalDate.now() }
    var selectedDate by remember { mutableStateOf(initialDateTime.toLocalDate()) }
    var visibleMonth by remember { mutableStateOf(YearMonth.from(initialDateTime.toLocalDate())) }

    val initHour24 = initialDateTime.hour
    var isPm by remember { mutableStateOf(initHour24 >= 12) }
    var hourText by remember {
        mutableStateOf(
            when {
                initHour24 == 0 -> "12"
                initHour24 > 12 -> (initHour24 - 12).toString()
                else -> initHour24.toString()
            }
        )
    }
    var minuteText by remember { mutableStateOf(initialDateTime.minute.toString().padStart(2, '0')) }

    fun clampHour() {
        val h = (hourText.toIntOrNull() ?: 12).coerceIn(1, 12)
        hourText = h.toString()
    }

    fun clampMinute() {
        val m = (minuteText.toIntOrNull() ?: 0).coerceIn(0, 59)
        minuteText = m.toString().padStart(2, '0')
    }

    KhataSheet(onDismiss = onDismiss) {
        Text("Date and time", style = KhataType.sheet24, color = c.ink)

        // Month header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) { visibleMonth = visibleMonth.minusMonths(1) },
                contentAlignment = Alignment.Center,
            ) {
                KhataIcon(
                    resId = R.drawable.ic_k_left,
                    size = 20.dp,
                    tint = c.ink,
                    contentDescription = "Previous month",
                )
            }
            Text(
                text = "${visibleMonth.month.getDisplayName(TextStyle.FULL, Locale.US)} ${visibleMonth.year}",
                style = KhataType.section16,
                color = c.ink,
            )
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) { visibleMonth = visibleMonth.plusMonths(1) },
                contentAlignment = Alignment.Center,
            ) {
                KhataIcon(
                    resId = R.drawable.ic_k_right,
                    size = 20.dp,
                    tint = c.ink,
                    contentDescription = "Next month",
                )
            }
        }

        // Weekday headers (Monday first)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                WEEKDAY_HEADERS.forEach { d ->
                    Text(
                        text = d,
                        style = KhataType.label14,
                        color = c.muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            val firstOfMonth = visibleMonth.atDay(1)
            val offset = (firstOfMonth.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
            val daysInMonth = visibleMonth.lengthOfMonth()
            val totalCells = ((offset + daysInMonth + 6) / 7) * 7

            for (rowStart in 0 until totalCells step 7) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (col in 0 until 7) {
                        val dayNum = rowStart + col - offset + 1
                        if (dayNum < 1 || dayNum > daysInMonth) {
                            Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val date = visibleMonth.atDay(dayNum)
                            val isSelected = date == selectedDate
                            val isToday = date == today
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) c.primary else c.sheet)
                                    .then(
                                        if (!isSelected && isToday) {
                                            Modifier.border(1.dp, c.ink, CircleShape)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable(role = Role.Button) { selectedDate = date },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    style = KhataType.body16.copy(
                                        fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (isSelected) c.onPrimary else c.ink,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Hour / Minute / AM-PM row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("Hour", style = KhataType.label14, color = c.muted)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, c.fieldBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicTextField(
                        value = hourText,
                        onValueChange = { hourText = it.filter(Char::isDigit).take(2) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = KhataType.amount17.copy(color = c.ink, textAlign = TextAlign.Center),
                        cursorBrush = SolidColor(c.ink),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { if (!it.isFocused) clampHour() },
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("Minute", style = KhataType.label14, color = c.muted)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, c.fieldBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicTextField(
                        value = minuteText,
                        onValueChange = { minuteText = it.filter(Char::isDigit).take(2) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = KhataType.amount17.copy(color = c.ink, textAlign = TextAlign.Center),
                        cursorBrush = SolidColor(c.ink),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { if (!it.isFocused) clampMinute() },
                    )
                }
            }
            KhataSegmented(
                options = listOf("AM", "PM"),
                selectedIndex = if (isPm) 1 else 0,
                onSelect = { isPm = it == 1 },
                onHero = false,
                modifier = Modifier.weight(1.8f),
            )
        }

        MainButton(
            label = "Done",
            onClick = {
                val h12 = (hourText.toIntOrNull() ?: 12).coerceIn(1, 12)
                val min = (minuteText.toIntOrNull() ?: 0).coerceIn(0, 59)
                val h24 = when {
                    isPm && h12 < 12 -> h12 + 12
                    !isPm && h12 == 12 -> 0
                    else -> h12
                }
                onApply(LocalDateTime.of(selectedDate, LocalTime.of(h24, min)))
            },
        )
    }
}
