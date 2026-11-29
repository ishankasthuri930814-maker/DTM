package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppScreen
import com.example.ui.screens.LoginGateScreen
import com.example.ui.screens.VehicleDetailsScreen
import com.example.ui.screens.VehicleLookupScreen
import com.example.ui.screens.WebGoogleLoginScreen
import com.example.ui.theme.LankaAutoTheme
import com.example.ui.viewmodel.VehicleViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LankaAutoTheme {
                val vm: VehicleViewModel = viewModel()
                val state by vm.uiState.collectAsStateWithLifecycle()

                if (state.isInitializing) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    val targetScreen = if (!state.isAuthenticated &&
                        state.currentScreen != AppScreen.WebGoogleLogin
                    ) {
                        AppScreen.LoginGate
                    } else {
                        state.currentScreen
                    }

                    AnimatedContent(
                        targetState = targetScreen,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(220)) togetherWith
                                fadeOut(animationSpec = tween(180))
                        },
                        label = "AppScreenTransition"
                    ) { screen ->
                        when (screen) {
                            AppScreen.LoginGate -> {
                                LoginGateScreen(
                                    language = state.language,
                                    onToggleLanguage = vm::toggleLanguage,
                                    onStartGoogleWebLogin = vm::startWebGoogleLogin
                                )
                            }

                            AppScreen.WebGoogleLogin -> {
                                WebGoogleLoginScreen(
                                    language = state.language,
                                    onLoginVerified = vm::onGoogleWebLoginCompleted,
                                    onCancel = vm::cancelWebGoogleLogin
                                )
                            }

                            AppScreen.HomeLookup -> {
                                VehicleLookupScreen(
                                    state = state,
                                    onToggleLanguage = vm::toggleLanguage,
                                    onSignOut = vm::signOut,
                                    onRegistrationChange = vm::updateRegistrationInput,
                                    onChassisChange = vm::updateChassisInput,
                                    onCaptchaChange = vm::updateCaptchaInput,
                                    onProvinceSelect = vm::updateSelectedProvince,
                                    onSubmitLookup = vm::submitLookup,
                                    onSubmitScriptResult = vm::onSubmitScriptResult,
                                    onReloadPortal = vm::reloadPortal,
                                    onRefreshCaptcha = vm::refreshCaptcha,
                                    onSetLivePortalModal = vm::setLivePortalModalVisible,
                                    onDmtPageInspected = vm::onDmtPageInspected,
                                    onDmtPageError = vm::onDmtPageError,
                                    onOpenRecord = vm::openHistoryRecord,
                                    onDeleteRecord = vm::deleteHistoryRecord,
                                    onClearHistory = vm::clearHistory
                                )
                            }

                            AppScreen.VehicleDetails -> {
                                val record = state.selectedVehicle
                                if (record != null) {
                                    VehicleDetailsScreen(
                                        record = record,
                                        language = state.language,
                                        onBack = vm::navigateBackToLookup
                                    )
                                } else {
                                    androidx.compose.runtime.LaunchedEffect(Unit) {
                                        vm.navigateBackToLookup()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
