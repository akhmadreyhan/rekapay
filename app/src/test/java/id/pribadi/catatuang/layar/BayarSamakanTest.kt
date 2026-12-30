package id.pribadi.catatuang.layar

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import id.pribadi.catatuang.Kendali
import id.pribadi.catatuang.inti.Aksi
import id.pribadi.catatuang.inti.Akun
import id.pribadi.catatuang.inti.Efek
import id.pribadi.catatuang.inti.Layar
import id.pribadi.catatuang.inti.Status
import id.pribadi.catatuang.inti.Tampil
import id.pribadi.catatuang.inti.saldo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

/** Layar Bayar dan Samakan saldo: potretnya, dan tombolnya ditekan dengan sentuhan sungguhan. */
class BayarSamakanTest : PotretLayar() {
    private val efek = mutableListOf<Efek>()

    // Sentuhan buatan membawa jam tes, jadi penjaga ketukannya harus membaca jam yang sama.
    private fun kendali(contoh: String, terpasang: Set<Akun> = Akun.entries.toSet()): Kendali =
        Contoh.kendali(contoh, terpasang, efek) { aturan.mainClock.currentTime }

    /** Lewat dari semua jeda penjaga ketukan, dan semua geraknya selesai. */
    private fun diam() { ubah {}; aturan.mainClock.advanceTimeBy(500); aturan.waitForIdle() }

    private fun tombol(teks: String) = aturan.onNode(hasText(teks) and hasClickAction())
    private fun tekan(n: SemanticsNodeInteraction) { n.performClick(); diam() }
    private fun tekan(teks: String) = tekan(tombol(teks))
    private fun tekanSebutan(sebutan: String) = tekan(aturan.onNodeWithContentDescription(sebutan))
    private fun ketik(vararg tuts: String) = tuts.forEach { tekan(it) }
    private fun ada(teks: String) { aturan.onNodeWithText(teks).assertExists() }
    private fun kotak(teks: String) = aturan.onNodeWithText(teks).fetchSemanticsNode().boundsInRoot

    // ---- potret di kanvas desain, bisa ditumpuk di atas fotonya

    @Test @Config(qualifiers = KANVAS) fun bayarNol() = foto("bayar:nol", "bayar-nol", kanvas)
    @Test @Config(qualifiers = KANVAS) fun bayarNolGelap() = foto("bayar:nol", "bayar-nol-gelap", kanvas, gelap = true)
    @Test @Config(qualifiers = KANVAS) fun bayar() = foto("bayar", "bayar", kanvas)
    @Test @Config(qualifiers = KANVAS) fun bayarGelap() = foto("bayar", "bayar-gelap", kanvas, gelap = true)
    @Test @Config(qualifiers = KANVAS) fun bayarKurang() = foto("bayar:kurang", "bayar-kurang", kanvas)
    @Test @Config(qualifiers = KANVAS) fun bayarKurangGelap() = foto("bayar:kurang", "bayar-kurang-gelap", kanvas, gelap = true)
    @Test @Config(qualifiers = KANVAS) fun bayarTakAda() = foto("bayar:takada", "bayar-takada", kanvas)
    @Test @Config(qualifiers = KANVAS) fun samakan() = foto("samakan", "samakan", kanvas)
    @Test @Config(qualifiers = KANVAS) fun samakanGelap() = foto("samakan", "samakan-gelap", kanvas, gelap = true)
    @Test @Config(qualifiers = KANVAS) fun samakanKurang() = foto("samakan:kurang", "samakan-kurang", kanvas)
    @Test @Config(qualifiers = KANVAS) fun samakanKurangGelap() = foto("samakan:kurang", "samakan-kurang-gelap", kanvas, gelap = true)
    @Test @Config(qualifiers = KANVAS) fun samakanLebih() = foto("samakan:lebih", "samakan-lebih", kanvas)
    @Test @Config(qualifiers = KANVAS) fun samakanPas() = foto("samakan:pas", "samakan-pas", kanvas)
    @Test @Config(qualifiers = KANVAS) fun samakanAwal() = foto("samakan:awal", "samakan-awal", kanvas)
    @Test @Config(qualifiers = KANVAS) fun samakanPertama() = foto("samakan:pertama", "samakan-pertama", kanvas)
    @Test @Config(qualifiers = KANVAS) fun samakanMenunggu() = foto("samakan:menunggu", "samakan-menunggu", kanvas)
    @Test @Config(qualifiers = KANVAS) fun samakanMenungguGelap() = foto("samakan:menunggu", "samakan-menunggu-gelap", kanvas, gelap = true)
    @Test @Config(qualifiers = KANVAS) fun samakanBetulkan() = foto("samakan:betulkan", "samakan-betulkan", kanvas)

    // ---- potret di ukuran A55

    @Test fun bayarNolA55() = foto("bayar:nol", "bayar-nol-a55", a55)
    @Test fun bayarA55() = foto("bayar", "bayar-a55", a55)
    @Test fun bayarKurangA55() = foto("bayar:kurang", "bayar-kurang-a55", a55)
    @Test fun bayarTakAdaA55() = foto("bayar:takada", "bayar-takada-a55", a55)
    @Test fun samakanA55() = foto("samakan", "samakan-a55", a55)
    @Test fun samakanKurangA55() = foto("samakan:kurang", "samakan-kurang-a55", a55)
    @Test fun samakanLebihA55() = foto("samakan:lebih", "samakan-lebih-a55", a55)
    @Test fun samakanPasA55() = foto("samakan:pas", "samakan-pas-a55", a55)
    @Test fun samakanAwalA55() = foto("samakan:awal", "samakan-awal-a55", a55)
    @Test fun samakanPertamaA55() = foto("samakan:pertama", "samakan-pertama-a55", a55)
    @Test fun samakanMenungguA55() = foto("samakan:menunggu", "samakan-menunggu-a55", a55)
    @Test fun samakanBetulkanA55() = foto("samakan:betulkan", "samakan-betulkan-a55", a55)

    // ---- letak di A55: tidak tertutup bilah dan tidak saling menimpa

    private fun semuaMuat(contoh: String, paling: Int) {
        pasang(kendali(contoh), a55)
        val d = aturan.density.density
        val semua = aturan.onAllNodes(hasClickAction()).fetchSemanticsNodes().map { it.boundsInRoot }
        assertTrue("tombolnya cuma ${semua.size}", semua.size >= paling)
        semua.forEachIndexed { i, a ->
            assertTrue("tertutup bilah status: $a", a.top >= a55.bilahAtasDp * d)
            assertTrue("tertutup bilah navigasi: $a", a.bottom <= (a55.tinggiDp - a55.bilahBawahDp) * d)
            semua.drop(i + 1).forEach { b -> assertFalse("$a menimpa $b", a.overlaps(b)) }
        }
    }

    @Test fun `tombol Bayar muat di A55`() = semuaMuat("bayar:kurang", 1 + 12 + 6)
    @Test fun `tombol Samakan muat di A55`() = semuaMuat("samakan:kurang", 1 + 12 + 1)
    @Test fun `tombol saldo awal muat di A55`() = semuaMuat("samakan:pertama", 2 + 12 + 1)
    @Test fun `tombol Betulkan muat di A55`() = semuaMuat("samakan:betulkan", 2 + 12 + 1)
    @Test fun `tombol yang tertahan muat di A55`() = semuaMuat("samakan:menunggu", 3)

    @Test fun `pertanyaan dan angkanya di antara kartu dan tuts di A55`() {
        pasang(kendali("samakan"), a55)
        val skala = a55.skala * aturan.density.density
        val tanya = kotak("Saldo asli di app GoPay berapa?"); val angka = kotak("Saldo 0"); val tuts = kotak("1")
        assertTrue("$tanya menimpa kartu", tanya.top >= 180 * skala)
        assertTrue("$angka menimpa $tanya", angka.top >= tanya.bottom)
        assertTrue("$tuts menimpa $angka", tuts.top >= angka.bottom)
    }

    // ---- Bayar

    @Test fun `nominal diketik lalu akunnya ditekan`() {
        val k = kendali("bayar:nol")
        val dulu = k.keadaan.catatan.tx.size
        pasang(k, a55)
        aturan.onNodeWithContentDescription("GoPay, ketik nominalnya dulu").assertIsNotEnabled()
        ada("Ketik nominalnya,")
        ketik("2", "5", "7")
        tekanSebutan("Hapus angka")
        ketik("000")
        ada("Nominal 25.000"); ada("Tekan akunnya,")
        tekanSebutan("Bayar 25.000 lewat GoPay, saldo 150.000")
        val x = k.keadaan.transaksi!!
        assertEquals(Layar.TRANSAKSI, k.keadaan.layar)
        assertEquals(25_000L, x.n); assertEquals(Akun.GOPAY, x.akun); assertEquals(Status.MENUNGGU, x.status)
        assertEquals(dulu + 1, k.keadaan.catatan.tx.size)
        assertTrue("dicatat dulu, baru app-nya dibuka", efek[efek.size - 2] is Efek.Simpan)
        assertEquals(Efek.BukaApp(Akun.GOPAY, x.id), efek.last())
    }

    @Test fun `dua ketukan cepat di satu akun cuma satu transaksi`() {
        val k = kendali("bayar")
        val dulu = k.keadaan.catatan.tx.size
        pasang(k, a55)
        aturan.onNodeWithContentDescription("Bayar 10.000 lewat GoPay, saldo 150.000").performTouchInput { click(); advanceEventTime(120); click() }
        diam()
        assertEquals(dulu + 1, k.keadaan.catatan.tx.size)
        assertEquals(Layar.TRANSAKSI, k.keadaan.layar)
        assertEquals(Status.MENUNGGU, k.keadaan.transaksi!!.status)
        assertEquals(1, efek.count { it is Efek.BukaApp })
    }

    @Test fun `app yang tidak ada tidak membuat transaksi, dan nominalnya tetap`() {
        val k = kendali("bayar", terpasang = setOf(Akun.GOPAY))
        val dulu = k.keadaan.catatan
        pasang(k, a55)
        tekanSebutan("Bayar 10.000 lewat BSI, saldo 375.000")
        assertEquals(Layar.BAYAR, k.keadaan.layar)
        assertEquals(dulu, k.keadaan.catatan)
        assertTrue(efek.none { it is Efek.BukaApp })
        ada("App BYOND nggak ada di HP ini"); ada("Nominal 10.000")
        aturan.onNodeWithContentDescription("BSI, app-nya nggak ada di HP ini").assertExists()
        ketik("5")
        ada("Tekan akunnya,"); ada("Nominal 100.005")
        aturan.onNodeWithContentDescription("BSI, app-nya nggak ada di HP ini").assertDoesNotExist()
    }

    @Test fun `tuts yang ditolak batas sembilan angka tidak menggoyang air`() {
        val k = kendali("bayar:nol")
        pasang(k, a55)
        repeat(8) { ketik("9") }
        aturan.mainClock.autoAdvance = false
        assertEquals("airnya sudah diam", 0, adegan.air.jumlah)
        tombol("000").performClick()
        assertEquals("tidak masuk sebagian", "99999999", k.keadaan.tempat.nominal)
        assertEquals(0, adegan.air.jumlah)
        tombol("9").performClick()
        assertEquals("999999999", k.keadaan.tempat.nominal)
        assertEquals(1, adegan.air.jumlah)
    }

    @Test fun `ketikan cepat tidak ada yang hilang, juga sesudah app ditinggal sebentar`() {
        val k = kendali("bayar:nol")
        pasang(k, a55)
        aturan.mainClock.autoAdvance = false
        listOf("1", "2", "000").forEach { tombol(it).performClick() } // tanpa menunggu layarnya disusun ulang
        aturan.mainClock.autoAdvance = true
        diam()
        assertEquals("12000", k.keadaan.tempat.nominal)
        ubah { k.jalankan(Aksi.KeBelakang); k.segarkanJam() }
        diam()
        ada("Nominal 12.000")
    }

    // ---- Samakan

    @Test fun `saldo asli diketik, selisihnya kelihatan, lalu disamakan`() {
        val k = kendali("samakan")
        pasang(k, a55)
        tombol("Ketik saldonya dulu").assertIsNotEnabled()
        ada("kehitung begitu diketik")
        ketik("9", "0", "000")
        ada("Saldo 90.000"); ada("masuk Tidak tercatat"); ada("60.000")
        tekan("Samakan")
        assertEquals(90_000L, k.keadaan.catatan.saldo(Akun.GOPAY))
        assertFalse(k.keadaan.layar == Layar.SAMAKAN)
    }

    @Test fun `kembali tidak menyimpan apa pun`() {
        val k = kendali("samakan")
        val dulu = k.keadaan.catatan
        pasang(k, a55)
        ketik("9", "000")
        tekanSebutan("Kembali tanpa menyimpan")
        assertEquals(dulu, k.keadaan.catatan)
        assertTrue(efek.isEmpty())
        assertFalse(k.keadaan.layar == Layar.SAMAKAN)
    }

    @Test fun `saldo awal berurutan, isian dan kartunya ikut berganti`() {
        val k = kendali("samakan:pertama")
        pasang(k, a55)
        fun dipegang(akun: Akun) {
            assertEquals(akun, k.keadaan.tempat.akun)
            ada("Saldo ${akun.nama} sekarang berapa?"); ada("Saldo 0")
            tombol("Ketik saldonya dulu").assertIsNotEnabled()
            Akun.entries.forEach {
                val y = adegan.cari("kartu-${it.id}")!!.tengahY
                assertTrue("kartu ${it.nama} di $y", if (it == akun) y in 108f..174f else y > a55.bawah(704f))
            }
        }
        tekan("Simpan")
        assertEquals(150_000L, k.keadaan.catatan.saldo(Akun.GOPAY))
        ada("Saldo awal, 2 dari 6")
        dipegang(Akun.SHOPEE)
        ketik("6", "0", "000")
        ada("Saldo 60.000")
        tekan("Lewati")
        assertNull("yang dilewati tidak ikut terisi", k.keadaan.catatan.saldo(Akun.SHOPEE))
        ada("Saldo awal, 3 dari 6")
        dipegang(Akun.DANA)
    }

    @Test fun `dua ketukan cepat di Lewati cuma melewati satu akun`() {
        val k = kendali("samakan:pertama")
        pasang(k, a55)
        tombol("Lewati").performTouchInput { click(); advanceEventTime(120); click() }
        diam()
        assertEquals(Akun.SHOPEE, k.keadaan.tempat.akun)
    }

    @Test fun `hapus minta dipastikan, dan mengetik membatalkannya`() {
        val k = kendali("samakan:betulkan")
        val id = k.keadaan.tempat.samaId
        fun masihAda() = k.keadaan.catatan.sama.any { it.id == id }
        pasang(k, a55)
        tekan("Hapus")
        tombol("Yakin hapus?").assertExists()
        ketik("1")
        tombol("Yakin hapus?").assertDoesNotExist()
        tombol("Hapus").performTouchInput { click(); advanceEventTime(200); click() }
        diam()
        assertTrue("ketukan kedua yang terlalu cepat tidak boleh menghapus", masihAda())
        tekan("Yakin hapus?")
        assertFalse(masihAda())
        assertFalse(k.keadaan.layar == Layar.SAMAKAN)
    }

    @Test fun `yang tertahan membuka transaksinya`() {
        val k = kendali("samakan:menunggu")
        pasang(k, a55)
        val tunggu = k.keadaan.catatan.tx.single { it.status == Status.MENUNGGU }
        aturan.onNodeWithContentDescription("Hapus angka").assertDoesNotExist()
        tekan("Beresin sekarang")
        assertEquals(Layar.TRANSAKSI, k.keadaan.layar)
        assertEquals(tunggu.id, k.keadaan.tempat.txId)
    }

    @Test fun yakinHapusA55() { pasang(Contoh.kendali("samakan:betulkan").also { it.jalankan(Aksi.Hapus) }, a55); potret("samakan-yakin-a55") }

    @Test fun `lebih dari enam yang menunggu bisa digulir lalu ditekan`() {
        val awal = Contoh.keadaan("samakan:menunggu")
        val x = awal.catatan.tx.single { it.status == Status.MENUNGGU }
        val banyak = (1..7).map { x.copy(id = 900L + it, t = x.t - it * 60_000L, n = it * 1_000L) }
        val penuh = awal.copy(catatan = awal.catatan.copy(tx = awal.catatan.tx + banyak))
        val k = Contoh.kendali(penuh, Contoh.jam("samakan:menunggu"), efek = efek, jamSentuh = { aturan.mainClock.currentTime })
        pasang(k, a55)
        potret("samakan-antre-a55")
        val akhir = Tampil.samakan(k.keadaan, k.kini, k.zona).tahan!!.menunggu.last()
        aturan.onRoot().performTouchInput { swipe(Offset(206 * density, 640 * density), Offset(206 * density, 400 * density), 300) }
        diam()
        assertEquals("menggulir tidak membuka apa pun", Layar.SAMAKAN, k.keadaan.layar)
        potret("samakan-antre-gulir-a55")
        val kertas = aturan.onNodeWithContentDescription(akhir.sebut)
        assertTrue("yang terakhir utuh di jendelanya", kertas.fetchSemanticsNode().boundsInRoot.height > 49 * a55.skala * aturan.density.density)
        tekan(kertas)
        assertEquals(akhir.id, k.keadaan.tempat.txId)
    }
}
