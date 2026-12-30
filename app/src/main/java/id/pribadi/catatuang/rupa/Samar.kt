package id.pribadi.catatuang.rupa

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import id.pribadi.catatuang.inti.SAMAR
import id.pribadi.catatuang.inti.bentukSamar
import id.pribadi.catatuang.inti.sebutSamar
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// Nominal yang disembunyikan tombol mata. Yang diburamkan bukan angkanya, melainkan "000.000" yang sama untuk semua nominal.

internal const val LAMA_SAMAR = 180
// Simpangan baku buramnya: sekian satuan ditambah sekian kali ukuran huruf. Huruf kecil perlu lebih buram, supaya tidak terbaca "000.000".
private const val KABUR_TETAP = 1.8f
private const val KABUR_HURUF = .16f
private const val KABUR_GAMBAR = 3.5f // di gambar yang dikecilkan: cukup halus untuk dibesarkan lagi tanpa kotak-kotak
private const val PEKAT = 1.25f // yang diburamkan jadi lebih pucat daripada tulisannya

/**
 * "000.000" yang sudah buram, siap digambar dengan warna apa pun. Diburamkan sekali dalam ukuran kecil, lalu cuma dibesarkan waktu digambar,
 * jadi tidak menambah kerja GPU tiap bingkai. [lebar] dan [tinggi] = kotak tulisannya, tanpa buramnya yang meluber sejauh [tepi].
 */
internal class Bercak(internal val gambar: ImageBitmap, internal val skala: Float, internal val tepi: Float, val lebar: Float, val tinggi: Float)

/** Dibuat sekali per gaya tulisan. */
internal fun Adegan.bercak(ukur: TextMeasurer, gaya: TextStyle): Bercak {
    val t = ukur.measure(bentukSamar(SAMAR), gaya, softWrap = false, maxLines = 1)
    val rapat = t.layoutInput.density
    return bercakJadi.getOrPut(listOf(gaya, rapat.density, rapat.fontScale)) { buramkan(t) }
}

private fun buramkan(t: TextLayoutResult): Bercak {
    val rapat = t.layoutInput.density
    val kabur = with(rapat) { KABUR_TETAP * density + KABUR_HURUF * t.layoutInput.style.fontSize.toPx() }
    val skala = min(1f, KABUR_GAMBAR / kabur)
    val tepi = ceil(3 * kabur)
    val w = ceil((t.size.width + 2 * tepi) * skala).toInt(); val h = ceil((t.size.height + 2 * tepi) * skala).toInt()
    val tajam = ImageBitmap(w, h)
    CanvasDrawScope().draw(rapat, LayoutDirection.Ltr, Canvas(tajam), Size(w.toFloat(), h.toFloat())) {
        withTransform({ scale(skala, skala, Offset.Zero); translate(tepi, tepi) }) { drawText(t, color = Color.Black) }
    }
    val isi = IntArray(w * h)
    tajam.readPixels(isi)
    var a = FloatArray(w * h) { (isi[it] ushr 24).toFloat() }
    val jauh = ceil(3 * kabur * skala).toInt()
    val bobot = FloatArray(2 * jauh + 1) { val d = (it - jauh) / (kabur * skala); exp(-d * d / 2) }.let { b -> val n = b.sum(); FloatArray(b.size) { b[it] / n } }
    fun sapu(geser: Int, panjang: Int, letak: (Int) -> Int) {
        val b = FloatArray(a.size)
        for (i in a.indices) {
            val p = letak(i)
            var n = 0f
            for (d in max(-jauh, -p)..min(jauh, panjang - 1 - p)) n += a[i + d * geser] * bobot[d + jauh]
            b[i] = n
        }
        a = b
    }
    sapu(1, w) { it % w }
    sapu(w, h) { it / w }
    val jadi = IntArray(w * h) { ((a[it] * PEKAT).roundToInt().coerceIn(0, 255) shl 24) or 0xFFFFFF }
    return Bercak(Bitmap.createBitmap(jadi, w, h, Bitmap.Config.ARGB_8888).asImageBitmap(), skala, tepi, t.size.width.toFloat(), t.size.height.toFloat())
}

/** [kiri], [atas] = sudut kotak tulisannya, px. */
internal fun DrawScope.gambarBercak(b: Bercak, kiri: Float, atas: Float, warna: Color, pudar: Float = 1f) {
    if (pudar <= .004f) return
    withTransform({ translate(kiri - b.tepi, atas - b.tepi); scale(1 / b.skala, 1 / b.skala, Offset.Zero) }) {
        drawImage(b.gambar, alpha = min(1f, pudar), colorFilter = ColorFilter.tint(warna))
    }
}

/**
 * [Tulisan] yang boleh memuat satu nominal yang disembunyikan ([SAMAR]), misalnya "Menunggu, 10.000". Bagian itu jadi buram dan sisanya tetap
 * terbaca. Waktu ditampilkan lagi, angkanya langsung ada dan buramnya memudar di belakangnya.
 */
@Composable
fun TulisanUang(teks: String, gaya: TextStyle, modifier: Modifier = Modifier, baris: Int = 1, warna: () -> Color) {
    val dari = teks.indexOf(SAMAR)
    val ada = dari >= 0
    val tutup = animateFloatAsState(if (ada) 1f else 0f, tween(LAMA_SAMAR), label = "samar")
    val letak = remember { LetakSamar() }
    if (ada) {
        val adegan = LocalAdegan.current
        val ukur = rememberTextMeasurer(1)
        letak.bercak = remember(adegan, ukur, gaya) { adegan.bercak(ukur, gaya.copy(textDecoration = null)) }
    }
    BasicText(
        text = remember(teks) {
            if (ada) AnnotatedString(bentukSamar(teks), listOf(AnnotatedString.Range(SpanStyle(color = Color.Transparent), dari, dari + SAMAR.length))) else AnnotatedString(teks)
        },
        modifier = modifier.then(if (ada) Modifier.clearAndSetSemantics { text = AnnotatedString(sebutSamar(teks)) } else Modifier)
            .drawBehind { letak.bercak?.let { gambarBercak(it, letak.kotak.left, letak.kotak.center.y - it.tinggi / 2, warna(), tutup.value) } },
        // Yang disembunyikan tidak dicoret: garisnya cuma akan kena tanda minusnya.
        style = if (ada) gaya.copy(textDecoration = null) else gaya,
        onTextLayout = { if (ada) letak.kotak = it.getBoundingBox(dari) },
        maxLines = baris,
        softWrap = baris > 1,
        overflow = TextOverflow.Ellipsis,
        color = { warna() },
    )
}

private class LetakSamar {
    var bercak by mutableStateOf<Bercak?>(null)
    /** Kotak huruf pertama nominalnya. */
    var kotak by mutableStateOf(Rect.Zero)
}

/**
 * Untuk [Isian] uang yang sedang tidak diketik. Isinya tidak digambar dan tidak dibaca pembaca layar, tetapi tetap bisa disentuh untuk diketik.
 * [rata]: 0 kiri, .5 tengah, 1 kanan. [buka] dipanggil kalau ditekan lewat pembaca layar.
 */
@Composable
internal fun Modifier.isianSamar(samar: Boolean, sebutan: String, gaya: TextStyle, rata: Float, buka: () -> Unit, warna: () -> Color): Modifier {
    val tutup = animateFloatAsState(if (samar) 1f else 0f, tween(LAMA_SAMAR), label = "samar")
    val letak = remember { LetakSamar() }
    if (samar) {
        val adegan = LocalAdegan.current
        val ukur = rememberTextMeasurer(1)
        letak.bercak = remember(adegan, ukur, gaya) { adegan.bercak(ukur, gaya) }
    }
    return this.then(if (samar) Modifier.clearAndSetSemantics { contentDescription = sebutan; onClick { buka(); true } } else Modifier)
        .drawBehind { letak.bercak?.let { gambarBercak(it, (size.width - it.lebar) * rata, (size.height - it.tinggi) / 2, warna(), tutup.value) } }
        .pudarLapis { 1 - tutup.value }
}

// ---- tombol mata

@Composable
private fun IkonMata(tutup: Boolean, modifier: Modifier) {
    val w = LocalWarna.current
    val u = animateFloatAsState(if (tutup) 1f else 0f, tween(LAMA_SAMAR), label = "mata")
    Spacer(
        modifier.size(20.dp).drawBehind {
            if (u.value < 1f) gambarIkon(Ikon.MATA, w.teks.pudar(1 - u.value))
            if (u.value > 0f) gambarIkon(Ikon.MATA_TUTUP, w.teks.pudar(u.value))
        },
    )
}

// Selanya dengan tombol kembali cuma 8, jadi waktu pindah dari pojok kanan lewatnya tidak boleh lebih dari itu.
private val SUSUL_MATA = Susul(goyang = 6f)

/** Tombol mata di kepala layar, bentuknya sama dengan tombol kembali. [tutup] = nominalnya sedang disembunyikan. */
@Composable
fun TombolMata(tutup: Boolean, sebutan: String, modifier: Modifier = Modifier, padaKetuk: (Ketukan) -> Unit) {
    val w = LocalWarna.current
    val tekan = ingatTekan()
    Box(modifier.size(44.dp).ketuk(tekan, sebutan, padaKetuk = padaKetuk), Alignment.Center) {
        Spacer(Modifier.fillMaxSize().benda("mata", ukuran = UkuranBenda.BENTUK, susul = SUSUL_MATA, redamUkuran = .8f, tekan = tekan).alas(22f) { w.benda })
        IkonMata(tutup, Modifier.benda(masuk = Masuk.KABUR, tunda = .09f, numpang = "mata"))
    }
}

/** Kotak [besar] x [besar] yang tidak memakan tempat: di kanan yang ditulis sebelumnya, tengahnya sejajar. */
private fun Modifier.menempel(besar: Float, geser: Float): Modifier = layout { anak, _ ->
    val z = besar.dp.roundToPx()
    val p = anak.measure(Constraints.fixed(z, z))
    layout(0, 0) { p.place(geser.dp.roundToPx(), -z / 2) }
}

/** Tombol mata di Beranda: tanpa alas, di kanan stiker "Semua saldo". Tidak memakan tempat, jadi stikernya tetap di tengah. */
@Composable
fun MataKecil(tutup: Boolean, sebutan: String, modifier: Modifier = Modifier, padaKetuk: (Ketukan) -> Unit) {
    val tekan = ingatTekan(.85f)
    Box(modifier.menempel(44f, geser = -2f).ketuk(tekan, sebutan, padaKetuk = padaKetuk), Alignment.Center) {
        IkonMata(tutup, Modifier.benda(masuk = Masuk.ATAS, tekan = tekan))
    }
}
