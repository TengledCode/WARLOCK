// WARLOCK Room Database Schema and Entities
package com.example.warlock.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

// ==========================================
// 1. SHOPPING LIST ENTITIES
// ==========================================

@Entity(tableName = "shopping_lists")
data class ShoppingListEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "shopping_items",
    foreignKeys = [
        ForeignKey(
            entity = ShoppingListEntity::class,
            parentColumns = ["id"],
            childColumns = ["listId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("listId")]
)
data class ShoppingItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val listId: Int,
    val name: String,
    val quantity: Double = 1.0,
    val unit: String = "pcs",
    val estimatedPrice: Double = 0.0,
    val isCompleted: Boolean = false
)

// ==========================================
// 2. TO-DO LIST ENTITIES
// ==========================================

@Entity(tableName = "todo_lists")
data class TodoListEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "todo_tasks",
    foreignKeys = [
        ForeignKey(
            entity = TodoListEntity::class,
            parentColumns = ["id"],
            childColumns = ["listId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("listId")]
)
data class TodoTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val listId: Int,
    val title: String,
    val description: String = "",
    val priority: String = "MEDIUM", // HIGH, MEDIUM, LOW
    val dueDate: Long? = null,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "todo_subtasks",
    foreignKeys = [
        ForeignKey(
            entity = TodoTaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("taskId")]
)
data class TodoSubtaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val taskId: Int,
    val title: String,
    val isCompleted: Boolean = false
)

// ==========================================
// 3. FINANCE ENTITIES
// ==========================================

@Entity(tableName = "finance_transactions")
data class FinanceTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val amount: Double,
    val type: String, // INCOME, EXPENSE
    val category: String,
    val description: String = "",
    val date: Long = System.currentTimeMillis()
)

@Entity(tableName = "finance_budgets")
data class FinanceBudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val category: String,
    val limitAmount: Double,
    val monthYear: String // Format: MM-YYYY
)

// ==========================================
// 4. FITNESS ENTITIES
// ==========================================

@Entity(tableName = "fitness_workouts")
data class FitnessWorkoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val startTime: Long = System.currentTimeMillis(),
    val endTime: Long? = null
)

@Entity(
    tableName = "fitness_exercises",
    foreignKeys = [
        ForeignKey(
            entity = FitnessWorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("workoutId")]
)
data class FitnessExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val workoutId: Int,
    val name: String
)

@Entity(
    tableName = "fitness_workout_logs",
    foreignKeys = [
        ForeignKey(
            entity = FitnessExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("exerciseId")]
)
data class FitnessWorkoutLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val exerciseId: Int,
    val setNumber: Int,
    val reps: Int,
    val weight: Double
)

@Entity(tableName = "fitness_daily_metrics")
data class FitnessDailyMetricEntity(
    @PrimaryKey val date: String, // Format: YYYY-MM-DD
    val steps: Int = 0,
    val waterMl: Double = 0.0,
    val weightKg: Double = 0.0
)

@Entity(
    tableName = "fitness_gps_points",
    foreignKeys = [
        ForeignKey(
            entity = FitnessWorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("workoutId")]
)
data class FitnessGpsPointEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val workoutId: Int,
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long = System.currentTimeMillis(),
    val accuracy: Float = 0f
)

// ==========================================
// DAOS
// ==========================================

@Dao
interface ShoppingDao {
    @Query("SELECT * FROM shopping_lists ORDER BY createdAt DESC")
    fun getAllLists(): Flow<List<ShoppingListEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertList(list: ShoppingListEntity): Long

    @Delete
    suspend fun deleteList(list: ShoppingListEntity): Int

    @Query("SELECT * FROM shopping_items WHERE listId = :listId")
    fun getItemsForList(listId: Int): Flow<List<ShoppingItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: ShoppingItemEntity): Long

    @Update
    suspend fun updateItem(item: ShoppingItemEntity): Int

    @Delete
    suspend fun deleteItem(item: ShoppingItemEntity): Int

    @Query("SELECT * FROM shopping_items")
    fun getAllItems(): Flow<List<ShoppingItemEntity>>
}

@Dao
interface TodoDao {
    @Query("SELECT * FROM todo_lists ORDER BY createdAt DESC")
    fun getAllLists(): Flow<List<TodoListEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertList(list: TodoListEntity): Long

    @Delete
    suspend fun deleteList(list: TodoListEntity): Int

    @Query("SELECT * FROM todo_tasks WHERE listId = :listId ORDER BY createdAt DESC")
    fun getTasksForList(listId: Int): Flow<List<TodoTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TodoTaskEntity): Long

    @Update
    suspend fun updateTask(task: TodoTaskEntity): Int

    @Delete
    suspend fun deleteTask(task: TodoTaskEntity): Int

    @Query("SELECT * FROM todo_tasks")
    fun getAllTasks(): Flow<List<TodoTaskEntity>>

    @Query("SELECT * FROM todo_subtasks WHERE taskId = :taskId")
    fun getSubtasksForTask(taskId: Int): Flow<List<TodoSubtaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubtask(subtask: TodoSubtaskEntity): Long

    @Update
    suspend fun updateSubtask(subtask: TodoSubtaskEntity): Int

    @Delete
    suspend fun deleteSubtask(subtask: TodoSubtaskEntity): Int
}

@Dao
interface FinanceDao {
    @Query("SELECT * FROM finance_transactions ORDER BY date DESC")
    fun getAllTransactions(): Flow<List<FinanceTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: FinanceTransactionEntity): Long

    @Delete
    suspend fun deleteTransaction(transaction: FinanceTransactionEntity): Int

    @Query("SELECT * FROM finance_budgets WHERE monthYear = :monthYear")
    fun getBudgetsForMonth(monthYear: String): Flow<List<FinanceBudgetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudget(budget: FinanceBudgetEntity): Long

    @Query("SELECT * FROM finance_budgets WHERE category = :category AND monthYear = :monthYear LIMIT 1")
    suspend fun getBudgetForCategory(category: String, monthYear: String): FinanceBudgetEntity?
}

@Dao
interface FitnessDao {
    @Query("SELECT * FROM fitness_workouts ORDER BY startTime DESC")
    fun getAllWorkouts(): Flow<List<FitnessWorkoutEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkout(workout: FitnessWorkoutEntity): Long

    @Update
    suspend fun updateWorkout(workout: FitnessWorkoutEntity): Int

    @Delete
    suspend fun deleteWorkout(workout: FitnessWorkoutEntity): Int

    @Query("SELECT * FROM fitness_exercises WHERE workoutId = :workoutId")
    fun getExercisesForWorkout(workoutId: Int): Flow<List<FitnessExerciseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: FitnessExerciseEntity): Long

    @Query("SELECT * FROM fitness_workout_logs WHERE exerciseId = :exerciseId ORDER BY setNumber ASC")
    fun getLogsForExercise(exerciseId: Int): Flow<List<FitnessWorkoutLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutLog(log: FitnessWorkoutLogEntity): Long

    @Delete
    suspend fun deleteWorkoutLog(log: FitnessWorkoutLogEntity): Int

    @Query("SELECT * FROM fitness_daily_metrics WHERE date = :date LIMIT 1")
    fun getDailyMetricFlow(date: String): Flow<FitnessDailyMetricEntity?>

    @Query("SELECT * FROM fitness_daily_metrics WHERE date = :date LIMIT 1")
    suspend fun getDailyMetric(date: String): FitnessDailyMetricEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyMetric(metric: FitnessDailyMetricEntity): Long

    @Query("SELECT * FROM fitness_gps_points WHERE workoutId = :workoutId ORDER BY timestamp ASC")
    fun getGpsPointsForWorkout(workoutId: Int): Flow<List<FitnessGpsPointEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGpsPoint(point: FitnessGpsPointEntity): Long
}

// ==========================================
// DATABASE CLASS
// ==========================================

@Database(
    entities = [
        ShoppingListEntity::class, ShoppingItemEntity::class,
        TodoListEntity::class, TodoTaskEntity::class, TodoSubtaskEntity::class,
        FinanceTransactionEntity::class, FinanceBudgetEntity::class,
        FitnessWorkoutEntity::class, FitnessExerciseEntity::class,
        FitnessWorkoutLogEntity::class, FitnessDailyMetricEntity::class,
        FitnessGpsPointEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class WarlockDatabase : RoomDatabase() {
    abstract fun shoppingDao(): ShoppingDao
    abstract fun todoDao(): TodoDao
    abstract fun financeDao(): FinanceDao
    abstract fun fitnessDao(): FitnessDao
}
