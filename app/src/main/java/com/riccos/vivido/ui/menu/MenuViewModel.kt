package com.riccos.vivido.ui.menu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.riccos.vivido.data.model.ModifierGroup
import com.riccos.vivido.data.model.ModifierOption
import com.riccos.vivido.data.repository.MenuRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class MenuUiState(
    val modifierGroups: List<ModifierGroup> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class MenuViewModel(
    private val repository: MenuRepository = MenuRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(MenuUiState())
    val uiState: StateFlow<MenuUiState> = _uiState.asStateFlow()

    init {
        loadModifierGroups()
    }

    fun loadModifierGroups() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val groups = repository.getModifierGroups()
                _uiState.update { it.copy(modifierGroups = groups, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message, isLoading = false) }
            }
        }
    }

    fun saveModifierGroup(group: ModifierGroup) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                repository.saveModifierGroup(group)
                loadModifierGroups()
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message, isLoading = false) }
            }
        }
    }

    fun deleteModifierGroup(groupId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                repository.deleteModifierGroup(groupId)
                loadModifierGroups()
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message, isLoading = false) }
            }
        }
    }

    fun uploadImage(byteArray: ByteArray, onComplete: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val url = repository.uploadModifierImage(byteArray)
                onComplete(url)
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Upload failed: ${e.message}") }
            }
        }
    }
}
