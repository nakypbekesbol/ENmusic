package com.enmusic.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsStore(private val context: Context) {

    private val shuffleKey = booleanPreferencesKey("shuffle")

    val shuffle: Flow<Boolean> = context.dataStore.data.map { it[shuffleKey] ?: false }

    suspend fun setShuffle(value: Boolean) {
        context.dataStore.edit { it[shuffleKey] = value }
    }
}
