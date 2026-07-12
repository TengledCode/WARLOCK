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
@Config(sdk = [33])
class RepositoriesTest {

    private lateinit var db: WarlockDatabase
    private lateinit var shoppingRepo: ShoppingRepository
    private lateinit var todoRepo: TodoRepository
    private lateinit var financeRepo: FinanceRepository
    private lateinit var fitnessRepo: FitnessRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, WarlockDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        shoppingRepo = ShoppingRepositoryImpl(db.shoppingDao())
        todoRepo = TodoRepositoryImpl(db.todoDao())
        financeRepo = FinanceRepositoryImpl(db.financeDao())
        fitnessRepo = FitnessRepositoryImpl(db.fitnessDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    // ==========================================
    // 1. SHOPPING REPOSITORY TESTS
    // ==========================================
    @Test
    fun shoppingRepository_validInputs_insertSuccess() = runTest {
        val listId = shoppingRepo.insertList("Weekly Food").toInt()
        val itemId = shoppingRepo.insertItem(listId, "Eggs", 12.0, "pcs", 3.99, "Dairy").toInt()

        assertTrue(listId > 0)
        assertTrue(itemId > 0)

        val items = shoppingRepo.getItemsForList(listId).first()
        assertEquals(1, items.size)
        assertEquals("Eggs", items[0].name)
        assertEquals(12.0, items[0].quantity, 0.0)
    }

    @Test
    fun shoppingRepository_invalidInputs_throwsException() = runTest {
        // Blank list name
        try {
            shoppingRepo.insertList("   ")
            fail("Expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // Success
        }

        val listId = shoppingRepo.insertList("Valid List").toInt()

        // Blank item name
        try {
            shoppingRepo.insertItem(listId, "", 1.0, "pcs", 1.0, "Uncategorized")
            fail("Expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // Success
        }

        // Zero or negative quantity
        try {
            shoppingRepo.insertItem(listId, "Bread", 0.0, "pcs", 1.0, "Bread")
            fail("Expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // Success
        }
        try {
            shoppingRepo.insertItem(listId, "Bread", -5.0, "pcs", 1.0, "Bread")
            fail("Expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // Success
        }

        // Negative price
        try {
            shoppingRepo.insertItem(listId, "Bread", 1.0, "pcs", -2.50, "Bread")
            fail("Expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // Success
        }
    }

    // ==========================================
    // 2. TO-DO REPOSITORY TESTS
    // ==========================================
    @Test
    fun todoRepository_invalidInputs_throwsException() = runTest {
        try {
            todoRepo.insertList("")
            fail("Expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // Success
        }

        val listId = todoRepo.insertList("Work List").toInt()

        try {
            todoRepo.insertTask(listId, "  ", "Desc", "MEDIUM", null)
            fail("Expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // Success
        }

        val taskId = todoRepo.insertTask(listId, "Task 1", "Desc", "MEDIUM", null).toInt()

        try {
            todoRepo.insertSubtask(taskId, "")
            fail("Expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // Success
        }
    }

    // ==========================================
    // 3. FINANCE REPOSITORY TESTS
    // ==========================================
    @Test
    fun financeRepository_validation_rules() = runTest {
        // Negative amount
        try {
            financeRepo.insertTransaction(-100.0, "EXPENSE", "Food", "Dinner", System.currentTimeMillis())
            fail("Expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // Success
        }

        // Zero amount
        try {
            financeRepo.insertTransaction(0.0, "INCOME", "Salary", "Salary", System.currentTimeMillis())
            fail("Expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // Success
        }

        // Invalid budget month format
        try {
            financeRepo.insertBudget("Food", 200.0, "2026-07")
            fail("Expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // Success
        }

        // Negative budget limit
        try {
            financeRepo.insertBudget("Food", -50.0, "07-2026")
            fail("Expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // Success
        }
    }

    // ==========================================
    // 4. FITNESS REPOSITORY TESTS
    // ==========================================
    @Test
    fun fitnessRepository_invalidDailyMetrics_throwsException() = runTest {
        // Invalid date format
        try {
            fitnessRepo.insertDailyMetric("11/07/2026", 1000, 500.0, 70.0)
            fail("Expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // Success
        }

        // Negative values
        try {
            fitnessRepo.insertDailyMetric("2026-07-11", -500, 500.0, 70.0)
            fail("Expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // Success
        }
        try {
            fitnessRepo.insertDailyMetric("2026-07-11", 1000, -2.0, 70.0)
            fail("Expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // Success
        }
    }

    @Test
    fun fitnessRepository_gpsAccuracyFiltering() = runTest {
        val workoutId = fitnessRepo.insertWorkout("Running Outside").toInt()

        // Valid GPS point with good accuracy (e.g. 5 meters)
        val validId = fitnessRepo.insertGpsPoint(workoutId, 37.7749, -122.4194, 5.0f)
        assertTrue(validId > 0)

        // GPS point with bad accuracy (e.g. 35 meters)
        val filteredId = fitnessRepo.insertGpsPoint(workoutId, 37.7750, -122.4195, 35.0f)
        assertEquals(0L, filteredId)

        // Verify only 1 point is inserted in database
        val points = fitnessRepo.getGpsPointsForWorkout(workoutId).first()
        assertEquals(1, points.size)
        assertEquals(37.7749, points[0].latitude, 0.0)
    }

    @Test
    fun fitnessRepository_invalidGpsCoordinates_throwsException() = runTest {
        val workoutId = fitnessRepo.insertWorkout("Running Outside").toInt()

        // Invalid Latitude
        try {
            fitnessRepo.insertGpsPoint(workoutId, 95.0, -122.4194, 5f)
            fail("Expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // Success
        }

        // Invalid Longitude
        try {
            fitnessRepo.insertGpsPoint(workoutId, 37.7749, 185.0, 5f)
            fail("Expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // Success
        }
    }
}
