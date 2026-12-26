package com.enmusic.app.ui.player

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay

private val TextPrimary = Color(0xFFECEAE4)
private val TextSecondary = Color(0xFF9C9B95)
private const val PREV = "M20.5 7.5v9L13 12ZM12 6.5v11L3 12Z"
private const val PLAY = "M8.4 5.4v13.2l10.6-6.6Z"
private const val PAUSE = "M7 5h3.5v14H7ZM13.5 5H17v14h-3.5Z"
private const val RING =
    "M26 2H38A12 12 0 0 1 50 14V38A12 12 0 0 1 38 50H14A12 12 0 0 1 2 38V14A12 12 0 0 1 14 2H26"

@Composable
fun MiniPlayer(player: Player, onOpen: () -> Unit) {
    var item by remember { mutableStateOf(player.currentMediaItem) }
    var playing by remember { mutableStateOf(player.isPlaying) }
    var progress by remember { mutableFloatStateOf(0f) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onEvents(p: Player, events: Player.Events) {
                item = p.currentMediaItem
                playing = p.isPlaying
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    LaunchedEffect(player) {
        while (true) {
            progress = if (player.duration > 0) {
                (player.currentPosition.toFloat() / player.duration).coerceIn(0f, 1f)
            } else 0f
            delay(250)
        }
    }

    // Нет трека: мини-плеер скрыт
    val current = item ?: return
    val toggle = { if (player.isPlaying) player.pause() else player.play() }

    Column {
        Row(
            Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Art(current.mediaMetadata.artworkUri, playing, progress, toggle)
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f).clickable(onClick = onOpen)) {
                Text(
                    current.mediaMetadata.title?.toString() ?: "Без названия",
                    color = TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    current.mediaMetadata.artist?.toString() ?: "Неизвестный исполнитель",
                    Modifier.padding(top = 2.dp), color = TextSecondary, fontSize = 12.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            Control(PREV, 34.dp) { player.seekToPrevious() }
            Control(if (playing) PAUSE else PLAY, 40.dp, filled = true, onClick = toggle)
            Control(PREV, 34.dp, turned = true) { player.seekToNext() }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(0.08f)))
        Spacer(Modifier.height(9.dp))
    }
}

@Composable
private fun Art(artwork: Any?, playing: Boolean, progress: Float, onClick: () -> Unit) {
    val angle = remember { Animatable(0f) }
    LaunchedEffect(playing) {
        if (playing) {
            angle.animateTo(
                angle.value + 360f,
                infiniteRepeatable(tween(4000, easing = LinearEasing))
            )
        }
    }
    val ring = remember { PathParser().parsePathString(RING).toPath() }
    Box(Modifier.size(52.dp).clickable(onClick = onClick), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            scale(size.width / 52f, pivot = Offset.Zero) {
                val measure = PathMeasure().apply { setPath(ring, false) }
                val done = Path()
                measure.getSegment(0f, measure.length * progress, done, true)
                drawPath(ring, Color.White.copy(0.12f), style = Stroke(2f))
                drawPath(done, Color(0xFFDFD7C6), style = Stroke(2f, cap = StrokeCap.Round))
            }
        }
        Box(
            Modifier.size(42.dp).clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1C1C1E)),
            Alignment.Center
        ) {
            Canvas(Modifier.size(24.dp).rotate(angle.value)) {
                val r = size.width / 24f
                drawCircle(TextPrimary.copy(0.35f), 9.5f * r, style = Stroke(1.65f * r))
                drawCircle(TextPrimary.copy(0.45f), 4.8f * r, style = Stroke(1.65f * r))
                drawCircle(TextPrimary, 1.8f * r)
                drawArc(
                    TextPrimary, -90f, 90f, false,
                    topLeft = Offset(2.5f * r, 2.5f * r),
                    size = androidx.compose.ui.geometry.Size(19f * r, 19f * r),
                    style = Stroke(1.65f * r, cap = StrokeCap.Round)
                )
            }
            AsyncImage(model = artwork, contentDescription = null, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun Control(
    data: String,
    box: Dp,
    filled: Boolean = false,
    turned: Boolean = false,
    onClick: () -> Unit
) {
    val path = remember(data) { PathParser().parsePathString(data).toPath() }
    Box(
        Modifier.size(box).clip(CircleShape)
            .background(if (filled) TextPrimary else Color.Transparent)
            .clickable(onClick = onClick),
        Alignment.Center
    ) {
        Canvas(Modifier.size(if (filled) 18.dp else 22.dp).rotate(if (turned) 180f else 0f)) {
            scale(size.width / 24f, pivot = Offset.Zero) {
                drawPath(path, if (filled) Color.Black else TextPrimary)
            }
        }
    }
}
