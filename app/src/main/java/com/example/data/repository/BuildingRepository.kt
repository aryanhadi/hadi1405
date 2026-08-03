package com.example.data.repository

import com.example.data.dao.BuildingDao
import com.example.data.model.BuildingUnit
import com.example.data.model.BuildingExpense
import com.example.data.model.Payment
import kotlinx.coroutines.flow.Flow

class BuildingRepository(private val buildingDao: BuildingDao) {
    val allUnits: Flow<List<BuildingUnit>> = buildingDao.getAllUnits()
    val allPayments: Flow<List<Payment>> = buildingDao.getAllPayments()
    val allExpenses: Flow<List<BuildingExpense>> = buildingDao.getAllExpenses()

    fun getPaymentsForUnit(unitId: Int): Flow<List<Payment>> = buildingDao.getPaymentsForUnit(unitId)

    suspend fun getUnitById(id: Int): BuildingUnit? = buildingDao.getUnitById(id)

    suspend fun insertUnit(unit: BuildingUnit): Long = buildingDao.insertUnit(unit)

    suspend fun deleteUnit(unit: BuildingUnit) {
        buildingDao.deletePaymentsByUnit(unit.id)
        buildingDao.deleteUnit(unit)
    }

    suspend fun insertPayment(payment: Payment): Long = buildingDao.insertPayment(payment)

    suspend fun deletePayment(payment: Payment) = buildingDao.deletePayment(payment)

    suspend fun insertExpense(expense: BuildingExpense): Long = buildingDao.insertExpense(expense)

    suspend fun deleteExpense(expense: BuildingExpense) = buildingDao.deleteExpense(expense)
}
