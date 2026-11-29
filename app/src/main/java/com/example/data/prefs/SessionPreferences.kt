package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "lankaauto_prefs")

data class SessionData(
    val isGoogleWebAuthenticated: Boolean = false,
    val accountEmail: String = "",
    val accountName: String = "",
    val language: AppLanguage = AppLanguage.EN
)

class SessionPreferences(private val context: Context) {
    private object Keys {
        val IS_AUTHENTICATED = booleanPreferencesKey("is_google_web_authenticated")
        val ACCOUNT_EMAIL = stringPreferencesKey("account_email")
        val ACCOUNT_NAME = stringPreferencesKey("account_name")
        val LANGUAGE = stringPreferencesKey("app_language")
    }

    val sessionFlow: Flow<SessionData> = context.dataStore.data.map { prefs ->
        val lang = when (prefs[Keys.LANGUAGE]) {
            AppLanguage.SI.name -> AppLanguage.SI
            else -> AppLanguage.EN
        }
        SessionData(
            isGoogleWebAuthenticated = prefs[Keys.IS_AUTHENTICATED] ?: false,
            accountEmail = prefs[Keys.ACCOUNT_EMAIL] ?: "",
            accountName = prefs[Keys.ACCOUNT_NAME] ?: "",
            language = lang
        )
    }

    suspend fun saveAuthenticatedSession(email: String, name: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_AUTHENTICATED] = true
            if (email.isNotBlank()) prefs[Keys.ACCOUNT_EMAIL] = email
            if (name.isNotBlank()) prefs[Keys.ACCOUNT_NAME] = name
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_AUTHENTICATED] = false
            prefs[Keys.ACCOUNT_EMAIL] = ""
            prefs[Keys.ACCOUNT_NAME] = ""
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.name
        }
    }
}
