package com.dailyrunner.drivertracker.ui.screens

import android.graphics.Bitmap
import android.os.CancellationSignal
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dailyrunner.drivertracker.R
import com.dailyrunner.drivertracker.ui.theme.LocalDailyRunnerColors
import com.dailyrunner.drivertracker.util.BiometricAuthHelper
import com.dailyrunner.drivertracker.util.BiometricStatus
import kotlinx.coroutines.delay

@Composable
fun LockScreen(
    driverName: String,
    biometricEnabled: Boolean,
    onVerifyPin: (String) -> Boolean,
    onUnlockSuccess: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val extendedColors = LocalDailyRunnerColors.current

    val biometricAvailable = remember(context, biometricEnabled) {
        biometricEnabled && BiometricAuthHelper.getBiometricStatus(context) == BiometricStatus.AVAILABLE
    }

    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var failedAttempts by remember { mutableIntStateOf(0) }
    var lockoutSeconds by remember { mutableIntStateOf(0) }
    var activeCancellation by remember { mutableStateOf<CancellationSignal?>(null) }

    val triggerBiometrics: () -> Unit = remember(context, biometricAvailable) {
        {
            if (biometricAvailable) {
                activeCancellation?.cancel()
                activeCancellation = BiometricAuthHelper.showBiometricPrompt(
                    context = context,
                    title = "Unlock Daily Runner",
                    subtitle = "Verify your fingerprint to continue",
                    negativeButtonText = "Use PIN",
                    onSuccess = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onUnlockSuccess()
                    },
                    onError = { err ->
                        errorMessage = err
                    },
                    onFallbackToPin = {
                        errorMessage = null
                    }
                )
            }
        }
    }

    LaunchedEffect(biometricAvailable) {
        if (biometricAvailable) {
            triggerBiometrics()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activeCancellation?.cancel()
        }
    }

    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0) {
            delay(1000L)
            lockoutSeconds -= 1
            if (lockoutSeconds == 0) {
                errorMessage = null
            }
        }
    }

    fun onDigitPressed(digit: String) {
        if (lockoutSeconds > 0 || enteredPin.length >= 4) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        errorMessage = null
        val updated = enteredPin + digit
        enteredPin = updated

        if (updated.length == 4) {
            if (onVerifyPin(updated)) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                activeCancellation?.cancel()
                onUnlockSuccess()
            } else {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                failedAttempts += 1
                enteredPin = ""
                if (failedAttempts >= 5) {
                    lockoutSeconds = 15
                    failedAttempts = 0
                    errorMessage = "Too many attempts. Wait 15s or use Fingerprint."
                } else {
                    errorMessage = "Incorrect PIN. Try again."
                }
            }
        }
    }

    fun onBackspace() {
        if (enteredPin.isNotEmpty() && lockoutSeconds == 0) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            enteredPin = enteredPin.dropLast(1)
            errorMessage = null
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Branding & Lock Prompt
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 16.dp)
            ) {
                val appLogoBitmap = remember(context) {
                    try {
                        val drawable = context.packageManager.getApplicationIcon(context.packageName)
                        val size = 144
                        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                        val canvas = android.graphics.Canvas(bitmap)
                        drawable.setBounds(0, 0, canvas.width, canvas.height)
                        drawable.draw(canvas)
                        bitmap.asImageBitmap()
                    } catch (e: Exception) {
                        null
                    }
                }

                if (appLogoBitmap != null) {
                    Image(
                        bitmap = appLogoBitmap,
                        contentDescription = "Daily Runner Logo",
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .border(
                                width = 2.dp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                shape = CircleShape
                            )
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .border(
                                width = 2.dp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_background),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize()
                        )
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = "Daily Runner Logo",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Daily Runner",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = if (driverName.isNotBlank()) "Locked • $driverName" else "App Locked",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (biometricAvailable) Icons.Default.Fingerprint else Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (biometricAvailable) "Use Fingerprint or Enter PIN" else "Enter 4-Digit PIN",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 4-Dot PIN Indicator
                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(4) { index ->
                        val isFilled = index < enteredPin.length
                        val isError = errorMessage != null && enteredPin.isEmpty()
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isFilled -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.surface
                                    }
                                )
                                .border(
                                    width = 2.dp,
                                    color = when {
                                        isError -> MaterialTheme.colorScheme.error
                                        isFilled -> MaterialTheme.colorScheme.primary
                                        else -> extendedColors.inputBorder
                                    },
                                    shape = CircleShape
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                val statusText = when {
                    lockoutSeconds > 0 -> "Try again in ${lockoutSeconds}s"
                    errorMessage != null -> errorMessage!!
                    else -> ""
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.height(20.dp)
                )
            }

            // Bottom Numeric Keypad
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )

                rows.forEach { rowDigits ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rowDigits.forEach { digit ->
                            PinKeypadButton(
                                label = digit,
                                enabled = lockoutSeconds == 0,
                                onClick = { onDigitPressed(digit) }
                            )
                        }
                    }
                }

                // Bottom row: Fingerprint | 0 | Backspace
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (biometricAvailable) {
                        Surface(
                            modifier = Modifier
                                .size(70.dp)
                                .clip(CircleShape)
                                .clickable { triggerBiometrics() },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Fingerprint,
                                    contentDescription = "Unlock with Fingerprint",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.size(70.dp))
                    }

                    PinKeypadButton(
                        label = "0",
                        enabled = lockoutSeconds == 0,
                        onClick = { onDigitPressed("0") }
                    )

                    Surface(
                        modifier = Modifier
                            .size(70.dp)
                            .clip(CircleShape)
                            .clickable(enabled = enteredPin.isNotEmpty()) { onBackspace() },
                        shape = CircleShape,
                        color = extendedColors.nestedSurface,
                        border = BorderStroke(1.dp, extendedColors.cardBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                contentDescription = "Backspace",
                                tint = if (enteredPin.isNotEmpty()) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                },
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                if (biometricAvailable) {
                    TextButton(onClick = { triggerBiometrics() }) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Tap to Scan Fingerprint",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PinKeypadButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val extendedColors = LocalDailyRunnerColors.current
    Surface(
        modifier = Modifier
            .size(70.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(35.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extendedColors.cardBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            )
        }
    }
}
