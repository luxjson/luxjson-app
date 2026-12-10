package com.luxjson

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.luxjson.data.AppRepository
import com.luxjson.data.NativeDebugLog
import com.luxjson.data.SettingsRepository
import com.luxjson.ui.LuxjsonApp
import com.luxjson.ui.theme.LuxTheme
import com.luxjson.viewmodel.AppViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Native splash is released by Android as soon as the Activity is ready.
        // There is no network or font-loading condition capable of freezing it.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NativeDebugLog.record("INFO", "startup", "Native Android activity created.")
        val repository = AppRepository(applicationContext)
        val settingsRepository = SettingsRepository(applicationContext)
        setContent {
            val vm: AppViewModel = viewModel(
                factory = AppViewModel.Factory(repository, settingsRepository)
            )
            val settings = vm.settings.collectAsStateWithLifecycle().value
            val state = vm.state.collectAsStateWithLifecycle().value
            LuxTheme(settings = settings) {
                LuxjsonApp(viewModel = vm, settings = settings, uiState = state)
            }
        }
    }
}
