package com.selamidanisman.selamifm

import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata

data class Station(
    val id: String,
    val name: String,
    val meta: String,
    val group: String,
    val urls: List<String>,
) {
    fun toMediaItem(urlIndex: Int = 0): MediaItem {
        val extras = Bundle().apply { putInt(EXTRA_URL_INDEX, urlIndex) }
        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(urls[urlIndex.coerceIn(0, urls.lastIndex)])
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(name)
                    .setArtist("Selami FM · $meta")
                    .setStation(name)
                    .setIsPlayable(true)
                    .setArtworkUri(Artwork.uri(id))
                    .setExtras(extras)
                    .build()
            )
            .build()
    }

    companion object {
        const val EXTRA_URL_INDEX = "urlIndex"
    }
}

object Stations {
    const val DAMAR = "DAMAR & ARABESK"
    const val TURKIYE = "TÜRKİYE GENELİ"
    const val BURSA = "BURSA YEREL"
    const val DINI = "İLAHİ & DİNİ"

    val groups = listOf(DAMAR, TURKIYE, DINI, BURSA)

    val all: List<Station> = listOf(
        Station("kralfm", "KRAL FM", "Arabesk · Fantezi", DAMAR, listOf(
            "https://dygedge2.radyotvonline.net/kralfm/playlist.m3u8")),
        Station("babaradyo", "BABA RADYO", "Arabesk", DAMAR, listOf(
            "http://officialbabaradyo.radyotvonline.net/babaofficial",
            "https://babaradyo.turkhosted.com/best/babaradyo.stream/playlist.m3u8")),
        Station("damarturk", "DAMAR TÜRK FM", "Yeni nesil arabesk", DAMAR, listOf(
            "https://live.radyositesihazir.com:10997/;",
            "https://live.radyositesihazir.com:10997/stream")),
        Station("arabeskfm", "ARABESK FM", "24 saat arabesk", DAMAR, listOf(
            "https://yayin.radyodurak.com/8016/stream",
            "http://yayin.arabeskfm.biz:8042/")),
        Station("arabeskinmerkezi", "ARABESKİN MERKEZİ", "Damardan", DAMAR, listOf(
            "https://canli.arabeskinmerkezi.com/9180/stream",
            "http://canli.arabeskinmerkezi.com:9180/stream")),
        Station("efkar", "EFKAR", "Arabesk · Fantezi", DAMAR, listOf(
            "https://playerservices.streamtheworld.com/api/livestream-redirect/EFKAR.mp3")),
        Station("radyo7arabesk", "RADYO 7 ARABESK", "Arabesk", DAMAR, listOf(
            "https://moondigitaledge2.radyotvonline.net/radyo7arabesk/playlist.m3u8")),
        Station("ferdimuslumorhan", "FERDİ MÜSLÜM ORHAN", "Radyo 7 · Arabesk", DAMAR, listOf(
            "https://moondigitaledge2.radyotvonline.net/radyo7fmo/playlist.m3u8")),
        Station("arabeskland", "ARABESKLAND", "Arabesk", DAMAR, listOf(
            "https://moondigitaledge.radyotvonline.net/arabeskland/playlist.m3u8")),
        Station("arabeskvadisi", "ARABESK VADİSİ", "Arabesk", DAMAR, listOf(
            "https://arabeskv.80.yayin.com.tr/stream")),
        Station("ulusalarabesk", "ULUSAL ARABESK", "Arabesk", DAMAR, listOf(
            "https://radio.guventechnology.com/9334/stream")),
        Station("hemdem", "HEMDEM RADYO", "Arabesk · Fantezi", DAMAR, listOf(
            "http://yayin.hemdemradyo.com/")),
        Station("meyhane", "RADYO MEYHANE", "Arabesk · Türk sanat · Nostalji", DAMAR, listOf(
            "https://stream.radiojar.com/14wbvawntg0uv")),
        Station("kralturk", "KRAL TÜRK FM", "Türkçe", DAMAR, listOf(
            "https://live.radyositesihazir.com/8032/stream")),
        Station("gurbetci", "GURBETÇİ FM", "Arabesk · Denizli", DAMAR, listOf(
            "https://live.radyositesihazir.com/8062/stream")),
        Station("istanbulunsesi", "İSTANBUL’UN SESİ", "91.8 · Arabesk", DAMAR, listOf(
            "https://yayin.radyomadyo.com:9180/stream")),
        Station("gozdefm", "GÖZDE FM", "Arabesk · Fantezi · Kayseri", DAMAR, listOf(
            "https://sslyayin.radyoyayini.com:7067/stream")),
        Station("silhouttearabesk", "S1LHOUTTE ARABESK", "Arabesk · İstanbul", DAMAR, listOf(
            "https://yayin.radyoarabesk.com.tr:8000/stream")),
        Station("arabeskturkiye", "ARABESK TÜRKİYE", "Arabesk", DAMAR, listOf(
            "http://arabeskturkiye.xyz:9312/stream")),

        Station("powerturk", "POWER TÜRK", "Türkçe pop", TURKIYE, listOf(
            "https://live.powerapp.com.tr/powerturk/abr/powerturk/128/playlist.m3u8")),
        Station("superfm", "SÜPER FM", "Türkçe pop", TURKIYE, listOf(
            "https://playerservices.streamtheworld.com/api/livestream-redirect/SUPER_FM_SC",
            "http://29341.live.streamtheworld.com:3690/SUPER_FMAAC_SC")),
        Station("slowturk", "SLOW TÜRK", "Slow · duygusal", TURKIYE, listOf(
            "https://stream.radyotvonline.net/hls/play/slowturk.m3u8")),
        Station("joyturk", "JOY TÜRK", "Türkçe slow", TURKIYE, listOf(
            "https://playerservices.streamtheworld.com/api/livestream-redirect/JOY_TURK_SC",
            "https://playerservices.streamtheworld.com/api/livestream-redirect/JOY_TURK_ITUNES.mp3")),
        Station("bestfm", "BEST FM", "Türkçe pop", TURKIYE, listOf(
            "https://ssldyg.radyotvonline.com/best/bestfm.stream/playlist.m3u8")),
        Station("kralpop", "KRAL POP", "Türkçe pop", TURKIYE, listOf(
            "https://dygedge.radyotvonline.net/kralpop/playlist.m3u8",
            "https://ssldyg.radyotvonline.com/smil/smil:kralpop.smil/playlist.m3u8")),
        Station("fenomen", "RADYO FENOMEN", "Hit", TURKIYE, listOf(
            "https://live.radyofenomen.com/fenomen/128/icecast.audio")),
        Station("trtturku", "TRT TÜRKÜ", "Türkü · halk müziği", TURKIYE, listOf(
            "https://rd-trtturku.medya.trt.com.tr/master_128.m3u8")),

        Station("bursafm", "BURSA FM", "Bursa", BURSA, listOf(
            "https://radyo.yayin.com.tr:1055/")),
        Station("uludagfm", "ULUDAĞ FM", "91.7 FM · Türk Sanat", BURSA, listOf(
            "https://radyo.yayin.com.tr:4260/stream")),
        Station("radyoturk", "RADYO TÜRK", "94.4 FM · Halk · Sanat", BURSA, listOf(
            "https://radyo.yayindakiler.com:4028/;")),
        Station("radyo16", "RADYO 16", "96.3 FM · Karışık", BURSA, listOf(
            "https://radyo.yayin.com.tr:6038/")),

        Station("vav", "VAV RADYO", "Sohbet · İlahi", DINI, listOf(
            "https://trkvz-radyolar.ercdn.net/radyovav/playlist.m3u8")),
        Station("diyanetradyo", "DİYANET RADYO", "Sohbet · Dini yayın", DINI, listOf(
            "https://eustr73.mediatriple.net/videoonlylive/mtikoimxnztxlive/broadcast_5e3c1171d7d2a.smil/playlist.m3u8")),
        Station("diyanetkuran", "DİYANET KUR’AN", "Kur’an-ı Kerim", DINI, listOf(
            "https://eustr73.mediatriple.net/videoonlylive/mtikoimxnztxlive/broadcast_5e3c14192aa92.smil/playlist.m3u8")),
        Station("radyokuran", "RADYO KUR’AN", "Kur’an-ı Kerim", DINI, listOf(
            "https://anadolu.liderhost.com.tr:8555/stream")),
        Station("radyomeal", "KUR’AN MEALİ", "Türkçe meal", DINI, listOf(
            "https://anadolu.liderhost.com.tr:10995/;")),
        Station("radyoilahi", "RADYO İLAHİ", "İlahi", DINI, listOf(
            "https://anadolu.liderhost.com.tr:10994/;")),
        Station("radyonida", "RADYO NİDA", "İlahi", DINI, listOf(
            "https://anadolu.liderhost.com.tr/8106/stream")),
        Station("akra", "AKRA FM", "Sohbet · İlahi", DINI, listOf(
            "https://cdn.akra.media/akracanli2/_definst_/livestream_aac/playlist.m3u8",
            "https://d3r5bwwuab2v60.cloudfront.net/akracanli2/_definst_/livestream_aac/playlist.m3u8")),
        Station("lalegul", "LALEGÜL FM", "Sohbet · İlahi", DINI, listOf(
            "https://icecast.netmedya.net/lalegulfm")),
        Station("semerkand", "SEMERKAND RADYO", "Sohbet · İlahi", DINI, listOf(
            "https://mtisvwurbfcyslive.mediatriple.net/mtisvwurbfcyslive/broadcast_58e23cb112296.smil/Playlist.m3u8")),
        Station("mekke", "MEKKE FM", "İlahi · Dini müzik", DINI, listOf(
            "https://radyodinle.cansuyufm.com/17175/stream")),
    )

    /** Each station's own colour (dark enough for cream words on it). */
    private val colors = mapOf(
        "kralfm" to 0xFFC8202F, "babaradyo" to 0xFF8A5A12, "damarturk" to 0xFF8E1F35,
        "arabeskfm" to 0xFF7A4A1E, "arabeskinmerkezi" to 0xFF5C1424, "efkar" to 0xFF3A3270,
        "radyo7arabesk" to 0xFF9A3412, "ferdimuslumorhan" to 0xFF6B2A4A, "arabeskland" to 0xFF245058,
        "arabeskvadisi" to 0xFF2E5E2A, "ulusalarabesk" to 0xFFA0283A, "hemdem" to 0xFF5A3B2A,
        "meyhane" to 0xFF1F5C4C, "kralturk" to 0xFFB0242F, "gurbetci" to 0xFF2F4D6B,
        "istanbulunsesi" to 0xFF4E2A6B, "gozdefm" to 0xFF7A2E1E, "silhouttearabesk" to 0xFF2B2B4E,
        "arabeskturkiye" to 0xFF8E2A1A,
        "powerturk" to 0xFF3A3270, "superfm" to 0xFF245058, "slowturk" to 0xFF5A3B2A,
        "joyturk" to 0xFF6B2A4A, "bestfm" to 0xFF2E5E2A, "kralpop" to 0xFFA0283A,
        "fenomen" to 0xFF2F4D6B, "trtturku" to 0xFF7A4A1E,
        "vav" to 0xFF1F5C4C, "diyanetradyo" to 0xFF245058, "diyanetkuran" to 0xFF2E5E2A,
        "radyokuran" to 0xFF1E4A3A, "radyomeal" to 0xFF2F4D6B, "radyoilahi" to 0xFF3A3270,
        "radyonida" to 0xFF2B4E5E, "akra" to 0xFF5A3B2A, "lalegul" to 0xFF8E1F35,
        "semerkand" to 0xFF3E5A2A, "mekke" to 0xFF6B4A1E,
        "bursafm" to 0xFF4E2A6B, "uludagfm" to 0xFF1F5C4C, "radyoturk" to 0xFF8A5A12, "radyo16" to 0xFF2B2B4E,
    )

    fun colorOf(id: String?): Long = colors[id] ?: 0xFFC8202F

    fun byId(id: String?): Station? = all.firstOrNull { it.id == id }
    fun indexOf(id: String): Int = all.indexOfFirst { it.id == id }
}
