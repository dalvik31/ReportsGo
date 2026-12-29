package com.epacheco.reports.compose_reformat.ui.splash

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.epacheco.reports.R
import com.epacheco.reports.compose_reformat.ui.theme.ReportsGoTheme

/**
 * Splash con el Lottie original (círculo/brochazo) + continuidad a Login:
 * 1) El Lottie splash_animation_white gira en el centro, como antes.
 * 2) Solapado, aparece el nombre en el centro.
 * 3) Al salir, el Lottie se desvanece y se encoge un poco mientras el
 *    texto sube hasta arriba del todo, donde vive el título de
 *    AccountView (mismo displayLarge, centrado, sin padding superior
 *    dentro del Scaffold), y NO se desvanece: al navegar parece el
 *    mismo texto que se queda en la pantalla de Login.
 *    Hacia Home, el texto sube y se desvanece.
 *
 * @param introProgress 0f..1f de la animación de entrada (Lottie + texto).
 * @param exitProgress 0f..1f de la animación de salida.
 * @param stayAsLoginTitle true si el destino es Login.
 */
@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun SplashView(
    modifier: Modifier = Modifier,
    introProgress: Float = 1f,
    exitProgress: Float = 0f,
    stayAsLoginTitle: Boolean = false,
) {
    val preLoaderLottieComposition by rememberLottieComposition(
        LottieCompositionSpec.RawRes(
            R.raw.splash_animation_white
        )
    )

    // El Lottie dura ~2.2 s por vuelta; a velocidad 1.45 una vuelta
    // cabe en la entrada de 1.5 s sin verse acelerado feo. Sigue en
    // loop por si la verificación de sesión tarda más que la entrada.
    val preLoaderProgress by animateLottieCompositionAsState(
        preLoaderLottieComposition,
        iterations = LottieConstants.IterateForever,
        isPlaying = true,
        speed = 1.45f
    )

    // Fondo según el tema del teléfono: WhiteBackground (#EEEEEE) en
    // claro y BlackBackground (#1C1C1E) en oscuro, los mismos tonos de
    // @color/splash_background, así no hay flash con el splash del sistema.
    // El texto usa colorScheme.primary (negro en claro, blanco en
    // oscuro) y el Lottie es rojo/naranja, se ve bien en ambos.
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        // --- Fase 1: el Lottie original en el centro ---
        // Entra con un fade corto y en la salida se desvanece
        // encogiéndose un poco, mientras el texto sube.
        val lottieAlpha = (introProgress / 0.15f).coerceIn(0f, 1f) *
                (1f - exitProgress)
        val lottieScale = 1f - 0.1f * exitProgress

        if (lottieAlpha > 0f) {
            LottieAnimation(
                composition = preLoaderLottieComposition,
                progress = preLoaderProgress,
                modifier = Modifier.graphicsLayer {
                    alpha = lottieAlpha
                    scaleX = lottieScale
                    scaleY = lottieScale
                }
            )
        }

        // --- Fase 2 y 3: el nombre, del centro a su sitio de Login ---
        // Aparece entre el 45% y el 75% de la entrada (solapado con el
        // Lottie), en el centro de la pantalla. En la salida sube hasta
        // y = 0 alineado arriba: exactamente donde AccountView pone su
        // título (displayLarge, centrado, primer elemento de la columna
        // dentro del mismo Scaffold). Mismo texto, estilo y color, así
        // que al navegar se ve como el mismo título que se queda.
        val textProgress = ((introProgress - 0.45f) / 0.30f).coerceIn(0f, 1f)
        // Suaviza el movimiento del texto (ease-out).
        val textEased = 1f - (1f - textProgress) * (1f - textProgress)

        if (textProgress > 0f) {
            val centerY = maxHeight / 2 - 32.dp
            val introY = centerY + 24.dp * (1f - textEased)
            val exitY = if (stayAsLoginTitle) {
                // Termina en el sitio del título de Login, sin desvanecerse.
                introY * (1f - exitProgress)
            } else {
                // Hacia Home: sube desde el centro y se desvanece.
                introY - 140.dp * exitProgress
            }
            Text(
                color = MaterialTheme.colorScheme.primary,
                text = stringResource(R.string.splash_reports),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.displayLarge,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = exitY)
                    .graphicsLayer {
                        alpha = if (stayAsLoginTitle) {
                            textEased
                        } else {
                            textEased * (1f - exitProgress)
                        }
                    }
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = false)
@Composable
fun SplashViewPreview() {
    ReportsGoTheme {
        SplashView()
    }
}
