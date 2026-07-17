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
    val todoLists: List<TodoListEntity> = emptyList(),
    val shoppingLists: List<ShoppingListEntity> = emptyList(),
    val todoTaskCounts: Map<Int, Int> = emptyMap(),
    val shoppingItemCounts: Map<Int, Int> = emptyMap(),
    val todoListPriorities: Map<Int, String?> = emptyMap(),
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
        val shoppingItemsFlow = shoppingRepo.getAllItems()
        val todoTasksFlow = todoRepo.getAllTasks()
 
        combine(
            dailyMetricFlow,
            shoppingListsFlow,
            todoListsFlow,
            transactionsFlow,
            budgetsFlow,
            shoppingItemsFlow,
            todoTasksFlow
        ) { args ->
            val metric = args[0] as FitnessDailyMetricEntity?
            val shopLists = args[1] as List<ShoppingListEntity>
            val todoLists = args[2] as List<TodoListEntity>
            val transactions = args[3] as List<FinanceTransactionEntity>
            val budgets = args[4] as List<FinanceBudgetEntity>
            val shopItems = args[5] as List<ShoppingItemEntity>
            val todoTasks = args[6] as List<TodoTaskEntity>
            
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

            val todoTaskCounts = todoLists.associate { list ->
                list.id to todoTasks.count { it.listId == list.id && !it.isCompleted }
            }
            val shopItemCounts = shopLists.associate { list ->
                list.id to shopItems.count { it.listId == list.id && !it.isCompleted }
            }
            val todoListPriorities = todoLists.associate { list ->
                val listTasks = todoTasks.filter { it.listId == list.id }
                val activeTasks = listTasks.filter { !it.isCompleted }
                val priority = if (listTasks.isEmpty()) {
                    null
                } else if (activeTasks.isNotEmpty()) {
                    if (activeTasks.any { it.priority == "HIGH" }) "HIGH"
                    else if (activeTasks.any { it.priority == "MEDIUM" }) "MEDIUM"
                    else "LOW"
                } else {
                    null
                }
                list.id to priority
            }

            DashboardUiState(
                dateString = today,
                steps = metric?.steps ?: 0,
                waterMl = metric?.waterMl ?: 0.0,
                weightKg = metric?.weightKg ?: 0.0,
                todoLists = todoLists,
                shoppingLists = shopLists,
                todoTaskCounts = todoTaskCounts,
                shoppingItemCounts = shopItemCounts,
                todoListPriorities = todoListPriorities,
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
