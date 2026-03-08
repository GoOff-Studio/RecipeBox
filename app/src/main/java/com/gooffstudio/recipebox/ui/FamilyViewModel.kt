package com.gooffstudio.recipebox.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gooffstudio.recipebox.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class FamilyUiState(
    val members: List<FamilyMember> = emptyList(),
    val error: String? = null
)

class FamilyViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = RecipeDatabase.getDatabase(application).familyMemberDao()

    private val _uiState = MutableStateFlow(FamilyUiState())
    val uiState: StateFlow<FamilyUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            dao.getAllMembers().collect { members ->
                _uiState.update { it.copy(members = members) }
            }
        }
    }

    fun addMember(name: String, skinColor: Int, hairColor: Int, shirtColor: Int) {
        viewModelScope.launch {
            val count = dao.getMemberCount()
            if (count >= 10) {
                _uiState.update { it.copy(error = "Maximum of 10 family members reached") }
                return@launch
            }
            dao.insertMember(
                FamilyMember(
                    name = name.trim(),
                    skinColor = skinColor,
                    hairColor = hairColor,
                    shirtColor = shirtColor,
                    displayOrder = count
                )
            )
        }
    }

    fun updateMember(member: FamilyMember) {
        viewModelScope.launch { dao.updateMember(member) }
    }

    fun deleteMember(member: FamilyMember) {
        viewModelScope.launch { dao.deleteMember(member) }
    }

    fun clearError() = _uiState.update { it.copy(error = null) }
}
