package com.epacheco.reports.compose_reformat.ui.new_password

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.epacheco.reports.compose_reformat.general_components.ButtonItem
import com.epacheco.reports.compose_reformat.general_components.Loader
import com.epacheco.reports.compose_reformat.general_components.PasswordTextField

@Composable
fun NewPasswordScreen(
    viewModel: NewPasswordViewModel = hiltViewModel(),
    onNavigateToLogin: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp)
    ) {
        Text(
            text = "Nueva contraseña",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.padding(top = 8.dp))
        Text(
            text = "Escribe tu nueva contraseña para tu cuenta de ReportsGo.",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(Modifier.padding(top = 24.dp))
        PasswordTextField(
            password = uiState.password,
            passwordHint = "Nueva contraseña"
        ) { viewModel.onPasswordChanged(it) }

        Spacer(Modifier.padding(top = 8.dp))
        PasswordTextField(
            password = uiState.confirmPassword,
            passwordHint = "Confirmar contraseña"
        ) { viewModel.onConfirmChanged(it) }

        if (uiState.confirmPassword.isNotEmpty() && !uiState.passwordsMatch) {
            Spacer(Modifier.padding(top = 16.dp))
            SoftBanner("Las contraseñas no coinciden.", isError = true)
        }
        uiState.errorMessage?.let { msg ->
            Spacer(Modifier.padding(top = 16.dp))
            SoftBanner(msg, isError = true)
        }
        if (uiState.success) {
            Spacer(Modifier.padding(top = 16.dp))
            SoftBanner(
                "Contraseña actualizada. Inicia sesión con tu nueva contraseña.",
                isError = false
            )
        }

        Spacer(Modifier.padding(top = 24.dp))
        if (uiState.success) {
            ButtonItem(
                textButton = "IR A INICIAR SESIÓN",
                colorBackground = MaterialTheme.colorScheme.primary,
                enabledButton = true
            ) { onNavigateToLogin() }
        } else {
            ButtonItem(
                textButton = "GUARDAR CONTRASEÑA",
                colorBackground = MaterialTheme.colorScheme.primary,
                enabledButton = uiState.canSave
            ) { viewModel.save() }
        }
    }

    if (uiState.isLoading) Loader(false)
}

/** Banner suave como el del login (iOS): fondo tintado, icono circular. */
@Composable
private fun SoftBanner(message: String, isError: Boolean) {
    val accent = if (isError) Color(0xFFFF3B30) else Color(0xFF34C759)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.10f))
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(accent),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isError) "!" else "✓",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = message,
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 14.sp,
            textAlign = TextAlign.Start,
            modifier = Modifier.weight(1f)
        )
    }
}
