package com.example.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import androidx.core.content.FileProvider
import com.example.data.ChecklistItemEntity
import com.example.data.CountdownEntity
import com.example.data.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar
import java.util.TimeZone

data class ImportedBackup(
    val countdowns: List<Pair<CountdownEntity, List<String>>>
)

object BackupAndCalendarHelper {

    fun buildCalendarInsertIntent(entity: CountdownEntity): Intent {
        val resolvedDay = DateUtils.resolveTargetEpochDay(entity)
        val (y, m, d) = DateUtils.ymdFromEpochDay(resolvedDay)
        val hasTime = entity.targetHour != null && entity.targetMinute != null

        return Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, "${entity.emoji} ${entity.title}")
            putExtra(
                CalendarContract.Events.DESCRIPTION,
                if (entity.isCountUp) "Tracked memory from DaysTo" else "Tracked countdown from DaysTo"
            )
            if (hasTime) {
                val start = Calendar.getInstance().apply {
                    set(y, m, d, entity.targetHour ?: 9, entity.targetMinute ?: 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val end = Calendar.getInstance().apply {
                    timeInMillis = start.timeInMillis + 3_600_000L
                }
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start.timeInMillis)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end.timeInMillis)
                putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, false)
            } else {
                val startUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                    clear()
                    set(y, m, d)
                }
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startUtc.timeInMillis)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startUtc.timeInMillis + 86_400_000L)
                putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
            }
            if (entity.repeatYearly && !entity.isCountUp) {
                putExtra(CalendarContract.Events.RRULE, "FREQ=YEARLY")
            }
        }
    }

    suspend fun createBackupShareIntent(
        context: Context,
        countdowns: List<CountdownEntity>,
        checklists: Map<Long, List<ChecklistItemEntity>>
    ): Intent? = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject().apply {
                put("app", "DaysTo")
                put("version", 1)
                put("exportedAtMillis", System.currentTimeMillis())
                val arr = JSONArray()
                countdowns.forEach { entity ->
                    val tasksArr = JSONArray()
                    checklists[entity.id].orEmpty().forEach { task ->
                        tasksArr.put(
                            JSONObject().apply {
                                put("text", task.text)
                                put("isDone", task.isDone)
                            }
                        )
                    }
                    arr.put(
                        JSONObject().apply {
                            put("title", entity.title)
                            put("targetEpochDay", entity.targetEpochDay)
                            if (entity.targetHour != null) put("targetHour", entity.targetHour)
                            if (entity.targetMinute != null) put("targetMinute", entity.targetMinute)
                            put("category", entity.category)
                            put("emoji", entity.emoji)
                            put("repeatYearly", entity.repeatYearly)
                            put("isCountUp", entity.isCountUp)
                            put("themeStyle", entity.themeStyle)
                            put("overlayAlpha", entity.overlayAlpha.toDouble())
                            put("startEpochDay", entity.startEpochDay)
                            put("isPinned", entity.isPinned)
                            put("isArchived", entity.isArchived)
                            put("remindersEnabled", entity.remindersEnabled)
                            put("sharedFriendNames", entity.sharedFriendNames)
                            put("checklist", tasksArr)
                        }
                    )
                }
                put("countdowns", arr)
            }

            val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
            val file = File(dir, "daysto_backup.json")
            file.writeText(root.toString(2))
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "DaysTo Backup (${countdowns.size} countdowns)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun parseBackupFromUri(context: Context, uri: Uri): ImportedBackup? =
        withContext(Dispatchers.IO) {
            try {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: return@withContext null
                val root = JSONObject(raw)
                val arr = root.optJSONArray("countdowns") ?: return@withContext null
                val parsed = mutableListOf<Pair<CountdownEntity, List<String>>>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val title = obj.optString("title").trim().take(80)
                    if (title.isEmpty()) continue
                    val tasks = mutableListOf<String>()
                    val tasksArr = obj.optJSONArray("checklist")
                    if (tasksArr != null) {
                        for (j in 0 until tasksArr.length()) {
                            val tObj = tasksArr.optJSONObject(j)
                            val tText = tObj?.optString("text")?.trim().orEmpty()
                            if (tText.isNotEmpty()) tasks.add(tText)
                        }
                    }
                    val entity = CountdownEntity(
                        title = title,
                        targetEpochDay = obj.optLong("targetEpochDay", DateUtils.todayEpochDay() + 14L),
                        targetHour = if (obj.has("targetHour")) obj.optInt("targetHour") else null,
                        targetMinute = if (obj.has("targetMinute")) obj.optInt("targetMinute") else null,
                        category = obj.optString("category", "GENERAL"),
                        emoji = obj.optString("emoji", "✨").ifBlank { "✨" },
                        repeatYearly = obj.optBoolean("repeatYearly", false),
                        isCountUp = obj.optBoolean("isCountUp", false),
                        themeStyle = obj.optString("themeStyle", "MINIMAL_WHITE_GLASS"),
                        overlayAlpha = obj.optDouble("overlayAlpha", 0.42).toFloat().coerceIn(0f, 0.85f),
                        startEpochDay = obj.optLong("startEpochDay", DateUtils.todayEpochDay()),
                        isPinned = obj.optBoolean("isPinned", false),
                        isArchived = obj.optBoolean("isArchived", false),
                        remindersEnabled = obj.optBoolean("remindersEnabled", true),
                        sharedFriendNames = obj.optString("sharedFriendNames", "")
                    )
                    parsed.add(entity to tasks)
                }
                ImportedBackup(parsed)
            } catch (_: Exception) {
                null
            }
        }
}
