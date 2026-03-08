package com.gooffstudio.recipebox.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gooffstudio.recipebox.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class GroceryUiState(
    val items: List<GroceryItem> = emptyList(),
    val listId: Long = 1,
    val targetServings: Int = 1,
    val uncheckedCount: Int = 0,
    val error: String? = null
)

class GroceryViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = RecipeDatabase.getDatabase(application).groceryDao()

    private val _uiState = MutableStateFlow(GroceryUiState())
    val uiState: StateFlow<GroceryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val list = dao.getDefaultList() ?: run {
                val id = dao.insertList(GroceryList(name = "Grocery List"))
                GroceryList(id = id)
            }
            _uiState.update { it.copy(listId = list.id) }

            launch {
                dao.getItemsForList(list.id).collect { items ->
                    _uiState.update { it.copy(items = items) }
                }
            }
            launch {
                dao.getUncheckedCount(list.id).collect { count ->
                    _uiState.update { it.copy(uncheckedCount = count) }
                }
            }
        }
    }

    /** Adds ingredients from a recipe after the user has deselected what they already have. */
    fun addFromRecipe(recipe: Recipe, selectedIngredients: List<String>, targetServings: Int) {
        viewModelScope.launch {
            val listId = _uiState.value.listId
            val items = selectedIngredients.mapIndexed { index, rawIngredient ->
                val parsed = IngredientParser.parse(rawIngredient)
                GroceryItem(
                    listId = listId,
                    recipeId = recipe.id,
                    itemName = parsed.itemName,
                    baseAmount = parsed.amount,
                    unit = parsed.unit,
                    prepNotes = parsed.prepNotes,
                    category = CategoryGuesser.guess(parsed.itemName),
                    recipeServings = recipe.servings.takeIf { it > 0 } ?: 1,
                    sortOrder = index
                )
            }
            dao.insertItems(items)
        }
    }

    fun addItem(itemName: String, amount: Float?, unit: String, prepNotes: String, category: GroceryCategory) {
        viewModelScope.launch {
            dao.insertItem(
                GroceryItem(
                    listId = _uiState.value.listId,
                    itemName = itemName.trim(),
                    baseAmount = amount,
                    unit = unit.trim(),
                    prepNotes = prepNotes.trim(),
                    category = category,
                    recipeServings = 1
                )
            )
        }
    }

    fun toggleChecked(item: GroceryItem) {
        viewModelScope.launch { dao.setChecked(item.id, !item.isChecked) }
    }

    fun moveToCategory(item: GroceryItem, category: GroceryCategory) {
        viewModelScope.launch { dao.setCategory(item.id, category) }
    }

    fun updateItem(item: GroceryItem) {
        viewModelScope.launch { dao.updateItem(item) }
    }

    fun deleteItem(item: GroceryItem) {
        viewModelScope.launch { dao.deleteItem(item) }
    }

    fun clearChecked() {
        viewModelScope.launch { dao.clearCheckedItems(_uiState.value.listId) }
    }

    fun clearAll() {
        viewModelScope.launch { dao.clearAllItems(_uiState.value.listId) }
    }

    fun setTargetServings(servings: Int) {
        _uiState.update { it.copy(targetServings = servings.coerceAtLeast(1)) }
    }

    /** Returns the display amount for an item scaled to current target servings. */
    fun scaledAmount(item: GroceryItem): String {
        val scaled = IngredientParser.scaleAmount(
            item.baseAmount,
            item.recipeServings,
            _uiState.value.targetServings
        )
        return IngredientParser.formatAmount(scaled)
    }

    fun clearError() = _uiState.update { it.copy(error = null) }
}
