package com.epacheco.reports.compose_reformat.ui.new_password

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.epacheco.reports.compose_reformat.repository.auth.supabase.AuthenticationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NewPasswordUiState(
    val password: String = "",
    val confirmPassword: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val success: Boolean = false
) {
    val passwordsMatch: Boolean get() = password == confirmPassword
    val canSave: Boolean
        get() = password.length >= 6 && passwordsMatch && !isLoading && !success
}

@HiltViewModel
class NewPasswordViewModel @Inject constructor(
    private val authRepository: AuthenticationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(NewPasswordUiState())
    val uiState: StateFlow<NewPasswordUiState> = _uiState

    fun onPasswordChanged(value: String) =
        _uiState.update { it.copy(password = value, errorMessage = null) }

    fun onConfirmChanged(value: String) =
        _uiState.update { it.copy(confirmPassword = value, errorMessage = null) }

    fun save() {
        val state = _uiState.value
        when {
            state.password.length < 6 ->
                _uiState.update { it.copy(errorMessage = "La contraseña debe tener al menos 6 caracteres.") }
            !state.passwordsMatch ->
                _uiState.update { it.copy(errorMessage = "Las contraseñas no coinciden.") }
            else -> viewModelScope.launch {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                val result = authRepository.updatePassword(state.password)
                if (result.isSuccess) {
                    // Cerrar la sesión de recuperación: debe entrar con la nueva.
                    authRepository.signOut()
                    _uiState.update { it.copy(isLoading = false, success = true) }
                } else {
                    val e = result.exceptionOrNull() ?: Exception()
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = friendly(e))
                    }
                }
            }
        }
    }

    private fun friendly(e: Throwable): String {
        val msg = (e.message ?: "") + " " + (e.cause?.message ?: "")
        return when {
            msg.contains("same password", true) || msg.contains("different from the old", true) ->
                "La nueva contraseña debe ser diferente a la anterior."
            msg.contains("weak", true) || msg.contains("at least", true) ->
                "La contraseña es muy débil. Usa al menos 6 caracteres."
            msg.contains("session", true) || msg.contains("jwt", true) ||
                    msg.contains("expired", true) || msg.contains("unauthorized", true) ->
                "El enlace expiró. Pide uno nuevo desde \"Olvidé mi contraseña\"."
            msg.contains("unable to resolve host", true) || msg.contains("timeout", true) ||
                    msg.contains("network", true) ->
                "Sin conexión. Revisa tu internet e inténtalo de nuevo."
            else -> "No se pudo cambiar la contraseña. Inténtalo de nuevo."
        }
    }
}
