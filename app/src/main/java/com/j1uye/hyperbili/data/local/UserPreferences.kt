package com.j1uye.hyperbili.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.hyperBiliDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "hyperbili_prefs"
)

data class AppSettingsState(
    val themeMode: String = THEME_SYSTEM,
    val seedColorKey: String = SEED_HYPER_BLUE,
    val hazeStrength: Float = 0.75f,
    val preferredQuality: Int = 80,
    val danmakuEnabled: Boolean = true,
    val sessdata: String = "",
    val biliJct: String = "",
    val dedeUserId: String = "",
    val uname: String = "",
    val faceUrl: String = "",
    val buvid3: String = "",
    val buvid4: String = ""
) {
    val isLoggedIn: Boolean
        get() = sessdata.isNotBlank() && dedeUserId.isNotBlank()

    companion object {
        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"

        const val SEED_HYPER_BLUE = "hyper_blue"
        const val SEED_BILI_PINK = "bili_pink"
        const val SEED_TEAL_MINT = "teal_mint"
        const val SEED_STAR_PURPLE = "star_purple"
    }
}

class UserPreferences(context: Context) {

    private val dataStore = context.applicationContext.hyperBiliDataStore

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SEED_COLOR_KEY = stringPreferencesKey("seed_color_key")
        val HAZE_STRENGTH = floatPreferencesKey("haze_strength")
        val PREFERRED_QUALITY = intPreferencesKey("preferred_quality")
        val DANMAKU_ENABLED = booleanPreferencesKey("danmaku_enabled")

        val SESSDATA = stringPreferencesKey("sessdata")
        val BILI_JCT = stringPreferencesKey("bili_jct")
        val DEDE_USER_ID = stringPreferencesKey("dede_user_id")
        val UNAME = stringPreferencesKey("uname")
        val FACE_URL = stringPreferencesKey("face_url")
        val BUVID3 = stringPreferencesKey("buvid3")
        val BUVID4 = stringPreferencesKey("buvid4")
    }

    val settingsFlow: Flow<AppSettingsState> = dataStore.data.map { prefs ->
        AppSettingsState(
            themeMode = prefs[Keys.THEME_MODE] ?: AppSettingsState.THEME_SYSTEM,
            seedColorKey = prefs[Keys.SEED_COLOR_KEY] ?: AppSettingsState.SEED_HYPER_BLUE,
            hazeStrength = (prefs[Keys.HAZE_STRENGTH] ?: 0.75f).coerceIn(0f, 1f),
            preferredQuality = prefs[Keys.PREFERRED_QUALITY] ?: 80,
            danmakuEnabled = prefs[Keys.DANMAKU_ENABLED] ?: true,
            sessdata = prefs[Keys.SESSDATA] ?: "",
            biliJct = prefs[Keys.BILI_JCT] ?: "",
            dedeUserId = prefs[Keys.DEDE_USER_ID] ?: "",
            uname = prefs[Keys.UNAME] ?: "",
            faceUrl = prefs[Keys.FACE_URL] ?: "",
            buvid3 = prefs[Keys.BUVID3] ?: "",
            buvid4 = prefs[Keys.BUVID4] ?: ""
        )
    }

    suspend fun currentSettings(): AppSettingsState = settingsFlow.first()

    suspend fun setThemeMode(mode: String) {
        dataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setSeedColorKey(key: String) {
        dataStore.edit { it[Keys.SEED_COLOR_KEY] = key }
    }

    suspend fun setHazeStrength(strength: Float) {
        dataStore.edit { it[Keys.HAZE_STRENGTH] = strength.coerceIn(0f, 1f) }
    }

    suspend fun setPreferredQuality(qn: Int) {
        dataStore.edit { it[Keys.PREFERRED_QUALITY] = qn }
    }

    suspend fun setDanmakuEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.DANMAKU_ENABLED] = enabled }
    }

    suspend fun updateAuthCookies(
        sessdata: String? = null,
        biliJct: String? = null,
        dedeUserId: String? = null,
        buvid3: String? = null,
        buvid4: String? = null
    ) {
        dataStore.edit { prefs ->
            sessdata?.takeIf { it.isNotBlank() }?.let { prefs[Keys.SESSDATA] = it }
            biliJct?.takeIf { it.isNotBlank() }?.let { prefs[Keys.BILI_JCT] = it }
            dedeUserId?.takeIf { it.isNotBlank() }?.let { prefs[Keys.DEDE_USER_ID] = it }
            buvid3?.takeIf { it.isNotBlank() }?.let { prefs[Keys.BUVID3] = it }
            buvid4?.takeIf { it.isNotBlank() }?.let { prefs[Keys.BUVID4] = it }
        }
    }

    suspend fun updateUserProfile(uname: String, faceUrl: String) {
        dataStore.edit { prefs ->
            prefs[Keys.UNAME] = uname
            prefs[Keys.FACE_URL] = faceUrl
        }
    }

    suspend fun logout() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.SESSDATA)
            prefs.remove(Keys.BILI_JCT)
            prefs.remove(Keys.DEDE_USER_ID)
            prefs.remove(Keys.UNAME)
            prefs.remove(Keys.FACE_URL)
        }
    }
}
