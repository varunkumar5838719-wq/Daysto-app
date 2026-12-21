package com.example.cloud

import android.content.Context
import com.example.R
import com.example.data.ChecklistItemEntity
import com.example.data.CountdownEntity
import com.example.data.ProfileEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

class CloudSyncRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before syncing to the cloud.")

    fun observeCountdowns(userId: String): Flow<List<CloudCountdown>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/countdowns"
        emitAll(
            db.collection("users").document(userId).collection("countdowns")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudCountdown::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun syncProfile(profile: ProfileEntity): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val snapshot = ref.get().await()
            val baseFields = buildMap<String, Any> {
                put("fullName", profile.fullName.trim().take(60).ifEmpty { "DaysTo Member" })
                put("handle", profile.handle.trim().take(30))
                put("bio", profile.bio.trim().take(160))
                put("defaultTheme", profile.defaultTheme.take(40))
                profile.birthdayEpochDay?.let { put("birthdayEpochDay", it) }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            if (snapshot.exists()) {
                ref.update(baseFields).await()
            } else {
                val createFields = baseFields.toMutableMap().apply {
                    put("userId", uid)
                    put("createdAt", FieldValue.serverTimestamp())
                }
                ref.set(createFields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncAllFromLocal(
        countdowns: List<CountdownEntity>,
        checklistsByCountdown: Map<Long, List<ChecklistItemEntity>>
    ): Result<Int> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/countdowns"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            var syncedCount = 0

            countdowns.forEach { entity ->
                val shareCode = entity.resolvedShareCode.take(40)
                val docId = sanitizeDocId(shareCode)
                val docRef = userRef.collection("countdowns").document(docId)
                path = docRef.path

                val baseMap = buildMap<String, Any> {
                    put("shareCode", shareCode)
                    put("title", entity.title.trim().take(120).ifEmpty { "Untitled Event" })
                    put("targetEpochDay", entity.targetEpochDay)
                    entity.targetHour?.coerceIn(0, 23)?.let { put("targetHour", it.toLong()) }
                    entity.targetMinute?.coerceIn(0, 59)?.let { put("targetMinute", it.toLong()) }
                    put("category", entity.category.take(30))
                    put("emoji", entity.emoji.take(16).ifEmpty { "✨" })
                    put("repeatYearly", entity.repeatYearly)
                    put("countUp", entity.isCountUp)
                    put("themeStyle", entity.themeStyle.take(40))
                    put("overlayAlpha", entity.overlayAlpha.toDouble().coerceIn(0.0, 1.0))
                    put("startEpochDay", entity.startEpochDay)
                    put("sharedFriendNames", entity.sharedFriendNames.take(500))
                    put("pinned", entity.isPinned)
                    put("archived", entity.isArchived)
                    put("remindersEnabled", entity.remindersEnabled)
                    put("clientCreatedAtMillis", entity.createdAtMillis)
                    put("updatedAt", FieldValue.serverTimestamp())
                }

                val existing = docRef.get().await()
                if (existing.exists()) {
                    docRef.update(baseMap).await()
                } else {
                    val createMap = baseMap.toMutableMap().apply {
                        put("userId", uid)
                        put("createdAt", FieldValue.serverTimestamp())
                    }
                    docRef.set(createMap).await()
                }
                syncedCount += 1

                val items = checklistsByCountdown[entity.id].orEmpty()
                items.forEach { item ->
                    val itemDocId = deterministicChecklistId(shareCode, item.text, item.createdAtMillis)
                    val itemRef = userRef.collection("checklists").document(itemDocId)
                    path = itemRef.path
                    val itemBase = buildMap<String, Any> {
                        put("countdownShareCode", shareCode)
                        put("text", item.text.trim().take(200).ifEmpty { "Task" })
                        put("done", item.isDone)
                        put("clientCreatedAtMillis", item.createdAtMillis)
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    val itemExisting = itemRef.get().await()
                    if (itemExisting.exists()) {
                        itemRef.update(itemBase).await()
                    } else {
                        val createItem = itemBase.toMutableMap().apply {
                            put("userId", uid)
                            put("createdAt", FieldValue.serverTimestamp())
                        }
                        itemRef.set(createItem).await()
                    }
                }
            }
            Result.success(syncedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun pullCloudData(): Result<Pair<List<CloudCountdown>, List<CloudChecklistItem>>> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = "${userRef.path}/countdowns"
            val countdowns = userRef.collection("countdowns")
                .get()
                .await()
                .toObjects(CloudCountdown::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            path = "${userRef.path}/checklists"
            val checklists = userRef.collection("checklists")
                .get()
                .await()
                .toObjects(CloudChecklistItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(countdowns to checklists)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserData(): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = "${userRef.path}/checklists"
            val checklists = userRef.collection("checklists").get().await()
            checklists.documents.forEach { it.reference.delete().await() }

            path = "${userRef.path}/countdowns"
            val countdowns = userRef.collection("countdowns").get().await()
            countdowns.documents.forEach { it.reference.delete().await() }

            path = userRef.path
            userRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun sanitizeDocId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .trim('_')
            .take(100)
            .ifEmpty { "event_${System.currentTimeMillis()}" }

    private fun deterministicChecklistId(shareCode: String, text: String, createdMillis: Long): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$shareCode|$text|$createdMillis".toByteArray())
            .take(12)
            .joinToString("") { "%02x".format(it) }
        return "chk_$digest"
    }
}
