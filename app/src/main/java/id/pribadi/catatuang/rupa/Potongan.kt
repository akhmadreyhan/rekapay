package id.pribadi.catatuang.rupa

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.insert
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.hintText
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.pribadi.catatuang.inti.ketikUang
import id.pribadi.catatuang.inti.SAMAR

// Angka ukuran dan hurufnya dari gaya.css. Semua dp di sini = satuan desain.

/** Letak mutlak di dalam [Panggung], satuan desain dari kiri atas. */
fun Modifier.di(kiri: Float, atas: Float, lebar: Float = Float.NaN, tinggi: Float = Float.NaN): Modifier {
    val m = offset(kiri.dp, atas.dp)
    return when {
        lebar.isNaN() && tinggi.isNaN() -> m
        tinggi.isNaN() -> m.width(lebar.dp)
        lebar.isNaN() -> m.height(tinggi.dp)
        else -> m.size(lebar.dp, tinggi.dp)
    }
}

object Gaya {
    val STIKER = huruf(14f, 600, -.01f, 18f)
    val STIKER_UBIN = huruf(13f, 600, -.01f, 17f)
    val STIKER_STATUS = huruf(18f, 600, -.02f, 24f)
    val JUDUL = huruf(16f, 600, -.015f, 44f, rata = TextAlign.Center)
    val TOMBOL_KACA = huruf(16f, 600, -.015f)
    val UTAMA = huruf(18f, 600, -.02f)
    val UTAMA_MATI = huruf(16f, 600, -.02f)
    val UTAMA_MATI_LEBAR = huruf(17f, 600, -.02f)
    val PILIHAN = huruf(15f, 600, -.015f)
    val PILIHAN_RAPAT = huruf(14f, 600, -.015f, 16f, rata = TextAlign.Center).copy(lineBreak = LineBreak.Heading) // text-wrap: balance
    val PIL = huruf(16f, 600, -.015f)
    val SAPA = huruf(16f, 400, -.015f)
    val TUTS = huruf(25f, 500, -.02f, angka = true)
    val NAMA = huruf(17f, 600, -.02f, 22f)
    val SALDO_UBIN = huruf(17f, 600, -.01f, 21f, angka = true)
    val KARTU_NAMA = huruf(17f, 600, -.02f, 21f)
    val KARTU_KET = huruf(13f, 400, 0f, 17f)
    val KARTU_SALDO = huruf(22f, 600, -.035f, 28f, angka = true)
    val KARTU_BELUM = huruf(15f, 600, -.015f, 20f)
    val ISIAN = huruf(16f, 600, -.015f)
    val ISIAN_CONTOH = huruf(16f, 400, -.015f)
    val ISIAN_LABEL = huruf(16f, 600, -.015f, 20f)
    val ISIAN_KET = huruf(13f, 400, 0f, 17f)
}

/** Label hitam kecil. [kunci] membuatnya jadi benda yang bertahan antarlayar. */
@Composable
fun Stiker(
    teks: String, modifier: Modifier = Modifier, gaya: TextStyle = Gaya.STIKER, kunci: String? = null, masuk: Masuk = Masuk.SKALA,
    miring: Float = 0f, apung: Boolean = false, numpang: String? = null, sisi: Sisi = Sisi.TENGAH,
    warna: (() -> Color)? = null, warnaTeks: (() -> Color)? = null, ikon: Ikon? = null,
) {
    val w = LocalWarna.current
    val status = gaya === Gaya.STIKER_STATUS
    val ubin = gaya === Gaya.STIKER_UBIN
    Row(
        modifier.benda(kunci, masuk, UkuranBenda.TETAP, miring = miring, apung = apung, numpang = numpang, sisi = sisi, hanyut = false)
            .alas(if (status) 11f else if (ubin) 6f else 7f, BayanganAlas.TIDAK_ADA, warna = warna ?: { w.stiker })
            .then(if (status) Modifier.padding(13.dp, 5.dp, 13.dp, 6.dp) else if (ubin) Modifier.padding(6.dp, 2.dp, 6.dp, 3.dp) else Modifier.padding(7.dp, 3.dp, 7.dp, 4.dp)),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val warnaIsi = warnaTeks ?: { w.stikerTeks }
        if (SAMAR in teks) TulisanUang(teks, gaya, warna = warnaIsi) else Tulisan(teks, gaya, warna = warnaIsi)
        ikon?.let { GambarIkon(it, tebal = 2.6f, warna = warnaIsi) }
    }
}

/** Tombol bulat putih 44 x 44, misalnya kembali. */
@Composable
fun TombolBundar(ikon: Ikon, sebutan: String, modifier: Modifier = Modifier, kunci: String? = "pil-atas", padaKetuk: (Ketukan) -> Unit) {
    val w = LocalWarna.current
    val tekan = ingatTekan()
    Box(modifier.size(44.dp).ketuk(tekan, sebutan, padaKetuk = padaKetuk), Alignment.Center) {
        Spacer(Modifier.fillMaxSize().benda(kunci, ukuran = UkuranBenda.BENTUK, redamUkuran = .8f, tekan = tekan).alas(22f) { w.benda })
        GambarIkon(ikon, Modifier.benda(masuk = Masuk.KABUR, tunda = .09f, numpang = kunci)) { w.teks }
    }
}

/** Tombol utama. Lebar dan letaknya dari pemanggil (260 x 60 di kanan, atau 380 x 60 dengan [lebar]). */
@Composable
fun TombolUtama(
    teks: String, modifier: Modifier = Modifier, ikon: Ikon? = null, ikonDiDepan: Boolean = false, aktif: Boolean = true, lebar: Boolean = false,
    kunci: String = "utama", sebutan: String? = null, padaKetuk: (Ketukan) -> Unit,
) {
    val w = LocalWarna.current
    val tekan = ingatTekan(if (lebar) .97f else .95f)
    val nyala = animateFloatAsState(if (aktif) 1f else 0f, tween(220), label = "utama")
    Box(modifier.size(if (lebar) 380.dp else 260.dp, 60.dp).ketuk(tekan, sebutan, aktif, padaKetuk = padaKetuk), Alignment.Center) {
        Spacer(
            Modifier.fillMaxSize()
                .benda(kunci, ukuran = UkuranBenda.BENTUK, redamUkuran = if (lebar) .9f else 0f, skalaAwal = .6f, redamMuncul = Gerak.MUNCUL_REDAM_LEBAR, tekan = tekan)
                .alas(30f, if (aktif) BayanganAlas.UTAMA else BayanganAlas.TIDAK_ADA) { campurWarna(w.lapis, w.utama, nyala.value) },
        )
        key(teks) { // tulisan yang berganti di tempat: yang lama memudar, yang baru muncul
            Row(Modifier.benda(masuk = Masuk.KABUR, tunda = .03f, numpang = kunci), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                if (ikon != null && ikonDiDepan) GambarIkon(ikon) { w.aksen }
                Tulisan(teks, if (aktif) Gaya.UTAMA else if (lebar) Gaya.UTAMA_MATI_LEBAR else Gaya.UTAMA_MATI) { if (aktif) w.utamaTeks else w.diatas }
                if (ikon != null && !ikonDiDepan) GambarIkon(ikon) { w.aksen }
            }
        }
    }
}

/** Tombol kaca di atas air. Ukurannya dari pemanggil; [sudut] biasanya setengah tingginya. */
@Composable
fun TombolKaca(
    teks: String, kunci: String, modifier: Modifier = Modifier, ikon: Ikon? = null, sudut: Float = 30f, lensa: Lensa = Lensa.TOMBOL_KIRI,
    aktif: Boolean = true, sebutan: String? = null, padaKetuk: (Ketukan) -> Unit,
) {
    val w = LocalWarna.current
    val tekan = ingatTekan()
    Box(modifier.ketuk(tekan, sebutan, aktif, padaKetuk = padaKetuk), Alignment.Center) {
        Spacer(
            Modifier.fillMaxSize().benda(kunci, ukuran = UkuranBenda.BENTUK, lentur = 1f, skalaAwal = .6f, redamMuncul = Gerak.MUNCUL_REDAM_LEBAR, tekan = tekan)
                .kaca(sudut, lensa, if (aktif) 1f else .6f),
        )
        key(teks) {
            Row(Modifier.benda(masuk = Masuk.KABUR, tunda = .03f, numpang = kunci), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                val redup = if (aktif) 1f else .55f
                Tulisan(teks, Gaya.TOMBOL_KACA) { w.diatas.pudar(redup) }
                ikon?.let { GambarIkon(it, ukuran = 18f) { w.diatas.pudar(redup) } }
            }
        }
    }
}

internal fun Color.pudar(a: Float): Color = if (a >= 1f) this else copy(alpha = alpha * a)

/** Pil putih di kepala layar: sapaan ([kanan] = 16), "Lewati", "Hapus". [merah] = sedang minta dipastikan ("Yakin hapus?"). */
@Composable
fun PilPutih(
    kunci: String?, modifier: Modifier = Modifier, sebutan: String? = null, merah: Boolean = false, aktif: Boolean = true, masuk: Masuk = Masuk.SKALA, kanan: Float = 18f,
    padaKetuk: (Ketukan) -> Unit, isi: @Composable RowScope.() -> Unit,
) {
    val w = LocalWarna.current
    val tekan = ingatTekan()
    val nyala = animateFloatAsState(if (merah) 1f else 0f, tween(200), label = "merah")
    Box(modifier.height(44.dp).ketuk(tekan, sebutan, aktif, padaKetuk = padaKetuk), Alignment.Center) {
        Spacer(
            Modifier.matchParentSize().benda(kunci, masuk, UkuranBenda.BENTUK, redamUkuran = .8f, tekan = tekan)
                .alas(22f, if (merah) BayanganAlas.HAPUS else BayanganAlas.KERTAS) { campurWarna(w.benda, MerahHapus, nyala.value) },
        )
        Row(Modifier.benda(masuk = Masuk.KABUR, numpang = kunci).padding(start = 18.dp, end = kanan.dp), Arrangement.Center, Alignment.CenterVertically, isi)
    }
}

@Composable
fun PilPutih(teks: String, kunci: String?, modifier: Modifier = Modifier, merah: Boolean = false, aktif: Boolean = true, padaKetuk: (Ketukan) -> Unit) {
    val w = LocalWarna.current
    PilPutih(kunci, modifier, merah = merah, aktif = aktif, padaKetuk = padaKetuk) { Tulisan(teks, Gaya.PIL) { if (merah) Color.White else w.teks } }
}

/** Pilihan di atas air (kelompok, akun). [noda] = id akun untuk titik warnanya. [gaya] PILIHAN_RAPAT untuk tulisan yang boleh dua [baris]. */
@Composable
fun Pilihan(
    teks: String, terpilih: Boolean, modifier: Modifier = Modifier, noda: String? = null, kunci: String? = null, padding: Float = 14f,
    gaya: TextStyle = Gaya.PILIHAN, baris: Int = 1, sebutan: String? = null, numpang: String? = null, sisi: Sisi = Sisi.TENGAH, sisa: Boolean = true,
    padaKetuk: (Ketukan) -> Unit,
) {
    val w = LocalWarna.current
    val tekan = ingatTekan()
    val ya = animateFloatAsState(if (terpilih) 1f else 0f, tween(180), label = "pilihan")
    Row(
        modifier.height(46.dp).ketuk(tekan, sebutan, terpilih = terpilih, padaKetuk = padaKetuk)
            .benda(kunci, skalaAwal = .7f, tekan = tekan, hanyut = false, numpang = numpang, sisi = sisi, sisa = sisa)
            .alas(16f, if (terpilih) BayanganAlas.PILIHAN else BayanganAlas.TIDAK_ADA, { w.garisKecil.pudar(1 - ya.value) }) { campurWarna(w.tenang, w.utama, ya.value) }
            .padding(horizontal = padding.dp),
        Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
    ) {
        if (noda != null) TitikAkun(noda, ukuran = 10f) { if (terpilih && w.palet.gelap) w.utamaTeks else if (terpilih) Color.Transparent else w.diatas }
        Tulisan(teks, gaya, baris = baris) { campurWarna(w.diatas, w.utamaTeks, ya.value) }
    }
}

/** Titik warna akun dengan cincin tipis di luarnya. */
@Composable
fun TitikAkun(id: String, modifier: Modifier = Modifier, ukuran: Float = 12f, cincin: () -> Color) {
    val warna = warnaAkun(id).warna
    Spacer(
        modifier.size(ukuran.dp).drawBehind {
            drawCircle(cincin(), size.width / 2 + 1.75f * density)
            drawCircle(warna, size.width / 2)
        },
    )
}

private val TUTS = arrayOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "000", "0")

/** Tiga kolom tuts, 380 x 264. Ketukannya tidak ikut penjaga 300 dan 450 ms, jadi langsung ke [padaAngka] dan [padaHapus]. */
@Composable
fun PapanAngka(modifier: Modifier = Modifier, padaAngka: (String) -> Unit, padaHapus: () -> Unit) {
    Column(modifier.width(380.dp), Arrangement.spacedBy(8.dp)) {
        for (baris in 0..3) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            for (kolom in 0..2) {
                val i = baris * 3 + kolom
                val kunci = if (i < TUTS.size) TUTS[i] else "hapus"
                Tuts(kunci, Modifier.weight(1f), baris) { if (i < TUTS.size) padaAngka(kunci) else padaHapus() }
            }
        }
    }
}

@Composable
fun Tuts(kunci: String, modifier: Modifier = Modifier, baris: Int = 0, padaKetuk: (Ketukan) -> Unit) {
    val w = LocalWarna.current
    val adegan = LocalAdegan.current
    val tekan = ingatTekan(.92f, respon = .16f)
    val hapus = kunci == "hapus"
    val alas = "alas-$kunci"
    Box(
        modifier.height(60.dp).ketuk(
            tekan, if (hapus) "Hapus angka" else null, tuts = true,
            padaTekan = { adegan.cari(alas)?.let { adegan.dorongSekitar("alas-", it.cx, it.cy) } }, padaKetuk = padaKetuk,
        ),
        Alignment.Center,
    ) {
        Spacer(
            Modifier.fillMaxSize().benda(alas, ukuran = UkuranBenda.BENTUK, tunda = .03f + baris * .012f, skalaAwal = .55f, redamMuncul = .5f, hanyut = false, tekan = tekan)
                .alas(20f) { w.benda },
        )
        val m = Modifier.benda(masuk = Masuk.KABUR, tunda = .06f + baris * .012f, numpang = alas)
        if (hapus) GambarIkon(Ikon.HAPUS, m) { w.teks } else Tulisan(kunci, Gaya.TUTS, m) { w.teks }
    }
}

/** Ubin kaca satu akun di Bayar, 186 x 64. [tanda] = "nggak cukup" atau "app nggak ada". */
@Composable
fun UbinAkun(
    id: String, nama: String, saldo: String, modifier: Modifier = Modifier, aktif: Boolean = true, tanda: String? = null, sebutan: String? = null,
    padaKetuk: (Ketukan) -> Unit,
) {
    val w = LocalWarna.current
    val tekan = ingatTekan()
    val kaca = "ubin-$id"
    val nyala = animateFloatAsState(if (aktif) 1f else 0f, tween(220), label = "ubin")
    val warnaTeks = { campurWarna(w.diatasRedup, w.diatas, nyala.value) }
    Box(modifier.size(186.dp, 64.dp).ketuk(tekan, sebutan, aktif, padaKetuk = padaKetuk)) {
        Spacer(
            Modifier.fillMaxSize().benda(kaca, ukuran = UkuranBenda.BENTUK, lentur = 1f, skalaAwal = .6f, redamMuncul = .55f, tekan = tekan)
                .kaca(22f, Lensa.ubin(id), if (aktif) 1f else .55f),
        )
        TitikAkun(id, Modifier.di(18f, 16f).benda("noda-$id", skalaAwal = 2.3f, redamMuncul = .44f, numpang = kaca, sisi = Sisi.KIRI_ATAS)) { w.diatas }
        Tulisan(nama, Gaya.NAMA, Modifier.di(39f, 11f).benda("nama-$id", Masuk.KABUR, numpang = kaca, sisi = Sisi.KIRI_ATAS, huruf = 17f), warna = warnaTeks)
        AngkaGulir(
            saldo, Gaya.SALDO_UBIN, Modifier.di(18f, 33.5f).benda("saldo-$id", Masuk.KABUR, numpang = kaca, sisi = Sisi.KIRI_ATAS, huruf = 17f),
            kunci = "saldo-$id", rata = RataAngka.KIRI, warna = warnaTeks,
        )
        GambarIkon(Ikon.SERONG, Modifier.di(153f, 11f).benda(masuk = Masuk.KABUR, numpang = kaca, sisi = Sisi.KANAN_ATAS)) { w.diatas.pudar(.4f + .6f * nyala.value) }
        if (tanda != null) {
            val lepas = tanda.length > 11 || saldo.length > 6
            Stiker(
                tanda, Modifier.align(Alignment.BottomEnd).offset(if (lepas) 3.dp else (-10).dp, if (lepas) 8.dp else (-9).dp), Gaya.STIKER_UBIN,
                kunci = "tanda-$id", miring = if (lepas) -3f else 0f, numpang = kaca, sisi = Sisi.KANAN_BAWAH,
            )
        }
    }
}

/** Bentuk kartu akun: berdiri di tumpukan Beranda, dibuka jadi kepala Rincian akun (140), atau dipegang di Samakan saldo (66). */
enum class BentukKartu(internal val badan: Float) { TUMPUK(200f), BUKA(140f), PEGANG(66f) }

/**
 * Kartu berwarna satu akun, 368 lebar. Taruh di `dek` milik [Panggung] supaya bertahan di semua layar: waktu tidak dipakai, letaknya di bawah
 * permukaan air. Bagian yang bisa ditekan setinggi [modifier]nya; badannya terus sampai ke dalam air.
 * [besar] = saldo berukuran besar untuk bentuk BUKA. TUMPUK yang tidak [aktif] berarti sedang tenggelam: tidak dibaca pembaca layar.
 */
@Composable
fun KartuAkun(
    id: String, nama: String, keterangan: String, saldo: String, modifier: Modifier = Modifier, bentuk: BentukKartu = BentukKartu.TUMPUK, belum: Boolean = false,
    perlu: String? = null, keteranganBuka: String = keterangan, besar: String = saldo, susul: Susul = Susul(), aktif: Boolean = true, sebutan: String? = null,
    padaKetuk: (Ketukan) -> Unit,
) {
    val w = warnaAkun(id)
    val tekan = ingatTekan(angkat = 10f)
    val buka = bentuk == BentukKartu.BUKA
    val badan = animateFloatAsState(bentuk.badan, tween(420, easing = KENYAL_KARTU), label = "badan")
    val muka = animateFloatAsState(if (buka) 0f else 1f, tween(if (buka) 80 else 200), label = "muka")
    val dalam = animateFloatAsState(if (buka) 1f else 0f, tween(200), label = "buka")
    val adaDalam by remember { derivedStateOf { dalam.value > 0f } } // dibaca langsung = disusun ulang tiap bingkai selama memudar
    Box(modifier.width(368.dp).bisu(bentuk == BentukKartu.TUMPUK && !aktif).ketuk(tekan, sebutan, aktif, padaKetuk = padaKetuk)) {
        Box(Modifier.fillMaxSize().benda("kartu-$id", Masuk.DIAM, UkuranBenda.TETAP, susul = susul, hanyut = false, tekan = tekan).badanKartu(w.warna) { badan.value }) {
            Row(
                Modifier.fillMaxWidth().then(if (bentuk == BentukKartu.TUMPUK) Modifier.fillMaxSize() else Modifier.height(66.dp)).padding(horizontal = 20.dp).bisu(buka).pudarLapis { muka.value },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Tulisan(nama, Gaya.KARTU_NAMA) { w.tinta }
                    Row(if (perlu != null) Modifier.padding(top = 1.dp) else Modifier, verticalAlignment = Alignment.CenterVertically) {
                        perlu?.let { StikerKartu(it); Spacer(Modifier.width(6.dp)) }
                        Tulisan(keterangan, Gaya.KARTU_KET) { w.tintaRedup }
                    }
                }
                if (belum) Tulisan(saldo, Gaya.KARTU_BELUM, Modifier.alas(16f, BayanganAlas.TIDAK_ADA) { w.tinta.copy(alpha = .13f) }.padding(11.dp, 5.dp, 11.dp, 6.dp)) { w.tinta }
                else AngkaGulir(saldo, Gaya.KARTU_SALDO, kunci = if (aktif) "saldo-$id" else null, rata = RataAngka.KANAN, tunda = .42f) { w.tinta }
            }
            if (buka || adaDalam) Box(Modifier.fillMaxWidth().height(140.dp).padding(horizontal = 20.dp).bisu(!buka).pudarLapis { dalam.value }) {
                Row(Modifier.fillMaxWidth().padding(top = 16.dp).height(25.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Tulisan(nama, Gaya.KARTU_NAMA) { w.tinta }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        perlu?.let { StikerKartu(it, 2f); Spacer(Modifier.width(7.dp)) }
                        Tulisan(keteranganBuka, Gaya.KARTU_KET) { w.tintaRedup }
                    }
                }
                val ukuran = if (belum) 36f else ukuranAngka(besar, 328f, 48f)
                AngkaGulir(besar, hurufAngkaBesar(ukuran, 56f), Modifier.align(Alignment.BottomStart).padding(bottom = 14.dp), kunci = "saldo-$id", rata = RataAngka.KIRI, tunda = .2f) { w.tinta }
            }
        }
    }
}

private val KENYAL_KARTU = CubicBezierEasing(.3f, 1.2f, .5f, 1f)

/** Tidak kelihatan, jadi tidak boleh terbaca pembaca layar juga. */
private fun Modifier.bisu(ya: Boolean): Modifier = if (ya) clearAndSetSemantics {} else this

@Composable
private fun StikerKartu(teks: String, atas: Float = 1f) {
    val w = LocalWarna.current
    Tulisan(teks, huruf(13f, 600, -.01f, 16f), Modifier.alas(6f, BayanganAlas.TIDAK_ADA) { w.stiker }.padding(6.dp, atas.dp, 6.dp, (atas + 1).dp)) { w.stikerTeks }
}

/** Kotak putih berisi baris isian, 380 lebar. Permukaannya benda berkunci "kartu", isinya diam di tempat. */
@Composable
fun IsianPutih(modifier: Modifier = Modifier, kunci: String = "kartu", isi: @Composable ColumnScope.() -> Unit) {
    val w = LocalWarna.current
    Box(modifier.width(380.dp)) {
        Spacer(Modifier.matchParentSize().benda(kunci, Masuk.BAWAH, UkuranBenda.BENTUK).alas(28f) { w.benda })
        Column(Modifier.fillMaxWidth().benda(masuk = Masuk.KABUR, numpang = kunci, sisi = Sisi.KIRI_ATAS).padding(vertical = 6.dp), content = isi)
    }
}

/** Satu baris di [IsianPutih], tinggi 56. [garis] = garis tipis di atasnya. [kanan] = jarak isinya ke tepi kanan kertas. */
@Composable
fun BarisPutih(modifier: Modifier = Modifier, garis: Boolean = false, kanan: Float = 20f, isi: @Composable RowScope.() -> Unit) {
    val w = LocalWarna.current
    Row(
        modifier.fillMaxWidth().height(56.dp).then(
            if (garis) Modifier.drawBehind { drawRect(w.garis, Offset(20 * density, 0f), Size(size.width - 40 * density, density)) } else Modifier,
        ).padding(start = 20.dp, end = kanan.dp),
        verticalAlignment = Alignment.CenterVertically, content = isi,
    )
}

/**
 * Isian tulisan tanpa kotak, untuk di dalam [BarisPutih] atau berdiri sendiri. [maks] = huruf paling banyak untuk tulisan biasa.
 * [angka] = isian uang: aturannya [ketikUang] dari inti, jadi yang tampil selalu sama dengan yang disimpan. Isi [keadaan] angka polos,
 * boleh berekor koma ("899000,5") yang tidak dihitung; titik ribuannya cuma tampilan. [bolehNol] untuk sisa saldo.
 */
@Composable
fun Isian(
    keadaan: TextFieldState, contoh: String, sebutan: String, modifier: Modifier = Modifier, angka: Boolean = false, bolehNol: Boolean = false, maks: Int = 60,
    rata: TextAlign = TextAlign.Start, gaya: TextStyle = Gaya.ISIAN, gayaContoh: TextStyle = Gaya.ISIAN_CONTOH, padaBeres: (() -> Unit)? = null,
) {
    val w = LocalWarna.current.palet // bukan warna yang sedang berpindah: di sini dibaca waktu menyusun, bukan waktu menggambar
    BasicTextField(
        // hintText, bukan contentDescription: yang kedua membuat pembaca layar melewatkan isinya
        state = keadaan, modifier = modifier.semantics { hintText = sebutan }, lineLimits = TextFieldLineLimits.SingleLine,
        inputTransformation = remember(angka, bolehNol, maks) { if (angka) IsianUang(bolehNol) else InputTransformation.maxLengthTrim(maks) },
        outputTransformation = if (angka) TitikRibuan else null,
        textStyle = gaya.copy(color = w.teks, textAlign = rata), cursorBrush = SolidColor(w.aksen),
        keyboardOptions = KeyboardOptions(keyboardType = if (angka) KeyboardType.Number else KeyboardType.Text, imeAction = ImeAction.Done),
        onKeyboardAction = { bawaan -> padaBeres?.invoke(); bawaan() },
        decorator = { isi ->
            Box(contentAlignment = if (rata == TextAlign.End) Alignment.CenterEnd else if (rata == TextAlign.Center) Alignment.Center else Alignment.CenterStart) {
                if (keadaan.text.isEmpty()) Tulisan(contoh, gayaContoh) { w.redup }
                isi()
            }
        },
    )
}

private data class IsianUang(val bolehNol: Boolean) : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val lama = originalText.toString()
        val teks = asCharSequence().toString()
        if (teks == lama) return // cuma kursornya yang pindah
        val baru = ketikUang(lama, teks, bolehNol)
        if (baru == lama) revertAllChanges() else if (baru != teks) replace(0, length, baru)
    }
}

private object TitikRibuan : OutputTransformation {
    override fun TextFieldBuffer.transformOutput() {
        var i = asCharSequence().indexOf(',').let { if (it < 0) length else it } - 3
        while (i > 0) { insert(i, "."); i -= 3 }
    }
}

/** Judul layar di tengah, sejajar tombol kembali. */
@Composable
fun JudulLayar(teks: String, modifier: Modifier = Modifier) {
    val w = LocalWarna.current
    Box(modifier.width(412.dp), Alignment.Center) { Tulisan(teks, Gaya.JUDUL, Modifier.benda(masuk = Masuk.ATAS).semantics { heading() }) { w.teks } }
}
