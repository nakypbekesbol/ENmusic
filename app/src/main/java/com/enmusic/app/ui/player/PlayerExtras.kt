package com.enmusic.app.ui.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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

data class LyricLine(val timeMs: Long?, val text: String)

object LyricsStore {
    var lines by mutableStateOf<List<LyricLine>>(emptyList())
        private set
    var status by mutableStateOf("")
        private set
    var liveEnabled by mutableStateOf(false)
    private var loadedKey by mutableStateOf("")

    suspend fun ensureLoaded(title: String, artist: String) {
        val key = "$title|$artist"
        if (title.isBlank() || key == loadedKey) return
        loadedKey = key
        lines = emptyList()
        status = "Загрузка…"
        val result = withContext(Dispatchers.IO) { runCatching { loadLyrics(title, artist) } }
        if (loadedKey != key) return
        lines = result.getOrDefault(emptyList())
        status = when {
            result.isFailure -> "Не удалось загрузить текст"
            lines.isEmpty() -> "Текст не найден"
            else -> ""
        }
    }
}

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

private fun loadLyrics(title: String, artist: String): List<LyricLine> {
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
    val title = player.mediaMetadata.title?.toString().orEmpty()
    val artist = player.mediaMetadata.artist?.toString().orEmpty()
    var translated by remember(title, artist) { mutableStateOf<List<String>>(emptyList()) }
    var showRu by remember(title, artist) { mutableStateOf(false) }
    var translating by remember(title, artist) { mutableStateOf(false) }
    var position by remember { mutableLongStateOf(0L) }
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(title, artist) {
        LyricsStore.ensureLoaded(title, artist)
    }
    LaunchedEffect(player) {
        while (true) {
            position = player.currentPosition
            delay(200)
        }
    }
    val lines = LyricsStore.lines
    val status = LyricsStore.status
    val active = lines.indexOfLast { it.timeMs != null && it.timeMs <= position }
    LaunchedEffect(active) {
        if (active >= 0) state.animateScrollToItem((active - 2).coerceAtLeast(0))
    }

    Column(
        Modifier.fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .pointerInput(Unit) { detectTapGestures { } }
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 8.dp),
            Arrangement.SpaceBetween,
            Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Text("Слова", color = Color(0xFFECEAE4), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(
                    "$title — $artist",
                    color = Color(0xFF888888),
                    fontSize = 12.5.sp,
                    maxLines = 1
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                // Кнопка LIVE — включает бегущую строку караоке прямо в плеере
                Row(
                    Modifier.clip(RoundedCornerShape(99.dp))
                        .background(if (LyricsStore.liveEnabled) Color(0xFF281919) else Color.White.copy(0.08f))
                        .border(
                            1.dp,
                            if (LyricsStore.liveEnabled) Color(0xFFFF453A).copy(0.65f) else Color.Transparent,
                            RoundedCornerShape(99.dp)
                        )
                        .clickable { LyricsStore.liveEnabled = !LyricsStore.liveEnabled }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        Modifier.size(6.dp)
                            .clip(CircleShape)
                            .background(if (LyricsStore.liveEnabled) Color(0xFFFF453A) else Color(0xFF777777))
                    )
                    Text(
                        "LIVE",
                        color = Color(0xFFECEAE4),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp
                    )
                }

                if (lines.isNotEmpty()) {
                    val activePill = showRu
                    Box(
                        Modifier.clip(RoundedCornerShape(99.dp))
                            .background(if (activePill) Color(0xFFECEAE4) else Color.White.copy(0.08f))
                            .clickable(enabled = !translating) {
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
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            if (translating) "…" else "Перевод",
                            color = if (activePill) Color.Black else Color(0xFFECEAE4),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Box(
                    Modifier.clip(RoundedCornerShape(99.dp))
                        .background(Color.White.copy(0.08f))
                        .clickable(onClick = onClose)
                        .padding(horizontal = 13.dp, vertical = 6.dp)
                ) {
                    Text("✕", color = Color(0xFFECEAE4), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (status.isNotEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(status, color = Color(0xFF888888), fontSize = 15.sp)
            }
        } else {
            LazyColumn(
                state = state,
                contentPadding = PaddingValues(top = 24.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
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
                                line.timeMs?.let { player.seekTo(it) }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            line.text,
                            color = if (isCurrent) Color(0xFFECEAE4) else Color(0xFF626266),
                            fontSize = if (isCurrent) 21.sp else 18.sp,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Start
                        )
                        if (ruText.isNotBlank()) {
                            Text(
                                ruText,
                                color = if (isCurrent) Color(0xFF8EC5FF) else Color(0xFF4F5A66),
                                fontSize = 14.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
