package com.epacheco.reports.compose_reformat.ui.splash

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.epacheco.reports.compose_reformat.ui.theme.ReportsGoTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    splashViewMode: SplashViewModel = hiltViewModel<SplashViewModel>(),
    onNavigateToHome: () -> Unit,
    onNavigateToLogin: () -> Unit,
) {
    val uiState by splashViewMode.uiState.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()

    var exiting by remember { mutableStateOf(false) }
    val exitScale by animateFloatAsState(
        targetValue = if (exiting) 3f else 1f,
        animationSpec = tween(durationMillis = 450),
        label = "splashExitScale"
    )
    val exitAlpha by animateFloatAsState(
        targetValue = if (exiting) 0f else 1f,
        animationSpec = tween(durationMillis = 450),
        label = "splashExitAlpha"
    )

    //agreamos cambio en splash screen
    LaunchedEffect(Unit) {
        splashViewMode.effectFlow.collectLatest { effect ->
            exiting = true
            delay(450)
            when (effect) {
                is SplashUiEffect.NavigateToLogin -> onNavigateToLogin()
                is SplashUiEffect.NavigateToHome -> onNavigateToHome()
            }
        }
    }

    LaunchedEffect(Unit) {
        coroutineScope.launch {
            delay(3000)
            splashViewMode.handleIntent(SplashUiIntent.CheckUserStatus)
        }
    }

    if (uiState.isLoading || exiting) {
        Box(
            Modifier.graphicsLayer {
                scaleX = exitScale
                scaleY = exitScale
                alpha = exitAlpha
            }
        ) {
            SplashView()
        }
    }

}

@Preview
@Composable
fun RegisterScreenPreview() {
    ReportsGoTheme {
        SplashView()
    }
}