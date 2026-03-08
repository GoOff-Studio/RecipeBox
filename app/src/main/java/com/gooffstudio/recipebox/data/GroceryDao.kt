package com.gooffstudio.recipebox.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface GroceryDao {

    // Lists
    @Query("SELECT * FROM grocery_lists ORDER BY createdAt DESC")
    fun getAllLists(): Flow<List<GroceryList>>

    @Query("SELECT * FROM grocery_lists LIMIT 1")
    suspend fun getDefaultList(): GroceryList?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertList(list: GroceryList): Long

    @Delete
    suspend fun deleteList(list: GroceryList)

    // Items
    @Query("SELECT * FROM grocery_items WHERE listId = :listId ORDER BY category ASC, sortOrder ASC, itemName ASC")
    fun getItemsForList(listId: Long): Flow<List<GroceryItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: GroceryItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<GroceryItem>)

    @Update
    suspend fun updateItem(item: GroceryItem)

    @Delete
    suspend fun deleteItem(item: GroceryItem)

    @Query("UPDATE grocery_items SET isChecked = :checked WHERE id = :itemId")
    suspend fun setChecked(itemId: Long, checked: Boolean)

    @Query("UPDATE grocery_items SET category = :category WHERE id = :itemId")
    suspend fun setCategory(itemId: Long, category: GroceryCategory)

    @Query("DELETE FROM grocery_items WHERE listId = :listId AND isChecked = 1")
    suspend fun clearCheckedItems(listId: Long)

    @Query("DELETE FROM grocery_items WHERE listId = :listId")
    suspend fun clearAllItems(listId: Long)

    @Query("SELECT COUNT(*) FROM grocery_items WHERE listId = :listId AND isChecked = 0")
    fun getUncheckedCount(listId: Long): Flow<Int>
}
