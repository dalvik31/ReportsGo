package com.epacheco.reports.compose_reformat.ui.deeplink

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.epacheco.reports.compose_reformat.repository.auth.supabase.AuthenticationRepository
import com.epacheco.reports.compose_reformat.ui.deeplink.state.DeepLinkHandlerState
import com.epacheco.reports.compose_reformat.ui.deeplink.state.RedirectDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DeepLinkHandlerViewModel @Inject constructor(
    private val authRepository: AuthenticationRepository
): ViewModel() {

    private val _state = MutableStateFlow(DeepLinkHandlerState())
    val state: StateFlow<DeepLinkHandlerState> = _state.asStateFlow()

    fun verifyGoogleAuth(code: String) {
        viewModelScope.launch {
            authRepository.exchangeCodeForSession(code).fold(
                onSuccess = {
                    _state.value =
                        _state.value.copy(
                            redirectDestination = RedirectDestination.EmailConfirmation
                        )
                },
                onFailure = {
                    // Antes este bloque estaba VACÍO: si handleDeeplinks ya
                    // había intercambiado el mismo code (carrera por el
                    // code PKCE, que solo se puede canjear una vez), el
                    // intercambio fallaba aquí y no se navegaba a ningún
                    // lado: la app se quedaba en "Abriendo ReportsGo…".
                    // Si llegamos aquí, la sesión normalmente ya la importó
                    // handleDeeplinks, así que se navega igual (mismo
                    // criterio que verifyEmailConfirmation en onFailure).
                    _state.value =
                        _state.value.copy(
                            redirectDestination = RedirectDestination.EmailConfirmation
                        )
                }
            )
        }
    }

    fun verifyEmailConfirmation(token: String) {
        viewModelScope.launch {
            authRepository.verifyEmail(token).fold(
                onSuccess = {
                    _state.value =
                        _state.value.copy(redirectDestination = RedirectDestination.EmailConfirmation)
                },
                onFailure = {
                    _state.value =
                        _state.value.copy(redirectDestination = RedirectDestination.EmailConfirmation)
                }
            )
        }
    }

    fun verifyPasswordRecovery(code: String) {
        viewModelScope.launch {
            authRepository.exchangeCodeForSession(code).fold(
                onSuccess = {
                    _state.value = _state.value.copy(
                        redirectDestination = RedirectDestination.PasswordRecovery
                    )
                },
                onFailure = {
                    // Enlace vencido/usado: igual abrir la pantalla; al guardar
                    // saldrá el banner de enlace expirado.
                    _state.value = _state.value.copy(
                        redirectDestination = RedirectDestination.PasswordRecovery
                    )
                }
            )
        }
    }
}
