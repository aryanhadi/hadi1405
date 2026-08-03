package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "building_units")
data class BuildingUnit(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val unitNumber: String, // e.g. "1" or "واحد ۱"
    val residentName: String, // e.g. "علی حسینی"
    val phoneNumber: String = "",
    val residentCount: Int = 1,
    val areaSize: Double = 100.0, // in square meters
    val monthlyChargeAmount: Long = 500000 // default monthly charge in Tomans
)

@Entity(tableName = "payments")
data class Payment(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val unitId: Int, // references BuildingUnit.id
    val unitName: String, // cache unit number and name to display quickly
    val amount: Long, // in Tomans
    val date: String, // e.g. "1405/04/15"
    val period: String, // e.g. "تیر ۱۴۰۵"
    val trackingCode: String = "",
    val description: String = ""
)

@Entity(tableName = "expenses")
data class BuildingExpense(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String, // e.g. "شارژ یا تعمیر آسانسور"
    val amount: Long, // in Tomans
    val date: String, // e.g. "1405/04/10"
    val category: String, // e.g. "قبوض", "تعمیرات", "نظافت و سرایداری", "متفرقه"
    val description: String = ""
)
