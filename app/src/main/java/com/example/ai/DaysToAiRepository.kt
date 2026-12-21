package com.example.ai

import android.util.Log
import com.example.data.CountdownEntity
import com.example.data.DateUtils
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "DaysToAi"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

enum class WishTone(val label: String) {
    HEARTFELT("Heartfelt"),
    SHORT("Short & Sweet"),
    PLAYFUL("Playful"),
    FORMAL("Warm & Formal")
}

sealed interface AiChecklistState {
    data object Idle : AiChecklistState
    data object Loading : AiChecklistState
    data class Success(val items: List<String>) : AiChecklistState
    data class Error(val message: String) : AiChecklistState
}

sealed interface AiWishState {
    data object Idle : AiWishState
    data object Loading : AiWishState
    data class Streaming(val text: String) : AiWishState
    data class Success(val text: String) : AiWishState
    data class Error(val message: String) : AiWishState
}

class DaysToAiRepository {

    private val checklistSchema = Schema.obj(
        properties = mapOf(
            "items" to Schema.array(
                items = Schema.string(description = "A concise, actionable preparation task under 60 characters"),
                description = "5 to 7 practical checklist tasks tailored to this event"
            )
        )
    )

    private fun checklistConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = checklistSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun wishConfig(level: ThinkingLevel) = generationConfig {
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryChecklistModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = checklistConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackChecklistModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = checklistConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryWishModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = wishConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackWishModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = wishConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateChecklist(
        entity: CountdownEntity,
        existingTasks: List<String>
    ): AiChecklistState {
        val days = DateUtils.daysDifference(entity)
        val timingContext = if (entity.isCountUp) {
            "It is a Count-Up milestone memory that began ${kotlin.math.abs(days)} days ago."
        } else {
            "It is in $days days (date: ${DateUtils.formattedTargetDateTime(entity)})."
        }
        val avoidClause = if (existingTasks.isNotEmpty()) {
            " Avoid repeating these existing tasks: ${existingTasks.take(10).joinToString("; ")}."
        } else {
            ""
        }
        val prompt = buildString {
            append("Create 5 to 7 concise, genuinely helpful preparation or celebration checklist items ")
            append("for an event titled \"${entity.title}\" ")
            append("(category: ${entity.parsedCategory.label}). ")
            append(timingContext)
            append(avoidClause)
            append(" Keep each item under 55 characters, actionable, and free of bullet prefixes.")
        }

        return try {
            val rawJson = runWithFallback(primaryChecklistModel, fallbackChecklistModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (rawJson.isBlank()) {
                return AiChecklistState.Error("Empty response received. Please try again.")
            }
            val parsed = JSONObject(rawJson)
            val arr = parsed.getJSONArray("items")
            val items = (0 until arr.length())
                .map { arr.optString(it).trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(8)
            if (items.isEmpty()) {
                AiChecklistState.Error("No checklist items were returned. Please try again.")
            } else {
                AiChecklistState.Success(items)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Checklist generation timed out", e)
            AiChecklistState.Error("Request timed out. Please check your connection and try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Checklist generation failed", e)
            AiChecklistState.Error(e.localizedMessage ?: "Could not generate checklist.")
        }
    }

    suspend fun generateWishStream(
        entity: CountdownEntity,
        tone: WishTone,
        onChunk: (String) -> Unit
    ): AiWishState {
        val days = DateUtils.daysDifference(entity)
        val timing = if (entity.isCountUp) {
            "marking ${kotlin.math.abs(days)} days since \"${entity.title}\""
        } else {
            when {
                days == 0 -> "today is \"${entity.title}\""
                days > 0 -> "$days days left until \"${entity.title}\""
                else -> "reflecting on \"${entity.title}\""
            }
        }
        val prompt = buildString {
            append("Write a single ready-to-send WhatsApp message or social caption ")
            append("for ${entity.emoji} ${entity.title} ($timing, category: ${entity.parsedCategory.label}). ")
            append("Tone: ${tone.label}. ")
            append("Keep it warm, natural, under 280 characters, with 1 to 2 tasteful emojis. ")
            append("Output only the message text with no quotes or extra commentary.")
        }

        return try {
            val fullText = runWithFallback(primaryWishModel, fallbackWishModel) { model ->
                val accumulated = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onChunk(accumulated.toString())
                    }
                }
                accumulated.toString().trim()
            }
            if (fullText.isBlank()) {
                AiWishState.Error("Empty response received. Please try again.")
            } else {
                AiWishState.Success(fullText)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Wish generation timed out", e)
            AiWishState.Error("Request timed out. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Wish generation failed", e)
            AiWishState.Error(e.localizedMessage ?: "Could not generate message.")
        }
    }
}
