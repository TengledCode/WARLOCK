package com.example.warlock.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33]) // Runs on JVM simulating API 33
class DatabaseTest {

    private lateinit var db: WarlockDatabase
    private lateinit var shoppingDao: ShoppingDao
    private lateinit var todoDao: TodoDao
    private lateinit var financeDao: FinanceDao
    private lateinit var fitnessDao: FitnessDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, WarlockDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        shoppingDao = db.shoppingDao()
        todoDao = db.todoDao()
        financeDao = db.financeDao()
        fitnessDao = db.fitnessDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    // ==========================================
    // 1. SHOPPING DAO TESTS
    // ==========================================
    @Test
    fun testShoppingListAndItemsCascading() = runTest {
        // Create shopping list
        val listId = shoppingDao.insertList(ShoppingListEntity(name = "Weekly Groceries")).toInt()
        assertTrue(listId > 0)

        // Insert items
        val itemId1 = shoppingDao.insertItem(
            ShoppingItemEntity(listId = listId, name = "Apples", quantity = 6.0, estimatedPrice = 2.99, category = "Fruits")
        ).toInt()
        val itemId2 = shoppingDao.insertItem(
            ShoppingItemEntity(listId = listId, name = "Milk", quantity = 1.0, estimatedPrice = 3.49, category = "Dairy")
        ).toInt()

        // Fetch items and check details
        val items = shoppingDao.getItemsForList(listId).first()
        assertEquals(2, items.size)
        assertEquals("Apples", items.first { it.id == itemId1 }.name)
        assertEquals(6.0, items.first { it.id == itemId1 }.quantity, 0.0)
        assertEquals("Dairy", items.first { it.id == itemId2 }.category)

        // Update an item to completed
        val milkItem = items.first { it.id == itemId2 }
        val updatedMilk = milkItem.copy(isCompleted = true)
        val updatedRows = shoppingDao.updateItem(updatedMilk)
        assertEquals(1, updatedRows)

        val itemsAfterUpdate = shoppingDao.getItemsForList(listId).first()
        assertTrue(itemsAfterUpdate.first { it.id == itemId2 }.isCompleted)

        // Delete list and verify cascade deletes items
        shoppingDao.deleteList(ShoppingListEntity(id = listId, name = "Weekly Groceries"))
        val lists = shoppingDao.getAllLists().first()
        assertTrue(lists.isEmpty())

        val itemsAfterDelete = shoppingDao.getItemsForList(listId).first()
        assertTrue(itemsAfterDelete.isEmpty())
    }

    @Test
    fun testShoppingEdgeCases() = runTest {
        val listId = shoppingDao.insertList(ShoppingListEntity(name = "Edge Cases")).toInt()

        // Insert negative price/quantity (Room stores it; repository layer will validate)
        val itemId = shoppingDao.insertItem(
            ShoppingItemEntity(listId = listId, name = "Glitch Item", quantity = -10.0, estimatedPrice = -99.99)
        ).toInt()

        val items = shoppingDao.getItemsForList(listId).first()
        assertEquals(1, items.size)
        assertEquals(-10.0, items[0].quantity, 0.0)
        assertEquals(-99.99, items[0].estimatedPrice, 0.0)
    }

    // ==========================================
    // 2. TO-DO DAO TESTS
    // ==========================================
    @Test
    fun testTodoTasksAndSubtasks() = runTest {
        val listId = todoDao.insertList(TodoListEntity(name = "Work")).toInt()
        
        // Insert a task
        val taskId = todoDao.insertTask(
            TodoTaskEntity(listId = listId, title = "Complete Report", priority = "HIGH", dueDate = System.currentTimeMillis() + 86400000)
        ).toInt()

        // Insert subtasks
        val sub1 = todoDao.insertSubtask(TodoSubtaskEntity(taskId = taskId, title = "Write draft"))
        val sub2 = todoDao.insertSubtask(TodoSubtaskEntity(taskId = taskId, title = "Review feedback"))

        assertTrue(taskId > 0)
        assertTrue(sub1 > 0)

        // Verify subtasks query
        val subtasks = todoDao.getSubtasksForTask(taskId).first()
        assertEquals(2, subtasks.size)

        // Complete subtask and task
        todoDao.updateSubtask(subtasks[0].copy(isCompleted = true))
        val updatedSubtasks = todoDao.getSubtasksForTask(taskId).first()
        assertTrue(updatedSubtasks.first { it.title == "Write draft" }.isCompleted)

        // Delete task cascades to subtasks
        todoDao.deleteTask(TodoTaskEntity(id = taskId, listId = listId, title = "Complete Report"))
        val tasks = todoDao.getTasksForList(listId).first()
        assertTrue(tasks.isEmpty())

        val subtasksAfterDelete = todoDao.getSubtasksForTask(taskId).first()
        assertTrue(subtasksAfterDelete.isEmpty())
    }

    // ==========================================
    // 3. FINANCE DAO TESTS
    // ==========================================
    @Test
    fun testFinanceTransactionsAndBudgets() = runTest {
        // Insert Transactions
        financeDao.insertTransaction(FinanceTransactionEntity(amount = 150.00, type = "EXPENSE", category = "Food", description = "Dinner"))
        financeDao.insertTransaction(FinanceTransactionEntity(amount = 2500.00, type = "INCOME", category = "Salary", description = "Monthly Salary"))

        val txs = financeDao.getAllTransactions().first()
        assertEquals(2, txs.size)
        assertEquals(150.00, txs.first { it.category == "Food" }.amount, 0.0)

        // Insert budget limits
        financeDao.insertBudget(FinanceBudgetEntity(category = "Food", limitAmount = 500.00, monthYear = "07-2026"))
        
        val budgets = financeDao.getBudgetsForMonth("07-2026").first()
        assertEquals(1, budgets.size)
        assertEquals(500.00, budgets[0].limitAmount, 0.0)

        val specificBudget = financeDao.getBudgetForCategory("Food", "07-2026")
        assertNotNull(specificBudget)
        assertEquals(500.00, specificBudget!!.limitAmount, 0.0)
    }

    // ==========================================
    // 4. FITNESS DAO TESTS
    // ==========================================
    @Test
    fun testFitnessWorkoutLoggingAndGps() = runTest {
        // Start workout session
        val workoutId = fitnessDao.insertWorkout(FitnessWorkoutEntity(name = "Leg Day")).toInt()
        assertTrue(workoutId > 0)

        // Log exercises
        val squatExId = fitnessDao.insertExercise(FitnessExerciseEntity(workoutId = workoutId, name = "Squats")).toInt()
        
        // Log sets
        fitnessDao.insertWorkoutLog(FitnessWorkoutLogEntity(exerciseId = squatExId, setNumber = 1, reps = 10, weight = 100.0))
        fitnessDao.insertWorkoutLog(FitnessWorkoutLogEntity(exerciseId = squatExId, setNumber = 2, reps = 8, weight = 110.0))

        val logs = fitnessDao.getLogsForExercise(squatExId).first()
        assertEquals(2, logs.size)
        assertEquals(110.0, logs[1].weight, 0.0)

        // Log GPS points (Route tracking)
        val p1 = fitnessDao.insertGpsPoint(FitnessGpsPointEntity(workoutId = workoutId, latitude = 37.7749, longitude = -122.4194, accuracy = 3f))
        val p2 = fitnessDao.insertGpsPoint(FitnessGpsPointEntity(workoutId = workoutId, latitude = 37.7750, longitude = -122.4195, accuracy = 4f))
        assertTrue(p1 > 0)

        val route = fitnessDao.getGpsPointsForWorkout(workoutId).first()
        assertEquals(2, route.size)
        assertEquals(37.7749, route[0].latitude, 0.0)
    }

    @Test
    fun testFitnessDailyMetrics() = runTest {
        val dateStr = "2026-07-11"
        
        // Insert daily metric
        fitnessDao.insertDailyMetric(FitnessDailyMetricEntity(date = dateStr, steps = 8500, waterMl = 2000.0, weightKg = 75.5))
        
        val metricFlow = fitnessDao.getDailyMetricFlow(dateStr).first()
        assertNotNull(metricFlow)
        assertEquals(8500, metricFlow!!.steps)
        assertEquals(2000.0, metricFlow.waterMl, 0.0)

        val directMetric = fitnessDao.getDailyMetric(dateStr)
        assertNotNull(directMetric)
        assertEquals(75.5, directMetric!!.weightKg, 0.0)

        // Update the metric
        fitnessDao.insertDailyMetric(directMetric.copy(steps = 12000))
        val updatedMetric = fitnessDao.getDailyMetric(dateStr)
        assertEquals(12000, updatedMetric!!.steps)
    }
}
