package com.example.khata.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.khata.R
import com.example.khata.domain.ResolvedCategoryIcon
import com.example.khata.domain.resolveCategoryIcon
import com.example.khata.ui.theme.Khata

@Composable
fun KhataIcon(
    @DrawableRes resId: Int,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    tint: Color = Khata.colors.ink,
    contentDescription: String? = null,
) {
    Icon(
        painter = painterResource(resId),
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.size(size),
    )
}

@DrawableRes
fun categoryIconDrawable(key: String): Int = when (key) {
    "fork" -> R.drawable.ic_k_fork
    "house" -> R.drawable.ic_k_house
    "basket" -> R.drawable.ic_k_basket
    "car" -> R.drawable.ic_k_car
    "ticket" -> R.drawable.ic_k_ticket
    "tag" -> R.drawable.ic_k_tag
    "bolt" -> R.drawable.ic_k_bolt
    "heart" -> R.drawable.ic_k_heart
    "book" -> R.drawable.ic_k_book
    "plane" -> R.drawable.ic_k_plane
    "gift" -> R.drawable.ic_k_gift
    "shirt" -> R.drawable.ic_k_shirt
    "cup" -> R.drawable.ic_k_cup
    "work" -> R.drawable.ic_k_work
    "phone" -> R.drawable.ic_k_phone
    "check" -> R.drawable.ic_k_check
    else -> R.drawable.ic_k_tag
}

/** Renders a category icon from key, default name, legacy emoji, or fallback tag icon. */
@Composable
fun CategoryIconView(
    name: String,
    icon: String?,
    size: Dp = 20.dp,
    tint: Color = Khata.colors.ink,
) {
    when (val resolved = resolveCategoryIcon(name, icon)) {
        is ResolvedCategoryIcon.VectorKey -> KhataIcon(
            resId = categoryIconDrawable(resolved.key),
            size = size,
            tint = tint,
        )
        is ResolvedCategoryIcon.Emoji -> Text(
            text = resolved.text,
            fontSize = 18.sp,
        )
    }
}
