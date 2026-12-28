package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CallDirection
import com.example.data.model.CallLogEntity
import com.example.ui.components.ContactAvatar
import com.example.ui.components.SwipeCallMessageRow
import com.example.ui.theme.CallGreen
import com.example.ui.theme.MissedRed
import com.example.util.PhoneActions

private enum class RecentFilter(val labelBn: String) {
    ALL("সব"),
    MISSED("মিসড"),
    RECORDED("রেকর্ডকৃত"),
}

@Composable
fun RecentsScreen(
    logs: List<CallLogEntity>,
    hapticsEnabled: Boolean,
    hasCallLogPermission: Boolean,
    onCall: (CallLogEntity) -> Unit,
    onMessage: (CallLogEntity) -> Unit,
    onSaveNumber: (String) -> Unit,
    onSyncCallLog: () -> Unit,
    onOpenRecordings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var filter by remember { mutableStateOf(RecentFilter.ALL) }

    val filtered = remember(logs, filter) {
        when (filter) {
            RecentFilter.ALL -> logs
            RecentFilter.MISSED -> logs.filter { it.direction == CallDirection.MISSED.id }
            RecentFilter.RECORDED -> logs.filter { it.recordingId != null }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.recents_title),
                        style = MaterialTheme.typography.headlineLarge,
                    )
                    Text(
                        text = stringResource(R.string.swipe_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onSyncCallLog,
                    modifier = Modifier.testTag("sync_call_log_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.action_sync_call_log),
                    )
                }
            }
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(RecentFilter.entries) { entry ->
                    FilterChip(
                        selected = filter == entry,
                        onClick = { filter = entry },
                        label = { Text(entry.labelBn) },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        border = null,
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp, vertical = 64.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.recents_empty_title),
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.recents_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    if (!hasCallLogPermission) {
                        Spacer(Modifier.height(18.dp))
                        OutlinedButton(
                            onClick = onSyncCallLog,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text(stringResource(R.string.action_sync_call_log))
                        }
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { log ->
                CallLogRowCard(
                    log = log,
                    hapticsEnabled = hapticsEnabled,
                    onCall = { onCall(log) },
                    onMessage = { onMessage(log) },
                    onSaveNumber = { onSaveNumber(log.phoneNumber) },
                    onOpenRecordings = onOpenRecordings,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun CallLogRowCard(
    log: CallLogEntity,
    hapticsEnabled: Boolean,
    onCall: () -> Unit,
    onMessage: () -> Unit,
    onSaveNumber: () -> Unit,
    onOpenRecordings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val direction = CallDirection.fromId(log.direction)
    val isMissed = direction == CallDirection.MISSED
    val directionIcon = when (direction) {
        CallDirection.OUTGOING -> Icons.AutoMirrored.Rounded.CallMade
        CallDirection.INCOMING -> Icons.AutoMirrored.Rounded.CallReceived
        CallDirection.MISSED -> Icons.AutoMirrored.Rounded.CallMissed
    }
    val directionTint = when (direction) {
        CallDirection.MISSED -> MissedRed
        CallDirection.INCOMING -> CallGreen
        CallDirection.OUTGOING -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    SwipeCallMessageRow(
        onSwipeCall = onCall,
        onSwipeMessage = onMessage,
        hapticsEnabled = hapticsEnabled,
        modifier = modifier,
    ) {
        Surface(
            onClick = onCall,
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ContactAvatar(
                    name = log.contactName ?: log.phoneNumber,
                    photoUri = log.photoUri,
                    colorIndex = PhoneActions.colorIndexFor(log.phoneNumber),
                    size = 48.dp,
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = log.contactName?.takeIf { it.isNotBlank() } ?: log.phoneNumber,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isMissed) MissedRed else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = directionIcon,
                            contentDescription = null,
                            tint = directionTint,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        val meta = buildString {
                            append(PhoneActions.formatRelativeTime(log.timestamp))
                            if (log.durationSec > 0L) {
                                append(" • ${PhoneActions.formatDuration(log.durationSec * 1000L)}")
                            }
                        }
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (log.recordingId != null) {
                    IconButton(onClick = onOpenRecordings) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "রেকর্ডিং শুনুন",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                if (log.contactName.isNullOrBlank()) {
                    IconButton(onClick = onSaveNumber) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = stringResource(R.string.action_save),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else {
                    IconButton(onClick = onCall) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = stringResource(R.string.cd_call_button),
                            tint = CallGreen,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}
