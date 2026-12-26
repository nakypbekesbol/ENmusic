package com.enmusic.app.ui.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextAlign
import com.enmusic.app.data.Track
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.enmusic.app.ui.library.Shape
import org.json.JSONArray
import org.json.JSONObject

enum class PlayerViewMode(val label: String) {
    NORMAL("Обычный"),
    CAROUSEL("3D Карусель"),
    FULL("Полный вид")
}

object PlayerMenuActions {
    var findTrack: ((mediaId: String) -> Track?)? = null
    var onDeleteTrack: ((mediaId: String) -> Unit)? = null
    var onNavigateLibrary: ((categoryId: String, groupName: String?) -> Unit)? = null

    fun getCustomCover(context: Context, mediaId: String): Uri? {
        if (mediaId.isBlank()) return null
        val raw = context.getSharedPreferences("enmusic_custom_covers", Context.MODE_PRIVATE)
            .getString(mediaId, null) ?: return null
        return runCatching { Uri.parse(raw) }.getOrNull()
    }

    fun setCustomCover(context: Context, mediaId: String, uri: Uri) {
        if (mediaId.isBlank()) return
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        context.getSharedPreferences("enmusic_custom_covers", Context.MODE_PRIVATE)
            .edit()
            .putString(mediaId, uri.toString())
            .apply()
    }
}

private object PlaylistPrefs {
    private const val PREFS = "enmusic_playlists"
    private const val KEY = "data"

    fun load(context: Context): LinkedHashMap<String, MutableList<String>> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null) ?: return linkedMapOf()
        val map = linkedMapOf<String, MutableList<String>>()
        runCatching {
            val obj = JSONObject(raw)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val name = keys.next()
                val arr = obj.optJSONArray(name) ?: JSONArray()
                val list = mutableListOf<String>()
                for (i in 0 until arr.length()) list.add(arr.getString(i))
                map[name] = list
            }
        }
        return map
    }

    fun save(context: Context, map: Map<String, List<String>>) {
        val obj = JSONObject()
        map.forEach { (name, ids) ->
            val arr = JSONArray()
            ids.forEach { arr.put(it) }
            obj.put(name, arr)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, obj.toString())
            .apply()
    }
}

@Composable
fun DuoIcon(
    shapes: List<Shape>,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    rotate180: Boolean = false
) {
    val parsed = remember(shapes) {
        shapes.map { it to PathParser().parsePathString(it.path).toPath() }
    }
    Canvas(modifier.size(size)) {
        scale(this.size.width / 24f, pivot = Offset.Zero) {
            val drawBlock: () -> Unit = {
                parsed.forEach { (s, path) ->
                    s.fill?.let { fill ->
                        drawPath(path, Color(fill).copy(alpha = s.alpha))
                    }
                    s.stroke?.let { stroke ->
                        drawPath(
                            path,
                            Color(stroke).copy(alpha = s.alpha),
                            style = Stroke(
                                width = if (s.width > 0f) s.width else 2f,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
            }
            if (rotate180) {
                rotate(180f, pivot = Offset(12f, 12f)) { drawBlock() }
            } else {
                drawBlock()
            }
        }
    }
}

val IconLike = listOf(
    Shape("M2.5 11.5a1.5 1.5 0 0 1 4 0v8a1.5 1.5 0 0 1-4 0Z", fill = 0xFF3B7549, alpha = 0.4f),
    Shape("M8 10.8c1.8-1.5 3-3.8 3.4-6.3.2-1.2 1-1.8 2-1.6 1.5.3 2.3 1.6 2 3.4L14.9 9h3.9c1.9 0 3 1.6 2.6 3.4l-1.4 6c-.4 1.7-1.7 2.6-3.4 2.6H8Z", fill = 0xFF65B878)
)

val IconDislike = listOf(
    Shape("M2.5 11.5a1.5 1.5 0 0 1 4 0v8a1.5 1.5 0 0 1-4 0Z", fill = 0xFF853847, alpha = 0.4f),
    Shape("M8 10.8c1.8-1.5 3-3.8 3.4-6.3.2-1.2 1-1.8 2-1.6 1.5.3 2.3 1.6 2 3.4L14.9 9h3.9c1.9 0 3 1.6 2.6 3.4l-1.4 6c-.4 1.7-1.7 2.6-3.4 2.6H8Z", fill = 0xFFD95F76)
)

val Icon3dViews = listOf(
    Shape("M3.5 6.5h2.5a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H3.5a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2Z", fill = 0xFF51548F, alpha = 0.32f),
    Shape("M18 6.5h2.5a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H18a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2Z", fill = 0xFF51548F, alpha = 0.32f),
    Shape("M9.5 3.5h5a3 3 0 0 1 3 3v11a3 3 0 0 1-3 3h-5a3 3 0 0 1-3-3v-11a3 3 0 0 1 3-3Z", fill = 0xFF8488D6)
)

private val IconDel = listOf(
    Shape("M5.5 9h13l-.8 9.5c-.2 2-1.4 3-3.2 3h-5c-1.8 0-3-1-3.2-3Z", fill = 0xFF853838, alpha = 0.4f),
    Shape("M4 6h16M9 3h6", stroke = 0xFFD95F5F, width = 2f),
    Shape("M10 12v5M14 12v5", stroke = 0xFFD95F5F, width = 2f)
)

private val IconFolder = listOf(
    Shape("M2.5 7.5C2.5 5.3 4 4 6 4h2.6c.9 0 1.6.3 2.2 1l1.2 1.4h6c2.2 0 3.5 1.4 3.5 3.6v6c0 2.5-1.5 4-4 4h-11c-2.5 0-4-1.5-4-4Z", fill = 0xFF8C6D38, alpha = 0.4f),
    Shape("M7 15.5h6", stroke = 0xFFD6AB5A, width = 2f)
)

private val IconPlaylist = listOf(
    Shape("M3.5 6h15", stroke = 0xFF8A4B38, width = 2f, alpha = 0.4f),
    Shape("M3.5 12h8M3.5 18h6M17.5 12.5v8M13.5 16.5h8", stroke = 0xFFD47A5E, width = 2f)
)

private val IconCover = listOf(
    Shape("M3 8a5 5 0 0 1 5-5h8a5 5 0 0 1 5 5v8a5 5 0 0 1-5 5H8a5 5 0 0 1-5-5Z", fill = 0xFF3E678C, alpha = 0.4f),
    Shape("M7 8.5a2 2 0 1 0 4 0a2 2 0 1 0-4 0Z", fill = 0xFF6BA3D4),
    Shape("M4 18.5 9.5 13l3 2.5 3.5-4 5 6c-1 2-3 3.5-5 3.5H8c-1.8 0-3.2-1-4-2.5Z", fill = 0xFF6BA3D4)
)

private val IconInfo = listOf(
    Shape("M2 12a10 10 0 1 0 20 0a10 10 0 1 0-20 0Z", fill = 0xFF475D91, alpha = 0.4f),
    Shape("M12 11v6", stroke = 0xFF7492D9, width = 2f),
    Shape("M10.6 7.3a1.4 1.4 0 1 0 2.8 0a1.4 1.4 0 1 0-2.8 0Z", fill = 0xFF7492D9)
)

private val IconShare = listOf(
    Shape("M8 11 16 6.5M8 13l8 4.5", stroke = 0xFF604C8A, width = 2f, alpha = 0.4f),
    Shape("M2.7 12a3.3 3.3 0 1 0 6.6 0a3.3 3.3 0 1 0-6.6 0Z", fill = 0xFF9B7ED4),
    Shape("M14.5 5.5a3 3 0 1 0 6 0a3 3 0 1 0-6 0Z", fill = 0xFF9B7ED4),
    Shape("M14.5 18.5a3 3 0 1 0 6 0a3 3 0 1 0-6 0Z", fill = 0xFF9B7ED4)
)

private val IconWords = listOf(
    Shape("M3 7a4 4 0 0 1 4-4h10a4 4 0 0 1 4 4v10a4 4 0 0 1-4 4H7a4 4 0 0 1-4-4Z", fill = 0xFF827134, alpha = 0.4f),
    Shape("M7.5 8h9M7.5 12h9M7.5 16h5", stroke = 0xFFC9B159, width = 2f)
)

private val IconGenre = listOf(
    Shape("M5.8 3h2.4A2.8 2.8 0 0 1 11 5.8v2.4A2.8 2.8 0 0 1 8.2 11H5.8A2.8 2.8 0 0 1 3 8.2V5.8A2.8 2.8 0 0 1 5.8 3Z", fill = 0xFF65B878),
    Shape("M13 7a4 4 0 1 0 8 0a4 4 0 1 0-8 0Z", fill = 0xFF3B7549, alpha = 0.4f),
    Shape("M3 17a4 4 0 1 0 8 0a4 4 0 1 0-8 0Z", fill = 0xFF3B7549, alpha = 0.4f),
    Shape("M15.8 13h2.4a2.8 2.8 0 0 1 2.8 2.8v2.4a2.8 2.8 0 0 1-2.8 2.8h-2.4a2.8 2.8 0 0 1-2.8-2.8v-2.4a2.8 2.8 0 0 1 2.8-2.8Z", fill = 0xFF3B7549, alpha = 0.4f)
)

private val IconArtist = listOf(
    Shape("M12 2.5a3.5 3.5 0 0 1 3.5 3.5v5a3.5 3.5 0 0 1-7 0V6a3.5 3.5 0 0 1 3.5-3.5Z", fill = 0xFF387275, alpha = 0.4f),
    Shape("M5 11.5a7 7 0 0 0 14 0M12 18.5v3", stroke = 0xFF5DB5B8, width = 2f)
)

private val IconAlbum = listOf(
    Shape("M2 12a10 10 0 1 0 20 0a10 10 0 1 0-20 0Z", fill = 0xFF475D91, alpha = 0.4f),
    Shape("M8.8 12a3.2 3.2 0 1 0 6.4 0a3.2 3.2 0 1 0-6.4 0Z", fill = 0xFF7492D9),
    Shape("M6 11a6 6 0 0 1 5-5", stroke = 0xFF7492D9, width = 2f)
)

private data class TrackTags(
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val year: String
)

// Изменённые теги и слова хранятся в приложении, сами файлы не меняются
private object TrackEdits {
    private fun tagPrefs(context: Context) =
        context.getSharedPreferences("enmusic_tags", Context.MODE_PRIVATE)

    private fun lyricPrefs(context: Context) =
        context.getSharedPreferences("enmusic_lyrics", Context.MODE_PRIVATE)

    fun tags(context: Context, mediaId: String): TrackTags? {
        val raw = tagPrefs(context).getString(mediaId, null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            TrackTags(
                o.optString("title"),
                o.optString("artist"),
                o.optString("album"),
                o.optString("genre"),
                o.optString("year")
            )
        }.getOrNull()
    }

    fun saveTags(context: Context, mediaId: String, tags: TrackTags) {
        if (mediaId.isBlank()) return
        val o = JSONObject()
            .put("title", tags.title)
            .put("artist", tags.artist)
            .put("album", tags.album)
            .put("genre", tags.genre)
            .put("year", tags.year)
        tagPrefs(context).edit().putString(mediaId, o.toString()).apply()
    }

    fun lyrics(context: Context, mediaId: String): String =
        lyricPrefs(context).getString(mediaId, "").orEmpty()

    fun saveLyrics(context: Context, mediaId: String, text: String) {
        if (mediaId.isBlank()) return
        lyricPrefs(context).edit().putString(mediaId, text).apply()
    }
}

// Обновляет метаданные трека в очереди: название и обложка меняются в плеере и уведомлении
private fun applyToPlayer(
    player: Player,
    mediaId: String,
    track: Track?,
    tags: TrackTags?,
    cover: Uri?
) {
    if (track == null || (tags == null && cover == null)) return
    val index = (0 until player.mediaItemCount).firstOrNull {
        player.getMediaItemAt(it).mediaId == mediaId
    } ?: return
    val old = player.getMediaItemAt(index).mediaMetadata
    val sameTags = tags == null || (
        old.title?.toString() == tags.title &&
            old.artist?.toString() == tags.artist &&
            old.albumTitle?.toString() == tags.album
        )
    if (sameTags && (cover == null || old.artworkUri == cover)) return

    val builder = old.buildUpon()
    if (tags != null) {
        builder.setTitle(tags.title).setArtist(tags.artist).setAlbumTitle(tags.album)
    }
    if (cover != null) builder.setArtworkUri(cover)
    player.replaceMediaItem(
        index,
        track.toMediaItem().buildUpon().setMediaMetadata(builder.build()).build()
    )
}

private fun saveCoverBytes(context: Context, mediaId: String, bytes: ByteArray): Uri? =
    runCatching {
        val dir = File(context.filesDir, "covers").apply { mkdirs() }
        val file = File(dir, "${mediaId}_${System.currentTimeMillis()}.img")
        file.writeBytes(bytes)
        dir.listFiles()
            ?.filter { it.name.startsWith("${mediaId}_") && it.name != file.name }
            ?.forEach { it.delete() }
        Uri.fromFile(file)
    }.getOrNull()

// ---------- Сеть ----------

private class HttpResult(val code: Int, val body: ByteArray?) {
    val ok get() = code in 200..299
    fun text(): String = body?.toString(Charsets.UTF_8).orEmpty()
}

private fun httpGet(url: String): HttpResult? = runCatching {
    val connection = URL(url).openConnection() as HttpURLConnection
    connection.connectTimeout = 8000
    connection.readTimeout = 8000
    connection.setRequestProperty("User-Agent", "ENmusic/1.0")
    try {
        val code = connection.responseCode
        val body = if (code in 200..299) connection.inputStream.use { it.readBytes() } else null
        HttpResult(code, body)
    } finally {
        connection.disconnect()
    }
}.getOrNull()

private fun JSONObject.str(name: String): String = if (isNull(name)) "" else optString(name)

private fun JSONArray?.objects(): List<JSONObject> =
    if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

// ---------- Сопоставление (как в HTML) ----------

private data class MatchBase(
    val title: String,
    val artist: String,
    val album: String,
    val folder: String,
    val seconds: Double,
    val year: String
)

private data class Score(val score: Int, val overlap: Double)

private val metaJunk = Regex(
    """\s*[\[(](?:official|audio|video|lyrics?|hq|hd|320\s*kbps|clip|mv|flac|mp3|explicit)[^\])]*[\])]""",
    RegexOption.IGNORE_CASE
)
private val metaNumber = Regex("""^\d{1,3}[.\-)\s]+""")
private val spaces = Regex("""\s+""")
private val featBrackets = Regex(
    """\s*[\[(](?:feat|ft|prod|with)[.\s][^\])]*[\])]""",
    RegexOption.IGNORE_CASE
)
private val featTail = Regex("""\s+(?:feat|ft)\.?\s+.+$""", RegexOption.IGNORE_CASE)
private val notWord = Regex("""[^\p{L}\p{N}\s]+""")

private fun cleanMeta(value: String): String = value
    .replace(Regex("_+"), " ")
    .replace(metaJunk, "")
    .replace(metaNumber, "")
    .replace(spaces, " ")
    .trim()

private fun stripFeat(value: String): String =
    cleanMeta(value).replace(featBrackets, "").replace(featTail, "").trim()

private fun normMeta(value: String): String = stripFeat(value)
    .lowercase()
    .replace('ё', 'е')
    .replace(notWord, " ")
    .replace(spaces, " ")
    .trim()

private fun metaTokens(value: String): List<String> {
    val words = normMeta(value).split(' ').filter { it.isNotEmpty() }
    val long = words.filter { it.length >= 2 }
    return long.ifEmpty { words }
}

private fun tokenOverlap(a: String, b: String): Double {
    val ta = metaTokens(a)
    val tb = metaTokens(b).toSet()
    if (ta.isEmpty() || tb.isEmpty()) return 0.0
    val hit = ta.count { w ->
        w in tb || tb.any { x ->
            x.length >= 3 && w.length >= 3 && (x.startsWith(w) || w.startsWith(x))
        }
    }
    return hit.toDouble() / ta.size
}

private fun realArtist(base: MatchBase): String {
    val a = cleanMeta(base.artist)
    return if (a.isEmpty() || a.equals("Неизвестный исполнитель", ignoreCase = true)) "" else a
}

private fun realAlbum(base: MatchBase): String {
    val al = cleanMeta(base.album)
    return if (
        al.isEmpty() ||
        al == cleanMeta(base.folder) ||
        al.equals("Локальные", ignoreCase = true) ||
        al.equals("Неизвестный альбом", ignoreCase = true)
    ) "" else al
}

private fun searchQuery(base: MatchBase): String =
    listOf(realArtist(base), cleanMeta(base.title)).filter { it.isNotEmpty() }
        .joinToString(" ").trim()

private fun scorePair(
    title: String,
    artist: String,
    album: String,
    seconds: Double,
    year: String,
    cTitle: String,
    cArtist: String,
    cAlbum: String,
    cSeconds: Double,
    cYear: String
): Score {
    var s = 0
    val nt = normMeta(title)
    val nc = normMeta(cTitle)
    val tOv = tokenOverlap(title, cTitle)
    val cOv = tokenOverlap(cTitle, title)
    if (nt.isNotEmpty() && nc.isNotEmpty()) {
        val contains = nc.contains(nt) || nt.contains(nc)
        s += when {
            nt == nc -> 60
            contains -> 38
            else -> (max(tOv, cOv) * 36).roundToInt()
        }
        if (tOv == 0.0 && cOv == 0.0 && !contains) s -= 45
    }
    if (artist.isNotEmpty()) {
        val na = normMeta(artist)
        val nca = normMeta(cArtist)
        val aOv = tokenOverlap(artist, cArtist)
        if (na.isNotEmpty() && nca.isNotEmpty()) {
            val contains = nca.contains(na) || na.contains(nca)
            s += when {
                na == nca -> 45
                contains -> 28
                else -> (aOv * 30).roundToInt()
            }
            if (aOv == 0.0 && !contains) s -= 15
        }
    }
    if (album.isNotEmpty() && cAlbum.isNotEmpty()) {
        val nal = normMeta(album)
        val ncal = normMeta(cAlbum)
        if (nal.isNotEmpty() && ncal.isNotEmpty()) {
            if (nal == ncal) s += 16
            else if (ncal.contains(nal) || nal.contains(ncal)) s += 8
        }
    }
    if (seconds > 0 && cSeconds > 0) {
        val gap = abs(cSeconds - seconds)
        if (gap <= 2) s += 22
        else if (gap <= 6) s += 14
        else if (gap <= 15) s += 6
        else if (gap > 40) s -= 18
    }
    if (year.length == 4 && year.all { it.isDigit() } && cYear.startsWith(year)) s += 8
    return Score(s, max(tOv, cOv))
}

private fun matchScore(
    base: MatchBase,
    cTitle: String,
    cArtist: String,
    cAlbum: String,
    cSeconds: Double,
    cYear: String
): Score {
    val title = stripFeat(base.title)
    val artist = realArtist(base)
    val album = realAlbum(base)
    val a = scorePair(title, artist, album, base.seconds, base.year, cTitle, cArtist, cAlbum, cSeconds, cYear)
    if (artist.isEmpty()) return a
    val b = scorePair(artist, title, album, base.seconds, base.year, cTitle, cArtist, cAlbum, cSeconds, cYear)
    return if (b.score > a.score) b else a
}

// ---------- Поиск обложек ----------

private data class CoverHit(val url: String, val score: Int, val overlap: Double)

private suspend fun searchCovers(base: MatchBase): List<String> =
    withContext(Dispatchers.IO) {
        val title = stripFeat(base.title)
        val artist = realArtist(base)
        val full = listOf(artist, title).filter { it.isNotEmpty() }.joinToString(" ").trim()
        if (full.isEmpty()) return@withContext emptyList<String>()

        var items = collectCovers(base, full, artist, title, strict = true)
        val best = items.maxOfOrNull { it.score } ?: -999
        if (title.isNotEmpty() && artist.isNotEmpty() && best < 50) {
            items = items + collectCovers(base, title, artist, title, strict = false)
        }
        val sorted = items.groupBy { it.url }
            .map { (_, list) -> list.maxByOrNull { it.score }!! }
            .sortedByDescending { it.score }
        val matched = sorted.filter { it.score >= 30 || it.overlap >= 0.5 }
        matched.ifEmpty { sorted }.take(6).map { it.url }
    }

private suspend fun collectCovers(
    base: MatchBase,
    term: String,
    artist: String,
    title: String,
    strict: Boolean
): List<CoverHit> = coroutineScope {
    val q = Uri.encode(term)
    val urls = mutableListOf(
        "https://itunes.apple.com/search?media=music&entity=song&country=RU&limit=20&term=$q",
        "https://itunes.apple.com/search?media=music&entity=song&country=KZ&limit=15&term=$q",
        "https://api.deezer.com/search?limit=20&q=$q"
    )
    if (strict && artist.isNotEmpty() && title.isNotEmpty()) {
        val exact = Uri.encode("artist:\"$artist\" track:\"$title\"")
        urls.add("https://api.deezer.com/search?limit=15&q=$exact")
    }
    val answers = urls.map { url ->
        async(Dispatchers.IO) {
            val r = httpGet(url)
            if (r != null && r.ok) runCatching { JSONObject(r.text()) }.getOrNull() else null
        }
    }.awaitAll()

    val hits = mutableListOf<CoverHit>()
    val itunes = answers[0]?.optJSONArray("results").objects() +
        answers[1]?.optJSONArray("results").objects()
    itunes.forEach { x ->
        val url = x.str("artworkUrl100").replaceFirst(Regex("""\d+x\d+(bb)?"""), "1200x1200$1")
        if (!url.startsWith("https://")) return@forEach
        val m = matchScore(
            base,
            x.str("trackName"),
            x.str("artistName"),
            x.str("collectionName"),
            x.optLong("trackTimeMillis") / 1000.0,
            x.str("releaseDate")
        )
        hits.add(CoverHit(url, m.score, m.overlap))
    }
    val deezer = answers.getOrNull(3)?.optJSONArray("data").objects() +
        answers[2]?.optJSONArray("data").objects()
    deezer.forEach { x ->
        val album = x.optJSONObject("album") ?: return@forEach
        val url = album.str("cover_xl").ifEmpty { album.str("cover_big") }
        if (!url.startsWith("https://")) return@forEach
        val m = matchScore(
            base,
            x.str("title"),
            x.optJSONObject("artist")?.str("name").orEmpty(),
            album.str("title"),
            x.optDouble("duration", 0.0),
            ""
        )
        hits.add(CoverHit(url, m.score, m.overlap))
    }
    hits
}

// ---------- Поиск слов ----------

private val angleTags = Regex("""<[^>]*>""")
private val squareTags = Regex("""\[[^\]]*\]""")
private val curlyTags = Regex("""\{[^}]*\}""")
private val partMarks = Regex(
    """^\s*(?:v\d+|bg|verse\s*\d*|chorus|bridge|intro|outro|hook|pre[- ]?chorus)\s*:\s*""",
    RegexOption.IGNORE_CASE
)

private fun cleanLyrics(raw: String): String = raw.lines()
    .map { line ->
        line.replace(angleTags, " ")
            .replace(squareTags, " ")
            .replace(curlyTags, " ")
            .replace(partMarks, "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
    }
    .filter { line -> line.any { it.isLetterOrDigit() } }
    .joinToString("\n")

private class LyricsSearch(val text: String, val online: Boolean)

private suspend fun findLyrics(base: MatchBase): LyricsSearch = withContext(Dispatchers.IO) {
    val title = stripFeat(base.title)
    val artist = realArtist(base)
    val album = realAlbum(base)
    val query = searchQuery(base)
    var found = ""
    var online = false

    fun textOf(x: JSONObject): String =
        cleanLyrics(x.str("plainLyrics").ifEmpty { x.str("syncedLyrics") })

    fun pickBest(array: JSONArray): JSONObject? = array.objects()
        .filter { it.str("plainLyrics").isNotEmpty() || it.str("syncedLyrics").isNotEmpty() }
        .map { x ->
            val duration = x.optDouble("duration", 0.0)
            val m = matchScore(
                base,
                x.str("trackName").ifEmpty { x.str("name") },
                x.str("artistName"),
                x.str("albumName"),
                duration,
                ""
            )
            val gap = if (base.seconds > 0 && duration > 0) abs(duration - base.seconds) else 999.0
            Triple(x, m, gap)
        }
        .filter { it.second.overlap >= 0.5 || it.second.score >= 55 }
        .sortedWith(
            compareByDescending<Triple<JSONObject, Score, Double>> { it.second.score }
                .thenBy { it.third }
        )
        .firstOrNull()?.first

    fun search(params: String) {
        val r = httpGet("https://lrclib.net/api/search?$params") ?: return
        if (!r.ok) return
        online = true
        val best = runCatching { pickBest(JSONArray(r.text())) }.getOrNull() ?: return
        found = textOf(best)
    }

    val pair = "track_name=${Uri.encode(title)}&artist_name=${Uri.encode(artist)}"

    if (artist.isNotEmpty() && title.isNotEmpty()) {
        var url = "https://lrclib.net/api/get?$pair"
        if (album.isNotEmpty()) url += "&album_name=${Uri.encode(album)}"
        if (base.seconds > 0) url += "&duration=${base.seconds.roundToInt()}"
        val r = httpGet(url)
        if (r != null && r.ok) {
            online = true
            runCatching { found = textOf(JSONObject(r.text())) }
        } else if (r?.code == 404) {
            online = true
        }
    }
    if (found.isEmpty() && artist.isNotEmpty() && title.isNotEmpty()) search(pair)
    if (found.isEmpty() && query.isNotEmpty()) search("q=${Uri.encode(query)}")
    if (found.isEmpty() && title.isNotEmpty() && artist.isNotEmpty()) search("q=${Uri.encode(title)}")
    if (found.isEmpty() && artist.isNotEmpty() && title.isNotEmpty()) {
        val r = httpGet("https://api.lyrics.ovh/v1/${Uri.encode(artist)}/${Uri.encode(title)}")
        if (r != null && r.ok) {
            online = true
            runCatching { found = JSONObject(r.text()).str("lyrics").trim() }
        } else if (r?.code == 404) {
            online = true
        }
    }
    LyricsSearch(found, online)
}

private enum class MenuSub { MAIN, VIEWS, INFO, PLAYLIST, DELETE, COVER, WORDS, WORDS_EDIT }

@Suppress("UNUSED_PARAMETER")
@Composable
fun TrackMenuCard(
    player: Player,
    viewMode: PlayerViewMode,
    rating: Int,
    formatText: String,
    durationText: String,
    onRatingChange: (Int) -> Unit,
    onViewModeChange: (PlayerViewMode) -> Unit,
    onOpenLyrics: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var sub by remember { mutableStateOf(MenuSub.MAIN) }
    val mediaId = player.currentMediaItem?.mediaId.orEmpty()
    val meta = player.mediaMetadata
    val track = remember(mediaId) { PlayerMenuActions.findTrack?.invoke(mediaId) }
    var savedTags by remember(mediaId) { mutableStateOf(TrackEdits.tags(context, mediaId)) }
    val title = (savedTags?.title ?: meta.title?.toString().orEmpty()).ifBlank { "Без названия" }
    val artist = (savedTags?.artist ?: meta.artist?.toString().orEmpty()).ifBlank { "Неизвестный исполнитель" }
    val album = (savedTags?.album ?: meta.albumTitle?.toString().orEmpty()).ifBlank { "Локальные" }
    val genre = savedTags?.genre ?: track?.genre.orEmpty()
    val year = savedTags?.year ?: track?.year.orEmpty()
    val ext = formatText.substringBefore(" ·").lowercase()

    var customCover by remember(mediaId) { mutableStateOf(PlayerMenuActions.getCustomCover(context, mediaId)) }
    fun applyCover(uri: Uri) {
        PlayerMenuActions.setCustomCover(context, mediaId, uri)
        customCover = uri
        applyToPlayer(player, mediaId, track, savedTags, uri)
        Toast.makeText(context, "Обложка изменена", Toast.LENGTH_SHORT).show()
    }

    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && mediaId.isNotBlank()) {
            // Копия в памяти приложения остаётся доступной после перезапуска
            val local = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()?.let { saveCoverBytes(context, mediaId, it) }
            if (local != null) {
                applyCover(local)
                sub = MenuSub.MAIN
            } else {
                Toast.makeText(context, "Не удалось открыть изображение", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // После перезапуска возвращает сохранённые теги и обложку в очередь плеера
    LaunchedEffect(mediaId, track) {
        applyToPlayer(player, mediaId, track, savedTags, customCover)
    }

    val scope = rememberCoroutineScope()
    var lyrics by remember(mediaId) { mutableStateOf(TrackEdits.lyrics(context, mediaId)) }
    var lyricsDraft by remember(mediaId) { mutableStateOf("") }
    var searching by remember(mediaId) { mutableStateOf(false) }

    fun matchBase() = MatchBase(
        title = title,
        artist = artist,
        album = album,
        folder = track?.folder.orEmpty(),
        seconds = (track?.durationMs ?: 0L) / 1000.0,
        year = year
    )

    val screenHeight = LocalConfiguration.current.screenHeightDp
    var playlists by remember { mutableStateOf(PlaylistPrefs.load(context)) }
    var newPlaylistName by remember { mutableStateOf("") }

    Box(
        Modifier.fillMaxSize()
            .background(Color(0xAA000000))
            .pointerInput(Unit) { detectTapGestures { onClose() } }
            .imePadding()
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        val cardShape = RoundedCornerShape(24.dp)
        Column(
            Modifier.fillMaxWidth()
                .heightIn(max = (screenHeight * 0.88f).dp)
                .clip(cardShape)
                .background(Color(0xFF0A0A0C))
                .border(1.dp, Color(0xFF2B2B2F), cardShape)
                .pointerInput(Unit) { detectTapGestures { } }
                .verticalScroll(rememberScrollState())
                .padding(14.dp)
        ) {
            when (sub) {
                MenuSub.MAIN -> {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // .tm-head img: 76x76, скругление 14
                        Box(
                            Modifier.size(76.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF333333))
                        ) {
                            AsyncImage(
                                model = customCover ?: meta.artworkUri,
                                contentDescription = "Обложка",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                title,
                                color = Color(0xFFECEAE4),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "$artist - $album",
                                color = Color(0xFFB5B4AE),
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "$durationText | $ext",
                                color = Color(0xFF888888),
                                fontSize = 12.sp
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RatingPill(rating >= 4, IconLike, rotate = false) {
                                    onRatingChange(if (rating >= 4) 0 else 5)
                                }
                                RatingPill(rating == 1, IconDislike, rotate = true) {
                                    onRatingChange(if (rating == 1) 0 else 1)
                                }
                                Spacer(Modifier.weight(1f))
                                Row(
                                    Modifier.clip(RoundedCornerShape(99.dp))
                                        .border(1.dp, Color(0xFF555555), RoundedCornerShape(99.dp))
                                        .clickable { sub = MenuSub.VIEWS }
                                        .padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    DuoIcon(Icon3dViews, size = 16.dp)
                                    Text(
                                        "3D Виды",
                                        color = Color(0xFFECEAE4),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        Modifier.padding(vertical = 12.dp),
                        color = Color(0xFF28282C)
                    )

                    MenuGridRow(
                        IconDel, "Удалить",
                        IconFolder, "Папка",
                        onLeft = { sub = MenuSub.DELETE },
                        onRight = {
                            onClose()
                            PlayerMenuActions.onNavigateLibrary?.invoke("folders", track?.folder)
                        }
                    )
                    MenuGridRow(
                        IconPlaylist, "Плейлист",
                        IconCover, "Обложка",
                        onLeft = {
                            playlists = PlaylistPrefs.load(context)
                            sub = MenuSub.PLAYLIST
                        },
                        onRight = { sub = MenuSub.COVER }
                    )
                    MenuGridRow(
                        IconInfo, "Инфо/теги",
                        IconShare, "Поделиться",
                        onLeft = { sub = MenuSub.INFO },
                        onRight = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "$artist — $title")
                            }
                            context.startActivity(Intent.createChooser(share, "Поделиться"))
                            onClose()
                        }
                    )
                    MenuGridRow(
                        IconWords, "Слова",
                        IconGenre, "Жанр",
                        onLeft = { sub = MenuSub.WORDS },
                        onRight = {
                            onClose()
                            PlayerMenuActions.onNavigateLibrary?.invoke("genres", track?.genre)
                        }
                    )

                    HorizontalDivider(
                        Modifier.padding(vertical = 8.dp),
                        color = Color(0xFF28282C)
                    )

                    MenuGridRow(
                        IconArtist, "Исполн.",
                        IconAlbum, "Альбом",
                        onLeft = {
                            onClose()
                            PlayerMenuActions.onNavigateLibrary?.invoke("artists", track?.artist ?: artist)
                        },
                        onRight = {
                            onClose()
                            PlayerMenuActions.onNavigateLibrary?.invoke("albums", track?.album ?: album)
                        }
                    )
                }

                MenuSub.VIEWS -> {
                    Text(
                        "3D Виды",
                        color = Color(0xFFECEAE4),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    PlayerViewMode.entries.forEach { mode ->
                        val active = mode == viewMode
                        val optShape = RoundedCornerShape(14.dp)
                        Row(
                            Modifier.fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .clip(optShape)
                                .background(if (active) Color(0xFF262629) else Color(0xFF141417))
                                .clickable {
                                    onViewModeChange(mode)
                                    onClose()
                                }
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                Modifier.size(18.dp)
                                    .border(
                                        2.dp,
                                        if (active) Color(0xFFECEAE4) else Color(0xFF666666),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (active) {
                                    Box(
                                        Modifier.size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFECEAE4))
                                    )
                                }
                            }
                            Text(mode.label, color = Color(0xFFECEAE4), fontSize = 15.sp)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    BackButton { sub = MenuSub.MAIN }
                }

                MenuSub.INFO -> {
                    var fTitle by remember(mediaId) { mutableStateOf(title) }
                    var fArtist by remember(mediaId) { mutableStateOf(artist) }
                    var fAlbum by remember(mediaId) { mutableStateOf(album) }
                    var fGenre by remember(mediaId) { mutableStateOf(genre) }
                    var fYear by remember(mediaId) { mutableStateOf(year) }
                    val sizeBytes = remember(mediaId) {
                        track?.uri?.let { uri ->
                            runCatching {
                                context.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize }
                            }.getOrNull()
                        } ?: 0L
                    }

                    MenuTitle("О треке")
                    TagField("Название", fTitle) { fTitle = it }
                    TagField("Исполнитель", fArtist) { fArtist = it }
                    TagField("Альбом", fAlbum) { fAlbum = it }
                    TagField("Жанр", fGenre) { fGenre = it }
                    TagField("Год", fYear) { fYear = it }

                    val sizeText = if (sizeBytes > 0) {
                        " · " + String.format(java.util.Locale.US, "%.1f", sizeBytes / 1048576.0) + " МБ"
                    } else ""
                    Text(
                        "$formatText · $durationText$sizeText\nПапка: ${track?.folder.orEmpty()}",
                        color = Color(0xFF999999),
                        fontSize = 13.sp
                    )
                    MenuButtons(
                        leftLabel = "Отмена",
                        onLeft = { sub = MenuSub.MAIN },
                        rightLabel = "Изменить",
                        onRight = {
                            // Пустое поле оставляет прежнее значение, как в HTML
                            val tags = TrackTags(
                                title = fTitle.trim().ifEmpty { title },
                                artist = fArtist.trim().ifEmpty { artist },
                                album = fAlbum.trim().ifEmpty { album },
                                genre = fGenre.trim().ifEmpty { genre },
                                year = fYear.trim().ifEmpty { year }
                            )
                            TrackEdits.saveTags(context, mediaId, tags)
                            savedTags = tags
                            applyToPlayer(player, mediaId, track, tags, customCover)
                            sub = MenuSub.MAIN
                            Toast.makeText(context, "Сохранено", Toast.LENGTH_SHORT).show()
                        }
                    )
                }

                MenuSub.COVER -> {
                    val found by produceState<List<String>?>(null, mediaId) {
                        value = searchCovers(matchBase())
                    }

                    MenuTitle("Обложка")
                    MenuButton(
                        "Из галереи",
                        Modifier.fillMaxWidth().padding(bottom = 8.dp)
                    ) { coverPicker.launch("image/*") }

                    val list = found
                    if (list.isNullOrEmpty()) {
                        Box(
                            Modifier.fillMaxWidth().heightIn(min = 120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (list == null) "Ищем обложки…"
                                else "Ничего не найдено. Проверьте интернет",
                                color = Color(0xFF999999),
                                fontSize = 16.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            list.chunked(3).forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    row.forEach { url ->
                                        CoverTile(url, Modifier.weight(1f)) { bytes ->
                                            val local = saveCoverBytes(context, mediaId, bytes)
                                            if (local != null) {
                                                applyCover(local)
                                                sub = MenuSub.MAIN
                                            }
                                        }
                                    }
                                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                    MenuButton(
                        "Назад",
                        Modifier.fillMaxWidth().padding(top = 14.dp)
                    ) { sub = MenuSub.MAIN }
                }

                MenuSub.WORDS -> {
                    MenuTitle("Слова")
                    Column(
                        Modifier.fillMaxWidth()
                            .heightIn(
                                min = (screenHeight * 0.20f).dp,
                                max = (screenHeight * 0.42f).dp
                            )
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            if (lyrics.isNotEmpty()) cleanLyrics(lyrics) else "Слов пока нет",
                            color = Color.White,
                            fontSize = 16.sp,
                            lineHeight = 27.2.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    MenuButton(
                        if (searching) "Ищем…" else "Искать в интернете",
                        Modifier.fillMaxWidth().alpha(if (searching) 0.6f else 1f),
                        background = Color(0xFFECEAE4),
                        textColor = Color.Black,
                        enabled = !searching
                    ) {
                        val id = mediaId
                        val base = matchBase()
                        searching = true
                        scope.launch {
                            val result = findLyrics(base)
                            if (result.text.isNotEmpty()) {
                                TrackEdits.saveLyrics(context, id, result.text)
                                lyrics = result.text
                            }
                            searching = false
                            val message = when {
                                result.text.isNotEmpty() -> "Слова найдены"
                                !result.online -> "Нет связи с сервисом слов"
                                else -> "Слова не найдены"
                            }
                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                        }
                    }
                    MenuButtons(
                        leftLabel = "Назад",
                        onLeft = { sub = MenuSub.MAIN },
                        rightLabel = if (lyrics.isNotEmpty()) "Изменить" else "Добавить слова",
                        onRight = {
                            lyricsDraft = lyrics
                            sub = MenuSub.WORDS_EDIT
                        }
                    )
                }

                MenuSub.WORDS_EDIT -> {
                    MenuTitle("Слова")
                    MenuInput(
                        value = lyricsDraft,
                        onValueChange = { lyricsDraft = it },
                        placeholder = "Введите или вставьте слова",
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth().height((screenHeight * 0.40f).dp)
                    )
                    MenuButtons(
                        leftLabel = "Отмена",
                        onLeft = { sub = MenuSub.WORDS },
                        rightLabel = "Сохранить",
                        onRight = {
                            lyrics = lyricsDraft.trim()
                            TrackEdits.saveLyrics(context, mediaId, lyrics)
                            sub = MenuSub.WORDS
                            Toast.makeText(context, "Сохранено", Toast.LENGTH_SHORT).show()
                        }
                    )
                }

                MenuSub.PLAYLIST -> {
                    Text(
                        "Плейлист",
                        color = Color(0xFFECEAE4),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF17171B))
                                .border(1.dp, Color(0xFF2D2D33), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 11.dp)
                        ) {
                            if (newPlaylistName.isEmpty()) {
                                Text("Новый плейлист", color = Color(0xFF66666A), fontSize = 14.sp)
                            }
                            BasicTextField(
                                value = newPlaylistName,
                                onValueChange = { newPlaylistName = it },
                                singleLine = true,
                                textStyle = TextStyle(color = Color(0xFFECEAE4), fontSize = 14.sp),
                                cursorBrush = SolidColor(Color(0xFFECEAE4)),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Box(
                            Modifier.clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFECEAE4))
                                .clickable {
                                    val name = newPlaylistName.trim()
                                    if (name.isNotEmpty()) {
                                        val next = LinkedHashMap(playlists)
                                        val list = next.getOrPut(name) { mutableListOf() }.toMutableList()
                                        if (mediaId.isNotBlank() && mediaId !in list) list.add(mediaId)
                                        next[name] = list
                                        PlaylistPrefs.save(context, next)
                                        playlists = next
                                        newPlaylistName = ""
                                        Toast.makeText(context, "Добавлено в «$name»", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                        ) {
                            Text("Создать", color = Color.Black, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (playlists.isEmpty()) {
                        Text(
                            "Плейлистов пока нет",
                            color = Color(0xFF77777C),
                            fontSize = 13.5.sp,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        Column(
                            Modifier.fillMaxWidth()
                                .heightIn(max = 220.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            playlists.forEach { (name, ids) ->
                                val added = mediaId in ids
                                Row(
                                    Modifier.fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (added) Color.White.copy(0.10f) else Color(0xFF141418))
                                        .clickable {
                                            if (mediaId.isBlank()) return@clickable
                                            val next = LinkedHashMap(playlists)
                                            val updated = ids.toMutableList()
                                            if (added) {
                                                updated.remove(mediaId)
                                                Toast.makeText(context, "Удалено из «$name»", Toast.LENGTH_SHORT).show()
                                            } else {
                                                updated.add(mediaId)
                                                Toast.makeText(context, "Добавлено в «$name»", Toast.LENGTH_SHORT).show()
                                            }
                                            next[name] = updated
                                            PlaylistPrefs.save(context, next)
                                            playlists = next
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(name, color = Color(0xFFECEAE4), fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${ids.size} треков", color = Color(0xFF888888), fontSize = 12.sp)
                                    }
                                    Text(
                                        if (added) "✓" else "+",
                                        color = if (added) Color(0xFF65B878) else Color(0xFF99999E),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    BackButton { sub = MenuSub.MAIN }
                }

                MenuSub.DELETE -> {
                    Text(
                        "Удалить трек?",
                        color = Color(0xFFECEAE4),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Text(
                        "$title — $artist",
                        color = Color(0xFFB5B4AE),
                        fontSize = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            Modifier.weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF1C1C1F))
                                .clickable { sub = MenuSub.MAIN }
                                .padding(vertical = 13.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Отмена", color = Color(0xFFECEAE4), fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Box(
                            Modifier.weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF3B1E20))
                                .border(1.dp, Color(0xFFD95F5F).copy(0.45f), RoundedCornerShape(14.dp))
                                .clickable {
                                    onClose()
                                    if (mediaId.isNotBlank()) {
                                        PlayerMenuActions.onDeleteTrack?.invoke(mediaId)
                                    }
                                }
                                .padding(vertical = 13.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Удалить", color = Color(0xFFFF8A8A), fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackButton(onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF1C1C1F))
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "Назад",
            color = Color(0xFFECEAE4),
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun RatingPill(
    active: Boolean,
    shapes: List<Shape>,
    rotate: Boolean,
    onClick: () -> Unit
) {
    val pill = RoundedCornerShape(99.dp)
    Box(
        Modifier.clip(pill)
            .background(if (active) Color(0xFFECEAE4) else Color.Transparent)
            .border(1.dp, if (active) Color(0xFFECEAE4) else Color(0xFF444448), pill)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        DuoIcon(shapes, size = 18.dp, rotate180 = rotate)
    }
}

@Composable
private fun MenuGridRow(
    leftIcon: List<Shape>,
    leftLabel: String,
    rightIcon: List<Shape>,
    rightLabel: String,
    onLeft: () -> Unit,
    onRight: () -> Unit
) {
    Row(Modifier.fillMaxWidth()) {
        Row(
            Modifier.weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onLeft)
                .padding(horizontal = 4.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DuoIcon(leftIcon, size = 21.dp)
            Text(leftLabel, color = Color(0xFFECEAE4), fontSize = 14.sp, maxLines = 1)
        }
        Row(
            Modifier.weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onRight)
                .padding(horizontal = 4.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DuoIcon(rightIcon, size = 21.dp)
            Text(rightLabel, color = Color(0xFFECEAE4), fontSize = 14.sp, maxLines = 1)
        }
    }
}

@Composable
private fun MenuTitle(text: String) {
    Text(
        text,
        color = Color.White,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 14.dp)
    )
}

@Composable
private fun MenuButton(
    label: String,
    modifier: Modifier = Modifier,
    background: Color = Color(0xFF1C1C1C),
    textColor: Color = Color.White,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Box(
        modifier.clip(RoundedCornerShape(14.dp))
            .background(background)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = textColor,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MenuButtons(
    leftLabel: String,
    onLeft: () -> Unit,
    rightLabel: String,
    onRight: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(top = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MenuButton(leftLabel, Modifier.weight(1f), onClick = onLeft)
        MenuButton(rightLabel, Modifier.weight(1f), onClick = onRight)
    }
}

@Composable
private fun MenuInput(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true
) {
    val shape = RoundedCornerShape(12.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = singleLine,
        textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
        cursorBrush = SolidColor(Color.White),
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF0D0D0D))
            .border(1.dp, Color(0xFF444444), shape),
        decorationBox = { field ->
            Box(Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                if (value.isEmpty()) {
                    Text(placeholder, color = Color(0xFF777777), fontSize = 15.sp)
                }
                field()
            }
        }
    )
}

@Composable
private fun TagField(label: String, value: String, onValueChange: (String) -> Unit) {
    Column(Modifier.padding(bottom = 8.dp)) {
        Text(label, color = Color(0xFF999999), fontSize = 12.sp)
        MenuInput(value, onValueChange, Modifier.fillMaxWidth())
    }
}

private class CoverImage(val bytes: ByteArray, val preview: Bitmap, val size: String)

@Composable
private fun CoverTile(url: String, modifier: Modifier, onPick: (ByteArray) -> Unit) {
    val image by produceState<CoverImage?>(null, url) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bytes = httpGet(url)?.body ?: return@runCatching null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                val options = BitmapFactory.Options().apply {
                    inSampleSize = max(1, bounds.outWidth / 400)
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.let {
                    CoverImage(bytes, it, "${bounds.outWidth}×${bounds.outHeight}")
                }
            }.getOrNull()
        }
    }
    Box(
        modifier.aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF1C1C1C))
            .clickable { image?.let { onPick(it.bytes) } }
    ) {
        image?.let {
            Image(
                bitmap = it.preview.asImageBitmap(),
                contentDescription = "Вариант обложки",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Text(
                it.size,
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 12.sp,
                modifier = Modifier.align(Alignment.BottomEnd)
                    .padding(end = 5.dp, bottom = 5.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xB8000000))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            )
        }
    }
}
