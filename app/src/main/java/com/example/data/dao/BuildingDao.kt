package com.example.data.dao

import androidx.room.*
import com.example.data.model.BuildingUnit
import com.example.data.model.BuildingExpense
import com.example.data.model.Payment
import kotlinx.coroutines.flow.Flow

@Dao
interface BuildingDao {
    // --- Units ---
    @Query("SELECT * FROM building_units ORDER BY CAST(unitNumber AS INTEGER) ASC, unitNumber ASC")
    fun getAllUnits(): Flow<List<BuildingUnit>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUnit(unit: BuildingUnit): Long

    @Delete
    suspend fun deleteUnit(unit: BuildingUnit)

    @Query("SELECT * FROM building_units WHERE id = :id LIMIT 1")
    suspend fun getUnitById(id: Int): BuildingUnit?

    // --- Payments ---
    @Query("SELECT * FROM payments ORDER BY date DESC, id DESC")
    fun getAllPayments(): Flow<List<Payment>>

    @Query("SELECT * FROM payments WHERE unitId = :unitId ORDER BY date DESC")
    fun getPaymentsForUnit(unitId: Int): Flow<List<Payment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: Payment): Long

    @Delete
    suspend fun deletePayment(payment: Payment)

    @Query("DELETE FROM payments WHERE unitId = :unitId")
    suspend fun deletePaymentsByUnit(unitId: Int)

    // --- Expenses ---
    @Query("SELECT * FROM expenses ORDER BY date DESC, id DESC")
    fun getAllExpenses(): Flow<List<BuildingExpense>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: BuildingExpense): Long

    @Delete
    suspend fun deleteExpense(expense: BuildingExpense)
}
