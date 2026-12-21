package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.data.DisplayUnit
import com.example.ui.AppTab
import com.example.ui.DaysToViewModel
import com.example.ui.OnboardingStage
import com.example.ui.screens.AppLockScreen
import com.example.ui.screens.AuthSheet
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EditorSheet
import com.example.ui.screens.EventDetailSheet
import com.example.ui.screens.HomePreviewScreen
import com.example.ui.screens.InviteSyncSheet
import com.example.ui.screens.LoginOnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ShareCardSheet
import com.example.ui.screens.TutorialScreen
import com.example.ui.theme.DaysToTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val latestIntent = kotlinx.coroutines.flow.MutableStateFlow<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check with launch intent before UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)
        latestIntent.value = intent
        enableEdgeToEdge()
        setContent {
            val viewModel: DaysToViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val pendingIntent by latestIntent.collectAsStateWithLifecycle()
            LaunchedEffect(pendingIntent) {
                if (pendingIntent != null) {
                    viewModel.handleLaunchIntent(pendingIntent)
                    latestIntent.value = null
                }
            }
            DaysToTheme(
                themeMode = state.themeMode,
                accentPreset = state.accentPreset
            ) {
                DaysToApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        latestIntent.value = intent
    }
}

@Composable
fun DaysToApp(viewModel: DaysToViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> viewModel.onAppBackgrounded()
                Lifecycle.Event.ON_START -> viewModel.onAppResumed()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Security Lock Gate
    if (state.isAppLocked) {
        AppLockScreen(
            hasDeviceCredential = state.hasDeviceCredential,
            initialLockoutSeconds = state.lockOutSecondsRemaining,
            onVerifyPin = viewModel::verifyAppLockPin,
            onDeviceUnlocked = viewModel::unlockWithDeviceCredential
        )
        return
    }

    // Back handler returns from secondary tabs to Dashboard when inside main app
    BackHandler(enabled = state.onboardingStage == OnboardingStage.HOME && state.activeScreen != AppTab.DASHBOARD) {
        viewModel.selectScreen(AppTab.DASHBOARD)
    }

    AnimatedContent(
        targetState = state.onboardingStage,
        transitionSpec = {
            fadeIn(spring(stiffness = Spring.StiffnessMediumLow))
                .togetherWith(fadeOut(spring(stiffness = Spring.StiffnessMedium)))
        },
        label = "onboarding_stage_transition"
    ) { stage ->
        when (stage) {
            OnboardingStage.LOGIN -> LoginOnboardingScreen(
                isBusy = state.authBusy,
                errorMessage = state.authError,
                onClearError = viewModel::clearAuthError,
                onLogin = viewModel::loginAccount,
                onRegister = viewModel::registerAccount,
                onContinueAsGuest = viewModel::continueAsGuestFromLogin,
                onGoogleSignInSuccess = viewModel::onGoogleSignInSucceeded,
                onGoogleSignInError = viewModel::onGoogleSignInError
            )

            OnboardingStage.TUTORIAL -> TutorialScreen(
                onFinish = viewModel::completeTutorial
            )

            OnboardingStage.HOME -> {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    NavigationRailItem(
                        selected = state.activeScreen == AppTab.DASHBOARD,
                        onClick = { viewModel.selectScreen(AppTab.DASHBOARD) },
                        icon = {
                            Icon(
                                if (state.activeScreen == AppTab.DASHBOARD) Icons.Rounded.Home else Icons.Outlined.Home,
                                contentDescription = stringResource(R.string.nav_countdowns)
                            )
                        },
                        label = { Text(stringResource(R.string.nav_countdowns)) }
                    )
                    NavigationRailItem(
                        selected = state.activeScreen == AppTab.PREVIEW,
                        onClick = { viewModel.selectScreen(AppTab.PREVIEW) },
                        icon = {
                            Icon(
                                if (state.activeScreen == AppTab.PREVIEW) Icons.Rounded.PhoneAndroid else Icons.Outlined.PhoneAndroid,
                                contentDescription = stringResource(R.string.nav_preview)
                            )
                        },
                        label = { Text(stringResource(R.string.nav_preview)) }
                    )
                    NavigationRailItem(
                        selected = state.activeScreen == AppTab.PROFILE,
                        onClick = { viewModel.selectScreen(AppTab.PROFILE) },
                        icon = {
                            Icon(
                                if (state.activeScreen == AppTab.PROFILE) Icons.Rounded.Person else Icons.Outlined.Person,
                                contentDescription = stringResource(R.string.nav_profile)
                            )
                        },
                        label = { Text(stringResource(R.string.nav_profile)) }
                    )
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                floatingActionButton = {
                    if (state.activeScreen == AppTab.DASHBOARD) {
                        FloatingActionButton(
                            onClick = { viewModel.openNewEditor() },
                            shape = CircleShape,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_new_countdown")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.action_new_countdown)
                            )
                        }
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            val itemColors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            NavigationBarItem(
                                selected = state.activeScreen == AppTab.DASHBOARD,
                                onClick = { viewModel.selectScreen(AppTab.DASHBOARD) },
                                icon = {
                                    Icon(
                                        if (state.activeScreen == AppTab.DASHBOARD) Icons.Rounded.Home else Icons.Outlined.Home,
                                        contentDescription = stringResource(R.string.nav_countdowns)
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_countdowns)) },
                                colors = itemColors,
                                modifier = Modifier.testTag("nav_tab_countdowns")
                            )
                            NavigationBarItem(
                                selected = state.activeScreen == AppTab.PREVIEW,
                                onClick = { viewModel.selectScreen(AppTab.PREVIEW) },
                                icon = {
                                    Icon(
                                        if (state.activeScreen == AppTab.PREVIEW) Icons.Rounded.PhoneAndroid else Icons.Outlined.PhoneAndroid,
                                        contentDescription = stringResource(R.string.nav_preview)
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_preview)) },
                                colors = itemColors,
                                modifier = Modifier.testTag("nav_tab_preview")
                            )
                            NavigationBarItem(
                                selected = state.activeScreen == AppTab.PROFILE,
                                onClick = { viewModel.selectScreen(AppTab.PROFILE) },
                                icon = {
                                    Icon(
                                        if (state.activeScreen == AppTab.PROFILE) Icons.Rounded.Person else Icons.Outlined.Person,
                                        contentDescription = stringResource(R.string.nav_profile)
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_profile)) },
                                colors = itemColors,
                                modifier = Modifier.testTag("nav_tab_profile")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                AnimatedContent(
                    targetState = state.activeScreen,
                    transitionSpec = {
                        val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                        (fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                            slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { it / 16 * direction })
                            .togetherWith(
                                fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
                                    slideOutHorizontally(spring(stiffness = Spring.StiffnessMedium)) { -it / 18 * direction }
                            )
                    },
                    label = "screen_switch",
                    modifier = Modifier.fillMaxSize()
                ) { screen ->
                    when (screen) {
                        AppTab.DASHBOARD -> DashboardScreen(
                            state = state,
                            onSelectTab = viewModel::selectFilterTab,
                            onSearchQueryChange = viewModel::setSearchQuery,
                            onSortOrderChange = viewModel::setSortOrder,
                            onToggleGridLayout = viewModel::toggleGridLayout,
                            onOpenProfile = { viewModel.selectScreen(AppTab.PROFILE) },
                            onNewCountdown = viewModel::openNewEditor,
                            onCardClick = { viewModel.openDetail(it.id) },
                            onCycleUnit = viewModel::cycleDisplayUnit,
                            onPreviewCard = viewModel::selectPreviewCountdown,
                            onShareCard = viewModel::openShareCard,
                            onInviteFriends = viewModel::openInviteSheet,
                            onRestore = { entity -> viewModel.setArchived(entity, false) },
                            onFlipToCountUp = viewModel::convertToCountUp,
                            contentPadding = innerPadding
                        )

                        AppTab.PREVIEW -> HomePreviewScreen(
                            state = state,
                            onSelectCountdown = viewModel::selectPreviewCountdown,
                            onSelectSize = viewModel::selectPreviewWidgetSize,
                            onCycleWallpaper = viewModel::cyclePreviewWallpaper,
                            onEditClick = viewModel::openEditEditor,
                            onShareClick = viewModel::openShareCard,
                            onPinWidget = { size, countdownId ->
                                viewModel.pinWidgetToHomeScreen(context, size, countdownId)
                            },
                            contentPadding = innerPadding
                        )

                        AppTab.PROFILE -> ProfileScreen(
                            state = state,
                            onOpenSignIn = viewModel::openAuthSheet,
                            onUpdateProfile = viewModel::updateProfile,
                            onPickProfilePhoto = viewModel::updateProfilePhoto,
                            onClearProfilePhoto = viewModel::clearProfilePhoto,
                            onAddBirthdayCountdown = viewModel::addBirthdayCountdownFromProfile,
                            onSetThemeMode = viewModel::setThemeMode,
                            onSetAccentPreset = viewModel::setAccentPreset,
                            onEnableAppLock = viewModel::enableAppLock,
                            onVerifyExistingPin = viewModel::verifyExistingPinForSettings,
                            onDisableAppLock = viewModel::disableAppLock,
                            onSetAutoArchiveOption = viewModel::setAutoArchiveOption,
                            onExportBackup = {
                                scope.launch {
                                    val shareIntent = viewModel.buildBackupShareIntent(context)
                                    if (shareIntent != null) {
                                        context.startActivity(
                                            Intent.createChooser(shareIntent, "Export DaysTo JSON Backup")
                                        )
                                    } else {
                                        viewModel.emitMessage("Could not export backup")
                                    }
                                }
                            },
                            onImportBackup = { uri -> viewModel.importBackupFromUri(context, uri) },
                            onGoogleSignInSuccess = viewModel::onGoogleSignInSucceeded,
                            onGoogleSignInError = viewModel::onGoogleSignInError,
                            onSyncNow = viewModel::syncWithCloud,
                            onSignOutGoogle = viewModel::signOutGoogleCloud,
                            onDeleteAccountAndAllData = viewModel::deleteAccountAndAllData,
                            onFeedbackError = viewModel::emitMessage,
                            onReplayTutorial = viewModel::replayTutorial,
                            onSignOut = viewModel::signOut,
                            contentPadding = innerPadding
                        )
                    }
                }
            }
        }
                }
            }
        }
    }

    // Sign In / Create Account Sheet (Email or Phone Number)
    if (state.showAuthSheet) {
        AuthSheet(
            startsOnSignUp = state.authStartsOnSignUp,
            isBusy = state.authBusy,
            errorMessage = state.authError,
            onClearError = viewModel::clearAuthError,
            onLogin = viewModel::loginAccount,
            onRegister = viewModel::registerAccount,
            onDismiss = viewModel::dismissAuthSheet
        )
    }

    // Event Detail Drawer
    state.detailCountdown?.let { detailEntity ->
        EventDetailSheet(
            entity = detailEntity,
            checklist = state.checklistsByCountdown[detailEntity.id].orEmpty(),
            journalEntries = state.journalByCountdown[detailEntity.id].orEmpty(),
            aiChecklistState = state.aiChecklistState,
            aiWishState = state.aiWishState,
            selectedWishTone = state.selectedWishTone,
            displayUnit = state.displayUnits[detailEntity.id] ?: DisplayUnit.DAYS,
            onCycleUnit = { viewModel.cycleDisplayUnit(detailEntity.id) },
            onAddChecklistItem = { text -> viewModel.addChecklistItem(detailEntity.id, text) },
            onToggleChecklistItem = viewModel::toggleChecklistItem,
            onDeleteChecklistItem = viewModel::deleteChecklistItem,
            onAddJournalEntry = { note, uri -> viewModel.addJournalEntry(detailEntity.id, note, uri) },
            onDeleteJournalEntry = viewModel::deleteJournalEntry,
            onSelectWishTone = viewModel::selectWishTone,
            onGenerateAiChecklist = { viewModel.generateAiChecklist(detailEntity) },
            onAddAiChecklistItems = { items -> viewModel.addAiChecklistItems(detailEntity.id, items) },
            onGenerateAiWish = { viewModel.generateAiWish(detailEntity) },
            onTogglePin = { viewModel.togglePinned(detailEntity) },
            onSetArchived = { archived -> viewModel.setArchived(detailEntity, archived) },
            onConvertToCountUp = { viewModel.convertToCountUp(detailEntity) },
            onSetRemindersEnabled = { enabled -> viewModel.setRemindersEnabled(detailEntity, enabled) },
            onEditClick = { viewModel.openEditEditor(detailEntity) },
            onShareCardClick = { viewModel.openShareCard(detailEntity.id) },
            onInviteClick = { viewModel.openInviteSheet(detailEntity.id) },
            onMessage = viewModel::emitMessage,
            onDismiss = viewModel::dismissDetail
        )
    }

    // Add / Edit Countdown Sheet
    state.editorDraft?.let { draft ->
        EditorSheet(
            draft = draft,
            onUpdate = viewModel::updateEditorDraft,
            onApplyPreset = viewModel::applyQuickPreset,
            onPhotoPicked = viewModel::importPhotoFromUri,
            onSave = viewModel::saveEditorDraft,
            onDelete = viewModel::deleteCountdown,
            onDismiss = viewModel::dismissEditor
        )
    }

    // Share / Download Story Card Sheet
    state.shareCountdown?.let { shareEntity ->
        ShareCardSheet(
            entity = shareEntity,
            displayUnit = state.displayUnits[shareEntity.id] ?: DisplayUnit.DAYS,
            onMessage = viewModel::emitMessage,
            onDismiss = viewModel::dismissShareCard
        )
    }

    // Invite Friends to Sync Sheet
    state.inviteCountdown?.let { inviteEntity ->
        InviteSyncSheet(
            entity = inviteEntity,
            onAddFriend = { name -> viewModel.addSimulatedFriend(inviteEntity, name) },
            onMessage = viewModel::emitMessage,
            onDismiss = viewModel::dismissInviteSheet
        )
    }
}
