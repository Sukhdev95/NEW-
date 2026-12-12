package com.example.data.repository

import com.example.data.model.AuthSession
import com.example.data.prefs.AppLanguage
import com.example.data.prefs.AppPreferences
import com.example.data.remote.SupabaseClient
import com.example.data.remote.SupabaseException

sealed interface LoginOutcome {
    data class Authenticated(val session: AuthSession) : LoginOutcome
    data class NeedsEmailVerification(val email: String, val message: String) : LoginOutcome
    data class Failure(val message: String) : LoginOutcome
}

sealed interface RegisterOutcome {
    data class Authenticated(val session: AuthSession) : RegisterOutcome
    data class EmailConfirmationSent(val email: String, val message: String) : RegisterOutcome
    data class Failure(val message: String) : RegisterOutcome
}

class AuthRepository(
    private val client: SupabaseClient,
    private val prefs: AppPreferences,
) {
    suspend fun restoreSession(): AuthSession? = client.validateSession()

    suspend fun login(email: String, password: String, lang: AppLanguage): LoginOutcome {
        return try {
            val session = client.signInWithPassword(email.trim(), password)
            LoginOutcome.Authenticated(session)
        } catch (e: SupabaseException) {
            val msg = e.message.lowercase()
            when {
                msg.contains("email not confirmed") || msg.contains("email_not_confirmed") -> {
                    LoginOutcome.NeedsEmailVerification(
                        email = email.trim(),
                        message = lang.text(
                            hi = "कृपया लॉगिन करने से पहले अपना ईमेल सत्यापित करें।",
                            en = "Please verify your email address before logging in.",
                        ),
                    )
                }
                msg.contains("invalid login credentials") -> {
                    LoginOutcome.Failure(
                        lang.text(
                            hi = "ईमेल या पासवर्ड गलत है। कृपया पुनः जांचें।",
                            en = "Incorrect email or password. Please try again.",
                        ),
                    )
                }
                else -> LoginOutcome.Failure(friendlyAuthError(e.message, lang))
            }
        } catch (e: Exception) {
            LoginOutcome.Failure(friendlyAuthError(e.message.orEmpty(), lang))
        }
    }

    suspend fun register(
        fullName: String,
        mobile: String,
        email: String,
        password: String,
        lang: AppLanguage,
    ): RegisterOutcome {
        return try {
            val session = client.signUp(
                email = email.trim(),
                password = password,
                fullName = fullName.trim(),
                mobileNumber = mobile.trim(),
            )
            if (session != null) {
                RegisterOutcome.Authenticated(session)
            } else {
                RegisterOutcome.EmailConfirmationSent(
                    email = email.trim(),
                    message = lang.text(
                        hi = "खाता बन गया! लॉगिन करने के लिए अपने ईमेल में भेजा गया सत्यापन लिंक खोलें।",
                        en = "Account created! Please check your email and click the verification link to continue.",
                    ),
                )
            }
        } catch (e: SupabaseException) {
            RegisterOutcome.Failure(friendlyAuthError(e.message, lang))
        } catch (e: Exception) {
            RegisterOutcome.Failure(friendlyAuthError(e.message.orEmpty(), lang))
        }
    }

    suspend fun resendVerification(email: String, lang: AppLanguage): Result<String> {
        return try {
            client.resendSignupEmail(email.trim())
            Result.success(
                lang.text(
                    hi = "सत्यापन ईमेल दोबारा भेज दिया गया है।",
                    en = "Verification email resent. Please check your inbox.",
                ),
            )
        } catch (e: Exception) {
            Result.failure(Exception(friendlyAuthError(e.message.orEmpty(), lang)))
        }
    }

    suspend fun sendPasswordReset(email: String, lang: AppLanguage): Result<String> {
        return try {
            client.recoverPassword(email.trim())
            Result.success(
                lang.text(
                    hi = "पासवर्ड रीसेट लिंक आपके ईमेल पर भेज दिया गया है।",
                    en = "Password reset link has been sent to your email.",
                ),
            )
        } catch (e: Exception) {
            Result.failure(Exception(friendlyAuthError(e.message.orEmpty(), lang)))
        }
    }

    suspend fun logout() {
        client.signOut()
        prefs.clearSession()
    }

    private fun friendlyAuthError(raw: String, lang: AppLanguage): String {
        val msg = raw.lowercase()
        return when {
            msg.contains("already registered") || msg.contains("already exists") -> lang.text(
                hi = "यह ईमेल पहले से पंजीकृत है। कृपया लॉगिन करें।",
                en = "This email is already registered. Please log in.",
            )
            msg.contains("rate limit") || msg.contains("too many") -> lang.text(
                hi = "बहुत अधिक प्रयास किए गए हैं। कृपया कुछ देर बाद प्रयास करें।",
                en = "Too many attempts. Please try again in a little while.",
            )
            msg.contains("password") && msg.contains("6") -> lang.text(
                hi = "पासवर्ड कम से कम 6 अक्षरों का होना चाहिए।",
                en = "Password must be at least 6 characters long.",
            )
            msg.contains("network") || msg.contains("timeout") || msg.contains("unable to resolve") -> lang.text(
                hi = "इंटरनेट कनेक्शन नहीं है। कृपया नेटवर्क जाँचें।",
                en = "Network unavailable. Please check your internet connection.",
            )
            raw.isNotBlank() -> raw
            else -> lang.text(
                hi = "कुछ त्रुटि हुई। कृपया पुनः प्रयास करें।",
                en = "Something went wrong. Please try again.",
            )
        }
    }
}
