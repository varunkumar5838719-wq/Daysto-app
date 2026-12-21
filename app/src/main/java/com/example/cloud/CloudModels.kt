package com.example.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val handle: String = "",
    val bio: String = "",
    val defaultTheme: String = "MINIMAL_WHITE_GLASS",
    val birthdayEpochDay: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudCountdown(
    @DocumentId val id: String = "",
    val userId: String = "",
    val shareCode: String = "",
    val title: String = "",
    val targetEpochDay: Long = 0L,
    val targetHour: Long? = null,
    val targetMinute: Long? = null,
    val category: String = "GENERAL",
    val emoji: String = "✨",
    val repeatYearly: Boolean = false,
    val countUp: Boolean = false,
    val themeStyle: String = "MINIMAL_WHITE_GLASS",
    val overlayAlpha: Double = 0.42,
    val startEpochDay: Long = 0L,
    val sharedFriendNames: String = "",
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val remindersEnabled: Boolean = true,
    val clientCreatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudChecklistItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val countdownShareCode: String = "",
    val text: String = "",
    val done: Boolean = false,
    val clientCreatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
