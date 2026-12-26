package com.enmusic.app

import android.Manifest
import android.content.ComponentName
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.enmusic.app.data.PlaybackStateStore
import com.enmusic.app.data.SettingsStore
import com.enmusic.app.data.Track
import com.enmusic.app.data.TrackRepository
import com.enmusic.app.playback.PlaybackService
import com.enmusic.app.ui.library.LibraryScreen
import com.enmusic.app.ui.player.MiniPlayer
import com.enmusic.app.ui.player.PlayerMenuActions
import com.enmusic.app.ui.player.PlayerScreen
import com.enmusic.app.ui.search.SearchScreen
import com.enmusic.app.ui.settings.SettingsScreen
import com.enmusic.app.ui.sound.BottomNav
import com.enmusic.app.ui.sound.SoundScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch

object NavOverlay {
    var modalOpenCount by mutableIntStateOf(0)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val transparent = android.graphics.Color.TRANSPARENT
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(transparent),
            navigationBarStyle = SystemBarStyle.dark(transparent)
        )
        setContent { App() }
    }
}

@Composable
private fun App() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val settings = remember { SettingsStore(context.applicationContext) }
    var tracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var controller by remember { mutableStateOf<MediaController?>(null) }
    var queueEmpty by remember { mutableStateOf(true) }
    var restoredLastTrack by remember { mutableStateOf(false) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var libraryReset by remember { mutableIntStateOf(0) }
    var libTargetCategory by remember { mutableStateOf<String?>(null) }
    var libTargetGroup by remember { mutableStateOf<String?>(null) }
    var playerOpen by rememberSaveable { mutableStateOf(false) }

    fun savePlayerState(player: Player?) {
        if (player == null || player.mediaItemCount <= 0) return
        val currentId = player.currentMediaItem?.mediaId ?: return
        val queueIds = (0 until player.mediaItemCount).map { player.getMediaItemAt(it).mediaId }
        PlaybackStateStore.save(
            context = context,
            queueIds = queueIds,
            trackId = currentId,
            positionMs = player.currentPosition.coerceAtLeast(0L)
        )
    }

    DisposableEffect(lifecycleOwner, controller) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                savePlayerState(controller)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(tracks, controller) {
        PlayerMenuActions.findTrack = { mediaId ->
            tracks.firstOrNull { it.id.toString() == mediaId }
        }
        PlayerMenuActions.onDeleteTrack = { mediaId ->
            val target = tracks.firstOrNull { it.id.toString() == mediaId }
            val player = controller
            if (player != null) {
                val idx = (0 until player.mediaItemCount).firstOrNull {
                    player.getMediaItemAt(it).mediaId == mediaId
                }
                if (idx != null) {
                    player.removeMediaItem(idx)
                    if (player.mediaItemCount == 0) playerOpen = false
                }
            }
            if (target != null) {
                val deleted = runCatching {
                    context.contentResolver.delete(target.uri, null, null) > 0
                }.getOrDefault(false)
                tracks = tracks.filterNot { it.id == target.id }
                Toast.makeText(
                    context,
                    if (deleted) "Трек удалён" else "Трек убран из очереди и списка",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(context, "Трек убран из очереди", Toast.LENGTH_SHORT).show()
            }
        }
        PlayerMenuActions.onNavigateLibrary = { categoryId, groupName ->
            playerOpen = false
            libTargetCategory = categoryId
            libTargetGroup = groupName
            libraryReset++
            tab = 0
        }
        onDispose {
            PlayerMenuActions.findTrack = null
            PlayerMenuActions.onDeleteTrack = null
            PlayerMenuActions.onNavigateLibrary = null
        }
    }

    val audioPermission =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result[audioPermission] == true) {
            scope.launch {
                tracks = TrackRepository(context.applicationContext).loadTracks()
            }
        }
    }

    val future = remember {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        MediaController.Builder(context, token).buildAsync()
    }
    DisposableEffect(future) {
        onDispose { MediaController.releaseFuture(future) }
    }

    LaunchedEffect(future) {
        val player = future.await()
        if (player.mediaItemCount == 0) {
            player.shuffleModeEnabled = settings.shuffle.first()
        } else {
            settings.setShuffle(player.shuffleModeEnabled)
        }
        queueEmpty = player.mediaItemCount == 0
        player.addListener(object : Player.Listener {
            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                scope.launch { settings.setShuffle(shuffleModeEnabled) }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (!isPlaying) savePlayerState(player)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                savePlayerState(player)
            }

            override fun onEvents(player: Player, events: Player.Events) {
                queueEmpty = player.mediaItemCount == 0
            }
        })
        controller = player
    }

    LaunchedEffect(controller, tracks) {
        val player = controller ?: return@LaunchedEffect
        if (restoredLastTrack || tracks.isEmpty()) return@LaunchedEffect
        restoredLastTrack = true
        if (player.mediaItemCount > 0) return@LaunchedEffect
        val saved = PlaybackStateStore.load(context) ?: return@LaunchedEffect
        val byId = tracks.associateBy { it.id.toString() }
        val restoredQueue = saved.queueIds.mapNotNull { byId[it] }
        if (restoredQueue.isEmpty()) return@LaunchedEffect
        val startIndex = restoredQueue.indexOfFirst { it.id.toString() == saved.trackId }.coerceAtLeast(0)
        player.setMediaItems(
            restoredQueue.map { it.toMediaItem() },
            startIndex,
            saved.positionMs.coerceAtLeast(0L)
        )
        player.prepare()
        queueEmpty = false
    }

    LaunchedEffect(Unit) {
        val permissions = mutableListOf(audioPermission)
        if (Build.VERSION.SDK_INT >= 33) permissions += Manifest.permission.POST_NOTIFICATIONS
        launcher.launch(permissions.toTypedArray())
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        BackHandler(tab != 0 && NavOverlay.modalOpenCount == 0) { tab = 0 }
        when (tab) {
            0 -> key(libraryReset) {
                LibraryScreen(
                    tracks = tracks,
                    queueEmpty = queueEmpty,
                    initialCategoryId = libTargetCategory,
                    initialGroupName = libTargetGroup
                ) { list, index ->
                    controller?.run {
                        setMediaItems(list.map { it.toMediaItem() }, index, 0L)
                        prepare()
                        play()
                    }
                }
            }
            1 -> SoundScreen()
            2 -> SettingsScreen()
            else -> SearchScreen(tracks, onBack = { tab = 0 }) { list, index ->
                controller?.run {
                    setMediaItems(list.map { it.toMediaItem() }, index, 0L)
                    prepare()
                    play()
                }
            }
        }
        if (tab != 3 && NavOverlay.modalOpenCount == 0) BottomNav(
            selected = tab,
            onSelect = {
                if (it == 0 && tab == 0) {
                    libTargetCategory = null
                    libTargetGroup = null
                    libraryReset++
                }
                tab = it
            },
            modifier = Modifier.align(Alignment.BottomCenter),
            miniPlayer = { controller?.let { p -> MiniPlayer(p) { playerOpen = true } } }
        )
        BackHandler(playerOpen) { playerOpen = false }
        AnimatedVisibility(
            visible = playerOpen && !queueEmpty,
            enter = slideInVertically { it },
            exit = slideOutVertically { it }
        ) {
            controller?.let { p -> PlayerScreen(p) { playerOpen = false } }
        }
    }
}
