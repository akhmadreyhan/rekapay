package id.pribadi.catatuang.inti

import id.pribadi.catatuang.inti.Akun.GOPAY
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Serah-terima, "Yang menjaga catatan uang", nomor 1 sampai 6. */
class JagaKetukanTest {
    private var jaga = JagaKetukan()

    /** Ketukan seperti di HP: menyentuh pada [sentuh], baru diproses pada [proses]. Mengembalikan apakah aksinya jalan. */
    private fun Coba.ketuk(aksi: Aksi, sentuh: Long, x: Float, y: Float, proses: Long = sentuh, jenis: Ketukan = Ketukan.BIASA): Boolean {
        if (!jaga.terima(sentuh, x, y, jenis)) return false
        val lama = k
        tekan(aksi)
        jaga.sesudah(lama, k, proses)
        return true
    }

    @Test fun `1 ketukan dalam 300 ms sesudah layar berganti diabaikan`() {
        val c = Coba()
        assertTrue(c.ketuk(Aksi.KeBayar, 1_000, 260f, 850f))
        // Tombol lain di layar baru, jauh dari ketukan pertama, jadi yang menahan hanya aturan nomor 1.
        assertFalse(c.ketuk(Aksi.Kembali, 1_299, 38f, 74f))
        assertTrue(c.ketuk(Aksi.Kembali, 1_300, 38f, 74f))
    }

    @Test fun `1 dihitung dari saat jari menyentuh, bukan saat diproses`() {
        val c = Coba().samakan(GOPAY, 150_000).bayar(GOPAY, 10_000).pulang()
        val kertas = c.tampilBeranda().menunggu.single().aksi
        assertTrue(c.ketuk(kertas, 1_000, 200f, 150f, proses = 1_100))
        // HP-nya macet: jari menyentuh sebelum layarnya berganti, ketukannya baru sampai setengah detik kemudian.
        assertFalse(c.ketuk(Aksi.Selesai, 1_050, 260f, 850f, proses = 1_700))
        assertEquals(Status.MENUNGGU, c.k.transaksi!!.status)
        assertTrue(c.ketuk(Aksi.Selesai, 1_800, 260f, 850f))
    }

    @Test fun `1 pertanyaan sebelum atau sesudah juga dianggap layar baru`() {
        val c = Coba().samakan(GOPAY, 150_000).bayar(GOPAY, 10_000)
        c.k = c.k.copy(catatan = c.k.catatan.samakan(GOPAY, 150_000, jam(10)))
        assertTrue(c.ketuk(Aksi.Selesai, 1_000, 260f, 850f))
        val sesudah = c.tampilTransaksi().tanya!!.pilihan.last().aksi
        assertFalse(c.ketuk(sesudah, 1_200, 300f, 760f))
        assertTrue(c.ketuk(sesudah, 1_500, 300f, 760f))
        assertEquals(Status.SELESAI, c.k.transaksi!!.status)
    }

    @Test fun `2 dua ketukan berdekatan dihitung satu`() {
        fun kedua(jeda: Long, dx: Float, dy: Float, jenis: Ketukan = Ketukan.BIASA) =
            JagaKetukan().run { terima(1_000, 100f, 800f, jenis); terima(1_000 + jeda, 100f + dx, 800f + dy, jenis) }
        assertFalse(kedua(449, 47f, 35f))
        assertFalse(kedua(160, -30f, 8f))
        assertTrue("Sudah 450 ms", kedua(450, 0f, 0f))
        assertTrue("Cukup jauh ke samping", kedua(100, 48f, 0f))
        assertTrue("Baris di bawahnya", kedua(100, 0f, 36f))
        assertTrue("Tuts angka tidak ikut", kedua(40, 0f, 0f, Ketukan.TUTS))
    }

    @Test fun `2 ketuk ganda di Batalkan tidak membaliknya jadi Selesai`() {
        val c = Coba().samakan(GOPAY, 150_000).bayar(GOPAY, 10_000)
        assertTrue(c.ketuk(Aksi.Batalkan, 1_000, 70f, 850f))
        assertFalse(c.ketuk(Aksi.BalikStatus, 1_280, 100f, 850f, proses = 1_900))
        assertEquals(Status.DIBATALKAN, c.k.transaksi!!.status)
    }

    @Test fun `tuts angka langsung diterima sesudah layar berganti`() {
        val c = Coba()
        c.ketuk(Aksi.KeBayar, 1_000, 260f, 850f)
        listOf("1", "5", "2", "0", "000").forEachIndexed { i, t -> assertTrue(c.ketuk(Aksi.Tuts(t), 1_020L + i * 40, 60f, 360f, jenis = Ketukan.TUTS)) }
        assertEquals("1520000", c.k.tempat.nominal)
    }

    @Test fun `3 Yakin hapus baru menerima ketukan sesudah 450 ms`() {
        for ((jam, terhapus) in listOf(2_049L to false, 2_050L to true)) {
            jaga = JagaKetukan()
            val c = Coba().bayar(GOPAY, 10_000).tekan(Aksi.Selesai)
            // Diproses 600 ms sesudah disentuh, jadi tulisannya baru muncul di 1.600.
            assertTrue(c.ketuk(Aksi.Hapus, 1_000, 350f, 74f, proses = 1_600, jenis = Ketukan.HAPUS))
            assertEquals(terhapus, c.ketuk(Aksi.Hapus, jam, 350f, 74f, jenis = Ketukan.HAPUS))
            assertEquals(if (terhapus) 0 else 1, c.k.catatan.tx.size)
        }
    }

    @Test fun `3 mengetuk Hapus terus-menerus tidak menghapus`() {
        val c = Coba().bayar(GOPAY, 10_000).tekan(Aksi.Selesai)
        for (i in 0..10) c.ketuk(Aksi.Hapus, 1_000L + i * 200, 350f, 74f, jenis = Ketukan.HAPUS)
        assertEquals("Yakin hapus?" to 1, c.tampilTransaksi().hapus to c.k.catatan.tx.size)
    }

    @Test fun `3 ketukan Hapus yang ditolak tetap dihitung sebagai ketukan beruntun`() {
        val c = Coba().bayar(GOPAY, 10_000).tekan(Aksi.Selesai)
        assertTrue(c.ketuk(Aksi.Hapus, 1_000, 350f, 74f, proses = 1_010, jenis = Ketukan.HAPUS))
        assertFalse("Yakin hapus? baru tampil 445 ms", c.ketuk(Aksi.Hapus, 1_455, 350f, 74f, jenis = Ketukan.HAPUS))
        assertFalse(c.ketuk(Aksi.Hapus, 1_700, 350f, 74f, jenis = Ketukan.HAPUS))
        assertTrue(c.ketuk(Aksi.Hapus, 2_150, 350f, 74f, jenis = Ketukan.HAPUS))
    }

    @Test fun `3 berlaku juga untuk pembaca layar`() {
        val c = Coba().bayar(GOPAY, 10_000).tekan(Aksi.Selesai)
        assertTrue(jaga.terimaTanpaSentuhan(1_000, Ketukan.HAPUS))
        val lama = c.k
        jaga.sesudah(lama, c.tekan(Aksi.Hapus).k, 1_000)
        assertEquals(listOf(false, true), listOf(1_449L, 1_450L).map { jaga.terimaTanpaSentuhan(it, Ketukan.HAPUS) })
        assertTrue(jaga.terimaTanpaSentuhan(1_100))
    }

    @Test fun `4 lupa jam dan kemarin tetap diingat transaksinya`() {
        // Baru bisa dipilih di tahap 2, tetapi bentuk simpanannya sudah harus menjaganya sejak sekarang.
        val c = Coba().bayar(GOPAY, 10_000).tekan(Aksi.Selesai)
        c.k = c.k.copy(catatan = c.k.catatan.ganti(c.k.transaksi!!.copy(kapan = Kapan.LUPA)))
        c.tekan(Aksi.PilihAkun(Akun.DANA), Aksi.KetikToko("Kopi"), Aksi.KetikNominal("9000"), Aksi.BalikStatus, Aksi.BalikStatus)
        assertEquals(Kapan.LUPA, c.berkas!!.catatan.tx.single().kapan)
        assertEquals("Hari ini, lupa jam", c.tampilTransaksi().waktu)
    }

    @Test fun `5 Menunggu ditulis sebelum app pembayaran dibuka`() {
        val c = Coba().bayar(GOPAY, 10_000)
        assertEquals(listOf(Efek.Simpan::class, Efek.BukaApp::class), c.efek.map { it::class })
        assertEquals(Status.MENUNGGU, (c.efek[0] as Efek.Simpan).isi.catatan.tx.single().status)
        val gagal = Coba().tekan(Aksi.KeBayar).tuts(10_000).tekan(Aksi.BayarLewat(GOPAY, emptySet()))
        assertEquals(0, gagal.k.catatan.tx.size)
        assertNull("Tidak ada yang ditulis", gagal.berkas)
    }

    @Test fun `6 saldo tidak disimpan sebagai angka jadi`() {
        val c = Coba().samakan(GOPAY, 150_000).pada(9).bayar(GOPAY, 10_000).tekan(Aksi.Selesai)
        val id = c.idAkhir
        c.pulang().pada(10).bayar(GOPAY, 5_000).tekan(Aksi.Selesai).pulang()
        c.tekan(Aksi.BukaKartu(GOPAY)).buka(id).tekan(Aksi.KetikNominal("40000"), Aksi.Kembali)
        assertEquals("Mengubah yang lama langsung terhitung", 105_000L, c.saldo(GOPAY))
        assertEquals("Dari berkasnya pun sama", 105_000L, c.berkas!!.catatan.saldo(GOPAY))
    }
}
