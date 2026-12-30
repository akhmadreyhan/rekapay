package id.pribadi.catatuang.inti

import id.pribadi.catatuang.inti.Akun.BRIMO
import id.pribadi.catatuang.inti.Akun.BSI
import id.pribadi.catatuang.inti.Akun.DANA
import id.pribadi.catatuang.inti.Akun.GOPAY
import id.pribadi.catatuang.inti.Akun.LIVIN
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** F6, aturan 8 dan 11, K11 sampai K15 (PRD 1.6). Semuanya lewat tombol yang benar-benar ada di layarnya. */
class CatatTest {
    /** Saldonya diisi kemarin, jadi hari ini belum ada yang disamakan. */
    private fun kemarin(vararg isi: Pair<Akun, Long>) = Coba().pada(8, tanggal = 26).apply { isi.forEach { (a, n) -> samakan(a, n) } }.pada(12)

    private fun Coba.pilihanTanya(akun: Akun) = tampilCatat().tanya.single { " ${akun.nama} " in it.kalimat }.pilihan.map { it.nama }
    private val Coba.akhir get() = k.catatan.tx.last()

    // ---- kasus PRD

    @Test fun `K11 tiket Go Transit dicatat sendiri`() {
        val c = kemarin(GOPAY to 150_000).catat(GOPAY, 5_000, Aksi.CatatToko("Go Transit"), Aksi.CatatKelompok(Kelompok.TRANSPORT)).simpan()
        c.cek(GOPAY, 145_000, 0, 5_000)
        assertEquals(5_000L, c.kelompok(Kelompok.TRANSPORT))
        assertEquals("F6.4: langsung Selesai, app pembayaran tidak dibuka", Status.SELESAI to emptyList<Efek>(), c.akhir.status to c.efek.filterIsInstance<Efek.BukaApp>())
        assertEquals(Layar.BERANDA to "GoPay sekarang 145.000", c.k.layar to c.tampilBeranda().pesan)
    }

    @Test fun `K12 tarik tunai dengan biaya admin`() {
        val c = kemarin(BRIMO to 1_000_000).catat(BRIMO, 300_000, Aksi.CatatAdmin("7500"), Aksi.CatatKelompok(Kelompok.TUNAI)).simpan()
        c.cek(BRIMO, 692_500, 0, 307_500)
        assertEquals(300_000L to 7_500L, c.kelompok(Kelompok.TUNAI) to c.kelompok(Kelompok.ADMIN))
    }

    private fun k13() = kemarin(GOPAY to 150_000).pada(12, 3).samakan(GOPAY, 145_000).pada(12, 4).catat(GOPAY, 5_000)

    @Test fun `K13 dan K14 barusan yang tidak disentuh ditanya`() {
        for ((jawaban, hasil) in listOf("Sebelum" to listOf(145_000L, 0L), "Sesudah" to listOf(140_000L, 5_000L))) {
            val c = k13()
            val t = c.tampilCatat()
            assertEquals("barusan", t.baris.single { it.baris == BarisCatat.WAKTU }.nilai)
            assertEquals("Sebelum atau sesudah GoPay disamakan jam 12.03?", t.tanya.single().kalimat)
            assertEquals(Tombol("Sebelum atau sesudah?", mati = true), t.utama)
            c.tekan(Aksi.SimpanCatatan)
            assertEquals("Belum dijawab, belum tersimpan", 0, c.k.catatan.tx.size)
            c.jawab(GOPAY, jawaban)
            assertTrue(c.tampilCatat().tanya.single().pilihan.single { it.nama == jawaban }.terpilih)
            c.simpan().cek(GOPAY, hasil[0], hasil[1], 5_000)
            assertEquals("Jamnya tetap jam dicatat", jam(12, 4), c.akhir.t)
        }
    }

    @Test fun `K15 dan sela lainnya kalau disamakan dua kali`() {
        for ((jawaban, saldo, tidakTercatat) in listOf(Triple("Sebelum", 80_000L, 0L), Triple("Di antaranya", 80_000L, 20_000L), Triple("Sesudah", 60_000L, 20_000L))) {
            val c = kemarin(GOPAY to 100_000).pada(10).samakan(GOPAY, 80_000).pada(11, 50).samakan(GOPAY, 80_000).pada(12).catat(GOPAY, 20_000)
            assertEquals("Sebelum atau sesudah GoPay disamakan jam 10.00 dan 11.50?", c.tampilCatat().tanya.single().kalimat)
            assertEquals(listOf("Sebelum", "Di antaranya", "Sesudah"), c.pilihanTanya(GOPAY))
            c.jawab(GOPAY, jawaban).simpan().cek(GOPAY, saldo, tidakTercatat, 20_000)
        }
    }

    // ---- kapan bertanya

    @Test fun `barusan yang ditekan sendiri tidak ditanya`() {
        val c = k13().tekan(Aksi.CatatWaktu(PilihanWaktu.BARUSAN))
        assertEquals(emptyList<TampilTanya>(), c.tampilCatat().tanya)
        c.simpan().cek(GOPAY, 140_000, 5_000, 5_000)
        assertNull(c.akhir.kapan)
    }

    @Test fun `akun yang tidak disamakan hari itu tidak ditanya`() {
        val c = kemarin(GOPAY to 150_000, DANA to 80_000).pada(12, 3).samakan(GOPAY, 145_000).pada(12, 4).catat(DANA, 5_000)
        assertEquals(emptyList<TampilTanya>(), c.tampilCatat().tanya)
        c.simpan().cek(DANA, 75_000, 5_000, 5_000)
    }

    @Test fun `lupa jam bertanya soal hari ini, kemarin bertanya soal kemarin`() {
        fun coba(w: PilihanWaktu) = kemarin(GOPAY to 100_000).pada(10).samakan(GOPAY, 100_000).pada(12).catat(GOPAY, 10_000, Aksi.CatatWaktu(w))
        val lupa = coba(PilihanWaktu.LUPA)
        assertEquals("hari ini, lupa jamnya", lupa.tampilCatat().baris.single { it.baris == BarisCatat.WAKTU }.nilai)
        assertEquals("Sebelum atau sesudah GoPay disamakan jam 10.00?", lupa.tampilCatat().tanya.single().kalimat)
        lupa.jawab(GOPAY, "Sebelum").simpan().cek(GOPAY, 100_000, 0, 10_000)

        val kemarin = coba(PilihanWaktu.KEMARIN)
        assertEquals("Sebelum atau sesudah GoPay disamakan kemarin jam 08.00?", kemarin.tampilCatat().tanya.single().kalimat)
        kemarin.jawab(GOPAY, "Sesudah").simpan().cek(GOPAY, 100_000, 0, 10_000)
        assertEquals(Kapan.KEMARIN to 26, kemarin.akhir.kapan to tanggal(kemarin.akhir.t, ZONA).dayOfMonth)
        assertEquals("Riwayatnya tidak mengarang jam", "lupa jam", kemarin.tekan(Aksi.BukaKartu(GOPAY)).tampilAkun().riwayat[1].isi.single { it.judul == "Toko belum diisi" }.jam)
    }

    @Test fun `sebelum disamakan kemarin tidak meloncat ke sebelum penyamaan hari sebelumnya`() {
        val c = Coba().pada(8, tanggal = 24).samakan(GOPAY, 100_000).pada(8, tanggal = 25).samakan(DANA, 50_000).pada(9, tanggal = 26).samakan(GOPAY, 70_000).pada(12)
        assertEquals(30_000L, c.tidakTercatat)
        c.catat(GOPAY, 30_000, Aksi.CatatJenis(Jenis.PINDAH), Aksi.CatatKe(DANA), Aksi.CatatWaktu(PilihanWaktu.KEMARIN))
        assertEquals("DANA tidak disamakan kemarin", listOf("Sebelum atau sesudah GoPay disamakan kemarin jam 09.00?"), c.tampilCatat().tanya.map { it.kalimat })
        c.jawab(GOPAY, "Sebelum").simpan().cek(GOPAY, 70_000, 0, 0)
        assertEquals("Masuk ke DANA sesudah saldonya diisi tanggal 25", 80_000L, c.saldo(DANA))
    }

    @Test fun `tanggal lain tidak ditanya, dan yang belum lewat diabaikan`() {
        val c = kemarin(GOPAY to 100_000).pada(10).samakan(GOPAY, 90_000).pada(12).catat(GOPAY, 10_000, Aksi.CatatTanggal(jam(13)))
        assertEquals("barusan", c.tampilCatat().baris.single { it.baris == BarisCatat.WAKTU }.nilai)
        c.tekan(Aksi.CatatTanggal(jam(9, 15)))
        assertEquals("Hari ini, 09.15", c.tampilCatat().baris.single { it.baris == BarisCatat.WAKTU }.nilai)
        c.simpan().cek(GOPAY, 90_000, 0, 10_000)
        assertEquals(jam(9, 15) to null, c.akhir.t to c.akhir.kapan)
    }

    @Test fun `jawabannya batal kalau akun atau waktunya diganti`() {
        val c = kemarin(GOPAY to 150_000, DANA to 80_000).pada(10).samakan(GOPAY, 145_000).samakan(DANA, 80_000).pada(12).catat(GOPAY, 5_000).jawab(GOPAY, "Sebelum")
        assertFalse(c.tampilCatat().utama.mati)
        assertTrue(c.tekan(Aksi.CatatAkun(DANA)).tampilCatat().utama.mati)
        c.jawab(DANA, "Sebelum").tekan(Aksi.CatatWaktu(PilihanWaktu.LUPA))
        assertTrue(c.tampilCatat().utama.mati)
        c.jawab(DANA, "Sesudah").tekan(Aksi.CatatNominal("6000"), Aksi.CatatToko("Kopi"), Aksi.CatatKelompok(Kelompok.MAKAN))
        assertFalse("Mengubah yang lain tidak membatalkan jawaban", c.tampilCatat().utama.mati)
    }

    @Test fun `disimpan lewat tengah malam, harinya dan jawabannya tetap`() {
        val c = kemarin(GOPAY to 150_000).pada(23, 50).samakan(GOPAY, 145_000).pada(23, 59).catat(GOPAY, 5_000).pada(0, 1, tanggal = 28)
        assertTrue("Yang belum dijawab tetap ditanya", c.tampilCatat().utama.mati)
        c.jawab(GOPAY, "Sebelum").simpan().cek(GOPAY, 145_000, 0, 5_000)
        assertEquals(27, tanggal(c.akhir.t, ZONA).dayOfMonth)
    }

    @Test fun `jam HP mundur, akun baru tetap ditanya`() {
        val c = kemarin(GOPAY to 100_000, DANA to 100_000).pada(12, 5).samakan(DANA, 90_000).pada(12).catat(GOPAY, 10_000).simpan().pada(12, 10)
        c.tekan(Aksi.BukaKartu(GOPAY), Aksi.BukaTransaksi(c.idAkhir), Aksi.BukaPilihanAkun, Aksi.PilihAkun(DANA))
        assertEquals("Sebelum atau sesudah DANA disamakan jam 12.05?", c.tampilCatat().tanya.single().kalimat)
        c.jawab(DANA, "Sebelum").simpan()
        assertEquals(90_000L to 0L, c.saldo(DANA) to c.tidakTercatat)
    }

    @Test fun `menekan waktu yang sudah terpilih tidak memindahkan transaksi lama`() {
        for (w in listOf(PilihanWaktu.LUPA, PilihanWaktu.KEMARIN)) {
            val c = Coba().pada(8, tanggal = 18).samakan(GOPAY, 100_000).pada(9, tanggal = 20).catat(GOPAY, 10_000, Aksi.CatatWaktu(w)).simpan().pada(8, tanggal = 25).samakan(GOPAY, 90_000).pada(12)
            val t = c.akhir.t
            c.tekan(Aksi.BukaKartu(GOPAY), Aksi.BukaTransaksi(c.k.catatan.tx.single().id), Aksi.Betulkan, Aksi.BukaBaris(BarisCatat.WAKTU), Aksi.CatatWaktu(w)).simpan()
            c.cek(GOPAY, 90_000, 0, 10_000)
            assertEquals("$w", t, c.akhir.t)
        }
    }

    @Test fun `tanggal yang dipilih sama dengan yang tampil tidak mengubah apa-apa`() {
        val c = k13().jawab(GOPAY, "Sesudah").simpan().tekan(Aksi.BukaKartu(GOPAY), Aksi.BukaTransaksi(3), Aksi.Betulkan)
        val dulu = c.k.catatan
        c.tekan(Aksi.CatatTanggal(jam(12, 4))).simpan()
        assertEquals(dulu, c.k.catatan)
        // Disamakan dan dibayar di menit yang sama: detiknya tidak boleh hilang.
        val d = kemarin(GOPAY to 150_000)
        d.kini = jam(12, 3) + 20_000
        d.samakan(GOPAY, 150_000)
        d.kini = jam(12, 3) + 50_000
        d.bayar(GOPAY, 5_000).tekan(Aksi.Selesai, Aksi.Betulkan, Aksi.CatatTanggal(jam(12, 3))).simpan().cek(GOPAY, 145_000, 0, 5_000)
    }

    @Test fun `yang punya sisa saldo tidak ditanya soal penyamaan sesudahnya`() {
        val c = kemarin(GOPAY to 150_000).bayar(GOPAY, 10_000).tekan(Aksi.KetikSisa("140000"), Aksi.Selesai).pulang().pada(14).samakan(GOPAY, 130_000).pada(15)
        c.tekan(Aksi.BukaKartu(GOPAY), Aksi.BukaTransaksi(2), Aksi.Betulkan, Aksi.CatatWaktu(PilihanWaktu.LUPA))
        assertEquals(emptyList<TampilTanya>(), c.tampilCatat().tanya)
        c.simpan().cek(GOPAY, 130_000, 10_000, 10_000)
    }

    // ---- Pindah dan Masuk

    @Test fun `pindah 50 ribu dari GoPay ke DANA`() {
        val c = kemarin(GOPAY to 150_000, DANA to 80_000).catat(GOPAY, 50_000, Aksi.CatatJenis(Jenis.PINDAH))
        assertEquals("Akun tujuan terbuka sendiri dan tidak menawarkan akun asalnya", listOf("BSI", "Livin'", "BRImo", "DANA", "ShopeePay"), c.tampilCatat().baris.single { it.baris == BarisCatat.KE }.pilihan!!.map { it.nama })
        assertEquals(Tombol("Pilih akunnya dulu", mati = true), c.tampilCatat().utama)
        c.tekan(Aksi.CatatKe(DANA)).simpan().cek(GOPAY, 100_000, 0, 0)
        assertEquals(130_000L, c.saldo(DANA))
        assertEquals(listOf("Ke DANA", "Dari GoPay"), listOf(GOPAY, DANA).map { a -> c.tekan(Aksi.BukaKartu(a)).tampilAkun().riwayat[0].isi[0].judul.also { c.pulang() } })
    }

    @Test fun `pindah bertanya untuk kedua akun, dan jawaban yang bertentangan ditolak`() {
        fun coba() = kemarin(GOPAY to 100_000, DANA to 50_000).pada(9).samakan(GOPAY, 80_000).pada(11).samakan(DANA, 70_000).pada(12)
            .catat(GOPAY, 20_000, Aksi.CatatJenis(Jenis.PINDAH), Aksi.CatatKe(DANA))
        assertEquals(listOf("Sebelum atau sesudah GoPay disamakan jam 09.00?", "Sebelum atau sesudah DANA disamakan jam 11.00?"), coba().tampilCatat().tanya.map { it.kalimat })
        coba().jawab(GOPAY, "Sebelum").jawab(DANA, "Sebelum").simpan().run { cek(GOPAY, 80_000, 0, 0); assertEquals(70_000L, saldo(DANA)) }
        coba().jawab(GOPAY, "Sesudah").jawab(DANA, "Sebelum").simpan().run { cek(GOPAY, 60_000, 20_000, 0); assertEquals(70_000L, saldo(DANA)) }
        coba().jawab(GOPAY, "Sesudah").jawab(DANA, "Sesudah").simpan().run { cek(GOPAY, 60_000, 20_000, 0); assertEquals(90_000L, saldo(DANA)) }
        val c = coba().jawab(GOPAY, "Sebelum").jawab(DANA, "Sesudah")
        assertEquals(Tombol("Jawabannya nggak cocok", mati = true), c.tampilCatat().utama)
        c.tekan(Aksi.SimpanCatatan)
        assertEquals(0, c.k.catatan.tx.size)
    }

    @Test fun `uang masuk menambah saldo, tanpa kelompok dan tanpa biaya admin`() {
        val c = kemarin(DANA to 80_000).catat(DANA, 250_000, Aksi.CatatAdmin("2500"), Aksi.CatatKelompok(Kelompok.MAKAN), Aksi.CatatToko("Budi"), Aksi.CatatJenis(Jenis.MASUK))
        val t = c.tampilCatat()
        assertEquals(listOf("Dari siapa", null, listOf("Masuk ke", "Waktu")), listOf(t.labelNama, t.admin, t.baris.map { it.label }))
        c.simpan().cek(DANA, 330_000, 0, 0)
        assertEquals(listOf(0L, null, null), c.akhir.let { listOf(it.admin, it.kel, it.kelTebak) })
        assertNull("Nama pengirim tidak diingat sebagai toko", c.k.catatan.tebak("Budi"))
    }

    @Test fun `ganti jenis membawa akun yang sama`() {
        val c = kemarin(GOPAY to 1).catat(GOPAY, 10, Aksi.CatatJenis(Jenis.PINDAH), Aksi.CatatKe(DANA))
        fun akun() = c.k.tempat.catat!!.let { it.akun to it.ke }
        assertEquals("Memilih akun tujuan sebagai asal menukar keduanya", DANA to GOPAY, c.tekan(Aksi.CatatAkun(DANA)).let { akun() })
        assertEquals("Yang menerima tetap GoPay", GOPAY, c.tekan(Aksi.CatatJenis(Jenis.MASUK)).k.tempat.catat!!.akun)
        assertEquals(null to GOPAY, c.tekan(Aksi.CatatJenis(Jenis.PINDAH)).let { akun() })
        c.tekan(Aksi.CatatAkun(LIVIN), Aksi.CatatJenis(Jenis.BELANJA), Aksi.CatatAkun(GOPAY), Aksi.CatatJenis(Jenis.PINDAH))
        assertEquals("Asal dan tujuan tidak pernah sama", GOPAY to null, akun())
    }

    // ---- kelompok

    @Test fun `toko yang sudah dikenal kelompoknya terpilih sendiri`() {
        val c = kemarin(GOPAY to 150_000).catat(GOPAY, 5_000, Aksi.CatatToko("Go Transit"), Aksi.CatatKelompok(Kelompok.TRANSPORT)).simpan().catat(GOPAY, 6_000, Aksi.CatatToko("go transit "))
        fun baris() = c.tampilCatat().baris.single { it.baris == BarisCatat.KELOMPOK }
        assertEquals("Transport", baris().nilai)
        c.simpan()
        assertEquals(11_000L, c.kelompok(Kelompok.TRANSPORT))
        c.catat(GOPAY, 7_000, Aksi.CatatToko("Go Transit"), Aksi.CatatKelompok(Kelompok.MAKAN), Aksi.CatatKelompok(Kelompok.MAKAN))
        assertEquals("Yang dilepas tidak terisi tebakan lagi", "boleh dilewati" to true, baris().let { it.nilai to it.kosong })
        c.simpan()
        assertEquals(7_000L, c.kelompok(Kelompok.BELUM))
    }

    @Test fun `Tarik tunai ada di semua pilihan kelompok, di belakang`() {
        val c = kemarin(GOPAY to 150_000).tekan(Aksi.KeCatat, Aksi.BukaBaris(BarisCatat.KELOMPOK))
        val harus = listOf("Makan", "Transport", "Belanja", "Lainnya", "Tagihan", "Hiburan", "Kesehatan", "Transfer ke orang", "Tarik tunai")
        assertEquals(harus, c.tampilCatat().baris.single { it.baris == BarisCatat.KELOMPOK }.pilihan!!.map { it.nama })
        c.pulang().bayar(GOPAY, 1_000).tekan(Aksi.BukaSemuaKelompok)
        assertEquals(harus, c.tampilTransaksi().run { kelompokUtama + kelompokLain!! }.map { it.nama })
        c.tekan(Aksi.PilihKelompok(Kelompok.TUNAI), Aksi.Selesai)
        assertEquals(1_000L, c.kelompok(Kelompok.TUNAI))
    }

    @Test fun `transfer ke nama yang sudah dikenal memakai kelompoknya, dan ORANG yang terisi sendiri tidak diingat`() {
        val c = kemarin(GOPAY to 150_000).catat(GOPAY, 1_000, Aksi.CatatToko("Warung Bu Sri"), Aksi.CatatKelompok(Kelompok.MAKAN)).simpan()
        c.catat(GOPAY, 2_000, Aksi.CatatToko("Warung Bu Sri"), Aksi.CatatJenis(Jenis.TRANSFER))
        assertEquals("Makan", c.tampilCatat().baris.last().nilai)
        c.simpan().catat(GOPAY, 3_000, Aksi.CatatJenis(Jenis.TRANSFER), Aksi.CatatToko("Budi")).simpan()
        assertEquals(listOf(3_000L, 3_000L, Kelompok.MAKAN, null), listOf(c.kelompok(Kelompok.MAKAN), c.kelompok(Kelompok.ORANG), c.k.catatan.tebak("Warung Bu Sri"), c.k.catatan.tebak("Budi")))
        c.tekan(Aksi.BukaKartu(GOPAY), Aksi.BukaTransaksi(c.idAkhir), Aksi.CatatJenis(Jenis.BELANJA))
        assertEquals("Tebakan untuk transfer tidak terbawa ke Belanja", "boleh dilewati", c.tampilCatat().baris.last().nilai)
    }

    @Test fun `transfer langsung masuk Transfer ke orang`() {
        val c = kemarin(BRIMO to 100_000).catat(BRIMO, 50_000, Aksi.CatatJenis(Jenis.TRANSFER), Aksi.CatatToko("Budi"), Aksi.CatatAdmin("2.500"))
        assertEquals("Transfer ke orang", c.tampilCatat().baris.last().nilai)
        assertEquals("boleh dilewati", c.tekan(Aksi.CatatJenis(Jenis.BELANJA)).tampilCatat().baris.last().nilai)
        c.tekan(Aksi.CatatJenis(Jenis.TRANSFER)).simpan().cek(BRIMO, 47_500, 0, 52_500)
        assertEquals(50_000L, c.kelompok(Kelompok.ORANG))
    }

    // ---- Simpan

    @Test fun `Simpan mati selama nominal atau akunnya belum ada`() {
        val c = kemarin(GOPAY to 150_000).tekan(Aksi.KeCatat)
        fun utama() = c.tampilCatat().utama
        assertEquals(Tombol("Isi nominalnya dulu", mati = true), utama())
        assertEquals(Tombol("Isi nominalnya dulu", mati = true), c.tekan(Aksi.CatatAkun(GOPAY), Aksi.CatatNominal("0")).let { utama() })
        c.tekan(Aksi.SimpanCatatan)
        assertEquals(Tombol("Pilih akunnya dulu", mati = true), c.pulang().tekan(Aksi.KeCatat, Aksi.CatatNominal("5000")).let { utama() })
        c.tekan(Aksi.SimpanCatatan)
        assertEquals(0, c.k.catatan.tx.size)
        assertEquals("Lewat", c.tampilCatat().baris.first { it.pilihan != null }.label)
        c.tekan(Aksi.CatatAkun(GOPAY)).simpan().cek(GOPAY, 145_000, 0, 5_000)
    }

    @Test fun `akun yang belum diisi tetap bisa dicatat`() {
        val c = kemarin().catat(BSI, 5_000).simpan()
        assertEquals("Udah kecatat", c.tampilBeranda().pesan)
        c.pada(13).samakan(BSI, 500_000).cek(BSI, 500_000, 0, 5_000)
    }

    @Test fun `ditutup tanpa menyimpan tidak meninggalkan apa-apa`() {
        val c = kemarin(GOPAY to 150_000).catat(GOPAY, 5_000).tekan(Aksi.Kembali)
        assertEquals(listOf(Layar.BERANDA, null, 0), listOf(c.k.layar, c.k.tempat.catat, c.k.catatan.tx.size))
        assertEquals("", c.tekan(Aksi.KeCatat).tampilCatat().nominal)
    }

    @Test fun `isiannya pulih kalau Android mematikan app, dan dibuang sesudah sejam ditinggal`() {
        val c = k13().jawab(GOPAY, "Sebelum").tekan(Aksi.CatatToko("Go Tr"), Aksi.KeBelakang)
        val isi = c.k.tempat.catat
        c.k = Perilaku.mulai(HasilBaca.Ada(c.berkas!!), lanjutkan = true)
        assertEquals(isi, c.tekan(Aksi.KeDepan).k.tempat.catat)
        c.tekan(Aksi.KeBelakang).pada(13, 30).tekan(Aksi.KeDepan)
        assertEquals(Layar.BERANDA to null, c.k.layar to c.k.tempat.catat)
        assertEquals("Dibuka dari ikon selalu mulai dari Beranda", Layar.BERANDA to null, Perilaku.mulai(HasilBaca.Ada(k13().tekan(Aksi.KeBelakang).berkas!!), false).let { it.layar to it.tempat.catat })
    }

    // ---- membetulkan catatan lama

    @Test fun `jam di transaksi yang sudah beres membuka Betulkan`() {
        val c = kemarin(GOPAY to 150_000, DANA to 80_000).bayar(GOPAY, 10_000)
        assertEquals("Selagi Menunggu tidak bisa", Layar.TRANSAKSI, c.tekan(Aksi.Betulkan).k.layar)
        c.tekan(Aksi.KetikToko("Kopi"), Aksi.Selesai, Aksi.Betulkan)
        assertEquals(listOf("Betulkan", "10.000", "Kopi", "Hapus", "Hari ini, 12.00"), c.tampilCatat().run { listOf(judul, nominal, toko, hapus, baris.single { it.baris == BarisCatat.WAKTU }.nilai) })
        c.tekan(Aksi.CatatAkun(DANA), Aksi.CatatNominal("12000"), Aksi.CatatTanggal(jam(9, tanggal = 27))).simpan()
        assertEquals("Pulang ke halaman transaksinya", Layar.TRANSAKSI, c.k.layar)
        assertEquals(listOf(150_000L, 68_000L, 12_000L), listOf(c.saldo(GOPAY), c.saldo(DANA), c.totalKeluar))
        assertEquals("Hari ini, 09.00", c.tampilTransaksi().waktu)
    }

    @Test fun `jenis yang diganti dari Belanja melewati halaman transaksi`() {
        val c = kemarin(GOPAY to 150_000).bayar(GOPAY, 10_000).tekan(Aksi.Selesai, Aksi.Betulkan, Aksi.CatatJenis(Jenis.MASUK)).simpan()
        assertEquals(listOf(Layar.BERANDA, "GoPay sekarang 160.000"), listOf(c.k.layar, c.tampilBeranda().pesan))
        c.tekan(Aksi.BukaKartu(GOPAY), Aksi.BukaTransaksi(c.akhir.id))
        assertEquals("Selain Belanja langsung ke Betulkan", Layar.CATAT to "Dari siapa", c.k.layar to c.tampilCatat().labelNama)
    }

    @Test fun `yang dicatat sendiri bisa dihapus dari Rincian akun`() {
        val c = kemarin(GOPAY to 150_000, DANA to 80_000).catat(GOPAY, 50_000, Aksi.CatatJenis(Jenis.PINDAH), Aksi.CatatKe(DANA)).simpan().tekan(Aksi.BukaKartu(DANA), Aksi.BukaTransaksi(3))
        c.tekan(Aksi.Hapus)
        assertEquals("Yakin hapus?", c.tampilCatat().hapus)
        assertEquals("Mengubah isian membatalkannya", "Hapus", c.tekan(Aksi.CatatNominal("1")).tampilCatat().hapus)
        c.tekan(Aksi.Hapus, Aksi.Hapus)
        assertEquals(listOf(Layar.AKUN, "Transaksinya udah dihapus", 150_000L, 80_000L), listOf(c.k.layar, c.tampilAkun().pesan, c.saldo(GOPAY), c.saldo(DANA)))

        val d = k13().jawab(GOPAY, "Sebelum").simpan().tekan(Aksi.BukaKartu(GOPAY), Aksi.BukaTransaksi(3), Aksi.Hapus, Aksi.Hapus)
        assertEquals("Aturan 4: yang sebelum disamakan cuma mengubah selisih", Layar.AKUN, d.k.layar)
        d.cek(GOPAY, 145_000, 5_000, 0)
    }

    @Test fun `dihapus dari Betulkan juga melewati halaman transaksinya`() {
        val c = kemarin(GOPAY to 150_000).bayar(GOPAY, 10_000).tekan(Aksi.Selesai, Aksi.Betulkan, Aksi.Hapus, Aksi.Hapus)
        assertEquals(listOf(Layar.BERANDA, 0, "Transaksinya udah dihapus"), listOf(c.k.layar, c.k.catatan.tx.size, c.tampilBeranda().pesan))
    }

    @Test fun `yang sudah dijawab tidak ditanya lagi, akun baru tetap ditanya`() {
        for (w in listOf(null, PilihanWaktu.LUPA)) {
            val c = kemarin(GOPAY to 150_000, DANA to 80_000).pada(10).samakan(GOPAY, 145_000).samakan(DANA, 75_000).pada(12).catat(GOPAY, 5_000, *listOfNotNull(w).map { Aksi.CatatWaktu(it) }.toTypedArray())
            c.jawab(GOPAY, "Sebelum").simpan().pada(15).tekan(Aksi.BukaKartu(GOPAY), Aksi.BukaTransaksi(c.idAkhir), Aksi.Betulkan)
            assertEquals("$w", true, c.tampilCatat().tanya.single().pilihan.single { it.nama == "Sebelum" }.terpilih)
            c.tekan(Aksi.CatatNominal("4000")).simpan()
            c.cek(GOPAY, 145_000, 6_000, 4_000) // GoPay 1.000 dan DANA 5.000 tidak tercatat
            // Langkah 4 di serah-terima: akunnya diganti belakangan dari halaman transaksi.
            c.tekan(Aksi.BukaPilihanAkun, Aksi.PilihAkun(DANA))
            assertEquals("$w", Layar.CATAT to "Sebelum atau sesudah DANA disamakan jam 10.00?", c.k.layar to c.tampilCatat().tanya.single().kalimat)
            assertTrue(c.tampilCatat().utama.mati)
            c.jawab(DANA, "Sebelum").simpan()
            assertEquals(listOf(145_000L, 75_000L, 6_000L), listOf(c.saldo(GOPAY), c.saldo(DANA), c.tidakTercatat))
        }
    }

    @Test fun `membetulkan yang lain tidak menghapus jawaban F2_15`() {
        val c = kemarin(GOPAY to 150_000).bayar(GOPAY, 10_000).pulang().pada(12, 30)
        // Disamakan selagi masih Menunggu cuma bisa kalau akunnya baru dibetulkan, seperti K9.
        val d = Coba().pada(8, tanggal = 26).samakan(GOPAY, 150_000).samakan(DANA, 50_000).pada(12).bayar(DANA, 10_000).pulang().pada(12, 30).samakan(GOPAY, 140_000).pada(13).buka(3).tekan(Aksi.PilihAkun(GOPAY), Aksi.Selesai)
        d.jawab("Sesudah").tekan(Aksi.Betulkan)
        assertEquals("Jamnya pasti, jadi tidak ditanya", emptyList<TampilTanya>(), d.tampilCatat().tanya)
        d.tekan(Aksi.CatatAdmin("500")).simpan().cek(GOPAY, 129_500, 10_000, 10_500)
        assertEquals(1, c.k.catatan.menunggu().size)
    }

    @Test fun `barusan yang disamakan lagi sesudahnya sudah pasti sebelumnya`() {
        val c = kemarin(GOPAY to 150_000, DANA to 80_000).catat(GOPAY, 5_000).simpan().pada(15).samakan(DANA, 70_000).tekan(Aksi.BukaKartu(GOPAY), Aksi.BukaTransaksi(3), Aksi.BukaPilihanAkun, Aksi.PilihAkun(DANA))
        assertEquals("Dicatat jam 12.00, jadi tidak mungkin sesudah jam 15.00", Layar.TRANSAKSI, c.k.layar)
        assertEquals(listOf(150_000L, 70_000L, 5_000L), listOf(c.saldo(GOPAY), c.saldo(DANA), c.tidakTercatat))
    }

    @Test fun `yang Dibatalkan bisa dijadikan Selesai dari Betulkan`() {
        val c = kemarin(GOPAY to 150_000).bayar(GOPAY, 10_000).tekan(Aksi.Batalkan, Aksi.Betulkan)
        assertEquals("Dibatalkan, ganti", c.tampilCatat().baris.first().nilai)
        c.simpan().cek(GOPAY, 150_000, 0, 0)
        c.tekan(Aksi.Betulkan, Aksi.CatatStatus).simpan().cek(GOPAY, 140_000, 0, 10_000)
        assertEquals("Yang Selesai tidak punya baris Status", "Lewat", c.tekan(Aksi.Betulkan, Aksi.CatatStatus).tampilCatat().baris.first().label)
    }

    @Test fun `membetulkan transaksi lama tidak menimpa ingatan kelompok yang lebih baru`() {
        val c = kemarin(GOPAY to 150_000).catat(GOPAY, 1_000, Aksi.CatatToko("Kopi"), Aksi.CatatKelompok(Kelompok.MAKAN)).simpan()
        val lama = c.akhir.id
        c.catat(GOPAY, 2_000, Aksi.CatatToko("Kopi"), Aksi.CatatKelompok(Kelompok.HIBURAN)).simpan()
        c.tekan(Aksi.BukaKartu(GOPAY), Aksi.BukaTransaksi(lama), Aksi.Betulkan, Aksi.CatatNominal("1500")).simpan()
        assertEquals(Kelompok.HIBURAN, c.k.catatan.tebak("kopi"))
        c.tekan(Aksi.Betulkan, Aksi.CatatKelompok(Kelompok.TAGIHAN)).simpan()
        assertEquals(Kelompok.TAGIHAN, c.k.catatan.tebak("kopi"))
    }

    // ---- tombol mata

    @Test fun `di catatan baru yang diketik tetap jelas, di Betulkan nominal lamanya disembunyikan`() {
        val c = kemarin(GOPAY to 150_000).tekan(Aksi.Mata).catat(GOPAY, 5_000, Aksi.CatatAdmin("500"))
        assertEquals(listOf("5.000", false, false, null), c.tampilCatat().run { listOf(nominal, nominalSamar, adminSamar, mata) })
        c.simpan()
        assertEquals("GoPay sekarang $SAMAR", c.tampilBeranda().pesan)
        c.tekan(Aksi.BukaKartu(GOPAY), Aksi.BukaTransaksi(c.idAkhir), Aksi.Betulkan)
        assertEquals(listOf(true, true, true), c.tampilCatat().run { listOf(nominalSamar, adminSamar, mata!!.terpilih) })
        assertTrue("Yang sudah diganti pun buram lagi sesudah ditinggal; selagi diketik layarnya yang membukanya", c.tekan(Aksi.CatatNominal("6000")).tampilCatat().nominalSamar)
        assertEquals(listOf(false, false), c.tekan(Aksi.CatatNominal(""), Aksi.CatatAdmin("")).tampilCatat().run { listOf(nominalSamar, adminSamar) })
        assertFalse(c.tekan(Aksi.CatatNominal("5000"), Aksi.Mata).tampilCatat().nominalSamar)
    }
}
