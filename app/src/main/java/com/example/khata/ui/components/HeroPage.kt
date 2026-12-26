package com.example.khata.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.khata.ui.theme.Khata

val HeroOverlap = 28.dp
val SheetRadius = 28.dp
val MaxContentWidth = 560.dp

/**
 * Standard Khata screen frame:
 * - Black hero header at the top, always reaching the status bar.
 * - Rounded sheet (28dp top corners) overlapping the hero by 28dp and reaching the bottom.
 * - Scrolls together as one column; bottomBar stays pinned if provided.
 * - On screens wider than 600dp, content is capped at 560dp and centered while backgrounds stay full width.
 */
@Composable
fun HeroPage(
    hero: @Composable ColumnScope.() -> Unit,
    sheet: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    sheetGap: Dp = 26.dp,
    bottomBar: (@Composable () -> Unit)? = null,
    floatingOverlay: (@Composable () -> Unit)? = null,
    heroBackground: Color = Khata.colors.heroBg,
    sheetBackground: Color = Khata.colors.sheet,
    scrollState: androidx.compose.foundation.ScrollState = rememberScrollState(),
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(sheetBackground)
            .imePadding(),
    ) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            // Dual backing so overscroll at top is black and at bottom is sheet color.
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth().background(heroBackground))
                Box(modifier = Modifier.weight(1f).fillMaxWidth().background(sheetBackground))
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(heroBackground)
                        .statusBarsPadding(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = MaxContentWidth)
                            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp + HeroOverlap),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        content = hero,
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = -HeroOverlap)
                        .clip(RoundedCornerShape(topStart = SheetRadius, topEnd = SheetRadius))
                        .background(sheetBackground),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = MaxContentWidth)
                            .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(sheetGap),
                        content = sheet,
                    )
                }
            }

            if (floatingOverlay != null) {
                floatingOverlay()
            }
        }

        if (bottomBar != null) {
            bottomBar()
        }
    }
}
