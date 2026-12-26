package com.enmusic.app.ui.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
                val clean = text.trim()
                if (clean.isEmpty()) null else LyricLine(m.toLong() * 60_000 + (s.toDouble() * 1000).toLong(), clean)
            }
        }
    }
    val plain = items.firstOrNull { !it.isNull("plainLyrics") }?.getString("plainLyrics")
    return plain?.lines()?.map { LyricLine(null, it) }.orEmpty()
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
            position = player.currentPosition
            delay(250)
        }
    }

    val active = lines.indexOfLast { it.timeMs != null && it.timeMs <= position }
    LaunchedEffect(active) {
        if (active >= 0) state.animateScrollToItem((active - 2).coerceAtLeast(0))
    }

    Box(
        Modifier.fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A0A0C), Color(0xFF050507), Color.Black)
                )
            )
            .pointerInput(Unit) { detectTapGestures { vocalPopupOpen = false } }
    ) {
        Column(
            Modifier.fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar (#npl-top): "Текст" + LIVE + close
            Row(
                Modifier.fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                Arrangement.SpaceBetween,
                Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Текст",
                        color = Color(0xFFECEAE4),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (title.isNotBlank()) {
                        Text(
                            if (artist.isNotBlank()) "$title — $artist" else title,
                            color = Color(0xFF7E7D78),
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.clip(RoundedCornerShape(99.dp))
                            .background(if (liveEnabled) Color(0xFFE53935).copy(0.22f) else Color.White.copy(0.08f))
                            .border(
                                1.dp,
                                if (liveEnabled) Color(0xFFFF5252).copy(0.55f) else Color.White.copy(0.14f),
                                RoundedCornerShape(99.dp)
                            )
                            .clickable { LyricsStore.liveEnabled = !LyricsStore.liveEnabled }
                            .padding(horizontal = 13.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (liveEnabled) {
                                Box(
                                    Modifier.size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFF5252))
                                )
                            }
                            Text(
                                "LIVE",
                                color = if (liveEnabled) Color(0xFFFFB4B4) else Color(0xFFECEAE4),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                        }
                    }
                    Box(
                        Modifier.size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(0.08f))
                            .border(1.dp, Color.White.copy(0.12f), CircleShape)
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("✕", color = Color(0xFFECEAE4), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Lyrics area (#nplBanner)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (status.isNotEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(status, color = Color(0xFF888888), fontSize = 15.sp)
                    }
                } else {
                    LazyColumn(
                        state = state,
                        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(lines) { index, line ->
                            val isCurrent = line.timeMs == null || index == active
                            val ruText = if (showRu) translated.getOrNull(index).orEmpty() else ""
                            Column(
                                Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isCurrent && line.timeMs != null) Color.White.copy(0.06f) else Color.Transparent)
                                    .clickable(enabled = line.timeMs != null) {
                                        vocalPopupOpen = false
                                        line.timeMs?.let { player.seekTo(it) }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    line.text,
                                    color = if (isCurrent) Color(0xFFF4F3EF) else Color(0xFF5D5C58),
                                    fontSize = if (isCurrent) 21.sp else 18.sp,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    textAlign = TextAlign.Start
                                )
                                if (ruText.isNotBlank()) {
                                    Text(
                                        ruText,
                                        color = if (isCurrent) Color(0xFF8EC5FF) else Color(0xFF4F5A66),
                                        fontSize = 14.sp,
                                        modifier = Modifier.padding(top = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom control bar (.npl-ctrl): Translate | Prev | Play/Pause | Next | Vocal Mic
            Box(
                Modifier.fillMaxWidth()
                    .background(Color(0xFF0A0A0D).copy(0.92f))
                    .border(1.dp, Color.White.copy(0.06f), RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1. Перевод (#nplTrBtn)
                    Box(
                        Modifier.size(46.dp)
                            .clip(CircleShape)
                            .background(if (showRu) Color(0xFFECEAE4) else Color.White.copy(0.07f))
                            .border(
                                1.dp,
                                if (showRu) Color.Transparent else Color.White.copy(0.10f),
                                CircleShape
                            )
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
                            Text("…", color = Color(0xFFECEAE4), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        } else {
                            TranslateIcon(color = if (showRu) Color.Black else Color(0xFFECEAE4))
                        }
                    }

                    // 2. Предыдущий (#nplPrev)
                    Box(
                        Modifier.size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                vocalPopupOpen = false
                                player.seekToPrevious()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        DoubleTriangleIcon(rotated = false)
                    }

                    // 3. Play / Pause (#nplPlay)
                    Box(
                        Modifier.size(62.dp)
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
                                Box(Modifier.size(5.dp, 20.dp).clip(RoundedCornerShape(2.dp)).background(Color.Black))
                                Box(Modifier.size(5.dp, 20.dp).clip(RoundedCornerShape(2.dp)).background(Color.Black))
                            }
                        } else {
                            Canvas(Modifier.size(22.dp)) {
                                val path = PathParser().parsePathString("M6 4l14 8-14 8z").toPath()
                                scale(size.width / 24f, pivot = Offset.Zero) {
                                    drawPath(path, Color.Black)
                                }
                            }
                        }
                    }

                    // 4. Следующий (#nplNext)
                    Box(
                        Modifier.size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                vocalPopupOpen = false
                                player.seekToNext()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        DoubleTriangleIcon(rotated = true)
                    }

                    // 5. Вокал / Микрофон (#nplVocalBtn + #nplVpop)
                    Box(contentAlignment = Alignment.Center) {
                        val micActive = vocalPopupOpen || vocalLevel < 5
                        Box(
                            Modifier.size(46.dp)
                                .clip(CircleShape)
                                .background(if (micActive) Color(0xFFECEAE4).copy(0.18f) else Color.White.copy(0.07f))
                                .border(
                                    1.dp,
                                    if (micActive) Color(0xFFECEAE4).copy(0.42f) else Color.White.copy(0.10f),
                                    CircleShape
                                )
                                .clickable { vocalPopupOpen = !vocalPopupOpen },
                            contentAlignment = Alignment.Center
                        ) {
                            MicVocalIcon(color = if (vocalLevel < 5) Color(0xFF8EC5FF) else Color(0xFFECEAE4))
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = vocalPopupOpen,
                            enter = fadeIn() + scaleIn(initialScale = 0.85f),
                            exit = fadeOut() + scaleOut(targetScale = 0.85f),
                            modifier = Modifier.offset(y = (-118).dp)
                        ) {
                            Column(
                                Modifier.width(52.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color(0xFF19191E))
                                    .border(1.dp, Color.White.copy(0.14f), RoundedCornerShape(18.dp))
                                    .pointerInput(Unit) { detectTapGestures { } }
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(5, 4, 3, 2, 1).forEach { lvl ->
                                    val on = lvl <= vocalLevel
                                    Box(
                                        Modifier.fillMaxWidth()
                                            .height(14.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { LyricsStore.vocalLevel = lvl },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            Modifier.width(if (on) 28.dp else 18.dp)
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(99.dp))
                                                .background(if (on) Color(0xFFECEAE4) else Color.White.copy(0.22f))
                                        )
                                    }
                                }
                            }
                        }
                    }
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
    Canvas(Modifier.size(21.dp)) {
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
    Canvas(Modifier.size(21.dp)) {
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
    Canvas(Modifier.size(26.dp)) {
        scale(size.width / 24f, pivot = Offset.Zero) {
            val stroke = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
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
