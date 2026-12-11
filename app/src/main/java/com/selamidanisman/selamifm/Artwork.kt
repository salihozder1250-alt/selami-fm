package com.selamidanisman.selamifm

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.content.res.ResourcesCompat
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlin.math.cos
import kotlin.math.sin

/**
 * Poster-style cover art for each station, drawn on the phone: shown in the
 * notification, on the lock screen and in the car. Nothing is downloaded.
 */
object Artwork {
    private const val SIZE = 512
    private val cache = HashMap<String, Bitmap>()

    fun uri(stationId: String): Uri = Uri.parse("selamifm://art/$stationId")

    @Synchronized
    fun get(context: Context, stationId: String?): Bitmap {
        val key = stationId ?: ""
        return cache.getOrPut(key) { draw(context, Stations.byId(stationId)) }
    }

    private fun draw(context: Context, station: Station?): Bitmap {
        val bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val s = SIZE.toFloat()
        val cx = s / 2
        val cy = s / 2
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val anton = runCatching { ResourcesCompat.getFont(context, R.font.anton) }.getOrNull() ?: Typeface.DEFAULT_BOLD

        // the station's colour as a Yeşilçam sunburst poster
        val base = Stations.colorOf(station?.id).toInt()
        c.drawColor(base)
        p.color = darker(base, 0.82f)
        val rays = 24
        for (i in 0 until rays step 2) {
            val a0 = 2 * Math.PI * i / rays
            val a1 = 2 * Math.PI * (i + 1) / rays
            val path = Path().apply {
                moveTo(cx, cy)
                lineTo(cx + s * cos(a0).toFloat(), cy + s * sin(a0).toFloat())
                lineTo(cx + s * cos(a1).toFloat(), cy + s * sin(a1).toFloat())
                close()
            }
            c.drawPath(path, p)
        }

        // the 45 record
        val r = s * 0.40f
        p.style = Paint.Style.FILL
        p.color = GOLD; c.drawCircle(cx, cy, r * 1.04f, p)
        p.color = INK; c.drawCircle(cx, cy, r, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = s * 0.004f
        p.color = GROOVE
        for (f in floatArrayOf(0.92f, 0.84f, 0.76f, 0.68f, 0.6f)) c.drawCircle(cx, cy, r * f, p)
        p.color = SHINE
        p.strokeWidth = s * 0.012f
        p.strokeCap = Paint.Cap.ROUND
        c.drawArc(RectF(cx - r * 0.8f, cy - r * 0.8f, cx + r * 0.8f, cy + r * 0.8f), 200f, 45f, false, p)

        // gold label with the station's name
        p.style = Paint.Style.FILL
        val lr = r * 0.5f
        p.color = mix(base, Color.WHITE, 0.5f); c.drawCircle(cx, cy, lr, p)
        p.color = INK; c.drawCircle(cx, cy, s * 0.012f, p)

        val name = station?.name ?: "SELAMİ FM"
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = anton
            color = mix(base, Color.BLACK, 0.65f)
            textAlign = Paint.Align.CENTER
        }
        // pick the 1, 2 or 3-line split that lets the name be largest on the label
        val maxW = lr * 1.6f
        val maxH = lr * 1.15f
        var words = listOf(name)
        var best = 0f
        for (option in splits(name)) {
            text.textSize = 100f
            val widest = option.maxOf { text.measureText(it) }
            val size = minOf(s * 0.11f, 100f * maxW / widest, maxH / (option.size * 1.15f))
            if (size > best + 0.5f) { best = size; words = option }
        }
        text.textSize = best
        val lineH = text.textSize * 1.12f
        var y = cy - (words.size - 1) * lineH / 2 - lr * 0.12f + text.textSize * 0.35f
        for (w in words) {
            c.drawText(w, cx, y, text)
            y += lineH
        }
        text.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        text.textSize = s * 0.026f
        text.letterSpacing = 0.15f
        c.drawText("SELAMİ FM", cx, cy + lr * 0.72f, text)

        // a black ribbon across the bottom, like a poster's credit line
        p.color = INK
        c.drawRect(0f, s * 0.9f, s, s, p)
        text.color = CREAM
        text.textSize = s * 0.03f
        text.letterSpacing = 0.18f
        c.drawText("SELAMİ DANIŞMAN TAKDİM EDER", cx, s * 0.962f, text)
        return bmp
    }

    /** Ways to break a name into one, two or three lines. */
    private fun splits(name: String): List<List<String>> {
        val parts = name.split(" ")
        val out = mutableListOf(listOf(name))
        for (i in 1 until parts.size) {
            out += listOf(parts.take(i).joinToString(" "), parts.drop(i).joinToString(" "))
            for (j in i + 1 until parts.size) {
                out += listOf(parts.take(i).joinToString(" "), parts.subList(i, j).joinToString(" "), parts.drop(j).joinToString(" "))
            }
        }
        return out
    }

    private fun darker(c: Int, f: Float) = Color.rgb((Color.red(c) * f).toInt(), (Color.green(c) * f).toInt(), (Color.blue(c) * f).toInt())
    private fun mix(a: Int, b: Int, t: Float) = Color.rgb(
        (Color.red(a) + (Color.red(b) - Color.red(a)) * t).toInt(),
        (Color.green(a) + (Color.green(b) - Color.green(a)) * t).toInt(),
        (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t).toInt(),
    )
    private val INK = Color.rgb(27, 21, 18)
    private val GOLD = Color.rgb(232, 176, 74)
    private val GROOVE = Color.rgb(70, 58, 52)
    private val SHINE = Color.rgb(120, 105, 95)
    private val CREAM = Color.rgb(241, 230, 210)
}

/** Hands the notification and lock screen our drawn cover art. */
@OptIn(UnstableApi::class)
class ArtworkLoader(private val context: Context, private val fallback: BitmapLoader) : BitmapLoader {
    override fun supportsMimeType(mimeType: String): Boolean = fallback.supportsMimeType(mimeType)
    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> = fallback.decodeBitmap(data)
    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> =
        if (uri.scheme == "selamifm") Futures.immediateFuture(Artwork.get(context, uri.lastPathSegment))
        else fallback.loadBitmap(uri)
}
