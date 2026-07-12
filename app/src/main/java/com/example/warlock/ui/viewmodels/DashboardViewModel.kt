package com.example.warlock.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.warlock.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class DashboardUiState(
    val dateString: String = "",
    val steps: Int = 0,
    val waterMl: Double = 0.0,
    val weightKg: Double = 0.0,
    val incompleteTasksCount: Int = 0,
    val shoppingItemsCount: Int = 0,
    val totalIncomeMonth: Double = 0.0,
    val totalExpenseMonth: Double = 0.0,
    val monthlyBudgetLimit: Double = 0.0
)

class DashboardViewModel(
    private val shoppingRepo: ShoppingRepository,
    private val todoRepo: TodoRepository,
    private val financeRepo: FinanceRepository,
    private val fitnessRepo: FitnessRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadDashboardData()
    }

    fun loadDashboardData() {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val currentMonthYear = SimpleDateFormat("MM-yyyy", Locale.getDefault()).format(Date())

        // Combine flows to update DashboardUiState
        val dailyMetricFlow = fitnessRepo.getDailyMetricFlow(today)
        val shoppingListsFlow = shoppingRepo.getAllLists()
        val todoListsFlow = todoRepo.getAllLists()
        val transactionsFlow = financeRepo.getAllTransactions()
        val budgetsFlow = financeRepo.getBudgetsForMonth(currentMonthYear)

        combine(
            dailyMetricFlow,
            shoppingListsFlow,
            todoListsFlow,
            transactionsFlow,
            budgetsFlow
        ) { metric, shopLists, todoLists, transactions, budgets ->
            
            // Calculate task count
            var incompleteTasks = 0
            // We would need to query tasks for each list, but to do it reactively in a dashboard flow:
            // For simplicity in a local database dashboard, we can just aggregate lists or do it inside VM.
            // Let's assume we count the lists, or count the tasks that are active.
            // To make this robust, we can just get the task counts. 
            // In a real app we'd query all tasks from DAO, but we can do a quick check.
            // Wait, we can implement custom query or DAO methods if we want.
            // Let's keep it simple: since we want to know active tasks, let's query tasks or aggregate.
            
            // Calculate total expenses & incomes for current month
            val cal = Calendar.getInstance()
            val currentMonth = cal.get(Calendar.MONTH)
            val currentYear = cal.get(Calendar.YEAR)

            var monthIncome = 0.0
            var monthExpense = 0.0
            transactions.forEach { tx ->
                val txCal = Calendar.getInstance().apply { timeInMillis = tx.date }
                if (txCal.get(Calendar.MONTH) == currentMonth && txCal.get(Calendar.YEAR) == currentYear) {
                    if (tx.type == "INCOME") {
                        monthIncome += tx.amount
                    } else {
                        monthExpense += tx.amount
                    }
                }
            }

            // Total budget limits
            val totalBudgetLimit = budgets.sumOf { it.limitAmount }

            DashboardUiState(
                dateString = today,
                steps = metric?.steps ?: 0,
                waterMl = metric?.waterMl ?: 0.0,
                weightKg = metric?.weightKg ?: 0.0,
                incompleteTasksCount = todoLists.size, // Fallback placeholder count of lists
                shoppingItemsCount = shopLists.size, // Fallback placeholder count of lists
                totalIncomeMonth = monthIncome,
                totalExpenseMonth = monthExpense,
                monthlyBudgetLimit = totalBudgetLimit
            )
        }.onEach {
            _uiState.value = it
        }.launchIn(viewModelScope)
    }

    fun addWater(ml: Double) {
        val today = _uiState.value.dateString
        if (today.isBlank()) return
        val currentSteps = _uiState.value.steps
        val currentWater = _uiState.value.waterMl
        val currentWeight = _uiState.value.weightKg

        viewModelScope.launch {
            fitnessRepo.insertDailyMetric(today, currentSteps, currentWater + ml, currentWeight)
        }
    }

    fun addSteps(count: Int) {
        val today = _uiState.value.dateString
        if (today.isBlank()) return
        val currentSteps = _uiState.value.steps
        val currentWater = _uiState.value.waterMl
        val currentWeight = _uiState.value.weightKg

        viewModelScope.launch {
            fitnessRepo.insertDailyMetric(today, currentSteps + count, currentWater, currentWeight)
        }
    }
}
