package com.selamidanisman.selamifm

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sin

private val Anton = FontFamily(Font(R.font.anton))
private val Groove = Color(0xFF3A302B)
private val CurtainDark = Color(0xFF6E0C16)
private val Night = Color(0xFF0B0706)
private val Tr = Locale("tr", "TR")

private enum class Screen { SPLASH, HOME, PLAYER, ALL, SETTINGS, BEDSIDE }

@Composable
private fun T(
    text: String,
    color: Color,
    size: TextUnit = 14.sp,
    anton: Boolean = false,
    bold: Boolean = false,
    spacing: TextUnit = TextUnit.Unspecified,
    lineHeight: TextUnit = TextUnit.Unspecified,
    align: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
    modifier: Modifier = Modifier,
) {
    BasicText(
        text = text,
        modifier = modifier,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        style = TextStyle(
            color = color,
            fontSize = size,
            fontFamily = if (anton) Anton else FontFamily.SansSerif,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            letterSpacing = spacing,
            lineHeight = lineHeight,
            textAlign = align,
        ),
    )
}

@Composable
fun SelamiApp(state: RadioState, actions: RadioActions) {
    var screen by rememberSaveable { mutableStateOf(Screen.SPLASH) }
    var back by rememberSaveable { mutableStateOf(Screen.HOME) }

    LaunchedEffect(Unit) {
        if (screen == Screen.SPLASH) {
            delay(2700)
            screen = Screen.HOME
        }
    }
    // The theme follows the clock: checked every half minute, which costs nothing.
    var night by remember { mutableStateOf(Settings.isNight(state.themeMode, state.nightStart, state.nightEnd)) }
    LaunchedEffect(state.themeMode, state.nightStart, state.nightEnd) {
        while (true) {
            night = Settings.isNight(state.themeMode, state.nightStart, state.nightEnd)
            delay(30_000)
        }
    }
    // Plugged in while the radio plays: the bedside record player comes up.
    LaunchedEffect(state.bedsideRequest) {
        if (state.bedsideRequest) {
            state.bedsideRequest = false
            if (screen != Screen.SPLASH && screen != Screen.BEDSIDE) {
                back = screen
                screen = Screen.BEDSIDE
            }
        }
    }
    BackHandler(enabled = screen != Screen.HOME && screen != Screen.SPLASH) {
        screen = if (screen == Screen.BEDSIDE) back else Screen.HOME
    }

    val open: (Station) -> Unit = { actions.play(it); screen = Screen.PLAYER }
    val bedside = { back = screen; screen = Screen.BEDSIDE }

    CompositionLocalProvider(LocalPalette provides if (night) NightPalette else DayPalette) {
        when (screen) {
            Screen.SPLASH -> SplashScreen()
            Screen.HOME -> HomeScreen(state, actions, onOpen = open, onAll = { screen = Screen.ALL },
                onPlayer = { screen = Screen.PLAYER }, onSettings = { screen = Screen.SETTINGS })
            Screen.PLAYER -> PlayerScreen(state, actions, onBack = { screen = Screen.HOME }, onAll = { screen = Screen.ALL },
                onBedside = bedside)
            Screen.ALL -> AllScreen(state, onOpen = open, onBack = { screen = Screen.HOME })
            Screen.SETTINGS -> SettingsScreen(state, actions, onBack = { screen = Screen.HOME }, onBedside = bedside)
            Screen.BEDSIDE -> BedsideScreen(state, actions, onClose = { screen = back })
        }
    }
}

/* ---------- Açılış ---------- */

@Composable
internal fun SplashScreen(curtain: Boolean = true) {
    Box(Modifier.fillMaxSize()) {
        SplashContent()
        if (curtain) Curtain()
    }
}

@Composable
private fun SplashContent() {
    val p = LocalPalette.current
    Column(
        Modifier.fillMaxSize().background(p.red),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().background(p.bar).statusBarsPadding().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            T("SELAMİ DANIŞMAN TAKDİM EDER", p.onBar, 11.sp, bold = true, spacing = 3.sp)
        }
        Spacer(Modifier.weight(1f))
        Box(contentAlignment = Alignment.Center) {
            Vinyl(300.dp, rotating = true, labelColor = p.gold)
            T("SELAMİ\nFM", p.onBar, 104.sp, anton = true, lineHeight = 96.sp, align = TextAlign.Center)
        }
        Spacer(Modifier.height(28.dp))
        Box(Modifier.rotate(-3f).background(p.bar).padding(horizontal = 18.dp, vertical = 8.dp)) {
            T("DERT · SEVDA · DAMAR", p.gold, 24.sp, anton = true, spacing = 1.sp)
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth().background(p.bar).navigationBarsPadding().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
            T("BURSA NİLÜFER’DEN", p.gold, 11.sp, bold = true, spacing = 2.sp)
        }
    }
}

/** A cinema curtain that parts to reveal the poster. */
@Composable
private fun Curtain() {
    val p = LocalPalette.current
    val red = p.red
    val gold = p.gold
    val open = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(350)
        open.animateTo(1f, tween(1300, easing = FastOutSlowInEasing))
    }
    Canvas(Modifier.fillMaxSize()) {
        val half = size.width / 2
        val shift = half * open.value
        val folds = 6
        val fold = half / folds
        for (side in 0..1) {
            val left = if (side == 0) -shift else half + shift
            for (i in 0 until folds) {
                val x = left + i * fold
                drawRect(
                    Brush.horizontalGradient(
                        0f to CurtainDark, 0.45f to red, 0.55f to red, 1f to CurtainDark,
                        startX = x, endX = x + fold,
                    ),
                    topLeft = Offset(x, 0f),
                    size = Size(fold + 1f, size.height),
                )
            }
            drawRect(gold, Offset(left, size.height - 14.dp.toPx()), Size(half, 6.dp.toPx()))
        }
        val valance = 54.dp.toPx() * (1f - open.value)
        if (valance > 0f) {
            drawRect(CurtainDark, Offset.Zero, Size(size.width, valance))
            drawRect(gold, Offset(0f, valance), Size(size.width, 4.dp.toPx()))
        }
    }
}

/* ---------- Ana ekran ---------- */

@Composable
internal fun HomeScreen(
    state: RadioState,
    actions: RadioActions,
    onOpen: (Station) -> Unit,
    onAll: () -> Unit,
    onPlayer: () -> Unit,
    onSettings: () -> Unit = {},
) {
    val p = LocalPalette.current
    val damar = Stations.all.filter { it.group == Stations.DAMAR }
    val dini = Stations.all.filter { it.group == Stations.DINI }
    val favs = Stations.all.filter { state.favorites.contains(it.id) }
    Column(Modifier.fillMaxSize().background(p.bg)) {
        Row(
            Modifier.fillMaxWidth().background(p.bar).statusBarsPadding().padding(start = 20.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            T("SELAMİ DANIŞMAN TAKDİM EDER", p.onBar, 11.sp, bold = true, spacing = 2.sp, modifier = Modifier.weight(1f))
            T(if (p.night) "GECE AFİŞİ" else "NİLÜFER", p.gold, 11.sp, bold = true, spacing = 2.sp)
            IconButton(Ic.GEAR, p.onBar, "Ayarlar", onSettings)
        }
        LazyColumn(Modifier.weight(1f)) {
            item { Hero() }
            item { SectionTitle("BU GECE SAHNEDE", "TÜMÜ →", onAll) }
            items(damar.size) { i ->
                TicketRow(i + 1, damar[i], playing = state.currentId == damar[i].id) { onOpen(damar[i]) }
            }
            item { SectionTitle("İLAHİ & DİNİ", "TÜMÜ →", onAll) }
            items(dini.size) { i ->
                TicketRow(i + 1, dini[i], playing = state.currentId == dini[i].id) { onOpen(dini[i]) }
            }
            if (favs.isNotEmpty()) {
                item { SectionTitle("FAVORİLERİN", null, {}) }
                items(favs.size) { i ->
                    TicketRow(i + 1, favs[i], playing = state.currentId == favs[i].id) { onOpen(favs[i]) }
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(16.dp)) {
                    Box(
                        Modifier.fillMaxWidth().border(2.dp, p.border).clickable(onClick = onAll).padding(14.dp),
                        contentAlignment = Alignment.Center,
                    ) { T("TÜM RADYOLAR · TÜRKİYE · BURSA", p.text, 15.sp, anton = true, spacing = 0.5.sp) }
                }
            }
            item { DataSaverRow(state.dataSaver) { actions.toggleDataSaver() } }
            item { Spacer(Modifier.height(12.dp)) }
        }
        val current = Stations.byId(state.currentId)
        if (current != null) MiniPlayer(current, state, actions, onPlayer)
        else Spacer(Modifier.fillMaxWidth().background(p.bar).navigationBarsPadding())
    }
}

@Composable
private fun Hero() {
    val p = LocalPalette.current
    Box(Modifier.fillMaxWidth().heightIn(min = 300.dp).background(p.red).clipToBounds()) {
        Box(Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) {
            Box(Modifier.offset(x = 80.dp)) {
                Vinyl(250.dp, rotating = false, labelColor = p.gold) { T("45’LİK", Night, 16.sp, anton = true) }
            }
        }
        Column(Modifier.padding(20.dp)) {
            Box(Modifier.background(p.bar).padding(horizontal = 10.dp, vertical = 5.dp)) {
                T("● CANLI", p.gold, 11.sp, bold = true, spacing = 2.sp)
            }
            Spacer(Modifier.height(10.dp))
            T("SELAMİ\nFM", p.onBar, 80.sp, anton = true, lineHeight = 74.sp)
            Spacer(Modifier.height(8.dp))
            T("DERT, SEVDA\nVE BOL DAMAR", p.bar, 21.sp, anton = true, lineHeight = 23.sp)
        }
    }
}

@Composable
private fun SectionTitle(title: String, link: String?, onLink: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 18.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        T(title, p.text, 24.sp, anton = true, spacing = 0.5.sp, modifier = Modifier.weight(1f))
        if (link != null) {
            Box(Modifier.clickable(onClick = onLink).padding(8.dp)) { T(link, p.link, 12.sp, bold = true) }
        }
    }
}

@Composable
private fun TicketRow(no: Int, station: Station, playing: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(if (playing) p.playingRow else p.paper)
            .border(2.dp, p.border)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.width(56.dp).fillMaxHeight().background(if (playing) stationColor(station, p) else if (no % 2 == 1) p.red else p.bar),
            contentAlignment = Alignment.Center,
        ) { T(no.toString().padStart(2, '0'), p.onBar, 18.sp, anton = true) }
        DashedLine()
        Column(Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp)) {
            T(station.name, p.text, 19.sp, anton = true, spacing = 0.3.sp, maxLines = 1)
            T(if (playing) "Şimdi çalıyor" else station.meta, if (playing) p.link else p.muted, 12.sp, bold = playing, maxLines = 1)
        }
        Box(
            Modifier.padding(end = 8.dp).size(44.dp).border(2.dp, p.border, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(if (playing) Ic.EQ else Ic.PLAY, p.text, 16.dp) }
    }
}

@Composable
private fun DashedLine() {
    val color = LocalPalette.current.border
    Canvas(Modifier.width(2.dp).fillMaxHeight()) {
        var y = 0f
        val dash = 5.dp.toPx()
        while (y < size.height) {
            drawLine(color, Offset(size.width / 2, y), Offset(size.width / 2, (y + dash).coerceAtMost(size.height)), strokeWidth = size.width)
            y += dash * 2
        }
    }
}

@Composable
private fun MiniPlayer(station: Station, state: RadioState, actions: RadioActions, onOpen: () -> Unit) {
    val p = LocalPalette.current
    val sc = stationColor(station, p)
    Column(Modifier.fillMaxWidth().background(p.bar)) {
        Box(Modifier.fillMaxWidth().height(3.dp).background(sc))
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onOpen).navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(44.dp).background(Color(0xFF2A221E), CircleShape), contentAlignment = Alignment.Center) {
                Box(Modifier.size(24.dp).background(labelColor(station, p), CircleShape), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(5.dp).background(Night, CircleShape))
                }
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                T(station.name, p.onBar, 17.sp, anton = true, spacing = 0.3.sp, maxLines = 1)
                T(state.nowPlaying?.takeIf { state.isPlaying } ?: statusText(state), p.gold, 12.sp, maxLines = 1)
            }
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(sc, CircleShape).clickable { actions.toggle() },
                contentAlignment = Alignment.Center,
            ) { Icon(if (state.isPlaying || state.buffering) Ic.PAUSE else Ic.PLAY, p.onBar, 18.dp) }
        }
    }
}

private fun statusText(state: RadioState): String = when {
    state.reconnecting -> "Bağlantı koptu · yeniden bağlanıyor…"
    state.hasError -> "Yayın alınamadı · tekrar dene"
    state.buffering -> "Bağlanıyor…"
    state.isPlaying -> "Canlı yayında"
    else -> "Duraklatıldı"
}

@Composable
private fun DataSaverRow(on: Boolean, onToggle: () -> Unit) {
    ToggleTicket("VERİ TASARRUFU", "Destekleyen radyolarda düşük kalite yayın, daha az mobil veri", on, onToggle)
}

@Composable
private fun ToggleTicket(title: String, note: String, on: Boolean, onToggle: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth().height(IntrinsicSize.Min).background(p.paper)
            .border(2.dp, p.border).clickable(onClick = onToggle),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(64.dp).fillMaxHeight().background(if (on) p.red else p.bar), contentAlignment = Alignment.Center) {
            T(if (on) "AÇIK" else "KAPALI", p.onBar, 14.sp, anton = true, spacing = 0.5.sp)
        }
        DashedLine()
        Column(Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 10.dp)) {
            T(title, p.text, 16.sp, anton = true, spacing = 0.5.sp)
            T(note, p.muted, 12.sp)
        }
    }
}

/* ---------- Çalan radyo ---------- */

@Composable
internal fun PlayerScreen(
    state: RadioState,
    actions: RadioActions,
    onBack: () -> Unit,
    onAll: () -> Unit,
    onBedside: () -> Unit = {},
) {
    val p = LocalPalette.current
    val station = Stations.byId(state.currentId) ?: Stations.all.first()
    var sleepDialog by remember { mutableStateOf(false) }
    val fav = state.favorites.contains(station.id)
    val sc = stationColor(station, p)
    val shadow = lerp(sc, Color.Black, 0.35f)

    Column(Modifier.fillMaxSize().background(p.bg)) {
        Row(
            Modifier.fillMaxWidth().background(p.bar).statusBarsPadding().padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(Ic.DOWN, p.onBar, "Geri", onBack)
            T("ŞİMDİ GÖSTERİMDE", p.onBar, 18.sp, anton = true, spacing = 1.sp, align = TextAlign.Center, modifier = Modifier.weight(1f))
            IconButton(Ic.CLOCK, p.onBar, "Tam ekran pikap", onBedside)
            IconButton(Ic.SHARE, p.onBar, "Paylaş") { actions.share(station) }
        }
        Box(Modifier.fillMaxWidth().weight(1f).background(sc), contentAlignment = Alignment.Center) {
            val bar = p.bar
            Canvas(Modifier.fillMaxWidth().height(10.dp).align(Alignment.TopCenter)) {
                val w = 14.dp.toPx()
                var x = 0f
                while (x < size.width) { drawRect(bar, Offset(x, 0f), Size(w, size.height)); x += w * 2 }
            }
            Box(Modifier.offset(x = 6.dp, y = 6.dp)) { Box(Modifier.size(250.dp).background(shadow, CircleShape)) }
            Vinyl(250.dp, rotating = state.isPlaying, labelColor = labelColor(station, p)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    T(station.name, labelText(station), 17.sp, anton = true, align = TextAlign.Center, maxLines = 2, lineHeight = 18.sp,
                        modifier = Modifier.width(84.dp))
                    T("SELAMİ FM", labelText(station), 8.sp, bold = true, spacing = 1.5.sp)
                }
            }
            Tonearm(down = state.isPlaying || state.buffering, modifier = Modifier.size(290.dp).offset(x = 40.dp))
            Box(Modifier.align(Alignment.BottomStart).padding(14.dp).background(p.bar).padding(horizontal = 10.dp, vertical = 5.dp)) {
                T(
                    when {
                        state.reconnecting -> "● YENİDEN BAĞLANIYOR…"
                        state.hasError -> "● YAYIN ALINAMADI"
                        state.buffering -> "● BAĞLANIYOR…"
                        state.isPlaying -> "● CANLI YAYIN"
                        else -> "● DURAKLATILDI"
                    },
                    p.gold, 11.sp, bold = true, spacing = 2.sp,
                )
            }
        }
        SoundBars(playing = state.isPlaying)
        MarqueeStrip(
            if (state.nowPlaying != null && state.isPlaying) "ŞİMDİ ÇALIYOR: ${state.nowPlaying}"
            else "${station.name} · ${station.meta.uppercase(Tr)} · SELAMİ DANIŞMAN TAKDİM EDER",
        )
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                T(station.name, p.text, 40.sp, anton = true, lineHeight = 42.sp, maxLines = 2)
                T(station.meta + " · " + groupLabel(station.group), p.muted, 14.sp)
            }
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(if (fav) sc else Color.Transparent, CircleShape)
                    .border(2.dp, p.border, CircleShape).clickable { actions.toggleFavorite(station) },
                contentAlignment = Alignment.Center,
            ) { Icon(Ic.HEART, if (fav) p.onBar else p.text, 22.dp, filled = fav) }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(Ic.MOON, p.text, "Uyku zamanlayıcı") { sleepDialog = true }
            RoundButton(56.dp, Color.Transparent, "Önceki radyo", { actions.previous() }) { Icon(Ic.PREV, p.text, 22.dp) }
            Box(Modifier.size(88.dp)) {
                Box(Modifier.offset(4.dp, 4.dp).size(84.dp).background(p.bar, CircleShape))
                RoundButton(84.dp, sc, if (state.isPlaying) "Duraklat" else "Çal", { actions.toggle() }) {
                    Icon(if (state.isPlaying || state.buffering) Ic.PAUSE else Ic.PLAY, p.onBar, 30.dp)
                }
            }
            RoundButton(56.dp, Color.Transparent, "Sonraki radyo", { actions.next() }) { Icon(Ic.NEXT, p.text, 22.dp) }
            IconButton(Ic.LIST, p.text, "Radyo listesi", onAll)
        }
        SleepTicket(state, actions, onPick = { sleepDialog = true })
        Spacer(Modifier.navigationBarsPadding().height(12.dp))
    }

    if (sleepDialog) {
        SleepDialog(onDismiss = { sleepDialog = false }) { minutes ->
            actions.setSleep(minutes)
            sleepDialog = false
        }
    }
}

private fun groupLabel(group: String) = when (group) {
    Stations.DAMAR -> "Damar"
    Stations.TURKIYE -> "Türkiye geneli"
    Stations.DINI -> "İlahi & dini"
    else -> "Bursa"
}

/**
 * Bars that move with the loudness of the music. They only animate while the radio
 * plays and this screen is open, about 20 times a second, to spare the battery.
 */
@Composable
private fun SoundBars(playing: Boolean) {
    val p = LocalPalette.current
    val heights = remember { floatArrayOf(.35f, .6f, .9f, .7f, 1f, .75f, .95f, .8f, .55f, .85f, 1f, .7f, .6f, .95f, .8f, .5f, .7f, .9f, .75f, .45f, .65f, .85f, .6f, .4f) }
    var level by remember { mutableFloatStateOf(0f) }
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playing) {
        if (!playing) {
            level = 0f
            return@LaunchedEffect
        }
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (now - last > 50_000_000L) {
                    last = now
                    t = (now / 1_000_000_000.0).toFloat()
                    level = level * 0.5f + AudioLevel.level * 0.5f
                }
            }
        }
    }
    val bar = p.bar
    val gold = if (p.night) lerp(p.gold, bar, 0.25f) else p.gold
    val light = if (p.night) lerp(p.onBar, bar, 0.35f) else p.onBar
    Canvas(Modifier.fillMaxWidth().height(52.dp).background(bar)) {
        val n = heights.size
        val gap = 4.dp.toPx()
        val w = (size.width - 32.dp.toPx() - gap * (n - 1)) / n
        val maxH = size.height - 16.dp.toPx()
        for (i in 0 until n) {
            val wobble = if (playing) 0.75f + 0.25f * sin(t * (5f + i % 5) + i * 1.7f) else 0f
            val h = (maxH * (0.08f + 0.92f * heights[i] * level * wobble)).coerceIn(3.dp.toPx(), maxH)
            val x = 16.dp.toPx() + i * (w + gap)
            drawRect(if (i % 5 == 2) light else gold, Offset(x, size.height - 8.dp.toPx() - h), Size(w, h))
        }
    }
}

@Composable
private fun SleepTicket(state: RadioState, actions: RadioActions, onPick: () -> Unit) {
    val p = LocalPalette.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.sleepEndsAt) {
        while (state.sleepEndsAt > 0) {
            now = System.currentTimeMillis()
            if (now >= state.sleepEndsAt) { state.sleepEndsAt = 0L; break }
            delay(15_000)
        }
    }
    val active = state.sleepEndsAt > now
    val minutes = if (active) ((state.sleepEndsAt - now + 59_999) / 60_000).toInt() else 0
    Row(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(IntrinsicSize.Min).background(p.paper).border(2.dp, p.border)
            .clickable(onClick = onPick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.width(64.dp).fillMaxHeight().background(p.bar).padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            T(if (active) minutes.toString() else "—", p.gold, 22.sp, anton = true)
            T("DK", p.gold, 11.sp, anton = true, spacing = 1.sp)
        }
        DashedLine()
        Column(Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 10.dp)) {
            T("SEANS SONU", p.text, 16.sp, anton = true, spacing = 0.5.sp)
            T(if (active) "Radyo $minutes dakika sonra susar" else "Uyku zamanlayıcısı kapalı · ayarla", p.muted, 12.sp)
        }
        if (active) {
            Box(Modifier.clickable { actions.setSleep(0) }.padding(14.dp)) { T("İPTAL", p.link, 12.sp, bold = true) }
        }
    }
}

@Composable
private fun SleepDialog(onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val p = LocalPalette.current
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().background(p.bg).border(3.dp, p.border).padding(18.dp)) {
            T("SEANS NE ZAMAN BİTSİN?", p.text, 22.sp, anton = true)
            Spacer(Modifier.height(12.dp))
            listOf(15, 30, 45, 60, 90).forEach { m ->
                Box(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp).background(p.paper).border(2.dp, p.border)
                        .clickable { onPick(m) }.padding(14.dp),
                ) { T("$m DAKİKA", p.text, 17.sp, anton = true) }
            }
            Box(
                Modifier.fillMaxWidth().padding(top = 8.dp).background(p.bar).clickable { onPick(0) }.padding(14.dp),
                contentAlignment = Alignment.Center,
            ) { T("ZAMANLAYICIYI KAPAT", p.onBar, 15.sp, anton = true) }
        }
    }
}

/* ---------- Tüm radyolar ---------- */

@Composable
internal fun AllScreen(state: RadioState, onOpen: (Station) -> Unit, onBack: () -> Unit) {
    val p = LocalPalette.current
    var query by rememberSaveable { mutableStateOf("") }
    val q = query.trim().lowercase(Tr)
    Column(Modifier.fillMaxSize().background(p.bg)) {
        Row(
            Modifier.fillMaxWidth().background(p.bar).statusBarsPadding().padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(Ic.BACK, p.onBar, "Geri", onBack)
            T("TÜM RADYOLAR", p.onBar, 28.sp, anton = true, spacing = 0.5.sp)
        }
        LazyColumn(Modifier.weight(1f)) {
            item {
                Row(
                    Modifier.padding(16.dp).fillMaxWidth().height(50.dp).background(p.paper).border(2.dp, p.border).padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Ic.SEARCH, p.text, 18.dp)
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) T("Radyo ya da tür ara", p.muted, 15.sp)
                        BasicTextField(
                            value = query, onValueChange = { query = it }, singleLine = true,
                            textStyle = TextStyle(color = p.text, fontSize = 15.sp), cursorBrush = SolidColor(p.red),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            var n = 0
            Stations.groups.forEachIndexed { gi, group ->
                val list = Stations.all.filter {
                    it.group == group && (q.isEmpty() || it.name.lowercase(Tr).contains(q) || it.meta.lowercase(Tr).contains(q))
                }
                if (list.isNotEmpty()) {
                    item {
                        Row(
                            Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp).fillMaxWidth()
                                .background(if (gi % 2 == 0) p.red else p.bar).padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            T(group, p.onBar, 22.sp, anton = true, spacing = 0.5.sp, modifier = Modifier.weight(1f))
                            T("${list.size} RADYO", p.gold, 12.sp, bold = true)
                        }
                    }
                    val start = n
                    items(list, key = { it.id }) { s ->
                        TicketRow(start + list.indexOf(s) + 1, s, playing = state.currentId == s.id) { onOpen(s) }
                    }
                    n += list.size
                }
            }
            item {
                T("SELAMİ DANIŞMAN TAKDİM EDER", p.link, 15.sp, anton = true, spacing = 1.sp,
                    align = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp))
            }
            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }
}

/* ---------- Ayarlar ---------- */

@Composable
internal fun SettingsScreen(state: RadioState, actions: RadioActions, onBack: () -> Unit, onBedside: () -> Unit) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxSize().background(p.bg)) {
        Row(
            Modifier.fillMaxWidth().background(p.bar).statusBarsPadding().padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(Ic.BACK, p.onBar, "Geri", onBack)
            T("AYARLAR", p.onBar, 28.sp, anton = true, spacing = 0.5.sp)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            SettingsHeader("GECE AFİŞİ")
            Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(ThemeMode.AUTO to "OTOMATİK", ThemeMode.DAY to "HEP GÜNDÜZ", ThemeMode.NIGHT to "HEP GECE").forEach { (mode, label) ->
                    val on = state.themeMode == mode
                    Box(
                        Modifier.weight(1f).height(48.dp).background(if (on) p.red else p.paper).border(2.dp, p.border)
                            .clickable { actions.setThemeMode(mode) },
                        contentAlignment = Alignment.Center,
                    ) { T(label, if (on) p.onBar else p.text, 14.sp, anton = true, spacing = 0.3.sp) }
                }
            }
            if (state.themeMode == ThemeMode.AUTO) {
                TimeStepper("GECE BAŞLASIN", state.nightStart) { actions.setNightStart(it) }
                TimeStepper("SABAH BİTSİN", state.nightEnd) { actions.setNightEnd(it) }
                T("Gece afişi ${Settings.clock(state.nightStart)}’de açılır, ${Settings.clock(state.nightEnd)}’de normale döner.",
                    p.muted, 12.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
            }

            SettingsHeader("TAM EKRAN PİKAP")
            ToggleTicket("ŞARJA TAKINCA AÇILSIN", "Radyo çalarken telefonu şarja takınca başucu ekranı gelir", state.bedsideOnCharge) {
                actions.setBedsideOnCharge(!state.bedsideOnCharge)
            }
            ActionTicket("ŞİMDİ AÇ", "Büyük saat, dönen plak, uyku zamanlayıcısı", onBedside)
            ActionTicket("EKRAN KORUYUCU YAP", "Android ayarlarında “Ekran koruyucu” → Selami FM pikap seç") { actions.openDreamSettings() }

            SettingsHeader("ANA EKRAN KUTUCUKLARI")
            ActionTicket("PLAK · 2X2", "Radyonun kapağı ve çal düğmesi") { actions.pinWidget(WidgetKind.SMALL) }
            ActionTicket("FAVORİLER · 4X2", "En sevdiğin dört radyo, dokununca çalar") { actions.pinWidget(WidgetKind.FAV) }
            ActionTicket("ŞERİT · 4X1", "Radyonun adı, şarkı, çal ve sonraki") { actions.pinWidget(WidgetKind.STRIP) }
            T("Kutucukları istediğin zaman ana ekranda basılı tutup taşıyabilir, büyütebilir ya da kaldırabilirsin.",
                p.muted, 12.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))

            SettingsHeader("YAYIN")
            DataSaverRow(state.dataSaver) { actions.toggleDataSaver() }

            T("SELAMİ DANIŞMAN TAKDİM EDER", p.link, 15.sp, anton = true, spacing = 1.sp,
                align = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 28.dp))
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun SettingsHeader(title: String) {
    val p = LocalPalette.current
    T(title, p.text, 22.sp, anton = true, spacing = 0.5.sp, modifier = Modifier.padding(start = 20.dp, top = 22.dp, bottom = 6.dp))
}

@Composable
private fun ActionTicket(title: String, note: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth().height(IntrinsicSize.Min).background(p.paper)
            .border(2.dp, p.border).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 10.dp)) {
            T(title, p.text, 16.sp, anton = true, spacing = 0.5.sp)
            T(note, p.muted, 12.sp)
        }
        T("→", p.link, 20.sp, anton = true, modifier = Modifier.padding(end = 16.dp))
    }
}

@Composable
private fun TimeStepper(title: String, minutes: Int, onChange: (Int) -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth().background(p.paper).border(2.dp, p.border),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        T(title, p.text, 16.sp, anton = true, spacing = 0.5.sp, modifier = Modifier.weight(1f).padding(start = 14.dp))
        Box(Modifier.size(48.dp).clickable { onChange((minutes + 24 * 60 - 30) % (24 * 60)) }, contentAlignment = Alignment.Center) {
            T("−", p.text, 22.sp, anton = true)
        }
        T(Settings.clock(minutes), p.text, 22.sp, anton = true, modifier = Modifier.width(70.dp), align = TextAlign.Center)
        Box(Modifier.size(48.dp).clickable { onChange((minutes + 30) % (24 * 60)) }, contentAlignment = Alignment.Center) {
            T("+", p.text, 22.sp, anton = true)
        }
    }
}

/* ---------- Tam ekran pikap ---------- */

@Composable
private fun BedsideScreen(state: RadioState, actions: RadioActions, onClose: () -> Unit) {
    DisposableEffect(Unit) {
        actions.setBedsideActive(true)
        onDispose { actions.setBedsideActive(false) }
    }
    BedsideContent(state, onToggle = { actions.toggle() }, onClose = onClose)
}

/**
 * The bedside record player: big clock, date, spinning record, sleep timer.
 * Shown from the app or as Android's screen saver. Everything shifts a few pixels
 * every minute so nothing burns into the screen.
 */
@Composable
internal fun BedsideContent(state: RadioState, onToggle: (() -> Unit)?, onClose: (() -> Unit)?) {
    val station = Stations.byId(state.currentId) ?: Stations.all.first()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(20_000)
        }
    }
    val minute = (now / 60_000).toInt()
    val dx = ((minute * 7) % 13 - 6).dp
    val dy = ((minute * 5) % 11 - 5).dp
    val clock = SimpleDateFormat("HH:mm", Tr).format(Date(now))
    val date = SimpleDateFormat("EEEE · d MMMM", Tr).format(Date(now)).uppercase(Tr)
    val sleepMin = if (state.sleepEndsAt > now) ((state.sleepEndsAt - now + 59_999) / 60_000).toInt() else 0
    val cream = Color(0xFFEDE0C8)
    val dim = Color(0xFF8A7B6E)
    val gold = Color(0xFFC9963E)
    val night = NightPalette

    Box(
        Modifier.fillMaxSize().background(Night)
            .then(if (onClose != null) Modifier.clickable(onClick = onClose) else Modifier),
    ) {
        Column(
            Modifier.fillMaxSize().offset(dx, dy).statusBarsPadding().navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(40.dp))
            T(clock, cream, 96.sp, anton = true, spacing = 2.sp)
            T(date, dim, 13.sp, bold = true, spacing = 3.sp)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.width(330.dp).height(290.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF3A2418))
                    .border(3.dp, Color(0xFF1B1512), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(Modifier.padding(start = 16.dp)) {
                    Vinyl(230.dp, rotating = state.isPlaying, labelColor = labelColor(station, night)) {
                        T(station.name, labelText(station), 15.sp, anton = true, align = TextAlign.Center, maxLines = 2,
                            lineHeight = 16.sp, modifier = Modifier.width(80.dp))
                    }
                }
                Tonearm(down = state.isPlaying, modifier = Modifier.size(250.dp).offset(x = 62.dp), armColor = Color(0xFFC9C1B4))
            }
            Spacer(Modifier.height(22.dp))
            T("${station.name} · ${if (state.isPlaying) "CANLI" else "DURAKLATILDI"}", gold, 24.sp, anton = true, spacing = 0.5.sp)
            T(
                state.nowPlaying?.takeIf { state.isPlaying }
                    ?: if (sleepMin > 0) "Uyku zamanlayıcısı: $sleepMin dk sonra susar" else "Uyku zamanlayıcısı kapalı",
                dim, 13.sp, maxLines = 1, modifier = Modifier.padding(horizontal = 24.dp),
            )
            if (sleepMin > 0 && state.nowPlaying != null && state.isPlaying) {
                T("Uyku zamanlayıcısı: $sleepMin dk sonra susar", dim, 13.sp)
            }
            Spacer(Modifier.weight(1f))
            if (onToggle != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(60.dp).clip(CircleShape).background(Color(0xFF5A0F18), CircleShape)
                            .border(2.dp, gold, CircleShape).clickable(onClick = onToggle),
                        contentAlignment = Alignment.Center,
                    ) { Icon(if (state.isPlaying) Ic.PAUSE else Ic.PLAY, cream, 22.dp) }
                }
                Spacer(Modifier.height(10.dp))
                T("Kapatmak için ekrana dokun", dim, 11.sp)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/* ---------- Şerit, iğne kolu, plak ---------- */

/** A cinema-sign strip that scrolls the song name. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MarqueeStrip(text: String) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().background(p.bar).padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.padding(horizontal = 12.dp).size(8.dp).background(p.gold, CircleShape))
        Box(Modifier.weight(1f).clipToBounds()) {
            T(
                "$text   ★   $text   ★   ", p.gold, 16.sp, anton = true, spacing = 0.8.sp, maxLines = 1,
                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 600, velocity = 40.dp),
            )
        }
        Box(Modifier.padding(horizontal = 12.dp).size(8.dp).background(p.gold, CircleShape))
    }
}

/** The record player's arm: on the record while it plays, lifted off when it stops. */
@Composable
private fun Tonearm(down: Boolean, modifier: Modifier = Modifier, armColor: Color = LocalPalette.current.paper) {
    val p = LocalPalette.current
    val ink = Color(0xFF1B1512)
    val gold = p.gold
    val arm = if (p.night && armColor == p.paper) Color(0xFFC9C1B4) else armColor
    val angle by animateFloatAsState(if (down) 0f else -18f, tween(900, easing = FastOutSlowInEasing), label = "arm")
    Canvas(modifier) {
        val u = size.minDimension / 300f
        val pivot = Offset(270 * u, 26 * u)
        rotate(angle, pivot) {
            val elbow = Offset(255 * u, 150 * u)
            val head = Offset(196 * u, 188 * u)
            drawLine(ink, pivot, elbow, strokeWidth = 9 * u, cap = StrokeCap.Round)
            drawLine(ink, elbow, head, strokeWidth = 9 * u, cap = StrokeCap.Round)
            drawLine(arm, pivot, elbow, strokeWidth = 5 * u, cap = StrokeCap.Round)
            drawLine(arm, elbow, head, strokeWidth = 5 * u, cap = StrokeCap.Round)
            rotate(-35f, head) {
                drawRect(ink, Offset(head.x - 12 * u, head.y - 7 * u), Size(28 * u, 18 * u))
                drawRect(gold, Offset(head.x - 9 * u, head.y - 4 * u), Size(22 * u, 12 * u))
            }
            drawRect(ink, Offset(pivot.x - 9 * u, pivot.y - 34 * u), Size(18 * u, 22 * u))
        }
        drawCircle(ink, 20 * u, pivot)
        drawCircle(gold, 13 * u, pivot)
        drawCircle(ink, 5 * u, pivot)
    }
}

@Composable
private fun Vinyl(
    size: Dp,
    rotating: Boolean,
    labelColor: Color,
    label: (@Composable BoxScope.() -> Unit)? = null,
) {
    val angle = if (rotating) {
        val t = rememberInfiniteTransition(label = "vinyl")
        t.animateFloat(0f, 360f, infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart), label = "spin").value
    } else 0f
    val ink = Color(0xFF1B1512)
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size).rotate(angle)) {
            val r = this.size.minDimension / 2
            drawCircle(ink, r)
            listOf(0.92f, 0.84f, 0.76f, 0.68f).forEach { f -> drawCircle(Groove, r * f, style = Stroke(1.dp.toPx())) }
            drawCircle(labelColor, r * 0.36f)
            drawCircle(ink.copy(alpha = 0.35f), r * 0.04f, center = Offset(center.x, center.y - r * 0.28f))
            if (label == null) drawCircle(ink, r * 0.05f)
        }
        if (label != null) {
            Box(Modifier.size(size * 0.62f), contentAlignment = Alignment.Center, content = label)
        }
    }
}

/* ---------- Simgeler ---------- */

private enum class Ic { PLAY, PAUSE, PREV, NEXT, HEART, DOWN, BACK, SHARE, MOON, LIST, SEARCH, EQ, GEAR, CLOCK }

@Composable
private fun IconButton(icon: Ic, color: Color, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).clickable(onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, color, 22.dp)
    }
}

@Composable
private fun RoundButton(size: Dp, fill: Color, description: String, onClick: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    val border = LocalPalette.current.border
    Box(
        Modifier.size(size).clip(CircleShape).background(fill, CircleShape).border(2.dp, border, CircleShape)
            .clickable(onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
private fun Icon(icon: Ic, color: Color, size: Dp, filled: Boolean = false) {
    Canvas(Modifier.size(size)) { drawIcon(icon, color, filled) }
}

private fun DrawScope.drawIcon(icon: Ic, c: Color, filled: Boolean) {
    val s = size.minDimension / 24f
    fun p(block: Path.() -> Unit) = Path().apply(block)
    val stroke = Stroke(width = 2.2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (icon) {
        Ic.PLAY -> drawPath(p { moveTo(7 * s, 4.5f * s); lineTo(20 * s, 12 * s); lineTo(7 * s, 19.5f * s); close() }, c)
        Ic.PAUSE -> {
            drawRect(c, Offset(6 * s, 5 * s), Size(4 * s, 14 * s))
            drawRect(c, Offset(14 * s, 5 * s), Size(4 * s, 14 * s))
        }
        Ic.PREV -> {
            drawPath(p { moveTo(18 * s, 5 * s); lineTo(8 * s, 12 * s); lineTo(18 * s, 19 * s); close() }, c)
            drawRect(c, Offset(5 * s, 5 * s), Size(2.5f * s, 14 * s))
        }
        Ic.NEXT -> {
            drawPath(p { moveTo(6 * s, 5 * s); lineTo(16 * s, 12 * s); lineTo(6 * s, 19 * s); close() }, c)
            drawRect(c, Offset(16.5f * s, 5 * s), Size(2.5f * s, 14 * s))
        }
        Ic.HEART -> {
            val h = p {
                moveTo(12 * s, 20 * s)
                cubicTo(12 * s, 20 * s, 4.5f * s, 15.4f * s, 4.5f * s, 9.8f * s)
                cubicTo(4.5f * s, 5.5f * s, 9.8f * s, 4.3f * s, 12 * s, 7.6f * s)
                cubicTo(14.2f * s, 4.3f * s, 19.5f * s, 5.5f * s, 19.5f * s, 9.8f * s)
                cubicTo(19.5f * s, 15.4f * s, 12 * s, 20 * s, 12 * s, 20 * s)
                close()
            }
            if (filled) drawPath(h, c) else drawPath(h, c, style = stroke)
        }
        Ic.DOWN -> drawPath(p { moveTo(6 * s, 9 * s); lineTo(12 * s, 15 * s); lineTo(18 * s, 9 * s) }, c, style = stroke)
        Ic.BACK -> drawPath(p { moveTo(15 * s, 6 * s); lineTo(9 * s, 12 * s); lineTo(15 * s, 18 * s) }, c, style = stroke)
        Ic.SHARE -> drawPath(p {
            moveTo(12 * s, 15 * s); lineTo(12 * s, 3 * s)
            moveTo(7 * s, 8 * s); lineTo(12 * s, 3 * s); lineTo(17 * s, 8 * s)
            moveTo(5 * s, 14 * s); lineTo(5 * s, 21 * s); lineTo(19 * s, 21 * s); lineTo(19 * s, 14 * s)
        }, c, style = stroke)
        Ic.MOON -> drawPath(p {
            moveTo(20 * s, 14.5f * s)
            cubicTo(14 * s, 17 * s, 7 * s, 10 * s, 9.5f * s, 4 * s)
            cubicTo(3 * s, 6 * s, 2.5f * s, 15 * s, 8 * s, 19 * s)
            cubicTo(12 * s, 21.5f * s, 18 * s, 20 * s, 20 * s, 14.5f * s)
            close()
        }, c, style = stroke)
        Ic.LIST -> drawPath(p {
            moveTo(4 * s, 6 * s); lineTo(20 * s, 6 * s)
            moveTo(4 * s, 12 * s); lineTo(20 * s, 12 * s)
            moveTo(4 * s, 18 * s); lineTo(14 * s, 18 * s)
        }, c, style = stroke)
        Ic.SEARCH -> {
            drawCircle(c, 7 * s, Offset(11 * s, 11 * s), style = stroke)
            drawLine(c, Offset(16.5f * s, 16.5f * s), Offset(20 * s, 20 * s), strokeWidth = 2.2f * s, cap = StrokeCap.Round)
        }
        Ic.EQ -> listOf(6f to 10f, 10f to 16f, 14f to 7f, 18f to 13f).forEach { (x, h) ->
            drawRect(c, Offset((x - 1.2f) * s, (20 - h) * s), Size(2.4f * s, h * s))
        }
        Ic.GEAR -> {
            drawCircle(c, 3 * s, Offset(12 * s, 12 * s), style = stroke)
            for (i in 0 until 8) {
                val a = Math.toRadians(i * 45.0)
                val o1 = Offset((12 + 6.5 * kotlin.math.cos(a)).toFloat() * s, (12 + 6.5 * kotlin.math.sin(a)).toFloat() * s)
                val o2 = Offset((12 + 9.5 * kotlin.math.cos(a)).toFloat() * s, (12 + 9.5 * kotlin.math.sin(a)).toFloat() * s)
                drawLine(c, o1, o2, strokeWidth = 2.6f * s, cap = StrokeCap.Round)
            }
            drawCircle(c, 6.5f * s, Offset(12 * s, 12 * s), style = stroke)
        }
        Ic.CLOCK -> {
            drawCircle(c, 9 * s, Offset(12 * s, 12 * s), style = stroke)
            drawPath(p { moveTo(12 * s, 7 * s); lineTo(12 * s, 12 * s); lineTo(15.5f * s, 14 * s) }, c, style = stroke)
        }
    }
}
