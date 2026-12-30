package id.pribadi.catatuang.layar

import org.junit.Assert.assertFalse
import id.pribadi.catatuang.inti.Aksi
import id.pribadi.catatuang.inti.Akun
import id.pribadi.catatuang.inti.Efek
import id.pribadi.catatuang.inti.Langkah
import id.pribadi.catatuang.inti.Layar
import id.pribadi.catatuang.inti.Status
import id.pribadi.catatuang.layar.Contoh.lakukan
import id.pribadi.catatuang.rupa.Jam
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** App utuh: semua layar dan perpindahannya, dari pertama dibuka sampai transaksinya Selesai. */
class KerangkaTest : PotretLayar() {
    private fun ketik(angka: String) = angka.map { Aksi.Tuts(it.toString()) }.toTypedArray()

    @Test fun `dari pertama dibuka sampai transaksi selesai`() {
        val k = Contoh.baru()
        pasang(k, a55)
        fun langkah(layar: Layar, vararg aksi: Aksi) {
            aksi.forEach { ubah { k.jalankan(it) }; aturan.waitForIdle() }
            assertEquals(layar, k.keadaan.layar)
        }
        langkah(Layar.HALO)
        langkah(Layar.KENALAN, Aksi.MulaiKenalan, Aksi.KetikNama("Rara"), Aksi.LanjutKenalan)
        assertEquals(Langkah.UMUR, k.keadaan.tempat.langkah)
        langkah(Layar.BERANDA, Aksi.PutarRoda(30), Aksi.LanjutKenalan, Aksi.PilihKerja("PNS"), Aksi.LanjutKenalan)
        langkah(Layar.SAMAKAN, Aksi.BukaKartu(Akun.GOPAY), *ketik("150000"), Aksi.Samakan)
        assertTrue(k.keadaan.tempat.akun != Akun.GOPAY)
        langkah(Layar.BERANDA, Aksi.Kembali)
        langkah(Layar.TRANSAKSI, Aksi.KeBayar, *ketik("10000"), Aksi.BayarLewat(Akun.GOPAY, Akun.entries.toSet()))
        langkah(Layar.BERANDA, Aksi.KetikToko("Warung"), Aksi.Selesai, Aksi.Kembali)
        assertEquals(Status.SELESAI, k.keadaan.catatan.tx.single().status)
        potret("alur-beranda")
        langkah(Layar.AKUN, Aksi.BukaKartu(Akun.GOPAY))
        langkah(Layar.TRANSAKSI, Aksi.BukaTransaksi(k.keadaan.catatan.tx.single().id))
        langkah(Layar.AKUN, Aksi.Hapus, Aksi.Hapus)
        assertTrue(k.keadaan.catatan.tx.isEmpty())
        langkah(Layar.BERANDA, Aksi.Kembali)
        langkah(Layar.KENALAN, Aksi.BukaKartuku)
        langkah(Layar.BERANDA, Aksi.Kembali)
    }

    @Test fun `app yang gagal dibuka mengembalikan layar Bayar`() {
        val efek = mutableListOf<Efek>()
        val k = Contoh.kendali("bayar", efek = efek)
        pasang(k, a55)
        ubah { k.lakukan(Aksi.BayarLewat(Akun.BSI, Akun.entries.toSet())) }
        aturan.waitForIdle()
        val buka = efek.filterIsInstance<Efek.BukaApp>().single()
        ubah { k.lakukan(Aksi.AppGagalDibuka(buka.idTransaksi)) }
        aturan.waitForIdle()
        assertEquals(Layar.BAYAR, k.keadaan.layar)
        potret("alur-app-gagal")
    }

    /** Kartunya mulai di bawah air, lalu semuanya sampai di tempat dan diam. */
    @Test fun `waktu app dibuka kartunya muncul dari air`() {
        aturan.mainClock.autoAdvance = false
        pasang(Contoh.kendali("beranda:menunggu"), a55)
        fun atas() = adegan.cari("kartu-gopay")!!.let { it.tengahY - it.h / 2 }
        aturan.mainClock.advanceTimeBy(48)
        val awal = atas()
        assertTrue("mulai dari bawah air: $awal", awal > adegan.air.atas.x)
        var lalu = 48L
        for (t in listOf(96L, 192L, 320L, 480L)) { aturan.mainClock.advanceTimeBy(t - lalu); lalu = t; potret("buka-$t") }
        aturan.mainClock.advanceTimeBy(5000)
        assertTrue("naik ke tumpukannya: ${atas()}", atas() < awal - 60)
        assertFalse(adegan.jam.sibuk)
        potret("buka-akhir")
    }

    @Test fun `nominal yang baru selesai jatuh ke air waktu pulang ke Beranda`() {
        val k = Contoh.kendali("beranda:menunggu") // dari Beranda, supaya angka lamanya ada dan kelihatan bergulir
        aturan.mainClock.autoAdvance = false
        pasang(k, a55)
        aturan.mainClock.advanceTimeBy(3000)
        ubah { k.lakukan(Aksi.BukaTransaksi(k.keadaan.catatan.tx.single { it.status == Status.MENUNGGU }.id)) }
        aturan.mainClock.advanceTimeBy(1500)
        ubah { k.lakukan(Aksi.Selesai) }
        aturan.mainClock.advanceTimeBy(1500)
        potret("jatuh-0")
        ubah { k.lakukan(Aksi.Kembali) }
        var lalu = 0L
        for (t in listOf(48L, 128L, 224L, 304L, 400L, 700L)) { aturan.mainClock.advanceTimeBy(t - lalu); lalu = t; potret("jatuh-$t") }
        aturan.mainClock.advanceTimeBy(5000)
        potret("jatuh-akhir")
    }

    private fun uangJatuh(): Boolean {
        val peserta = Jam::class.java.getDeclaredField("peserta").apply { isAccessible = true }.get(adegan.jam) as List<*>
        return peserta.any { it is UangMasuk }
    }

    /** Selesai, lalu [mampir], lalu pulang ke Beranda. */
    private fun pulangSesudahSelesai(vararg mampir: Aksi): Boolean {
        val k = Contoh.kendali("beranda:menunggu")
        aturan.mainClock.autoAdvance = false
        pasang(k, a55)
        aturan.mainClock.advanceTimeBy(3000)
        val id = k.keadaan.catatan.tx.single { it.status == Status.MENUNGGU }.id
        for (a in listOf(Aksi.BukaTransaksi(id), Aksi.Selesai, *mampir)) { ubah { k.lakukan(a) }; aturan.mainClock.advanceTimeBy(1500) }
        assertEquals(Layar.TRANSAKSI, k.keadaan.layar)
        ubah { k.lakukan(Aksi.Kembali) }
        aturan.mainClock.advanceTimeBy(80)
        assertEquals(Layar.BERANDA, k.keadaan.layar)
        return uangJatuh()
    }

    @Test fun `uangnya jatuh waktu pulang ke Beranda`() = assertTrue(pulangSesudahSelesai())
    @Test fun `uangnya tetap jatuh sesudah mampir ke Betulkan`() = assertTrue(pulangSesudahSelesai(Aksi.Betulkan, Aksi.Kembali))
    @Test fun `uangnya tetap jatuh sesudah dibetulkan`() = assertTrue(pulangSesudahSelesai(Aksi.Betulkan, Aksi.CatatAdmin("1500"), Aksi.SimpanCatatan))

    @Test fun `yang tidak baru selesai tidak menjatuhkan uang`() {
        val k = Contoh.kendali("transaksi:selesai")
        aturan.mainClock.autoAdvance = false
        pasang(k, a55)
        aturan.mainClock.advanceTimeBy(3000)
        for (a in listOf(Aksi.Betulkan, Aksi.Kembali)) { ubah { k.lakukan(a) }; aturan.mainClock.advanceTimeBy(1500) }
        ubah { k.lakukan(Aksi.Kembali) }
        aturan.mainClock.advanceTimeBy(80)
        assertEquals(Layar.BERANDA, k.keadaan.layar)
        assertFalse(uangJatuh())
    }
}
