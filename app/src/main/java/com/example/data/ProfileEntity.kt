package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class AuthMethod(val label: String) {
    EMAIL("Email"),
    PHONE("Phone");

    companion object {
        fun fromName(name: String): AuthMethod =
            entries.firstOrNull { it.name == name } ?: EMAIL
    }
}

@Entity(
    tableName = "user_profiles",
    indices = [Index(value = ["identifier"], unique = true)]
)
data class ProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val identifier: String,
    val authMethod: String = AuthMethod.EMAIL.name,
    val passwordHash: String,
    val fullName: String,
    val handle: String = "",
    val bio: String = "",
    val photoPath: String? = null,
    val birthdayEpochDay: Long? = null,
    val defaultTheme: String = WidgetThemeStyle.MINIMAL_WHITE_GLASS.name,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val parsedAuthMethod: AuthMethod
        get() = AuthMethod.fromName(authMethod)

    val parsedDefaultTheme: WidgetThemeStyle
        get() = WidgetThemeStyle.fromName(defaultTheme)

    val displayInitials: String
        get() = fullName
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifEmpty { "D" }
}
