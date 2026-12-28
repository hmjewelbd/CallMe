package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CallGreen
import com.example.ui.theme.MessageBlue

/**
 * Reusable swipeable row:
 * - Swipe Right (StartToEnd) triggers instant Call
 * - Swipe Left (EndToStart) triggers SMS Message
 * Automatically snaps back without removing the item.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeCallMessageRow(
    onSwipeCall: () -> Unit,
    onSwipeMessage: () -> Unit,
    hapticsEnabled: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var triggered by remember { mutableStateOf(false) }

    val dismissState = rememberSwipeToDismissBoxState(
        positionalThreshold = { totalDistance -> totalDistance * 0.28f },
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSwipeCall()
                    false
                }

                SwipeToDismissBoxValue.EndToStart -> {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSwipeMessage()
                    false
                }

                SwipeToDismissBoxValue.Settled -> false
            }
        },
    )

    // Subtle haptic tick when user crosses into an action direction
    val direction = dismissState.dismissDirection
    LaunchedEffect(direction) {
        if (direction != SwipeToDismissBoxValue.Settled && !triggered) {
            triggered = true
            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } else if (direction == SwipeToDismissBoxValue.Settled) {
            triggered = false
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier.clip(RoundedCornerShape(20.dp)),
        backgroundContent = {
            val isCall = direction == SwipeToDismissBoxValue.StartToEnd
            val isMessage = direction == SwipeToDismissBoxValue.EndToStart
            val bgColor by animateColorAsState(
                targetValue = when {
                    isCall -> CallGreen
                    isMessage -> MessageBlue
                    else -> Color.Transparent
                },
                label = "swipe_bg",
            )
            val iconScale by animateFloatAsState(
                targetValue = if (isCall || isMessage) 1.05f else 0.8f,
                label = "swipe_scale",
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bgColor)
                    .padding(horizontal = 24.dp),
            ) {
                if (isCall) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .scale(iconScale),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = stringResource(R.string.cd_call_button),
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_call),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                    }
                }
                if (isMessage) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .scale(iconScale),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Text(
                            text = stringResource(R.string.action_message),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.ChatBubbleOutline,
                            contentDescription = stringResource(R.string.cd_message_button),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        },
        content = { content() },
    )
}
