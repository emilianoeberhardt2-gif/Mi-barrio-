package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.miBarrioDataStore by preferencesDataStore(name = "mi_barrio_prefs")

class PreferencesStore(private val context: Context) {
    private val darkModeKey = stringPreferencesKey("dark_mode")

    val darkMode: Flow<String> = context.miBarrioDataStore.data.map { prefs ->
        prefs[darkModeKey] ?: "SYSTEM"
    }

    suspend fun setDarkMode(mode: String) {
        context.miBarrioDataStore.edit { prefs ->
            prefs[darkModeKey] = mode
        }
    }
}
