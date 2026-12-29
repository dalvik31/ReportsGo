package com.epacheco.reports.compose_reformat.ui.account

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.epacheco.reports.R
import com.epacheco.reports.compose_reformat.general_components.ButtonItem
import com.epacheco.reports.compose_reformat.general_components.InputTextField
import com.epacheco.reports.compose_reformat.general_components.PasswordTextField
import com.epacheco.reports.compose_reformat.general_components.TextButtonItem
import com.epacheco.reports.compose_reformat.general_components.TextDivider
import com.epacheco.reports.compose_reformat.ui.theme.ReportsGoTheme


@Composable
fun AccountView(
    email: String? = null,
    password: String? = null,
    enabledButtonContinue: Boolean? = null,
    onEmailChanged: ((String, String) -> Unit)? = null,
    onPasswordChanged: ((String, String) -> Unit)? = null,
    onLoginClicked: (() -> Unit)? = null,
    onLoginGoogleClicked: (() -> Unit)? = null,
    onPasswordClicked: (() -> Unit)? = null,
    onRegisterClicked: (() -> Unit)? = null,
    errorMessage: String? = null,
    infoMessage: String? = null,
    showResendAction: Boolean = false,
    onResendClick: (() -> Unit)? = null

) {


    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .fillMaxWidth()
            .padding(horizontal = 24.dp),

        ) {
        Text(
            color = MaterialTheme.colorScheme.primary,
            text = stringResource(R.string.splash_reports),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.CenterHorizontally),
            style = MaterialTheme.typography.displayLarge,
        )
        Spacer(Modifier.padding(top = 24.dp))
        InputTextField(
            textHint = stringResource(R.string.register_screen_hint_email),
            textValue = email ?: "",
            onTextChange = { onEmailChanged?.invoke(it, password ?: "") },
            keyboardType = KeyboardType.Email,
        )
        Spacer(Modifier.padding(top = 24.dp))

        PasswordTextField(
            password = password ?: "",
            passwordHint = stringResource(R.string.register_screen_hint_password)
        ) {
            onPasswordChanged?.invoke(email ?: "", it)

        }
        Spacer(Modifier.padding(top = 8.dp))

        Text(
            text = stringResource(id = R.string.register_screen_lbl_forgot_password),
            modifier = Modifier
                .align(Alignment.End)
                .clickable {
                    onPasswordClicked?.invoke()
                },
            textAlign = TextAlign.Right,
            color = MaterialTheme.colorScheme.primary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        if (errorMessage != null || infoMessage != null) {
            Spacer(Modifier.padding(top = 16.dp))
            if (errorMessage != null) {
                AuthBanner(
                    message = errorMessage,
                    isError = true,
                    showResendAction = showResendAction,
                    onResendClick = onResendClick
                )
            } else if (infoMessage != null) {
                AuthBanner(
                    message = infoMessage,
                    isError = false,
                    showResendAction = showResendAction ||
                            infoMessage.contains("confirmación", ignoreCase = true),
                    onResendClick = onResendClick
                )
            }
        }

        Spacer(Modifier.padding(top = 24.dp))
        ButtonItem(
            textButton = stringResource(id = R.string.register_screen_btn_login).uppercase(),
            colorBackground = MaterialTheme.colorScheme.primary,
            enabledButton = enabledButtonContinue ?: false
        ) {
            onLoginClicked?.invoke()

        }

        TextButtonItem(
            textButton = stringResource(id = R.string.register_screen_btn_sign_up).uppercase(),
            enabledButton = enabledButtonContinue ?: false
        ) {
            onRegisterClicked?.invoke()

        }

        Spacer(Modifier.padding(top = 24.dp))
        TextDivider(text = stringResource(id = R.string.register_screen_lbl_or))
        Spacer(Modifier.padding(top = 24.dp))
        Spacer(Modifier.padding(top = 8.dp))
        ButtonItem(
            textButton = stringResource(id = R.string.register_screen_btn_continue_google),
            iconBtn = R.drawable.ic_vector_google_logo,
            modifier = Modifier
        ) {
            onLoginGoogleClicked?.invoke()
        }
        Spacer(Modifier.padding(top = 48.dp))
    }

}


/** Banner suave como iOS: fondo tintado, icono circular y texto a la izquierda. */
@Composable
private fun AuthBanner(
    message: String,
    isError: Boolean,
    showResendAction: Boolean,
    onResendClick: (() -> Unit)?
) {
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
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 14.sp,
                textAlign = TextAlign.Start
            )
            if (showResendAction) {
                Spacer(Modifier.padding(top = 4.dp))
                Text(
                    text = "Reenviar correo",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable { onResendClick?.invoke() }
                )
            }
        }
    }
}

@Preview(showSystemUi = false, showBackground = true)
@Composable
fun ShowRegisterScreenPreview() {
    ReportsGoTheme(darkTheme = false) {
        AccountView()
    }
}

@Preview(showSystemUi = false, showBackground = false)
@Composable
fun ShowRegisterScreenDarkPreview() {
    ReportsGoTheme(darkTheme = true) {
        AccountView()
    }
}