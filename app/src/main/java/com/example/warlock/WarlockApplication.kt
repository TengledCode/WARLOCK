// WARLOCK - Personal Productivity App
package com.example.warlock

import android.app.Application
import androidx.room.Room
import com.example.warlock.data.*

class WarlockApplication : Application() {
    lateinit var database: WarlockDatabase
        private set

    lateinit var shoppingRepository: ShoppingRepository
        private set
    lateinit var todoRepository: TodoRepository
        private set
    lateinit var financeRepository: FinanceRepository
        private set
    lateinit var fitnessRepository: FitnessRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = Room.databaseBuilder(
            applicationContext,
            WarlockDatabase::class.java,
            "warlock-database"
        ).fallbackToDestructiveMigration().build()

        shoppingRepository = ShoppingRepositoryImpl(database.shoppingDao())
        todoRepository = TodoRepositoryImpl(database.todoDao())
        financeRepository = FinanceRepositoryImpl(database.financeDao())
        fitnessRepository = FitnessRepositoryImpl(database.fitnessDao())
    }
}
