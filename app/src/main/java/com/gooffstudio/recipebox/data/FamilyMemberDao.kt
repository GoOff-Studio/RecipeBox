package com.gooffstudio.recipebox.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface FamilyMemberDao {

    @Query("SELECT * FROM family_members ORDER BY displayOrder ASC")
    fun getAllMembers(): Flow<List<FamilyMember>>

    @Query("SELECT * FROM family_members ORDER BY displayOrder ASC")
    suspend fun getAllMembersOnce(): List<FamilyMember>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(member: FamilyMember): Long

    @Update
    suspend fun updateMember(member: FamilyMember)

    @Delete
    suspend fun deleteMember(member: FamilyMember)

    @Query("SELECT COUNT(*) FROM family_members")
    suspend fun getMemberCount(): Int

    // Reactions
    @Query("SELECT * FROM recipe_reactions WHERE recipeId = :recipeId")
    fun getReactionsForRecipe(recipeId: Long): Flow<List<RecipeReaction>>

    @Query("SELECT * FROM recipe_reactions WHERE recipeId = :recipeId")
    suspend fun getReactionsForRecipeOnce(recipeId: Long): List<RecipeReaction>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setReaction(reaction: RecipeReaction)

    @Query("DELETE FROM recipe_reactions WHERE recipeId = :recipeId AND memberId = :memberId")
    suspend fun deleteReaction(recipeId: Long, memberId: Long)

    // Find recipes a member likes or loves
    @Query("""
        SELECT r.* FROM recipes r
        INNER JOIN recipe_reactions rr ON r.id = rr.recipeId
        WHERE rr.memberId = :memberId
        AND rr.reaction IN ('LIKE', 'LOVE')
        ORDER BY r.title ASC
    """)
    fun getRecipesMemberLikes(memberId: Long): Flow<List<Recipe>>
}
