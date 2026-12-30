package id.pribadi.catatuang.layar

import android.os.SystemClock
import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.selectAll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import id.pribadi.catatuang.Kendali
import id.pribadi.catatuang.inti.Aksi
import id.pribadi.catatuang.inti.Langkah
import id.pribadi.catatuang.inti.MAKS_KERJA
import id.pribadi.catatuang.inti.MAKS_NAMA
import id.pribadi.catatuang.inti.TampilKenalan
import id.pribadi.catatuang.inti.UMUR
import id.pribadi.catatuang.inti.UMUR_USULAN
import id.pribadi.catatuang.rupa.Adegan
import id.pribadi.catatuang.rupa.BayanganAlas
import id.pribadi.catatuang.rupa.Bergerak
import id.pribadi.catatuang.rupa.Gaya
import id.pribadi.catatuang.rupa.Gerak
import id.pribadi.catatuang.rupa.Ikon
import id.pribadi.catatuang.rupa.Isian
import id.pribadi.catatuang.rupa.Ketukan
import id.pribadi.catatuang.rupa.Lensa
import id.pribadi.catatuang.rupa.LetakAir
import id.pribadi.catatuang.rupa.LocalAdegan
import id.pribadi.catatuang.rupa.LocalWarna
import id.pribadi.catatuang.rupa.Masuk
import id.pribadi.catatuang.rupa.Pegas
import id.pribadi.catatuang.rupa.PilPutih
import id.pribadi.catatuang.rupa.Pilihan
import id.pribadi.catatuang.rupa.Stiker
import id.pribadi.catatuang.rupa.Tekan
import id.pribadi.catatuang.rupa.TombolBundar
import id.pribadi.catatuang.rupa.TombolKaca
import id.pribadi.catatuang.rupa.TombolUtama
import id.pribadi.catatuang.rupa.Tulisan
import id.pribadi.catatuang.rupa.Ukur
import id.pribadi.catatuang.rupa.UkuranBenda
import id.pribadi.catatuang.rupa.Warna
import id.pribadi.catatuang.rupa.air
import id.pribadi.catatuang.rupa.alas
import id.pribadi.catatuang.rupa.benda
import id.pribadi.catatuang.rupa.di
import id.pribadi.catatuang.rupa.huruf
import id.pribadi.catatuang.rupa.ingatTekan
import id.pribadi.catatuang.rupa.kaca
import id.pribadi.catatuang.rupa.ketuk
import id.pribadi.catatuang.rupa.pegasCompose
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import id.pribadi.catatuang.inti.Pilihan as IsiPilihan

// ---- letak, dari nilai.js

/** Jarak tiap baris (nama, umur, kerja) dari tepi atas air, menurut baris mana yang sedang ditanya. */
private val BARIS = arrayOf(floatArrayOf(24f, 108f, 156f), floatArrayOf(16f, 72f, 236f), floatArrayOf(16f, 64f, 120f))
private const val TINGGI_STIKER = 31f // dengan jarak ke pertanyaannya
private const val TINGGI_TANYA = 54f
private const val PUNCAK_OMBAK = 20f

private fun tinggiLembar(t: TampilKenalan) = when (t.langkah) {
    Langkah.NAMA -> 234f
    Langkah.UMUR -> 284f
    Langkah.KERJA -> if (t.tulisKerja != null) 192f else 370f
}

/** Letak jadi di Kenalan, satuan desain dari atas layar. [skala] = pengecilan pertanyaannya kalau ruang di atas air sempit. */
internal class SusunanKenalan(t: TampilKenalan, ukur: Ukur) {
    private val i = t.langkah.ordinal
    val atas = ukur.bawah(805f - tinggiLembar(t))
    val tinggiPil = if (t.langkah == Langkah.UMUR) 156f else 72f
    val pil = baris(i)
    val skala: Float
    val tanya: Float
    val tinggiTanya: Float

    init {
        val n = t.tanya.size
        // Papan ketik HP mengangkat lembarannya sampai dekat kepala layar. Pertanyaannya merapat ke air dulu, baru mengecil.
        val batas = ukur.atasAman + if (t.lewatiSemua || t.langkah == Langkah.NAMA) 52f else 0f
        skala = ((atas - PUNCAK_OMBAK - batas - TINGGI_STIKER) / (n * TINGGI_TANYA)).coerceIn(.45f, 1f)
        tinggiTanya = TINGGI_STIKER + n * TINGGI_TANYA * skala
        val jarak = if (t.langkah == Langkah.NAMA) 106f else if (n > 1) 40f else 64f
        tanya = max(atas - jarak - tinggiTanya, min(batas, atas - PUNCAK_OMBAK - tinggiTanya))
    }

    fun baris(ke: Int) = atas + BARIS[i][ke]
}

/** Ukuran terakhir dari [ukurKenalan]: yang terangkat papan ketik, dan aslinya. */
private var terangkat: Pair<Ukur, Ukur>? = null

/** Langkah tanpa isian tidak ikut terangkat: papan ketiknya sedang menutup, dan lembarannya jangan naik dulu baru turun. */
private fun Ukur.untuk(t: TampilKenalan): Ukur {
    if (t.langkah == Langkah.NAMA || t.tulisKerja != null) return this
    return terangkat?.takeIf { it.first == this }?.second ?: this
}

/**
 * Tinggi papan ketik HP dalam dp, 0 kalau tertutup. Yang dibaca tujuannya, bukan tingginya di tiap bingkai: seluruh layar cukup disusun
 * sekali, lalu air dan isinya naik dengan pegas yang sama. Harus dipanggil di luar Panggung, seperti ingatUkur.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun papanKetikDp(): Float {
    val rapat = LocalDensity.current
    return WindowInsets.imeAnimationTarget.getBottom(rapat) / rapat.density
}

/** Lembarannya ikut naik selagi papan ketik HP terbuka. */
@Composable
internal fun ukurKenalan(ukur: Ukur): Ukur {
    val papan = papanKetikDp()
    return remember(ukur, papan) { ukur.denganPapanKetik(papan).also { terangkat = it to ukur } }
}

internal fun airKenalan(t: TampilKenalan, ukur: Ukur): LetakAir = ukur.untuk(t).air(805f - tinggiLembar(t))

// ---- layar

private class LangkahLalu(var langkah: Langkah, var tulis: Boolean)

@Composable
internal fun BoxScope.LayarKenalan(t: TampilKenalan, ukur: Ukur, kendali: Kendali) {
    val u = ukur.untuk(t)
    val w = LocalWarna.current
    val adegan = LocalAdegan.current
    val papanFokus = LocalFocusManager.current
    val s = SusunanKenalan(t, u)
    val tulis = t.tulisKerja != null
    val cair = remember(adegan) { PilCair(adegan) }
    val lalu = remember { LangkahLalu(t.langkah, tulis) }
    val mulaiTulis = tulis && !lalu.tulis
    SideEffect {
        val pindah = lalu.langkah != t.langkah
        // Yang cuma naik turun karena papan ketik ikut pegas biasa, bersama baris-barisnya.
        if (pindah || lalu.tulis != tulis || cair.jalan) cair.ke(s.pil, s.pil + s.tinggiPil)
        if (pindah) adegan.gelombangLangkah(u)
        lalu.langkah = t.langkah; lalu.tulis = tulis
    }
    LaunchedEffect(t.langkah) { if (t.langkah != Langkah.NAMA) papanFokus.clearFocus() } // papan ketiknya ikut tertutup

    t.sebutKembali?.let { TombolBundar(Ikon.KEMBALI, it, Modifier.di(16f, u.atasAman)) { k -> kendali.tekan(k, Aksi.Kembali) } }
    if (t.lewatiSemua) PilPutih(
        "lewati-semua", Modifier.align(Alignment.TopEnd).padding(top = u.atasAman.dp, end = 16.dp), masuk = Masuk.ATAS,
        padaKetuk = { kendali.tekan(it, Aksi.LewatiSemua) },
    ) { Tulisan("Lewati semua", Gaya.PIL) { w.teks } }

    Tanya(t, s)

    val tekanPil = ingatTekan(1.025f) // baris yang sedang ditanya: kacanya yang membengkak, bukan tulisannya yang mengecil
    Spacer(
        Modifier.di(16f, s.pil, 380f, s.tinggiPil)
            .benda("pil", ukuran = UkuranBenda.BENTUK, skalaAwal = .6f, redamMuncul = Gerak.MUNCUL_REDAM_LEBAR, tekan = tekanPil).kaca(26f, lensa(t)),
    )
    if (t.langkah != Langkah.UMUR) Spacer(
        Modifier.di(38f, s.atas + if (t.langkah == Langkah.NAMA) 156f else 64f, 336f, 1f).benda(masuk = Masuk.KABUR).drawBehind { drawRect(w.garisKecil) },
    )

    BarisNama(t, s, kendali)
    BarisData("umur", "Umur", t.umur, t.umurKosong, t.sebutUmur, t.langkah == Langkah.UMUR, s.baris(1), if (t.langkah == Langkah.UMUR) 156f else 48f, tekanPil) { kendali.tekan(it, Aksi.KeLangkah(Langkah.UMUR)) }
    if (tulis) BarisTulisKerja(s, mulaiTulis, kendali)
    else BarisData("kerja", "Kerja", t.kerja, t.kerjaKosong, t.sebutKerja, t.langkah == Langkah.KERJA, s.baris(2), if (t.langkah == Langkah.KERJA) 72f else 48f, tekanPil) { kendali.tekan(it, Aksi.KeLangkah(Langkah.KERJA)) }

    t.catatan?.let {
        Box(Modifier.di(0f, s.atas + 217, 412f), Alignment.Center) { Tulisan(it, CATATAN, Modifier.benda(masuk = Masuk.KABUR)) { w.diatas } }
    }
    if (t.langkah == Langkah.UMUR) RodaUmur(t, s.atas + 72, kendali)
    if (t.langkah == Langkah.KERJA && !tulis) PilihanKerja(t.pilihanKerja, s.atas + 210, cair, kendali)

    TombolKaca(t.kiri.label, "kiri", Modifier.di(16f, u.bawah(823f), 112f, 60f), aktif = !t.kiri.mati, sebutan = t.sebutKiri) { kendali.tekan(it, Aksi.KiriKenalan) }
    TombolUtama(
        t.utama.label, Modifier.di(136f, u.bawah(823f)), if (t.utama.mati) null else if (t.utamaTerakhir) Ikon.CENTANG else Ikon.PANAH, aktif = !t.utama.mati,
    ) { kendali.tekan(it, Aksi.LanjutKenalan) }
}

private fun lensa(t: TampilKenalan) = when (t.langkah) {
    Langkah.NAMA -> Lensa(19f, 28f, .1f)
    Langkah.UMUR -> Lensa(15f, 26f, .1f)
    Langkah.KERJA -> if (t.tulisKerja != null) Lensa(13f, 17f, .07f) else Lensa(19f, 25f, .1f)
}

/** Dari tombol yang baru ditekan. Kalau tombolnya di atas air, gelombangnya muncul dari tengah lembaran. */
private fun Adegan.gelombangLangkah(ukur: Ukur) {
    val baru = SystemClock.uptimeMillis() - sumberPada < 700
    val diAir = sumberY >= air.atas.x
    air.gelombang(
        if (!baru) 266f else if (diAir) sumberX else 206f, if (!baru) ukur.bawah(853f) else if (diAir) sumberY else ukur.bawah(790f),
        10f, 860f, 48f, .36f,
    )
}

@Composable
private fun Tanya(t: TampilKenalan, s: SusunanKenalan) {
    val w = LocalWarna.current
    val adegan = LocalAdegan.current
    val pengukur = rememberTextMeasurer(8)
    val rapat = LocalDensity.current
    Column(
        Modifier.di(0f, s.tanya, 412f).semantics(mergeDescendants = true) { heading(); liveRegion = LiveRegionMode.Polite }, horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        key(t.langkah) {
            val kunci = "tanya-${t.langkah}"
            LaunchedEffect(Unit) {
                // Dari Halo, airnya masih menutupi tempat ini. Tulisan gelapnya menunggu sampai airnya turun lewat.
                withFrameNanos {} // sesudah tata letaknya jadi
                for (i in 0..2) adegan.cari("$kunci-$i")?.let { it.tahan(adegan.kapanSurut(it.cy + it.h / 2)) }
            }
            Stiker(t.judul, kunci = "$kunci-0", masuk = Masuk.BAWAH)
            t.tanya.forEachIndexed { i, teks ->
                // Nama yang panjang mengecil sampai muat di 360.
                val muat = remember(teks, rapat) { 360 * rapat.density / pengukur.measure(teks, huruf(44f, 700, -.05f), softWrap = false, maxLines = 1).size.width }
                val gaya = huruf(floor(44 * min(1f, muat) * s.skala), 700, -.05f, TINGGI_TANYA * s.skala)
                Tulisan(teks, gaya, Modifier.padding(top = if (i == 0) 6.dp else 0.dp).benda("$kunci-${i + 1}", Masuk.BAWAH)) { w.teks }
            }
        }
    }
}

// ---- tiga baris data

private val LABEL = huruf(16f, 600, 0f, 20f)
private val LABEL_AKTIF = huruf(13f, 500, 0f, 17f)
private val CATATAN = huruf(13f, 400, -.01f, 18f)

private fun gayaNilai(aktif: Boolean, kosong: Boolean): TextStyle =
    if (aktif) huruf(24f, if (kosong) 500 else 600, -.03f, 29f, angka = true) else huruf(16f, if (kosong) 400 else 500, 0f, 20f, angka = true)

@Composable
private fun LabelData(kunci: String, teks: String, aktif: Boolean, turun: Float = 0f, tekan: Tekan? = null) {
    val w = LocalWarna.current
    Tulisan(
        teks, if (aktif) LABEL_AKTIF else LABEL,
        Modifier.di(22f, if (aktif) 12.5f + turun else 14f).benda("label-$kunci", Masuk.KABUR, huruf = if (aktif) 13f else 16f, tekan = tekan),
    ) { w.diatas }
}

@Composable
private fun BarisData(
    kunci: String, label: String, nilai: String, kosong: Boolean, sebut: String, aktif: Boolean, atas: Float, tinggi: Float, tekanPil: Tekan,
    padaKetuk: (Ketukan) -> Unit,
) {
    val w = LocalWarna.current
    val tekan = ingatTekan(.97f)
    val lebar = aktif && kunci == "umur" // rodanya di kanan
    val turun = if (lebar) 40.5f else 0f
    Box(Modifier.di(16f, atas, if (lebar) 228f else 380f, tinggi).ketuk(if (aktif) tekanPil else tekan, sebut, padaKetuk = padaKetuk)) {
        LabelData(kunci, label, aktif, turun, tekan)
        Tulisan(
            nilai, gayaNilai(aktif, kosong),
            Modifier.then(if (aktif) Modifier.di(22f, 30.5f + turun) else Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 22.dp))
                .widthIn(max = if (lebar) 206.dp else if (aktif) 336.dp else 250.dp)
                .benda("nilai-$kunci", Masuk.KABUR, huruf = if (aktif) 24f else 16f, lentur = .3f, tekan = tekan),
        ) { if (aktif && kosong) w.diatasRedup else w.diatas }
    }
}

@Composable
private fun BarisNama(t: TampilKenalan, s: SusunanKenalan, kendali: Kendali) {
    val aktif = t.langkah == Langkah.NAMA
    val adegan = LocalAdegan.current
    val papan = LocalSoftwareKeyboardController.current
    val fokus = remember { FocusRequester() }
    fun ditanya() = kendali.keadaan.tempat.langkah == Langkah.NAMA
    // Ketikan yang baru sampai sesudah Lanjut sudah dikirim oleh beres(); kalau dikirim lagi, app-nya kembali ke pertanyaan nama.
    val isian = ingatIsian(nilai = { kendali.keadaan.akuTampak.nama }) { if (ditanya()) kendali.jalankan(Aksi.KetikNama(it)) }
    fun beres() {
        if (!ditanya()) return
        val teks = isian.text.toString() // koreksi otomatis papan ketik bisa datang tepat sebelum Enter
        if (teks != kendali.keadaan.akuTampak.nama) kendali.jalankan(Aksi.KetikNama(teks))
        kendali.jalankan(Aksi.LanjutKenalan)
    }
    LaunchedEffect(Unit) {
        // Dari sapaan di Beranda namanya turun melewati jumlah dan kartu. Di tengah jalan tidak digambar, baru kelihatan di dekat barisnya.
        withFrameNanos {}
        val b = adegan.cari("nama-aku")
        if (b != null && b.y.x < -90f) { b.pudar.x = 0f; b.pudar.ke(1f, Gerak.PUDAR, 1f, .22f); adegan.gerakkan(b) }
    }
    Box(
        Modifier.di(16f, s.baris(0), 380f, if (aktif) 72f else 48f)
            .pointerInput(fokus, papan) { detectTapGestures { fokus.requestFocus(); papan?.show() } },
    ) {
        LabelData("nama", "Nama", aktif)
        IsianAir(
            isian, t.petunjukNama, "Nama panggilan", aktif, MAKS_NAMA, "nama-aku",
            Modifier.focusRequester(fokus).onFocusChanged { if (it.isFocused && !ditanya()) kendali.jalankan(Aksi.KeLangkah(Langkah.NAMA)) }, { beres() },
        )
    }
}

@Composable
private fun BarisTulisKerja(s: SusunanKenalan, baruDitekan: Boolean, kendali: Kendali) {
    val papan = LocalSoftwareKeyboardController.current
    val fokus = remember { FocusRequester() }
    val isian = ingatIsian(nilai = { kendali.keadaan.akuTampak.kerja }) { kendali.jalankan(Aksi.KetikKerja(it)) }
    fun beres() {
        val teks = isian.text.toString()
        if (teks != kendali.keadaan.akuTampak.kerja) kendali.jalankan(Aksi.KetikKerja(teks))
        kendali.jalankan(Aksi.LanjutKenalan)
    }
    LaunchedEffect(Unit) {
        if (baruDitekan) { isian.edit { selectAll() }; fokus.requestFocus() }
    }
    Box(Modifier.di(16f, s.baris(2), 380f, 72f).pointerInput(fokus, papan) { detectTapGestures { fokus.requestFocus(); papan?.show() } }) {
        LabelData("kerja", "Kerja", true)
        IsianAir(isian, "tulis di sini", "Kerja apa", true, MAKS_KERJA, "nilai-kerja", Modifier.focusRequester(fokus), { beres() })
    }
}

/** Isian di atas air. Kotaknya selebar tulisannya, supaya waktu pindah baris hurufnya membesar dari tempat yang kelihatan. */
@Composable
private fun IsianAir(isian: TextFieldState, contoh: String, sebutan: String, aktif: Boolean, maks: Int, kunci: String, modifier: Modifier, padaBeres: () -> Unit) {
    val palet = LocalWarna.current.palet
    val warna = remember(palet, aktif) { Warna(palet.copy(teks = palet.diatas, redup = if (aktif) palet.diatasRedup else palet.diatas, aksen = palet.diatas)) }
    val rapat = LocalDensity.current
    val pengukur = rememberTextMeasurer(4)
    val teks = isian.text.toString()
    val tertulis = remember(teks, contoh, aktif, rapat) {
        pengukur.measure(teks.ifEmpty { contoh }, gayaNilai(aktif, teks.isEmpty()), softWrap = false, maxLines = 1).size.width / rapat.density
    }
    val lebar = min(tertulis + if (aktif) RUANG_KURSOR else 0f, if (aktif) 336f else 250f)
    CompositionLocalProvider(LocalWarna provides warna) {
        Isian(
            isian, contoh, sebutan,
            // Susunan modifier-nya sama di dua bentuk, jadi isiannya tetap yang sama dan papan ketiknya tidak menutup sendiri.
            Modifier.di(if (aktif) 22f else 358f - lebar, if (aktif) 30.5f else 14f, lebar).then(modifier).benda(kunci, Masuk.KABUR, huruf = if (aktif) 24f else 16f, lentur = .3f),
            maks = maks, gaya = gayaNilai(aktif, false), gayaContoh = gayaNilai(aktif, true), padaBeres = padaBeres,
        )
    }
}

private const val RUANG_KURSOR = 4f

// ---- pil kaca

/**
 * Pil kaca yang pindah baris seperti tetes cairan: tepi depannya berangkat dulu, tepi belakangnya menyusul, dan pinggangnya menyempit
 * selama memanjang. Selama jalan dia yang memegang letak dan ukuran benda "pil", bukan pegas bendanya sendiri.
 */
private class PilCair(private val adegan: Adegan) : Bergerak {
    private val a = Pegas(halus = .05f)
    private val z = Pegas(halus = .05f)
    private val lebar = Pegas(1f, .12f, 1f, .0006f)
    private val coba = Pegas()
    private var acuan = 1f
    var jalan = false
        private set

    /** Tepi atas dan bawahnya yang baru. Dipanggil sebelum tata letaknya berubah: bendanya masih di tempat yang sedang kelihatan. */
    fun ke(atas: Float, bawah: Float) {
        val b = adegan.cari("pil") ?: return
        if (!adegan.hidup || jalan && a.t == atas && z.t == bawah) return
        if (!jalan) {
            val h = b.tinggiKini
            a.taruh(b.tengahY - h / 2); z.taruh(b.tengahY + h / 2); lebar.taruh(1f)
        }
        val lamaAtas = if (jalan) a.t else b.cy - b.h / 2
        val lamaTinggi = if (jalan) z.t - a.t else b.h
        val turun = atas > lamaAtas
        acuan = max(bawah - atas, lamaTinggi)
        depan(if (turun) z else a, if (turun) bawah else atas)
        belakang(if (turun) a else z, if (turun) atas else bawah)
        jalan = true
        adegan.jam.bangun(this)
    }

    private fun depan(p: Pegas, t: Float) { p.ke(t, .36f, .56f) }
    private fun belakang(p: Pegas, t: Float) { p.ke(t, .52f, .58f, .045f) }

    override fun langkah(dt: Float): Boolean {
        val b = adegan.cari("pil")
        if (b == null || !jalan) { jalan = false; return false }
        a.langkah(dt); z.langkah(dt)
        val n = z.x - a.x
        val tiba = a.diam && z.diam
        val melar = if (tiba) 0f else if (n > acuan) n / acuan - 1 else min(0f, n / b.h - 1)
        lebar.ke(1 - (melar * .16f).coerceIn(-.02f, .09f))
        lebar.langkah(dt)
        jalan = !(tiba && lebar.diam)
        b.x.taruh(0f); b.y.taruh(if (jalan) (a.x + z.x) / 2 - b.cy else 0f)
        b.lebar.taruh(if (jalan) lebar.x else 1f); b.tinggi.taruh(if (jalan) n / b.h else 1f)
        b.pemilik?.run { terapkan(); penggambar?.gambarLagi() }
        adegan.tampilkan()
        return jalan
    }

    /** Berapa detik lagi tepi bawahnya selesai melewati ketinggian [y]. Pilnya mantul, jadi yang dihitung lewatnya yang terakhir. */
    fun kapanLepas(y: Float): Float {
        if (!jalan) return 0f
        coba.salin(z)
        var akhir = 0f
        for (i in 1..48) {
            if (coba.x > y + 2) akhir = i / 60f
            coba.langkah(1f / 60)
        }
        return akhir
    }
}

// ---- roda umur

private const val GIGI = 44f // tinggi satu angka
private const val GESEK = 4.2f
private const val TENAGA = 12f
private val ANGKA_RODA = huruf(21f, 500, -.02f, GIGI, angka = true)
private val ANGKA_KINI = huruf(26f, 700, -.02f, GIGI, angka = true)

/** Letak roda dalam angka: 25.5 = di tengah antara 25 dan 26. [padaTuju] cuma untuk angka yang dituju jari, bukan yang dilewati selagi berputar sendiri. */
@Stable
private class PutaranUmur(awal: Int, private val gigi: Float, private val padaTuju: (Int) -> Unit) : FlingBehavior {
    var letak by mutableFloatStateOf(awal.toFloat())
        private set
    var tujuan = awal
        private set
    val kini: Int get() = letak.roundToInt().coerceIn(UMUR)

    private fun tuju(u: Int) { if (u != tujuan) { tujuan = u; padaTuju(u) } }

    /** Digeser jari sejauh [px]; hasilnya yang terpakai. */
    fun geser(px: Float): Float {
        val dulu = letak
        letak = (dulu - px / gigi).coerceIn(UMUR.first.toFloat(), UMUR.last.toFloat())
        tuju(kini)
        return (dulu - letak) * gigi
    }

    /** Dilepas atau dilempar: angka berhentinya sudah pasti sejak awal, rodanya menyusul. */
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        val laju = -initialVelocity / gigi
        tuju((letak + laju / GESEK).roundToInt().coerceIn(UMUR))
        putar(tujuan, laju)
        return 0f
    }

    suspend fun putar(ke: Int, laju: Float = 0f) {
        tujuan = ke
        val jauh = abs(ke - letak)
        // Lajunya diteruskan, jadi lemparannya tidak tersentak waktu jarinya lepas.
        val cepat = if (laju == 0f || jauh < 1.5f) TENAGA else (abs(laju) / jauh).coerceIn(GESEK, TENAGA)
        animate(letak, ke.toFloat(), laju, pegasCompose((2 * PI).toFloat() / cepat, .8f, .004f)) { x, _ -> letak = x }
    }
}

@Composable
private fun RodaUmur(t: TampilKenalan, atas: Float, kendali: Kendali) {
    val w = LocalWarna.current
    val rapat = LocalDensity.current
    val pengukur = rememberTextMeasurer(32)
    val roda = remember(kendali, rapat) { PutaranUmur(t.umurRoda, GIGI * rapat.density) { kendali.jalankan(Aksi.PutarRoda(it)) } }
    val gulir = rememberScrollableState { roda.geser(it) }
    LaunchedEffect(roda, t.umurRoda) {
        // Berubah bukan karena diputar: angkanya diketuk, Kosongkan, atau pembaca layar.
        val harus = kendali.keadaan.akuTampak.umur ?: UMUR_USULAN
        if (roda.tujuan != harus) gulir.scroll { roda.putar(harus) }
    }
    Spacer(Modifier.di(252f, atas + 56, 122f, GIGI).benda(tunda = .06f, skalaAwal = .7f).alas(15f, BayanganAlas.PILIHAN) { w.utama })
    Spacer(
        Modifier.di(252f, atas, 122f, 156f)
            .clearAndSetSemantics {
                contentDescription = "Umur"
                stateDescription = t.umur
                progressBarRangeInfo = ProgressBarRangeInfo(t.umurRoda.toFloat(), UMUR.first.toFloat()..UMUR.last.toFloat(), UMUR.last - UMUR.first - 1)
                setProgress { kendali.jalankan(Aksi.PutarRoda(it.roundToInt())); true }
            }
            .scrollable(gulir, Orientation.Vertical, flingBehavior = roda)
            .ketuk(ingatTekan()) {
                val u = (roda.kini + ((it.y - atas - 78) / GIGI).roundToInt()).coerceIn(UMUR)
                kendali.tekan(it, Aksi.PutarRoda(u))
            }
            .benda(masuk = Masuk.KABUR, tunda = .06f)
            .tepiMemudar(23.4f, 23.4f)
            .drawBehind {
                val pudar = if (t.umurKosong) .42f else 1f
                val g = GIGI * density
                val y = (size.height - g) / 2
                // Warnanya ikut letaknya: angka yang sedang lewat di jendela putih selalu terbaca.
                clipRect(top = y, bottom = y + g, clipOp = ClipOp.Difference) { deretAngka(pengukur, roda.letak, w.diatas, pudar) }
                clipRect(top = y, bottom = y + g) { deretAngka(pengukur, roda.letak, w.utamaTeks, pudar) }
            },
    )
}

private fun DrawScope.deretAngka(pengukur: TextMeasurer, letak: Float, warna: Color, pudar: Float) {
    val awal = floor(letak).toInt() - 2
    for (u in awal..awal + 5) {
        if (u !in UMUR) continue
        val jauh = abs(u - letak)
        val kini = jauh < .5f
        val b = pengukur.measure(u.toString(), if (kini) ANGKA_KINI else ANGKA_RODA, softWrap = false, maxLines = 1)
        val z = if (kini) 1 - .385f * jauh else 1f // dari 26 jadi 21 tepat waktu keluar dari jendelanya
        val turun = (u - letak) * GIGI * density // di dalam withTransform tidak ada density
        withTransform({
            translate(size.width / 2, size.height / 2 + turun)
            scale(z, z, Offset.Zero)
        }) { drawText(b, warna, Offset(-b.size.width / 2f, -b.size.height / 2f), pudar) }
    }
}

// ---- pilihan kerja

@Composable
private fun PilihanKerja(pilihan: List<IsiPilihan>, atas: Float, cair: PilCair, kendali: Kendali) {
    val adegan = LocalAdegan.current
    LaunchedEffect(Unit) {
        withFrameNanos {} // sesudah tata letaknya jadi
        for (i in pilihan.indices) adegan.cari("kerja-$i")?.let { it.tahan(cair.kapanLepas(it.cy - it.h / 2)) }
    }
    DeretPenuh(Modifier.di(16f, atas, 380f)) {
        pilihan.forEachIndexed { i, p -> Pilihan(p.nama, p.terpilih, kunci = "kerja-$i", gaya = Gaya.TOMBOL_KACA) { kendali.tekan(it, p.aksi) } }
    }
}

/** Seperti flex-wrap dengan flex-grow 1: tiap barisnya penuh, dan sisa ruangnya dibagi rata ke semua tombol di baris itu. */
@Composable
private fun DeretPenuh(modifier: Modifier, isi: @Composable () -> Unit) = Layout(isi, modifier) { anak, batas ->
    val celah = 8.dp.roundToPx()
    val penuh = batas.maxWidth
    val lebar = IntArray(anak.size) { anak[it].maxIntrinsicWidth(Constraints.Infinity) }
    val x = IntArray(anak.size)
    val y = IntArray(anak.size)
    var tinggi = 0
    var awal = 0
    while (awal < anak.size) {
        var akhir = awal
        var isinya = lebar[awal]
        while (akhir < anak.size - 1 && isinya + celah + lebar[akhir + 1] <= penuh) { akhir++; isinya += celah + lebar[akhir] }
        val n = akhir - awal + 1
        val sisa = max(0, penuh - isinya)
        var kiri = 0
        for (i in awal..akhir) {
            val ke = i - awal
            lebar[i] += sisa * (ke + 1) / n - sisa * ke / n
            x[i] = kiri; y[i] = tinggi
            kiri += lebar[i] + celah
        }
        tinggi += (awal..akhir).maxOf { anak[it].maxIntrinsicHeight(lebar[it]) } + celah
        awal = akhir + 1
    }
    val jadi = anak.mapIndexed { i, a -> a.measure(Constraints.fixedWidth(min(lebar[i], penuh))) }
    layout(penuh, max(0, tinggi - celah)) { jadi.forEachIndexed { i, p -> p.place(x[i], y[i]) } }
}
