package com.focusblock.ui

import android.content.Context
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.focusblock.ui.theme.LocalIsDarkTheme
import com.focusblock.ui.theme.greenGradientBrush
import com.focusblock.data.BlockState

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PinScreen(
    state: BlockState,
    onTogglePin: (Boolean) -> Unit,
    onSavePin: (String) -> Unit,
    onToggleFingerprint: (Boolean) -> Unit,
    onTogglePinForSettings: (Boolean) -> Unit,
    onTogglePinForProtection: (Boolean) -> Unit,
    onTogglePinForUnblock: (Boolean) -> Unit,
    onTogglePinForHistory: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val hasPin = state.pinHash != null
    var pendingPinLength by remember { mutableStateOf<Int?>(null) }
    var biometricStatus by remember { mutableStateOf(checkDeviceFingerprint(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                biometricStatus = checkDeviceFingerprint(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                ScreenTitle(title = "PIN protection")
            }

            item {
                PlainToggleCard(
                    icon = ModernIcons.Lock,
                    title = if (state.isPinActive) "PIN lock is on" else "PIN lock is off",
                    checked = state.isPinActive,
                    onCheckedChange = { wantOn ->
                        if (wantOn && !hasPin) {
                            pendingPinLength = 4
                        } else {
                            onTogglePin(wantOn)
                        }
                    },
                )
            }

            item { SectionLabel("Set protection") }

            item {
                NavCard(
                    icon = Icons.Filled.Pin,
                    title = if (hasPin && state.pinLength == 4) "Change 4-digit PIN" else "Set 4-digit PIN",
                    plainIcon = true,
                    onClick = { pendingPinLength = 4 },
                )
            }

            item {
                NavCard(
                    icon = Icons.Filled.Pin,
                    title = if (hasPin && state.pinLength == 6) "Change 6-digit PIN" else "Set 6-digit PIN",
                    plainIcon = true,
                    onClick = { pendingPinLength = 6 },
                )
            }

            item {
                PlainToggleCard(
                    icon = Icons.Filled.Fingerprint,
                    title = "Fingerprint unlock",
                    subtitle = when (biometricStatus) {
                        FingerprintStatus.ENROLLED -> "Synced with device settings"
                        FingerprintStatus.NOT_ENROLLED -> "No fingerprint enrolled in Settings"
                        FingerprintStatus.UNAVAILABLE -> "Fingerprint hardware unavailable"
                    },
                    checked = state.fingerprintUnlock && biometricStatus == FingerprintStatus.ENROLLED,
                    onCheckedChange = { enable ->
                        if (biometricStatus == FingerprintStatus.ENROLLED) {
                            onToggleFingerprint(enable)
                        } else {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_SECURITY_SETTINGS)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }
                        }
                    },
                )
            }

            item { SectionLabel("Use PIN for") }

            item {
                PlainToggleCard(
                    icon = Icons.Filled.Settings,
                    title = "Changing settings",
                    checked = state.pinForSettings,
                    onCheckedChange = onTogglePinForSettings,
                )
            }

            item {
                PlainToggleCard(
                    icon = Icons.Filled.Shield,
                    title = "Disabling protection",
                    checked = state.pinForProtection,
                    onCheckedChange = onTogglePinForProtection,
                )
            }

            item {
                PlainToggleCard(
                    icon = Icons.Filled.VisibilityOff,
                    title = "Unblocking apps & sites",
                    checked = state.pinForUnblock,
                    onCheckedChange = onTogglePinForUnblock,
                )
            }

            item {
                PlainToggleCard(
                    icon = Icons.Filled.History,
                    title = "Clearing history",
                    checked = state.pinForHistory,
                    onCheckedChange = onTogglePinForHistory,
                )
            }
        }
    }

    pendingPinLength?.let { requiredLength ->
        PinSetupOverlay(
            digits = requiredLength,
            isChange = hasPin && state.pinLength == requiredLength,
            onDismiss = { pendingPinLength = null },
            onConfirm = { newPin ->
                onSavePin(newPin)
                pendingPinLength = null
            },
        )
    }
}

@Composable
private fun PlainToggleCard(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Card(
        colors = CardDefaults.cardColors(containerColor = scheme.surface),
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .shapeClickable(shape) { onCheckedChange(!checked) },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = scheme.onSurface,
                modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            GlassToggle(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun PinSetupDialog(
    digits: Int,
    isChange: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var pinFocused by remember { mutableStateOf(false) }
    var confirmFocused by remember { mutableStateOf(false) }
    val valid = pin.length == digits && pin == confirm
    val mismatch = confirm.isNotEmpty() && confirm != pin

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = scheme.surface,
            shape = RoundedCornerShape(22.dp),
            tonalElevation = 0.dp,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, scheme.onSurface.copy(alpha = 0.12f), RoundedCornerShape(22.dp)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isChange) "Change $digits-digit PIN" else "Set $digits-digit PIN",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Protect settings and blocking changes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = scheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    text = "New PIN",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                OtpSlotField(
                    value = pin,
                    digits = digits,
                    isFocused = pinFocused,
                    isError = false,
                    onFocusChange = { pinFocused = it },
                    onValueChange = { raw -> pin = raw.filter { it.isDigit() }.take(digits) },
                )

                Spacer(Modifier.height(16.dp))

                Text(
                    text = "Confirm PIN",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                OtpSlotField(
                    value = confirm,
                    digits = digits,
                    isFocused = confirmFocused,
                    isError = mismatch,
                    onFocusChange = { confirmFocused = it },
                    onValueChange = { raw -> confirm = raw.filter { it.isDigit() }.take(digits) },
                )

                if (mismatch) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "PINs do not match",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.error,
                    )
                }

                Spacer(Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                    ) {
                        Text("Cancel", color = scheme.onSurface)
                    }
                    val saveShape = RoundedCornerShape(14.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(saveShape)
                            .then(
                                if (valid) {
                                    Modifier
                                        .background(greenGradientBrush(darkTheme = LocalIsDarkTheme.current))
                                        .shapeClickable(saveShape, pressedScale = 0.97f) { onConfirm(pin) }
                                } else {
                                    Modifier.background(scheme.onSurface.copy(alpha = 0.12f))
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Save",
                            color = if (valid) scheme.onPrimary else scheme.onSurfaceVariant.copy(alpha = 0.55f),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OtpSlotField(
    value: String,
    digits: Int,
    isFocused: Boolean,
    isError: Boolean,
    onFocusChange: (Boolean) -> Unit,
    onValueChange: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { onFocusChange(it.isFocused) },
        decorationBox = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(digits) { idx ->
                    val filled = idx < value.length
                    val active = isFocused && idx == value.length
                    val borderColor by animateColorAsState(
                        targetValue = when {
                            isError -> scheme.error
                            active -> scheme.primary
                            filled -> scheme.primary.copy(alpha = 0.4f)
                            else -> scheme.onSurface.copy(alpha = 0.14f)
                        },
                        animationSpec = tween(160),
                        label = "slotBorder",
                    )
                    val bgColor by animateColorAsState(
                        targetValue = when {
                            isError -> scheme.error.copy(alpha = 0.08f)
                            active -> scheme.primary.copy(alpha = 0.09f)
                            else -> scheme.background.copy(alpha = 0.6f)
                        },
                        animationSpec = tween(160),
                        label = "slotBg",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(bgColor)
                            .border(
                                width = if (active || isError) 1.5.dp else 1.dp,
                                color = borderColor,
                                shape = RoundedCornerShape(12.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (filled) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(scheme.primary),
                            )
                        }
                    }
                }
            }
        },
    )
}

private enum class FingerprintStatus { ENROLLED, NOT_ENROLLED, UNAVAILABLE }

private fun checkDeviceFingerprint(context: Context): FingerprintStatus = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val bm = context.getSystemService(BiometricManager::class.java) ?: return FingerprintStatus.UNAVAILABLE
        @Suppress("DEPRECATION")
        when (bm.canAuthenticate()) {
            BiometricManager.BIOMETRIC_SUCCESS -> FingerprintStatus.ENROLLED
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> FingerprintStatus.NOT_ENROLLED
            else -> FingerprintStatus.UNAVAILABLE
        }
    } else {
        checkLegacyFingerprint(context)
    }
}.getOrDefault(FingerprintStatus.UNAVAILABLE)

@Suppress("DEPRECATION")
private fun checkLegacyFingerprint(context: Context): FingerprintStatus {
    val fm = context.getSystemService(Context.FINGERPRINT_SERVICE) as? android.hardware.fingerprint.FingerprintManager
        ?: return FingerprintStatus.UNAVAILABLE
    return if (!fm.isHardwareDetected) FingerprintStatus.UNAVAILABLE
    else if (fm.hasEnrolledFingerprints()) FingerprintStatus.ENROLLED
    else FingerprintStatus.NOT_ENROLLED
}
