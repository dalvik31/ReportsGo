package com.epacheco.reports.compose_reformat.ui.deeplink

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import com.epacheco.reports.compose_reformat.ui.MainActivity
import com.epacheco.reports.compose_reformat.ui.deeplink.state.RedirectDestination
import com.epacheco.reports.compose_reformat.ui.theme.ReportsGoTheme
import dagger.hilt.android.AndroidEntryPoint
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.handleDeeplinks
import javax.inject.Inject
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@AndroidEntryPoint
class DeepLinkHandlerActivity : ComponentActivity() {

    @Inject
    lateinit var supabaseClient: SupabaseClient

    private val viewModel: DeepLinkHandlerViewModel by viewModels()

    private var callback: ((String, String) -> Unit)? = null
    private var navigated = false

    @OptIn(ExperimentalTime::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dataString = intent.dataString
        val host = intent.data?.host
        Log.d("DEEPLINK", "data=$dataString host=$host action=${intent.action}")

        // El enlace de recuperación puede llegar como myapp://reset-password
        // (?code= con PKCE o #access_token) o, si el correo es viejo o
        // Supabase no aplicó el redirect, como login-callback. Detectar
        // recuperación por host o por el contenido de la URL, no solo host.
        val looksLikeRecovery = host == "reset-password" ||
                (dataString?.contains("reset-password") == true) ||
                (dataString?.contains("type=recovery") == true)

        supabaseClient.handleDeeplinks(intent = intent,
            onSessionSuccess = { userSession ->
                Log.d("LOGIN", "Log in successfully with user info: ${userSession.user}")
                userSession.user?.apply {
                    callback?.invoke(email ?: "", createdAt.toString())
                }
                // Antes este callback solo navegaba si host == reset-password
                // y no hacía NADA para login-callback: si handleDeeplinks
                // ganaba la carrera del code, el ViewModel fallaba en
                // silencio (onFailure vacío) y la app se quedaba en
                // "Abriendo ReportsGo…" para siempre. Ahora ambas rutas
                // navegan: recuperación -> Nueva contraseña, resto -> Main.
                if (looksLikeRecovery) {
                    navigateToMainApp(openNewPassword = true)
                } else {
                    navigateToMainApp()
                }
            })
        setContent {
            val navController = rememberNavController()
            val emailState = remember { mutableStateOf("") }
            val createdAtState = remember { mutableStateOf("") }
            val state = viewModel.state.collectAsStateWithLifecycle().value
            LaunchedEffect(Unit) {
                handleDeepLink(intent)
            }
            LaunchedEffect(state.redirectDestination) {
                when (state.redirectDestination) {
                    is RedirectDestination.EmailConfirmation -> {
                        // Success
                        navigateToMainApp()
                    }
                    is RedirectDestination.PasswordRecovery -> {
                        navigateToMainApp(openNewPassword = true)
                    }

                    else -> Unit
                }
            }
            LaunchedEffect(Unit) {
                callback = { email, created ->
                    emailState.value = email
                    createdAtState.value = created
                }
            }
            androidx.compose.foundation.layout.Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                androidx.compose.material3.Text("Abriendo ReportsGo…")
            }
        }

        // Respaldo con plazo fijo, fuera de Compose: pase lo que pase con
        // handleDeeplinks / el intercambio del code, a los 2.5 s se navega
        // y la pantalla de carga NO se queda colgada. El guard `navigated`
        // evita doble navegación si otra ruta ya navegó antes.
        lifecycleScope.launch {
            delay(2500)
            if (looksLikeRecovery) {
                navigateToMainApp(openNewPassword = true)
            } else {
                navigateToMainApp()
            }
        }
    }

    private fun navigateToMainApp(openNewPassword: Boolean = false) {
        if (navigated) return
        navigated = true
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra(MainActivity.EXTRA_NEW_PASSWORD, openNewPassword)
        }
        startActivity(intent)
        finish()
    }

    private fun handleDeepLink(intent: Intent) {
        if (intent.action == Intent.ACTION_VIEW) {
            val uri: Uri? = intent.data
            uri?.let {
                val tokenHash = it.getQueryParameter("token_hash")
                val code = it.getQueryParameter("code") ?: ""
                val actionPath = it.pathSegments.lastOrNull()
                if (tokenHash != null) {
                    when (actionPath) {
                        "confirm", null -> {
                            viewModel.verifyEmailConfirmation(tokenHash)
                        }
                    }
                } else if (code.isNotEmpty() && it.host == "reset-password") {
                    viewModel.verifyPasswordRecovery(code)
                } else if (code.isNotEmpty()) {
                    when (actionPath) {
                        "oauth", null -> {
                            viewModel.verifyGoogleAuth(code = code)
                        }
                    }
                } else {
                    println("Invalid deep link parameters")
                }
            }
        }
    }
}
