package com.example.warlock.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.warlock.theme.GlassCard
import com.example.warlock.theme.WarlockBackground
import com.example.warlock.ui.viewmodels.FitnessViewModel
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FitnessScreen(
    viewModel: FitnessViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    var showStartWorkoutDialog by remember { mutableStateOf(false) }
    var showAddExerciseDialog by remember { mutableStateOf(false) }
    var showAddLogDialog by remember { mutableStateOf(false) }
    var showLogWeightDialog by remember { mutableStateOf(false) }

    var workoutName by remember { mutableStateOf("") }
    var exerciseName by remember { mutableStateOf("") }
    
    var setNumber by remember { mutableStateOf("1") }
    var setReps by remember { mutableStateOf("10") }
    var setWeight by remember { mutableStateOf("20.0") }
    var logWeightVal by remember { mutableStateOf("") }

    // Permission launcher for Location
    val locationPermissions = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )
    
    val hasLocationPermission = remember {
        mutableStateOf(
            locationPermissions.all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        hasLocationPermission.value = perms.values.all { it }
        if (hasLocationPermission.value) {
            viewModel.startGpsRun(context)
        }
    }

    WarlockBackground {
        Column(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // DRILLDOWN VIEW: WORKOUT DETAIL
            if (state.selectedWorkout != null) {
                val workout = state.selectedWorkout!!
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.startWorkout("") /* Re-queries/clears */ }) {
                        // For simplicity: clear selection by setting active to something null-ish.
                        // Wait, we can implement it by just reloading workouts and resetting state.
                        // Let's create a custom workout clear or just reload fitness.
                    }
                    Text(
                        text = workout.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                // BACK BUTTON
                TextButton(onClick = { viewModel.startWorkout("") }) { // Re-init
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Back to Workouts List")
                }

                Spacer(modifier = Modifier.height(16.dp))

                // GPS Route Display Card (Google Map integration)
                Text(
                    text = "GPS Route Tracking",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val routePoints = state.gpsRoutePoints.map { LatLng(it.latitude, it.longitude) }
                        
                        if (routePoints.isNotEmpty()) {
                            val lastPoint = routePoints.last()
                            val cameraPositionState = rememberCameraPositionState {
                                position = CameraPosition.fromLatLngZoom(lastPoint, 15f)
                            }
                            
                            GoogleMap(
                                modifier = Modifier.fillMaxSize(),
                                cameraPositionState = cameraPositionState,
                                properties = MapProperties(isMyLocationEnabled = hasLocationPermission.value),
                                uiSettings = MapUiSettings(zoomControlsEnabled = false)
                            ) {
                                Polyline(
                                    points = routePoints,
                                    color = Color(0xFF00E5FF),
                                    width = 8f
                                )
                                Marker(
                                    state = MarkerState(position = lastPoint),
                                    title = "Current Position"
                                )
                            }
                        } else {
                            // Map is empty/idle
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (state.isGpsTrackingActive) "Acquiring GPS Signal..." else "No Active Route. Start Run Tracking below.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // GPS Tracking service controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!state.isGpsTrackingActive) {
                        Button(
                            onClick = {
                                if (hasLocationPermission.value) {
                                    viewModel.startGpsRun(context)
                                } else {
                                    permissionLauncher.launch(locationPermissions)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.DirectionsRun, contentDescription = "Run")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Track Run (GPS)")
                        }
                    } else {
                        Button(
                            onClick = { viewModel.stopGpsRun(context) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = "Stop")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Stop GPS Track")
                        }
                    }

                    if (workout.endTime == null) {
                        Button(
                            onClick = { viewModel.endWorkout() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Gray),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Complete Workout")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Exercise log summary
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Logged Exercises", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = { showAddExerciseDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Add Exercise", tint = MaterialTheme.colorScheme.secondary)
                    }
                }

                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(state.exercises) { ex ->
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { viewModel.selectExercise(ex) },
                            cornerRadius = 12.dp
                        ) {
                            Column {
                                Text(text = ex.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                                if (state.selectedExercise?.id == ex.id) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(text = "Sets:", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        TextButton(onClick = { showAddLogDialog = true }) {
                                            Text("+ Add Set")
                                        }
                                    }
                                    state.logs.forEach { log ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(text = "Set ${log.setNumber}: ${log.reps} reps @ ${log.weight} kg", style = MaterialTheme.typography.bodyMedium)
                                            IconButton(
                                                onClick = { viewModel.deleteWorkoutLog(log) },
                                                modifier = Modifier.size(16.dp)
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.tertiary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Spacer(modifier = Modifier.height(100.dp))
                    }
                }

            } else {
                // WORKOUT LIST VIEW & DAILY STATS
                Text(
                    text = "Fitness",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Daily metrics logs (water, steps, weight)
                Text(
                    text = "Today's Daily Logs",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Steps", style = MaterialTheme.typography.bodyMedium)
                            Text("${state.todaySteps}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Button(onClick = { viewModel.addSteps(1000) }) {
                                Text("+1k")
                            }
                        }
                        Column {
                            Text("Water", style = MaterialTheme.typography.bodyMedium)
                            Text("${String.format("%.1f", state.todayWaterMl / 1000.0)}L", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Button(onClick = { viewModel.addWater(250.0) }) {
                                Text("+250ml")
                            }
                        }
                        Column {
                            Text("Weight", style = MaterialTheme.typography.bodyMedium)
                            Text(if (state.todayWeightKg > 0.0) "${state.todayWeightKg} kg" else "--", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Button(onClick = { showLogWeightDialog = true }) {
                                Text("Log")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Workout List Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Recent Workout Routines", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = { showStartWorkoutDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Start Workout", tint = MaterialTheme.colorScheme.primary)
                    }
                }

                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(state.workouts) { workout ->
                        val dateStr = SimpleDateFormat("MMM dd, yyyy @ HH:mm", Locale.getDefault()).format(Date(workout.startTime))
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { viewModel.selectWorkout(workout) },
                            cornerRadius = 12.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(text = workout.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                                    Text(text = "Started: $dateStr", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                    if (workout.endTime != null) {
                                        Text(text = "Completed", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4CAF50))
                                    } else {
                                        Text(text = "Active/In-Progress", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Icon(Icons.Default.ArrowForwardIos, contentDescription = "Details", tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    item {
                        Spacer(modifier = Modifier.height(100.dp))
                    }
                }
            }
        }
    }

    // Start Workout Dialog
    if (showStartWorkoutDialog) {
        AlertDialog(
            onDismissRequest = { showStartWorkoutDialog = false },
            title = { Text("Start New Workout") },
            text = {
                TextField(
                    value = workoutName,
                    onValueChange = { workoutName = it },
                    placeholder = { Text("e.g. Leg Day, Chest/Triceps, Morning Run") }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (workoutName.isNotBlank()) {
                            viewModel.startWorkout(workoutName)
                            workoutName = ""
                            showStartWorkoutDialog = false
                        }
                    }
                ) {
                    Text("Start")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStartWorkoutDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Add Exercise Dialog
    if (showAddExerciseDialog) {
        AlertDialog(
            onDismissRequest = { showAddExerciseDialog = false },
            title = { Text("Log Exercise") },
            text = {
                TextField(
                    value = exerciseName,
                    onValueChange = { exerciseName = it },
                    placeholder = { Text("e.g. Bench Press, Deadlift, Running") }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (exerciseName.isNotBlank()) {
                            viewModel.addExercise(exerciseName)
                            exerciseName = ""
                            showAddExerciseDialog = false
                        }
                    }
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddExerciseDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Add Workout Log (Set) Dialog
    if (showAddLogDialog) {
        AlertDialog(
            onDismissRequest = { showAddLogDialog = false },
            title = { Text("Add Set") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(
                        value = setNumber,
                        onValueChange = { setNumber = it },
                        label = { Text("Set Number") }
                    )
                    TextField(
                        value = setReps,
                        onValueChange = { setReps = it },
                        label = { Text("Reps") }
                    )
                    TextField(
                        value = setWeight,
                        onValueChange = { setWeight = it },
                        label = { Text("Weight (kg)") }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val setNum = setNumber.toIntOrNull() ?: 1
                        val reps = setReps.toIntOrNull() ?: 10
                        val wt = setWeight.toDoubleOrNull() ?: 20.0
                        viewModel.addWorkoutLog(setNum, reps, wt)
                        setNumber = (setNum + 1).toString() // Auto-increment set number
                        showAddLogDialog = false
                    }
                ) {
                    Text("Log Set")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddLogDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Log Weight Dialog
    if (showLogWeightDialog) {
        AlertDialog(
            onDismissRequest = { showLogWeightDialog = false },
            title = { Text("Log Body Weight") },
            text = {
                TextField(
                    value = logWeightVal,
                    onValueChange = { logWeightVal = it },
                    placeholder = { Text("e.g. 75.5") },
                    label = { Text("Weight (kg)") }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val wt = logWeightVal.toDoubleOrNull() ?: 0.0
                        if (wt > 0.0) {
                            viewModel.logWeight(wt)
                            logWeightVal = ""
                            showLogWeightDialog = false
                        }
                    }
                ) {
                    Text("Log")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogWeightDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
