package com.example.khata.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.example.khata.domain.formatGroupedInput
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.rupeeText

/** Caps font scale at 1.3 for styles 32sp and up per SPEC.md section 4. */
@Composable
fun scaledStyle(style: TextStyle): TextStyle {
    val density = LocalDensity.current
    if (style.fontSize.value >= 32f && density.fontScale > 1.3f) {
        val cappedFactor = 1.3f / density.fontScale
        return style.copy(
            fontSize = (style.fontSize.value * cappedFactor).sp,
            lineHeight = if (style.lineHeight != TextUnit.Unspecified) {
                (style.lineHeight.value * cappedFactor).sp
            } else {
                TextUnit.Unspecified
            },
        )
    }
    return style
}

/** Displays any money string with the ₹ fallback locked to the same FontWeight as the digits. */
@Composable
fun MoneyText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Khata.colors.ink,
    textAlign: TextAlign? = null,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    val effective = scaledStyle(style)
    val weight = effective.fontWeight ?: FontWeight.Normal
    Text(
        text = rupeeText(text, weight),
        style = effective,
        color = color,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = overflow,
        modifier = modifier,
    )
}

/**
 * Big hero money number that steps down by 2sp (minimum 36sp) using TextMeasurer
 * so even ₹99,99,999.99 fits cleanly on a single line without wrapping or ellipsis.
 */
@Composable
fun AutoFitMoneyText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Khata.colors.onHero,
    minSp: Float = 36f,
    textAlign: TextAlign = TextAlign.Start,
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val base = scaledStyle(style)
    val weight = base.fontWeight ?: FontWeight.SemiBold

    BoxWithConstraints(modifier = modifier) {
        val maxPx = with(density) { maxWidth.toPx() }.toInt().coerceAtLeast(1)
        val annotated = rupeeText(text, weight)
        var chosenSp = base.fontSize.value
        while (chosenSp > minSp) {
            val candidate = base.copy(fontSize = chosenSp.sp, lineHeight = chosenSp.sp)
            val measured = measurer.measure(
                text = annotated,
                style = candidate,
                maxLines = 1,
                softWrap = false,
            )
            if (measured.size.width <= maxPx) break
            chosenSp = (chosenSp - 2f).coerceAtLeast(minSp)
        }
        Text(
            text = annotated,
            style = base.copy(fontSize = chosenSp.sp, lineHeight = chosenSp.sp),
            color = color,
            textAlign = textAlign,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** VisualTransformation that displays rupee input with Indian lakh grouping and matched ₹ weight. */
class RupeeInputTransformation(
    private val weight: FontWeight = FontWeight.SemiBold,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty()) {
            return TransformedText(AnnotatedString(""), OffsetMapping.Identity)
        }
        val formatted = formatGroupedInput(raw)
        val styled = rupeeText(formatted, weight)
        val offsetMap = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (offset <= 0) return 0
                var seen = 0
                for (i in formatted.indices) {
                    val ch = formatted[i]
                    if (ch.isDigit() || ch == '.' || ch == '−' || ch == '-') {
                        seen++
                        if (seen >= offset) return i + 1
                    }
                }
                return formatted.length
            }

            override fun transformedToOriginal(offset: Int): Int {
                var count = 0
                val limit = offset.coerceIn(0, formatted.length)
                for (i in 0 until limit) {
                    val ch = formatted[i]
                    if (ch.isDigit() || ch == '.' || ch == '−' || ch == '-') count++
                }
                return count.coerceIn(0, raw.length)
            }
        }
        return TransformedText(styled, offsetMap)
    }
}
