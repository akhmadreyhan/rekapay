package id.pribadi.catatuang.layar

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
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
import id.pribadi.catatuang.inti.Aksi
import id.pribadi.catatuang.inti.Keadaan
import id.pribadi.catatuang.inti.Layar
import id.pribadi.catatuang.inti.TampilMenunggu
import id.pribadi.catatuang.inti.TampilTanya
import id.pribadi.catatuang.inti.nilaiUang
import id.pribadi.catatuang.rupa.Adegan
import id.pribadi.catatuang.rupa.BayanganAlas
import id.pribadi.catatuang.rupa.GambarIkon
import id.pribadi.catatuang.rupa.Gaya
import id.pribadi.catatuang.rupa.Ikon
import id.pribadi.catatuang.rupa.Ketukan
import id.pribadi.catatuang.rupa.LEBAR_KANVAS
import id.pribadi.catatuang.rupa.LocalAdegan
import id.pribadi.catatuang.rupa.LocalWarna
import id.pribadi.catatuang.rupa.Masuk
import id.pribadi.catatuang.rupa.PilPutih
import id.pribadi.catatuang.rupa.Pilihan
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
import id.pribadi.catatuang.rupa.kenyal
import id.pribadi.catatuang.rupa.ketuk
import id.pribadi.catatuang.rupa.pudar
import id.pribadi.catatuang.rupa.pudarLapis
import kotlin.math.hypot
import kotlin.math.max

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

/** "Hapus" atau "Yakin hapus?" di pojok kanan atas. */
@Composable
internal fun BoxScope.TombolHapus(teks: String, yakin: Boolean, atas: Float, padaKetuk: (Ketukan) -> Unit) {
    val adegan = LocalAdegan.current
    PilPutih(teks, "hapus", Modifier.align(Alignment.TopEnd).padding(top = atas.dp, end = 16.dp), merah = yakin, padaKetuk = padaKetuk)
    SaatBerganti(yakin) { adegan.denyut("hapus", .86f, .36f, .38f) }
}

// ---- pilihan di atas air

/** Susunan kesembilan kelompok di layar Catat: kotak 3 x 3, pilihan Reyhan. "Transfer ke orang" jadi dua baris. */
internal val SUSUNAN_KELOMPOK = listOf(3, 3, 3)
/** Di halaman transaksi keempat yang utama sudah kelihatan, jadi yang disusun cuma sisanya. */
internal val SUSUNAN_KELOMPOK_LAIN = listOf(3, 2)

internal class Petak(val x: Float, val y: Float, val lebar: Float)

/** Letak pilihan ke-[i] kalau tiap baris berisi [susunan] tombol yang sama lebar. Selanya 8 dan tinggi tombolnya 46. */
internal fun petak(i: Int, susunan: List<Int>, lebar: Float): Petak {
    var kolom = i
    var baris = 0
    while (kolom >= susunan[baris]) kolom -= susunan[baris++]
    val w = (lebar - 8 * (susunan[baris] - 1)) / susunan[baris]
    return Petak(kolom * (w + 8), baris * 54f, w)
}

internal val PUTAR_PANAH = CubicBezierEasing(.3f, 1.5f, .5f, 1f)

// ---- pertanyaan sebelum atau sesudah disamakan

private val TANYA = huruf(14f, 600, -.015f, 20f)
private const val TANYA_TERGULIR = 131f // dua baris dan separuh baris ketiga, supaya kelihatan bisa digulir

// Dikira-kira dari jumlah hurufnya, karena tepi air harus tahu tingginya sebelum tulisannya diukur.
private fun barisKalimat(q: TampilTanya): Int = q.kalimat.length.let { if (it <= 48) 1 else if (it <= 103) 2 else if (it <= 152) 3 else 4 }
private fun tinggiKalimat(q: TampilTanya) = 8f + 20f * barisKalimat(q)
internal fun tinggiTanya(q: TampilTanya) = tinggiKalimat(q) + when (q.pilihan.size) { in 0..3 -> 46f; 4 -> 100f; else -> TANYA_TERGULIR }

/** F2.15 dan aturan 8, bentuknya dari .ragu di layar Periksa. Satu tombol per celah; sampai empat kelihatan semua, lebih dari itu digulir. */
@Composable
internal fun Pertanyaan(q: TampilTanya, atas: Float, padaTekan: (Ketukan, Aksi) -> Unit) {
    val w = LocalWarna.current
    Column(Modifier.di(16f, atas, 380f)) {
        Box(Modifier.height(tinggiKalimat(q).dp).padding(start = 6.dp, end = 6.dp, bottom = 6.dp), Alignment.BottomStart) {
            Tulisan(q.kalimat, TANYA, Modifier.benda(masuk = Masuk.KABUR).semantics { liveRegion = LiveRegionMode.Polite }, baris = barisKalimat(q)) { w.diatas }
        }
        if (q.pilihan.size <= 3) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            q.pilihan.forEach { p -> key(p.aksi) { Pilihan(p.nama, p.terpilih, Modifier.weight(1f), padding = 4f, sebutan = p.sebut) { padaTekan(it, p.aksi) } } }
        } else {
            val gulir = q.pilihan.size > 4
            val daftar = if (gulir) Modifier.height(TANYA_TERGULIR.dp).tepiMemudar(0f, 22f).verticalScroll(rememberScrollState()).padding(bottom = 24.dp) else Modifier
            Column(daftar, Arrangement.spacedBy(8.dp)) {
                q.pilihan.chunked(2).forEach { baris ->
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                        baris.forEach { p ->
                            // Tulisannya boleh dua baris, misalnya "28 Des 14.20 sampai 29 Des 10.00".
                            key(p.aksi) { Pilihan(p.nama, p.terpilih, Modifier.weight(1f), padding = 8f, gaya = Gaya.PILIHAN_RAPAT, baris = 2, sebutan = p.sebut, sisa = !gulir) { padaTekan(it, p.aksi) } }
                        }
                    }
                }
            }
        }
    }
}

// ---- gerak

private class NilaiLalu<T>(var isi: T)

/** Jalan sekali tiap [nilai] berganti, bukan waktu pertama tampil. */
@Composable
internal fun <T> SaatBerganti(nilai: T, lakukan: suspend (dulu: T) -> Unit) {
    val lalu = remember { NilaiLalu(nilai) }
    LaunchedEffect(nilai) {
        val dulu = lalu.isi
        lalu.isi = nilai
        if (dulu != nilai) lakukan(dulu)
    }
}

/** Tempat nominalnya berangkat, dan sekecil apa dia di sana. */
internal class AsalNominal(val x: Float, val y: Float, val kecil: Float)

/** Dari baris Rincian akun yang baru saja ditekan, atau null. */
internal fun asalDariRincian(k: Keadaan, adegan: Adegan): AsalNominal? =
    if (k.tempat.asal.lastOrNull()?.layar == Layar.AKUN && SystemClock.uptimeMillis() - adegan.sumberPada < 700) AsalNominal(320f, adegan.sumberY, .3f) else null

/** Layarnya baru dibuka dan nominalnya belum ada di layar lama: dia keluar dari [asal]. [redam] = redaman naik turunnya yang paling kecil. */
@Composable
internal fun NominalDatang(asal: AsalNominal?, redam: Float = 0f) {
    val adegan = LocalAdegan.current
    LaunchedEffect(Unit) {
        if (asal == null || !adegan.hidup || !adegan.sudahTampil) return@LaunchedEffect
        withFrameNanos {} // sesudah tata letaknya jadi
        val b = adegan.cari("nominal")
        if (b == null || b.pudar.x >= .1f) return@LaunchedEffect
        val tunda = max(0f, b.pudar.tunda)
        b.x.x = asal.x - b.cx; b.y.x = asal.y - b.cy
        val kenyal = kenyal(hypot(b.x.x, b.y.x))
        b.x.ke(0f, .5f, kenyal, tunda); b.y.ke(0f, .5f, max(kenyal, redam), tunda)
        b.tekan.x = asal.kecil; b.tekan.ke(1f, .5f, .82f, tunda)
        b.pudar.ke(1f, .16f, 1f, tunda)
        adegan.gerakkan(b)
    }
}
