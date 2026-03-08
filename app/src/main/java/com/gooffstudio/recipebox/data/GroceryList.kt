package com.gooffstudio.recipebox.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "grocery_lists")
data class GroceryList(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String = "Grocery List",
    val createdAt: Long = System.currentTimeMillis()
)
