package com.enmusic.app.ui.library

import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.LruCache
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import coil3.compose.AsyncImage
import com.enmusic.app.NavOverlay
import com.enmusic.app.data.Track
import com.enmusic.app.data.TrackRepository
import com.enmusic.app.playback.PlaybackService
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private val TextPrimary = Color(0xFFECEAE4)
private val TextSecondary = Color(0xFF9C9B95)
private val TextMuted = Color(0xFF6E6D68)
private val Accent = Color(0xFFD4CBB8)
private val EdgeSoft = Color.White.copy(alpha = 0.08f)

private val SpineThemes = listOf(
    Color(0xFF8FC4EE), Color(0xFFE9E2D6), Color(0xFFF2180C), Color(0xFF6A2C91),
    Color(0xFFF59A2C), Color(0xFFF58FAE), Color(0xFFF3E58A)
)

private val AudioExtensions = setOf("mp3", "flac", "wav", "m4a", "aac", "ogg", "opus", "wma", "aiff", "ape", "alac")

private const val NoteStem = "M9 17.5V6.5l10-2v11"
private const val NoteHeads = "M4.6 17.5a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0ZM14.6 15.5a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0Z"
private const val NotePath = NoteStem + NoteHeads
private const val GroupPath = "M3.5 7.5a2 2 0 0 1 2-2h4l2 2h7a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-13a2 2 0 0 1-2-2v-10Z"
private const val FoldersPath = "M4 6.5a1.5 1.5 0 0 1 1.5-1.5h3l1.5 1.5h5a1.5 1.5 0 0 1 1.5 1.5v5a1.5 1.5 0 0 1-1.5 1.5h-9.5A1.5 1.5 0 0 1 4 13V6.5ZM8 17v1.5a1.5 1.5 0 0 0 1.5 1.5H19a1.5 1.5 0 0 0 1.5-1.5V12"
private const val RescanPath = "M20 11a8 8 0 0 0-14.3-4.9L4 8M4 4v4h4M4 13a8 8 0 0 0 14.3 4.9L20 16M20 20v-4h-4"
private const val ListOptionsPath = "M4 7h7M4 12h5M4 17h7M14.2 12a2.3 2.3 0 1 0 4.6 0a2.3 2.3 0 1 0 -4.6 0ZM16.5 7.5v1.3M16.5 15.2v1.3M12.5 12h1.2M19.3 12h1.2"
private const val PlusPath = "M12 5v14M5 12h14"
private const val CheckPath = "m5 12 4.5 4.5L19 7"

private enum class ListMode(val label: String, val columns: Int) {
    GRID_SMALL("Картинки - мельче", 3),
    GRID("Картинки", 2),
    COMPACT("Список - компактно", 1),
    LIST("Список", 1)
}

private enum class TrackViewMode(val label: String) {
    LIST("Список"),
    SHELF_3D("Кассеты 3D")
}

private enum class SheetKind { MAIN, FOLDERS, LIST_OPTIONS, VIEWS }

private data class FileMeta(val ext: String, val path: String)

private data class AudioInfo(val sampleRate: Int, val bitDepth: Int)

private class CoverArt(val bitmap: Bitmap?, val color: Color?)

/* ---------- State that must survive tab switches ---------- */

private object LibraryNav {
    var category: String? = null
    var group: String? = null
    var target: String? = null
    var alive = 0
}

private object LibraryData {
    var sourceOfScan by mutableStateOf<List<Track>?>(null)
    var scanned by mutableStateOf<List<Track>?>(null)
    var loading by mutableStateOf<String?>(null)
    var toast by mutableStateOf<String?>(null)
    var toastId by mutableIntStateOf(0)
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    fun show(message: String) {
        toast = message
        toastId++
    }
}

/* Play counts, recent order and the current queue, read through a second MediaController */
private object LibraryPlayback {
    var currentId by mutableStateOf<String?>(null)
    var isPlaying by mutableStateOf(false)
    var queueIds by mutableStateOf<List<String>>(emptyList())
    var statsVersion by mutableIntStateOf(0)
    private var owner: ComponentActivity? = null

    fun attach(activity: ComponentActivity) {
        if (owner === activity) return
        owner = activity
        val app = activity.applicationContext
        val stats = app.getSharedPreferences("enmusic_stats", Context.MODE_PRIVATE)
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        activity.lifecycle.addObserver(LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_DESTROY) {
                MediaController.releaseFuture(future)
                if (owner === activity) owner = null
            }
        })
        future.addListener({
            val player = runCatching { future.get() }.getOrNull()
            if (player != null) {
                fun sync() {
                    currentId = player.currentMediaItem?.mediaId
                    isPlaying = player.isPlaying
                    queueIds = (0 until player.mediaItemCount).map { player.getMediaItemAt(it).mediaId }
                }
                sync()
                player.addListener(object : Player.Listener {
                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        val id = mediaItem?.mediaId ?: return
                        val order = stats.getInt("order", 0) + 1
                        stats.edit()
                            .putInt("order", order)
                            .putInt("count_$id", stats.getInt("count_$id", 0) + 1)
                            .putInt("recent_$id", order)
                            .apply()
                        statsVersion++
                    }

                    override fun onEvents(player: Player, events: Player.Events) = sync()
                })
            }
        }, ContextCompat.getMainExecutor(app))
    }
}

/* ---------- Data helpers ---------- */

private fun artworkUriFor(albumId: Long): Uri =
    ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId)

private fun loadPlaylists(context: Context): LinkedHashMap<String, List<String>> {
    val result = linkedMapOf<String, List<String>>()
    val raw = context.getSharedPreferences("enmusic_playlists", Context.MODE_PRIVATE)
        .getString("data", null) ?: return result
    runCatching {
        val obj = JSONObject(raw)
        for (name in obj.keys()) {
            val array = obj.optJSONArray(name)
            result[name] = if (array == null) emptyList() else List(array.length()) { array.getString(it) }
        }
    }
    return result
}

private fun queryFileMeta(context: Context): Map<Long, FileMeta> {
    val result = HashMap<Long, FileMeta>()
    runCatching {
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            arrayOf("_id", "_display_name", "_data"),
            null, null, null
        )?.use { c ->
            while (c.moveToNext()) {
                val name = c.getString(1).orEmpty()
                result[c.getLong(0)] = FileMeta(
                    ext = name.substringAfterLast('.', "").uppercase().ifEmpty { "AUDIO" },
                    path = c.getString(2).orEmpty()
                )
            }
        }
    }
    return result
}

private val audioInfoCache = ConcurrentHashMap<Long, AudioInfo>()
private val audioInfoMissing = ConcurrentHashMap.newKeySet<Long>()

private fun readAudioInfo(context: Context, track: Track): AudioInfo? {
    audioInfoCache[track.id]?.let { return it }
    if (track.id in audioInfoMissing) return null
    val info = runCatching {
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
                read >= 42 && magic == "fLaC" && (u(4) and 0x7F) == 0 -> AudioInfo(
                    sampleRate = (u(18) shl 12) or (u(19) shl 4) or (u(20) shr 4),
                    bitDepth = (((u(20) and 1) shl 4) or (u(21) shr 4)) + 1
                )
                read >= 44 && magic == "RIFF" && String(b, 8, 4, Charsets.US_ASCII) == "WAVE" -> AudioInfo(
                    sampleRate = u(24) or (u(25) shl 8) or (u(26) shl 16) or (u(27) shl 24),
                    bitDepth = u(34) or (u(35) shl 8)
                )
                else -> null
            }
            parsed?.takeIf { it.sampleRate >= 8000 && it.bitDepth >= 8 }
        }
    }.getOrNull()
    if (info != null) audioInfoCache[track.id] = info else audioInfoMissing.add(track.id)
    return info
}

private fun formatKhz(hz: Int): String =
    if (hz % 1000 == 0) "${hz / 1000} кГц"
    else "${String.format(java.util.Locale.US, "%.1f", hz / 1000f).replace('.', ',')} кГц"

private fun formatDuration(ms: Long): String {
    val seconds = ms / 1000
    return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}

private val coverCache = LruCache<Long, CoverArt>(32)

private fun loadCover(context: Context, albumId: Long): CoverArt {
    coverCache.get(albumId)?.let { return it }
    val bitmap = runCatching {
        val uri = artworkUriFor(albumId)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val options = BitmapFactory.Options().apply {
            inSampleSize = 1
            while (max(bounds.outWidth, bounds.outHeight) / (inSampleSize * 2) >= 480) inSampleSize *= 2
        }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }.getOrNull()
    val art = CoverArt(bitmap, bitmap?.let { dominantColor(it) })
    coverCache.put(albumId, art)
    return art
}

private fun dominantColor(source: Bitmap): Color {
    val small = Bitmap.createScaledBitmap(source, 24, 24, true)
    val pixels = IntArray(24 * 24)
    small.getPixels(pixels, 0, 24, 0, 0, 24, 24)
    var best = Triple(190, 184, 172)
    var bestScore = -1f
    var sumR = 0
    var sumG = 0
    var sumB = 0
    var count = 0
    for (p in pixels) {
        if ((p ushr 24) < 180) continue
        val r = (p shr 16) and 0xFF
        val g = (p shr 8) and 0xFF
        val b = p and 0xFF
        sumR += r
        sumG += g
        sumB += b
        count++
        val hi = maxOf(r, g, b)
        val lo = minOf(r, g, b)
        val sat = if (hi == 0) 0f else (hi - lo).toFloat() / hi
        val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
        val score = sat * 2.2f + (1f - abs(lum - 0.52f)) * 0.6f
        if (score > bestScore && lum > 0.10f && lum < 0.92f) {
            bestScore = score
            best = Triple(r, g, b)
        }
    }
    if (bestScore < 0.15f && count > 0) best = Triple(sumR / count, sumG / count, sumB / count)
    return Color(best.first, best.second, best.third)
}

private fun mix(color: Color, amount: Float, other: Color) = Color(
    red = color.red * amount + other.red * (1f - amount),
    green = color.green * amount + other.green * (1f - amount),
    blue = color.blue * amount + other.blue * (1f - amount)
)

private fun cssGradient(angle: Float, vararg stops: Pair<Float, Color>): Brush = object : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val rad = Math.toRadians(angle.toDouble())
        val dx = sin(rad).toFloat()
        val dy = -cos(rad).toFloat()
        val half = (abs(size.width * dx) + abs(size.height * dy)) / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        return LinearGradientShader(
            from = Offset(center.x - dx * half, center.y - dy * half),
            to = Offset(center.x + dx * half, center.y + dy * half),
            colors = stops.map { it.second },
            colorStops = stops.map { it.first }
        )
    }
}

/* ---------- Media scanning ---------- */

private fun audioFilesIn(dir: File): List<String> = runCatching {
    dir.walkTopDown()
        .filter { it.isFile && it.extension.lowercase() in AudioExtensions }
        .map { it.absolutePath }
        .toList()
}.getOrDefault(emptyList())

private fun documentPath(uri: Uri, tree: Boolean): String? = runCatching {
    val id = if (tree) DocumentsContract.getTreeDocumentId(uri) else DocumentsContract.getDocumentId(uri)
    val volume = id.substringBefore(':')
    val rest = id.substringAfter(':', "")
    when {
        volume == "raw" -> rest
        uri.authority != "com.android.externalstorage.documents" -> null
        volume == "primary" -> File(Environment.getExternalStorageDirectory(), rest).absolutePath
        else -> "/storage/$volume/$rest"
    }
}.getOrNull()

private suspend fun scanFiles(context: Context, paths: List<String>) {
    if (paths.isEmpty()) return
    val done = AtomicInteger(0)
    MediaScannerConnection.scanFile(context, paths.toTypedArray(), null) { _, _ -> done.incrementAndGet() }
    var waited = 0
    while (done.get() < paths.size && waited < 60_000) {
        LibraryData.loading = "Сканирование ${done.get() * 100 / paths.size}%"
        delay(50)
        waited += 50
    }
}

private fun rescan(context: Context, source: List<Track>, knownPaths: List<String>) {
    if (LibraryData.loading != null) return
    LibraryData.loading = "Сканирование 0%"
    LibraryData.scope.launch {
        try {
            val paths = withContext(Dispatchers.IO) {
                val dirs = knownPaths.mapNotNull { File(it).parentFile }.toMutableSet()
                dirs += Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
                dirs += Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                (dirs.flatMap { audioFilesIn(it) } + knownPaths).distinct()
            }
            scanFiles(context, paths)
            val fresh = TrackRepository(context).loadTracks()
            audioInfoMissing.clear()
            coverCache.evictAll()
            LibraryData.scanned = fresh
            LibraryData.sourceOfScan = source
            LibraryData.show(if (fresh.isEmpty()) "пусто" else "Найдено треков: ${fresh.size}")
        } finally {
            LibraryData.loading = null
        }
    }
}

private fun importFromDevice(
    context: Context,
    source: List<Track>,
    uris: List<Uri>,
    tree: Boolean,
    onFolders: (Set<String>) -> Unit
) {
    if (uris.isEmpty() || LibraryData.loading != null) return
    LibraryData.loading = "Загрузка 0%"
    LibraryData.scope.launch {
        try {
            val paths = withContext(Dispatchers.IO) {
                uris.mapNotNull { documentPath(it, tree) }
                    .flatMap { if (tree) audioFilesIn(File(it)) else listOf(it) }
            }
            scanFiles(context, paths)
            val fresh = TrackRepository(context).loadTracks()
            val mediaIds = uris.filter { it.authority == "com.android.providers.media.documents" }
                .mapNotNull { runCatching { DocumentsContract.getDocumentId(it).substringAfter(':').toLong() }.getOrNull() }
                .toSet()
            val folders = paths.mapNotNull { File(it).parentFile?.name }.toMutableSet()
            fresh.filter { it.id in mediaIds }.forEach { folders += it.folder }
            val total = paths.size + mediaIds.size
            LibraryData.scanned = fresh
            LibraryData.sourceOfScan = source
            onFolders(folders)
            LibraryData.show(if (total == 0) "Аудиофайлы не найдены" else "Добавлено: $total трек.")
        } finally {
            LibraryData.loading = null
        }
    }
}

/* ---------- Screen ---------- */

@Composable
fun LibraryScreen(
    tracks: List<Track>,
    queueEmpty: Boolean,
    initialCategoryId: String? = null,
    initialGroupName: String? = null,
    onPlay: (List<Track>, Int) -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val prefs = remember { context.getSharedPreferences("enmusic_lib_prefs", Context.MODE_PRIVATE) }

    DisposableEffect(context) {
        (context as? ComponentActivity)?.let { LibraryPlayback.attach(it) }
        onDispose { }
    }

    var visibleIds by remember {
        mutableStateOf<Set<String>>(prefs.getStringSet("visible", null)?.toSet() ?: DefaultVisible)
    }
    var disabledFolders by remember {
        mutableStateOf<Set<String>>(prefs.getStringSet("disabledFolders", null)?.toSet() ?: emptySet())
    }
    var listMode by remember {
        val fallback = if (prefs.getBoolean("compact", false)) ListMode.COMPACT else ListMode.LIST
        val saved = prefs.getString("viewMode", null)
        mutableStateOf(ListMode.entries.firstOrNull { it.name == saved } ?: fallback)
    }
    var trackViewMode by remember {
        val saved = prefs.getString("trackView", null)
        mutableStateOf(TrackViewMode.entries.firstOrNull { it.name == saved } ?: TrackViewMode.LIST)
    }
    var sheet by remember { mutableStateOf<SheetKind?>(null) }

    /* Tapping the active "Library" tab recreates this screen: go one level up, as in the prototype */
    val start = remember(initialCategoryId, initialGroupName) {
        val target = initialCategoryId?.let { "$it|${initialGroupName.orEmpty()}" }
        val reselected = LibraryNav.alive > 0
        val state = when {
            target != null && (reselected || target != LibraryNav.target) ->
                initialCategoryId to initialGroupName?.takeIf { it.isNotBlank() }
            reselected && LibraryNav.group != null -> LibraryNav.category to null
            reselected -> null to null
            else -> LibraryNav.category to LibraryNav.group
        }
        LibraryNav.target = target
        state
    }
    var category by remember(start) { mutableStateOf(Categories.firstOrNull { it.id == start.first }) }
    var group by remember(start) { mutableStateOf(start.second) }

    DisposableEffect(Unit) {
        LibraryNav.alive++
        onDispose { LibraryNav.alive-- }
    }
    LibraryNav.category = category?.id
    LibraryNav.group = group

    val source = if (LibraryData.sourceOfScan === tracks) LibraryData.scanned ?: tracks else tracks
    val fileMeta by produceState<Map<Long, FileMeta>>(emptyMap(), source) {
        value = withContext(Dispatchers.IO) { queryFileMeta(appContext) }
    }

    val pool = remember(source, disabledFolders) {
        source.filter { it.folder !in disabledFolders }.sortedBy { it.title.lowercase() }
    }
    val byId = remember(pool) { pool.associateBy { it.id.toString() } }

    val statsVersion = LibraryPlayback.statsVersion
    val queueIds = LibraryPlayback.queueIds

    val visibleCategories = remember(visibleIds) { Categories.filter { it.id in visibleIds } }

    val groups: List<Pair<String, List<Track>>>? = remember(category, pool, fileMeta) {
        fun grouped(key: (Track) -> String) = pool.groupBy(key).toList()
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.first })
        when (category?.id) {
            "folders" -> grouped { it.folder }
            "folders_tree" -> grouped { t ->
                fileMeta[t.id]?.path
                    ?.substringBeforeLast('/', "")
                    ?.removePrefix(Environment.getExternalStorageDirectory().absolutePath)
                    ?.trim('/')
                    ?.takeIf { it.isNotEmpty() } ?: t.folder
            }
            "albums" -> grouped { it.album }
            "artists" -> grouped { it.artist }
            "album_artists" -> grouped { it.albumArtist }
            "albums_by_artist" -> grouped { "${it.albumArtist} — ${it.album}" }
            "genres" -> grouped { it.genre }
            "years" -> grouped { it.year }.reversed()
            "composers" -> grouped { it.composer }
            "playlists" -> loadPlaylists(context).map { (name, ids) -> name to ids.mapNotNull { byId[it] }.distinct() }
            else -> null
        }
    }
    val resolvedGroup = remember(group, groups) {
        groups?.firstOrNull { it.first.equals(group, ignoreCase = true) }
    }

    val list: List<Track> = remember(category, group, resolvedGroup, pool, queueIds, statsVersion) {
        val stats = appContext.getSharedPreferences("enmusic_stats", Context.MODE_PRIVATE)
        val ratings = appContext.getSharedPreferences("enmusic_ratings", Context.MODE_PRIVATE)
        fun count(t: Track) = stats.getInt("count_${t.id}", 0)
        fun recent(t: Track) = stats.getInt("recent_${t.id}", 0)
        fun rating(t: Track) = ratings.getInt(t.id.toString(), 0)
        fun seconds(t: Track) = (t.durationMs / 1000.0).roundToInt()
        when {
            group != null -> resolvedGroup?.second.orEmpty()
            else -> when (category?.id) {
                "all" -> pool
                "queue" -> queueIds.mapNotNull { byId[it] }.distinct()
                "most_played" -> pool.sortedByDescending { count(it) }
                "high_rated" -> pool.filter { rating(it) >= 4 }.sortedByDescending { rating(it) }
                "low_rated" -> pool.filter { rating(it) in 1..2 }.sortedBy { rating(it) }
                "recently_played" -> pool.filter { recent(it) > 0 }.sortedByDescending { recent(it) }
                "recently_added" -> pool.sortedByDescending { it.dateAdded }
                "long" -> pool.filter { seconds(it) > 300 }.sortedByDescending { seconds(it) }
                else -> emptyList()
            }
        }
    }

    val isTracksScreen = category != null && (groups == null || resolvedGroup != null)

    BackHandler(sheet != null || category != null) {
        when {
            sheet != null -> sheet = null
            group != null -> group = null
            else -> category = null
        }
    }

    val filesPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        importFromDevice(appContext, tracks, uris, tree = false) { added ->
            disabledFolders = disabledFolders - added
            prefs.edit().putStringSet("disabledFolders", HashSet(disabledFolders)).apply()
        }
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        importFromDevice(appContext, tracks, listOfNotNull(uri), tree = true) { added ->
            disabledFolders = disabledFolders - added
            prefs.edit().putStringSet("disabledFolders", HashSet(disabledFolders)).apply()
        }
    }

    var cameraY by remember { mutableFloatStateOf(0f) }

    Box(
        Modifier.fillMaxSize()
            .background(Color.Black)
            .onGloballyPositioned { cameraY = it.positionInWindow().y + it.size.height * 0.46f }
    ) {
        Column(
            Modifier.fillMaxSize()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 20.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, top = 4.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    group ?: category?.label ?: "Библиотека",
                    Modifier.weight(1f),
                    color = TextPrimary,
                    fontSize = if (category != null) 22.sp else 30.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.03).em,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isTracksScreen) {
                    PillButton("Виды", height = 36.dp, horizontal = 16.dp, fontSize = 13.5.sp) { sheet = SheetKind.VIEWS }
                } else {
                    MenuButton { sheet = SheetKind.MAIN }
                }
            }

            key(category?.id, group, listMode, trackViewMode) {
                val currentGroups = groups
                when {
                    category == null -> {
                        if (visibleCategories.isEmpty()) {
                            EmptyState("Нет выбранных категорий")
                        } else {
                            CardList(listMode, visibleCategories, { it.id }) { c ->
                                LibraryRow(
                                    mode = listMode,
                                    label = c.label,
                                    labelWeight = false,
                                    icon = { CategoryIcon(c, if (listMode == ListMode.COMPACT) 17.dp else 27.dp) },
                                    tail = if (c.id == "queue" && queueEmpty) "пусто" else null,
                                    onClick = { category = c }
                                )
                            }
                        }
                    }
                    currentGroups != null && group == null -> {
                        if (currentGroups.isEmpty()) {
                            EmptyState("пусто")
                        } else {
                            CardList(listMode, currentGroups, { it.first }) { entry ->
                                LibraryRow(
                                    mode = listMode,
                                    label = entry.first,
                                    labelWeight = true,
                                    icon = {
                                        LineIcon(
                                            GroupPath,
                                            if (listMode == ListMode.COMPACT) 17.dp else 27.dp,
                                            Color(0xFFDFE6F1),
                                            1.7f,
                                            Modifier.alpha(0.88f)
                                        )
                                    },
                                    tail = "${entry.second.size}",
                                    onClick = { group = entry.first }
                                )
                            }
                        }
                    }
                    list.isEmpty() -> EmptyState("пусто")
                    trackViewMode == TrackViewMode.SHELF_3D -> {
                        LazyColumn(
                            Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(70.dp),
                            contentPadding = PaddingValues(top = 60.dp, bottom = 410.dp)
                        ) {
                            itemsIndexed(list, key = { _, t -> t.id }) { index, track ->
                                Cassette(
                                    track = track,
                                    ext = fileMeta[track.id]?.ext ?: "AUDIO",
                                    fallback = SpineThemes[index % SpineThemes.size],
                                    cameraY = { cameraY },
                                    onClick = { onPlay(list, index) }
                                )
                            }
                        }
                    }
                    else -> {
                        LazyColumn(
                            Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            contentPadding = PaddingValues(bottom = 185.dp)
                        ) {
                            itemsIndexed(list, key = { _, t -> t.id }) { index, track ->
                                TrackRow(track, fileMeta[track.id]?.ext ?: "AUDIO") { onPlay(list, index) }
                            }
                        }
                    }
                }
            }
        }

        LibrarySheet(sheet, onDismiss = { sheet = null }) { kind ->
            when (kind) {
                SheetKind.MAIN -> {
                    MenuRow("Выбрать папки", FoldersPath, 21.dp, 1.75f) { sheet = SheetKind.FOLDERS }
                    MenuRow("Пересканировать", RescanPath, 21.dp, 1.75f) {
                        sheet = null
                        rescan(appContext, tracks, source.mapNotNull { fileMeta[it.id]?.path })
                    }
                    MenuRow("Опции списка", ListOptionsPath, 21.dp, 1.75f) { sheet = SheetKind.LIST_OPTIONS }
                }
                SheetKind.FOLDERS -> {
                    MenuRow("Добавить аудиофайлы", PlusPath, 20.dp, 1.8f) {
                        sheet = null
                        filesPicker.launch(arrayOf("audio/*"))
                    }
                    MenuRow("Выбрать папку с устройства", GroupPath, 20.dp, 1.8f) {
                        sheet = null
                        folderPicker.launch(null)
                    }
                    val folders = source.map { it.folder }.distinct()
                    if (folders.isEmpty()) {
                        Text(
                            "пусто",
                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 22.dp),
                            color = TextMuted,
                            fontSize = 14.5.sp,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        SectionLabel("Добавленные папки")
                        folders.forEach { folder ->
                            CheckRow(folder, folder !in disabledFolders) {
                                disabledFolders =
                                    if (folder in disabledFolders) disabledFolders - folder else disabledFolders + folder
                                prefs.edit().putStringSet("disabledFolders", HashSet(disabledFolders)).apply()
                                category = null
                                group = null
                            }
                        }
                    }
                }
                SheetKind.LIST_OPTIONS -> {
                    Categories.forEach { c ->
                        CheckRow(c.label, c.id in visibleIds) {
                            visibleIds = if (c.id in visibleIds) visibleIds - c.id else visibleIds + c.id
                            prefs.edit().putStringSet("visible", HashSet(visibleIds)).apply()
                        }
                    }
                    SectionLabel("Показывать как")
                    Column(
                        Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ListMode.entries.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                pair.forEach { mode ->
                                    RadioRow(mode.label, listMode == mode, Modifier.weight(1f), 13.5.sp, 9.dp) {
                                        listMode = mode
                                        prefs.edit().putString("viewMode", mode.name).apply()
                                    }
                                }
                            }
                        }
                    }
                }
                SheetKind.VIEWS -> {
                    TrackViewMode.entries.forEach { mode ->
                        RadioRow(mode.label, trackViewMode == mode, Modifier.fillMaxWidth(), 15.sp, 12.dp) {
                            trackViewMode = mode
                            prefs.edit().putString("trackView", mode.name).apply()
                        }
                    }
                }
            }
        }

        LoadAndToast()
    }
}

/* ---------- Rows ---------- */

@Composable
private fun <T> CardList(
    mode: ListMode,
    data: List<T>,
    keyOf: (T) -> Any,
    cell: @Composable (T) -> Unit
) {
    if (mode.columns == 1) {
        LazyColumn(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            contentPadding = PaddingValues(bottom = 185.dp)
        ) {
            items(data, key = { keyOf(it) }) { cell(it) }
        }
    } else {
        val gap = if (mode == ListMode.GRID) 10.dp else 8.dp
        LazyVerticalGrid(
            columns = GridCells.Fixed(mode.columns),
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalArrangement = Arrangement.spacedBy(gap),
            contentPadding = PaddingValues(bottom = 185.dp)
        ) {
            items(data, key = { keyOf(it) }) { cell(it) }
        }
    }
}

@Composable
private fun Modifier.pressable(pressedScale: Float, onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    return this
        .scale(if (pressed) pressedScale else 1f)
        .clickable(interaction, indication = null, onClick = onClick)
}

@Composable
private fun LibraryRow(
    mode: ListMode,
    label: String,
    labelWeight: Boolean,
    icon: @Composable () -> Unit,
    tail: String?,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val grid = mode.columns > 1
    val small = mode == ListMode.GRID_SMALL
    val isGroup = labelWeight
    val compact = mode == ListMode.COMPACT
    val radius = when {
        small -> 16.dp
        grid -> 20.dp
        compact -> 13.dp
        isGroup -> 16.dp
        else -> 18.dp
    }
    val shape = RoundedCornerShape(radius)
    val surface = when {
        pressed -> Modifier.background(Color.White.copy(0.065f)).border(1.dp, EdgeSoft, shape)
        grid -> Modifier
            .background(cssGradient(155f, 0f to Color.White.copy(0.055f), 1f to Color(0xFF0E1012).copy(0.46f)))
            .border(1.dp, Color.White.copy(0.09f), shape)
        else -> Modifier
    }
    val base = Modifier.fillMaxWidth()
        .scale(if (pressed) 0.985f else 1f)
        .clip(shape)
        .then(surface)
        .clickable(interaction, indication = null, onClick = onClick)
    val labelSize = when {
        small -> 11.5.sp
        grid -> 13.5.sp
        compact -> 14.5.sp
        isGroup -> 15.sp
        else -> 16.sp
    }
    val tailSize = if (isGroup) 12.5.sp else if (grid) 11.sp else 12.5.sp
    val well: @Composable () -> Unit = { Box(Modifier.size(36.dp), Alignment.Center) { icon() } }

    if (grid) {
        Column(
            base.padding(
                start = if (small) 6.dp else 8.dp,
                end = if (small) 6.dp else 8.dp,
                top = if (small) 12.dp else 16.dp,
                bottom = if (small) 10.dp else 14.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (small) 7.dp else 9.dp)
        ) {
            well()
            Text(
                label,
                color = TextPrimary,
                fontSize = labelSize,
                lineHeight = labelSize * (if (small) 1.2f else 1.25f),
                fontWeight = FontWeight(560),
                textAlign = TextAlign.Center,
                maxLines = if (isGroup) 1 else 2,
                overflow = TextOverflow.Ellipsis
            )
            if (tail != null) Text(tail, color = TextMuted, fontSize = tailSize)
        }
    } else {
        Row(
            base.padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 6.dp else if (isGroup) 11.dp else 10.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 12.dp else if (isGroup) 14.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            well()
            Text(
                label,
                if (labelWeight) Modifier.weight(1f) else Modifier,
                color = TextPrimary,
                fontSize = labelSize,
                fontWeight = FontWeight(560),
                letterSpacing = if (isGroup) 0.em else (-0.01).em,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (tail != null) {
                Text(
                    tail,
                    if (isGroup) Modifier else Modifier.padding(start = 10.dp),
                    color = TextMuted,
                    fontSize = tailSize
                )
            }
        }
    }
}

@Composable
private fun TrackRow(track: Track, ext: String, onClick: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val info by produceState<AudioInfo?>(audioInfoCache[track.id], track.id) {
        value = withContext(Dispatchers.IO) { readAudioInfo(context, track) }
    }
    val playing = LibraryPlayback.currentId == track.id.toString()
    val shape = RoundedCornerShape(15.dp)
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier.fillMaxWidth()
            .clip(shape)
            .background(if (playing) Accent.copy(0.08f) else Color.Transparent)
            .border(1.dp, if (playing) Accent.copy(0.22f) else Color.Transparent, shape)
            .clickable(interaction, indication = null, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(cssGradient(145f, 0f to Color(0xFF252728), 1f to Color(0xFF121314)))
                .border(1.dp, Color.White.copy(0.10f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            LineIcon(NotePath, 18.dp, Accent, 1.65f)
            AsyncImage(
                model = artworkUriFor(track.albumId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                track.title,
                color = if (playing) Accent else TextPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight(560),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(track.artist, color = TextSecondary, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(formatDuration(track.durationMs), color = TextSecondary, fontSize = 12.5.sp)
            val spec = info?.let { "${it.bitDepth} бит · ${formatKhz(it.sampleRate)}" } ?: ext
            Text(spec, color = TextMuted, fontSize = 10.5.sp)
        }
    }
}

/* ---------- 3D cassettes ---------- */

@Composable
private fun Cassette(
    track: Track,
    ext: String,
    fallback: Color,
    cameraY: () -> Float,
    onClick: () -> Unit
) {
    val context = LocalContext.current.applicationContext
    val cover by produceState<CoverArt?>(coverCache.get(track.albumId), track.albumId) {
        value = withContext(Dispatchers.IO) { loadCover(context, track.albumId) }
    }
    val info by produceState<AudioInfo?>(audioInfoCache[track.id], track.id) {
        value = withContext(Dispatchers.IO) { readAudioInfo(context, track) }
    }
    val color = cover?.color ?: fallback
    val current = LibraryPlayback.currentId == track.id.toString()
    var stageTop by remember { mutableFloatStateOf(0f) }
    val interaction = remember { MutableInteractionSource() }

    Row(
        Modifier.fillMaxWidth().clickable(interaction, indication = null, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.weight(2.35f)
                .height(34.dp)
                .onGloballyPositioned { stageTop = it.positionInWindow().y }
                .drawBehind {
                    drawTopFace(cameraY() - stageTop, cover?.bitmap, color, track.title)
                    drawGlow(color, current)
                }
                .clip(RoundedCornerShape(2.dp))
                .background(color)
                .padding(start = 2.dp, top = 2.dp, bottom = 2.dp)
        ) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    Modifier.weight(1f)
                        .height(30.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(mix(color, 0.30f, Color.White))
                        .drawBehind {
                            val step = 7.dp.toPx()
                            var y = 6.dp.toPx()
                            while (y < size.height) {
                                drawRect(color.copy(alpha = 0.45f), Offset(0f, y), Size(size.width, 1.dp.toPx()))
                                y += step
                            }
                        }
                        .padding(horizontal = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val hiRes = info?.let { it.sampleRate > 48000 || it.bitDepth >= 24 } ?: false
                    FormatBadge(if (hiRes) "Hi-Res" else ext, hiRes, ext == "FLAC")
                    info?.let {
                        Text(
                            "${it.bitDepth} бит · ${formatKhz(it.sampleRate)}",
                            color = Color(0xFF17181A),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box(
                    Modifier.width(32.dp).height(30.dp).background(Color(0xFF18191A)).clipToBounds(),
                    contentAlignment = Alignment.Center
                ) {
                    val bitmap = cover?.bitmap
                    if (bitmap != null) {
                        Image(
                            bitmap.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        LineIcon(NotePath, 15.dp, Color(0xFFDFD7C6), 1.8f)
                    }
                }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            MarqueeTitle(track.title, if (current) Accent else TextPrimary)
            Text(track.artist, color = TextSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(
                Modifier.padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val pause = current && LibraryPlayback.isPlaying
                val glyph = if (current) Accent else TextPrimary.copy(alpha = 0.8f)
                Canvas(Modifier.size(10.dp)) {
                    scale(size.width / 24f, pivot = Offset.Zero) {
                        if (pause) {
                            drawRoundRect(glyph, Offset(6f, 4f), Size(4.5f, 16f), CornerRadius(1f, 1f))
                            drawRoundRect(glyph, Offset(13.5f, 4f), Size(4.5f, 16f), CornerRadius(1f, 1f))
                        } else {
                            drawPath(PathParser().parsePathString("M7 4.5v15l12-7.5L7 4.5Z").toPath(), glyph)
                        }
                    }
                }
                Text(formatDuration(track.durationMs), color = TextMuted, fontSize = 10.5.sp)
            }
        }
    }
}

/* box-shadow of the front face */
private fun DrawScope.drawGlow(color: Color, current: Boolean) {
    drawIntoCanvas { canvas ->
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = color.toArgb()
        val radius = (if (current) 20.dp else 14.dp).toPx()
        paint.setShadowLayer(radius, 0f, 0f, color.copy(alpha = if (current) 1f else 0.28f).toArgb())
        canvas.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paint)
        if (current) {
            val ring = 1.dp.toPx()
            val white = Paint().apply { this.color = android.graphics.Color.WHITE }
            canvas.nativeCanvas.drawRect(-ring, -ring, size.width + ring, size.height + ring, white)
        }
    }
}

/*
 * Top face of the case: 200 units deep, camera distance 620, one camera for all cassettes.
 * toCamera is the camera height relative to the front edge (negative = cassette is below the camera).
 */
private fun DrawScope.drawTopFace(toCamera: Float, bitmap: Bitmap?, color: Color, title: String) {
    if (toCamera >= -1f) return
    val width = size.width
    val depth = 200.dp.toPx()
    val perspective = 620.dp.toPx()
    val s = perspective / (perspective + depth)
    val backX = width / 2f * (1f - s)
    val backY = toCamera * (1f - s)

    val matrix = Matrix()
    matrix.setPolyToPoly(
        floatArrayOf(0f, 0f, width, 0f, width, depth, 0f, depth), 0,
        floatArrayOf(backX, backY, width - backX, backY, width, 0f, 0f, 0f), 0,
        4
    )

    drawIntoCanvas { canvas ->
        val native = canvas.nativeCanvas
        native.save()
        native.concat(matrix)
        native.clipRect(0f, 0f, width, depth)

        val rad = Math.toRadians(155.0)
        val dx = sin(rad).toFloat()
        val dy = -cos(rad).toFloat()
        val half = (abs(width * dx) + abs(depth * dy)) / 2f
        val background = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                width / 2f - dx * half, depth / 2f - dy * half,
                width / 2f + dx * half, depth / 2f + dy * half,
                color.toArgb(), mix(color, 0.55f, Color.Black).toArgb(), Shader.TileMode.CLAMP
            )
        }
        native.drawRect(0f, 0f, width, depth, background)

        if (bitmap != null) {
            val zoom = max(width / bitmap.width, depth / bitmap.height)
            val place = Matrix()
            place.setScale(zoom, zoom)
            place.postTranslate((width - bitmap.width * zoom) / 2f, (depth - bitmap.height * zoom) / 2f)
            native.drawBitmap(bitmap, place, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        } else {
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = Color.Black.copy(alpha = 0.55f).toArgb()
                textSize = 30.dp.toPx()
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                isFakeBoldText = true
            }
            val text = title.uppercase()
            val layoutWidth = (width - 28.dp.toPx()).toInt().coerceAtLeast(1)
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, layoutWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setIncludePad(false)
                .build()
            native.translate(14.dp.toPx(), (depth - layout.height) / 2f)
            layout.draw(native)
            native.translate(-14.dp.toPx(), -(depth - layout.height) / 2f)
        }

        val fade = Paint().apply {
            shader = LinearGradient(
                0f, depth * 0.85f, 0f, 0f,
                android.graphics.Color.TRANSPARENT, Color.Black.copy(alpha = 0.92f).toArgb(),
                Shader.TileMode.CLAMP
            )
        }
        native.drawRect(0f, 0f, width, depth, fade)
        native.restore()
    }
}

@Composable
private fun FormatBadge(text: String, hiRes: Boolean, flac: Boolean) {
    val background = when {
        hiRes -> Modifier.background(Brush.verticalGradient(listOf(Color(0xFFFFE14D), Color(0xFFE8B70C))))
        flac -> Modifier.background(Color(0xFF0B1B2B))
        else -> Modifier.background(Color(0xFF1C1D1F))
    }
    Box(Modifier.clip(RoundedCornerShape(3.dp)).then(background).padding(horizontal = 5.dp, vertical = 2.dp)) {
        Text(
            text.uppercase(),
            color = when {
                hiRes -> Color(0xFF111111)
                flac -> Color(0xFF8FD0FF)
                else -> Color(0xFFF4F2EC)
            },
            fontSize = 9.sp,
            lineHeight = 11.sp,
            fontWeight = FontWeight(850),
            letterSpacing = 0.06.em,
            maxLines = 1
        )
    }
}

@Composable
private fun MarqueeTitle(text: String, color: Color) {
    val density = LocalDensity.current
    var boxWidth by remember { mutableIntStateOf(0) }
    var textWidth by remember(text) { mutableIntStateOf(0) }
    val overflow = with(density) { (textWidth - boxWidth).toDp().value }
    var shift = 0f
    if (boxWidth > 0 && overflow > 4f) {
        val duration = (max(4.2f, overflow / 18f + 3.2f) * 1000).toInt()
        val progress by rememberInfiniteTransition(label = "marquee").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(duration, easing = LinearEasing), RepeatMode.Reverse),
            label = "marquee"
        )
        val eased = CubicBezierEasing(0.42f, 0f, 0.58f, 1f).transform(((progress - 0.16f) / 0.68f).coerceIn(0f, 1f))
        shift = -eased * with(density) { (overflow + 8f).dp.toPx() }
    }
    Box(Modifier.fillMaxWidth().clipToBounds().onSizeChanged { boxWidth = it.width }) {
        Text(
            text,
            Modifier.wrapContentWidth(Alignment.Start, unbounded = true)
                .onSizeChanged { textWidth = it.width }
                .graphicsLayer { translationX = shift }
                .padding(end = 6.dp),
            color = color,
            fontSize = 12.sp,
            fontWeight = FontWeight(620),
            softWrap = false,
            maxLines = 1
        )
    }
}

/* ---------- Header buttons, icons ---------- */

@Composable
private fun PillButton(text: String, height: Dp, horizontal: Dp, fontSize: TextUnit, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        Modifier.pressable(0.94f, onClick)
            .height(height)
            .clip(shape)
            .background(cssGradient(155f, 0f to Color.White.copy(0.12f), 1f to Color(0xFF101214).copy(0.68f)))
            .border(1.dp, Color.White.copy(0.18f), shape)
            .padding(horizontal = horizontal),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = TextPrimary, fontSize = fontSize, fontWeight = FontWeight(580), maxLines = 1)
    }
}

@Composable
private fun MenuButton(onClick: () -> Unit) {
    Box(
        Modifier.pressable(0.92f, onClick)
            .size(42.dp)
            .clip(CircleShape)
            .background(cssGradient(155f, 0f to Color.White.copy(0.08f), 1f to Color(0xFF101214).copy(0.52f)))
            .border(1.dp, Color.White.copy(0.14f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(20.dp)) {
            val unit = size.width / 24f
            listOf(6f, 12f, 18f).forEach { y ->
                drawCircle(TextPrimary, radius = 1.7f * unit, center = Offset(12f * unit, y * unit))
            }
        }
    }
}

@Composable
private fun LineIcon(data: String, size: Dp, color: Color, strokeWidth: Float, modifier: Modifier = Modifier) {
    val path = remember(data) { PathParser().parsePathString(data).toPath() }
    Canvas(modifier.size(size)) {
        scale(this.size.width / 24f, pivot = Offset.Zero) {
            drawPath(path, color, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun CategoryIcon(category: Category, size: Dp) {
    val paths = remember(category.id) {
        category.shapes.map { it to PathParser().parsePathString(it.path).toPath() }
    }
    Canvas(Modifier.size(size).alpha(0.88f)) {
        scale(this.size.width / 24f, pivot = Offset.Zero) {
            val draw: DrawScope.() -> Unit = {
                paths.forEach { (shape, path) ->
                    shape.fill?.let { drawPath(path, Color(it), alpha = shape.alpha) }
                    shape.stroke?.let {
                        drawPath(
                            path, Color(it), alpha = shape.alpha,
                            style = Stroke(shape.width, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
            }
            if (category.rotated) rotate(180f, Offset(12f, 12f), draw) else draw()
        }
    }
}

@Composable
private fun EmptyState(text: String) {
    Text(
        text,
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 64.dp),
        color = TextMuted,
        fontSize = 14.5.sp,
        textAlign = TextAlign.Center
    )
}

/* ---------- Bottom sheet ---------- */

@Composable
private fun LibrarySheet(
    kind: SheetKind?,
    onDismiss: () -> Unit,
    content: @Composable (SheetKind) -> Unit
) {
    var shown by remember { mutableStateOf(SheetKind.MAIN) }
    if (kind != null) {
        shown = kind
        DisposableEffect(Unit) {
            NavOverlay.modalOpenCount++
            onDispose { NavOverlay.modalOpenCount = (NavOverlay.modalOpenCount - 1).coerceAtLeast(0) }
        }
    }
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.78f).dp
    val slide = tween<androidx.compose.ui.unit.IntOffset>(300, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))

    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(kind != null, enter = fadeIn(tween(220)), exit = fadeOut(tween(220))) {
            Box(
                Modifier.fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f))
                    .pointerInput(Unit) { detectTapGestures { onDismiss() } }
            )
        }
        AnimatedVisibility(
            kind != null,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(slide) { it + it / 6 },
            exit = slideOutVertically(slide) { it + it / 6 }
        ) {
            val shape = RoundedCornerShape(26.dp)
            Column(
                Modifier.navigationBarsPadding()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .clip(shape)
                    .background(Color(0xFF0B0C0E))
                    .background(
                        cssGradient(
                            165f,
                            0f to Color.White.copy(0.10f),
                            0.4f to Color(0xFF121416).copy(0.82f),
                            1f to Color(0xFF0B0C0E).copy(0.92f)
                        )
                    )
                    .border(1.dp, Color.White.copy(0.16f), shape)
                    .pointerInput(Unit) { detectTapGestures { } }
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 18.dp)
            ) {
                Box(
                    Modifier.align(Alignment.CenterHorizontally)
                        .size(38.dp, 4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(0.20f))
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    when (shown) {
                        SheetKind.MAIN -> "Библиотека"
                        SheetKind.FOLDERS -> "Выбрать папки"
                        SheetKind.LIST_OPTIONS -> "Опции списка: Библиотека"
                        SheetKind.VIEWS -> "Виды"
                    },
                    color = TextPrimary,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight(620)
                )
                Spacer(Modifier.height(10.dp))
                key(shown) {
                    Column(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                        content(shown)
                    }
                }
                if (shown != SheetKind.MAIN) {
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(EdgeSoft))
                    Box(Modifier.fillMaxWidth().padding(top = 12.dp), Alignment.CenterEnd) {
                        PillButton("Закрыть", height = 36.dp, horizontal = 22.dp, fontSize = 14.sp, onClick = onDismiss)
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuRow(label: String, icon: String, iconSize: Dp, stroke: Float, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LineIcon(icon, iconSize, Accent, stroke)
        Text(label, color = TextPrimary, fontSize = 15.5.sp, fontWeight = FontWeight(540))
    }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onClick: () -> Unit) {
    val box = RoundedCornerShape(6.dp)
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(21.dp)
                .clip(box)
                .background(if (checked) TextPrimary else Color.Transparent)
                .border(1.6.dp, if (checked) TextPrimary else Color.White.copy(0.34f), box),
            contentAlignment = Alignment.Center
        ) {
            if (checked) LineIcon(CheckPath, 13.dp, Color(0xFF0B0C0D), 3f)
        }
        Text(label, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight(520))
    }
}

@Composable
private fun RadioRow(
    label: String,
    checked: Boolean,
    modifier: Modifier,
    fontSize: TextUnit,
    vertical: Dp,
    onClick: () -> Unit
) {
    Row(
        modifier.clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = if (vertical > 10.dp) 8.dp else 6.dp, vertical = vertical),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(20.dp)
                .border(1.8.dp, if (checked) TextPrimary else Color.White.copy(0.42f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (checked) Box(Modifier.size(9.dp).clip(CircleShape).background(TextPrimary))
        }
        Text(label, color = TextPrimary, fontSize = fontSize, lineHeight = fontSize * 1.22f, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        Modifier.padding(start = 6.dp, end = 6.dp, top = 14.dp, bottom = 8.dp),
        color = TextSecondary,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.02.em
    )
}

/* ---------- Scan indicator and toast ---------- */

@Composable
private fun LoadAndToast() {
    val id = LibraryData.toastId
    val visible by produceState(false, id) {
        value = LibraryData.toast != null
        delay(2000)
        value = false
        LibraryData.toast = null
    }
    Box(Modifier.fillMaxSize().statusBarsPadding(), contentAlignment = Alignment.TopCenter) {
        val loading = LibraryData.loading
        val message = LibraryData.toast
        if (loading != null) {
            Row(
                Modifier.padding(top = 12.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color(0xFF222222))
                    .padding(horizontal = 18.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val angle by rememberInfiniteTransition(label = "spin").animateFloat(
                    0f, 360f, infiniteRepeatable(tween(700, easing = LinearEasing)), label = "spin"
                )
                Canvas(Modifier.size(16.dp)) {
                    val stroke = Stroke(2.5.dp.toPx())
                    drawCircle(Color.White.copy(0.27f), radius = size.width / 2f - stroke.width / 2f, style = stroke)
                    drawArc(
                        Color.White, angle - 135f, 90f, false,
                        topLeft = Offset(stroke.width / 2f, stroke.width / 2f),
                        size = Size(size.width - stroke.width, size.height - stroke.width),
                        style = stroke
                    )
                }
                Text(loading, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        } else if (visible && message != null) {
            val shape = RoundedCornerShape(999.dp)
            Box(
                Modifier.padding(top = 20.dp)
                    .clip(shape)
                    .background(Color(0xFF121416).copy(0.84f))
                    .border(1.dp, Color.White.copy(0.16f), shape)
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Text(message, color = TextPrimary, fontSize = 13.sp, maxLines = 1)
            }
        }
    }
}
