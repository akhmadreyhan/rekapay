package id.pribadi.catatuang.layar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import id.pribadi.catatuang.inti.TampilMenunggu
import id.pribadi.catatuang.inti.nilaiUang
import id.pribadi.catatuang.rupa.BayanganAlas
import id.pribadi.catatuang.rupa.GambarIkon
import id.pribadi.catatuang.rupa.Ikon
import id.pribadi.catatuang.rupa.Ketukan
import id.pribadi.catatuang.rupa.LEBAR_KANVAS
import id.pribadi.catatuang.rupa.LocalAdegan
import id.pribadi.catatuang.rupa.LocalWarna
import id.pribadi.catatuang.rupa.Masuk
import id.pribadi.catatuang.rupa.Stiker
import id.pribadi.catatuang.rupa.Tulisan
import id.pribadi.catatuang.rupa.TulisanUang
import id.pribadi.catatuang.rupa.Ukur
import id.pribadi.catatuang.rupa.UkuranBenda
import id.pribadi.catatuang.rupa.alas
import id.pribadi.catatuang.rupa.benda
import id.pribadi.catatuang.rupa.di
import id.pribadi.catatuang.rupa.huruf
import id.pribadi.catatuang.rupa.ingatTekan
import id.pribadi.catatuang.rupa.ketuk
import id.pribadi.catatuang.rupa.pudar
import id.pribadi.catatuang.rupa.pudarLapis

/**
 * Isian yang isinya selalu ikut catatan. [nilai] dibaca langsung dari keadaan, bukan dari salinan yang sedang disusun: kalau tidak,
 * huruf yang diketik cepat bisa tertimpa nilai yang sudah lewat. [padaKetik] harus selesai mengubah keadaan sebelum kembali.
 * [angka]: [nilai] boleh bertitik ribuan; yang dibandingkan rupiahnya, jadi ekor koma yang sedang diketik tidak dihapus.
 */
@Composable
internal fun ingatIsian(angka: Boolean = false, nilai: () -> String, padaKetik: (String) -> Unit): TextFieldState {
    val baca by rememberUpdatedState(nilai)
    val kirim by rememberUpdatedState(padaKetik)
    fun polos(teks: String) = if (angka) nilaiUang(teks.replace(".", ""))?.toString().orEmpty() else teks
    val isian = remember { TextFieldState(polos(nilai())) }
    LaunchedEffect(isian, angka) {
        var terkirim = isian.text.toString()
        fun samakan() {
            val harus = polos(baca())
            if (polos(isian.text.toString()) != harus) isian.setTextAndPlaceCursorAtEnd(harus)
            terkirim = isian.text.toString()
        }
        snapshotFlow { isian.text.toString() to baca() }.collect {
            // Dibaca ulang di sini: yang datang dari aliran bisa sudah ketinggalan satu ketikan.
            val teks = isian.text.toString()
            if (teks != terkirim) kirim(teks)
            samakan()
        }
    }
    return isian
}

/** Tepi kiri tombol mata di pojok kanan atas, sejajar tombol kembali. */
internal const val X_MATA = 352f
/** Tepi kirinya di layar yang pojoknya dipakai Hapus atau Lewati: di sebelah tombol kembali, jauh dari "Yakin hapus?" yang melebar. */
internal const val X_MATA_KIRI = 68f

private const val MIRING_SENDIRI = -2f
private val MIRING_BERTUMPUK = listOf(-1.4f, .5f, -.9f, .6f)

/** Miringnya kertas ke-[i] dari [banyak]. */
internal fun miringKertas(i: Int, banyak: Int): Float = if (banyak == 1) MIRING_SENDIRI else MIRING_BERTUMPUK[i % 4]

private const val LEBAR_KERTAS = 300f
private val JUDUL_KERTAS = huruf(16f, 600, -.015f, 21f)
private val JUDUL_KERTAS_RAPAT = huruf(16f, 600, -.015f, 19f)
private val KET_KERTAS = huruf(14f, 400, 0f, 19f)
private val KET_KERTAS_RAPAT = huruf(14f, 400, 0f, 17f)

/**
 * Kertas hitam satu transaksi Menunggu, di Beranda dan di Samakan. Letak dan tingginya dari [modifier], lebarnya selalu 300.
 * [miring] -2 berarti kertasnya sendirian; selain itu bertumpuk, jadi tulisannya lebih rapat dan ada garis yang memisahkannya.
 */
@Composable
internal fun BoxScope.KertasMenunggu(t: TampilMenunggu, modifier: Modifier, miring: Float, padaKetuk: (Ketukan) -> Unit) {
    val w = LocalWarna.current
    val adegan = LocalAdegan.current
    val tekan = ingatTekan()
    val kunci = "nunggu-${t.id}"
    val rapat = miring != MIRING_SENDIRI
    val urut = MIRING_BERTUMPUK.indexOf(miring).coerceAtLeast(0)
    // Kertas yang melar dari stiker status berayun, dan baru diisi tulisan sesudah cukup lebar.
    val isi = remember(kunci) { Animatable(if (adegan.hidup && (adegan.cari(kunci)?.w ?: LEBAR_KERTAS) < 250f) 0f else 1f) }
    LaunchedEffect(isi) {
        if (isi.value < 1f) {
            adegan.ayun(kunci, if (urut % 2 == 0) -7f else 7f)
            isi.animateTo(1f, tween(160, delayMillis = 110))
        }
    }
    Box(modifier.width(LEBAR_KERTAS.dp).ketuk(tekan, t.sebut, padaKetuk = padaKetuk)) {
        // Tulisannya di dalam benda yang sama dengan kertasnya, supaya ikut miring dan berayun.
        Row(
            Modifier.fillMaxSize()
                .benda(
                    kunci, Masuk.GANTUNG, UkuranBenda.BENTUK, tunda = .08f + urut * .05f, miring = miring, hanyut = false, tekan = tekan,
                )
                .then(if (rapat) Modifier.drawBehind { garisKertas(w.latar) } else Modifier)
                .alas(18f, BayanganAlas.TIDAK_ADA) { w.stiker }
                .pudarLapis { isi.value }.padding(start = 18.dp, end = 12.dp),
            Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).offset(y = if (rapat) (-1).dp else 0.dp)) {
                TulisanUang(t.judul, if (rapat) JUDUL_KERTAS_RAPAT else JUDUL_KERTAS) { w.stikerTeks }
                Tulisan(t.ket, if (rapat) KET_KERTAS_RAPAT else KET_KERTAS) { w.stikerTeks.pudar(.78f) }
            }
            Box(Modifier.size(if (rapat) 32.dp else 36.dp).drawBehind { drawCircle(w.bola) }, Alignment.Center) { GambarIkon(Ikon.PANAH) { w.bolaTeks } }
        }
    }
}

/** Garis selebar 2,5 di luar kertasnya, warnanya sama dengan latar. */
private fun DrawScope.garisKertas(warna: Color) {
    val g = 2.5f * density
    drawRoundRect(warna, Offset(-g, -g), Size(size.width + 2 * g, size.height + 2 * g), CornerRadius(18 * density + g))
}

/**
 * Stiker kabar yang mengapung di tepi air, di Beranda dan di Rincian akun. [atas] = y di layar jadi (sudah lewat [Ukur]).
 * Tidak hilang sendiri: kabarnya dihapus Perilaku waktu pindah layar.
 */
@Composable
internal fun BoxScope.PesanAir(teks: String, atas: Float) {
    Box(Modifier.di(0f, atas, LEBAR_KANVAS).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, Alignment.TopCenter) {
        Stiker(teks, Modifier.widthIn(max = 380.dp), kunci = "pesan", miring = -2f, apung = true)
    }
}
