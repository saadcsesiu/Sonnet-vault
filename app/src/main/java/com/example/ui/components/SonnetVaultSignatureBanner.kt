package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.BurgundyDeep
import com.example.ui.theme.BurgundyPrimary
import com.example.ui.theme.BurgundySecondary
import com.example.ui.theme.CreamHighlight
import com.example.ui.theme.CreamWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Signature continuously-looping Home Screen brand animation for Sonnet Vault.
 * Uses conditional InfiniteTransition that leaves composition when the Home screen
 * is not visible or the app enters background, conserving CPU/GPU and battery.
 */
@Composable
fun SonnetVaultSignatureBanner(
    isVisible: Boolean,
    totalDocuments: Int,
    isVaultLockedConfigured: Boolean,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val shouldAnimate = isVisible && isResumed

    if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "sonnetSignature")
        val breathProgress by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "breath",
        )
        val dialAngle by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 24000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "dial",
        )
        val sweepProgress by transition.animateFloat(
            initialValue = -0.4f,
            targetValue = 1.4f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 3800
                    -0.4f at 0 using FastOutSlowInEasing
                    1.4f at 1650 using FastOutSlowInEasing
                    1.4f at 3800
                },
                repeatMode = RepeatMode.Restart,
            ),
            label = "sweep",
        )
        SignatureBannerContent(
            breathProgress = breathProgress,
            dialAngle = dialAngle,
            sweepProgress = sweepProgress,
            totalDocuments = totalDocuments,
            isVaultLockedConfigured = isVaultLockedConfigured,
            modifier = modifier,
        )
    } else {
        SignatureBannerContent(
            breathProgress = 0.5f,
            dialAngle = 0f,
            sweepProgress = -1f,
            totalDocuments = totalDocuments,
            isVaultLockedConfigured = isVaultLockedConfigured,
            modifier = modifier,
        )
    }
}

@Composable
private fun SignatureBannerContent(
    breathProgress: Float,
    dialAngle: Float,
    sweepProgress: Float,
    totalDocuments: Int,
    isVaultLockedConfigured: Boolean,
    modifier: Modifier = Modifier,
) {
    val floatOffsetY = (breathProgress - 0.5f) * -5.5f
    val emblemScale = 1f + (breathProgress * 0.042f)
    val auraAlpha = 0.14f + (breathProgress * 0.14f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        BurgundyPrimary,
                        BurgundySecondary,
                        BurgundyDeep,
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(900f, 520f),
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        CreamWhite.copy(alpha = 0.34f),
                        CreamWhite.copy(alpha = 0.08f),
                        CreamWhite.copy(alpha = 0.24f),
                    ),
                ),
                shape = RoundedCornerShape(26.dp),
            )
            .testTag("home_signature_banner"),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CreamWhite.copy(alpha = auraAlpha),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.16f, size.height * 0.45f),
                    radius = size.height * 0.95f,
                ),
                radius = size.height * 0.95f,
                center = Offset(size.width * 0.16f, size.height * 0.45f),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(74.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(
                    modifier = Modifier
                        .size(72.dp)
                        .graphicsLayer { rotationZ = dialAngle },
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension / 2f - 2.dp.toPx()
                    drawCircle(
                        color = CreamWhite.copy(alpha = 0.14f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                    for (i in 0 until 12) {
                        val angleRad = (i * 30.0) * PI / 180.0
                        val innerR = radius - 3.dp.toPx()
                        val outerR = radius + 1.dp.toPx()
                        val tickAlpha = if (i % 3 == 0) 0.48f else 0.18f
                        drawLine(
                            color = CreamWhite.copy(alpha = tickAlpha),
                            start = Offset(
                                center.x + (innerR * cos(angleRad)).toFloat(),
                                center.y + (innerR * sin(angleRad)).toFloat(),
                            ),
                            end = Offset(
                                center.x + (outerR * cos(angleRad)).toFloat(),
                                center.y + (outerR * sin(angleRad)).toFloat(),
                            ),
                            strokeWidth = if (i % 3 == 0) 1.6.dp.toPx() else 1.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer {
                            translationY = floatOffsetY
                            scaleX = emblemScale
                            scaleY = emblemScale
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .drawWithContent {
                            drawContent()
                            if (sweepProgress in -0.35f..1.35f) {
                                val startX = size.width * (sweepProgress - 0.35f)
                                val endX = size.width * (sweepProgress + 0.25f)
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.55f),
                                            Color.Transparent,
                                        ),
                                        start = Offset(startX, 0f),
                                        end = Offset(endX, size.height),
                                    ),
                                    blendMode = BlendMode.SrcAtop,
                                )
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.sonnet_vault_logo),
                        contentDescription = "Sonnet Vault logo",
                        modifier = Modifier.size(44.dp),
                        colorFilter = ColorFilter.tint(CreamWhite),
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "SONNET TECHNOLOGIES",
                    style = MaterialTheme.typography.labelSmall,
                    color = CreamWhite.copy(alpha = 0.78f),
                    letterSpacing = 1.6.sp,
                )

                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append("Sonnet ")
                        }
                        withStyle(SpanStyle(fontWeight = FontWeight.Normal)) {
                            append("Vault")
                        }
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = CreamHighlight,
                    modifier = Modifier
                        .graphicsLayer {
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .drawWithContent {
                            drawContent()
                            if (sweepProgress in -0.35f..1.35f) {
                                val startX = size.width * (sweepProgress - 0.25f)
                                val endX = size.width * (sweepProgress + 0.18f)
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.42f),
                                            Color.Transparent,
                                        ),
                                        start = Offset(startX, 0f),
                                        end = Offset(endX, size.height),
                                    ),
                                    blendMode = BlendMode.SrcAtop,
                                )
                            }
                        },
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BannerStatusPill(
                        text = "$totalDocuments ${if (totalDocuments == 1) "Record" else "Records"}",
                    )
                    BannerStatusPill(
                        text = if (isVaultLockedConfigured) "PIN Guard On" else "AES-256-GCM",
                    )
                }
            }
        }
    }
}

@Composable
private fun BannerStatusPill(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(CreamWhite.copy(alpha = 0.13f))
            .border(0.75.dp, CreamWhite.copy(alpha = 0.22f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = CreamHighlight,
        )
    }
}
