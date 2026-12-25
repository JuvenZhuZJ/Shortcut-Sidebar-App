package com.juvenzhu.shortcutsidebar.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "shortcut_sidebar_prefs")

class SettingsRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val settingsKey = stringPreferencesKey("sidebar_settings_v1")

    val settingsFlow: Flow<SidebarSettings> = context.dataStore.data.map { prefs ->
        val raw = prefs[settingsKey]
        if (raw.isNullOrBlank()) {
            SidebarSettings().normalized()
        } else {
            runCatching { json.decodeFromString<SidebarSettings>(raw).normalized() }
                .getOrDefault(SidebarSettings().normalized())
        }
    }

    suspend fun getSettings(): SidebarSettings = settingsFlow.first()

    suspend fun updateSettings(transform: (SidebarSettings) -> SidebarSettings) {
        context.dataStore.edit { prefs ->
            val current = prefs[settingsKey]?.let { raw ->
                runCatching { json.decodeFromString<SidebarSettings>(raw).normalized() }.getOrNull()
            } ?: SidebarSettings().normalized()
            val updated = transform(current).normalized()
            prefs[settingsKey] = json.encodeToString(updated)
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: SettingsRepository? = null

        fun getInstance(context: Context): SettingsRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: SettingsRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
