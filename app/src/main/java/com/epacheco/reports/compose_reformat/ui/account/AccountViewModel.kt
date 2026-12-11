package com.epacheco.reports.compose_reformat.ui.account

import androidx.credentials.GetCredentialResponse
import androidx.lifecycle.viewModelScope
import com.epacheco.reports.compose_reformat.domain.user.supabase.SignInUseCase
import com.epacheco.reports.compose_reformat.domain.user.supabase.SignInWithGoogleUseCase
import com.epacheco.reports.compose_reformat.domain.user.supabase.SignUpUseCase
import com.epacheco.reports.compose_reformat.repository.auth.supabase.AuthenticationRepository
import com.epacheco.reports.compose_reformat.ui.base.BaseViewModel
import com.epacheco.reports.compose_reformat.utils.Validations
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AccountViewModel @Inject constructor(
    private val signUpUseCase: SignUpUseCase,
    private val signInUseCase: SignInUseCase,
    private val signInWithGoogleUseCase: SignInWithGoogleUseCase,
    private val authenticationRepository: AuthenticationRepository

) : BaseViewModel() {
    private val _uiState = MutableStateFlow(AccountUiState())
    val uiState: StateFlow<AccountUiState> = _uiState

    private val _effectFlow = MutableSharedFlow<AccountUiEffect>()
    val effectFlow: SharedFlow<AccountUiEffect> = _effectFlow

    private val _enabledLoginButton = MutableStateFlow(false)
    val enabledLoginButton: StateFlow<Boolean> = _enabledLoginButton

    fun handleIntent(intent: AccountUiIntent) {
        when (intent) {
            AccountUiIntent.SignUp -> onSignUp()
            AccountUiIntent.ChangePassword -> navigateToPassword()
            AccountUiIntent.SignIn -> onSignIn()
            AccountUiIntent.HideMsgError -> setErrorMsg()
            AccountUiIntent.HideMsgInfo -> setInfoMsg(null)
            AccountUiIntent.ResendConfirmation -> onResendConfirmation()
            is AccountUiIntent.GoogleSignIn -> onGoogleSignIn(intent.getCredentialResponse)
        }
    }

    fun onValueLoginChanged(email: String, password: String) {
        _uiState.value = _uiState.value.copy(
            email = email,
            password = password,
            errorMessage = null,
            infoMessage = null,
            showResendAction = false
        )
        _enabledLoginButton.value =
            Validations.validateEmailAndPassword(email = email, password = password)
    }

    private fun onSignIn() {
        viewModelScope.launch {
            loading(true)
            val result = signInUseCase.execute(
                SignInUseCase.Input(
                    email = _uiState.value.email,
                    password = _uiState.value.password
                )
            )
            when (result) {
                is SignInUseCase.Output.Success -> {
                    navigateToHome()
                }

                is SignInUseCase.Output.Failure -> {
                    val message = friendlyAuthMessage(result.exception)
                    _uiState.update {
                        it.copy(
                            errorMessage = message,
                            infoMessage = null,
                            showResendAction = result.exception.message
                                ?.contains("Email not confirmed", ignoreCase = true) == true
                        )
                    }
                }
            }
            loading(false)
        }
    }

    fun onSignUp() {
        viewModelScope.launch {
            loading(true)
            val result = signUpUseCase.execute(
                SignUpUseCase.Input(
                    email = _uiState.value.email,
                    password = _uiState.value.password
                )
            )
            when (result) {
                is SignUpUseCase.Output.Success -> {
                    navigateToHome()
                }

                is SignUpUseCase.Output.ConfirmationRequired -> {
                    setInfoMsg("Cuenta creada. Te enviamos un correo de confirmación a ${_uiState.value.email}. Ábrelo para activar tu cuenta y entrar.")
                }

                is SignUpUseCase.Output.Failure -> {
                    setErrorMsg(friendlyAuthMessage(result.exception))
                }
            }
            loading(false)
        }
    }

    fun onResendConfirmation() {
        viewModelScope.launch {
            loading(true)
            val email = _uiState.value.email
            authenticationRepository.resendConfirmationEmail(email).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            errorMessage = null,
                            showResendAction = false,
                            infoMessage = "Listo, reenviamos el correo a $email. Revisa tu bandeja (y el spam)."
                        )
                    }
                },
                onFailure = { e ->
                    setErrorMsg(friendlyAuthMessage(e as? Exception))
                }
            )
            loading(false)
        }
    }

    private fun setInfoMsg(message: String?) {
        _uiState.update {
            it.copy(
                infoMessage = message,
                errorMessage = if (message != null) null else it.errorMessage,
                showResendAction = if (message != null) false else it.showResendAction
            )
        }
    }

    private fun friendlyAuthMessage(exception: Exception?): String {
        val raw = listOfNotNull(exception?.message, exception?.cause?.message)
            .joinToString(" ")
        val lower = raw.lowercase()
        return when {
            "unable to resolve host" in lower ||
                    "failed to connect" in lower ||
                    "timeout" in lower ||
                    "timed out" in lower ||
                    "network" in lower ||
                    "no address associated" in lower ->
                "Sin conexión. Revisa tu internet e inténtalo de nuevo."
            "rate limit" in lower ||
                    "too many requests" in lower ||
                    "429" in lower ->
                "Demasiados intentos. Espera unos minutos e inténtalo de nuevo."
            "email not confirmed" in lower ->
                "Tu correo aún no está confirmado. Revisa tu bandeja (y el spam) o reenvía el correo."
            "invalid login credentials" in lower ->
                "Correo o contraseña incorrectos."
            "user already registered" in lower ->
                "Ese correo ya tiene cuenta. Inicia sesión con tu contraseña."
            "password should be at least 6" in lower ->
                "La contraseña debe tener al menos 6 caracteres."
            "invalid email" in lower ->
                "Ese correo no es válido. Revísalo e inténtalo de nuevo."
            raw.isBlank() -> "No se pudo completar. Inténtalo de nuevo."
            else -> raw
        }
    }


    fun onGoogleSignIn(response: GetCredentialResponse) {
        viewModelScope.launch {
            loading(true)
            val idToken = try {
                if (response.credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    setErrorMsg("No se pudo obtener la cuenta de Google")
                    loading(false)
                    return@launch
                }
                GoogleIdTokenCredential.createFrom(response.credential.data).idToken
            } catch (e: Exception) {
                setErrorMsg("No se pudo obtener la cuenta de Google")
                loading(false)
                return@launch
            }

            when (val result = signInWithGoogleUseCase.execute(SignInWithGoogleUseCase.Input(idToken))) {
                is SignInWithGoogleUseCase.Output.Success -> {
                    navigateToHome()
                }

                is SignInWithGoogleUseCase.Output.Failure -> {
                    setErrorMsg(friendlyAuthMessage(result.exception))
                }
            }
            loading(false)
        }
    }


    private fun navigateToPassword() {
        viewModelScope.launch {
            _effectFlow.emit(AccountUiEffect.NavigateToPassword)
        }
    }

    private fun navigateToHome() {
        viewModelScope.launch {
            _effectFlow.emit(AccountUiEffect.NavigateToHome)
        }
    }


    override fun setErrorMsg(msgError: String?) {
        _uiState.update {
            it.copy(
                errorMessage = msgError,
                infoMessage = if (msgError != null) null else it.infoMessage,
                showResendAction = if (msgError == null) false else it.showResendAction
            )
        }
    }

    override fun loading(showLoading: Boolean) {
        _uiState.value = _uiState.value.copy(isLoading = showLoading)
    }
}