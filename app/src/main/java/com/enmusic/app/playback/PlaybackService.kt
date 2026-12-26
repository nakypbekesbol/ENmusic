package com.enmusic.app.playback

import android.app.PendingIntent
import android.content.Context
import android.media.AudioManager
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.enmusic.app.R
import com.enmusic.app.data.PlaybackStateStore
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    private var session: MediaSession? = null

    private val shuffleCommand = SessionCommand(ACTION_SHUFFLE, Bundle.EMPTY)
    private val closeCommand = SessionCommand(ACTION_CLOSE, Bundle.EMPTY)

    override fun onCreate() {
        super.onCreate()

        Equalizer.load(this)

        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink = DefaultAudioSink.Builder(context)
                .setAudioProcessors(arrayOf(Equalizer.createProcessor()))
                .setEnableFloatOutput(enableFloatOutput)
                .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                .build()
        }

        val player = ExoPlayer.Builder(this, renderersFactory)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus = */ true
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        val audioSessionId = getSystemService(AudioManager::class.java).generateAudioSessionId()
        player.setAudioSessionId(audioSessionId)

        val builder = MediaSession.Builder(this, player)
            .setCallback(SessionCallback())
            .setMediaButtonPreferences(buttons(player.shuffleModeEnabled))

        packageManager.getLaunchIntentForPackage(packageName)?.let { intent ->
            builder.setSessionActivity(
                PendingIntent.getActivity(
                    this, 0, intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
        }

        session = builder.build()

        player.addListener(object : Player.Listener {
            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                session?.setMediaButtonPreferences(buttons(shuffleModeEnabled))
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (!isPlaying) saveCurrentState(player)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                saveCurrentState(player)
            }
        })
    }

    private fun saveCurrentState(player: Player) {
        val count = player.mediaItemCount
        if (count <= 0) return
        val currentId = player.currentMediaItem?.mediaId ?: return
        val queueIds = (0 until count).map { player.getMediaItemAt(it).mediaId }
        PlaybackStateStore.save(
            context = this,
            queueIds = queueIds,
            trackId = currentId,
            positionMs = player.currentPosition.coerceAtLeast(0L)
        )
    }

    private fun buttons(shuffle: Boolean): ImmutableList<CommandButton> {
        val shuffleButton = CommandButton.Builder(
            if (shuffle) CommandButton.ICON_SHUFFLE_ON else CommandButton.ICON_SHUFFLE_OFF
        )
            .setDisplayName(
                getString(if (shuffle) R.string.shuffle_on else R.string.shuffle_off)
            )
            .setSessionCommand(shuffleCommand)
            .setSlots(CommandButton.SLOT_BACK_SECONDARY)
            .build()

        val closeButton = CommandButton.Builder(CommandButton.ICON_UNDEFINED)
            .setCustomIconResId(android.R.drawable.ic_menu_close_clear_cancel)
            .setDisplayName(getString(R.string.close))
            .setSessionCommand(closeCommand)
            .setSlots(CommandButton.SLOT_FORWARD_SECONDARY)
            .build()

        return ImmutableList.of(shuffleButton, closeButton)
    }

    private inner class SessionCallback : MediaSession.Callback {

        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                .buildUpon()
                .add(shuffleCommand)
                .add(closeCommand)
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(commands)
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            val player = session.player
            when (customCommand.customAction) {
                ACTION_SHUFFLE -> player.shuffleModeEnabled = !player.shuffleModeEnabled
                ACTION_CLOSE -> {
                    saveCurrentState(player)
                    player.stop()
                    player.clearMediaItems()
                    pauseAllPlayersAndStopSelf()
                }
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        session

    override fun onDestroy() {
        session?.run {
            saveCurrentState(player)
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_SHUFFLE = "com.enmusic.app.SHUFFLE"
        const val ACTION_CLOSE = "com.enmusic.app.CLOSE"
    }
}
