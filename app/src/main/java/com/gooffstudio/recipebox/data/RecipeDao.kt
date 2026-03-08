package com.gooffstudio.recipebox.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeDao {

    @Query("SELECT * FROM recipes ORDER BY title ASC")
    fun getAllRecipes(): Flow<List<Recipe>>

    @Query("SELECT * FROM recipes WHERE id = :id")
    suspend fun getRecipeById(id: Long): Recipe?

    @Query("""
        SELECT * FROM recipes WHERE
        (:query = '' OR title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%')
        AND (:course = '' OR course LIKE '%' || :course || '%')
        AND (:ingredient = '' OR ingredients LIKE '%' || :ingredient || '%' OR mainIngredient LIKE '%' || :ingredient || '%')
        AND (:collection = '' OR collections LIKE '%' || :collection || '%')
        ORDER BY title ASC
    """)
    fun searchRecipes(
        query: String = "",
        course: String = "",
        ingredient: String = "",
        collection: String = ""
    ): Flow<List<Recipe>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipe(recipe: Recipe): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipes(recipes: List<Recipe>)

    @Update
    suspend fun updateRecipe(recipe: Recipe)

    @Delete
    suspend fun deleteRecipe(recipe: Recipe)

    @Query("SELECT DISTINCT course FROM recipes WHERE course != '' ORDER BY course ASC")
    fun getDistinctCourses(): Flow<List<String>>

    @Query("SELECT collections FROM recipes WHERE collections != ''")
    suspend fun getAllCollectionStrings(): List<String>

    @Query("SELECT * FROM recipes WHERE collections = '' ORDER BY title ASC")
    fun getUncollectedRecipes(): Flow<List<Recipe>>

    @Query("SELECT COUNT(*) FROM recipes")
    suspend fun getRecipeCount(): Int
}
