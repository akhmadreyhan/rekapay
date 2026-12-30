package id.pribadi.catatuang.layar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.pribadi.catatuang.inti.SAMAR
import id.pribadi.catatuang.Kendali
import id.pribadi.catatuang.inti.Akun
import id.pribadi.catatuang.inti.Aksi
import id.pribadi.catatuang.inti.Layar
import id.pribadi.catatuang.inti.Sapaan
import id.pribadi.catatuang.inti.Tampil
import id.pribadi.catatuang.inti.TampilAkun
import id.pribadi.catatuang.inti.TampilBeranda
import id.pribadi.catatuang.inti.TampilKartu
import id.pribadi.catatuang.inti.TampilMenunggu
import id.pribadi.catatuang.inti.TampilSamakan
import id.pribadi.catatuang.rupa.Adegan
import id.pribadi.catatuang.rupa.AngkaGulir
import id.pribadi.catatuang.rupa.BentukKartu
import id.pribadi.catatuang.rupa.GambarIkon
import id.pribadi.catatuang.rupa.Gaya
import id.pribadi.catatuang.rupa.Gerak
import id.pribadi.catatuang.rupa.Ikon
import id.pribadi.catatuang.rupa.KartuAkun
import id.pribadi.catatuang.rupa.Ketukan
import id.pribadi.catatuang.rupa.LEBAR_KANVAS
import id.pribadi.catatuang.rupa.LetakAir
import id.pribadi.catatuang.rupa.LocalAdegan
import id.pribadi.catatuang.rupa.LocalWarna
import id.pribadi.catatuang.rupa.Masuk
import id.pribadi.catatuang.rupa.MataKecil
import id.pribadi.catatuang.rupa.RataAngka
import id.pribadi.catatuang.rupa.Stiker
import id.pribadi.catatuang.rupa.Susul
import id.pribadi.catatuang.rupa.SusunanBeranda
import id.pribadi.catatuang.rupa.TombolKaca
import id.pribadi.catatuang.rupa.TombolUtama
import id.pribadi.catatuang.rupa.Tulisan
import id.pribadi.catatuang.rupa.Ukur
import id.pribadi.catatuang.rupa.UkuranBenda
import id.pribadi.catatuang.rupa.air
import id.pribadi.catatuang.rupa.alas
import id.pribadi.catatuang.rupa.benda
import id.pribadi.catatuang.rupa.di
import id.pribadi.catatuang.rupa.huruf
import id.pribadi.catatuang.rupa.hurufAngkaBesar
import id.pribadi.catatuang.rupa.ingatTekan
import id.pribadi.catatuang.rupa.ketuk
import id.pribadi.catatuang.rupa.susulKartuNaik
import id.pribadi.catatuang.rupa.susulKartuTurun
import id.pribadi.catatuang.rupa.ukuranAngka
import kotlin.math.max
import kotlinx.coroutines.delay

internal fun airBeranda(t: TampilBeranda, ukur: Ukur): LetakAir = ukur.air(if (t.hariIniKeluar == null) 791f else 704f)

@Composable
private fun ingatSusunan(t: TampilBeranda, ukur: Ukur): SusunanBeranda {
    val banyak = t.menunggu.size
    val adaKeluar = t.hariIniKeluar != null
    return remember(ukur, banyak, adaKeluar) { ukur.beranda(banyak, adaKeluar) }
}

// ---- tumpukan kartu

private const val ATAS_PEGANG = 108f
private const val TINGGI_BUKA = 140f
private const val TINGGI_PEGANG = 66f
private const val JARAK_TERSEMPIT = 41f
private const val KELUAR_LAYAR = 430f

/** Yang perlu diingat dari susunan kartu sebelumnya. */
private class IngatDek(private var layar: Layar, private var dipegang: Akun?) {
    var dari = layar
        private set

    /** Yang dipegang di layar sebelumnya. */
    var dulu: Akun? = null
        private set

    /** Kartu yang baru diganti selagi saldo awal diisi berurutan. Sedang bergeser keluar ke kiri. */
    var keluar by mutableStateOf<Akun?>(null)

    /** Isi yang terakhir kelihatan di tiap kartu, dan di kepala Rincian akun. */
    val isi = HashMap<Akun, TampilKartu>()
    var kepala: TampilAkun? = null

    fun catat(kini: Layar, pegang: Akun?, bergerak: Boolean) {
        if (kini != layar) {
            dari = layar; dulu = dipegang; keluar = null
            layar = kini
        } else if (pegang != dipegang) keluar = if (bergerak && pegang != null) dipegang else null
        dipegang = pegang
    }

    fun susul(i: Int, akun: Akun, pegang: Boolean): Susul = when {
        keluar != null -> Susul(Gerak.KARTU_TURUN, Gerak.KARTU_TURUN_REDAM, .05f) // cukup sampai diambil alih [gantiKartu]
        pegang -> Susul(goyang = 13f)
        layar == Layar.BERANDA && akun == dulu -> Susul(goyang = 12f)
        layar == Layar.BERANDA -> susulKartuNaik(i).let { if (dari == Layar.KENALAN) it.copy(tunda = it.tunda + .05f) else it } // airnya turun dulu
        dari == Layar.BERANDA -> susulKartuTurun(i)
        else -> Susul(Gerak.KARTU_TURUN, Gerak.KARTU_TURUN_REDAM)
    }
}

/** Enam kartu akun, di belakang air dan tetap ada di semua layar. Yang sedang dibuka naik jadi kepala Rincian akun atau Samakan. */
@Composable
internal fun BoxScope.DekAkun(layar: Layar, t: TampilBeranda, akun: TampilAkun?, samakan: TampilSamakan?, letak: LetakAir, ukur: Ukur, kendali: Kendali, adaPembuka: Boolean = false) {
    val adegan = LocalAdegan.current
    val s = ingatSusunan(t, ukur)
    // App dibuka langsung di Beranda tanpa [Pembuka]: kartunya muncul dari air, seperti pembuka() di gerak.js.
    var terbit by remember { mutableStateOf(layar != Layar.BERANDA || !adegan.hidup || adaPembuka) }
    LaunchedEffect(adegan) {
        if (!terbit) {
            withFrameNanos {} // sesudah tampilan pertama, sama dengan Panggung
            adegan.air.gelombang(206f, ukur.bawah(760f), 14f, 760f, 54f, .44f)
            adegan.air.alir(1)
            terbit = true
        }
    }
    val berdiri = layar == Layar.BERANDA && terbit
    val pegang = akun?.akun ?: samakan?.akun
    val ingat = remember { IngatDek(layar, pegang) }
    ingat.catat(layar, pegang, adegan.hidup)
    if (akun != null) ingat.kepala = akun

    val atasPegang = ukur.atas(ATAS_PEGANG)
    val jarak = if (berdiri) s.jarakKartu else max(s.jarakKartu, JARAK_TERSEMPIT)
    // Lembaran Kenalan lebih tinggi daripada di Beranda. Kartunya menunggu di bawah garis air Beranda, jadi waktu airnya turun kartunya muncul dari air.
    val dasar = if (layar == Layar.KENALAN) max(letak.atas, s.air) else letak.atas

    t.kartu.forEachIndexed { i, kini ->
        key(kini.akun) {
            val dipegang = kini.akun == pegang
            val keluar = kini.akun == ingat.keluar
            // Selagi tenggelam isinya tetap yang terakhir kelihatan, jadi saldo yang berubah di Transaksi baru bergulir waktu Beranda dibuka.
            // Yang baru disembunyikan atau ditampilkan tidak menunggu: kalau tidak, angka lamanya kelihatan sekejap waktu Beranda dibuka.
            val mataBerganti = ingat.isi[kini.akun]?.let { (it.saldo == SAMAR) != (kini.saldo == SAMAR) } == true
            val k = if (berdiri || dipegang || keluar || mataBerganti) kini.also { ingat.isi[it.akun] = it } else ingat.isi.getOrPut(kini.akun) { kini }
            val sama = samakan?.takeIf { dipegang }
            val kepala = ingat.kepala?.takeIf { it.akun == k.akun }
            val bentuk = if (sama != null || keluar) BentukKartu.PEGANG else if (dipegang) BentukKartu.BUKA else BentukKartu.TUMPUK
            val tinggi = if (!dipegang) jarak else if (sama != null) TINGGI_PEGANG else TINGGI_BUKA
            val y = when {
                dipegang -> atasPegang
                berdiri -> s.kartu + i * jarak
                layar == Layar.HALO -> ukur.tinggi + 25
                else -> dasar + 66 + i * 2
            }
            SideEffect { adegan.tahanTepiAtas("kartu-${k.akun.id}", tinggi) }
            KartuAkun(
                k.akun.id, k.nama, keterangan = sama?.ketKartu ?: k.kapan, saldo = sama?.saldoKartu ?: k.saldo,
                modifier = Modifier.di(22f, y, 368f, tinggi), bentuk = bentuk, belum = sama == null && k.uang == null,
                perlu = if (sama == null && k.perlu) Tampil.PERLU else null, keteranganBuka = kepala?.ket ?: k.kapan, besar = kepala?.saldo ?: k.saldo,
                susul = ingat.susul(i, k.akun, dipegang), aktif = berdiri, sebutan = if (berdiri) k.sebut else null,
            ) { kendali.tekan(it, k.aksi) }
        }
    }

    val keluar = ingat.keluar
    LaunchedEffect(keluar, pegang) {
        if (keluar == null || pegang == null) return@LaunchedEffect
        try {
            adegan.gantiKartu("kartu-${keluar.id}", "kartu-${pegang.id}", atasPegang)
        } finally {
            if (ingat.keluar == keluar) ingat.keluar = null // bisa sudah diganti kartu berikutnya
        }
    }
}

/**
 * Mengisi saldo awal berurutan: kartu lama digeser keluar ke kiri, yang berikutnya masuk dari kanan. Kalau lewat air, warnanya
 * mengintip di sela-sela tuts. Letak jadi keduanya sudah ditukar tata letaknya; yang diatur di sini cuma geserannya.
 */
private suspend fun Adegan.gantiKartu(lama: String, baru: String, atas: Float) {
    withFrameNanos {} // sesudah tata letaknya jadi
    val a = cari(lama) ?: return
    val b = cari(baru) ?: return
    try {
        a.y.taruh(atas - (a.cy - a.h / 2))
        a.x.ke(-KELUAR_LAYAR, .36f, 1f)
        b.y.taruh(0f)
        b.x.x = KELUAR_LAYAR
        b.x.ke(0f, .5f, .66f, .03f)
        gerakkan(a); gerakkan(b)
        delay(420)
    } finally {
        a.x.taruh(0f); a.y.taruh(0f)
        gerakkan(a)
    }
}

/**
 * Tinggi kartu berganti dari tepi atasnya: 66 di tumpukan, 140 waktu dibuka. Benda memilih tepi yang geserannya paling kecil, dan untuk kartu
 * itu tepi bawahnya, jadi tanpa ini gambarnya meloncat 74 satuan di bingkai pertama. Dipanggil sebelum tata letak barunya dihitung.
 */
private fun Adegan.tahanTepiAtas(kunci: String, tinggi: Float) {
    val b = cari(kunci) ?: return
    b.akhirY += (tinggi - b.h) / 2
    b.h = tinggi
}

// ---- isi layar

private val NAMA = huruf(16f, 600, -.015f, angka = true)
private val AJAKAN = huruf(30f, 700, -.045f, 35f, rata = TextAlign.Center)
private val AJAKAN_RAPAT = huruf(25f, 700, -.045f, 28f, rata = TextAlign.Center) // dua barisnya tidak muat di atas kartu kalau yang Menunggu tiga atau lebih

@Composable
internal fun BoxScope.LayarBeranda(t: TampilBeranda, ukur: Ukur, kendali: Kendali) {
    val w = LocalWarna.current
    val adegan = LocalAdegan.current
    val s = ingatSusunan(t, ukur)
    val banyak = t.menunggu.size
    // Nama yang naik dari Kenalan ke sapaan lewat di tempat jumlahnya, jadi jumlahnya menunggu sampai lewat.
    // Begitu juga nominal yang baru Selesai, yang jatuh ke air.
    val uangMasuk = LocalUangMasuk.current
    val tunggu = remember { if ((adegan.cari("nama-aku")?.tengahY ?: 0f) > s.total) .26f else if (uangMasuk?.siap == true) .13f else Float.NaN }
    val jatuh = remember { uangMasuk?.siap == true } // angkanya baru bertambah waktu nominalnya kena air

    PilSapaan(t.sapaan, Modifier.align(Alignment.TopCenter).padding(top = ukur.atasAman.dp)) { kendali.tekan(it, Aksi.BukaKartuku) }

    Column(Modifier.di(0f, s.total, LEBAR_KANVAS), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Stiker(t.judulSaldo, Modifier.semantics(mergeDescendants = true) { heading() }, masuk = Masuk.ATAS)
            t.mata?.let { m -> MataKecil(m.terpilih, m.sebut) { kendali.tekan(it, m.aksi) } }
        }
        t.total?.let {
            AngkaGulir(
                it, hurufAngkaBesar(ukuranAngka(it, 372f, s.hurufTotalMaks), if (banyak > 2) 54f else 64f),
                Modifier.padding(top = 4.dp).benda("total", ukuran = UkuranBenda.TETAP, tunda = tunggu, skalaAwal = .8f), kunci = "total", tunda = .2f,
            ) { w.teks }
        }
        t.ajakan?.let { Tulisan(it, if (banyak > 2) AJAKAN_RAPAT else AJAKAN, Modifier.padding(top = 8.dp).benda(masuk = Masuk.BAWAH, tunda = tunggu), baris = 2) { w.teks } }
    }

    // Waktu app dibuka, kertasnya diayun turun sesudah tampilan pertama.
    var digantung by remember { mutableStateOf(adegan.sudahTampil || !adegan.hidup) }
    LaunchedEffect(Unit) { if (!digantung) { withFrameNanos {}; digantung = true } }
    if (!digantung) Unit
    else if (banyak > 3) {
        // Dirapatkan, supaya yang keempat nongol dan kelihatan bisa digulir. Ruang di bawah yang terakhir membuatnya bisa lewat dari pudarannya.
        Box(Modifier.di(0f, s.antre, LEBAR_KANVAS, 170f).tepiPudar().verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().height((10 + (banyak - 1) * 47 + 45 + 12).dp)) {
                Antrean(t.menunggu, 0f, 47f, 45f, kendali)
            }
        }
    } else Antrean(t.menunggu, s.antre, 52f, if (banyak == 1) 60f else 50f, kendali)

    t.hariIniKeluar?.let {
        Column(Modifier.di(20f, ukur.bawah(726f))) {
            Stiker("Hari ini keluar", Modifier.semantics(mergeDescendants = true) { heading() }, masuk = Masuk.BAWAH)
            AngkaGulir(it, KELUAR, Modifier.padding(top = 4.dp).benda(masuk = Masuk.BAWAH, ukuran = UkuranBenda.TETAP), kunci = "keluar", rata = RataAngka.KIRI, tunda = if (jatuh) .31f else .2f) { w.diatas }
        }
    }
    TombolKaca("Catat", "kiri", Modifier.di(16f, ukur.bawah(823f), 112f, 60f)) { kendali.tekan(it, Aksi.KeCatat) }
    TombolUtama("Bayar QRIS", Modifier.di(136f, ukur.bawah(823f)), Ikon.SCAN, ikonDiDepan = true) { kendali.tekan(it, Aksi.KeBayar) }
    t.pesan?.let { PesanAir(it, s.air - 14) }
}

@Composable
private fun BoxScope.Antrean(isi: List<TampilMenunggu>, atas: Float, jarak: Float, tinggi: Float, kendali: Kendali) {
    isi.forEachIndexed { i, x ->
        key(x.id) { KertasMenunggu(x, Modifier.di(56f, atas + 10 + i * jarak, 300f, tinggi), miringKertas(i, isi.size)) { kendali.tekan(it, x.aksi) } }
    }
}

/** Seperti PilPutih, tetapi tiap kata berdiri sendiri: namanya benda yang berpindah ke isian nama di Kenalan. */
@Composable
private fun PilSapaan(s: Sapaan, modifier: Modifier, padaKetuk: (Ketukan) -> Unit) {
    val w = LocalWarna.current
    val tekan = ingatTekan()
    val adegan = LocalAdegan.current
    // Dari pembuka pilnya turun utuh. Kalau dibesarkan dari kecil, tiap katanya membesar sendiri dan sapaannya menabrak nama.
    val masuk = remember { if (adegan.cari("nama-aku") == null) Masuk.ATAS else Masuk.SKALA }
    Box(modifier.height(44.dp).widthIn(max = 380.dp).ketuk(tekan, s.sebut, padaKetuk = padaKetuk), Alignment.Center) {
        Spacer(Modifier.matchParentSize().benda("pil-atas", masuk, UkuranBenda.BENTUK, redamUkuran = .8f, tekan = tekan).alas(22f) { w.benda })
        Row(Modifier.padding(start = 18.dp, end = 16.dp), Arrangement.Start, Alignment.CenterVertically) {
            Tulisan(s.depan, Gaya.SAPA, Modifier.benda(masuk = Masuk.KABUR, numpang = "pil-atas")) { w.teks }
            if (s.nama.isNotEmpty()) Tulisan(
                s.nama, NAMA,
                Modifier.weight(1f, fill = false).benda("nama-aku", Masuk.KABUR, susul = Susul(redam = .92f), numpang = "pil-atas", huruf = 16f),
            ) { w.teks }
            if (s.ujung.isNotEmpty()) Tulisan(s.ujung, Gaya.SAPA, Modifier.benda(masuk = Masuk.KABUR, numpang = "pil-atas")) { w.teks }
            GambarIkon(Ikon.PENSIL, Modifier.padding(start = 9.dp).benda(masuk = Masuk.KABUR, numpang = "pil-atas")) { w.redup }
        }
    }
}

/** Isi yang digulir memudar di tepi atas dan bawah jendelanya. */
private fun Modifier.tepiPudar(): Modifier = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
    val h = size.height
    val kuas = Brush.verticalGradient(0f to Color.Transparent, 10 * density / h to Color.Black, 1 - 12 * density / h to Color.Black, 1f to Color.Transparent)
    onDrawWithContent { drawContent(); drawRect(kuas, blendMode = BlendMode.DstIn) }
}
