package id.pribadi.catatuang.inti

import id.pribadi.catatuang.inti.Akun.BSI
import id.pribadi.catatuang.inti.Akun.DANA
import id.pribadi.catatuang.inti.Akun.GOPAY
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Tombol mata: semua nominal disembunyikan, kecuali yang sedang diketik (keputusan Reyhan 30 Des 2026). */
class SamarTest {
    @get:Rule val sementara = TemporaryFolder()

    /** Catatan yang bentuknya sama, dengan semua nominal dikalikan [kali]: transaksi, saldo, selisih, dan yang Menunggu. */
    private fun coba(kali: Long) = Coba().samakan(GOPAY, 150_000 * kali).samakan(DANA, 80_000 * kali)
        .pada(9).bayar(GOPAY, 23_000 * kali).tekan(Aksi.KetikToko("Warung Bu Sri"), Aksi.Selesai).pulang()
        .pada(10).bayar(GOPAY, 5_000 * kali).tekan(Aksi.Batalkan).pulang()
        .pada(11).samakan(GOPAY, 90_000 * kali).pada(12).samakan(GOPAY, 95_000 * kali)
        .pada(13).bayar(DANA, 100_000 * kali).tekan(Aksi.Selesai).pulang() // DANA jadi minus
        .pada(14).bayar(GOPAY, 10_000 * kali).pulang().bayar(BSI, 7_000 * kali).pulang()

    private val nominal = Regex("""\d{1,3}(\.\d{3})+|\d{4,}""")

    /** Semua tulisan di dalam satu isi layar, sampai ke daftar dan pilihannya. */
    private fun tulisan(x: Any?): List<String> = when (x) {
        null, is Enum<*>, is Aksi -> emptyList()
        is String -> if (x.startsWith("hari-")) emptyList() else listOf(x) // kunci daftarnya: tanggal, tidak tampil
        is List<*> -> x.flatMap(::tulisan)
        is Rahasia -> x.javaClass.declaredFields.filter { !java.lang.reflect.Modifier.isStatic(it.modifiers) }.flatMap { it.isAccessible = true; tulisan(it.get(x)) }
        else -> emptyList()
    }

    private fun periksa(di: String, isi: Any) {
        val semua = tulisan(isi)
        assertTrue("$di: tidak ada tulisannya", semua.size > 3)
        semua.forEach { assertFalse("$di masih memuat nominal: $it", nominal.containsMatchIn(it)) }
    }

    /** Tiap layar yang memuat nominal, dalam keadaan yang paling lengkap. */
    private fun Coba.layar(kali: Long): List<Pair<String, Any>> = buildList {
        fun beranda() = tampilBeranda().let { t -> t.copy(kartu = t.kartu.map { it.copy(uang = null) }) } // uang-nya cuma dipakai untuk tahu sudah diisi atau belum
        val belum = k.catatan.menunggu().single { it.akun == GOPAY }.id
        val selesai = k.catatan.tx.first { it.status == Status.SELESAI }.id
        val batal = k.catatan.tx.first { it.status == Status.DIBATALKAN }.id
        add("Beranda" to beranda())
        tekan(Aksi.KeBayar); add("Bayar" to Tampil.bayar(k)); pulang()
        buka(belum); add("Transaksi Menunggu" to tampilTransaksi())
        tekan(Aksi.KetikSisa((90_000 * kali).toString())); add("Transaksi dengan sisa saldo" to tampilTransaksi()); pulang()
        buka(belum).tekan(Aksi.KetikSisa((2_000 * kali).toString())); add("Transaksi, sisa lebih kecil" to tampilTransaksi()); pulang()
        buka(selesai); add("Transaksi Selesai" to tampilTransaksi()); pulang()
        buka(batal); add("Transaksi Dibatalkan" to tampilTransaksi()); pulang()
        for (a in listOf(GOPAY, DANA, BSI)) { tekan(Aksi.BukaKartu(a)); add("Rincian ${a.nama}" to tampilAkun()); pulang() }
        tekan(Aksi.BukaKartu(DANA), Aksi.KeSamakan); add("Samakan DANA" to tampilSamakan()); pulang()
        tekan(Aksi.BukaKartu(GOPAY), Aksi.KeSamakan); add("Samakan tertahan" to tampilSamakan()); pulang()
        for ((i, s) in k.catatan.penyamaan(GOPAY).withIndex()) { tekan(Aksi.BukaKartu(GOPAY), Aksi.BukaPenyamaan(s.id)); add("Betulkan saldo ke-$i" to tampilSamakan()); pulang() }
        tekan(Aksi.BukaKartu(DANA), Aksi.KeSamakan).tuts(4_000 * kali).tekan(Aksi.Samakan)
        assertEquals(Layar.AKUN, k.layar)
        add("Rincian DANA dengan kabar" to tampilAkun()); pulang()
    }

    @Test fun `tidak ada nominal yang tersisa di layar mana pun`() = coba(1).tekan(Aksi.Mata).layar(1).forEach { (di, isi) -> periksa(di, isi) }

    @Test fun `pemeriksaannya memang menemukan nominal waktu tidak disembunyikan`() = coba(1).layar(1).forEach { (di, isi) ->
        if (di != "Bayar" || isi.let(::tulisan).any(nominal::containsMatchIn)) assertTrue(di, tulisan(isi).any(nominal::containsMatchIn))
    }

    /** Besarnya tidak boleh bisa ditebak dari panjang tulisan, susunan, atau letaknya. */
    @Test fun `nominal kecil dan nominal seribu kali lebih besar menghasilkan isi layar yang sama`() {
        val kecil = coba(1).tekan(Aksi.Mata).layar(1); val besar = coba(1000).tekan(Aksi.Mata).layar(1000)
        assertEquals(kecil.map { it.first }, besar.map { it.first })
        for (i in kecil.indices) assertEquals(kecil[i].first, kecil[i].second, besar[i].second)
        assertNotEquals(coba(1).tampilBeranda(), coba(1000).tampilBeranda())
    }

    @Test fun `yang sedang diketik di Bayar tetap jelas, saldonya tidak`() {
        val c = coba(1).tekan(Aksi.Mata, Aksi.KeBayar).tuts(60_000)
        val t = Tampil.bayar(c.k)
        assertEquals("60.000", t.nominal)
        assertEquals(listOf("belum diisi", "belum diisi", "belum diisi", SAMAR, "belum diisi", SAMAR), t.ubin.map { it.saldo })
        val dana = t.ubin.single { it.akun == DANA }
        assertEquals("nggak cukup", dana.tanda)
        assertEquals("Bayar 60.000 lewat DANA, saldo disembunyikan, nggak cukup", dana.sebut)
    }

    @Test fun `yang sedang diketik di Samakan tetap jelas, saldo lama yang dibetulkan baru kelihatan sesudah diketik`() {
        val c = coba(1).tekan(Aksi.Mata, Aksi.BukaKartu(DANA), Aksi.KeSamakan).tuts(12_000)
        c.tampilSamakan().let { assertEquals(listOf("12.000", SAMAR, SAMAR), listOf(it.angka, it.saldoKartu, it.selisih)) }
        c.pulang()
        val s = c.k.catatan.penyamaan(DANA).single()
        c.tekan(Aksi.BukaKartu(DANA), Aksi.BukaPenyamaan(s.id))
        assertEquals(SAMAR, c.tampilSamakan().angka)
        assertFalse(c.tampilSamakan().kosong)
        c.tekan(Aksi.HapusAngka)
        assertEquals("8.000", c.tampilSamakan().angka)
        c.tekan(Aksi.Tuts("0"))
        assertEquals("angkanya kembali sama dengan yang lama, tetapi sudah diketik", "80.000", c.tampilSamakan().angka)
        c.tekan(Aksi.Kembali, Aksi.BukaPenyamaan(s.id))
        assertEquals("dibuka lagi: disembunyikan lagi", SAMAR, c.tampilSamakan().angka)
    }

    @Test fun `ditekan lagi semuanya kembali seperti semula`() {
        val c = coba(1)
        for (ke in listOf<Coba.() -> Unit>({}, { tekan(Aksi.KeBayar).tuts(5_000) }, { buka(idAkhir).tekan(Aksi.KetikSisa("7500")) }, { tekan(Aksi.BukaKartu(GOPAY)) }, { tekan(Aksi.BukaKartu(DANA), Aksi.KeSamakan).tuts(70_000) })) {
            c.ke()
            val dulu = c.k
            c.tekan(Aksi.Mata)
            assertEquals("cuma matanya yang berubah", dulu.copy(samar = true), c.k)
            c.tekan(Aksi.Mata)
            assertEquals(dulu, c.k)
            c.pulang()
        }
    }

    @Test fun `mata tidak ada selama belum ada nominal, dan tidak bisa ditekan di Kenalan`() {
        val c = Coba()
        assertNull(c.tampilBeranda().mata)
        assertNull(Tampil.bayar(c.tekan(Aksi.KeBayar).k).mata); c.pulang()
        c.tekan(Aksi.BukaKartu(GOPAY))
        assertNull("mengisi saldo awal: yang ada cuma yang sedang diketik", c.tampilSamakan().mata)
        c.pulang().samakan(GOPAY, 5_000)
        assertEquals("Sembunyikan nominal", c.tampilBeranda().mata!!.sebut)
        assertEquals("Tampilkan nominal", c.tekan(Aksi.Mata).tampilBeranda().mata!!.sebut)
        assertNull(c.tekan(Aksi.BukaKartu(DANA)).tampilSamakan().mata); c.pulang()
        c.tekan(Aksi.BukaKartuku, Aksi.Mata)
        assertTrue(c.k.samar)
        assertNull("akun kosong yang punya transaksi", c.pulang().bayar(BSI, 1_000).pulang().tekan(Aksi.BukaKartu(DANA)).tampilSamakan().mata)
        assertTrue(c.pulang().tekan(Aksi.BukaKartu(BSI)).tampilAkun().mata!!.terpilih)
    }

    @Test fun `pilihannya langsung ditulis dan diingat waktu app dibuka lagi`() {
        val c = coba(1)
        val p = Penyimpanan(File(sementara.root, "catatan"))
        fun tulis() = c.efek.filterIsInstance<Efek.Simpan>().single().let { p.tulis(it.isi) }
        fun buka(lanjutkan: Boolean) = Perilaku.mulai(p.baca(), lanjutkan)
        c.tekan(Aksi.Mata); tulis()
        for (lanjutkan in listOf(true, false)) assertTrue(buka(lanjutkan).samar)
        assertEquals(c.k.catatan, buka(false).catatan)
        c.tekan(Aksi.Mata); tulis()
        assertFalse(buka(false).samar)
    }

    @Test fun `berkas dari versi sebelumnya dibuka dengan nominal yang kelihatan`() {
        val folder = File(sementara.root, "catatan")
        Penyimpanan(folder).tulis(coba(1).tekan(Aksi.KeBelakang).berkas!!)
        val utama = File(folder, "catatan.json")
        val tanpa = utama.readText().replace(""","samar":false""", "").replace(""","angkaDiketik":false""", "")
        assertTrue(tanpa.length < utama.readText().length && "samar" !in tanpa && "angkaDiketik" !in tanpa)
        utama.writeText(tanpa)
        for (lanjutkan in listOf(true, false)) assertFalse(Perilaku.mulai(Penyimpanan(folder).baca(), lanjutkan).samar)
    }

    @Test fun `ditinggal lama tetap disembunyikan`() {
        val c = coba(1).tekan(Aksi.Mata, Aksi.BukaKartu(GOPAY), Aksi.KeBelakang)
        c.kini += LAMA_DITINGGAL
        c.tekan(Aksi.KeDepan)
        assertEquals(Layar.BERANDA to true, c.k.layar to c.k.samar)
    }

    @Test fun `kabar saldo ikut disembunyikan dan kembali waktu ditampilkan`() {
        val c = coba(1).tekan(Aksi.BukaKartu(DANA), Aksi.KeSamakan).tuts(4_000).tekan(Aksi.Samakan)
        assertEquals("DANA sekarang 4.000", c.tampilAkun().pesan)
        assertEquals("DANA sekarang $SAMAR", c.tekan(Aksi.Mata).tampilAkun().pesan)
        assertEquals("DANA sekarang 4.000", c.tekan(Aksi.Mata).tampilAkun().pesan)
    }
}
