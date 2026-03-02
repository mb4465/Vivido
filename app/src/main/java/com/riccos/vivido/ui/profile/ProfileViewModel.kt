package com.riccos.vivido.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.riccos.vivido.data.model.Profile
import com.riccos.vivido.data.repository.AuthRepository
import com.riccos.vivido.data.repository.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val authRepository: AuthRepository = AuthRepository(),
    private val profileRepository: ProfileRepository = ProfileRepository()
) : ViewModel() {

    private val _profile = MutableStateFlow<Profile?>(null)
    val profile: StateFlow<Profile?> = _profile.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        loadProfile()
    }

    fun loadProfile() {
        val userId = authRepository.currentUser?.id ?: return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                _profile.value = profileRepository.getProfile(userId)
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateProfile(displayName: String, bio: String, username: String) {
        val currentProfile = _profile.value ?: return
        val updatedProfile = currentProfile.copy(
            displayName = displayName,
            bio = bio,
            username = username
        )
        viewModelScope.launch {
            _isLoading.value = true
            try {
                profileRepository.updateProfile(updatedProfile)
                _profile.value = updatedProfile
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun uploadAvatar(byteArray: ByteArray) {
        val userId = authRepository.currentUser?.id ?: return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val url = profileRepository.uploadAvatar(userId, byteArray)
                _profile.value = _profile.value?.copy(avatarUrl = url)
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteAccount(onSuccess: () -> Unit) {
        val userId = authRepository.currentUser?.id ?: return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                profileRepository.deleteAccount(userId)
                authRepository.signOut()
                onSuccess()
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }
}
