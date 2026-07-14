package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "items")
data class ItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val sku: String = "",
    val stock: Int,
    val minStock: Int = 5,
    val price: Double,
    val costPrice: Double = 0.0,
    val category: String = "Umum"
)
