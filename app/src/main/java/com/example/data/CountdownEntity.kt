package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "countdowns")
data class CountdownEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val targetEpochDay: Long,
    val targetHour: Int? = null,
    val targetMinute: Int? = null,
    val category: String = CountdownCategory.GENERAL.name,
    val emoji: String = "✨",
    val repeatYearly: Boolean = false,
    val isCountUp: Boolean = false,
    val themeStyle: String = WidgetThemeStyle.MINIMAL_WHITE_GLASS.name,
    val photoPath: String? = null,
    val overlayAlpha: Float = 0.42f,
    val startEpochDay: Long = DateUtils.todayEpochDay(),
    val shareCode: String = "",
    val sharedFriendNames: String = "",
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val remindersEnabled: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val parsedCategory: CountdownCategory
        get() = CountdownCategory.fromName(category)

    val parsedTheme: WidgetThemeStyle
        get() = WidgetThemeStyle.fromName(themeStyle)

    val parsedSharedFriends: List<String>
        get() = sharedFriendNames
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    val resolvedShareCode: String
        get() = shareCode.ifBlank {
            val prefix = title
                .uppercase()
                .filter { it in 'A'..'Z' }
                .take(4)
                .ifEmpty { "DAYS" }
            val num = ((id * 7919L + createdAtMillis) % 9000L).let { if (it < 0) -it else it } + 1000L
            "$prefix-$num"
        }

    val shareLink: String
        get() = "https://daysto.app/join/$resolvedShareCode"
}
