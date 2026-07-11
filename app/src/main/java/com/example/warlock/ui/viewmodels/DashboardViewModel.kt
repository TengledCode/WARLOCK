package com.example.warlock.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.warlock.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class DashboardCategoryBudget(
    val category: String,
    val limitAmount: Double,
    val spentAmount: Double
)

data class DashboardUiState(
    val dateString: String = "",
    val steps: Int = 0,
    val waterMl: Double = 0.0,
    val weightKg: Double = 0.0,
    val incompleteTasksCount: Int = 0,
    val shoppingItemsCount: Int = 0,
    val totalIncomeMonth: Double = 0.0,
    val totalExpenseMonth: Double = 0.0,
    val monthlyBudgetLimit: Double = 0.0,
    val categoryBudgets: List<DashboardCategoryBudget> = emptyList()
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
            
            val cal = Calendar.getInstance()
            val currentMonth = cal.get(Calendar.MONTH)
            val currentYear = cal.get(Calendar.YEAR)

            var monthIncome = 0.0
            var monthExpense = 0.0
            val spentMap = mutableMapOf<String, Double>()

            transactions.forEach { tx ->
                val txCal = Calendar.getInstance().apply { timeInMillis = tx.date }
                if (txCal.get(Calendar.MONTH) == currentMonth && txCal.get(Calendar.YEAR) == currentYear) {
                    if (tx.type == "INCOME") {
                        monthIncome += tx.amount
                    } else {
                        monthExpense += tx.amount
                        val currentSpent = spentMap[tx.category] ?: 0.0
                        spentMap[tx.category] = currentSpent + tx.amount
                    }
                }
            }

            // Total budget limits
            val totalBudgetLimit = budgets.sumOf { it.limitAmount }

            // Dynamic Category Budgets
            val categoryBudgetsList = budgets.map { b ->
                DashboardCategoryBudget(
                    category = b.category,
                    limitAmount = b.limitAmount,
                    spentAmount = spentMap[b.category] ?: 0.0
                )
            }

            DashboardUiState(
                dateString = today,
                steps = metric?.steps ?: 0,
                waterMl = metric?.waterMl ?: 0.0,
                weightKg = metric?.weightKg ?: 0.0,
                incompleteTasksCount = todoLists.size,
                shoppingItemsCount = shopLists.size,
                totalIncomeMonth = monthIncome,
                totalExpenseMonth = monthExpense,
                monthlyBudgetLimit = totalBudgetLimit,
                categoryBudgets = categoryBudgetsList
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
