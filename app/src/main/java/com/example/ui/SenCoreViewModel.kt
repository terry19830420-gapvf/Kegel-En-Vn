package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.DayActivity
import com.example.data.FeelingType
import com.example.data.KegelRoutine
import com.example.data.ProgressSummary
import com.example.data.RoutineCatalog
import com.example.data.SenCoreRepository
import com.example.data.TrainingSession
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.i18n.stringsFor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

sealed interface UserToast {
    data object SessionSaved : UserToast
    data object SessionDeleted : UserToast
    data object SyncError : UserToast
}

class SenCoreViewModel(
    private val repository: SenCoreRepository
) : ViewModel() {

    private val _selectedRoutine = MutableStateFlow(RoutineCatalog.routines.first())
    val selectedRoutine: StateFlow<KegelRoutine> = _selectedRoutine.asStateFlow()

    private val _localLanguageOverride = MutableStateFlow<AppLanguage?>(null)
    private val _events = MutableSharedFlow<UserToast>(extraBufferCapacity = 4)
    val events: SharedFlow<UserToast> = _events.asSharedFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
        }
    }

    val profileState: StateFlow<UiState<UserProfile>> = repository.observeUserProfile()
        .map<UserProfile, UiState<UserProfile>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing local profile", error)
            emit(UiState.Error(error.message ?: "Unable to load preferences"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val sessionsState: StateFlow<UiState<List<TrainingSession>>> = repository.observeSessions()
        .map<List<TrainingSession>, UiState<List<TrainingSession>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing local sessions", error)
            emit(UiState.Error(error.message ?: "Unable to load training history"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val activeLanguage: StateFlow<AppLanguage> = combine(profileState, _localLanguageOverride) { state, override ->
        override ?: (state as? UiState.Success)?.data?.language ?: AppLanguage.EN
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = AppLanguage.EN
    )

    val progressSummary: StateFlow<ProgressSummary> = combine(sessionsState, activeLanguage) { state, lang ->
        val list = (state as? UiState.Success)?.data.orEmpty()
        computeProgressSummary(list, lang)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = ProgressSummary()
    )

    fun selectRoutine(routine: KegelRoutine) {
        _selectedRoutine.value = routine
        viewModelScope.launch {
            repository.updatePreferences(preferredRoutineId = routine.id)
        }
    }

    fun updateLanguage(language: AppLanguage) {
        _localLanguageOverride.value = language
        viewModelScope.launch {
            val result = repository.updatePreferences(preferredLanguage = language)
            if (result.isFailure) _events.tryEmit(UserToast.SyncError)
        }
    }

    fun updateDisplayName(name: String) {
        viewModelScope.launch {
            val result = repository.updatePreferences(displayName = name)
            if (result.isFailure) _events.tryEmit(UserToast.SyncError)
        }
    }

    fun updateSecondarySubtitle(enabled: Boolean) {
        viewModelScope.launch {
            val result = repository.updatePreferences(showSecondarySubtitle = enabled)
            if (result.isFailure) _events.tryEmit(UserToast.SyncError)
        }
    }

    fun updateDailyGoal(goal: Int) {
        viewModelScope.launch {
            val result = repository.updatePreferences(dailyGoalSessions = goal.coerceIn(1, 10))
            if (result.isFailure) _events.tryEmit(UserToast.SyncError)
        }
    }

    fun updateHaptics(enabled: Boolean) {
        viewModelScope.launch {
            val result = repository.updatePreferences(hapticsEnabled = enabled)
            if (result.isFailure) _events.tryEmit(UserToast.SyncError)
        }
    }

    fun updateSound(enabled: Boolean) {
        viewModelScope.launch {
            val result = repository.updatePreferences(soundEnabled = enabled)
            if (result.isFailure) _events.tryEmit(UserToast.SyncError)
        }
    }

    fun logCompletedSession(
        routine: KegelRoutine,
        completedReps: Int,
        durationSeconds: Int,
        feeling: FeelingType,
        note: String,
        onComplete: () -> Unit = {}
    ) {
        val lang = activeLanguage.value
        _isSaving.value = true
        viewModelScope.launch {
            val result = repository.logSession(
                routineId = routine.id,
                routineName = routine.title(lang),
                completedReps = completedReps.coerceAtLeast(1),
                durationSeconds = durationSeconds.coerceAtLeast(10),
                squeezeSeconds = routine.squeezeSeconds,
                holdSeconds = routine.holdSeconds,
                relaxSeconds = routine.relaxSeconds,
                feeling = feeling,
                note = note
            )
            _isSaving.value = false
            if (result.isSuccess) {
                _events.tryEmit(UserToast.SessionSaved)
                onComplete()
            } else {
                _events.tryEmit(UserToast.SyncError)
            }
        }
    }

    fun updateSessionReflection(sessionId: String, feeling: FeelingType, note: String) {
        viewModelScope.launch {
            val result = repository.updateSessionReflection(
                sessionId = sessionId,
                feeling = feeling,
                note = note
            )
            if (result.isSuccess) {
                _events.tryEmit(UserToast.SessionSaved)
            } else {
                _events.tryEmit(UserToast.SyncError)
            }
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            val result = repository.deleteSession(sessionId)
            if (result.isSuccess) {
                _events.tryEmit(UserToast.SessionDeleted)
            } else {
                _events.tryEmit(UserToast.SyncError)
            }
        }
    }

    private fun computeProgressSummary(
        sessions: List<TrainingSession>,
        language: AppLanguage
    ): ProgressSummary {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val strings = stringsFor(language)
        val byDate = sessions.groupBy { it.dateKey }
        val todayCal = Calendar.getInstance()
        val todayKey = dateFormat.format(todayCal.time)
        val todayList = byDate[todayKey].orEmpty()

        var streak = 0
        val cursor = Calendar.getInstance()
        if (byDate[dateFormat.format(cursor.time)].isNullOrEmpty()) {
            cursor.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (!byDate[dateFormat.format(cursor.time)].isNullOrEmpty() && streak < 365) {
            streak++
            cursor.add(Calendar.DAY_OF_YEAR, -1)
        }

        val last7 = (6 downTo 0).map { daysAgo ->
            val cal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -daysAgo)
            }
            val key = dateFormat.format(cal.time)
            val list = byDate[key].orEmpty()
            val dowIndex = (cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)
            DayActivity(
                dateKey = key,
                dayLabel = strings.dayNamesShort[dowIndex],
                sessionsCount = list.size,
                totalSeconds = list.sumOf { it.durationSecondsInt }
            )
        }

        val dominantFeeling = sessions
            .groupingBy { it.feelingType }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key ?: FeelingType.RELAXED

        val totalSec = sessions.sumOf { it.durationSecondsInt }
        return ProgressSummary(
            todaySessions = todayList.size,
            todaySeconds = todayList.sumOf { it.durationSecondsInt },
            currentStreakDays = streak,
            totalSessions = sessions.size,
            totalMinutes = (totalSec / 60).coerceAtLeast(if (totalSec > 0) 1 else 0),
            dominantFeeling = dominantFeeling,
            last7Days = last7,
            sessionsByDate = byDate
        )
    }

    companion object {
        private const val TAG = "SenCoreVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
