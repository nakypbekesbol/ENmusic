package com.enmusic.app.ui.library

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.enmusic.app.NavOverlay
import com.enmusic.app.data.Track
import kotlin.math.abs

private val TextPrimary = Color(0xFFECEAE4)
private val TextMuted = Color(0xFF6E6D68)

private enum class SortMode(val label: String) {
    TITLE("По названию"),
    ARTIST("По исполнителю"),
    RECENT("Сначала новые")
}

private enum class TrackViewMode(val label: String) {
    LIST("Список"),
    SHELF_3D("Кассеты 3D")
}

private fun artworkUriFor(albumId: Long): Uri =
    ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId)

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
    initialCategoryId: String? = null,
    initialGroupName: String? = null,
    onPlay: (List<Track>, Int) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("enmusic_lib_prefs", Context.MODE_PRIVATE) }

    var visibleIds by remember {
        mutableStateOf(prefs.getStringSet("visible", DefaultVisible) ?: DefaultVisible)
    }
    var sortMode by remember {
        val saved = prefs.getString("sort", SortMode.TITLE.name) ?: SortMode.TITLE.name
        mutableStateOf(runCatching { SortMode.valueOf(saved) }.getOrDefault(SortMode.TITLE))
    }
    var trackViewMode by remember {
        val saved = prefs.getString("trackView", TrackViewMode.LIST.name) ?: TrackViewMode.LIST.name
        mutableStateOf(runCatching { TrackViewMode.valueOf(saved) }.getOrDefault(TrackViewMode.LIST))
    }
    var compact by remember { mutableStateOf(prefs.getBoolean("compact", false)) }
    var sheetOpen by remember { mutableStateOf(false) }
    var viewsSheetOpen by remember { mutableStateOf(false) }

    var category by remember(initialCategoryId, initialGroupName) {
        mutableStateOf(Categories.firstOrNull { it.id == initialCategoryId })
    }
    var group by remember(initialCategoryId, initialGroupName) {
        mutableStateOf(initialGroupName?.takeIf { it.isNotBlank() })
    }

    val sortedTracks = remember(tracks, sortMode) {
        when (sortMode) {
            SortMode.TITLE -> tracks.sortedBy { it.title.lowercase() }
            SortMode.ARTIST -> tracks.sortedBy { it.artist.lowercase() }
            SortMode.RECENT -> tracks.sortedByDescending { it.dateAdded }
        }
    }

    val visibleCategories = remember(visibleIds) {
        Categories.filter { it.id in visibleIds }
    }

    val groups = remember(category, sortedTracks) { category?.let { groupsFor(it.id, sortedTracks) } }
    val resolvedGroup = remember(group, groups) {
        if (group != null && groups != null) {
            groups.keys.firstOrNull { it.equals(group, ignoreCase = true) }
        } else {
            null
        }
    }
    val list = when {
        resolvedGroup != null -> groups?.get(resolvedGroup).orEmpty()
        group != null -> emptyList()
        category?.id == "all" -> sortedTracks
        category?.id == "recently_added" -> sortedTracks.sortedByDescending { it.dateAdded }
        else -> emptyList()
    }

    val isTracksScreen = resolvedGroup != null || category?.id == "all" || category?.id == "recently_added"
    val shelfState = rememberLazyListState()

    BackHandler(sheetOpen || viewsSheetOpen || category != null) {
        when {
            viewsSheetOpen -> viewsSheetOpen = false
            sheetOpen -> sheetOpen = false
            resolvedGroup != null -> group = null
            else -> category = null
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Column(
            Modifier.fillMaxSize()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 20.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, top = 4.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (category != null) {
                    BackCircleButton {
                        if (resolvedGroup != null) group = null else category = null
                    }
                }
                Text(
                    resolvedGroup ?: category?.label ?: "Библиотека",
                    Modifier.weight(1f),
                    color = TextPrimary,
                    fontSize = if (category != null) 22.sp else 30.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.03).em,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isTracksScreen) {
                    ViewsPillButton { viewsSheetOpen = true }
                } else {
                    MenuButton { sheetOpen = true }
                }
            }

            key(category, resolvedGroup, compact, sortMode, trackViewMode) {
                if (isTracksScreen && trackViewMode == TrackViewMode.SHELF_3D) {
                    LazyColumn(
                        state = shelfState,
                        verticalArrangement = Arrangement.spacedBy(38.dp),
                        contentPadding = PaddingValues(top = 28.dp, bottom = 220.dp, start = 20.dp, end = 20.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(list, key = { _, t -> t.id }) { index, track ->
                            val layoutInfo = shelfState.layoutInfo
                            val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
                            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
                            val itemCenter = if (itemInfo != null) itemInfo.offset + itemInfo.size / 2f else viewportCenter
                            val norm = ((itemCenter - viewportCenter) / 900f).coerceIn(-1.2f, 1.2f)
                            val scaleVal = (1f - abs(norm) * 0.12f).coerceIn(0.84f, 1f)
                            val tiltX = (-norm * 18f).coerceIn(-22f, 22f)

                            Column(
                                Modifier.fillMaxWidth()
                                    .graphicsLayer {
                                        rotationX = tiltX
                                        scaleX = scaleVal
                                        scaleY = scaleVal
                                        cameraDistance = 16f * density
                                        alpha = (1f - abs(norm) * 0.25f).coerceIn(0.65f, 1f)
                                    }
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(Color(0xFF141418))
                                    .border(1.dp, Color.White.copy(0.14f), RoundedCornerShape(22.dp))
                                    .clickable { onPlay(list, index) }
                                    .padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    Modifier.fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color(0xFF202026))
                                ) {
                                    AsyncImage(
                                        model = artworkUriFor(track.albumId),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    track.title,
                                    color = TextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    track.artist,
                                    color = TextMuted,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp),
                        contentPadding = PaddingValues(bottom = 185.dp)
                    ) {
                        if (category == null) {
                            items(visibleCategories, key = { it.id }) { c ->
                                PressRow(compact = compact, onClick = { category = c }) {
                                    Box(Modifier.size(if (compact) 30.dp else 36.dp), Alignment.Center) {
                                        CategoryIcon(c, compact = compact)
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Text(
                                        c.label,
                                        Modifier.weight(1f),
                                        color = TextPrimary,
                                        fontSize = if (compact) 14.5.sp else 16.sp,
                                        fontWeight = FontWeight(560),
                                        letterSpacing = (-0.01).em
                                    )
                                    if (c.id == "queue" && queueEmpty) {
                                        Text("пусто", color = TextMuted, fontSize = 13.sp)
                                    }
                                }
                            }
                        } else if (resolvedGroup == null && groups != null) {
                            items(groups.entries.toList(), key = { it.key }) { entry ->
                                PressRow(compact = compact, onClick = { group = entry.key }) {
                                    Text(
                                        entry.key,
                                        Modifier.weight(1f),
                                        color = TextPrimary,
                                        fontSize = if (compact) 14.5.sp else 16.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text("${entry.value.size}", color = TextMuted, fontSize = 13.sp)
                                }
                            }
                        } else {
                            itemsIndexed(list, key = { _, t -> t.id }) { index, track ->
                                PressRow(compact = compact, onClick = { onPlay(list, index) }) {
                                    Box(
                                        Modifier.size(if (compact) 38.dp else 44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF1A1A1E))
                                    ) {
                                        AsyncImage(
                                            model = artworkUriFor(track.albumId),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            track.title,
                                            color = TextPrimary,
                                            fontSize = if (compact) 14.sp else 15.5.sp,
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
                        }
                    }
                }
            }
        }

        if (viewsSheetOpen) {
            DisposableEffect(Unit) {
                NavOverlay.modalOpenCount++
                onDispose { NavOverlay.modalOpenCount = (NavOverlay.modalOpenCount - 1).coerceAtLeast(0) }
            }
            Box(
                Modifier.fillMaxSize()
                    .background(Color(0xAA000000))
                    .pointerInput(Unit) { detectTapGestures { viewsSheetOpen = false } },
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    Modifier.fillMaxWidth()
                        .navigationBarsPadding()
                        .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                        .background(Color(0xFF121215))
                        .border(1.dp, Color.White.copy(0.10f), RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                        .pointerInput(Unit) { detectTapGestures { } }
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Box(
                        Modifier.align(Alignment.CenterHorizontally)
                            .size(40.dp, 4.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF555555))
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Виды", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    TrackViewMode.entries.forEach { mode ->
                        val active = trackViewMode == mode
                        Row(
                            Modifier.fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) Color.White.copy(0.10f) else Color.White.copy(0.04f))
                                .border(
                                    1.dp,
                                    if (active) Color.White.copy(0.22f) else Color.Transparent,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    trackViewMode = mode
                                    prefs.edit().putString("trackView", mode.name).apply()
                                    viewsSheetOpen = false
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                mode.label,
                                color = TextPrimary,
                                fontSize = 15.5.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                            )
                            Box(
                                Modifier.size(20.dp)
                                    .clip(CircleShape)
                                    .border(
                                        2.dp,
                                        if (active) TextPrimary else Color(0xFF5A5954),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (active) {
                                    Box(
                                        Modifier.size(10.dp)
                                            .clip(CircleShape)
                                            .background(TextPrimary)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(0.07f))
                            .clickable { viewsSheetOpen = false }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Готово", color = TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }

        if (sheetOpen) {
            DisposableEffect(Unit) {
                NavOverlay.modalOpenCount++
                onDispose { NavOverlay.modalOpenCount = (NavOverlay.modalOpenCount - 1).coerceAtLeast(0) }
            }
            Box(
                Modifier.fillMaxSize()
                    .background(Color(0xAA000000))
                    .pointerInput(Unit) { detectTapGestures { sheetOpen = false } },
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    Modifier.fillMaxWidth()
                        .navigationBarsPadding()
                        .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                        .background(Color(0xFF121215))
                        .border(1.dp, Color.White.copy(0.10f), RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                        .pointerInput(Unit) { detectTapGestures { } }
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Box(
                        Modifier.align(Alignment.CenterHorizontally)
                            .size(40.dp, 4.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF555555))
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Библиотека", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))

                    Text("Сортировка", color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                        SortMode.entries.forEach { mode ->
                            val active = sortMode == mode
                            Box(
                                Modifier.weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) TextPrimary else Color.White.copy(0.06f))
                                    .clickable {
                                        sortMode = mode
                                        prefs.edit().putString("sort", mode.name).apply()
                                    }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    mode.label,
                                    color = if (active) Color.Black else TextPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Вид списка", color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                        listOf(false to "Обычный", true to "Компактный").forEach { (isCompact, label) ->
                            val active = compact == isCompact
                            Box(
                                Modifier.weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) TextPrimary else Color.White.copy(0.06f))
                                    .clickable {
                                        compact = isCompact
                                        prefs.edit().putBoolean("compact", isCompact).apply()
                                    }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    label,
                                    color = if (active) Color.Black else TextPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Категории", color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Column(
                        Modifier.fillMaxWidth()
                            .height(240.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Categories.forEach { cat ->
                            val shown = cat.id in visibleIds
                            Row(
                                Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(0.04f))
                                    .clickable {
                                        val next = visibleIds.toMutableSet()
                                        if (shown && next.size > 1) next.remove(cat.id) else next.add(cat.id)
                                        visibleIds = next
                                        prefs.edit().putStringSet("visible", next).apply()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(cat.label, color = TextPrimary, fontSize = 14.sp)
                                Text(
                                    if (shown) "✓" else "",
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
private fun ViewsPillButton(onClick: () -> Unit) {
    Box(
        Modifier.height(36.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color.White.copy(0.12f), Color(0xFF101214).copy(0.68f))
                )
            )
            .border(1.dp, Color.White.copy(0.18f), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "Виды",
            color = TextPrimary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight(580),
            maxLines = 1
        )
    }
}

@Composable
private fun BackCircleButton(onClick: () -> Unit) {
    Box(
        Modifier.size(38.dp)
            .clip(CircleShape)
            .background(Color.White.copy(0.07f))
            .border(1.dp, Color.White.copy(0.11f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(18.dp)) {
            val path = PathParser().parsePathString("M15 5l-7 7 7 7").toPath()
            scale(size.width / 24f, pivot = Offset.Zero) {
                drawPath(
                    path,
                    TextPrimary,
                    style = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}

@Composable
private fun PressRow(compact: Boolean, onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        Modifier.fillMaxWidth()
            .scale(if (pressed) 0.98f else 1f)
            .clip(RoundedCornerShape(18.dp))
            .background(if (pressed) Color.White.copy(0.06f) else Color.Transparent)
            .clickable(interaction, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = if (compact) 7.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
private fun CategoryIcon(category: Category, compact: Boolean) {
    val paths = remember(category.id) {
        category.shapes.map { it to PathParser().parsePathString(it.path).toPath() }
    }
    Canvas(Modifier.size(if (compact) 22.dp else 27.dp)) {
        scale(size.width / 24f, pivot = Offset.Zero) {
            val draw: DrawScope.() -> Unit = {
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
            if (category.rotated) rotate(180f, Offset(12f, 12f), draw) else draw()
        }
    }
}

@Composable
private fun MenuButton(onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp)
            .clip(CircleShape)
            .background(Color.White.copy(0.07f))
            .border(1.dp, Color.White.copy(0.11f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(18.dp)) {
            listOf(4f, 9f, 14f).forEach { y ->
                drawCircle(TextPrimary, radius = 1.6.dp.toPx(), center = Offset(size.width / 2f, y.dp.toPx()))
            }
        }
    }
}
