package com.gooffstudio.recipebox.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gooffstudio.recipebox.data.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class RecipeListMode {
    ALL,         // all recipes
    COLLECTION,  // filtered by a named collection
    UNSORTED     // no collection assigned
}

data class SearchState(
    val query: String = "",
    val course: String = "",
    val ingredient: String = "",
    val collection: String = "",
    val memberFilter: Long? = null  // filter by family member who likes/loves
) {
    val isActive: Boolean get() = query.isNotEmpty()
            || course.isNotEmpty()
            || ingredient.isNotEmpty()
            || collection.isNotEmpty()
            || memberFilter != null
}

data class RecipeListUiState(
    val recipes: List<Recipe> = emptyList(),
    val courses: List<String> = emptyList(),
    val collections: Set<String> = emptySet(),
    val listMode: RecipeListMode = RecipeListMode.ALL,
    val activeCollection: String = "",
    val isLoading: Boolean = false,
    val importProgress: Pair<Int, Int>? = null,
    val error: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class RecipeViewModel(application: Application) : AndroidViewModel(application) {

    private val db = RecipeDatabase.getDatabase(application)
    private val repository = RecipeRepository(db.recipeDao())
    private val csvImporter = CsvImporter()
    private val photoManager = PhotoManager(application)

    private val _searchState = MutableStateFlow(SearchState())
    val searchState: StateFlow<SearchState> = _searchState.asStateFlow()

    private val _uiState = MutableStateFlow(RecipeListUiState())
    val uiState: StateFlow<RecipeListUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(_searchState, _uiState.map { it.listMode to it.activeCollection }) { search, (mode, activeCollection) ->
                Triple(search, mode, activeCollection)
            }.flatMapLatest { (search, mode, activeCollection) ->
                when {
                    mode == RecipeListMode.UNSORTED -> repository.getUncollectedRecipes()
                    mode == RecipeListMode.COLLECTION -> repository.searchRecipes(collection = activeCollection)
                    search.memberFilter != null -> db.familyMemberDao().getRecipesMemberLikes(search.memberFilter)
                    search.isActive -> repository.searchRecipes(
                        search.query, search.course, search.ingredient, search.collection
                    )
                    else -> repository.getAllRecipes()
                }
            }.collect { recipes ->
                _uiState.update { it.copy(recipes = recipes) }
            }
        }

        viewModelScope.launch {
            repository.getDistinctCourses().collect { courses ->
                _uiState.update { it.copy(courses = courses) }
            }
        }

        viewModelScope.launch {
            repository.getAllCollections().let { collections ->
                _uiState.update { it.copy(collections = collections) }
            }
        }
    }

    fun setListMode(mode: RecipeListMode, collection: String = "") {
        _uiState.update { it.copy(listMode = mode, activeCollection = collection) }
        _searchState.update { SearchState() }
    }

    fun updateSearch(query: String) = _searchState.update { it.copy(query = query) }
    fun updateCourseFilter(course: String) = _searchState.update { it.copy(course = course) }
    fun updateIngredientFilter(ingredient: String) = _searchState.update { it.copy(ingredient = ingredient) }
    fun updateMemberFilter(memberId: Long?) = _searchState.update { it.copy(memberFilter = memberId) }
    fun clearSearch() = _searchState.update { SearchState() }

    fun importFromCsv(context: Context, inputStream: java.io.InputStream) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, importProgress = Pair(0, 0)) }
            try {
                val pairs = csvImporter.importFromStream(inputStream) { current, total ->
                    _uiState.update { it.copy(importProgress = Pair(current, total)) }
                }
                repository.insertRecipes(pairs.map { it.first })

                // Refresh collections after import
                val collections = repository.getAllCollections()
                _uiState.update { it.copy(collections = collections) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Import failed: ${e.message}") }
            } finally {
                _uiState.update { it.copy(isLoading = false, importProgress = null) }
            }
        }
    }

    fun saveRecipe(recipe: Recipe, onComplete: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = if (recipe.id == 0L) {
                repository.insertRecipe(recipe)
            } else {
                repository.updateRecipe(recipe)
                recipe.id
            }
            val collections = repository.getAllCollections()
            _uiState.update { it.copy(collections = collections) }
            onComplete(id)
        }
    }

    fun deleteRecipe(recipe: Recipe) {
        viewModelScope.launch {
            if (recipe.localPhotoPath.isNotBlank()) {
                photoManager.deletePhoto(recipe.localPhotoPath)
            }
            repository.deleteRecipe(recipe)
        }
    }

    fun clearError() = _uiState.update { it.copy(error = null) }
}
