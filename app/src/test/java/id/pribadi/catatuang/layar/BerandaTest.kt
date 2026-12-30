package id.pribadi.catatuang.layar

import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import id.pribadi.catatuang.Kendali
import id.pribadi.catatuang.inti.Akun
import id.pribadi.catatuang.inti.Aksi
import id.pribadi.catatuang.inti.IsianCatat
import id.pribadi.catatuang.inti.Layar
import id.pribadi.catatuang.inti.Tampil
import id.pribadi.catatuang.rupa.Panggung
import id.pribadi.catatuang.rupa.Ukur
import id.pribadi.catatuang.rupa.air
import id.pribadi.catatuang.rupa.ingatAdegan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config
import kotlin.math.abs

class BerandaTest : PotretLayar() {
    // ---- potret, namanya sama dengan nama keadaannya di coba-desain.html

    @Test @Config(qualifiers = KANVAS) fun beranda() = foto("beranda", "beranda", kanvas)
    @Test @Config(qualifiers = KANVAS) fun berandaGelap() = foto("beranda", "beranda-gelap", kanvas, true)
    @Test @Config(qualifiers = KANVAS) fun menunggu() = foto("beranda:menunggu", "beranda-menunggu", kanvas)
    @Test @Config(qualifiers = KANVAS) fun menungguGelap() = foto("beranda:menunggu", "beranda-menunggu-gelap", kanvas, true)
    @Test @Config(qualifiers = KANVAS) fun antri() = foto("beranda:antri", "beranda-antri", kanvas)
    @Test @Config(qualifiers = KANVAS) fun tanpaNama() = foto("beranda:tanpanama", "beranda-tanpanama", kanvas)
    @Test @Config(qualifiers = KANVAS) fun pertama() = foto("beranda:pertama", "beranda-pertama", kanvas)
    @Test @Config(qualifiers = KANVAS) fun pertamaGelap() = foto("beranda:pertama", "beranda-pertama-gelap", kanvas, true)
    @Test @Config(qualifiers = KANVAS) fun minus() = foto("beranda:minus", "beranda-minus", kanvas)
    @Test @Config(qualifiers = KANVAS) fun belum() = foto("beranda:belum", "beranda-belum", kanvas)
    @Test @Config(qualifiers = KANVAS) fun pesan() = foto("beranda:pesan", "beranda-pesan", kanvas)
    @Test @Config(qualifiers = KANVAS) fun enam() = foto("uji:enam", "beranda-enam", kanvas)

    @Test fun berandaA55() = foto("beranda", "beranda-a55", a55)
    @Test fun menungguA55() = foto("beranda:menunggu", "beranda-menunggu-a55", a55)
    @Test fun antriA55() = foto("beranda:antri", "beranda-antri-a55", a55)
    @Test fun tanpaNamaA55() = foto("beranda:tanpanama", "beranda-tanpanama-a55", a55)
    @Test fun pertamaA55() = foto("beranda:pertama", "beranda-pertama-a55", a55)
    @Test fun minusA55() = foto("beranda:minus", "beranda-minus-a55", a55)
    @Test fun belumA55() = foto("beranda:belum", "beranda-belum-a55", a55)
    @Test fun pesanA55() = foto("beranda:pesan", "beranda-pesan-a55", a55)
    @Test fun enamA55() = foto("uji:enam", "beranda-enam-a55", a55)

    // ---- perilaku. Layar lain dibiarkan kosong, jadi yang diuji cuma Beranda dan tumpukan kartunya

    // Jamnya jauh di belakang, supaya penjaga 300 ms sesudah ganti layar tidak ikut diuji di sini.
    private fun kendali(contoh: String) = Contoh.kendali(contoh, jamSentuh = { -10_000L })

    private fun pasangSendiri(kendali: Kendali, ukur: Ukur = kanvas) {
        aturan.mainClock.autoAdvance = false
        aturan.setContent {
            adegan = ingatAdegan()
            val k = kendali.keadaan
            val t = Tampil.beranda(k, kendali.kini, kendali.zona)
            val akun = if (k.layar == Layar.AKUN) Tampil.akun(k, kendali.kini, kendali.zona) else null
            val samakan = if (k.layar == Layar.SAMAKAN) Tampil.samakan(k, kendali.kini, kendali.zona) else null
            val letak = when (k.layar) {
                Layar.BERANDA -> airBeranda(t, ukur)
                Layar.AKUN -> ukur.air(791f, pusatX = 206f)
                Layar.SAMAKAN -> ukur.air(704f, pusatX = 206f)
                else -> ukur.air(632f)
            }
            Panggung(k.layar, letak, ukur = ukur, gelap = false, adegan = adegan, dek = { DekAkun(k.layar, t, akun, samakan, letak, ukur, kendali) }) {
                if (k.layar == Layar.BERANDA) LayarBeranda(t, ukur, kendali)
            }
        }
        maju(3000) // sampai kartunya selesai muncul dari air
    }

    private fun maju(ms: Long) = aturan.mainClock.advanceTimeBy(ms)

    /** Jari di letak ini, satuan desain. */
    private fun ketuk(x: Float, y: Float) {
        aturan.onRoot().performTouchInput { val z = width / 412f; click(Offset(x * z, y * z)) }
        maju(32)
    }

    // Sentuhannya baru diproses di bingkai berikutnya.
    private fun SemanticsNodeInteraction.tekan() { performClick(); maju(32) }

    private fun Kendali.jadi(aksi: Aksi, lama: Long = 1500) { ubah { jalankan(aksi) }; maju(lama) }

    private fun atasKartu(akun: Akun) = adegan.cari("kartu-${akun.id}")!!.let { it.tengahY - it.h / 2 }

    @Test @Config(qualifiers = KANVAS) fun `Bayar QRIS membuka layar Bayar dengan nominal kosong`() {
        val k = kendali("beranda")
        pasangSendiri(k)
        aturan.onNodeWithText("Bayar QRIS").tekan()
        assertEquals(Layar.BAYAR, k.keadaan.layar)
        assertEquals("", k.keadaan.tempat.nominal)
    }

    @Test @Config(qualifiers = KANVAS) fun `Catat di sebelah Bayar QRIS membuka layar Catat yang kosong`() {
        val k = kendali("beranda")
        pasangSendiri(k)
        val catat = aturan.onNodeWithText("Catat").fetchSemanticsNode().boundsInRoot
        val bayar = aturan.onNodeWithText("Bayar QRIS").fetchSemanticsNode().boundsInRoot
        assertEquals(Rect(32f, 1646f, 256f, 1766f), catat) // 112 x 60 di (16, 823)
        assertEquals(Rect(272f, 1646f, 792f, 1766f), bayar) // 260 x 60 di (136, 823)
        aturan.onNodeWithText("Catat").tekan()
        assertEquals(Layar.CATAT, k.keadaan.layar)
        assertEquals(IsianCatat(t = k.kini), k.keadaan.tempat.catat)
    }

    @Test fun `Catat ada di semua keadaan Beranda, dan Uang lari ke mana belum`() {
        val asal = mutableStateOf("beranda")
        aturan.setContent { key(asal.value) { AppSaldo(kendali(asal.value), a55, false, ingatAdegan()) } }
        for (contoh in Contoh.nama("beranda")) {
            ubah { asal.value = contoh }
            aturan.waitForIdle()
            aturan.onNodeWithText("Catat").assertIsEnabled()
            aturan.onNodeWithText("Bayar QRIS").assertIsEnabled()
            aturan.onNodeWithText("Uang lari", substring = true).assertDoesNotExist()
        }
    }

    @Test @Config(qualifiers = KANVAS) fun `kertas Menunggu membuka transaksinya sendiri`() {
        val k = kendali("beranda:antri")
        pasangSendiri(k)
        val isi = Tampil.beranda(k.keadaan, k.kini, k.zona).menunggu
        assertEquals(3, isi.size)
        isi.forEachIndexed { i, x ->
            aturan.onNodeWithContentDescription(x.sebut).assertIsEnabled()
            ketuk(206f, 104 + 10 + i * 52f + 25)
            assertEquals(Layar.TRANSAKSI, k.keadaan.layar)
            assertEquals(x.id, k.keadaan.tempat.txId)
            k.jadi(Aksi.Kembali)
        }
    }

    @Test @Config(qualifiers = KANVAS) fun `antrean panjang bisa digulir sampai yang terakhir`() {
        val k = kendali("uji:enam")
        pasangSendiri(k)
        aturan.onRoot().performTouchInput { val z = width / 412f; swipe(Offset(206 * z, 260 * z), Offset(206 * z, 110 * z), 200) }
        maju(3000)
        assertEquals("menggulir tidak membuka apa pun", Layar.BERANDA, k.keadaan.layar)
        val akhir = Tampil.beranda(k.keadaan, k.kini, k.zona).menunggu.last()
        aturan.onNodeWithContentDescription(akhir.sebut).tekan()
        assertEquals(akhir.id, k.keadaan.tempat.txId)
    }

    @Test @Config(qualifiers = KANVAS) fun `antrean yang digulir sedikit lalu dilepas tidak membuka transaksinya`() {
        val k = kendali("uji:enam")
        pasangSendiri(k)
        // Lebih jauh dari batas mulai menggulir (8 di HP, 16 di Robolectric), tetapi masih di bawah batas ketukan (24).
        aturan.onRoot().performTouchInput {
            val z = width / 412f
            val geser = viewConfiguration.touchSlop + 2 * z
            assertTrue("geserannya harus masih di bawah batas ketukan", geser + 2 * z < 24 * z)
            down(Offset(206 * z, 195 * z)); moveBy(Offset(0f, -geser)); moveBy(Offset(0f, -2 * z))
        }
        maju(100)
        aturan.onRoot().performTouchInput { up() }
        maju(1000)
        assertEquals(Layar.BERANDA, k.keadaan.layar)
    }

    private fun tiapKartu(contoh: String, ukur: Ukur) {
        val k = kendali(contoh)
        pasangSendiri(k, ukur)
        val t = Tampil.beranda(k.keadaan, k.kini, k.zona)
        val s = ukur.beranda(t.menunggu.size, t.hariIniKeluar != null)
        t.kartu.forEachIndexed { i, x ->
            for (bagian in listOf(.1f, .5f, .9f)) {
                ketuk(206f, s.kartu + (i + bagian) * s.jarakKartu)
                assertEquals("kartu ke-$i di $bagian", Layar.AKUN, k.keadaan.layar)
                assertEquals("kartu ke-$i di $bagian", x.akun, k.keadaan.tempat.akun)
                k.jadi(Aksi.Kembali)
            }
        }
    }

    @Test @Config(qualifiers = KANVAS) fun `tiap kartu membuka akunnya, di kanvas`() = tiapKartu("beranda", kanvas)
    @Test fun `tiap kartu membuka akunnya, di A55 dengan tiga yang menunggu`() = tiapKartu("beranda:antri", a55)

    @Test @Config(qualifiers = KANVAS) fun `kartu yang belum diisi membuka saldo awal`() {
        val k = kendali("beranda:pertama")
        pasangSendiri(k)
        aturan.onNodeWithContentDescription("GoPay, saldo belum diisi").tekan()
        assertEquals(Layar.SAMAKAN, k.keadaan.layar)
        assertEquals(Akun.GOPAY, k.keadaan.tempat.berurut)
    }

    @Test @Config(qualifiers = KANVAS) fun `sapaan membuka Kartu kamu`() {
        val k = kendali("beranda")
        pasangSendiri(k)
        aturan.onNodeWithContentDescription("Selamat siang, rur1e. Ganti nama, umur, atau kerja").tekan()
        assertEquals(Layar.KENALAN, k.keadaan.layar)
        assertNotNull(k.keadaan.tempat.kartu)
    }

    @Test @Config(qualifiers = KANVAS) fun `kabar tetap ada sampai layarnya ditinggal`() {
        val k = kendali("beranda:pesan")
        pasangSendiri(k)
        maju(10_000)
        aturan.onNodeWithText("GoPay sekarang 140.000").assertExists()
        aturan.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)).assertExists()
        k.jadi(Aksi.KeBayar)
        k.jadi(Aksi.Kembali)
        aturan.onNodeWithText("GoPay sekarang 140.000").assertDoesNotExist()
    }

    @Test @Config(qualifiers = KANVAS) fun `kartu yang tenggelam tidak dibaca pembaca layar`() {
        val k = kendali("beranda")
        pasangSendiri(k)
        fun kartu() = aturan.onAllNodesWithContentDescription("GoPay, 150.000, disamakan kemarin").fetchSemanticsNodes().size
        assertEquals(1, kartu())
        k.jadi(Aksi.KeBayar)
        assertEquals(0, kartu())
        assertTrue("tenggelam", atasKartu(Akun.BSI) > 632f + 40)
    }

    // ---- gerak kartu

    @Test @Config(qualifiers = KANVAS) fun `kartu yang dibuka berangkat dari tempatnya tanpa meloncat`() {
        val k = kendali("beranda")
        pasangSendiri(k)
        assertEquals(614f, atasKartu(Akun.GOPAY), .5f)
        k.jadi(Aksi.BukaKartu(Akun.GOPAY), 16)
        assertEquals("bingkai pertama", 614f, atasKartu(Akun.GOPAY), 30f)
        maju(3000)
        assertEquals(108f, atasKartu(Akun.GOPAY), .5f)
        k.jadi(Aksi.Kembali, 16)
        assertEquals("bingkai pertama pulang", 108f, atasKartu(Akun.GOPAY), 30f)
        maju(3000)
        assertEquals(614f, atasKartu(Akun.GOPAY), .5f)
        assertFalse(adegan.jam.sibuk)
    }

    @Test @Config(qualifiers = KANVAS) fun `mengisi saldo awal berurutan, kartunya bergantian dari kanan ke kiri`() {
        val k = kendali("beranda:pertama")
        pasangSendiri(k)
        k.jadi(Aksi.BukaKartu(Akun.GOPAY), 3000)
        k.jadi(Aksi.Tuts("5"), 100)
        k.jadi(Aksi.Samakan, 160)
        assertEquals(Akun.SHOPEE, k.keadaan.tempat.akun)
        val lama = adegan.cari("kartu-gopay")!!; val baru = adegan.cari("kartu-shopee")!!
        assertTrue("yang lama ke kiri: ${lama.tengahX}", lama.tengahX < 120f)
        assertTrue("yang baru dari kanan: ${baru.tengahX}", baru.tengahX > 220f)
        assertTrue("tidak lewat air: ${atasKartu(Akun.GOPAY)}, ${atasKartu(Akun.SHOPEE)}", abs(atasKartu(Akun.GOPAY) - 108) < 8 && abs(atasKartu(Akun.SHOPEE) - 108) < 8)
        maju(3000)
        assertEquals(206f, baru.tengahX, .5f); assertEquals(108f, atasKartu(Akun.SHOPEE), .5f)
        assertEquals(206f, lama.tengahX, .5f); assertTrue("yang lama tenggelam", atasKartu(Akun.GOPAY) > 704f + 40)
        assertFalse(adegan.jam.sibuk)
    }

    @Test @Config(qualifiers = KANVAS) fun `saldo yang berubah di layar lain baru bergulir waktu Beranda dibuka`() {
        val k = kendali("beranda:menunggu")
        pasangSendiri(k)
        val x = Tampil.beranda(k.keadaan, k.kini, k.zona).menunggu.single()
        k.jadi(x.aksi)
        k.jadi(Aksi.Selesai)
        assertEquals("150.000", adegan.angkaTerakhir["saldo-gopay"])
        assertEquals("2.415.000", adegan.angkaTerakhir["total"])
        k.jadi(Aksi.Kembali)
        assertEquals("140.000", adegan.angkaTerakhir["saldo-gopay"])
        assertEquals("2.405.000", adegan.angkaTerakhir["total"])
    }
}
