package com.epacheco.reports.compose_reformat.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import com.epacheco.reports.compose_reformat.ui.theme.ReportsGoTheme
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield

// Tiempos de la animación combinada (puntos/gráfica + texto que sube).
private const val INTRO_DURATION_MS = 1500   // puntos/línea y nombre solapados
private const val EXIT_DURATION_MS = 500     // el texto sube a su sitio de Login

@Composable
fun SplashScreen(
    splashViewMode: SplashViewModel = hiltViewModel<SplashViewModel>(),
    onNavigateToHome: () -> Unit,
    onNavigateToLogin: () -> Unit,
) {
    val introProgress = remember { Animatable(0f) }
    val exitProgress = remember { Animatable(0f) }
    var introDone by remember { mutableStateOf(false) }
    var pendingEffect by remember { mutableStateOf<SplashUiEffect?>(null) }

    // La verificación de sesión corre en paralelo con la animación,
    // ya no se espera un delay fijo de 3s antes de preguntar.
    // OJO: primero se suscribe el colector y se cede con yield(),
    // porque effectFlow es un SharedFlow sin replay: si el efecto se
    // emitiera antes de suscribirse, se perdería y el splash se colgaría.
    LaunchedEffect(Unit) {
        launch {
            splashViewMode.effectFlow.collectLatest { effect ->
                pendingEffect = effect
            }
        }
        yield()
        splashViewMode.handleIntent(SplashUiIntent.CheckUserStatus)
    }

    // Entrada: puntos que se unen + aparece el nombre.
    LaunchedEffect(Unit) {
        introProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = INTRO_DURATION_MS,
                easing = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)
            )
        )
        introDone = true
    }

    // Salida: solo cuando la entrada terminó Y ya se sabe a dónde ir.
    // Si la verificación tarda más que la animación, el texto se queda
    // en pantalla (sin cortarse) hasta que llegue el efecto.
    LaunchedEffect(introDone, pendingEffect) {
        val effect = pendingEffect
        if (introDone && effect != null) {
            exitProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = EXIT_DURATION_MS, easing = FastOutSlowInEasing)
            )
            when (effect) {
                is SplashUiEffect.NavigateToLogin -> onNavigateToLogin()
                is SplashUiEffect.NavigateToHome -> onNavigateToHome()
            }
        }
    }

    SplashView(
        introProgress = introProgress.value,
        exitProgress = exitProgress.value,
        // Si va a Login, el texto termina donde vive el título de Login
        // y no se desvanece: al navegar parece el mismo texto que se queda.
        // Si va a Home, el texto sube y se desvanece como antes.
        stayAsLoginTitle = pendingEffect is SplashUiEffect.NavigateToLogin
    )
}

@Preview
@Composable
fun RegisterScreenPreview() {
    ReportsGoTheme {
        SplashView()
    }
}
