package com.enmusic.app.ui.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import com.enmusic.app.data.Track
import com.enmusic.app.ui.library.Shape
import org.json.JSONArray
import org.json.JSONObject

enum class PlayerViewMode(val label: String) {
    NORMAL("Обычный"),
    CAROUSEL("3D Карусель"),
    FULL("Полный вид")
}

object PlayerMenuActions {
    var findTrack: ((mediaId: String) -> Track?)? = null
    var onDeleteTrack: ((mediaId: String) -> Unit)? = null
    var onNavigateLibrary: ((categoryId: String, groupName: String?) -> Unit)? = null

    fun getCustomCover(context: Context, mediaId: String): Uri? {
        if (mediaId.isBlank()) return null
        val raw = context.getSharedPreferences("enmusic_custom_covers", Context.MODE_PRIVATE)
            .getString(mediaId, null) ?: return null
        return runCatching { Uri.parse(raw) }.getOrNull()
    }

    fun setCustomCover(context: Context, mediaId: String, uri: Uri) {
        if (mediaId.isBlank()) return
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        context.getSharedPreferences("enmusic_custom_covers", Context.MODE_PRIVATE)
            .edit()
            .putString(mediaId, uri.toString())
            .apply()
    }
}

private object PlaylistPrefs {
    private const val PREFS = "enmusic_playlists"
    private const val KEY = "data"

    fun load(context: Context): LinkedHashMap<String, MutableList<String>> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null) ?: return linkedMapOf()
        val map = linkedMapOf<String, MutableList<String>>()
        runCatching {
            val obj = JSONObject(raw)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val name = keys.next()
                val arr = obj.optJSONArray(name) ?: JSONArray()
                val list = mutableListOf<String>()
                for (i in 0 until arr.length()) list.add(arr.getString(i))
                map[name] = list
            }
        }
        return map
    }

    fun save(context: Context, map: Map<String, List<String>>) {
        val obj = JSONObject()
        map.forEach { (name, ids) ->
            val arr = JSONArray()
            ids.forEach { arr.put(it) }
            obj.put(name, arr)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, obj.toString())
            .apply()
    }
}

@Composable
fun DuoIcon(
    shapes: List<Shape>,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    rotate180: Boolean = false
) {
    val parsed = remember(shapes) {
        shapes.map { it to PathParser().parsePathString(it.path).toPath() }
    }
    Canvas(modifier.size(size)) {
        scale(this.size.width / 24f, pivot = Offset.Zero) {
            val drawBlock: () -> Unit = {
                parsed.forEach { (s, path) ->
                    s.fill?.let { fill ->
                        drawPath(path, Color(fill).copy(alpha = s.alpha))
                    }
                    s.stroke?.let { stroke ->
                        drawPath(
                            path,
                            Color(stroke).copy(alpha = s.alpha),
                            style = Stroke(
                                width = if (s.width > 0f) s.width else 2f,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
            }
            if (rotate180) {
                rotate(180f, pivot = Offset(12f, 12f)) { drawBlock() }
            } else {
                drawBlock()
            }
        }
    }
}

val IconLike = listOf(
    Shape("M2.5 11.5a1.5 1.5 0 0 1 4 0v8a1.5 1.5 0 0 1-4 0Z", fill = 0xFF3B7549, alpha = 0.4f),
    Shape("M8 10.8c1.8-1.5 3-3.8 3.4-6.3.2-1.2 1-1.8 2-1.6 1.5.3 2.3 1.6 2 3.4L14.9 9h3.9c1.9 0 3 1.6 2.6 3.4l-1.4 6c-.4 1.7-1.7 2.6-3.4 2.6H8Z", fill = 0xFF65B878)
)

val IconDislike = listOf(
    Shape("M2.5 11.5a1.5 1.5 0 0 1 4 0v8a1.5 1.5 0 0 1-4 0Z", fill = 0xFF853847, alpha = 0.4f),
    Shape("M8 10.8c1.8-1.5 3-3.8 3.4-6.3.2-1.2 1-1.8 2-1.6 1.5.3 2.3 1.6 2 3.4L14.9 9h3.9c1.9 0 3 1.6 2.6 3.4l-1.4 6c-.4 1.7-1.7 2.6-3.4 2.6H8Z", fill = 0xFFD95F76)
)

val Icon3dViews = listOf(
    Shape("M3.5 6.5h2.5a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H3.5a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2Z", fill = 0xFF51548F, alpha = 0.32f),
    Shape("M18 6.5h2.5a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H18a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2Z", fill = 0xFF51548F, alpha = 0.32f),
    Shape("M9.5 3.5h5a3 3 0 0 1 3 3v11a3 3 0 0 1-3 3h-5a3 3 0 0 1-3-3v-11a3 3 0 0 1 3-3Z", fill = 0xFF8488D6)
)

private val IconDel = listOf(
    Shape("M5.5 9h13l-.8 9.5c-.2 2-1.4 3-3.2 3h-5c-1.8 0-3-1-3.2-3Z", fill = 0xFF853838, alpha = 0.4f),
    Shape("M4 6h16M9 3h6", stroke = 0xFFD95F5F, width = 2f),
    Shape("M10 12v5M14 12v5", stroke = 0xFFD95F5F, width = 2f)
)

private val IconFolder = listOf(
    Shape("M2.5 7.5C2.5 5.3 4 4 6 4h2.6c.9 0 1.6.3 2.2 1l1.2 1.4h6c2.2 0 3.5 1.4 3.5 3.6v6c0 2.5-1.5 4-4 4h-11c-2.5 0-4-1.5-4-4Z", fill = 0xFF8C6D38, alpha = 0.4f),
    Shape("M7 15.5h6", stroke = 0xFFD6AB5A, width = 2f)
)

private val IconPlaylist = listOf(
    Shape("M3.5 6h15", stroke = 0xFF8A4B38, width = 2f, alpha = 0.4f),
    Shape("M3.5 12h8M3.5 18h6M17.5 12.5v8M13.5 16.5h8", stroke = 0xFFD47A5E, width = 2f)
)

private val IconCover = listOf(
    Shape("M3 8a5 5 0 0 1 5-5h8a5 5 0 0 1 5 5v8a5 5 0 0 1-5 5H8a5 5 0 0 1-5-5Z", fill = 0xFF3E678C, alpha = 0.4f),
    Shape("M7 8.5a2 2 0 1 0 4 0a2 2 0 1 0-4 0Z", fill = 0xFF6BA3D4),
    Shape("M4 18.5 9.5 13l3 2.5 3.5-4 5 6c-1 2-3 3.5-5 3.5H8c-1.8 0-3.2-1-4-2.5Z", fill = 0xFF6BA3D4)
)

private val IconInfo = listOf(
    Shape("M2 12a10 10 0 1 0 20 0a10 10 0 1 0-20 0Z", fill = 0xFF475D91, alpha = 0.4f),
    Shape("M12 11v6", stroke = 0xFF7492D9, width = 2f),
    Shape("M10.6 7.3a1.4 1.4 0 1 0 2.8 0a1.4 1.4 0 1 0-2.8 0Z", fill = 0xFF7492D9)
)

private val IconShare = listOf(
    Shape("M8 11 16 6.5M8 13l8 4.5", stroke = 0xFF604C8A, width = 2f, alpha = 0.4f),
    Shape("M2.7 12a3.3 3.3 0 1 0 6.6 0a3.3 3.3 0 1 0-6.6 0Z", fill = 0xFF9B7ED4),
    Shape("M14.5 5.5a3 3 0 1 0 6 0a3 3 0 1 0-6 0Z", fill = 0xFF9B7ED4),
    Shape("M14.5 18.5a3 3 0 1 0 6 0a3 3 0 1 0-6 0Z", fill = 0xFF9B7ED4)
)

private val IconWords = listOf(
    Shape("M3 7a4 4 0 0 1 4-4h10a4 4 0 0 1 4 4v10a4 4 0 0 1-4 4H7a4 4 0 0 1-4-4Z", fill = 0xFF827134, alpha = 0.4f),
    Shape("M7.5 8h9M7.5 12h9M7.5 16h5", stroke = 0xFFC9B159, width = 2f)
)

private val IconGenre = listOf(
    Shape("M5.8 3h2.4A2.8 2.8 0 0 1 11 5.8v2.4A2.8 2.8 0 0 1 8.2 11H5.8A2.8 2.8 0 0 1 3 8.2V5.8A2.8 2.8 0 0 1 5.8 3Z", fill = 0xFF65B878),
    Shape("M13 7a4 4 0 1 0 8 0a4 4 0 1 0-8 0Z", fill = 0xFF3B7549, alpha = 0.4f),
    Shape("M3 17a4 4 0 1 0 8 0a4 4 0 1 0-8 0Z", fill = 0xFF3B7549, alpha = 0.4f),
    Shape("M15.8 13h2.4a2.8 2.8 0 0 1 2.8 2.8v2.4a2.8 2.8 0 0 1-2.8 2.8h-2.4a2.8 2.8 0 0 1-2.8-2.8v-2.4a2.8 2.8 0 0 1 2.8-2.8Z", fill = 0xFF3B7549, alpha = 0.4f)
)

private val IconArtist = listOf(
    Shape("M12 2.5a3.5 3.5 0 0 1 3.5 3.5v5a3.5 3.5 0 0 1-7 0V6a3.5 3.5 0 0 1 3.5-3.5Z", fill = 0xFF387275, alpha = 0.4f),
    Shape("M5 11.5a7 7 0 0 0 14 0M12 18.5v3", stroke = 0xFF5DB5B8, width = 2f)
)

private val IconAlbum = listOf(
    Shape("M2 12a10 10 0 1 0 20 0a10 10 0 1 0-20 0Z", fill = 0xFF475D91, alpha = 0.4f),
    Shape("M8.8 12a3.2 3.2 0 1 0 6.4 0a3.2 3.2 0 1 0-6.4 0Z", fill = 0xFF7492D9),
    Shape("M6 11a6 6 0 0 1 5-5", stroke = 0xFF7492D9, width = 2f)
)

private enum class MenuSub { MAIN, VIEWS, INFO, PLAYLIST, DELETE }

@Composable
fun TrackMenuCard(
    player: Player,
    viewMode: PlayerViewMode,
    rating: Int,
    formatText: String,
    durationText: String,
    onRatingChange: (Int) -> Unit,
    onViewModeChange: (PlayerViewMode) -> Unit,
    onOpenLyrics: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var sub by remember { mutableStateOf(MenuSub.MAIN) }
    val mediaId = player.currentMediaItem?.mediaId.orEmpty()
    val meta = player.mediaMetadata
    val track = remember(mediaId) { PlayerMenuActions.findTrack?.invoke(mediaId) }
    val title = meta.title?.toString().orEmpty().ifBlank { "Без названия" }
    val artist = meta.artist?.toString().orEmpty().ifBlank { "Неизвестный исполнитель" }
    val album = meta.albumTitle?.toString().orEmpty().ifBlank { "Локальные" }
    val ext = formatText.substringBefore(" ·").lowercase()

    var customCover by remember(mediaId) { mutableStateOf(PlayerMenuActions.getCustomCover(context, mediaId)) }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && mediaId.isNotBlank()) {
            PlayerMenuActions.setCustomCover(context, mediaId, uri)
            customCover = uri
            Toast.makeText(context, "Обложка обновлена", Toast.LENGTH_SHORT).show()
        }
    }

    var playlists by remember { mutableStateOf(PlaylistPrefs.load(context)) }
    var newPlaylistName by remember { mutableStateOf("") }

    Box(
        Modifier.fillMaxSize()
            .background(Color(0xAA000000))
            .pointerInput(Unit) { detectTapGestures { onClose() } }
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        val cardShape = RoundedCornerShape(24.dp)
        Column(
            Modifier.fillMaxWidth()
                .clip(cardShape)
                .background(Color(0xFF0A0A0C))
                .border(1.dp, Color(0xFF2B2B2F), cardShape)
                .pointerInput(Unit) { detectTapGestures { } }
                .padding(16.dp)
        ) {
            when (sub) {
                MenuSub.MAIN -> {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(66.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF19191D)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("♪", color = Color(0xFF666666), fontSize = 26.sp)
                            AsyncImage(
                                model = customCover ?: meta.artworkUri,
                                contentDescription = "Обложка",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                title,
                                color = Color(0xFFECEAE4),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "$artist - $album",
                                color = Color(0xFFB5B4AE),
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "$durationText | $ext",
                                color = Color(0xFF888888),
                                fontSize = 12.sp
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RatingPill(rating >= 4, IconLike, rotate = false) {
                                    onRatingChange(if (rating >= 4) 0 else 5)
                                }
                                RatingPill(rating == 1, IconDislike, rotate = true) {
                                    onRatingChange(if (rating == 1) 0 else 1)
                                }
                                Spacer(Modifier.weight(1f))
                                Row(
                                    Modifier.clip(RoundedCornerShape(99.dp))
                                        .border(1.dp, Color(0xFF555555), RoundedCornerShape(99.dp))
                                        .clickable { sub = MenuSub.VIEWS }
                                        .padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    DuoIcon(Icon3dViews, size = 16.dp)
                                    Text(
                                        "3D Виды",
                                        color = Color(0xFFECEAE4),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        Modifier.padding(vertical = 12.dp),
                        color = Color(0xFF28282C)
                    )

                    MenuGridRow(
                        IconDel, "Удалить",
                        IconFolder, "Папка",
                        onLeft = { sub = MenuSub.DELETE },
                        onRight = {
                            onClose()
                            PlayerMenuActions.onNavigateLibrary?.invoke("folders", track?.folder)
                        }
                    )
                    MenuGridRow(
                        IconPlaylist, "Плейлист",
                        IconCover, "Обложка",
                        onLeft = {
                            playlists = PlaylistPrefs.load(context)
                            sub = MenuSub.PLAYLIST
                        },
                        onRight = { coverPicker.launch("image/*") }
                    )
                    MenuGridRow(
                        IconInfo, "Инфо/теги",
                        IconShare, "Поделиться",
                        onLeft = { sub = MenuSub.INFO },
                        onRight = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "$artist — $title")
                            }
                            context.startActivity(Intent.createChooser(share, "Поделиться"))
                            onClose()
                        }
                    )
                    MenuGridRow(
                        IconWords, "Слова",
                        IconGenre, "Жанр",
                        onLeft = {
                            onClose()
                            onOpenLyrics()
                        },
                        onRight = {
                            onClose()
                            PlayerMenuActions.onNavigateLibrary?.invoke("genres", track?.genre)
                        }
                    )

                    HorizontalDivider(
                        Modifier.padding(vertical = 8.dp),
                        color = Color(0xFF28282C)
                    )

                    MenuGridRow(
                        IconArtist, "Исполн.",
                        IconAlbum, "Альбом",
                        onLeft = {
                            onClose()
                            PlayerMenuActions.onNavigateLibrary?.invoke("artists", track?.artist ?: artist)
                        },
                        onRight = {
                            onClose()
                            PlayerMenuActions.onNavigateLibrary?.invoke("albums", track?.album ?: album)
                        }
                    )
                }

                MenuSub.VIEWS -> {
                    Text(
                        "3D Виды",
                        color = Color(0xFFECEAE4),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    PlayerViewMode.entries.forEach { mode ->
                        val active = mode == viewMode
                        val optShape = RoundedCornerShape(14.dp)
                        Row(
                            Modifier.fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .clip(optShape)
                                .background(if (active) Color(0xFF262629) else Color(0xFF141417))
                                .clickable {
                                    onViewModeChange(mode)
                                    onClose()
                                }
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                Modifier.size(18.dp)
                                    .border(
                                        2.dp,
                                        if (active) Color(0xFFECEAE4) else Color(0xFF666666),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (active) {
                                    Box(
                                        Modifier.size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFECEAE4))
                                    )
                                }
                            }
                            Text(mode.label, color = Color(0xFFECEAE4), fontSize = 15.sp)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    BackButton { sub = MenuSub.MAIN }
                }

                MenuSub.INFO -> {
                    Text(
                        "Инфо/теги",
                        color = Color(0xFFECEAE4),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    InfoLine("Название", title)
                    InfoLine("Исполнитель", artist)
                    InfoLine("Альбом", album)
                    track?.genre?.takeIf { it.isNotBlank() }?.let { InfoLine("Жанр", it) }
                    track?.year?.takeIf { it.isNotBlank() }?.let { InfoLine("Год", it) }
                    track?.folder?.takeIf { it.isNotBlank() }?.let { InfoLine("Папка", it) }
                    InfoLine("Формат", formatText)
                    InfoLine("Длительность", durationText)
                    Spacer(Modifier.height(10.dp))
                    BackButton { sub = MenuSub.MAIN }
                }

                MenuSub.PLAYLIST -> {
                    Text(
                        "Плейлист",
                        color = Color(0xFFECEAE4),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF17171B))
                                .border(1.dp, Color(0xFF2D2D33), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 11.dp)
                        ) {
                            if (newPlaylistName.isEmpty()) {
                                Text("Новый плейлист", color = Color(0xFF66666A), fontSize = 14.sp)
                            }
                            BasicTextField(
                                value = newPlaylistName,
                                onValueChange = { newPlaylistName = it },
                                singleLine = true,
                                textStyle = TextStyle(color = Color(0xFFECEAE4), fontSize = 14.sp),
                                cursorBrush = SolidColor(Color(0xFFECEAE4)),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Box(
                            Modifier.clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFECEAE4))
                                .clickable {
                                    val name = newPlaylistName.trim()
                                    if (name.isNotEmpty()) {
                                        val next = LinkedHashMap(playlists)
                                        val list = next.getOrPut(name) { mutableListOf() }.toMutableList()
                                        if (mediaId.isNotBlank() && mediaId !in list) list.add(mediaId)
                                        next[name] = list
                                        PlaylistPrefs.save(context, next)
                                        playlists = next
                                        newPlaylistName = ""
                                        Toast.makeText(context, "Добавлено в «$name»", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                        ) {
                            Text("Создать", color = Color.Black, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (playlists.isEmpty()) {
                        Text(
                            "Плейлистов пока нет",
                            color = Color(0xFF77777C),
                            fontSize = 13.5.sp,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        Column(
                            Modifier.fillMaxWidth()
                                .heightIn(max = 220.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            playlists.forEach { (name, ids) ->
                                val added = mediaId in ids
                                Row(
                                    Modifier.fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (added) Color.White.copy(0.10f) else Color(0xFF141418))
                                        .clickable {
                                            if (mediaId.isBlank()) return@clickable
                                            val next = LinkedHashMap(playlists)
                                            val updated = ids.toMutableList()
                                            if (added) {
                                                updated.remove(mediaId)
                                                Toast.makeText(context, "Удалено из «$name»", Toast.LENGTH_SHORT).show()
                                            } else {
                                                updated.add(mediaId)
                                                Toast.makeText(context, "Добавлено в «$name»", Toast.LENGTH_SHORT).show()
                                            }
                                            next[name] = updated
                                            PlaylistPrefs.save(context, next)
                                            playlists = next
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(name, color = Color(0xFFECEAE4), fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${ids.size} треков", color = Color(0xFF888888), fontSize = 12.sp)
                                    }
                                    Text(
                                        if (added) "✓" else "+",
                                        color = if (added) Color(0xFF65B878) else Color(0xFF99999E),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    BackButton { sub = MenuSub.MAIN }
                }

                MenuSub.DELETE -> {
                    Text(
                        "Удалить трек?",
                        color = Color(0xFFECEAE4),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Text(
                        "$title — $artist",
                        color = Color(0xFFB5B4AE),
                        fontSize = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            Modifier.weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF1C1C1F))
                                .clickable { sub = MenuSub.MAIN }
                                .padding(vertical = 13.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Отмена", color = Color(0xFFECEAE4), fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Box(
                            Modifier.weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF3B1E20))
                                .border(1.dp, Color(0xFFD95F5F).copy(0.45f), RoundedCornerShape(14.dp))
                                .clickable {
                                    onClose()
                                    if (mediaId.isNotBlank()) {
                                        PlayerMenuActions.onDeleteTrack?.invoke(mediaId)
                                    }
                                }
                                .padding(vertical = 13.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Удалить", color = Color(0xFFFF8A8A), fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackButton(onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF1C1C1F))
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "Назад",
            color = Color(0xFFECEAE4),
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun RatingPill(
    active: Boolean,
    shapes: List<Shape>,
    rotate: Boolean,
    onClick: () -> Unit
) {
    val pill = RoundedCornerShape(99.dp)
    Box(
        Modifier.clip(pill)
            .background(if (active) Color(0xFFECEAE4) else Color.Transparent)
            .border(1.dp, if (active) Color(0xFFECEAE4) else Color(0xFF444448), pill)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        DuoIcon(shapes, size = 18.dp, rotate180 = rotate)
    }
}

@Composable
private fun MenuGridRow(
    leftIcon: List<Shape>,
    leftLabel: String,
    rightIcon: List<Shape>,
    rightLabel: String,
    onLeft: () -> Unit,
    onRight: () -> Unit
) {
    Row(Modifier.fillMaxWidth()) {
        Row(
            Modifier.weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onLeft)
                .padding(horizontal = 4.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DuoIcon(leftIcon, size = 21.dp)
            Text(leftLabel, color = Color(0xFFECEAE4), fontSize = 14.sp, maxLines = 1)
        }
        Row(
            Modifier.weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onRight)
                .padding(horizontal = 4.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DuoIcon(rightIcon, size = 21.dp)
            Text(rightLabel, color = Color(0xFFECEAE4), fontSize = 14.sp, maxLines = 1)
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Column(Modifier.padding(bottom = 8.dp)) {
        Text(label, color = Color(0xFF888888), fontSize = 11.5.sp)
        Text(value, color = Color(0xFFECEAE4), fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
