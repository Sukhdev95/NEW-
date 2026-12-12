package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AuthSession
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.testKoshDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "testkosh_preferences"
)

enum class AppLanguage(val code: String) {
    HINDI("hi"),
    ENGLISH("en");

    val isHindi: Boolean get() = this == HINDI

    fun text(hi: String, en: String): String = if (isHindi) hi else en

    companion object {
        fun fromCode(code: String?): AppLanguage =
            if (code == "en") ENGLISH else HINDI
    }
}

class AppPreferences(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val THEME_MODE = stringPreferencesKey("app_theme_mode")
        val QUESTION_FONT_SCALE = floatPreferencesKey("testkosh_question_font_scale")
        val ACCESS_TOKEN = stringPreferencesKey("supabase_access_token")
        val REFRESH_TOKEN = stringPreferencesKey("supabase_refresh_token")
        val USER_ID = stringPreferencesKey("supabase_user_id")
        val USER_EMAIL = stringPreferencesKey("supabase_user_email")
        val USER_FULL_NAME = stringPreferencesKey("supabase_user_full_name")
        val USER_MOBILE = stringPreferencesKey("supabase_user_mobile")
    }

    val languageFlow: Flow<AppLanguage> = context.testKoshDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.LANGUAGE])
    }

    val themeModeFlow: Flow<AppThemeMode> = context.testKoshDataStore.data.map { prefs ->
        AppThemeMode.fromKey(prefs[Keys.THEME_MODE])
    }

    val questionFontScaleFlow: Flow<Float> = context.testKoshDataStore.data.map { prefs ->
        (prefs[Keys.QUESTION_FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.35f)
    }

    val sessionFlow: Flow<AuthSession?> = context.testKoshDataStore.data.map { prefs ->
        val accessToken = prefs[Keys.ACCESS_TOKEN]
        val refreshToken = prefs[Keys.REFRESH_TOKEN]
        val userId = prefs[Keys.USER_ID]
        if (accessToken.isNullOrBlank() || userId.isNullOrBlank()) {
            null
        } else {
            AuthSession(
                accessToken = accessToken,
                refreshToken = refreshToken.orEmpty(),
                userId = userId,
                email = prefs[Keys.USER_EMAIL].orEmpty(),
                fullName = prefs[Keys.USER_FULL_NAME].orEmpty(),
                mobileNumber = prefs[Keys.USER_MOBILE].orEmpty(),
            )
        }
    }

    suspend fun getSession(): AuthSession? = sessionFlow.first()

    suspend fun setLanguage(language: AppLanguage) {
        context.testKoshDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.testKoshDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.storageKey
        }
    }

    suspend fun setQuestionFontScale(scale: Float) {
        context.testKoshDataStore.edit { prefs ->
            prefs[Keys.QUESTION_FONT_SCALE] = scale.coerceIn(0.85f, 1.35f)
        }
    }

    suspend fun saveSession(session: AuthSession) {
        context.testKoshDataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = session.accessToken
            prefs[Keys.REFRESH_TOKEN] = session.refreshToken
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.USER_EMAIL] = session.email
            prefs[Keys.USER_FULL_NAME] = session.fullName
            prefs[Keys.USER_MOBILE] = session.mobileNumber
        }
    }

    suspend fun updateUserProfileMeta(fullName: String, mobileNumber: String) {
        context.testKoshDataStore.edit { prefs ->
            prefs[Keys.USER_FULL_NAME] = fullName
            prefs[Keys.USER_MOBILE] = mobileNumber
        }
    }

    suspend fun clearSession() {
        context.testKoshDataStore.edit { prefs ->
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.USER_EMAIL)
            prefs.remove(Keys.USER_FULL_NAME)
            prefs.remove(Keys.USER_MOBILE)
        }
    }

    suspend fun setSubmissionIdempotencyKey(userId: String, testId: String, key: String) {
        context.testKoshDataStore.edit { prefs ->
            prefs[stringPreferencesKey("testkosh_submission_${userId}_$testId")] = key
        }
    }

    suspend fun getSubmissionIdempotencyKey(userId: String, testId: String): String? {
        return context.testKoshDataStore.data.first()[
            stringPreferencesKey("testkosh_submission_${userId}_$testId")
        ]
    }

    suspend fun clearSubmissionIdempotencyKey(userId: String, testId: String) {
        context.testKoshDataStore.edit { prefs ->
            prefs.remove(stringPreferencesKey("testkosh_submission_${userId}_$testId"))
        }
    }
}
