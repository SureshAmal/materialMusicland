package com.example.musicland.service

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.musicland.MainActivity
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

class MusicService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer

    override fun onCreate() {
        super.onCreate()
        initializeSessionAndPlayer()
    }

    private fun initializeSessionAndPlayer() {
        player =
                ExoPlayer.Builder(this)
                        .setAudioAttributes(
                                AudioAttributes.Builder()
                                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                                        .setUsage(C.USAGE_MEDIA)
                                        .build(),
                                true
                        )
                        .setHandleAudioBecomingNoisy(true)
                        .build()

        // Configure player for auto-advance behavior
        player.repeatMode = Player.REPEAT_MODE_OFF
        player.shuffleModeEnabled = false

        val sessionActivityPendingIntent = createPlayerScreenIntent()

        mediaSession =
                MediaSession.Builder(this, player)
                        .setCallback(MediaSessionCallback())
                        .also { builder ->
                            sessionActivityPendingIntent?.let { intent ->
                                builder.setSessionActivity(intent)
                            }
                        }
                        .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
            mediaSession

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    private fun createPlayerScreenIntent(): PendingIntent {
        val intent =
                Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra("navigate_to", "player")
                }
        return PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private inner class MediaSessionCallback : MediaSession.Callback {
        override fun onConnect(
                session: MediaSession,
                controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val connectionResult = super.onConnect(session, controller)
            val availableSessionCommands = connectionResult.availableSessionCommands.buildUpon()

            availableSessionCommands.add(
                    SessionCommand("CUSTOM_COMMAND_TOGGLE_SHUFFLE", android.os.Bundle())
            )
            availableSessionCommands.add(
                    SessionCommand("CUSTOM_COMMAND_TOGGLE_REPEAT", android.os.Bundle())
            )

            return MediaSession.ConnectionResult.accept(
                    availableSessionCommands.build(),
                    connectionResult.availablePlayerCommands
            )
        }

        override fun onCustomCommand(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
                customCommand: SessionCommand,
                args: android.os.Bundle
        ): ListenableFuture<SessionResult> {
            when (customCommand.customAction) {
                "CUSTOM_COMMAND_TOGGLE_SHUFFLE" -> {
                    player.shuffleModeEnabled = !player.shuffleModeEnabled
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                "CUSTOM_COMMAND_TOGGLE_REPEAT" -> {
                    val currentMode = player.repeatMode
                    val nextMode =
                            when (currentMode) {
                                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                                else -> Player.REPEAT_MODE_OFF
                            }
                    player.repeatMode = nextMode
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
            }
            @Suppress("WrongConstant")
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_ERROR_NOT_SUPPORTED))
        }

        override fun onAddMediaItems(
                mediaSession: MediaSession,
                controller: MediaSession.ControllerInfo,
                mediaItems: MutableList<MediaItem>
        ): ListenableFuture<MutableList<MediaItem>> {
            val updatedMediaItems =
                    mediaItems
                            .map { mediaItem ->
                                mediaItem
                                        .buildUpon()
                                        .setUri(
                                                mediaItem.localConfiguration?.uri
                                                        ?: mediaItem.requestMetadata.mediaUri
                                        )
                                        .build()
                            }
                            .toMutableList()
            return Futures.immediateFuture(updatedMediaItems)
        }
    }
}
