package com.enmusic.app.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import com.enmusic.app.ui.library.Shape
import kotlinx.coroutines.delay

private val Gray = Color(0xFF888888)
private val Light = Color(0xFFF4F3EF)
private val PlayBg = Color(0xFFECEAE4)

private const val PLAY_PATH = "M8.4 5.4v13.2l10.6-6.6Z"
private const val PAUSE_PATH = "M7 5h3.5v14H7ZM13.5 5H17v14h-3.5Z"

private val IconPrev = listOf(
    Shape("M20.5 7.5v9L13 12Z", fill = 0xFFFFFFFF, stroke = 0xFFFFFFFF, width = 2.6f, alpha = 0.4f),
    Shape("M12 6.5v11L3 12Z", fill = 0xFFFFFFFF, stroke = 0xFFFFFFFF, width = 2.6f)
)

private val IconBackArc = listOf(
    Shape("M20 13a8 8 0 1 1-8-8", stroke = 0xFFFFFFFF, width = 2f, alpha = 0.4f),
    Shape("m13.5 2.5-3 2.5 3 2.5", stroke = 0xFFFFFFFF, width = 2f)
)

private val IconFwdArc = listOf(
    Shape("M4 13a8 8 0 1 0 8-8", stroke = 0xFFFFFFFF, width = 2f, alpha = 0.4f),
    Shape("m10.5 2.5 3 2.5-3 2.5", stroke = 0xFFFFFFFF, width = 2f)
)

private val IconToolQueue = listOf(
    Shape("M3.5 6h11M3.5 12h8M3.5 18h5", stroke = 0xFF9B82D6, width = 2f),
    Shape("M17.5 17V6l3.5.8", stroke = 0xFF614E91, width = 2f, alpha = 0.4f),
    Shape("M12.2 17.5a2.8 2.8 0 1 0 5.6 0a2.8 2.8 0 1 0-5.6 0Z", fill = 0xFF9B82D6)
)

private val IconToolRepeat = listOf(
    Shape("M4 11.5V10a4 4 0 0 1 4-4h11M20 12.5V14a4 4 0 0 1-4 4H5", stroke = 0xFF387D6D, width = 2f, alpha = 0.4f),
    Shape("m16.5 3 3 3-3 3M7.5 15l-3 3 3 3", stroke = 0xFF5AB5A0, width = 2f)
)

private val IconToolLyrics = listOf(
    Shape("M3 7a4 4 0 0 1 4-4h10a4 4 0 0 1 4 4v10a4 4 0 0 1-4 4H7a4 4 0 0 1-4-4Z", fill = 0xFF3F6599, alpha = 0.4f),
    Shape("M7.5 8h9M7.5 12h9M7.5 16h5", stroke = 0xFF6899DE, width = 2f)
)

private val IconToolTimer = listOf(
    Shape("M3.5 13.5a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0-17 0Z", fill = 0xFF8C6E35, alpha = 0.4f),
    Shape("M10 2.5h4M12 9.5v4l2.5 2", stroke = 0xFFD4AB5C, width = 2f)
)

private val IconToolLike = listOf(
    Shape("M4.1 10h.8A1.6 1.6 0 0 1 6.5 11.6v7.8A1.6 1.6 0 0 1 4.9 21h-.8a1.6 1.6 0 0 1-1.6-1.6v-7.8A1.6 1.6 0 0 1 4.1 10Z", fill = 0xFFD96C82),
    Shape("M8 10.8c1.8-1.5 3-3.8 3.4-6.3.2-1.2 1-1.8 2-1.6 1.5.3 2.3 1.6 2 3.4L14.9 9h3.9c1.9 0 3 1.6 2.6 3.4l-1.4 6c-.4 1.7-1.7 2.6-3.4 2.6H8Z", fill = 0xFFD96C82)
)

private fun fmtTime(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}

private fun formatBadge(player: Player): String {
    var codec = ""
    var sampleRate = 0
    var bitDepth = 0
    runCatching {
        for (g in player.currentTracks.groups) {
            if (g.type == C.TRACK_TYPE_AUDIO && g.isSelected) {
                val f = g.getTrackFormat(0)
                val mime = f.sampleMimeType.orEmpty().lowercase()
                codec = when {
                    mime.contains("flac") -> "FLAC"
                    mime.contains("alac") -> "ALAC"
                    mime.contains("wav") || mime.contains("raw") -> "WAV"
                    mime.contains("opus") -> "OPUS"
                    mime.contains("vorbis") || mime.contains("ogg") -> "OGG"
                    mime.contains("aac") || mime.contains("mp4") -> "AAC"
                    mime.contains("mpeg") -> "MP3"
                    else -> mime.substringAfter('/').uppercase().ifBlank { "AUDIO" }
                }
                sampleRate = f.sampleRate
                bitDepth = when (f.pcmEncoding) {
                    C.ENCODING_PCM_16BIT -> 16
                    C.ENCODING_PCM_24BIT -> 24
                    C.ENCODING_PCM_32BIT -> 32
                    C.ENCODING_PCM_FLOAT -> 32
                    else -> if (codec == "FLAC" || codec == "WAV") 16 else 0
                }
            }
        }
    }
    if (codec.isBlank()) codec = "AUDIO"
    val parts = mutableListOf(codec)
    if (bitDepth > 0) parts += "$bitDepth БИТ"
    if (sampleRate > 0) {
        val khz = sampleRate / 1000f
        val txt = if (khz % 1f == 0f) "${khz.toInt()}" else "%.1f".format(khz).replace('.', ',')
        parts += "$txt КГЦ"
    }
    return parts.joinToString(" · ")
}

@Composable
fun PlayerScreen(player: Player, onClose: () -> Unit) {
    var tick by remember { mutableIntStateOf(0) }
    var drag by remember { mutableStateOf<Float?>(null) }
    var lyricsOpen by remember { mutableStateOf(false) }
    var timerOpen by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var viewMode by rememberSaveable { mutableStateOf(PlayerViewMode.NORMAL) }
    var rating by remember { mutableIntStateOf(0) }
    val context = LocalContext.current

    BackHandler {
        when {
            menuOpen -> menuOpen = false
            lyricsOpen -> lyricsOpen = false
            timerOpen -> timerOpen = false
            else -> onClose()
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onEvents(p: Player, events: Player.Events) { tick++ }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    LaunchedEffect(player) {
        while (true) {
            delay(if (LyricsStore.liveEnabled) 90 else 250)
            tick++
        }
    }

    tick.let {
        val curItem = player.currentMediaItem
        val curId = curItem?.mediaId ?: "${player.currentMediaItemIndex}"
        val meta = player.mediaMetadata
        val titleStr = meta.title?.toString().orEmpty()
        val artistStr = meta.artist?.toString().orEmpty()
        val duration = player.duration.coerceAtLeast(0L)
        val position = player.currentPosition
        val value = (drag ?: if (duration > 0) position.toFloat() / duration else 0f).coerceIn(0f, 1f)
        val spec = formatBadge(player)
        val isFull = viewMode == PlayerViewMode.FULL
        val liveOn = LyricsStore.liveEnabled

        LaunchedEffect(liveOn, titleStr, artistStr) {
            if (liveOn) LyricsStore.ensureLoaded(titleStr, artistStr)
        }

        BoxWithConstraints(
            Modifier.fillMaxSize()
                .background(Color.Black)
                .pointerInput(Unit) { detectTapGestures { } }
        ) {
            val screenW = maxWidth
            val screenH = maxHeight

            // Полный вид: обложка вплотную сверху без белой полоски, лёгкий туман только у самого низа
            if (isFull) {
                Box(
                    Modifier.fillMaxWidth()
                        .fillMaxHeight(0.60f)
                        .align(Alignment.TopCenter)
                        .background(Color.Black)
                ) {
                    key(curId, meta.artworkUri) {
                        AsyncImage(
                            model = meta.artworkUri,
                            contentDescription = "Обложка",
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                0.00f to Color.Black.copy(alpha = 0.14f),
                                0.12f to Color.Transparent,
                                0.72f to Color.Transparent,
                                0.86f to Color.Black.copy(alpha = 0.38f),
                                0.95f to Color.Black.copy(alpha = 0.82f),
                                1.00f to Color.Black
                            )
                        )
                    )
                }
                Box(
                    Modifier.fillMaxWidth()
                        .height(48.dp)
                        .align(Alignment.TopCenter)
                        .clickable(onClick = onClose)
                )
            }

            Column(
                Modifier.fillMaxSize()
                    .then(if (isFull) Modifier.navigationBarsPadding() else Modifier.statusBarsPadding().navigationBarsPadding())
                    .padding(start = 22.dp, end = 22.dp, top = if (isFull) 12.dp else 10.dp, bottom = 18.dp),
                verticalArrangement = if (isFull) {
                    Arrangement.spacedBy(10.dp, Alignment.Bottom)
                } else {
                    Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
                },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!isFull) {
                    Box(
                        Modifier.size(80.dp, 22.dp).clickable(onClick = onClose),
                        Alignment.Center
                    ) {
                        Box(
                            Modifier.size(40.dp, 4.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF555555))
                        )
                    }

                    if (viewMode == PlayerViewMode.CAROUSEL) {
                        CarouselArtwork(player, curId)
                    } else {
                        val artSize = minOf(screenW - 44.dp, screenH * 0.48f)
                        val shape = RoundedCornerShape(30.dp)
                        Box(
                            Modifier.padding(bottom = 6.dp)
                                .size(artSize)
                                .clip(shape)
                                .background(Color(0xFF151515))
                                .border(1.dp, Color(0xFF333333), shape),
                            Alignment.Center
                        ) {
                            Text("♪", color = Gray, fontSize = 64.sp)
                            key(curId, meta.artworkUri) {
                                AsyncImage(
                                    model = meta.artworkUri,
                                    contentDescription = "Обложка",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                // Название, исполнитель и кнопка •••
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            titleStr.ifBlank { "Нет трека" },
                            color = Color.White,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            artistStr,
                            color = Gray,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        "•••",
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clip(CircleShape)
                            .clickable { menuOpen = true }
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }

                // Тонкая полоса прогресса с круглым белым ползунком (как в HTML)
                RoundSeekBar(
                    value = value,
                    onChange = { drag = it },
                    onFinish = {
                        drag?.let { player.seekTo((it * duration).toLong()) }
                        drag = null
                    }
                )
                Row(
                    Modifier.fillMaxWidth().offset(y = (-6).dp),
                    Arrangement.SpaceBetween
                ) {
                    Text(fmtTime(if (drag != null) (value * duration).toLong() else position), color = Gray, fontSize = 13.sp)
                    Text(fmtTime(duration), color = Gray, fontSize = 13.sp)
                }

                // Кнопка выключения ● LIVE × над форматом
                if (liveOn) {
                    Row(
                        Modifier.clip(RoundedCornerShape(99.dp))
                            .background(Color(0xFF18181A))
                            .border(1.dp, Color.White.copy(0.26f), RoundedCornerShape(99.dp))
                            .clickable { LyricsStore.liveEnabled = false }
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(Color(0xFFFF453A)))
                        Text(
                            "LIVE ×",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }

                // Формат (FLAC · 16 БИТ · 44,1 КГЦ)
                Box(
                    Modifier.clip(RoundedCornerShape(99.dp))
                        .background(Color(0xFF06162A))
                        .border(1.dp, Color(0xFF1D4D80), RoundedCornerShape(99.dp))
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text(
                        spec,
                        color = Color(0xFF8EC5FF),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Основные кнопки управления (ровно 10 сек назад/вперёд как в HTML)
                Row(
                    Modifier.fillMaxWidth(),
                    Arrangement.SpaceBetween,
                    Alignment.CenterVertically
                ) {
                    CircleBtn(onClick = { player.seekToPrevious() }) {
                        DuoIcon(IconPrev, size = 30.dp)
                    }
                    CircleBtn(onClick = { player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L)) }) {
                        Box(contentAlignment = Alignment.Center) {
                            DuoIcon(IconBackArc, size = 30.dp)
                            Text(
                                "10",
                                color = Color.White,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.offset(y = 2.dp)
                            )
                        }
                    }
                    CircleBtn(
                        onClick = { if (player.isPlaying) player.pause() else player.play() },
                        size = 76.dp,
                        background = PlayBg
                    ) {
                        SolidPathIcon(if (player.isPlaying) PAUSE_PATH else PLAY_PATH, Color.Black, 30.dp)
                    }
                    CircleBtn(onClick = {
                        val target = player.currentPosition + 10_000L
                        player.seekTo(if (duration > 0L) target.coerceAtMost(duration) else target)
                    }) {
                        Box(contentAlignment = Alignment.Center) {
                            DuoIcon(IconFwdArc, size = 30.dp)
                            Text(
                                "10",
                                color = Color.White,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.offset(y = 2.dp)
                            )
                        }
                    }
                    CircleBtn(onClick = { player.seekToNext() }) {
                        DuoIcon(IconPrev, size = 30.dp, rotate180 = true)
                    }
                }

                // Нижний блок: либо живой караоке LIVE поток, либо 5 цветных иконок
                if (liveOn) {
                    LiveLyricsTicker(
                        lines = LyricsStore.lines,
                        positionMs = position,
                        status = LyricsStore.status,
                        onClick = { lyricsOpen = true }
                    )
                } else {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 4.dp, start = 4.dp, end = 4.dp),
                        Arrangement.SpaceBetween,
                        Alignment.CenterVertically
                    ) {
                        CircleBtn(onClick = onClose, size = 48.dp) {
                            DuoIcon(IconToolQueue, size = 25.dp)
                        }
                        CircleBtn(
                            onClick = { player.repeatMode = (player.repeatMode + 2) % 3 },
                            size = 48.dp
                        ) {
                            Box(
                                Modifier.alpha(if (player.repeatMode == Player.REPEAT_MODE_OFF) 0.6f else 1f),
                                contentAlignment = Alignment.Center
                            ) {
                                DuoIcon(IconToolRepeat, size = 25.dp)
                                if (player.repeatMode == Player.REPEAT_MODE_ONE) {
                                    Text("1", color = Color(0xFF5AB5A0), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        CircleBtn(
                            onClick = { lyricsOpen = true },
                            size = 54.dp,
                            background = Color.White.copy(alpha = 0.08f)
                        ) {
                            DuoIcon(IconToolLyrics, size = 25.dp)
                        }
                        CircleBtn(onClick = { timerOpen = true }, size = 48.dp) {
                            DuoIcon(
                                IconToolTimer,
                                size = 25.dp,
                                modifier = Modifier.alpha(if (SleepTimer.endsAt > 0L) 1f else 0.6f)
                            )
                        }
                        CircleBtn(onClick = { rating = if (rating >= 4) 0 else 5 }, size = 48.dp) {
                            DuoIcon(
                                IconToolLike,
                                size = 24.dp,
                                modifier = Modifier.alpha(if (rating >= 4) 1f else 0.6f)
                            )
                        }
                    }
                }
            }

            if (menuOpen) {
                TrackMenuCard(
                    player = player,
                    viewMode = viewMode,
                    rating = rating,
                    formatText = spec,
                    durationText = fmtTime(duration),
                    onRatingChange = { rating = it },
                    onViewModeChange = { viewMode = it },
                    onOpenLyrics = { lyricsOpen = true },
                    onClose = { menuOpen = false }
                )
            }
            if (lyricsOpen) LyricsScreen(player) { lyricsOpen = false }
            if (timerOpen) TimerPanel(context) { timerOpen = false }
        }
    }
}

@Composable
private fun RoundSeekBar(
    value: Float,
    onChange: (Float) -> Unit,
    onFinish: () -> Unit
) {
    Box(
        Modifier.fillMaxWidth()
            .height(28.dp)
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    onChange((pos.x / size.width).coerceIn(0f, 1f))
                    onFinish()
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = { onFinish() },
                    onDragCancel = { onFinish() }
                ) { change, _ ->
                    change.consume()
                    onChange((change.position.x / size.width).coerceIn(0f, 1f))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxWidth().height(28.dp)) {
            val cy = size.height / 2f
            val r = 7.dp.toPx()
            val trackW = (size.width - r * 2f).coerceAtLeast(1f)
            val tx = r + value.coerceIn(0f, 1f) * trackW
            val stroke = 3.5.dp.toPx()

            drawLine(
                color = Color(0xFF4B4B4E),
                start = Offset(r, cy),
                end = Offset(size.width - r, cy),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Light,
                start = Offset(r, cy),
                end = Offset(tx, cy),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = Light,
                radius = r,
                center = Offset(tx, cy)
            )
        }
    }
}

@Composable
private fun LiveLyricsTicker(
    lines: List<LyricLine>,
    positionMs: Long,
    status: String,
    onClick: () -> Unit
) {
    val activeIdx = lines.indexOfLast { it.timeMs != null && it.timeMs <= positionMs }
    val curLine = when {
        activeIdx >= 0 -> lines[activeIdx]
        lines.isNotEmpty() -> lines[0]
        else -> null
    }
    val nextLine = when {
        activeIdx >= 0 && activeIdx + 1 < lines.size -> lines[activeIdx + 1]
        activeIdx < 0 && lines.size > 1 -> lines[1]
        else -> null
    }
    val progress = if (curLine?.timeMs != null) {
        val start = curLine.timeMs
        val end = nextLine?.timeMs ?: (start + 4000L)
        ((positionMs - start).toFloat() / (end - start).coerceAtLeast(300L)).coerceIn(0f, 1f)
    } else {
        1f
    }

    Box(
        Modifier.fillMaxWidth()
            .height(66.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        if (curLine == null) {
            Text(
                status.ifBlank { "Нажмите, чтобы открыть слова" },
                color = Color.White.copy(0.45f),
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        } else {
            AnimatedContent(
                targetState = activeIdx,
                transitionSpec = {
                    (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut())
                },
                label = "live_lyric"
            ) { idx ->
                val c = lines.getOrNull(idx.coerceAtLeast(0))
                val n = lines.getOrNull(idx.coerceAtLeast(0) + 1)
                val p = if (idx == activeIdx) progress else 0f
                val karaBrush = Brush.horizontalGradient(
                    0.0f to Color.White,
                    p.coerceIn(0.01f, 0.99f) to Color.White,
                    (p + 0.04f).coerceIn(0.02f, 1.0f) to Color.White.copy(0.32f),
                    1.0f to Color.White.copy(0.32f)
                )
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        c?.text.orEmpty(),
                        style = TextStyle(
                            brush = karaBrush,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    if (n != null) {
                        Text(
                            n.text,
                            color = Color.White.copy(0.30f),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CarouselArtwork(player: Player, curId: String) {
    val curIdx = player.currentMediaItemIndex
    val count = player.mediaItemCount
    val prevItem = if (count > 1 && curIdx > 0) player.getMediaItemAt(curIdx - 1) else null
    val nextItem = if (count > 1 && curIdx + 1 < count) player.getMediaItemAt(curIdx + 1) else null
    val curArt = player.mediaMetadata.artworkUri

    Box(
        Modifier.fillMaxWidth().height(260.dp),
        contentAlignment = Alignment.Center
    ) {
        if (prevItem != null) {
            key("prev", prevItem.mediaId, prevItem.mediaMetadata.artworkUri) {
                AsyncImage(
                    model = prevItem.mediaMetadata.artworkUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(168.dp)
                        .offset(x = (-104).dp)
                        .graphicsLayer {
                            rotationY = 32f
                            alpha = 0.55f
                            cameraDistance = 12 * density
                        }
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { player.seekToPrevious() }
                )
            }
        }
        if (nextItem != null) {
            key("next", nextItem.mediaId, nextItem.mediaMetadata.artworkUri) {
                AsyncImage(
                    model = nextItem.mediaMetadata.artworkUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(168.dp)
                        .offset(x = 104.dp)
                        .graphicsLayer {
                            rotationY = -32f
                            alpha = 0.55f
                            cameraDistance = 12 * density
                        }
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { player.seekToNext() }
                )
            }
        }
        val shape = RoundedCornerShape(26.dp)
        Box(
            Modifier.size(230.dp)
                .clip(shape)
                .background(Color(0xFF151515))
                .border(1.dp, Color(0xFF333333), shape),
            contentAlignment = Alignment.Center
        ) {
            Text("♪", color = Gray, fontSize = 54.sp)
            key("cur", curId, curArt) {
                AsyncImage(
                    model = curArt,
                    contentDescription = "Обложка",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun CircleBtn(
    onClick: () -> Unit,
    size: Dp = 52.dp,
    background: Color = Color.Transparent,
    content: @Composable () -> Unit
) {
    Box(
        Modifier.size(size)
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick),
        Alignment.Center
    ) { content() }
}

@Composable
private fun SolidPathIcon(data: String, color: Color, size: Dp) {
    val path = remember(data) { PathParser().parsePathString(data).toPath() }
    Canvas(Modifier.size(size)) {
        scale(this.size.width / 24f, pivot = Offset.Zero) {
            drawPath(path, color)
        }
    }
}
