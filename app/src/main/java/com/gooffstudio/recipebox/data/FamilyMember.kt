package com.gooffstudio.recipebox.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "family_members")
data class FamilyMember(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String = "",
    val skinColor: Int = 0xFFE8B88A.toInt(),
    val hairColor: Int = 0xFF3B2314.toInt(),
    val shirtColor: Int = 0xFF4A90D9.toInt(),
    val displayOrder: Int = 0
)
