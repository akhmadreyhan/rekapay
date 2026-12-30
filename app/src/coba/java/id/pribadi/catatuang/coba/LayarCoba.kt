package id.pribadi.catatuang.coba

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.pribadi.catatuang.rupa.*
import kotlinx.coroutines.delay

enum class Susunan { UJI, KARTU, PAPAN }

private class AkunCoba(val id: String, val nama: String, val ket: String, val saldo: String)

// Semua angka karangan.
private val AKUN = listOf(
    AkunCoba("bsi", "BSI", "9 hari lalu", "375.000"),
    AkunCoba("livin", "Livin'", "3 hari lalu", "750.000"),
    AkunCoba("brimo", "BRImo", "hari ini", "1.000.000"),
    AkunCoba("dana", "DANA", "2 hari lalu", "80.000"),
    AkunCoba("shopee", "ShopeePay", "5 hari lalu", "60.000"),
    AkunCoba("gopay", "GoPay", "kemarin", "150.000"),
)

@Stable
class KeadaanCoba(val adegan: Adegan) {
    var susunan by mutableStateOf(Susunan.UJI)
    var geser by mutableStateOf(false)
    var nominal by mutableStateOf("10000")
    var total by mutableIntStateOf(2_415_000)
    var hemat by mutableIntStateOf(Hemat.PENUH)
    var berjalan by mutableStateOf(false)
    var hasil by mutableStateOf<HasilUji?>(null)
    var tersalin by mutableStateOf(false)

    fun goyang(x: Float, y: Float) = adegan.air.selesai(x, y)
    fun ketik(k: String) { if (nominal.length + k.length <= 9) { nominal = (nominal + k).trimStart('0'); adegan.air.ketikan(true) } }
    fun hapus() { if (nominal.isNotEmpty()) { nominal = nominal.dropLast(1); adegan.air.ketikan(false) } }

    /** Gerak otomatis kira-kira 10 detik: semua yang berat terjadi bergantian. */
    suspend fun jalankan() {
        berjalan = true
        geser = false
        repeat(2) {
            susunan = Susunan.KARTU; delay(850)
            goyang(266f, 700f); delay(500)
            geser = true; delay(550)
            total += 137_000; geser = false; delay(500)
            susunan = Susunan.PAPAN; delay(700)
            for (k in arrayOf("5", "000", "3")) { ketik(k); delay(170) }
            goyang(110f, 720f); delay(450)
            geser = true; delay(400)
            geser = false; delay(400)
            nominal = "10000"
        }
        goyang(206f, 760f); delay(500)
        berjalan = false
    }
}

private fun rp(n: Int): String = n.toString().reversed().chunked(3).joinToString(".").reversed()

@Composable
fun LayarCoba(k: KeadaanCoba, ukur: Ukur, gelap: Boolean = isSystemInDarkTheme(), padaMulai: () -> Unit, padaSalin: () -> Unit) {
    val beranda = ukur.beranda(0, true)
    val dasar = when (k.susunan) { Susunan.UJI -> 704f; Susunan.KARTU -> 704f + if (k.geser) -60f else 0f; Susunan.PAPAN -> 632f + if (k.geser) 36f else 0f }
    val tengah = k.susunan == Susunan.UJI
    val letak = ukur.air(dasar, if (tengah) 206f else 266f)
    Panggung(
        layar = k.susunan, letakAir = letak, ukur = ukur, gelap = gelap, adegan = k.adegan,
        padaGanti = { _, ke -> gelombangPindah(maju = ke == Susunan.PAPAN) },
        dek = {
            val tampil = k.susunan == Susunan.KARTU
            AKUN.forEachIndexed { i, a ->
                val y = if (tampil) beranda.kartu + i * beranda.jarakKartu else letak.atas + 66 + i * 2
                KartuAkun(
                    a.id, a.nama, a.ket, a.saldo, Modifier.di(22f, y, 368f, beranda.jarakKartu), aktif = tampil,
                    susul = if (tampil) susulKartuNaik(i) else susulKartuTurun(i),
                ) { k.goyang(it.x, ukur.bawah(760f)) }
            }
        },
    ) {
        when (k.susunan) {
            Susunan.UJI -> SusunanUji(k, ukur, padaMulai, padaSalin)
            Susunan.KARTU -> SusunanKartu(k, ukur, beranda)
            Susunan.PAPAN -> SusunanPapan(k, ukur)
        }
    }
}

@Composable
private fun BoxScope.SusunanKartu(k: KeadaanCoba, ukur: Ukur, b: SusunanBeranda) {
    val w = LocalWarna.current
    PilPutih("Buka uji gerak", "pil-atas", Modifier.align(Alignment.TopCenter).padding(top = ukur.atasAman.dp), aktif = !k.berjalan) { k.susunan = Susunan.UJI }
    Column(Modifier.di(0f, b.total, 412f), horizontalAlignment = Alignment.CenterHorizontally) {
        Stiker("Semua saldo", masuk = Masuk.ATAS)
        val teks = rp(k.total)
        AngkaGulir(teks, hurufAngkaBesar(ukuranAngka(teks, 372f, b.hurufTotalMaks), 64f), Modifier.padding(top = 4.dp).benda("total", skalaAwal = .8f), kunci = "total") { w.teks }
    }
    Column(Modifier.di(20f, ukur.bawah(726f))) {
        Stiker("Hari ini keluar", masuk = Masuk.BAWAH)
        AngkaGulir("23.000", huruf(28f, 700, -.04f, 34f, angka = true), Modifier.padding(top = 4.dp).benda(masuk = Masuk.BAWAH), rata = RataAngka.KIRI) { w.diatas }
    }
    TombolKaca("Naik turunkan air", "lari", Modifier.di(200f, ukur.bawah(726f), 196f, 50f), sudut = 25f, lensa = Lensa(17f, 17f, .04f)) { k.geser = !k.geser }
    TombolKaca("Goyang", "kiri", Modifier.di(16f, ukur.bawah(823f), 112f, 60f)) { k.goyang(it.x, it.y) }
    TombolUtama("Pindah susunan", Modifier.di(136f, ukur.bawah(823f)), Ikon.SCAN, ikonDiDepan = true) { k.susunan = Susunan.PAPAN }
}

@Composable
private fun BoxScope.SusunanPapan(k: KeadaanCoba, ukur: Ukur) {
    TombolBundar(Ikon.KEMBALI, "Kembali ke susunan kartu", Modifier.di(16f, ukur.atasAman)) { k.susunan = Susunan.KARTU }
    JudulLayar("Uji gerak", Modifier.di(0f, ukur.atasAman))
    PilPutih("Air", null, Modifier.align(Alignment.TopEnd).padding(top = ukur.atasAman.dp, end = 16.dp)) { k.geser = !k.geser }
    AngkaKetik(rpKosong(k.nominal), Modifier.di(0f, ukur.antara(172f, 76f, 332f)), sebutan = "Nominal")
    PapanAngka(Modifier.di(16f, ukur.bawah(332f)), k::ketik, k::hapus)
    AKUN.forEachIndexed { i, a ->
        UbinAkun(
            a.id, a.nama, a.saldo, Modifier.di(16f + i % 2 * 194, ukur.bawah(677f + i / 2 * 72)),
            aktif = a.id != "shopee" || !k.geser, tanda = if (a.id == "shopee" && k.geser) "nggak cukup" else null,
        ) { k.goyang(it.x, it.y) }
    }
    Column(Modifier.di(0f, ukur.bawah(616f), 412f), horizontalAlignment = Alignment.CenterHorizontally) {
        Stiker("Tekan ubinnya,", kunci = "petunjuk-1", apung = true)
        Stiker("airnya bergoyang", Modifier.padding(top = 0.dp), kunci = "petunjuk-2", miring = -3f, apung = true)
    }
}

private fun rpKosong(n: String) = n.toIntOrNull()?.let { if (it == 0) "" else rp(it) } ?: ""

private val TINGKAT = listOf("Penuh", "Hemat 1", "Hemat 2", "Hemat 3")

@Composable
private fun BoxScope.SusunanUji(k: KeadaanCoba, ukur: Ukur, padaMulai: () -> Unit, padaSalin: () -> Unit) {
    val w = LocalWarna.current
    TombolBundar(Ikon.KEMBALI, "Ke susunan kartu", Modifier.di(16f, ukur.atasAman)) { k.susunan = Susunan.KARTU }
    JudulLayar("Uji gerak", Modifier.di(0f, ukur.atasAman))
    val hasil = k.hasil
    IsianPutih(Modifier.di(16f, ukur.atas(112f))) {
        Column(Modifier.padding(20.dp, 10.dp, 20.dp, 12.dp), Arrangement.spacedBy(7.dp)) {
            val g = huruf(15f, 400, -.01f, 20f)
            Tulisan("1. Tekan Mulai, lalu biarkan HP-nya bergerak sendiri 10 detik. Jangan disentuh.", g, baris = 3) { w.teks }
            Tulisan("2. Lihat: mulus atau patah-patah?", g, baris = 2) { w.teks }
            Tulisan("3. Tekan Salin hasil, lalu tempel di chat.", g, baris = 2) { w.teks }
            Tulisan("Kalau patah-patah, pilih Hemat 1 dan ulangi. Masih patah juga, coba Hemat 2, lalu Hemat 3.", g, baris = 3) { w.redup }
        }
    }
    if (hasil != null) {
        IsianPutih(Modifier.di(16f, ukur.atas(334f)), kunci = "hasil") {
            Column(Modifier.padding(20.dp, 8.dp, 20.dp, 8.dp), Arrangement.spacedBy(3.dp)) {
                hasil.baris.forEach { (a, b) ->
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Tulisan(a, huruf(14f, 400, -.01f, 21f)) { w.redup }
                        Tulisan(b, huruf(14f, 600, -.01f, 21f, angka = true)) { w.teks }
                    }
                }
            }
        }
        PilPutih(if (k.tersalin) "Sudah disalin" else "Salin hasil", "salin", Modifier.align(Alignment.TopEnd).padding(top = ukur.atasAman.dp, end = 16.dp)) { padaSalin() }
    }
    Row(Modifier.di(16f, ukur.bawah(744f), 380f), Arrangement.spacedBy(8.dp)) {
        TINGKAT.forEachIndexed { i, t -> Pilihan(t, k.hemat == i, Modifier.weight(1f), padding = 4f) { k.hemat = i; k.adegan.air.hemat = i } }
    }
    TombolUtama("Mulai, 10 detik", Modifier.di(16f, ukur.bawah(823f)), Ikon.PANAH, lebar = true, aktif = !k.berjalan) { padaMulai() }
}
