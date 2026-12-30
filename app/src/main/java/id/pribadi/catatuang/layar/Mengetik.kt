package id.pribadi.catatuang.layar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import id.pribadi.catatuang.inti.SAMAR
import id.pribadi.catatuang.inti.tampilUang
import id.pribadi.catatuang.rupa.GambarIkon
import id.pribadi.catatuang.rupa.Ikon
import id.pribadi.catatuang.rupa.Isian
import id.pribadi.catatuang.rupa.LocalWarna
import id.pribadi.catatuang.rupa.Masuk
import id.pribadi.catatuang.rupa.Sisi
import id.pribadi.catatuang.rupa.Susul
import id.pribadi.catatuang.rupa.Tekan
import id.pribadi.catatuang.rupa.Tulisan
import id.pribadi.catatuang.rupa.Ukur
import id.pribadi.catatuang.rupa.UkuranBenda
import id.pribadi.catatuang.rupa.alas
import id.pribadi.catatuang.rupa.benda
import id.pribadi.catatuang.rupa.di
import id.pribadi.catatuang.rupa.huruf
import id.pribadi.catatuang.rupa.hurufAngkaBesar
import id.pribadi.catatuang.rupa.isianSamar
import id.pribadi.catatuang.rupa.lebarAngka
import id.pribadi.catatuang.rupa.pudar
import id.pribadi.catatuang.rupa.ukuranAngka
import kotlin.math.ceil
import kotlin.math.max

// Yang diketik di atas kertas, dipakai Transaksi dan Catat.

// ---- papan ketik HP

internal const val AIR_PAPAN = 799f // selagi papan ketik terbuka, yang di atas air tinggal tombol bawahnya
internal const val SELA_AIR = 10f // kertasnya tidak boleh menempel di puncak ombak

/**
 * Selagi papan ketik HP terbuka, air dan tombol bawahnya naik ke atasnya. Yang lain di atas air tidak muat, jadi baru muncul lagi sesudah
 * papan ketiknya ditutup. [kertas] = sisi bawah kertas isian kalau sudah naik setinggi-tingginya. Null kalau papan ketiknya tertutup, atau
 * layarnya terlalu pendek untuk kertas isian dan tombolnya sekaligus: di sana cuma kertasnya yang naik.
 */
internal fun ukurDiAtasPapan(ukur: Ukur, papanDp: Float, kertas: Float): Ukur? =
    ukur.denganPapanKetik(papanDp).takeIf { it != ukur && kertas + SELA_AIR <= it.bawah(AIR_PAPAN) }

/** Sejauh apa isi layar naik supaya sisi [bawah] isian yang diketik tetap 12 di atas papan ketik setinggi [papan]. Paling jauh [paling]. */
internal fun naikUntukPapan(bawah: Float, papan: Float, tinggi: Float, paling: Float): Float =
    (bawah + 12f - (tinggi - papan)).coerceIn(0f, max(0f, paling))

// ---- isian

/**
 * Nominal yang bisa dibetulkan, dengan pensilnya. Hurufnya paling besar [maks], dan tulisannya di tengah kotak setinggi [tinggi].
 * [samar] = disembunyikan, jadi yang tampil buramnya; [padaBuka] dipanggil kalau dia dibuka lewat pembaca layar.
 */
@Composable
internal fun IsianNominal(
    isi: TextFieldState, sebutan: String, atas: Float, samar: Boolean, padaBuka: () -> Unit, maks: Float = 64f, tinggi: Float = 76f, batal: Boolean = false,
    susul: Susul = Susul(), padaFokus: (Boolean) -> Unit,
) {
    val w = LocalWarna.current
    val fokus = LocalFocusManager.current
    val tulis = if (samar) SAMAR else tampilUang(isi.text.toString()).ifEmpty { "0" }
    val ukuran = ukuranAngka(tulis, 316f, maks)
    // CSS menaruh rapatnya huruf di kanan tiap huruf, jadi tulisannya setengah rapat lebih ke kanan daripada di Android.
    val kiri = 36f + ukuran * .025f
    val isian = remember { FocusRequester() }
    val papan = LocalSoftwareKeyboardController.current
    Isian(
        isi, "", sebutan,
        Modifier.di(kiri, atas, 340f, tinggi)
            .pantauFokus { ada ->
                padaFokus(ada)
                if (!ada && ',' in isi.text) isi.setTextAndPlaceCursorAtEnd(isi.text.toString().substringBefore(','))
            }
            .focusRequester(isian)
            .benda("nominal", ukuran = UkuranBenda.TETAP, susul = susul, skalaAwal = .8f, hanyut = false)
            .isianSamar(samar, "Nominal disembunyikan, bisa dibetulkan", hurufAngkaBesar(ukuran, tinggi), .5f, { padaBuka(); isian.requestFocus(); papan?.show() }) { if (batal) w.redup else w.teks }
            .then(
                if (batal) Modifier.sewarna { w.redup }.drawBehind {
                    // Garis coret Android lebih rendah, lebih tipis, dan lebih panjang daripada di gaya.css. Warnanya diganti sewarna.
                    if (isi.text.isEmpty()) return@drawBehind
                    val panjang = (lebarAngka(tulis) * ukuran + 4f) * density
                    val awal = Offset((size.width - panjang) / 2 - ukuran * .025f * density, (tinggi / 2 - 2f + 3f * ukuran / 64f) * density)
                    drawRect(Color.Black, awal, Size(panjang, 4f * density))
                } else Modifier,
            ),
        angka = true, rata = TextAlign.Center, gaya = huruf(ukuran, 700, -.05f, tinggi, angka = true), padaBeres = { fokus.clearFocus() },
    )
    // Waktu layarnya dibuka, "0"-nya muncul seperti nominalnya. Sesudah itu dia cuma contoh isian yang kosong.
    var awal by remember { mutableStateOf(isi.text.isEmpty()) }
    LaunchedEffect(isi.text.isEmpty()) { if (isi.text.isNotEmpty()) awal = false }
    if (isi.text.isEmpty()) Box(
        Modifier.di(kiri, atas, 340f, tinggi).clearAndSetSemantics {}
            .then(if (awal) Modifier.benda(ukuran = UkuranBenda.TETAP, susul = susul, skalaAwal = .8f, hanyut = false, sisa = false) else Modifier),
        Alignment.Center,
    ) {
        Tulisan("0", hurufAngkaBesar(ukuran, tinggi)) { w.redup.pudar(.6f) }
    }
    val pensil = 206f + ceil(lebarAngka(tulis) * ukuran + 10f) / 2 + 6f
    Box(Modifier.geserLangsung { IntOffset(pensil.dp.roundToPx(), (atas + tinggi / 2 - 8f).dp.roundToPx()) }) {
        GambarIkon(Ikon.PENSIL, Modifier.benda(masuk = Masuk.KABUR)) { w.redup }
    }
}

/**
 * Seperti IsianPutih, tetapi tiap barisnya benda sendiri: waktu saran nama toko muncul, baris di bawahnya menyusul dan
 * tulisan yang sedang diketik tidak ikut tertarik. [redam] = redaman paling kecil waktu ukurannya berganti.
 */
@Composable
internal fun KertasIsian(modifier: Modifier, redam: Float = 0f, isi: @Composable () -> Unit) {
    val w = LocalWarna.current
    Box(modifier) {
        Spacer(Modifier.matchParentSize().benda("kartu", Masuk.BAWAH, UkuranBenda.BENTUK, redamUkuran = redam).alas(28f) { w.benda })
        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) { isi() }
    }
}

/** Satu baris di [KertasIsian]. */
@Composable
internal fun Modifier.barisKertas(tekan: Tekan? = null): Modifier =
    benda(masuk = Masuk.KABUR, ukuran = UkuranBenda.TETAP, numpang = "kartu", sisi = Sisi.KIRI_ATAS, tekan = tekan)

// ---- alat kecil

/** Dipanggil hanya kalau fokusnya benar-benar berganti. */
@Composable
internal fun Modifier.pantauFokus(padaBerganti: (Boolean) -> Unit): Modifier {
    val tadi = remember { booleanArrayOf(false) }
    return onFocusChanged {
        if (it.hasFocus != tadi[0]) { tadi[0] = it.hasFocus; padaBerganti(it.hasFocus) }
    }
}

/** Digeser di fase layout dan tanpa pegas: bagi benda di dalamnya sama dengan digulir. */
internal fun Modifier.geserLangsung(sejauh: Density.() -> IntOffset): Modifier = layout { anak, batas ->
    val rapat: Density = this
    val p = anak.measure(batas)
    layout(p.width, p.height) {
        val o = rapat.sejauh()
        withMotionFrameOfReferencePlacement { p.place(o) }
    }
}

/** Semua yang digambar di dalamnya jadi satu warna. [Isian] selalu memakai warna tulisan biasa, sedangkan yang Dibatalkan harus redup. */
private fun Modifier.sewarna(warna: () -> Color): Modifier = drawWithContent {
    drawIntoCanvas { k ->
        k.saveLayer(size.toRect(), Paint().apply { colorFilter = ColorFilter.tint(warna()) })
        drawContent()
        k.restore()
    }
}
