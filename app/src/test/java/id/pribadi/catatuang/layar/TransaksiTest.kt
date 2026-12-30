package id.pribadi.catatuang.layar

import android.view.View
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.AnnotatedString
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import id.pribadi.catatuang.Kendali
import id.pribadi.catatuang.inti.Aksi
import id.pribadi.catatuang.inti.Akun
import id.pribadi.catatuang.inti.Kelompok
import id.pribadi.catatuang.inti.Layar
import id.pribadi.catatuang.inti.Penyamaan
import id.pribadi.catatuang.inti.Status
import id.pribadi.catatuang.inti.Tampil
import id.pribadi.catatuang.inti.saldo
import id.pribadi.catatuang.rupa.Ukur
import id.pribadi.catatuang.rupa.ingatAdegan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

class TransaksiTest : PotretLayar() {
    // ---- potret, namanya sama dengan nomor fotonya

    @Test @Config(qualifiers = KANVAS) fun menunggu() = foto("transaksi", "transaksi-01-menunggu", kanvas)
    @Test @Config(qualifiers = KANVAS) fun menungguGelap() = foto("transaksi", "transaksi-01-menunggu-gelap", kanvas, gelap = true)
    @Test @Config(qualifiers = KANVAS) fun kenal() = foto("transaksi:kenal", "transaksi-02-kenal", kanvas)
    @Test @Config(qualifiers = KANVAS) fun ketik() = foto("transaksi:ketik", "transaksi-03-ketik", kanvas)
    @Test @Config(qualifiers = KANVAS) fun semua() = foto("transaksi:semua", "transaksi-04-semua", kanvas)
    @Test @Config(qualifiers = KANVAS) fun gantiAkun() = foto("transaksi:akun", "transaksi-05-akun", kanvas)
    @Test @Config(qualifiers = KANVAS) fun sisa() = foto("transaksi:sisa", "transaksi-06-sisa", kanvas)
    @Test @Config(qualifiers = KANVAS) fun selesai() = foto("transaksi:selesai", "transaksi-07-selesai", kanvas)
    @Test @Config(qualifiers = KANVAS) fun selesaiGelap() = foto("transaksi:selesai", "transaksi-07-selesai-gelap", kanvas, gelap = true)
    @Test @Config(qualifiers = KANVAS) fun batal() = foto("transaksi:batal", "transaksi-08-batal", kanvas)
    @Test @Config(qualifiers = KANVAS) fun batalGelap() = foto("transaksi:batal", "transaksi-08-batal-gelap", kanvas, gelap = true)
    @Test @Config(qualifiers = KANVAS) fun lama() = foto("transaksi:lama", "transaksi-09-lama", kanvas)
    @Test @Config(qualifiers = KANVAS) fun belum() = foto("transaksi:belum", "transaksi-10-belum", kanvas)

    @Test fun menungguA55() = fotoA55(Contoh.kendali("transaksi"), "01-menunggu")
    @Test fun kenalA55() = fotoA55(Contoh.kendali("transaksi:kenal"), "02-kenal")
    @Test fun ketikA55() = fotoA55(Contoh.kendali("transaksi:ketik"), "03-ketik")
    @Test fun semuaA55() = fotoA55(Contoh.kendali("transaksi:semua"), "04-semua")
    @Test fun gantiAkunA55() = fotoA55(Contoh.kendali("transaksi:akun"), "05-akun")
    @Test fun sisaA55() = fotoA55(Contoh.kendali("transaksi:sisa"), "06-sisa")
    @Test fun selesaiA55() = fotoA55(Contoh.kendali("transaksi:selesai"), "07-selesai")
    @Test fun batalA55() = fotoA55(Contoh.kendali("transaksi:batal"), "08-batal")
    @Test fun lamaA55() = fotoA55(Contoh.kendali("transaksi:lama"), "09-lama")
    @Test fun belumA55() = fotoA55(Contoh.kendali("transaksi:belum"), "10-belum")

    /** Tiga saran sekaligus: kertasnya paling tinggi. */
    @Test fun tigaSaranA55() = fotoA55(Contoh.kendali("transaksi").also { it.jalankan(Aksi.KetikToko("ko")); it.jalankan(Aksi.KetikToko("k")) }, "11-saran")

    @Test @Config(qualifiers = KANVAS) fun tanyaSatu() = potretTanya(bertanya(60, dibuka = 180), "satu", kanvas)
    @Test @Config(qualifiers = KANVAS) fun tanyaDua() = potretTanya(bertanya(120, 60, dibuka = 180), "dua", kanvas)
    @Test @Config(qualifiers = KANVAS) fun tanyaTiga() = potretTanya(bertanya(150, 90, 30, dibuka = 180), "tiga", kanvas)
    @Test @Config(qualifiers = KANVAS) fun tanyaSatuGelap() = potretTanya(bertanya(60, dibuka = 180), "satu-gelap", kanvas, gelap = true)
    @Test fun tanyaSatuA55() = fotoA55(bertanya(60, dibuka = 180), "tanya-satu")
    @Test fun tanyaDuaA55() = fotoA55(bertanya(120, 60, dibuka = 180), "tanya-dua")
    @Test fun tanyaTigaA55() = fotoA55(bertanya(150, 90, 30, dibuka = 180), "tanya-tiga")

    /** Lewat tengah malam dan lebih dari empat pilihan: tulisannya paling panjang, dan daftarnya digulir. */
    @Test fun tanyaLimaA55() = fotoA55(bertanya(840, 760, 300, 180, 60, dibuka = 900), "tanya-lima")

    @Test fun yakinHapusA55() = fotoA55(Contoh.kendali("transaksi:selesai").also { it.jalankan(Aksi.Hapus) }, "yakin")
    @Test fun nominalKosongA55() = fotoA55(Contoh.kendali("transaksi").also { it.jalankan(Aksi.KetikNominal("")) }, "kosong")

    private fun fotoA55(kendali: Kendali, nama: String) { pasang(kendali, a55); periksaLetak(kendali, a55); potret("transaksi-a55-$nama") }

    private fun potretTanya(kendali: Kendali, nama: String, ukur: Ukur, gelap: Boolean = false) {
        pasang(kendali, ukur, gelap); periksaLetak(kendali, ukur); potret("transaksi-tanya-$nama")
    }

    private fun atas(kunci: String) = adegan.cari(kunci)!!.run { tengahY - tinggiKini / 2 }
    private fun bawah(kunci: String) = adegan.cari(kunci)!!.run { tengahY + tinggiKini / 2 }

    private fun periksaLetak(kendali: Kendali, ukur: Ukur) {
        aturan.waitForIdle()
        val x = kendali.keadaan.transaksi!!
        val air = adegan.air.atas.x
        assertTrue("stiker di bawah tombol kepala", atas("nunggu-${x.id}") >= ukur.atasAman + 44f)
        assertTrue("nominal tidak menimpa kertasnya", bawah("nominal") <= atas("kartu"))
        assertTrue("kertas tidak masuk air: ${bawah("kartu")} dan $air", bawah("kartu") <= air + .5f)
        assertTrue("kaca akun di dalam air", atas("ubin-${x.akun.id}") >= air + 20f)
        assertTrue("tombol bawah di atas bilah navigasi", bawah("utama") <= ukur.batasBawah && bawah("kiri") <= ukur.batasBawah)
    }

    @Test fun `tinggi air sama dengan desain`() {
        val harap = mapOf(
            "transaksi" to 589f, "transaksi:kenal" to 589f, "transaksi:ketik" to 589f, "transaksi:semua" to 481f, "transaksi:akun" to 477f,
            "transaksi:sisa" to 589f, "transaksi:selesai" to 589f, "transaksi:batal" to 703f, "transaksi:lama" to 589f, "transaksi:belum" to 589f,
        )
        harap.forEach { (nama, atas) ->
            val k = Contoh.kendali(nama)
            val letak = airTransaksi(Tampil.transaksi(k.keadaan, k.kini, k.zona)!!, kanvas)
            assertEquals(nama, atas, letak.atas, .01f)
            assertEquals(nama, if (nama == "transaksi:batal") 100f else 1200f, letak.jangkau, 0f)
        }
    }

    // ---- gerak, dipotret di tengah jalan

    private fun gerak(contoh: String, aksi: Aksi, nama: String) {
        val kendali = Contoh.kendali(contoh)
        aturan.mainClock.autoAdvance = false
        pasang(kendali, a55)
        aturan.mainClock.advanceTimeBy(200)
        potret("transaksi-$nama-0") // yang memudar baru punya gambar kalau layarnya pernah digambar
        ubah { kendali.jalankan(aksi) }
        var lalu = 0L
        for (t in listOf(64L, 160L, 256L, 352L, 480L)) { aturan.mainClock.advanceTimeBy(t - lalu); lalu = t; potret("transaksi-$nama-$t") }
        aturan.mainClock.advanceTimeBy(6000)
        assertFalse("sesudah itu diam", adegan.jam.sibuk)
        potret("transaksi-$nama-akhir")
    }

    @Test fun gerakSelesai() = gerak("transaksi:kenal", Aksi.Selesai, "gerak-selesai")
    @Test fun gerakBatalkan() = gerak("transaksi", Aksi.Batalkan, "gerak-batalkan")
    @Test fun gerakBukaAkun() = gerak("transaksi", Aksi.BukaPilihanAkun, "gerak-akun")

    // ---- perilaku

    private fun kendali(contoh: String) = Contoh.kendali(contoh, jamSentuh = { aturan.mainClock.currentTime })

    private fun buka(contoh: String): Kendali = kendali(contoh).also { pasang(it, a55) }

    /** Transaksi contoh yang dibuka [dibuka] menit lalu, dan akunnya disamakan tiap [menitLalu] sesudahnya. Selesai sudah ditekan. */
    private fun bertanya(vararg menitLalu: Long, dibuka: Long): Kendali {
        val k = Contoh.keadaan("transaksi")
        val kini = Contoh.jam("transaksi")
        val c = k.catatan
        val x = k.transaksi!!
        val catatan = c.copy(
            nomor = c.nomor + menitLalu.size,
            tx = c.tx.map { if (it.id == x.id) it.copy(t = kini - dibuka * 60_000) else it },
            sama = c.sama + menitLalu.toList().mapIndexed { i, m -> Penyamaan(c.nomor + 1 + i, x.akun, kini - m * 60_000, 150_000L) },
        )
        return Contoh.kendali(k.copy(catatan = catatan), kini, jamSentuh = { aturan.mainClock.currentTime }).also { it.jalankan(Aksi.Selesai) }
    }

    private fun tekan(n: SemanticsNodeInteraction) {
        aturan.mainClock.advanceTimeBy(600) // melewati penjaga ketukan ganda
        n.performClick()
        aturan.waitForIdle()
    }

    private fun tekan(teks: String) = tekan(aturan.onNodeWithText(teks))
    private fun isian(petunjuk: String) = aturan.onNode(SemanticsMatcher.expectValue(SemanticsProperties.HintText, petunjuk))
    private fun isi(petunjuk: String) = isian(petunjuk).fetchSemanticsNode().config[SemanticsProperties.EditableText].text
    private val toko get() = isian("Nama toko")
    private val nominal get() = isian("Nominal, bisa dibetulkan")

    @Test fun `Selesai menyelesaikan, lalu bisa jadi Dibatalkan dan kembali lagi`() {
        val k = buka("transaksi:kenal")
        tekan("Selesai")
        assertEquals(Status.SELESAI, k.keadaan.transaksi!!.status)
        assertEquals(140_000L, k.keadaan.catatan.saldo(Akun.GOPAY))
        aturan.onNodeWithText("Beres").assertExists()
        aturan.onNodeWithText("Hapus").assertExists()
        tekan("Jadi Dibatalkan")
        assertEquals(Status.DIBATALKAN, k.keadaan.transaksi!!.status)
        assertEquals(150_000L, k.keadaan.catatan.saldo(Akun.GOPAY))
        assertEquals("lingkarannya surut", 100f, adegan.air.jangkau.t, 0f)
        aturan.onNodeWithText("Makan").assertDoesNotExist()
        tekan("Jadi Selesai")
        assertEquals(Status.SELESAI, k.keadaan.transaksi!!.status)
        assertEquals(1200f, adegan.air.jangkau.t, 0f)
    }

    @Test fun `Batalkan tidak mengubah saldo`() {
        val k = buka("transaksi")
        tekan("Batalkan")
        assertEquals(Status.DIBATALKAN, k.keadaan.transaksi!!.status)
        assertEquals(150_000L, k.keadaan.catatan.saldo(Akun.GOPAY))
        aturan.onNodeWithText("Dibatalkan").assertExists()
    }

    @Test fun `kelompok bisa dipilih, juga yang di balik Semua`() {
        val k = buka("transaksi")
        tekan("Makan")
        assertEquals(Kelompok.MAKAN, k.keadaan.transaksi!!.kel)
        aturan.onNodeWithText("Makan").assertIsSelected()
        tekan("Semua")
        tekan("Transfer ke orang")
        assertEquals(Kelompok.ORANG, k.keadaan.transaksi!!.kel)
        tekan("Tutup")
        // Yang terpilih tetap kelihatan sesudah daftarnya ditutup.
        aturan.onNodeWithText("Transfer ke orang").assertIsSelected()
    }

    @Test @Config(qualifiers = KANVAS) fun `lima kelompok lain disusun 3 lalu 2, selebar layar`() {
        pasang(Contoh.kendali("transaksi:semua"), kanvas)
        aturan.waitForIdle()
        val letak = listOf("Tagihan", "Hiburan", "Kesehatan", "Transfer ke orang", "Tarik tunai")
            .map { aturan.onNodeWithText(it).fetchSemanticsNode().boundsInRoot.run { listOf(left / 2, top / 2, right / 2) } }
        val harap = listOf(listOf(16f, 695f, 137.3f), listOf(145.3f, 695f, 266.7f), listOf(274.7f, 695f, 396f), listOf(16f, 749f, 202f), listOf(210f, 749f, 396f))
        harap.zip(letak).forEach { (a, b) -> a.zip(b).forEach { (x, y) -> assertEquals("$letak", x, y, .6f) } }
    }

    @Test fun `baris waktu membuka Betulkan`() {
        val k = buka("transaksi:selesai")
        val id = k.keadaan.tempat.txId
        tekan(aturan.onNode(hasContentDescription("betulkan waktu dan jenisnya", substring = true)))
        assertEquals(Layar.CATAT, k.keadaan.layar)
        assertEquals(id, k.keadaan.tempat.catat!!.id)
    }

    @Test fun `huruf terakhir nama toko ikut waktu Betulkan ditekan cepat`() {
        val k = buka("transaksi:selesai")
        aturan.mainClock.advanceTimeBy(600)
        aturan.mainClock.autoAdvance = false
        val ketik = toko.fetchSemanticsNode().config[SemanticsActions.SetText].action!!
        val betulkan = aturan.onNode(hasContentDescription("betulkan waktu dan jenisnya", substring = true)).fetchSemanticsNode().config[SemanticsActions.OnClick].action!!
        aturan.runOnUiThread { ketik(AnnotatedString("Kopi Pojok 2")); betulkan() }
        aturan.mainClock.autoAdvance = true
        aturan.waitForIdle()
        assertEquals("Kopi Pojok 2", k.keadaan.tempat.catat!!.toko)
    }

    @Test fun `ganti akun memakai kaca yang sama`() {
        val k = buka("transaksi")
        val kaca = adegan.cari("ubin-gopay")!!
        val titik = adegan.cari("noda-gopay")!!
        tekan("GoPay")
        tekan("ShopeePay")
        assertEquals(Akun.SHOPEE, k.keadaan.transaksi!!.akun)
        assertSame(kaca, adegan.cari("ubin-shopee"))
        assertSame(titik, adegan.cari("noda-shopee"))
        assertNull(adegan.cari("ubin-gopay"))
        aturan.onNodeWithText("BSI").assertDoesNotExist()
    }

    @Test fun `Hapus minta dipastikan, dan ketukan beruntun tidak menghapus`() {
        val k = buka("transaksi:selesai")
        val id = k.keadaan.tempat.txId
        fun ketuk(teks: String) {
            aturan.onNodeWithText(teks).performClick()
            ubah {}
            aturan.mainClock.advanceTimeBy(48)
        }
        aturan.waitForIdle()
        aturan.mainClock.autoAdvance = false // jarak antarketukannya yang diuji
        ketuk("Hapus")
        ketuk("Yakin hapus?")
        assertTrue("belum terhapus", k.keadaan.catatan.tx.any { it.id == id })
        aturan.mainClock.advanceTimeBy(600)
        ketuk("Yakin hapus?")
        assertTrue("terhapus", k.keadaan.catatan.tx.none { it.id == id })
        assertEquals(Layar.BERANDA, k.keadaan.layar)
    }

    @Test fun `ekor koma yang dibuang tidak membatalkan Yakin hapus`() {
        val k = buka("transaksi:selesai")
        nominal.performTextReplacement("25000,5")
        aturan.waitForIdle()
        assertEquals("25.000,5", isi("Nominal, bisa dibetulkan"))
        tekan("Hapus")
        assertTrue(k.keadaan.tempat.yakin)
        assertEquals(25_000L, k.keadaan.transaksi!!.n)
        assertEquals("25.000", isi("Nominal, bisa dibetulkan"))
    }

    @Test fun `Beres membuka layar asalnya`() {
        val k = buka("transaksi:selesai")
        tekan("Beres")
        assertEquals(Layar.BERANDA, k.keadaan.layar)
    }

    @Test fun `panah kembali tidak membuang apa pun`() {
        val k = buka("transaksi:kenal")
        tekan(aturan.onNodeWithContentDescription("Kembali, catatannya tetap tersimpan"))
        assertEquals(Layar.BERANDA, k.keadaan.layar)
        assertEquals(Status.MENUNGGU, k.keadaan.catatan.tx.single { it.id == 47L }.status)
    }

    @Test fun `nama toko yang diketik cepat tidak hilang, dan sarannya bisa dipilih`() {
        val k = buka("transaksi")
        for (h in "Warung B") toko.performTextInput(h.toString())
        aturan.waitForIdle()
        assertEquals("Warung B", isi("Nama toko"))
        assertEquals("Warung B", k.keadaan.transaksi!!.toko)
        tekan("Warung Bu Sri")
        assertEquals("Warung Bu Sri", isi("Nama toko"))
        assertEquals("Warung Bu Sri", k.keadaan.transaksi!!.toko)
        aturan.onNodeWithText("Kepilih sendiri, dari Warung Bu Sri").assertExists()
        tekan("Selesai")
        assertEquals("Warung Bu Sri", isi("Nama toko"))
    }

    @Test fun `nominal baru masuk catatan sesudah isiannya ditinggal`() {
        val k = buka("transaksi")
        nominal.performTextReplacement("25000")
        aturan.waitForIdle()
        assertEquals("25.000", isi("Nominal, bisa dibetulkan"))
        assertEquals("belum ditulis", 10_000L, k.keadaan.transaksi!!.n)
        aturan.onNodeWithText("125.000").assertExists()
        nominal.performImeAction()
        aturan.waitForIdle()
        assertEquals(25_000L, k.keadaan.transaksi!!.n)
        assertNull(k.keadaan.tempat.nominalTx)
        assertEquals("25.000", isi("Nominal, bisa dibetulkan"))
    }

    @Test fun `nominal kosong mematikan Selesai, dan kembali ke yang lama waktu ditinggal`() {
        val k = buka("transaksi")
        nominal.performTextReplacement("")
        aturan.waitForIdle()
        aturan.onNodeWithText("Isi nominalnya dulu").assertIsNotEnabled()
        // Menyentuh tempat kosong di antara kertas dan air juga meninggalkan isiannya.
        aturan.onRoot().performTouchInput { click(Offset(centerX, (adegan.air.atas.x - 60f) * width / 412f)) }
        aturan.waitForIdle()
        assertEquals("10.000", isi("Nominal, bisa dibetulkan"))
        assertEquals(10_000L, k.keadaan.transaksi!!.n)
        aturan.onNodeWithText("Selesai").assertExists()
    }

    @Test fun `sisa saldo dihitung selagi diketik dan dipakai waktu Selesai`() {
        val k = buka("transaksi:kenal")
        for (h in "132000") isian("Sisa saldo sekarang").performTextInput(h.toString())
        aturan.waitForIdle()
        assertEquals("132.000", isi("Sisa saldo sekarang"))
        aturan.onNodeWithText("8.000 masuk Tidak tercatat").assertExists()
        tekan("Selesai")
        assertEquals(132_000L, k.keadaan.catatan.saldo(Akun.GOPAY))
        aturan.onNodeWithText("8.000 masuk Tidak tercatat").assertDoesNotExist()
    }

    /** HP yang macet bisa memproses ketikan terakhir dan ketukan Selesai sekaligus. Angka yang tertinggal berarti saldonya salah. */
    @Test fun `angka terakhir sisa saldo tidak tertinggal waktu Selesai ditekan cepat`() {
        val k = buka("transaksi:kenal")
        isian("Sisa saldo sekarang").performTextInput("13200")
        aturan.waitForIdle()
        aturan.mainClock.advanceTimeBy(600)
        aturan.mainClock.autoAdvance = false
        val ketik = isian("Sisa saldo sekarang").fetchSemanticsNode().config[SemanticsActions.SetText].action!!
        val selesai = aturan.onNodeWithText("Selesai").fetchSemanticsNode().config[SemanticsActions.OnClick].action!!
        aturan.runOnUiThread { ketik(AnnotatedString("132000")); selesai() }
        aturan.mainClock.autoAdvance = true
        aturan.waitForIdle()
        assertEquals(Status.SELESAI, k.keadaan.transaksi!!.status)
        assertEquals(132_000L, k.keadaan.catatan.saldo(Akun.GOPAY))
    }

    /** Sama untuk nominalnya, sejak tombolnya bisa ditekan selagi papan ketik terbuka. */
    @Test fun `angka terakhir nominal tidak tertinggal waktu Selesai atau Beres ditekan cepat`() {
        lateinit var k: Kendali
        val asal = mutableStateOf("transaksi:kenal")
        aturan.setContent {
            key(asal.value) { k = remember { kendali(asal.value) }; adegan = ingatAdegan(); AppSaldo(k, a55, false, adegan) }
        }
        for ((contoh, tombol) in listOf("transaksi:kenal" to "Selesai", "transaksi:selesai" to "Beres")) {
            ubah { asal.value = contoh }
            aturan.waitForIdle()
            val id = k.keadaan.tempat.txId
            nominal.performTextReplacement("2500")
            aturan.waitForIdle()
            aturan.mainClock.advanceTimeBy(600)
            aturan.mainClock.autoAdvance = false
            val ketik = nominal.fetchSemanticsNode().config[SemanticsActions.SetText].action!!
            val tekan = aturan.onNodeWithText(tombol).fetchSemanticsNode().config[SemanticsActions.OnClick].action!!
            aturan.runOnUiThread { ketik(AnnotatedString("25000")); tekan() }
            aturan.mainClock.autoAdvance = true
            aturan.waitForIdle()
            assertEquals(tombol, 25_000L, k.keadaan.catatan.tx.single { it.id == id }.n)
            assertEquals(tombol, Status.SELESAI, k.keadaan.catatan.tx.single { it.id == id }.status)
            assertNull(tombol, k.keadaan.tempat.nominalTx)
        }
        assertEquals(Layar.BERANDA, k.keadaan.layar)
    }

    @Test fun `mengetik selagi ditanya menutup pertanyaannya, dan Selesai menanyakannya lagi`() {
        val k = bertanya(60, dibuka = 180)
        pasang(k, a55)
        for (petunjuk in listOf("Nama toko", "Sisa saldo sekarang", "Nominal, bisa dibetulkan")) {
            assertTrue(k.keadaan.tempat.bertanya)
            tekan(isian(petunjuk))
            papanKetik(814)
            aturan.onNodeWithText("Sebelum atau sesudah?").assertDoesNotExist()
            tekan("Selesai")
            papanKetik(0)
            aturan.onNodeWithContentDescription("Sebelum GoPay disamakan").assertExists()
            assertEquals(Status.MENUNGGU, k.keadaan.transaksi!!.status)
        }
    }

    @Test fun `kertas yang pernah terangkat papan ketik tidak meloncat waktu sarannya hilang`() {
        val k = buka("transaksi")
        tekan(toko)
        papanKetik(814)
        ubah { k.jalankan(Aksi.KetikToko("ko")); k.jalankan(Aksi.KetikToko("k")) }
        aturan.waitForIdle()
        val terangkat = atas("kartu")
        papanKetik(0)
        val diam = atas("kartu")
        assertTrue("kertasnya memang sempat terangkat: $terangkat dan $diam", diam - terangkat > 30f)
        aturan.mainClock.autoAdvance = false
        ubah { k.jalankan(Aksi.PilihSaran("Kopi Pojok")) }
        repeat(30) {
            aturan.mainClock.advanceTimeBy(16)
            assertEquals("bingkai $it", diam, atas("kartu"), 8f)
        }
    }

    @Test fun `mengetik nama toko menutup daftar akun dulu`() {
        val k = buka("transaksi:akun")
        tekan(toko)
        assertFalse(k.keadaan.tempat.pilihAkun)
        toko.performTextInput("ko")
        aturan.waitForIdle()
        assertEquals("ko", k.keadaan.transaksi!!.toko)
        assertTrue(bawah("kartu") <= adegan.air.atas.x + .5f)
    }

    @Test fun `menjawab sebelum disamakan langsung Selesai dan saldonya tetap`() {
        val k = bertanya(60, dibuka = 180)
        pasang(k, a55)
        aturan.onNodeWithText("Sebelum atau sesudah?").assertIsNotEnabled()
        aturan.onNodeWithText("Makan").assertDoesNotExist()
        tekan(aturan.onNodeWithContentDescription("Sebelum GoPay disamakan"))
        assertEquals(Status.SELESAI, k.keadaan.transaksi!!.status)
        assertEquals(150_000L, k.keadaan.catatan.saldo(Akun.GOPAY))
        aturan.onNodeWithText("Makan").assertExists()
    }

    @Test fun `menjawab sesudah disamakan mengurangi saldo`() {
        val k = bertanya(120, 60, dibuka = 180)
        pasang(k, a55)
        tekan(aturan.onNodeWithContentDescription("Sesudah GoPay disamakan"))
        assertEquals(Status.SELESAI, k.keadaan.transaksi!!.status)
        assertEquals(140_000L, k.keadaan.catatan.saldo(Akun.GOPAY))
    }

    // ---- papan ketik HP

    @Test fun `di layar yang terlalu pendek untuk tombolnya cuma kertasnya yang naik`() {
        assertEquals("tepat 12 di atas papan ketik", 40f, naikUntukPapan(500f, 421f, 893f, 60f), .01f)
        assertEquals("nominalnya tidak menabrak kepala layar", 60f, naikUntukPapan(500f, 700f, 893f, 60f), 0f)
        assertEquals("tidak ada yang diketik", 0f, naikUntukPapan(0f, 421f, 893f, 60f), 0f)
    }

    @Test fun `papan ketik yang sangat tinggi menggeser kertasnya, bukan airnya`() {
        buka("transaksi")
        tekan(toko)
        val diam = bawah("kartu")
        val air = adegan.air.atas.x
        papanKetik(1400)
        val satuan = 1400f / (2.625f * a55.skala)
        assertEquals("12 di atas papan ketik", a55.tinggi - satuan - 12f, bawah("kartu"), 1f)
        assertEquals(air, adegan.air.atas.x, 0f)
        papanKetik(0)
        assertEquals(diam, bawah("kartu"), .5f)
    }

    /** Tinggi papan ketik Samsung kira-kira 280 sampai 340 dp, tergantung baris angka dan sarannya. */
    @Test fun `selagi papan ketik terbuka kedua tombolnya naik ke atasnya dan kertasnya tidak tertutup`() {
        for (contoh in listOf("transaksi", "transaksi:selesai", "transaksi:batal")) for (papan in 200..420 step 10) {
            val apa = "$contoh, papan ketik $papan"
            val u = ukurDiAtasPapan(a55, papan.toFloat())!!
            val k = Contoh.kendali(contoh)
            val air = airTransaksi(Tampil.transaksi(k.keadaan, k.kini, k.zona)!!, a55, papan.toFloat())
            assertEquals(apa, u.bawah(799f), air.atas, .01f)
            assertTrue("$apa: tombolnya tertutup", u.bawah(883f) <= a55.tinggi - papan / a55.skala - 11f)
            assertTrue("$apa: kertasnya masuk air", 369.8f + 10f - 60.1f <= air.atas)
        }
        assertNull("tertutup", ukurDiAtasPapan(a55, 0f))
        assertNull("cuma bilah navigasi", ukurDiAtasPapan(a55, 48f))
        assertNull("tidak muat", ukurDiAtasPapan(a55, 533f))
    }

    private fun periksaTerangkat(papanDp: Float) {
        val papan = a55.tinggi - papanDp / a55.skala
        val air = adegan.air.atas.x
        for (b in listOf("kiri", "utama")) {
            assertTrue("$b tertutup papan ketik: ${bawah(b)} dan $papan", bawah(b) <= papan - 11f)
            assertTrue("$b di dalam air", atas(b) >= air + 20f)
        }
        assertTrue("kertas tidak masuk air: ${bawah("kartu")} dan $air", bawah("kartu") <= air + .5f)
        assertTrue("nominal di bawah kepala layar", atas("nominal") >= a55.atasAman + 43f)
    }

    private fun fotoPapan(contoh: String, petunjuk: String, nama: String, dp: Float, gelap: Boolean = false, isi: (Kendali) -> Unit = {}) {
        val k = kendali(contoh)
        pasang(k, a55, gelap)
        tekan(isian(petunjuk))
        papanKetik((dp * 2.625f).toInt())
        ubah { isi(k) }
        aturan.waitForIdle()
        periksaTerangkat(dp)
        potret("transaksi-a55-papan-$nama")
    }

    @Test fun papanToko() = fotoPapan("transaksi", "Nama toko", "toko", 310f)
    @Test fun papanSaran() = fotoPapan("transaksi", "Nama toko", "saran", 310f) { it.jalankan(Aksi.KetikToko("ko")); it.jalankan(Aksi.KetikToko("k")) }
    @Test fun papanSaranTinggi() = fotoPapan("transaksi", "Nama toko", "saran-tinggi", 345f) { it.jalankan(Aksi.KetikToko("ko")); it.jalankan(Aksi.KetikToko("k")) }
    @Test fun papanSisa() = fotoPapan("transaksi:kenal", "Sisa saldo sekarang", "sisa", 310f) { it.jalankan(Aksi.KetikSisa("132000")) }
    @Test fun papanSisaGelap() = fotoPapan("transaksi:kenal", "Sisa saldo sekarang", "sisa-gelap", 310f, gelap = true) { it.jalankan(Aksi.KetikSisa("132000")) }
    @Test fun papanNominal() = fotoPapan("transaksi:selesai", "Nominal, bisa dibetulkan", "nominal", 310f) { it.jalankan(Aksi.KetikNominal("25000")) }

    @Test fun `Selesai bisa ditekan tanpa menutup papan ketik, lalu semuanya turun lagi`() {
        val k = buka("transaksi:kenal")
        val y = adegan.cari("utama")!!.tengahY
        val air = adegan.air.atas.x
        isian("Sisa saldo sekarang").performTextInput("132000")
        papanKetik(814) // 310 dp
        assertTrue("tombolnya naik", adegan.cari("utama")!!.tengahY < y - 200f)
        aturan.onNodeWithText("Makan").assertDoesNotExist()
        tekan("Selesai")
        assertEquals(Status.SELESAI, k.keadaan.transaksi!!.status)
        assertEquals(132_000L, k.keadaan.catatan.saldo(Akun.GOPAY))
        papanKetik(0)
        assertEquals(y, adegan.cari("utama")!!.tengahY, .5f)
        assertEquals(air, adegan.air.atas.x, .5f)
        aturan.onNodeWithText("Makan").assertExists()
        assertFalse("sesudah itu diam", adegan.jam.sibuk)
    }

    @Test fun `ketukan tepat waktu tombolnya terangkat tidak menyelesaikan transaksi`() {
        val k = buka("transaksi")
        tekan(toko)
        aturan.mainClock.advanceTimeBy(600)
        aturan.mainClock.autoAdvance = false
        ubah { kirimPapan(814) }
        aturan.mainClock.advanceTimeBy(64)
        aturan.onNodeWithText("Selesai").performClick()
        ubah {}
        aturan.mainClock.advanceTimeBy(64)
        assertEquals(Status.MENUNGGU, k.keadaan.transaksi!!.status)
        aturan.mainClock.advanceTimeBy(600)
        aturan.onNodeWithText("Selesai").performClick()
        ubah {}
        aturan.mainClock.advanceTimeBy(64)
        assertEquals(Status.SELESAI, k.keadaan.transaksi!!.status)
    }

    /** Dipotret di tengah jalan: tombol naik, kaca akun memudar, lalu sebaliknya. */
    @Test fun gerakPapan() {
        val k = kendali("transaksi:kenal")
        pasang(k, a55)
        tekan(toko)
        aturan.mainClock.autoAdvance = false
        for ((nama, px) in listOf("buka" to 814, "tutup" to 0)) {
            ubah { kirimPapan(px) }
            var lalu = 0L
            for (t in listOf(32L, 96L, 176L, 288L, 448L)) { aturan.mainClock.advanceTimeBy(t - lalu); lalu = t; potret("transaksi-papan-$nama-$t") }
            aturan.mainClock.advanceTimeBy(5000)
            assertFalse(adegan.jam.sibuk)
        }
    }

    private fun kirimPapan(px: Int) {
        val isi = WindowInsetsCompat.Builder().setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, px)).build()
        ViewCompat.dispatchApplyWindowInsets(adegan.tampilan!!.parent as View, isi)
    }

    private fun papanKetik(px: Int) {
        ubah { kirimPapan(px) }
        aturan.waitForIdle()
    }
}
