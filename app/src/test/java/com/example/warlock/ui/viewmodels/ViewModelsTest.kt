package com.example.warlock.ui.viewmodels

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.warlock.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ViewModelsTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var db: WarlockDatabase
    private lateinit var shoppingRepo: ShoppingRepository
    private lateinit var todoRepo: TodoRepository
    private lateinit var financeRepo: FinanceRepository
    private lateinit var fitnessRepo: FitnessRepository

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, WarlockDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor(testDispatcher.asExecutor())
            .setTransactionExecutor(testDispatcher.asExecutor())
            .build()
        shoppingRepo = ShoppingRepositoryImpl(db.shoppingDao())
        todoRepo = TodoRepositoryImpl(db.todoDao())
        financeRepo = FinanceRepositoryImpl(db.financeDao())
        fitnessRepo = FitnessRepositoryImpl(db.fitnessDao())
    }

    @After
    fun teardown() {
        db.close()
        Dispatchers.resetMain()
    }

    // ==========================================
    // SHOPPING VIEWMODEL TEST
    // ==========================================
    @Test
    fun testShoppingViewModelFlow() = runTest {
        val viewModel = ShoppingViewModel(shoppingRepo)

        // Add invalid empty list -> expect error
        viewModel.addList("   ")
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.errorMessage)
        viewModel.clearError()
        assertNull(viewModel.uiState.value.errorMessage)

        // Add valid list
        viewModel.addList("Grocery List")
        testDispatcher.scheduler.advanceUntilIdle()
        val state = viewModel.uiState.value
        assertEquals(1, state.lists.size)
        assertEquals("Grocery List", state.lists[0].name)
        val listId = state.lists[0].id

        // Add items
        viewModel.addItem(listId, "Milk", 2.0, "cartons", 3.50, "Dairy")
        testDispatcher.scheduler.advanceUntilIdle()
        val itemsList = viewModel.uiState.value.itemsMap[listId] ?: emptyList()
        assertEquals(1, itemsList.size)
        assertEquals("Milk", itemsList[0].name)

        // Toggle item
        viewModel.toggleItem(itemsList[0])
        testDispatcher.scheduler.advanceUntilIdle()
        val updatedItemsList = viewModel.uiState.value.itemsMap[listId] ?: emptyList()
        assertTrue(updatedItemsList[0].isCompleted)
    }

    // ==========================================
    // TO-DO VIEWMODEL TEST
    // ==========================================
    @Test
    fun testTodoViewModelFlow() = runTest {
        val viewModel = TodoViewModel(todoRepo)

        // Add list
        viewModel.addList("Personal Tasks")
        testDispatcher.scheduler.advanceUntilIdle()
        val state = viewModel.uiState.value
        assertEquals(1, state.lists.size)
        assertEquals("Personal Tasks", state.lists[0].name)
        val listId = state.lists[0].id

        // Add task
        viewModel.addTask(listId, "Buy birthday gift", "Get something nice", "HIGH", null)
        testDispatcher.scheduler.advanceUntilIdle()
        val tasksList = viewModel.uiState.value.tasksMap[listId] ?: emptyList()
        assertEquals(1, tasksList.size)
        assertEquals("Buy birthday gift", tasksList[0].title)

        // Add subtask
        val task = tasksList[0]
        viewModel.selectTask(task)
        viewModel.addSubtask("Visit store")
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.subtasks.size)
        assertEquals("Visit store", viewModel.uiState.value.subtasks[0].title)

        // Toggle subtask
        viewModel.toggleSubtask(viewModel.uiState.value.subtasks[0])
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.subtasks[0].isCompleted)
    }

    // ==========================================
    // FINANCE VIEWMODEL TEST
    // ==========================================
    @Test
    fun testFinanceViewModelFlow() = runTest {
        val viewModel = FinanceViewModel(financeRepo)
        val currentMonthYear = SimpleDateFormat("MM-yyyy", Locale.getDefault()).format(Date())

        // Add Transaction (Income)
        viewModel.addTransaction(2000.0, "INCOME", "Salary", "Paycheck", System.currentTimeMillis())
        // Add Transaction (Expense)
        viewModel.addTransaction(50.0, "EXPENSE", "Food", "Lunch", System.currentTimeMillis())
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2, state.transactions.size)
        assertEquals(2000.0, state.totalIncome, 0.0)
        assertEquals(50.0, state.totalExpense, 0.0)
        assertEquals(1950.0, state.balance, 0.0)

        // Set budget
        viewModel.addBudget("Food", 300.0)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.budgets.size)
        assertEquals(300.0, viewModel.uiState.value.categoryBudgets[0].limitAmount, 0.0)
        assertEquals(50.0, viewModel.uiState.value.categoryBudgets[0].spentAmount, 0.0)
    }

    // ==========================================
    // FITNESS VIEWMODEL TEST
    // ==========================================
    @Test
    fun testFitnessViewModelFlow() = runTest {
        val viewModel = FitnessViewModel(fitnessRepo)
        testDispatcher.scheduler.advanceUntilIdle()

        // Log daily metrics
        viewModel.addSteps(3000)
        viewModel.addWater(500.0)
        viewModel.logWeight(78.2)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(3000, state.todaySteps)
        assertEquals(500.0, state.todayWaterMl, 0.0)
        assertEquals(78.2, state.todayWeightKg, 0.0)

        // Start workout
        viewModel.startWorkout("Cardio Day")
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("Cardio Day", viewModel.uiState.value.selectedWorkout?.name)

        // Log exercise
        viewModel.addExercise("Treadmill Run")
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.exercises.size)
        assertEquals("Treadmill Run", viewModel.uiState.value.exercises[0].name)
    }

    // ==========================================
    // DASHBOARD VIEWMODEL TEST
    // ==========================================
    @Test
    fun testDashboardViewModelFlow() = runTest {
        // Populating database with transactions and metrics
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val currentMonthYear = SimpleDateFormat("MM-yyyy", Locale.getDefault()).format(Date())

        fitnessRepo.insertDailyMetric(today, 6000, 1500.0, 80.0)
        financeRepo.insertTransaction(100.0, "EXPENSE", "Entertain", "Movies", System.currentTimeMillis())
        financeRepo.insertBudget("Entertain", 200.0, currentMonthYear)

        shoppingRepo.insertList("Grocery List")
        todoRepo.insertList("Personal Tasks")

        val viewModel = DashboardViewModel(shoppingRepo, todoRepo, financeRepo, fitnessRepo)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(6000, state.steps)
        assertEquals(1500.0, state.waterMl, 0.0)
        assertEquals(100.0, state.totalExpenseMonth, 0.0)
        assertEquals(200.0, state.monthlyBudgetLimit, 0.0)
        assertEquals(1, state.shoppingLists.size)
        assertEquals("Grocery List", state.shoppingLists[0].name)
        assertEquals(1, state.todoLists.size)
        assertEquals("Personal Tasks", state.todoLists[0].name)
    }
}
