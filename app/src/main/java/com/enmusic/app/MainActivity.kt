package com.enmusic.app

import android.Manifest
import android.content.ComponentName
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.enmusic.app.data.SettingsStore
import com.enmusic.app.data.Track
import com.enmusic.app.data.TrackRepository
import com.enmusic.app.playback.PlaybackService
import com.enmusic.app.ui.library.LibraryScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        setContent { App() }
    }
}

@Composable
private fun App() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = remember { SettingsStore(context.applicationContext) }
    var tracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var controller by remember { mutableStateOf<MediaController?>(null) }
    var queueEmpty by remember { mutableStateOf(true) }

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

            override fun onEvents(player: Player, events: Player.Events) {
                queueEmpty = player.mediaItemCount == 0
            }
        })
        controller = player
    }

    LaunchedEffect(Unit) {
        val permissions = mutableListOf(audioPermission)
        if (Build.VERSION.SDK_INT >= 33) permissions += Manifest.permission.POST_NOTIFICATIONS
        launcher.launch(permissions.toTypedArray())
    }

    LibraryScreen(tracks, queueEmpty) { index ->
        controller?.run {
            setMediaItems(tracks.map { it.toMediaItem() }, index, 0L)
            prepare()
            play()
        }
    }
}
