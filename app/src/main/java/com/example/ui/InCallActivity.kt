package com.example.ui

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AlapApplication
import com.example.R
import com.example.telecom.KothaCallState
import com.example.telecom.OngoingCallUiState
import com.example.ui.components.ContactAvatar
import com.example.ui.theme.AlapTheme
import com.example.ui.theme.CallGreen
import com.example.ui.theme.RecordRed
import com.example.util.PhoneActions
import kotlinx.coroutines.delay

/**
 * Kotha's own calm, minimal full-screen In-Call UI.
 * Displays a single quiet Record button right in the primary control area with no beeps
 * or distracting flashing overlays, and auto-saves on disconnect.
 */
class InCallActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            )
        }

        val container = (application as AlapApplication).container

        setContent {
            val settings by container.repository.settings.collectAsStateWithLifecycle(
                initialValue = com.example.data.local.AlapSettings(),
            )
            val callState by container.ongoingCallController.uiState.collectAsStateWithLifecycle()
            val recordingState by container.recorder.state.collectAsStateWithLifecycle()

            LaunchedEffect(callState.callState) {
                if (callState.callState == KothaCallState.DISCONNECTED) {
                    delay(450L)
                    finish()
                }
            }

            AlapTheme(
                palette = settings.themePalette,
                themeMode = settings.themeMode,
            ) {
                InCallScreenContent(
                    callState = callState,
                    isRecording = recordingState.isRecording,
                    recordingElapsedMs = recordingState.elapsedMs,
                    hapticsEnabled = settings.hapticsEnabled,
                    onAnswer = { container.ongoingCallController.answer() },
                    onHangup = { container.ongoingCallController.rejectOrHangup() },
                    onToggleMute = { container.ongoingCallController.toggleMute() },
                    onToggleSpeaker = { container.ongoingCallController.toggleSpeaker() },
                    onToggleHold = { container.ongoingCallController.toggleHold() },
                    onSendDtmf = { container.ongoingCallController.playDtmf(it) },
                    onToggleQuietRecord = {
                        container.toggleQuietRecording(
                            contactName = callState.contactName,
                            phoneNumber = callState.phoneNumber,
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun InCallScreenContent(
    callState: OngoingCallUiState,
    isRecording: Boolean,
    recordingElapsedMs: Long,
    hapticsEnabled: Boolean,
    onAnswer: () -> Unit,
    onHangup: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleHold: () -> Unit,
    onSendDtmf: (Char) -> Unit,
    onToggleQuietRecord: () -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var showKeypad by remember { mutableStateOf(false) }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) onToggleQuietRecord()
    }

    val statusText = when (callState.callState) {
        KothaCallState.RINGING -> "কল আসছে..."
        KothaCallState.DIALING -> "সংযোগ হচ্ছে..."
        KothaCallState.ACTIVE -> PhoneActions.formatDuration(callState.elapsedMs)
        KothaCallState.HOLDING -> "হোল্ডে আছে • ${PhoneActions.formatDuration(callState.elapsedMs)}"
        KothaCallState.DISCONNECTING,
        KothaCallState.DISCONNECTED,
        -> "কল শেষ হয়েছে"
        KothaCallState.IDLE -> ""
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 460.dp)
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top subtle status & quiet dot indicator (no loud banners)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (isRecording) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(RecordRed.copy(alpha = 0.85f)),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = PhoneActions.formatDuration(recordingElapsedMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Center Caller Identity
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 12.dp),
            ) {
                ContactAvatar(
                    name = callState.contactName ?: callState.phoneNumber.ifBlank { "?" },
                    photoUri = callState.photoUri,
                    presetAvatarKey = callState.presetAvatarKey,
                    colorIndex = PhoneActions.colorIndexFor(callState.phoneNumber),
                    size = 112.dp,
                    shape = RoundedCornerShape(38.dp),
                )
                Spacer(Modifier.height(22.dp))
                Text(
                    text = callState.contactName?.takeIf { it.isNotBlank() }
                        ?: callState.phoneNumber.ifBlank { "অজানা নম্বর" },
                    style = MaterialTheme.typography.headlineLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!callState.contactName.isNullOrBlank() && callState.phoneNumber.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = callState.phoneNumber,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                )
            }

            // Bottom Controls
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (callState.callState == KothaCallState.RINGING) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                onClick = onHangup,
                                shape = CircleShape,
                                color = RecordRed,
                                modifier = Modifier
                                    .size(72.dp)
                                    .testTag("incall_reject_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.CallEnd,
                                        contentDescription = "কেটে দিন",
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("কেটে দিন", style = MaterialTheme.typography.labelLarge)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                onClick = onAnswer,
                                shape = CircleShape,
                                color = CallGreen,
                                modifier = Modifier
                                    .size(72.dp)
                                    .testTag("incall_answer_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Call,
                                        contentDescription = "উত্তর দিন",
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("উত্তর দিন", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                } else {
                    AnimatedVisibility(visible = showKeypad) {
                        DtmfKeypad(
                            onDigit = { ch ->
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSendDtmf(ch)
                            },
                            modifier = Modifier.padding(bottom = 18.dp),
                        )
                    }

                    // Minimal control grid including the SINGLE QUIET RECORD BUTTON
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        InCallActionButton(
                            icon = if (callState.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            label = "মিউট",
                            active = callState.isMuted,
                            onClick = onToggleMute,
                        )
                        InCallActionButton(
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            label = "স্পিকার",
                            active = callState.isSpeakerOn,
                            onClick = onToggleSpeaker,
                        )
                        InCallActionButton(
                            icon = Icons.Rounded.Dialpad,
                            label = "কীপ্যাড",
                            active = showKeypad,
                            onClick = { showKeypad = !showKeypad },
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        InCallActionButton(
                            icon = if (callState.isOnHold) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            label = if (callState.isOnHold) "চালু" else "হোল্ড",
                            active = callState.isOnHold,
                            onClick = onToggleHold,
                        )
                        // Single quiet record toggle button — discreet, no sound, auto-saves on call end
                        InCallActionButton(
                            icon = if (isRecording) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
                            label = "রেকর্ড",
                            active = isRecording,
                            activeColor = RecordRed,
                            onClick = {
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (PhoneActions.hasPermission(context, Manifest.permission.RECORD_AUDIO)) {
                                    onToggleQuietRecord()
                                } else {
                                    micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier.testTag("incall_quiet_record_button"),
                        )
                    }

                    Spacer(Modifier.height(28.dp))

                    Surface(
                        onClick = onHangup,
                        shape = CircleShape,
                        color = RecordRed,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("incall_hangup_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CallEnd,
                                contentDescription = "কল শেষ করুন",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InCallActionButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(
                    if (active) activeColor
                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(25.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DtmfKeypad(
    onDigit: (Char) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = listOf(
        listOf('1', '2', '3'),
        listOf('4', '5', '6'),
        listOf('7', '8', '9'),
        listOf('*', '0', '#'),
    )
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        rows.forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                row.forEach { digit ->
                    Surface(
                        onClick = { onDigit(digit) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.size(54.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = digit.toString(),
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                            )
                        }
                    }
                }
            }
        }
    }
}
