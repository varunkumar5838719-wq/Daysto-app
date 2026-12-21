package com.example.data

import android.content.Context
import android.net.Uri
import com.example.export.ImportedBackup
import com.example.reminders.ReminderScheduler
import com.example.widget.DaysToWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class CountdownRepository(
    private val dao: CountdownDao,
    private val checklistDao: ChecklistDao,
    private val journalDao: JournalDao,
    private val appContext: Context
) {
    val countdowns: Flow<List<CountdownEntity>> = dao.observeAll()
    val allChecklistItems: Flow<List<ChecklistItemEntity>> = checklistDao.observeAll()
    val allJournalEntries: Flow<List<JournalEntryEntity>> = journalDao.observeAll()

    suspend fun ensureSeeded() {
        withContext(Dispatchers.IO) {
            if (dao.count() == 0) {
                val today = DateUtils.todayEpochDay()
                val samples = listOf(
                    CountdownEntity(
                        title = "New Year's Eve",
                        targetEpochDay = today + 10L,
                        targetHour = 23,
                        targetMinute = 59,
                        category = CountdownCategory.GENERAL.name,
                        emoji = "🎆",
                        repeatYearly = true,
                        isCountUp = false,
                        themeStyle = WidgetThemeStyle.RETRO_FLIP_CLOCK.name,
                        startEpochDay = today - 355L,
                        shareCode = "NYE2-2027",
                        sharedFriendNames = "Maya,Leo,Nora",
                        createdAtMillis = System.currentTimeMillis() - 3_000L
                    ),
                    CountdownEntity(
                        title = "Adam's Birthday",
                        targetEpochDay = today + 26L,
                        category = CountdownCategory.BIRTHDAYS.name,
                        emoji = "🎂",
                        repeatYearly = true,
                        isCountUp = false,
                        themeStyle = WidgetThemeStyle.SOFT_PASTEL.name,
                        startEpochDay = today - 339L,
                        shareCode = "ADAM-4821",
                        sharedFriendNames = "Riya,Ben",
                        createdAtMillis = System.currentTimeMillis() - 2_000L
                    ),
                    CountdownEntity(
                        title = "Goa Trip",
                        targetEpochDay = today + 42L,
                        category = CountdownCategory.TRIPS.name,
                        emoji = "✈️",
                        repeatYearly = false,
                        isCountUp = false,
                        themeStyle = WidgetThemeStyle.WARM_SUNSET.name,
                        startEpochDay = today - 78L,
                        shareCode = "GOAA-9104",
                        sharedFriendNames = "Arjun,Zoe,Sam",
                        createdAtMillis = System.currentTimeMillis() - 1_000L
                    )
                )
                val ids = dao.insertAll(samples)
                if (ids.size == 3) {
                    val starterTasks = listOf(
                        ChecklistItemEntity(countdownId = ids[0], text = "Pick rooftop party spot", isDone = true),
                        ChecklistItemEntity(countdownId = ids[0], text = "Buy sparklers & drinks"),
                        ChecklistItemEntity(countdownId = ids[1], text = "Order custom birthday cake"),
                        ChecklistItemEntity(countdownId = ids[1], text = "Pick up gift & wrap it"),
                        ChecklistItemEntity(countdownId = ids[1], text = "Send group invite link", isDone = true),
                        ChecklistItemEntity(countdownId = ids[2], text = "Book return flights", isDone = true),
                        ChecklistItemEntity(countdownId = ids[2], text = "Confirm beach villa check-in"),
                        ChecklistItemEntity(countdownId = ids[2], text = "Pack sunglasses & sunscreen")
                    )
                    checklistDao.insertAll(starterTasks)
                    samples.forEachIndexed { idx, sample ->
                        ReminderScheduler.scheduleForCountdown(appContext, sample.copy(id = ids[idx]))
                    }
                    DaysToWidgetUpdater.refreshAllAsync(appContext)
                }
            }
        }
    }

    suspend fun save(entity: CountdownEntity, starterChecklist: List<String> = emptyList()): Long =
        withContext(Dispatchers.IO) {
            val savedEntity = if (entity.id == 0L) {
                val withCode = if (entity.shareCode.isBlank()) {
                    val prefix = entity.title.uppercase().filter { it in 'A'..'Z' }.take(4).ifEmpty { "DAYS" }
                    val num = ((System.currentTimeMillis() % 8999L) + 1000L)
                    entity.copy(shareCode = "$prefix-$num")
                } else entity
                val newId = dao.insert(withCode)
                withCode.copy(id = newId)
            } else {
                dao.update(entity)
                entity
            }
            if (entity.id == 0L && starterChecklist.isNotEmpty()) {
                checklistDao.insertAll(
                    starterChecklist.map { ChecklistItemEntity(countdownId = savedEntity.id, text = it) }
                )
            }
            if (savedEntity.remindersEnabled && !savedEntity.isArchived && !savedEntity.isCountUp) {
                ReminderScheduler.scheduleForCountdown(appContext, savedEntity)
            } else {
                ReminderScheduler.cancelForCountdown(appContext, savedEntity.id)
            }
            DaysToWidgetUpdater.refreshAllAsync(appContext)
            savedEntity.id
        }

    suspend fun delete(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteById(id)
        ReminderScheduler.cancelForCountdown(appContext, id)
        DaysToWidgetUpdater.refreshAllAsync(appContext)
    }

    suspend fun setPinned(id: Long, pinned: Boolean) = withContext(Dispatchers.IO) {
        dao.setSinglePinned(id, pinned)
        if (pinned) {
            DaysToWidgetUpdater.setSelectedCountdownForWidgets(appContext, id)
        } else {
            DaysToWidgetUpdater.refreshAllAsync(appContext)
        }
    }

    suspend fun setArchived(id: Long, archived: Boolean) = withContext(Dispatchers.IO) {
        dao.setArchived(id, archived)
        val entity = dao.getAllOnce().firstOrNull { it.id == id }
        if (archived || entity == null || !entity.remindersEnabled || entity.isCountUp) {
            ReminderScheduler.cancelForCountdown(appContext, id)
        } else {
            ReminderScheduler.scheduleForCountdown(appContext, entity)
        }
        DaysToWidgetUpdater.refreshAllAsync(appContext)
    }

    suspend fun setRemindersEnabled(id: Long, enabled: Boolean) = withContext(Dispatchers.IO) {
        dao.setRemindersEnabled(id, enabled)
        val entity = dao.getAllOnce().firstOrNull { it.id == id }
        if (enabled && entity != null && !entity.isArchived && !entity.isCountUp) {
            ReminderScheduler.scheduleForCountdown(appContext, entity)
        } else {
            ReminderScheduler.cancelForCountdown(appContext, id)
        }
    }

    suspend fun convertToCountUp(entity: CountdownEntity) = withContext(Dispatchers.IO) {
        val converted = entity.copy(
            isCountUp = true,
            isArchived = false,
            repeatYearly = false,
            remindersEnabled = false
        )
        dao.update(converted)
        ReminderScheduler.cancelForCountdown(appContext, entity.id)
        DaysToWidgetUpdater.refreshAllAsync(appContext)
    }

    suspend fun importBackup(imported: ImportedBackup): Int = withContext(Dispatchers.IO) {
        var added = 0
        imported.countdowns.forEach { (entity, tasks) ->
            val sanitized = entity.copy(
                id = 0L,
                isPinned = false,
                photoPath = null
            )
            save(sanitized, tasks)
            added += 1
        }
        DaysToWidgetUpdater.refreshAllAsync(appContext)
        added
    }

    suspend fun addChecklistItem(countdownId: Long, text: String) = withContext(Dispatchers.IO) {
        if (text.isNotBlank()) {
            checklistDao.insert(ChecklistItemEntity(countdownId = countdownId, text = text.trim()))
        }
    }

    suspend fun toggleChecklistItem(id: Long, isDone: Boolean) = withContext(Dispatchers.IO) {
        checklistDao.setDone(id, isDone)
    }

    suspend fun deleteChecklistItem(id: Long) = withContext(Dispatchers.IO) {
        checklistDao.deleteById(id)
    }

    suspend fun addSimulatedFriend(entity: CountdownEntity, friendName: String) =
        withContext(Dispatchers.IO) {
            val cleaned = friendName.trim().replace(",", "")
            if (cleaned.isEmpty()) return@withContext
            val existing = entity.parsedSharedFriends
            if (existing.none { it.equals(cleaned, ignoreCase = true) }) {
                val updated = (existing + cleaned).joinToString(",")
                dao.update(entity.copy(sharedFriendNames = updated))
            }
        }

    suspend fun addJournalEntry(countdownId: Long, note: String, photoUri: Uri?): Boolean =
        withContext(Dispatchers.IO) {
            val cleaned = note.trim().take(600)
            val savedPhoto = photoUri?.let { copyPhotoToDir(it, "journal_photos", "jrn") }
            if (cleaned.isEmpty() && savedPhoto == null) return@withContext false
            journalDao.insert(
                JournalEntryEntity(
                    countdownId = countdownId,
                    note = cleaned,
                    photoPath = savedPhoto
                )
            )
            true
        }

    suspend fun deleteJournalEntry(id: Long) = withContext(Dispatchers.IO) {
        val photoPath = journalDao.getPhotoPath(id)
        journalDao.deleteById(id)
        if (!photoPath.isNullOrBlank()) {
            try {
                val baseDir = File(appContext.filesDir, "journal_photos").canonicalFile
                val target = File(photoPath).canonicalFile
                if (target.path.startsWith(baseDir.path + File.separator) && target.exists()) {
                    target.delete()
                }
            } catch (_: Exception) {
                // Best-effort cleanup
            }
        }
    }

    suspend fun autoArchiveExpired(daysThreshold: Int): Int = withContext(Dispatchers.IO) {
        if (daysThreshold <= 0) return@withContext 0
        val today = DateUtils.todayEpochDay()
        val candidates = dao.getAllOnce().filter { entity ->
            !entity.isArchived &&
                !entity.isCountUp &&
                !entity.repeatYearly &&
                DateUtils.daysDifference(entity, today) <= -daysThreshold.toLong()
        }
        candidates.forEach { entity ->
            dao.setArchived(entity.id, true)
            ReminderScheduler.cancelForCountdown(appContext, entity.id)
        }
        if (candidates.isNotEmpty()) {
            DaysToWidgetUpdater.refreshAllAsync(appContext)
        }
        candidates.size
    }

    suspend fun mergeFromCloud(
        cloudCountdowns: List<com.example.cloud.CloudCountdown>,
        cloudChecklists: List<com.example.cloud.CloudChecklistItem>
    ): Int = withContext(Dispatchers.IO) {
        val codeToLocalId = mutableMapOf<String, Long>()
        var mergedCount = 0
        cloudCountdowns.forEach { cc ->
            val shareCode = cc.shareCode.trim()
            if (shareCode.isEmpty()) return@forEach
            val existing = dao.findByShareCode(shareCode)
            val entity = CountdownEntity(
                id = existing?.id ?: 0L,
                title = cc.title.ifBlank { "Untitled Event" },
                targetEpochDay = cc.targetEpochDay,
                targetHour = cc.targetHour?.toInt(),
                targetMinute = cc.targetMinute?.toInt(),
                category = cc.category.ifBlank { CountdownCategory.GENERAL.name },
                emoji = cc.emoji.ifBlank { "✨" },
                repeatYearly = cc.repeatYearly,
                isCountUp = cc.countUp,
                themeStyle = cc.themeStyle.ifBlank { WidgetThemeStyle.MINIMAL_WHITE_GLASS.name },
                photoPath = existing?.photoPath,
                overlayAlpha = cc.overlayAlpha.toFloat().coerceIn(0f, 1f),
                startEpochDay = cc.startEpochDay,
                shareCode = shareCode,
                sharedFriendNames = cc.sharedFriendNames,
                isPinned = cc.pinned,
                isArchived = cc.archived,
                remindersEnabled = cc.remindersEnabled,
                createdAtMillis = if (cc.clientCreatedAtMillis > 0L) cc.clientCreatedAtMillis else System.currentTimeMillis()
            )
            val savedId = if (existing == null) {
                dao.insert(entity)
            } else {
                dao.update(entity)
                existing.id
            }
            codeToLocalId[shareCode] = savedId
            val refreshed = entity.copy(id = savedId)
            if (refreshed.remindersEnabled && !refreshed.isArchived && !refreshed.isCountUp) {
                ReminderScheduler.scheduleForCountdown(appContext, refreshed)
            } else {
                ReminderScheduler.cancelForCountdown(appContext, savedId)
            }
            mergedCount += 1
        }
        val grouped = cloudChecklists.groupBy { it.countdownShareCode }
        grouped.forEach { (shareCode, items) ->
            val localId = codeToLocalId[shareCode] ?: dao.findByShareCode(shareCode)?.id ?: return@forEach
            checklistDao.deleteForCountdown(localId)
            checklistDao.insertAll(
                items.map { item ->
                    ChecklistItemEntity(
                        countdownId = localId,
                        text = item.text,
                        isDone = item.done,
                        createdAtMillis = if (item.clientCreatedAtMillis > 0L) item.clientCreatedAtMillis else System.currentTimeMillis()
                    )
                }
            )
        }
        DaysToWidgetUpdater.refreshAllAsync(appContext)
        mergedCount
    }

    suspend fun wipeAllLocalData() = withContext(Dispatchers.IO) {
        val existing = dao.getAllOnce()
        existing.forEach { ReminderScheduler.cancelForCountdown(appContext, it.id) }
        journalDao.deleteAll()
        checklistDao.deleteAll()
        dao.deleteAll()
        listOf("journal_photos", "countdown_photos").forEach { folder ->
            try {
                val dir = File(appContext.filesDir, folder).canonicalFile
                if (dir.exists() && dir.path.startsWith(appContext.filesDir.canonicalPath + File.separator)) {
                    dir.deleteRecursively()
                }
            } catch (_: Exception) {
                // Best-effort cleanup
            }
        }
        DaysToWidgetUpdater.refreshAllAsync(appContext)
    }

    suspend fun copyPickedPhotoToAppStorage(uri: Uri): String? = withContext(Dispatchers.IO) {
        copyPhotoToDir(uri, "countdown_photos", "bg")
    }

    private fun copyPhotoToDir(uri: Uri, folderName: String, prefix: String): String? {
        return try {
            val dir = File(appContext.filesDir, folderName).apply { mkdirs() }
            val dest = File(dir, "${prefix}_${UUID.randomUUID()}.jpg")
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            dest.absolutePath
        } catch (_: Exception) {
            null
        }
    }
}
