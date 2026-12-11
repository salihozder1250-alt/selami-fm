package com.selamidanisman.selamifm

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import java.util.Calendar

/** Colours by role, so one screen can be drawn as the day poster or the night poster. */
data class Palette(
    val bg: Color,        // the screen's paper
    val paper: Color,     // tickets and cards
    val text: Color,      // words on bg and paper
    val border: Color,    // ticket and button outlines
    val bar: Color,       // the black bars and strips
    val onBar: Color,     // words on bars and on red
    val red: Color,
    val gold: Color,
    val muted: Color,
    val link: Color,
    val playingRow: Color,
    val night: Boolean,
)

val DayPalette = Palette(
    bg = Color(0xFFF1E6D2),
    paper = Color(0xFFFBF5EA),
    text = Color(0xFF1B1512),
    border = Color(0xFF1B1512),
    bar = Color(0xFF1B1512),
    onBar = Color(0xFFF1E6D2),
    red = Color(0xFFC8202F),
    gold = Color(0xFFE8B04A),
    muted = Color(0xFF5A4D45),
    link = Color(0xFFA81A27),
    playingRow = Color(0xFFFFE9C2),
    night = false,
)

/** Dark claret, black and gold: the poster under a dim lamp. */
val NightPalette = Palette(
    bg = Color(0xFF17100D),
    paper = Color(0xFF221814),
    text = Color(0xFFEDE0C8),
    border = Color(0xFF4A3A30),
    bar = Color(0xFF0B0706),
    onBar = Color(0xFFEDE0C8),
    red = Color(0xFF8E1A26),
    gold = Color(0xFFC9963E),
    muted = Color(0xFFA8998A),
    link = Color(0xFFE0A15A),
    playingRow = Color(0xFF3A2418),
    night = true,
)

val LocalPalette = staticCompositionLocalOf { DayPalette }

/** A station's own colour, softened at night. */
fun stationColor(station: Station, p: Palette): Color {
    val c = Color(Stations.colorOf(station.id))
    return if (p.night) lerp(c, Color(0xFF17100D), 0.35f) else c
}

/** The record label: a light tint of the station colour, with dark words on it. */
fun labelColor(station: Station, p: Palette): Color =
    lerp(Color(Stations.colorOf(station.id)), if (p.night) Color(0xFFC9963E) else Color.White, if (p.night) 0.55f else 0.5f)

fun labelText(station: Station): Color = lerp(Color(Stations.colorOf(station.id)), Color.Black, 0.65f)

enum class ThemeMode { AUTO, DAY, NIGHT }

/** Everything the person sets, kept on the phone. */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences(PlaybackService.PREFS, Context.MODE_PRIVATE)

    var themeMode: ThemeMode
        get() = runCatching { ThemeMode.valueOf(prefs.getString("themeMode", "AUTO")!!) }.getOrDefault(ThemeMode.AUTO)
        set(v) = prefs.edit().putString("themeMode", v.name).apply()

    /** Minutes after midnight. */
    var nightStart: Int
        get() = prefs.getInt("nightStart", 21 * 60)
        set(v) = prefs.edit().putInt("nightStart", v).apply()

    var nightEnd: Int
        get() = prefs.getInt("nightEnd", 7 * 60)
        set(v) = prefs.edit().putInt("nightEnd", v).apply()

    var bedsideOnCharge: Boolean
        get() = prefs.getBoolean("bedsideOnCharge", true)
        set(v) = prefs.edit().putBoolean("bedsideOnCharge", v).apply()

    var dataSaver: Boolean
        get() = prefs.getBoolean(PlaybackService.KEY_DATA_SAVER, false)
        set(v) = prefs.edit().putBoolean(PlaybackService.KEY_DATA_SAVER, v).apply()

    companion object {
        fun isNight(mode: ThemeMode, start: Int, end: Int, now: Calendar = Calendar.getInstance()): Boolean {
            if (mode == ThemeMode.DAY) return false
            if (mode == ThemeMode.NIGHT) return true
            val m = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
            return if (start <= end) m in start until end else m >= start || m < end
        }

        fun clock(minutes: Int): String = "%02d:%02d".format(minutes / 60, minutes % 60)
    }
}
