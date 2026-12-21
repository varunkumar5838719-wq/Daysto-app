package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.credentials.CredentialManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiChecklistState
import com.example.ai.AiWishState
import com.example.ai.DaysToAiRepository
import com.example.ai.WishTone
import com.example.cloud.CloudSyncRepository
import com.example.cloud.signOutGoogle
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import com.example.data.AccentPreset
import com.example.data.AppThemeMode
import com.example.data.AuthMethod
import com.example.data.AuthResult
import com.example.data.AutoArchiveOption
import com.example.data.ChecklistItemEntity
import com.example.data.CountdownCategory
import com.example.data.CountdownEntity
import com.example.data.CountdownRepository
import com.example.data.DateUtils
import com.example.data.DaysToDatabase
import com.example.data.DisplayUnit
import com.example.data.FilterTab
import com.example.data.JournalEntryEntity
import com.example.data.PinVerifyResult
import com.example.data.ProfileEntity
import com.example.data.ProfileRepository
import com.example.data.QuickPreset
import com.example.data.SecurityPreferences
import com.example.data.SortOrder
import com.example.data.WidgetSize
import com.example.data.WidgetThemeStyle
import com.example.export.BackupAndCalendarHelper
import com.example.widget.DaysToWidgetUpdater
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab {
    DASHBOARD,
    PREVIEW,
    PROFILE
}

enum class OnboardingStage {
    LOGIN,
    TUTORIAL,
    HOME
}

data class EditorDraft(
    val id: Long = 0L,
    val title: String = "",
    val targetEpochDay: Long = DateUtils.todayEpochDay() + 14L,
    val includeTime: Boolean = false,
    val targetHour: Int = 18,
    val targetMinute: Int = 0,
    val category: CountdownCategory = CountdownCategory.GENERAL,
    val emoji: String = "✨",
    val repeatYearly: Boolean = false,
    val isCountUp: Boolean = false,
    val themeStyle: WidgetThemeStyle = WidgetThemeStyle.MINIMAL_WHITE_GLASS,
    val photoPath: String? = null,
    val overlayAlpha: Float = 0.42f,
    val startEpochDay: Long = DateUtils.todayEpochDay(),
    val shareCode: String = "",
    val sharedFriendNames: String = "",
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val remindersEnabled: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val pendingStarterChecklist: List<String> = emptyList()
) {
    fun toEntity(): CountdownEntity = CountdownEntity(
        id = id,
        title = title.trim().ifEmpty { "Untitled Event" },
        targetEpochDay = targetEpochDay,
        targetHour = if (includeTime) targetHour else null,
        targetMinute = if (includeTime) targetMinute else null,
        category = category.name,
        emoji = emoji,
        repeatYearly = if (isCountUp) false else repeatYearly,
        isCountUp = isCountUp,
        themeStyle = themeStyle.name,
        photoPath = photoPath,
        overlayAlpha = overlayAlpha,
        startEpochDay = startEpochDay,
        shareCode = shareCode,
        sharedFriendNames = sharedFriendNames,
        isPinned = isPinned,
        isArchived = isArchived,
        remindersEnabled = if (isCountUp) false else remindersEnabled,
        createdAtMillis = createdAtMillis
    )

    companion object {
        fun fromEntity(entity: CountdownEntity): EditorDraft = EditorDraft(
            id = entity.id,
            title = entity.title,
            targetEpochDay = entity.targetEpochDay,
            includeTime = entity.targetHour != null && entity.targetMinute != null,
            targetHour = entity.targetHour ?: 18,
            targetMinute = entity.targetMinute ?: 0,
            category = entity.parsedCategory,
            emoji = entity.emoji,
            repeatYearly = entity.repeatYearly,
            isCountUp = entity.isCountUp,
            themeStyle = entity.parsedTheme,
            photoPath = entity.photoPath,
            overlayAlpha = entity.overlayAlpha,
            startEpochDay = entity.startEpochDay,
            shareCode = entity.shareCode,
            sharedFriendNames = entity.sharedFriendNames,
            isPinned = entity.isPinned,
            isArchived = entity.isArchived,
            remindersEnabled = entity.remindersEnabled,
            createdAtMillis = entity.createdAtMillis
        )
    }
}

data class DaysToUiState(
    val allCountdowns: List<CountdownEntity> = emptyList(),
    val activeCountdowns: List<CountdownEntity> = emptyList(),
    val archivedCount: Int = 0,
    val filteredCountdowns: List<CountdownEntity> = emptyList(),
    val pinnedHero: CountdownEntity? = null,
    val checklistsByCountdown: Map<Long, List<ChecklistItemEntity>> = emptyMap(),
    val journalByCountdown: Map<Long, List<JournalEntryEntity>> = emptyMap(),
    val activeProfile: ProfileEntity? = null,
    val appLockEnabled: Boolean = false,
    val isAppLocked: Boolean = false,
    val hasDeviceCredential: Boolean = false,
    val lockOutSecondsRemaining: Int = 0,
    val autoArchiveOption: AutoArchiveOption = AutoArchiveOption.OFF,
    val aiChecklistState: AiChecklistState = AiChecklistState.Idle,
    val aiWishState: AiWishState = AiWishState.Idle,
    val selectedWishTone: WishTone = WishTone.HEARTFELT,
    val selectedTab: FilterTab = FilterTab.ALL,
    val searchQuery: String = "",
    val sortOrder: SortOrder = SortOrder.SOONEST,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val accentPreset: AccentPreset = AccentPreset.CHARCOAL,
    val activeScreen: AppTab = AppTab.DASHBOARD,
    val isCompactGrid: Boolean = false,
    val displayUnits: Map<Long, DisplayUnit> = emptyMap(),
    val previewCountdownId: Long? = null,
    val previewWidgetSize: WidgetSize = WidgetSize.MEDIUM,
    val previewWallpaperIndex: Int = 0,
    val isLoading: Boolean = true,
    val editorDraft: EditorDraft? = null,
    val detailCountdownId: Long? = null,
    val shareCountdownId: Long? = null,
    val inviteCountdownId: Long? = null,
    val showAuthSheet: Boolean = false,
    val authStartsOnSignUp: Boolean = false,
    val authBusy: Boolean = false,
    val authError: String? = null,
    val onboardingStage: OnboardingStage = OnboardingStage.LOGIN,
    val cloudUserUid: String? = null,
    val cloudUserEmail: String? = null,
    val cloudUserName: String? = null,
    val isCloudSyncing: Boolean = false,
    val lastCloudSyncLabel: String? = null,
    val isDeletingAllData: Boolean = false
) {
    val previewCountdown: CountdownEntity?
        get() = activeCountdowns.firstOrNull { it.id == previewCountdownId }
            ?: activeCountdowns.firstOrNull()
            ?: allCountdowns.firstOrNull()

    val detailCountdown: CountdownEntity?
        get() = allCountdowns.firstOrNull { it.id == detailCountdownId }

    val shareCountdown: CountdownEntity?
        get() = allCountdowns.firstOrNull { it.id == shareCountdownId }

    val inviteCountdown: CountdownEntity?
        get() = allCountdowns.firstOrNull { it.id == inviteCountdownId }
}

private data class LocalUiPrefs(
    val selectedTab: FilterTab = FilterTab.ALL,
    val searchQuery: String = "",
    val sortOrder: SortOrder = SortOrder.SOONEST,
    val activeScreen: AppTab = AppTab.DASHBOARD,
    val isCompactGrid: Boolean = false,
    val displayUnits: Map<Long, DisplayUnit> = emptyMap(),
    val previewCountdownId: Long? = null,
    val previewWidgetSize: WidgetSize = WidgetSize.MEDIUM,
    val previewWallpaperIndex: Int = 0,
    val editorDraft: EditorDraft? = null,
    val detailCountdownId: Long? = null,
    val shareCountdownId: Long? = null,
    val inviteCountdownId: Long? = null,
    val showAuthSheet: Boolean = false,
    val authStartsOnSignUp: Boolean = false,
    val authBusy: Boolean = false,
    val authError: String? = null,
    val onboardingStage: OnboardingStage = OnboardingStage.LOGIN,
    val isAppLocked: Boolean = false,
    val aiChecklistState: AiChecklistState = AiChecklistState.Idle,
    val aiWishState: AiWishState = AiWishState.Idle,
    val selectedWishTone: WishTone = WishTone.HEARTFELT,
    val isCloudSyncing: Boolean = false,
    val lastCloudSyncLabel: String? = null,
    val isDeletingAllData: Boolean = false
)

class DaysToViewModel(application: Application) : AndroidViewModel(application) {
    private val db = DaysToDatabase.getInstance(application)
    private val repository = CountdownRepository(
        db.countdownDao(),
        db.checklistDao(),
        db.journalDao(),
        application
    )
    private val profileRepository = ProfileRepository(db.profileDao(), application)
    private val securityPrefs = SecurityPreferences(application)
    private val aiRepository = DaysToAiRepository()
    private val cloudRepository = CloudSyncRepository(application)
    private val firebaseAuth = Firebase.auth
    private val cloudUserFlow = MutableStateFlow<FirebaseUser?>(firebaseAuth.currentUser)
    private val authStateListener = FirebaseAuth.AuthStateListener { auth ->
        cloudUserFlow.value = auth.currentUser
    }
    private var wentToBackground = false
    private var pendingDeepLinkCountdownId: Long? = null
    private var pendingShortcutAction: String? = null

    private val localPrefs = MutableStateFlow(
        LocalUiPrefs(
            onboardingStage = when {
                !profileRepository.hasActiveSession() -> OnboardingStage.LOGIN
                !profileRepository.hasCompletedTutorial() -> OnboardingStage.TUTORIAL
                else -> OnboardingStage.HOME
            },
            isAppLocked = securityPrefs.isAppLockEnabled()
        )
    )
    private val seeded = MutableStateFlow(false)

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    private val themePrefsFlow = combine(
        profileRepository.themeMode,
        profileRepository.accentPreset
    ) { mode, accent -> mode to accent }

    private val securityPrefsFlow = combine(
        securityPrefs.appLockEnabled,
        securityPrefs.autoArchiveOption
    ) { locked, archive -> locked to archive }

    private val dataBundleFlow = combine(
        repository.countdowns,
        repository.allChecklistItems,
        repository.allJournalEntries
    ) { countdowns, checklists, journal -> Triple(countdowns, checklists, journal) }

    private val metaBundleFlow = combine(
        localPrefs,
        seeded,
        cloudUserFlow
    ) { p, s, user -> Triple(p, s, user) }

    val uiState: StateFlow<DaysToUiState> = combine(
        dataBundleFlow,
        profileRepository.activeProfile,
        themePrefsFlow,
        securityPrefsFlow,
        metaBundleFlow
    ) { dataBundle, profile, themePair, securityPair, metaBundle ->
        val (countdowns, checklists, journalEntries) = dataBundle
        val (themeMode, accentPreset) = themePair
        val (lockEnabled, autoArchive) = securityPair
        val (prefs, isSeeded, cloudUser) = metaBundle
        val today = DateUtils.todayEpochDay()

        val activeOnly = countdowns.filter { !it.isArchived }
        val archivedOnly = countdowns.filter { it.isArchived }

        val tabFiltered = when (prefs.selectedTab) {
            FilterTab.ALL -> activeOnly
            FilterTab.UPCOMING -> activeOnly.filter {
                !it.isCountUp && DateUtils.daysDifference(it, today) in 0..30
            }
            FilterTab.BIRTHDAYS -> activeOnly.filter { it.parsedCategory == CountdownCategory.BIRTHDAYS }
            FilterTab.TRIPS -> activeOnly.filter { it.parsedCategory == CountdownCategory.TRIPS }
            FilterTab.EXAMS -> activeOnly.filter { it.parsedCategory == CountdownCategory.EXAMS }
            FilterTab.ARCHIVE -> archivedOnly
        }

        val query = prefs.searchQuery.trim()
        val searched = if (query.isEmpty()) {
            tabFiltered
        } else {
            tabFiltered.filter { entity ->
                entity.title.contains(query, ignoreCase = true) ||
                    entity.parsedCategory.label.contains(query, ignoreCase = true) ||
                    entity.emoji.contains(query)
            }
        }

        val sortedFiltered = when (prefs.sortOrder) {
            SortOrder.SOONEST -> searched.sortedWith(
                compareBy<CountdownEntity> { it.isCountUp }
                    .thenBy { DateUtils.daysDifference(it, today) }
            )
            SortOrder.NEWEST -> searched.sortedByDescending { it.createdAtMillis }
            SortOrder.NAME -> searched.sortedBy { it.title.lowercase() }
            SortOrder.CATEGORY -> searched.sortedWith(
                compareBy<CountdownEntity> { it.parsedCategory.label }
                    .thenBy { DateUtils.daysDifference(it, today) }
            )
        }

        val pinnedHero = if (prefs.selectedTab == FilterTab.ALL && query.isEmpty()) {
            sortedFiltered.firstOrNull { it.isPinned }
        } else {
            null
        }
        val finalOrdered = if (pinnedHero != null) {
            listOf(pinnedHero) + sortedFiltered.filter { it.id != pinnedHero.id }
        } else {
            sortedFiltered
        }

        val groupedChecklist = checklists.groupBy { it.countdownId }
        val groupedJournal = journalEntries.groupBy { it.countdownId }

        DaysToUiState(
            allCountdowns = countdowns,
            activeCountdowns = activeOnly,
            archivedCount = archivedOnly.size,
            filteredCountdowns = finalOrdered,
            pinnedHero = pinnedHero,
            checklistsByCountdown = groupedChecklist,
            journalByCountdown = groupedJournal,
            activeProfile = profile,
            appLockEnabled = lockEnabled,
            isAppLocked = lockEnabled && prefs.isAppLocked,
            hasDeviceCredential = securityPrefs.hasDeviceScreenLock(),
            lockOutSecondsRemaining = securityPrefs.lockoutSecondsRemaining(),
            autoArchiveOption = autoArchive,
            aiChecklistState = prefs.aiChecklistState,
            aiWishState = prefs.aiWishState,
            selectedWishTone = prefs.selectedWishTone,
            selectedTab = prefs.selectedTab,
            searchQuery = prefs.searchQuery,
            sortOrder = prefs.sortOrder,
            themeMode = themeMode,
            accentPreset = accentPreset,
            activeScreen = prefs.activeScreen,
            isCompactGrid = prefs.isCompactGrid,
            displayUnits = prefs.displayUnits,
            previewCountdownId = prefs.previewCountdownId ?: activeOnly.firstOrNull()?.id ?: countdowns.firstOrNull()?.id,
            previewWidgetSize = prefs.previewWidgetSize,
            previewWallpaperIndex = prefs.previewWallpaperIndex,
            isLoading = !isSeeded,
            editorDraft = prefs.editorDraft,
            detailCountdownId = prefs.detailCountdownId,
            shareCountdownId = prefs.shareCountdownId,
            inviteCountdownId = prefs.inviteCountdownId,
            showAuthSheet = prefs.showAuthSheet,
            authStartsOnSignUp = prefs.authStartsOnSignUp,
            authBusy = prefs.authBusy,
            authError = prefs.authError,
            onboardingStage = prefs.onboardingStage,
            cloudUserUid = cloudUser?.uid,
            cloudUserEmail = cloudUser?.email,
            cloudUserName = cloudUser?.displayName,
            isCloudSyncing = prefs.isCloudSyncing,
            lastCloudSyncLabel = prefs.lastCloudSyncLabel,
            isDeletingAllData = prefs.isDeletingAllData
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DaysToUiState()
    )

    init {
        firebaseAuth.addAuthStateListener(authStateListener)
        viewModelScope.launch {
            repository.ensureSeeded()
            val cleaned = repository.autoArchiveExpired(securityPrefs.getAutoArchiveDays())
            seeded.value = true
            consumePendingDeepLinks()
            if (cleaned > 0) {
                _events.emit("Auto-archived $cleaned past countdown${if (cleaned == 1) "" else "s"}")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        firebaseAuth.removeAuthStateListener(authStateListener)
    }

    fun selectFilterTab(tab: FilterTab) {
        localPrefs.update { it.copy(selectedTab = tab) }
    }

    fun setSearchQuery(query: String) {
        localPrefs.update { it.copy(searchQuery = query) }
    }

    fun setSortOrder(order: SortOrder) {
        localPrefs.update { it.copy(sortOrder = order) }
    }

    fun selectScreen(screen: AppTab) {
        localPrefs.update { it.copy(activeScreen = screen) }
    }

    fun toggleGridLayout() {
        localPrefs.update { it.copy(isCompactGrid = !it.isCompactGrid) }
    }

    fun togglePinned(entity: CountdownEntity) {
        val nextPinned = !entity.isPinned
        viewModelScope.launch {
            repository.setPinned(entity.id, nextPinned)
            _events.emit(if (nextPinned) "${entity.title} pinned as spotlight" else "Unpinned from spotlight")
        }
    }

    fun setArchived(entity: CountdownEntity, archived: Boolean) {
        viewModelScope.launch {
            repository.setArchived(entity.id, archived)
            if (archived) {
                localPrefs.update { prefs ->
                    prefs.copy(detailCountdownId = if (prefs.detailCountdownId == entity.id) null else prefs.detailCountdownId)
                }
            }
            _events.emit(if (archived) "Moved ${entity.title} to Archive" else "Restored ${entity.title}")
        }
    }

    fun convertToCountUp(entity: CountdownEntity) {
        viewModelScope.launch {
            repository.convertToCountUp(entity)
            _events.emit("${entity.title} flipped to Count Up memory")
        }
    }

    fun setRemindersEnabled(entity: CountdownEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.setRemindersEnabled(entity.id, enabled)
            _events.emit(
                if (enabled) "Milestone reminders enabled (30d, 7d, 1d, day-of)"
                else "Milestone reminders turned off"
            )
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        profileRepository.setThemeMode(mode)
    }

    fun setAccentPreset(accent: AccentPreset) {
        profileRepository.setAccentPreset(accent)
    }

    suspend fun buildBackupShareIntent(context: Context): Intent? {
        val state = uiState.value
        return BackupAndCalendarHelper.createBackupShareIntent(
            context = context,
            countdowns = state.allCountdowns,
            checklists = state.checklistsByCountdown
        )
    }

    fun importBackupFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val parsed = BackupAndCalendarHelper.parseBackupFromUri(context, uri)
            if (parsed == null || parsed.countdowns.isEmpty()) {
                _events.emit("Could not read DaysTo backup JSON")
                return@launch
            }
            val added = repository.importBackup(parsed)
            _events.emit("Imported $added countdown${if (added == 1) "" else "s"} from backup")
        }
    }

    fun pinWidgetToHomeScreen(context: Context, size: WidgetSize, countdownId: Long) {
        val supported = DaysToWidgetUpdater.requestPinWidget(context, size, countdownId)
        if (supported) {
            _events.tryEmit("Confirm the ${size.spec} widget in your launcher prompt")
        } else {
            _events.tryEmit("Long-press your home screen → Widgets → DaysTo (${size.spec})")
        }
    }

    fun cycleDisplayUnit(countdownId: Long) {
        localPrefs.update { prefs ->
            val current = prefs.displayUnits[countdownId] ?: DisplayUnit.DAYS
            prefs.copy(displayUnits = prefs.displayUnits + (countdownId to current.next()))
        }
    }

    fun selectPreviewCountdown(id: Long) {
        localPrefs.update { it.copy(previewCountdownId = id, activeScreen = AppTab.PREVIEW) }
    }

    fun selectPreviewWidgetSize(size: WidgetSize) {
        localPrefs.update { it.copy(previewWidgetSize = size) }
    }

    fun cyclePreviewWallpaper() {
        localPrefs.update { it.copy(previewWallpaperIndex = (it.previewWallpaperIndex + 1) % 3) }
    }

    fun openNewEditor() {
        val defaultCategory = when (localPrefs.value.selectedTab) {
            FilterTab.BIRTHDAYS -> CountdownCategory.BIRTHDAYS
            FilterTab.TRIPS -> CountdownCategory.TRIPS
            FilterTab.EXAMS -> CountdownCategory.EXAMS
            else -> CountdownCategory.GENERAL
        }
        val preferredTheme = uiState.value.activeProfile?.parsedDefaultTheme
            ?: WidgetThemeStyle.MINIMAL_WHITE_GLASS
        localPrefs.update {
            it.copy(
                editorDraft = EditorDraft(
                    category = defaultCategory,
                    emoji = defaultCategory.defaultEmoji,
                    themeStyle = preferredTheme
                )
            )
        }
    }

    fun openEditEditor(entity: CountdownEntity) {
        localPrefs.update {
            it.copy(
                detailCountdownId = null,
                editorDraft = EditorDraft.fromEntity(entity)
            )
        }
    }

    fun updateEditorDraft(transform: (EditorDraft) -> EditorDraft) {
        localPrefs.update { prefs ->
            prefs.copy(editorDraft = prefs.editorDraft?.let(transform))
        }
    }

    fun applyQuickPreset(preset: QuickPreset) {
        val today = DateUtils.todayEpochDay()
        updateEditorDraft { current ->
            current.copy(
                title = preset.title,
                emoji = preset.emoji,
                category = preset.category,
                themeStyle = preset.themeStyle,
                targetEpochDay = today + preset.daysOffset,
                isCountUp = preset.isCountUp,
                repeatYearly = preset.repeatYearly,
                includeTime = preset.hour != null && preset.minute != null,
                targetHour = preset.hour ?: current.targetHour,
                targetMinute = preset.minute ?: current.targetMinute,
                photoPath = null,
                pendingStarterChecklist = preset.starterChecklist
            )
        }
        _events.tryEmit("${preset.label} preset applied — tap Save to add")
    }

    fun dismissEditor() {
        localPrefs.update { it.copy(editorDraft = null) }
    }

    fun saveEditorDraft() {
        val draft = localPrefs.value.editorDraft ?: return
        if (draft.title.isBlank()) {
            _events.tryEmit("Please enter an event name")
            return
        }
        viewModelScope.launch {
            val savedId = repository.save(draft.toEntity(), draft.pendingStarterChecklist)
            localPrefs.update {
                it.copy(
                    editorDraft = null,
                    previewCountdownId = savedId
                )
            }
            _events.emit(if (draft.id == 0L) "Countdown created" else "Changes saved")
        }
    }

    fun deleteCountdown(id: Long) {
        viewModelScope.launch {
            repository.delete(id)
            localPrefs.update { prefs ->
                prefs.copy(
                    editorDraft = null,
                    detailCountdownId = if (prefs.detailCountdownId == id) null else prefs.detailCountdownId,
                    shareCountdownId = if (prefs.shareCountdownId == id) null else prefs.shareCountdownId,
                    inviteCountdownId = if (prefs.inviteCountdownId == id) null else prefs.inviteCountdownId
                )
            }
            _events.emit("Countdown deleted")
        }
    }

    fun importPhotoFromUri(uri: Uri) {
        viewModelScope.launch {
            val path = repository.copyPickedPhotoToAppStorage(uri)
            if (path != null) {
                updateEditorDraft { it.copy(photoPath = path) }
            } else {
                _events.emit("Could not load selected photo")
            }
        }
    }

    fun openDetail(id: Long) {
        localPrefs.update {
            it.copy(
                detailCountdownId = id,
                aiChecklistState = AiChecklistState.Idle,
                aiWishState = AiWishState.Idle
            )
        }
    }

    fun dismissDetail() {
        localPrefs.update {
            it.copy(
                detailCountdownId = null,
                aiChecklistState = AiChecklistState.Idle,
                aiWishState = AiWishState.Idle
            )
        }
    }

    fun addChecklistItem(countdownId: Long, text: String) {
        viewModelScope.launch {
            repository.addChecklistItem(countdownId, text)
        }
    }

    fun toggleChecklistItem(id: Long, isDone: Boolean) {
        viewModelScope.launch {
            repository.toggleChecklistItem(id, isDone)
        }
    }

    fun deleteChecklistItem(id: Long) {
        viewModelScope.launch {
            repository.deleteChecklistItem(id)
        }
    }

    // Milestone Journal & Photos
    fun addJournalEntry(countdownId: Long, note: String, photoUri: Uri?) {
        viewModelScope.launch {
            val saved = repository.addJournalEntry(countdownId, note, photoUri)
            if (saved) {
                _events.emit("Moment saved to journal")
            } else {
                _events.emit("Write a note or attach a photo first")
            }
        }
    }

    fun deleteJournalEntry(id: Long) {
        viewModelScope.launch {
            repository.deleteJournalEntry(id)
            _events.emit("Journal entry deleted")
        }
    }

    // Firebase AI Logic: Smart Checklist & Wish Generator
    fun selectWishTone(tone: WishTone) {
        localPrefs.update { it.copy(selectedWishTone = tone) }
    }

    fun generateAiChecklist(entity: CountdownEntity) {
        val existing = uiState.value.checklistsByCountdown[entity.id].orEmpty().map { it.text }
        localPrefs.update { it.copy(aiChecklistState = AiChecklistState.Loading) }
        viewModelScope.launch {
            val result = aiRepository.generateChecklist(entity, existing)
            localPrefs.update { it.copy(aiChecklistState = result) }
        }
    }

    fun addAiChecklistItems(countdownId: Long, items: List<String>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            items.forEach { task ->
                repository.addChecklistItem(countdownId, task)
            }
            localPrefs.update { it.copy(aiChecklistState = AiChecklistState.Idle) }
            _events.emit("Added ${items.size} AI task${if (items.size == 1) "" else "s"} to Prep Checklist")
        }
    }

    fun generateAiWish(entity: CountdownEntity) {
        val tone = localPrefs.value.selectedWishTone
        localPrefs.update { it.copy(aiWishState = AiWishState.Loading) }
        viewModelScope.launch {
            val result = aiRepository.generateWishStream(entity, tone) { partial ->
                localPrefs.update { it.copy(aiWishState = AiWishState.Streaming(partial)) }
            }
            localPrefs.update { it.copy(aiWishState = result) }
        }
    }

    // App Security Lock & Auto-Clean
    fun verifyAppLockPin(pin: String): PinVerifyResult {
        val result = securityPrefs.verifyPin(pin)
        if (result is PinVerifyResult.Success) {
            localPrefs.update { it.copy(isAppLocked = false) }
        }
        return result
    }

    fun verifyExistingPinForSettings(pin: String): PinVerifyResult =
        securityPrefs.verifyPin(pin)

    fun unlockWithDeviceCredential() {
        localPrefs.update { it.copy(isAppLocked = false) }
    }

    fun enableAppLock(pin: String) {
        if (securityPrefs.enableWithPin(pin)) {
            localPrefs.update { it.copy(isAppLocked = false) }
            _events.tryEmit("App Security Lock enabled")
        }
    }

    fun disableAppLock() {
        securityPrefs.disableLock()
        localPrefs.update { it.copy(isAppLocked = false) }
        _events.tryEmit("App Security Lock turned off")
    }

    fun setAutoArchiveOption(option: AutoArchiveOption) {
        securityPrefs.setAutoArchiveOption(option)
        viewModelScope.launch {
            if (option == AutoArchiveOption.OFF) {
                _events.emit("Auto-archive turned off")
            } else {
                val moved = repository.autoArchiveExpired(option.days)
                _events.emit(
                    if (moved > 0) "Auto-archived $moved past event${if (moved == 1) "" else "s"}"
                    else "Past events will archive after ${option.label}"
                )
            }
        }
    }

    fun onAppBackgrounded() {
        wentToBackground = true
    }

    fun onAppResumed() {
        if (wentToBackground) {
            wentToBackground = false
            if (securityPrefs.isAppLockEnabled()) {
                localPrefs.update { it.copy(isAppLocked = true) }
            }
        }
    }

    fun openShareCard(id: Long) {
        localPrefs.update { it.copy(shareCountdownId = id) }
    }

    fun dismissShareCard() {
        localPrefs.update { it.copy(shareCountdownId = null) }
    }

    fun openInviteSheet(id: Long) {
        localPrefs.update { it.copy(inviteCountdownId = id) }
    }

    fun dismissInviteSheet() {
        localPrefs.update { it.copy(inviteCountdownId = null) }
    }

    fun addSimulatedFriend(entity: CountdownEntity, name: String) {
        viewModelScope.launch {
            repository.addSimulatedFriend(entity, name)
            _events.emit("$name joined the countdown preview")
        }
    }

    // Profile & Auth Actions
    fun openAuthSheet(startOnSignUp: Boolean = false) {
        localPrefs.update {
            it.copy(showAuthSheet = true, authStartsOnSignUp = startOnSignUp, authError = null)
        }
    }

    fun dismissAuthSheet() {
        localPrefs.update { it.copy(showAuthSheet = false, authError = null, authBusy = false) }
    }

    fun clearAuthError() {
        localPrefs.update { it.copy(authError = null) }
    }

    fun registerAccount(
        fullName: String,
        handle: String,
        identifier: String,
        authMethod: AuthMethod,
        password: String,
        pickedPhotoUri: Uri?
    ) {
        viewModelScope.launch {
            localPrefs.update { it.copy(authBusy = true, authError = null) }
            val photoPath = pickedPhotoUri?.let { repositoryCopyProfilePhoto(it) }
            when (val result = profileRepository.register(
                fullName = fullName,
                identifier = identifier,
                authMethod = authMethod,
                password = password,
                handle = handle,
                photoPath = photoPath
            )) {
                is AuthResult.Success -> {
                    val nextStage = if (localPrefs.value.onboardingStage == OnboardingStage.LOGIN &&
                        !profileRepository.hasCompletedTutorial()
                    ) {
                        OnboardingStage.TUTORIAL
                    } else {
                        OnboardingStage.HOME
                    }
                    localPrefs.update {
                        it.copy(
                            showAuthSheet = false,
                            authBusy = false,
                            authError = null,
                            onboardingStage = nextStage
                        )
                    }
                    _events.emit("Welcome to DaysTo, ${result.profile.fullName}!")
                }
                is AuthResult.Error -> {
                    localPrefs.update { it.copy(authBusy = false, authError = result.message) }
                }
            }
        }
    }

    fun loginAccount(
        identifier: String,
        authMethod: AuthMethod,
        password: String
    ) {
        viewModelScope.launch {
            localPrefs.update { it.copy(authBusy = true, authError = null) }
            when (val result = profileRepository.login(identifier, authMethod, password)) {
                is AuthResult.Success -> {
                    val nextStage = if (localPrefs.value.onboardingStage == OnboardingStage.LOGIN &&
                        !profileRepository.hasCompletedTutorial()
                    ) {
                        OnboardingStage.TUTORIAL
                    } else {
                        OnboardingStage.HOME
                    }
                    localPrefs.update {
                        it.copy(
                            showAuthSheet = false,
                            authBusy = false,
                            authError = null,
                            onboardingStage = nextStage
                        )
                    }
                    _events.emit("Welcome back, ${result.profile.fullName}")
                }
                is AuthResult.Error -> {
                    localPrefs.update { it.copy(authBusy = false, authError = result.message) }
                }
            }
        }
    }

    fun continueAsGuestFromLogin() {
        val nextStage = if (!profileRepository.hasCompletedTutorial()) {
            OnboardingStage.TUTORIAL
        } else {
            OnboardingStage.HOME
        }
        localPrefs.update { it.copy(authError = null, onboardingStage = nextStage) }
    }

    fun completeTutorial() {
        profileRepository.setTutorialCompleted(true)
        localPrefs.update { it.copy(onboardingStage = OnboardingStage.HOME) }
    }

    fun replayTutorial() {
        localPrefs.update { it.copy(onboardingStage = OnboardingStage.TUTORIAL) }
    }

    fun signOut() {
        profileRepository.signOut()
        localPrefs.update {
            it.copy(
                activeScreen = AppTab.DASHBOARD,
                onboardingStage = OnboardingStage.LOGIN
            )
        }
        _events.tryEmit("Signed out")
    }

    fun updateProfile(profile: ProfileEntity) {
        viewModelScope.launch {
            profileRepository.updateProfile(profile)
            _events.emit("Profile updated")
        }
    }

    fun updateProfilePhoto(uri: Uri) {
        val current = uiState.value.activeProfile ?: return
        viewModelScope.launch {
            val savedPath = repositoryCopyProfilePhoto(uri)
            if (savedPath != null) {
                profileRepository.updateProfile(current.copy(photoPath = savedPath))
                _events.emit("Profile photo updated")
            } else {
                _events.emit("Could not update profile photo")
            }
        }
    }

    fun clearProfilePhoto() {
        val current = uiState.value.activeProfile ?: return
        viewModelScope.launch {
            profileRepository.updateProfile(current.copy(photoPath = null))
            _events.emit("Profile photo removed")
        }
    }

    fun addBirthdayCountdownFromProfile(profile: ProfileEntity) {
        val birthday = profile.birthdayEpochDay ?: return
        val firstName = profile.fullName.trim().split(" ").firstOrNull().orEmpty().ifEmpty { "My" }
        val title = if (firstName == "My") "My Birthday" else "$firstName's Birthday"
        viewModelScope.launch {
            val savedId = repository.save(
                CountdownEntity(
                    title = title,
                    targetEpochDay = birthday,
                    category = CountdownCategory.BIRTHDAYS.name,
                    emoji = "🎂",
                    repeatYearly = true,
                    themeStyle = profile.parsedDefaultTheme.name,
                    startEpochDay = DateUtils.todayEpochDay()
                ),
                starterChecklist = listOf("Plan celebration", "Pick birthday outfit")
            )
            localPrefs.update { it.copy(previewCountdownId = savedId, activeScreen = AppTab.DASHBOARD) }
            _events.emit("Added $title countdown")
        }
    }

    private suspend fun repositoryCopyProfilePhoto(uri: Uri): String? =
        profileRepository.copyProfilePhotoToAppStorage(uri)

    fun emitMessage(message: String) {
        _events.tryEmit(message)
    }

    // Deep-Linking & App Shortcuts
    fun handleLaunchIntent(intent: Intent?) {
        if (intent == null) return
        val widgetCountdownId = intent.getLongExtra(DaysToWidgetUpdater.EXTRA_COUNTDOWN_ID, -1L)
        if (widgetCountdownId > 0L) {
            intent.removeExtra(DaysToWidgetUpdater.EXTRA_COUNTDOWN_ID)
            pendingDeepLinkCountdownId = widgetCountdownId
            if (seeded.value) consumePendingDeepLinks()
            return
        }
        when (intent.action) {
            ACTION_NEW_COUNTDOWN, ACTION_SPOTLIGHT -> {
                pendingShortcutAction = intent.action
                intent.action = Intent.ACTION_MAIN
                if (seeded.value) consumePendingDeepLinks()
            }
        }
    }

    private fun consumePendingDeepLinks() {
        val targetId = pendingDeepLinkCountdownId
        if (targetId != null && targetId > 0L) {
            pendingDeepLinkCountdownId = null
            if (uiState.value.allCountdowns.any { it.id == targetId }) {
                localPrefs.update {
                    it.copy(
                        onboardingStage = OnboardingStage.HOME,
                        activeScreen = AppTab.DASHBOARD,
                        detailCountdownId = targetId,
                        aiChecklistState = AiChecklistState.Idle,
                        aiWishState = AiWishState.Idle
                    )
                }
            }
            return
        }
        val shortcut = pendingShortcutAction ?: return
        pendingShortcutAction = null
        when (shortcut) {
            ACTION_NEW_COUNTDOWN -> {
                localPrefs.update {
                    it.copy(
                        onboardingStage = OnboardingStage.HOME,
                        activeScreen = AppTab.DASHBOARD
                    )
                }
                openNewEditor()
            }
            ACTION_SPOTLIGHT -> {
                val spotlight = uiState.value.activeCountdowns.firstOrNull { it.isPinned }
                    ?: uiState.value.activeCountdowns.firstOrNull()
                localPrefs.update {
                    it.copy(
                        onboardingStage = OnboardingStage.HOME,
                        activeScreen = AppTab.DASHBOARD,
                        detailCountdownId = spotlight?.id
                    )
                }
            }
        }
    }

    // Real Firebase Cloud Sync (Google Sign-In exclusively)
    fun onGoogleSignInSucceeded(user: FirebaseUser) {
        cloudUserFlow.value = user
        val nextStage = if (localPrefs.value.onboardingStage == OnboardingStage.LOGIN &&
            !profileRepository.hasCompletedTutorial()
        ) {
            OnboardingStage.TUTORIAL
        } else {
            OnboardingStage.HOME
        }
        localPrefs.update {
            it.copy(
                showAuthSheet = false,
                authError = null,
                onboardingStage = nextStage
            )
        }
        _events.tryEmit("Connected to Google Cloud Sync as ${user.email ?: user.displayName ?: "member"}")
        syncWithCloud()
    }

    fun onGoogleSignInError(message: String) {
        _events.tryEmit(message)
    }

    fun syncWithCloud() {
        if (firebaseAuth.currentUser == null) {
            _events.tryEmit("Sign in with Google first to sync to the cloud")
            return
        }
        viewModelScope.launch {
            localPrefs.update { it.copy(isCloudSyncing = true) }
            try {
                // 1. Pull remote countdowns & checklists and merge cleanly
                val pullResult = cloudRepository.pullCloudData()
                if (pullResult.isSuccess) {
                    val (remoteCountdowns, remoteChecklists) = pullResult.getOrThrow()
                    if (remoteCountdowns.isNotEmpty()) {
                        repository.mergeFromCloud(remoteCountdowns, remoteChecklists)
                    }
                }
                // 2. Push current local state up to Firestore
                val current = uiState.value
                val pushResult = cloudRepository.syncAllFromLocal(
                    countdowns = current.allCountdowns,
                    checklistsByCountdown = current.checklistsByCountdown
                )
                current.activeProfile?.let { profile ->
                    cloudRepository.syncProfile(profile)
                }
                if (pushResult.isSuccess) {
                    val count = pushResult.getOrNull() ?: 0
                    localPrefs.update {
                        it.copy(
                            isCloudSyncing = false,
                            lastCloudSyncLabel = "Synced $count event${if (count == 1) "" else "s"} just now"
                        )
                    }
                    _events.emit("Cloud sync complete ($count events)")
                } else {
                    val errMsg = pushResult.exceptionOrNull()?.localizedMessage ?: "Cloud sync failed"
                    localPrefs.update { it.copy(isCloudSyncing = false, lastCloudSyncLabel = "Sync failed") }
                    _events.emit(errMsg)
                }
            } catch (e: Exception) {
                localPrefs.update { it.copy(isCloudSyncing = false, lastCloudSyncLabel = "Sync failed") }
                _events.emit(e.localizedMessage ?: "Cloud sync failed")
            }
        }
    }

    fun signOutGoogleCloud(credentialManager: androidx.credentials.CredentialManager) {
        signOutGoogle(
            credentialManager = credentialManager,
            scope = viewModelScope,
            onSignOutComplete = {
                localPrefs.update { it.copy(lastCloudSyncLabel = null, isCloudSyncing = false) }
                _events.tryEmit("Signed out of Google Cloud Sync")
            }
        )
    }

    fun deleteAccountAndAllData(credentialManager: androidx.credentials.CredentialManager) {
        viewModelScope.launch {
            localPrefs.update { it.copy(isDeletingAllData = true) }
            withContext(NonCancellable) {
                if (firebaseAuth.currentUser != null) {
                    cloudRepository.deleteAllUserData()
                    try {
                        credentialManager.clearCredentialState(androidx.credentials.ClearCredentialStateRequest())
                    } catch (_: Exception) {
                        // Best-effort cleanup
                    }
                    firebaseAuth.signOut()
                }
                repository.wipeAllLocalData()
                profileRepository.wipeAllProfilesAndSession()
                securityPrefs.disableLock()
            }
            localPrefs.update {
                LocalUiPrefs(
                    onboardingStage = OnboardingStage.LOGIN,
                    activeScreen = AppTab.DASHBOARD,
                    isAppLocked = false,
                    isDeletingAllData = false
                )
            }
            _events.emit("Account and all data permanently deleted")
        }
    }

    companion object {
        const val ACTION_NEW_COUNTDOWN = "com.example.ACTION_NEW_COUNTDOWN"
        const val ACTION_SPOTLIGHT = "com.example.ACTION_SPOTLIGHT"
    }
}
