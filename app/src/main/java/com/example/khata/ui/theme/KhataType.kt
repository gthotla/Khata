package com.example.khata.ui.theme

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.khata.R

@OptIn(ExperimentalTextApi::class)
private fun hg(w: Int) = Font(
    resId = R.font.hanken_grotesk,
    weight = FontWeight(w),
    variationSettings = FontVariation.Settings(FontVariation.weight(w)),
)

val Hanken: FontFamily = FontFamily(hg(400), hg(500), hg(600), hg(700))

private val khataLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

private fun khataStyle(
    sizeSp: Int,
    weight: Int,
    letterSpacingEm: Float = 0f,
    lineHeightMult: Float = 1.35f,
): TextStyle = TextStyle(
    fontFamily = Hanken,
    fontWeight = FontWeight(weight),
    fontSize = sizeSp.sp,
    letterSpacing = letterSpacingEm.em,
    lineHeight = (sizeSp * lineHeightMult).sp,
    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = khataLineHeightStyle,
)

/** Gives every ₹ the system font at the same weight as the digits beside it. */
fun rupeeText(s: String, weight: FontWeight): AnnotatedString = buildAnnotatedString {
    s.forEach { ch ->
        if (ch == '₹') {
            withStyle(SpanStyle(fontFamily = FontFamily.SansSerif, fontWeight = weight)) {
                append(ch)
            }
        } else {
            append(ch)
        }
    }
}

object KhataType {
    val hero88 = khataStyle(88, 600, -0.035f, 1.0f)
    val hero80 = khataStyle(80, 600, -0.035f, 1.0f)
    val hero72 = khataStyle(72, 600, -0.035f, 1.0f)
    val title40 = khataStyle(40, 700, -0.02f, 1.1f)
    val title36 = khataStyle(36, 700, -0.02f, 1.1f)
    val total32 = khataStyle(32, 600, -0.03f, 1.15f)
    val sheet24 = khataStyle(24, 700, -0.02f, 1.2f)
    val empty22 = khataStyle(22, 700, -0.02f, 1.35f)
    val bar20 = khataStyle(20, 700, -0.02f, 1.1f)
    val name19 = khataStyle(19, 600, 0f, 1.35f)
    val row17 = khataStyle(17, 500, 0f, 1.35f)
    val amount17 = khataStyle(17, 600, 0f, 1.35f)
    val body16 = khataStyle(16, 400, 0f, 1.35f)
    val section16 = khataStyle(16, 700, 0f, 1.35f)
    val label15 = khataStyle(15, 500, 0f, 1.35f)
    val label14 = khataStyle(14, 400, 0f, 1.35f)
    val nav13 = khataStyle(13, 500, 0f, 1.35f)
    val nav13Selected = khataStyle(13, 600, 0f, 1.35f)
}
