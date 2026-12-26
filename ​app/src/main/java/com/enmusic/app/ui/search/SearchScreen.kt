package com.enmusic.app.ui.search

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.enmusic.app.data.Track
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val TextPrimary = Color(0xFFECEAE4)
private val TextMuted = Color(0xFF6E6D68)
private val TextSecondary = Color(0xFF9C9B95)
private val Accent = Color(0xFFD4CBB8)
private val PillBrush = Brush.linearGradient(
    listOf(Color(0xFF26282A), Color(0xFF16181A), Color(0xFF090A0B))
)

@Composable
fun SearchScreen(tracks: List<Track>, onBack: () -> Unit, onPlay: (List<Track>, Int) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val q = query.trim()
    val found = remember(tracks, q) {
        tracks.filter {
            it.title.contains(q, ignoreCase = true) || it.artist.contains(q, ignoreCase = true)
        }
    }
    LaunchedEffect(Unit) { focus.requestFocus() }

    // Расширения файлов для подписи формата
    val context = LocalContext.current.applicationContext
    val extensions by produceState(emptyMap<Long, String>(), tracks) {
        value = withContext(Dispatchers.IO) { queryExtensions(context) }
    }

    Box(
        Modifier.fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            Modifier.fillMaxSize()
                .imePadding()
                .clipToBounds()
        ) {
            Text(
                "Поиск",
                Modifier.padding(start = 18.dp, top = 16.dp, bottom = 12.dp),
                color = TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.03).em
            )
            LazyColumn(
                Modifier.weight(1f)
                    .fillMaxWidth()
                    .clipToBounds()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                if (found.isEmpty()) item {
                    Text(
                        "Ничего не найдено",
                        Modifier.padding(20.dp),
                        color = TextMuted,
                        fontSize = 14.5.sp
                    )
                }
                itemsIndexed(found, key = { _, t -> t.id }) { index, track ->
                    // gap: 4px между строками .track-list
                    Box(Modifier.padding(bottom = 4.dp)) {
                        SearchRow(track, extensions[track.id] ?: "AUDIO") { onPlay(found, index) }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth()
                    .background(Color.Black)
                    .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(50.dp)
                        .clip(CircleShape)
                        .background(PillBrush)
                        .border(1.dp, Color.White.copy(0.18f), CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) { LineIcon("M19 12H5M11 18l-6-6 6-6") }
                Spacer(Modifier.width(10.dp))
                Row(
                    Modifier.weight(1f)
                        .height(50.dp)
                        .clip(CircleShape)
                        .background(PillBrush)
                        .border(1.dp, Color.White.copy(0.18f), CircleShape)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LineIcon("M4 11a7 7 0 1 0 14 0a7 7 0 1 0-14 0M16 16l4.4 4.4")
                    Spacer(Modifier.width(10.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.weight(1f).focusRequester(focus),
                        singleLine = true,
                        textStyle = TextStyle(color = TextPrimary, fontSize = 14.5.sp),
                        cursorBrush = SolidColor(TextPrimary),
                        decorationBox = { field ->
                            if (query.isEmpty()) Text(
                                "Поиск по названию, исполнителю...",
                                color = TextSecondary,
                                fontSize = 14.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            field()
                        }
                    )
                    if (query.isNotEmpty()) {
                        Box(Modifier.size(28.dp).clickable { query = "" }, Alignment.Center) {
                            LineIcon("M6 6l12 12M18 6L6 18")
                        }
                    }
                }
            }
        }
    }
}

private data class AudioSpec(val sampleRate: Int, val bitDepth: Int)

private val specCache = ConcurrentHashMap<Long, AudioSpec>()

private fun queryExtensions(context: Context): Map<Long, String> {
    val result = HashMap<Long, String>()
    runCatching {
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            arrayOf("_id", "_display_name"),
            null, null, null
        )?.use { c ->
            while (c.moveToNext()) {
                result[c.getLong(0)] =
                    c.getString(1).orEmpty().substringAfterLast('.', "").uppercase()
                        .ifEmpty { "AUDIO" }
            }
        }
    }
    return result
}

// Разрядность и частота из заголовка FLAC или WAV, как в HTML
private fun readSpec(context: Context, track: Track): AudioSpec? {
    specCache[track.id]?.let { return it }
    val spec = runCatching {
        context.contentResolver.openInputStream(track.uri)?.use { input ->
            val b = ByteArray(44)
            var read = 0
            while (read < b.size) {
                val n = input.read(b, read, b.size - read)
                if (n < 0) break
                read += n
            }
            fun u(i: Int) = b[i].toInt() and 0xFF
            val magic = String(b, 0, 4, Charsets.US_ASCII)
            val parsed = when {
                read >= 42 && magic == "fLaC" && (u(4) and 0x7F) == 0 -> AudioSpec(
                    sampleRate = (u(18) shl 12) or (u(19) shl 4) or (u(20) shr 4),
                    bitDepth = (((u(20) and 1) shl 4) or (u(21) shr 4)) + 1
                )
                read >= 44 && magic == "RIFF" &&
                    String(b, 8, 4, Charsets.US_ASCII) == "WAVE" -> AudioSpec(
                    sampleRate = u(24) or (u(25) shl 8) or (u(26) shl 16) or (u(27) shl 24),
                    bitDepth = u(34) or (u(35) shl 8)
                )
                else -> null
            }
            parsed?.takeIf { it.sampleRate >= 8000 && it.bitDepth >= 8 }
        }
    }.getOrNull()
    if (spec != null) specCache[track.id] = spec
    return spec
}

private fun formatKhz(hz: Int): String =
    if (hz % 1000 == 0) "${hz / 1000} кГц"
    else "${String.format(Locale.US, "%.1f", hz / 1000f).replace('.', ',')} кГц"

private fun formatDuration(ms: Long): String {
    val seconds = ms / 1000
    return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}

// .track-row
@Composable
private fun SearchRow(track: Track, ext: String, onClick: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val spec by produceState(specCache[track.id], track.id) {
        value = withContext(Dispatchers.IO) { readSpec(context, track) }
    }
    val artShape = RoundedCornerShape(12.dp)
    val digits = TextStyle(fontFeatureSettings = "tnum")

    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .clickable(onClick = onClick)
            .padding(1.dp)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp)
                .clip(artShape)
                .background(Brush.linearGradient(listOf(Color(0xFF252728), Color(0xFF121314))))
                .border(1.dp, Color.White.copy(0.10f), artShape),
            contentAlignment = Alignment.Center
        ) {
            NoteIcon()
            AsyncImage(
                model = ContentUris.withAppendedId(
                    Uri.parse("content://media/external/audio/albumart"), track.albumId
                ),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                track.title,
                color = TextPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight(560),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                track.artist,
                modifier = Modifier.padding(top = 2.dp),
                color = TextSecondary,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                formatDuration(track.durationMs),
                color = TextSecondary,
                fontSize = 12.5.sp,
                style = digits
            )
            Text(
                spec?.let { "${it.bitDepth} бит · ${formatKhz(it.sampleRate)}" } ?: ext,
                modifier = Modifier.padding(top = 2.dp),
                color = TextMuted,
                fontSize = 10.5.sp,
                style = digits
            )
        }
    }
}

@Composable
private fun NoteIcon() {
    val path = remember { PathParser().parsePathString("M9 17.5V6.5l10-2v11").toPath() }
    Canvas(Modifier.size(18.dp)) {
        scale(size.width / 24f, pivot = Offset.Zero) {
            val style = Stroke(1.65f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(path, Accent, style = style)
            drawCircle(Accent, 2.2f, Offset(6.8f, 17.5f), style = style)
            drawCircle(Accent, 2.2f, Offset(16.8f, 15.5f), style = style)
        }
    }
}

@Composable
private fun LineIcon(data: String) {
    val path = remember(data) { PathParser().parsePathString(data).toPath() }
    Canvas(Modifier.size(20.dp)) {
        scale(size.width / 24f, pivot = Offset.Zero) {
            drawPath(path, TextPrimary, style = Stroke(1.9f, cap = StrokeCap.Round))
        }
    }
}
