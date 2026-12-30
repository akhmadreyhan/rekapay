package id.pribadi.catatuang.rupa

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import id.pribadi.catatuang.coba.KeadaanCoba
import id.pribadi.catatuang.coba.LayarCoba
import id.pribadi.catatuang.coba.Pengukur
import id.pribadi.catatuang.coba.Susunan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

/** Kelakuan benda yang berpindah dan yang ditekan. Satu dp = satu satuan desain di ukuran ini. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w412dp-h915dp-xhdpi")
class PindahTest {
    @get:Rule val aturan = createComposeRule()
    private val ukur = Ukur(412f, 915f)
    private var layar by mutableStateOf("a")
    private lateinit var adegan: Adegan
    private val ketukan = ArrayList<Pair<String, Ketukan>>()

    @Composable private fun Isi() {
        val y = if (layar == "a") 100f else 600f
        TombolKaca("Tekan $layar", "tombol", Modifier.di(20f, y, if (layar == "a") 120f else 240f, 60f)) { ketukan += layar to it }
        if (layar == "a") PilPutih("Hanya di a", null, Modifier.di(200f, 300f)) { ketukan += "lama" to it }
    }

    private fun pasang(jam: Jam = Jam(true), isi: @Composable () -> Unit = { Isi() }) {
        aturan.mainClock.autoAdvance = false
        adegan = Adegan(jam)
        aturan.setContent { Panggung(layar, ukur.air(if (layar == "a") 704f else 632f), ukur = ukur, gelap = false, adegan = adegan) { isi() } }
        maju(100)
    }

    private fun maju(ms: Long) = aturan.mainClock.advanceTimeBy(ms)
    private fun ubah(f: () -> Unit) = aturan.runOnUiThread { f(); Snapshot.sendApplyNotifications() }
    private fun ganti(ke: String) = ubah { layar = ke }
    private val benda get() = adegan.cari("tombol")!!

    @Test fun `tampilan pertama langsung di tempat dan diam`() {
        pasang()
        assertEquals(80f, benda.tengahX, .3f); assertEquals(130f, benda.tengahY, .3f)
        assertFalse(adegan.jam.sibuk)
        val n = adegan.jam.nomor
        maju(2000)
        assertEquals("tidak ada bingkai selama diam", n, adegan.jam.nomor)
    }

    @Test fun `benda berkunci sama berangkat dari letak lamanya lalu sampai`() {
        pasang()
        ganti("b")
        maju(16)
        assertTrue("masih di dekat letak lama: ${benda.tengahY}", abs(benda.tengahY - 130f) < 15f)
        assertTrue("lebarnya juga: ${benda.lebarKini}", abs(benda.lebarKini - 120f) < 15f)
        var puncak = 0f
        repeat(120) { maju(16); puncak = maxOf(puncak, benda.tengahY) }
        assertTrue("lewat sedikit lalu balik: $puncak", puncak in 640f..675f)
        maju(3000)
        assertEquals(630f, benda.tengahY, 0.3f); assertEquals(240f, benda.lebarKini, .3f)
        assertFalse(adegan.jam.sibuk)
    }

    @Test fun `dipotong di tengah jalan tanpa meloncat`() {
        pasang()
        ganti("b")
        maju(130)
        val y = benda.tengahY; val v = benda.y.v
        assertTrue("sedang di tengah jalan: $y", y in 160f..600f)
        ganti("a")
        maju(16)
        assertTrue("dari $y ke ${benda.tengahY}, kecepatan $v", abs(benda.tengahY - y) < abs(v) * .04f + 4f)
        assertTrue("masih terbawa kecepatan lamanya", benda.y.v > 0f || v < 200f)
        maju(4000)
        assertEquals(130f, benda.tengahY, .3f)
    }

    @Test fun `animasi dimatikan, langsung ke keadaan akhir`() {
        pasang(Jam(false))
        ganti("b")
        maju(32)
        assertEquals(630f, benda.tengahY, .3f); assertEquals(240f, benda.lebarKini, .3f)
        maju(32)
        assertFalse(adegan.jam.sibuk)
        aturan.onNodeWithText("Hanya di a").assertDoesNotExist()
    }

    @Test fun `yang bisa ditekan letak jadinya, dan layar lama tidak bisa ditekan lagi`() {
        pasang()
        ganti("b")
        maju(32)
        aturan.onNodeWithText("Hanya di a").assertDoesNotExist()
        // Tombolnya masih kelihatan di dekat y 130, tetapi letak jadinya y 600 sampai 660.
        aturan.onRoot().performTouchInput { click(Offset(80 * density, 130 * density)) }
        maju(32)
        assertEquals(0, ketukan.size)
        aturan.onRoot().performTouchInput { click(Offset(200 * density, 630 * density)) }
        maju(32)
        assertEquals(listOf("b"), ketukan.map { it.first })
        assertTrue(adegan.gantiLayarPada > 0)
    }

    @Test fun `ketukan membawa saat menyentuh dan letak jarinya`() {
        pasang()
        aturan.onNodeWithText("Tekan a").performTouchInput { down(Offset(30 * density, 20 * density)); advanceEventTime(200); up() }
        maju(16)
        val (_, k) = ketukan.single()
        assertEquals(50f, k.x, .6f); assertEquals(120f, k.y, .6f)
        assertTrue(k.dariJari)
        // Dua ketukan: yang kedua menyentuh 500 ms sesudah yang pertama menyentuh, dan baru diangkat 300 ms kemudian.
        aturan.onNodeWithText("Tekan a").performTouchInput {
            down(center); advanceEventTime(100); up(); advanceEventTime(400); down(center); advanceEventTime(300); up()
        }
        maju(16)
        assertEquals("yang dihitung jam menyentuhnya", 500L, ketukan[2].second.jamSentuh - ketukan[1].second.jamSentuh)
    }

    @Test fun `digeser jauh atau ditahan lama tidak dihitung`() {
        pasang()
        val n = aturan.onNodeWithText("Tekan a")
        n.performTouchInput { down(center); moveBy(Offset(30 * density, 0f)); up() }
        n.performTouchInput { down(center); advanceEventTime(1000); up() }
        maju(16)
        assertEquals(0, ketukan.size)
        n.performTouchInput { down(center); moveBy(Offset(8 * density, 0f)); up() }
        maju(16)
        assertEquals(1, ketukan.size)
    }

    @Test fun `jari kedua diabaikan kecuali di tuts`() {
        val masuk = ArrayList<String>()
        pasang {
            PapanAngka(Modifier.di(16f, 332f), { masuk += it }, { masuk += "hapus" })
            TombolKaca("Satu", "satu", Modifier.di(16f, 700f, 120f, 60f)) { masuk += "satu" }
            TombolKaca("Dua", "dua", Modifier.di(200f, 700f, 120f, 60f)) { masuk += "dua" }
        }
        aturan.onRoot().performTouchInput {
            down(0, Offset(76 * density, 730 * density)); down(1, Offset(260 * density, 730 * density)); up(1); up(0)
        }
        maju(16)
        assertEquals(listOf("satu"), masuk)
        masuk.clear()
        aturan.onRoot().performTouchInput {
            down(0, Offset(76 * density, 362 * density)); down(1, Offset(206 * density, 362 * density)); up(0); up(1)
        }
        maju(16)
        assertEquals(listOf("1", "2"), masuk)
    }

    @Test fun `ditekan mengecil lalu mantul kembali, dan airnya bergelombang dari jarinya`() {
        pasang()
        ganti("b"); maju(4000)
        aturan.onNodeWithText("Tekan b").performTouchInput { down(center) }
        maju(200)
        assertEquals(.95f, benda.tekan.x, .02f)
        assertEquals(1, adegan.air.jumlah)
        aturan.onNodeWithText("Tekan b").performTouchInput { up() }
        maju(3000)
        assertEquals(1f, benda.tekan.x, 0f)
        assertFalse(adegan.jam.sibuk)
    }

    @Test fun `pembaca layar mendapat sebutan, keadaan, dan bisa menekan`() {
        val masuk = ArrayList<Ketukan>()
        pasang {
            UbinAkun("gopay", "GoPay", "150.000", Modifier.di(16f, 677f), sebutan = "Bayar pakai GoPay, saldo 150.000") { masuk += it }
            UbinAkun("dana", "DANA", "80.000", Modifier.di(210f, 677f), aktif = false, sebutan = "DANA, saldo nggak cukup") { masuk += it }
            Pilihan("Makan", true, Modifier.di(16f, 800f)) {}
        }
        aturan.onNodeWithContentDescription("Bayar pakai GoPay, saldo 150.000").performSemanticsAction(SemanticsActions.OnClick)
        assertFalse(masuk.single().dariJari)
        aturan.onNodeWithContentDescription("DANA, saldo nggak cukup").assertIsNotEnabled()
        aturan.onNodeWithText("Makan").assertIsSelected()
    }

    @Test fun `ikut bergerak walaupun yang bergeser leluhurnya`() {
        var y by mutableStateOf(300f)
        pasang { Box(Modifier.di(10f, y)) { Box(Modifier.di(5f, 5f)) { Spacer(Modifier.di(0f, 0f, 40f, 40f).benda("dalam")) } } }
        ubah { y = 400f }
        maju(16)
        val b = adegan.cari("dalam")!!
        assertTrue("berangkat dari letak lama: ${b.tengahY}", abs(b.tengahY - 325f) < 8f)
        maju(3000)
        assertEquals(425f, b.tengahY, .3f)
    }

    @Test fun `kunci yang berganti di elemen yang sama tetap benda yang sama`() {
        var id by mutableStateOf("gopay")
        pasang { UbinAkun(id, if (id == "gopay") "GoPay" else "ShopeePay", "150.000", Modifier.di(16f, 720f)) {} }
        val kaca = adegan.cari("ubin-gopay")!!; val nama = adegan.cari("nama-gopay")!!
        ubah { id = "shopee" }
        maju(32)
        assertSame(kaca, adegan.cari("ubin-shopee")); assertSame(nama, adegan.cari("nama-shopee"))
        assertNull(adegan.cari("ubin-gopay"))
        assertEquals("tulisan rata kiri tidak bergeser", 0f, nama.x.x, .3f)
        assertEquals(1f, kaca.tekan.x, .01f)
    }

    @Test fun `tulisan menumpang ikut kacanya dan jaraknya ke tepi tetap`() {
        pasang { UbinAkun("dana", "DANA", "80.000", Modifier.di(if (layar == "a") 16f else 210f, 720f)) {} }
        ganti("b")
        repeat(20) {
            maju(16)
            val k = adegan.cari("ubin-dana")!!; val n = adegan.cari("noda-dana")!!
            val tepi = k.tengahX - k.w * k.lebar.x * k.tekan.x / 2
            assertEquals("jarak titik ke tepi kaca", 24f, n.tengahX - tepi, 1.5f)
        }
    }

    @Test fun `tuts menunggu tumpukan kartu lewat`() {
        lateinit var k: KeadaanCoba
        aturan.mainClock.autoAdvance = false
        adegan = Adegan(Jam(true))
        aturan.setContent { k = remember { KeadaanCoba(adegan).also { it.susunan = Susunan.KARTU } }; LayarCoba(k, ukur, false, {}, {}) }
        maju(100)
        ubah { k.susunan = Susunan.PAPAN }
        repeat(40) {
            maju(16)
            val kartu = adegan.cari("kartu-bsi")!!; val atas = kartu.tengahY - kartu.h / 2
            for (t in listOf("1", "4", "7", "000")) adegan.cari("alas-$t")?.let {
                if (it.cy > atas + 60) assertTrue("tuts $t kelihatan ${it.pudar.x} selagi kartunya masih di $atas", it.pudar.x < .35f)
            }
        }
        maju(3000)
        assertEquals(1f, adegan.cari("alas-000")!!.pudar.x, 0f)
    }

    @Test fun `gerak otomatis layar uji selesai sekitar 10 detik lalu diam`() {
        lateinit var k: KeadaanCoba
        var mulai by mutableStateOf(false)
        aturan.mainClock.autoAdvance = false
        adegan = Adegan(Jam(true))
        aturan.setContent {
            k = remember { KeadaanCoba(adegan) }
            LaunchedEffect(mulai) { if (mulai) k.jalankan() }
            LayarCoba(k, ukur, false, {}, {})
        }
        maju(100)
        ubah { mulai = true }
        var lama = 0L
        do { maju(16); aturan.runOnUiThread { Snapshot.sendApplyNotifications() }; lama += 16 } while (k.berjalan && lama < 20_000)
        assertTrue("lamanya $lama ms", lama in 9_000..12_000)
        maju(5000)
        assertFalse(adegan.jam.sibuk)
        listOf("bsi", "livin", "brimo", "dana", "shopee", "gopay").forEach { assertNotNull(adegan.cari("ubin-$it")) }
    }

    @Test fun `angka kinerja dihitung dari jarak antarbingkai`() {
        // 100 bingkai di 120 Hz, lalu satu lompatan 25 ms dan satu 50 ms.
        val v = LongArray(103); for (i in 1..100) v[i] = v[i - 1] + 8_333_333
        v[101] = v[100] + 25_100_000; v[102] = v[101] + 50_000_000
        val h = Pengukur.hitung(v, LongArray(103) { 4_000_000 }, LongArray(103) { 2_000_000 }, 1, 120f)
        assertEquals(103, h.bingkai); assertEquals(2, h.telat120); assertEquals(2, h.telat60)
        assertEquals(8.33f, h.selang95, .01f); assertEquals(4f, h.kerjaRata, .001f); assertEquals(2f, h.gpu95, .001f)
        assertTrue(h.teks().startsWith("UJI GERAK SALDO"))
    }

    @Test fun `benda yang hilang dilupakan dan lapisannya dilepas`() {
        var ada by mutableStateOf(true)
        pasang { if (ada) Spacer(Modifier.di(10f, 10f, 40f, 40f).benda("sebentar")) }
        assertNotNull(adegan.cari("sebentar"))
        ubah { ada = false }
        maju(500)
        assertNull(adegan.cari("sebentar"))
        assertFalse(adegan.jam.sibuk)
    }

    @Test fun `isian angka menerima angka saja dan tetap polos`() {
        val isi = TextFieldState()
        pasang { Isian(isi, "ketik di sini", "Sisa saldo", Modifier.di(16f, 300f, 200f), angka = true) }
        aturan.onNode(hasSetTextAction()).performTextInput("Rp1.250.000")
        maju(100)
        assertEquals("1250000", isi.text.toString())
    }

    @Test fun `huruf besar di pengaturan HP tidak melebarkan tulisan`() {
        // Batasnya HURUF_MAKS di Panggung.kt.
        aturan.setContent {
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(2f, 1.8f)) {
                Panggung("a", ukur.air(704f), ukur = ukur, gelap = false) {
                    assertEquals(1f, androidx.compose.ui.platform.LocalDensity.current.fontScale, 0f)
                    Spacer(Modifier.di(0f, 0f, 1.dp.value, 1f))
                }
            }
        }
    }
}
