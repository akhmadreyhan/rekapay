package id.pribadi.catatuang.layar

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import id.pribadi.catatuang.inti.SAMAR
import id.pribadi.catatuang.inti.sebutSamar
import id.pribadi.catatuang.Kendali
import id.pribadi.catatuang.inti.Aksi
import id.pribadi.catatuang.inti.Keadaan
import id.pribadi.catatuang.inti.Layar
import id.pribadi.catatuang.inti.MAKS_TOKO
import id.pribadi.catatuang.inti.Status
import id.pribadi.catatuang.inti.TampilSaran
import id.pribadi.catatuang.inti.TampilTanya
import id.pribadi.catatuang.inti.TampilTransaksi
import id.pribadi.catatuang.inti.nilaiUang
import id.pribadi.catatuang.inti.tampilUang
import id.pribadi.catatuang.rupa.AngkaGulir
import id.pribadi.catatuang.rupa.BarisPutih
import id.pribadi.catatuang.rupa.BayanganAlas
import id.pribadi.catatuang.rupa.GambarIkon
import id.pribadi.catatuang.rupa.Gaya
import id.pribadi.catatuang.rupa.Gerak
import id.pribadi.catatuang.rupa.Ikon
import id.pribadi.catatuang.rupa.Isian
import id.pribadi.catatuang.rupa.isianSamar
import id.pribadi.catatuang.rupa.Ketukan
import id.pribadi.catatuang.rupa.Lensa
import id.pribadi.catatuang.rupa.LetakAir
import id.pribadi.catatuang.rupa.LocalAdegan
import id.pribadi.catatuang.rupa.LocalWarna
import id.pribadi.catatuang.rupa.Masuk
import id.pribadi.catatuang.rupa.PilPutih
import id.pribadi.catatuang.rupa.RataAngka
import id.pribadi.catatuang.rupa.Sisi
import id.pribadi.catatuang.rupa.TitikAkun
import id.pribadi.catatuang.rupa.TombolBundar
import id.pribadi.catatuang.rupa.TombolKaca
import id.pribadi.catatuang.rupa.TombolMata
import id.pribadi.catatuang.rupa.TombolUtama
import id.pribadi.catatuang.rupa.Tulisan
import id.pribadi.catatuang.rupa.TulisanUang
import id.pribadi.catatuang.rupa.Ukur
import id.pribadi.catatuang.rupa.UkuranBenda
import id.pribadi.catatuang.rupa.air
import id.pribadi.catatuang.rupa.alas
import id.pribadi.catatuang.rupa.benda
import id.pribadi.catatuang.rupa.campurWarna
import id.pribadi.catatuang.rupa.di
import id.pribadi.catatuang.rupa.huruf
import id.pribadi.catatuang.rupa.hurufAngkaBesar
import id.pribadi.catatuang.rupa.ingatTekan
import id.pribadi.catatuang.rupa.kaca
import id.pribadi.catatuang.rupa.kenyal
import id.pribadi.catatuang.rupa.ketuk
import id.pribadi.catatuang.rupa.lebarAngka
import id.pribadi.catatuang.rupa.paletUntuk
import id.pribadi.catatuang.rupa.pegasCompose
import id.pribadi.catatuang.rupa.pudar
import id.pribadi.catatuang.rupa.pudarLapis
import id.pribadi.catatuang.rupa.ukuranAngka
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlinx.coroutines.delay
import id.pribadi.catatuang.inti.Ketukan as Jenis
import id.pribadi.catatuang.inti.Pilihan as IsiPilihan
import id.pribadi.catatuang.rupa.Pilihan as TombolPilihan

// Yang diketik di atas kertas, yang ditekan di atas air. Angka letaknya dari nilai.js dan gaya.css.

private val SALDO = huruf(15f, 500, -.01f, 19f, angka = true)
private val SALDO_TEBAL = huruf(15f, 600, -.01f, 19f, angka = true)
private val JUDUL_KELOMPOK = huruf(15f, 600, -.015f, 19f)
private val TANYA = huruf(14f, 600, -.015f, 20f)
private val PILIHAN_RAPAT = huruf(14f, 600, -.015f, 16f, rata = TextAlign.Center).copy(lineBreak = LineBreak.Heading) // text-wrap: balance
private val SARAN = huruf(16f, 500, -.015f)
private val SARAN_KELOMPOK = huruf(14f, 400, -.017f)
private val WAKTU = huruf(16f, 500, -.015f)
private val PUTAR_PANAH = CubicBezierEasing(.3f, 1.5f, .5f, 1f)

private const val TINGGI_ISIAN = 124f
private const val TINGGI_SARAN = 48f
private const val AIR_BIASA = 567f // puncak ombak belakang waktu airnya di 589: kelompok kelihatan, tidak ada daftar yang dibuka
private const val AIR_PAPAN = 799f // selagi papan ketik terbuka, yang di atas air tinggal kedua tombol bawah
private const val SELA_AIR = 10f // kertasnya tidak boleh menempel di puncak ombak
private const val SARAN_MAKS = 3
private const val TANYA_TERGULIR = 131f // dua baris dan separuh baris ketiga, supaya kelihatan bisa digulir

// ---- letak

private fun tinggiAkun(t: TampilTransaksi) = if (t.pilihanAkun != null) 184f else 72f

private fun tinggiTengah(t: TampilTransaksi): Float {
    val tanya = t.tanya
    return when {
        tanya != null -> tinggiKalimat(tanya) + tinggiJawaban(tanya)
        !t.adaKelompok -> 0f
        t.kelompokLain != null -> 212f
        else -> 104f
    }
}

/** Tepi air di desain, sebelum lewat [Ukur]. */
private fun atasAir(t: TampilTransaksi): Float {
    val tengah = tinggiTengah(t)
    return 799f - 24f - tinggiAkun(t) - if (tengah > 0f) tengah + 10f else 0f
}

internal fun airTransaksi(t: TampilTransaksi, ukur: Ukur, papanDp: Float = 0f): LetakAir {
    val jangkau = if (t.status == Status.DIBATALKAN) 100f else 1200f
    return ukurDiAtasPapan(ukur, papanDp)?.air(AIR_PAPAN, jangkau = jangkau) ?: ukur.air(atasAir(t), jangkau = jangkau)
}

// Dikira-kira dari jumlah hurufnya, karena tepi air harus tahu tingginya sebelum tulisannya diukur.
private fun barisKalimat(q: TampilTanya): Int = q.kalimat.length.let { if (it <= 48) 1 else if (it <= 103) 2 else if (it <= 152) 3 else 4 }
private fun tinggiKalimat(q: TampilTanya) = 8f + 20f * barisKalimat(q)
private fun tinggiJawaban(q: TampilTanya) = when (q.pilihan.size) { in 0..3 -> 46f; 4 -> 100f; else -> TANYA_TERGULIR }

/**
 * Status, nominal, dan kertas isian. Letaknya tidak ikut naik turun bersama air, jadi di layar yang lebih pendek ruang kosong di
 * sela-selanya dirapatkan menurut kertas yang paling tinggi, yaitu dengan tiga saran nama toko. Kertas tanpa saran di bawah
 * daftar akun yang terbuka (air di 477) lebih longgar dari itu.
 */
private class LetakIsi(ukur: Ukur) {
    private val tinggi = 35f + 7f + 76f + TINGGI_ISIAN + SARAN_MAKS * TINGGI_SARAN
    val status = ukur.antara(140f, tinggi, AIR_BIASA)
    val harga = status + 42f
    val isian = ukur.antara(296f - 118f, tinggi, AIR_BIASA) + 118f

    /** Sejauh apa isinya boleh naik sebelum nominalnya menabrak kepala layar. */
    val palingNaik = max(0f, harga - ukur.atasAman - 44f)
}

/**
 * Selagi papan ketik HP terbuka, air dan kedua tombol bawah naik ke atasnya. Kaca akun dan kelompoknya tidak muat, jadi baru muncul lagi
 * sesudah papan ketiknya ditutup. Null kalau papan ketiknya tertutup, atau layarnya terlalu pendek untuk kertas isian dan tombolnya
 * sekaligus: di sana cuma kertasnya yang naik.
 */
internal fun ukurDiAtasPapan(ukur: Ukur, papanDp: Float): Ukur? {
    val naik = ukur.denganPapanKetik(papanDp)
    if (naik == ukur) return null
    val letak = LetakIsi(ukur)
    return naik.takeIf { letak.isian + TINGGI_ISIAN + SELA_AIR - letak.palingNaik <= it.bawah(AIR_PAPAN) }
}

/** Sejauh apa isi layar naik supaya sisi [bawah] isian yang diketik tetap 12 di atas papan ketik setinggi [papan]. Paling jauh [paling]. */
internal fun naikUntukPapan(bawah: Float, papan: Float, tinggi: Float, paling: Float): Float =
    (bawah + 12f - (tinggi - papan)).coerceIn(0f, max(0f, paling))

// ---- layar

@Composable
internal fun BoxScope.LayarTransaksi(t: TampilTransaksi, ukur: Ukur, papanDp: Float, kendali: Kendali) {
    val w = LocalWarna.current
    val adegan = LocalAdegan.current
    val fokus = LocalFocusManager.current
    val letak = remember(ukur) { LetakIsi(ukur) }
    val kunci = remember { "nunggu-${kendali.keadaan.tempat.txId}" }
    val air = atasAir(t)
    val menunggu = t.status == Status.MENUNGGU
    val batal = t.status == Status.DIBATALKAN

    // Papan ketiknya ditutup dengan gerakan kembali: isiannya masih dipegang, tetapi bagi Reyhan mengetiknya sudah selesai, jadi disembunyikan lagi.
    // Fokusnya sengaja tidak dilepas, karena itu memasukkan angka yang mungkin baru setengah diketik ke catatan.
    var papanDitutup by remember { mutableStateOf(false) }
    SaatBerganti(papanDp > 0f) { tadiTerbuka -> papanDitutup = tadiTerbuka }
    // Dipulihkan Android di tengah mengetik nominal: tetap kelihatan sampai diurus, supaya angka setengah jadi tidak tercatat tanpa disadari.
    var nominalPulih by remember { mutableStateOf(kendali.keadaan.tempat.nominalTx != null) }
    val sisa = ingatIsian(angka = true, nilai = { kendali.keadaan.tempat.sisa }) { papanDitutup = false; kendali.jalankan(Aksi.KetikSisa(it)) }
    val nominal = ingatIsian(angka = true, nilai = { kendali.keadaan.nominalTulis }) { teks ->
        papanDitutup = false
        // Ekor koma yang dibuang waktu isiannya ditinggal bukan ketikan. Kalau ikut dikirim, "Yakin hapus?" yang baru muncul langsung batal.
        if (kendali.keadaan.run { tempat.nominalTx != null || transaksi?.n?.toString() != teks }) kendali.jalankan(Aksi.KetikNominal(teks))
    }
    var nominalDipegang by remember { mutableStateOf(false) }
    // Tombol mana pun juga menutup papan ketik, seperti di desain.
    fun tekan(k: Ketukan, aksi: Aksi, jenis: Jenis = Jenis.BIASA) {
        // Ketikan sampai ke catatan satu bingkai kemudian. Kalau angka terakhirnya menyusul sesudah Selesai, dia diabaikan dan saldonya salah.
        val teks = sisa.text.toString()
        if (menunggu && nilaiUang(teks.replace(".", "")) != nilaiUang(kendali.keadaan.tempat.sisa)) kendali.jalankan(Aksi.KetikSisa(teks))
        // Nominalnya sesudah itu, karena KetikSisa menutup isian nominal.
        val angka = nominal.text.toString()
        if (nominalDipegang && nilaiUang(angka) != nilaiUang(kendali.keadaan.nominalTulis)) kendali.jalankan(Aksi.KetikNominal(angka))
        if (kendali.tekan(k, aksi, jenis)) fokus.clearFocus()
    }
    val padaTekan: (Ketukan, Aksi) -> Unit = { k, aksi -> tekan(k, aksi) }

    val uangMasuk = LocalUangMasuk.current
    SideEffect { uangMasuk?.catat(kendali.keadaan.tempat.txId, t.status, t.nominal) }
    GerakStatus(t, ukur, kunci)
    GerakDatang(kunci, kendali)

    // Menyentuh yang kosong juga menutup papan ketik.
    Spacer(Modifier.fillMaxSize().pointerInput(fokus) { detectTapGestures { fokus.clearFocus() } })

    fun disentuh(ada: Boolean) { if (ada && kendali.keadaan.tempat.bertanya) kendali.jalankan(Aksi.IsianDisentuh) }
    var tokoDipegang by remember { mutableStateOf(false) }
    var sisaDipegang by remember { mutableStateOf(false) }
    val diAtasPapan = remember(ukur, papanDp) { ukurDiAtasPapan(ukur, papanDp) }
    SaatBerganti(diAtasPapan != null) { kendali.tombolPindah() }
    val tepiAir = diAtasPapan?.bawah(AIR_PAPAN) ?: ukur.bawah(air)
    val ruang = tepiAir - SELA_AIR - letak.isian - TINGGI_ISIAN + if (diAtasPapan != null) letak.palingNaik else 0f
    val saran = t.saran.take((ruang / TINGGI_SARAN).toInt().coerceIn(0, SARAN_MAKS))
    val bawahIsian = letak.isian + TINGGI_ISIAN + saran.size * TINGGI_SARAN
    val naik = animateFloatAsState(
        if (diAtasPapan != null) (bawahIsian + SELA_AIR - tepiAir).coerceIn(0f, letak.palingNaik)
        else naikUntukPapan(if (tokoDipegang || sisaDipegang) bawahIsian else 0f, papanDp / ukur.skala, ukur.tinggi, letak.palingNaik),
        pegasCompose(Gerak.PINDAH, .85f), label = "naik",
    )
    Box(Modifier.fillMaxSize().geserLangsung { IntOffset(0, -naik.value.dp.roundToPx()) }) {
        StikerStatus(t.status, kunci, letak.status)
        val tutupNominal = t.mata.terpilih && (!nominalDipegang || papanDitutup) && !(nominalPulih && kendali.keadaan.tempat.nominalTx != null)
        Nominal(nominal, batal, tutupNominal && nominal.text.isNotEmpty(), letak.harga, { papanDitutup = false }) { ada ->
            nominalDipegang = ada
            papanDitutup = false; nominalPulih = false
            disentuh(ada)
            if (!ada) kendali.jalankan(Aksi.NominalDitinggal)
        }
        KertasIsian(Modifier.di(16f, letak.isian, 380f)) {
            BarisToko(kendali) { ada ->
                tokoDipegang = ada
                disentuh(ada)
                // Air yang tinggi bisa menutupi saran nama toko, jadi daftar yang sedang terbuka ditutup dulu.
                val tempat = kendali.keadaan.tempat
                if (ada && tempat.pilihAkun) kendali.jalankan(Aksi.BukaPilihanAkun) else if (ada && tempat.semuaKelompok) kendali.jalankan(Aksi.BukaSemuaKelompok)
            }
            saran.forEach { s -> key(s.nama) { BarisSaran(s) { tekan(it, s.aksi) } } }
            if (menunggu) BarisSisa(t.ketSisa, sisa, t.mata.terpilih && (!sisaDipegang || papanDitutup) && sisa.text.isNotEmpty(), { papanDitutup = false }) {
                sisaDipegang = it
                papanDitutup = false
                disentuh(it)
            } else BarisWaktu(t)
        }
    }

    TombolBundar(Ikon.KEMBALI, "Kembali, catatannya tetap tersimpan", Modifier.di(16f, ukur.atasAman)) { tekan(it, Aksi.Kembali) }
    // Selalu di kiri, juga sebelum Hapus muncul di pojok kanan: "Yakin hapus?" tidak boleh melebar ke tempat yang baru saja jadi tombol mata.
    TombolMata(t.mata.terpilih, t.mata.sebut, Modifier.di(X_MATA_KIRI, ukur.atasAman)) { tekan(it, t.mata.aksi) }
    val hapus = t.hapus
    if (hapus != null) {
        val yakin = kendali.keadaan.tempat.yakin
        PilPutih(hapus, "hapus", Modifier.align(Alignment.TopEnd).padding(top = ukur.atasAman.dp, end = 16.dp), merah = yakin) { tekan(it, Aksi.Hapus, Jenis.HAPUS) }
        SaatBerganti(yakin) { adegan.denyut("hapus", .86f, .36f, .38f) }
    }

    if (diAtasPapan == null) {
        KacaAkun(t, ukur.bawah(air + 24f), padaTekan)
        val tanya = t.tanya
        val atasTengah = ukur.bawah(air + 34f + tinggiAkun(t))
        if (tanya != null) Pertanyaan(tanya, atasTengah, padaTekan) else if (t.adaKelompok) PilihanKelompok(t, atasTengah, padaTekan)
    }

    val y = (diAtasPapan ?: ukur).bawah(823f)
    TombolKaca(
        t.kiri.nama, "kiri", Modifier.di(16f, y, if (menunggu) 112f else 148f, 60f), lensa = if (menunggu) Lensa.TOMBOL_KIRI else Lensa.TOMBOL_KIRI_LEBAR,
    ) { tekan(it, t.kiri.aksi) }
    TombolUtama(
        t.utama.label, if (menunggu) Modifier.di(136f, y, 260f, 60f) else Modifier.di(172f, y, 224f, 60f),
        ikon = if (menunggu && !t.utama.mati) Ikon.CENTANG else null, aktif = !t.utama.mati,
    ) { tekan(it, t.aksiUtama) }
}

// ---- di atas kertas

/** Stiker status. Alasnya kertas Menunggu dari Beranda dan Samakan yang mengecil; tulisannya di dalam, jadi ikut miring dan berayun. */
@Composable
private fun StikerStatus(status: Status, kunci: String, atas: Float) {
    val w = LocalWarna.current
    val adegan = LocalAdegan.current
    val selesai = status == Status.SELESAI
    val beres = animateFloatAsState(if (selesai) 1f else 0f, tween(300), label = "status")
    val muncul = remember(status) { Animatable(if (adegan.sudahTampil) 0f else 1f) }
    LaunchedEffect(muncul) { muncul.animateTo(1f, tween(200, delayMillis = 45)) }
    Box(Modifier.di(0f, atas, 412f), Alignment.TopCenter) {
        Row(
            Modifier.benda(kunci, Masuk.GANTUNG, UkuranBenda.BENTUK, tunda = .08f, miring = if (status == Status.MENUNGGU) -3f else 0f, hanyut = false)
                .alas(11f, BayanganAlas.TIDAK_ADA) { campurWarna(w.stiker, w.bola, beres.value) }
                .padding(13.dp, 5.dp, 13.dp, 6.dp).semantics(mergeDescendants = true) { heading() }.pudarLapis { muncul.value },
            Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
        ) {
            val warna = { campurWarna(w.stikerTeks, w.bolaTeks, beres.value) }
            Tulisan(status.nama, Gaya.STIKER_STATUS, warna = warna)
            if (selesai) GambarIkon(Ikon.CENTANG, tebal = 2.6f, warna = warna)
        }
    }
}

private val Keadaan.nominalTulis get() = tempat.nominalTx ?: transaksi?.n?.toString().orEmpty()

/**
 * Nominal yang bisa dibetulkan. Baru masuk catatan sesudah isiannya ditinggal. [samar] = disembunyikan, jadi yang tampil buramnya;
 * [padaBuka] dipanggil kalau dia dibuka lewat pembaca layar.
 */
@Composable
private fun Nominal(isi: TextFieldState, batal: Boolean, samar: Boolean, atas: Float, padaBuka: () -> Unit, padaFokus: (Boolean) -> Unit) {
    val w = LocalWarna.current
    val fokus = LocalFocusManager.current
    val tulis = if (samar) SAMAR else tampilUang(isi.text.toString()).ifEmpty { "0" }
    val ukuran = ukuranAngka(tulis, 316f, 64f)
    // CSS menaruh rapatnya huruf di kanan tiap huruf, jadi tulisannya setengah rapat lebih ke kanan daripada di Android.
    val kiri = 36f + ukuran * .025f
    val isian = remember { FocusRequester() }
    val papan = LocalSoftwareKeyboardController.current
    Isian(
        isi, "", "Nominal, bisa dibetulkan",
        Modifier.di(kiri, atas, 340f, 76f)
            .pantauFokus { ada ->
                padaFokus(ada)
                if (!ada && ',' in isi.text) isi.setTextAndPlaceCursorAtEnd(isi.text.toString().substringBefore(','))
            }
            .focusRequester(isian)
            .benda("nominal", ukuran = UkuranBenda.TETAP, skalaAwal = .8f, hanyut = false)
            .isianSamar(samar, "Nominal disembunyikan, bisa dibetulkan", hurufAngkaBesar(ukuran, 76f), .5f, { padaBuka(); isian.requestFocus(); papan?.show() }) { if (batal) w.redup else w.teks }
            .then(
                if (batal) Modifier.sewarna { w.redup }.drawBehind {
                    // Garis coret Android lebih rendah, lebih tipis, dan lebih panjang daripada di gaya.css. Warnanya diganti sewarna.
                    if (isi.text.isEmpty()) return@drawBehind
                    val panjang = (lebarAngka(tulis) * ukuran + 4f) * density
                    val awal = Offset((size.width - panjang) / 2 - ukuran * .025f * density, (36f + 3f * ukuran / 64f) * density)
                    drawRect(Color.Black, awal, Size(panjang, 4f * density))
                } else Modifier,
            ),
        angka = true, rata = TextAlign.Center, gaya = huruf(ukuran, 700, -.05f, 76f, angka = true), padaBeres = { fokus.clearFocus() },
    )
    if (isi.text.isEmpty()) Box(Modifier.di(kiri, atas, 340f, 76f).clearAndSetSemantics {}, Alignment.Center) {
        Tulisan("0", hurufAngkaBesar(ukuran, 76f)) { w.redup.pudar(.6f) }
    }
    val pensil = 206f + ceil(lebarAngka(tulis) * ukuran + 10f) / 2 + 6f
    Box(Modifier.geserLangsung { IntOffset(pensil.dp.roundToPx(), (atas + 30f).dp.roundToPx()) }) {
        GambarIkon(Ikon.PENSIL, Modifier.benda(masuk = Masuk.KABUR)) { w.redup }
    }
}

/**
 * Seperti IsianPutih, tetapi tiap barisnya benda sendiri: waktu saran nama toko muncul, baris di bawahnya menyusul dan
 * tulisan yang sedang diketik tidak ikut tertarik.
 */
@Composable
private fun KertasIsian(modifier: Modifier, isi: @Composable () -> Unit) {
    val w = LocalWarna.current
    Box(modifier) {
        Spacer(Modifier.matchParentSize().benda("kartu", Masuk.BAWAH, UkuranBenda.BENTUK).alas(28f) { w.benda })
        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) { isi() }
    }
}

@Composable
private fun Modifier.barisKertas(): Modifier = benda(masuk = Masuk.KABUR, ukuran = UkuranBenda.TETAP, numpang = "kartu", sisi = Sisi.KIRI_ATAS)

@Composable
private fun BarisToko(kendali: Kendali, padaFokus: (Boolean) -> Unit) {
    val fokus = LocalFocusManager.current
    val isi = ingatIsian(nilai = { kendali.keadaan.transaksi?.toko.orEmpty() }) { kendali.jalankan(Aksi.KetikToko(it)) }
    BarisPutih(Modifier.barisKertas()) {
        Isian(isi, "Nama toko, boleh kosong", "Nama toko", Modifier.weight(1f).height(48.dp).pantauFokus(padaFokus), maks = MAKS_TOKO, padaBeres = { fokus.clearFocus() })
    }
}

@Composable
private fun BarisSaran(s: TampilSaran, padaKetuk: (Ketukan) -> Unit) {
    val w = LocalWarna.current
    val tekan = ingatTekan(.97f)
    Row(
        Modifier.padding(start = 10.dp, end = 10.dp, bottom = 4.dp).fillMaxWidth().height(44.dp).ketuk(tekan, padaKetuk = padaKetuk)
            .benda(masuk = Masuk.ATAS, ukuran = UkuranBenda.TETAP, numpang = "kartu", sisi = Sisi.KIRI_ATAS, tekan = tekan)
            .drawBehind { drawRoundRect(w.latar, cornerRadius = CornerRadius(14 * density)) }.padding(start = 10.dp, end = 14.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Tulisan(s.nama, SARAN, Modifier.weight(1f)) { w.teks }
        Tulisan(s.kelompok, SARAN_KELOMPOK) { w.redup }
    }
}

@Composable
private fun BarisSisa(ket: String, isi: TextFieldState, samar: Boolean, padaBuka: () -> Unit, padaFokus: (Boolean) -> Unit) {
    val w = LocalWarna.current
    val fokus = LocalFocusManager.current
    val isian = remember { FocusRequester() }
    val papan = LocalSoftwareKeyboardController.current
    BarisPutih(Modifier.barisKertas(), garis = true) {
        // Menekan labelnya sama dengan menekan isiannya.
        Column(Modifier.weight(1f).pointerInput(isian) { detectTapGestures { isian.requestFocus() } }) {
            Tulisan("Sisa saldo sekarang", Gaya.ISIAN_LABEL) { w.teks }
            TulisanUang(ket, Gaya.ISIAN_KET, baris = 2) { w.redup }
        }
        // Isiannya rata kanan. Lebarnya 108, bukan 124, supaya keterangan terpanjang (217) muat sebaris; di desain dia turun ke baris kedua.
        Spacer(Modifier.width(10.dp))
        Isian(
            isi, "ketik di sini", "Sisa saldo sekarang",
            Modifier.width(108.dp).height(48.dp).focusRequester(isian).pantauFokus(padaFokus)
                .isianSamar(samar, "Sisa saldo sekarang, disembunyikan", Gaya.ISIAN, 1f, { padaBuka(); isian.requestFocus(); papan?.show() }) { w.teks },
            angka = true, bolehNol = true, rata = TextAlign.End, padaBeres = { fokus.clearFocus() },
        )
    }
}

/** Tahap 1: jamnya cuma ditampilkan, tanpa panah dan tidak bisa ditekan. */
@Composable
private fun BarisWaktu(t: TampilTransaksi) {
    val w = LocalWarna.current
    BarisPutih(
        Modifier.barisKertas().clearAndSetSemantics { contentDescription = if (t.ketWaktu.isEmpty()) t.sebutWaktu else t.sebutWaktu + ", " + sebutSamar(t.ketWaktu) },
        garis = true,
    ) {
        Column(Modifier.weight(1f)) {
            Tulisan(t.labelWaktu.orEmpty(), Gaya.ISIAN_LABEL) { w.teks }
            if (t.ketWaktu.isNotEmpty()) TulisanUang(t.ketWaktu, Gaya.ISIAN_KET) { w.redup }
        }
        Spacer(Modifier.width(8.dp))
        Tulisan(t.waktu, WAKTU) { w.teks }
    }
}

// ---- di atas air

/** Kaca akun. Waktu akunnya diganti, kaca dan titiknya tetap yang sama; cuma tulisannya yang berganti. */
@Composable
private fun KacaAkun(t: TampilTransaksi, atas: Float, padaTekan: (Ketukan, Aksi) -> Unit) {
    val w = LocalWarna.current
    val adegan = LocalAdegan.current
    val id = t.akun.id
    val kaca = "ubin-$id"
    val buka = t.pilihanAkun != null
    val tekan = ingatTekan(1.025f)
    val putar = animateFloatAsState(if (buka) 180f else 0f, tween(400, easing = PUTAR_PANAH), label = "buka")
    val baru = remember { booleanArrayOf(true) }
    val jeda = if (baru[0]) .19f else .045f // sesudah saldo lamanya mendarat
    SideEffect { baru[0] = false }
    // Tiap baris pilihan menunggu kacanya cukup tinggi untuk memuatnya (kapanTinggi di gerak.js), supaya tidak lewat di atas pilihan kelompok.
    var baris by remember { mutableIntStateOf(if (buka) 2 else 0) }
    LaunchedEffect(buka) {
        if (!buka) baris = 0
        while (buka && baris < 2) { if (adegan.hidup) delay(95); baris++ }
    }
    Box(Modifier.di(16f, atas, 380f, tinggiAkun(t))) {
        val lensa = if (buka) Lensa(19f, 28f, .13f) else if (t.kelompokLain != null) Lensa(13f, 25f, .1f) else if (t.status == Status.DIBATALKAN) Lensa(13f, 20f, .04f) else Lensa(13f, 23f, .04f)
        Spacer(
            Modifier.fillMaxSize()
                .benda(kaca, ukuran = UkuranBenda.BENTUK, lentur = 1f, skalaAwal = .6f, redamMuncul = Gerak.MUNCUL_REDAM_LEBAR, redamUkuran = .61f, tekan = tekan)
                .kaca(26f, lensa),
        )
        Box(Modifier.di(0f, 0f, 380f, 72f).ketuk(tekan, keadaan = if (buka) "terbuka" else "tertutup") { padaTekan(it, Aksi.BukaPilihanAkun) }) {
            TitikAkun(id, Modifier.di(22f, 18f).benda("noda-$id", skalaAwal = 2.3f, redamMuncul = .44f, numpang = kaca, sisi = Sisi.KIRI_ATAS)) { w.diatas }
            key(id) {
                Tulisan(t.akun.nama, Gaya.NAMA, Modifier.di(43f, 13f).benda("nama-$id", Masuk.KABUR, numpang = kaca, sisi = Sisi.KIRI_ATAS, huruf = 17f)) { w.diatas }
                Row(Modifier.di(22f, 37f), Arrangement.spacedBy(4.5.dp)) {
                    val dulu = t.saldoDulu
                    if (dulu != null) {
                        AngkaGulir(
                            dulu, SALDO, Modifier.benda("saldo-$id", Masuk.KABUR, numpang = kaca, sisi = Sisi.KIRI_ATAS, huruf = 15f),
                            kunci = "saldo-$id", rata = RataAngka.KIRI,
                        ) { w.diatas }
                        Tulisan("jadi", SALDO, Modifier.benda(masuk = Masuk.KABUR, tunda = jeda, numpang = kaca, sisi = Sisi.KIRI_ATAS, huruf = 15f)) { w.diatas }
                    }
                    key(t.saldo) {
                        TulisanUang(t.saldo, SALDO_TEBAL, Modifier.benda(masuk = Masuk.KABUR, tunda = jeda, numpang = kaca, sisi = Sisi.KIRI_ATAS, huruf = 15f)) { w.diatas }
                    }
                }
            }
            GambarIkon(
                Ikon.BAWAH, Modifier.di(340f, 26f).benda(masuk = Masuk.KABUR, numpang = kaca, sisi = Sisi.KANAN_ATAS).graphicsLayer { rotationZ = putar.value },
            ) { w.diatas }
        }
        t.pilihanAkun?.forEachIndexed { i, p ->
            if (i / 3 < baris) key(p.aksi) {
                TombolPilihan(p.nama, p.terpilih, Modifier.di(14f + i % 3 * 120, 74f + i / 3 * 54, 112f), noda = (p.aksi as? Aksi.PilihAkun)?.akun?.id, padding = 6f, numpang = kaca, sisi = Sisi.KIRI_ATAS) { padaTekan(it, p.aksi) }
            }
        }
    }
}

@Composable
private fun PilihanKelompok(t: TampilTransaksi, atas: Float, padaTekan: (Ketukan, Aksi) -> Unit) {
    val w = LocalWarna.current
    Box(Modifier.di(16f, atas, 380f)) {
        Row(Modifier.fillMaxWidth().height(46.dp).padding(start = 6.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            key(t.ketKelompok) {
                Tulisan(t.ketKelompok, JUDUL_KELOMPOK, Modifier.weight(1f).benda(masuk = Masuk.KABUR).semantics { heading() }, baris = 2) { w.diatas }
            }
            TombolPilihan(t.semua.nama, t.semua.terpilih) { padaTekan(it, t.semua.aksi) }
        }
        DeretPas(Modifier.di(0f, 54f, 380f)) {
            t.kelompokUtama.forEach { p -> key(p.aksi) { TombolPilihan(p.nama, p.terpilih) { padaTekan(it, p.aksi) } } }
        }
        t.kelompokLain?.forEachIndexed { i, p ->
            key(p.aksi) { TombolPilihan(p.nama, p.terpilih, Modifier.di(i % 2 * 194f, 108f + i / 2 * 54, 186f)) { padaTekan(it, p.aksi) } }
        }
    }
}

/** Deret selebar layar: tiap tombol selebar tulisannya, lalu sisanya dibagi rata (flex: 1 1 auto). */
@Composable
private fun DeretPas(modifier: Modifier, isi: @Composable () -> Unit) = Layout(isi, modifier) { anak, batas ->
    val sela = 8.dp.roundToPx()
    val pas = anak.map { it.maxIntrinsicWidth(Constraints.Infinity) }
    val lebih = max(0, batas.maxWidth - pas.sum() - sela * (anak.size - 1)) / anak.size
    val jadi = anak.mapIndexed { i, m -> m.measure(Constraints.fixedWidth(pas[i] + lebih)) }
    layout(batas.maxWidth, jadi.maxOf { it.height }) {
        var x = 0
        jadi.forEach { it.place(x, 0); x += it.width + sela }
    }
}

/** F2.15, bentuknya dari .ragu di layar Periksa. Satu tombol per celah; sampai empat kelihatan semua, lebih dari itu digulir. */
@Composable
private fun Pertanyaan(q: TampilTanya, atas: Float, padaTekan: (Ketukan, Aksi) -> Unit) {
    val w = LocalWarna.current
    Column(Modifier.di(16f, atas, 380f)) {
        Box(Modifier.height(tinggiKalimat(q).dp).padding(start = 6.dp, end = 6.dp, bottom = 6.dp), Alignment.BottomStart) {
            Tulisan(q.kalimat, TANYA, Modifier.benda(masuk = Masuk.KABUR).semantics { liveRegion = LiveRegionMode.Polite }, baris = barisKalimat(q)) { w.diatas }
        }
        if (q.pilihan.size <= 3) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            q.pilihan.forEach { p -> key(p.aksi) { TombolPilihan(p.nama, p.terpilih, Modifier.weight(1f), padding = 4f, sebutan = p.sebut) { padaTekan(it, p.aksi) } } }
        } else {
            val gulir = q.pilihan.size > 4
            val daftar = if (gulir) Modifier.height(TANYA_TERGULIR.dp).pudarBawah().verticalScroll(rememberScrollState()).padding(bottom = 24.dp) else Modifier
            Column(daftar, Arrangement.spacedBy(8.dp)) {
                q.pilihan.chunked(2).forEach { baris ->
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                        baris.forEach { p -> key(p.aksi) { JawabanRapat(p, Modifier.weight(1f), !gulir) { padaTekan(it, p.aksi) } } }
                    }
                }
            }
        }
    }
}

/** Pilihan yang tulisannya boleh dua baris, misalnya "28 Des 14.20 sampai 29 Des 10.00" (.opsi.rapat). */
@Composable
private fun JawabanRapat(p: IsiPilihan, modifier: Modifier, sisa: Boolean, padaKetuk: (Ketukan) -> Unit) {
    val w = LocalWarna.current
    val tekan = ingatTekan()
    Box(
        modifier.height(46.dp).ketuk(tekan, p.sebut, terpilih = p.terpilih, padaKetuk = padaKetuk).benda(skalaAwal = .7f, hanyut = false, sisa = sisa, tekan = tekan)
            .alas(16f, BayanganAlas.TIDAK_ADA, { w.garisKecil }) { w.tenang }.padding(horizontal = 8.dp),
        Alignment.Center,
    ) { Tulisan(p.nama, PILIHAN_RAPAT, baris = 2) { w.diatas } }
}

// ---- gerak

private class NilaiLalu<T>(var isi: T)

/** Jalan sekali tiap [nilai] berganti, bukan waktu pertama tampil. */
@Composable
private fun <T> SaatBerganti(nilai: T, lakukan: suspend (dulu: T) -> Unit) {
    val lalu = remember { NilaiLalu(nilai) }
    LaunchedEffect(nilai) {
        val dulu = lalu.isi
        lalu.isi = nilai
        if (dulu != nilai) lakukan(dulu)
    }
}

/** Selesai, Batalkan, dan membolak-baliknya. Gelombangnya berangkat dari tombol yang ditekan. */
@Composable
private fun GerakStatus(t: TampilTransaksi, ukur: Ukur, kunci: String) {
    val adegan = LocalAdegan.current
    val w = LocalWarna.current
    SaatBerganti(t.tanya != null) { if (!it) adegan.air.gelombang(adegan.sumberX, adegan.sumberY, 9f, 860f, 46f, .34f) }
    SaatBerganti(t.status) { dulu ->
        val air = adegan.air
        when (t.status) {
            Status.SELESAI -> {
                air.selesai(adegan.sumberX, adegan.sumberY)
                adegan.ayun(kunci, if (dulu == Status.MENUNGGU) -3f else 0f, 190f, .5f)
                adegan.denyut(kunci, 1.16f)
            }
            Status.DIBATALKAN -> {
                air.batalkan(paletUntuk(w.palet.gelap, batal = false).panel)
                if (adegan.hidup) adegan.cari(kunci)?.let { it.y.v += 260f; it.y.ke(0f, .46f, .4f) }
                adegan.ayun(kunci, -3f, 70f, .6f, .34f)
                delay(360)
                air.gelombang(266f, ukur.bawah(853f), 8f, 420f, 36f, .3f)
            }
            Status.MENUNGGU -> Unit
        }
    }
}

/** Layarnya baru dibuka: stikernya masih terayun dari tempat lamanya, dan nominalnya keluar dari kertas atau dari baris yang ditekan. */
@Composable
private fun GerakDatang(kunci: String, kendali: Kendali) {
    val adegan = LocalAdegan.current
    // Dibaca waktu menyusun: benda dari layar lama masih di letak lamanya.
    val kertas = remember { adegan.cari(kunci) }
    val asal = remember {
        when {
            kertas != null -> AsalNominal(kertas.tengahX - kertas.lebarKini / 2 + 96f, kertas.tengahY - kertas.tinggiKini / 2 + 17f, .34f)
            kendali.keadaan.tempat.asal.lastOrNull()?.layar == Layar.AKUN && SystemClock.uptimeMillis() - adegan.sumberPada < 700 -> AsalNominal(320f, adegan.sumberY, .3f)
            else -> null
        }
    }
    LaunchedEffect(Unit) {
        if (!adegan.hidup || !adegan.sudahTampil) return@LaunchedEffect
        withFrameNanos {} // sesudah tata letaknya jadi
        if (kertas != null) adegan.ayun(kunci, 4f)
        val b = adegan.cari("nominal")
        if (asal != null && b != null && b.pudar.x < .1f) {
            val tunda = max(0f, b.pudar.tunda)
            b.x.x = asal.x - b.cx; b.y.x = asal.y - b.cy
            val redam = kenyal(hypot(b.x.x, b.y.x))
            b.x.ke(0f, .5f, redam, tunda); b.y.ke(0f, .5f, redam, tunda)
            b.tekan.x = asal.kecil; b.tekan.ke(1f, .5f, .82f, tunda)
            b.pudar.ke(1f, .16f, 1f, tunda)
            adegan.gerakkan(b)
        }
    }
}

private class AsalNominal(val x: Float, val y: Float, val kecil: Float)

// ---- alat kecil

/** Dipanggil hanya kalau fokusnya benar-benar berganti. */
@Composable
private fun Modifier.pantauFokus(padaBerganti: (Boolean) -> Unit): Modifier {
    val tadi = remember { booleanArrayOf(false) }
    return onFocusChanged {
        if (it.hasFocus != tadi[0]) { tadi[0] = it.hasFocus; padaBerganti(it.hasFocus) }
    }
}

/** Digeser di fase layout dan tanpa pegas: bagi benda di dalamnya sama dengan digulir. */
private fun Modifier.geserLangsung(sejauh: Density.() -> IntOffset): Modifier = layout { anak, batas ->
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

private fun Modifier.pudarBawah(): Modifier = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
    drawContent()
    drawRect(Brush.verticalGradient(listOf(Color.Black, Color.Transparent), size.height - 22 * density, size.height), blendMode = BlendMode.DstIn)
}
