package com.example.data

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppLanguage(val code: String, val badge: String) {
    EN("en", "EN"),
    VI("vi", "VI");

    fun other(): AppLanguage = if (this == EN) VI else EN

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: EN
    }
}

enum class FeelingType(val key: String) {
    RELAXED("relaxed"),
    STRONG("strong"),
    FATIGUED("fatigued");

    companion object {
        fun fromKey(raw: String?): FeelingType =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: RELAXED
    }
}

enum class PracticePhase {
    READY,
    SQUEEZE,
    HOLD,
    RELAX,
    COMPLETE
}

data class KegelRoutine(
    val id: String,
    val titleEn: String,
    val titleVi: String,
    val subtitleEn: String,
    val subtitleVi: String,
    val benefitEn: String,
    val benefitVi: String,
    val levelEn: String,
    val levelVi: String,
    val squeezeSeconds: Int,
    val holdSeconds: Int,
    val relaxSeconds: Int,
    val reps: Int,
    val sets: Int = 1,
    val accentRole: RoutineAccent
) {
    fun title(lang: AppLanguage): String = if (lang == AppLanguage.VI) titleVi else titleEn
    fun subtitle(lang: AppLanguage): String = if (lang == AppLanguage.VI) subtitleVi else subtitleEn
    fun benefit(lang: AppLanguage): String = if (lang == AppLanguage.VI) benefitVi else benefitEn
    fun level(lang: AppLanguage): String = if (lang == AppLanguage.VI) levelVi else levelEn

    val cycleSeconds: Int get() = squeezeSeconds + holdSeconds + relaxSeconds
    val totalDurationSeconds: Int get() = (cycleSeconds * reps * sets).coerceAtLeast(10)
}

enum class RoutineAccent {
    TERRACOTTA,
    SAGE,
    HONEY,
    ROSE_CLAY
}

data class UserProfile(
    val displayName: String = "",
    val preferredLanguage: String = AppLanguage.EN.code,
    val showSecondarySubtitle: Boolean = true,
    val dailyGoalSessions: Int = 2,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = false,
    val preferredRoutineId: String = "gentle_awakening",
    val updatedAtMillis: Long = 0L
) {
    val language: AppLanguage get() = AppLanguage.fromCode(preferredLanguage)
    val dailyGoalInt: Int get() = dailyGoalSessions.coerceIn(1, 10)
}

data class TrainingSession(
    val id: String = "",
    val routineId: String = "",
    val routineName: String = "",
    val dateKey: String = "",
    val completedReps: Int = 0,
    val durationSeconds: Int = 0,
    val squeezeSeconds: Int = 0,
    val holdSeconds: Int = 0,
    val relaxSeconds: Int = 0,
    val feeling: String = FeelingType.RELAXED.key,
    val note: String? = null,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
) {
    val feelingType: FeelingType get() = FeelingType.fromKey(feeling)
    val completedRepsInt: Int get() = completedReps
    val durationSecondsInt: Int get() = durationSeconds
    val squeezeSecondsInt: Int get() = squeezeSeconds
    val holdSecondsInt: Int get() = holdSeconds
    val relaxSecondsInt: Int get() = relaxSeconds
}

data class DayActivity(
    val dateKey: String,
    val dayLabel: String,
    val sessionsCount: Int,
    val totalSeconds: Int
)

data class ProgressSummary(
    val todaySessions: Int = 0,
    val todaySeconds: Int = 0,
    val currentStreakDays: Int = 0,
    val totalSessions: Int = 0,
    val totalMinutes: Int = 0,
    val dominantFeeling: FeelingType = FeelingType.RELAXED,
    val last7Days: List<DayActivity> = emptyList(),
    val sessionsByDate: Map<String, List<TrainingSession>> = emptyMap()
)
