package com.example.warlock.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// ==========================================
// 1. SHOPPING REPOSITORY
// ==========================================
interface ShoppingRepository {
    fun getAllLists(): Flow<List<ShoppingListEntity>>
    suspend fun insertList(name: String): Long
    suspend fun deleteList(list: ShoppingListEntity): Int
    fun getItemsForList(listId: Int): Flow<List<ShoppingItemEntity>>
    suspend fun insertItem(listId: Int, name: String, quantity: Double, unit: String, estimatedPrice: Double): Long
    suspend fun toggleItemCompleted(item: ShoppingItemEntity): Int
    suspend fun deleteItem(item: ShoppingItemEntity): Int
    fun getAllItems(): Flow<List<ShoppingItemEntity>>
    suspend fun updateItem(item: ShoppingItemEntity): Int
}

class ShoppingRepositoryImpl(private val dao: ShoppingDao) : ShoppingRepository {
    override fun getAllLists(): Flow<List<ShoppingListEntity>> = dao.getAllLists()

    override suspend fun insertList(name: String): Long {
        if (name.isBlank()) throw IllegalArgumentException("List name cannot be blank")
        return dao.insertList(ShoppingListEntity(name = name.trim()))
    }

    override suspend fun deleteList(list: ShoppingListEntity): Int = dao.deleteList(list)

    override fun getItemsForList(listId: Int): Flow<List<ShoppingItemEntity>> = dao.getItemsForList(listId)

    override suspend fun insertItem(
        listId: Int,
        name: String,
        quantity: Double,
        unit: String,
        estimatedPrice: Double
    ): Long {
        if (name.isBlank()) throw IllegalArgumentException("Item name cannot be blank")
        val qtyInt = quantity.toInt()
        if (qtyInt.toDouble() != quantity || qtyInt <= 0) throw IllegalArgumentException("Quantity must be a positive integer")
        if (estimatedPrice < 0.0) throw IllegalArgumentException("Price cannot be negative")
        
        return dao.insertItem(
            ShoppingItemEntity(
                listId = listId,
                name = name.trim(),
                quantity = quantity,
                unit = unit.trim(),
                estimatedPrice = estimatedPrice
            )
        )
    }

    override suspend fun toggleItemCompleted(item: ShoppingItemEntity): Int {
        return dao.updateItem(item.copy(isCompleted = !item.isCompleted))
    }

    override suspend fun deleteItem(item: ShoppingItemEntity): Int = dao.deleteItem(item)

    override fun getAllItems(): Flow<List<ShoppingItemEntity>> = dao.getAllItems()

    override suspend fun updateItem(item: ShoppingItemEntity): Int {
        if (item.name.isBlank()) throw IllegalArgumentException("Item name cannot be blank")
        val qtyInt = item.quantity.toInt()
        if (qtyInt.toDouble() != item.quantity || qtyInt <= 0) throw IllegalArgumentException("Quantity must be a positive integer")
        if (item.estimatedPrice < 0.0) throw IllegalArgumentException("Price cannot be negative")
        return dao.updateItem(item)
    }
}

// ==========================================
// 2. TO-DO REPOSITORY
// ==========================================
interface TodoRepository {
    fun getAllLists(): Flow<List<TodoListEntity>>
    suspend fun insertList(name: String): Long
    suspend fun deleteList(list: TodoListEntity): Int
    fun getTasksForList(listId: Int): Flow<List<TodoTaskEntity>>
    suspend fun insertTask(listId: Int, title: String, description: String, priority: String, dueDate: Long?): Long
    suspend fun toggleTaskCompleted(task: TodoTaskEntity): Int
    suspend fun deleteTask(task: TodoTaskEntity): Int
    fun getSubtasksForTask(taskId: Int): Flow<List<TodoSubtaskEntity>>
    suspend fun insertSubtask(taskId: Int, title: String): Long
    suspend fun toggleSubtaskCompleted(subtask: TodoSubtaskEntity): Int
    suspend fun deleteSubtask(subtask: TodoSubtaskEntity): Int
    fun getAllTasks(): Flow<List<TodoTaskEntity>>
}

class TodoRepositoryImpl(private val dao: TodoDao) : TodoRepository {
    override fun getAllLists(): Flow<List<TodoListEntity>> = dao.getAllLists()

    override suspend fun insertList(name: String): Long {
        if (name.isBlank()) throw IllegalArgumentException("List name cannot be blank")
        return dao.insertList(TodoListEntity(name = name.trim()))
    }

    override suspend fun deleteList(list: TodoListEntity): Int = dao.deleteList(list)

    override fun getTasksForList(listId: Int): Flow<List<TodoTaskEntity>> = dao.getTasksForList(listId)

    override suspend fun insertTask(
        listId: Int,
        title: String,
        description: String,
        priority: String,
        dueDate: Long?
    ): Long {
        if (title.isBlank()) throw IllegalArgumentException("Task title cannot be blank")
        val validPriority = if (priority in listOf("HIGH", "MEDIUM", "LOW")) priority else "MEDIUM"
        return dao.insertTask(
            TodoTaskEntity(
                listId = listId,
                title = title.trim(),
                description = description.trim(),
                priority = validPriority,
                dueDate = dueDate
            )
        )
    }

    override suspend fun toggleTaskCompleted(task: TodoTaskEntity): Int {
        // Business logic: if completing parent task, subtasks remain as they are, but if uncompleting, subtasks are untouched.
        // Wait, if parent is uncompleted, subtasks can stay.
        return dao.updateTask(task.copy(isCompleted = !task.isCompleted))
    }

    override suspend fun deleteTask(task: TodoTaskEntity): Int = dao.deleteTask(task)

    override fun getSubtasksForTask(taskId: Int): Flow<List<TodoSubtaskEntity>> = dao.getSubtasksForTask(taskId)

    override suspend fun insertSubtask(taskId: Int, title: String): Long {
        if (title.isBlank()) throw IllegalArgumentException("Subtask title cannot be blank")
        return dao.insertSubtask(TodoSubtaskEntity(taskId = taskId, title = title.trim()))
    }

    override suspend fun toggleSubtaskCompleted(subtask: TodoSubtaskEntity): Int {
        return dao.updateSubtask(subtask.copy(isCompleted = !subtask.isCompleted))
    }

    override suspend fun deleteSubtask(subtask: TodoSubtaskEntity): Int = dao.deleteSubtask(subtask)

    override fun getAllTasks(): Flow<List<TodoTaskEntity>> = dao.getAllTasks()
}

// ==========================================
// 3. FINANCE REPOSITORY
// ==========================================
interface FinanceRepository {
    fun getAllTransactions(): Flow<List<FinanceTransactionEntity>>
    suspend fun insertTransaction(amount: Double, type: String, category: String, description: String, date: Long): Long
    suspend fun deleteTransaction(transaction: FinanceTransactionEntity): Int
    fun getBudgetsForMonth(monthYear: String): Flow<List<FinanceBudgetEntity>>
    suspend fun insertBudget(category: String, limitAmount: Double, monthYear: String): Long
    suspend fun getBudgetForCategory(category: String, monthYear: String): FinanceBudgetEntity?
}

class FinanceRepositoryImpl(private val dao: FinanceDao) : FinanceRepository {
    override fun getAllTransactions(): Flow<List<FinanceTransactionEntity>> = dao.getAllTransactions()

    override suspend fun insertTransaction(
        amount: Double,
        type: String,
        category: String,
        description: String,
        date: Long
    ): Long {
        if (amount <= 0.0) throw IllegalArgumentException("Transaction amount must be greater than zero")
        val validType = if (type in listOf("INCOME", "EXPENSE")) type else "EXPENSE"
        if (category.isBlank()) throw IllegalArgumentException("Category cannot be blank")
        
        return dao.insertTransaction(
            FinanceTransactionEntity(
                amount = amount,
                type = validType,
                category = category.trim(),
                description = description.trim(),
                date = date
            )
        )
    }

    override suspend fun deleteTransaction(transaction: FinanceTransactionEntity): Int = dao.deleteTransaction(transaction)

    override fun getBudgetsForMonth(monthYear: String): Flow<List<FinanceBudgetEntity>> = dao.getBudgetsForMonth(monthYear)

    override suspend fun insertBudget(category: String, limitAmount: Double, monthYear: String): Long {
        if (category.isBlank()) throw IllegalArgumentException("Category cannot be blank")
        if (limitAmount <= 0.0) throw IllegalArgumentException("Budget limit must be greater than zero")
        if (!monthYear.matches(Regex("\\d{2}-\\d{4}"))) throw IllegalArgumentException("MonthYear must be in MM-YYYY format")

        // Overwrite existing budget for the category if it exists
        val existing = dao.getBudgetForCategory(category.trim(), monthYear)
        val entity = FinanceBudgetEntity(
            id = existing?.id ?: 0,
            category = category.trim(),
            limitAmount = limitAmount,
            monthYear = monthYear
        )
        return dao.insertBudget(entity)
    }

    override suspend fun getBudgetForCategory(category: String, monthYear: String): FinanceBudgetEntity? {
        return dao.getBudgetForCategory(category.trim(), monthYear)
    }
}

// ==========================================
// 4. FITNESS REPOSITORY
// ==========================================
interface FitnessRepository {
    fun getAllWorkouts(): Flow<List<FitnessWorkoutEntity>>
    suspend fun insertWorkout(name: String): Long
    suspend fun endWorkout(workout: FitnessWorkoutEntity): Int
    suspend fun deleteWorkout(workout: FitnessWorkoutEntity): Int
    fun getExercisesForWorkout(workoutId: Int): Flow<List<FitnessExerciseEntity>>
    suspend fun insertExercise(workoutId: Int, name: String): Long
    fun getLogsForExercise(exerciseId: Int): Flow<List<FitnessWorkoutLogEntity>>
    suspend fun insertWorkoutLog(exerciseId: Int, setNumber: Int, reps: Int, weight: Double): Long
    suspend fun deleteWorkoutLog(log: FitnessWorkoutLogEntity): Int
    fun getDailyMetricFlow(date: String): Flow<FitnessDailyMetricEntity?>
    suspend fun getDailyMetric(date: String): FitnessDailyMetricEntity?
    suspend fun insertDailyMetric(date: String, steps: Int, waterMl: Double, weightKg: Double): Long
    fun getGpsPointsForWorkout(workoutId: Int): Flow<List<FitnessGpsPointEntity>>
    suspend fun insertGpsPoint(workoutId: Int, latitude: Double, longitude: Double, accuracy: Float): Long
}

class FitnessRepositoryImpl(private val dao: FitnessDao) : FitnessRepository {
    override fun getAllWorkouts(): Flow<List<FitnessWorkoutEntity>> = dao.getAllWorkouts()

    override suspend fun insertWorkout(name: String): Long {
        if (name.isBlank()) throw IllegalArgumentException("Workout name cannot be blank")
        return dao.insertWorkout(FitnessWorkoutEntity(name = name.trim()))
    }

    override suspend fun endWorkout(workout: FitnessWorkoutEntity): Int {
        return dao.updateWorkout(workout.copy(endTime = System.currentTimeMillis()))
    }

    override suspend fun deleteWorkout(workout: FitnessWorkoutEntity): Int = dao.deleteWorkout(workout)

    override fun getExercisesForWorkout(workoutId: Int): Flow<List<FitnessExerciseEntity>> = dao.getExercisesForWorkout(workoutId)

    override suspend fun insertExercise(workoutId: Int, name: String): Long {
        if (name.isBlank()) throw IllegalArgumentException("Exercise name cannot be blank")
        return dao.insertExercise(FitnessExerciseEntity(workoutId = workoutId, name = name.trim()))
    }

    override fun getLogsForExercise(exerciseId: Int): Flow<List<FitnessWorkoutLogEntity>> = dao.getLogsForExercise(exerciseId)

    override suspend fun insertWorkoutLog(exerciseId: Int, setNumber: Int, reps: Int, weight: Double): Long {
        if (setNumber <= 0) throw IllegalArgumentException("Set number must be positive")
        if (reps < 0) throw IllegalArgumentException("Reps cannot be negative")
        if (weight < 0.0) throw IllegalArgumentException("Weight cannot be negative")

        return dao.insertWorkoutLog(
            FitnessWorkoutLogEntity(
                exerciseId = exerciseId,
                setNumber = setNumber,
                reps = reps,
                weight = weight
            )
        )
    }

    override suspend fun deleteWorkoutLog(log: FitnessWorkoutLogEntity): Int = dao.deleteWorkoutLog(log)

    override fun getDailyMetricFlow(date: String): Flow<FitnessDailyMetricEntity?> {
        validateDateString(date)
        return dao.getDailyMetricFlow(date)
    }

    override suspend fun getDailyMetric(date: String): FitnessDailyMetricEntity? {
        validateDateString(date)
        return dao.getDailyMetric(date)
    }

    override suspend fun insertDailyMetric(date: String, steps: Int, waterMl: Double, weightKg: Double): Long {
        validateDateString(date)
        if (steps < 0) throw IllegalArgumentException("Steps cannot be negative")
        if (waterMl < 0.0) throw IllegalArgumentException("Water amount cannot be negative")
        if (weightKg < 0.0) throw IllegalArgumentException("Weight cannot be negative")

        return dao.insertDailyMetric(
            FitnessDailyMetricEntity(
                date = date,
                steps = steps,
                waterMl = waterMl,
                weightKg = weightKg
            )
        )
    }

    override fun getGpsPointsForWorkout(workoutId: Int): Flow<List<FitnessGpsPointEntity>> = dao.getGpsPointsForWorkout(workoutId)

    override suspend fun insertGpsPoint(workoutId: Int, latitude: Double, longitude: Double, accuracy: Float): Long {
        // Validation / glitch checks:
        if (latitude < -90.0 || latitude > 90.0) throw IllegalArgumentException("Latitude out of range")
        if (longitude < -180.0 || longitude > 180.0) throw IllegalArgumentException("Longitude out of range")
        
        // Filter out extreme inaccuracy points (e.g. accuracy > 30 meters is considered too high error for a run)
        if (accuracy > 30f) {
            // Logically return 0 or do not insert the point
            return 0L
        }

        return dao.insertGpsPoint(
            FitnessGpsPointEntity(
                workoutId = workoutId,
                latitude = latitude,
                longitude = longitude,
                accuracy = accuracy
            )
        )
    }

    private fun validateDateString(date: String) {
        if (!date.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
            throw IllegalArgumentException("Date must be in YYYY-MM-DD format")
        }
    }
}
