package com.selamidanisman.selamifm

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.foundation.text.BasicText
import kotlinx.coroutines.delay

private val Red = Color(0xFFC8202F)
private val RedDark = Color(0xFF7E111C)
private val Ink = Color(0xFF1B1512)
private val Cream = Color(0xFFF1E6D2)
private val Paper = Color(0xFFFBF5EA)
private val Gold = Color(0xFFE8B04A)
private val Muted = Color(0xFF5A4D45)
private val Groove = Color(0xFF3A302B)
private val Anton = FontFamily(Font(R.font.anton))
private val CurtainDark = Color(0xFF6E0C16)

private enum class Screen { SPLASH, HOME, PLAYER, ALL }

@Composable
private fun T(
    text: String,
    color: Color = Ink,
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

    LaunchedEffect(Unit) {
        if (screen == Screen.SPLASH) {
            delay(2700)
            screen = Screen.HOME
        }
    }
    BackHandler(enabled = screen == Screen.PLAYER || screen == Screen.ALL) { screen = Screen.HOME }

    val open: (Station) -> Unit = { actions.play(it); screen = Screen.PLAYER }

    when (screen) {
        Screen.SPLASH -> SplashScreen()
        Screen.HOME -> HomeScreen(state, actions, onOpen = open, onAll = { screen = Screen.ALL },
            onPlayer = { screen = Screen.PLAYER })
        Screen.PLAYER -> PlayerScreen(state, actions, onBack = { screen = Screen.HOME }, onAll = { screen = Screen.ALL })
        Screen.ALL -> AllScreen(state, onOpen = open, onBack = { screen = Screen.HOME })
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
    Column(
        Modifier.fillMaxSize().background(Red),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().background(Ink).statusBarsPadding().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            T("SELAMİ DANIŞMAN TAKDİM EDER", Cream, 11.sp, bold = true, spacing = 3.sp)
        }
        Spacer(Modifier.weight(1f))
        Box(contentAlignment = Alignment.Center) {
            Vinyl(300.dp, rotating = true)
            T("SELAMİ\nFM", Cream, 104.sp, anton = true, lineHeight = 96.sp, align = TextAlign.Center)
        }
        Spacer(Modifier.height(28.dp))
        Box(Modifier.rotate(-3f).background(Ink).padding(horizontal = 18.dp, vertical = 8.dp)) {
            T("DERT · SEVDA · DAMAR", Gold, 24.sp, anton = true, spacing = 1.sp)
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth().background(Ink).navigationBarsPadding().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
            T("BURSA NİLÜFER’DEN", Gold, 11.sp, bold = true, spacing = 2.sp)
        }
    }
}

/** A cinema curtain that parts to reveal the poster. */
@Composable
private fun Curtain() {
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
                        0f to CurtainDark, 0.45f to Red, 0.55f to Red, 1f to CurtainDark,
                        startX = x, endX = x + fold,
                    ),
                    topLeft = Offset(x, 0f),
                    size = androidx.compose.ui.geometry.Size(fold + 1f, size.height),
                )
            }
            // gold fringe along the bottom hem
            drawRect(Gold, Offset(left, size.height - 14.dp.toPx()), androidx.compose.ui.geometry.Size(half, 6.dp.toPx()))
        }
        // the valance across the top rolls up as the curtain opens
        val valance = 54.dp.toPx() * (1f - open.value)
        if (valance > 0f) {
            drawRect(CurtainDark, Offset.Zero, androidx.compose.ui.geometry.Size(size.width, valance))
            drawRect(Gold, Offset(0f, valance), androidx.compose.ui.geometry.Size(size.width, 4.dp.toPx()))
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
) {
    val damar = Stations.all.filter { it.group == Stations.DAMAR }
    val favs = Stations.all.filter { state.favorites.contains(it.id) }
    Column(Modifier.fillMaxSize().background(Cream)) {
        Row(
            Modifier.fillMaxWidth().background(Ink).statusBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            T("SELAMİ DANIŞMAN TAKDİM EDER", Cream, 11.sp, bold = true, spacing = 2.sp)
            T("NİLÜFER", Gold, 11.sp, bold = true, spacing = 2.sp)
        }
        LazyColumn(Modifier.weight(1f)) {
            item { Hero() }
            item { SectionTitle("BU GECE SAHNEDE", "TÜMÜ →", onAll) }
            items(damar.size) { i ->
                TicketRow(i + 1, damar[i], playing = state.currentId == damar[i].id) { onOpen(damar[i]) }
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
                        Modifier.fillMaxWidth().border(2.dp, Ink).clickable(onClick = onAll).padding(14.dp),
                        contentAlignment = Alignment.Center,
                    ) { T("TÜM RADYOLAR · TÜRKİYE GENELİ · BURSA", Ink, 15.sp, anton = true, spacing = 0.5.sp) }
                }
            }
            item { DataSaverRow(state.dataSaver) { actions.toggleDataSaver() } }
            item { Spacer(Modifier.height(12.dp)) }
        }
        val current = Stations.byId(state.currentId)
        if (current != null) MiniPlayer(current, state, actions, onPlayer)
        else Spacer(Modifier.fillMaxWidth().background(Ink).navigationBarsPadding())
    }
}

@Composable
private fun Hero() {
    Box(Modifier.fillMaxWidth().heightIn(min = 300.dp).background(Red).clipToBounds()) {
        Box(Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) { Box(Modifier.offset(x = 80.dp)) {
            Vinyl(250.dp, rotating = false) { T("45’LİK", Ink, 16.sp, anton = true) }
        } }
        Column(Modifier.padding(20.dp)) {
            Box(Modifier.background(Ink).padding(horizontal = 10.dp, vertical = 5.dp)) {
                T("● CANLI", Gold, 11.sp, bold = true, spacing = 2.sp)
            }
            Spacer(Modifier.height(10.dp))
            T("SELAMİ\nFM", Cream, 80.sp, anton = true, lineHeight = 74.sp)
            Spacer(Modifier.height(8.dp))
            T("DERT, SEVDA\nVE BOL DAMAR", Ink, 21.sp, anton = true, lineHeight = 23.sp)
        }
    }
}

@Composable
private fun SectionTitle(title: String, link: String?, onLink: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 18.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        T(title, Ink, 24.sp, anton = true, spacing = 0.5.sp, modifier = Modifier.weight(1f))
        if (link != null) {
            Box(Modifier.clickable(onClick = onLink).padding(8.dp)) { T(link, Color(0xFFA81A27), 12.sp, bold = true) }
        }
    }
}

@Composable
private fun TicketRow(no: Int, station: Station, playing: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(if (playing) Color(0xFFFFE9C2) else Paper)
            .border(2.dp, Ink)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.width(56.dp).fillMaxHeight().background(if (no % 2 == 1) Red else Ink),
            contentAlignment = Alignment.Center,
        ) { T(no.toString().padStart(2, '0'), Cream, 18.sp, anton = true) }
        DashedLine()
        Column(Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp)) {
            T(station.name, Ink, 19.sp, anton = true, spacing = 0.3.sp, maxLines = 1)
            T(if (playing) "Şimdi çalıyor" else station.meta, if (playing) Color(0xFFA81A27) else Muted, 12.sp, bold = playing, maxLines = 1)
        }
        Box(
            Modifier.padding(end = 8.dp).size(44.dp).border(2.dp, Ink, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(if (playing) Ic.EQ else Ic.PLAY, Ink, 16.dp) }
    }
}

@Composable
private fun DashedLine() {
    Canvas(Modifier.width(2.dp).fillMaxHeight()) {
        var y = 0f
        val dash = 5.dp.toPx()
        while (y < size.height) {
            drawLine(Ink, Offset(size.width / 2, y), Offset(size.width / 2, (y + dash).coerceAtMost(size.height)), strokeWidth = size.width)
            y += dash * 2
        }
    }
}

@Composable
private fun MiniPlayer(station: Station, state: RadioState, actions: RadioActions, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Ink).clickable(onClick = onOpen).navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).background(Color(0xFF2A221E), CircleShape), contentAlignment = Alignment.Center) {
            Box(Modifier.size(14.dp).background(Red, CircleShape))
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            T(station.name, Cream, 17.sp, anton = true, spacing = 0.3.sp, maxLines = 1)
            T(state.nowPlaying?.takeIf { state.isPlaying } ?: statusText(state), Gold, 12.sp, maxLines = 1)
        }
        Box(
            Modifier.size(48.dp).background(Red, CircleShape).clickable { actions.toggle() },
            contentAlignment = Alignment.Center,
        ) { Icon(if (state.isPlaying || state.buffering) Ic.PAUSE else Ic.PLAY, Cream, 18.dp) }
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
    Row(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(IntrinsicSize.Min).background(Paper).border(2.dp, Ink)
            .clickable(onClick = onToggle),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(64.dp).fillMaxHeight().background(if (on) Red else Ink), contentAlignment = Alignment.Center) {
            T(if (on) "AÇIK" else "KAPALI", Cream, 14.sp, anton = true, spacing = 0.5.sp)
        }
        DashedLine()
        Column(Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 10.dp)) {
            T("VERİ TASARRUFU", Ink, 16.sp, anton = true, spacing = 0.5.sp)
            T("Destekleyen radyolarda düşük kalite yayın, daha az mobil veri", Muted, 12.sp)
        }
    }
}

/* ---------- Çalan radyo ---------- */

@Composable
internal fun PlayerScreen(state: RadioState, actions: RadioActions, onBack: () -> Unit, onAll: () -> Unit) {
    val station = Stations.byId(state.currentId) ?: Stations.all.first()
    var sleepDialog by remember { mutableStateOf(false) }
    val fav = state.favorites.contains(station.id)

    Column(Modifier.fillMaxSize().background(Cream)) {
        Row(
            Modifier.fillMaxWidth().background(Ink).statusBarsPadding().padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(Ic.DOWN, Cream, onBack)
            T("ŞİMDİ GÖSTERİMDE", Cream, 18.sp, anton = true, spacing = 1.sp, align = TextAlign.Center, modifier = Modifier.weight(1f))
            IconButton(Ic.SHARE, Cream) { actions.share(station) }
        }
        Box(Modifier.fillMaxWidth().weight(1f).background(Red), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxWidth().height(10.dp).align(Alignment.TopCenter)) {
                val w = 14.dp.toPx()
                var x = 0f
                while (x < size.width) { drawRect(Ink, Offset(x, 0f), androidx.compose.ui.geometry.Size(w, size.height)); x += w * 2 }
            }
            Box(Modifier.offset(x = 6.dp, y = 6.dp)) { Box(Modifier.size(260.dp).background(RedDark, CircleShape)) }
            Vinyl(260.dp, rotating = state.isPlaying) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    T(station.name, Ink, 17.sp, anton = true, align = TextAlign.Center, maxLines = 2, lineHeight = 18.sp,
                        modifier = Modifier.width(84.dp))
                    T("SELAMİ FM", Ink, 8.sp, bold = true, spacing = 1.5.sp)
                }
            }
            Tonearm(down = state.isPlaying || state.buffering, modifier = Modifier.size(300.dp).offset(x = 40.dp))
            Box(Modifier.align(Alignment.BottomStart).padding(16.dp).background(Ink).padding(horizontal = 10.dp, vertical = 5.dp)) {
                T(
                    when {
                        state.reconnecting -> "● YENİDEN BAĞLANIYOR…"
                        state.hasError -> "● YAYIN ALINAMADI"
                        state.buffering -> "● BAĞLANIYOR…"
                        state.isPlaying -> "● CANLI YAYIN"
                        else -> "● DURAKLATILDI"
                    },
                    Gold, 11.sp, bold = true, spacing = 2.sp,
                )
            }
        }
        MarqueeStrip(
            if (state.nowPlaying != null && state.isPlaying) "ŞİMDİ ÇALIYOR: ${state.nowPlaying}"
            else "${station.name} · ${station.meta.uppercase()} · SELAMİ DANIŞMAN TAKDİM EDER",
        )
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                T(station.name, Ink, 42.sp, anton = true, lineHeight = 44.sp, maxLines = 2)
                T(station.meta + " · " + groupLabel(station.group), Muted, 14.sp)
            }
            Box(
                Modifier.size(48.dp).background(if (fav) Red else Color.Transparent, CircleShape).border(2.dp, Ink, CircleShape)
                    .clickable { actions.toggleFavorite(station) },
                contentAlignment = Alignment.Center,
            ) { Icon(Ic.HEART, if (fav) Cream else Ink, 22.dp, filled = fav) }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(Ic.MOON, Ink) { sleepDialog = true }
            RoundButton(56.dp, Color.Transparent, { actions.previous() }) { Icon(Ic.PREV, Ink, 22.dp) }
            Box(Modifier.size(88.dp)) {
                Box(Modifier.offset(4.dp, 4.dp).size(84.dp).background(Ink, CircleShape))
                RoundButton(84.dp, Red, { actions.toggle() }) {
                    Icon(if (state.isPlaying || state.buffering) Ic.PAUSE else Ic.PLAY, Cream, 30.dp)
                }
            }
            RoundButton(56.dp, Color.Transparent, { actions.next() }) { Icon(Ic.NEXT, Ink, 22.dp) }
            IconButton(Ic.LIST, Ink, onAll)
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
    else -> "Bursa"
}

@Composable
private fun SleepTicket(state: RadioState, actions: RadioActions, onPick: () -> Unit) {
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
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(IntrinsicSize.Min).background(Paper).border(2.dp, Ink)
            .clickable(onClick = onPick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.width(64.dp).fillMaxHeight().background(Ink).padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            T(if (active) minutes.toString() else "—", Gold, 22.sp, anton = true)
            T("DK", Gold, 11.sp, anton = true, spacing = 1.sp)
        }
        DashedLine()
        Column(Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 10.dp)) {
            T("SEANS SONU", Ink, 16.sp, anton = true, spacing = 0.5.sp)
            T(if (active) "Radyo $minutes dakika sonra susar" else "Uyku zamanlayıcısı kapalı · ayarla", Muted, 12.sp)
        }
        if (active) {
            Box(Modifier.clickable { actions.setSleep(0) }.padding(14.dp)) { T("İPTAL", Color(0xFFA81A27), 12.sp, bold = true) }
        }
    }
}

@Composable
private fun SleepDialog(onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().background(Cream).border(3.dp, Ink).padding(18.dp)) {
            T("SEANS NE ZAMAN BİTSİN?", Ink, 22.sp, anton = true)
            Spacer(Modifier.height(12.dp))
            listOf(15, 30, 45, 60, 90).forEach { m ->
                Box(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp).background(Paper).border(2.dp, Ink)
                        .clickable { onPick(m) }.padding(14.dp),
                ) { T("$m DAKİKA", Ink, 17.sp, anton = true) }
            }
            Box(
                Modifier.fillMaxWidth().padding(top = 8.dp).background(Ink).clickable { onPick(0) }.padding(14.dp),
                contentAlignment = Alignment.Center,
            ) { T("ZAMANLAYICIYI KAPAT", Cream, 15.sp, anton = true) }
        }
    }
}

/* ---------- Tüm radyolar ---------- */

@Composable
internal fun AllScreen(state: RadioState, onOpen: (Station) -> Unit, onBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val q = query.trim().lowercase()
    Column(Modifier.fillMaxSize().background(Cream)) {
        Row(
            Modifier.fillMaxWidth().background(Ink).statusBarsPadding().padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(Ic.BACK, Cream, onBack)
            T("TÜM RADYOLAR", Cream, 28.sp, anton = true, spacing = 0.5.sp)
        }
        LazyColumn(Modifier.weight(1f)) {
            item {
                Row(
                    Modifier.padding(16.dp).fillMaxWidth().height(50.dp).background(Paper).border(2.dp, Ink).padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Ic.SEARCH, Ink, 18.dp)
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) T("Radyo ya da tür ara", Muted, 15.sp)
                        BasicTextField(
                            value = query, onValueChange = { query = it }, singleLine = true,
                            textStyle = TextStyle(color = Ink, fontSize = 15.sp), cursorBrush = SolidColor(Red),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            var n = 0
            Stations.groups.forEachIndexed { gi, group ->
                val list = Stations.all.filter {
                    it.group == group && (q.isEmpty() || it.name.lowercase().contains(q) || it.meta.lowercase().contains(q))
                }
                if (list.isNotEmpty()) {
                    item {
                        Row(
                            Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp).fillMaxWidth()
                                .background(if (gi % 2 == 0) Red else Ink).padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            T(group, Cream, 22.sp, anton = true, spacing = 0.5.sp, modifier = Modifier.weight(1f))
                            T("${list.size} RADYO", Gold, 12.sp, bold = true)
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
                T("SELAMİ DANIŞMAN TAKDİM EDER", Color(0xFFA81A27), 15.sp, anton = true, spacing = 1.sp,
                    align = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp))
            }
            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }
}

/** A cinema-sign strip that scrolls the song name. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MarqueeStrip(text: String) {
    Row(
        Modifier.fillMaxWidth().background(Ink).padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.padding(horizontal = 12.dp).size(8.dp).background(Gold, CircleShape))
        Box(Modifier.weight(1f).clipToBounds()) {
            T(
                "$text   ★   $text   ★   ", Gold, 16.sp, anton = true, spacing = 0.8.sp, maxLines = 1,
                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 600, velocity = 40.dp),
            )
        }
        Box(Modifier.padding(horizontal = 12.dp).size(8.dp).background(Gold, CircleShape))
    }
}

/** The record player's arm: on the record while it plays, lifted off when it stops. */
@Composable
private fun Tonearm(down: Boolean, modifier: Modifier = Modifier) {
    val angle by animateFloatAsState(if (down) 0f else -18f, tween(900, easing = FastOutSlowInEasing), label = "arm")
    Canvas(modifier) {
        val u = size.minDimension / 300f
        val pivot = Offset(270 * u, 26 * u)
        rotate(angle, pivot) {
            val elbow = Offset(255 * u, 150 * u)
            val head = Offset(196 * u, 188 * u)
            drawLine(Ink, pivot, elbow, strokeWidth = 9 * u, cap = StrokeCap.Round)
            drawLine(Ink, elbow, head, strokeWidth = 9 * u, cap = StrokeCap.Round)
            drawLine(Paper, pivot, elbow, strokeWidth = 5 * u, cap = StrokeCap.Round)
            drawLine(Paper, elbow, head, strokeWidth = 5 * u, cap = StrokeCap.Round)
            // headshell
            rotate(-35f, head) {
                drawRect(Ink, Offset(head.x - 12 * u, head.y - 7 * u), androidx.compose.ui.geometry.Size(28 * u, 18 * u))
                drawRect(Gold, Offset(head.x - 9 * u, head.y - 4 * u), androidx.compose.ui.geometry.Size(22 * u, 12 * u))
            }
            // counterweight behind the pivot
            drawRect(Ink, Offset(pivot.x - 9 * u, pivot.y - 34 * u), androidx.compose.ui.geometry.Size(18 * u, 22 * u))
        }
        drawCircle(Ink, 20 * u, pivot)
        drawCircle(Gold, 13 * u, pivot)
        drawCircle(Ink, 5 * u, pivot)
    }
}

/* ---------- Plak ---------- */

@Composable
private fun Vinyl(size: Dp, rotating: Boolean, label: (@Composable BoxScope.() -> Unit)? = null) {
    val angle = if (rotating) {
        val t = rememberInfiniteTransition(label = "vinyl")
        t.animateFloat(0f, 360f, infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart), label = "spin").value
    } else 0f
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size).rotate(angle)) {
            val r = this.size.minDimension / 2
            drawCircle(Ink, r)
            listOf(0.92f, 0.84f, 0.76f, 0.68f).forEach { f -> drawCircle(Groove, r * f, style = Stroke(1.dp.toPx())) }
            drawCircle(Gold, r * 0.36f)
            // a small mark on the label shows the record turning
            drawCircle(Ink.copy(alpha = 0.35f), r * 0.04f, center = Offset(center.x, center.y - r * 0.28f))
            if (label == null) drawCircle(Ink, r * 0.05f)
        }
        if (label != null) {
            Box(Modifier.size(size * 0.62f), contentAlignment = Alignment.Center, content = label)
        }
    }
}

/* ---------- Simgeler ---------- */

private enum class Ic { PLAY, PAUSE, PREV, NEXT, HEART, DOWN, BACK, SHARE, MOON, LIST, SEARCH, EQ }

@Composable
private fun IconButton(icon: Ic, color: Color, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, color, 22.dp)
    }
}

@Composable
private fun RoundButton(size: Dp, fill: Color, onClick: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    Box(
        Modifier.size(size).clip(CircleShape).background(fill, CircleShape).border(2.dp, Ink, CircleShape)
            .clickable(onClick = onClick),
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
    val stroke = Stroke(width = 2.2f * s, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
    when (icon) {
        Ic.PLAY -> drawPath(p { moveTo(7 * s, 4.5f * s); lineTo(20 * s, 12 * s); lineTo(7 * s, 19.5f * s); close() }, c)
        Ic.PAUSE -> {
            drawRect(c, Offset(6 * s, 5 * s), androidx.compose.ui.geometry.Size(4 * s, 14 * s))
            drawRect(c, Offset(14 * s, 5 * s), androidx.compose.ui.geometry.Size(4 * s, 14 * s))
        }
        Ic.PREV -> {
            drawPath(p { moveTo(18 * s, 5 * s); lineTo(8 * s, 12 * s); lineTo(18 * s, 19 * s); close() }, c)
            drawRect(c, Offset(5 * s, 5 * s), androidx.compose.ui.geometry.Size(2.5f * s, 14 * s))
        }
        Ic.NEXT -> {
            drawPath(p { moveTo(6 * s, 5 * s); lineTo(16 * s, 12 * s); lineTo(6 * s, 19 * s); close() }, c)
            drawRect(c, Offset(16.5f * s, 5 * s), androidx.compose.ui.geometry.Size(2.5f * s, 14 * s))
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
            drawRect(c, Offset((x - 1.2f) * s, (20 - h) * s), androidx.compose.ui.geometry.Size(2.4f * s, h * s))
        }
    }
}
