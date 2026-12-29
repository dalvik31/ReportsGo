package com.epacheco.reports.compose_reformat.repository.auth.supabase

import com.epacheco.reports.compose_reformat.domain.user.supabase.CurrentUserUseCase
import com.epacheco.reports.compose_reformat.domain.user.supabase.SignOutUseCase
import com.epacheco.reports.compose_reformat.domain.user.supabase.SignInUseCase
import com.epacheco.reports.compose_reformat.domain.user.supabase.SignInWithGoogleUseCase
import com.epacheco.reports.compose_reformat.domain.user.supabase.SignUpUseCase
import com.epacheco.reports.compose_reformat.model.auth.AuthState
import com.epacheco.reports.compose_reformat.utils.extensions.toDomain
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.IDToken
import javax.inject.Inject
import kotlin.time.ExperimentalTime


class AuthenticationRepositoryImpl @Inject constructor(
    private val auth: Auth
) : AuthenticationRepository {
    private val _authState: MutableStateFlow<AuthState> = MutableStateFlow(AuthState.Initializing)
    override val authState: StateFlow<AuthState> = _authState


    override suspend fun currentUser(): CurrentUserUseCase.Output {
        return try {
            // Al arrancar, Auth restaura la sesión guardada de forma
            // asíncrona: currentUserOrNull() puede dar null aunque sí haya
            // sesión si se pregunta antes de que termine de inicializar.
            // awaitInitialization() espera a que el estado deje de ser
            // Initializing. Si la sesión expiró y el refresh falló por red
            // o servidor (RefreshFailure), la sesión NO se borra y Auth
            // reintenta solo: se espera un tiempo acotado a que resuelva a
            // Authenticated/NotAuthenticated antes de decidir, para no
            // mandar a Login por un fallo transitorio.
            val status = withTimeoutOrNull(SESSION_WAIT_MS) {
                auth.awaitInitialization()
                auth.sessionStatus.first { sessionStatus ->
                    sessionStatus !is SessionStatus.Initializing &&
                            sessionStatus !is SessionStatus.RefreshFailure
                }
            }

            val currentUser = when (status) {
                is SessionStatus.Authenticated ->
                    status.session.user ?: auth.currentUserOrNull()
                // Timeout: si la sesión terminó de restaurarse justo al
                // vencer el tope, currentUserOrNull ya la trae.
                null -> auth.currentUserOrNull()
                else -> null
            }

            if (currentUser != null) {
                CurrentUserUseCase.Output.Success(currentUser.toDomain())
            } else {
                CurrentUserUseCase.Output.Failure(Exception())
            }

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            CurrentUserUseCase.Output.Failure(e)
        }
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    init {
        scope.launch {
            auth.sessionStatus.collect { status ->
                logSessionStatus(status)
            }
        }
    }

    override suspend fun signIn(email: String, password: String): SignInUseCase.Output {
        return try {
            auth.signInWith(Email) {
                this.email = email
                this.password = password
            }
            val currentUser = auth.currentUserOrNull()

            if (currentUser != null) {
                return SignInUseCase.Output.Success(currentUser.toDomain())
            } else {
                SignInUseCase.Output.Failure(Exception())
            }

        } catch (e: Exception) {
            SignInUseCase.Output.Failure(e)
        }
    }

    override suspend fun signUp(email: String, password: String): SignUpUseCase.Output {
        return try {
            auth.signUpWith(Email) {
                this.email = email
                this.password = password
            }
            val currentUser = auth.currentUserOrNull()

            if (currentUser != null) {
                return SignUpUseCase.Output.Success(currentUser.toDomain())
            } else {
                // La cuenta se creó y se envió el correo, pero Supabase no abre
                // sesión hasta confirmar el correo. No es un error.
                SignUpUseCase.Output.ConfirmationRequired
            }
        } catch (e: Exception) {
            SignUpUseCase.Output.Failure(e)
        }
    }

    override suspend fun resendConfirmationEmail(email: String): Result<Unit> =
        runCatching {
            auth.resendEmail(OtpType.Email.SIGNUP, email)
        }

    override suspend fun signInWithGoogle(idToken: String): SignInWithGoogleUseCase.Output {
        return try {
            // Inicio nativo: el token ya viene de Credential Manager, sin navegador.
            auth.signInWith(IDToken) {
                this.idToken = idToken
                provider = Google
            }
            val currentUser = auth.currentUserOrNull()

            if (currentUser != null) {
                SignInWithGoogleUseCase.Output.Success
            } else {
                SignInWithGoogleUseCase.Output.Failure(Exception("No se pudo iniciar sesión con Google"))
            }
        } catch (e: Exception) {
            SignInWithGoogleUseCase.Output.Failure(e)
        }
    }

    override suspend fun resetPasswordForEmail(email: String): Result<Unit> =
        runCatching {
            auth.resetPasswordForEmail(
                email = email,
                redirectUrl = "myapp://reset-password"
            )
        }

    override suspend fun exchangeCodeForSession(code: String): Result<Unit> =
        runCatching {
            auth.exchangeCodeForSession(code = code, saveSession = true)
            return Result.success(Unit)
        }.onFailure {
            return Result.failure(it)
        }

    override suspend fun verifyEmail(tokenHash: String): Result<Unit> = runCatching {
        auth.verifyEmailOtp(
            type = OtpType.Email.EMAIL,
            tokenHash = tokenHash
        )
        return Result.success(Unit)
    }.onFailure { e ->
        return Result.failure(e)
    }

    override suspend fun signOut(): SignOutUseCase.Output {
        return try {
            auth.signOut()
            SignOutUseCase.Output.Success
        } catch (e: Exception) {
            SignOutUseCase.Output.Failure(e)
        }

    }

    @OptIn(ExperimentalTime::class)
    private fun logSessionStatus(sessionStatus: SessionStatus) {
        when (sessionStatus) {
            is SessionStatus.Authenticated -> {
                _authState.value = AuthState.Authenticated
            }


            SessionStatus.Initializing -> {
                _authState.value = AuthState.Initializing

            }

            is SessionStatus.RefreshFailure -> {

            }

            is SessionStatus.NotAuthenticated -> {
                _authState.value = AuthState.Unauthenticated
            }

        }
    }

    override suspend fun updatePassword(newPassword: String): Result<Unit> =
        runCatching {
            auth.updateUser {
                password = newPassword
            }
        }

    private companion object {
        // Tope de espera a la restauración/refresh de sesión al arrancar.
        // Normalmente resuelve en milisegundos y la animación manda
        // (~2 s); solo si la red tarda, el texto del splash se queda
        // esperando hasta este tope antes de decidir Login.
        const val SESSION_WAIT_MS = 8_000L
    }
}
