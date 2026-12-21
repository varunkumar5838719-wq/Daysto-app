package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "journal_entries",
    foreignKeys = [
        ForeignKey(
            entity = CountdownEntity::class,
            parentColumns = ["id"],
            childColumns = ["countdownId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("countdownId")]
)
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val countdownId: Long,
    val note: String,
    val photoPath: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)
