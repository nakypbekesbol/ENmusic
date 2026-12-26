package com.enmusic.app.playback

import android.app.PendingIntent
import android.content.Context
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.audio.AudioProcessor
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
import com.enmusic.app.ui.settings.EqBandsStore
import com.enmusic.app.ui.sound.SoundSettingsStore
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

        // Настройки звука загружаются сразу, без открытия экрана «Звук»
        loadSoundSettings()

        // Обработка звука идёт прямо в аудиопотоке плеера
        val renderers = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink = DefaultAudioSink.Builder(context)
                .setAudioProcessors(arrayOf<AudioProcessor>(Equalizer.createProcessor()))
                .build()
        }

        val player = ExoPlayer.Builder(this, renderers)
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
        })
    }

    private fun loadSoundSettings() {
        EqBandsStore.load(this)
        SoundSettingsStore.load(this)
        Equalizer.load(this)
        Equalizer.syncDsp(
            direct = SoundSettingsStore.directSound,
            rbMode = SoundSettingsStore.realBassMode,
            dynamicBass = SoundSettingsStore.dynBass,
            replayMode = SoundSettingsStore.rgMode,
            replayNoTagDb = SoundSettingsStore.rgNoTagPreamp,
            spatialMode = SoundSettingsStore.spatialMode,
            resamplerType = SoundSettingsStore.resampType,
            resamplerCutoff = SoundSettingsStore.resampCutoff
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
