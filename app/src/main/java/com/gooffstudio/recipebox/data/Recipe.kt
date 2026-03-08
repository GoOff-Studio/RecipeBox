package com.gooffstudio.recipebox.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recipes")
data class Recipe(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String = "",
    val course: String = "",
    val cuisine: String = "",
    val mainIngredient: String = "",
    val description: String = "",
    val sourceName: String = "",   // e.g. "Grandma", "AllRecipes", "NYT Cooking"
    val sourceUrl: String = "",
    val prepTimeMinutes: Int = 0,
    val cookTimeMinutes: Int = 0,
    val totalTimeMinutes: Int = 0,
    val servings: Int = 0,
    val servingsYield: String = "",
    val ingredients: String = "",    // newline-separated list
    val directions: String = "",
    val collections: String = "",    // comma-separated collection names
    val rating: Float = 0f,
    val localPhotoPath: String = "", // local file path after download/capture
    val calories: String = "",
    val fat: String = "",
    val saturatedFat: String = "",
    val cholesterol: String = "",
    val sodium: String = "",
    val sugar: String = "",
    val carbohydrate: String = "",
    val fiber: String = "",
    val protein: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
