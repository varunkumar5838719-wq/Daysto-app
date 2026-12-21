package com.example.data

import androidx.annotation.DrawableRes
import com.example.R

enum class CountdownCategory(val label: String, val defaultEmoji: String) {
    BIRTHDAYS("Birthdays", "🎂"),
    TRIPS("Trips", "✈️"),
    EXAMS("Exams", "📚"),
    GENERAL("Events", "✨");

    companion object {
        fun fromName(name: String): CountdownCategory =
            entries.firstOrNull { it.name == name } ?: GENERAL
    }
}

enum class FilterTab(val label: String) {
    ALL("All"),
    UPCOMING("Upcoming"),
    BIRTHDAYS("Birthdays"),
    TRIPS("Trips"),
    EXAMS("Exams"),
    ARCHIVE("Archive")
}

enum class SortOrder(val label: String) {
    SOONEST("Soonest"),
    NEWEST("Newest"),
    NAME("A–Z"),
    CATEGORY("Category")
}

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromName(name: String?): AppThemeMode =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

enum class AccentPreset(val label: String, val lightPrimaryHex: Long, val darkPrimaryHex: Long, val accentHex: Long) {
    CHARCOAL("Charcoal", 0xFF1C2029, 0xFFF4F2ED, 0xFFD96945),
    TERRACOTTA("Coral", 0xFFC75434, 0xFFF39C7E, 0xFFD96945),
    SAGE("Sage", 0xFF2D5B52, 0xFF8CC5B7, 0xFF3E665D),
    INDIGO("Indigo", 0xFF33447A, 0xFFA2B5F5, 0xFF4F67B8);

    companion object {
        fun fromName(name: String?): AccentPreset =
            entries.firstOrNull { it.name == name } ?: CHARCOAL
    }
}

enum class DisplayUnit(val label: String) {
    DAYS("Days"),
    WEEKS_DAYS("Weeks + Days"),
    HOURS("Hours");

    fun next(): DisplayUnit = when (this) {
        DAYS -> WEEKS_DAYS
        WEEKS_DAYS -> HOURS
        HOURS -> DAYS
    }
}

enum class WidgetThemeStyle(val label: String, val shortLabel: String) {
    MINIMAL_WHITE_GLASS("Minimal White Glass", "Glass"),
    MIDNIGHT_DARK("Midnight Dark", "Midnight"),
    WARM_SUNSET("Warm Sunset Gradient", "Sunset"),
    RETRO_FLIP_CLOCK("Retro Flip-Clock", "Flip-Clock"),
    SOFT_PASTEL("Soft Pastel", "Pastel"),
    DOT_MATRIX("Dot Matrix", "Dot Matrix");

    companion object {
        fun fromName(name: String): WidgetThemeStyle =
            entries.firstOrNull { it.name == name } ?: MINIMAL_WHITE_GLASS
    }
}

enum class WidgetSize(val label: String, val spec: String) {
    SMALL("Small", "2×2"),
    MEDIUM("Medium", "4×2"),
    LARGE("Large", "4×4")
}

enum class PresetPhoto(
    val key: String,
    val label: String,
    @param:DrawableRes val drawableRes: Int
) {
    GOA_SUNSET("preset:goa_sunset", "Coastal Sunset", R.drawable.img_goa_sunset_1797829388004),
    NYE_TWILIGHT("preset:nye_twilight", "Twilight Sparks", R.drawable.img_nye_twilight_1797829388737);

    companion object {
        fun fromPath(path: String?): PresetPhoto? =
            entries.firstOrNull { it.key == path }
    }
}

data class QuickPreset(
    val id: String,
    val label: String,
    val title: String,
    val emoji: String,
    val category: CountdownCategory,
    val themeStyle: WidgetThemeStyle,
    val daysOffset: Long,
    val isCountUp: Boolean = false,
    val repeatYearly: Boolean = false,
    val hour: Int? = null,
    val minute: Int? = null,
    val starterChecklist: List<String> = emptyList()
)

val QUICK_PRESETS: List<QuickPreset> = listOf(
    QuickPreset(
        id = "new_year",
        label = "New Year",
        title = "New Year's Day",
        emoji = "🎆",
        category = CountdownCategory.GENERAL,
        themeStyle = WidgetThemeStyle.RETRO_FLIP_CLOCK,
        daysOffset = 12L,
        repeatYearly = true,
        hour = 0,
        minute = 0,
        starterChecklist = listOf("Plan celebration", "Buy sparklers", "Write resolutions")
    ),
    QuickPreset(
        id = "festivals",
        label = "Festivals",
        title = "Festival of Lights",
        emoji = "🪔",
        category = CountdownCategory.GENERAL,
        themeStyle = WidgetThemeStyle.WARM_SUNSET,
        daysOffset = 34L,
        repeatYearly = true,
        starterChecklist = listOf("Pick festive outfit", "Order sweets", "Invite family")
    ),
    QuickPreset(
        id = "weekend_trip",
        label = "Weekend Trip",
        title = "Weekend Getaway",
        emoji = "🏖️",
        category = CountdownCategory.TRIPS,
        themeStyle = WidgetThemeStyle.DOT_MATRIX,
        daysOffset = 6L,
        starterChecklist = listOf("Pack essentials", "Check stay check-in", "Download playlist")
    ),
    QuickPreset(
        id = "anniversary",
        label = "Anniversary",
        title = "We Met",
        emoji = "💍",
        category = CountdownCategory.BIRTHDAYS,
        themeStyle = WidgetThemeStyle.SOFT_PASTEL,
        daysOffset = -412L,
        isCountUp = true,
        repeatYearly = false,
        starterChecklist = listOf("Reserve dinner table", "Print favorite photo", "Write a note")
    ),
    QuickPreset(
        id = "exams",
        label = "Finals",
        title = "Final Exams",
        emoji = "📚",
        category = CountdownCategory.EXAMS,
        themeStyle = WidgetThemeStyle.MIDNIGHT_DARK,
        daysOffset = 21L,
        starterChecklist = listOf("Review key chapters", "Solve practice paper", "Prep exam kit")
    )
)

val CURATED_EMOJIS: List<String> = listOf(
    "🎂", "🎉", "🎁", "🎈",
    "✈️", "🏖️", "🏔️", "🗺️",
    "📚", "🎓", "📝", "🏆",
    "✨", "🥂", "🎆", "🪔",
    "❤️", "💍", "🏡", "🎵",
    "🚀", "🌿", "☕", "🏃"
)
