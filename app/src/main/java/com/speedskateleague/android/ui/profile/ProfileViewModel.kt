package com.speedskateleague.android.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.speedskateleague.android.SslApplication
import com.speedskateleague.android.network.EditableProfileDto
import com.speedskateleague.android.network.MeProfile
import com.speedskateleague.android.network.ProfileUpdateRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProfileUiState(
    val profile: MeProfile? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    // Editor
    val editable: EditableProfileDto? = null,
    val isLoadingEditable: Boolean = false,
    val isSavingProfile: Boolean = false,
    val editError: String? = null,
)

/**
 * Android equivalent of ProfileCard.swift's identity section, plus the native
 * own-profile editor (EditProfileView / EditProfileViewModel).
 */
class ProfileViewModel(app: Application) : AndroidViewModel(app) {
    private val apiClient = (app as SslApplication).apiClient

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            runCatching { apiClient.api.me() }
                .onSuccess { profile ->
                    _uiState.value = _uiState.value.copy(profile = profile, isLoading = false)
                }
                .onFailure { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Unable to load profile.",
                    )
                }
        }
    }

    /** Fetch the editable slice of /api/me when the user opens the editor. */
    fun loadEditable() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingEditable = true, editError = null)
            runCatching { apiClient.api.getEditableProfile() }
                .onSuccess { _uiState.value = _uiState.value.copy(editable = it, isLoadingEditable = false) }
                .onFailure {
                    _uiState.value = _uiState.value.copy(
                        isLoadingEditable = false,
                        editError = "Couldn't load your profile to edit. Try again.",
                    )
                }
        }
    }

    fun saveProfile(request: ProfileUpdateRequest, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSavingProfile = true, editError = null)
            val result = runCatching { apiClient.api.updateProfile(request) }
            _uiState.value = _uiState.value.copy(isSavingProfile = false)
            if (result.isSuccess) {
                load() // refresh the view card
                onDone(true)
            } else {
                _uiState.value = _uiState.value.copy(editError = "Couldn't save. Check your connection and try again.")
                onDone(false)
            }
        }
    }

    fun clearEditState() {
        _uiState.value = _uiState.value.copy(editable = null, editError = null)
    }
}
