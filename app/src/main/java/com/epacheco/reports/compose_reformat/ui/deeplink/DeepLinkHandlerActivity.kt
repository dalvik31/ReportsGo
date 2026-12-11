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
import androidx.navigation.compose.rememberNavController
import com.epacheco.reports.compose_reformat.ui.MainActivity
import com.epacheco.reports.compose_reformat.ui.deeplink.state.RedirectDestination
import com.epacheco.reports.compose_reformat.ui.theme.ReportsGoTheme
import dagger.hilt.android.AndroidEntryPoint
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.handleDeeplinks
import javax.inject.Inject
import kotlin.time.ExperimentalTime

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
        // NO saltar handleDeeplinks: el enlace de recuperación de Supabase
        // llega con #access_token (no con ?code), y solo handleDeeplinks
        // crea la sesión de recuperación a partir de ese fragmento.
        supabaseClient.handleDeeplinks(intent = intent,
            onSessionSuccess = { userSession ->
                Log.d("LOGIN", "Log in successfully with user info: ${userSession.user}")
                userSession.user?.apply {
                    callback?.invoke(email ?: "", createdAt.toString())
                }
                // La sesión ya está creada: si venía de recuperación,
                // ir a la pantalla de contraseña nueva, no al Home.
                if (intent.data?.host == "reset-password") {
                    navigateToMainApp(openNewPassword = true)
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
            // Respaldo: si la sesión no se crea en ~2s (el callback de
            // handleDeeplinks no llegó), igual abrir la pantalla de
            // contraseña nueva; al guardar saldrá el error si no hay sesión.
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(2000)
                if (intent.data?.host == "reset-password") {
                    navigateToMainApp(openNewPassword = true)
                }
            }
            androidx.compose.foundation.layout.Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                androidx.compose.material3.Text("Abriendo ReportsGo…")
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
                    // Solo si handleDeeplinks no creó ya la sesión (flujo PKCE).
                    // Si el enlace traía #access_token, la sesión ya se creó
                    // arriba y onSessionSuccess ya navegó a Nueva contraseña.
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
