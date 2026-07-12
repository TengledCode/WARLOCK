package com.example.warlock.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.warlock.data.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class CategoryBudgetStatus(
    val category: String,
    val limitAmount: Double,
    val spentAmount: Double
)

data class FinanceUiState(
    val transactions: List<FinanceTransactionEntity> = emptyList(),
    val budgets: List<FinanceBudgetEntity> = emptyList(),
    val categoryBudgets: List<CategoryBudgetStatus> = emptyList(),
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val balance: Double = 0.0,
    val currentMonthYear: String = "",
    val errorMessage: String? = null
)

class FinanceViewModel(
    private val repository: FinanceRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FinanceUiState())
    val uiState = _uiState.asStateFlow()

    private val _selectedMonthYear = MutableStateFlow("")

    init {
        // Default to current month-year
        val current = SimpleDateFormat("MM-yyyy", Locale.getDefault()).format(Date())
        _selectedMonthYear.value = current

        val transactionsFlow = repository.getAllTransactions()

        @OptIn(ExperimentalCoroutinesApi::class)
        val budgetsFlow = _selectedMonthYear
            .flatMapLatest { my -> repository.getBudgetsForMonth(my) }

        combine(transactionsFlow, budgetsFlow, _selectedMonthYear) { transactions, budgets, monthYear ->
            // Filter transactions for this month/year to calculate spent per category
            val cal = Calendar.getInstance()
            val (targetMonthStr, targetYearStr) = monthYear.split("-")
            val targetMonth = targetMonthStr.toInt() - 1 // 0-based
            val targetYear = targetYearStr.toInt()

            var totalInc = 0.0
            var totalExp = 0.0
            val spentMap = mutableMapOf<String, Double>()

            transactions.forEach { tx ->
                val txCal = Calendar.getInstance().apply { timeInMillis = tx.date }
                if (txCal.get(Calendar.MONTH) == targetMonth && txCal.get(Calendar.YEAR) == targetYear) {
                    if (tx.type == "INCOME") {
                        totalInc += tx.amount
                    } else {
                        totalExp += tx.amount
                        spentMap[tx.category] = (spentMap[tx.category] ?: 0.0) + tx.amount
                    }
                }
            }

            // Create CategoryBudgetStatus objects
            val categoryBudgetStatuses = budgets.map { b ->
                CategoryBudgetStatus(
                    category = b.category,
                    limitAmount = b.limitAmount,
                    spentAmount = spentMap[b.category] ?: 0.0
                )
            }

            FinanceUiState(
                transactions = transactions,
                budgets = budgets,
                categoryBudgets = categoryBudgetStatuses,
                totalIncome = totalInc,
                totalExpense = totalExp,
                balance = totalInc - totalExp,
                currentMonthYear = monthYear
            )
        }.onEach {
            _uiState.value = it
        }.launchIn(viewModelScope)
    }

    fun setMonthYear(monthYear: String) {
        if (monthYear.matches(Regex("\\d{2}-\\d{4}"))) {
            _selectedMonthYear.value = monthYear
            _uiState.update { it.copy(currentMonthYear = monthYear, errorMessage = null) }
        } else {
            _uiState.update { it.copy(errorMessage = "MonthYear must be in MM-YYYY format") }
        }
    }

    fun addTransaction(amount: Double, type: String, category: String, description: String, date: Long) {
        viewModelScope.launch {
            try {
                repository.insertTransaction(amount, type, category, description, date)
                _uiState.update { it.copy(errorMessage = null) }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message) }
            }
        }
    }

    fun deleteTransaction(transaction: FinanceTransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
        }
    }

    fun addBudget(category: String, limitAmount: Double) {
        val monthYear = _selectedMonthYear.value
        viewModelScope.launch {
            try {
                repository.insertBudget(category, limitAmount, monthYear)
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
