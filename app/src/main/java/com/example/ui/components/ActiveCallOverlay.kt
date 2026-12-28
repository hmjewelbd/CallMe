package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.media.ActiveRecordingState
import com.example.ui.ActiveCallSession
import com.example.ui.PendingCallConfirm
import com.example.ui.theme.CallGreen
import com.example.ui.theme.RecordRed
import com.example.util.PhoneActions

@Composable
fun FloatingCallCompanionBar(
    activeCall: ActiveCallSession?,
    recordingState: ActiveRecordingState,
    onToggleRecord: () -> Unit,
    onSendMessage: (String) -> Unit,
    onEndCompanion: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = activeCall != null,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = modifier,
    ) {
        val session = activeCall ?: return@AnimatedVisibility
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            shadowElevation = 6.dp,
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ContactAvatar(
                        name = session.name ?: session.phoneNumber,
                        photoUri = session.photoUri,
                        presetAvatarKey = session.presetAvatarKey,
                        colorIndex = PhoneActions.colorIndexFor(session.phoneNumber),
                        size = 44.dp,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = session.name ?: session.phoneNumber,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(CallGreen),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "চলমান কল • ${PhoneActions.formatDuration(session.elapsedMs)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // One-click Record toggle right during the call
                    FilledIconButton(
                        onClick = onToggleRecord,
                        modifier = Modifier.testTag("call_companion_record_button"),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (recordingState.isRecording) RecordRed
                            else MaterialTheme.colorScheme.primaryContainer,
                            contentColor = if (recordingState.isRecording) Color.White
                            else MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    ) {
                        Icon(
                            imageVector = if (recordingState.isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = stringResource(R.string.cd_record_button),
                        )
                    }

                    Spacer(Modifier.width(4.dp))

                    FilledIconButton(
                        onClick = { onSendMessage(session.phoneNumber) },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChatBubbleOutline,
                            contentDescription = stringResource(R.string.cd_message_button),
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Spacer(Modifier.width(4.dp))

                    FilledIconButton(
                        onClick = onEndCompanion,
                        modifier = Modifier.testTag("call_companion_end_button"),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = RecordRed,
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CallEnd,
                            contentDescription = "কল শেষ ও সেভ করুন",
                        )
                    }
                }

                if (recordingState.isRecording) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(RecordRed.copy(alpha = 0.12f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        LiveWaveformBars(
                            amplitudes = recordingState.amplitudes.takeLast(14),
                            color = RecordRed,
                            maxHeight = 20.dp,
                            barWidth = 3.dp,
                        )
                        Text(
                            text = "রেকর্ডিং • ${PhoneActions.formatDuration(recordingState.elapsedMs)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = RecordRed,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingRecordingPill(
    recordingState: ActiveRecordingState,
    show: Boolean,
    onStopAndSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = show && recordingState.isRecording,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = modifier,
    ) {
        val pulse = rememberInfiniteTransition(label = "rec_pulse")
        val dotAlpha by pulse.animateFloat(
            initialValue = 1f,
            targetValue = 0.3f,
            animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
            label = "dot_alpha",
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            shape = RoundedCornerShape(50),
            color = RecordRed,
            shadowElevation = 6.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .alpha(dotAlpha)
                            .clip(CircleShape)
                            .background(Color.White),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "ভয়েজ রেকর্ড • ${PhoneActions.formatDuration(recordingState.elapsedMs)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                }
                TextButton(
                    onClick = onStopAndSave,
                    modifier = Modifier.testTag("mini_stop_save_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_stop_save),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
fun CallConfirmDialog(
    pending: PendingCallConfirm?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val target = pending ?: return
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            ContactAvatar(
                name = target.name ?: target.phoneNumber,
                photoUri = target.photoUri,
                presetAvatarKey = target.presetAvatarKey,
                colorIndex = PhoneActions.colorIndexFor(target.phoneNumber),
                size = 56.dp,
            )
        },
        title = {
            Text(
                text = target.name ?: target.phoneNumber,
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Text(
                text = "আপনি কি ${target.phoneNumber} নম্বরে কল করতে চান?",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = CallGreen),
                modifier = Modifier.testTag("confirm_call_button"),
            ) {
                Text(stringResource(R.string.action_call))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
