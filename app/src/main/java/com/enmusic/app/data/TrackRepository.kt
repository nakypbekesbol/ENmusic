package com.enmusic.app.data

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class Track(
    val id: Long,
    val title: String,
    val artist: String,
    val albumId: Long,
    val durationMs: Long,
    val uri: Uri,
    val album: String,
    val albumArtist: String,
    val genre: String,
    val composer: String,
    val year: String,
    val folder: String,
    val dateAdded: Long
) {
    fun toMediaItem(): MediaItem {
        val artwork = ContentUris.withAppendedId(
            Uri.parse("content://media/external/audio/albumart"), albumId
        )
        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setAlbumTitle(album)
                    .setArtworkUri(artwork)
                    .setDurationMs(durationMs)
                    .build()
            )
            .build()
    }
}

class TrackRepository(private val context: Context) {

    suspend fun loadTracks(): List<Track> = withContext(Dispatchers.IO) {
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = mutableListOf(
            "_id", "title", "artist", "album", "album_id",
            "duration", "year", "date_added", "_data"
        )
        // Эти поля доступны с Android 11
        if (Build.VERSION.SDK_INT >= 30) {
            projection += listOf("genre", "album_artist", "composer")
        }
        val result = mutableListOf<Track>()
        context.contentResolver.query(
            collection,
            projection.toTypedArray(),
            "${MediaStore.Audio.Media.IS_MUSIC} != 0",
            null,
            "title COLLATE NOCASE ASC"
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.number("_id")
                val artist = c.text("artist", "Неизвестный исполнитель")
                result += Track(
                    id = id,
                    title = c.text("title", "Без названия"),
                    artist = artist,
                    albumId = c.number("album_id"),
                    durationMs = c.number("duration"),
                    uri = ContentUris.withAppendedId(collection, id),
                    album = c.text("album", "Неизвестный альбом"),
                    albumArtist = c.text("album_artist", artist),
                    genre = c.text("genre", "Неизвестный жанр"),
                    composer = c.text("composer", "Неизвестный композитор"),
                    year = c.number("year").let { if (it > 0) "$it" else "Неизвестный год" },
                    folder = File(c.text("_data", "")).parentFile?.name ?: "Память",
                    dateAdded = c.number("date_added")
                )
            }
        }
        result
    }

    private fun Cursor.text(name: String, fallback: String): String {
        val i = getColumnIndex(name)
        val value = if (i >= 0) getString(i) else null
        return if (value.isNullOrBlank() || value == MediaStore.UNKNOWN_STRING) fallback else value
    }

    private fun Cursor.number(name: String): Long {
        val i = getColumnIndex(name)
        return if (i >= 0) getLong(i) else 0L
    }
}
