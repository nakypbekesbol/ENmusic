package com.enmusic.app

import android.Manifest
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.enmusic.app.data.SettingsStore
import com.enmusic.app.data.Track
import com.enmusic.app.data.TrackRepository
import com.enmusic.app.playback.PlaybackService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(Modifier.fillMaxSize()) { TestScreen() }
            }
        }
    }
}

// Временный экран для проверки: позже заменим на экраны из HTML
@Composable
private fun TestScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = remember { SettingsStore(context.applicationContext) }

    val audioPermission =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE

    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var tracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var controller by remember { mutableStateOf<MediaController?>(null) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result -> granted = result[audioPermission] == true }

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
        player.addListener(object : Player.Listener {
            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                scope.launch { settings.setShuffle(shuffleModeEnabled) }
            }
        })
        controller = player
    }

    LaunchedEffect(granted) {
        if (granted) tracks = TrackRepository(context.applicationContext).loadTracks()
    }

    LaunchedEffect(Unit) {
        val permissions = mutableListOf(audioPermission)
        if (Build.VERSION.SDK_INT >= 33) permissions += Manifest.permission.POST_NOTIFICATIONS
        launcher.launch(permissions.toTypedArray())
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
        Text("ENmusic", style = MaterialTheme.typography.headlineMedium)

        if (!granted) {
            Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Нет доступа к музыке")
                Spacer(Modifier.height(12.dp))
                Button(onClick = { launcher.launch(arrayOf(audioPermission)) }) {
                    Text("Разрешить")
                }
            }
        } else if (tracks.isEmpty()) {
            Text("Музыка не найдена", Modifier.padding(top = 16.dp))
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                controller?.run {
                                    setMediaItems(tracks.map { it.toMediaItem() }, index, 0L)
                                    prepare()
                                    play()
                                }
                            }
                            .padding(vertical = 10.dp)
                    ) {
                        Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            track.artist,
                            maxLines = 1,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}
