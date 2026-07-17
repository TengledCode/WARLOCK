package com.example.warlock.ui.screens

import androidx.compose.foundation.background
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import com.example.warlock.theme.BubbleHeader
import com.example.warlock.theme.GlassCard
import com.example.warlock.theme.WarlockBackground
import com.example.warlock.ui.viewmodels.TodoViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoScreen(
    viewModel: TodoViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()

    var showAddListDialog by remember { mutableStateOf(false) }
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var showAddSubtaskDialog by remember { mutableStateOf(false) }

    var newListName by remember { mutableStateOf("") }
    
    var newTaskTitle by remember { mutableStateOf("") }
    var newTaskDesc by remember { mutableStateOf("") }
    var newTaskPriority by remember { mutableStateOf("MEDIUM") }
    var newTaskDaysOffset by remember { mutableStateOf("0") } // Days offset for due date

    var newSubtaskTitle by remember { mutableStateOf("") }

    val expandedListIds by viewModel.expandedListIds.collectAsState()
    var activeListIdForAdding by remember { mutableStateOf<Int?>(null) }

    val fadeAlpha = remember(state.selectedTask) { Animatable(0f) }
    val scaleVal = remember(state.selectedTask) { Animatable(0.97f) }

    LaunchedEffect(state.selectedTask) {
        launch {
            fadeAlpha.animateTo(1f, animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing))
        }
        launch {
            scaleVal.animateTo(1f, animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing))
        }
    }

    if (state.selectedTask != null) {
        BackHandler {
            viewModel.selectTask(null)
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

            // If a task is selected, show its subtask view (Drilldown)
            if (state.selectedTask != null) {
                val task = state.selectedTask!!
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = fadeAlpha.value
                            scaleX = scaleVal.value
                            scaleY = scaleVal.value
                        }
                ) {
                    Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.selectTask(null) }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.primary)
                    }
                    Text(
                        text = "Task details",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text(text = task.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (task.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = task.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            val priorityColor = when (task.priority) {
                                "HIGH" -> Color(0xFFF44336)
                                "MEDIUM" -> Color(0xFFFFEB3B)
                                else -> Color(0xFF4CAF50)
                            }
                            Text(text = "Priority: ${task.priority}", color = priorityColor, fontWeight = FontWeight.Bold)
                            
                            task.dueDate?.let { due ->
                                val dateStr = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(due))
                                Text(text = "Due: $dateStr", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Subtask Checklist", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = { showAddSubtaskDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Add Subtask", tint = MaterialTheme.colorScheme.secondary)
                    }
                }

                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(state.subtasks) { sub ->
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            cornerRadius = 12.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Checkbox(
                                        checked = sub.isCompleted,
                                        onCheckedChange = { viewModel.toggleSubtask(sub) }
                                    )
                                    Text(
                                        text = sub.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.padding(start = 8.dp)
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteSubtask(sub) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Subtask", tint = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f))
                                }
                            }
                        }
                    }
                    item {
                        Spacer(modifier = Modifier.height(100.dp))
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = fadeAlpha.value
                        scaleX = scaleVal.value
                        scaleY = scaleVal.value
                    }
            ) {
                // NORMAL LIST OF LISTS VIEW
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BubbleHeader(text = "To-do Lists")
                    IconButton(onClick = { showAddListDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Add List", tint = MaterialTheme.colorScheme.primary)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                state.errorMessage?.let { err ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = err, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.weight(1f))
                            TextButton(onClick = { viewModel.clearError() }) {
                                Text("Dismiss", color = MaterialTheme.colorScheme.onErrorContainer)
                            }
                        }
                    }
                }

                if (state.lists.isEmpty()) {
                    Text(
                        text = "No to-do lists created. Tap '+' above to get started.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        state.lists.forEach { list ->
                            val isExpanded = expandedListIds.contains(list.id)

                            item(key = "list_${list.id}") {
                                GlassCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clickable { viewModel.toggleListExpanded(list.id) },
                                    cornerRadius = 16.dp
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                contentDescription = if (isExpanded) "Collapse" else "Expand",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .padding(end = 4.dp)
                                            )
                                            val tasksCount = (state.tasksMap[list.id] ?: emptyList()).count { !it.isCompleted }
                                            Text(
                                                text = "${list.name} ($tasksCount)",
                                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "Add Task",
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clickable {
                                                        activeListIdForAdding = list.id
                                                        showAddTaskDialog = true
                                                    }
                                            )
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete List",
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clickable { viewModel.deleteList(list) }
                                            )
                                        }
                                    }
                                }
                            }

                            if (isExpanded) {
                                 val tasksList = (state.tasksMap[list.id] ?: emptyList())
                                     .sortedWith(compareBy({ it.isCompleted }, { it.id }))

                                item(key = "list_header_${list.id}") {
                                    Text(
                                        text = "Tasks in ${list.name}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
                                    )
                                }

                                if (tasksList.isEmpty()) {
                                    item(key = "list_empty_${list.id}") {
                                        Text(
                                            text = "No tasks in this list. Tap '+' to add tasks.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp)
                                        )
                                    }
                                } else {
                                    items(tasksList, key = { "task_${it.id}" }) { task ->
                                        val priorityColor = when (task.priority) {
                                            "HIGH" -> Color(0xFFF44336)
                                            "MEDIUM" -> Color(0xFFFFEB3B)
                                            else -> Color(0xFF4CAF50)
                                        }

                                        val isCompleted = task.isCompleted
                                        val scale = if (isCompleted) 0.97f else 1.0f
                                        val borderAlpha = if (isCompleted) 0.02f else 0.08f
                                        val cardBgColor = if (isCompleted) {
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.25f)
                                        } else {
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
                                        }
                                        val contentAlpha = if (isCompleted) 0.45f else 1.0f

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 20.dp, vertical = 4.dp)
                                                .scale(scale)
                                                .clip(RoundedCornerShape(24.dp))
                                                .background(cardBgColor)
                                                .border(
                                                    width = 1.dp,
                                                    brush = Brush.linearGradient(
                                                        colors = listOf(
                                                            Color.White.copy(alpha = borderAlpha),
                                                            Color.White.copy(alpha = borderAlpha * 0.5f)
                                                        )
                                                    ),
                                                    shape = RoundedCornerShape(24.dp)
                                                )
                                                .clickable { viewModel.selectTask(task) }
                                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                        ) {
                                            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Checkbox(
                                                            checked = task.isCompleted,
                                                            onCheckedChange = { viewModel.toggleTask(task) }
                                                        )
                                                        Column(modifier = Modifier.padding(start = 8.dp)) {
                                                            Text(
                                                                text = task.title,
                                                                style = MaterialTheme.typography.bodyLarge,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = LocalContentColor.current
                                                            )
                                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                                Surface(
                                                                    color = priorityColor.copy(alpha = contentAlpha),
                                                                    modifier = Modifier
                                                                        .size(8.dp)
                                                                        .clip(RoundedCornerShape(4.dp))
                                                                ) {}
                                                                task.dueDate?.let { due ->
                                                                    Spacer(modifier = Modifier.width(6.dp))
                                                                    val dateStr = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(due))
                                                                    Text(
                                                                        text = "Due: $dateStr",
                                                                        style = MaterialTheme.typography.bodyMedium,
                                                                        color = LocalContentColor.current.copy(alpha = 0.6f)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                    IconButton(onClick = { viewModel.deleteTask(task) }) {
                                                        Icon(
                                                            Icons.Default.Delete,
                                                            contentDescription = "Delete Task",
                                                            tint = MaterialTheme.colorScheme.tertiary.copy(alpha = if (isCompleted) 0.3f else 0.7f)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                item(key = "list_divider_${list.id}") {
                                    Spacer(modifier = Modifier.height(8.dp))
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
    }
}

    // Add List Dialog
    if (showAddListDialog) {
        AlertDialog(
            onDismissRequest = { showAddListDialog = false },
            title = { Text("Create To-Do List") },
            text = {
                TextField(
                    value = newListName,
                    onValueChange = { newListName = it },
                    placeholder = { Text("e.g. Work, Personal, House Chores") }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newListName.isNotBlank()) {
                            viewModel.addList(newListName)
                            newListName = ""
                            showAddListDialog = false
                        }
                    }
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddListDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Add Task Dialog
    if (showAddTaskDialog) {
        AlertDialog(
            onDismissRequest = { showAddTaskDialog = false },
            title = { Text("Add Task") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(
                        value = newTaskTitle,
                        onValueChange = { newTaskTitle = it },
                        label = { Text("Task Title") }
                    )
                    TextField(
                        value = newTaskDesc,
                        onValueChange = { newTaskDesc = it },
                        label = { Text("Description") }
                    )
                    Text(text = "Priority", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("HIGH", "MEDIUM", "LOW").forEach { prio ->
                            val isSel = newTaskPriority == prio
                            FilterChip(
                                selected = isSel,
                                onClick = { newTaskPriority = prio },
                                label = { Text(prio) }
                            )
                        }
                    }
                    TextField(
                        value = newTaskDaysOffset,
                        onValueChange = { newTaskDaysOffset = it },
                        label = { Text("Days until due (0 for today)") }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newTaskTitle.isNotBlank() && activeListIdForAdding != null) {
                            val offsetDays = newTaskDaysOffset.toLongOrNull() ?: 0L
                            val dueTime = if (offsetDays >= 0) {
                                System.currentTimeMillis() + (offsetDays * 86400000)
                            } else null

                            viewModel.addTask(
                                activeListIdForAdding!!,
                                newTaskTitle,
                                newTaskDesc,
                                newTaskPriority,
                                dueTime
                            )
                            // Reset
                            newTaskTitle = ""
                            newTaskDesc = ""
                            newTaskPriority = "MEDIUM"
                            newTaskDaysOffset = "0"
                            showAddTaskDialog = false
                        }
                    }
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddTaskDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Add Subtask Dialog
    if (showAddSubtaskDialog) {
        AlertDialog(
            onDismissRequest = { showAddSubtaskDialog = false },
            title = { Text("Add Subtask") },
            text = {
                TextField(
                    value = newSubtaskTitle,
                    onValueChange = { newSubtaskTitle = it },
                    placeholder = { Text("e.g. Write section 1, review formatting") }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newSubtaskTitle.isNotBlank()) {
                            viewModel.addSubtask(newSubtaskTitle)
                            newSubtaskTitle = ""
                            showAddSubtaskDialog = false
                        }
                    }
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddSubtaskDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
