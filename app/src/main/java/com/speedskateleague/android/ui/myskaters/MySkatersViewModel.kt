package com.speedskateleague.android.ui.myskaters

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.speedskateleague.android.SslApplication
import com.speedskateleague.android.network.ChildDto
import com.speedskateleague.android.network.ChildEditRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MySkatersUiState(
    val children: List<ChildDto> = emptyList(),
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val hasLoadedOnce: Boolean = false,
    val message: String? = null,
)

/** Android equivalent of MySkatersViewModel in MySkaters.swift — the signed-in
 *  parent's registered children (list + add/edit/delete). */
class MySkatersViewModel(app: Application) : AndroidViewModel(app) {
    private val apiClient = (app as SslApplication).apiClient

    private val _uiState = MutableStateFlow(MySkatersUiState())
    val uiState: StateFlow<MySkatersUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, message = null)
            runCatching { apiClient.api.getMyChildren() }
                .onSuccess { children ->
                    _uiState.value = _uiState.value.copy(
                        children = children,
                        isLoading = false,
                        hasLoadedOnce = true,
                        message = null,
                    )
                }
                .onFailure {
                    // Keep any already-loaded list; only surface an error when there's nothing to show.
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        hasLoadedOnce = true,
                        message = if (_uiState.value.children.isEmpty()) "Your skaters aren't available right now." else _uiState.value.message,
                    )
                }
        }
    }

    /** Create (id == null) or update a child, then refresh. Invokes [onDone] with success. */
    fun save(id: String?, request: ChildEditRequest, onDone: (Boolean) -> Unit) {
        if (request.fullName.isBlank()) {
            _uiState.value = _uiState.value.copy(message = "Please enter the skater's name.")
            onDone(false)
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true, message = null)
            val result = runCatching {
                if (id == null) apiClient.api.addChild(request)
                else apiClient.api.updateChild(id, request)
            }
            _uiState.value = _uiState.value.copy(isSaving = false)
            if (result.isSuccess) {
                load()
                onDone(true)
            } else {
                _uiState.value = _uiState.value.copy(message = "Couldn't save. Check your connection and try again.")
                onDone(false)
            }
        }
    }

    fun delete(id: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true, message = null)
            val result = runCatching { apiClient.api.deleteChild(id) }
            _uiState.value = _uiState.value.copy(isSaving = false)
            if (result.isSuccess) {
                load()
                onDone(true)
            } else {
                _uiState.value = _uiState.value.copy(message = "Couldn't remove this skater. Try again.")
                onDone(false)
            }
        }
    }

    fun clearMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }
}
