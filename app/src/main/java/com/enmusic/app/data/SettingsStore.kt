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

data class LastPlaybackState(
    val queueIds: List<String>,
    val trackId: String,
    val positionMs: Long
)

object PlaybackStateStore {
    private const val PREFS_NAME = "last_playback"
    private const val KEY_QUEUE_IDS = "queue_ids"
    private const val KEY_TRACK_ID = "track_id"
    private const val KEY_POSITION_MS = "position_ms"

    fun save(context: Context, queueIds: List<String>, trackId: String, positionMs: Long) {
        if (queueIds.isEmpty() || trackId.isBlank()) return
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_QUEUE_IDS, queueIds.joinToString(","))
            .putString(KEY_TRACK_ID, trackId)
            .putLong(KEY_POSITION_MS, positionMs.coerceAtLeast(0L))
            .apply()
    }

    fun load(context: Context): LastPlaybackState? {
        val prefs = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawQueue = prefs.getString(KEY_QUEUE_IDS, null).orEmpty()
        val trackId = prefs.getString(KEY_TRACK_ID, null).orEmpty()
        val positionMs = prefs.getLong(KEY_POSITION_MS, 0L).coerceAtLeast(0L)
        if (rawQueue.isBlank() || trackId.isBlank()) return null
        val queueIds = rawQueue.split(",").filter { it.isNotBlank() }
        if (queueIds.isEmpty()) return null
        return LastPlaybackState(queueIds = queueIds, trackId = trackId, positionMs = positionMs)
    }
}
