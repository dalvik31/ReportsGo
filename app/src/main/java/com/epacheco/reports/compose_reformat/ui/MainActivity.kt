package com.epacheco.reports.compose_reformat.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.epacheco.reports.compose_reformat.ui.navigation.ReportsNavHost
import com.epacheco.reports.compose_reformat.ui.splash.SplashView
import com.epacheco.reports.compose_reformat.ui.theme.ReportsGoTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        intent?.extras?.classLoader = classLoader
        savedInstanceState?.classLoader = classLoader
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        splashScreen.setKeepOnScreenCondition { false }
        actionBar?.hide()
        setContent {
            ReportsGoTheme {
                Scaffold { paddingValues ->
                    ReportsNavHost(
                        modifier = Modifier.padding(paddingValues = paddingValues),
                    )
                }
            }
        }
    }

}


@Preview
@Composable
fun ShowRegisterScreenPreview() {
    ReportsGoTheme {
        SplashView()
    }
}

