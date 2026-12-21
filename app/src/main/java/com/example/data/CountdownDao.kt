package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CountdownDao {
    @Query("SELECT * FROM countdowns ORDER BY targetEpochDay ASC, id ASC")
    fun observeAll(): Flow<List<CountdownEntity>>

    @Query("SELECT * FROM countdowns ORDER BY targetEpochDay ASC, id ASC")
    suspend fun getAllOnce(): List<CountdownEntity>

    @Query("SELECT COUNT(*) FROM countdowns")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CountdownEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<CountdownEntity>): List<Long>

    @Update
    suspend fun update(entity: CountdownEntity)

    @Query("UPDATE countdowns SET isPinned = CASE WHEN id = :id THEN :pinned ELSE 0 END")
    suspend fun setSinglePinned(id: Long, pinned: Boolean)

    @Query("UPDATE countdowns SET isArchived = :archived, isPinned = CASE WHEN :archived = 1 THEN 0 ELSE isPinned END WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean)

    @Query("UPDATE countdowns SET remindersEnabled = :enabled WHERE id = :id")
    suspend fun setRemindersEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM countdowns WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM countdowns WHERE shareCode = :shareCode LIMIT 1")
    suspend fun findByShareCode(shareCode: String): CountdownEntity?

    @Query("DELETE FROM countdowns")
    suspend fun deleteAll()
}
@Dao
interface ChecklistDao {
    @Query("SELECT * FROM checklist_items ORDER BY isDone ASC, createdAtMillis ASC")
    fun observeAll(): Flow<List<ChecklistItemEntity>>

    @Query("SELECT * FROM checklist_items WHERE countdownId = :countdownId ORDER BY isDone ASC, createdAtMillis ASC")
    fun observeForCountdown(countdownId: Long): Flow<List<ChecklistItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ChecklistItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ChecklistItemEntity>)

    @Query("UPDATE checklist_items SET isDone = :isDone WHERE id = :id")
    suspend fun setDone(id: Long, isDone: Boolean)

    @Query("DELETE FROM checklist_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM checklist_items WHERE countdownId = :countdownId")
    suspend fun deleteForCountdown(countdownId: Long)

    @Query("DELETE FROM checklist_items")
    suspend fun deleteAll()
}

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal_entries ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<JournalEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: JournalEntryEntity): Long

    @Query("DELETE FROM journal_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT photoPath FROM journal_entries WHERE id = :id")
    suspend fun getPhotoPath(id: Long): String?

    @Query("DELETE FROM journal_entries")
    suspend fun deleteAll()
}
