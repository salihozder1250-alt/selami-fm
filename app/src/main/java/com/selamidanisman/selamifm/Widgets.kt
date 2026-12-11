package com.selamidanisman.selamifm

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.widget.RemoteViews
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors

/** Shared button handling for every Selami FM widget. */
abstract class BaseWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        Widgets.renderFromPrefs(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Widgets.ACTION_TOGGLE && action != Widgets.ACTION_NEXT && action != Widgets.ACTION_PLAY) {
            super.onReceive(context, intent)
            return
        }
        val pending = goAsync()
        val app = context.applicationContext
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener({
            val c = runCatching { future.get() }.getOrNull()
            if (c == null) {
                pending.finish()
                return@addListener
            }
            fun playAt(index: Int) {
                c.replaceMediaItem(index, Stations.all[index].toMediaItem(0))
                c.seekToDefaultPosition(index)
                c.prepare()
                c.play()
            }
            when (action) {
                Widgets.ACTION_TOGGLE ->
                    if (c.isPlaying || (c.playWhenReady && c.playbackState == Player.STATE_BUFFERING)) c.pause()
                    else {
                        c.seekToDefaultPosition(c.currentMediaItemIndex)
                        c.prepare()
                        c.play()
                    }
                Widgets.ACTION_NEXT -> playAt((c.currentMediaItemIndex + 1) % Stations.all.size)
                Widgets.ACTION_PLAY -> {
                    val index = Stations.indexOf(intent.getStringExtra(Widgets.EXTRA_STATION) ?: "")
                    if (index >= 0) playAt(index)
                }
            }
            // Keep the connection a moment so the commands reach the player, then let go.
            Handler(Looper.getMainLooper()).postDelayed({
                c.release()
                pending.finish()
            }, 1500)
        }, MoreExecutors.directExecutor())
    }
}

/** The 4×1 strip (since 1.5). The class keeps its name so widgets already placed keep working. */
class SelamiWidget : BaseWidget()

/** The 2×2 record: the station's cover and a play button. */
class SelamiWidgetSmall : BaseWidget()

/** The 4×2 board with four favourite stations. */
class SelamiWidgetFav : BaseWidget()

object Widgets {
    const val ACTION_TOGGLE = "com.selamidanisman.selamifm.widget.TOGGLE"
    const val ACTION_NEXT = "com.selamidanisman.selamifm.widget.NEXT"
    const val ACTION_PLAY = "com.selamidanisman.selamifm.widget.PLAY"
    const val EXTRA_STATION = "station"

    private val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

    fun renderFromPrefs(context: Context) {
        val prefs = context.getSharedPreferences(PlaybackService.PREFS, Context.MODE_PRIVATE)
        val station = Stations.byId(prefs.getString(PlaybackService.KEY_LAST, null))
        renderAll(context, station, station?.meta, false)
    }

    fun renderAll(context: Context, station: Station?, line: String?, playing: Boolean) {
        runCatching { strip(context, station, line, playing) }
        runCatching { small(context, station, playing) }
        runCatching { favourites(context, station, playing) }
    }

    private fun ids(context: Context, cls: Class<*>): IntArray =
        AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, cls))

    private fun broadcast(context: Context, cls: Class<*>, action: String, code: Int, station: String? = null) =
        PendingIntent.getBroadcast(
            context, code,
            Intent(context, cls).setAction(action).apply { station?.let { putExtra(EXTRA_STATION, it) } },
            flags,
        )

    private fun openApp(context: Context, code: Int) =
        PendingIntent.getActivity(context, code, Intent(context, MainActivity::class.java), flags)

    private fun strip(context: Context, station: Station?, line: String?, playing: Boolean) {
        val ids = ids(context, SelamiWidget::class.java)
        if (ids.isEmpty()) return
        val v = RemoteViews(context.packageName, R.layout.widget_selami)
        v.setTextViewText(R.id.widget_station, station?.name ?: "SELAMİ FM")
        v.setTextViewText(R.id.widget_line, line ?: "Dokun, damar başlasın")
        v.setImageViewResource(R.id.widget_toggle, if (playing) R.drawable.ic_w_pause else R.drawable.ic_w_play)
        v.setContentDescription(R.id.widget_toggle, if (playing) "Duraklat" else "Çal")
        v.setImageViewResource(R.id.widget_record, if (playing) R.drawable.w_record_live else R.drawable.w_record)
        v.setOnClickPendingIntent(R.id.widget_toggle, broadcast(context, SelamiWidget::class.java, ACTION_TOGGLE, 1))
        v.setOnClickPendingIntent(R.id.widget_next, broadcast(context, SelamiWidget::class.java, ACTION_NEXT, 2))
        v.setOnClickPendingIntent(R.id.widget_body, openApp(context, 3))
        AppWidgetManager.getInstance(context).updateAppWidget(ids, v)
    }

    private fun small(context: Context, station: Station?, playing: Boolean) {
        val ids = ids(context, SelamiWidgetSmall::class.java)
        if (ids.isEmpty()) return
        val v = RemoteViews(context.packageName, R.layout.widget_small)
        val art = Artwork.get(context, station?.id)
        v.setImageViewBitmap(R.id.small_cover, Bitmap.createScaledBitmap(art, 300, 300, true))
        v.setContentDescription(R.id.small_cover, station?.name ?: "Selami FM")
        v.setImageViewResource(R.id.small_toggle, if (playing) R.drawable.ic_w_pause else R.drawable.ic_w_play)
        v.setContentDescription(R.id.small_toggle, if (playing) "Duraklat" else "Çal")
        v.setOnClickPendingIntent(R.id.small_toggle, broadcast(context, SelamiWidgetSmall::class.java, ACTION_TOGGLE, 11))
        v.setOnClickPendingIntent(R.id.small_cover, openApp(context, 12))
        AppWidgetManager.getInstance(context).updateAppWidget(ids, v)
    }

    private fun favourites(context: Context, current: Station?, playing: Boolean) {
        val ids = ids(context, SelamiWidgetFav::class.java)
        if (ids.isEmpty()) return
        val prefs = context.getSharedPreferences(PlaybackService.PREFS, Context.MODE_PRIVATE)
        val favIds = prefs.getStringSet("favorites", emptySet()) ?: emptySet()
        val picks = (Stations.all.filter { it.id in favIds } + Stations.all.filter { it.group == Stations.DAMAR })
            .distinctBy { it.id }.take(4)
        val v = RemoteViews(context.packageName, R.layout.widget_fav)
        v.setTextViewText(
            R.id.fav_status,
            if (current != null && playing) "● ${current.name} ÇALIYOR" else "DOKUN, ÇALSIN",
        )
        val cells = intArrayOf(R.id.fav1, R.id.fav2, R.id.fav3, R.id.fav4)
        picks.forEachIndexed { i, s ->
            val live = playing && current?.id == s.id
            v.setTextViewText(cells[i], "%02d  %s%s".format(i + 1, s.name, if (live) "  ●" else ""))
            v.setInt(cells[i], "setBackgroundColor", Stations.colorOf(s.id).toInt())
            v.setOnClickPendingIntent(cells[i], broadcast(context, SelamiWidgetFav::class.java, ACTION_PLAY, 20 + i, s.id))
        }
        v.setOnClickPendingIntent(R.id.fav_header, openApp(context, 30))
        AppWidgetManager.getInstance(context).updateAppWidget(ids, v)
    }
}
