package id.pribadi.catatuang

import id.pribadi.catatuang.inti.Aksi
import id.pribadi.catatuang.inti.Akun
import id.pribadi.catatuang.inti.HasilBaca
import id.pribadi.catatuang.inti.Kenalan
import id.pribadi.catatuang.inti.Layar
import id.pribadi.catatuang.inti.Penyimpanan
import id.pribadi.catatuang.inti.Simpanan
import id.pribadi.catatuang.inti.Status
import java.io.File
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Runnable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UtamaViewModelTest {
    @get:Rule val sementara = TemporaryFolder()
    private lateinit var folder: File
    private val dibuka = mutableListOf<Akun>()
    private var saatDibuka: () -> Unit = {}
    private var terpasang = Akun.entries.toSet()
    private var bisaDibuka = true

    private val appLain = object : AppLain {
        override fun terpasang() = terpasang
        override fun buka(akun: Akun): Boolean { saatDibuka(); if (bisaDibuka) dibuka += akun; return bisaDibuka }
    }

    /** Utas tulis yang jalan hanya kalau disuruh, untuk meniru penyimpanan yang lambat. */
    private class Lambat : CoroutineDispatcher() {
        val antre = ArrayDeque<Runnable>()
        override fun dispatch(context: CoroutineContext, block: Runnable) { antre += block }
        fun jalan() { while (antre.isNotEmpty()) antre.removeFirst().run() }
    }

    @Before fun siapkan() {
        folder = File(sementara.root, "catatan")
        Penyimpanan(folder).tulis(Simpanan(kenalan = Kenalan(selesai = true)))
    }

    private var kini = 1_798_000_000_000L

    private fun model(utasTulis: CoroutineDispatcher = Dispatchers.Unconfined, folder: File = this.folder, lanjutkan: Boolean = false) =
        UtamaViewModel(Penyimpanan(folder), appLain, lanjutkan, utasTulis, Dispatchers.Unconfined) { kini }

    private fun diBerkas() = (Penyimpanan(folder).baca() as HasilBaca.Ada).isi
    private fun UtamaViewModel.lakukan(vararg aksi: Aksi) = aksi.forEach(kendali::jalankan)
    private fun UtamaViewModel.bayar(akun: Akun) = lakukan(Aksi.KeBayar, Aksi.Tuts("1"), Aksi.Tuts("0"), Aksi.Tuts("000"), Aksi.BayarLewat(akun, kendali.terpasang()))

    @Test fun `transaksi Menunggu sudah di berkas sebelum app pembayaran dibuka`() {
        var status: Status? = null
        saatDibuka = { status = diBerkas().catatan.tx.single().status }
        val m = model()
        m.bayar(Akun.GOPAY)
        assertEquals(Status.MENUNGGU, status)
        assertEquals(listOf(Akun.GOPAY), dibuka)
        assertEquals(Layar.TRANSAKSI, m.kendali.keadaan.layar)
    }

    @Test fun `selama tulisannya belum selesai app pembayaran belum dibuka`() {
        val lambat = Lambat()
        val m = model(lambat)
        m.bayar(Akun.DANA)
        assertTrue(dibuka.isEmpty())
        lambat.jalan()
        assertEquals(listOf(Akun.DANA), dibuka)
    }

    @Test fun `app yang tidak terpasang tidak membuat transaksi`() {
        terpasang = Akun.entries.toSet() - Akun.BSI
        val m = model()
        m.bayar(Akun.BSI)
        assertTrue(dibuka.isEmpty())
        assertTrue(m.kendali.keadaan.catatan.tx.isEmpty())
        assertEquals(Layar.BAYAR, m.kendali.keadaan.layar)
        assertEquals(Akun.BSI, m.kendali.keadaan.tempat.takAda)
    }

    @Test fun `app yang gagal dibuka menghapus lagi transaksinya, juga di berkas`() {
        bisaDibuka = false
        val m = model()
        m.bayar(Akun.SHOPEE)
        assertTrue(m.kendali.keadaan.catatan.tx.isEmpty())
        assertTrue(diBerkas().catatan.tx.isEmpty())
        assertEquals(Layar.BAYAR, m.kendali.keadaan.layar)
        assertEquals("10000", m.kendali.keadaan.tempat.nominal)
    }

    @Test fun `catatan yang gagal ditulis membatalkan pembukaan app`() {
        val m = model(folder = File(sementara.newFile("bukan-folder"), "catatan"))
        m.lakukan(Aksi.MulaiKenalan, Aksi.LewatiSemua)
        m.bayar(Akun.GOPAY)
        assertTrue(dibuka.isEmpty())
        assertTrue(m.kendali.keadaan.catatan.tx.isEmpty())
        assertEquals(Layar.BAYAR, m.kendali.keadaan.layar)
        assertTrue(m.kendali.keadaan.tempat.gagalSimpan)
    }

    @Test fun `waktu app ke belakang tulisannya sudah selesai, dan yang masih antre tidak menimpanya`() {
        val lambat = Lambat()
        val m = model(lambat)
        m.bayar(Akun.GOPAY)
        m.lakukan(Aksi.KetikToko("Warung"), Aksi.KetikToko("Warung Bu Sri"))
        m.keBelakang()
        assertEquals("Warung Bu Sri", diBerkas().catatan.tx.single().toko)
        lambat.jalan()
        assertEquals("Warung Bu Sri", diBerkas().catatan.tx.single().toko)
        assertEquals(Layar.TRANSAKSI, diBerkas().tempat!!.layar)
    }

    @Test fun `dimatikan Android lalu dilanjutkan kembali ke layar terakhir, dibuka baru mulai dari Beranda`() {
        val m = model()
        m.bayar(Akun.GOPAY)
        m.lakukan(Aksi.KetikSisa("140000"))
        m.keBelakang()
        val lanjut = model(lanjutkan = true).kendali.keadaan
        assertEquals(Layar.TRANSAKSI, lanjut.layar)
        assertEquals("140000", lanjut.tempat.sisa)
        val baru = model().kendali.keadaan
        assertEquals(Layar.BERANDA, baru.layar)
        assertEquals(1, baru.catatan.tx.size)
        assertEquals("", baru.tempat.sisa)
    }

    @Test fun `ditinggal lebih dari satu jam mulai dari Beranda, juga kalau sempat dimatikan Android`() {
        val m = model()
        m.bayar(Akun.GOPAY)
        m.keBelakang()
        kini += 59 * 60_000
        val sebentar = model(lanjutkan = true)
        sebentar.lakukan(Aksi.KeDepan)
        assertEquals(Layar.TRANSAKSI, sebentar.kendali.keadaan.layar)
        kini += 60_000
        for (lagi in listOf(m, model(lanjutkan = true))) {
            lagi.lakukan(Aksi.KeDepan)
            assertEquals(Layar.BERANDA, lagi.kendali.keadaan.layar)
            assertEquals(Status.MENUNGGU, lagi.kendali.keadaan.catatan.tx.single().status)
        }
    }

    @Test fun `kembali di Beranda menutup app`() {
        val m = model()
        assertFalse(m.tutup.value)
        m.lakukan(Aksi.Kembali)
        assertTrue(m.tutup.value)
        assertNull(m.kendali.keadaan.tempat.txId)
    }
}
