package com.gooffstudio.recipebox.data

import androidx.room.TypeConverter

class Converters {

    @TypeConverter
    fun fromReactionState(value: ReactionState): String = value.name

    @TypeConverter
    fun toReactionState(value: String): ReactionState =
        ReactionState.valueOf(value)

    @TypeConverter
    fun fromGroceryCategory(value: GroceryCategory): String = value.name

    @TypeConverter
    fun toGroceryCategory(value: String): GroceryCategory =
        GroceryCategory.valueOf(value)
}
