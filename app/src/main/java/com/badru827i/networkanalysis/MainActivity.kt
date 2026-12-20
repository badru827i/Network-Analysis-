package com.badru827i.networkanalysis

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.badru827i.networkanalysis.ui.navigation.NetworkAnalysisRoot
import com.badru827i.networkanalysis.ui.state.NetworkViewModel
import com.badru827i.networkanalysis.ui.theme.NetworkAnalysisTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: NetworkViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            NetworkAnalysisTheme(themeMode = settings.themeMode) {
                NetworkAnalysisRoot(viewModel = viewModel)
            }
        }
    }
}
