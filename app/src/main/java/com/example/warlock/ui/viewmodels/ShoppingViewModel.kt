package com.example.warlock.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.warlock.data.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ShoppingUiState(
    val lists: List<ShoppingListEntity> = emptyList(),
    val selectedList: ShoppingListEntity? = null,
    val items: List<ShoppingItemEntity> = emptyList(),
    val errorMessage: String? = null
)

class ShoppingViewModel(
    private val repository: ShoppingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShoppingUiState())
    val uiState = _uiState.asStateFlow()

    private val _selectedListId = MutableStateFlow<Int?>(null)

    init {
        // Collect shopping lists
        repository.getAllLists()
            .onEach { lists ->
                _uiState.update { it.copy(lists = lists) }
                // Set default selected list if none selected
                if (_selectedListId.value == null && lists.isNotEmpty()) {
                    selectList(lists[0])
                }
            }
            .launchIn(viewModelScope)

        // Reactively fetch items when selectedListId changes
        @OptIn(ExperimentalCoroutinesApi::class)
        _selectedListId
            .filterNotNull()
            .flatMapLatest { listId -> repository.getItemsForList(listId) }
            .onEach { items ->
                _uiState.update { it.copy(items = items) }
            }
            .launchIn(viewModelScope)
    }

    fun selectList(list: ShoppingListEntity) {
        _selectedListId.value = list.id
        _uiState.update { it.copy(selectedList = list, errorMessage = null) }
    }

    fun addList(name: String) {
        viewModelScope.launch {
            try {
                val newId = repository.insertList(name)
                val newList = ShoppingListEntity(id = newId.toInt(), name = name.trim())
                selectList(newList)
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message) }
            }
        }
    }

    fun deleteList(list: ShoppingListEntity) {
        viewModelScope.launch {
            repository.deleteList(list)
            if (_selectedListId.value == list.id) {
                _selectedListId.value = null
                _uiState.update { it.copy(selectedList = null, items = emptyList()) }
            }
        }
    }

    fun addItem(name: String, quantity: Double, unit: String, estimatedPrice: Double, category: String) {
        val listId = _selectedListId.value ?: return
        viewModelScope.launch {
            try {
                repository.insertItem(listId, name, quantity, unit, estimatedPrice, category)
                _uiState.update { it.copy(errorMessage = null) }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message) }
            }
        }
    }

    fun toggleItem(item: ShoppingItemEntity) {
        viewModelScope.launch {
            repository.toggleItemCompleted(item)
        }
    }

    fun deleteItem(item: ShoppingItemEntity) {
        viewModelScope.launch {
            repository.deleteItem(item)
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
