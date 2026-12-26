package com.example.khata.ui.lock

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.khata.R
import com.example.khata.ui.components.MainButton
import com.example.khata.ui.theme.Khata
import com.example.khata.ui.theme.KhataType
import kotlinx.coroutines.launch

private val KhataEase = CubicBezierEasing(0.3f, 0f, 0.1f, 1f)

private fun segment(t: Float, start: Float, length: Float): Float =
    ((t - start) / length).coerceIn(0f, 1f)

private fun lineWidthFactor(p: Float, peak: Float): Float = when {
    p <= 0f -> 0f
    p < 0.30f -> KhataEase.transform(p / 0.30f) * peak
    p < 0.48f -> peak
    p < 1f -> peak + (1f - peak) * KhataEase.transform((p - 0.48f) / 0.52f)
    else -> 1f
}

/**
 * Opening ₹-to-lock animation drawn in a 200x240 logical space (190x228 dp).
 * Uses BlendMode.Difference inside an offscreen layer so ₹ flips white->black as the lock body grows.
 */
@Composable
fun OpeningScreen(
    isLocked: Boolean,
    playFullAnimation: Boolean,
    failedMessage: String? = null,
    noScreenLock: Boolean = false,
    onUnlockClick: () -> Unit = {},
    onOpenSecuritySettings: () -> Unit = {},
    onAnimationComplete: () -> Unit = {},
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val totalMs = if (isLocked) 2100 else 1020

    val animScale = remember(ctx) {
        runCatching {
            Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
    }

    val startAt = if (!playFullAnimation || animScale == 0f) totalMs.toFloat() else 0f
    val elapsed = remember { Animatable(startAt) }

    LaunchedEffect(playFullAnimation, isLocked) {
        if (!playFullAnimation || animScale == 0f) {
            elapsed.snapTo(totalMs.toFloat())
            onAnimationComplete()
        } else {
            elapsed.animateTo(
                targetValue = totalMs.toFloat(),
                animationSpec = tween(durationMillis = totalMs, easing = LinearEasing),
            )
            onAnimationComplete()
        }
    }

    val t = elapsed.value
    val c = Khata.colors
    val titleP = if (isLocked) KhataEase.transform(segment(t, 1700f, 306f)) else 0f
    val subP = if (isLocked) KhataEase.transform(segment(t, 1782f, 306f)) else 0f

    val skipToEnd: () -> Unit = {
        if (t < totalMs.toFloat()) {
            scope.launch {
                elapsed.snapTo(totalMs.toFloat())
                onAnimationComplete()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = skipToEnd,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .size(width = 190.dp, height = 228.dp)
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen),
            ) {
                val sx = size.width / 200f
                val sy = size.height / 240f
                val dipP = if (isLocked) segment(t, 1700f, 204f) else 0f
                val dipY = if (dipP <= 0f || dipP >= 1f) 0f
                else if (dipP < 0.4f) 5f * (dipP / 0.4f)
                else 5f * (1f - (dipP - 0.4f) / 0.6f)

                withTransform({
                    scale(sx, sy, pivot = Offset.Zero)
                    translate(left = 0f, top = dipY)
                }) {
                    drawRect(color = Color.Black, size = Size(200f, 240f))

                    // Shackle
                    if (isLocked) {
                        val shackleP = segment(t, 1394f, 374f)
                        if (shackleP > 0f) {
                            val shackleY = when {
                                shackleP < 0.45f -> -6f - 16f * KhataEase.transform(shackleP / 0.45f)
                                shackleP < 0.80f -> -22f + 25f * KhataEase.transform((shackleP - 0.45f) / 0.35f)
                                else -> 3f * (1f - KhataEase.transform((shackleP - 0.80f) / 0.20f))
                            }
                            val shackleAlpha = (shackleP / 0.25f).coerceIn(0f, 1f)
                            val shacklePath = Path().apply {
                                moveTo(66f, 112f)
                                lineTo(66f, 74f)
                                cubicTo(66f, 40f, 134f, 40f, 134f, 74f)
                                lineTo(134f, 112f)
                            }
                            translate(top = shackleY) {
                                drawPath(
                                    path = shacklePath,
                                    color = Color.White.copy(alpha = shackleAlpha),
                                    style = Stroke(width = 14f, cap = StrokeCap.Round),
                                )
                            }
                        }

                        // Lock body growing from center (100, 157)
                        val bodyP = KhataEase.transform(segment(t, 1156f, 340f))
                        if (bodyP > 0f) {
                            withTransform({
                                scale(bodyP, bodyP, pivot = Offset(100f, 157f))
                            }) {
                                drawRoundRect(
                                    color = Color.White,
                                    topLeft = Offset(38f, 98f),
                                    size = Size(124f, 118f),
                                    cornerRadius = CornerRadius(32f, 32f),
                                )
                            }
                        }
                    }

                    // ₹ mark with BlendMode.Difference so it flips to black on the white lock body
                    val rupeeP = if (isLocked) KhataEase.transform(segment(t, 1156f, 340f)) else 0f
                    val rupeeScale = if (isLocked) (2f - 1f * rupeeP) * 0.68f else 1.36f
                    val rupeeShiftY = if (isLocked) -37f * (1f - rupeeP) else -37f

                    val l1 = lineWidthFactor(segment(t, 34f, 748f), 1.94f)
                    val l2 = lineWidthFactor(segment(t, 88f, 748f), 1.94f)
                    val l3p = segment(t, 143f, 748f)
                    val l3 = lineWidthFactor(l3p, 5.45f)
                    val l3Shift = if (l3p < 0.48f) 20f else 20f * (1f - KhataEase.transform((l3p - 0.48f) / 0.52f))
                    val curveP = KhataEase.transform(segment(t, 646f, 238f))
                    val legP = KhataEase.transform(segment(t, 850f, 170f))

                    withTransform({
                        translate(left = 100f, top = 157f + rupeeShiftY)
                        scale(rupeeScale, rupeeScale, pivot = Offset.Zero)
                        translate(left = -51f, top = -63f)
                    }) {
                        val bm = BlendMode.Difference
                        if (l1 > 0f) {
                            val w = 62f * l1
                            drawRect(Color.White, Offset(51f - w / 2f, 8.5f), Size(w, 11f), blendMode = bm)
                        }
                        if (l2 > 0f) {
                            val w = 62f * l2
                            drawRect(Color.White, Offset(51f - w / 2f, 34.5f), Size(w, 11f), blendMode = bm)
                        }
                        if (l3 > 0f) {
                            val w = 22f * l3
                            drawRect(Color.White, Offset(31f + l3Shift - w / 2f, 60.5f), Size(w, 11f), blendMode = bm)
                        }
                        if (curveP > 0f) {
                            val fullCurve = Path().apply {
                                moveTo(39f, 14f)
                                lineTo(42f, 14f)
                                cubicTo(73f, 14f, 73f, 66f, 42f, 66f)
                                lineTo(39f, 66f)
                            }
                            val pm = PathMeasure().apply { setPath(fullCurve, false) }
                            val seg = Path()
                            pm.getSegment(0f, pm.length * curveP, seg, true)
                            drawPath(
                                path = seg,
                                color = Color.White,
                                style = Stroke(width = 11f, cap = StrokeCap.Butt),
                                blendMode = bm,
                            )
                        }
                        if (legP > 0f) {
                            drawLine(
                                color = Color.White,
                                start = Offset(22f, 64f),
                                end = Offset(22f + 46f * legP, 64f + 49f * legP),
                                strokeWidth = 12f,
                                cap = StrokeCap.Butt,
                                blendMode = bm,
                            )
                        }
                    }
                }
            }

            if (isLocked) {
                Spacer(Modifier.height(20.dp))
                Column(
                    modifier = Modifier.graphicsLayer {
                        alpha = titleP
                        translationY = 18f * (1f - titleP)
                    },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Khata is locked",
                        style = KhataType.sheet24,
                        color = c.onHero,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Column(
                    modifier = Modifier.graphicsLayer {
                        alpha = subP
                        translationY = 18f * (1f - subP)
                    },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = when {
                            noScreenLock -> "Set a screen lock on your phone to open Khata."
                            failedMessage != null -> failedMessage
                            else -> "Confirm it's you to open your ledger"
                        },
                        style = KhataType.body16,
                        color = if (failedMessage != null && !noScreenLock) c.onHeroDebit else c.onHeroMuted,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(24.dp))
                    if (noScreenLock) {
                        MainButton(
                            label = "Phone settings",
                            onHero = true,
                            onClick = onOpenSecuritySettings,
                            height = 60.dp,
                        )
                    } else {
                        MainButton(
                            label = if (failedMessage != null) "Try again" else "Unlock",
                            iconRes = R.drawable.ic_k_finger,
                            onHero = true,
                            onClick = onUnlockClick,
                            height = 60.dp,
                        )
                    }
                }
            }
        }
    }
}
