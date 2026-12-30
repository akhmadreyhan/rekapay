package id.pribadi.catatuang.inti

import id.pribadi.catatuang.inti.Akun.BSI
import id.pribadi.catatuang.inti.Akun.BRIMO
import id.pribadi.catatuang.inti.Akun.DANA
import id.pribadi.catatuang.inti.Akun.GOPAY
import id.pribadi.catatuang.inti.Akun.LIVIN
import id.pribadi.catatuang.inti.Akun.SHOPEE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Semuanya lewat tombol, bukan langsung ke hitungan. */
class PerilakuTest {
    // Kasus sulit PRD bagian 5

    @Test fun `K2 sisa saldo diisi sebelum Selesai`() {
        val c = Coba().samakan(GOPAY, 150_000).pada(9).bayar(GOPAY, 10_000).tekan(Aksi.KetikSisa("140.000"))
        assertEquals("Belum dipakai sebelum Selesai", 150_000L, c.saldo(GOPAY))
        c.pada(9, 5).tekan(Aksi.Selesai)
        assertNull("Isian miliknya sendiri tidak memicu pertanyaan", c.tampilTransaksi().tanya)
        c.cek(GOPAY, 140_000, 0, 10_000)
        assertEquals("", c.k.tempat.sisa)
    }

    @Test fun `K3 keliru ditekan Batalkan lalu diubah menjadi Selesai`() {
        val c = Coba().samakan(DANA, 80_000).pada(12).bayar(DANA, 25_000).tekan(Aksi.Batalkan)
        val id = c.idAkhir
        c.pulang().pada(13).samakan(DANA, 55_000)
        assertEquals(25_000L, c.tidakTercatat)
        c.pada(14).tekan(Aksi.BukaKartu(DANA)).buka(id).tekan(Aksi.BalikStatus)
        c.cek(DANA, 55_000, 0, 25_000)
    }

    @Test fun `K4 transaksi yang sudah disamakan lalu dihapus`() {
        val c = Coba().samakan(GOPAY, 240_000).pada(9).bayar(GOPAY, 10_000).tekan(Aksi.Selesai)
        val id = c.idAkhir
        c.pulang().pada(10).samakan(GOPAY, 230_000)
        assertEquals(0L, c.tidakTercatat)
        c.tekan(Aksi.BukaKartu(GOPAY)).buka(id).tekan(Aksi.Hapus, Aksi.Hapus)
        c.cek(GOPAY, 230_000, 10_000, 0)
        assertEquals(Layar.AKUN to "Transaksinya udah dihapus", c.k.layar to c.tampilAkun().pesan)
    }

    @Test fun `K5 gaji masuk tanpa dicatat`() = Coba().samakan(BRIMO, 899_000).pada(9).samakan(BRIMO, 5_899_000).cek(BRIMO, 5_899_000, 0, 0)

    @Test fun `K7 salah ketik lalu dibetulkan`() {
        val c = Coba().samakan(GOPAY, 240_000).pada(9).samakan(GOPAY, 1_800_000)
        c.pada(10).tekan(Aksi.BukaKartu(GOPAY), Aksi.BukaPenyamaan(c.idAkhir))
        assertEquals("1.800.000", c.tampilSamakan().angka)
        repeat(7) { c.tekan(Aksi.HapusAngka) }
        c.tuts(180_000).tekan(Aksi.Samakan)
        c.cek(GOPAY, 180_000, 60_000, 0)
    }

    @Test fun `K8 bayar dulu, saldo awal belakangan`() {
        val c = Coba().pada(9).bayar(BSI, 10_000).tekan(Aksi.Selesai)
        c.cek(BSI, null, 0, 10_000)
        c.pulang().pada(10).samakan(BSI, 500_000).cek(BSI, 500_000, 0, 10_000)
    }

    /** GoPay 150.000, QRIS 10.000 jam 12.00 keliru lewat DANA, GoPay disamakan sesudahnya, lalu akunnya dibetulkan. */
    private fun k9(vararg sama: Pair<Long, Long>): Coba {
        val c = Coba().samakan(GOPAY, 150_000).pada(12).bayar(DANA, 10_000)
        val id = c.idAkhir
        c.pulang()
        sama.forEach { (t, angka) -> c.kini = t; c.samakan(GOPAY, angka) }
        c.kini += 60_000
        return c.buka(id).tekan(Aksi.BukaPilihanAkun, Aksi.PilihAkun(GOPAY))
    }

    @Test fun `K9 dan K10 dijawab sebelum atau sesudah`() {
        val c = k9(jam(12, 30) to 140_000)
        assertNull("Baru bertanya sesudah Selesai ditekan", c.tampilTransaksi().tanya)
        c.tekan(Aksi.Selesai)
        val tanya = c.tampilTransaksi().tanya!!
        assertEquals("Sebelum atau sesudah GoPay disamakan jam 12.30?", tanya.kalimat)
        assertEquals(listOf("Sebelum", "Sesudah"), tanya.pilihan.map { it.nama })
        assertEquals(listOf("Sebelum GoPay disamakan", "Sesudah GoPay disamakan"), tanya.pilihan.map { it.sebut })
        assertEquals("Belum dijawab berarti masih Menunggu", Status.MENUNGGU, c.k.transaksi!!.status)
        c.cek(GOPAY, 140_000, 10_000, 0)

        val sesudah = Coba(c.k).also { it.kini = c.kini }.jawab("Sesudah")
        sesudah.cek(GOPAY, 130_000, 10_000, 10_000)
        assertEquals("Jam bayarnya tidak berubah", jam(12), sesudah.k.transaksi!!.t)
        c.jawab("Sebelum").cek(GOPAY, 140_000, 0, 10_000)
        assertEquals(Status.SELESAI to null, c.k.transaksi!!.status to c.k.transaksi!!.urut)
    }

    @Test fun `dua penyamaan, tiga pilihan`() {
        val c = k9(jam(12, 30) to 150_000, jam(13) to 140_000).tekan(Aksi.Selesai)
        val tanya = c.tampilTransaksi().tanya!!
        assertEquals("Sebelum atau sesudah GoPay disamakan jam 12.30 dan 13.00?", tanya.kalimat)
        assertEquals(listOf("Sebelum", "Di antaranya", "Sesudah"), tanya.pilihan.map { it.nama })
        fun jawab(nama: String) = Coba(c.k).also { it.kini = c.kini }.jawab(nama)
        jawab("Di antaranya").cek(GOPAY, 140_000, 0, 10_000)
        jawab("Sebelum").cek(GOPAY, 140_000, 10_000, 10_000) // disamakan 150.000 berarti ada 10.000 masuk, lalu 10.000 hilang
        jawab("Sesudah").cek(GOPAY, 130_000, 10_000, 10_000)
    }

    @Test fun `tiga penyamaan atau lebih, satu pilihan per celah`() {
        val c = k9(jam(12, 30) to 150_000, jam(13) to 140_000, jam(14, 10) to 140_000).tekan(Aksi.Selesai)
        val tanya = c.tampilTransaksi().tanya!!
        assertEquals("Sebelum atau sesudah GoPay disamakan jam 12.30, 13.00, dan 14.10?", tanya.kalimat)
        assertEquals(listOf("Sebelum", "12.30 sampai 13.00", "13.00 sampai 14.10", "Sesudah"), tanya.pilihan.map { it.nama })
        val hasil = tanya.pilihan.map { p -> Coba(c.k).also { it.kini = c.kini }.tekan(p.aksi) }
        assertEquals(listOf(140_000L, 140_000L, 140_000L, 130_000L), hasil.map { it.saldo(GOPAY) })
        assertEquals(listOf(10_000L, 0L, 10_000L, 10_000L), hasil.map { it.tidakTercatat })
    }

    @Test fun `pertanyaan muncul pada hari apa pun`() {
        val c = Coba().pada(8, 0, 25).samakan(GOPAY, 150_000).pada(12, 0, 25).bayar(DANA, 10_000)
        val id = c.idAkhir
        c.pulang().pada(12, 30, 26).samakan(GOPAY, 140_000).pada(9).samakan(GOPAY, 140_000)
        c.buka(id).tekan(Aksi.PilihAkun(GOPAY), Aksi.Selesai)
        assertEquals("Sebelum atau sesudah GoPay disamakan kemarin jam 12.30 dan hari ini jam 09.00?", c.tampilTransaksi().tanya!!.kalimat)
        c.jawab("Sebelum").cek(GOPAY, 140_000, 0, 10_000)
    }

    @Test fun `sisa saldo di transaksi lain memicu pertanyaan`() {
        // Temuan: A dan B sama-sama Menunggu di GoPay. B selesai duluan dengan sisa saldo, A baru dibayar sesudahnya.
        val c = Coba().samakan(GOPAY, 150_000).pada(11, 50).bayar(GOPAY, 20_000)
        val a = c.idAkhir
        c.pulang().pada(11, 52).bayar(GOPAY, 10_000).pada(12, 5).tekan(Aksi.KetikSisa("140000"), Aksi.Selesai).pulang()
        c.pada(12, 12).buka(a).tekan(Aksi.KetikSisa("120000"))
        assertEquals("Belum bisa dihitung sebelum dijawab", "selisihnya dihitung sesudah Selesai", c.tampilTransaksi().ketSisa)
        c.tekan(Aksi.Selesai)
        assertEquals("120000", c.k.tempat.sisa)
        c.jawab("Sesudah").cek(GOPAY, 120_000, 0, 30_000)
    }

    @Test fun `penyamaan sebelum transaksi dibuat tidak memicu pertanyaan`() {
        val c = Coba().samakan(GOPAY, 150_000).pada(9).samakan(GOPAY, 150_000).pada(9).bayar(GOPAY, 10_000).tekan(Aksi.Selesai)
        c.cek(GOPAY, 140_000, 0, 10_000)
    }

    @Test fun `transaksi Dibatalkan yang jadi Selesai tidak ditanya`() {
        val c = k9(jam(12, 30) to 140_000).tekan(Aksi.Batalkan, Aksi.BalikStatus)
        assertNull(c.tampilTransaksi().tanya)
        c.cek(GOPAY, 140_000, 0, 10_000)
    }

    @Test fun `jawaban sebelum atau sesudah tidak hilang`() {
        val c = k9(jam(12, 30) to 140_000).tekan(Aksi.Selesai).jawab("Sesudah")
        assertEquals(jam(12, 30), c.k.transaksi!!.urut)
        c.tekan(Aksi.PilihAkun(GOPAY))
        c.cek(GOPAY, 130_000, 10_000, 10_000)
        c.tekan(Aksi.BalikStatus, Aksi.BalikStatus)
        c.cek(GOPAY, 130_000, 10_000, 10_000)
        c.tekan(Aksi.PilihAkun(DANA), Aksi.PilihAkun(GOPAY))
        c.cek(GOPAY, 130_000, 10_000, 10_000)
    }

    @Test fun `jawaban sebelum atau sesudah ikut berlaku di akun penggantinya`() {
        // Dijawab dibayar sesudah 12.30, jadi pasti juga sesudah DANA disamakan jam 12.15.
        val c = Coba().samakan(GOPAY, 150_000).samakan(DANA, 80_000).pada(12).bayar(GOPAY, 10_000)
        val id = c.idAkhir
        c.pulang().pada(12, 15).samakan(DANA, 80_000).pada(12, 20).bayar(GOPAY, 5_000).pada(12, 30).tekan(Aksi.KetikSisa("145000"), Aksi.Selesai).pulang()
        c.pada(12, 40).buka(id).tekan(Aksi.Selesai).jawab("Sesudah").tekan(Aksi.PilihAkun(DANA))
        assertEquals(listOf(145_000L, 70_000L), listOf(c.saldo(GOPAY), c.saldo(DANA)))
    }

    @Test fun `penyamaan yang dijawab lalu dihapus tidak menggeser transaksinya`() {
        val c = k9(jam(12, 30) to 150_000, jam(13) to 140_000).tekan(Aksi.Selesai).jawab("Di antaranya").pulang()
        val satu = c.k.catatan.sama.first { it.t == jam(12, 30) }.id
        c.tekan(Aksi.BukaKartu(GOPAY), Aksi.BukaPenyamaan(satu), Aksi.Hapus, Aksi.Hapus).cek(GOPAY, 140_000, 0, 10_000)
        c.tekan(Aksi.BukaPenyamaan(c.k.catatan.sama.last().id), Aksi.Hapus, Aksi.Hapus).cek(GOPAY, 140_000, 0, 10_000)
    }

    @Test fun `mengubah isian menutup pertanyaannya`() {
        for (aksi in listOf(Aksi.KetikNominal("12000"), Aksi.KetikSisa("5"), Aksi.BukaPilihanAkun, Aksi.PilihAkun(DANA), Aksi.BukaSemuaKelompok)) {
            val c = k9(jam(12, 30) to 140_000).tekan(Aksi.Selesai, aksi)
            assertNull(c.tampilTransaksi().tanya)
            c.tekan(Aksi.JawabTanya(null))
            assertEquals("Jawaban yang terlambat diabaikan", Status.MENUNGGU, c.k.transaksi!!.status)
        }
    }

    // F1, selesai bila

    @Test fun `F1 saldo awal BSI dihapus selama belum disamakan lagi`() {
        val c = Coba().samakan(GOPAY, 150_000).samakan(BSI, 375_000)
        assertEquals("525.000", c.tampilBeranda().total)
        c.tekan(Aksi.BukaKartu(BSI), Aksi.BukaPenyamaan(c.idAkhir))
        assertEquals("Hapus", c.tampilSamakan().hapus)
        c.tekan(Aksi.Hapus)
        assertEquals("Yakin hapus?", c.tampilSamakan().hapus)
        assertEquals(375_000L, c.saldo(BSI))
        c.tekan(Aksi.Hapus)
        assertEquals("Belum diisi", c.tampilAkun().saldo)
        val b = c.pulang().tampilBeranda()
        assertEquals("Semua saldo, 1 dari 6 akun" to "150.000", b.judulSaldo to b.total)
        assertEquals("isi saldonya" to "belum diisi", b.kartu.first { it.akun == BSI }.let { it.saldo to it.kapan })
    }

    @Test fun `F1 saldo awal yang sudah disamakan lagi hanya bisa diubah`() {
        val c = Coba().samakan(BSI, 375_000)
        val awal = c.idAkhir
        c.pada(9).samakan(BSI, 300_000).tekan(Aksi.BukaKartu(BSI), Aksi.BukaPenyamaan(awal))
        assertNull(c.tampilSamakan().hapus)
        c.tekan(Aksi.Hapus, Aksi.Hapus)
        assertEquals(375_000L, c.k.catatan.sama.first { it.id == awal }.angka)
        repeat(6) { c.tekan(Aksi.HapusAngka) }
        c.tuts(320_000).tekan(Aksi.Samakan)
        c.cek(BSI, 300_000, 20_000, 0)
    }

    @Test fun `F1 penyamaan biasa bisa dihapus`() {
        val c = Coba().samakan(GOPAY, 150_000).pada(9).samakan(GOPAY, 100_000)
        c.tekan(Aksi.BukaKartu(GOPAY), Aksi.BukaPenyamaan(c.idAkhir), Aksi.Hapus, Aksi.Hapus)
        c.cek(GOPAY, 150_000, 0, 0)
        assertEquals("Penyamaannya udah dihapus", c.tampilAkun().pesan)
    }

    @Test fun `A13 saldo awal di akun yang salah, sesudah transaksinya dihapus`() {
        val c = Coba().samakan(LIVIN, 750_000).bayar(BSI, 10_000).tekan(Aksi.KetikSisa("740000"), Aksi.Selesai)
        val awal = c.idAkhir
        c.tekan(Aksi.Hapus, Aksi.Hapus).pulang().tekan(Aksi.BukaKartu(BSI), Aksi.BukaPenyamaan(awal), Aksi.Hapus, Aksi.Hapus).pulang()
        assertEquals("750.000", c.tampilBeranda().total)
    }

    @Test fun `F1_6 yang Menunggu dibereskan dulu sebelum disamakan`() {
        val c = Coba().samakan(GOPAY, 150_000).bayar(GOPAY, 10_000).pulang().tekan(Aksi.BukaKartu(GOPAY), Aksi.KeSamakan)
        val tahan = c.tampilSamakan().tahan!!
        assertEquals(listOf("Menunggu, 10.000"), tahan.menunggu.map { it.judul })
        c.tuts(5_000).tekan(Aksi.Samakan)
        assertEquals("Tidak bisa ditembus", 150_000L, c.saldo(GOPAY))
        c.tekan(tahan.utama.aksi, Aksi.Selesai, Aksi.Kembali)
        assertEquals(Layar.SAMAKAN, c.k.layar)
        assertEquals("140.000" to null, c.tampilSamakan().let { it.saldoKartu to it.tahan })
        c.tuts(140_000).tekan(Aksi.Samakan)
        assertEquals("GoPay sekarang 140.000", c.tampilAkun().pesan)
    }

    @Test fun `saldo awal diisi berurutan mulai dari kartu yang ditekan`() {
        val c = Coba().tekan(Aksi.BukaKartu(BRIMO))
        assertEquals("Saldo awal, 1 dari 6", c.tampilSamakan().judul)
        c.tuts(1_000_000).tekan(Aksi.Samakan)
        assertEquals(LIVIN, c.k.tempat.akun)
        c.tekan(Aksi.LewatiAkun, Aksi.LewatiAkun)
        assertEquals("Saldo awal, 4 dari 6" to GOPAY, c.tampilSamakan().judul to c.k.tempat.akun)
        c.tekan(Aksi.LewatiAkun, Aksi.LewatiAkun).tuts(0).tekan(Aksi.Samakan)
        assertEquals(Layar.BERANDA, c.k.layar)
        assertEquals("DANA sekarang 0", c.tampilBeranda().pesan)
        assertEquals("1.000.000" to "Semua saldo, 2 dari 6 akun", c.tampilBeranda().let { it.total to it.judulSaldo })
    }

    // F2, selesai bila

    @Test fun `F2 Selesai mengurangi saldo dan muncul di daftar akun`() {
        val c = Coba().samakan(GOPAY, 150_000).bayar(GOPAY, 10_000)
        assertEquals("150.000" to "140.000", c.tampilTransaksi().let { it.saldoDulu to it.saldo })
        assertEquals(150_000L, c.saldo(GOPAY))
        c.tekan(Aksi.Selesai)
        assertEquals(140_000L, c.saldo(GOPAY))
        c.pulang().tekan(Aksi.BukaKartu(GOPAY))
        assertEquals("Selesai" to "-10.000", c.tampilAkun().riwayat.first().isi.first().let { it.ket to it.uang })
    }

    @Test fun `F2 Batalkan tidak mengubah saldo dan mengabaikan sisa saldo`() {
        val c = Coba().samakan(GOPAY, 150_000).bayar(GOPAY, 10_000).tekan(Aksi.KetikSisa("140000"), Aksi.Batalkan)
        c.cek(GOPAY, 150_000, 0, 0)
        assertEquals(1, c.k.catatan.sama.size)
        assertEquals(Status.DIBATALKAN, c.k.transaksi!!.status)
        c.tekan(Aksi.BalikStatus)
        assertEquals("Isian yang sudah diabaikan tidak muncul lagi", 1, c.k.catatan.sama.size)
    }

    @Test fun `F2 app tidak terpasang`() {
        val c = Coba().samakan(GOPAY, 150_000).tekan(Aksi.KeBayar).tuts(10_000)
        val nomor = c.k.catatan.nomor
        c.tekan(Aksi.BayarLewat(BSI, setOf(GOPAY, DANA)))
        assertEquals(emptyList<Efek>(), c.efek)
        assertEquals(Layar.BAYAR to nomor, c.k.layar to c.k.catatan.nomor)
        assertEquals(listOf("App BYOND nggak ada di HP ini", "Pilih akun lain"), Tampil.bayar(c.k).petunjuk)
        c.tekan(Aksi.BayarLewat(GOPAY, setOf(GOPAY, DANA)))
        assertEquals(Layar.TRANSAKSI, c.k.layar)
    }

    @Test fun `F2_11 akun belum bisa dipilih selama nominalnya 0`() {
        val c = Coba().tekan(Aksi.KeBayar, Aksi.Tuts("0"), Aksi.Tuts("000"), Aksi.BayarLewat(GOPAY, setOf(GOPAY)))
        assertEquals(Layar.BAYAR, c.k.layar)
        assertTrue(Tampil.bayar(c.k).ubin.all { it.mati })
    }

    @Test fun `F2 kelompok dipilih tanpa nama toko`() {
        val c = Coba().bayar(GOPAY, 10_000).tekan(Aksi.PilihKelompok(Kelompok.MAKAN), Aksi.Selesai)
        assertEquals(10_000L, c.kelompok(Kelompok.MAKAN))
        assertEquals("Tanpa nama toko tidak ada yang diingat", emptyMap<String, Kelompok>(), c.k.catatan.ingat)
    }

    @Test fun `F2 toko dan kelompok kosong tetap bisa Selesai`() {
        val c = Coba().bayar(GOPAY, 10_000).tekan(Aksi.Selesai)
        assertEquals(10_000L, c.kelompok(Kelompok.BELUM))
        assertEquals("Belum dikelompokkan", c.tampilTransaksi().ketKelompok)
    }

    @Test fun `F2_6 ganti akun membawa penyamaan dari sisa saldo`() {
        val c = Coba().samakan(GOPAY, 150_000).samakan(DANA, 80_000).pada(9).bayar(GOPAY, 10_000).tekan(Aksi.KetikSisa("70000"), Aksi.Selesai)
        c.cek(GOPAY, 70_000, 70_000, 10_000)
        c.tekan(Aksi.PilihAkun(DANA)).cek(DANA, 70_000, 0, 10_000)
        assertEquals(150_000L, c.saldo(GOPAY))
    }

    @Test fun `F2_10 saran nama toko`() {
        val c = Coba()
        for (t in listOf("Kopi Pojok", "Warung Kopi Asri", "kopi pojok", "Bakso Pak Min", "Kopi Tuku", "Kopi Senja")) {
            c.kini += 60_000
            c.bayar(GOPAY, 10_000).tekan(Aksi.KetikToko(t), Aksi.Selesai).pulang()
        }
        c.kini += 60_000
        c.bayar(GOPAY, 5_000).tekan(Aksi.KetikToko("ko"))
        assertEquals("Paling banyak tiga, yang terbaru dulu, tanpa kembar", listOf("Kopi Senja", "Kopi Tuku", "kopi pojok"), c.tampilTransaksi().saran.map { it.nama })
        c.tekan(Aksi.KetikToko("ASRI"))
        assertEquals("Awal kata mana pun", listOf("Warung Kopi Asri"), c.tampilTransaksi().saran.map { it.nama })
        c.tekan(c.tampilTransaksi().saran.single().aksi)
        assertEquals("Warung Kopi Asri" to 0, c.tampilTransaksi().let { it.toko to it.saran.size })
    }

    @Test fun `F2_13 pilihan Reyhan tidak diganti tebakan`() {
        val c = Coba().bayar(GOPAY, 10_000).tekan(Aksi.KetikToko("Warung Bu Sri"), Aksi.PilihKelompok(Kelompok.MAKAN), Aksi.Selesai).pulang()
        c.bayar(GOPAY, 5_000).tekan(Aksi.PilihKelompok(Kelompok.HIBURAN), Aksi.KetikToko("warung bu sri "))
        assertEquals("Buat apa?", c.tampilTransaksi().ketKelompok)
        c.tekan(Aksi.Selesai)
        assertEquals(5_000L, c.kelompok(Kelompok.HIBURAN))
        assertEquals("warung bu sri", c.k.transaksi!!.toko)
    }

    @Test fun `F2_14 toko dan kelompok tersimpan selama Menunggu, sisa saldo tidak`() {
        val c = Coba().samakan(GOPAY, 150_000).bayar(GOPAY, 10_000)
        val id = c.idAkhir
        c.tekan(Aksi.KetikToko("Kopi Pojok"), Aksi.PilihKelompok(Kelompok.TAGIHAN), Aksi.KetikSisa("5000"), Aksi.Kembali)
        assertEquals("GoPay, Kopi Pojok", c.tampilBeranda().menunggu.single().ket)
        val t = c.buka(id).tampilTransaksi()
        assertEquals(listOf("Kopi Pojok", "Tagihan", ""), listOf(t.toko, t.semua.nama, t.sisa))
    }

    // Temuan B8

    @Test fun `B8a kembali biasa dari app pembayaran`() {
        val c = Coba().samakan(GOPAY, 150_000).pada(12, 2).tekan(Aksi.KeBayar).tuts(10_000).tekan(Aksi.BayarLewat(GOPAY, setOf(GOPAY)))
        val (simpan, buka) = c.efek
        val ditulis = (simpan as Efek.Simpan).isi
        assertEquals("Menunggu sudah ada di berkas sebelum app dibuka", Status.MENUNGGU, ditulis.catatan.tx.single().status)
        assertEquals(Layar.TRANSAKSI, ditulis.tempat!!.layar)
        assertEquals(Efek.BukaApp(GOPAY, c.idAkhir), buka)
        c.tekan(Aksi.KeBelakang).pada(12, 4)
        assertEquals("Menunggu" to "10.000", c.tampilTransaksi().let { it.status.nama to it.nominal })
        c.tekan(Aksi.Kembali)
        assertEquals("Kembalinya ke Beranda, bukan ke Bayar", Layar.BERANDA, c.k.layar)
    }

    @Test fun `B8b Android mematikan app selagi app pembayaran terbuka`() {
        val c = Coba().samakan(GOPAY, 150_000).bayar(GOPAY, 10_000).tekan(Aksi.KetikSisa("140000"), Aksi.KetikNominal("9000"), Aksi.KeBelakang)
        val lagi = Coba(Perilaku.mulai(HasilBaca.Ada(c.berkas!!), lanjutkan = true))
        val t = lagi.tampilTransaksi()
        assertEquals(listOf("9.000", "140.000", "Menunggu"), listOf(t.nominal, t.sisa, t.status.nama))
        assertEquals("Nominal yang belum selesai diketik belum masuk catatan", 10_000L, lagi.k.transaksi!!.n)
        lagi.tekan(Aksi.Kembali)
        assertEquals(Layar.BERANDA, lagi.k.layar)
    }

    @Test fun `B8c ditutup paksa lalu dibuka dari ikon`() {
        val c = Coba().samakan(GOPAY, 150_000).pada(12, 2).bayar(GOPAY, 10_000)
        val lagi = Coba(Perilaku.mulai(HasilBaca.Ada(c.berkas!!), lanjutkan = false)).pada(12, 4)
        assertEquals(Layar.BERANDA, lagi.k.layar)
        assertEquals("Menunggu, 10.000", lagi.tampilBeranda().menunggu.single().judul)
        assertEquals("Tadi jadi bayar?", lagi.tampilBeranda().sapaan.teks)
        assertEquals(Status.MENUNGGU, lagi.k.catatan.tx.single().status)
    }

    // Lama ditinggal: keputusan Reyhan 30 Des 2026

    /** Tiap layar yang bisa ditinggal, dengan isian yang belum selesai. */
    private fun ditinggalDi(): Map<Layar, Coba> {
        fun c() = Coba().samakan(GOPAY, 150_000).pada(12, 2)
        return mapOf(
            Layar.BERANDA to c(),
            Layar.KENALAN to c().tekan(Aksi.BukaKartuku, Aksi.KetikNama("Rara")),
            Layar.BAYAR to c().tekan(Aksi.KeBayar).tuts(10_000),
            Layar.TRANSAKSI to c().bayar(GOPAY, 10_000).tekan(Aksi.KetikToko("Kopi Pojok"), Aksi.KetikSisa("140000"), Aksi.KetikNominal("3")),
            Layar.AKUN to c().tekan(Aksi.BukaKartu(GOPAY)),
            Layar.SAMAKAN to c().tekan(Aksi.BukaKartu(GOPAY), Aksi.KeSamakan).tuts(99),
        ).onEach { (layar, c) -> assertEquals(layar, c.k.layar) }
    }

    @Test fun `ditinggal belum satu jam tetap di layar dan isian yang sama`() {
        for ((layar, c) in ditinggalDi()) {
            val dulu = c.k
            c.tekan(Aksi.KeBelakang).pada(13, 1).tekan(Aksi.KeDepan)
            assertEquals("$layar", dulu, c.k)
        }
    }

    @Test fun `ditinggal satu jam mulai dari Beranda, dan catatannya tidak berubah`() {
        for ((layar, c) in ditinggalDi()) {
            val catatan = c.k.catatan
            val aku = c.k.aku
            c.tekan(Aksi.KeBelakang).pada(13, 2).tekan(Aksi.KeDepan)
            assertEquals("$layar", Layar.BERANDA, c.k.layar)
            assertEquals("$layar: nominal yang belum selesai diketik tidak masuk catatan", catatan, c.k.catatan)
            assertEquals("$layar", aku, c.k.aku)
            assertEquals("$layar: tidak ada isian yang tertinggal", c.k.tempat, Tempat(akun = c.k.tempat.akun, sapaKe = c.k.tempat.sapaKe, pesan = c.k.tempat.pesan))
            assertEquals("$layar", true, c.k.kembaliMenutupApp)
        }
    }

    @Test fun `pembayaran yang ditinggal lama menunggu di Beranda`() {
        val c = Coba().samakan(GOPAY, 150_000).pada(12, 2).bayar(GOPAY, 10_000).tekan(Aksi.KeBelakang).pada(15).tekan(Aksi.KeDepan)
        assertEquals("Menunggu, 10.000", c.tampilBeranda().menunggu.single().judul)
        assertEquals(150_000L, c.saldo(GOPAY))
    }

    @Test fun `lama ditinggal juga berlaku kalau Android sempat mematikan app`() {
        val c = Coba().samakan(GOPAY, 150_000).pada(12, 2).bayar(GOPAY, 10_000).tekan(Aksi.KeBelakang)
        fun lagi(jam: Int, menit: Int) = Coba(Perilaku.mulai(HasilBaca.Ada(c.berkas!!), lanjutkan = true)).pada(jam, menit).tekan(Aksi.KeDepan).k.layar
        assertEquals(Layar.TRANSAKSI, lagi(12, 40))
        assertEquals(Layar.BERANDA, lagi(13, 2))
        assertEquals("Jam HP yang dimundurkan bukan berarti lama ditinggal", Layar.TRANSAKSI, lagi(9, 0))
    }

    @Test fun `Kenalan yang belum selesai tidak dilompati walau lama ditinggal`() {
        val c = baru().tekan(Aksi.KeBelakang).pada(20).tekan(Aksi.KeDepan)
        assertEquals(Layar.HALO, c.k.layar)
        c.tekan(Aksi.MulaiKenalan, Aksi.KetikNama("Rara"), Aksi.LanjutKenalan, Aksi.KeBelakang).pada(8, tanggal = 28).tekan(Aksi.KeDepan)
        assertEquals(Layar.KENALAN to Langkah.UMUR, c.k.layar to c.k.tempat.langkah)
    }

    @Test fun `kabar tentang berkasnya tidak hilang karena lama ditinggal`() {
        for ((layar, c) in ditinggalDi()) {
            c.tekan(Aksi.KeBelakang)
            val berkas = c.berkas!!
            c.tekan(Aksi.GagalSimpan()).pada(14).tekan(Aksi.KeDepan)
            assertEquals("$layar", "Catatannya gagal disimpan", c.tampilBeranda().pesan)
            val d = Coba(Perilaku.mulai(HasilBaca.Ada(berkas, dariSalinan = true), lanjutkan = true)).pada(14).tekan(Aksi.KeDepan)
            assertEquals("$layar", "Catatan terakhir mungkin belum masuk", d.tampilBeranda().pesan)
        }
    }

    @Test fun `toko yang dibetulkan sesudah Selesai tetap diingat walau halamannya lama ditinggal`() {
        val c = Coba().pada(12).bayar(GOPAY, 10_000).tekan(Aksi.PilihKelompok(Kelompok.MAKAN), Aksi.Selesai, Aksi.KetikToko("Kopi Pojok "), Aksi.KetikNominal("3"))
        c.tekan(Aksi.KeBelakang).pada(14).tekan(Aksi.KeDepan)
        assertEquals(mapOf("kopi pojok" to Kelompok.MAKAN), c.k.catatan.ingat)
        assertEquals("Kopi Pojok" to 10_000L, c.k.catatan.tx.single().let { it.toko to it.n })
        assertEquals("ikut ditulis", c.k.catatan, c.berkas!!.catatan)
    }

    @Test fun `semua cara membuka app gagal`() {
        val c = Coba().samakan(GOPAY, 150_000).bayar(GOPAY, 10_000)
        c.tekan(Aksi.AppGagalDibuka(c.idAkhir))
        assertEquals(emptyList<Transaksi>(), c.k.catatan.tx)
        assertEquals("Penghapusannya ikut ditulis", emptyList<Transaksi>(), c.berkas!!.catatan.tx)
        val b = Tampil.bayar(c.k)
        assertEquals(listOf("10.000", "App GoPay nggak ada di HP ini"), listOf(b.nominal, b.petunjuk[0]))
        assertEquals("app nggak ada", b.ubin.single { it.akun == GOPAY }.tanda)
        c.tekan(Aksi.Kembali)
        assertEquals(Layar.BERANDA, c.k.layar)
    }

    @Test fun `gagal menyimpan sebelum app dibuka`() {
        val c = Coba().bayar(GOPAY, 10_000).let { it.tekan(Aksi.GagalSimpan(it.idAkhir)) }
        assertEquals(Layar.BAYAR to 0, c.k.layar to c.k.catatan.tx.size)
        assertEquals(listOf("Catatannya gagal disimpan", "Coba lagi"), Tampil.bayar(c.k).petunjuk)
    }

    @Test fun `gagal menyimpan di halaman transaksi tetap dikabarkan sampai tulisan berikutnya berhasil`() {
        val c = Coba().samakan(GOPAY, 150_000).bayar(GOPAY, 10_000).tekan(Aksi.Selesai, Aksi.GagalSimpan(null))
        assertEquals("Catatannya gagal disimpan", Coba(c.k).tekan(Aksi.Kembali).tampilBeranda().pesan)
        assertNull("Tulisan berikutnya memuat semuanya", Coba(c.k).tekan(Aksi.PilihKelompok(Kelompok.MAKAN), Aksi.Kembali).tampilBeranda().pesan)
    }

    // Temuan B10

    @Test fun `B10 kabar dari app bukan berarti isiannya ditinggal`() {
        val c = Coba().samakan(GOPAY, 150_000).bayar(GOPAY, 10_000).tekan(Aksi.Selesai, Aksi.KetikNominal(""), Aksi.KetikNominal("3"), Aksi.GagalSimpan(null))
        assertEquals("3" to 10_000L, c.tampilTransaksi().nominal to c.k.transaksi!!.n)
    }

    @Test fun `B10 nominal baru masuk catatan saat isiannya ditinggal`() {
        val c = Coba().samakan(GOPAY, 150_000).bayar(GOPAY, 10_000).tekan(Aksi.Selesai)
        c.tekan(Aksi.KetikNominal(""), Aksi.KetikNominal("3"))
        assertEquals("Angka di layar langsung ikut berubah", "3" to "sekarang 149.997", c.tampilTransaksi().let { it.nominal to it.saldo })
        assertEquals("Catatannya belum", 140_000L, c.saldo(GOPAY))
        c.tekan(Aksi.KeBelakang)
        assertEquals("Mati di tengah mengetik: nominal lama yang tersisa", 10_000L, c.berkas!!.catatan.tx.single().n)
        c.tekan(Aksi.KetikNominal("30.000"), Aksi.NominalDitinggal)
        assertEquals(120_000L, c.saldo(GOPAY))
        assertEquals(30_000L, c.berkas!!.catatan.tx.single().n)
    }

    @Test fun `B10 berpindah lewat tombol lain juga menyimpan nominalnya`() {
        for (aksi in listOf(Aksi.Kembali, Aksi.Selesai, Aksi.Batalkan, Aksi.KetikToko("K"), Aksi.KetikSisa("1"), Aksi.BukaPilihanAkun, Aksi.PilihKelompok(Kelompok.MAKAN))) {
            val c = Coba().bayar(GOPAY, 10_000).tekan(Aksi.KetikNominal("12500"), aksi)
            assertEquals(12_500L, c.k.catatan.tx.single().n)
        }
    }

    @Test fun `nominal yang dikosongkan kembali ke semula dan menahan Selesai`() {
        val c = Coba().samakan(GOPAY, 150_000).bayar(GOPAY, 10_000).tekan(Aksi.KetikNominal(""))
        assertEquals(Tombol("Isi nominalnya dulu", mati = true), c.tampilTransaksi().utama)
        c.tekan(Aksi.Selesai)
        assertEquals(Status.MENUNGGU to "", c.k.transaksi!!.status to c.tampilTransaksi().nominal)
        c.tekan(Aksi.NominalDitinggal)
        assertEquals("10.000" to Tombol("Selesai"), c.tampilTransaksi().let { it.nominal to it.utama })
    }

    // Temuan B11 dan C10

    @Test fun `B11 tebakan dihitung ulang selagi Menunggu`() {
        val c = Coba().bayar(GOPAY, 15_000).tekan(Aksi.KetikToko("Nasi Goreng Baru"))
        val satu = c.idAkhir
        c.pulang().bayar(GOPAY, 15_000).tekan(Aksi.KetikToko("Nasi Goreng Baru"))
        val dua = c.idAkhir
        c.pulang().buka(satu).tekan(Aksi.PilihKelompok(Kelompok.MAKAN), Aksi.Selesai).pulang().buka(dua)
        assertEquals("Kepilih sendiri, dari Nasi Goreng Baru", c.tampilTransaksi().ketKelompok)
        c.tekan(Aksi.Selesai)
        assertEquals(30_000L, c.kelompok(Kelompok.MAKAN))
    }

    @Test fun `F4_4 toko yang dikenal belakangan ditebak saat transaksinya Jadi Selesai`() {
        val c = Coba().bayar(GOPAY, 10_000).tekan(Aksi.KetikToko("Nasi Goreng Baru"), Aksi.Batalkan)
        val id = c.idAkhir
        c.pulang().bayar(GOPAY, 15_000).tekan(Aksi.KetikToko("Nasi Goreng Baru"), Aksi.PilihKelompok(Kelompok.MAKAN), Aksi.Selesai).pulang()
        c.tekan(Aksi.BukaKartu(GOPAY)).buka(id).tekan(Aksi.BalikStatus)
        assertEquals("Kepilih sendiri, dari Nasi Goreng Baru", c.tampilTransaksi().ketKelompok)
        assertEquals(25_000L, c.kelompok(Kelompok.MAKAN))
    }

    @Test fun `B11 kelompok yang sengaja dilepas tidak terisi lagi`() {
        val c = Coba().bayar(GOPAY, 10_000).tekan(Aksi.KetikToko("Warung Bu Sri"), Aksi.PilihKelompok(Kelompok.MAKAN), Aksi.Selesai).pulang()
        c.bayar(GOPAY, 5_000).tekan(Aksi.KetikToko("Warung Bu Sri"), Aksi.PilihKelompok(Kelompok.MAKAN), Aksi.PilihKelompok(Kelompok.MAKAN))
        val id = c.idAkhir
        c.tekan(Aksi.KetikToko("Warung Bu Sr"), Aksi.KetikToko("Warung Bu Sri"), Aksi.Kembali).buka(id)
        assertEquals("Buat apa? Boleh dilewati", c.tampilTransaksi().ketKelompok)
        c.tekan(Aksi.Selesai)
        assertEquals(5_000L, c.kelompok(Kelompok.BELUM))
        assertEquals("Melepas bukan memilih, ingatannya tetap", Kelompok.MAKAN, c.k.catatan.tebak("warung bu sri"))
    }

    @Test fun `C10 transaksi lama tidak mengubah ingatan dan tidak ikut berubah`() {
        val c = Coba()
        fun beli(kel: Kelompok): Long {
            c.kini += 60_000
            c.bayar(GOPAY, 10_000).tekan(Aksi.KetikToko("Toko Jaya"), Aksi.PilihKelompok(kel), Aksi.Selesai).pulang()
            return c.idAkhir
        }
        val lama = beli(Kelompok.BELANJA)
        beli(Kelompok.MAKAN)
        c.tekan(Aksi.BukaKartu(GOPAY)).buka(lama).tekan(Aksi.BalikStatus, Aksi.BalikStatus, Aksi.Kembali)
        assertEquals(Kelompok.MAKAN, c.k.catatan.tebak("toko jaya"))
        assertEquals(10_000L, c.kelompok(Kelompok.BELANJA))
        c.buka(lama).tekan(Aksi.PilihKelompok(Kelompok.HIBURAN))
        assertEquals("Diganti sendiri oleh Reyhan: diingat (F4.5)", Kelompok.HIBURAN, c.k.catatan.tebak("toko jaya"))
        assertEquals(10_000L, c.kelompok(Kelompok.MAKAN))
    }

    @Test fun `toko yang dibetulkan sesudah Selesai diingat saat halamannya ditinggal`() {
        val c = Coba().bayar(GOPAY, 10_000).tekan(Aksi.PilihKelompok(Kelompok.MAKAN), Aksi.Selesai)
        "Kopi Pojok ".indices.forEach { c.tekan(Aksi.KetikToko("Kopi Pojok ".take(it + 1))) }
        assertEquals(emptyMap<String, Kelompok>(), c.k.catatan.ingat)
        c.tekan(Aksi.Kembali)
        assertEquals(mapOf("kopi pojok" to Kelompok.MAKAN), c.k.catatan.ingat)
        assertEquals("Kopi Pojok", c.k.catatan.tx.single().toko)
    }

    // Hapus

    @Test fun `mengubah isian apa pun membatalkan Yakin hapus`() {
        for (aksi in listOf(Aksi.KetikNominal("1"), Aksi.KetikToko("a"), Aksi.PilihKelompok(Kelompok.MAKAN), Aksi.BukaPilihanAkun, Aksi.KeBelakang)) {
            val c = Coba().bayar(GOPAY, 10_000).tekan(Aksi.Selesai, Aksi.Hapus)
            assertEquals("Yakin hapus?", c.tampilTransaksi().hapus)
            c.tekan(aksi)
            assertEquals("Hapus", c.tampilTransaksi().hapus)
            c.tekan(Aksi.Hapus)
            assertEquals(1, c.k.catatan.tx.size)
        }
        val c = Coba().samakan(GOPAY, 150_000).let { it.tekan(Aksi.BukaKartu(GOPAY), Aksi.BukaPenyamaan(it.idAkhir), Aksi.Hapus, Aksi.Tuts("1"), Aksi.Hapus) }
        assertEquals(1, c.k.catatan.sama.size)
    }

    @Test fun `isian nominal yang ditinggal karena Hapus ditekan tidak membatalkannya`() {
        val c = Coba().bayar(GOPAY, 10_000).tekan(Aksi.Selesai, Aksi.KetikNominal("12000"), Aksi.Hapus, Aksi.NominalDitinggal)
        assertEquals("Yakin hapus?", c.tampilTransaksi().hapus)
    }

    @Test fun `yang masih Menunggu tidak bisa dihapus`() {
        val c = Coba().bayar(GOPAY, 10_000).tekan(Aksi.Hapus, Aksi.Hapus)
        assertEquals(1, c.k.catatan.tx.size)
        assertNull(c.tampilTransaksi().hapus)
    }

    // F5, selesai bila

    private fun baru() = Coba(Perilaku.mulai(HasilBaca.Kosong, lanjutkan = false))
    private fun Coba.bukaLagi() = Coba(Perilaku.mulai(HasilBaca.Ada(berkas!!), lanjutkan = false))

    @Test fun `F5 semuanya dilewati`() {
        val c = baru()
        assertEquals(Layar.HALO, c.k.layar)
        c.tekan(Aksi.MulaiKenalan, Aksi.LewatiSemua)
        assertEquals(Layar.BERANDA to "Salam kenal", c.k.layar to c.tampilBeranda().sapaan.teks)
        assertEquals("Mau kenalan nanti? Tekan aja sapaannya", c.tampilBeranda().pesan)
        assertEquals("Kenalan tidak muncul lagi", Layar.BERANDA, c.bukaLagi().k.layar)
        c.tekan(Aksi.BukaKartuku)
        assertEquals("Kartu kamu", Tampil.kenalan(c.k).judul)
    }

    @Test fun `F5 dilewati satu per satu`() {
        val c = baru().tekan(Aksi.MulaiKenalan, Aksi.KetikNama("Rara"), Aksi.LanjutKenalan, Aksi.KiriKenalan, Aksi.KiriKenalan)
        assertEquals(Aku("Rara"), c.k.aku)
        assertNull("Ajakannya hanya bila semuanya dilewati", c.tampilBeranda().pesan)
        assertEquals("Salam kenal, Rara", c.tampilBeranda().sapaan.teks)
    }

    @Test fun `F5_6 ditutup di pertanyaan umur`() {
        val c = baru().tekan(Aksi.MulaiKenalan, Aksi.KetikNama("  Rara "), Aksi.LanjutKenalan).bukaLagi()
        assertEquals(listOf(Layar.KENALAN, Langkah.UMUR, "Rara"), listOf(c.k.layar, c.k.tempat.langkah, c.k.aku.nama))
        assertEquals(listOf("Umur berapa,", "Rara?"), Tampil.kenalan(c.k).tanya)
        assertNull("Umur 25 di roda baru usulan", c.k.aku.umur)
        c.tekan(Aksi.PutarRoda(31), Aksi.LanjutKenalan)
        val d = c.bukaLagi()
        assertEquals(listOf(Langkah.KERJA, 31), listOf(d.k.tempat.langkah, d.k.aku.umur))
        d.tekan(Aksi.PilihKerja("Kuliah"), Aksi.LanjutKenalan)
        assertEquals(Layar.BERANDA, d.bukaLagi().k.layar)
        assertEquals(Aku("Rara", 31, "Kuliah"), d.bukaLagi().k.aku)
    }

    @Test fun `F5_6 ditutup di halo dan di pertanyaan nama`() {
        assertEquals(Layar.HALO, baru().tekan(Aksi.KeBelakang).bukaLagi().k.layar)
        val c = baru().tekan(Aksi.MulaiKenalan, Aksi.KetikNama("Ra")).bukaLagi()
        assertEquals(listOf(Layar.KENALAN, Langkah.NAMA, "Ra"), listOf(c.k.layar, c.k.tempat.langkah, c.k.aku.nama))
    }

    @Test fun `umur 25 tersimpan bila Lanjut ditekan tanpa memutar roda`() {
        val c = baru().tekan(Aksi.MulaiKenalan, Aksi.KiriKenalan, Aksi.LanjutKenalan)
        assertEquals(25, c.k.aku.umur)
    }

    @Test fun `F5 nama diganti lewat sapaan`() {
        val c = baru().tekan(Aksi.MulaiKenalan, Aksi.KetikNama("Rara"), Aksi.LanjutKenalan, Aksi.LewatiSemua)
        c.tekan(Aksi.BukaKartuku, Aksi.KetikNama("Bima "))
        assertEquals("Belum disimpan", "Rara", c.k.aku.nama)
        c.tekan(Aksi.LanjutKenalan)
        assertEquals("Bima", c.tampilBeranda().sapaan.nama)
        assertEquals("Bima", c.bukaLagi().tampilBeranda().sapaan.nama)
        assertTrue(c.k.kenalan.selesai)
    }

    @Test fun `F5 kartu ditutup tanpa menyimpan`() {
        val c = baru().tekan(Aksi.MulaiKenalan, Aksi.KetikNama("Rara"), Aksi.LanjutKenalan, Aksi.LewatiSemua)
        c.tekan(Aksi.BukaKartuku, Aksi.KetikNama("Salah"), Aksi.Kembali)
        assertEquals(Layar.BERANDA to "Rara", c.k.layar to c.k.aku.nama)
    }

    @Test fun `F5_7 data bisa dikosongkan lagi`() {
        val c = baru().tekan(Aksi.MulaiKenalan, Aksi.KetikNama("Rara"), Aksi.LanjutKenalan, Aksi.PutarRoda(30), Aksi.LanjutKenalan, Aksi.PilihKerja("PNS"), Aksi.LanjutKenalan)
        c.tekan(Aksi.BukaKartuku, Aksi.KiriKenalan, Aksi.KeLangkah(Langkah.UMUR), Aksi.KiriKenalan, Aksi.KeLangkah(Langkah.KERJA), Aksi.KiriKenalan, Aksi.LanjutKenalan)
        assertEquals(Aku(), c.k.aku)
        assertFalse(c.tampilBeranda().sapaan.teks.contains("Rara"))
    }

    @Test fun `isian Kenalan tidak melewati batasnya`() {
        val c = baru().tekan(Aksi.MulaiKenalan, Aksi.KetikNama("Abcdefghijklmnop"))
        assertEquals("Abcdefghijkl", c.k.aku.nama)
        c.tekan(Aksi.KetikNama("Abcdefghijk\uD83D\uDE00"))
        assertEquals("Emoji tidak terpotong di tengah", "Abcdefghijk", c.k.aku.nama)
        c.tekan(Aksi.KeLangkah(Langkah.KERJA), Aksi.TulisKerja, Aksi.KetikKerja("x".repeat(30)))
        assertEquals(24, c.k.aku.kerja.length)
    }

    // Tombol kembali

    @Test fun `tombol kembali Android`() {
        fun Coba.menutup(): Boolean {
            val ya = k.kembaliMenutupApp
            tekan(Aksi.Kembali)
            assertEquals(ya, Efek.TutupApp in efek)
            return ya
        }
        assertTrue(baru().menutup())
        val c = baru().tekan(Aksi.MulaiKenalan)
        assertTrue("Langkah Nama", c.menutup())
        c.tekan(Aksi.KetikNama("Rara"), Aksi.LanjutKenalan, Aksi.LanjutKenalan, Aksi.TulisKerja)
        assertFalse("Menutup isian tulis sendiri dulu", c.menutup())
        assertEquals(Langkah.KERJA, c.k.tempat.langkah)
        assertFalse(c.menutup())
        assertEquals(Langkah.UMUR, c.k.tempat.langkah)
        c.tekan(Aksi.LewatiSemua)
        assertTrue("Beranda", c.menutup())
        c.tekan(Aksi.BukaKartuku)
        assertFalse("Kartu kamu, juga di langkah Nama", c.menutup())
        c.samakan(GOPAY, 1_000).tekan(Aksi.BukaKartu(GOPAY), Aksi.KeSamakan)
        assertFalse(c.menutup())
        assertEquals(Layar.AKUN, c.k.layar)
        assertFalse(c.menutup())
        assertEquals(Layar.BERANDA, c.k.layar)
    }

    @Test fun `aksi yang tidak cocok dengan layarnya diabaikan`() {
        val c = Coba().samakan(SHOPEE, 10_000)
        val dulu = c.k
        c.tekan(Aksi.Selesai, Aksi.Batalkan, Aksi.BalikStatus, Aksi.Hapus, Aksi.Hapus, Aksi.Samakan, Aksi.JawabTanya(null), Aksi.Tuts("5"), Aksi.LanjutKenalan, Aksi.BukaTransaksi(99), Aksi.BayarLewat(GOPAY, setOf(GOPAY)), Aksi.AppGagalDibuka(1))
        assertEquals(dulu, c.k)
        assertEquals(emptyList<Efek>(), c.efek)
    }
}
