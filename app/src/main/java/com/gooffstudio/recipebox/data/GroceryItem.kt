package com.gooffstudio.recipebox.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class GroceryCategory {
    PRODUCE,
    MEAT_SEAFOOD,
    DAIRY_EGGS,
    BAKERY,
    PANTRY,
    FROZEN,
    BEVERAGES,
    SNACKS,
    OTHER;

    fun displayName(): String = when (this) {
        PRODUCE      -> "Produce"
        MEAT_SEAFOOD -> "Meat & Seafood"
        DAIRY_EGGS   -> "Dairy & Eggs"
        BAKERY       -> "Bakery"
        PANTRY       -> "Pantry"
        FROZEN       -> "Frozen"
        BEVERAGES    -> "Beverages"
        SNACKS       -> "Snacks"
        OTHER        -> "Other"
    }
}

@Entity(tableName = "grocery_items")
data class GroceryItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val listId: Long = 1,              // references GroceryList.id
    val recipeId: Long? = null,        // null if added manually
    val itemName: String = "",
    val baseAmount: Float? = null,     // amount at recipe's original serving size
    val unit: String = "",             // standard or custom unit string
    val prepNotes: String = "",        // e.g. "minced", "room temperature"
    val category: GroceryCategory = GroceryCategory.OTHER,
    val isChecked: Boolean = false,
    val sortOrder: Int = 0,
    val recipeServings: Int = 1        // original servings this amount is based on
)
