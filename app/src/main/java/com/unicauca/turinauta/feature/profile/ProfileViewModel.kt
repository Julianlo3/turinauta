package com.unicauca.turinauta.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.unicauca.turinauta.core.model.UserProfile
import com.unicauca.turinauta.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val user: UserProfile? = null,
    val isAuthenticated: Boolean = false,
    val isSigningOut: Boolean = false,
    val errorMessage: String? = null,
)

class ProfileViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ProfileUiState(
            user = authRepository.currentUser.value,
            isAuthenticated = authRepository.isAuthenticated.value,
        ),
    )
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.currentUser.collect { user ->
                if (user == null) {
                    // HU-25: limpiar inmediatamente el estado privado al cerrar sesión
                    _uiState.value = ProfileUiState(
                        user = null,
                        isAuthenticated = false,
                    )
                } else {
                    _uiState.update {
                        it.copy(
                            user = user,
                            isAuthenticated = true,
                            errorMessage = null,
                        )
                    }
                }
            }
        }
    }

    fun refresh() {
        if (!authRepository.isAuthenticated.value) return
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null) }
            authRepository.refreshProfile().onFailure {
                _uiState.update { current ->
                    if (current.isAuthenticated) {
                        current.copy(errorMessage = "No pudimos actualizar tu perfil. Intenta nuevamente.")
                    } else current
                }
            }
        }
    }

    fun signOut() {
        if (_uiState.value.isSigningOut) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSigningOut = true) }
            authRepository.signOut()
            // Limpieza inmediata del estado privado en memoria (HU-25)
            _uiState.value = ProfileUiState(
                user = null,
                isAuthenticated = false,
                isSigningOut = false,
            )
        }
    }

    companion object {
        fun factory(authRepository: AuthRepository): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ProfileViewModel(authRepository) as T
        }
    }
}
