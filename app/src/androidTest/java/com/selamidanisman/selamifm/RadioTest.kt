package com.selamidanisman.selamifm

import android.content.ComponentName
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

/**
 * Plays every station on a real Android system and checks that the radio keeps
 * playing in the background. Results go to logcat under the tag SELAMI_TEST.
 */
@RunWith(AndroidJUnit4::class)
class RadioTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val ctx = inst.targetContext
    private lateinit var c: MediaController

    private fun <T> main(block: () -> T): T {
        var r: Any? = null
        inst.runOnMainSync { r = block() }
        @Suppress("UNCHECKED_CAST")
        return r as T
    }

    private fun log(line: String) {
        Log.i(TAG, line)
    }

    @Before
    fun connect() {
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        c = MediaController.Builder(ctx, token).setApplicationLooper(Looper.getMainLooper()).buildAsync()
            .get(30, TimeUnit.SECONDS)
    }

    @After
    fun release() {
        main {
            c.pause()
            c.release()
        }
    }

    /** Starts a station and waits up to [timeoutMs] for sound. Returns seconds taken, or null. */
    private fun playAndWait(index: Int, timeoutMs: Long = 25_000): Long? {
        val s = Stations.all[index]
        main {
            c.replaceMediaItem(index, s.toMediaItem(0))
            c.seekToDefaultPosition(index)
            c.prepare()
            c.play()
        }
        val start = SystemClock.elapsedRealtime()
        while (SystemClock.elapsedRealtime() - start < timeoutMs) {
            Thread.sleep(500)
            if (main { c.isPlaying && c.currentMediaItem?.mediaId == s.id }) {
                return (SystemClock.elapsedRealtime() - start) / 1000
            }
        }
        return null
    }

    @Test
    fun a_everyStationPlays() {
        var ok = 0
        Stations.all.forEachIndexed { i, s ->
            val secs = playAndWait(i)
            var still = false
            var song: String? = null
            if (secs != null) {
                Thread.sleep(4_000)
                still = main { c.isPlaying }
                song = main { PlaybackService.songTitle(c.mediaMetadata, s) }
            }
            val link = main { c.currentMediaItem?.mediaMetadata?.extras?.getInt(Station.EXTRA_URL_INDEX) ?: 0 } + 1
            val err = main { c.playerError?.errorCodeName }
            val good = secs != null && still
            if (good) ok++
            log(
                (if (good) "OK  " else "HATA") + " ${s.name} | link $link | " +
                    (if (good) "${secs}s" else (err ?: "zaman aşımı")) +
                    (song?.let { " | şarkı: ${it.take(40)}" } ?: ""),
            )
            main { c.pause() }
            Thread.sleep(500)
        }
        log("TOPLAM: $ok / ${Stations.all.size} radyo çaldı")
        assertTrue("Hiçbir radyo çalmadı", ok > 0)
    }

    @Test
    fun b_keepsPlayingInBackground() {
        val device = UiDevice.getInstance(inst)
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        // the first station that plays here
        val candidates = listOf("trtturku", "powerturk", "kralfm", "babaradyo", "superfm", "joyturk", "arabeskland")
        val index = candidates.map { Stations.indexOf(it) }.firstOrNull { playAndWait(it) != null }
        assertTrue("Arka plan testi için çalan radyo bulunamadı", index != null)
        val name = Stations.all[index!!].name
        log("ARKA PLAN: $name çalıyor, uygulama açık")

        device.pressHome()
        Thread.sleep(15_000)
        val home = main { c.isPlaying }
        log("ARKA PLAN: ana ekrana geçildi, 15 sn sonra çalıyor mu: ${if (home) "EVET" else "HAYIR"}")

        device.sleep()
        Thread.sleep(25_000)
        val screenOff = main { c.isPlaying }
        log("ARKA PLAN: ekran kapandı, 25 sn sonra çalıyor mu: ${if (screenOff) "EVET" else "HAYIR"}")
        device.wakeUp()

        scenario.close()
        Thread.sleep(15_000)
        val closed = main { c.isPlaying }
        log("ARKA PLAN: uygulama ekranı kapatıldı, 15 sn sonra çalıyor mu: ${if (closed) "EVET" else "HAYIR"}")

        main { c.pause() }
        Thread.sleep(2_000)
        val paused = !main { c.isPlaying }
        log("ARKA PLAN: durdurma komutu çalıştı mı: ${if (paused) "EVET" else "HAYIR"}")

        assertTrue("Arka planda çalma kesildi", home && screenOff && closed && paused)
    }

    companion object {
        const val TAG = "SELAMI_TEST"
    }
}
