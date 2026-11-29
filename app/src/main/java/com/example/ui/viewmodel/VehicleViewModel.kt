package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.VehicleHistoryRepository
import com.example.data.prefs.SessionPreferences
import com.example.model.AppLanguage
import com.example.model.AppScreen
import com.example.model.LookupResultState
import com.example.model.PortalFormState
import com.example.model.VehicleInfoRecord
import com.example.web.DmtInspectionOutcome
import com.example.web.DmtResultParser
import com.example.web.WebViewCookieConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VehicleUiState(
    val isInitializing: Boolean = true,
    val isAuthenticated: Boolean = false,
    val accountEmail: String = "",
    val accountName: String = "",
    val language: AppLanguage = AppLanguage.EN,
    val currentScreen: AppScreen = AppScreen.LoginGate,
    val registrationInput: String = "",
    val chassisInput: String = "",
    val captchaInput: String = "",
    val selectedProvince: String = "",
    val portalFormState: PortalFormState = PortalFormState.Loading,
    val lookupResultState: LookupResultState = LookupResultState.Idle,
    val selectedVehicle: VehicleInfoRecord? = null,
    val recentHistory: List<VehicleInfoRecord> = emptyList(),
    val showLivePortalModal: Boolean = false,
    val portalReloadTrigger: Int = 0,
    val pendingSubmitTrigger: Int = 0,
    val captchaRefreshTrigger: Int = 0,
    val bannerMessage: String? = null
)

class VehicleViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = SessionPreferences(application)
    private val repository = VehicleHistoryRepository(
        AppDatabase.getInstance(application).vehicleHistoryDao()
    )

    private val _uiState = MutableStateFlow(VehicleUiState())
    val uiState: StateFlow<VehicleUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val session = prefs.sessionFlow.first()
            val validSession = if (session.isGoogleWebAuthenticated) {
                val hasGoogleCookies = WebViewCookieConfig.hasActiveGoogleSessionCookies()
                if (!hasGoogleCookies) {
                    prefs.clearSession()
                }
                hasGoogleCookies
            } else {
                false
            }

            _uiState.update {
                it.copy(
                    isInitializing = false,
                    isAuthenticated = validSession,
                    accountEmail = if (validSession) session.accountEmail else "",
                    accountName = if (validSession) session.accountName else "",
                    language = session.language,
                    currentScreen = if (validSession) AppScreen.HomeLookup else AppScreen.LoginGate
                )
            }
        }

        viewModelScope.launch {
            repository.recentLookups.collect { history ->
                _uiState.update { it.copy(recentHistory = history) }
            }
        }
    }

    fun toggleLanguage() {
        val next = if (_uiState.value.language == AppLanguage.EN) AppLanguage.SI else AppLanguage.EN
        _uiState.update { it.copy(language = next) }
        viewModelScope.launch { prefs.setLanguage(next) }
    }

    fun startWebGoogleLogin() {
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.WebGoogleLogin,
                bannerMessage = null
            )
        }
    }

    fun cancelWebGoogleLogin() {
        _uiState.update {
            it.copy(
                currentScreen = if (it.isAuthenticated) AppScreen.HomeLookup else AppScreen.LoginGate
            )
        }
    }

    fun onGoogleWebLoginCompleted(email: String, name: String) {
        WebViewCookieConfig.flushCookies()
        viewModelScope.launch {
            prefs.saveAuthenticatedSession(email, name)
            _uiState.update {
                it.copy(
                    isAuthenticated = true,
                    accountEmail = email,
                    accountName = name,
                    currentScreen = AppScreen.HomeLookup,
                    portalFormState = PortalFormState.Loading,
                    portalReloadTrigger = it.portalReloadTrigger + 1,
                    bannerMessage = null
                )
            }
        }
    }

    fun signOut() {
        WebViewCookieConfig.clearAllWebCookies {
            viewModelScope.launch {
                prefs.clearSession()
                _uiState.update {
                    it.copy(
                        isAuthenticated = false,
                        accountEmail = "",
                        accountName = "",
                        currentScreen = AppScreen.LoginGate,
                        selectedVehicle = null,
                        showLivePortalModal = false,
                        portalFormState = PortalFormState.Loading,
                        lookupResultState = LookupResultState.Idle,
                        captchaInput = "",
                        bannerMessage = null
                    )
                }
            }
        }
    }

    fun updateRegistrationInput(value: String) {
        _uiState.update {
            it.copy(
                registrationInput = value.uppercase(),
                lookupResultState = LookupResultState.Idle
            )
        }
    }

    fun updateChassisInput(value: String) {
        _uiState.update {
            it.copy(
                chassisInput = value.uppercase(),
                lookupResultState = LookupResultState.Idle
            )
        }
    }

    fun updateCaptchaInput(value: String) {
        _uiState.update {
            it.copy(
                captchaInput = value,
                lookupResultState = LookupResultState.Idle
            )
        }
    }

    fun updateSelectedProvince(province: String) {
        _uiState.update { it.copy(selectedProvince = province) }
    }

    fun submitLookup() {
        val state = _uiState.value
        if (!state.isAuthenticated) {
            _uiState.update { it.copy(currentScreen = AppScreen.LoginGate) }
            return
        }
        val reg = state.registrationInput.trim()
        val chassis = state.chassisInput.trim()
        if (reg.isBlank() || chassis.isBlank()) {
            val msg = if (state.language == AppLanguage.SI) {
                "කරුණාකර වාහන අංකය සහ චැසි අංකය ඇතුළත් කරන්න."
            } else {
                "Please enter both Vehicle Registration Number and Chassis Number."
            }
            _uiState.update { it.copy(lookupResultState = LookupResultState.Error(msg)) }
            return
        }

        val formState = state.portalFormState
        if (formState is PortalFormState.RequiresPortalLogin) {
            _uiState.update { it.copy(showLivePortalModal = true) }
            return
        }
        if (formState is PortalFormState.Ready && formState.hasImageCaptcha && state.captchaInput.isBlank()) {
            val msg = if (state.language == AppLanguage.SI) {
                "කරුණාකර ආරක්ෂක කේතය (Captcha) ඇතුළත් කරන්න."
            } else {
                "Please enter the security code shown above."
            }
            _uiState.update { it.copy(lookupResultState = LookupResultState.Error(msg)) }
            return
        }

        _uiState.update {
            it.copy(
                lookupResultState = LookupResultState.Submitting,
                pendingSubmitTrigger = it.pendingSubmitTrigger + 1
            )
        }
    }

    fun onSubmitScriptResult(submitted: Boolean, reason: String) {
        if (!submitted) {
            _uiState.update {
                it.copy(
                    lookupResultState = LookupResultState.Error(
                        reason.ifBlank { "Unable to submit form automatically. Use Interactive DMT Form." }
                    )
                )
            }
        }
    }

    fun reloadPortal() {
        _uiState.update {
            it.copy(
                portalFormState = PortalFormState.Loading,
                portalReloadTrigger = it.portalReloadTrigger + 1,
                lookupResultState = LookupResultState.Idle
            )
        }
    }

    fun refreshCaptcha() {
        _uiState.update {
            it.copy(
                captchaInput = "",
                captchaRefreshTrigger = it.captchaRefreshTrigger + 1
            )
        }
    }

    fun setLivePortalModalVisible(visible: Boolean) {
        _uiState.update { it.copy(showLivePortalModal = visible) }
    }

    fun onDmtPageError(message: String) {
        _uiState.update {
            it.copy(
                portalFormState = PortalFormState.Error(message),
                lookupResultState = LookupResultState.Idle
            )
        }
    }

    fun onDmtPageInspected(rawJson: String) {
        val state = _uiState.value
        if (!state.isAuthenticated) return

        when (
            val outcome = DmtResultParser.parseInspectionJson(
                rawJson = rawJson,
                fallbackRegNo = state.registrationInput.trim(),
                fallbackChassisNo = state.chassisInput.trim()
            )
        ) {
            is DmtInspectionOutcome.ResultsFound -> {
                val record = outcome.record
                viewModelScope.launch {
                    val savedId = repository.saveLookup(record)
                    _uiState.update {
                        it.copy(
                            selectedVehicle = record.copy(id = savedId),
                            lookupResultState = LookupResultState.Idle,
                            showLivePortalModal = false,
                            captchaInput = "",
                            currentScreen = AppScreen.VehicleDetails
                        )
                    }
                }
            }

            is DmtInspectionOutcome.FormReady -> {
                val msg = outcome.formState.statusMessage
                val wasSubmitting = state.lookupResultState is LookupResultState.Submitting
                _uiState.update {
                    it.copy(
                        portalFormState = outcome.formState,
                        lookupResultState = if (wasSubmitting && msg.isNotBlank()) {
                            LookupResultState.Error(msg)
                        } else if (wasSubmitting) {
                            LookupResultState.Idle
                        } else {
                            it.lookupResultState
                        },
                        captchaInput = if (wasSubmitting && msg.isNotBlank()) "" else it.captchaInput
                    )
                }
            }

            is DmtInspectionOutcome.LoginRequired -> {
                _uiState.update {
                    it.copy(
                        portalFormState = PortalFormState.RequiresPortalLogin(outcome.loginUrl),
                        lookupResultState = LookupResultState.Idle
                    )
                }
            }

            is DmtInspectionOutcome.ErrorMessage -> {
                _uiState.update {
                    it.copy(
                        portalFormState = PortalFormState.Error(outcome.message),
                        lookupResultState = LookupResultState.Error(outcome.message)
                    )
                }
            }

            DmtInspectionOutcome.Unknown -> Unit
        }
    }

    fun openHistoryRecord(record: VehicleInfoRecord) {
        if (!_uiState.value.isAuthenticated) return
        _uiState.update {
            it.copy(
                selectedVehicle = record,
                currentScreen = AppScreen.VehicleDetails
            )
        }
    }

    fun deleteHistoryRecord(id: Long) {
        viewModelScope.launch { repository.deleteLookup(id) }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearHistory() }
    }

    fun navigateBackToLookup() {
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.HomeLookup,
                portalReloadTrigger = it.portalReloadTrigger + 1
            )
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }
}
