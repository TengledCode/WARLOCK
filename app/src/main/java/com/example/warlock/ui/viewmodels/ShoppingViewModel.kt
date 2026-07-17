package com.example.warlock.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.warlock.data.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ShoppingUiState(
    val lists: List<ShoppingListEntity> = emptyList(),
    val itemsMap: Map<Int, List<ShoppingItemEntity>> = emptyMap(),
    val errorMessage: String? = null
)

class ShoppingViewModel(
    private val repository: ShoppingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShoppingUiState())
    val uiState = _uiState.asStateFlow()

    private val _expandedListIds = MutableStateFlow<Set<Int>>(emptySet())
    val expandedListIds = _expandedListIds.asStateFlow()

    init {
        // Collect shopping lists reactively
        repository.getAllLists()
            .onEach { lists ->
                _uiState.update { it.copy(lists = lists) }
            }
            .launchIn(viewModelScope)

        // Reactively fetch items for all lists
        @OptIn(ExperimentalCoroutinesApi::class)
        repository.getAllLists()
            .flatMapLatest { lists ->
                if (lists.isEmpty()) {
                    flowOf(emptyMap())
                } else {
                    val flows = lists.map { list ->
                        repository.getItemsForList(list.id).map { list.id to it }
                    }
                    combine(flows) { pairs ->
                        pairs.toMap()
                    }
                }
            }
            .onEach { itemsMap ->
                _uiState.update { it.copy(itemsMap = itemsMap) }
            }
            .launchIn(viewModelScope)
    }

    fun addList(name: String) {
        viewModelScope.launch {
            try {
                repository.insertList(name)
                _uiState.update { it.copy(errorMessage = null) }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message) }
            }
        }
    }

    fun deleteList(list: ShoppingListEntity) {
        viewModelScope.launch {
            repository.deleteList(list)
        }
    }

    fun addItem(listId: Int, name: String, quantity: Double, unit: String, estimatedPrice: Double) {
        viewModelScope.launch {
            try {
                repository.insertItem(listId, name, quantity, unit, estimatedPrice)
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

    fun toggleListExpanded(listId: Int) {
        _expandedListIds.update { if (it.contains(listId)) it - listId else it + listId }
    }

    fun expandList(listId: Int) {
        _expandedListIds.update { it + listId }
    }

    fun collapseAll() {
        _expandedListIds.update { emptySet() }
    }

    fun updateItem(item: ShoppingItemEntity) {
        viewModelScope.launch {
            try {
                repository.updateItem(item)
                _uiState.update { it.copy(errorMessage = null) }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message) }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
