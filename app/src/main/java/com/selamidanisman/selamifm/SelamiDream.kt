package com.selamidanisman.selamifm

import android.content.ComponentName
import android.service.dreams.DreamService
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors

/**
 * Android's screen saver ("Ekran koruyucu"): while the phone charges and sits idle,
 * it shows the bedside record player, dimmed. Chosen in the phone's display settings.
 */
class SelamiDream : DreamService(), LifecycleOwner, SavedStateRegistryOwner {

    private val registry = LifecycleRegistry(this)
    private val savedState = SavedStateRegistryController.create(this)
    private val state = RadioState()
    private var future: ListenableFuture<MediaController>? = null

    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = savedState.savedStateRegistry

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = sync(player)
    }

    override fun onCreate() {
        super.onCreate()
        savedState.performRestore(null)
        registry.currentState = Lifecycle.State.CREATED
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        isScreenBright = false
        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@SelamiDream)
            setViewTreeSavedStateRegistryOwner(this@SelamiDream)
            setContent {
                CompositionLocalProvider(LocalPalette provides NightPalette) {
                    BedsideContent(state, onToggle = null, onClose = null)
                }
            }
        }
        setContentView(view)
        registry.currentState = Lifecycle.State.RESUMED
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val f = MediaController.Builder(this, token).buildAsync()
        future = f
        f.addListener({
            runCatching { f.get() }.getOrNull()?.let {
                it.addListener(listener)
                sync(it)
            }
        }, MoreExecutors.directExecutor())
    }

    override fun onDreamingStopped() {
        future?.let { MediaController.releaseFuture(it) }
        future = null
        super.onDreamingStopped()
    }

    override fun onDetachedFromWindow() {
        registry.currentState = Lifecycle.State.DESTROYED
        super.onDetachedFromWindow()
    }

    private fun sync(player: Player) {
        state.currentId = player.currentMediaItem?.mediaId
        state.isPlaying = player.isPlaying
        state.sleepEndsAt = PlaybackService.sleepEndsAt
        val station = Stations.byId(player.currentMediaItem?.mediaId)
        state.nowPlaying = station?.let { PlaybackService.songTitle(player.mediaMetadata, it) }
    }
}
