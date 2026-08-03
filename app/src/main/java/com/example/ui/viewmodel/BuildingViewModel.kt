package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.model.BuildingExpense
import com.example.data.model.BuildingUnit
import com.example.data.model.Payment
import com.example.data.repository.BuildingRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class BuildingViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: BuildingRepository

    val units: StateFlow<List<BuildingUnit>>
    val payments: StateFlow<List<Payment>>
    val expenses: StateFlow<List<BuildingExpense>>

    init {
        val database = AppDatabase.getDatabase(application)
        repository = BuildingRepository(database.buildingDao())

        units = repository.allUnits.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        payments = repository.allPayments.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        expenses = repository.allExpenses.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Seed default data if database is empty
        viewModelScope.launch {
            units.firstOrNull()?.let { currentUnits ->
                if (currentUnits.isEmpty()) {
                    seedDefaultData()
                }
            } ?: run {
                // If units was null for some reason (rare), double-check and seed if empty
                val currentList = repository.allUnits.first()
                if (currentList.isEmpty()) {
                    seedDefaultData()
                }
            }
        }
    }

    private suspend fun seedDefaultData() {
        val u1 = BuildingUnit(unitNumber = "۱", residentName = "مهندس امیر کریمی", phoneNumber = "09121111111", residentCount = 3, areaSize = 95.0, monthlyChargeAmount = 450000)
        val u2 = BuildingUnit(unitNumber = "۲", residentName = "فرزاد رضایی", phoneNumber = "09122222222", residentCount = 4, areaSize = 110.0, monthlyChargeAmount = 500000)
        val u3 = BuildingUnit(unitNumber = "۳", residentName = "خانم مریم حسینی", phoneNumber = "09123333333", residentCount = 2, areaSize = 85.0, monthlyChargeAmount = 400000)
        val u4 = BuildingUnit(unitNumber = "۴", residentName = "سهراب علوی", phoneNumber = "09124444444", residentCount = 1, areaSize = 75.0, monthlyChargeAmount = 350000)
        val u5 = BuildingUnit(unitNumber = "۵", residentName = "دکتر رضا عباسی", phoneNumber = "09125555555", residentCount = 5, areaSize = 135.0, monthlyChargeAmount = 600000)

        val id1 = repository.insertUnit(u1).toInt()
        val id2 = repository.insertUnit(u2).toInt()
        val id3 = repository.insertUnit(u3).toInt()
        val id4 = repository.insertUnit(u4).toInt()
        val id5 = repository.insertUnit(u5).toInt()

        // Insert some sample payments
        repository.insertPayment(Payment(unitId = id1, unitName = "واحد ۱ (امیر کریمی)", amount = 450000, date = "۱۴۰۵/۰۴/۰۱", period = "تیر ۱۴۰۵", trackingCode = "TRX-5829", description = "شارژ ثابت تیر ماه"))
        repository.insertPayment(Payment(unitId = id2, unitName = "واحد ۲ (فرزاد رضایی)", amount = 500000, date = "۱۴۰۵/۰۴/۰۲", period = "تیر ۱۴۰۵", trackingCode = "TRX-1049", description = "پرداخت آنلاین شارژ مسکن"))
        repository.insertPayment(Payment(unitId = id3, unitName = "واحد ۳ (مریم حسینی)", amount = 400000, date = "۱۴۰۵/۰۴/۰۳", period = "تیر ۱۴۰۵", trackingCode = "TRX-4491", description = "انتقال کارت به کارت"))
        repository.insertPayment(Payment(unitId = id1, unitName = "واحد ۱ (امیر کریمی)", amount = 450000, date = "۱۴۰۵/۰۳/۰۱", period = "خرداد ۱۴۰۵", trackingCode = "TRX-2201", description = "شارژ ثابت خرداد"))
        repository.insertPayment(Payment(unitId = id2, unitName = "واحد ۲ (فرزاد رضایی)", amount = 500000, date = "۱۴۰۵/۰۳/۰۳", period = "خرداد ۱۴۰۵", trackingCode = "TRX-8310", description = "شارژ ثابت خرداد"))

        // Insert some sample expenses
        repository.insertExpense(BuildingExpense(title = "نظافت راه‌پله و حیاط", amount = 300000, date = "۱۴۰۵/۰۴/۰۲", category = "نظافت و سرایداری", description = "دستمزد هفتگی شرکت خدماتی"))
        repository.insertExpense(BuildingExpense(title = "سرویس ماهیانه آسانسور", amount = 650000, date = "۱۴۰۵/۰۴/۰۵", category = "تعمیرات", description = "روغن‌کاری و تنظیم ترمز کابین"))
        repository.insertExpense(BuildingExpense(title = "قبض برق مشاعات و آسانسور", amount = 220000, date = "۱۴۰۵/۰۴/۰۸", category = "قبوض", description = "دوره دو ماهه بهار"))
        repository.insertExpense(BuildingExpense(title = "خرید لامپ‌های سنسوردار پارکینگ", amount = 150000, date = "۱۴۰۵/۰۳/۱۵", category = "متفرقه", description = "۵ عدد لامپ LED راهرو"))
    }

    // --- Actions ---
    fun saveUnit(id: Int = 0, unitNumber: String, residentName: String, phoneNumber: String, residentCount: Int, areaSize: Double, monthlyChargeAmount: Long) {
        viewModelScope.launch {
            val unit = BuildingUnit(
                id = id,
                unitNumber = unitNumber.trim(),
                residentName = residentName.trim(),
                phoneNumber = phoneNumber.trim(),
                residentCount = residentCount,
                areaSize = areaSize,
                monthlyChargeAmount = monthlyChargeAmount
            )
            repository.insertUnit(unit)
        }
    }

    fun deleteUnit(unit: BuildingUnit) {
        viewModelScope.launch {
            repository.deleteUnit(unit)
        }
    }

    fun savePayment(id: Int = 0, unitId: Int, unitName: String, amount: Long, date: String, period: String, trackingCode: String, description: String) {
        viewModelScope.launch {
            val payment = Payment(
                id = id,
                unitId = unitId,
                unitName = unitName,
                amount = amount,
                date = date.trim(),
                period = period.trim(),
                trackingCode = trackingCode.trim(),
                description = description.trim()
            )
            repository.insertPayment(payment)
        }
    }

    fun deletePayment(payment: Payment) {
        viewModelScope.launch {
            repository.deletePayment(payment)
        }
    }

    fun saveExpense(id: Int = 0, title: String, amount: Long, date: String, category: String, description: String) {
        viewModelScope.launch {
            val expense = BuildingExpense(
                id = id,
                title = title.trim(),
                amount = amount,
                date = date.trim(),
                category = category,
                description = description.trim()
            )
            repository.insertExpense(expense)
        }
    }

    fun deleteExpense(expense: BuildingExpense) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
        }
    }
}
