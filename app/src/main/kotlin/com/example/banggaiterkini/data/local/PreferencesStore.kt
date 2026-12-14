package com.example.banggaiterkini.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.banggaiterkini.data.model.ReaderFontSize
import com.example.banggaiterkini.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "banggai_terkini_settings",
)

class PreferencesStore(context: Context) {

    private val dataStore = context.applicationContext.settingsDataStore

    val themeMode: Flow<ThemeMode> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_THEME_MODE] ?: ThemeMode.SYSTEM.name
        runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.SYSTEM)
    }

    val readerFontSize: Flow<ReaderFontSize> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_FONT_SIZE] ?: ReaderFontSize.MEDIUM.name
        runCatching { ReaderFontSize.valueOf(raw) }.getOrDefault(ReaderFontSize.MEDIUM)
    }

    val notificationsEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_NOTIFICATIONS_ENABLED] ?: true
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs -> prefs[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setReaderFontSize(size: ReaderFontSize) {
        dataStore.edit { prefs -> prefs[KEY_FONT_SIZE] = size.name }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun getLastNotifiedPostId(): Long {
        return dataStore.data.first()[KEY_LAST_NOTIFIED_POST_ID] ?: 0L
    }

    suspend fun setLastNotifiedPostId(postId: Long) {
        dataStore.edit { prefs -> prefs[KEY_LAST_NOTIFIED_POST_ID] = postId }
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_FONT_SIZE = stringPreferencesKey("reader_font_size")
        val KEY_NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val KEY_LAST_NOTIFIED_POST_ID = longPreferencesKey("last_notified_post_id")
    }
}
