package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.bravexoDataStore by preferencesDataStore(name = "bravexo_panel_prefs")

data class StoredSessionPrefs(
    val rememberSession: Boolean = true,
    val savedIdentifier: String = "",
    val wasLoggedIn: Boolean = false,
    val lastPanelUrl: String = "${BravexoConfig.BASE_URL}/panel-klienta",
    val themeMode: AppThemeMode = AppThemeMode.BRAVEXO_DARK,
    val language: AppLanguage = AppLanguage.PL,
)

class BravexoSessionStore(private val context: Context) {

    private object Keys {
        val REMEMBER_SESSION = booleanPreferencesKey("remember_session")
        val SAVED_IDENTIFIER = stringPreferencesKey("saved_identifier")
        val WAS_LOGGED_IN = booleanPreferencesKey("was_logged_in")
        val LAST_PANEL_URL = stringPreferencesKey("last_panel_url")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
    }

    val sessionPrefs: Flow<StoredSessionPrefs> = context.bravexoDataStore.data.map { prefs ->
        StoredSessionPrefs(
            rememberSession = prefs[Keys.REMEMBER_SESSION] ?: true,
            savedIdentifier = prefs[Keys.SAVED_IDENTIFIER] ?: "",
            wasLoggedIn = prefs[Keys.WAS_LOGGED_IN] ?: false,
            lastPanelUrl = prefs[Keys.LAST_PANEL_URL] ?: "${BravexoConfig.BASE_URL}/panel-klienta",
            themeMode = AppThemeMode.fromId(prefs[Keys.THEME_MODE]),
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
        )
    }

    suspend fun saveAuthenticatedSession(
        identifier: String,
        rememberSession: Boolean,
        panelUrl: String,
    ) {
        context.bravexoDataStore.edit { prefs ->
            prefs[Keys.REMEMBER_SESSION] = rememberSession
            prefs[Keys.SAVED_IDENTIFIER] = if (rememberSession) identifier else ""
            prefs[Keys.WAS_LOGGED_IN] = rememberSession
            if (panelUrl.startsWith("https://")) {
                prefs[Keys.LAST_PANEL_URL] = panelUrl
            }
        }
    }

    suspend fun saveThemeMode(mode: AppThemeMode) {
        context.bravexoDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.id
        }
    }

    suspend fun saveLanguage(language: AppLanguage) {
        context.bravexoDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun clearSession() {
        context.bravexoDataStore.edit { prefs ->
            prefs[Keys.WAS_LOGGED_IN] = false
        }
    }
}
