package com.enmusic.app.ui.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.enmusic.app.playback.PlaybackService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object SleepTimer {
    private val handler = Handler(Looper.getMainLooper())
    private var task: Runnable? = null
    var endsAt by mutableLongStateOf(0L)
        private set

    fun start(context: Context, minutes: Int) {
        cancel()
        val app = context.applicationContext
        val delayMs = minutes * 60_000L
        endsAt = SystemClock.elapsedRealtime() + delayMs
        task = Runnable {
            endsAt = 0L
            val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
            val future = MediaController.Builder(app, token).buildAsync()
            future.addListener({
                runCatching { future.get().pause() }
                MediaController.releaseFuture(future)
            }, ContextCompat.getMainExecutor(app))
        }.also { handler.postDelayed(it, delayMs) }
    }

    fun cancel() {
        task?.let { handler.removeCallbacks(it) }
        task = null
        endsAt = 0L
    }
}

@Composable
fun TimerPanel(context: Context, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = SystemClock.elapsedRealtime()
            delay(1000)
        }
    }
    val left = ((SleepTimer.endsAt - now) / 1000).coerceAtLeast(0)

    Box(
        Modifier.fillMaxSize()
            .background(Color(0x99000000))
            .pointerInput(Unit) { detectTapGestures { onClose() } },
        Alignment.BottomCenter
    ) {
        Column(
            Modifier.padding(16.dp)
                .navigationBarsPadding()
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF151518))
                .border(1.dp, Color.White.copy(0.10f), RoundedCornerShape(24.dp))
                .pointerInput(Unit) { detectTapGestures { } }
                .padding(18.dp)
        ) {
            Text(
                if (left > 0) "Осталось %d:%02d".format(left / 60, left % 60) else "Таймер сна",
                color = Color(0xFFECEAE4),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 14.dp),
                Arrangement.spacedBy(8.dp)
            ) {
                listOf(15, 30, 60, 120).forEach { minutes ->
                    Column(
                        Modifier.weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF242428))
                            .clickable { SleepTimer.start(context, minutes) }
                            .padding(vertical = 11.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("$minutes", color = Color(0xFFECEAE4), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Text("мин", color = Color(0xFF9C9B95), fontSize = 11.sp)
                    }
                }
            }
            if (left > 0) {
                Spacer(Modifier.height(14.dp))
                Box(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF2B1C1E))
                        .clickable { SleepTimer.cancel() }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Выключить таймер", color = Color(0xFFE07A8C), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

data class LyricLine(val timeMs: Long?, val text: String)

object LyricsStore {
    var lines by mutableStateOf<List<LyricLine>>(emptyList())
        private set
    var status by mutableStateOf("")
        private set
    var liveEnabled by mutableStateOf(false)
    var vocalLevel by mutableIntStateOf(5)

    private var loadedKey: String = ""

    suspend fun ensureLoaded(title: String, artist: String) {
        val key = "$title|$artist"
        if (key == loadedKey && (lines.isNotEmpty() || status.isNotEmpty())) return
        loadedKey = key
        lines = emptyList()
        status = "Загрузка…"
        val result = withContext(Dispatchers.IO) { runCatching { loadLyrics(title, artist) } }
        lines = result.getOrDefault(emptyList())
        status = when {
            result.isFailure -> "Не удалось загрузить текст"
            lines.isEmpty() -> "Текст не найден"
            else -> ""
        }
    }

    suspend fun ensureLoaded(player: Player) {
        val title = player.mediaMetadata.title?.toString().orEmpty()
        val artist = player.mediaMetadata.artist?.toString().orEmpty()
        ensureLoaded(title, artist)
    }
}

private fun cleanLyricLine(raw: String): String =
    raw.replace(Regex("<[^>]*>"), " ")
        .replace(Regex("\\[[^\\]]*]"), " ")
        .replace(Regex("\\{[^}]*}"), " ")
        .replace(Regex("\\s{2,}"), " ")
        .trim()

private fun loadLyrics(title: String, artist: String): List<LyricLine> {
    if (title.isBlank()) return emptyList()
    val cleanArtist = if (artist.isBlank() || artist == "Неизвестный исполнитель") "" else "&artist_name=" + Uri.encode(artist)
    val url = "https://lrclib.net/api/search?track_name=" + Uri.encode(title) + cleanArtist
    val connection = URL(url).openConnection() as HttpURLConnection
    connection.connectTimeout = 8000
    connection.readTimeout = 8000
    val results = try {
        JSONArray(connection.inputStream.bufferedReader().use { it.readText() })
    } finally {
        connection.disconnect()
    }
    val items = (0 until results.length()).map { results.getJSONObject(it) }
    val synced = items.firstOrNull { !it.isNull("syncedLyrics") }?.getString("syncedLyrics")
    if (!synced.isNullOrBlank()) {
        val pattern = Regex("""\[(\d+):(\d+(?:\.\d+)?)](.*)""")
        return synced.lines().mapNotNull { row ->
            pattern.find(row)?.destructured?.let { (m, s, text) ->
                val clean = cleanLyricLine(text)
                if (clean.isEmpty()) null else LyricLine(m.toLong() * 60_000 + (s.toDouble() * 1000).toLong(), clean)
            }
        }
    }
    val plain = items.firstOrNull { !it.isNull("plainLyrics") }?.getString("plainLyrics")
    return plain?.lines()
        ?.map { cleanLyricLine(it) }
        ?.filter { it.isNotEmpty() }
        ?.map { LyricLine(null, it) }
        .orEmpty()
}

private fun translateToRussian(text: String): String {
    if (text.isBlank()) return ""
    val url = "https://api.mymemory.translated.net/get?q=" + Uri.encode(text.take(450)) + "&langpair=autodetect|ru"
    val conn = URL(url).openConnection() as HttpURLConnection
    conn.connectTimeout = 8000
    conn.readTimeout = 8000
    return try {
        val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        json.optJSONObject("responseData")?.optString("translatedText").orEmpty()
    } finally {
        conn.disconnect()
    }
}

@Composable
fun LyricsScreen(player: Player, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    var title by remember { mutableStateOf(player.mediaMetadata.title?.toString().orEmpty()) }
    var artist by remember { mutableStateOf(player.mediaMetadata.artist?.toString().orEmpty()) }
    var isPlaying by remember { mutableStateOf(player.isPlaying) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                title = player.mediaMetadata.title?.toString().orEmpty()
                artist = player.mediaMetadata.artist?.toString().orEmpty()
                isPlaying = player.isPlaying
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    var translated by remember { mutableStateOf<List<String>>(emptyList()) }
    var showRu by remember { mutableStateOf(false) }
    var translating by remember { mutableStateOf(false) }
    var vocalPopupOpen by remember { mutableStateOf(false) }
    var position by remember { mutableLongStateOf(player.currentPosition) }
    var duration by remember { mutableLongStateOf(player.duration.takeIf { it > 0L } ?: 0L) }
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val lines = LyricsStore.lines
    val status = LyricsStore.status
    val liveEnabled = LyricsStore.liveEnabled
    val vocalLevel = LyricsStore.vocalLevel

    LaunchedEffect(title, artist) {
        translated = emptyList()
        showRu = false
        LyricsStore.ensureLoaded(title, artist)
    }

    LaunchedEffect(player) {
        while (true) {
            position = player.currentPosition.coerceAtLeast(0L)
            duration = player.duration.takeIf { it > 0L } ?: 0L
            delay(50L)
        }
    }

    val isSynced = remember(lines) { lines.any { it.timeMs != null } }
    val active = remember(lines, position, duration, isSynced) {
        when {
            lines.isEmpty() -> -1
            isSynced -> lines.indexOfLast { it.timeMs != null && it.timeMs <= position }.coerceAtLeast(0)
            duration > 0L -> ((position.toFloat() / duration.toFloat()) * lines.size).toInt().coerceIn(0, lines.lastIndex)
            else -> -1
        }
    }
    val activeProgress = remember(lines, position, duration, isSynced, active) {
        if (active !in lines.indices) 0f
        else if (isSynced) {
            val st = lines[active].timeMs ?: 0L
            val nextTime = lines.getOrNull(active + 1)?.timeMs
            val en = nextTime ?: if (duration > st) duration else st + 4000L
            ((position - st).toFloat() / (en - st).coerceAtLeast(400L).toFloat()).coerceIn(0f, 1f)
        } else if (duration > 0L) {
            val seg = duration.toFloat() / lines.size.toFloat()
            ((position.toFloat() - active * seg) / seg.coerceAtLeast(400f)).coerceIn(0f, 1f)
        } else 0f
    }

    LaunchedEffect(active) {
        if (active >= 0) state.animateScrollToItem((active - 2).coerceAtLeast(0))
    }

    Column(
        Modifier.fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .pointerInput(Unit) { detectTapGestures { vocalPopupOpen = false } }
            .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // .npl-top
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier.size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF141416))
                        .border(1.dp, Color.White.copy(0.16f), CircleShape)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Text("✕", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    "Текст",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.02).em
                )
            }

            // .npl-live-btn
            Row(
                Modifier.height(34.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (liveEnabled) Color(0xFFECEAE4) else Color(0xFF141416))
                    .border(
                        1.dp,
                        if (liveEnabled) Color(0xFFECEAE4) else Color.White.copy(0.22f),
                        RoundedCornerShape(99.dp)
                    )
                    .clickable { LyricsStore.liveEnabled = !LyricsStore.liveEnabled }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    Modifier.size(7.dp)
                        .clip(CircleShape)
                        .background(if (liveEnabled) Color(0xFFD93A3A) else Color.White.copy(0.45f))
                )
                Text(
                    "LIVE",
                    color = if (liveEnabled) Color.Black else Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.08.em
                )
            }
        }

        // .npl-banner (centered lines, smooth color/scale transition, horizontal karaoke flow matching HTML)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (status.isNotEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(status, color = Color(0xFF888888), fontSize = 15.sp)
                }
            } else {
                LazyColumn(
                    state = state,
                    contentPadding = PaddingValues(top = 8.dp, bottom = 40.dp, start = 8.dp, end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(lines) { index, line ->
                        val isCurrent = index == active
                        val ruText = if (showRu) translated.getOrNull(index).orEmpty() else ""
                        val targetColor = when {
                            active < 0 -> Color.White.copy(alpha = 0.62f)
                            isCurrent -> Color.White
                            else -> Color.White.copy(alpha = 0.36f)
                        }
                        val lineColor by animateColorAsState(
                            targetValue = targetColor,
                            animationSpec = tween(durationMillis = 260),
                            label = "lyricColor"
                        )
                        val lineScale by animateFloatAsState(
                            targetValue = if (isCurrent) 1.02f else 1f,
                            animationSpec = tween(durationMillis = 280),
                            label = "lyricScale"
                        )
                        val karaokeBrush = if (isCurrent && activeProgress > 0f) {
                            val stop = activeProgress.coerceIn(0.01f, 0.99f)
                            Brush.horizontalGradient(
                                0f to Color.White,
                                stop to Color.White,
                                (stop + 0.08f).coerceAtMost(1f) to Color.White.copy(alpha = 0.32f),
                                1f to Color.White.copy(alpha = 0.32f)
                            )
                        } else null

                        Column(
                            Modifier.fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = lineScale
                                    scaleY = lineScale
                                }
                                .clickable(enabled = line.timeMs != null) {
                                    vocalPopupOpen = false
                                    line.timeMs?.let { player.seekTo(it) }
                                },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = line.text,
                                style = if (karaokeBrush != null) {
                                    TextStyle(brush = karaokeBrush)
                                } else {
                                    TextStyle(color = lineColor)
                                },
                                fontSize = if (isCurrent) 20.5.sp else 18.sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                lineHeight = 26.sp,
                                textAlign = TextAlign.Center
                            )
                            if (ruText.isNotBlank()) {
                                Text(
                                    ruText,
                                    color = Color(0xFFC6B16A).copy(alpha = 0.86f),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    lineHeight = 16.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // .npl-ctrl (pure black, NO container card, NO border/bg on buttons)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // #nplTrBtn — no circle, no border; gold #c6b16a when active
            Box(
                Modifier.size(46.dp)
                    .alpha(if (showRu) 1f else 0.68f)
                    .clickable(enabled = !translating && lines.isNotEmpty()) {
                        vocalPopupOpen = false
                        if (translated.isNotEmpty()) {
                            showRu = !showRu
                        } else {
                            translating = true
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val joined = lines.joinToString("\n") { it.text }
                                        val chunks = joined.chunked(420)
                                        chunks.joinToString("") { translateToRussian(it) }
                                            .lines()
                                    }
                                }
                                translated = res.getOrDefault(emptyList())
                                showRu = translated.isNotEmpty()
                                translating = false
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (translating) {
                    Text("…", color = Color(0xFFC6B16A), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                } else {
                    TranslateIcon(color = if (showRu) Color(0xFFC6B16A) else Color.White)
                }
            }

            // #nplPrev
            Box(
                Modifier.size(46.dp)
                    .clickable {
                        vocalPopupOpen = false
                        player.seekToPrevious()
                    },
                contentAlignment = Alignment.Center
            ) {
                DoubleTriangleIcon(rotated = false)
            }

            // #nplPlay (72dp circle)
            Box(
                Modifier.size(72.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFECEAE4))
                    .clickable {
                        vocalPopupOpen = false
                        if (player.isPlaying) player.pause() else player.play()
                    },
                contentAlignment = Alignment.Center
            ) {
                if (isPlaying) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(Modifier.size(5.dp, 22.dp).clip(RoundedCornerShape(2.dp)).background(Color.Black))
                        Box(Modifier.size(5.dp, 22.dp).clip(RoundedCornerShape(2.dp)).background(Color.Black))
                    }
                } else {
                    Canvas(Modifier.size(26.dp)) {
                        val path = PathParser().parsePathString("M6 4l14 8-14 8z").toPath()
                        scale(size.width / 24f, pivot = Offset.Zero) {
                            drawPath(path, Color.Black)
                        }
                    }
                }
            }

            // #nplNext
            Box(
                Modifier.size(46.dp)
                    .clickable {
                        vocalPopupOpen = false
                        player.seekToNext()
                    },
                contentAlignment = Alignment.Center
            ) {
                DoubleTriangleIcon(rotated = true)
            }

            // .npl-vocal-slot (#nplVocalBtn + borderless staircase #nplVpop)
            Box(Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = vocalPopupOpen,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = (-6).dp, y = (-72).dp)
                ) {
                    // Transparent, borderless staircase bars matching .npl-vpop CSS
                    Column(
                        modifier = Modifier.padding(top = 6.dp, bottom = 6.dp, start = 14.dp, end = 4.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        val widths = listOf(5 to 24.dp, 4 to 19.dp, 3 to 14.dp, 2 to 10.dp, 1 to 6.dp)
                        widths.forEach { (lvl, barW) ->
                            val on = lvl <= vocalLevel
                            Box(
                                Modifier.width(30.dp)
                                    .height(10.dp)
                                    .clickable { LyricsStore.vocalLevel = lvl },
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Box(
                                    Modifier.width(barW)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(if (on) Color(0xFFECEAE4) else Color.White.copy(0.22f))
                                )
                            }
                        }
                    }
                }

                Box(
                    Modifier.size(46.dp)
                        .alpha(if (vocalPopupOpen || vocalLevel < 5) 1f else 0.78f)
                        .clickable { vocalPopupOpen = !vocalPopupOpen },
                    contentAlignment = Alignment.Center
                ) {
                    MicVocalIcon(color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun TranslateIcon(color: Color) {
    val paths = remember {
        listOf(
            "m5 8 6 6",
            "m4 14 6-6 2-3",
            "M2 5h12",
            "M7 2h1",
            "m22 22-5-10-5 10",
            "M14 18h6"
        ).map { PathParser().parsePathString(it).toPath() }
    }
    Canvas(Modifier.size(26.dp)) {
        scale(size.width / 24f, pivot = Offset.Zero) {
            val style = Stroke(1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            paths.forEach { drawPath(it, color, style = style) }
        }
    }
}

@Composable
private fun MicVocalIcon(color: Color) {
    val body = remember { PathParser().parsePathString("M12 2.5a3 3 0 0 1 3 3v5a3 3 0 0 1-6 0v-5a3 3 0 0 1 3-3Z").toPath() }
    val arc = remember { PathParser().parsePathString("M5.5 11a6.5 6.5 0 0 0 13 0").toPath() }
    val stem = remember { PathParser().parsePathString("M12 17.5V21").toPath() }
    Canvas(Modifier.size(26.dp)) {
        scale(size.width / 24f, pivot = Offset.Zero) {
            val style = Stroke(1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(body, color, style = style)
            drawPath(arc, color, style = style)
            drawPath(stem, color, style = style)
        }
    }
}

@Composable
private fun DoubleTriangleIcon(rotated: Boolean) {
    val p1 = remember { PathParser().parsePathString("M20.5 7.5v9L13 12Z").toPath() }
    val p2 = remember { PathParser().parsePathString("M12 6.5v11L3 12Z").toPath() }
    Canvas(Modifier.size(28.dp)) {
        scale(size.width / 24f, pivot = Offset.Zero) {
            val stroke = Stroke(2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val drawBlock: () -> Unit = {
                drawPath(p1, Color.White, alpha = 0.4f)
                drawPath(p1, Color.White, alpha = 0.4f, style = stroke)
                drawPath(p2, Color.White)
                drawPath(p2, Color.White, style = stroke)
            }
            if (rotated) rotate(180f, Offset(12f, 12f)) { drawBlock() } else drawBlock()
        }
    }
}
