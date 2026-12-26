package com.enmusic.app.ui.player

import com.enmusic.app.playback.Equalizer
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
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
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object SleepTimer {
    private val handler = Handler(Looper.getMainLooper())
    private var task: Runnable? = null
    var endsAt by mutableLongStateOf(0L)
        private set
    var selected by mutableIntStateOf(30)
        private set

    // Как в HTML: чип только выбирает время, а идущий таймер перезапускается
    fun select(context: Context, minutes: Int) {
        selected = minutes
        if (endsAt > 0L) start(context, minutes)
    }

    fun start(context: Context, minutes: Int) {
        cancel()
        selected = minutes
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
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    val close = { visible.targetState = false }
    BackHandler(onBack = close)
    LaunchedEffect(visible.isIdle, visible.currentState) {
        if (visible.isIdle && !visible.currentState && !visible.targetState) onClose()
    }
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(SleepTimer.endsAt) {
        while (true) {
            now = SystemClock.elapsedRealtime()
            delay(250)
        }
    }
    val on = SleepTimer.endsAt > 0L
    val left = ((SleepTimer.endsAt - now) / 1000).coerceAtLeast(0)

    Box(
        Modifier.fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { close() } },
        Alignment.BottomCenter
    ) {
        androidx.compose.animation.AnimatedVisibility(
            visibleState = visible,
            enter = slideInVertically(tween(250)) { it * 13 / 10 },
            exit = slideOutVertically(tween(250)) { it * 13 / 10 }
        ) {
            // .np-timer
            Column(
                Modifier.navigationBarsPadding()
                    .padding(12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFF1C1C1E))
                    .pointerInput(Unit) { detectTapGestures { } }
                    .padding(18.dp)
            ) {
                // .np-th
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (on) "Выключится через %d:%02d".format(left / 60, left % 60) else "Таймер сна",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    TimerSwitch(on) {
                        if (on) SleepTimer.cancel() else SleepTimer.start(context, SleepTimer.selected)
                    }
                }
                // .np-chips
                Row(
                    Modifier.fillMaxWidth(),
                    Arrangement.spacedBy(8.dp)
                ) {
                    listOf(15, 30, 60, 120).forEach { minutes ->
                        val active = minutes == SleepTimer.selected
                        val content = if (active) Color.Black else Color.White
                        Column(
                            Modifier.weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (active) Color(0xFFECEAE4) else Color(0xFF2C2C2E))
                                .clickable { SleepTimer.select(context, minutes) }
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("$minutes", color = content, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "мин",
                                color = content.copy(alpha = 0.6f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

// #npSw
@Composable
private fun TimerSwitch(checked: Boolean, onToggle: () -> Unit) {
    val knob by animateDpAsState(
        targetValue = if (checked) 23.dp else 3.dp,
        animationSpec = tween(200),
        label = "timerKnob"
    )
    Box(
        Modifier.size(50.dp, 30.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(if (checked) Color(0xFF3B82F6) else Color(0xFF48484A))
            .toggleable(value = checked, role = Role.Switch, onValueChange = { onToggle() })
    ) {
        Box(
            Modifier.offset(x = knob, y = 3.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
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
    var vocalReady by mutableStateOf(false)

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
    var vocalScanning by remember { mutableStateOf(false) }
    val context = LocalContext.current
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
            Text(
                "Текст",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.02).em
            )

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

        // .npl-banner (centered lines, no pill behind active line, gold #c6b16a translation)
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
                        val isCurrent = line.timeMs == null || index == active
                        val ruText = if (showRu) translated.getOrNull(index).orEmpty() else ""
                        Column(
                            Modifier.fillMaxWidth()
                                .clickable(enabled = line.timeMs != null) {
                                    vocalPopupOpen = false
                                    line.timeMs?.let { player.seekTo(it) }
                                },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                line.text,
                                color = if (isCurrent) Color.White else Color.White.copy(0.36f),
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

            // .npl-vocal-slot (#nplVocalBtn + #nplVpop)
            Box(Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = vocalPopupOpen,
                    enter = fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 12 },
                    exit = fadeOut(tween(220)) + slideOutVertically(tween(220)) { it / 12 },
                    modifier = Modifier.align(Alignment.TopEnd)
                        .offset(x = (-6).dp, y = (-80).dp)
                        .wrapContentSize(Alignment.TopEnd, unbounded = true)
                ) {
                    VocalSlider(vocalLevel) { next ->
                        if (next != LyricsStore.vocalLevel) {
                            LyricsStore.vocalLevel = next
                            Equalizer.setVocal(next)
                            // Уровень виден по столбикам, сообщение только при полном выключении
                            if (next == 0) {
                                Toast.makeText(context, "Вокал выключен", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }

                // Пульсация сканирования (nplMicPulse, 0.6 с)
                val pulse = if (vocalScanning) {
                    val transition = rememberInfiniteTransition(label = "micPulse")
                    val value by transition.animateFloat(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            tween(300, easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)),
                            RepeatMode.Reverse
                        ),
                        label = "micPulseValue"
                    )
                    value
                } else null

                Box(
                    Modifier.size(46.dp)
                        .graphicsLayer {
                            if (pulse != null) {
                                alpha = 1f - 0.75f * pulse
                                scaleX = 1.06f - 0.11f * pulse
                                scaleY = 1.06f - 0.11f * pulse
                                compositingStrategy = CompositingStrategy.ModulateAlpha
                            } else {
                                alpha = if (LyricsStore.vocalLevel < 5) 1f else 0.78f
                            }
                        }
                        .clickable {
                            if (vocalScanning) return@clickable
                            if (vocalPopupOpen) {
                                vocalPopupOpen = false
                            } else if (LyricsStore.vocalReady) {
                                vocalPopupOpen = true
                            } else {
                                vocalScanning = true
                                scope.launch {
                                    delay(3000)
                                    vocalScanning = false
                                    LyricsStore.vocalReady = true
                                    vocalPopupOpen = true
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    MicVocalIcon(color = Color.White, glow = if (pulse != null) 1f - pulse else 0f)
                }
            }
        }
    }
}

// Лесенка уровня 0..5: нажатие и вертикальное перетаскивание
@Composable
private fun VocalSlider(level: Int, onLevel: (Int) -> Unit) {
    val latest by rememberUpdatedState(onLevel)
    Column(
        Modifier.pointerInput(Unit) {
            val pad = 6.dp.toPx()
            fun levelAt(y: Float): Int {
                val height = (size.height - pad * 2).coerceAtLeast(1f)
                return (((size.height - pad - y) / height).coerceIn(0f, 1f) * 5).roundToInt()
            }
            awaitEachGesture {
                val down = awaitFirstDown()
                down.consume()
                latest(levelAt(down.position.y))
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    change.consume()
                    if (!change.pressed) break
                    latest(levelAt(change.position.y))
                }
            }
        }
            .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        listOf(5 to 24.dp, 4 to 19.dp, 3 to 14.dp, 2 to 10.dp, 1 to 6.dp).forEach { (step, barWidth) ->
            val color by animateColorAsState(
                targetValue = if (step <= level) Color(0xFFECEAE4) else Color.White.copy(0.22f),
                animationSpec = tween(120),
                label = "vocalBar"
            )
            Box(Modifier.size(26.dp, 8.dp), contentAlignment = Alignment.CenterEnd) {
                Box(
                    Modifier.size(barWidth, 4.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(color)
                )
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
private fun MicVocalIcon(color: Color, glow: Float = 0f) {
    val body = remember { PathParser().parsePathString("M12 2.5a3 3 0 0 1 3 3v5a3 3 0 0 1-6 0v-5a3 3 0 0 1 3-3Z").toPath() }
    val arc = remember { PathParser().parsePathString("M5.5 11a6.5 6.5 0 0 0 13 0").toPath() }
    val stem = remember { PathParser().parsePathString("M12 17.5V21").toPath() }
    Canvas(Modifier.size(26.dp)) {
        scale(size.width / 24f, pivot = Offset.Zero) {
            val style = Stroke(1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            if (glow > 0f) {
                // drop-shadow(0 0 10px rgba(255,255,255,.7))
                val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
                paint.style = android.graphics.Paint.Style.STROKE
                paint.strokeWidth = 1.9f
                paint.strokeCap = android.graphics.Paint.Cap.ROUND
                paint.color = color.toArgb()
                paint.setShadowLayer(
                    10f * 24f / 26f,
                    0f,
                    0f,
                    Color.White.copy(alpha = 0.7f * glow).toArgb()
                )
                drawIntoCanvas { canvas ->
                    listOf(body, arc, stem).forEach {
                        canvas.nativeCanvas.drawPath(it.asAndroidPath(), paint)
                    }
                }
            }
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
