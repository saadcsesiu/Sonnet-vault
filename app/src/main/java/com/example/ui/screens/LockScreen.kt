package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BurgundyDeep
import com.example.ui.theme.BurgundyPrimary
import com.example.ui.theme.BurgundySecondary
import com.example.ui.theme.CreamHighlight
import com.example.ui.theme.CreamWhite
import com.example.ui.theme.WarmStone

@Composable
fun LockScreen(
    expectedPinLength: Int,
    pinError: String?,
    lockoutRemainingSeconds: Int,
    biometricAvailableAndEnabled: Boolean,
    onSubmitPin: (String) -> Unit,
    onRequestBiometric: () -> Unit,
    onClearError: () -> Unit,
) {
    // Prevent hardware back from dismissing lock screen.
    BackHandler(enabled = true) { }

    var enteredPin by remember { mutableStateOf("") }

    LaunchedEffect(pinError) {
        if (pinError != null && enteredPin.isNotEmpty()) {
            enteredPin = ""
        }
    }

    LaunchedEffect(biometricAvailableAndEnabled) {
        if (biometricAvailableAndEnabled && lockoutRemainingSeconds == 0) {
            onRequestBiometric()
        }
    }

    val isDisabled = lockoutRemainingSeconds > 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        BurgundyPrimary,
                        BurgundySecondary.copy(alpha = 0.94f),
                        BurgundyDeep,
                    ),
                ),
            )
            .safeDrawingPadding()
            .testTag("lock_screen"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(CreamWhite.copy(alpha = 0.10f))
                        .border(1.dp, CreamWhite.copy(alpha = 0.22f), RoundedCornerShape(22.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.sonnet_vault_logo),
                        contentDescription = "Sonnet Vault emblem",
                        modifier = Modifier.size(44.dp),
                        colorFilter = ColorFilter.tint(CreamHighlight),
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = CreamWhite.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "SONNET VAULT LOCKED",
                        style = MaterialTheme.typography.labelSmall,
                        color = CreamWhite.copy(alpha = 0.85f),
                        letterSpacing = 1.6.sp,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Enter your $expectedPinLength-digit PIN",
                    style = MaterialTheme.typography.headlineSmall,
                    color = CreamHighlight,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(24.dp))

                // PIN Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(expectedPinLength.coerceIn(4, 6)) { index ->
                        val filled = index < enteredPin.length
                        val scale by animateFloatAsState(
                            targetValue = if (filled) 1.18f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "pinDotScale",
                        )
                        val dotColor by animateColorAsState(
                            targetValue = when {
                                pinError != null -> MaterialTheme.colorScheme.error
                                filled -> CreamHighlight
                                else -> CreamWhite.copy(alpha = 0.24f)
                            },
                            label = "pinDotColor",
                        )
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .scale(scale)
                                .clip(CircleShape)
                                .background(dotColor)
                                .border(
                                    width = 1.dp,
                                    color = if (filled) CreamHighlight else CreamWhite.copy(alpha = 0.45f),
                                    shape = CircleShape,
                                ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Box(modifier = Modifier.height(24.dp), contentAlignment = Alignment.Center) {
                    AnimatedContent(targetState = pinError, label = "pinErrorAnim") { err ->
                        if (err != null) {
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFFB4BE),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("lock_error_text"),
                            )
                        } else {
                            Text(
                                text = "Encrypted on-device storage",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmStone.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Numeric Keypad
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                )
                rows.forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        row.forEach { digit ->
                            PinPadKey(
                                digit = digit,
                                enabled = !isDisabled,
                                onClick = {
                                    onClearError()
                                    if (enteredPin.length < expectedPinLength) {
                                        val next = enteredPin + digit
                                        enteredPin = next
                                        if (next.length == expectedPinLength) {
                                            onSubmitPin(next)
                                        }
                                    }
                                },
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Biometric key or spacer
                    if (biometricAvailableAndEnabled) {
                        Surface(
                            onClick = onRequestBiometric,
                            enabled = !isDisabled,
                            shape = CircleShape,
                            color = CreamWhite.copy(alpha = 0.12f),
                            modifier = Modifier
                                .size(72.dp)
                                .testTag("lock_biometric_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Fingerprint,
                                    contentDescription = "Unlock with biometrics",
                                    tint = CreamHighlight,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.size(72.dp))
                    }

                    PinPadKey(
                        digit = "0",
                        enabled = !isDisabled,
                        onClick = {
                            onClearError()
                            if (enteredPin.length < expectedPinLength) {
                                val next = enteredPin + "0"
                                enteredPin = next
                                if (next.length == expectedPinLength) {
                                    onSubmitPin(next)
                                }
                            }
                        },
                    )

                    Surface(
                        onClick = {
                            if (enteredPin.isNotEmpty()) {
                                enteredPin = enteredPin.dropLast(1)
                            }
                        },
                        enabled = !isDisabled && enteredPin.isNotEmpty(),
                        shape = CircleShape,
                        color = Color.Transparent,
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("lock_backspace_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = "Delete last digit",
                                tint = if (enteredPin.isNotEmpty()) CreamHighlight else CreamWhite.copy(alpha = 0.35f),
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }
            }

            if (biometricAvailableAndEnabled) {
                Spacer(modifier = Modifier.height(10.dp))
                TextButton(onClick = onRequestBiometric) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = null,
                        tint = CreamWhite,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Use Biometrics",
                        color = CreamWhite,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PinPadKey(
    digit: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(CreamWhite.copy(alpha = if (enabled) 0.11f else 0.05f))
            .border(1.dp, CreamWhite.copy(alpha = 0.16f), CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = CreamHighlight),
                onClick = onClick,
            )
            .testTag("pin_key_$digit"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = digit,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 24.sp,
            ),
            color = if (enabled) CreamHighlight else CreamWhite.copy(alpha = 0.4f),
        )
    }
}
