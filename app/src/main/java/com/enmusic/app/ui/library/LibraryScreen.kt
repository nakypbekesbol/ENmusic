package com.enmusic.app.ui.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.enmusic.app.data.Track

private val TextPrimary = Color(0xFFECEAE4)
private val TextMuted = Color(0xFF6E6D68)

@Composable
fun LibraryScreen(tracks: List<Track>, queueEmpty: Boolean, onPlay: (Int) -> Unit) {
    var showTracks by remember { mutableStateOf(false) }
    BackHandler(showTracks) { showTracks = false }

    Column(
        Modifier.fillMaxSize().background(Color.Black)
            .statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 20.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, top = 4.dp, bottom = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (showTracks) "Все треки" else "Библиотека",
                color = TextPrimary,
                fontSize = if (showTracks) 22.sp else 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.03).em,
                maxLines = 1
            )
            if (!showTracks) MenuButton()
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            contentPadding = PaddingValues(bottom = 170.dp)
        ) {
            if (showTracks) {
                if (tracks.isEmpty()) item { Text("пусто", color = TextMuted) }
                itemsIndexed(tracks) { index, track ->
                    PressRow(onClick = { onPlay(index) }) {
                        Column {
                            Text(
                                track.title, color = TextPrimary, fontSize = 16.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                            Text(track.artist, color = TextMuted, fontSize = 12.5.sp, maxLines = 1)
                        }
                    }
                }
            } else {
                items(Categories.filter { it.id in DefaultVisible }, key = { it.id }) { category ->
                    PressRow(onClick = { if (category.id == "all") showTracks = true }) {
                        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                            CategoryIcon(category)
                        }
                        Spacer(Modifier.width(16.dp))
                        Text(
                            category.label, color = TextPrimary, fontSize = 16.sp,
                            fontWeight = FontWeight(560), letterSpacing = (-0.01).em
                        )
                        if (category.id == "queue" && queueEmpty) {
                            Text(
                                "пусто", Modifier.padding(start = 26.dp),
                                color = TextMuted, fontSize = 12.5.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PressRow(onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        Modifier.fillMaxWidth()
            .scale(if (pressed) 0.985f else 1f)
            .clip(RoundedCornerShape(18.dp))
            .background(if (pressed) Color.White.copy(alpha = 0.065f) else Color.Transparent)
            .clickable(interaction, indication = null, onClick = onClick)
            .padding(11.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
private fun CategoryIcon(category: Category) {
    val paths = remember(category.id) {
        category.shapes.map { it to PathParser().parsePathString(it.path).toPath() }
    }
    Canvas(Modifier.size(27.dp)) {
        rotate(if (category.rotated) 180f else 0f) {
            scale(size.width / 24f, pivot = Offset.Zero) {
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
        }
    }
}

@Composable
private fun MenuButton() {
    Box(
        Modifier.size(42.dp).clip(CircleShape)
            .background(
                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.08f), Color(0x85101214)))
            )
            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(20.dp)) {
            val unit = size.width / 24f
            listOf(6f, 12f, 18f).forEach { y ->
                drawCircle(TextPrimary, 1.7f * unit, Offset(12f * unit, y * unit))
            }
        }
    }
}
