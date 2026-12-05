package com.notifybridge.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.notifybridge.app.model.ThemeMode
import com.notifybridge.app.ui.lock.PinLockScreen
import com.notifybridge.app.ui.navigation.NotifyBridgeRoot
import com.notifybridge.app.ui.onboarding.OnboardingScreen
import com.notifybridge.app.ui.theme.NotifyBridgeTheme
import com.notifybridge.app.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private lateinit var appContainer: com.notifybridge.app.di.AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        appContainer = (application as NotifyBridgeApp).container

        setContent {
            val mainViewModel: MainViewModel = viewModel(factory = MainViewModel.Factory(appContainer))
            val settings by mainViewModel.settings.collectAsStateWithLifecycle()
            val pinState by mainViewModel.pinState.collectAsStateWithLifecycle()

            NotifyBridgeTheme(themeMode = settings?.themeMode ?: ThemeMode.SYSTEM) {
                Box(modifier = Modifier.fillMaxSize()) {
                    val loadedSettings = settings
                    if (loadedSettings == null) {
                        Surface(
                            color = MaterialTheme.colorScheme.background,
                            modifier = Modifier.fillMaxSize()
                        ) {}
                    } else if (!loadedSettings.onboardingCompleted) {
                        OnboardingScreen(
                            onFinish = mainViewModel::completeOnboarding
                        )
                    } else {
                        NotifyBridgeRoot(container = appContainer)
                    }

                    AnimatedVisibility(
                        visible = pinState.isLocked,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        BackHandler(enabled = true) {
                            moveTaskToBack(true)
                        }
                        PinLockScreen(
                            pinState = pinState,
                            onVerifyPin = mainViewModel::verifyPin
                        )
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            appContainer.pinLockManager.onAppBackgrounded()
        }
    }
}
