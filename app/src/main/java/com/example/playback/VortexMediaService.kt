package com.example.playback

import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.R
import com.example.VortexApp

/**
 * Pure policy determining whether background music playback service should survive app task removal.
 */
object BackgroundPlaybackPolicy {
    fun shouldKeepAliveOnTaskRemoved(
        isPlaying: Boolean,
        playWhenReady: Boolean,
        mediaItemCount: Int,
        playbackState: Int,
    ): Boolean {
        if (mediaItemCount <= 0) return false
        if (playbackState == Player.STATE_ENDED || playbackState == Player.STATE_IDLE) return false
        return isPlaying || playWhenReady
    }
}

/**
 * Media3 MediaSessionService providing persistent background music playback,
 * lock-screen controls, notification shade actions, seekbar, and Bluetooth/headset media buttons.
 *
 * Configured with android:stopWithTask="false" so audio keeps playing even if the user closes
 * or swipes away the app from Recents while music is actively playing.
 */
@OptIn(UnstableApi::class)
class VortexMediaService : MediaSessionService() {
    private var mediaSession: MediaSession? = null

    private val sessionCallback = object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session).build()
        }
    }

    override fun onCreate() {
        super.onCreate()
        MediaNotificationHelper.ensureChannel(this)

        val provider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(MediaNotificationHelper.CHANNEL_ID)
            .setNotificationId(MediaNotificationHelper.NOTIFICATION_ID)
            .build()
        provider.setSmallIcon(R.drawable.ic_notification_media)
        setMediaNotificationProvider(provider)

        val app = application as VortexApp
        val controller = app.playbackController

        val session = MediaSession.Builder(this, controller.player)
            .setSessionActivity(MediaNotificationHelper.buildSessionActivity(this))
            .setCallback(sessionCallback)
            .build()
        mediaSession = session
        addSession(session)

        // Keep lock-screen / notification session attached when ExoPlayer rebuilds for decoder fallback
        controller.setPlayerSwappedListener { updatedPlayer ->
            val currentSession = mediaSession ?: return@setPlayerSwappedListener
            if (currentSession.player !== updatedPlayer) {
                currentSession.player = updatedPlayer
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        val player = mediaSession?.player
        val keepAlive = player != null && BackgroundPlaybackPolicy.shouldKeepAliveOnTaskRemoved(
            isPlaying = player.isPlaying,
            playWhenReady = player.playWhenReady,
            mediaItemCount = player.mediaItemCount,
            playbackState = player.playbackState,
        )
        return if (keepAlive) START_STICKY else START_NOT_STICKY
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val app = application as? VortexApp
        app?.playbackController?.saveCurrentPositionNow()
        val player = mediaSession?.player
        val keepAlive = player != null && BackgroundPlaybackPolicy.shouldKeepAliveOnTaskRemoved(
            isPlaying = player.isPlaying,
            playWhenReady = player.playWhenReady,
            mediaItemCount = player.mediaItemCount,
            playbackState = player.playbackState,
        )
        // Only stop service if nothing is actively playing; otherwise keep music playing in background
        if (!keepAlive) {
            pauseAllPlayersAndStopSelf()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        val app = application as? VortexApp
        app?.playbackController?.setPlayerSwappedListener(null)
        mediaSession?.run {
            removeSession(this)
            release()
        }
        mediaSession = null
        super.onDestroy()
    }
}
