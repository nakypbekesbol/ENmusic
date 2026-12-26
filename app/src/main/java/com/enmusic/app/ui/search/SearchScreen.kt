package com.enmusic.app.ui.search

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.enmusic.app.data.Track

private val TextPrimary = Color(0xFFECEAE4)
private val TextMuted = Color(0xFF6E6D68)
private val PillBrush = Brush.linearGradient(
    listOf(Color(0xFF26282A), Color(0xFF16181A), Color(0xFF090A0B))
)

@Composable
fun SearchScreen(tracks: List<Track>, onBack: () -> Unit, onPlay: (List<Track>, Int) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val q = query.trim()
    val found = remember(tracks, q) {
        tracks.filter {
            it.title.contains(q, ignoreCase = true) || it.artist.contains(q, ignoreCase = true)
        }
    }
    LaunchedEffect(Unit) { focus.requestFocus() }

    Box(
        Modifier.fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            Modifier.fillMaxSize()
                .imePadding()
                .clipToBounds()
        ) {
            Text(
                "Поиск",
                Modifier.padding(start = 18.dp, top = 16.dp, bottom = 12.dp),
                color = TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.03).em
            )
            LazyColumn(
                Modifier.weight(1f)
                    .fillMaxWidth()
                    .clipToBounds()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                if (found.isEmpty()) item {
                    Text(
                        "Ничего не найдено",
                        Modifier.padding(20.dp),
                        color = TextMuted,
                        fontSize = 14.5.sp
                    )
                }
                itemsIndexed(found, key = { _, t -> t.id }) { index, track ->
                    Column(
                        Modifier.fillMaxWidth()
                            .clickable { onPlay(found, index) }
                            .padding(11.dp)
                    ) {
                        Text(
                            track.title,
                            color = TextPrimary,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            track.artist,
                            color = TextMuted,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth()
                    .background(Color.Black)
                    .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(50.dp)
                        .clip(CircleShape)
                        .background(PillBrush)
                        .border(1.dp, Color.White.copy(0.18f), CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) { LineIcon("M19 12H5M11 18l-6-6 6-6") }
                Spacer(Modifier.width(10.dp))
                Row(
                    Modifier.weight(1f)
                        .height(50.dp)
                        .clip(CircleShape)
                        .background(PillBrush)
                        .border(1.dp, Color.White.copy(0.18f), CircleShape)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LineIcon("M4 11a7 7 0 1 0 14 0a7 7 0 1 0-14 0M16 16l4.4 4.4")
                    Spacer(Modifier.width(10.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.weight(1f).focusRequester(focus),
                        singleLine = true,
                        textStyle = TextStyle(color = TextPrimary, fontSize = 14.5.sp),
                        cursorBrush = SolidColor(TextPrimary),
                        decorationBox = { field ->
                            if (query.isEmpty()) Text("Поиск", color = TextMuted, fontSize = 14.5.sp)
                            field()
                        }
                    )
                    if (query.isNotEmpty()) {
                        Box(Modifier.size(28.dp).clickable { query = "" }, Alignment.Center) {
                            LineIcon("M6 6l12 12M18 6L6 18")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LineIcon(data: String) {
    val path = remember(data) { PathParser().parsePathString(data).toPath() }
    Canvas(Modifier.size(20.dp)) {
        scale(size.width / 24f, pivot = Offset.Zero) {
            drawPath(path, TextPrimary, style = Stroke(1.9f, cap = StrokeCap.Round))
        }
    }
}
