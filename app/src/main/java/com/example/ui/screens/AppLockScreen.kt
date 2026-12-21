package com.example.ui.screens

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.PinVerifyResult
import com.example.ui.theme.SpaceGrotesk
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun AppLockScreen(
    hasDeviceCredential: Boolean,
    initialLockoutSeconds: Int,
    onVerifyPin: (String) -> PinVerifyResult,
    onDeviceUnlocked: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var pin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var lockoutSeconds by remember { mutableIntStateOf(initialLockoutSeconds) }
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0) {
            delay(1_000L)
            lockoutSeconds = (lockoutSeconds - 1).coerceAtLeast(0)
            if (lockoutSeconds == 0) errorText = null
        }
    }

    val deviceAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            onDeviceUnlocked()
        }
    }

    fun triggerShake() {
        scope.launch {
            shakeOffset.animateTo(-18f, spring(stiffness = Spring.StiffnessHigh))
            shakeOffset.animateTo(18f, spring(stiffness = Spring.StiffnessHigh))
            shakeOffset.animateTo(-10f, spring(stiffness = Spring.StiffnessHigh))
            shakeOffset.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
    }

    fun appendDigit(digit: String) {
        if (lockoutSeconds > 0 || pin.length >= 4) return
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val next = pin + digit
        pin = next
        errorText = null
        if (next.length == 4) {
            when (val res = onVerifyPin(next)) {
                PinVerifyResult.Success -> Unit
                is PinVerifyResult.WrongPin -> {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    errorText = "Wrong PIN · ${res.remainingAttempts} ${if (res.remainingAttempts == 1) "try" else "tries"} left"
                    pin = ""
                    triggerShake()
                }
                is PinVerifyResult.LockedOut -> {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    lockoutSeconds = res.secondsRemaining
                    errorText = "Too many attempts. Wait ${res.secondsRemaining}s"
                    pin = ""
                    triggerShake()
                }
            }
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
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = "DaysTo Locked",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Text(
                    text = "DaysTo Locked",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (lockoutSeconds > 0) {
                        "Try again in ${lockoutSeconds}s"
                    } else {
                        "Enter your 4-digit PIN to view your moments"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                PinDotsIndicator(
                    filledCount = pin.length,
                    isError = errorText != null,
                    modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                )

                Box(modifier = Modifier.height(22.dp), contentAlignment = Alignment.Center) {
                    if (errorText != null) {
                        Text(
                            text = errorText.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            NumericPinPad(
                enabled = lockoutSeconds == 0,
                showBiometric = hasDeviceCredential,
                onDigit = ::appendDigit,
                onBackspace = {
                    if (pin.isNotEmpty()) {
                        pin = pin.dropLast(1)
                        errorText = null
                    }
                },
                onBiometricClick = {
                    val kg = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                    @Suppress("DEPRECATION")
                    val intent = kg?.createConfirmDeviceCredentialIntent(
                        "Unlock DaysTo",
                        "Verify your identity to open your countdowns"
                    )
                    if (intent != null) {
                        deviceAuthLauncher.launch(intent)
                    }
                }
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

enum class PinDialogMode {
    SET_NEW,
    VERIFY_TO_DISABLE
}

@Composable
fun PinSetupDialog(
    mode: PinDialogMode,
    onVerifyExisting: (String) -> PinVerifyResult,
    onConfirmNewPin: (String) -> Unit,
    onVerifiedToDisable: () -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var step by remember { mutableIntStateOf(0) } // 0 = enter/verify, 1 = confirm new
    var firstPin by remember { mutableStateOf("") }
    var currentPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val title = when {
        mode == PinDialogMode.VERIFY_TO_DISABLE -> "Turn Off Security Lock"
        step == 0 -> "Create 4-Digit PIN"
        else -> "Confirm Your PIN"
    }
    val subtitle = when {
        mode == PinDialogMode.VERIFY_TO_DISABLE -> "Enter your current PIN to disable app lock"
        step == 0 -> "This PIN protects your countdowns and journal"
        else -> "Re-enter the same 4 digits to confirm"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.background)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(28.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            PinDotsIndicator(
                filledCount = currentPin.length,
                isError = errorText != null
            )

            Box(modifier = Modifier.height(20.dp), contentAlignment = Alignment.Center) {
                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            NumericPinPad(
                enabled = true,
                showBiometric = false,
                onDigit = { digit ->
                    if (currentPin.length >= 4) return@NumericPinPad
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val next = currentPin + digit
                    currentPin = next
                    errorText = null
                    if (next.length == 4) {
                        when (mode) {
                            PinDialogMode.VERIFY_TO_DISABLE -> {
                                when (val res = onVerifyExisting(next)) {
                                    PinVerifyResult.Success -> onVerifiedToDisable()
                                    is PinVerifyResult.WrongPin -> {
                                        errorText = "Wrong PIN (${res.remainingAttempts} left)"
                                        currentPin = ""
                                    }
                                    is PinVerifyResult.LockedOut -> {
                                        errorText = "Locked for ${res.secondsRemaining}s"
                                        currentPin = ""
                                    }
                                }
                            }
                            PinDialogMode.SET_NEW -> {
                                if (step == 0) {
                                    firstPin = next
                                    currentPin = ""
                                    step = 1
                                } else {
                                    if (next == firstPin) {
                                        onConfirmNewPin(next)
                                    } else {
                                        errorText = "PINs didn't match — try again"
                                        currentPin = ""
                                        firstPin = ""
                                        step = 0
                                    }
                                }
                            }
                        }
                    }
                },
                onBackspace = {
                    if (currentPin.isNotEmpty()) {
                        currentPin = currentPin.dropLast(1)
                        errorText = null
                    }
                },
                onBiometricClick = {}
            )

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) {
                Text("Cancel")
            }
        }
    }
}

@Composable
private fun PinDotsIndicator(
    filledCount: Int,
    isError: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(4) { index ->
            val filled = index < filledCount
            val color = when {
                isError -> MaterialTheme.colorScheme.error
                filled -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.outline
            }
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(if (filled) color else MaterialTheme.colorScheme.surface)
                    .border(2.dp, color, CircleShape)
            )
        }
    }
}

@Composable
private fun NumericPinPad(
    enabled: Boolean,
    showBiometric: Boolean,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onBiometricClick: () -> Unit
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9")
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                row.forEach { digit ->
                    PinKeyButton(
                        label = digit,
                        enabled = enabled,
                        onClick = { onDigit(digit) },
                        modifier = Modifier.testTag("pin_key_$digit")
                    )
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showBiometric) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .clickable(enabled = enabled, onClick = onBiometricClick)
                        .testTag("pin_biometric_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Fingerprint,
                        contentDescription = "Unlock with device security",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(72.dp))
            }

            PinKeyButton(
                label = "0",
                enabled = enabled,
                onClick = { onDigit("0") },
                modifier = Modifier.testTag("pin_key_0")
            )

            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .clickable(enabled = enabled, onClick = onBackspace)
                    .testTag("pin_backspace_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Backspace,
                    contentDescription = "Delete digit",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun PinKeyButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = SpaceGrotesk,
            fontWeight = FontWeight.SemiBold,
            fontSize = 26.sp,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        )
    }
}
