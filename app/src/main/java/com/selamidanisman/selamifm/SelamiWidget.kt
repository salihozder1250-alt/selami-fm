package com.selamidanisman.selamifm

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.RemoteViews
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors

/** Home-screen widget: a small poster with the station, the song, play/pause and next. */
class SelamiWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val prefs = context.getSharedPreferences(PlaybackService.PREFS, Context.MODE_PRIVATE)
        val station = Stations.byId(prefs.getString(PlaybackService.KEY_LAST, null))
        render(context, station?.name, station?.meta, false)
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != ACTION_TOGGLE && action != ACTION_NEXT) {
            super.onReceive(context, intent)
            return
        }
        val pending = goAsync()
        val app = context.applicationContext
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener({
            val controller = runCatching { future.get() }.getOrNull()
            if (controller == null) {
                pending.finish()
                return@addListener
            }
            if (action == ACTION_TOGGLE) {
                if (controller.isPlaying || (controller.playWhenReady && controller.playbackState == Player.STATE_BUFFERING)) {
                    controller.pause()
                } else {
                    controller.seekToDefaultPosition(controller.currentMediaItemIndex)
                    controller.prepare()
                    controller.play()
                }
            } else {
                val count = Stations.all.size
                val next = (controller.currentMediaItemIndex + 1) % count
                controller.replaceMediaItem(next, Stations.all[next].toMediaItem(0))
                controller.seekToDefaultPosition(next)
                controller.prepare()
                controller.play()
            }
            // Keep the connection a moment so the commands reach the player, then let go.
            Handler(Looper.getMainLooper()).postDelayed({
                controller.release()
                pending.finish()
            }, 1500)
        }, MoreExecutors.directExecutor())
    }

    companion object {
        const val ACTION_TOGGLE = "com.selamidanisman.selamifm.widget.TOGGLE"
        const val ACTION_NEXT = "com.selamidanisman.selamifm.widget.NEXT"

        fun render(context: Context, stationName: String?, line: String?, playing: Boolean) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, SelamiWidget::class.java))
            if (ids.isEmpty()) return

            val views = RemoteViews(context.packageName, R.layout.widget_selami)
            views.setTextViewText(R.id.widget_station, stationName ?: "SELAMİ FM")
            views.setTextViewText(R.id.widget_line, line ?: "Dokun, damar başlasın")
            views.setImageViewResource(R.id.widget_toggle, if (playing) R.drawable.ic_w_pause else R.drawable.ic_w_play)
            views.setContentDescription(R.id.widget_toggle, if (playing) "Duraklat" else "Çal")
            views.setImageViewResource(R.id.widget_record, if (playing) R.drawable.w_record_live else R.drawable.w_record)

            val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            fun broadcast(action: String, code: Int) = PendingIntent.getBroadcast(
                context, code, Intent(context, SelamiWidget::class.java).setAction(action), flags,
            )
            views.setOnClickPendingIntent(R.id.widget_toggle, broadcast(ACTION_TOGGLE, 1))
            views.setOnClickPendingIntent(R.id.widget_next, broadcast(ACTION_NEXT, 2))
            views.setOnClickPendingIntent(
                R.id.widget_body,
                PendingIntent.getActivity(context, 3, Intent(context, MainActivity::class.java), flags),
            )
            manager.updateAppWidget(ids, views)
        }
    }
}
