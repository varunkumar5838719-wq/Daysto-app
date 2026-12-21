package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "checklist_items",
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
data class ChecklistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val countdownId: Long,
    val text: String,
    val isDone: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)
