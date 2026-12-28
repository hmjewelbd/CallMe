package com.example

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MicNone
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AlapViewModel
import com.example.ui.AppTab
import com.example.ui.components.CallConfirmDialog
import com.example.ui.components.FloatingCallCompanionBar
import com.example.ui.components.FloatingRecordingPill
import com.example.ui.screens.ContactEditorSheet
import com.example.ui.screens.DialerScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.RecentsScreen
import com.example.ui.screens.RecordingsScreen
import com.example.ui.screens.ThemeSettingsSheet
import com.example.ui.theme.AlapTheme
import com.example.util.DefaultDialerHelper
import com.example.util.PhoneActions

class MainActivity : ComponentActivity() {
    private val viewModel: AlapViewModel by viewModels { AlapViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingDialIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            AlapTheme(
                palette = settings.themePalette,
                themeMode = settings.themeMode,
            ) {
                AlapRootApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingDialIntent(intent)
    }

    private fun handleIncomingDialIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_DIAL || intent?.action == Intent.ACTION_VIEW) {
            val telNumber = intent.data?.schemeSpecificPart?.trim().orEmpty()
            if (telNumber.isNotEmpty()) {
                viewModel.setDialNumber(telNumber)
            }
            viewModel.selectTab(AppTab.DIALER)
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
)

private val navDestinations = listOf(
    NavDestination(AppTab.FAVORITES, R.string.nav_favorites, Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder),
    NavDestination(AppTab.RECENTS, R.string.nav_recents, Icons.Rounded.History, Icons.Outlined.History),
    NavDestination(AppTab.DIALER, R.string.nav_dialer, Icons.Rounded.Dialpad, Icons.Outlined.Dialpad),
    NavDestination(AppTab.RECORDINGS, R.string.nav_recordings, Icons.Rounded.Mic, Icons.Outlined.MicNone),
)

@Composable
private fun AlapRootApp(viewModel: AlapViewModel) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val callLogs by viewModel.callLogs.collectAsStateWithLifecycle()
    val recordings by viewModel.recordings.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedGroup by viewModel.selectedGroup.collectAsStateWithLifecycle()
    val dialNumber by viewModel.dialNumber.collectAsStateWithLifecycle()
    val recordingState by viewModel.recordingState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val activeCall by viewModel.activeCall.collectAsStateWithLifecycle()
    val pendingConfirm by viewModel.pendingConfirmCall.collectAsStateWithLifecycle()
    val showSettings by viewModel.showSettingsSheet.collectAsStateWithLifecycle()
    val showEditor by viewModel.showContactEditor.collectAsStateWithLifecycle()
    val editingContact by viewModel.editingContact.collectAsStateWithLifecycle()
    val prefillPhone by viewModel.prefillPhoneForEditor.collectAsStateWithLifecycle()

    var hasContactsPermission by remember {
        mutableStateOf(PhoneActions.hasPermission(context, Manifest.permission.READ_CONTACTS))
    }
    var hasCallLogPermission by remember {
        mutableStateOf(PhoneActions.hasPermission(context, Manifest.permission.READ_CALL_LOG))
    }
    var isDefaultDialer by remember {
        mutableStateOf(DefaultDialerHelper.isDefaultDialer(context))
    }
    var pendingRecordAction by remember { mutableStateOf<Pair<String?, String?>?>(null) }

    val defaultDialerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        isDefaultDialer = DefaultDialerHelper.isDefaultDialer(context)
    }

    fun requestDefaultDialer() {
        val intent = DefaultDialerHelper.createRequestIntent(context)
        if (intent != null) {
            runCatching { defaultDialerLauncher.launch(intent) }
        }
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        hasContactsPermission = results[Manifest.permission.READ_CONTACTS] == true ||
            PhoneActions.hasPermission(context, Manifest.permission.READ_CONTACTS)
        if (hasContactsPermission) {
            viewModel.syncDeviceContactsAndNotify()
        }
    }

    val callLogPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCallLogPermission = granted
        if (granted) {
            viewModel.syncDeviceCallLogsAndNotify()
        }
    }

    val recordPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val audioOk = results[Manifest.permission.RECORD_AUDIO] == true ||
            PhoneActions.hasPermission(context, Manifest.permission.RECORD_AUDIO)
        viewModel.refreshPhoneStateMonitor()
        val pending = pendingRecordAction
        pendingRecordAction = null
        if (audioOk && pending != null) {
            viewModel.toggleRecording(contactName = pending.first, phoneNumber = pending.second)
        }
    }

    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { _ ->
        viewModel.refreshPhoneStateMonitor()
    }

    fun requestRecording(name: String? = null, number: String? = null) {
        if (recordingState.isRecording) {
            viewModel.toggleRecording()
            return
        }
        val audioGranted = PhoneActions.hasPermission(context, Manifest.permission.RECORD_AUDIO)
        val phoneStateGranted = PhoneActions.hasPermission(context, Manifest.permission.READ_PHONE_STATE)
        if (audioGranted) {
            if (!phoneStateGranted) {
                viewModel.refreshPhoneStateMonitor()
            }
            viewModel.toggleRecording(contactName = name, phoneNumber = number)
        } else {
            pendingRecordAction = name to number
            recordPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.RECORD_AUDIO,
                    Manifest.permission.READ_PHONE_STATE,
                ),
            )
        }
    }

    fun initiateCall(number: String, name: String? = null, photoUri: String? = null, preset: String? = null) {
        if (!PhoneActions.hasPermission(context, Manifest.permission.CALL_PHONE)) {
            callPermissionLauncher.launch(
                arrayOf(Manifest.permission.CALL_PHONE, Manifest.permission.READ_PHONE_STATE),
            )
        }
        viewModel.requestCall(
            phoneNumber = number,
            contactName = name,
            photoUri = photoUri,
            presetAvatarKey = preset,
        )
    }

    // Back handler returns to Favorites tab from secondary tabs
    BackHandler(enabled = activeTab != AppTab.FAVORITES) {
        viewModel.selectTab(AppTab.FAVORITES)
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (activeTab == AppTab.FAVORITES) {
                    FloatingActionButton(
                        onClick = { viewModel.openAddContact() },
                        shape = RoundedCornerShape(20.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("add_contact_fab"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_add_contact),
                        )
                    }
                }
            },
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 2.dp,
                    ) {
                        navDestinations.forEach { dest ->
                            val selected = activeTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.activeIcon else dest.inactiveIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag("nav_${dest.tab.id}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing),
                    ) {
                        navDestinations.forEach { dest ->
                            val selected = activeTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.activeIcon else dest.inactiveIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("rail_${dest.tab.id}"),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp),
                    ) {
                        Crossfade(
                            targetState = activeTab,
                            animationSpec = tween(180),
                            label = "tab_crossfade",
                        ) { tab ->
                            when (tab) {
                                AppTab.FAVORITES -> FavoritesScreen(
                                    contacts = contacts,
                                    searchQuery = searchQuery,
                                    selectedGroup = selectedGroup,
                                    settings = settings,
                                    hasContactsPermission = hasContactsPermission,
                                    isRecording = recordingState.isRecording,
                                    isDefaultDialer = isDefaultDialer,
                                    onSearchChange = viewModel::setSearchQuery,
                                    onGroupSelect = viewModel::setSelectedGroup,
                                    onCall = { c ->
                                        initiateCall(c.phoneNumber, c.name, c.photoUri, c.presetAvatarKey)
                                    },
                                    onCallEmergency = {
                                        if (settings.emergencyNumber.isNotBlank()) {
                                            initiateCall(
                                                settings.emergencyNumber,
                                                settings.emergencyName.ifBlank { "জরুরি SOS" },
                                            )
                                        }
                                    },
                                    onMessage = { c -> viewModel.sendSms(c.phoneNumber) },
                                    onAddContact = { viewModel.openAddContact() },
                                    onEditContact = viewModel::openEditContact,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onToggleRecord = { requestRecording() },
                                    onRequestDefaultDialer = { requestDefaultDialer() },
                                    onSyncContacts = {
                                        if (hasContactsPermission) {
                                            viewModel.syncDeviceContactsAndNotify()
                                        } else {
                                            contactsPermissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.READ_CONTACTS,
                                                    Manifest.permission.WRITE_CONTACTS,
                                                ),
                                            )
                                        }
                                    },
                                    onOpenSettings = viewModel::openSettings,
                                )

                                AppTab.RECENTS -> RecentsScreen(
                                    logs = callLogs,
                                    hapticsEnabled = settings.hapticsEnabled,
                                    hasCallLogPermission = hasCallLogPermission,
                                    onCall = { log ->
                                        initiateCall(log.phoneNumber, log.contactName, log.photoUri)
                                    },
                                    onMessage = { log -> viewModel.sendSms(log.phoneNumber) },
                                    onSaveNumber = { num -> viewModel.openAddContact(prefillPhone = num) },
                                    onSyncCallLog = {
                                        if (hasCallLogPermission) {
                                            viewModel.syncDeviceCallLogsAndNotify()
                                        } else {
                                            callLogPermissionLauncher.launch(Manifest.permission.READ_CALL_LOG)
                                        }
                                    },
                                    onOpenRecordings = { viewModel.selectTab(AppTab.RECORDINGS) },
                                )

                                AppTab.DIALER -> DialerScreen(
                                    number = dialNumber,
                                    contacts = contacts,
                                    recordingState = recordingState,
                                    hapticsEnabled = settings.hapticsEnabled,
                                    onDigitPress = viewModel::appendDialDigit,
                                    onBackspace = viewModel::backspaceDialDigit,
                                    onClear = viewModel::clearDialNumber,
                                    onCall = { num, matched ->
                                        initiateCall(
                                            number = num,
                                            name = matched?.name,
                                            photoUri = matched?.photoUri,
                                            preset = matched?.presetAvatarKey,
                                        )
                                    },
                                    onMessage = { num -> viewModel.sendSms(num) },
                                    onSaveNumber = { num -> viewModel.openAddContact(prefillPhone = num) },
                                    onToggleRecord = { requestRecording() },
                                )

                                AppTab.RECORDINGS -> RecordingsScreen(
                                    recordings = recordings,
                                    recordingState = recordingState,
                                    playbackState = playbackState,
                                    autoSaveEnabled = settings.autoSaveOnCallEnd,
                                    onToggleRecord = { requestRecording() },
                                    onTogglePlay = viewModel::togglePlayRecording,
                                    onSeek = viewModel::seekPlayback,
                                    onShare = viewModel::shareRecording,
                                    onRename = viewModel::renameRecording,
                                    onDelete = viewModel::deleteRecording,
                                )
                            }
                        }

                        // Floating Call Companion / Active Recording indicator pinned above nav bar
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth(),
                        ) {
                            FloatingCallCompanionBar(
                                activeCall = if (isDefaultDialer) null else activeCall,
                                recordingState = recordingState,
                                onToggleRecord = {
                                    requestRecording(activeCall?.name, activeCall?.phoneNumber)
                                },
                                onSendMessage = { viewModel.sendSms(it) },
                                onEndCompanion = viewModel::dismissActiveCallCompanion,
                            )
                            FloatingRecordingPill(
                                recordingState = recordingState,
                                show = (isDefaultDialer || activeCall == null) && activeTab != AppTab.RECORDINGS,
                                onStopAndSave = { viewModel.stopAndSaveRecording(autoSavedOnCallEnd = false) },
                            )
                        }
                    }
                }
            }
        }
    }

    // Accidental-dial confirmation dialog
    CallConfirmDialog(
        pending = pendingConfirm,
        onConfirm = viewModel::confirmPendingCall,
        onDismiss = viewModel::dismissPendingCall,
    )

    // Add / Edit Contact bottom sheet
    if (showEditor) {
        ContactEditorSheet(
            existing = editingContact,
            prefillPhone = prefillPhone,
            onDismiss = viewModel::closeContactEditor,
            onSave = viewModel::saveContact,
            onDelete = editingContact?.let { contact -> { viewModel.deleteContact(contact) } },
        )
    }

    // Theme & Innovative Settings bottom sheet
    if (showSettings) {
        ThemeSettingsSheet(
            settings = settings,
            isDefaultDialer = isDefaultDialer,
            onRequestDefaultDialer = { requestDefaultDialer() },
            onSelectPalette = viewModel::setThemePalette,
            onSelectMode = viewModel::setThemeMode,
            onToggleAutoSave = viewModel::setAutoSaveOnCallEnd,
            onToggleHaptics = viewModel::setHapticsEnabled,
            onToggleConfirmCall = viewModel::setConfirmBeforeCall,
            onToggleCompactFavorites = viewModel::setCompactFavorites,
            onSaveEmergency = viewModel::setEmergencyContact,
            onDismiss = viewModel::closeSettings,
        )
    }
}
