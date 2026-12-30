package id.pribadi.catatuang.layar

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.text.input.TextFieldState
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import id.pribadi.catatuang.inti.sebutSamar
import id.pribadi.catatuang.Kendali
import id.pribadi.catatuang.inti.Aksi
import id.pribadi.catatuang.inti.Keadaan
import id.pribadi.catatuang.inti.MAKS_TOKO
import id.pribadi.catatuang.inti.Status
import id.pribadi.catatuang.inti.TampilSaran
import id.pribadi.catatuang.inti.TampilTransaksi
import id.pribadi.catatuang.inti.nilaiUang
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
import id.pribadi.catatuang.rupa.ingatTekan
import id.pribadi.catatuang.rupa.kaca
import id.pribadi.catatuang.rupa.ketuk
import id.pribadi.catatuang.rupa.paletUntuk
import id.pribadi.catatuang.rupa.pegasCompose
import id.pribadi.catatuang.rupa.pudarLapis
import kotlin.math.max
import kotlinx.coroutines.delay
import id.pribadi.catatuang.inti.Ketukan as Jenis
import id.pribadi.catatuang.rupa.Pilihan as TombolPilihan

// Yang diketik di atas kertas, yang ditekan di atas air. Angka letaknya dari nilai.js dan gaya.css.

private val SALDO = huruf(15f, 500, -.01f, 19f, angka = true)
private val SALDO_TEBAL = huruf(15f, 600, -.01f, 19f, angka = true)
private val JUDUL_KELOMPOK = huruf(15f, 600, -.015f, 19f)
private val SARAN = huruf(16f, 500, -.015f)
private val SARAN_KELOMPOK = huruf(14f, 400, -.017f)
private val WAKTU = huruf(16f, 500, -.015f)

private const val TINGGI_ISIAN = 124f
private const val TINGGI_SARAN = 48f
private const val AIR_BIASA = 567f // puncak ombak belakang waktu airnya di 589: kelompok kelihatan, tidak ada daftar yang dibuka
private const val SARAN_MAKS = 3

// ---- letak

private fun tinggiAkun(t: TampilTransaksi) = if (t.pilihanAkun != null) 184f else 72f

private fun tinggiTengah(t: TampilTransaksi): Float {
    val tanya = t.tanya
    return when {
        tanya != null -> tinggiTanya(tanya)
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

/** Lihat [ukurDiAtasPapan]. Kaca akun dan kelompoknya baru muncul lagi sesudah papan ketiknya ditutup. */
internal fun ukurDiAtasPapan(ukur: Ukur, papanDp: Float): Ukur? = ukurDiAtasPapan(ukur, papanDp, LetakIsi(ukur).run { isian + TINGGI_ISIAN - palingNaik })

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
    val toko = ingatIsian(nilai = { kendali.keadaan.transaksi?.toko.orEmpty() }) { kendali.jalankan(Aksi.KetikToko(it)) }
    var nominalDipegang by remember { mutableStateOf(false) }
    // Tombol mana pun juga menutup papan ketik, seperti di desain.
    fun tekan(k: Ketukan, aksi: Aksi, jenis: Jenis = Jenis.BIASA) {
        // Ketikan sampai ke catatan satu bingkai kemudian. Kalau angka terakhirnya menyusul sesudah Selesai, dia diabaikan dan saldonya salah.
        val teks = sisa.text.toString()
        if (menunggu && nilaiUang(teks.replace(".", "")) != nilaiUang(kendali.keadaan.tempat.sisa)) kendali.jalankan(Aksi.KetikSisa(teks))
        // Begitu juga huruf terakhir nama tokonya, kalau tombolnya membuka layar lain.
        val nama = toko.text.toString()
        if (nama != kendali.keadaan.transaksi?.toko.orEmpty()) kendali.jalankan(Aksi.KetikToko(nama))
        // Nominalnya sesudah itu, karena ketikan di isian lain menutup isian nominal.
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
        // Baru masuk catatan sesudah isiannya ditinggal.
        IsianNominal(nominal, "Nominal, bisa dibetulkan", letak.harga, tutupNominal && nominal.text.isNotEmpty(), { papanDitutup = false }, batal = batal) { ada ->
            nominalDipegang = ada
            papanDitutup = false; nominalPulih = false
            disentuh(ada)
            if (!ada) kendali.jalankan(Aksi.NominalDitinggal)
        }
        KertasIsian(Modifier.di(16f, letak.isian, 380f)) {
            BarisToko(toko) { ada ->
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
            } else BarisWaktu(t) { tekan(it, Aksi.Betulkan) }
        }
    }

    TombolBundar(Ikon.KEMBALI, "Kembali, catatannya tetap tersimpan", Modifier.di(16f, ukur.atasAman)) { tekan(it, Aksi.Kembali) }
    // Selalu di kiri, juga sebelum Hapus muncul di pojok kanan: "Yakin hapus?" tidak boleh melebar ke tempat yang baru saja jadi tombol mata.
    TombolMata(t.mata.terpilih, t.mata.sebut, Modifier.di(X_MATA_KIRI, ukur.atasAman)) { tekan(it, t.mata.aksi) }
    t.hapus?.let { TombolHapus(it, kendali.keadaan.tempat.yakin, ukur.atasAman) { k -> tekan(k, Aksi.Hapus, Jenis.HAPUS) } }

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

@Composable
private fun BarisToko(isi: TextFieldState, padaFokus: (Boolean) -> Unit) {
    val fokus = LocalFocusManager.current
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

/** Jamnya. Ditekan = membetulkan waktu dan jenisnya di layar Catat. */
@Composable
private fun BarisWaktu(t: TampilTransaksi, padaKetuk: (Ketukan) -> Unit) {
    val w = LocalWarna.current
    val tekan = ingatTekan(.97f)
    val sebut = if (t.ketWaktu.isEmpty()) t.sebutWaktu else t.sebutWaktu + ", " + sebutSamar(t.ketWaktu)
    BarisPutih(Modifier.ketuk(tekan, sebut, padaKetuk = padaKetuk).barisKertas(tekan), garis = true, kanan = 12f) {
        Column(Modifier.weight(1f)) {
            Tulisan(t.labelWaktu.orEmpty(), Gaya.ISIAN_LABEL) { w.teks }
            if (t.ketWaktu.isNotEmpty()) TulisanUang(t.ketWaktu, Gaya.ISIAN_KET) { w.redup }
        }
        Spacer(Modifier.width(8.dp))
        Tulisan(t.waktu, WAKTU) { w.teks }
        Spacer(Modifier.width(8.dp))
        GambarIkon(Ikon.KANAN) { w.redup }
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
            val letak = petak(i, SUSUNAN_KELOMPOK_LAIN, 380f)
            key(p.aksi) { TombolPilihan(p.nama, p.terpilih, Modifier.di(letak.x, 108f + letak.y, letak.lebar)) { padaTekan(it, p.aksi) } }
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

// ---- gerak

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
        if (kertas != null) AsalNominal(kertas.tengahX - kertas.lebarKini / 2 + 96f, kertas.tengahY - kertas.tinggiKini / 2 + 17f, .34f)
        else asalDariRincian(kendali.keadaan, adegan)
    }
    NominalDatang(asal)
    LaunchedEffect(Unit) {
        if (!adegan.hidup || !adegan.sudahTampil) return@LaunchedEffect
        withFrameNanos {} // sesudah tata letaknya jadi
        if (kertas != null) adegan.ayun(kunci, 4f)
    }
}
