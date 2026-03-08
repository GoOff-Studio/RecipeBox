package com.gooffstudio.recipebox.data

import androidx.room.Entity

enum class ReactionState { NO_OPINION, LIKE, LOVE, HATE }

@Entity(
    tableName = "recipe_reactions",
    primaryKeys = ["recipeId", "memberId"]
)
data class RecipeReaction(
    val recipeId: Long,
    val memberId: Long,
    val reaction: ReactionState = ReactionState.NO_OPINION
)
