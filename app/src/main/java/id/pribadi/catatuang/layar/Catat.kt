package id.pribadi.catatuang.layar

import android.app.DatePickerDialog
import android.app.Dialog
import android.app.TimePickerDialog
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.pribadi.catatuang.Kendali
import id.pribadi.catatuang.inti.Aksi
import id.pribadi.catatuang.inti.BarisCatat
import id.pribadi.catatuang.inti.IsianCatat
import id.pribadi.catatuang.inti.Layar
import id.pribadi.catatuang.inti.MAKS_TOKO
import id.pribadi.catatuang.inti.PilihanWaktu
import id.pribadi.catatuang.inti.TampilBarisCatat
import id.pribadi.catatuang.inti.TampilCatat
import id.pribadi.catatuang.inti.nilaiUang
import id.pribadi.catatuang.rupa.BarisPutih
import id.pribadi.catatuang.rupa.GambarIkon
import id.pribadi.catatuang.rupa.Gaya
import id.pribadi.catatuang.rupa.Gerak
import id.pribadi.catatuang.rupa.Ikon
import id.pribadi.catatuang.rupa.Isian
import id.pribadi.catatuang.rupa.JudulLayar
import id.pribadi.catatuang.rupa.Ketukan
import id.pribadi.catatuang.rupa.Lensa
import id.pribadi.catatuang.rupa.LetakAir
import id.pribadi.catatuang.rupa.LocalAdegan
import id.pribadi.catatuang.rupa.LocalWarna
import id.pribadi.catatuang.rupa.Masuk
import id.pribadi.catatuang.rupa.PilCair
import id.pribadi.catatuang.rupa.Pilihan
import id.pribadi.catatuang.rupa.Sisi
import id.pribadi.catatuang.rupa.Susul
import id.pribadi.catatuang.rupa.TitikAkun
import id.pribadi.catatuang.rupa.TombolBundar
import id.pribadi.catatuang.rupa.TombolMata
import id.pribadi.catatuang.rupa.TombolUtama
import id.pribadi.catatuang.rupa.Tulisan
import id.pribadi.catatuang.rupa.Ukur
import id.pribadi.catatuang.rupa.UkuranBenda
import id.pribadi.catatuang.rupa.benda
import id.pribadi.catatuang.rupa.di
import id.pribadi.catatuang.rupa.huruf
import id.pribadi.catatuang.rupa.ingatTekan
import id.pribadi.catatuang.rupa.isianSamar
import id.pribadi.catatuang.rupa.kaca
import id.pribadi.catatuang.rupa.ketuk
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.max
import kotlin.math.roundToInt
import id.pribadi.catatuang.inti.Ketukan as Jenis

// Catat sendiri dan Betulkan. Letaknya dari "layar periksa" di nilai.js: yang diketik di atas kertas, yang ditekan di atas air, lembarannya
// setinggi isinya, dan satu pil kaca pindah ke baris yang sedang dibuka.

private val SEBUTAN = huruf(16f, 400, -.015f, 20f)
private val LABEL = huruf(16f, 500, -.01f, 20f)
private val NILAI = huruf(16f, 600, -.01f, 20f)

private const val TINGGI_BARIS = 48f
private const val LEBAR_PETAK = 352f // pilihan di dalam pil kaca
private val SUSUNAN_JENIS = listOf(4)
private val SUSUNAN_AKUN = listOf(3, 3)
private val SUSUNAN_WAKTU = listOf(4)

private const val OMBAK = 22f // puncak ombak belakang di atas tepi airnya
private const val OMBAK_SEMPIT = 14f // yang masih boleh di layar pendek: puncaknya sedikit di belakang kertas
private const val RAPAT_MAKS = 28f
private const val LEGA_ATAS = 8f // ruang di dalam daftar yang digulir, supaya kaca dan bayangannya tidak terpotong
private const val LEGA_BAWAH = 12f

// ---- letak

private fun susunan(b: BarisCatat): List<Int> = when (b) {
    BarisCatat.AKUN, BarisCatat.KE -> SUSUNAN_AKUN
    BarisCatat.WAKTU -> SUSUNAN_WAKTU
    BarisCatat.KELOMPOK -> SUSUNAN_KELOMPOK
}

private val TampilBarisCatat.banyakPilihan get() = pilihan.orEmpty().size + if (adaTanggal) 1 else 0

private fun tinggiBaris(r: TampilBarisCatat): Float =
    if (r.baris == null || r.pilihan == null) TINGGI_BARIS else TINGGI_BARIS + petak(r.banyakPilihan - 1, susunan(r.baris!!), LEBAR_PETAK).y + 46f + 14f

/**
 * Letak jadi di layar Catat, satuan desain dari atas layar. Lembarannya setinggi isinya. Kalau tepi airnya sampai ke kertas isian, kepala
 * layar dan kertasnya merapat dulu; kalau masih kurang (layar pendek dengan daftar terbuka), airnya berhenti di bawah kertas dan
 * baris-barisnya digulir di antara jenis dan tombol utama.
 */
internal class SusunanCatat(t: TampilCatat, ukur: Ukur, papanDp: Float = 0f) {
    /** Tepi atas dan tinggi tiap baris, dan tepi atas tiap pertanyaan, dihitung dari tepi atas baris pertama. */
    val baris = FloatArray(t.baris.size)
    val tinggi = FloatArray(t.baris.size)
    val tanya = FloatArray(t.tanya.size)
    val tinggiIsi: Float

    init {
        var y = 0f
        t.baris.forEachIndexed { i, r ->
            val buka = r.pilihan != null
            if (buka && i > 0) y += 4f
            baris[i] = y; tinggi[i] = tinggiBaris(r)
            y += tinggi[i] + if (buka && i < t.baris.lastIndex) 4f else 0f
        }
        t.tanya.forEachIndexed { i, q -> tanya[i] = y; y += tinggiTanya(q) + 8f }
        tinggiIsi = y
    }

    val tinggiKertas = 12f + 56f * listOfNotNull(t.labelNama, t.admin).size
    private val bawahKertas = ukur.atas(190f) + tinggiKertas

    /** Lihat [ukurDiAtasPapan]: selagi ada, yang di atas air tinggal tombol utamanya. */
    val papan: Ukur? = ukurDiAtasPapan(ukur, papanDp, bawahKertas - RAPAT_MAKS)
    val air: Float = papan?.bawah(AIR_PAPAN) ?: max(ukur.bawah(805f - 80f - tinggiIsi), bawahKertas - RAPAT_MAKS + OMBAK_SEMPIT)

    private val rapat = max(bawahKertas + OMBAK - air, naikUntukPapan(bawahKertas, papanDp / ukur.skala, ukur.tinggi, RAPAT_MAKS)).coerceIn(0f, RAPAT_MAKS)
    val harga = ukur.atas(104f - 8f * rapat / RAPAT_MAKS)
    val tinggiHarga = 76f - 12f * rapat / RAPAT_MAKS
    val kertas = ukur.atas(190f) - rapat

    /** Jendela tempat baris dan pertanyaannya. Digulir kalau isinya tidak muat. */
    val jendela = air + 80f - LEGA_ATAS
    val tinggiJendela = ukur.bawah(805f) + LEGA_BAWAH - jendela
    val gulir = papan == null && tinggiIsi + LEGA_ATAS + LEGA_BAWAH > tinggiJendela + .5f
}

internal fun airCatat(t: TampilCatat, ukur: Ukur, papanDp: Float = 0f): LetakAir =
    SusunanCatat(t, ukur, papanDp).let { LetakAir(it.air, 206f, (it.papan ?: ukur).bawah(853f)) }

// ---- layar

@Composable
internal fun BoxScope.LayarCatat(t: TampilCatat, ukur: Ukur, papanDp: Float, kendali: Kendali) {
    val adegan = LocalAdegan.current
    val fokus = LocalFocusManager.current
    val s = remember(t, ukur, papanDp) { SusunanCatat(t, ukur, papanDp) }

    // Sama dengan di Transaksi: papan ketik yang ditutup berarti mengetiknya selesai, walaupun isiannya masih dipegang.
    var papanDitutup by remember { mutableStateOf(false) }
    SaatBerganti(papanDp > 0f) { tadiTerbuka -> papanDitutup = tadiTerbuka }
    fun isi() = kendali.keadaan.tempat.catat ?: IsianCatat()
    // Yang tidak mengubah rupiahnya tidak dikirim: ekor koma yang dibuang waktu isiannya ditinggal jangan sampai membatalkan "Yakin hapus?".
    fun kirimNominal(teks: String) { if (nilaiUang(teks) != nilaiUang(isi().nominal)) kendali.jalankan(Aksi.CatatNominal(teks)) }
    fun kirimAdmin(teks: String) { if (nilaiUang(teks) != nilaiUang(isi().admin)) kendali.jalankan(Aksi.CatatAdmin(teks)) }
    fun kirimToko(teks: String) { if (teks != isi().toko) kendali.jalankan(Aksi.CatatToko(teks)) }
    val nominal = ingatIsian(angka = true, nilai = { isi().nominal }) { papanDitutup = false; kirimNominal(it) }
    val admin = ingatIsian(angka = true, nilai = { isi().admin }) { papanDitutup = false; kirimAdmin(it) }
    val toko = ingatIsian(nilai = { isi().toko }, padaKetik = ::kirimToko)

    // Gelombang dari baris atau pilihan yang baru ditekan. Yang di atas kertas tidak menggerakkan airnya.
    fun riak() {
        if (kendali.keadaan.layar == Layar.CATAT && adegan.sumberY > adegan.air.atas.x) adegan.air.gelombang(adegan.sumberX, adegan.sumberY, 9f, 860f, 46f, .34f)
    }
    // Tombol mana pun juga menutup papan ketik. Ketikan sampai ke catatan satu bingkai kemudian, jadi yang terakhir dikirim dulu.
    fun tekan(k: Ketukan, aksi: Aksi, jenis: Jenis = Jenis.BIASA): Boolean {
        kirimNominal(nominal.text.toString()); kirimAdmin(admin.text.toString()); kirimToko(toko.text.toString())
        if (!kendali.tekan(k, aksi, jenis)) return false
        fokus.clearFocus()
        riak()
        return true
    }
    val gelap = LocalWarna.current.palet.gelap
    val konteks = LocalContext.current
    val pemilih = remember(konteks, kendali) { PemilihWaktu(konteks, kendali) { kendali.jalankan(Aksi.CatatTanggal(it)); riak() } }
    DisposableEffect(pemilih) { onDispose { pemilih.tutup() } }

    val asal = remember { asalDariRincian(kendali.keadaan, adegan) }
    NominalDatang(asal, redam = .82f)
    SaatBerganti(s.papan != null) { kendali.tombolPindah() }

    // Menyentuh yang kosong juga menutup papan ketik.
    Spacer(Modifier.fillMaxSize().pointerInput(fokus) { detectTapGestures { fokus.clearFocus() } })

    var nominalDipegang by remember { mutableStateOf(false) }
    var adminDipegang by remember { mutableStateOf(false) }
    // Dipulihkan Android di tengah mengganti angkanya: tetap kelihatan sampai diurus, supaya angka setengah jadi tidak tersimpan tanpa disadari.
    val lama = remember { kendali.keadaan.run { catatan.tx.firstOrNull { it.id == tempat.catat?.id } } }
    var nominalPulih by remember { mutableStateOf(lama != null && nilaiUang(isi().nominal) != lama.n) }
    var adminPulih by remember { mutableStateOf(lama != null && (nilaiUang(isi().admin) ?: 0) != lama.admin) }
    IsianNominal(
        nominal, "Nominal", s.harga, t.nominalSamar && !nominalPulih && (!nominalDipegang || papanDitutup) && nominal.text.isNotEmpty(), { papanDitutup = false },
        maks = 60f, tinggi = s.tinggiHarga, susul = SUSUL_NOMINAL,
    ) { nominalDipegang = it; papanDitutup = false; nominalPulih = false }

    val tinggiLalu = remember { floatArrayOf(s.tinggiKertas) }
    val mengecil = s.tinggiKertas < tinggiLalu[0]
    SideEffect { tinggiLalu[0] = s.tinggiKertas }
    KertasIsian(Modifier.di(16f, s.kertas, 380f), redam = if (mengecil) .94f else 0f) { // yang mengecil jangan sampai lebih pendek dari isinya
        t.labelNama?.let { BarisIsian(it, toko, "boleh kosong") { papanDitutup = false } }
        if (t.admin != null) BarisIsian(
            "Biaya admin", admin, "nggak ada", garis = t.labelNama != null, uang = true,
            samar = t.adminSamar && !adminPulih && (!adminDipegang || papanDitutup) && admin.text.isNotEmpty(), padaBuka = { papanDitutup = false },
        ) { adminDipegang = it; papanDitutup = false; adminPulih = false }
    }

    TombolBundar(Ikon.KEMBALI, "Tutup tanpa menyimpan", Modifier.di(16f, ukur.atasAman)) { tekan(it, Aksi.Kembali) }
    JudulLayar(t.judul, Modifier.di(0f, ukur.atasAman))
    // Di kiri, karena "Yakin hapus?" melebar ke tempat biasanya.
    t.mata?.let { m -> TombolMata(m.terpilih, m.sebut, Modifier.di(X_MATA_KIRI, ukur.atasAman)) { tekan(it, m.aksi) } }
    t.hapus?.let { TombolHapus(it, kendali.keadaan.tempat.yakin, ukur.atasAman) { k -> tekan(k, Aksi.Hapus, Jenis.HAPUS) } }

    val baru = remember { booleanArrayOf(true) }
    LaunchedEffect(Unit) { withFrameNanos {}; baru[0] = false }
    if (s.papan == null) DiAtasAir(t, s, baru[0], { k, aksi -> tekan(k, aksi) }) { if (kendali.terima(it)) pemilih.buka(gelap) }

    // Selagi papan ketik terbuka, pilihan yang masih kurang ada di baliknya. Tombolnya menutup papan ketik supaya pilihannya kelihatan.
    val perlihatkan = s.papan != null && t.utama.mati && t.nominal.isNotEmpty()
    TombolUtama(t.utama.label, Modifier.di(16f, (s.papan ?: ukur).bawah(823f)), aktif = !t.utama.mati || perlihatkan, lebar = true) {
        if (!perlihatkan) tekan(it, Aksi.SimpanCatatan) else if (kendali.terima(it)) fokus.clearFocus()
    }
}

private val SUSUL_NOMINAL = Susul(redam = .82f) // tepat di atasnya ada judul
private val SUSUL_BARIS = Susul(.52f, .9f) // judul baris bergerak bersama tepi pil kacanya, jadi tidak pernah melenting keluar

// ---- di atas kertas

@Composable
private fun BarisIsian(
    sebutan: String, isi: TextFieldState, contoh: String, garis: Boolean = false, uang: Boolean = false, samar: Boolean = false, padaBuka: () -> Unit = {},
    padaFokus: (Boolean) -> Unit,
) {
    val w = LocalWarna.current
    val fokus = LocalFocusManager.current
    val isian = remember { FocusRequester() }
    val papan = LocalSoftwareKeyboardController.current
    BarisPutih(Modifier.barisKertas(), garis) {
        // Menekan sebutannya sama dengan menekan isiannya.
        Box(Modifier.height(48.dp).pointerInput(isian) { detectTapGestures { isian.requestFocus(); papan?.show() } }, Alignment.CenterStart) { Tulisan(sebutan, SEBUTAN) { w.teks } }
        Spacer(Modifier.width(14.dp))
        Isian(
            isi, contoh, sebutan,
            Modifier.weight(1f).height(48.dp).focusRequester(isian).pantauFokus(padaFokus)
                .isianSamar(samar, "$sebutan, disembunyikan", Gaya.ISIAN, 1f, { padaBuka(); isian.requestFocus(); papan?.show() }) { w.teks },
            angka = uang, maks = MAKS_TOKO, rata = TextAlign.End, padaBeres = { fokus.clearFocus() },
        )
    }
}

// ---- di atas air

private class IngatPil {
    var baris: BarisCatat? = null
    /** y baris yang baru ditekan, sebelum tata letaknya berubah. NaN = pilnya muncul bukan karena barisnya ditekan. */
    var ditekan = Float.NaN
}

private fun kunciOpsi(b: BarisCatat, i: Int) = "opsi-${b.name}-$i"

/** Jenis, baris-baris, dan pertanyaan aturan 8. [baru] = layarnya baru dibuka. */
@Composable
private fun DiAtasAir(t: TampilCatat, s: SusunanCatat, baru: Boolean, padaTekan: (Ketukan, Aksi) -> Boolean, padaTanggal: (Ketukan) -> Unit) {
    val adegan = LocalAdegan.current
    fun tekan(k: Ketukan, aksi: Aksi) { val _ = padaTekan(k, aksi) }
    t.jenis.forEachIndexed { i, p ->
        val letak = petak(i, SUSUNAN_JENIS, 380f)
        key(p.aksi) { Pilihan(p.nama, p.terpilih, Modifier.di(16f + letak.x, s.air + 24f, letak.lebar), padding = 4f) { tekan(it, p.aksi) } }
    }

    val buka = t.baris.indexOfFirst { it.pilihan != null }
    val barisBuka = t.baris.getOrNull(buka)?.baris
    val cair = remember(adegan) { PilCair(adegan) }
    val lalu = remember { IngatPil() }
    val lahir = barisBuka != null && lalu.baris == null
    SideEffect {
        if (barisBuka != null) {
            val atas = s.air + 80f + s.baris[buka]
            // Yang digulir letaknya berubah terus, jadi di sana pilnya cukup memakai pegas bendanya sendiri.
            if (s.gulir) cair.henti() else if (!lahir && lalu.baris != barisBuka || cair.jalan) cair.ke(atas, atas + s.tinggi[buka])
        }
        lalu.baris = barisBuka
    }
    LaunchedEffect(barisBuka) {
        val ditekan = lalu.ditekan
        lalu.ditekan = Float.NaN
        if (barisBuka == null) return@LaunchedEffect
        withFrameNanos {} // sesudah tata letaknya jadi
        if (lahir && !baru && !s.gulir) cair.mekar(ditekan, TINGGI_BARIS)
        // Pilihannya menumpang di pilnya, dan baru muncul sesudah pilnya cukup tinggi untuk memuatnya.
        for (i in 0 until t.baris[buka].banyakPilihan) {
            val sampai = TINGGI_BARIS + petak(i, susunan(barisBuka), LEBAR_PETAK).y + 46f + 6f
            adegan.cari(kunciOpsi(barisBuka, i))?.run { if (!diam) tahan(cair.kapanMuat(sampai)) }
        }
    }

    val gulir = rememberScrollState()
    GulirKeYangPerlu(t, s, buka, gulir)
    val jendela = if (s.gulir) Modifier.tepiMemudar(if (gulir.canScrollBackward) 14f else 0f, if (gulir.canScrollForward) 26f else 0f).verticalScroll(gulir) else Modifier
    Box(Modifier.di(0f, s.jendela, 412f, s.tinggiJendela).then(jendela)) {
        Box(Modifier.size(412.dp, (s.tinggiIsi + LEGA_ATAS + LEGA_BAWAH).dp)) {
            if (barisBuka != null) Spacer(
                Modifier.di(16f, LEGA_ATAS + s.baris[buka], 380f, s.tinggi[buka])
                    .benda("pil", ukuran = UkuranBenda.BENTUK, skalaAwal = .6f, redamMuncul = Gerak.MUNCUL_REDAM_LEBAR).kaca(24f, LENSA_PIL),
            )
            t.baris.forEachIndexed { i, r ->
                key(r.baris) {
                    val garis = i > 0 && r.pilihan == null && t.baris[i - 1].pilihan == null
                    Baris(r, LEGA_ATAS + s.baris[i], garis, padaTanggal) { k, aksi ->
                        val y = adegan.sumberY
                        if (padaTekan(k, aksi) && aksi is Aksi.BukaBaris) lalu.ditekan = y
                    }
                }
            }
            t.tanya.forEachIndexed { i, q -> key(q.pilihan.first().aksi) { Pertanyaan(q, LEGA_ATAS + s.tanya[i], ::tekan) } }
        }
    }
}

private val LENSA_PIL = Lensa(17f, 26f, .1f)

/** Di layar pendek baris yang baru dibuka, atau pertanyaan yang belum dijawab, digulir sampai kelihatan. */
@Composable
private fun GulirKeYangPerlu(t: TampilCatat, s: SusunanCatat, buka: Int, gulir: ScrollState) {
    val rapat = LocalDensity.current.density
    val tanya = t.tanya.indexOfFirst { q -> q.pilihan.none { it.terpilih } }
    val atas = if (buka >= 0) s.baris[buka] else if (tanya >= 0) s.tanya[tanya] else Float.NaN
    val tinggi = if (buka >= 0) s.tinggi[buka] else if (tanya >= 0) tinggiTanya(t.tanya[tanya]) else 0f
    LaunchedEffect(s.gulir, atas, tinggi) {
        if (!s.gulir || atas.isNaN()) return@LaunchedEffect
        withFrameNanos {} // sesudah tata letaknya jadi
        val paling = atas + LEGA_ATAS + tinggi + LEGA_BAWAH - s.tinggiJendela // paling sedikit segini, supaya sisi bawahnya kelihatan
        gulir.animateScrollTo(((if (paling > atas) atas else (gulir.value / rapat).coerceIn(paling, atas)) * rapat).roundToInt())
    }
}

/** Satu baris beserta pilihannya kalau sedang terbuka. */
@Composable
private fun Baris(r: TampilBarisCatat, atas: Float, garis: Boolean, padaTanggal: (Ketukan) -> Unit, padaTekan: (Ketukan, Aksi) -> Unit) {
    val w = LocalWarna.current
    val tekan = ingatTekan(.97f)
    val buka = r.pilihan != null
    val putar = animateFloatAsState(if (buka) 180f else 0f, tween(400, easing = PUTAR_PANAH), label = "buka")
    if (garis) Spacer(Modifier.di(38f, atas, 336f, 1f).benda(masuk = Masuk.KABUR).drawBehind { drawRect(w.garisKecil) })
    Row(
        Modifier.di(16f, atas, 380f, TINGGI_BARIS)
            .ketuk(tekan, r.sebut, keadaan = if (r.baris == null) null else if (buka) "terbuka" else "tertutup") { padaTekan(it, r.aksi) }
            .padding(start = 22.dp, end = 16.dp),
        Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) { key(r.label) { Tulisan(r.label, LABEL, Modifier.benda(masuk = Masuk.KABUR, susul = SUSUL_BARIS, tekan = tekan)) { w.diatas } } }
        key(r.nilai) {
            Row(Modifier.benda(masuk = Masuk.KABUR, susul = SUSUL_BARIS, tekan = tekan), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                r.akun?.let { TitikAkun(it.id) { w.diatas } }
                Tulisan(r.nilai, if (r.kosong) LABEL else NILAI) { w.diatas }
            }
        }
        GambarIkon(Ikon.BAWAH, Modifier.benda(masuk = Masuk.KABUR, susul = SUSUL_BARIS, tekan = tekan).graphicsLayer { rotationZ = putar.value }, ukuran = 18f) { w.diatas }
    }

    val b = r.baris
    if (b == null || !buka) return
    val rapat = b == BarisCatat.KELOMPOK
    @Composable
    fun Opsi(i: Int, nama: String, terpilih: Boolean, sebut: String?, noda: String?, padaKetuk: (Ketukan) -> Unit) {
        val letak = petak(i, susunan(b), LEBAR_PETAK)
        Pilihan(
            nama, terpilih, Modifier.di(30f + letak.x, atas + TINGGI_BARIS + letak.y, letak.lebar), noda, kunciOpsi(b, i), padding = 4f,
            gaya = if (rapat) Gaya.PILIHAN_RAPAT else Gaya.PILIHAN, baris = if (rapat) 2 else 1, sebutan = sebut, numpang = "pil", sisi = Sisi.KIRI_ATAS, padaKetuk = padaKetuk,
        )
    }
    r.pilihan.orEmpty().forEachIndexed { i, p ->
        val akun = when (val a = p.aksi) { is Aksi.CatatAkun -> a.akun; is Aksi.CatatKe -> a.akun; else -> null }
        key(p.aksi) { Opsi(i, p.nama, p.terpilih, p.sebut.takeIf { it != p.nama }, akun?.id) { padaTekan(it, p.aksi) } }
    }
    if (r.adaTanggal) key("tanggal") { Opsi(r.pilihan.orEmpty().size, "Tanggal", false, "Pilih tanggal dan jam", null, padaTanggal) }
}

// ---- tanggal

/**
 * Pemilih tanggal lalu jam bawaan Android, mulai dari waktu yang sedang tampil. Dibatalkan di salah satunya = tidak ada yang berubah.
 * Pemilih jamnya tidak bisa dibatasi, jadi jam yang belum lewat diberi tahu, lalu ditanyakan lagi.
 */
private class PemilihWaktu(private val konteks: Context, private val kendali: Kendali, private val padaPilih: (Long) -> Unit) {
    private var dialog: Dialog? = null

    fun buka(gelap: Boolean) {
        val i = kendali.keadaan.tempat.catat
        if (i == null || dialog?.isShowing == true) return
        kendali.segarkanJam()
        val zona = kendali.zona
        val tema = if (gelap) android.R.style.Theme_DeviceDefault_Dialog_Alert else android.R.style.Theme_DeviceDefault_Light_Dialog_Alert
        val barusan = i.waktu == PilihanWaktu.DIAM || i.waktu == PilihanWaktu.BARUSAN
        fun saat(t: Long) = Instant.ofEpochMilli(t).atZone(zona)
        val mulai = saat(if (barusan) kendali.kini else i.t)
        fun pilihJam(hari: LocalDate, jamAwal: LocalTime) {
            tampilkan(
                TimePickerDialog(konteks, tema, { _, jam, menit ->
                    val dipilih = LocalTime.of(jam, menit)
                    val t = hari.atTime(dipilih).atZone(zona).toInstant().toEpochMilli()
                    kendali.segarkanJam()
                    if (t <= kendali.kini) padaPilih(t) else {
                        Toast.makeText(konteks, "Jam itu belum lewat", Toast.LENGTH_SHORT).show()
                        pilihJam(hari, dipilih)
                    }
                }, jamAwal.hour, jamAwal.minute, true),
            )
        }
        tampilkan(
            DatePickerDialog(konteks, tema, { _, tahun, bulan, tgl -> pilihJam(LocalDate.of(tahun, bulan + 1, tgl), mulai.toLocalTime()) }, mulai.year, mulai.monthValue - 1, mulai.dayOfMonth).apply {
                // Kalendernya menghitung hari dengan zona HP.
                datePicker.maxDate = saat(kendali.kini).toLocalDate().atTime(LocalTime.MAX).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            },
        )
    }

    private fun tampilkan(d: Dialog) { dialog = d; d.show() }

    fun tutup() { dialog?.dismiss(); dialog = null }
}
