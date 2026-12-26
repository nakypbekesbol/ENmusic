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

private fun groupsFor(id: String, tracks: List<Track>): Map<String, List<Track>>? {
    val key: (Track) -> String = when (id) {
        "folders", "folders_tree" -> ({ t -> t.folder })
        "albums" -> ({ t -> t.album })
        "artists" -> ({ t -> t.artist })
        "album_artists" -> ({ t -> t.albumArtist })
        "albums_by_artist" -> ({ t -> "${t.albumArtist} — ${t.album}" })
        "genres" -> ({ t -> t.genre })
        "years" -> ({ t -> t.year })
        "composers" -> ({ t -> t.composer })
        else -> return null
    }
    return tracks.groupBy(key).toSortedMap(String.CASE_INSENSITIVE_ORDER)
}

@Composable
fun LibraryScreen(
    tracks: List<Track>,
    queueEmpty: Boolean,
    onPlay: (List<Track>, Int) -> Unit
) {
    var category by remember { mutableStateOf<Category?>(null) }
    var group by remember { mutableStateOf<String?>(null) }

    val groups = remember(category, tracks) { category?.let { groupsFor(it.id, tracks) } }
    val list = when {
        group != null -> groups?.get(group).orEmpty()
        category?.id == "all" -> tracks
        category?.id == "recently_added" -> tracks.sortedByDescending { it.dateAdded }
        else -> emptyList()
    }
    BackHandler(category != null) {
        if (group != null) group = null else category = null
    }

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
                group ?: category?.label ?: "Библиотека",
                Modifier.weight(1f),
                color = TextPrimary,
                fontSize = if (category != null) 22.sp else 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.03).em,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (category == null) MenuButton()
        }

        key(category, group) {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                contentPadding = PaddingValues(bottom = 170.dp)
            ) {
                if (category == null) {
                    items(Categories.filter { it.id in DefaultVisible }, key = { it.id }) { c ->
                        PressRow(onClick = { category = c }) {
                            Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                                CategoryIcon(c)
                            }
                            Spacer(Modifier.width(16.dp))
                            Text(
                                c.label, color = TextPrimary, fontSize = 16.sp,
                                fontWeight = FontWeight(560), letterSpacing = (-0.01).em
                            )
                            if (c.id == "queue" && queueEmpty) {
                                Text(
                                    "пусто", Modifier.padding(start = 26.dp),
                                    color = TextMuted, fontSize = 12.5.sp
                                )
                            }
                        }
                    }
                } else if (groups != null && group == null) {
                    items(groups.entries.toList()) { entry ->
                        PressRow(onClick = { group = entry.key }) {
                            Text(
                                entry.key, Modifier.weight(1f), color = TextPrimary,
                                fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                            Text("${entry.value.size}", color = TextMuted, fontSize = 12.5.sp)
                        }
                    }
                } else {
                    if (list.isEmpty()) item { Text("пусто", color = TextMuted) }
                    itemsIndexed(list) { index, track ->
                        PressRow(onClick = { onPlay(list, index) }) {
                            Column {
                                Text(
                                    track.title, color = TextPrimary, fontSize = 14.5.sp,
                                    fontWeight = FontWeight(560), maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    track.artist, color = TextMuted,
                                    fontSize = 12.5.sp, maxLines = 1
                                )
                            }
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
