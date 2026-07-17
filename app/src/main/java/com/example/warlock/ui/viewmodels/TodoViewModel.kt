package com.example.warlock.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.warlock.data.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class TodoUiState(
    val lists: List<TodoListEntity> = emptyList(),
    val selectedList: TodoListEntity? = null,
    val tasksMap: Map<Int, List<TodoTaskEntity>> = emptyMap(),
    val selectedTask: TodoTaskEntity? = null,
    val subtasks: List<TodoSubtaskEntity> = emptyList(),
    val errorMessage: String? = null
)

class TodoViewModel(
    private val repository: TodoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TodoUiState())
    val uiState = _uiState.asStateFlow()

    private val _expandedListIds = MutableStateFlow<Set<Int>>(emptySet())
    val expandedListIds = _expandedListIds.asStateFlow()

    private val _selectedListId = MutableStateFlow<Int?>(null)
    private val _selectedTaskId = MutableStateFlow<Int?>(null)

    init {
        // Collect todo lists
        repository.getAllLists()
            .onEach { lists ->
                _uiState.update { it.copy(lists = lists) }
                if (_selectedListId.value == null && lists.isNotEmpty()) {
                    selectList(lists[0])
                }
            }
            .launchIn(viewModelScope)

        // Reactively fetch tasks for all lists
        @OptIn(ExperimentalCoroutinesApi::class)
        repository.getAllLists()
            .flatMapLatest { lists ->
                if (lists.isEmpty()) {
                    flowOf(emptyMap())
                } else {
                    val flows = lists.map { list ->
                        repository.getTasksForList(list.id).map { list.id to it }
                    }
                    combine(flows) { pairs ->
                        pairs.toMap()
                    }
                }
            }
            .onEach { tasksMap ->
                _uiState.update { it.copy(tasksMap = tasksMap) }
            }
            .launchIn(viewModelScope)

        // Fetch subtasks reactively when selected task changes
        @OptIn(ExperimentalCoroutinesApi::class)
        _selectedTaskId
            .flatMapLatest { taskId ->
                if (taskId != null) repository.getSubtasksForTask(taskId) else flowOf(emptyList())
            }
            .onEach { subtasks ->
                _uiState.update { it.copy(subtasks = subtasks) }
            }
            .launchIn(viewModelScope)
    }

    fun selectList(list: TodoListEntity) {
        _selectedListId.value = list.id
        _uiState.update { it.copy(selectedList = list, selectedTask = null, subtasks = emptyList(), errorMessage = null) }
        _selectedTaskId.value = null
    }

    fun selectTask(task: TodoTaskEntity?) {
        _selectedTaskId.value = task?.id
        _uiState.update { it.copy(selectedTask = task, errorMessage = null) }
    }

    fun addList(name: String) {
        viewModelScope.launch {
            try {
                val newId = repository.insertList(name)
                selectList(TodoListEntity(id = newId.toInt(), name = name.trim()))
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message) }
            }
        }
    }

    fun deleteList(list: TodoListEntity) {
        viewModelScope.launch {
            repository.deleteList(list)
            if (_selectedListId.value == list.id) {
                _selectedListId.value = null
                _selectedTaskId.value = null
                _uiState.update { it.copy(selectedList = null, selectedTask = null, subtasks = emptyList()) }
            }
        }
    }

    fun addTask(listId: Int, title: String, description: String, priority: String, dueDate: Long?) {
        viewModelScope.launch {
            try {
                repository.insertTask(listId, title, description, priority, dueDate)
                _uiState.update { it.copy(errorMessage = null) }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message) }
            }
        }
    }

    fun toggleTask(task: TodoTaskEntity) {
        viewModelScope.launch {
            repository.toggleTaskCompleted(task)
            if (_uiState.value.selectedTask?.id == task.id) {
                _uiState.update { it.copy(selectedTask = task.copy(isCompleted = !task.isCompleted)) }
            }
        }
    }

    fun deleteTask(task: TodoTaskEntity) {
        viewModelScope.launch {
            repository.deleteTask(task)
            if (_selectedTaskId.value == task.id) {
                selectTask(null)
            }
        }
    }

    fun addSubtask(title: String) {
        val taskId = _selectedTaskId.value ?: return
        viewModelScope.launch {
            try {
                repository.insertSubtask(taskId, title)
                _uiState.update { it.copy(errorMessage = null) }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message) }
            }
        }
    }

    fun toggleSubtask(subtask: TodoSubtaskEntity) {
        viewModelScope.launch {
            repository.toggleSubtaskCompleted(subtask)
        }
    }

    fun deleteSubtask(subtask: TodoSubtaskEntity) {
        viewModelScope.launch {
            repository.deleteSubtask(subtask)
        }
    }

    fun toggleListExpanded(listId: Int) {
        _expandedListIds.update { if (it.contains(listId)) it - listId else it + listId }
    }

    fun expandList(listId: Int) {
        _expandedListIds.update { it + listId }
    }

    fun collapseAll() {
        _expandedListIds.update { emptySet() }
        selectTask(null)
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
