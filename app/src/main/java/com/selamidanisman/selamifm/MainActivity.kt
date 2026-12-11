package com.selamidanisman.selamifm

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings as AndroidSettings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors

class RadioState {
    var currentId by mutableStateOf<String?>(null)
    var isPlaying by mutableStateOf(false)
    var buffering by mutableStateOf(false)
    var hasError by mutableStateOf(false)
    var sleepEndsAt by mutableStateOf(0L)
    var reconnecting by mutableStateOf(false)
    var nowPlaying by mutableStateOf<String?>(null)
    var dataSaver by mutableStateOf(false)
    var themeMode by mutableStateOf(ThemeMode.AUTO)
    var nightStart by mutableStateOf(21 * 60)
    var nightEnd by mutableStateOf(7 * 60)
    var bedsideOnCharge by mutableStateOf(true)
    /** Set when the phone is plugged in while the radio plays. */
    var bedsideRequest by mutableStateOf(false)
    val favorites = mutableStateListOf<String>()
}

enum class WidgetKind { SMALL, FAV, STRIP }

interface RadioActions {
    fun play(station: Station)
    fun toggle()
    fun next()
    fun previous()
    fun setSleep(minutes: Int)
    fun toggleDataSaver()
    fun toggleFavorite(station: Station)
    fun share(station: Station)
    fun setThemeMode(mode: ThemeMode) {}
    fun setNightStart(minutes: Int) {}
    fun setNightEnd(minutes: Int) {}
    fun setBedsideOnCharge(on: Boolean) {}
    fun openDreamSettings() {}
    fun pinWidget(kind: WidgetKind) {}
    fun setBedsideActive(active: Boolean) {}
}

class MainActivity : ComponentActivity() {

    private val state = RadioState()
    private lateinit var settings: Settings
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private val controller: MediaController?
        get() = controllerFuture?.takeIf { it.isDone && !it.isCancelled }?.let {
            runCatching { it.get() }.getOrNull()
        }

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = sync(player)
    }

    /** Plugged in while the radio plays: ask for the bedside screen. */
    private val powerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_POWER_CONNECTED) maybeBedside()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        settings = Settings(this)
        val prefs = getSharedPreferences(PlaybackService.PREFS, Context.MODE_PRIVATE)
        state.favorites.addAll(prefs.getStringSet("favorites", emptySet()) ?: emptySet())
        state.dataSaver = settings.dataSaver
        state.themeMode = settings.themeMode
        state.nightStart = settings.nightStart
        state.nightEnd = settings.nightEnd
        state.bedsideOnCharge = settings.bedsideOnCharge

        setContent {
            SelamiApp(
                state = state,
                actions = object : RadioActions {
                    override fun play(station: Station) = playStation(station)
                    override fun toggle() = togglePlay()
                    override fun next() = skip(true)
                    override fun previous() = skip(false)
                    override fun setSleep(minutes: Int) = sleep(minutes)
                    override fun toggleFavorite(station: Station) {
                        if (state.favorites.contains(station.id)) state.favorites.remove(station.id)
                        else state.favorites.add(station.id)
                        prefs.edit().putStringSet("favorites", state.favorites.toSet()).apply()
                        Widgets.renderFromPrefs(this@MainActivity)
                    }
                    override fun toggleDataSaver() {
                        val on = !state.dataSaver
                        state.dataSaver = on
                        settings.dataSaver = on
                        controller?.sendCustomCommand(
                            SessionCommand(PlaybackService.CMD_DATA_SAVER, Bundle.EMPTY),
                            Bundle().apply { putBoolean(PlaybackService.ARG_ON, on) },
                        )
                    }
                    override fun share(station: Station) {
                        val text = "Selami FM'de ${station.name} dinliyorum. Dert, sevda ve bol damar!"
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                        startActivity(Intent.createChooser(send, "Paylaş"))
                    }
                    override fun setThemeMode(mode: ThemeMode) {
                        state.themeMode = mode
                        settings.themeMode = mode
                    }
                    override fun setNightStart(minutes: Int) {
                        state.nightStart = minutes
                        settings.nightStart = minutes
                    }
                    override fun setNightEnd(minutes: Int) {
                        state.nightEnd = minutes
                        settings.nightEnd = minutes
                    }
                    override fun setBedsideOnCharge(on: Boolean) {
                        state.bedsideOnCharge = on
                        settings.bedsideOnCharge = on
                    }
                    override fun openDreamSettings() {
                        runCatching { startActivity(Intent(AndroidSettings.ACTION_DREAM_SETTINGS)) }
                            .onFailure { runCatching { startActivity(Intent(AndroidSettings.ACTION_DISPLAY_SETTINGS)) } }
                    }
                    override fun pinWidget(kind: WidgetKind) = pin(kind)
                    override fun setBedsideActive(active: Boolean) = bedsideWindow(active)
                },
            )
        }
    }

    override fun onStart() {
        super.onStart()
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        controllerFuture = future
        future.addListener({
            controller?.let {
                it.addListener(listener)
                sync(it)
                maybeBedside()
            }
        }, MoreExecutors.directExecutor())
        ContextCompat.registerReceiver(
            this, powerReceiver, IntentFilter(Intent.ACTION_POWER_CONNECTED), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    override fun onStop() {
        runCatching { unregisterReceiver(powerReceiver) }
        controller?.removeListener(listener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        super.onStop()
    }

    private fun sync(player: Player) {
        val active = player.playWhenReady || player.playbackState == Player.STATE_BUFFERING ||
            player.playbackState == Player.STATE_READY
        state.currentId = if (active || state.currentId != null) player.currentMediaItem?.mediaId else null
        state.isPlaying = player.isPlaying
        state.buffering = player.playWhenReady && player.playbackState == Player.STATE_BUFFERING
        state.reconnecting = PlaybackService.reconnecting && player.playWhenReady
        state.hasError = player.playerError != null && !state.reconnecting
        state.sleepEndsAt = PlaybackService.sleepEndsAt
        val station = Stations.byId(player.currentMediaItem?.mediaId)
        state.nowPlaying = station?.let { PlaybackService.songTitle(player.mediaMetadata, it) }
    }

    private fun isCharging(): Boolean {
        val battery = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return false
        return battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
    }

    private fun maybeBedside() {
        val c = controller ?: return
        if (settings.bedsideOnCharge && c.playWhenReady && isCharging()) state.bedsideRequest = true
    }

    /** The bedside screen stays on and dims itself; normal brightness comes back when it closes. */
    private fun bedsideWindow(active: Boolean) {
        val lp = window.attributes
        if (active) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            lp.screenBrightness = 0.2f
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
        window.attributes = lp
    }

    private fun pin(kind: WidgetKind) {
        val cls = when (kind) {
            WidgetKind.SMALL -> SelamiWidgetSmall::class.java
            WidgetKind.FAV -> SelamiWidgetFav::class.java
            WidgetKind.STRIP -> SelamiWidget::class.java
        }
        val manager = AppWidgetManager.getInstance(this)
        val ok = Build.VERSION.SDK_INT >= 26 && manager.isRequestPinAppWidgetSupported &&
            manager.requestPinAppWidget(ComponentName(this, cls), null, null)
        if (!ok) {
            Toast.makeText(this, "Ana ekranda boş bir yere basılı tut → Widget'lar → Selami FM", Toast.LENGTH_LONG).show()
        }
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 7)
        }
    }

    private fun playStation(station: Station) {
        askNotificationPermission()
        val c = controller ?: return
        val index = Stations.indexOf(station.id)
        if (index < 0) return
        if (c.currentMediaItemIndex == index && c.isPlaying) return
        state.currentId = station.id
        // Start from the first stream link again each time a station is chosen.
        c.replaceMediaItem(index, station.toMediaItem(0))
        c.seekToDefaultPosition(index)
        c.prepare()
        c.play()
    }

    private fun togglePlay() {
        val c = controller ?: return
        if (c.isPlaying || (c.playWhenReady && c.playbackState == Player.STATE_BUFFERING)) {
            c.pause()
        } else {
            askNotificationPermission()
            // A live stream resumes at the live point, not where it was paused.
            c.seekToDefaultPosition(c.currentMediaItemIndex)
            c.prepare()
            c.play()
        }
    }

    private fun skip(forward: Boolean) {
        val c = controller ?: return
        val count = Stations.all.size
        val target = (c.currentMediaItemIndex + if (forward) 1 else count - 1) % count
        playStation(Stations.all[target])
    }

    private fun sleep(minutes: Int) {
        val c = controller ?: return
        c.sendCustomCommand(
            SessionCommand(PlaybackService.CMD_SLEEP, Bundle.EMPTY),
            Bundle().apply { putInt(PlaybackService.ARG_MINUTES, minutes) },
        )
        state.sleepEndsAt = if (minutes > 0) System.currentTimeMillis() + minutes * 60_000L else 0L
    }
}
