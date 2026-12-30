package id.pribadi.catatuang.rupa

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import id.pribadi.catatuang.coba.HasilUji
import id.pribadi.catatuang.coba.KeadaanCoba
import id.pribadi.catatuang.coba.LayarCoba
import id.pribadi.catatuang.coba.Susunan
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val KANVAS = "w412dp-h915dp-xhdpi" // sama dengan foto desain: 824 x 1830

private class A(val id: String, val nama: String, val ket: String, val saldo: String)

private val AKUN = listOf(
    A("bsi", "BSI", "9 hari lalu", "375.000"), A("livin", "Livin'", "3 hari lalu", "750.000"), A("brimo", "BRImo", "hari ini", "1.000.000"),
    A("dana", "DANA", "2 hari lalu", "80.000"), A("shopee", "ShopeePay", "5 hari lalu", "60.000"), A("gopay", "GoPay", "kemarin", "150.000"),
)

@RunWith(RobolectricTestRunner::class)
class PotretRupaTest {
    @get:Rule val aturan = createComposeRule()
    private val a55 = Ukur(1079 / 2.625f, 2339 / 2.625f, 34f, 48f)
    private val kanvas = Ukur(412f, 915f)

    private fun ubah(f: () -> Unit) = aturan.runOnUiThread { f(); Snapshot.sendApplyNotifications() }

    private fun potret(nama: String) = aturan.onRoot().captureRoboImage("build/potret/$nama.png")

    // ---- tiruan dua layar desain, isinya sama persis dengan fotonya supaya bisa dibandingkan berdampingan

    @Composable private fun Bayar(gelap: Boolean, batal: Boolean = false) = Panggung(
        "bayar", kanvas.air(632f, jangkau = if (batal) 100f else 1200f), ukur = kanvas, gelap = gelap, batal = batal,
    ) {
        val w = LocalWarna.current
        TombolBundar(Ikon.KEMBALI, "Kembali", Modifier.di(16f, 52f)) {}
        JudulLayar("Bayar QRIS", Modifier.di(0f, 52f))
        AngkaKetik("10.000", Modifier.di(0f, 172f))
        PapanAngka(Modifier.di(16f, 332f), {}, {})
        AKUN.forEachIndexed { i, a -> UbinAkun(a.id, a.nama, a.saldo, Modifier.di(16f + i % 2 * 194, 677f + i / 2 * 72)) {} }
        Column(Modifier.di(0f, 616f, 412f), horizontalAlignment = Alignment.CenterHorizontally) {
            Stiker("Tekan akunnya,", apung = true)
            Stiker("app-nya langsung kebuka", Modifier.di(0f, -3f), miring = -3f, apung = true)
        }
        w.teks
    }

    @Composable private fun Beranda(gelap: Boolean) = Panggung(
        "beranda", kanvas.air(704f), ukur = kanvas, gelap = gelap,
        dek = { AKUN.forEachIndexed { i, a -> KartuAkun(a.id, a.nama, a.ket, a.saldo, Modifier.di(22f, 284f + i * 66, 368f, 66f)) {} } },
    ) {
        val w = LocalWarna.current
        PilPutih("pil-atas", Modifier.align(Alignment.TopCenter).padding(top = 52.dp), kanan = 16f, padaKetuk = {}) {
            Tulisan("Selamat siang, ", Gaya.SAPA) { w.teks }
            Tulisan("rur1e", huruf(16f, 600, -.015f, angka = true)) { w.teks }
            GambarIkon(Ikon.PENSIL, Modifier.padding(start = 9.dp)) { w.redup }
        }
        Column(Modifier.di(0f, 152f, 412f), horizontalAlignment = Alignment.CenterHorizontally) {
            Stiker("Semua saldo")
            AngkaGulir("2.415.000", hurufAngkaBesar(56f, 64f), Modifier.padding(top = 4.dp)) { w.teks }
        }
        Column(Modifier.di(20f, 726f)) {
            Stiker("Hari ini keluar")
            AngkaGulir("23.000", huruf(28f, 700, -.04f, 34f, angka = true), Modifier.padding(top = 4.dp)) { w.diatas }
        }
        TombolKaca("Uang lari ke mana", "lari", Modifier.di(200f, 726f, 196f, 50f), Ikon.SERONG, 25f, Lensa(17f, 17f, .04f)) {}
        TombolKaca("Catat", "kiri", Modifier.di(16f, 823f, 112f, 60f)) {}
        TombolUtama("Bayar QRIS", Modifier.di(136f, 823f), Ikon.SCAN, ikonDiDepan = true) {}
    }

    @Test @Config(qualifiers = KANVAS) fun tiruanBayar() { aturan.setContent { Bayar(false) }; potret("tiruan-bayar") }
    @Test @Config(qualifiers = KANVAS) fun tiruanBayarGelap() { aturan.setContent { Bayar(true) }; potret("tiruan-bayar-gelap") }
    @Test @Config(qualifiers = KANVAS) fun tiruanBeranda() { aturan.setContent { Beranda(false) }; potret("tiruan-beranda") }
    @Test @Config(qualifiers = KANVAS) fun tiruanBerandaGelap() { aturan.setContent { Beranda(true) }; potret("tiruan-beranda-gelap") }

    // ---- layar percobaan di ukuran A55

    private fun coba(nama: String, susunan: Susunan, gelap: Boolean, ubah: (KeadaanCoba) -> Unit = {}) {
        aturan.setContent {
            val a = ingatAdegan()
            LayarCoba(KeadaanCoba(a).also { it.susunan = susunan; ubah(it) }, a55, gelap, {}, {})
        }
        potret(nama)
    }

    @Test fun cobaKartu() = coba("coba-kartu", Susunan.KARTU, false)
    @Test fun cobaKartuGelap() = coba("coba-kartu-gelap", Susunan.KARTU, true)
    @Test fun cobaPapan() = coba("coba-papan", Susunan.PAPAN, false)
    @Test fun cobaPapanGelap() = coba("coba-papan-gelap", Susunan.PAPAN, true)
    @Test fun cobaPapanHemat3() = coba("coba-papan-hemat3", Susunan.PAPAN, false) { it.adegan.air.hemat = 3 }
    @Test fun cobaPapanMati() = coba("coba-papan-mati", Susunan.PAPAN, false) { it.geser = true }
    @Test fun cobaUji() = coba("coba-uji", Susunan.UJI, false) { it.hasil = HasilUji(0, 120f, 1180, 8.4f, 8.6f, 5.1f, 7.9f, 3.2f, 4.8f, 21, 2) }

    // ---- potongan

    @Composable private fun BoxScope.Potongan() {
        val w = LocalWarna.current
        PilPutih("Lewati", null, Modifier.di(16f, 52f)) {}
        PilPutih("Yakin hapus?", null, Modifier.di(120f, 52f), merah = true) {}
        TombolBundar(Ikon.KEMBALI, "Kembali", Modifier.di(270f, 52f)) {}
        Stiker("Selesai", Modifier.di(16f, 116f), Gaya.STIKER_STATUS, ikon = Ikon.CENTANG, warna = { w.bola }, warnaTeks = { w.bolaTeks })
        Stiker("Menunggu", Modifier.di(150f, 116f), Gaya.STIKER_STATUS, miring = -3f)
        Stiker("app nggak ada", Modifier.di(290f, 122f), Gaya.STIKER_UBIN, miring = -3f)
        IsianPutih(Modifier.di(16f, 170f)) {
            BarisPutih { Isian(rememberTextFieldState(), "Nama toko, boleh kosong", "Nama toko", Modifier.weight(1f)) }
            BarisPutih(garis = true) {
                Column(Modifier.weight(1f)) { Tulisan("Sisa saldo sekarang", Gaya.ISIAN_LABEL) { w.teks }; Tulisan("boleh kosong", Gaya.ISIAN_KET) { w.redup } }
                Isian(rememberTextFieldState("140000"), "ketik di sini", "Sisa saldo", Modifier, angka = true, rata = TextAlign.End)
            }
        }
        AngkaKetik("", Modifier.di(0f, 310f), kunci = null)
        AngkaKetik("1.234.567.890", Modifier.di(0f, 380f), kunci = null)
        androidx.compose.foundation.layout.Row(Modifier.di(16f, 470f, 380f), Arrangement.SpaceBetween) { Ikon.entries.forEach { GambarIkon(it) { w.teks } } }
        TombolKaca("Batalkan", "kiri", Modifier.di(16f, 823f, 112f, 60f)) {}
        TombolUtama("Selesai", Modifier.di(136f, 823f), Ikon.CENTANG) {}
        TombolUtama("Samakan saldo", Modifier.di(16f, 753f), Ikon.SAMA, lebar = true, kunci = "lebar") {}
        TombolUtama("Ketik saldonya dulu", Modifier.di(16f, 683f), lebar = true, aktif = false, kunci = "mati") {}
        TombolKaca("Kaca mati", "mati-kaca", Modifier.di(16f, 613f, 180f, 60f), aktif = false) {}
        Pilihan("GoPay", true, Modifier.di(206f, 620f), noda = "gopay") {}
        Pilihan("BRImo", false, Modifier.di(306f, 620f), noda = "brimo") {}
        UbinAkun("dana", "DANA", "80.000", Modifier.di(16f, 541f), aktif = false, tanda = "nggak cukup") {}
        UbinAkun("brimo", "BRImo", "1.000.000", Modifier.di(210f, 541f), aktif = false, tanda = "nggak cukup") {}
    }

    private fun potongan(nama: String, gelap: Boolean, batal: Boolean = false) {
        aturan.setContent { Panggung("p", kanvas.air(520f), ukur = kanvas, gelap = gelap, batal = batal) { Potongan() } }
        potret(nama)
    }

    @Test @Config(qualifiers = KANVAS) fun potonganTerang() = potongan("potongan", false)
    @Test @Config(qualifiers = KANVAS) fun potonganGelap() = potongan("potongan-gelap", true)
    @Test @Config(qualifiers = KANVAS) fun potonganBatal() = potongan("potongan-batal", false, true)
    @Test @Config(qualifiers = KANVAS) fun potonganGelapBatal() = potongan("potongan-gelap-batal", true, true)

    @Test @Config(qualifiers = KANVAS) fun kartuDibuka() {
        aturan.setContent {
            Panggung("akun", kanvas.air(791f, 206f), ukur = kanvas, gelap = false, dek = {
                KartuAkun("gopay", "GoPay", "kemarin", "150.000", Modifier.di(22f, 108f, 368f, 140f), BentukKartu.BUKA, keteranganBuka = "Disamakan kemarin") {}
                KartuAkun("brimo", "BRImo", "saldo catatan", "1.000.000", Modifier.di(22f, 300f, 368f, 66f), BentukKartu.PEGANG, perlu = "perlu disamakan") {}
                KartuAkun("dana", "DANA", "belum diisi", "isi saldonya", Modifier.di(22f, 400f, 368f, 66f), belum = true) {}
            }) {}
        }
        potret("kartu-dibuka")
    }

    // ---- gerak: jamnya dimajukan sendiri, lalu dipotret di tengah jalan

    @Test fun pindahSusunan() {
        lateinit var k: KeadaanCoba
        aturan.mainClock.autoAdvance = false
        aturan.setContent {
            val a = ingatAdegan()
            k = androidx.compose.runtime.remember { KeadaanCoba(a).also { it.susunan = Susunan.KARTU } }
            LayarCoba(k, a55, false, {}, {})
        }
        aturan.mainClock.advanceTimeBy(100)
        potret("gerak-0")
        ubah { k.susunan = Susunan.PAPAN }
        var lalu = 0L
        for (t in listOf(16L, 64L, 112L, 192L, 320L, 480L)) {
            aturan.mainClock.advanceTimeBy(t - lalu); lalu = t
            potret("gerak-$t")
        }
        ubah { k.goyang(110f, 700f) }
        aturan.mainClock.advanceTimeBy(160)
        potret("gerak-gelombang")
        aturan.mainClock.advanceTimeBy(5000)
        potret("gerak-akhir")
    }

    @Test fun kartuNaikLagi() {
        lateinit var k: KeadaanCoba
        aturan.mainClock.autoAdvance = false
        aturan.setContent {
            val a = ingatAdegan()
            k = androidx.compose.runtime.remember { KeadaanCoba(a).also { it.susunan = Susunan.PAPAN } }
            LayarCoba(k, a55, false, {}, {})
        }
        aturan.mainClock.advanceTimeBy(100)
        ubah { k.susunan = Susunan.KARTU }
        var lalu = 0L
        for (t in listOf(96L, 192L, 320L, 368L)) { aturan.mainClock.advanceTimeBy(t - lalu); lalu = t; potret("naik-$t") }
    }

    @Test fun angkaBergerak() {
        lateinit var k: KeadaanCoba
        aturan.mainClock.autoAdvance = false
        aturan.setContent {
            val a = ingatAdegan()
            k = androidx.compose.runtime.remember { KeadaanCoba(a).also { it.susunan = Susunan.PAPAN; it.nominal = "1250" } }
            LayarCoba(k, a55, false, {}, {})
        }
        aturan.mainClock.advanceTimeBy(100)
        ubah { k.ketik("0"); k.ketik("7") }
        for (t in 1..3) { aturan.mainClock.advanceTimeBy(48); potret("ketik-$t") }
        aturan.mainClock.advanceTimeBy(2000)
        ubah { k.susunan = Susunan.KARTU }
        aturan.mainClock.advanceTimeBy(4000)
        ubah { k.total += 137_000 }
        for (t in 1..3) { aturan.mainClock.advanceTimeBy(96); potret("gulir-$t") }
        aturan.mainClock.advanceTimeBy(3000)
        potret("gulir-akhir")
    }

    @Test fun batalkanSurut() {
        var batal by mutableStateOf(false)
        lateinit var a: Adegan
        aturan.mainClock.autoAdvance = false
        aturan.setContent {
            a = ingatAdegan()
            Panggung("t", a55.air(704f, jangkau = if (batal) 100f else 1200f), ukur = a55, gelap = false, batal = batal, adegan = a) {
                Box(Modifier.di(16f, a55.bawah(823f), 112f, 60f)) { TombolKaca("Batalkan", "kiri", Modifier.di(0f, 0f, 112f, 60f)) {} }
            }
        }
        aturan.mainClock.advanceTimeBy(100)
        ubah { batal = true }
        aturan.mainClock.advanceTimeBy(16)
        ubah { a.air.batalkan(PaletTerang.panel) }
        aturan.mainClock.advanceTimeBy(144)
        potret("surut-160")
        aturan.mainClock.advanceTimeBy(4000)
        potret("surut-akhir")
    }
}
