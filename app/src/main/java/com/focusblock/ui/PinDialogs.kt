package com.focusblock.ui

import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat

@Composable
fun VerifyPinDialog(
    title: String = "Enter privacy password",
    digits: Int = 4,
    error: String?,
    fingerprintEnabled: Boolean = false,
    onFingerprintSuccess: () -> Unit = {},
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var activeSignal by remember { mutableStateOf<CancellationSignal?>(null) }

    LaunchedEffect(error) {
        if (error != null) pin = ""
    }

    DisposableEffect(Unit) {
        onDispose {
            activeSignal?.cancel()
            activeSignal = null
        }
    }

    val launchFingerprint: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                activeSignal?.cancel()
                val signal = CancellationSignal()
                activeSignal = signal
                val prompt = BiometricPrompt.Builder(context)
                    .setTitle("Unlock FocusBlock")
                    .setSubtitle("Use your fingerprint to continue")
                    .setNegativeButton("Use PIN", ContextCompat.getMainExecutor(context)) { _, _ -> }
                    .build()
                prompt.authenticate(
                    signal,
                    ContextCompat.getMainExecutor(context),
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                            activeSignal = null
                            onFingerprintSuccess()
                        }
                    },
                )
            }
        }
    }

    LaunchedEffect(fingerprintEnabled) {
        if (fingerprintEnabled) launchFingerprint()
    }

    PinKeypadDialog(
        title = title,
        digits = digits,
        enteredLength = pin.length,
        error = error,
        showFingerprint = fingerprintEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P,
        onFingerprint = launchFingerprint,
        onDigit = { d ->
            if (pin.length < digits) {
                val next = pin + d
                pin = next
                if (next.length == digits) onConfirm(next)
            }
        },
        onBackspace = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
        onDismiss = onDismiss,
    )
}

@Composable
fun PinSetupOverlay(
    digits: Int,
    isChange: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var firstPin by remember { mutableStateOf<String?>(null) }
    var currentPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val title = when {
        firstPin == null && isChange -> "Enter new $digits-digit PIN"
        firstPin == null -> "Set $digits-digit PIN"
        else -> "Confirm $digits-digit PIN"
    }

    PinKeypadDialog(
        title = title,
        digits = digits,
        enteredLength = currentPin.length,
        error = error,
        showFingerprint = false,
        onFingerprint = {},
        onDigit = { d ->
            error = null
            if (currentPin.length < digits) {
                val next = currentPin + d
                currentPin = next
                if (next.length == digits) {
                    val step1 = firstPin
                    if (step1 == null) {
                        firstPin = next
                        currentPin = ""
                    } else if (next == step1) {
                        onConfirm(next)
                    } else {
                        error = "PINs do not match"
                        currentPin = ""
                    }
                }
            }
        },
        onBackspace = { if (currentPin.isNotEmpty()) currentPin = currentPin.dropLast(1) },
        onDismiss = onDismiss,
    )
}

@Composable
private fun PinKeypadDialog(
    title: String,
    digits: Int,
    enteredLength: Int,
    error: String?,
    showFingerprint: Boolean,
    onFingerprint: () -> Unit,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        BackHandler(onBack = onDismiss)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scheme.background)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Spacer(Modifier.height(24.dp))

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = title,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onBackground,
                    )
                    Spacer(Modifier.height(26.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(if (digits > 4) 8.dp else 12.dp)) {
                        repeat(digits) { idx ->
                            val filled = idx < enteredLength
                            val focused = idx == enteredLength && error == null
                            val borderColor by animateColorAsState(
                                targetValue = when {
                                    error != null -> scheme.error
                                    focused -> scheme.primary
                                    filled -> scheme.primary.copy(alpha = 0.45f)
                                    else -> scheme.onSurface.copy(alpha = 0.14f)
                                },
                                animationSpec = tween(160),
                                label = "otpBorder",
                            )
                            val boxBg by animateColorAsState(
                                targetValue = when {
                                    error != null -> scheme.error.copy(alpha = 0.08f)
                                    focused -> scheme.primary.copy(alpha = 0.10f)
                                    filled -> scheme.surface
                                    else -> scheme.surface.copy(alpha = 0.65f)
                                },
                                animationSpec = tween(160),
                                label = "otpBg",
                            )
                            val boxWidth = if (digits > 4) 44.dp else 52.dp
                            val boxHeight = if (digits > 4) 50.dp else 58.dp
                            Box(
                                modifier = Modifier
                                    .size(width = boxWidth, height = boxHeight)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(boxBg)
                                    .border(
                                        width = if (focused || error != null) 1.6.dp else 1.dp,
                                        color = borderColor,
                                        shape = RoundedCornerShape(14.dp),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (filled) {
                                    Box(
                                        modifier = Modifier
                                            .size(11.dp)
                                            .clip(CircleShape)
                                            .background(scheme.primary),
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = error ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.error,
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val rows = listOf(
                        listOf('1', '2', '3'),
                        listOf('4', '5', '6'),
                        listOf('7', '8', '9'),
                    )
                    rows.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                            row.forEach { digit ->
                                KeypadCircleButton(
                                    label = digit.toString(),
                                    onClick = { onDigit(digit) },
                                )
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(26.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(74.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (showFingerprint) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onFingerprint),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Fingerprint,
                                        contentDescription = "Fingerprint",
                                        tint = scheme.onBackground,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                            }
                        }
                        KeypadCircleButton(
                            label = "0",
                            onClick = { onDigit('0') },
                        )
                        Box(
                            modifier = Modifier.size(74.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (enteredLength > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onBackspace),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                                        contentDescription = "Delete",
                                        tint = scheme.onBackground,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                TextButton(onClick = onDismiss) {
                    Text(
                        text = "Cancel",
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun KeypadCircleButton(
    label: String,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = tween(100),
        label = "keyScale",
    )

    Box(
        modifier = Modifier
            .size(74.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(Color(0xFF282A30).takeIf { scheme.background.red < 0.2f } ?: scheme.surfaceVariant)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 27.sp,
            fontWeight = FontWeight.Normal,
            color = scheme.onBackground,
        )
    }
}
