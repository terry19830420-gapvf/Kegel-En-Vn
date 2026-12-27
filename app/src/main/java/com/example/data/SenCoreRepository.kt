package com.example.data

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SenCoreRepository(private val dao: SenCoreDao) {
    constructor(context: Context) : this(SenCoreDatabase.getInstance(context).senCoreDao())

    fun observeUserProfile(): Flow<UserProfile> =
        dao.observeProfile().map { entity -> entity?.toDomain() ?: UserProfile() }

    fun observeSessions(): Flow<List<TrainingSession>> =
        dao.observeSessions().map { list -> list.map { it.toDomain() } }

    suspend fun ensureUserProfile(): Result<Unit> = try {
        if (dao.getProfile() == null) {
            dao.upsertProfile(UserProfileEntity(id = 1))
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updatePreferences(
        preferredLanguage: AppLanguage? = null,
        showSecondarySubtitle: Boolean? = null,
        dailyGoalSessions: Int? = null,
        hapticsEnabled: Boolean? = null,
        soundEnabled: Boolean? = null,
        preferredRoutineId: String? = null,
        displayName: String? = null
    ): Result<Unit> = try {
        val current = dao.getProfile() ?: UserProfileEntity(id = 1)
        dao.upsertProfile(
            current.copy(
                id = 1,
                displayName = displayName?.trim()?.take(80) ?: current.displayName,
                preferredLanguage = preferredLanguage?.code ?: current.preferredLanguage,
                showSecondarySubtitle = showSecondarySubtitle ?: current.showSecondarySubtitle,
                dailyGoalSessions = dailyGoalSessions?.coerceIn(1, 10) ?: current.dailyGoalSessions,
                hapticsEnabled = hapticsEnabled ?: current.hapticsEnabled,
                soundEnabled = soundEnabled ?: current.soundEnabled,
                preferredRoutineId = preferredRoutineId?.trim()?.take(64) ?: current.preferredRoutineId,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun logSession(
        routineId: String,
        routineName: String,
        completedReps: Int,
        durationSeconds: Int,
        squeezeSeconds: Int,
        holdSeconds: Int,
        relaxSeconds: Int,
        feeling: FeelingType,
        note: String?
    ): Result<Unit> = try {
        val now = System.currentTimeMillis()
        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(now))
        val safeNote = note?.trim()?.take(300)?.ifEmpty { null }
        dao.insertSession(
            TrainingSessionEntity(
                routineId = routineId.trim().take(64).ifEmpty { "custom" },
                routineName = routineName.trim().take(80).ifEmpty { "Kegel Session" },
                dateKey = dateKey,
                completedReps = completedReps.coerceIn(1, 200),
                durationSeconds = durationSeconds.coerceIn(10, 3600),
                squeezeSeconds = squeezeSeconds.coerceIn(1, 30),
                holdSeconds = holdSeconds.coerceIn(0, 30),
                relaxSeconds = relaxSeconds.coerceIn(1, 30),
                feeling = feeling.key,
                note = safeNote,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateSessionReflection(
        sessionId: String,
        feeling: FeelingType,
        note: String
    ): Result<Unit> = try {
        val id = sessionId.toLongOrNull() ?: return Result.failure(IllegalArgumentException("Invalid session ID"))
        val safeNote = note.trim().take(300).ifEmpty { null }
        dao.updateSessionReflection(
            id = id,
            feeling = feeling.key,
            note = safeNote,
            updatedAtMillis = System.currentTimeMillis()
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteSession(sessionId: String): Result<Unit> = try {
        val id = sessionId.toLongOrNull() ?: return Result.failure(IllegalArgumentException("Invalid session ID"))
        dao.deleteSessionById(id)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun UserProfileEntity.toDomain(): UserProfile = UserProfile(
        displayName = displayName,
        preferredLanguage = preferredLanguage,
        showSecondarySubtitle = showSecondarySubtitle,
        dailyGoalSessions = dailyGoalSessions,
        hapticsEnabled = hapticsEnabled,
        soundEnabled = soundEnabled,
        preferredRoutineId = preferredRoutineId,
        updatedAtMillis = updatedAtMillis
    )

    private fun TrainingSessionEntity.toDomain(): TrainingSession = TrainingSession(
        id = id.toString(),
        routineId = routineId,
        routineName = routineName,
        dateKey = dateKey,
        completedReps = completedReps,
        durationSeconds = durationSeconds,
        squeezeSeconds = squeezeSeconds,
        holdSeconds = holdSeconds,
        relaxSeconds = relaxSeconds,
        feeling = feeling,
        note = note,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}
