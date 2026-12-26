package com.enmusic.app.ui.player

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay

private val Gray = Color(0xFF888888)
private val Light = Color(0xFFF4F3EF)

private const val PREV = "M20.5 7.5v9L13 12ZM12 6.5v11L3 12Z"
private const val PLAY = "M8.4 5.4v13.2l10.6-6.6Z"
private const val PAUSE = "M7 5h3.5v14H7ZM13.5 5H17v14h-3.5Z"
private const val SHUFFLE = "M3 7h3c5 0 7 10 12 10h3M3 17h3c5 0 7-10 12-10h3M18 4l3 3-3 3M18 14l3 3-3 3"
private const val REPEAT = "M4 12V9a3 3 0 0 1 3-3h12M16 3l3 3-3 3M20 12v3a3 3 0 0 1-3 3H5M8 21l-3-3 3-3"

private fun time(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}

@Composable
fun PlayerScreen(player: Player, onClose: () -> Unit) {
    var tick by remember { mutableIntStateOf(0) }
    var drag by remember { mutableStateOf<Float?>(null) }
    var lyricsOpen by remember { mutableStateOf(false) }
    var timerOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onEvents(p: Player, events: Player.Events) { tick++ }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    LaunchedEffect(player) {
        while (true) { delay(250); tick++ }
    }

    // Чтение tick обновляет экран при изменениях плеера
    tick.let {
        val meta = player.mediaMetadata
        val duration = player.duration.coerceAtLeast(0L)
        val position = player.currentPosition
        val value = drag ?: if (duration > 0) position.toFloat() / duration else 0f

        BoxWithConstraints(
            Modifier.fillMaxSize().background(Color.Black)
                .pointerInput(Unit) { detectTapGestures { } }
                .systemBarsPadding()
        ) {
            val artSize = minOf(maxWidth - 44.dp, maxHeight * 0.52f)
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(start = 22.dp, end = 22.dp, top = 30.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier.size(80.dp, 24.dp).clickable(onClick = onClose),
                    Alignment.Center
                ) {
                    Box(Modifier.size(40.dp, 4.dp).clip(CircleShape).background(Color(0xFF555555)))
                }
                val shape = RoundedCornerShape(30.dp)
                Box(
                    Modifier.padding(bottom = 8.dp).size(artSize).clip(shape)
                        .background(Color(0xFF151515))
                        .border(1.dp, Color(0xFF333333), shape),
                    Alignment.Center
                ) {
                    Text("♪", color = Gray, fontSize = 64.sp)
                    AsyncImage(
                        model = meta.artworkUri,
                        contentDescription = "Обложка",
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        meta.title?.toString() ?: "Нет трека",
                        color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        meta.artist?.toString() ?: "",
                        color = Gray, fontSize = 16.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                Slider(
                    value = value,
                    onValueChange = { drag = it },
                    onValueChangeFinished = {
                        drag?.let { player.seekTo((it * duration).toLong()) }
                        drag = null
                    },
                    colors = SliderDefaults.colors(thumbColor = Light, activeTrackColor = Light)
                )
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text(time(position), color = Gray, fontSize = 13.sp)
                    Text(time(duration), color = Gray, fontSize = 13.sp)
                }
                Row(
                    Modifier.fillMaxWidth(), Arrangement.SpaceBetween,
                    Alignment.CenterVertically
                ) {
                    Button(onClick = { player.seekToPrevious() }) { Icon(PREV) }
                    Button(onClick = { player.seekBack() }) {
                        Text("−${player.seekBackIncrement / 1000}", color = Color.White)
                    }
                    Button(
                        onClick = { if (player.isPlaying) player.pause() else player.play() },
                        size = 68.dp, background = Light
                    ) { Icon(if (player.isPlaying) PAUSE else PLAY, Color.Black) }
                    Button(onClick = { player.seekForward() }) {
                        Text("+${player.seekForwardIncrement / 1000}", color = Color.White)
                    }
                    Button(onClick = { player.seekToNext() }) { Icon(PREV, turned = true) }
                }
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Button(onClick = { player.shuffleModeEnabled = !player.shuffleModeEnabled }) {
                        Icon(
                            SHUFFLE, if (player.shuffleModeEnabled) Light else Gray,
                            line = true
                        )
                    }
                    Button(onClick = { lyricsOpen = true }) {
                        Text("Текст", color = Color.White, fontSize = 13.sp)
                    }
                    Button(onClick = { timerOpen = true }) {
                        Icon(
                            "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18M12 7v5l3 2",
                            if (SleepTimer.endsAt > 0L) Light else Gray, line = true
                        )
                    }
                    Button(onClick = { player.repeatMode = (player.repeatMode + 2) % 3 }) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                REPEAT,
                                if (player.repeatMode == Player.REPEAT_MODE_OFF) Gray else Light,
                                line = true
                            )
                            if (player.repeatMode == Player.REPEAT_MODE_ONE) {
                                Text("1", color = Light, fontSize = 9.sp)
                            }
                        }
                    }
                }
            }
            if (lyricsOpen) LyricsScreen(player) { lyricsOpen = false }
            if (timerOpen) TimerPanel(context) { timerOpen = false }
        }
    }
}

@Composable
private fun Button(
    onClick: () -> Unit,
    size: Dp = 52.dp,
    background: Color = Color.Transparent,
    content: @Composable () -> Unit
) {
    Box(
        Modifier.size(size).clip(CircleShape).background(background).clickable(onClick = onClick),
        Alignment.Center
    ) { content() }
}

@Composable
private fun Icon(
    data: String,
    color: Color = Color.White,
    turned: Boolean = false,
    line: Boolean = false
) {
    val path = remember(data) { PathParser().parsePathString(data).toPath() }
    Canvas(Modifier.size(28.dp).rotate(if (turned) 180f else 0f)) {
        scale(size.width / 24f, pivot = Offset.Zero) {
            if (line) {
                drawPath(path, color, style = Stroke(1.8f, cap = StrokeCap.Round))
            } else {
                drawPath(path, color)
            }
        }
    }
}
