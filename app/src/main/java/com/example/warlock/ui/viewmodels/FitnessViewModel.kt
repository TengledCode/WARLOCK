package com.example.warlock.ui.viewmodels

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.warlock.data.*
import com.example.warlock.service.LocationTrackingService
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.*

data class FitnessUiState(
    val workouts: List<FitnessWorkoutEntity> = emptyList(),
    val selectedWorkout: FitnessWorkoutEntity? = null,
    val exercises: List<FitnessExerciseEntity> = emptyList(),
    val selectedExercise: FitnessExerciseEntity? = null,
    val logs: List<FitnessWorkoutLogEntity> = emptyList(),
    val todaySteps: Int = 0,
    val todayWaterMl: Double = 0.0,
    val todayWeightKg: Double = 0.0,
    val isGpsTrackingActive: Boolean = false,
    val gpsRoutePoints: List<FitnessGpsPointEntity> = emptyList(),
    val errorMessage: String? = null
)

class FitnessViewModel(
    private val repository: FitnessRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FitnessUiState())
    val uiState = _uiState.asStateFlow()

    private val _selectedWorkoutId = MutableStateFlow<Int?>(null)
    private val _selectedExerciseId = MutableStateFlow<Int?>(null)
    private val metricsMutex = Mutex()

    init {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

        // Collect daily metrics
        repository.getDailyMetricFlow(today)
            .onEach { metric ->
                _uiState.update {
                    it.copy(
                        todaySteps = metric?.steps ?: 0,
                        todayWaterMl = metric?.waterMl ?: 0.0,
                        todayWeightKg = metric?.weightKg ?: 0.0
                    )
                }
            }
            .launchIn(viewModelScope)

        // Collect workouts
        repository.getAllWorkouts()
            .onEach { workouts ->
                _uiState.update { it.copy(workouts = workouts) }
            }
            .launchIn(viewModelScope)

        // Fetch exercises reactively when selected workout changes
        @OptIn(ExperimentalCoroutinesApi::class)
        _selectedWorkoutId
            .filterNotNull()
            .flatMapLatest { wId -> repository.getExercisesForWorkout(wId) }
            .onEach { exercises ->
                _uiState.update { it.copy(exercises = exercises) }
            }
            .launchIn(viewModelScope)

        // Fetch logs reactively when selected exercise changes
        @OptIn(ExperimentalCoroutinesApi::class)
        _selectedExerciseId
            .flatMapLatest { exId ->
                if (exId != null) repository.getLogsForExercise(exId) else flowOf(emptyList())
            }
            .onEach { logs ->
                _uiState.update { it.copy(logs = logs) }
            }
            .launchIn(viewModelScope)

        // Reactively monitor GPS tracking state from the service
        LocationTrackingService.isTracking
            .onEach { active ->
                _uiState.update { it.copy(isGpsTrackingActive = active) }
            }
            .launchIn(viewModelScope)

        // Reactively stream GPS points if tracking is active
        @OptIn(ExperimentalCoroutinesApi::class)
        LocationTrackingService.currentWorkoutId
            .flatMapLatest { activeWorkoutId ->
                if (activeWorkoutId != null) {
                    repository.getGpsPointsForWorkout(activeWorkoutId)
                } else {
                    flowOf(emptyList())
                }
            }
            .onEach { points ->
                _uiState.update { it.copy(gpsRoutePoints = points) }
            }
            .launchIn(viewModelScope)
    }

    fun selectWorkout(workout: FitnessWorkoutEntity?) {
        _selectedWorkoutId.value = workout?.id
        _uiState.update { it.copy(selectedWorkout = workout, selectedExercise = null, logs = emptyList()) }
        _selectedExerciseId.value = null
    }

    fun selectExercise(exercise: FitnessExerciseEntity?) {
        _selectedExerciseId.value = exercise?.id
        _uiState.update { it.copy(selectedExercise = exercise) }
    }

    fun addSteps(count: Int) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        viewModelScope.launch {
            metricsMutex.withLock {
                try {
                    val current = repository.getDailyMetric(today)
                    val steps = (current?.steps ?: 0) + count
                    repository.insertDailyMetric(
                        today,
                        steps,
                        current?.waterMl ?: 0.0,
                        current?.weightKg ?: 0.0
                    )
                } catch (e: Exception) {
                    _uiState.update { it.copy(errorMessage = e.message) }
                }
            }
        }
    }

    fun addWater(ml: Double) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        viewModelScope.launch {
            metricsMutex.withLock {
                try {
                    val current = repository.getDailyMetric(today)
                    val water = (current?.waterMl ?: 0.0) + ml
                    repository.insertDailyMetric(
                        today,
                        current?.steps ?: 0,
                        water,
                        current?.weightKg ?: 0.0
                    )
                } catch (e: Exception) {
                    _uiState.update { it.copy(errorMessage = e.message) }
                }
            }
        }
    }

    fun logWeight(kg: Double) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        viewModelScope.launch {
            metricsMutex.withLock {
                try {
                    val current = repository.getDailyMetric(today)
                    repository.insertDailyMetric(
                        today,
                        current?.steps ?: 0,
                        current?.waterMl ?: 0.0,
                        kg
                    )
                } catch (e: Exception) {
                    _uiState.update { it.copy(errorMessage = e.message) }
                }
            }
        }
    }

    fun startWorkout(name: String) {
        viewModelScope.launch {
            try {
                val id = repository.insertWorkout(name)
                val newWorkout = FitnessWorkoutEntity(id = id.toInt(), name = name.trim())
                selectWorkout(newWorkout)
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message) }
            }
        }
    }

    fun endWorkout() {
        val workout = _uiState.value.selectedWorkout ?: return
        viewModelScope.launch {
            repository.endWorkout(workout)
            // Refresh details state
            _uiState.update { it.copy(selectedWorkout = workout.copy(endTime = System.currentTimeMillis())) }
        }
    }

    fun addExercise(name: String) {
        val workoutId = _selectedWorkoutId.value ?: return
        viewModelScope.launch {
            try {
                repository.insertExercise(workoutId, name)
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message) }
            }
        }
    }

    fun addWorkoutLog(setNumber: Int, reps: Int, weight: Double) {
        val exerciseId = _selectedExerciseId.value ?: return
        viewModelScope.launch {
            try {
                repository.insertWorkoutLog(exerciseId, setNumber, reps, weight)
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message) }
            }
        }
    }

    fun deleteWorkoutLog(log: FitnessWorkoutLogEntity) {
        viewModelScope.launch {
            repository.deleteWorkoutLog(log)
        }
    }

    fun startGpsRun(context: Context) {
        val workout = _uiState.value.selectedWorkout ?: return
        val intent = Intent(context, LocationTrackingService::class.java).apply {
            action = LocationTrackingService.ACTION_START
            putExtra(LocationTrackingService.EXTRA_WORKOUT_ID, workout.id)
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    fun stopGpsRun(context: Context) {
        val intent = Intent(context, LocationTrackingService::class.java).apply {
            action = LocationTrackingService.ACTION_STOP
        }
        context.startService(intent)
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
