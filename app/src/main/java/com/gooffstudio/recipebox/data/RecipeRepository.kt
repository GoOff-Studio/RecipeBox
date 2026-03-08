package com.gooffstudio.recipebox.data

import kotlinx.coroutines.flow.Flow

class RecipeRepository(private val dao: RecipeDao) {

    fun getAllRecipes(): Flow<List<Recipe>> = dao.getAllRecipes()

    fun searchRecipes(
        query: String = "",
        course: String = "",
        ingredient: String = "",
        collection: String = ""
    ): Flow<List<Recipe>> = dao.searchRecipes(query, course, ingredient, collection)

    suspend fun getRecipeById(id: Long): Recipe? = dao.getRecipeById(id)

    suspend fun insertRecipe(recipe: Recipe): Long = dao.insertRecipe(recipe)

    suspend fun insertRecipes(recipes: List<Recipe>) = dao.insertRecipes(recipes)

    suspend fun updateRecipe(recipe: Recipe) = dao.updateRecipe(recipe)

    suspend fun deleteRecipe(recipe: Recipe) = dao.deleteRecipe(recipe)

    fun getDistinctCourses(): Flow<List<String>> = dao.getDistinctCourses()

    suspend fun getAllCollections(): Set<String> {
        return dao.getAllCollectionStrings()
            .flatMap { s -> s.split(",").map { it.trim() } }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    fun getUncollectedRecipes(): Flow<List<Recipe>> = dao.getUncollectedRecipes()

    suspend fun getRecipeCount(): Int = dao.getRecipeCount()
}
