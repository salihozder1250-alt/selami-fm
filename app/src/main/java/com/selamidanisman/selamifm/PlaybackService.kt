package com.selamidanisman.selamifm

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Metadata
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.extractor.metadata.icy.IcyInfo
import androidx.media3.extractor.metadata.id3.TextInformationFrame
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.TeeAudioProcessor
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.datasource.DataSourceBitmapLoader
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

class PlaybackService : MediaSessionService() {

    private var session: MediaSession? = null
    private lateinit var player: ExoPlayer
    private val handler = Handler(Looper.getMainLooper())
    private var retries = 0
    private var connectivity: ConnectivityManager? = null

    private val sleepRunnable = Runnable {
        player.pause()
        sleepEndsAt = 0L
    }
    private val retryRunnable = Runnable { retryCurrent() }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            // The phone is back online: if the stream dropped, try again at once.
            handler.post {
                if (reconnecting && player.playWhenReady) {
                    handler.removeCallbacks(retryRunnable)
                    retries = 0
                    retryCurrent()
                }
            }
        }
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        val renderers = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): AudioSink = DefaultAudioSink.Builder(context)
                .setAudioProcessors(arrayOf<AudioProcessor>(TeeAudioProcessor(AudioLevel)))
                .build()
        }

        player = ExoPlayer.Builder(this, renderers)
            .setMediaSourceFactory(
                DefaultMediaSourceFactory(
                    DefaultDataSource.Factory(
                        this,
                        // some stations send https listeners on to a plain http server
                        DefaultHttpDataSource.Factory()
                            .setAllowCrossProtocolRedirects(true)
                            .setUserAgent("SelamiFM/1.7 (Android)")
                            .setConnectTimeoutMs(12_000)
                            .setReadTimeoutMs(15_000),
                    ),
                )
                    .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(8))
            )
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        player.setMediaItems(Stations.all.map { it.toMediaItem(0) })
        val last = Stations.indexOf(prefs.getString(KEY_LAST, "") ?: "")
        if (last >= 0) player.seekToDefaultPosition(last)
        player.repeatMode = Player.REPEAT_MODE_ALL
        applyDataSaver(player, prefs.getBoolean(KEY_DATA_SAVER, false))

        player.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) = handleError()

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) {
                    retries = 0
                    reconnecting = false
                    handler.removeCallbacks(retryRunnable)
                }
                refreshWidget()
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (!playWhenReady) {
                    handler.removeCallbacks(retryRunnable)
                    reconnecting = false
                }
                refreshWidget()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                retries = 0
                reconnecting = false
                handler.removeCallbacks(retryRunnable)
                mediaItem?.mediaId?.let { prefs.edit().putString(KEY_LAST, it).apply() }
                refreshWidget()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (!isPlaying) AudioLevel.reset()
                refreshWidget()
            }
            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) = refreshWidget()

            // The song name the station sends inside the stream (ICY or ID3).
            override fun onMetadata(metadata: Metadata) = showSong(metadata)
        })

        connectivity = getSystemService(ConnectivityManager::class.java)
        runCatching { connectivity?.registerDefaultNetworkCallback(networkCallback) }

        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this).build().apply { setSmallIcon(R.drawable.ic_notif) }
        )

        session = MediaSession.Builder(this, player)
            .setSessionActivity(openApp)
            .setBitmapLoader(ArtworkLoader(this, DataSourceBitmapLoader(this)))
            .setCallback(object : MediaSession.Callback {
                override fun onConnect(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo,
                ): MediaSession.ConnectionResult {
                    val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                        .add(SessionCommand(CMD_SLEEP, Bundle.EMPTY))
                        .add(SessionCommand(CMD_DATA_SAVER, Bundle.EMPTY))
                        .build()
                    return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                        .setAvailableSessionCommands(commands)
                        .build()
                }

                override fun onCustomCommand(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    customCommand: SessionCommand,
                    args: Bundle,
                ): ListenableFuture<SessionResult> {
                    when (customCommand.customAction) {
                        CMD_SLEEP -> {
                            val minutes = args.getInt(ARG_MINUTES, 0)
                            handler.removeCallbacks(sleepRunnable)
                            if (minutes > 0) {
                                sleepEndsAt = System.currentTimeMillis() + minutes * 60_000L
                                handler.postDelayed(sleepRunnable, minutes * 60_000L)
                            } else {
                                sleepEndsAt = 0L
                            }
                        }
                        CMD_DATA_SAVER -> {
                            val on = args.getBoolean(ARG_ON, false)
                            prefs.edit().putBoolean(KEY_DATA_SAVER, on).apply()
                            applyDataSaver(player, on)
                        }
                        else -> return super.onCustomCommand(session, controller, customCommand, args)
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
            })
            .build()
        refreshWidget()
    }

    /** Next backup link first; when every link has failed, wait a little and start over. */
    private fun handleError() {
        val index = player.currentMediaItemIndex
        val item = player.currentMediaItem ?: return
        val station = Stations.byId(item.mediaId) ?: return
        val tried = item.mediaMetadata.extras?.getInt(Station.EXTRA_URL_INDEX) ?: 0
        if (tried + 1 < station.urls.size) {
            player.replaceMediaItem(index, station.toMediaItem(tried + 1))
            player.prepare()
            player.play()
            return
        }
        if (!player.playWhenReady) return
        reconnecting = true
        handler.removeCallbacks(retryRunnable)
        if (retries < MAX_RETRIES) {
            val delay = minOf(30_000L, 2_000L shl retries)
            retries++
            handler.postDelayed(retryRunnable, delay)
        }
        // After the last try, the network callback starts it again when the phone is back online.
        refreshWidget()
    }

    /** Puts the song the station is playing into the title everyone sees, without stopping the sound. */
    private fun showSong(metadata: Metadata) {
        var title: String? = null
        var artist: String? = null
        for (i in 0 until metadata.length()) {
            when (val e = metadata.get(i)) {
                is IcyInfo -> title = e.title ?: title
                is TextInformationFrame -> when (e.id) {
                    "TIT2" -> title = e.values.firstOrNull() ?: title
                    "TPE1" -> artist = e.values.firstOrNull() ?: artist
                }
            }
        }
        val item = player.currentMediaItem ?: return
        val station = Stations.byId(item.mediaId) ?: return
        val song = cleanSong(listOfNotNull(artist, title).joinToString(" – "), station) ?: return
        if (item.mediaMetadata.title?.toString() == song) return
        val updated = item.buildUpon().setMediaMetadata(
            item.mediaMetadata.buildUpon()
                .setTitle(song)
                .setArtist("${station.name} · Selami FM")
                .build()
        ).build()
        player.replaceMediaItem(player.currentMediaItemIndex, updated)
    }

    private fun retryCurrent() {
        if (!player.playWhenReady) return
        val index = player.currentMediaItemIndex
        val station = Stations.byId(player.currentMediaItem?.mediaId) ?: return
        player.replaceMediaItem(index, station.toMediaItem(0))
        player.prepare()
        player.play()
    }

    private fun refreshWidget() {
        val station = Stations.byId(player.currentMediaItem?.mediaId) ?: Stations.all.first()
        val song = songTitle(player.mediaMetadata, station)
        val line = when {
            reconnecting -> "Yeniden bağlanıyor…"
            player.playWhenReady && player.playbackState == Player.STATE_BUFFERING -> "Bağlanıyor…"
            song != null -> song
            player.isPlaying -> "Canlı yayında"
            else -> station.meta
        }
        Widgets.renderAll(this, station, line, player.isPlaying || reconnecting ||
            (player.playWhenReady && player.playbackState == Player.STATE_BUFFERING))
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(sleepRunnable)
        handler.removeCallbacks(retryRunnable)
        runCatching { connectivity?.unregisterNetworkCallback(networkCallback) }
        sleepEndsAt = 0L
        reconnecting = false
        session?.run {
            player.release()
            release()
        }
        session = null
        Widgets.renderAll(this, null, null, false)
        super.onDestroy()
    }

    companion object {
        const val PREFS = "selamifm"
        const val KEY_LAST = "lastStation"
        const val KEY_DATA_SAVER = "dataSaver"
        const val CMD_SLEEP = "selamifm.SLEEP"
        const val CMD_DATA_SAVER = "selamifm.DATA_SAVER"
        const val ARG_MINUTES = "minutes"
        const val ARG_ON = "on"
        private const val MAX_RETRIES = 6

        @Volatile
        var sleepEndsAt: Long = 0L

        @Volatile
        var reconnecting: Boolean = false

        /** Caps the audio bitrate where a station offers several qualities (HLS). */
        fun applyDataSaver(player: Player, on: Boolean) {
            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                .setMaxAudioBitrate(if (on) 64_000 else Int.MAX_VALUE)
                .build()
        }

        /** Lower case, Turkish letters folded and spaces dropped, for comparing names. */
        private fun plain(s: String): String = s.lowercase(java.util.Locale("tr"))
            .replace('ı', 'i').replace('ğ', 'g').replace('ü', 'u').replace('ş', 's').replace('ö', 'o').replace('ç', 'c')
            .replace("’", "").replace("'", "").replace(" ", "")

        /** The song name a station sends with its stream, if it sends one. */
        fun songTitle(meta: MediaMetadata, station: Station): String? =
            cleanSong(meta.title?.toString().orEmpty(), station)

        /** Drops empty titles, the station's own name, adverts' web addresses and similar. */
        fun cleanSong(raw: String, station: Station): String? {
            val t = raw.trim().replace(Regex("\\.(mp3|m4a|aac|ogg|wav)$", RegexOption.IGNORE_CASE), "")
                .trim('-', '–', ' ')
            if (t.length < 3) return null
            val low = plain(t)
            val name = plain(station.name)
            if (low == name) return null
            if (low.startsWith("http") || low.contains("www.") || low.contains(".com")) return null
            if (low.contains(name) && low.length < name.length + 6) return null
            return t
        }
    }
}
