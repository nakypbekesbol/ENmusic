package com.enmusic.app.ui.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.enmusic.app.playback.PlaybackService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

// Таймер сна работает, пока жив процесс приложения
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
        while (true) { now = SystemClock.elapsedRealtime(); delay(1000) }
    }
    val left = ((SleepTimer.endsAt - now) / 1000).coerceAtLeast(0)

    Box(
        Modifier.fillMaxSize().background(Color(0x99000000))
            .pointerInput(Unit) { detectTapGestures { onClose() } },
        Alignment.BottomCenter
    ) {
        Column(
            Modifier.padding(16.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF151515))
                .pointerInput(Unit) { detectTapGestures { } }
                .padding(18.dp)
        ) {
            Text(
                if (left > 0) "Осталось %d:%02d".format(left / 60, left % 60) else "Таймер сна",
                color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 14.dp),
                Arrangement.spacedBy(8.dp)
            ) {
                listOf(15, 30, 60, 120).forEach { minutes ->
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF242426))
                            .clickable { SleepTimer.start(context, minutes) }
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("$minutes", color = Color.White, fontSize = 18.sp)
                        Text("мин", color = Color.Gray, fontSize = 11.sp)
                    }
                }
            }
            if (left > 0) {
                Text(
                    "Выключить таймер",
                    Modifier.clickable { SleepTimer.cancel() }.padding(top = 16.dp),
                    color = Color(0xFF8EC5FF)
                )
            }
        }
    }
}

private data class Line(val timeMs: Long?, val text: String)

private fun loadLyrics(title: String, artist: String): List<Line> {
    val url = "https://lrclib.net/api/search?track_name=" + Uri.encode(title) +
        if (artist == "Неизвестный исполнитель") "" else "&artist_name=" + Uri.encode(artist)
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
                Line(m.toLong() * 60_000 + (s.toDouble() * 1000).toLong(), text.trim())
            }
        }
    }
    val plain = items.firstOrNull { !it.isNull("plainLyrics") }?.getString("plainLyrics")
    return plain?.lines()?.map { Line(null, it) }.orEmpty()
}

@Composable
fun LyricsScreen(player: Player, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val title = player.mediaMetadata.title?.toString().orEmpty()
    val artist = player.mediaMetadata.artist?.toString().orEmpty()
    var lines by remember { mutableStateOf<List<Line>>(emptyList()) }
    var status by remember { mutableStateOf("Загрузка…") }
    var position by remember { mutableLongStateOf(0L) }
    val state = rememberLazyListState()

    LaunchedEffect(title, artist) {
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
    LaunchedEffect(player) {
        while (true) { position = player.currentPosition; delay(250) }
    }
    val active = lines.indexOfLast { it.timeMs != null && it.timeMs <= position }
    LaunchedEffect(active) {
        if (active >= 0) state.animateScrollToItem((active - 3).coerceAtLeast(0))
    }

    Column(
        Modifier.fillMaxSize().background(Color.Black)
            .pointerInput(Unit) { detectTapGestures { } }
            .padding(22.dp)
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("Текст", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("✕", Modifier.clickable(onClick = onClose).padding(10.dp), color = Color.White)
        }
        if (status.isNotEmpty()) {
            Text(status, Modifier.padding(top = 24.dp), color = Color.Gray)
        }
        LazyColumn(state = state, modifier = Modifier.fillMaxSize().padding(top = 14.dp)) {
            itemsIndexed(lines) { index, line ->
                Text(
                    line.text,
                    Modifier.fillMaxWidth()
                        .clickable(enabled = line.timeMs != null) {
                            line.timeMs?.let { player.seekTo(it) }
                        }
                        .padding(vertical = 8.dp),
                    color = if (line.timeMs == null || index == active) Color.White else Color.Gray,
                    fontSize = 20.sp, fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
