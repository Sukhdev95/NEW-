package com.example.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.prefs.AppLanguage
import com.example.data.prefs.AppPreferences
import com.example.data.repository.AuthRepository
import com.example.data.repository.LoginOutcome
import com.example.data.repository.RegisterOutcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLogin: Boolean = true,
    val fullName: String = "",
    val mobile: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val unverifiedEmail: String? = null,
    val isAuthenticated: Boolean = false,
)

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val prefs: AppPreferences,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun toggleMode() {
        _uiState.update {
            it.copy(
                isLogin = !it.isLogin,
                errorMessage = null,
                infoMessage = null,
                unverifiedEmail = null,
            )
        }
    }

    fun updateFullName(value: String) = _uiState.update { it.copy(fullName = value, errorMessage = null) }
    fun updateMobile(value: String) = _uiState.update {
        val digits = value.filter { ch -> ch.isDigit() }.take(10)
        it.copy(mobile = digits, errorMessage = null)
    }
    fun updateEmail(value: String) = _uiState.update { it.copy(email = value, errorMessage = null) }
    fun updatePassword(value: String) = _uiState.update { it.copy(password = value, errorMessage = null) }
    fun updateConfirmPassword(value: String) = _uiState.update { it.copy(confirmPassword = value, errorMessage = null) }

    fun toggleLanguage(current: AppLanguage) {
        viewModelScope.launch {
            prefs.setLanguage(if (current.isHindi) AppLanguage.ENGLISH else AppLanguage.HINDI)
        }
    }

    fun submit(lang: AppLanguage) {
        val s = _uiState.value
        val email = s.email.trim()
        val emailRegex = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
        val mobileRegex = Regex("^[6-9][0-9]{9}$")

        if (!s.isLogin) {
            if (s.fullName.trim().length < 2) {
                _uiState.update {
                    it.copy(errorMessage = lang.text("कृपया अपना पूरा नाम दर्ज करें।", "Please enter your full name."))
                }
                return
            }
            if (!mobileRegex.matches(s.mobile.trim())) {
                _uiState.update {
                    it.copy(
                        errorMessage = lang.text(
                            "कृपया सही 10 अंकों का भारतीय मोबाइल नंबर दर्ज करें।",
                            "Please enter a valid 10-digit Indian mobile number.",
                        ),
                    )
                }
                return
            }
        }

        if (!emailRegex.matches(email)) {
            _uiState.update {
                it.copy(errorMessage = lang.text("कृपया सही ईमेल पता दर्ज करें।", "Please enter a valid email address."))
            }
            return
        }

        if (s.password.length < 6) {
            _uiState.update {
                it.copy(
                    errorMessage = lang.text(
                        "पासवर्ड कम से कम 6 अक्षरों का होना चाहिए।",
                        "Password must be at least 6 characters.",
                    ),
                )
            }
            return
        }

        if (!s.isLogin && s.password != s.confirmPassword) {
            _uiState.update {
                it.copy(
                    errorMessage = lang.text(
                        "दोनों पासवर्ड मेल नहीं खा रहे हैं।",
                        "Passwords do not match.",
                    ),
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            if (s.isLogin) {
                when (val outcome = authRepository.login(email, s.password, lang)) {
                    is LoginOutcome.Authenticated -> {
                        _uiState.update { it.copy(isLoading = false, isAuthenticated = true) }
                    }
                    is LoginOutcome.NeedsEmailVerification -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                unverifiedEmail = outcome.email,
                                errorMessage = outcome.message,
                            )
                        }
                    }
                    is LoginOutcome.Failure -> {
                        _uiState.update { it.copy(isLoading = false, errorMessage = outcome.message) }
                    }
                }
            } else {
                when (val outcome = authRepository.register(s.fullName, s.mobile, email, s.password, lang)) {
                    is RegisterOutcome.Authenticated -> {
                        _uiState.update { it.copy(isLoading = false, isAuthenticated = true) }
                    }
                    is RegisterOutcome.EmailConfirmationSent -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isLogin = true,
                                unverifiedEmail = outcome.email,
                                infoMessage = outcome.message,
                            )
                        }
                    }
                    is RegisterOutcome.Failure -> {
                        _uiState.update { it.copy(isLoading = false, errorMessage = outcome.message) }
                    }
                }
            }
        }
    }

    fun resendVerification(lang: AppLanguage) {
        val targetEmail = _uiState.value.unverifiedEmail ?: _uiState.value.email.trim()
        if (targetEmail.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val result = authRepository.resendVerification(targetEmail, lang)
            _uiState.update {
                result.fold(
                    onSuccess = { msg -> it.copy(isLoading = false, infoMessage = msg, errorMessage = null) },
                    onFailure = { err -> it.copy(isLoading = false, errorMessage = err.message) },
                )
            }
        }
    }

    fun sendPasswordReset(resetEmail: String, lang: AppLanguage) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.sendPasswordReset(resetEmail, lang)
            _uiState.update {
                result.fold(
                    onSuccess = { msg -> it.copy(isLoading = false, infoMessage = msg) },
                    onFailure = { err -> it.copy(isLoading = false, errorMessage = err.message) },
                )
            }
        }
    }
}
